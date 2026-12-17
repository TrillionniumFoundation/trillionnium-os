package android.os;
/** HOST elapsed carrier, not a phone performance measurement. */
public final class SystemClock {public static long NOW;public static long elapsedRealtime(){return NOW;}public static long uptimeMillis(){return NOW;}public static long elapsedRealtimeNanos(){return NOW*1000000L;}public static void setHostElapsedRealtime(long n){NOW=n;}}
