package android.os;
/** Host framework clock port only; private receipt timestamps remain unchanged. */
public final class SystemClock {
    public static long now;
    public static long elapsedRealtime(){return now;}
}
