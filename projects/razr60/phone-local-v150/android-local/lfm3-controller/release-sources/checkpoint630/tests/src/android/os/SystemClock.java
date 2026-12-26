package android.os;
/** HOST clock carrier only; no Android effect or production replacement. */
public final class SystemClock {
 private static long now;
 public static void setForHost(long value){now=value;}
 public static long elapsedRealtime(){return now;}
 public static long uptimeMillis(){return now;}
}
