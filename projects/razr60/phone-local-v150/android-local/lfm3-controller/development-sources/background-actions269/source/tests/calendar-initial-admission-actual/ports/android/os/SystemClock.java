package android.os;
/** Diagnostic-only host clock. Admission uses its separately passed Clock seam. */
public final class SystemClock { public static long now; public static long elapsedRealtime(){return now;} }
