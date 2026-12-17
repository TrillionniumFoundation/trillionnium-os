package android.system;
public class ErrnoException extends Exception {
    public final int errno;
    public ErrnoException(String fn,int n){super(fn+": errno "+n);errno=n;}
    public ErrnoException(String fn,int n,Throwable c){super(fn+": errno "+n,c);errno=n;}
}
