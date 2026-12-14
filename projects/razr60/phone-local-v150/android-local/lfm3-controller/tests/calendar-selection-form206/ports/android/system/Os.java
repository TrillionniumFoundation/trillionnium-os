package android.system;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.*;
/** Read-only host syscall port. Real Unix file attributes and opened /proc/self/fd
 * identity are used; no Android process, phone path, or mutation is supplied. */
public final class Os {
    private static final Map<FileDescriptor,FileInputStream> OPEN=new IdentityHashMap<FileDescriptor,FileInputStream>();
    public static int opens,closes;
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
        if(flags!=(OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC)||mode!=0)
            throw new ErrnoException("host read-only open",OsConstants.EINVAL);
        try{
            Path p=Paths.get(path);if(Files.isSymbolicLink(p))throw new IOException("symlink");
            FileInputStream stream=new FileInputStream(path);FileDescriptor fd=stream.getFD();OPEN.put(fd,stream);opens++;return fd;
        }catch(Exception e){throw new ErrnoException("open",OsConstants.EACCES,e);}
    }
    public static StructStat fstat(FileDescriptor fd)throws ErrnoException{
        if(!OPEN.containsKey(fd))throw new ErrnoException("fstat",OsConstants.EINVAL);
        try{java.lang.reflect.Field field=FileDescriptor.class.getDeclaredField("fd");field.setAccessible(true);
            return stat(Paths.get("/proc/self/fd/"+field.getInt(fd)),false);
        }catch(ErrnoException e){throw e;}catch(Exception e){throw new ErrnoException("fstat",OsConstants.EINVAL,e);}
    }
    public static int read(FileDescriptor fd,byte[] b,int offset,int count)throws ErrnoException{
        try{if(!OPEN.containsKey(fd))throw new IOException("not open");int n=OPEN.get(fd).read(b,offset,count);return n<0?0:n;}
        catch(Exception e){throw new ErrnoException("read",OsConstants.EINVAL,e);}
    }
    public static void close(FileDescriptor fd)throws ErrnoException{
        try{FileInputStream s=OPEN.remove(fd);if(s==null)throw new IOException("not open");s.close();closes++;}
        catch(Exception e){throw new ErrnoException("close",OsConstants.EINVAL,e);}
    }
    public static int openCount(){return OPEN.size();}
}
