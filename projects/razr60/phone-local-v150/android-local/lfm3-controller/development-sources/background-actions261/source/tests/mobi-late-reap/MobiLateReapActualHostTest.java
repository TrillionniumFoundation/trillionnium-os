package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;

/** Actual immutable 159 failure inputs plus explicit host-only Process/scope fixtures.
 * No Android/platform or production classes are shadowed. No phone or native helper runs.
 */
public final class MobiLateReapActualHostTest {
    static final String TASK="debd54f6192348c4bd3565b0cee3fa39",GEN="ac670f1d1c984008925e0d0f59240eb9",
            TOKEN="d95b14cc4f364a52b1565d9c613a6f7f",LOGICAL="0d49803e31ad4c08a043942c0206d4f1",
            BOOT="af20f640-b8ed-48e4-9b12-e826497ebec8",LEASE="b82722415b34005fffa5b09dfd1e2549c174e68d42fc5521c375f3456c21fdf4";
    static final List<String> checks=new ArrayList<String>();static int assertions;
    interface Attempt {void run()throws Exception;}
    static void ok(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void test(String name,Attempt body)throws Exception{body.run();checks.add(name);}
    static void rejects(String name,Attempt body)throws Exception{
        boolean refused=false;try{body.run();}catch(Exception expected){refused=true;}ok(refused,name);checks.add(name);
    }
    static Object field(Object object,String name)throws Exception{
        Class<?> c=object instanceof Class?(Class<?>)object:object.getClass();Field f=c.getDeclaredField(name);f.setAccessible(true);
        return f.get(object instanceof Class?null:object);
    }
    static void set(Object object,String name,Object value)throws Exception{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    static byte[] bytes(JSONObject object){return object.toString().getBytes(StandardCharsets.UTF_8);}
    static JSONObject obj(byte[] value){return new JSONObject(new String(value,StandardCharsets.UTF_8));}
    static byte[] read(JSONObject manifest,String key)throws Exception{
        JSONObject row=manifest.getJSONObject(key);byte[] raw=Files.readAllBytes(Paths.get(row.getString("path")));
        ok(raw.length==row.getLong("bytes")&&Mobi047Contract.hash(raw).equals(row.getString("sha256")),"original "+key+" SHA/length");return raw;
    }
    static final class Inputs {
        byte[] a,w,p,b,identity,terminal,control;
        final Mobi047Contract.Task task=new Mobi047Contract.Task(TASK,GEN,10481,29884,190,LEASE,Mobi047Pins.RUNTIME_MANIFEST_SHA256);
        final String[] ids={"0871462632ec4b98b2e03bff39c30f70","505bef2b70364ba0a9e309a73b93684f","7cfca2af42d94426b59916753f7b5b78"};
        final boolean[] accepted={true,true,false};
        Inputs(JSONObject m)throws Exception{a=read(m,"aggregate");w=read(m,"worker");p=read(m,"pending");b=read(m,"business");
            identity=read(m,"identity");terminal=read(m,"terminal");control=read(m,"control");}
        long original()throws Exception{return Mobi047LateRecovery.original(task,LOGICAL,TOKEN,ids,accepted,a,w,p,b);}
        WorkerGenerationProof.Identity identity()throws Exception{
            return WorkerGenerationProof.identity(identity,new WorkerGenerationProof.Expected(TASK,GEN,TOKEN,BOOT,10481,29884,209401469L));
        }
        void aggregate(JSONObject v){a=bytes(v);JSONObject business=obj(b);business.getJSONObject("model_session").put("app_receipt_sha256",Mobi047Contract.hash(a));b=bytes(business);}
    }
    static final class FakeProcess extends Process {
        boolean alive,waitObserved=true;int code=143,destroyCalls,forceCalls;long maxWait;
        FakeProcess(boolean alive){this.alive=alive;}
        public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
        public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        public int waitFor(){return code;}
        public boolean waitFor(long time,TimeUnit unit){maxWait=Math.max(maxWait,unit.toNanos(time));return waitObserved&&!alive;}
        public int exitValue(){if(alive)throw new IllegalThreadStateException();return code;}
        public boolean isAlive(){return alive;}
        public void destroy(){destroyCalls++;}
        public Process destroyForcibly(){forceCalls++;return this;}
    }
    static OwnedGenerationScope.Cleanup scope(WorkerGenerationProof.Identity identity,long submitted,long deadline)throws Exception{
        String nonce="ba098e5d515d4f0ea100000000000001";
        long nativeDeadline=WorkerGenerationProof.cleanupDeadline(submitted,submitted,deadline),start=submitted+1000000L,end=start+200000000L;
        JSONObject n=new JSONObject();n.put("schema","hepta.worker-generation.cleanup.v1");n.put("task_id",TASK);n.put("worker_generation",GEN);n.put("scope_token",TOKEN);
        n.put("boot_id",BOOT);n.put("identity_sha256",identity.sha256);n.put("cleanup_nonce",nonce);n.put("app_uid",10481);n.put("app_pid",29884);n.put("app_start_ticks",209401469L);
        n.put("leader_pid",30326);n.put("leader_start_ticks",209683334L);n.put("pgid",30326);n.put("helper_uid",10481);n.put("helper_parent_pid",29884);
        n.put("helper_pid",40326);n.put("helper_start_ticks",209683335L);n.put("helper_pgid",40326);
        n.put("started_monotonic_ns",start);n.put("ended_monotonic_ns",end);n.put("deadline_monotonic_ns",nativeDeadline);
        for(String k:new String[]{"scan_complete","cleanup_known","pidfd_supported","group_presence_probe_used"})n.put(k,true);
        for(String k:new String[]{"numeric_pid_signal_used","group_signal_used","sdk_called","worker_started"})n.put(k,false);
        n.put("failure","none");for(String k:new String[]{"remaining_owned_count","unknown_count","escaped_generation_count","term_attempts","kill_attempts","group_presence_probe_signal"})n.put(k,0);
        n.put("scans",2);n.put("empty_readbacks",2);n.put("targets",new JSONArray());JSONArray rows=new JSONArray();
        for(long t:new long[]{start,end})rows.put(new JSONObject().put("pgid",30326).put("monotonic_ns",t).put("result",-1).put("errno",3));n.put("group_presence_observations",rows);
        JSONObject bound=WorkerGenerationProof.bindCleanup(identity,nonce,submitted,nativeDeadline,submitted,deadline,n,true,0,false);
        JSONObject a=new JSONObject().put("schema","hepta.worker-generation.app-cleanup.v1").put("task_id",TASK).put("worker_generation",GEN).put("scope_token",TOKEN)
          .put("app_uid",10481).put("app_pid",29884).put("app_start_ticks",209401469L).put("boot_id",BOOT).put("identity_sha256",identity.sha256)
          .put("direct_process_exit_observed",true).put("cleanup_known",true).put("finisher_submitted_monotonic_ns",submitted)
          .put("finisher_deadline_monotonic_ns",deadline).put("native_cleanup",bound);
        return new OwnedGenerationScope.Cleanup(true,true,false,a);
    }
    static final class EngineFixture implements AutoCloseable {
        final LocalModelEngine engine;final LocalModelEngine.TaskExternalLease lease;
        final ThreadPoolExecutor executor=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<Runnable>());
        final FakeProcess process=new FakeProcess(false);final Object handle;final AtomicReference<Object> active,global;
        @SuppressWarnings("unchecked") EngineFixture()throws Exception{
            Class<?> unsafeClass=Class.forName("sun.misc.Unsafe");Field f=unsafeClass.getDeclaredField("theUnsafe");f.setAccessible(true);Object unsafe=f.get(null);
            engine=(LocalModelEngine)unsafeClass.getMethod("allocateInstance",Class.class).invoke(unsafe,LocalModelEngine.class);
            set(engine,"active",new AtomicReference<LocalModelEngine.RunHandle>());set(engine,"warmActive",new AtomicReference<LocalModelEngine.WarmTask>());
            set(engine,"closed",new AtomicBoolean(false));set(engine,"executor",executor);
            Constructor<LocalModelEngine.TaskExternalLease> c=LocalModelEngine.TaskExternalLease.class.getDeclaredConstructor(LocalModelEngine.class,String.class);c.setAccessible(true);
            lease=c.newInstance(engine,TASK);handle=field(lease,"handle");active=(AtomicReference<Object>)field(engine,"active");global=(AtomicReference<Object>)field(LocalModelEngine.class,"PROCESS_ACTIVE");
            ok(global.get()==null,"isolated host process slot");active.set(handle);global.set(handle);
            OwnedWorkerCancellation cancellation=lease.prepareRequest(GEN,TOKEN);lease.attach(process,cancellation);lease.endRequests();
        }
        TaskCancellationQueue.Ticket ticket()throws Exception{return (TaskCancellationQueue.Ticket)field(handle,"cancelTicket");}
        public void close()throws Exception{ticket().awaitDrain(1000);executor.shutdownNow();executor.awaitTermination(1,TimeUnit.SECONDS);global.compareAndSet(handle,null);active.set(null);}
    }
    public static void main(String[] argv){
        try{run(Paths.get(argv[0]),Paths.get(argv[1]));System.exit(0);}
        catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
    static void run(Path manifestPath,Path output)throws Exception{
        final JSONObject manifest=new JSONObject(new String(Files.readAllBytes(manifestPath),StandardCharsets.UTF_8));final Inputs actual=new Inputs(manifest);
        test("actual failed 159 result/pending/worker/aggregate/request chain",()->{
            ok(actual.original()==2097332875427281L,"original 22s finisher deadline retained");
            JSONObject a=obj(actual.a),b=obj(actual.b);ok(!a.getBoolean("cleanup_known")&&!a.getBoolean("native_contract_valid"),"failed aggregate stays failed");
            ok(b.getString("status").equals("blocked")&&!b.getBoolean("completion_verified"),"actual task stays blocked");
            ok(b.has("external_model")&&!b.has("external_model_used"),"real business producer key");
            ok(obj(actual.p).getInt("display_id")==0&&obj(actual.p).isNull("display_lease_sha256"),"real pre-observation pending shape");
        });
        test("actual late native cancelled terminal/control remains distinct",()->{
            Map<String,Object> n=Mobi047Contract.terminal(actual.terminal,actual.task,30326,3,2,143);
            ok("cancelled".equals(n.get("status")),"cancelled is not closed");String[] lines=new String(actual.control,StandardCharsets.UTF_8).split("\n");
            Mobi047Contract.terminalFrame(Mobi047Contract.frame(lines[lines.length-1].getBytes(StandardCharsets.UTF_8)),actual.task,actual.terminal,(String)n.get("status"),(String)n.get("error"));
            ok(!Boolean.TRUE.equals(n.get("request_in_flight"))&&Boolean.TRUE.equals(n.get("runtime_joined")),"actual late runtime joined");
        });
        for(final String key:new String[]{"task_id","worker_generation","logical_task_generation","display_lease_sha256"})rejects("foreign aggregate "+key,()->{
            Inputs v=new Inputs(manifest);v.aggregate(obj(v.a).put(key,"00000000000000000000000000000000"));v.original();});
        for(final String key:new String[]{"cleanup_known","native_contract_valid","business_completion_verified","external_model_used","automatic_retry","automatic_restart"})rejects("aggregate outcome cannot change "+key,()->{
            Inputs v=new Inputs(manifest);v.aggregate(obj(v.a).put(key,true));v.original();});
        rejects("foreign actual business terminal reference",()->{Inputs v=new Inputs(manifest);JSONObject b=obj(v.b);b.getJSONObject("model_session").put("app_receipt_sha256",String.join("",Collections.nCopies(64,"0")));v.b=bytes(b);v.original();});
        rejects("business native exit cannot become success",()->{Inputs v=new Inputs(manifest);v.b=bytes(obj(v.b).put("status","done"));v.original();});
        rejects("business external model cannot become local",()->{Inputs v=new Inputs(manifest);v.b=bytes(obj(v.b).put("external_model",true));v.original();});
        rejects("original request acceptance cannot be synthesized",()->{Inputs v=new Inputs(manifest);JSONObject a=obj(v.a);a.getJSONArray("requests").getJSONObject(2).put("accepted",true);v.aggregate(a);v.original();});
        rejects("original request order cannot change",()->{Inputs v=new Inputs(manifest);JSONObject a=obj(v.a);a.getJSONArray("requests").getJSONObject(1).put("request_sequence",3);v.aggregate(a);v.original();});
        rejects("original finisher clock cannot be reset",()->{Inputs v=new Inputs(manifest);v.aggregate(obj(v.a).put("finisher_deadline_monotonic_ns",2097332875427282L));v.original();});
        rejects("original pending scope cannot change",()->{Inputs v=new Inputs(manifest);v.p=bytes(obj(v.p).put("scope_token","00000000000000000000000000000000"));v.original();});
        test("new recovery window is bounded and not task extension",()->Mobi047LateRecovery.window(100,8000000100L,101));
        rejects("expired recovery window",()->Mobi047LateRecovery.window(100,8000000100L,8000000100L));
        rejects("queue delay is spent",()->Mobi047LateRecovery.window(100,8000000100L,9000000100L));
        rejects("recovery window cannot be extended",()->Mobi047LateRecovery.window(100,9000000100L,101));
        rejects("recovery clock reversal",()->Mobi047LateRecovery.window(100,8000000100L,99));
        test("exact held Process exit is separately observed",()->{FakeProcess p=new FakeProcess(false);ok(Mobi047LateRecovery.exited(p)==143&&p.maxWait==0,"zero-wait original Process observation");ok(p.destroyCalls==0&&p.forceCalls==0,"no signal authority added");});
        rejects("live Process cannot be reaped",()->Mobi047LateRecovery.exited(new FakeProcess(true)));
        rejects("waitFor false is not absence",()->{FakeProcess p=new FakeProcess(false);p.waitObserved=false;Mobi047LateRecovery.exited(p);});
        final WorkerGenerationProof.Identity identity=actual.identity();final long submitted=10000000000L,deadline=submitted+Mobi047LateRecovery.WINDOW_NANOS;
        final OwnedGenerationScope.Cleanup proof=scope(identity,submitted,deadline);
        test("original native scope contract and new window both required",()->Mobi047LateRecovery.scope(proof,identity,submitted,deadline,submitted+300000000L));
        rejects("unknown generation proof stays blocked",()->Mobi047LateRecovery.scope(new OwnedGenerationScope.Cleanup(false,true,false,proof.evidence),identity,submitted,deadline,submitted+1));
        rejects("foreign proof token cannot release original slot",()->{JSONObject e=new JSONObject(proof.evidence.toString()).put("scope_token","00000000000000000000000000000000");Mobi047LateRecovery.scope(new OwnedGenerationScope.Cleanup(true,true,false,e),identity,submitted,deadline,submitted+1);});
        rejects("proof old finisher deadline cannot masquerade as recovery",()->{JSONObject e=new JSONObject(proof.evidence.toString()).put("finisher_deadline_monotonic_ns",2097332875427281L);Mobi047LateRecovery.scope(new OwnedGenerationScope.Cleanup(true,true,false,e),identity,submitted,deadline,submitted+1);});
        test("real engine Stop captures once, lifecycle cancellation does not recover",()->{
            try(EngineFixture f=new EngineFixture()){
                AtomicInteger work=new AtomicInteger(),paint=new AtomicInteger();CountDownLatch block=new CountDownLatch(1),entered=new CountDownLatch(1),done=new CountDownLatch(1);
                f.executor.execute(()->{entered.countDown();try{block.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});ok(entered.await(1,TimeUnit.SECONDS),"serial worker occupied");
                f.lease.retainForUserReconciliation((start,end)->{ok(end-start==Mobi047LateRecovery.WINDOW_NANOS,"one immutable user window");ok(f.lease.retainedReconciliationCurrent(),"same retained original lease");work.incrementAndGet();});
                f.engine.cancelActive();ok(f.ticket().awaitDrain(1000),"original cancellation work drained");ok(work.get()==0,"lifecycle no recovery");
                long before=System.nanoTime();f.engine.cancelActiveFromUser(()->{paint.incrementAndGet();done.countDown();});f.engine.cancelActiveFromUser(()->paint.addAndGet(100));
                ok(System.nanoTime()-before<500000000L,"Stop does not await native IO");ok(f.executor.getQueue().size()==1,"duplicate user Stop cannot queue/extend current recovery");
                block.countDown();ok(done.await(2,TimeUnit.SECONDS),"user recovery finished callback");ok(work.get()==1&&paint.get()==1,"one recovery and one presentation notification");
                ok(f.process.destroyCalls==0&&f.process.forceCalls==0,"exited held Process not signalled");
                rejects("missing durable late proof does not retire",()->f.lease.retireRequest(f.process,true,143,proof,false));
                rejects("foreign Process does not retire",()->f.lease.retireRequest(new FakeProcess(false),true,143,proof,true));
                rejects("unknown scope does not retire",()->f.lease.retireRequest(f.process,true,143,new OwnedGenerationScope.Cleanup(false,true,false,proof.evidence),true));
                f.lease.retireRequest(f.process,true,143,proof,true);ok(!f.lease.requestPending(),"only fully proved request retired");
                f.lease.releaseAfterTerminalPublication(true);ok(f.global.get()==null&&f.active.get()==null,"retained process slot released after durable proof");
                f.engine.cancelActiveFromUser(()->paint.addAndGet(100));ok(work.get()==1,"released task cannot reconcile again");
            }
        });
        test("captured recovery cannot affect a replacement owner",()->{
            try(EngineFixture f=new EngineFixture()){
                CountDownLatch block=new CountDownLatch(1),entered=new CountDownLatch(1),paint=new CountDownLatch(1);AtomicInteger work=new AtomicInteger();
                f.executor.execute(()->{entered.countDown();try{block.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});ok(entered.await(1,TimeUnit.SECONDS),"serial worker blocked");
                f.lease.retainForUserReconciliation((s,e)->work.incrementAndGet());f.engine.cancelActiveFromUser(()->paint.countDown());
                Constructor<LocalModelEngine.RunHandle> constructor=LocalModelEngine.RunHandle.class.getDeclaredConstructor();constructor.setAccessible(true);
                Object replacement=constructor.newInstance();f.global.set(replacement);block.countDown();ok(paint.await(2,TimeUnit.SECONDS),"stale owner callback drained");
                ok(work.get()==0&&f.global.get()==replacement,"replacement owner unchanged");f.global.set(f.handle);
            }
        });
        test("executor rejection preserves retained owner",()->{
            try(EngineFixture f=new EngineFixture()){
                AtomicInteger work=new AtomicInteger();f.lease.retainForUserReconciliation((s,e)->work.incrementAndGet());f.executor.shutdown();
                f.engine.cancelActiveFromUser(null);ok(f.global.get()==f.handle&&f.lease.requestPending()&&work.get()==0,"rejected recovery cannot release");
                ok(!((AtomicBoolean)field(f.handle,"retainedReconciliationQueued")).get(),"rejected enqueue not stuck as running");
            }
        });
        JSONObject result=new JSONObject().put("schema","hepta.mobi160.late-reap-host-tests.v1").put("passed",true).put("cases",checks.size()).put("assertions",assertions)
                .put("checks",new JSONArray(checks)).put("phone_operations",0).put("native_helper_executions",0)
                .put("actual_original_inputs",true).put("held_process_fixture","host FakeProcess; not a phone PID")
                .put("scope_fixture","host-authored complete helper JSON checked by unchanged production WorkerGenerationProof")
                .put("android_or_production_class_shadows",false).put("live_user_stop_verified_on_phone",false);
        Files.write(output,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
