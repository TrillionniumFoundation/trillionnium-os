package android.system;
/** Explicit host port; the APK is compiled against Android's actual public class. */
public final class ErrnoException extends Exception {
    private static final long serialVersionUID=1L;
    public final int errno;
    public ErrnoException(String functionName,int errno){super(functionName);this.errno=errno;}
}

