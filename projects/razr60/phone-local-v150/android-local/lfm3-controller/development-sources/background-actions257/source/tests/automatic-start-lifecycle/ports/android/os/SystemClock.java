package android.os;
public final class SystemClock {
    public static long now=10000;
    public static long elapsedRealtime(){return now;}
    public static long elapsedRealtimeNanos(){return now*1000000L;}
    public static long uptimeMillis(){return now;}
}
