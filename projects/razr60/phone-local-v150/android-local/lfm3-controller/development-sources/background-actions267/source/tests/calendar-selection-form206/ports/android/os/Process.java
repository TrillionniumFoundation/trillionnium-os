package android.os;
/** Real HOST UID only for actual HOST file ownership checks. */
public final class Process {public static int myUid(){return Integer.parseInt(System.getProperty("host.uid"));}public static int myPid(){return 0;}}
