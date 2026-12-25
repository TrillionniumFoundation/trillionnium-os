package android.os;
/** Explicit HOST clock injection; never installed or compiled into the APK. */
public final class SystemClock {
    private static long nanos;
    public static synchronized long elapsedRealtime(){return nanos/1000000L;}
    public static synchronized long elapsedRealtimeNanos(){return nanos;}
    public static synchronized void setNanos(long value){if(value<0)throw new IllegalArgumentException();nanos=value;}
    public static synchronized void advanceNanos(long value){if(value<0)throw new IllegalArgumentException();nanos+=value;}
    public static synchronized void advanceTo(long value){if(value<nanos)throw new IllegalArgumentException("HOST clock may not go backward");nanos=value;}
}
