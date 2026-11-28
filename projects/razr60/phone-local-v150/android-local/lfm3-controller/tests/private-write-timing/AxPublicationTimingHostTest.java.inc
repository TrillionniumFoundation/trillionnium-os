package org.trillionnium.hepta.local;
import java.io.File;
import java.io.IOException;
import java.util.*;
import android.os.SystemClock;
import android.os.ClockState;
import android.system.Os;

/** The exact nested production timing class; only Android IO/clocks are ports. */
public final class AxPublicationTimingHostTest {
// ACTUAL_NATIVE_AX_PUBLICATION_DIAGNOSTIC
    private static int assertions,cases;
    private static void need(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static final class PathFile extends File {
        private static final long serialVersionUID=1L;
        PathFile(){super("/synthetic/task/native-ax.json");}
        @Override public File getAbsoluteFile(){return this;}
        @Override public File getCanonicalFile()throws IOException{Os.canonical();return this;}
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> row(Map<String,Object> value,int index){
        return ((List<Map<String,Object>>)value.get("stages")).get(index);
    }
    private static String failure(Throwable e){return e==null?null:e.getClass().getName()+":"+e.getMessage();}
    private static Throwable plainWrite(String... failures){
        Os.reset();ClockState.reset();Os.failures.addAll(Arrays.asList(failures));
        try{MobiMindPrivateFiles.writeNew(new PathFile(),new byte[]{1,2,3});return null;}
        catch(Throwable e){return e;}
    }
    private static void compare(String... failures){
        Throwable original=plainWrite(failures);List<String> calls=new ArrayList<String>(Os.calls);byte[] bytes=Os.output.toByteArray();
        Os.reset();ClockState.reset();Os.failures.addAll(Arrays.asList(failures));
        NativeAxPublicationDiagnostic d=new NativeAxPublicationDiagnostic();
        NativeAxPublicationDiagnostic.Timing t=d.begin("0123456789abcdef0123456789abcdef",3);
        Throwable actual=null;NativeAxPublicationDiagnostic.beginWrite(t);
        Map<String,Object> before=d.snapshot();
        need(Boolean.FALSE.equals(before.get("body_finished")),"inflight body called finished");
        need(before.get("file_io_timing")==null,"mutable inflight WriteTrace was exposed");
        try{MobiMindPrivateFiles.writeNew(new PathFile(),new byte[]{1,2,3});}
        catch(Throwable e){actual=e;}
        finally{NativeAxPublicationDiagnostic.finishWrite(t);}
        NativeAxPublicationDiagnostic.finish(t,failure(actual));Map<String,Object> after=d.snapshot();
        need(Objects.equals(failure(original),failure(actual)),"original write/close exception changed");
        need(calls.equals(Os.calls),"wrapper changed original IO order");
        need(Arrays.equals(bytes,Os.output.toByteArray()),"wrapper changed original bytes");
        need(Boolean.TRUE.equals(after.get("write_scope_finished")),"write scope not finished");
        need(Boolean.TRUE.equals(after.get("body_finished")),"finished body omitted");
        need(Boolean.valueOf(actual!=null).equals(after.get("worker_failure_observed")),"failure observation lost");
        need(Boolean.FALSE.equals(after.get("proves_worker_drained")),"body finish forged drain");
        need(Boolean.TRUE.equals(after.get("separate_from_frozen_observation_snapshot")),"mixed old observation clock with later writer");
        need(Boolean.TRUE.equals(after.get("may_complete_after_observation_terminal")),"post-terminal timing boundary hidden");
        need(Boolean.FALSE.equals(after.get("grants_authority"))&&Boolean.FALSE.equals(after.get("additional_file_io")),"timing changed authority or IO");
        need(Boolean.FALSE.equals(before.get("body_finished"))&&before.get("file_io_timing")==null,"old copied snapshot changed later");
        @SuppressWarnings("unchecked") Map<String,Object> io=(Map<String,Object>)after.get("file_io_timing");
        need(io!=null,"finished actual file IO trace missing");
        if(actual==null){need(Long.valueOf(3000000000L).equals(row(io,3).get("elapsed_ns")),"actual fsync bracket lost");
            need(Long.valueOf(35000L).equals(row(io,3).get("thread_cpu_ns")),"fsync CPU/wall distinction lost");}
        List<String> oldCalls=new ArrayList<String>(Os.calls);d.snapshot();need(oldCalls.equals(Os.calls),"snapshot performed new IO");cases++;
    }
    public static void main(String[] args){
        compare();compare("file_fsync");compare("file_write","file_close");compare("directory_fsync");
        NativeAxPublicationDiagnostic d=new NativeAxPublicationDiagnostic();need(d.snapshot()==null,"unused request fabricated a write");
        Os.reset();ClockState.reset();NativeAxPublicationDiagnostic.Timing t=d.begin("11111111111111111111111111111111",9);
        for(int i=1;i<5;i++){NativeAxPublicationDiagnostic.mark(t,i,true);ClockState.advance(i*1000L,i*10L);NativeAxPublicationDiagnostic.mark(t,i,false);}
        NativeAxPublicationDiagnostic.finish(t,null);Map<String,Object> v=d.snapshot();
        for(int i=1;i<5;i++){need(Long.valueOf(i*1000L).equals(row(v,i).get("elapsed_ns")),"separate read/hash/validation/path timing collapsed");
            need(Long.valueOf(i*10L).equals(row(v,i).get("thread_cpu_ns")),"separate stage CPU interval missing");}
        need(v.get("file_io_timing")==null,"unrun write invented fsync evidence");
        need(Boolean.TRUE.equals(v.get("stage_end_does_not_imply_success")),"phase completion became success");cases++;
        NativeAxPublicationDiagnostic.Timing next=d.begin("22222222222222222222222222222222",10);
        Map<String,Object> fresh=d.snapshot();need(Integer.valueOf(2).equals(fresh.get("publication_write_ordinal")),"next attempt identity lost");
        need("22222222222222222222222222222222".equals(fresh.get("observation_id")),"old attempt reused");
        need(Boolean.FALSE.equals(fresh.get("body_finished"))&&row(fresh,1).get("elapsed_ns")==null,"next attempt inherited timing");
        need("11111111111111111111111111111111".equals(v.get("observation_id")),"previous copied snapshot changed");cases++;
        ClockState.failWall=true;ClockState.failCpu=true;NativeAxPublicationDiagnostic.mark(next,1,true);NativeAxPublicationDiagnostic.mark(next,1,false);
        NativeAxPublicationDiagnostic.finish(next,"actual failure");Map<String,Object> unknown=d.snapshot();
        need(row(unknown,1).get("elapsed_ns")==null&&row(unknown,1).get("thread_cpu_ns")==null,"failed clocks invented zero duration");
        need(Boolean.FALSE.equals(unknown.get("proves_worker_drained")),"failed clocks forged drain");cases++;
        NativeAxPublicationDiagnostic.beginWrite(null);NativeAxPublicationDiagnostic.finishWrite(null);
        NativeAxPublicationDiagnostic.mark(null,0,true);NativeAxPublicationDiagnostic.finish(null,null);
        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"assertions\":"+assertions+",\"phone_operations\":0,\"android_io_synthetic\":true,\"real_phone_timing_proven\":false}");
    }
}
