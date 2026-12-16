package android.system;
import java.io.FileDescriptor;
/** Host-only Android ABI shim backed by actual Linux syscalls, not file mocks. */
public final class Os {
    static {System.load(System.getProperty("hepta.fixture.posix"));}
    public static native int fixtureUid();
    public static native StructStat lstat(String path)throws ErrnoException;
    public static native StructStat fstat(FileDescriptor fd)throws ErrnoException;
    public static native void mkdir(String path,int mode)throws ErrnoException;
    public static native void chmod(String path,int mode)throws ErrnoException;
    public static native FileDescriptor open(String path,int flags,int mode)throws ErrnoException;
    public static native int read(FileDescriptor fd,byte[] bytes,int offset,int length)throws ErrnoException;
    public static native int write(FileDescriptor fd,byte[] bytes,int offset,int length)throws ErrnoException;
    public static native void fsync(FileDescriptor fd)throws ErrnoException;
    public static native void close(FileDescriptor fd)throws ErrnoException;
}
