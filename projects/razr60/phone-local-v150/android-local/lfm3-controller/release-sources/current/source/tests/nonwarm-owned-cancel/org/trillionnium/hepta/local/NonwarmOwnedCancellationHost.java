package org.trillionnium.hepta.local;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;
import sun.misc.Unsafe;

/** Development HOST test: real candidate methods, fixed current589 support JAR.
 * The ForceAction below is a test port, not an Android/native-helper execution. */
public final class NonwarmOwnedCancellationHost {
    static final String ID="11111111111111111111111111111111",OTHER="22222222222222222222222222222222";
    static int checks;static final JSONArray rows=new JSONArray();
    interface Work{void run()throws Exception;}
    static void need(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static void test(String name,Work work)throws Exception{int start=checks;work.run();rows.put(new JSONObject().put("name",name).put("passed",true).put("checks",checks-start));}
    static void reject(Work w,String why)throws Exception{boolean rejected=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}need(rejected,why);}
    static class Clock implements OwnedWorkerCancellation.Clock{volatile long now=1000000000L;public long nanoTime(){return now;}}
    static class Child extends Process{
        final Clock clock;volatile boolean alive=true;boolean onTerm,early,boundaryExit;int terms,code;long firstTerm;
        Child(Clock c){clock=c;}
        public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
        public int waitFor()throws InterruptedException{if(alive)throw new IllegalStateException("unbounded fixture wait");return code;}
        public boolean waitFor(long value,TimeUnit unit)throws InterruptedException{
            if(Thread.interrupted())throw new InterruptedException("fixture interrupt");
            if(!alive)return true;long n=Math.max(0,unit.toNanos(value));
            if(boundaryExit&&n==0){finish(0);return true;}
            if(!early)clock.now+=n;return !alive;
        }
        public int exitValue(){if(alive)throw new IllegalThreadStateException();return code;}
        public void destroy(){terms++;if(terms==1)firstTerm=clock.now;if(onTerm)finish(143);}
        void finish(int value){code=value;alive=false;}
    }
    static class Force implements OwnedWorkerCancellation.ForceAction{
        final Child child;int calls;boolean finish=true,delivered=true,denied;
        Force(Child p){child=p;}
        public boolean force(Process p,String gen,String owner,long deadline)throws Exception{
            calls++;need(p==child,"exact held Process");need(ID.equals(gen)&&ID.equals(owner),"real request owner");
            need(child.clock.now-child.firstTerm>=2000000000L,"2s grace not shortened");
            need(deadline==child.firstTerm+12000000000L,"one original 12s deadline");
            if(denied)throw new IOException("fixture pidfd rejected");
            if(finish)child.finish(137);return delivered;
        }
    }
    static Object field(Object target,String name)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}
    static void set(Object target,String name,Object value)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
    static LocalModelEngine.RunHandle handle(String id,OwnedWorkerCancellation c,Process p)throws Exception{
        Constructor<LocalModelEngine.RunHandle> ctor=LocalModelEngine.RunHandle.class.getDeclaredConstructor(String.class);
        ctor.setAccessible(true);LocalModelEngine.RunHandle h=ctor.newInstance(id);set(h,"ownedCancellation",c);
        ((AtomicReference<Process>)field(h,"child")).set(p);return h;
    }
    static OwnedWorkerCancellation.Exit stop(LocalModelEngine.RunHandle h,Process p)throws Exception{
        Method m=LocalModelEngine.class.getDeclaredMethod("cancelSingleRequest",LocalModelEngine.RunHandle.class,Process.class);
        m.setAccessible(true);try{return (OwnedWorkerCancellation.Exit)m.invoke(null,h,p);}
        catch(InvocationTargetException e){Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;throw new AssertionError(cause);}
    }
    static JSONObject audit(OwnedWorkerCancellation c)throws Exception{
        Method m=LocalModelEngine.class.getDeclaredMethod("recordCancellation",JSONObject.class,OwnedWorkerCancellation.class);
        m.setAccessible(true);JSONObject out=new JSONObject();m.invoke(null,out,c);return out.getJSONObject("owned_worker_cancellation");
    }
    static OwnedWorkerCancellation single(Clock c){return OwnedWorkerCancellation.forSingleRequest(ID,c);}
    static void bind(OwnedWorkerCancellation c,Force f){c.bindForceAction(f,ID,ID);}
    public static void main(String[] args)throws Exception{
        need(args.length==3,"classes, support JAR, python arguments");
        test("actual_candidate_code_sources",()->{
            for(Class<?> t:new Class<?>[]{LocalModelEngine.class,OwnedWorkerCancellation.class,OwnedGenerationScope.class})
                need(Paths.get(t.getProtectionDomain().getCodeSource().getLocation().toURI()).toString().equals(args[0]),"candidate class "+t.getName());
            need(Paths.get(OwnedNativeForce.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString().equals(args[1]),"unchanged native force support JAR");
        });
        test("preserve_default_and_warm_windows",()->{
            Clock c=new Clock();OwnedWorkerCancellation d=new OwnedWorkerCancellation(ID,OTHER,c),w=OwnedWorkerCancellation.forWarmNpu(ID,OTHER,c),s=single(c);
            need(d.snapshot().cooperativeGraceMillis==8000&&d.snapshot().forceObservationMillis==8000&&d.finishFutureMillis()==22000,"default unchanged");
            need(w.snapshot().cooperativeGraceMillis==30000&&w.snapshot().forceObservationMillis==8000&&w.finishFutureMillis()==44000,"warm unchanged");
            need(s.snapshot().cooperativeGraceMillis==2000&&s.snapshot().forceObservationMillis==10000,"single original 2+10");
            need(s.generation.equals(ID)&&s.taskId.equals(ID)&&s.snapshot().policy.equals("single_diagnostic_request"),"request owner is not new General task");
        });
        test("inherited_destroy_forcibly_never_fakes_force",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);
            OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);
            need(!x.observed&&!x.forceSent&&x.code==null,"inherited force refusal stays unknown");
            need(p.terms==1&&c.snapshot().forceAttempts==1,"no second TERM");
            need(c.snapshot().signalError.contains("native force authority missing"),"explicit error");
        });
        test("bound_force_and_actual_wait",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);
            OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);
            need(x.observed&&x.forceSent&&Integer.valueOf(137).equals(x.code),"wait and signal separate");
            need(p.terms==1&&f.calls==1,"single attempts");
            JSONObject r=audit(c);need(r.getLong("force_observation_ms")==10000&&r.getBoolean("process_exit_observed"),"actual receipt policy and wait");
            need(!r.getBoolean("sdk_cleanup_proven_by_this_object"),"not SDK cleanup");
        });
        test("delivered_signal_without_exit_is_unknown",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);f.finish=false;bind(c,f);
            LocalModelEngine.RunHandle h=handle(ID,c,p);OwnedWorkerCancellation.Exit x=stop(h,p);
            need(x.forceSent&&!x.observed&&x.code==null,"no exit from successful signal");
            need(clock.now-p.firstTerm==12000000000L,"12s total");
            long at=clock.now;stop(h,p);need(clock.now==at&&f.calls==1&&p.terms==1,"duplicate does not renew deadline");
            JSONObject r=audit(c);need(!r.getBoolean("process_exit_observed")&&r.isNull("exit_code"),"unknown in receipt");
        });
        test("denied_force_preserves_error",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);f.denied=true;bind(c,f);
            OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);
            need(!x.observed&&!x.forceSent&&clock.now-p.firstTerm==12000000000L,"denied force consumes original clock");
            need(c.snapshot().signalError.contains("fixture pidfd rejected"),"error retained");
        });
        test("ESRCH_style_no_delivery_does_not_hide_real_exit",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);f.delivered=false;bind(c,f);
            OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);
            need(x.observed&&!x.forceSent&&Integer.valueOf(137).equals(x.code),"observed exit independent from delivered claim");
        });
        test("cooperative_exit_skips_force",()->{
            Clock clock=new Clock();Child p=new Child(clock);p.onTerm=true;OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);
            OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);
            need(x.observed&&!x.forceSent&&Integer.valueOf(143).equals(x.code)&&f.calls==0,"real cooperative exit");
        });
        test("cancel_before_attach_keeps_one_authority",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);
            LocalModelEngine.RunHandle h=handle(ID,c,null);h.cancel();need(c.isCancellationRequested()&&p.terms==0,"no prelaunch signal");
            ((AtomicReference<Process>)field(h,"child")).set(p);OwnedWorkerCancellation.Exit x=stop(h,p);
            need(x.observed&&p.terms==1&&f.calls==1,"captured cancellation applies to original attached Process");
        });
        test("early_wait_does_not_shorten_grace",()->{
            Clock clock=new Clock();Child p=new Child(clock);p.early=true;OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);
            LocalModelEngine.RunHandle h=handle(ID,c,p);OwnedWorkerCancellation.Exit x=stop(h,p);
            need(!x.observed&&f.calls==0,"early false wait is not force authority");
            clock.now+=2000000000L;p.early=false;x=stop(h,p);need(x.observed&&f.calls==1,"same original clock matures");
        });
        test("exit_at_force_boundary_is_observed_first",()->{
            Clock clock=new Clock();Child p=new Child(clock);p.boundaryExit=true;OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);
            OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);need(x.observed&&x.code==0&&f.calls==0,"no force after boundary exit");
        });
        test("foreign_Process_rejected",()->{
            Clock clock=new Clock();Child a=new Child(clock),b=new Child(clock);OwnedWorkerCancellation c=single(clock);
            reject(()->stop(handle(ID,c,a),b),"cannot replace held Process");need(a.terms==0&&b.terms==0,"no effects");
        });
        test("foreign_generation_rejected",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=OwnedWorkerCancellation.forSingleRequest(OTHER,clock);
            reject(()->stop(handle(ID,c,p),p),"wrong request generation");need(p.terms==0,"no effects");
        });
        test("foreign_generic_owner_rejected",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=new OwnedWorkerCancellation(ID,OTHER,clock);
            reject(()->stop(handle(ID,c,p),p),"not same single-request owner");need(p.terms==0,"no effects");
        });
        test("warm_child_handle_not_repurposed",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);
            Constructor<LocalModelEngine.RunHandle> k=LocalModelEngine.RunHandle.class.getDeclaredConstructor(String.class,LocalModelEngine.RunHandle.class);k.setAccessible(true);
            LocalModelEngine.RunHandle child=k.newInstance(ID,handle(OTHER,null,null));set(child,"ownedCancellation",c);
            ((AtomicReference<Process>)field(child,"child")).set(p);
            reject(()->stop(child,p),"no fake General/warm owner");need(p.terms==0,"no effects");
        });
        test("missing_cancellation_rejected",()->{
            Child p=new Child(new Clock());reject(()->stop(handle(ID,null,p),p),"no late unowned fallback");need(p.terms==0,"no effects");
        });
        test("force_binding_must_precede_start_attach",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);c.attach(p,ID,ID);
            reject(()->bind(c,new Force(p)),"late bind rejected");need(p.terms==0,"no effects");
        });
        test("concurrent_Stop_sends_one_TERM",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);c.attach(p,ID,ID);
            LocalModelEngine.RunHandle h=handle(ID,c,p);CountDownLatch ready=new CountDownLatch(12),go=new CountDownLatch(1);
            List<Thread> threads=new ArrayList<>();AtomicReference<Throwable> failure=new AtomicReference<>();
            for(int i=0;i<12;i++){Thread t=new Thread(()->{ready.countDown();try{go.await();h.cancel();}catch(Throwable x){failure.set(x);}});threads.add(t);t.start();}
            need(ready.await(2,TimeUnit.SECONDS),"all cancellation callers ready");go.countDown();for(Thread t:threads)t.join(2000);
            need(failure.get()==null&&threads.stream().noneMatch(Thread::isAlive),"callers finished");
            OwnedWorkerCancellation.Exit x=stop(h,p);need(x.observed&&p.terms==1&&f.calls==1,"same captured owner and clock");
        });
        test("interrupt_stays_unknown",()->{
            Clock clock=new Clock();Child p=new Child(clock);OwnedWorkerCancellation c=single(clock);Force f=new Force(p);bind(c,f);
            Thread.currentThread().interrupt();OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);
            need(Thread.interrupted()&&!x.observed&&!x.forceSent&&f.calls==0,"interruption preserved without success");
        });
        test("scope_audit_is_request_not_General_or_absence",()->{
            Field uf=Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);Unsafe u=(Unsafe)uf.get(null);
            OwnedGenerationScope scope=(OwnedGenerationScope)u.allocateInstance(OwnedGenerationScope.class);
            WorkerGenerationProof.Expected owner=new WorkerGenerationProof.Expected(ID,ID,OTHER,"01234567-89ab-cdef-0123-456789abcdef",1000,101,100);
            File directory=new File("/fixture/files/runs/"+ID);
            OwnedNativeForce force=new OwnedNativeForce(owner,new File("/fixture/files"),directory,new File(directory,"worker-generation.identity"),new File("/fixture/native"));
            set(scope,"expected",owner);set(scope,"identityFile",new File(directory,"worker-generation.identity"));set(scope,"nativeForce",force);
            JSONObject r=scope.singleRequestForceEvidence(ID);
            need(r.getString("owner_kind").equals("diagnostic_request")&&r.getString("request_id").equals(ID),"actual request envelope");
            need(!r.getBoolean("general_task_created")&&!r.getBoolean("generation_absence_proven"),"no manufactured task or cleanup");
            scope.requireSingleRequestHelperExited();
            reject(()->scope.singleRequestForceEvidence(OTHER),"different request refused");
            Child pending=new Child(new Clock());set(force,"helperProcess",pending);
            boolean unknown=false;try{scope.requireSingleRequestHelperExited();}catch(IOException expected){unknown=true;}
            need(unknown,"live exact helper blocks release");pending.finish(0);scope.requireSingleRequestHelperExited();
        });
        test("controlled_HOST_child_force_wait",()->{
            Process p=new ProcessBuilder(args[2],"-I","-B","-c",
                    "import signal,time; signal.signal(signal.SIGTERM,lambda a,b:None); print('ready',flush=True); time.sleep(20)").start();
            try{
                String ready=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8")).readLine();need("ready".equals(ready),"controlled child ready");
                OwnedWorkerCancellation c=OwnedWorkerCancellation.forSingleRequest(ID);AtomicInteger calls=new AtomicInteger();
                c.bindForceAction((actual,g,t,end)->{
                    need(actual==p&&g.equals(ID)&&t.equals(ID),"actual HOST child owner");
                    need(System.nanoTime()<end,"original deadline");calls.incrementAndGet();
                    actual.destroyForcibly();return true; // HOST ProcessImpl port, not Android API/native helper proof.
                },ID,ID);
                long at=System.nanoTime();OwnedWorkerCancellation.Exit x=stop(handle(ID,c,p),p);long elapsed=System.nanoTime()-at;
                need(x.observed&&x.forceSent&&x.code==137&&calls.get()==1,"actual waitFor exit137");
                need(elapsed>=1900000000L&&elapsed<12000000000L,"actual shared 2+10 window");
            }finally{if(p.isAlive()){p.destroyForcibly();p.waitFor(2,TimeUnit.SECONDS);}}
        });
        JSONObject out=new JSONObject().put("schema","hepta.nonwarm589.host-tests.v1").put("passed",true).put("cases",rows.length()).put("checks",checks)
            .put("rows",rows).put("android_native_force_executions",0).put("phone_operations",0).put("controlled_host_child_processes",1);
        System.out.println(out.toString());
    }
}
