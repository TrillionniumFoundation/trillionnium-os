package org.trillionnium.hepta.background;

import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Schedules a monitor read from the last completed full policy observation.
 * This class has no observation, authority, state-refresh or deadline capability.
 * Request/action guards still run every original framework and ownership check. */
final class PublicProfileMonitorCadence {
    static final long INTERVAL_MS = 100;
    interface Wait { void pause(long millis) throws InterruptedException; }

    static boolean awaitDue(LongSupplier clock, LongSupplier lastSuccessful,
            BooleanSupplier stopped, Wait wait) throws InterruptedException {
        if (clock == null || lastSuccessful == null || stopped == null || wait == null)
            throw new IllegalArgumentException("PROFILE_MONITOR_CADENCE_BINDING");
        long previous = clock.getAsLong();
        for (;;) {
            if (stopped.getAsBoolean()) return false;
            long completed = lastSuccessful.getAsLong();
            long now = clock.getAsLong();
            if (previous < 0 || completed < 0 || now < previous || now < completed)
                throw new IllegalStateException("PROFILE_MONITOR_CLOCK_INVALID");
            long age = now - completed;
            if (age >= INTERVAL_MS) return true;
            // A request may finish while this sleep is in flight. Re-read its
            // actual completed timestamp after waking; do not run a duplicate
            // census, write the timestamp, or treat an in-flight read as success.
            wait.pause(INTERVAL_MS - age);
            previous = now;
        }
    }

    /** Rechecked after the existing observation gate is acquired. A request
     * can complete while a due monitor waits for that gate. Scheduling is the
     * only consumer; this predicate grants no request or input authority. */
    static boolean due(long now, long completed) {
        if (now < 0 || completed < 0 || now < completed)
            throw new IllegalStateException("PROFILE_MONITOR_CLOCK_INVALID");
        return now - completed >= INTERVAL_MS;
    }

    private PublicProfileMonitorCadence() {}
}
