package android.os;
/** Explicit host clock port only; never packaged with production. */
public final class SystemClock {
    public static long elapsedRealtime(){return 5000L;}
    private SystemClock(){}
}
