package org.trillionnium.hepta.local;

import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A private, create-only planning file. Its empty directory entry is durable
 * before sampling; only one later fsynced full content write can be read back.
 * An abandoned empty/partial file is never a planning receipt or reusable slot. */
final class NativeSearchPlanningFile implements AutoCloseable {
    private static final String[] STAGES={"parent_open","empty_file_open","empty_file_fsync",
            "directory_fsync","content_write","content_fsync","file_close","parent_close"};
    private final File path,parent;
    private final long[] started=new long[STAGES.length],completed=new long[STAGES.length];
    private final boolean[] stageFailed=new boolean[STAGES.length];
    private FileDescriptor fileFd,parentFd;
    private StructStat fileIdentity,parentIdentity,committedStat;
    private boolean prepared,attempted,closed,committed,readbackIdentityVerified,clockUnavailable;
    private long writtenBytes,writeCalls;

    private NativeSearchPlanningFile(File path){
        this.path=path;parent=path.getParentFile();
        java.util.Arrays.fill(started,-1);java.util.Arrays.fill(completed,-1);
    }
    static NativeSearchPlanningFile prepare(File path)throws Exception{
        if(path==null||path.getParentFile()==null||!path.getAbsoluteFile().equals(path.getCanonicalFile())
                ||!path.getName().matches("[0-9a-f]{32}-native-search-planning(?:-publication-replacement-1)?\\.json"))
            throw new IOException("exact canonical planning receipt path required");
        NativeSearchPlanningFile value=new NativeSearchPlanningFile(path);Throwable primary=null;
        try{
            value.begin(0);
            try{
                value.parentFd=Os.open(value.parent.getPath(),OsConstants.O_RDONLY
                        |OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
                value.parentIdentity=Os.fstat(value.parentFd);value.requireParent();
            }catch(Exception|Error failure){value.failed(0);throw failure;}
            finally{value.end(0);}
            value.begin(1);
            try{
                value.fileFd=Os.open(path.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL
                        |OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
                value.fileIdentity=Os.fstat(value.fileFd);value.requireEmpty();
            }catch(Exception|Error failure){value.failed(1);throw failure;}
            finally{value.end(1);}
            value.begin(2);
            try{Os.fsync(value.fileFd);}
            catch(Exception|Error failure){value.failed(2);throw failure;}
            finally{value.end(2);}
            value.begin(3);
            try{Os.fsync(value.parentFd);}
            catch(Exception|Error failure){value.failed(3);throw failure;}
            finally{value.end(3);}
            value.requireParent();value.requireEmpty();value.prepared=true;return value;
        }catch(Exception|Error failure){primary=failure;throw failure;}
        finally{
            if(!value.prepared){
                try{value.close();}
                catch(Exception|Error closeFailure){
                    if(primary==null)throw closeFailure;
                    if(closeFailure!=primary)primary.addSuppressed(closeFailure);
                }
            }
        }
    }
    /** No path reopen, rename, truncate, second write or directory mutation is
     * allowed here. The already durable entry must still name this same inode. */
    synchronized void writeOnce(byte[] bytes)throws Exception{
        if(!prepared||closed||attempted)throw new IOException("planning file is not an unused prepared file");
        attempted=true;Throwable primary=null;
        try{
            if(bytes==null||bytes.length<1||bytes.length>NativeSearchPlanning.MAX_BYTES)
                throw new IOException("complete bounded planning content required");
            requireParent();requireEmpty();
            begin(4);
            try{
                int at=0;while(at<bytes.length){
                    writeCalls++;int n=Os.write(fileFd,bytes,at,bytes.length-at);
                    if(n<=0||n>bytes.length-at)throw new IOException("short prepared planning write");
                    at+=n;writtenBytes+=n;
                }
            }catch(Exception|Error failure){failed(4);throw failure;}
            finally{end(4);}
            begin(5);
            try{Os.fsync(fileFd);}
            catch(Exception|Error failure){failed(5);throw failure;}
            finally{end(5);}
            StructStat actual=Os.fstat(fileFd);
            requireRegular(actual,bytes.length);
            if(!sameIdentity(fileIdentity,actual)||!sameSnapshot(actual,Os.lstat(path.getPath())))
                throw new IOException("prepared planning file identity changed during content persistence");
            requireParent();committedStat=actual;
        }catch(Exception|Error failure){primary=failure;throw failure;}
        finally{
            try{close();}
            catch(Exception|Error closeFailure){
                if(primary==null)throw closeFailure;
                if(closeFailure!=primary)primary.addSuppressed(closeFailure);
            }
        }
        committed=true;
    }
    /** This only checks the new file's custody. The caller must also compare
     * all bytes/hash with its fresh encoded A/B and parse the original clocks. */
    synchronized void requireReadback(MobiMindPrivateFiles.Read read)throws Exception{
        if(!committed||!closed||readbackIdentityVerified||read==null||!path.equals(read.path)
                ||!sameSnapshot(committedStat,read.stat)||read.bytes.length!=writtenBytes)
            throw new IOException("readback is not the once committed planning file");
        requireParentPath();read.unchangedPath();readbackIdentityVerified=true;
    }
    private void requireEmpty()throws Exception{
        StructStat actual=Os.fstat(fileFd);requireRegular(actual,0);
        if(!sameSnapshot(fileIdentity,actual)||!sameSnapshot(actual,Os.lstat(path.getPath())))
            throw new IOException("prepared empty planning file identity changed");
    }
    private void requireParentPath()throws Exception{
        if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("planning path is no longer canonical");
        StructStat actual=Os.lstat(parent.getPath());
        if(!OsConstants.S_ISDIR(actual.st_mode)||actual.st_uid!=android.os.Process.myUid()
                ||!sameIdentity(parentIdentity,actual))throw new IOException("planning parent identity changed");
    }
    private void requireParent()throws Exception{
        requireParentPath();StructStat actual=Os.fstat(parentFd);
        if(!OsConstants.S_ISDIR(actual.st_mode)||!sameIdentity(parentIdentity,actual))
            throw new IOException("opened planning parent identity changed");
    }
    private static void requireRegular(StructStat value,long size)throws IOException{
        if(value==null||!OsConstants.S_ISREG(value.st_mode)||value.st_uid!=android.os.Process.myUid()
                ||value.st_nlink!=1||(value.st_mode&0777)!=0600||value.st_size!=size)
            throw new IOException("planning file ownership/type/size/mode mismatch");
    }
    private static boolean sameIdentity(StructStat a,StructStat b){
        return a!=null&&b!=null&&a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_uid==b.st_uid
                &&a.st_gid==b.st_gid&&a.st_mode==b.st_mode;
    }
    private static boolean sameSnapshot(StructStat a,StructStat b){
        return sameIdentity(a,b)&&a.st_size==b.st_size&&a.st_nlink==b.st_nlink
                &&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime;
    }
    public synchronized void close()throws Exception{
        if(closed)return;closed=true;Throwable primary=null;
        if(fileFd!=null){
            FileDescriptor fd=fileFd;fileFd=null;begin(6);
            try{Os.close(fd);}
            catch(Exception|Error failure){failed(6);primary=failure;throw failure;}
            finally{
                end(6);
                try{closeParent();}
                catch(Exception|Error closeFailure){
                    if(primary==null)throw closeFailure;
                    if(closeFailure!=primary)primary.addSuppressed(closeFailure);
                }
            }
        }else closeParent();
    }
    private void closeParent()throws Exception{
        if(parentFd==null)return;FileDescriptor fd=parentFd;parentFd=null;begin(7);
        try{Os.close(fd);}
        catch(Exception|Error failure){failed(7);throw failure;}
        finally{end(7);}
    }
    private long clock(){
        try{return android.os.SystemClock.elapsedRealtimeNanos();}
        catch(Throwable unavailable){clockUnavailable=true;return -1;}
    }
    private void begin(int index){started[index]=clock();}
    private void end(int index){completed[index]=clock();}
    private void failed(int index){stageFailed[index]=true;}
    synchronized Map<String,Object> evidence(){
        Map<String,Object> e=new LinkedHashMap<String,Object>();
        e.put("schema","hepta.native-search-prepared-file.v1");e.put("diagnostic_only",true);e.put("grants_authority",false);
        e.put("relative_path",path.getName());e.put("directory_entry_durable",prepared);
        e.put("empty_file_is_evidence",false);e.put("one_content_write_claimed",attempted);
        e.put("content_committed",committed);e.put("content_readback_identity_verified",readbackIdentityVerified);e.put("descriptor_close_attempted",closed);
        e.put("descriptors_closed",closed&&(!stageFailed[6]&&!stageFailed[7])&&(started[6]<0||completed[6]>=started[6])
                &&(started[7]<0||completed[7]>=started[7]));
        e.put("written_bytes",writtenBytes);e.put("write_calls",writeCalls);e.put("clock_unavailable",clockUnavailable);
        e.put("clock","elapsedRealtimeNanos");e.put("unpublished_file_reusable",false);
        List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();
        for(int i=0;i<STAGES.length;i++){
            Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("stage",STAGES[i]);
            r.put("started_elapsed_ns",started[i]);r.put("completed_elapsed_ns",completed[i]);
            r.put("returned",started[i]>=0&&completed[i]>=started[i]&&!stageFailed[i]);r.put("failed",stageFailed[i]);
            r.put("elapsed_ns",started[i]>=0&&completed[i]>=started[i]?Long.valueOf(completed[i]-started[i]):null);
            rows.add(Collections.unmodifiableMap(r));
        }
        e.put("stages",Collections.unmodifiableList(rows));return Collections.unmodifiableMap(e);
    }
}
