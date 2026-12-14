package android.os;
/** Explicit host-only monotonic-clock port; no production class is replaced. */
public final class SystemClock { private static long now; public static void set(long value){now=value;} public static long elapsedRealtime(){return now;} public static long elapsedRealtimeNanos(){return now*1000000L;} public static long uptimeMillis(){return now;} }
