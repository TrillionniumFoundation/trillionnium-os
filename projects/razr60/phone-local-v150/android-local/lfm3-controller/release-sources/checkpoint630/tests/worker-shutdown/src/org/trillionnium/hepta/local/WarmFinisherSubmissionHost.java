package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.LockSupport;
import org.json.*;
import sun.misc.Unsafe;
/** HOST-only asynchronous submit/Future fixture; no Context, native Process or model. */
public final class WarmFinisherSubmissionHost {
 static final Unsafe U;
 static {try{Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);U=(Unsafe)f.get(null);}
 catch(Exception e){throw new ExceptionInInitializerError(e);}}
 static int checks;static boolean fixed;static JSONArray cases=new JSONArray();
 interface Work{void run()throws Exception;}
 static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static Field field(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}
 static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
 static void set(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
 static long number(Object o,String n)throws Exception{return field(o.getClass(),n).getLong(o);}
 static void await(CountDownLatch l,String m)throws Exception{check(l.await(3,TimeUnit.SECONDS),m);}
 static void test(String n,Work w)throws Exception{int before=checks;w.run();cases.put(new JSONObject().put("name",n).put("passed",true).put("checks",checks-before));}
 @SuppressWarnings("unchecked")
 static AtomicReference<LocalModelEngine.RunHandle> processActive()throws Exception{
 return (AtomicReference<LocalModelEngine.RunHandle>)field(LocalModelEngine.class,"PROCESS_ACTIVE").get(null);}
 static final class Pool extends ThreadPoolExecutor {
  final CountDownLatch blocked=new CountDownLatch(1),release=new CountDownLatch(1),submitted=new CountDownLatch(1);
  final AtomicInteger attempts=new AtomicInteger(),accepted=new AtomicInteger(),runs=new AtomicInteger(),shutdowns=new AtomicInteger();
  final List<long[]> observed=Collections.synchronizedList(new ArrayList<long[]>());
  final Set<Runnable> finishers=Collections.newSetFromMap(new ConcurrentHashMap<Runnable,Boolean>());
  volatile LocalModelEngine.WarmTask task;volatile boolean rejectFirst;
  Pool()throws Exception{
   super(1,1,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<Runnable>(),
    r->{Thread t=new Thread(r,"host-finisher-pool");t.setDaemon(true);return t;});
   super.execute(()->{blocked.countDown();try{release.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});
   await(blocked,"real queue blocker started");
  }
  @Override public void execute(Runnable r){
   int n=attempts.incrementAndGet();
   try{observed.add(new long[]{number(task,"finisherSubmittedNanos"),number(task,"finisherDeadlineNanos"),System.nanoTime()});}
   catch(Exception e){throw new RuntimeException(e);}
   if(rejectFirst&&n==1){submitted.countDown();throw new RejectedExecutionException("authored first refusal");}
   finishers.add(r);super.execute(r);accepted.incrementAndGet();submitted.countDown();
  }
  @Override protected void beforeExecute(Thread t,Runnable r){if(finishers.contains(r))runs.incrementAndGet();super.beforeExecute(t,r);}
  @Override public void shutdown(){shutdowns.incrementAndGet();super.shutdown();}
 }
 static final class Slot implements AutoCloseable {
  final LocalModelEngine engine;final LocalModelEngine.WarmTask task;final LocalModelEngine.RunHandle owner;
  final Pool pool;final LocalInference.TaskCleanup authored;final long window;
  @SuppressWarnings("unchecked")
  Slot(String compute)throws Exception{
   engine=(LocalModelEngine)U.allocateInstance(LocalModelEngine.class);pool=new Pool();
   set(engine,"executor",pool);set(engine,"active",new AtomicReference<LocalModelEngine.RunHandle>());
   set(engine,"warmActive",new AtomicReference<LocalModelEngine.WarmTask>());set(engine,"closed",new AtomicBoolean());
   LocalRuntimeConfig cfg="npu".equals(compute)?LocalRuntimeConfig.defaults():new LocalRuntimeConfig("gpu",8192,4);
   LocalModelEngine.RuntimeGeneration runtime=new LocalModelEngine.RuntimeGeneration(cfg,null,null,null);set(engine,"runtime",runtime);
   Constructor<LocalModelEngine.WarmTask> c=LocalModelEngine.WarmTask.class.getDeclaredConstructor(LocalModelEngine.class,String.class,LocalModelEngine.RuntimeGeneration.class);
   c.setAccessible(true);task=c.newInstance(engine,"11111111111111111111111111111111",runtime);
   owner=(LocalModelEngine.RunHandle)get(task,"owner");pool.task=task;set(owner,"runtime",runtime);
   ((AtomicReference<LocalModelEngine.RunHandle>)get(engine,"active")).set(owner);
   ((AtomicReference<LocalModelEngine.WarmTask>)get(engine,"warmActive")).set(task);
   check(processActive().compareAndSet(null,owner),"process slot initially empty");
   window=TimeUnit.MILLISECONDS.toNanos("npu".equals(compute)?44000:22000);
   authored=new LocalInference.TaskCleanup(false,false,false,null,task.generation(),task.taskId,false,null);
  }
  Future<?> future()throws Exception{synchronized(task){return (Future<?>)get(task,"finisher");}}
  long submitted()throws Exception{synchronized(task){return number(task,"finisherSubmittedNanos");}}
  long deadline()throws Exception{synchronized(task){return number(task,"finisherDeadlineNanos");}}
  void timing(boolean ready)throws Exception{
   long s=submitted(),d=deadline();long[] at=pool.observed.get(0);
   check(at[0]==s&&at[1]==d,"clock published before Executor.execute");
   if(ready){check(s>0&&d>s,"positive clock");check(d-s==window,"44s NPU/22s default unchanged");
    check(at[2]>=s&&System.nanoTime()<d,"queue consumes original window");
    long p=WorkerGenerationProof.cleanupDeadline(System.nanoTime(),s,d);check(p<=d&&p>System.nanoTime(),"actual generation deadline accepts");}
   else{check(s==0&&d==0,"baseline close-first clock missing");
    boolean rejected=false;try{WorkerGenerationProof.cleanupDeadline(System.nanoTime(),s,d);}
    catch(java.io.IOException e){rejected=e.getMessage().contains("invalid original finisher deadline");}
    check(rejected,"actual generation deadline refuses missing clock");}
  }
  void drain()throws Exception{
   // Real queued lambda returns prepublished authored unknown; no cleanup receipt is fabricated.
   set(task,"cleanup",authored);pool.release.countDown();
   Future<?> f=future();if(f!=null)check(f.get(3,TimeUnit.SECONDS)==authored,"same Future returns authored unknown");
   if(!pool.isShutdown())engine.close();check(pool.awaitTermination(3,TimeUnit.SECONDS),"queue drains after orderly shutdown");
  }
  public void close()throws Exception{
   set(task,"cleanup",authored);pool.release.countDown();pool.shutdownNow();
   check(pool.awaitTermination(3,TimeUnit.SECONDS),"fixture pool terminated");
   check(processActive().compareAndSet(owner,null),"fixture slot identity preserved");
  }
 }
 static final class Caller {
  final CountDownLatch entered=new CountDownLatch(1);final AtomicBoolean interruptFlag=new AtomicBoolean();
  final FutureTask<LocalInference.TaskCleanup> value;final Thread thread;
  Caller(Slot s){value=new FutureTask<LocalInference.TaskCleanup>(()->{entered.countDown();
   try{return s.engine.finishWarmTask(s.task);}finally{interruptFlag.set(Thread.currentThread().isInterrupted());}});
   thread=new Thread(value,"host-end-caller");thread.setDaemon(true);thread.start();}
  void waiting()throws Exception{await(entered,"caller entered");long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
   while(!value.isDone()&&thread.getState()!=Thread.State.TIMED_WAITING&&thread.getState()!=Thread.State.WAITING&&System.nanoTime()<end)
    LockSupport.parkNanos(1000000L);
   check(!value.isDone()&&(thread.getState()==Thread.State.TIMED_WAITING||thread.getState()==Thread.State.WAITING),"real caller waits on queued Future");}
  LocalInference.TaskCleanup result()throws Exception{return value.get(3,TimeUnit.SECONDS);}
 }
 static void closeFirst(String compute)throws Exception{
  try(Slot s=new Slot(compute)){
   s.engine.close();
   check(s.pool.attempts.get()==1&&s.pool.accepted.get()==1,"close submits one asynchronous Future");
   check(s.future()!=null&&!s.future().isDone()&&s.pool.runs.get()==0,"finisher queued behind actual blocker");
   check(s.pool.isShutdown()&&s.pool.shutdowns.get()==1,"close shuts down after submit");
   s.timing(fixed);Future<?> f=s.future();long a=s.submitted(),b=s.deadline();s.engine.close();
   check(s.pool.attempts.get()==1&&s.future()==f&&s.pool.shutdowns.get()==1,"repeated close is idempotent");
   check(a==s.submitted()&&b==s.deadline(),"repeated close cannot renew clock");
   s.drain();check(s.pool.runs.get()==1,"one submitted lambda actually executes");
  }
 }
 static void endFirst(String compute)throws Exception{
  try(Slot s=new Slot(compute)){
   Caller c=new Caller(s);await(s.pool.submitted,"endTask submitted");c.waiting();s.timing(true);
   Future<?> f=s.future();long a=s.submitted(),b=s.deadline();s.engine.close();
   check(s.pool.attempts.get()==1&&s.future()==f,"close reuses endTask Future");
   check(a==s.submitted()&&b==s.deadline(),"close preserves endTask clock");
   check(s.pool.isShutdown()&&s.pool.runs.get()==0,"close cannot execute queued task on caller");
   s.drain();check(c.result()==s.authored,"endTask returns original Future value");
   check(s.pool.runs.get()==1,"end/close overlap executes once");
  }
 }
 static void closeThenEnd()throws Exception{
  try(Slot s=new Slot("npu")){
   s.engine.close();s.timing(fixed);Future<?> f=s.future();long a=s.submitted(),b=s.deadline();
   Caller c=new Caller(s);await(c.entered,"post-close endTask entered");LocalInference.TaskCleanup early=null;
   if(fixed)c.waiting();else early=c.result();
   check(s.future()==f&&s.pool.attempts.get()==1,"post-close endTask reuses queued Future");
   check(a==s.submitted()&&b==s.deadline(),"post-close endTask cannot reset clock");
   if(!fixed)check(early!=s.authored&&!early.cleanupKnown&&early.receiptSha256==null,"baseline zero wait returns unknown before queued finisher");
   s.drain();if(fixed)check(c.result()==s.authored,"fixed post-close endTask sees real Future result");
  }
 }
 static void twoEndCallers()throws Exception{
  try(Slot s=new Slot("npu")){
   Caller a=new Caller(s);await(s.pool.submitted,"first caller submitted");a.waiting();
   Future<?> f=s.future();long start=s.submitted(),deadline=s.deadline();Caller b=new Caller(s);b.waiting();
   check(s.pool.attempts.get()==1&&s.future()==f,"two actual callers share one Future");
   check(start==s.submitted()&&deadline==s.deadline(),"second caller retains original clock");
   s.engine.close();s.drain();check(a.result()==s.authored&&b.result()==s.authored,"both callers see same completed object");
   check(s.pool.runs.get()==1,"two callers run one finisher");
  }
 }
 static void rejectedEndThenClose()throws Exception{
  try(Slot s=new Slot("npu")){
   s.pool.rejectFirst=true;LocalInference.TaskCleanup one=s.engine.finishWarmTask(s.task);
   check(!one.cleanupKnown&&one.receiptSha256==null&&s.future()==null,"rejected submission stays unknown");
   s.timing(true);long a=s.submitted(),b=s.deadline();
   LocalInference.TaskCleanup two=s.engine.finishWarmTask(s.task);
   check(!two.cleanupKnown&&s.pool.attempts.get()==1,"repeated endTask refuses resubmission");
   check(a==s.submitted()&&b==s.deadline(),"rejection cannot reset clock");
   Throwable error=null;try{s.engine.close();}catch(Throwable t){error=t;}
   if(fixed){
    check(error instanceof IllegalStateException,"close refuses earlier attempted submission");
    check(s.pool.attempts.get()==1&&s.pool.accepted.get()==0&&s.future()==null,"close cannot retry rejected endTask");
    check(s.pool.isShutdown()&&s.pool.shutdowns.get()==1,"close rejection still shuts down");
   }else{
    check(error==null&&s.pool.attempts.get()==2&&s.pool.accepted.get()==1,"baseline close bypasses attempted-once guard");
    check(s.future()!=null,"baseline later submit creates Future");
   }
   s.engine.close();check(s.pool.shutdowns.get()==1,"repeat close after refusal stays idempotent");
   check(a==s.submitted()&&b==s.deadline(),"close refusal keeps attempted clock");s.drain();
  }
 }
 static void rejectedClose()throws Exception{
  try(Slot s=new Slot("npu")){
   s.pool.rejectFirst=true;Throwable error=null;try{s.engine.close();}catch(Throwable t){error=t;}
   check(error instanceof RejectedExecutionException,"first close surfaces executor rejection");
   check(s.pool.attempts.get()==1&&s.pool.accepted.get()==0&&s.future()==null,"no Future accepted");
   s.timing(fixed);
   check(s.pool.isShutdown()==fixed&&s.pool.shutdowns.get()==(fixed?1:0),"candidate closes executor on submit rejection");
   s.engine.close();check(s.pool.attempts.get()==1,"repeat close cannot resubmit");
   check(s.pool.shutdowns.get()==(fixed?1:0),"closed flag protects shutdown order");
   set(s.task,"cleanup",s.authored);s.pool.release.countDown();if(!s.pool.isShutdown())s.pool.shutdown();
   check(s.pool.awaitTermination(3,TimeUnit.SECONDS),"rejected-close fixture drains");
  }
 }
 static void interruptedEnd()throws Exception{
  try(Slot s=new Slot("npu")){
   Caller c=new Caller(s);await(s.pool.submitted,"interrupt caller submitted");c.waiting();
   Future<?> f=s.future();long a=s.submitted(),b=s.deadline();c.thread.interrupt();
   LocalInference.TaskCleanup value=c.result();
   check(!value.cleanupKnown&&value.receiptSha256==null,"interrupted caller keeps unknown result");
   check(c.interruptFlag.get(),"caller interrupt flag restored");
   check(s.future()==f&&!f.isCancelled(),"interruption does not cancel finisher Future");
   s.engine.close();check(s.future()==f&&s.pool.attempts.get()==1,"close reuses interrupted caller Future");
   check(a==s.submitted()&&b==s.deadline(),"interrupt/close do not extend clock");
   s.drain();check(s.pool.runs.get()==1,"one orderly finisher after interruption");
  }
 }
 static void noWarmClose()throws Exception{
  try(Slot s=new Slot("npu")){
   ((AtomicReference<?>)get(s.engine,"warmActive")).set(null);((AtomicReference<?>)get(s.engine,"active")).set(null);
   s.engine.close();s.engine.close();
   check(s.pool.attempts.get()==0&&s.pool.shutdowns.get()==1,"empty close has no finisher and one shutdown");
   check(s.submitted()==0&&s.deadline()==0,"empty close does not manufacture clock");
   s.pool.release.countDown();check(s.pool.awaitTermination(3,TimeUnit.SECONDS),"empty-close queue drains");
  }
 }
 static void completedValue()throws Exception{
  try(Slot s=new Slot("npu")){
   Caller c=new Caller(s);await(s.pool.submitted,"completion submitted");c.waiting();s.engine.close();s.drain();
   check(c.result()==s.authored,"original completion observed");Future<?> f=s.future();long a=s.submitted(),b=s.deadline();
   check(s.engine.finishWarmTask(s.task)==s.authored,"already completed cleanup returned directly");s.engine.close();
   check(s.future()==f&&s.pool.attempts.get()==1&&s.pool.runs.get()==1,"completed cleanup cannot resubmit");
   check(a==s.submitted()&&b==s.deadline(),"completed cleanup keeps clock");
  }
 }
 public static void main(String[] args)throws Exception{
  check(args.length==3,"mode and two CodeSource paths");fixed=Boolean.parseBoolean(args[0]);
  String engineOrigin=new java.io.File(args[1]).getCanonicalPath(),supportOrigin=new java.io.File(args[2]).getCanonicalPath();
  JSONObject origins=new JSONObject();
  for(Class<?> c:new Class<?>[]{LocalModelEngine.class,LocalModelEngine.WarmTask.class,LocalModelEngine.RunHandle.class,
    LocalModelEngine.RuntimeGeneration.class,OwnedWorkerCancellation.class,WorkerGenerationProof.class,
    LocalInference.TaskCleanup.class,TaskCancellationQueue.class}){
   String actual=new java.io.File(c.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalPath();
   boolean family=c.getName().equals(LocalModelEngine.class.getName())||c.getName().startsWith(LocalModelEngine.class.getName()+"$");
   check(actual.equals(family?engineOrigin:supportOrigin),"CodeSource "+c.getName());origins.put(c.getName(),actual);
  }
  test("close_first_npu_44s",()->closeFirst("npu"));test("close_first_gpu_22s",()->closeFirst("gpu"));
  test("end_then_close_npu_44s",()->endFirst("npu"));test("end_then_close_gpu_22s",()->endFirst("gpu"));
  test("close_then_end_same_future",()->closeThenEnd());test("two_end_callers_share_future",()->twoEndCallers());
  test("rejected_end_then_close_once",()->rejectedEndThenClose());test("rejected_close_shutdown",()->rejectedClose());
  test("interrupted_end_then_close",()->interruptedEnd());test("no_warm_task_close",()->noWarmClose());
  test("completed_cleanup_reused",()->completedValue());
  System.out.println(new JSONObject().put("schema","hepta.engine586.warm-finisher-submission.host.v1")
   .put("passed",true).put("candidate_mode",fixed).put("cases",cases.length()).put("checks",checks).put("results",cases)
   .put("production_origins",origins).put("real_thread_pool_and_future",true)
   .put("unsafe_scope","Only engine carrier allocation bypasses Android Context; actual task constructor and submit/close/finishWarmTask methods execute.")
   .put("authored_unknown_cleanup_only",true).put("native_cleanup_body_exercised",false)
   .put("os_processes_started",0).put("phone_operations",0).put("model_requests",0).put("current987_cause_claimed",false));
 }
}
