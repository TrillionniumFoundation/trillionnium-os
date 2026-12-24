package org.trillionnium.hepta.local;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Explicit fake Process transport; no Android, process launch or inference. */
public final class Mobi047ProcessHostAssertions {
    private Mobi047ProcessHostAssertions() {}
    private static int assertions;
    private static void check(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    private interface Case {void run()throws Exception;}
    private static void rejects(String name,Case call)throws Exception{
        boolean refused=false;try{call.run();}catch(Exception expected){refused=true;}check(refused,name);
    }
    private static final String TASK="11111111111111111111111111111111",GEN="22222222222222222222222222222222",
            SHA="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    private static Mobi047Contract.Task task(){return new Mobi047Contract.Task(TASK,GEN,10481,1234,789,SHA,Mobi047Pins.RUNTIME_MANIFEST_SHA256);}
    private static Mobi047Contract.Request request(Mobi047Contract.Task task,String id,int sequence){
        return new Mobi047Contract.Request(task,id,sequence,SHA,"prompt".getBytes(StandardCharsets.UTF_8),
                "system".getBytes(StandardCharsets.UTF_8),"root ::= \"x\"".getBytes(StandardCharsets.UTF_8),256,1000);
    }
    private static long deadline(){return System.nanoTime()+TimeUnit.SECONDS.toNanos(2);}
    private static Map<String,Object> ready(Mobi047Contract.Task task){
        Map<String,Object> m=task.control("ready");m.put("pid",4321);m.put("app_uid",task.uid);m.put("display_id",task.displayId);
        m.put("display_lease_sha256",task.leaseSha);m.put("context_tokens",8192);m.put("source_commit",Mobi047Pins.SOURCE_COMMIT);
        m.put("model_manifest_sha256",Mobi047Pins.MODEL_MANIFEST_SHA256);m.put("runtime_manifest_sha256",task.runtimeSha);
        m.put("trained_top_k",8);m.put("bank",256);m.put("batch",512);m.put("ubatch",512);m.put("context_checkpoints",0);m.put("cache_slots",8);m.put("minimum_available_bytes",1610612736L);
        m.put("scope_entered",true);return m;
    }
    private static final class Fake extends Process {
        final Mobi047Contract.Task task;final PipedInputStream stdout=new PipedInputStream(16384);
        final PipedOutputStream nativeOutput;final ByteArrayOutputStream commands=new ByteArrayOutputStream();
        volatile boolean alive=true,holdReply,wrongReply,partialTrailingFrame;int runs,closeCalls,destroyCalls;int exit;
        final OutputStream stdin=new OutputStream(){
            @Override public void write(int value){commands.write(value);}
            @Override public void flush()throws java.io.IOException{
                try{
                    byte[] raw=commands.toByteArray();commands.reset();
                    if(raw.length==0)return;
                    Map<String,Object> q=Mobi047Contract.frame(raw);Object op=q.get("op");
                    if("run".equals(op)){
                        runs++;if(holdReply)return;
                        Map<String,Object> done=task.control("done");done.put("request_id",wrongReply?GEN:q.get("request_id"));
                        done.put("request_sequence",q.get("request_sequence"));done.put("status","completed");
                        done.put("receipt_sha256",SHA);done.put("raw_sha256",SHA);done.put("prompt_tokens",5000);done.put("generated_tokens",12);reply(done);
                    }else if("close".equals(op)){closeCalls++;end("closed",0);}
                    else throw new java.io.IOException("unexpected synthetic opcode");
                }catch(Exception error){throw new java.io.IOException(error);}
            }
        };
        Fake(Mobi047Contract.Task task)throws Exception{this.task=task;nativeOutput=new PipedOutputStream(stdout);reply(ready(task));}
        synchronized void reply(Map<String,Object> value)throws Exception{nativeOutput.write(Mobi047Contract.json(value));nativeOutput.write('\n');nativeOutput.flush();}
        synchronized void end(String status,int code)throws Exception{
            if(!alive)return;Map<String,Object> value=task.control("terminal");value.put("status",status);value.put("error","");value.put("receipt_sha256",SHA);
            reply(value);if(partialTrailingFrame)nativeOutput.write('{');exit=code;alive=false;nativeOutput.close();notifyAll();
        }
        @Override public OutputStream getOutputStream(){return stdin;}
        @Override public InputStream getInputStream(){return stdout;}
        @Override public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        @Override public synchronized int waitFor()throws InterruptedException{while(alive)wait(100);return exit;}
        @Override public synchronized boolean waitFor(long amount,TimeUnit unit)throws InterruptedException{
            if(alive&&amount>0)wait(Math.max(1,Math.min(100,unit.toMillis(amount))));return !alive;
        }
        @Override public int exitValue(){if(alive)throw new IllegalThreadStateException("synthetic child still alive");return exit;}
        @Override public synchronized void destroy(){destroyCalls++;try{end("cancelled",143);}catch(Exception failure){throw new IllegalStateException(failure);}}
        @Override public Process destroyForcibly(){destroy();return this;}
        @Override public boolean isAlive(){return alive;}
    }
    private static Mobi047ProcessSession session(Fake process,Mobi047Contract.Task task,final AtomicBoolean guard)throws Exception{
        return new Mobi047ProcessSession(process,task,new OwnedWorkerCancellation(task.generation,task.taskId),new ByteArrayOutputStream(),
                new Mobi047ProcessSession.Guard(){public void requireCurrent(){if(!guard.get())throw new IllegalStateException("original live task retired");}});
    }
    public static int run()throws Exception{
        Mobi047Contract.Task task=task();Fake process=new Fake(task);AtomicBoolean live=new AtomicBoolean(true);
        Mobi047ProcessSession session=session(process,task,live);session.ready(deadline(),m->4321L);
        check(session.workerPid()==4321,"actual scoped READY PID bound");
        Mobi047Contract.Request first=request(task,"33333333333333333333333333333333",1);
        session.exchange(first,deadline());session.exchange(request(task,"44444444444444444444444444444444",2),deadline());
        check(process.runs==2&&session.requestsSent()==2&&process.isAlive(),"two original requests retain one task child");
        OwnedWorkerCancellation.Exit closed=session.finish();check(closed.observed&&closed.code.intValue()==0&&process.closeCalls==1,"one graceful CLOSE observes direct exit");
        check("terminal".equals(session.terminal(deadline()).get("op")),"native terminal frame collected without inventing scope cleanup");
        session.finish();check(process.closeCalls==1&&process.destroyCalls==0,"finish does not replay close");
        Mobi047Contract.Task replayTask=task();Fake replayProcess=new Fake(replayTask);Mobi047ProcessSession replay=session(replayProcess,replayTask,new AtomicBoolean(true));
        replay.ready(deadline(),m->4321L);Mobi047Contract.Request once=request(replayTask,"55555555555555555555555555555555",1);replay.exchange(once,deadline());
        rejects("same RUN cannot be replayed",()->replay.exchange(once,deadline()));check(replayProcess.runs==1&&replayProcess.destroyCalls==1,"replay did not reach native and stopped exact worker");
        replay.finish();check(replayProcess.destroyCalls==1,"cancellation signal is shared and once");
        Mobi047Contract.Task foreignTask=task();Fake foreignProcess=new Fake(foreignTask);Mobi047ProcessSession foreign=session(foreignProcess,foreignTask,new AtomicBoolean(true));
        foreign.ready(deadline(),m->4321L);
        rejects("copied task object cannot borrow original stream",()->foreign.exchange(request(task(),"66666666666666666666666666666666",1),deadline()));
        check(foreignProcess.runs==0&&foreignProcess.destroyCalls==1,"foreign request refused before original pipe write");
        Mobi047Contract.Task staleTask=task();Fake staleProcess=new Fake(staleTask);staleProcess.wrongReply=true;
        Mobi047ProcessSession stale=session(staleProcess,staleTask,new AtomicBoolean(true));stale.ready(deadline(),m->4321L);
        rejects("foreign DONE cannot complete request",()->stale.exchange(request(staleTask,"77777777777777777777777777777777",1),deadline()));
        check(staleProcess.runs==1&&!staleProcess.isAlive(),"mismatched reply retires exact child without retry");
        Mobi047Contract.Task retiredTask=task();Fake retiredProcess=new Fake(retiredTask);AtomicBoolean retiredGuard=new AtomicBoolean(true);
        Mobi047ProcessSession retired=session(retiredProcess,retiredTask,retiredGuard);retired.ready(deadline(),m->4321L);retiredGuard.set(false);
        rejects("retired live lease cannot dispatch RUN",()->retired.exchange(request(retiredTask,"88888888888888888888888888888888",1),deadline()));
        check(retiredProcess.runs==0&&retiredProcess.destroyCalls==1,"guard refusal has zero RUN writes");
        Mobi047Contract.Task timeoutTask=task();Fake timeoutProcess=new Fake(timeoutTask);timeoutProcess.holdReply=true;
        Mobi047ProcessSession timeout=session(timeoutProcess,timeoutTask,new AtomicBoolean(true));timeout.ready(deadline(),m->4321L);
        rejects("original absolute request timeout",()->timeout.exchange(request(timeoutTask,"99999999999999999999999999999999",1),System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(15)));
        check(timeoutProcess.runs==1&&timeoutProcess.destroyCalls==1,"timeout cancels original child without second request");
        Mobi047Contract.Task trailingTask=task();Fake trailingProcess=new Fake(trailingTask);trailingProcess.partialTrailingFrame=true;
        Mobi047ProcessSession trailing=session(trailingProcess,trailingTask,new AtomicBoolean(true));trailing.ready(deadline(),m->4321L);trailing.finish();
        rejects("valid terminal followed by truncated bytes is not a complete control stream",()->trailing.terminal(deadline()));
        Mobi047Contract.Task traceTask=task();Fake traceProcess=new Fake(traceTask);
        Mobi047ProcessSession trace=new Mobi047ProcessSession(traceProcess,traceTask,new OwnedWorkerCancellation(traceTask.generation,traceTask.taskId),
                new ByteArrayOutputStream(){@Override public void close()throws java.io.IOException{throw new java.io.IOException("synthetic trace close failed");}},
                new Mobi047ProcessSession.Guard(){public void requireCurrent(){}});
        trace.ready(deadline(),m->4321L);trace.finish();
        rejects("failed control-trace close cannot prove a durable complete stream",()->trace.terminal(deadline()));
        return assertions;
    }
}
