package android.os;
/** Explicit host Android-identity namespace; real JVM PID and /proc start/boot.
 * This cannot establish actual Android application credentials. */
public final class Process {
    public static int myUid(){return 10481;}
    public static int myPid(){return Math.toIntExact(java.lang.ProcessHandle.current().pid());}
    public static boolean isApplicationUid(int uid){return uid>=10000&&uid%100000>=10000;}
}
