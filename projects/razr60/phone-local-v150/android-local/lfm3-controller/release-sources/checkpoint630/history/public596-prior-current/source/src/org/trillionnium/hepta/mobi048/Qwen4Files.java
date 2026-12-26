package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/** Real byte IO algorithms. Android supplies Os O_NOFOLLOW/fstat/O_EXCL; no process or slot API. */
public final class Qwen4Files {
    public static final String APP_FILES="/data/user/0/org.trillionnium.hepta.local/files";
    public static final String BUNDLE_RELATIVE="mobi048-qwen4-model/qwen4-text-v048-r1";
    public interface Guard { void check(String stage)throws Exception; }
    public interface Ops {
        int actualUid();
        /** Null only for an actual ENOENT; all other errors propagate. */
        Stat lstat(File file)throws Exception;
        String[] list(File directory)throws Exception;
        Read openReadNoFollow(File file)throws Exception;
        Write createExclusiveNoFollow(File file)throws Exception;
        void mkdirExclusive(File directory)throws Exception;
        void hardLinkExclusive(File source,File destination)throws Exception;
        void unlink(File file)throws Exception;
        void syncDirectory(File directory)throws Exception;
    }
    public interface Read extends AutoCloseable {
        InputStream stream();
        void position(long offset)throws Exception;
        Stat fstat()throws Exception;
        void sync()throws Exception;
        void close()throws Exception;
    }
    public interface Write extends AutoCloseable {
        OutputStream stream();
        Stat fstat()throws Exception;
        void sync()throws Exception;
        void close()throws Exception;
    }
    public static final class Stat {
        public final long dev,ino,size,uid,gid,mode,nlink,mtime,ctime;
        public Stat(long d,long i,long z,long u,long g,long m,long n,long mt,long ct){
            dev=d;ino=i;size=z;uid=u;gid=g;mode=m;nlink=n;mtime=mt;ctime=ct;
        }
        public boolean regular(){return (mode&0170000)==0100000;}
        public boolean directory(){return (mode&0170000)==0040000;}
        public boolean sameFile(Stat b){return b!=null&&dev==b.dev&&ino==b.ino&&uid==b.uid&&gid==b.gid&&mode==b.mode;}
        public boolean stable(Stat b){return sameFile(b)&&size==b.size&&nlink==b.nlink&&mtime==b.mtime&&ctime==b.ctime;}
        public Map<String,Object> record(){return map("dev",dev,"ino",ino,"size",size,"uid",uid,"gid",gid,"mode",mode,"nlink",nlink,"mtime",mtime,"ctime",ctime);}
    }
    public static final class Pin {
        public final String path,sha;public final long bytes;
        Pin(String p,long b,String s){need(p!=null&&b>0&&s!=null&&s.matches("[0-9a-f]{64}"),"payload pin");path=p;bytes=b;sha=s;}
    }
    public static final class Snapshot {
        public final File file;public final Stat stat;public final String sha;public final byte[] data;
        Snapshot(File p,Stat s,String h,byte[]b){file=p;stat=s;sha=h;data=b==null?null:b.clone();}
        public Map<String,Object> record(){return map("path",file.getPath(),"bytes",stat.size,"sha256",sha,"stat",stat.record());}
    }
    public static final class Appender implements AutoCloseable {
        private final Scope scope;private final File file;private final Guard guard;private final Write out;private final Stat identity;private final long limit;
        private long count;private boolean closed;
        public Appender(Scope s,File p,long maximum,Guard g)throws Exception{
            need(maximum>0&&maximum<=16L*1024*1024&&g!=null,"bounded appender");scope=s;file=p;guard=g;limit=maximum;
            g.check("appender-create");s.parents(p);need(s.ops.lstat(p)==null,"appender already exists");Write opened=s.ops.createExclusiveNoFollow(p);
            try{Stat stat=opened.fstat();need(stat.regular()&&stat.uid==s.uid&&stat.nlink==1&&(stat.mode&0077)==0&&stat.size==0,"private create-only appender");identity=stat;out=opened;s.ops.syncDirectory(p.getParentFile());}
            catch(Exception ex){try{opened.close();}catch(Exception close){ex.addSuppressed(close);}throw ex;}
        }
        public synchronized void append(byte[]data)throws Exception{
            need(!closed&&data!=null&&count+data.length<=limit,"appender closed or byte limit");guard.check("appender-write");check();
            out.stream().write(data);out.stream().flush();count+=data.length;check();
        }
        private void check()throws Exception{Stat fd=out.fstat(),path=scope.ops.lstat(file);need(identity.sameFile(fd)&&fd.stable(path)&&fd.nlink==1&&fd.size==count,"owned append file identity/length changed");}
        public synchronized void sync()throws Exception{need(!closed,"appender closed");check();out.sync();scope.ops.syncDirectory(file.getParentFile());check();}
        public synchronized void close()throws Exception{if(closed)return;try{sync();}finally{closed=true;out.close();}}
    }
    public static final class Scope {
        public final Ops ops;public final File files,bundle;public final int uid;
        private final String bundleRelative;
        private final boolean production;
        private Scope(Ops o,File f,boolean actual)throws Exception{this(o,f,actual,BUNDLE_RELATIVE);}
        private Scope(Ops o,File f,boolean actual,String bundleRelative)throws Exception{
            need(BUNDLE_RELATIVE.equals(bundleRelative)||Qwen4CompactV2Pins.BUNDLE_RELATIVE.equals(bundleRelative),"closed Qwen4 bundle namespace");
            this.bundleRelative=bundleRelative;
            need(o!=null,"actual filesystem adapter required");ops=o;uid=o.actualUid();files=canonical(f);production=actual;
            if(actual)need(uid==10481&&files.equals(new File(APP_FILES).getCanonicalFile()),"actual App UID10481 and exact canonical files root required");
            dir(files,false);bundle=path(bundleRelative);
        }
        public static Scope production(Ops ops)throws Exception{return new Scope(ops,new File(APP_FILES).getCanonicalFile(),true);}
        /** Package-private host fixture constructor; the public production entry has no path/UID override. */
        static Scope fixture(Ops ops,File root)throws Exception{return new Scope(ops,root,false);}
        public boolean isProduction(){return production;}
        public boolean isCompactV2(){return Qwen4CompactV2Pins.BUNDLE_RELATIVE.equals(bundleRelative);}
        public static Scope productionCompactV2(Ops ops)throws Exception{return new Scope(ops,new File(APP_FILES).getCanonicalFile(),true,Qwen4CompactV2Pins.BUNDLE_RELATIVE);}
        static Scope fixtureCompactV2(Ops ops,File root)throws Exception{return new Scope(ops,root,false,Qwen4CompactV2Pins.BUNDLE_RELATIVE);}
        public File path(String relative)throws Exception{
            need(relative!=null&&!relative.isEmpty()&&!relative.startsWith("/")&&!relative.endsWith("/"),"relative scoped path");
            for(String part:relative.split("/",-1))need(part.matches("[A-Za-z0-9_.-]+")&&!part.equals(".")&&!part.equals(".."),"relative path component");
            File p=new File(files,relative);need(p.getPath().equals(p.getCanonicalPath())&&p.getPath().startsWith(files.getPath()+"/"),"canonical scoped path");return p;
        }
        public File session(String nonce)throws Exception{need(!isCompactV2(),"legacy 048 session is not a 054 runtime");nonce(nonce);return path("mobi048-qwen4-app-owned/"+nonce);}
        public void parents(File file)throws Exception{
            canonical(file);need(file.getPath().startsWith(files.getPath()+"/"),"path outside App scope");
            File p=file.getParentFile();while(p!=null&&!p.equals(files)){dir(p,true);p=p.getParentFile();}need(p!=null,"App root ancestor");dir(files,false);
        }
        public void dir(File p,boolean privateDirectory)throws Exception{
            canonical(p);Stat s=ops.lstat(p);need(s!=null&&s.directory()&&s.uid==uid&&(s.mode&0022)==0,"owned directory: "+p);
            if(privateDirectory)need((s.mode&0077)==0,"private directory: "+p);
        }
        public Stat owned(File p,boolean immutable,long links)throws Exception{
            parents(p);Stat s=ops.lstat(p);need(s!=null&&s.regular()&&s.uid==uid&&s.nlink==links&&(s.mode&0022)==0,"owned regular file: "+p);
            if(immutable)need((s.mode&0222)==0,"immutable payload required: "+p);return s;
        }
        public boolean absent(File p)throws Exception{parents(p);return ops.lstat(p)==null;}
        public void makeDirectory(File p)throws Exception{
            parents(p);need(ops.lstat(p)==null,"new directory already exists: "+p);ops.mkdirExclusive(p);dir(p,true);ops.syncDirectory(p.getParentFile());
        }
    }
    static File canonical(File p)throws Exception{need(p!=null&&p.isAbsolute()&&p.getPath().equals(p.getCanonicalPath()),"canonical absolute file");return p;}
    static void need(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    static void nonce(String s){need(s!=null&&s.matches("[0-9a-f]{32}"),"actual request nonce");}
    static Map<String,Object> map(Object...a){Map<String,Object>m=new LinkedHashMap<String,Object>();for(int i=0;i<a.length;i+=2)m.put((String)a[i],a[i+1]);return m;}
    static byte[] json(Map<String,Object>v){return (StrictJson.write(v)+"\n").getBytes(StandardCharsets.UTF_8);}
    static String utf8(byte[]b)throws Exception{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString();}
    static String hex(byte[]b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return s.toString();}
    static String sha(byte[]b)throws Exception{return hex(MessageDigest.getInstance("SHA-256").digest(b));}
    static long integer(Object o,String what){need(o instanceof Number,"integer "+what);try{return new java.math.BigDecimal(o.toString()).longValueExact();}catch(Exception ex){throw new IllegalStateException("integer "+what,ex);}}
    static String string(Map<String,Object>m,String k){Object v=m.get(k);need(v instanceof String,"string "+k);return (String)v;}

    public static Snapshot read(Scope s,File p,int limit,Guard guard)throws Exception{return readWithLinks(s,p,limit,guard,1);}
    static Snapshot readWithLinks(Scope s,File p,int limit,Guard guard,long links)throws Exception{
        need(limit>=0&&limit<=16*1024*1024&&guard!=null,"bounded actual read");guard.check("read-before");Stat before=s.owned(p,false,links);
        need(before.size>=0&&before.size<=limit,"bounded file: "+p);
        byte[]data;
        try(Read in=s.ops.openReadNoFollow(p);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
            need(before.stable(in.fstat()),"opened different file");byte[]buf=new byte[65536];int n;
            while((n=in.stream().read(buf))!=-1){need(n>0&&out.size()+n<=limit,"bounded file grew");out.write(buf,0,n);guard.check("read-chunk");}
            data=out.toByteArray();need(data.length==before.size&&before.stable(in.fstat())&&before.stable(s.ops.lstat(p)),"file changed while reading");
        }
        s.parents(p);guard.check("read-after");return new Snapshot(p,before,sha(data),data);
    }
    public static Snapshot writeNew(Scope s,File p,byte[]data,Guard guard)throws Exception{
        need(data!=null&&data.length<=16*1024*1024&&guard!=null,"bounded new bytes");guard.check("write-before");s.parents(p);need(s.ops.lstat(p)==null,"new file already exists: "+p);
        try(Write out=s.ops.createExclusiveNoFollow(p)){
            Stat a=out.fstat();need(a.regular()&&a.uid==s.uid&&a.nlink==1&&(a.mode&0077)==0&&a.size==0,"create-only private file");
            for(int at=0;at<data.length;at+=65536){guard.check("write-chunk");out.stream().write(data,at,Math.min(65536,data.length-at));}
            out.stream().flush();out.sync();need(out.fstat().size==data.length,"written size");
        }
        s.ops.syncDirectory(p.getParentFile());Snapshot result=read(s,p,data.length,guard);need(result.sha.equals(sha(data)),"new bytes changed");return result;
    }
    /** Preserve bounded metadata verbatim without removing or replacing its original. */
    static Snapshot preserveCopyExact(Scope s,Snapshot expected,File destination,Guard guard)throws Exception{
        need(expected!=null&&expected.data!=null&&expected.stat.size<=8L*1024*1024,"bounded metadata preservation");
        Snapshot before=read(s,expected.file,Math.toIntExact(expected.stat.size),guard);
        need(expected.stat.stable(before.stat)&&expected.sha.equals(before.sha),"metadata preservation source changed");
        Snapshot copy=writeNew(s,destination,before.data,guard);
        Snapshot source=read(s,expected.file,Math.toIntExact(expected.stat.size),guard);
        Snapshot durable=read(s,destination,Math.toIntExact(expected.stat.size),guard);
        need(expected.stat.stable(source.stat)&&expected.sha.equals(source.sha)
            &&copy.stat.stable(durable.stat)&&expected.sha.equals(durable.sha)
            &&expected.stat.size==durable.stat.size,"metadata preservation readback differs");
        guard.check("metadata-preservation-complete");return durable;
    }
    /** Small metadata only: no-overwrite copy, fsync, full verification, then remove the exact known source.
     * Unlike a hard-link archive this never leaves a two-link private input after an interruption.
     * A failed copy is preserved; callers must use a fresh transaction and never overwrite it.
     */
    static Snapshot archiveCopyExact(Scope s,Snapshot expected,File destination,Guard guard)throws Exception{
        need(expected!=null&&expected.data!=null&&expected.stat.size<=8L*1024*1024,"bounded metadata archive");
        Snapshot before=read(s,expected.file,Math.toIntExact(expected.stat.size),guard);
        need(expected.stat.stable(before.stat)&&expected.sha.equals(before.sha),"metadata archive source changed");
        Snapshot copy=writeNew(s,destination,before.data,guard);
        need(copy.sha.equals(expected.sha)&&copy.stat.size==expected.stat.size,"metadata archive copy differs");
        Snapshot source=read(s,expected.file,Math.toIntExact(expected.stat.size),guard);
        Snapshot durable=read(s,destination,Math.toIntExact(expected.stat.size),guard);
        need(expected.stat.stable(source.stat)&&expected.sha.equals(source.sha)
            &&copy.stat.stable(durable.stat)&&expected.sha.equals(durable.sha),"metadata archive changed before removal");
        guard.check("copy-archive-before-unlink-known-source");
        need(source.stat.stable(s.ops.lstat(expected.file))&&durable.stat.stable(s.ops.lstat(destination)),"metadata identity changed at removal");
        s.ops.unlink(expected.file);s.ops.syncDirectory(expected.file.getParentFile());
        need(s.ops.lstat(expected.file)==null,"known metadata source remains");
        Snapshot result=read(s,destination,Math.toIntExact(expected.stat.size),guard);
        need(durable.stat.stable(result.stat)&&expected.sha.equals(result.sha),"metadata archive changed after removal");
        return result;
    }
    private Qwen4Files(){}
}
