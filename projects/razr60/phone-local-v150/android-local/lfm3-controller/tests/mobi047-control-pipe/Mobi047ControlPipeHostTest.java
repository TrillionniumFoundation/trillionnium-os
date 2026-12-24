package org.trillionnium.hepta.local;

import android.os.ParcelFileDescriptor;
import android.system.Os;
import hepta.host.NativePipe;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Real host pipe/process cancellation. Platform UID and READY identity are explicit synthetic ports. */
public final class Mobi047ControlPipeHostTest {
    private Mobi047ControlPipeHostTest() {}
    private static Path root,child,actual;
    private static int bank,batch,ubatch,contextCheckpoints,assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private static final String TASK="11111111111111111111111111111111",GEN="22222222222222222222222222222222";
    private static final String LEASE="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    interface Work {void run()throws Exception;}
    private static void check(boolean condition,String message){++assertions;if(!condition)throw new AssertionError(message);}
    private static Exception rejects(Work work)throws Exception{
        try{work.run();}catch(Exception failure){++assertions;return failure;}
        throw new AssertionError("expected refusal");
    }
    private static void test(String name,Work work)throws Exception{
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int before=assertions;
        try{work.run();row.put("passed",true);}finally{row.put("assertions",assertions-before);cases.add(row);}
    }
    private static byte[] bytes(String text){return text.getBytes(StandardCharsets.UTF_8);}
    private static long deadline(){return System.nanoTime()+TimeUnit.SECONDS.toNanos(5);}
    private static Mobi047Contract.Task task(){return new Mobi047Contract.Task(TASK,GEN,10481,android.os.Process.myPid(),823,LEASE,Mobi047Pins.RUNTIME_MANIFEST_SHA256);}
    private static void closedPair(){int[] pair=ParcelFileDescriptor.lastPair;
        check(pair!=null&&!NativePipe.open(pair[0])&&!NativePipe.open(pair[1]),"both original held descriptors closed");}
    private static Map<String,Object> ready(Mobi047Contract.Task t){
        Map<String,Object> r=t.control("ready");r.put("pid",8231);r.put("app_uid",t.uid);r.put("display_id",t.displayId);
        r.put("display_lease_sha256",t.leaseSha);r.put("context_tokens",8192);
        r.put("source_commit",Mobi047Pins.SOURCE_COMMIT);r.put("model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256);
        r.put("runtime_manifest_sha256",t.runtimeSha);r.put("trained_top_k",8);r.put("bank",bank);r.put("batch",batch);r.put("ubatch",ubatch);
        r.put("context_checkpoints",contextCheckpoints);r.put("cache_slots",8);r.put("minimum_available_bytes",Mobi047Pins.RUNTIME_AVAILABLE_BYTES);r.put("scope_entered",true);return r;
    }
    private static Map<String,Object> terminal(Mobi047Contract.Task t){
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("schema","hepta.mobi047.prefill512.checkpoint0.task-terminal.v1");
        r.put("task_id",t.taskId);r.put("worker_generation",t.generation);r.put("app_uid",t.uid);r.put("worker_pid",8231);
        r.put("display_id",t.displayId);r.put("display_lease_sha256",t.leaseSha);
        r.put("source_commit",Mobi047Pins.SOURCE_COMMIT);r.put("model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256);
        r.put("runtime_manifest_sha256",t.runtimeSha);r.put("last_request_sequence",1);r.put("requests_completed",0);
        r.put("request_in_flight",false);r.put("external_model_used",false);r.put("runtime_joined",true);r.put("context_checkpoints",contextCheckpoints);
        r.put("minimum_system_available_bytes",Mobi047Pins.RUNTIME_AVAILABLE_BYTES);r.put("maximum_child_pss_bytes",0);
        r.put("child_pss_readable",false);r.put("memory_samples",1);r.put("dsp_attributed_bytes_measured",false);
        r.put("memory_threshold_is_not_peak_memory_proof",true);r.put("automatic_retry",false);
        r.put("automatic_resume",false);r.put("native_action_authorized",false);return r;
    }
    private static void actualOriginals()throws Exception{
        byte[] control=Files.readAllBytes(actual.resolve("control.ndjson"));
        check(Mobi047Contract.hash(control).equals("d4fd8dcad9fb5666e406dcfcea44ba9e1c1e0494cf22ef53458a1265940c2f7f"),"actual READY-only bytes retained");
        String[] lines=new String(control,StandardCharsets.UTF_8).split("\n");
        check(lines.length==1&&"ready".equals(Mobi047Contract.frame(bytes(lines[0])).get("op")),"actual original has no terminal control frame");
        byte[] nativeTerminal=Files.readAllBytes(actual.resolve("mobi047-terminal.json"));
        check(Mobi047Contract.hash(nativeTerminal).equals("e730a98b7fa32f5ce5d9d59b9d45a5ee930bc7817e53c3ef091a776b562c6bee"),"actual native sidecar retained");
        JSONObject n=new JSONObject(new String(nativeTerminal,StandardCharsets.UTF_8));
        check(n.getInt("exit_code")==143&&n.getBoolean("runtime_joined")&&n.getInt("requests_completed")==0,"actual cancellation is no inference success");
        byte[] app=Files.readAllBytes(actual.resolve("mobi047-worker-terminal.json"));
        check(Mobi047Contract.hash(app).equals("0b4baa79b1a76fb0894427d503a2ac9ecfb1212e015ec16e66a81bdcbe6fb6df"),"original App refusal bytes retained");
        JSONObject a=new JSONObject(new String(app,StandardCharsets.UTF_8));
        check(!a.getBoolean("native_terminal_valid")&&a.getBoolean("cleanup_known")&&a.isNull("control_trace"),"missing control is never inferred from sidecar or absence");
    }
    private static void exercise(String name,boolean owned,String mode,boolean expectedTerminal,boolean close,boolean closeTrace)throws Exception{
        Path dir=root.resolve(name);Files.createDirectory(dir);Mobi047Contract.Task t=task();
        Files.write(dir.resolve("READY.json"),Mobi047Contract.json(ready(t)));
        Files.write(dir.resolve("TERMINAL-TEMPLATE.json"),Mobi047Contract.json(terminal(t)));
        ProcessBuilder builder=new ProcessBuilder("/usr/bin/python3","-B",child.toString(),dir.toString(),mode).redirectError(dir.resolve("stderr.log").toFile());
        Process process=null;Mobi047ControlPipe pipe=owned?new Mobi047ControlPipe(t):null;
        FileOutputStream trace=new FileOutputStream(dir.resolve("control.ndjson").toFile());
        OwnedWorkerCancellation cancellation=new OwnedWorkerCancellation(t.generation,t.taskId);
        try{
            if(pipe!=null)pipe.redirect(builder);process=builder.start();
            InputStream input=pipe==null?process.getInputStream():pipe.reader(builder,process,t);
            Mobi047ProcessSession session=new Mobi047ProcessSession(process,t,cancellation,trace,()->{},input);
            if(pipe!=null)pipe.close();
            session.ready(deadline(),frame->8231L);check(session.workerPid()==8231,"original READY admitted through supplied live identity port");
            if(closeTrace)trace.close();
            if(!close){
                Mobi047Contract.Request request=new Mobi047Contract.Request(t,"33333333333333333333333333333333",1,LEASE,
                        bytes("complete host request"),bytes("system"),bytes("root ::= \"x\""),32,150);
                Exception refusal=rejects(()->session.exchange(request,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(150)));
                check(String.valueOf(refusal.getMessage()).contains("deadline"),"original request deadline causes retirement without DONE");
                check(session.requestsSent()==1&&!session.inFlight(),"one RUN spent and original busy flag drained");
                session.cancel();session.cancel();
            }
            OwnedWorkerCancellation.Exit exit=session.finish();
            check(exit.observed&&Integer.valueOf(close?0:143).equals(exit.code)&&!exit.forceSent,"actual host process exit observed without force");
            OwnedWorkerCancellation.Snapshot snapshot=cancellation.snapshot();
            check(snapshot.termAttempts==(close?0:1)&&snapshot.forceAttempts==0,"original once-only exact Process signal authority preserved");
            byte[] receipt=Files.readAllBytes(dir.resolve("mobi047-terminal.json"));
            Map<String,Object> nativeTerminal=Mobi047Contract.terminal(receipt,t,8231,close?0:1,0,exit.code);
            check((close?"closed":"cancelled").equals(nativeTerminal.get("status")),"status follows actual exit and original terminal contract");
            if(expectedTerminal){
                Map<String,Object> frame=session.terminal(deadline());
                Mobi047Contract.terminalFrame(frame,t,receipt,(String)nativeTerminal.get("status"),(String)nativeTerminal.get("error"));
                check("terminal".equals(frame.get("op")),"complete final frame and exact sidecar SHA consumed");
                rejects(()->session.terminal(deadline()));
                String[] lines=new String(Files.readAllBytes(dir.resolve("control.ndjson")),StandardCharsets.UTF_8).split("\n");
                check(lines.length==2,"durable complete stream has exactly READY and terminal");
            }else{
                Exception refusal=rejects(()->session.terminal(deadline()));
                check(refusal.getMessage()!=null,"missing, malformed or undurable control remains an explicit refusal");
                if(!owned)check(refusal.getMessage().contains("complete durable native control stream"),"default Process stdout close reproduced original reader failure");
            }
            JSONObject outcome=new JSONObject(new String(Files.readAllBytes(dir.resolve("CHILD-OUTCOME.json")),StandardCharsets.UTF_8));
            check(outcome.getJSONArray("signals").length()==(close?0:1),"child observed exactly the original intended SIGTERM count");
            check(!Files.exists(dir.resolve("raw.txt"))&&!Files.exists(dir.resolve("receipt.json")),"no synthetic model output or inferred inference success");
            if(owned)closedPair();
        }finally{
            if(process!=null&&process.isAlive()){process.destroyForcibly();process.waitFor(5,TimeUnit.SECONDS);}
            if(pipe!=null)pipe.close();trace.close();
        }
    }
    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectories(root);child=Paths.get(args[1]);actual=Paths.get(args[2]);
        bank=Integer.parseInt(args[3]);ubatch=Integer.parseInt(args[4]);batch=Integer.parseInt(args[5]);contextCheckpoints=Integer.parseInt(args[6]);
        test("actual75_missing_terminal_remains_unqualified",()->actualOriginals());
        test("original_process_stdout_destroy_loses_reader_completion",()->exercise("original",false,"normal",false,false,false));
        test("held_pipe_deadline_cancel_preserves_full_terminal",()->exercise("held",true,"normal",true,false,false));
        test("held_pipe_normal_close_preserves_eof",()->exercise("close",true,"normal",true,true,false));
        test("missing_terminal_is_not_recovered_from_sidecar",()->exercise("missing",true,"missing",false,false,false));
        test("duplicate_terminal_rejected",()->exercise("duplicate",true,"duplicate",false,false,false));
        test("trailing_partial_control_rejected",()->exercise("partial",true,"partial",false,false,false));
        test("foreign_task_terminal_rejected",()->exercise("foreign",true,"foreign",false,false,false));
        test("trace_io_failure_cannot_claim_durable_eof",()->exercise("trace-closed",true,"normal",false,false,true));
        test("wrong_app_uid_refuses_before_allocation",()->{
            int[] before=ParcelFileDescriptor.lastPair;
            rejects(()->new Mobi047ControlPipe(new Mobi047Contract.Task(TASK,GEN,10482,android.os.Process.myPid(),823,LEASE,Mobi047Pins.RUNTIME_MANIFEST_SHA256)));
            check(before==ParcelFileDescriptor.lastPair,"foreign App identity never allocates pipe");
        });
        test("wrong_parent_refuses_before_allocation",()->{
            int[] before=ParcelFileDescriptor.lastPair;
            rejects(()->new Mobi047ControlPipe(new Mobi047Contract.Task(TASK,GEN,10481,android.os.Process.myPid()+1,823,LEASE,Mobi047Pins.RUNTIME_MANIFEST_SHA256)));
            check(before==ParcelFileDescriptor.lastPair,"foreign parent never allocates pipe");
        });
        test("unlaunched_pipe_closes_both_owned_ends",()->{Mobi047ControlPipe p=new Mobi047ControlPipe(task());p.close();p.close();closedPair();});
        test("changed_fd_identity_refuses_and_closes",()->{try(Mobi047ControlPipe p=new Mobi047ControlPipe(task())){
            Os.pipeIdentityDrift=true;rejects(()->p.redirect(new ProcessBuilder("/usr/bin/true")));
        }finally{Os.pipeIdentityDrift=false;}closedPair();});
        test("missing_cloexec_refuses_and_closes",()->{try{Os.pipeMissingCloexec=true;rejects(()->new Mobi047ControlPipe(task()));}
            finally{Os.pipeMissingCloexec=false;}closedPair();});
        test("wrong_fd_access_refuses_and_closes",()->{try{Os.pipeWrongAccess=true;rejects(()->new Mobi047ControlPipe(task()));}
            finally{Os.pipeWrongAccess=false;}closedPair();});
        test("merged_stderr_is_not_a_control_pipe",()->{try(Mobi047ControlPipe p=new Mobi047ControlPipe(task())){
            rejects(()->p.redirect(new ProcessBuilder("/usr/bin/true").redirectErrorStream(true)));
        }closedPair();});
        test("redirect_is_once_only",()->{try(Mobi047ControlPipe p=new Mobi047ControlPipe(task())){
            ProcessBuilder b=new ProcessBuilder("/usr/bin/true");p.redirect(b);rejects(()->p.redirect(b));
        }closedPair();});
        test("foreign_builder_and_replayed_reader_refused",()->{
            Mobi047Contract.Task t=task();Process process=null;
            try(Mobi047ControlPipe p=new Mobi047ControlPipe(t)){
                ProcessBuilder b=new ProcessBuilder("/usr/bin/true");p.redirect(b);process=b.start();final Process held=process;
                rejects(()->p.reader(new ProcessBuilder("/usr/bin/true"),held,t));
                rejects(()->p.reader(b,held,task()));
                try(InputStream in=p.reader(b,held,t)){rejects(()->p.reader(b,held,t));check(in.read()==-1,"EOF after actual child closes sole write end");}
                check(process.waitFor(5,TimeUnit.SECONDS),"host child actual exit");
            }finally{if(process!=null&&process.isAlive()){process.destroyForcibly();process.waitFor();}}closedPair();
        });
        test("builder_drift_refuses_before_transfer",()->{Process process=new ProcessBuilder("/usr/bin/true").start();Mobi047Contract.Task t=task();
            try(Mobi047ControlPipe p=new Mobi047ControlPipe(t)){
                ProcessBuilder b=new ProcessBuilder("/usr/bin/true");p.redirect(b);b.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                rejects(()->p.reader(b,process,t));
            }finally{process.waitFor();}closedPair();
        });
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema","hepta.mobi047.control-pipe-cases.v1");
        result.put("all_pass",true);result.put("cases",cases);result.put("assertions",assertions);
        result.put("real_host_pipe_and_process",true);result.put("android_runtime",false);result.put("android_uid_and_ready_identity","explicit host API fixtures");
        result.put("model_executed",false);result.put("phone_operations",0);result.put("actual75_inference_qualified",false);
        Files.write(root.resolve("CASES.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println("Control pipe PASS "+cases.size()+" cases / "+assertions+" assertions");
    }
}
