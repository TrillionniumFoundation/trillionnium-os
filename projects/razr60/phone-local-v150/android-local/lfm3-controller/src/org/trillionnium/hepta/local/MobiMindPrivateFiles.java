package org.trillionnium.hepta.local;

import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;

/** Small, bounded private inputs and installed runtime files; model weights stay native-owned. */
final class MobiMindPrivateFiles {
    private MobiMindPrivateFiles() {}
    static boolean exists(File path)throws Exception{
        try{Os.lstat(path.getPath());return true;}
        catch(android.system.ErrnoException failure){if(failure.errno==OsConstants.ENOENT)return false;throw failure;}
    }
    static File directory(File path,boolean fresh)throws Exception{
        if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("directory must be canonical");
        if(fresh||!exists(path))Os.mkdir(path.getPath(),0700);
        StructStat st=Os.lstat(path.getPath());
        if(!OsConstants.S_ISDIR(st.st_mode)||st.st_uid!=android.os.Process.myUid())throw new IOException("directory must be app-owned");
        Os.chmod(path.getPath(),0700);return path;
    }
    static final class Read {
        final File path;final byte[] bytes;final StructStat stat;
        Read(File path,byte[] bytes,StructStat stat){this.path=path;this.bytes=bytes;this.stat=stat;}
        void unchangedPath()throws Exception{if(!same(stat,Os.lstat(path.getPath())))throw new IOException("input path changed");}
    }
    static Read read(File path,int maximum,boolean owned)throws Exception{
        if(maximum<1||!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("canonical bounded file required");
        FileDescriptor fd=Os.open(path.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
        Throwable primary=null;
        try{
            StructStat before=Os.fstat(fd);
            if(!OsConstants.S_ISREG(before.st_mode)||before.st_size<0||before.st_size>maximum
                    ||(owned&&(before.st_uid!=android.os.Process.myUid()||before.st_nlink!=1||(before.st_mode&0777)!=0600)))
                throw new IOException("file ownership/type/size/mode mismatch: "+path.getName());
            ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] buffer=new byte[65536];int n;
            while((n=Os.read(fd,buffer,0,buffer.length))>0){if(data.size()+n>maximum)throw new IOException("file grew beyond bound");data.write(buffer,0,n);}
            if(data.size()!=before.st_size||!same(before,Os.fstat(fd))||!same(before,Os.lstat(path.getPath())))throw new IOException("file changed during read");
            return new Read(path,data.toByteArray(),before);
        }catch(Exception|Error failure){primary=failure;throw failure;}
        finally{
            try{Os.close(fd);}
            catch(Exception|Error closeFailure){
                if(primary==null)throw closeFailure;
                if(closeFailure!=primary)primary.addSuppressed(closeFailure);
            }
        }
    }

    /** Optional, bounded diagnostics. No callback, file, or authority is created. */
    private static final ThreadLocal<WriteTrace> WRITE_TRACE=new ThreadLocal<WriteTrace>();
    static final class WriteTrace {
        private static final String[] NAMES={"canonical_check","file_open","file_write","file_fsync",
                "file_close","directory_open","directory_fsync","directory_close"};
        private static final class Stage {
            long start=-1,end=-1,cpuStart=-1,cpuEnd=-1;
            boolean entered,completed,failed;String failureClass;
        }
        private final Stage[] stages=new Stage[NAMES.length];
        private volatile boolean finished,unavailable;
        private boolean claimed;
        private long requestedBytes=-1,writtenBytes,writeCalls;
        private WriteTrace(){for(int i=0;i<stages.length;i++)stages[i]=new Stage();}
        // Only copied diagnostic fields use this monitor. No filesystem call,
        // wait, external callback or writeNew body is ever executed under it.
        private synchronized boolean claim(){
            if(finished||claimed)return false;claimed=true;return true;
        }
        private synchronized boolean directoryEligible(){
            return claimed&&!finished&&stages[4].completed&&!stages[4].failed&&!stages[5].entered;
        }
        private synchronized void requested(long bytes){requestedBytes=bytes;}
        private synchronized void writeCall(){writeCalls++;}
        private synchronized void wrote(long bytes){writtenBytes+=bytes;}
        private synchronized void begin(int index){
            Stage stage=stages[index];stage.entered=true;
            try{stage.start=android.os.SystemClock.elapsedRealtimeNanos();}
            catch(Throwable ignored){unavailable=true;}
            try{stage.cpuStart=android.os.Debug.threadCpuTimeNanos();}
            catch(Throwable ignored){unavailable=true;}
        }
        private synchronized void end(int index){
            Stage stage=stages[index];
            try{stage.cpuEnd=android.os.Debug.threadCpuTimeNanos();}
            catch(Throwable ignored){unavailable=true;}
            try{stage.end=android.os.SystemClock.elapsedRealtimeNanos();}
            catch(Throwable ignored){unavailable=true;}
            stage.completed=true;
        }
        private synchronized void failed(int index,Throwable failure){
            Stage stage=stages[index];stage.failed=true;
            try{stage.failureClass=failure.getClass().getName();}
            catch(Throwable ignored){unavailable=true;}
        }
        synchronized java.util.Map<String,Object> evidence(){
            java.util.Map<String,Object> out=new java.util.LinkedHashMap<String,Object>();
            out.put("schema","hepta.private-file-write-timing.v1");
            out.put("diagnostic_only",true);out.put("grants_authority",false);out.put("additional_file_io",false);
            out.put("scope_finished",finished);out.put("write_claimed",claimed);
            out.put("coherent_stage_snapshot",true);out.put("incomplete_stages_do_not_imply_success",true);
            out.put("clock_unavailable",unavailable);out.put("clock","elapsedRealtimeNanos");
            out.put("thread_cpu_clock","threadCpuTimeNanos");out.put("diagnostic_clock_overhead_included",true);
            out.put("requested_bytes",requestedBytes);out.put("written_bytes",writtenBytes);out.put("write_calls",writeCalls);
            java.util.List<java.util.Map<String,Object>> rows=new java.util.ArrayList<java.util.Map<String,Object>>();
            for(int i=0;i<stages.length;i++){
                Stage stage=stages[i];java.util.Map<String,Object> row=new java.util.LinkedHashMap<String,Object>();
                row.put("stage",NAMES[i]);row.put("entered",stage.entered);row.put("completed",stage.completed);
                row.put("returned",stage.completed&&!stage.failed);row.put("failure_class",stage.failureClass);
                row.put("started_elapsed_ns",stage.start);row.put("completed_elapsed_ns",stage.end);
                row.put("started_thread_cpu_ns",stage.cpuStart);row.put("completed_thread_cpu_ns",stage.cpuEnd);
                row.put("elapsed_ns",stage.start>=0&&stage.end>=stage.start?Long.valueOf(stage.end-stage.start):null);
                row.put("thread_cpu_ns",stage.cpuStart>=0&&stage.cpuEnd>=stage.cpuStart?Long.valueOf(stage.cpuEnd-stage.cpuStart):null);
                rows.add(java.util.Collections.unmodifiableMap(row));
            }
            out.put("stages",java.util.Collections.unmodifiableList(rows));
            return java.util.Collections.unmodifiableMap(out);
        }
    }
    static WriteTrace beginWriteTrace(){
        try{
            WriteTrace previous=WRITE_TRACE.get();if(previous!=null&&!previous.finished)return null;
            WriteTrace trace=new WriteTrace();WRITE_TRACE.set(trace);return trace;
        }catch(Throwable ignored){return null;}
    }
    static void finishWriteTrace(WriteTrace trace){
        if(trace==null)return;
        trace.finished=true;
        try{if(WRITE_TRACE.get()==trace)WRITE_TRACE.remove();}
        catch(Throwable ignored){trace.unavailable=true;}
    }
    private static WriteTrace claimWriteTrace(){
        try{
            WriteTrace trace=WRITE_TRACE.get();return trace!=null&&trace.claim()?trace:null;
        }catch(Throwable ignored){return null;}
    }
    private static WriteTrace directoryWriteTrace(){
        try{
            WriteTrace trace=WRITE_TRACE.get();
            return trace!=null&&trace.directoryEligible()?trace:null;
        }catch(Throwable ignored){return null;}
    }
    private static void writeStageBegin(WriteTrace trace,int stage){if(trace!=null)trace.begin(stage);}
    private static void writeStageEnd(WriteTrace trace,int stage){if(trace!=null)trace.end(stage);}
    private static void writeStageFailed(WriteTrace trace,int stage,Throwable failure){if(trace!=null)trace.failed(stage,failure);}

    static void writeNew(File path,byte[] bytes)throws Exception{
        WriteTrace trace=claimWriteTrace();
        writeStageBegin(trace,0);
        try{
            if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("canonical new file required");
        }catch(Exception|Error failure){writeStageFailed(trace,0,failure);throw failure;}
        finally{writeStageEnd(trace,0);}
        final FileDescriptor fd;writeStageBegin(trace,1);
        try{
            fd=Os.open(path.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL
                    |OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
        }catch(Exception|Error failure){writeStageFailed(trace,1,failure);throw failure;}
        finally{writeStageEnd(trace,1);}
        try{
            writeStageBegin(trace,2);
            try{
                if(trace!=null&&bytes!=null)trace.requested(bytes.length);
                int at=0;while(at<bytes.length){
                    if(trace!=null)trace.writeCall();
                    int n=Os.write(fd,bytes,at,bytes.length-at);
                    if(n<=0)throw new IOException("short private write");
                    at+=n;if(trace!=null)trace.wrote(n);
                }
            }catch(Exception|Error failure){writeStageFailed(trace,2,failure);throw failure;}
            finally{writeStageEnd(trace,2);}
            writeStageBegin(trace,3);
            try{Os.fsync(fd);}
            catch(Exception|Error failure){writeStageFailed(trace,3,failure);throw failure;}
            finally{writeStageEnd(trace,3);}
        }finally{
            writeStageBegin(trace,4);
            try{Os.close(fd);}
            catch(Exception|Error failure){writeStageFailed(trace,4,failure);throw failure;}
            finally{writeStageEnd(trace,4);}
        }
        syncDirectory(path.getParentFile());
    }
    static void syncDirectory(File path)throws Exception{
        WriteTrace trace=directoryWriteTrace();
        final FileDescriptor fd;writeStageBegin(trace,5);
        try{fd=Os.open(path.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);}
        catch(Exception|Error failure){writeStageFailed(trace,5,failure);throw failure;}
        finally{writeStageEnd(trace,5);}
        try{
            writeStageBegin(trace,6);
            try{Os.fsync(fd);}
            catch(Exception|Error failure){writeStageFailed(trace,6,failure);throw failure;}
            finally{writeStageEnd(trace,6);}
        }finally{
            writeStageBegin(trace,7);
            try{Os.close(fd);}
            catch(Exception|Error failure){writeStageFailed(trace,7,failure);throw failure;}
            finally{writeStageEnd(trace,7);}
        }
    }
    private static boolean same(StructStat a,StructStat b){return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_size==b.st_size
        &&a.st_uid==b.st_uid&&a.st_mode==b.st_mode&&a.st_nlink==b.st_nlink&&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime;}
}
