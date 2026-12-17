package android.os;
public final class SystemClock {
    public static long now;
    public static int reads;
    public static long elapsedRealtime(){reads++;return now;}
    public static long uptimeMillis(){return now;}
    public static long elapsedRealtimeNanos(){return now*1000000L;}
}
