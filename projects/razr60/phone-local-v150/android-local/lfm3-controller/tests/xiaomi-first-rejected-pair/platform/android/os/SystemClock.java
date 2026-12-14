package android.os;
/** Explicit host-only clock port. No Android service lifecycle is executed. */
public final class SystemClock {
    private SystemClock(){}
    public static long elapsedRealtime(){return 5000L;}
}
