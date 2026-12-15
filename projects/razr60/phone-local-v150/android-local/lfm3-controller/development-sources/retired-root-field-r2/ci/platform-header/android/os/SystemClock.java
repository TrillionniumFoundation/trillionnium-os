package android.os;

/** Classification-test link header only. No Android time is supplied. */
public final class SystemClock {
    public static final java.util.concurrent.atomic.AtomicInteger elapsedRealtimeCalls =
            new java.util.concurrent.atomic.AtomicInteger();
    public static final java.util.concurrent.atomic.AtomicInteger constructorCalls =
            new java.util.concurrent.atomic.AtomicInteger();
    private SystemClock() {
        constructorCalls.incrementAndGet();
        throw new AssertionError("Android SystemClock construction is forbidden in this classification test");
    }
    public static long elapsedRealtime() {
        elapsedRealtimeCalls.incrementAndGet();
        throw new AssertionError("Android elapsedRealtime is forbidden in this classification test");
    }
}
