package org.trillionnium.hepta.displayprobe;
import java.util.concurrent.atomic.AtomicBoolean;
/** Compile-only declarations from the fixed DEX. Never packaged or executed. */
final class PolicyObservationExchange {
    static final long MAX_SAMPLE_AGE_MS = 1500;
    static final long REQUEST_TIMEOUT_MS = 5000;
    final long lifetimeDeadlineElapsedMs;
    private PolicyObservationExchange() { throw new AssertionError("ABI only"); }
    interface Clock { long elapsedRealtime(); }
    interface Current { boolean allowed(); }
    interface Sink {
        void stageAndSync(Publication p) throws Exception;
        boolean commit(Publication p, Current current) throws Exception;
        void discard(Publication p) throws Exception;
        void retract(Publication p) throws Exception;
    }
    static final class Request {
        final long observedElapsedMs, deadlineElapsedMs;
        private Request() { throw new AssertionError("ABI only"); }
        static AtomicBoolean access$200(Request r) { throw new AssertionError("ABI only"); }
    }
    static final class Sample {
        final long sequence, startedElapsedMs, completedElapsedMs;
        private Sample() { throw new AssertionError("ABI only"); }
    }
    static final class Publication {
        final Request request;
        final Sample sample;
        final long stagedElapsedMs, lifetimeDeadlineElapsedMs;
        private Publication() { throw new AssertionError("ABI only"); }
    }
    static Clock access$400(PolicyObservationExchange e) { throw new AssertionError("ABI only"); }
    Publication prepare(Request r) { throw new AssertionError("ABI only"); }
    boolean write(Publication p, Sink s) throws Exception { throw new AssertionError("ABI only"); }
    Request activeRequest() { throw new AssertionError("ABI only"); }
    boolean expired(Request r) { throw new AssertionError("ABI only"); }
}
