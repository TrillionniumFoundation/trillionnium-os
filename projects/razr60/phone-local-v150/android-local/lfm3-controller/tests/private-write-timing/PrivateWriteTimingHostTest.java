package org.trillionnium.hepta.local;

import java.io.File;
import java.io.IOException;
import java.util.*;
import android.system.Os;
import android.os.ClockState;

/** Exact old/current IO methods; Android filesystem and clocks are explicit host ports. */
public final class PrivateWriteTimingHostTest {
    private static int cases,assertions;
    private static final List<String> names=new ArrayList<String>();
    private static void need(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static final class PathFile extends File {
        private static final long serialVersionUID=1L;
        final boolean invalid,throwsCanonical;
        PathFile(boolean invalid,boolean throwsCanonical){super("/synthetic/task/planning.json");this.invalid=invalid;this.throwsCanonical=throwsCanonical;}
        @Override public File getAbsoluteFile(){return this;}
        @Override public File getCanonicalFile()throws IOException{
            Os.canonical();
            if(throwsCanonical)throw new IOException("canonical fixture failure");
            return invalid?new File("/synthetic/foreign/planning.json"):this;
        }
    }
    private static final class Config {
        final String name;final Set<String> failures;
        int chunk=100;int zeroWrite=-1;
        boolean invalid,canonicalThrow,nullBytes,cpuFailure,wallFailure;
        Config(String name,String... failures){this.name=name;this.failures=new HashSet<String>(Arrays.asList(failures));}
    }
    private static final class Result {
        final List<String> io;final String error;final byte[] bytes;
        final Map<String,Object> trace;final int clockCalls;
        Result(Throwable failure,Map<String,Object> trace){
            io=new ArrayList<String>(Os.calls);error=failure==null?null:failure.getClass().getName()+":"+failure.getMessage();
            bytes=Os.output.toByteArray();this.trace=trace;clockCalls=ClockState.calls;
        }
    }
    private static Result execute(Config cfg,boolean current,boolean traced)throws Exception{
        Os.reset();ClockState.reset();Os.failures.addAll(cfg.failures);Os.chunk=cfg.chunk;Os.zeroWrite=cfg.zeroWrite;
        ClockState.failCpu=cfg.cpuFailure;ClockState.failWall=cfg.wallFailure;
        Throwable failure=null;MobiMindPrivateFiles.WriteTrace trace=current&&traced?MobiMindPrivateFiles.beginWriteTrace():null;
        try{
            File file=new PathFile(cfg.invalid,cfg.canonicalThrow);
            byte[] bytes=cfg.nullBytes?null:"whole original planning bytes".getBytes("UTF-8");
            if(current)MobiMindPrivateFiles.writeNew(file,bytes);else LegacyPrivateFiles.writeNew(file,bytes);
        }catch(Throwable value){failure=value;}
        finally{if(current)MobiMindPrivateFiles.finishWriteTrace(trace);}
        return new Result(failure,trace==null?null:trace.evidence());
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> stage(Map<String,Object> trace,int index){
        return ((List<Map<String,Object>>)trace.get("stages")).get(index);
    }
    private static void compare(Config cfg)throws Exception{
        Result before=execute(cfg,false,false),after=execute(cfg,true,true);
        need(before.io.equals(after.io),cfg.name+" changed IO ordering: "+before.io+" != "+after.io);
        need(Objects.equals(before.error,after.error),cfg.name+" changed primary exception: "+before.error+" != "+after.error);
        need(Arrays.equals(before.bytes,after.bytes),cfg.name+" changed original bytes");
        need(before.clockCalls==0,cfg.name+" old method used a diagnostic clock");
        need(Boolean.TRUE.equals(after.trace.get("scope_finished")),cfg.name+" trace scope leaked");
        need(Boolean.TRUE.equals(after.trace.get("write_claimed")),cfg.name+" actual write not traced");
        need(Boolean.FALSE.equals(after.trace.get("grants_authority")),cfg.name+" trace grants authority");
        need(Boolean.FALSE.equals(after.trace.get("additional_file_io")),cfg.name+" extra IO");
        if(cfg.failures.contains("file_write")&&cfg.failures.contains("file_close")){
            need("android.system.ErrnoException:file_close".equals(after.error),"original finally close must remain primary");
            need(Boolean.FALSE.equals(stage(after.trace,2).get("returned")),"write failure was lost");
            need(Boolean.FALSE.equals(stage(after.trace,4).get("returned")),"close failure was lost");
        }
        if(before.error==null){
            need(((Long)after.trace.get("requested_bytes")).longValue()==before.bytes.length,"requested bytes differ");
            need(((Long)after.trace.get("written_bytes")).longValue()==before.bytes.length,"written bytes differ");
            for(int i=0;i<8;i++)need(Boolean.TRUE.equals(stage(after.trace,i).get("returned")),"successful stage missing "+i);
            if(!cfg.cpuFailure&&!cfg.wallFailure){
                need(Long.valueOf(3000000000L).equals(stage(after.trace,3).get("elapsed_ns")),"file fsync wall interval not actual bracket");
                need(Long.valueOf(35000L).equals(stage(after.trace,3).get("thread_cpu_ns")),"file fsync thread CPU interval differs");
            }
        }
        if(cfg.cpuFailure||cfg.wallFailure)need(Boolean.TRUE.equals(after.trace.get("clock_unavailable")),"clock failure hidden");
        names.add(cfg.name);cases++;
    }
    public static void main(String[] args)throws Exception{
        compare(new Config("complete_original_io_and_durable_order"));
        Config partial=new Config("partial_writes_keep_original_bytes");partial.chunk=3;compare(partial);
        Config canonical=new Config("canonical_path_refusal_preserved");canonical.invalid=true;compare(canonical);
        Config canonicalThrow=new Config("canonical_exception_preserved");canonicalThrow.canonicalThrow=true;compare(canonicalThrow);
        compare(new Config("file_open_failure_no_close","file_open"));
        compare(new Config("file_write_failure_still_closes","file_write"));
        Config zero=new Config("zero_write_original_failure");zero.zeroWrite=1;compare(zero);
        compare(new Config("file_fsync_failure_still_closes","file_fsync"));
        compare(new Config("file_close_failure_skips_directory","file_close"));
        compare(new Config("write_and_close_original_primary","file_write","file_close"));
        compare(new Config("file_fsync_and_close_original_primary","file_fsync","file_close"));
        compare(new Config("directory_open_failure","directory_open"));
        compare(new Config("directory_fsync_failure_still_closes","directory_fsync"));
        compare(new Config("directory_close_failure","directory_close"));
        compare(new Config("directory_fsync_and_close_original_primary","directory_fsync","directory_close"));
        Config nullBytes=new Config("null_bytes_preserves_original_close");nullBytes.nullBytes=true;compare(nullBytes);
        Config cpuFailure=new Config("diagnostic_cpu_clock_failure_cannot_change_io");cpuFailure.cpuFailure=true;compare(cpuFailure);
        Config wallFailure=new Config("diagnostic_wall_clock_failure_cannot_change_io");wallFailure.wallFailure=true;compare(wallFailure);

        Result old=execute(new Config("untraced"),false,false),untraced=execute(new Config("untraced"),true,false);
        need(old.io.equals(untraced.io)&&Objects.equals(old.error,untraced.error),"untraced behavior changed");
        need(untraced.clockCalls==0&&untraced.trace==null,"untraced caller gained clock work");
        names.add("untraced_callers_no_diagnostic_clocks");cases++;

        Os.reset();ClockState.reset();final MobiMindPrivateFiles.WriteTrace parent=MobiMindPrivateFiles.beginWriteTrace();
        final Throwable[] failed={null};
        Thread child=new Thread(new Runnable(){public void run(){try{MobiMindPrivateFiles.writeNew(new PathFile(false,false),new byte[]{1,2});}catch(Throwable value){failed[0]=value;}}});
        child.start();child.join();MobiMindPrivateFiles.finishWriteTrace(parent);
        need(failed[0]==null&&!Boolean.TRUE.equals(parent.evidence().get("write_claimed")),"another thread borrowed the trace");
        need(ClockState.calls==0,"another thread inherited diagnostic clocks");
        names.add("trace_is_current_thread_only");cases++;

        Os.reset();ClockState.reset();
        MobiMindPrivateFiles.WriteTrace outer=MobiMindPrivateFiles.beginWriteTrace();
        MobiMindPrivateFiles.WriteTrace nested=MobiMindPrivateFiles.beginWriteTrace();
        need(nested==null,"nested scope replaced the original trace");
        MobiMindPrivateFiles.finishWriteTrace(nested);
        MobiMindPrivateFiles.writeNew(new PathFile(false,false),new byte[]{1});
        MobiMindPrivateFiles.finishWriteTrace(outer);
        need(Boolean.TRUE.equals(outer.evidence().get("write_claimed")),"nested refusal retired the original scope");
        MobiMindPrivateFiles.WriteTrace next=MobiMindPrivateFiles.beginWriteTrace();
        need(next!=null&&next!=outer,"finished scope was reused");MobiMindPrivateFiles.finishWriteTrace(next);
        names.add("nested_scope_does_not_replace_and_finish_clears");cases++;

        Map<String,Object> immutable=outer.evidence();
        boolean blocked=false;try{immutable.put("grants_authority",true);}catch(UnsupportedOperationException expected){blocked=true;}
        need(blocked,"diagnostic snapshot mutable");
        blocked=false;try{stage(immutable,0).put("returned",false);}catch(UnsupportedOperationException expected){blocked=true;}
        need(blocked,"diagnostic stage mutable");
        names.add("diagnostic_snapshots_are_immutable");cases++;

        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"assertions\":"+assertions+",\"android_io_synthetic\":true,\"phone_operations\":0,\"names\":\""+String.join("|",names)+"\"}");
    }
}
