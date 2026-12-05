package android.os;
/** Explicit monotonic-clock port for host-only tests. No Android execution. */
public final class SystemClock {
    private static long elapsed=1050L;
    private SystemClock(){}
    public static long elapsedRealtime(){return elapsed;}
    public static void setHostElapsedRealtime(long value){elapsed=value;}
}
