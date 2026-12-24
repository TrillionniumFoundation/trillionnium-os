package org.trillionnium.hepta.displayprobe;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Donor members only. Existing fields/types and original method link stubs are
 * excluded from the output DEX. No original Java source is reconstructed.
 */
final class PolicyObservationExchange {
    private final Clock clock;
    private final AtomicReference<Progress> guard;
    private final AtomicReference<Sample> latest;
    final long lifetimeDeadlineElapsedMs;
    private PolicyObservationExchange(Clock c, AtomicReference<Progress> g,
            AtomicReference<Sample> s, long lifetime) {
        clock = c; guard = g; latest = s; lifetimeDeadlineElapsedMs = lifetime;
    }

    private volatile long invalidatedCensusSequence;
    private volatile long censusRetryFullReadStarted;
    private volatile boolean censusRetryUsed;

    synchronized long beginCensusRetry() {
        Sample prior = latest.get();
        // Revoke before any retry work, including refusal of an invalid context.
        if (prior != null && prior.sequence > invalidatedCensusSequence)
            invalidatedCensusSequence = prior.sequence;
        long now = clock.elapsedRealtime();
        requireLive(now);
        Progress progress = guard.get();
        if (prior == null || prior.sequence <= 0 || progress == null ||
                !"screen_power_readback".equals(progress.phase) ||
                progress.fullReadStartedElapsedMs < 0 ||
                now < progress.fullReadStartedElapsedMs ||
                now - progress.fullReadStartedElapsedMs > 1500L ||
                now < prior.completedElapsedMs || now - prior.completedElapsedMs > 1500L ||
                (censusRetryUsed && censusRetryFullReadStarted == progress.fullReadStartedElapsedMs))
            throw new SecurityException("census retry requires original live full-read interval");
        censusRetryFullReadStarted = progress.fullReadStartedElapsedMs;
        censusRetryUsed = true;
        return censusRetryFullReadStarted;
    }

    synchronized void requireCensusRetryCurrent(long originalStarted) {
        long now = clock.elapsedRealtime();
        requireLive(now);
        Progress progress = guard.get();
        Sample prior = latest.get();
        if (!censusRetryUsed || originalStarted != censusRetryFullReadStarted ||
                progress == null || !"screen_power_readback".equals(progress.phase) ||
                progress.fullReadStartedElapsedMs != originalStarted ||
                originalStarted < 0 || now < originalStarted || now - originalStarted > 1500L ||
                prior == null || prior.sequence != invalidatedCensusSequence ||
                now < prior.completedElapsedMs || now - prior.completedElapsedMs > 1500L)
            throw new SecurityException("census retry exceeded original full-read interval");
    }

    private synchronized boolean sampleCurrent(Request request, Sample sample, long now) {
        return sample != null && sample.sequence > invalidatedCensusSequence &&
                sampleCurrentBeforeCensusBarrier(request, sample, now) &&
                sample.sequence > invalidatedCensusSequence;
    }

    private boolean sampleCurrentBeforeCensusBarrier(Request request, Sample sample, long now) {
        throw new AssertionError("EXCLUDED_ORIGINAL_SAMPLE_CURRENT");
    }
    private void requireLive(long now) {
        throw new AssertionError("EXCLUDED_ORIGINAL_REQUIRE_LIVE");
    }

    interface Clock { long elapsedRealtime(); }
    private static final class Progress {
        final String phase;
        final long fullReadStartedElapsedMs;
        Progress(String p, long t) { phase = p; fullReadStartedElapsedMs = t; }
    }
    static final class Sample {
        final long sequence;
        final long completedElapsedMs;
        Sample(long s, long t) { sequence = s; completedElapsedMs = t; }
    }
    static final class Request {}
}
