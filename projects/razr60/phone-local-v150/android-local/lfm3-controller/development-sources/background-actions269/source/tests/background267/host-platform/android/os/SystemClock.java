package android.os;
/** HOST-only clock port. No device API is executed. */
public final class SystemClock {
    private SystemClock(){}
    public static long elapsedRealtime(){throw new UnsupportedOperationException("Android clock was not authorized in this HOST test");}
}
