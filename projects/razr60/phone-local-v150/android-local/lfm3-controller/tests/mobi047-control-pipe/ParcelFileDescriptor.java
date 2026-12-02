package android.os;

import hepta.host.NativePipe;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;

/** Host API surrogate with real Linux anonymous pipes. Android UID is a separate explicit test port. */
public final class ParcelFileDescriptor implements java.io.Closeable {
    public static int[] lastPair;
    private final FileDescriptor descriptor;
    private boolean closed;
    private ParcelFileDescriptor(int number)throws IOException{descriptor=NativePipe.descriptor(number);}
    public static ParcelFileDescriptor[] createPipe()throws IOException{
        int[] pair=NativePipe.create();lastPair=pair;
        return new ParcelFileDescriptor[]{new ParcelFileDescriptor(pair[0]),new ParcelFileDescriptor(pair[1])};
    }
    public FileDescriptor getFileDescriptor(){return descriptor;}
    public int getFd(){try{return NativePipe.number(descriptor);}catch(IOException failure){throw new IllegalStateException(failure);}}
    public void close()throws IOException{if(!closed){closed=true;NativePipe.close(descriptor);}}
    public static final class AutoCloseInputStream extends FileInputStream {
        private final ParcelFileDescriptor owner;
        public AutoCloseInputStream(ParcelFileDescriptor owner){super(owner.descriptor);this.owner=owner;}
        @Override public void close()throws IOException{try{super.close();}finally{owner.close();}}
    }
}
