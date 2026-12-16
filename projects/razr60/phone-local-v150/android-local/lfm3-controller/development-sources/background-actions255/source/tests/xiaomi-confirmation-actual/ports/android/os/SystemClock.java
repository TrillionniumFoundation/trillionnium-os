package android.os;
/** HOST-AUTHORED elapsed-clock IO port; no device clock or wait. */
public final class SystemClock {public static long NOW;public static long elapsedRealtime(){return NOW;}public static long uptimeMillis(){return NOW;}}
