package org.trillionnium.hepta.local;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Authored current checkpoint0 startup failure. No historical phone bytes are upgraded. */
public final class CurrentMobiStartupTerminalHostTest {
    static int assertions,cases;
    static final String SHA=String.join("",Collections.nCopies(64,"a"));
    static final String ERROR="synthetic current runtime initialization failure";
    static final String IDENTITY_ERROR="synthetic original child is not live";
    static final Mobi047Contract.Task TASK=new Mobi047Contract.Task(
        "11111111111111111111111111111111","22222222222222222222222222222222",10245,999,7,SHA,Mobi047Pins.RUNTIME_MANIFEST_SHA256);
    interface Work{void run()throws Exception;}
    static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static Exception no(Work w)throws Exception{try{w.run();}catch(Exception expected){assertions++;return expected;}throw new AssertionError("invalid terminal accepted");}
    static long deadline(){return System.nanoTime()+TimeUnit.SECONDS.toNanos(3);}
    static Map<String,Object> receipt(){
        Map<String,Object> r=new LinkedHashMap<String,Object>();
        r.put("schema","hepta.mobi047.ubatch128.cache0.checkpoint0.task-terminal.v1");
        r.put("task_id",TASK.taskId);r.put("worker_generation",TASK.generation);r.put("status","failed");r.put("error",ERROR);
        r.put("app_uid",10245);r.put("worker_pid",4321);r.put("display_id",7);r.put("display_lease_sha256",SHA);
        r.put("source_commit",Mobi047Pins.SOURCE_COMMIT);r.put("model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256);r.put("runtime_manifest_sha256",TASK.runtimeSha);
        r.put("last_request_sequence",0);r.put("request_in_flight",false);r.put("external_model_used",false);r.put("requests_completed",0);
        r.put("runtime_joined",true);r.put("exit_code",70);r.put("context_checkpoints",0);
        r.put("minimum_system_available_bytes",0);r.put("maximum_child_pss_bytes",0);r.put("child_pss_readable",false);r.put("memory_samples",1);
        r.put("dsp_attributed_bytes_measured",false);r.put("memory_threshold_is_not_peak_memory_proof",true);
        r.put("automatic_retry",false);r.put("automatic_resume",false);r.put("native_action_authorized",false);return r;
    }
    static Map<String,Object> control(byte[] receipt){
        Map<String,Object> r=TASK.control("terminal");r.put("status","failed");r.put("error",ERROR);r.put("receipt_sha256",Mobi047Contract.hash(receipt));return r;
    }
    static byte[] framed(Map<String,Object> value){byte[] b=Mobi047Contract.json(value),r=Arrays.copyOf(b,b.length+1);r[b.length]='\n';return r;}
    static final class FakeProcess extends Process{
        final ByteArrayInputStream output;final ByteArrayOutputStream input=new ByteArrayOutputStream();int signals;
        FakeProcess(byte[] output){this.output=new ByteArrayInputStream(output);}
        public OutputStream getOutputStream(){return input;}public InputStream getInputStream(){return output;}
        public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        public int waitFor(){return 70;}public boolean waitFor(long time,TimeUnit unit){return true;}public int exitValue(){return 70;}
        public void destroy(){signals++;}public Process destroyForcibly(){signals++;return this;}public boolean isAlive(){return false;}
    }
    static void mutation(String key,Object value)throws Exception{
        Map<String,Object> r=receipt();if(value==null)r.remove(key);else r.put(key,value);
        no(()->Mobi047Contract.terminal(Mobi047Contract.json(r),TASK,4321,0,0,70));cases++;
    }
    public static void main(String[] args)throws Exception{
        byte[] terminal=Mobi047Contract.json(receipt());
        Map<String,Object> bound=Mobi047Contract.terminal(terminal,TASK,4321,0,0,70);
        yes("failed".equals(bound.get("status"))&&Boolean.FALSE.equals(bound.get("native_action_authorized")),"current failure remains failure without effect authority");cases++;
        mutation("schema","hepta.mobi047.task-terminal.v1");
        mutation("context_checkpoints",null);mutation("context_checkpoints",1);
        mutation("task_id","33333333333333333333333333333333");
        mutation("worker_generation","44444444444444444444444444444444");
        mutation("extra",true);mutation("runtime_manifest_sha256",String.join("",Collections.nCopies(64,"b")));
        no(()->Mobi047Contract.terminal(terminal,TASK,4321,0,0,0));cases++;
        byte[] wire=framed(control(terminal));FakeProcess process=new FakeProcess(wire);ByteArrayOutputStream trace=new ByteArrayOutputStream();
        Mobi047ProcessSession session=new Mobi047ProcessSession(process,TASK,new OwnedWorkerCancellation(TASK.generation,TASK.taskId),trace,
            new Mobi047ProcessSession.Guard(){public void requireCurrent(){}});
        Exception failure=no(()->session.ready(deadline(),frame->{throw new IOException(IDENTITY_ERROR);}));
        yes(failure instanceof IOException&&failure.getMessage().contains(ERROR),"native startup reason retained before READY");
        yes(failure.getCause() instanceof IOException&&IDENTITY_ERROR.equals(failure.getCause().getMessage()),"original identity refusal retained");
        yes(session.requestsSent()==0&&process.input.size()==0,"no RUN or inference write on startup failure");
        OwnedWorkerCancellation.Exit exit=session.finish();yes(exit.observed&&Integer.valueOf(70).equals(exit.code),"exact exited synthetic child");
        Mobi047Contract.terminalFrame(session.terminal(deadline()),TASK,terminal,"failed",ERROR);
        yes(Arrays.equals(trace.toByteArray(),wire),"complete control stream retained");
        no(()->session.terminal(deadline()));yes(process.signals==0,"no dead-child signal or restart");cases++;
        JSONObject report=new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions).put("synthetic_current_receipt",true)
            .put("historical_phone_receipt_rewritten",false).put("production_process_session_executed",true).put("fake_process_transport",true)
            .put("phone_operations",0).put("native_model_executed",false).put("native_action_authorized",false);
        Files.write(Paths.get(args[0]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(report);
    }
}
