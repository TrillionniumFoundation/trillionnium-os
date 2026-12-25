package android.os;
import java.io.*;import java.util.*;
public final class ParcelFileDescriptor implements Closeable {
 private static final Map<FileDescriptor,OutputStream> WRITERS=Collections.synchronizedMap(new IdentityHashMap<FileDescriptor,OutputStream>());
 private final FileDescriptor fd=new FileDescriptor(); private InputStream input;private OutputStream output;
 private ParcelFileDescriptor(InputStream i,OutputStream o){input=i;output=o;if(o!=null)WRITERS.put(fd,o);}
 public static ParcelFileDescriptor[] createPipe()throws IOException {PipedInputStream i=new PipedInputStream(65536);PipedOutputStream o=new PipedOutputStream(i);return new ParcelFileDescriptor[]{new ParcelFileDescriptor(i,null),new ParcelFileDescriptor(null,o)};}
 public FileDescriptor getFileDescriptor(){return fd;}
 public void close()throws IOException {if(output!=null){WRITERS.remove(fd);output.close();}if(input!=null)input.close();}
 public static void write(FileDescriptor fd,byte[] value)throws IOException{OutputStream o=WRITERS.get(fd);if(o==null)throw new IOException("synthetic descriptor not owned");o.write(value);o.flush();}
 public static final class AutoCloseInputStream extends InputStream {private final ParcelFileDescriptor p;public AutoCloseInputStream(ParcelFileDescriptor p){this.p=p;}public int read()throws IOException{return p.input.read();}public int read(byte[] b)throws IOException{return p.input.read(b);}public int read(byte[] b,int o,int n)throws IOException{return p.input.read(b,o,n);}public void close()throws IOException{p.close();}}
}
