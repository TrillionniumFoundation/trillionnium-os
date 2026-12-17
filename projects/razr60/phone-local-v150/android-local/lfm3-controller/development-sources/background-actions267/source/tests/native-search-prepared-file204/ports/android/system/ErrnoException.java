package android.system;
public final class ErrnoException extends Exception {
    public final int errno;
    public ErrnoException(String operation,int errno){super(operation+": HOST errno "+errno);this.errno=errno;}
    public ErrnoException(String operation,int errno,Throwable cause){super(operation+": HOST errno "+errno,cause);this.errno=errno;}
}
