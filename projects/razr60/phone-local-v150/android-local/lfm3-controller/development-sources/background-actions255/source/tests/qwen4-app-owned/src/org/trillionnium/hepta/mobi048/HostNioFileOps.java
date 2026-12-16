package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.FileTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;

/** Host-only real-byte fixture adapter. Android production uses actual Os.fstat instead. */
class HostNioFileOps implements Qwen4Files.Ops {
    public int actualUid(){try{return ((Number)Files.getAttribute(new File("/proc/self").toPath(),"unix:uid")).intValue();}catch(Exception e){throw new IllegalStateException(e);}}
    public Qwen4Files.Stat lstat(File f)throws Exception{
        try{Map<String,Object>m=Files.readAttributes(f.toPath(),"unix:*",LinkOption.NOFOLLOW_LINKS);
            return new Qwen4Files.Stat(n(m,"dev"),n(m,"ino"),n(m,"size"),n(m,"uid"),n(m,"gid"),n(m,"mode"),n(m,"nlink"),
                ((FileTime)m.get("lastModifiedTime")).to(java.util.concurrent.TimeUnit.NANOSECONDS),((FileTime)m.get("ctime")).to(java.util.concurrent.TimeUnit.NANOSECONDS));
        }catch(NoSuchFileException e){return null;}
    }
    static long n(Map<String,Object>m,String k){return ((Number)m.get(k)).longValue();}
    public String[]list(File d)throws Exception{String[]a=d.list();if(a==null)throw new java.io.IOException("listing failed");Arrays.sort(a);return a;}
    Qwen4Files.Stat openedStat(File f,FileChannel c,Qwen4Files.Stat original)throws Exception{
        Qwen4Files.Stat s=lstat(f);Qwen4Files.need(original.sameFile(s)&&s.size==c.size(),"host opened path/channel identity differs");return s;
    }
    public Qwen4Files.Read openReadNoFollow(File f)throws Exception{
        final Qwen4Files.Stat before=lstat(f);final FileChannel c=FileChannel.open(f.toPath(),StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS);
        try{Qwen4Files.need(before.stable(lstat(f)),"host open race");}catch(Exception e){c.close();throw e;}
        final InputStream in=Channels.newInputStream(c);
        return new Qwen4Files.Read(){public InputStream stream(){return in;}public void position(long p)throws Exception{c.position(p);}
            public Qwen4Files.Stat fstat()throws Exception{return openedStat(f,c,before);}public void sync()throws Exception{c.force(true);}public void close()throws Exception{c.close();}};
    }
    public Qwen4Files.Write createExclusiveNoFollow(File f)throws Exception{
        final FileChannel c=FileChannel.open(f.toPath(),new HashSet<java.nio.file.OpenOption>(Arrays.asList(StandardOpenOption.WRITE,StandardOpenOption.CREATE_NEW,LinkOption.NOFOLLOW_LINKS)),PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        final Qwen4Files.Stat before=lstat(f);final OutputStream out=Channels.newOutputStream(c);
        return new Qwen4Files.Write(){public OutputStream stream(){return out;}public Qwen4Files.Stat fstat()throws Exception{return openedStat(f,c,before);}
            public void sync()throws Exception{c.force(true);}public void close()throws Exception{c.close();}};
    }
    public void mkdirExclusive(File d)throws Exception{Files.createDirectory(d.toPath(),PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));}
    public void hardLinkExclusive(File source,File destination)throws Exception{Files.createLink(destination.toPath(),source.toPath());}
    public void unlink(File f)throws Exception{Qwen4Files.Stat s=lstat(f);Qwen4Files.need(s!=null&&s.regular()&&s.uid==actualUid()&&s.nlink==1&&(s.mode&0022)==0,"known archived regular source only");Files.delete(f.toPath());}
    public void syncDirectory(File d)throws Exception{try(FileChannel c=FileChannel.open(d.toPath(),StandardOpenOption.READ)){c.force(true);}}
}
