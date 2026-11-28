package hepta.host;

import java.io.FileDescriptor;
import java.io.IOException;

/** Test-only JNI bridge to actual Linux pipe2/fstat/fcntl; never packaged in APK. */
public final class NativePipe {
    private NativePipe() {}
    static {System.load(System.getProperty("hepta.host.pipe.library"));}
    public static native int[] create()throws IOException;
    public static native FileDescriptor descriptor(int fd)throws IOException;
    public static native int number(FileDescriptor fd)throws IOException;
    public static native long[] stat(FileDescriptor fd)throws IOException;
    public static native int fcntl(FileDescriptor fd,int command,int arg)throws IOException;
    public static native void close(FileDescriptor fd)throws IOException;
    public static native boolean open(int fd);
    public static native int pid();
}
