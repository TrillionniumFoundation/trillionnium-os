package org.trillionnium.hepta.mobi048;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import android.system.StructTimespec;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Arrays;

/** Production Android adapter. No shell, process launch, permission changes or slot ownership. */
public final class AndroidQwen4FileOps implements Qwen4Files.Ops {
    public int actualUid(){return android.os.Process.myUid();}
    private static long nanos(StructTimespec t){Qwen4Files.need(t!=null&&t.tv_nsec>=0&&t.tv_nsec<1000000000L,"actual stat time");return Math.addExact(Math.multiplyExact(t.tv_sec,1000000000L),t.tv_nsec);}
    private static Qwen4Files.Stat stat(StructStat s){return new Qwen4Files.Stat(s.st_dev,s.st_ino,s.st_size,s.st_uid,s.st_gid,s.st_mode,s.st_nlink,nanos(s.st_mtim),nanos(s.st_ctim));}
    public Qwen4Files.Stat lstat(File f)throws Exception{
        try{return stat(Os.lstat(f.getPath()));}catch(ErrnoException e){if(e.errno==OsConstants.ENOENT)return null;throw e;}
    }
    public String[] list(File d)throws Exception{String[]v=d.list();if(v==null)throw new java.io.IOException("directory listing failed: "+d);Arrays.sort(v);return v;}
    public Qwen4Files.Read openReadNoFollow(File f)throws Exception{
        final FileDescriptor fd=Os.open(f.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
        final FileInputStream in=new FileInputStream(fd);
        return new Qwen4Files.Read(){public java.io.InputStream stream(){return in;}public void position(long p)throws Exception{in.getChannel().position(p);}
            public Qwen4Files.Stat fstat()throws Exception{return stat(Os.fstat(fd));}public void sync()throws Exception{Os.fsync(fd);}public void close()throws Exception{in.close();}};
    }
    public Qwen4Files.Write createExclusiveNoFollow(File f)throws Exception{
        final FileDescriptor fd=Os.open(f.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
        final FileOutputStream out=new FileOutputStream(fd);
        return new Qwen4Files.Write(){public java.io.OutputStream stream(){return out;}public Qwen4Files.Stat fstat()throws Exception{return stat(Os.fstat(fd));}
            public void sync()throws Exception{out.getFD().sync();}public void close()throws Exception{out.close();}};
    }
    public void mkdirExclusive(File f)throws Exception{Os.mkdir(f.getPath(),0700);}
    public void hardLinkExclusive(File source,File destination)throws Exception{Os.link(source.getPath(),destination.getPath());}
    public void unlink(File f)throws Exception{
        StructStat s=Os.lstat(f.getPath());Qwen4Files.need(OsConstants.S_ISREG(s.st_mode)&&s.st_uid==actualUid()&&s.st_nlink==1&&(s.st_mode&0022)==0,"only the verified archived regular source may be removed");
        Os.remove(f.getPath());
    }
    public void syncDirectory(File f)throws Exception{
        Qwen4Files.Stat before=stat(Os.lstat(f.getPath()));Qwen4Files.need(before.directory()&&before.uid==actualUid()&&(before.mode&0022)==0,"owned fsync directory");
        FileDescriptor fd=Os.open(f.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC|OsConstants.O_NONBLOCK,0);
        try{Qwen4Files.Stat opened=stat(Os.fstat(fd));Qwen4Files.need(opened.directory()&&before.sameFile(opened)&&before.sameFile(stat(Os.lstat(f.getPath()))),"actual opened directory identity");Os.fsync(fd);
            Qwen4Files.need(before.sameFile(stat(Os.fstat(fd)))&&before.sameFile(stat(Os.lstat(f.getPath()))),"directory changed at fsync");}
        finally{Os.close(fd);}
    }
}
