package android.os;
/** Host UID is used solely for real host temp-file ownership checks. */
public final class Process {
    public static int myUid(){return Integer.parseInt(System.getProperty("host.uid"));}
    public static int myPid(){return 0;}
}
