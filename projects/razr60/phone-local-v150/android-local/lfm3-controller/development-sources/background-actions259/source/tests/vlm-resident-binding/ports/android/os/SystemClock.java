package android.os;
/** Diagnostic only; the Session uses its explicit archived-clock host seam. */
public final class SystemClock {
    public static long now=2146419478L;
    public static long elapsedRealtime(){return now;}
    public static long elapsedRealtimeNanos(){return System.nanoTime();}
}
