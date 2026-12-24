package org.trillionnium.hepta.local;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.lang.reflect.Field;
import org.json.*;
public final class OwnedDirectForceHost {
 static final String G="11111111111111111111111111111111",T="22222222222222222222222222222222";
 static int cases,checks;static final JSONArray rows=new JSONArray();
 interface Test {void run()throws Exception;}
 static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void test(String n,Test t)throws Exception{t.run();cases++;rows.put(n);}
 static void reject(Test t)throws Exception{boolean no=false;try{t.run();}catch(Exception e){no=true;}ok(no,"expected refusal");}
 static final class Clock implements OwnedWorkerCancellation.Clock {
  final AtomicLong now=new AtomicLong(1000000000000L);public long nanoTime(){return now.get();}
 }
 static final class P extends Process implements AutoCloseable {
  final Clock clock;final PipedInputStream pipe=new PipedInputStream(1024);
  final PipedOutputStream feed;final ByteArrayOutputStream sent=new ByteArrayOutputStream();
  volatile boolean alive=true,earlyWait,closeOnTerm;int term,legacy,code=137;
  volatile CountDownLatch aliveEntered,aliveProceed;
  P(Clock c)throws Exception{clock=c;feed=new PipedOutputStream(pipe);}
  public InputStream getInputStream(){return pipe;}public OutputStream getOutputStream(){return sent;}
  public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
  public boolean isAlive(){
   CountDownLatch entered=aliveEntered,proceed=aliveProceed;
   if(entered!=null){entered.countDown();try{if(!proceed.await(2,TimeUnit.SECONDS))throw new AssertionError("alive test release");}
    catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}}
   return alive;
  }
  public int exitValue(){if(alive)throw new IllegalThreadStateException();return code;}
  public int waitFor(){if(alive)throw new IllegalStateException("unbounded wait");return code;}
  public boolean waitFor(long n,TimeUnit u){if(!alive)return true;if(!earlyWait)clock.now.addAndGet(Math.max(0,u.toNanos(n)));return !alive;}
  public void destroy(){term++;if(closeOnTerm)try{close();}catch(Exception x){throw new RuntimeException(x);}}
  public Process destroyForcibly(){legacy++;alive=false;return this;}
  void ready(String g,String t,String pid)throws Exception{
   feed.write(("HEPTA_WARM_READY "+g+" "+t+" "+pid+"\n").getBytes(StandardCharsets.US_ASCII));feed.flush();
  }
  public void close()throws Exception{feed.close();pipe.close();}
 }
 static final class Authority implements OwnedWorkerCancellation.DirectForce {
  final P p;int calls;boolean leaveAlive;CountDownLatch entered,proceed;
  Authority(P p){this.p=p;}
  public void signal(Process actual,long start,long grace,long deadline)throws Exception{
   ok(actual==p,"same Process");ok(grace-start==8000000000L||grace-start==30000000000L,"original grace");
   ok(deadline-grace==8000000000L,"original force window");calls++;
   if(entered!=null){entered.countDown();ok(proceed.await(2,TimeUnit.SECONDS),"test release");}
   if(!leaveAlive)p.alive=false;
  }
  public String evidence(){return "{\"host_fake_authority\":true}";}
 }
 static void waitReady(WarmProcessSession s,OwnedWorkerCancellation c,boolean expected)throws Exception{
  Field f=WarmProcessSession.class.getDeclaredField("readerFailure");f.setAccessible(true);
  long end=System.nanoTime()+2000000000L;
  while(System.nanoTime()<end&&!c.snapshot().directForceBound&&((AtomicReference<?>)f.get(s)).get()==null)Thread.sleep(1);
  ok(c.snapshot().directForceBound==expected,"eager READY binding");
  if(!expected)ok(((AtomicReference<?>)f.get(s)).get()!=null,"reader refusal");
 }
 static OwnedWorkerCancellation make(P p,Clock c,boolean warm){
  OwnedWorkerCancellation x=warm?OwnedWorkerCancellation.forWarmNpu(G,T,c):new OwnedWorkerCancellation(G,T,c);
  x.attachDirectForceRequired(p,G,T);return x;
 }
 static WarmProcessSession session(P p,OwnedWorkerCancellation c,Authority a){
  return new WarmProcessSession(p,G,T,c,(actual,pid)->{ok(actual==p&&pid==12345,"READY tuple");return a;});
 }
 static void control()throws Exception{
  for(boolean warm:new boolean[]{false,true})test("ready_then_stop_"+warm,()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,warm);Authority a=new Authority(p);
    WarmProcessSession s=session(p,c,a);p.ready(G,T,"12345");waitReady(s,c,true);
    c.cancel();OwnedWorkerCancellation.Exit e=c.awaitCancellation();c.awaitCancellation();
    ok(e.observed&&e.code==137&&e.forceSent,"native proof plus original wait");
    ok(a.calls==1&&p.term==1&&p.legacy==0,"one native force, no Java fallback");
    ok(p.sent.size()==0,"Stop before exchange sends no RUN");
    ok(clock.now.get()==1000000000000L+(warm?30000000000L:8000000000L),"original grace not reset");
   }
  });
  test("stop_while_READY_factory_in_flight_binds_original",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    CountDownLatch entered=new CountDownLatch(1),proceed=new CountDownLatch(1);
    WarmProcessSession s=new WarmProcessSession(p,G,T,c,(actual,pid)->{
     ok(actual==p&&pid==12345,"exact pipe READY");
     entered.countDown();ok(proceed.await(2,TimeUnit.SECONDS),"READY factory release");return a;
    });
    p.ready(G,T,"12345");ok(entered.await(2,TimeUnit.SECONDS),"READY factory began");
    c.cancel();ok(p.term==1&&c.snapshot().terminationStarted,"Stop began original clock while binding");
    proceed.countDown();waitReady(s,c,true);
    OwnedWorkerCancellation.Exit e=c.awaitCancellation();
    ok(e.observed&&a.calls==1&&p.legacy==0&&p.sent.size()==0,"bound Stop without RUN");
    ok(clock.now.get()==1008000000000L,"binding did not reset grace");
   }
  });
  test("READY_after_force_once_refuses_rebinding",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    CountDownLatch entered=new CountDownLatch(1),proceed=new CountDownLatch(1);
    WarmProcessSession s=new WarmProcessSession(p,G,T,c,(actual,pid)->{
     entered.countDown();ok(proceed.await(2,TimeUnit.SECONDS),"late READY release");return a;
    });
    p.ready(G,T,"12345");ok(entered.await(2,TimeUnit.SECONDS),"late READY factory began");
    OwnedWorkerCancellation.Exit first=c.awaitCancellation();
    ok(!first.observed&&a.calls==0&&c.snapshot().forceAttempts==1,"no unbound native signal");
    proceed.countDown();waitReady(s,c,false);c.awaitCancellation();
    ok(a.calls==0&&c.snapshot().forceAttempts==1&&p.legacy==0,"late READY cannot reset once");
   }
  });
  test("stop_before_ready_pipe_closed_refuses",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    p.closeOnTerm=true;OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    WarmProcessSession s=session(p,c,a);c.cancel();waitReady(s,c,false);
    OwnedWorkerCancellation.Exit e=c.awaitCancellation();
    ok(!e.observed&&!e.forceSent&&a.calls==0&&p.legacy==0,"no invented PID authority");
    ok(c.snapshot().signalError.contains("READY"),"explicit missing binding");
   }
  });
  for(String pid:new String[]{"1","2147483648"})test("ready_pid_refused_"+pid,()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    WarmProcessSession s=session(p,c,a);p.ready(G,T,pid);waitReady(s,c,false);c.awaitCancellation();
    ok(a.calls==0&&p.legacy==0,"no wrong PID force");
   }
  });
  test("ready_foreign_task_refused",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    WarmProcessSession s=session(p,c,a);p.ready(G,"33333333333333333333333333333333","12345");
    waitReady(s,c,false);c.awaitCancellation();ok(a.calls==0,"no foreign task force");
   }
  });
  test("ready_identity_factory_refused",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);
    WarmProcessSession s=new WarmProcessSession(p,G,T,c,(actual,pid)->{throw new IOException("early identity mismatch");});
    p.ready(G,T,"12345");waitReady(s,c,false);c.awaitCancellation();ok(!c.snapshot().forceReturned,"bad early identity");
   }
  });
  test("original_process_cannot_rebind",()->{
   Clock clock=new Clock();try(P p=new P(clock);P other=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);
    reject(()->c.attach(other,G,T));reject(()->c.bindDirectForce(other,new Authority(other)));
   }
  });
  test("early_false_wait_does_not_shorten_grace",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    p.earlyWait=true;OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    c.bindDirectForce(p,a);c.awaitCancellation();ok(a.calls==0&&c.snapshot().forceAttempts==0,"no early force");
   }
  });
  test("expired_original_window_never_dispatches",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);c.bindDirectForce(p,a);
    c.cancel();clock.now.addAndGet(16000000001L);c.awaitCancellation();
    ok(a.calls==0&&!c.snapshot().forceReturned&&p.legacy==0,"expired force refused");
   }
  });
  test("signal_receipt_is_not_exit",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);a.leaveAlive=true;c.bindDirectForce(p,a);
    OwnedWorkerCancellation.Exit e=c.awaitCancellation();
    ok(!e.observed&&e.forceSent&&e.code==null,"signal success never makes exit");
   }
  });
  test("stop_monitor_not_held_by_force_io",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    OwnedWorkerCancellation c=make(p,clock,false);Authority a=new Authority(p);
    a.entered=new CountDownLatch(1);a.proceed=new CountDownLatch(1);c.bindDirectForce(p,a);
    Thread force=new Thread(()->c.awaitCancellation());force.start();
    ok(a.entered.await(2,TimeUnit.SECONDS),"force entered");long start=System.nanoTime();c.cancel();
    ok(System.nanoTime()-start<100000000L,"Stop latch remains prompt");a.proceed.countDown();force.join(2000);
    ok(!force.isAlive()&&a.calls==1,"single bounded native call");
   }
  });
 }
 static WorkerGenerationProof.Identity identity(JSONObject g)throws Exception{
  JSONObject e=g.getJSONObject("owner");
  WorkerGenerationProof.Expected x=new WorkerGenerationProof.Expected(e.getString("task"),e.getString("generation"),
   e.getString("token"),e.getString("boot"),e.getLong("uid"),e.getLong("app_pid"),e.getLong("app_start"));
  return WorkerGenerationProof.identity(g.getString("early_identity").getBytes(StandardCharsets.US_ASCII),x);
 }
 static void bind(JSONObject g,JSONObject r,byte[] claim)throws Exception{
  OwnedWorkerDirectForce.bind(identity(g),g.getString("nonce"),g.getLong("start"),g.getLong("grace"),
   g.getLong("deadline"),g.getLong("submitted"),r,claim);
 }
 static void receipt(String path)throws Exception{
  JSONObject g=new JSONObject(new String(Files.readAllBytes(Paths.get(path)),StandardCharsets.UTF_8));
  JSONObject original=g.getJSONObject("native_receipt");byte[] claim=g.getString("claim").getBytes(StandardCharsets.UTF_8);
  test("force_callback_inflight_is_not_null_helper_absence",()->{
   Clock clock=new Clock();try(P p=new P(clock)){
    File unused=new File("/host-test-unused");
    OwnedWorkerDirectForce force=new OwnedWorkerDirectForce(p,identity(g),unused,unused,unused,unused,unused);
    p.aliveEntered=new CountDownLatch(1);p.aliveProceed=new CountDownLatch(1);
    AtomicReference<Exception> error=new AtomicReference<>();
    long now=System.nanoTime(),start=now-8001000000L,grace=start+8000000000L,deadline=grace+8000000000L;
    Thread call=new Thread(()->{try{force.signal(p,start,grace,deadline);}catch(Exception e){error.set(e);}});
    call.start();ok(p.aliveEntered.await(2,TimeUnit.SECONDS),"callback before helper assignment");
    reject(()->force.requireHelperExited());
    p.alive=false;p.aliveProceed.countDown();call.join(2000);
    ok(!call.isAlive()&&error.get()!=null&&error.get().getMessage().contains("already exited"),"preflight ends without helper");
    force.requireHelperExited();
    JSONObject audit=new JSONObject(force.evidence());
    ok(!audit.getBoolean("helper_started")&&!audit.getBoolean("signal_verified")&&p.legacy==0,"no signal or cleanup claim");
   }
  });
  test("actual_host_native_receipt_pair",()->bind(g,original,claim));
  Object[][] changed={
   {"scope_token","99999999999999999999999999999999"},{"leader_pid",123},{"helper_pid",original.getLong("leader_pid")},
   {"signal",15},{"kill_result",-1},{"kill_errno",3},{"pidfd_opened",false},{"claim_created",false},
   {"kill_attempted",false},{"numeric_pid_signal_used",true},{"group_signal_used",true},
   {"sdk_called",true},{"process_exit_observed",true},{"generation_cleanup_known",true},
   {"ended_monotonic_ns",g.getLong("deadline")},{"signal_monotonic_ns",original.getLong("validated_monotonic_ns")-1},
   {"app_uid",original.getLong("app_uid")+0.5},{"extra_authority",true}
  };
  for(Object[] pair:changed)test("native_receipt_reject_"+pair[0],()->{
   JSONObject r=new JSONObject(original.toString());r.put((String)pair[0],pair[1]);reject(()->bind(g,r,claim));
  });
  test("missing_nested_key_refused",()->{
   JSONObject r=new JSONObject(original.toString());r.remove("claim_sha256");reject(()->bind(g,r,claim));
  });
  test("claim_hash_mismatch_refused",()->reject(()->bind(g,original,(g.getString("claim")+" ").getBytes(StandardCharsets.UTF_8))));
  test("claim_foreign_owner_refused",()->{
   JSONObject c=new JSONObject(g.getString("claim"));c.put("task_id","99999999999999999999999999999999");
   byte[] raw=c.toString().getBytes(StandardCharsets.UTF_8);JSONObject r=new JSONObject(original.toString());
   r.put("claim_sha256",WorkerGenerationProof.sha256(raw));reject(()->bind(g,r,raw));
  });
  test("claim_extra_key_refused",()->{
   JSONObject c=new JSONObject(g.getString("claim"));c.put("retry",true);
   byte[] raw=c.toString().getBytes(StandardCharsets.UTF_8);JSONObject r=new JSONObject(original.toString());
   r.put("claim_sha256",WorkerGenerationProof.sha256(raw));reject(()->bind(g,r,raw));
  });
  test("no_original_grace_reset",()->reject(()->OwnedWorkerDirectForce.timing(100,200,8000000200L,201)));
  test("exact_deadline_refused",()->reject(()->OwnedWorkerDirectForce.timing(100,8000000100L,16000000100L,16000000100L)));
  test("force_receipt_not_generation_proof",()->reject(()->WorkerGenerationProof.bindCleanup(identity(g),
   g.getString("nonce"),g.getLong("submitted"),g.getLong("deadline"),g.getLong("start"),g.getLong("deadline"),
   original,true,0,false)));
 }
 public static void main(String[] args)throws Exception{
  control();receipt(args[0]);
  JSONArray origins=new JSONArray();
  for(Class<?> c:new Class<?>[]{OwnedWorkerCancellation.class,WarmProcessSession.class,OwnedWorkerDirectForce.class,WorkerGenerationProof.class})
   origins.put(new JSONObject().put("class",c.getName()).put("code_source",c.getProtectionDomain().getCodeSource().getLocation().toString()));
  System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("checks",checks).put("case_names",rows)
   .put("code_sources",origins).put("fake_clock_and_Process",true).put("phone_operations",0).toString());
 }
}
