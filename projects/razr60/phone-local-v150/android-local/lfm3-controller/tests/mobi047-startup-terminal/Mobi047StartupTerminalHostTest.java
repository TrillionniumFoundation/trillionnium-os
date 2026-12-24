package org.trillionnium.hepta.local;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Actual captured failure bytes, actual IPC class, explicitly synthetic Process/IO. */
public final class Mobi047StartupTerminalHostTest {
    private Mobi047StartupTerminalHostTest() {}
    private static final String ACTUAL_CONTROL="{\"error\":\"fixed MobiInfer backend could not be loaded\",\"op\":\"terminal\",\"receipt_sha256\":\"4ab7ed2be99f65f5dd12847dac854ad3de90b56b2f46627233cbcfa32bb84171\",\"schema\":\"hepta.mobi047.control.v1\",\"status\":\"failed\",\"task_id\":\"3028f94830e0433ba98eb4099cc8cd8f\",\"worker_generation\":\"1eb8618bc699472894ed0cde058c5bd8\"}\n";
    private static final String ACTUAL_RECEIPT="{\"app_uid\":10481,\"automatic_resume\":false,\"automatic_retry\":false,\"child_pss_readable\":true,\"display_id\":812,\"display_lease_sha256\":\"7306492e48bdc6e263e45df918749bebb48d27cee07a7bfb7bca083a59e49b81\",\"dsp_attributed_bytes_measured\":false,\"error\":\"fixed MobiInfer backend could not be loaded\",\"exit_code\":70,\"external_model_used\":false,\"last_request_sequence\":0,\"maximum_child_pss_bytes\":8555520,\"memory_samples\":56,\"memory_threshold_is_not_peak_memory_proof\":true,\"minimum_system_available_bytes\":6503661568,\"model_manifest_sha256\":\"83ccf0b0234649a692371f8d54155350e2b27b13bd8d4bbfa4d98ddb917de454\",\"native_action_authorized\":false,\"request_in_flight\":false,\"requests_completed\":0,\"runtime_joined\":true,\"runtime_manifest_sha256\":\"928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856\",\"schema\":\"hepta.mobi047.task-terminal.v1\",\"source_commit\":\"61b9a2c37a702eec985703434e7e4a440a413b41\",\"status\":\"failed\",\"task_id\":\"3028f94830e0433ba98eb4099cc8cd8f\",\"worker_generation\":\"1eb8618bc699472894ed0cde058c5bd8\",\"worker_pid\":8758}\n";
    private static final Mobi047Contract.Task TASK=new Mobi047Contract.Task(
        "3028f94830e0433ba98eb4099cc8cd8f","1eb8618bc699472894ed0cde058c5bd8",10481,839,812,
        "7306492e48bdc6e263e45df918749bebb48d27cee07a7bfb7bca083a59e49b81",Mobi047Pins.RUNTIME_MANIFEST_SHA256);
    private static final String CAUSE="live original child required";
    private static int cases,assertions;
    interface Work {void run()throws Exception;}
    private static void check(boolean value,String message){++assertions;if(!value)throw new AssertionError(message);}
    private static Exception rejects(Work work)throws Exception{
        try{work.run();}catch(Exception failure){++assertions;return failure;}
        throw new AssertionError("expected refusal");
    }
    private static byte[] bytes(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static long deadline(){return System.nanoTime()+TimeUnit.SECONDS.toNanos(3);}
    private static byte[] wire(Map<String,Object> value)throws Exception{byte[] raw=Mobi047Contract.json(value);byte[] framed=Arrays.copyOf(raw,raw.length+1);framed[raw.length]='\n';return framed;}
    private static Map<String,Object> originalFrame()throws Exception{return Mobi047Contract.frame(bytes(ACTUAL_CONTROL.trim()));}
    private static final class Trace extends OutputStream {
        final ByteArrayOutputStream data=new ByteArrayOutputStream();final boolean failClose;
        Trace(boolean fail){failClose=fail;}
        @Override public void write(int value){data.write(value);}
        @Override public void close()throws IOException{if(failClose)throw new IOException("synthetic trace close failed");}
    }
    private static final class FakeProcess extends Process {
        final InputStream output;final ByteArrayOutputStream input=new ByteArrayOutputStream();
        volatile boolean alive;int term,force;
        FakeProcess(byte[] raw,boolean live){output=new ByteArrayInputStream(raw);alive=live;}
        @Override public OutputStream getOutputStream(){return input;}
        @Override public InputStream getInputStream(){return output;}
        @Override public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        @Override public int waitFor(){if(alive)throw new IllegalStateException("synthetic process still alive");return 70;}
        @Override public boolean waitFor(long timeout,TimeUnit unit){return !alive;}
        @Override public int exitValue(){if(alive)throw new IllegalThreadStateException("synthetic process alive");return 70;}
        @Override public void destroy(){++term;alive=false;}
        @Override public Process destroyForcibly(){++force;alive=false;return this;}
        @Override public boolean isAlive(){return alive;}
    }
    private static final class Fixture {
        final FakeProcess process;final Trace trace;final Mobi047ProcessSession session;int identityCalls;
        Fixture(byte[] raw,boolean live,boolean failClose){
            process=new FakeProcess(raw,live);trace=new Trace(failClose);
            session=new Mobi047ProcessSession(process,TASK,new OwnedWorkerCancellation(TASK.generation,TASK.taskId),trace,
                new Mobi047ProcessSession.Guard(){public void requireCurrent(){}});
        }
        Exception ready(final boolean rejectIdentity)throws Exception{
            return rejects(new Work(){public void run()throws Exception{
                session.ready(deadline(),new Mobi047ProcessSession.ReadyIdentity(){public long verify(Map<String,Object> frame)throws Exception{
                    ++identityCalls;if(rejectIdentity)throw new IOException(CAUSE);return 8758;
                }});
            }});
        }
        void finish(){OwnedWorkerCancellation.Exit exit=session.finish();check(exit.observed&&Integer.valueOf(70).equals(exit.code),"exact synthetic exit70");}
        void noRun(){check(session.requestsSent()==0&&process.input.size()==0,"no RUN, close write or inference request");}
    }
    private static void malformed(String field,Object value)throws Exception{
        Map<String,Object> frame=originalFrame();frame.put(field,value);
        Fixture f=new Fixture(wire(frame),false,false);Exception failure=f.ready(true);
        check(CAUSE.equals(failure.getMessage())&&failure.getCause()==null,"malformed first terminal keeps original refusal");
        f.finish();rejects(()->f.session.terminal(deadline()));f.noRun();++cases;
    }
    private static Map<String,Object> readyFrame(){
        Map<String,Object> m=new LinkedHashMap<String,Object>(TASK.control("ready"));
        m.put("pid",8758);m.put("app_uid",10481);m.put("display_id",812);m.put("display_lease_sha256",TASK.leaseSha);
        m.put("context_tokens",8192);m.put("source_commit",Mobi047Pins.SOURCE_COMMIT);
        m.put("model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256);m.put("runtime_manifest_sha256",TASK.runtimeSha);
        m.put("trained_top_k",8);m.put("bank",256);m.put("ubatch",256);m.put("cache_slots",8);
        m.put("minimum_available_bytes",Mobi047Pins.RUNTIME_AVAILABLE_BYTES);m.put("scope_entered",true);return m;
    }
    public static void main(String[] args)throws Exception{
        check(Mobi047Contract.hash(bytes(ACTUAL_CONTROL)).equals("6ccd1e03352cfdc0f8fdd0ffed90758a005c23a5a61a2b6732f09c754c3ccd23"),"unaltered actual control bytes");
        check(Mobi047Contract.hash(bytes(ACTUAL_RECEIPT)).equals("4ab7ed2be99f65f5dd12847dac854ad3de90b56b2f46627233cbcfa32bb84171"),"unaltered actual native terminal bytes");
        Map<String,Object> terminal=Mobi047Contract.terminal(bytes(ACTUAL_RECEIPT),TASK,8758,0,0,70);
        check("failed".equals(terminal.get("status")),"actual evidence remains a failed startup");
        Fixture actual=new Fixture(bytes(ACTUAL_CONTROL),false,false);Exception failure=actual.ready(true);
        check(failure instanceof IOException&&failure.getMessage().contains("native startup failed before READY: fixed MobiInfer backend could not be loaded"),"exact native reason retained");
        check(failure.getCause() instanceof IOException&&CAUSE.equals(failure.getCause().getMessage())&&failure.getMessage().contains(CAUSE),"original identity rejection retained");
        rejects(()->actual.session.ready(deadline(),frame->8758));
        Mobi047Contract.Request request=new Mobi047Contract.Request(TASK,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",1,TASK.leaseSha,bytes("prompt"),bytes("system"),bytes("grammar"),1,1000);
        rejects(()->actual.session.exchange(request,deadline()));actual.finish();
        Mobi047Contract.terminalFrame(actual.session.terminal(deadline()),TASK,bytes(ACTUAL_RECEIPT),"failed",(String)terminal.get("error"));
        check(Arrays.equals(actual.trace.data.toByteArray(),bytes(ACTUAL_CONTROL)),"whole raw stream retained");
        rejects(()->actual.session.terminal(deadline()));actual.noRun();
        check(actual.identityCalls==1&&actual.process.term==0&&actual.process.force==0,"original dead child only; no signal/restart");++cases;
        malformed("task_id","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb");
        malformed("worker_generation","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb");
        malformed("schema","other");malformed("status","closed");malformed("op","ready");
        malformed("receipt_sha256","bad");malformed("error",Long.valueOf(70));malformed("extra",true);
        char[] longError=new char[513];Arrays.fill(longError,'x');malformed("error",new String(longError));
        Map<String,Object> badHash=originalFrame();badHash.put("receipt_sha256",new String(new char[64]).replace('\0','0'));
        Fixture hash=new Fixture(wire(badHash),false,false);hash.ready(true);hash.finish();
        Map<String,Object> retained=hash.session.terminal(deadline());
        rejects(()->Mobi047Contract.terminalFrame(retained,TASK,bytes(ACTUAL_RECEIPT),"failed",(String)terminal.get("error")));hash.noRun();++cases;
        Fixture duplicate=new Fixture(bytes(ACTUAL_CONTROL+ACTUAL_CONTROL),false,false);duplicate.ready(true);duplicate.finish();
        rejects(()->duplicate.session.terminal(deadline()));check(duplicate.trace.data.size()==620,"duplicate not dropped");duplicate.noRun();++cases;
        Fixture tail=new Fixture(bytes(ACTUAL_CONTROL+"x"),false,false);tail.ready(true);tail.finish();
        rejects(()->tail.session.terminal(deadline()));check(tail.trace.data.size()==311,"residual tail not dropped");tail.noRun();++cases;
        Fixture durable=new Fixture(bytes(ACTUAL_CONTROL),false,true);durable.ready(true);durable.finish();
        rejects(()->durable.session.terminal(deadline()));durable.noRun();++cases;
        Fixture deadReady=new Fixture(wire(readyFrame()),false,false);Exception rejected=deadReady.ready(false);
        check("READY no longer current".equals(rejected.getMessage()),"successful READY still requires live original Process");
        deadReady.finish();rejects(()->deadReady.session.terminal(deadline()));deadReady.noRun();++cases;
        Fixture notExited=new Fixture(bytes(ACTUAL_CONTROL),true,false);notExited.ready(false);
        rejects(()->notExited.session.terminal(deadline()));notExited.finish();
        Mobi047Contract.terminalFrame(notExited.session.terminal(deadline()),TASK,bytes(ACTUAL_RECEIPT),"failed",(String)terminal.get("error"));
        check(notExited.process.term==1&&notExited.process.force==0,"original cancellation policy retained for live child");notExited.noRun();++cases;
        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"assertions\":"+assertions+",\"phone_operations\":0,\"actual_native_bytes_replayed\":true,\"process_io_synthetic\":true,\"startup_failure_remains_failure\":true}");
    }
}
