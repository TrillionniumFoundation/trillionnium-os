package android.os;
/** HOST-only clock set to the unchanged original publication time. */
public final class SystemClock {
    private static long now;
    public static void set(long value){now=value;}
    public static long elapsedRealtime(){return now;}
    public static long uptimeMillis(){return now;}
}
