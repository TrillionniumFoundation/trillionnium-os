package android.os;
/** Deterministic HOST clock only; never packaged in the Android application. */
public final class SystemClock {
    private static volatile long now;
    public static void setHostElapsedRealtime(long value){now=value;}
    public static long elapsedRealtime(){return now;}
    public static long uptimeMillis(){return now;}
}
