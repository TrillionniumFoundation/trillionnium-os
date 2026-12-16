// TEST SEMANTIC FIXTURE from exact fixed DEX decompilation. NEVER production.
package org.trillionnium.hepta.displayprobe;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/* JADX INFO: loaded from: /home/qq/hepta-2817368e-probe255-decompiled-r2/fixed-input.dex */
final class PolicyObservationExchange {
    static final long MAX_LIFETIME_MS = 900000;
    static final long MAX_SAMPLE_AGE_MS = 1500;
    static final int MAX_SAMPLE_BYTES = 65536;
    static final long REQUEST_TIMEOUT_MS = 5000;
    private final Clock clock;
    private final AtomicReference<Progress> guard;
    private volatile String lastFailure;
    private volatile String lastNonce;
    private volatile String lastOutcome;
    private volatile long lastPublicationCheck;
    private volatile long lastRequestDeadline;
    private volatile long lastRequestObserved;
    final long lifetimeDeadlineElapsedMs;
    private final AtomicLong sequences;
    private final StopFlag stop;
    private final AtomicReference<Progress> writer;
    private final AtomicReference<Sample> latest = new AtomicReference<>();
    private final AtomicReference<Request> active = new AtomicReference<>();

    interface Clock {
        long elapsedRealtime();
    }

    interface Current {
        boolean allowed();
    }

    interface Sink {
        boolean commit(Publication publication, Current current) throws Exception;

        void discard(Publication publication) throws Exception;

        void retract(Publication publication) throws Exception;

        void stageAndSync(Publication publication) throws Exception;
    }

    interface StopFlag {
        boolean stopping();
    }

    static final class Sample {
        final long completedElapsedMs;
        final long completedUptimeMs;
        final String fullPolicyJson;
        final long sequence;
        final long startedElapsedMs;

        private Sample(long j, long j2, long j3, long j4, String str) {
            this.sequence = j;
            this.startedElapsedMs = j2;
            this.completedElapsedMs = j3;
            this.completedUptimeMs = j4;
            this.fullPolicyJson = str;
        }
    }

    static Clock access$400(PolicyObservationExchange e) { return e.clock; }

    static final class Request {
        final long deadlineElapsedMs;
        final String nonce;
        final long observedElapsedMs;
        private final AtomicBoolean writing;
        static AtomicBoolean access$200(Request r) { return r.writing; }

        private Request(String str, long j) {
            this.writing = new AtomicBoolean();
            this.nonce = str;
            this.observedElapsedMs = j;
            this.deadlineElapsedMs = j + PolicyObservationExchange.REQUEST_TIMEOUT_MS;
        }
    }

    static final class Publication {
        final long lifetimeDeadlineElapsedMs;
        final Request request;
        final Sample sample;
        final long stagedElapsedMs;

        private Publication(Request request, Sample sample, long j, long j2) {
            this.request = request;
            this.sample = sample;
            this.stagedElapsedMs = j;
            this.lifetimeDeadlineElapsedMs = j2;
        }
    }

    private static final class Progress {
        final long fullReadStartedElapsedMs;
        final String phase;
        final long phaseStartedElapsedMs;

        Progress(String str, long j, long j2) {
            this.phase = str;
            this.phaseStartedElapsedMs = j;
            this.fullReadStartedElapsedMs = j2;
        }
    }

    PolicyObservationExchange(Clock clock, StopFlag stopFlag, long j) {
        AtomicReference<Progress> atomicReference = new AtomicReference<>();
        this.guard = atomicReference;
        AtomicReference<Progress> atomicReference2 = new AtomicReference<>();
        this.writer = atomicReference2;
        this.sequences = new AtomicLong();
        this.lastNonce = "";
        this.lastOutcome = "none";
        this.lastFailure = "";
        this.lastRequestObserved = -1L;
        this.lastRequestDeadline = -1L;
        this.lastPublicationCheck = -1L;
        if (clock == null || stopFlag == null) {
            throw new IllegalArgumentException("actual clock and stop flag required");
        }
        long jElapsedRealtime = clock.elapsedRealtime();
        if (jElapsedRealtime < 0 || j <= jElapsedRealtime || j - jElapsedRealtime > MAX_LIFETIME_MS) {
            throw new IllegalArgumentException("original bounded lifetime required");
        }
        this.clock = clock;
        this.stop = stopFlag;
        this.lifetimeDeadlineElapsedMs = j;
        atomicReference.set(new Progress("not_started", jElapsedRealtime, -1L));
        atomicReference2.set(new Progress("idle", jElapsedRealtime, -1L));
    }

