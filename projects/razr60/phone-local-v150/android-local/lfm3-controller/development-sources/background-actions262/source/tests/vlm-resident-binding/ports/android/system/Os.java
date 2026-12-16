package android.system;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;
/** Host-only syscall port: real Linux descriptors/attributes/fsync/exclusive
 * create. Host-owned uid/gid are mapped to the explicitly authored Android
 * application namespace 10481. This is not Android DAC/SELinux qualification. */
public final class Os {
    private static final Map<FileDescriptor,FileChannel> OPEN=new IdentityHashMap<>();
    private static final int HOST_UID=Integer.parseInt(System.getProperty("host.uid"));
    private static final int HOST_GID=Integer.parseInt(System.getProperty("host.gid"));
    public static int opens,closes,writes,syncs;
    private static StructStat stat(Path p,boolean noFollow)throws ErrnoException{
        try{
            Map<String,Object> a=Files.readAttributes(p,"unix:*",noFollow?new LinkOption[]{LinkOption.NOFOLLOW_LINKS}:new LinkOption[0]);
            int uid=((Number)a.get("uid")).intValue(),gid=((Number)a.get("gid")).intValue();
            return new StructStat(((Number)a.get("dev")).longValue(),((Number)a.get("ino")).longValue(),((Number)a.get("mode")).intValue(),
                ((Number)a.get("nlink")).longValue(),uid==HOST_UID?10481:uid,gid==HOST_GID?10481:gid,
                ((Number)a.get("size")).longValue(),((FileTime)a.get("lastModifiedTime")).toMillis(),((FileTime)a.get("ctime")).toMillis());
        }catch(NoSuchFileException e){throw new ErrnoException("stat",OsConstants.ENOENT,e);}
        catch(Exception e){throw new ErrnoException("stat",OsConstants.EACCES,e);}
    }
    public static StructStat lstat(String p)throws ErrnoException{return stat(Paths.get(p),true);}
    private static Set<PosixFilePermission> permissions(int m){
        Set<PosixFilePermission> p=EnumSet.noneOf(PosixFilePermission.class);
        PosixFilePermission[] order={PosixFilePermission.OWNER_READ,PosixFilePermission.OWNER_WRITE,PosixFilePermission.OWNER_EXECUTE,
            PosixFilePermission.GROUP_READ,PosixFilePermission.GROUP_WRITE,PosixFilePermission.GROUP_EXECUTE,
            PosixFilePermission.OTHERS_READ,PosixFilePermission.OTHERS_WRITE,PosixFilePermission.OTHERS_EXECUTE};
        for(int i=0;i<9;i++)if((m&(1<<(8-i)))!=0)p.add(order[i]);return p;
    }
    public static void mkdir(String p,int mode)throws ErrnoException{
        try{Files.createDirectory(Paths.get(p),PosixFilePermissions.asFileAttribute(permissions(mode)));}
        catch(Exception e){throw new ErrnoException("mkdir",OsConstants.EACCES,e);}
    }
    public static void chmod(String p,int mode)throws ErrnoException{
        try{Files.setPosixFilePermissions(Paths.get(p),permissions(mode));}
        catch(Exception e){throw new ErrnoException("chmod",OsConstants.EACCES,e);}
    }
    public static FileDescriptor open(String path,int flags,int mode)throws ErrnoException{
        int read=OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC;
        int write=OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC;
        if(!(flags==read&&mode==0||flags==write&&mode==0600))throw new ErrnoException("host bounded open",OsConstants.EINVAL);
        FileChannel c=null;
        try{
            Path p=Paths.get(path);if(Files.isSymbolicLink(p))throw new IOException("symlink");
            Set<OpenOption> opts=new HashSet<>();opts.add(LinkOption.NOFOLLOW_LINKS);
            if(flags==read)opts.add(StandardOpenOption.READ);else{opts.add(StandardOpenOption.WRITE);opts.add(StandardOpenOption.CREATE_NEW);}
            c=FileChannel.open(p,opts,PosixFilePermissions.asFileAttribute(permissions(mode)));
            java.lang.reflect.Field f=c.getClass().getDeclaredField("fd");f.setAccessible(true);FileDescriptor fd=(FileDescriptor)f.get(c);
            OPEN.put(fd,c);opens++;return fd;
        }catch(NoSuchFileException e){throw new ErrnoException("open",OsConstants.ENOENT,e);}
        catch(Exception e){if(c!=null)try{c.close();}catch(Exception suppressed){e.addSuppressed(suppressed);}throw new ErrnoException("open",OsConstants.EACCES,e);}
    }
    public static StructStat fstat(FileDescriptor fd)throws ErrnoException{
        if(!OPEN.containsKey(fd))throw new ErrnoException("fstat",OsConstants.EINVAL);
        try{java.lang.reflect.Field f=FileDescriptor.class.getDeclaredField("fd");f.setAccessible(true);
            return stat(Paths.get("/proc/self/fd/"+f.getInt(fd)),false);
        }catch(ErrnoException e){throw e;}catch(Exception e){throw new ErrnoException("fstat",OsConstants.EINVAL,e);}
    }
    public static int read(FileDescriptor fd,byte[] b,int offset,int count)throws ErrnoException{
        try{FileChannel c=OPEN.get(fd);if(c==null)throw new IOException("not open");int n=c.read(ByteBuffer.wrap(b,offset,count));return n<0?0:n;}
        catch(Exception e){throw new ErrnoException("read",OsConstants.EINVAL,e);}
    }
    public static int write(FileDescriptor fd,byte[] b,int offset,int count)throws ErrnoException{
        try{FileChannel c=OPEN.get(fd);if(c==null)throw new IOException("not open");writes++;return c.write(ByteBuffer.wrap(b,offset,count));}
        catch(Exception e){throw new ErrnoException("write",OsConstants.EINVAL,e);}
    }
    public static void fsync(FileDescriptor fd)throws ErrnoException{
        try{FileChannel c=OPEN.get(fd);if(c==null)throw new IOException("not open");c.force(true);syncs++;}
        catch(Exception e){throw new ErrnoException("fsync",OsConstants.EINVAL,e);}
    }
    public static void close(FileDescriptor fd)throws ErrnoException{
        try{FileChannel c=OPEN.remove(fd);if(c==null)throw new IOException("not open");c.close();closes++;}
        catch(Exception e){throw new ErrnoException("close",OsConstants.EINVAL,e);}
    }
    public static int openCount(){return OPEN.size();}
}
