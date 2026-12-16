package org.trillionnium.hepta.displayprobe;

import java.util.concurrent.atomic.AtomicBoolean;

/** Same-request retry around the fixed helper's original immutable exchange.
 * No file, Android, reflection, model, input or deadline implementation is added.
 */
final class PolicyPublicationRetry {
    enum Outcome { PUBLISHED, UNPUBLISHED_FINAL, RETRY_FRESH_SAMPLE }
    private PolicyPublicationRetry() { }

    static final class Attempt {
        private final PolicyObservationExchange exchange;
        private final PolicyObservationExchange.Publication publication;
        private final Thread owner;
        private final AtomicBoolean entered = new AtomicBoolean();
        private Attempt(PolicyObservationExchange exchange,
                PolicyObservationExchange.Publication publication) {
            this.exchange = exchange;
            this.publication = publication;
            this.owner = Thread.currentThread();
        }
        private static Attempt create(PolicyObservationExchange exchange,
                PolicyObservationExchange.Publication publication) {
            return new Attempt(exchange, publication);
        }
    }

    static Attempt prepare(PolicyObservationExchange exchange,
            PolicyObservationExchange.Request request) {
        if (exchange == null || request == null) {
            throw new IllegalArgumentException("original exchange and request required");
        }
        PolicyObservationExchange.Publication publication = exchange.prepare(request);
        return publication == null ? null : Attempt.create(exchange, publication);
    }

    static Outcome write(PolicyObservationExchange exchange, Attempt attempt,
            PolicyObservationExchange.Sink originalSink) throws Exception {
        if (exchange == null || attempt == null || originalSink == null
                || attempt.exchange != exchange || attempt.owner != Thread.currentThread()
                || !attempt.entered.compareAndSet(false, true)) {
            throw new IllegalArgumentException("one original synchronous publication attempt required");
        }
        PolicyObservationExchange.Publication publication = attempt.publication;
        TrackedSink sink = new TrackedSink(publication, originalSink);
        boolean published = exchange.write(publication, sink);
        if (published) {
            if (!sink.stageCompleted || !sink.commitSucceeded || sink.retracted
                    || !sink.discardSucceeded) {
                throw new IllegalStateException("original publication result differs from sink callbacks");
            }
            return Outcome.PUBLISHED;
        }
        boolean untouched = !sink.stageEntered && !sink.discardEntered;
        boolean discarded = sink.stageCompleted && sink.discardSucceeded;
        if ((!untouched && !discarded) || sink.commitEntered || sink.retracted) {
            return Outcome.UNPUBLISHED_FINAL;
        }
        PolicyObservationExchange.Request request = publication.request;
        PolicyObservationExchange.Sample sample = publication.sample;
        long now = PolicyObservationExchange.access$400(exchange).elapsedRealtime();
        if (exchange.activeRequest() != request || exchange.expired(request)
                || publication.lifetimeDeadlineElapsedMs != exchange.lifetimeDeadlineElapsedMs
                || request.observedElapsedMs < 0
                || request.deadlineElapsedMs <= request.observedElapsedMs
                || request.deadlineElapsedMs - request.observedElapsedMs
                        != PolicyObservationExchange.REQUEST_TIMEOUT_MS
                || now < request.observedElapsedMs || now >= request.deadlineElapsedMs
                || now >= exchange.lifetimeDeadlineElapsedMs
                || sample.sequence <= 0 || sample.startedElapsedMs <= request.observedElapsedMs
                || sample.completedElapsedMs < sample.startedElapsedMs
                || sample.completedElapsedMs - sample.startedElapsedMs
                        > PolicyObservationExchange.MAX_SAMPLE_AGE_MS
                || publication.stagedElapsedMs < sample.completedElapsedMs
                || now < publication.stagedElapsedMs
                || now - sample.startedElapsedMs <= PolicyObservationExchange.MAX_SAMPLE_AGE_MS) {
            return Outcome.UNPUBLISHED_FINAL;
        }
        // Existing fixed-DEX getters, verified by the builder. The opaque Attempt
        // prevents an old publication from releasing a later writing claim.
        if (!PolicyObservationExchange.Request.access$200(request).compareAndSet(true, false)) {
            throw new IllegalStateException("original publication writing claim changed");
        }
        // Same active request, nonce, pending marker, clock and deadlines remain.
        // The stale sample cannot become current again. Original prepare must
        // wait for a newer complete post-request sample before claiming again.
        return Outcome.RETRY_FRESH_SAMPLE;
    }

    static final class TrackedSink implements PolicyObservationExchange.Sink {
        private final PolicyObservationExchange.Publication expected;
        private final PolicyObservationExchange.Sink delegate;
        private final Thread owner = Thread.currentThread();
        boolean stageEntered, stageCompleted, commitEntered, commitSucceeded;
        boolean discardEntered, discardSucceeded, retracted;

        TrackedSink(PolicyObservationExchange.Publication expected,
                PolicyObservationExchange.Sink delegate) {
            this.expected = expected;
            this.delegate = delegate;
        }
        private void require(PolicyObservationExchange.Publication publication) {
            if (publication != expected || Thread.currentThread() != owner) {
                throw new IllegalStateException("same publication and synchronous writer required");
            }
        }
        public void stageAndSync(PolicyObservationExchange.Publication publication) throws Exception {
            require(publication);
            if (stageEntered) throw new IllegalStateException("one stage per publication required");
            stageEntered = true;
            delegate.stageAndSync(publication);
            stageCompleted = true;
        }
        public boolean commit(PolicyObservationExchange.Publication publication,
                PolicyObservationExchange.Current current) throws Exception {
            require(publication);
            if (commitEntered || !stageCompleted) {
                throw new IllegalStateException("one commit after completed stage required");
            }
            commitEntered = true;
            commitSucceeded = delegate.commit(publication, current);
            return commitSucceeded;
        }
        public void discard(PolicyObservationExchange.Publication publication) throws Exception {
            require(publication);
            discardEntered = true;
            delegate.discard(publication);
            discardSucceeded = true;
        }
        public void retract(PolicyObservationExchange.Publication publication) throws Exception {
            require(publication);
            retracted = true;
            delegate.retract(publication);
        }
    }
}