    static String requireNonce(String str) {
        if (str != null && str.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}") && UUID.fromString(str).toString().equals(str)) {
            return str;
        }
        throw new IllegalArgumentException("canonical policy request UUID required");
    }

    long beginFullRead() {
        long jElapsedRealtime = this.clock.elapsedRealtime();
        requireLive(jElapsedRealtime);
        this.guard.set(new Progress("policy_snapshot", jElapsedRealtime, jElapsedRealtime));
        return jElapsedRealtime;
    }

    void phase(String str, long j) {
        if (str == null || !str.matches("[a-z_]{1,64}")) {
            throw new IllegalArgumentException("bounded diagnostic phase required");
        }
        if (this.guard.get().fullReadStartedElapsedMs != j) {
            throw new IllegalStateException("different full policy read");
        }
        this.guard.set(new Progress(str, this.clock.elapsedRealtime(), j));
    }

    Sample completeFullRead(long j, long j2, String str) {
        long jElapsedRealtime = this.clock.elapsedRealtime();
        requireLive(jElapsedRealtime);
        if (j < 0 || j != this.guard.get().fullReadStartedElapsedMs || jElapsedRealtime < j || jElapsedRealtime - j > MAX_SAMPLE_AGE_MS || j2 < 0 || str == null || str.isEmpty() || str.getBytes(StandardCharsets.UTF_8).length > MAX_SAMPLE_BYTES) {
            throw new IllegalArgumentException("complete timely bounded policy sample required");
        }
        Sample sample = this.latest.get();
        if (sample != null && (j < sample.completedElapsedMs || jElapsedRealtime < sample.completedElapsedMs)) {
            throw new IllegalArgumentException("full policy read clock moved backwards");
        }
        Sample sample2 = new Sample(this.sequences.incrementAndGet(), j, jElapsedRealtime, j2, str);
        this.latest.set(sample2);
        this.guard.set(new Progress("idle", jElapsedRealtime, j));
        return sample2;
    }

    Sample latestSample() {
        return this.latest.get();
    }

    Request activeRequest() {
        return this.active.get();
    }

    Request observeRequest(String str) {
        requireNonce(str);
        long jElapsedRealtime = this.clock.elapsedRealtime();
        requireLive(jElapsedRealtime);
        if (str.equals(this.lastNonce)) {
            throw new IllegalArgumentException("immediately previous completed policy nonce cannot be reused");
        }
        Request request = new Request(str, jElapsedRealtime);
        if (!PolicyObservationExchange$$ExternalSyntheticBackportWithForwarding0.m(this.active, null, request)) {
            return null;
        }
        this.lastRequestObserved = jElapsedRealtime;
        this.lastRequestDeadline = request.deadlineElapsedMs;
        this.lastOutcome = "waiting_for_post_request_full_sample";
        return request;
    }

    boolean expired(Request request) {
        long jElapsedRealtime = this.clock.elapsedRealtime();
        return request == null || this.active.get() != request || this.stop.stopping() || jElapsedRealtime < request.observedElapsedMs || jElapsedRealtime >= request.deadlineElapsedMs || jElapsedRealtime >= this.lifetimeDeadlineElapsedMs;
    }

    Publication prepare(Request request) {
        if (expired(request)) {
            return null;
        }
        Sample sample = this.latest.get();
        long jElapsedRealtime = this.clock.elapsedRealtime();
        if (sample == null || !sampleCurrent(request, sample, jElapsedRealtime) || !request.writing.compareAndSet(false, true)) {
            return null;
        }
        this.lastOutcome = "staging_immutable_sample";
        return new Publication(request, sample, jElapsedRealtime, this.lifetimeDeadlineElapsedMs);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean sampleCurrent(Request request, Sample sample, long j) {
        return request != null && sample != null && this.active.get() == request && !this.stop.stopping() && j >= request.observedElapsedMs && j < request.deadlineElapsedMs && j < this.lifetimeDeadlineElapsedMs && sample.startedElapsedMs > request.observedElapsedMs && sample.completedElapsedMs >= sample.startedElapsedMs && sample.completedElapsedMs <= j && j >= sample.startedElapsedMs && j - sample.startedElapsedMs <= MAX_SAMPLE_AGE_MS;
    }

    boolean current(Publication publication) {
        return publication != null && publication.lifetimeDeadlineElapsedMs == this.lifetimeDeadlineElapsedMs && publication.request.writing.get() && sampleCurrent(publication.request, publication.sample, this.clock.elapsedRealtime());
    }

    boolean write(final Publication publication, Sink sink) throws Exception {
        if (publication == null || sink == null) {
            throw new IllegalArgumentException("bound publication and sink required");
        }
        try {
            if (!current(publication)) {
                this.lastOutcome = "refused_before_stage";
                return false;
            }
            try {
                this.writer.set(new Progress("staging_and_fsync", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
                sink.stageAndSync(publication);
                if (!current(publication)) {
                    this.lastOutcome = "expired_or_stopping_after_fsync";
                    try {
                        sink.discard(publication);
                        return false;
                    } finally {
                        this.writer.set(new Progress("idle", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
                    }
                }
                this.writer.set(new Progress("atomic_publish_check", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
                if (!sink.commit(publication, new Current() { // from class: org.trillionnium.hepta.displayprobe.PolicyObservationExchange.1
                    @Override // org.trillionnium.hepta.displayprobe.PolicyObservationExchange.Current
                    public boolean allowed() {
                        long jElapsedRealtime = PolicyObservationExchange.this.clock.elapsedRealtime();
                        PolicyObservationExchange.this.lastPublicationCheck = jElapsedRealtime;
                        return PolicyObservationExchange.this.sampleCurrent(publication.request, publication.sample, jElapsedRealtime);
                    }
                })) {
                    this.lastOutcome = "not_published";
                    try {
                        sink.discard(publication);
                        return false;
                    } finally {
                        this.writer.set(new Progress("idle", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
                    }
                }
                if (current(publication)) {
                    this.lastOutcome = "published_original_sample";
                    try {
                        sink.discard(publication);
                        return true;
                    } finally {
                        this.writer.set(new Progress("idle", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
                    }
                }
                sink.retract(publication);
                this.lastOutcome = "late_rename_retracted";
                try {
                    sink.discard(publication);
                    return false;
                } finally {
                    this.writer.set(new Progress("idle", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
                }
            } catch (Exception e) {
                failure("writer", e);
                this.lastOutcome = "writer_failed";
                throw e;
            }
        } catch (Throwable th) {
            try {
                sink.discard(publication);
                throw th;
            } finally {
                this.writer.set(new Progress("idle", this.clock.elapsedRealtime(), publication.sample.startedElapsedMs));
            }
        }
    }

    void finish(Request request) {
        if (request == null || this.active.get() != request) {
            throw new IllegalStateException("only original active request can finish");
        }
        this.lastNonce = request.nonce;
        if (!PolicyObservationExchange$$ExternalSyntheticBackportWithForwarding0.m(this.active, request, null)) {
            throw new IllegalStateException("original request changed during finish");
        }
    }

    void finishExpired(Request request) {
        if (!expired(request)) {
            throw new IllegalStateException("live request cannot be expired");
        }
        this.lastOutcome = "request_expired_without_publication";
        finish(request);
    }

    void failure(String str, Throwable th) {
        String strSubstring = str + ":" + th.getClass().getName() + ":" + String.valueOf(th.getMessage());
        if (strSubstring.length() > 1024) {
            strSubstring = strSubstring.substring(0, 1024);
        }
        this.lastFailure = strSubstring;
    }

    private void requireLive(long j) {
        if (this.stop.stopping() || j < 0 || j >= this.lifetimeDeadlineElapsedMs) {
            throw new IllegalStateException("original helper stopping or lifetime expired");
        }
    }

    Map<String, Object> diagnostics() {
        Progress progress = this.guard.get();
        Progress progress2 = this.writer.get();
        Sample sample = this.latest.get();
        Request request = this.active.get();
        TreeMap treeMap = new TreeMap();
        treeMap.put("schema", "hepta.owned-policy-io-diagnostic.v1");
        treeMap.put("guard_phase", progress.phase);
        treeMap.put("guard_phase_started_elapsed_ms", Long.valueOf(progress.phaseStartedElapsedMs));
        treeMap.put("full_read_started_elapsed_ms", Long.valueOf(progress.fullReadStartedElapsedMs));
        treeMap.put("last_completed_full_sample_sequence", Long.valueOf(sample == null ? 0L : sample.sequence));
        treeMap.put("last_completed_full_sample_started_elapsed_ms", Long.valueOf(sample == null ? -1L : sample.startedElapsedMs));
        treeMap.put("last_completed_full_sample_elapsed_ms", Long.valueOf(sample != null ? sample.completedElapsedMs : -1L));
        treeMap.put("writer_phase", progress2.phase);
        treeMap.put("writer_phase_started_elapsed_ms", Long.valueOf(progress2.phaseStartedElapsedMs));
        treeMap.put("pending_request_id", request == null ? "" : request.nonce);
        treeMap.put("last_request_observed_elapsed_ms", Long.valueOf(this.lastRequestObserved));
        treeMap.put("last_request_deadline_elapsed_ms", Long.valueOf(this.lastRequestDeadline));
        treeMap.put("last_publication_check_elapsed_ms", Long.valueOf(this.lastPublicationCheck));
        treeMap.put("last_request_outcome", this.lastOutcome);
        treeMap.put("last_io_or_policy_failure", this.lastFailure);
        treeMap.put("original_lifetime_deadline_elapsed_ms", Long.valueOf(this.lifetimeDeadlineElapsedMs));
        treeMap.put("watchdog_ms", Long.valueOf(MAX_SAMPLE_AGE_MS));
        treeMap.put("request_timeout_ms", Long.valueOf(REQUEST_TIMEOUT_MS));
        treeMap.put("request_capacity", 1);
        treeMap.put("nonce_memory", "only_immediately_previous_completed_request");
        treeMap.put("all_history_replay_detection", false);
        treeMap.put("guard_performs_filesystem_io", false);
        treeMap.put("sample_times_refreshed_by_write", false);
        treeMap.put("grants_input_authority", false);
        return Collections.unmodifiableMap(treeMap);
    }
}
