package android.system;

import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;

/** HOST syscall carrier: real create-new/nofollow files, /proc fd stat and
 * FileChannel.force. Only selected elapsed costs/failures are injected; this
 * is not an Android filesystem or a device performance measurement. */
public final class Os {
    private static final class Handle {
        final FileChannel channel;final boolean directory;final int number;
        Handle(FileChannel c,boolean d,int n){channel=c;directory=d;number=n;}
    }
    private static final Map<FileDescriptor,Handle> OPEN=new IdentityHashMap<FileDescriptor,Handle>();
    public static final List<String> events=new ArrayList<String>();
    public static long directoryDelayNanos,fileDelayNanos,totalWritten;
    public static boolean failDirectorySync,failContentSync,failCloseAfterRealClose;
    public static int writeLimit=Integer.MAX_VALUE,zeroAfterBytes=-1;
    public static void reset(){
        if(!OPEN.isEmpty())throw new IllegalStateException("HOST descriptors leaked");
        directoryDelayNanos=fileDelayNanos=totalWritten=0;failDirectorySync=failContentSync=failCloseAfterRealClose=false;
        writeLimit=Integer.MAX_VALUE;zeroAfterBytes=-1;events.clear();
    }
    private static StructStat stat(Path p,boolean noFollow)throws ErrnoException{
        try{
            Map<String,Object> a=Files.readAttributes(p,"unix:*",noFollow?new LinkOption[]{LinkOption.NOFOLLOW_LINKS}:new LinkOption[0]);
            return new StructStat(((Number)a.get("dev")).longValue(),((Number)a.get("ino")).longValue(),((Number)a.get("mode")).intValue(),
                ((Number)a.get("nlink")).longValue(),((Number)a.get("uid")).intValue(),((Number)a.get("gid")).intValue(),
                ((Number)a.get("size")).longValue(),((FileTime)a.get("lastModifiedTime")).toMillis(),((FileTime)a.get("ctime")).toMillis());
        }catch(NoSuchFileException e){throw new ErrnoException("stat",OsConstants.ENOENT,e);}
        catch(Exception e){throw new ErrnoException("stat",OsConstants.EACCES,e);}
    }
    public static StructStat lstat(String path)throws ErrnoException{return stat(Paths.get(path),true);}
    public static FileDescriptor open(String path,int flags,int mode)throws ErrnoException{
        FileChannel channel=null;
        try{
            int known=OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL|OsConstants.O_DIRECTORY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC;
            if((flags&~known)!=0||(flags&OsConstants.O_NOFOLLOW)==0)throw new IOException("unsupported HOST flags");
            boolean writing=(flags&OsConstants.O_WRONLY)!=0,create=(flags&OsConstants.O_CREAT)!=0;
            if(create!=((flags&OsConstants.O_EXCL)!=0)||create&&!writing||create&&mode!=0600||!create&&mode!=0)
                throw new IOException("only create-new owner-only or nofollow read/open allowed");
            Path p=Paths.get(path);if(Files.isSymbolicLink(p))throw new IOException("nofollow symlink");
            Set<OpenOption> options=new HashSet<OpenOption>();options.add(LinkOption.NOFOLLOW_LINKS);
            options.add(writing?StandardOpenOption.WRITE:StandardOpenOption.READ);
            if(create)options.add(StandardOpenOption.CREATE_NEW);
            channel=create?FileChannel.open(p,options,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))):FileChannel.open(p,options);
            java.lang.reflect.Field f=channel.getClass().getDeclaredField("fd");f.setAccessible(true);FileDescriptor fd=(FileDescriptor)f.get(channel);
            java.lang.reflect.Field n=FileDescriptor.class.getDeclaredField("fd");n.setAccessible(true);int number=n.getInt(fd);
            boolean directory=OsConstants.S_ISDIR(stat(Paths.get("/proc/self/fd/"+number),false).st_mode);
            if((flags&OsConstants.O_DIRECTORY)!=0&&!directory)throw new IOException("directory fd required");
            OPEN.put(fd,new Handle(channel,directory,number));events.add("open:"+(directory?"directory":create?"new_file":"read_file"));return fd;
        }catch(Exception e){
            if(channel!=null)try{channel.close();}catch(IOException ignored){}
            throw new ErrnoException("open",e instanceof FileAlreadyExistsException?OsConstants.EEXIST:OsConstants.EACCES,e);
        }
    }
    private static Handle handle(FileDescriptor fd)throws ErrnoException{
        Handle h=OPEN.get(fd);if(h==null)throw new ErrnoException("closed fd",OsConstants.EINVAL);return h;
    }
    public static StructStat fstat(FileDescriptor fd)throws ErrnoException{return stat(Paths.get("/proc/self/fd/"+handle(fd).number),false);}
    public static int read(FileDescriptor fd,byte[] b,int offset,int count)throws ErrnoException{
        try{int n=handle(fd).channel.read(ByteBuffer.wrap(b,offset,count));events.add("read:file");return n<0?0:n;}
        catch(Exception e){throw new ErrnoException("read",OsConstants.EIO,e);}
    }
    public static int write(FileDescriptor fd,byte[] b,int offset,int count)throws ErrnoException{
        try{
            if(zeroAfterBytes>=0&&totalWritten>=zeroAfterBytes)return 0;
            int limit=Math.min(count,writeLimit);if(zeroAfterBytes>=0)limit=(int)Math.min(limit,zeroAfterBytes-totalWritten);
            int n=handle(fd).channel.write(ByteBuffer.wrap(b,offset,limit));totalWritten+=n;events.add("write:file");return n;
        }catch(Exception e){throw new ErrnoException("write",OsConstants.EIO,e);}
    }
    public static void fsync(FileDescriptor fd)throws ErrnoException{
        Handle h=handle(fd);boolean empty=!h.directory&&fstat(fd).st_size==0;
        events.add("fsync:"+(h.directory?"directory":empty?"empty_file":"content"));
        if(h.directory&&failDirectorySync||!h.directory&&!empty&&failContentSync)throw new ErrnoException("injected fsync",OsConstants.EIO);
        try{h.channel.force(true);}catch(IOException e){throw new ErrnoException("fsync",OsConstants.EIO,e);}
        android.os.SystemClock.advanceNanos(h.directory?directoryDelayNanos:empty?0:fileDelayNanos);
    }
    public static void close(FileDescriptor fd)throws ErrnoException{
        Handle h=OPEN.remove(fd);if(h==null)throw new ErrnoException("close",OsConstants.EINVAL);
        try{h.channel.close();events.add("close:"+(h.directory?"directory":"file"));}
        catch(IOException e){throw new ErrnoException("close",OsConstants.EIO,e);}
        if(failCloseAfterRealClose)throw new ErrnoException("injected after real close",OsConstants.EIO);
    }
    public static int openCount(){return OPEN.size();}
}
