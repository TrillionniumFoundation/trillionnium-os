package org.trillionnium.hepta.local;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.PixelFormat;
import android.hardware.display.*;
import android.media.*;
import android.os.*;
import android.os.Process;
import android.system.*;
import android.view.Display;
import java.io.*;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;

/** Normal UI qualification only. No new Android component, Activity launch, app tool or network. */
final class LiteRt021ModelOnlyQualification {
 interface Listener {void onFinished(String taskId,boolean passed,boolean cleanupKnown,String receiptPath,String error);}
 interface Handle {String taskId();void cancel();}
 private static final AtomicReference<Run> ACTIVE=new AtomicReference<Run>();
 private static final String[] NAMES={"case-01-initial","case-02-after-clear","case-03-rejected-completion"};
 private static final String[] SHAS={"cac9ee86e290604e60d4ecdbf7c4ebb4ed2e59c219dd3d343765aa4e56ac6b9d","9b5a39fd0a0ab9f773f2f3d0d549a3a9c4695a64cc2a6ed250f31cdc11595d90","b481f6aa1bfc62e1695016b3e24a68f4c4c28f89a7c247823ea65e8459771620"};
 private static final int[] SIZES={16764,17438,17644};
 static boolean running(){return ACTIVE.get()!=null;}
 /** Read-only UI diagnostics for the one retained run; no cancellation or admission. */
 static String currentStatus(){
  Run run=ACTIVE.get();if(run==null)return "";
  String value="当前内置验证任务："+run.taskId()+"\n退出登记："+(run.slotRetired?"已完成":run.finishing.get()?"正在确认":"仍持有原任务");
  if(run.error!=null)value+="\n错误："+run.error;
  if(run.asyncError.get()!=null)value+="\n异步错误："+run.asyncError.get();
  if(run.receiptFailure!=null)value+="\n收据失败："+run.receiptFailure;
  return value.length()>4096?value.substring(0,4096):value;
 }
 static Handle start(Activity owner,int contextTokens,String name,Listener listener){
  need(Looper.myLooper()==Looper.getMainLooper(),"normal UI thread required");
  need(owner!=null&&owner.getClass()==BackgroundControlActivity.class&&!owner.isFinishing()&&!owner.isDestroyed(),"current BackgroundControlActivity required");
  need(owner.getDisplay()!=null&&owner.getDisplay().getDisplayId()>1,"non-physical controller display required");
  need(contextTokens==2048||contextTokens==4096||contextTokens==8192,"exact 2048, 4096 or 8192 context required");
  int fixture=-1;for(int i=0;i<NAMES.length;i++)if(NAMES[i].equals(name))fixture=i;
  need(fixture>=0&&listener!=null,"one pinned model-only fixture required");
  need(owner.getApplication() instanceof LocalProbeApplication,"normal Application required");
  LocalProbeApplication app=(LocalProbeApplication)owner.getApplication();
  need(app.getPackageName().equals(Application.getProcessName()),"actual main-process model slot required");
  need(ACTIVE.get()==null,"previous qualification still has custody");
  final BackgroundControlEntry controller;
  try{controller=((BackgroundControlActivity)owner).startAttemptEntry();}
  catch(Exception invalid){throw new IllegalStateException("original controller identity changed",invalid);}
  final File evidenceFiles;
  try{evidenceFiles=LiteRt021PrivatePaths.files(app);}
  catch(Exception failure){throw new IllegalStateException("private qualification root unavailable before reservation",failure);}
  LocalModelEngine engine=app.modelEngine();
  LocalModelEngine.RuntimeGeneration baseline=engine.runtimeGeneration();
  LocalModelEngine.ServiceTaskLease lease=app.reserveLiteRtModelOnlyQualification(id(),contextTokens);
  Run run=new Run(owner,app,engine,baseline,lease,contextTokens,fixture,listener,controller,evidenceFiles);
  if(!ACTIVE.compareAndSet(null,run)){run.error="concurrent qualification";run.finish();throw new IllegalStateException(run.error);}
  try{
   lease.cancellation(()->run.signalCancel());
   app.registerActivityLifecycleCallbacks(run.lifecycle);run.lifecycleRegistered=true;
   new Thread(run,"LiteRt021Qualification-"+lease.taskId.substring(0,8)).start();return run;
  }catch(Throwable failure){run.error=String.valueOf(failure);run.finish();throw new IllegalStateException("qualification start failed",failure);}
 }
 private static String id(){return UUID.randomUUID().toString().replace("-","");}
 private static void need(boolean value,String why){if(!value)throw new IllegalStateException(why);}
 private static final class Run implements Runnable,Handle {
  final LocalProbeApplication app;final LocalModelEngine engine;final LocalModelEngine.RuntimeGeneration baseline;
  final LocalModelEngine.ServiceTaskLease lease;final WeakReference<Activity> caller;final Listener listener;
  final int callerTask,callerDisplay,ctx,fixture,uid=Process.myUid(),mainPid=Process.myPid();
  final long deadline=SystemClock.elapsedRealtime()+240000L;
  final Handler main=new Handler(Looper.getMainLooper());final File dir;
  final BackgroundControlEntry controller;final LiteRt021BindingCleanup bindingCleanup;
  final CountDownLatch connected=new CountDownLatch(1),death=new CountDownLatch(1);
  final AtomicBoolean cancelSent=new AtomicBoolean(),finishing=new AtomicBoolean();
  final AtomicReference<String> asyncError=new AtomicReference<String>();
  final AtomicInteger ignoredResponses=new AtomicInteger(),terminalAttempts=new AtomicInteger();long startAvailableKib=-1;
  volatile IBinder remote;volatile Rpc pending;volatile int workerPid=-1;
  volatile JSONObject lastCallbackTransport;
  final ConcurrentLinkedQueue<JSONObject> ignoredCallbackObservations=new ConcurrentLinkedQueue<JSONObject>();
  volatile boolean ending,bindAttempted,bindReturned,bound,unbound,unbinding,deathObserved;
  volatile boolean lifecycleRegistered,displayListenerRegistered,releasing,pidAbsent,processAbsent,displayAbsent,readerClosed,threadDrained;
  volatile boolean prepared,inferred,closeReturned,cleanupKnown,slotRetired,runtimeUnchanged;
  volatile String error,connectionError,deathObservation,receiptPath,receiptFailure;
  ActivityManager am;DisplayManager dm;VirtualDisplay vd;ImageReader reader;HandlerThread surfaceThread;
  int displayId=-1;String displayName;
  Run(Activity owner,LocalProbeApplication app,LocalModelEngine engine,LocalModelEngine.RuntimeGeneration baseline,
      LocalModelEngine.ServiceTaskLease lease,int ctx,int fixture,Listener listener,BackgroundControlEntry controller,File evidenceFiles){
   this.controller=controller;bindingCleanup=new LiteRt021BindingCleanup(app,lease);
   this.app=app;this.engine=engine;this.baseline=baseline;this.lease=lease;this.ctx=ctx;this.fixture=fixture;this.listener=listener;
   caller=new WeakReference<Activity>(owner);callerTask=owner.getTaskId();callerDisplay=owner.getDisplay().getDisplayId();
   dir=new File(new File(evidenceFiles,"litert021-qualification"),lease.taskId);
  }
  public String taskId(){return lease.taskId;}
  public void cancel(){lease.cancel();}
  public void run(){
   try{
    initialize();JSONObject input=fixture();createDisplay();check();connect();
    long prepareEnd=Math.min(deadline-20000,SystemClock.elapsedRealtime()+90000);
    JSONObject body=new JSONObject().put("task_id",taskId()).put("worker_generation",lease.generation())
     .put("model_path",new File(new File(app.getFilesDir(),"model"),ModelProfile.GEMMA4_E2B_LITERT021.fileName).getCanonicalPath())
     .put("model_sha256",ModelProfile.GEMMA4_E2B_LITERT021.sha256).put("model_bytes",ModelProfile.GEMMA4_E2B_LITERT021.bytes)
     .put("context_tokens",ctx).put("backend","GPU").put("task_deadline_elapsed_ms",deadline)
     .put("prepare_deadline_elapsed_ms",prepareEnd).put("display_id",displayId).put("model_only_qualification",true);
    write("prepare-request.json",body);
    JSONObject response=call(LiteRt021Contract.PREPARE,"prepared",id(),body,prepareEnd,false);
    write("prepare-result.json",response);JSONObject value=response.getJSONObject("body");
    need("prepared".equals(value.optString("status"))&&value.getBoolean("engine_initialized")
      &&value.getInt("context_tokens")==ctx&&value.getInt("actual_context_tokens")==ctx,"actual module/context preparation failed");
    prepared=true;check();
    String request=id();long generationEnd=Math.min(deadline-20000,SystemClock.elapsedRealtime()+90000);
    body=new JSONObject().put("task_id",taskId()).put("worker_generation",lease.generation()).put("request_id",request)
     .put("system",input.getString("system")).put("prompt",input.getString("prompt"))
     .put("response_schema",input.getJSONObject("response_schema")).put("max_output_tokens",256)
     .put("request_deadline_elapsed_ms",generationEnd).put("model_only_qualification",true)
     .put("fixture_name",NAMES[fixture]).put("fixture_sha256",SHAS[fixture]);
    write("generate-request.json",body);
    response=call(LiteRt021Contract.GENERATE,"generated",request,body,generationEnd,false);write("generate-result.json",response);
    LiteRt021Contract.successfulInference(response.getJSONObject("body"));
    new JSONObject(response.getJSONObject("body").getString("raw_text"));check();inferred=true;
   }catch(Throwable failure){
    error=String.valueOf(failure);cancel();
    try{write("failure.json",new JSONObject().put("error",error).put("elapsed_ms",SystemClock.elapsedRealtime()));}catch(Exception ignored){}
   }finally{finish();}
  }
  void initialize()throws Exception{
   need(uid==app.getApplicationInfo().uid&&mainPid==Process.myPid()&&app.getPackageName().equals(Application.getProcessName()),"main process changed");
   need(app.checkSelfPermission("android.permission.INTERNET")!=PackageManager.PERMISSION_GRANTED,"no-INTERNET boundary required");
   need(lease.current()&&!lease.cancelled()&&engine.runtimeGeneration()==baseline&&baseline.source!=null,"original model slot/runtime required");
   baseline.source.unchanged();LiteRt021Pins.requireBuilt();
   am=(ActivityManager)app.getSystemService(Context.ACTIVITY_SERVICE);dm=(DisplayManager)app.getSystemService(Context.DISPLAY_SERVICE);
   need(am!=null&&dm!=null&&noWorker(),"pre-existing worker or unavailable process census");
   requireCaller();startAvailableKib=availableKib();
   need(startAvailableKib>=3L*1024*1024,"less than 3 GiB available for independent qualification start check");
   ServiceInfo info=app.getPackageManager().getServiceInfo(new ComponentName(app,LiteRt021Service.class),0);
   need(!info.exported&&info.enabled&&info.applicationInfo.uid==uid
    &&(app.getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(info.processName),"exact private same-UID service required");
   write("start.json",new JSONObject().put("schema","hepta.litert021.normal-ui-model-qualification.v1")
    .put("task_id",taskId()).put("worker_generation",lease.generation()).put("uid",uid).put("main_pid",mainPid)
    .put("caller_task_id",callerTask).put("caller_display_id",callerDisplay)
    .put("controller_task_id",controller.task).put("controller_display_id",controller.display)
    .put("controller_display_name",controller.name).put("controller_host_unique_reference",controller.hostUnique)
    .put("controller_generation",controller.generation)
    .put("caller_display_ownership_verified_by_runner",false).put("caller_display_requires_existing_controller_ownership",true)
    .put("real_main_model_slot_reserved",true).put("normal_application_preserved",true).put("instrumentation_used",false)
    .put("context_tokens",ctx).put("fixture_name",NAMES[fixture]).put("fixture_sha256",SHAS[fixture])
    .put("runtime_generation",baseline.id).put("runtime_config_sha256",baseline.source.sha())
    .put("sdk_version",LiteRt021Pins.SDK_VERSION).put("module_sha256",LiteRt021Pins.MODULE_SHA256)
    .put("requested_backend","GPU").put("task_deadline_elapsed_ms",deadline).put("own_tasks_before",tasks())
    .put("start_mem_available_kib",startAvailableKib).put("minimum_start_available_kib",3L*1024*1024)
    .put("start_threshold_is_engineering_not_measured_peak",true)
    .put("business_admission_granted",false).put("app_tools_authorized",false).put("phone_inputs_executed",0)
    .put("semantic_task_success_claimed",false).put("elapsed_ms",SystemClock.elapsedRealtime()));
  }
  JSONObject fixture()throws Exception{
   ByteArrayOutputStream output=new ByteArrayOutputStream();
   try(InputStream input=app.getAssets().open("litert021-qualification/"+NAMES[fixture]+".json")){
    byte[] chunk=new byte[8192];for(int n;(n=input.read(chunk))!=-1;){need(output.size()+n<=32768,"fixture too large");output.write(chunk,0,n);}
   }
   byte[] bytes=output.toByteArray();need(bytes.length==SIZES[fixture]&&SHAS[fixture].equals(LiteRt021Contract.sha(bytes)),"fixed fixture changed");
   JSONObject input=new JSONObject(new String(bytes,StandardCharsets.UTF_8));need(input.getBoolean("proposal_only"),"proposal-only fixture required");
   LiteRt021Contract.bytes(input.getString("system"),16384);LiteRt021Contract.bytes(input.getString("prompt"),65536);
   LiteRt021Contract.bytes(input.getJSONObject("response_schema").toString(),65536);writeBytes("fixture.json",bytes);return input;
  }
  void createDisplay()throws Exception{
   surfaceThread=new HandlerThread("LiteRt021QualificationSurface");surfaceThread.start();
   reader=ImageReader.newInstance(480,320,PixelFormat.RGBA_8888,2);
   reader.setOnImageAvailableListener(value->{try(Image image=value.acquireLatestImage()){}
    catch(IllegalStateException failure){if(!releasing)failAsync("surface reader failed: "+failure);}},new Handler(surfaceThread.getLooper()));
   displayName="Hepta LiteRT model qualification "+taskId();
   vd=dm.createVirtualDisplay(displayName,480,320,160,reader.getSurface(),DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
   need(vd!=null&&vd.getDisplay()!=null,"private display creation failed");
   displayId=vd.getDisplay().getDisplayId();
   need(displayId>1&&vd.getDisplay().isValid()&&displayName.equals(vd.getDisplay().getName())
    &&(vd.getDisplay().getFlags()&Display.FLAG_PRIVATE)!=0,"original private display handle invalid");
   dm.registerDisplayListener(displayListener,main);displayListenerRegistered=true;
   write("owned-display.json",new JSONObject().put("task_id",taskId()).put("owner_uid",uid).put("display_id",displayId)
    .put("display_name",displayName).put("display_flags",vd.getDisplay().getFlags()).put("display_state",vd.getDisplay().getState())
    .put("virtual_fact_source","same-process createVirtualDisplay original return handle").put("private",true)
    .put("ui_visibility_qualified",false).put("activities_or_apps_launched",0).put("elapsed_ms",SystemClock.elapsedRealtime()));
  }
  void requireCaller(){
   Activity owner=caller.get();need(owner!=null&&!owner.isDestroyed()&&!owner.isFinishing()&&owner.getTaskId()==callerTask
    &&owner.getDisplay()!=null&&owner.getDisplay().getDisplayId()==callerDisplay&&callerDisplay>1
    &&dm!=null&&dm.getDisplay(callerDisplay)!=null,"original controller Activity/task/display no longer live");
  }
  static long availableKib(){
   try(BufferedReader reader=new BufferedReader(new FileReader("/proc/meminfo"))){String line;while((line=reader.readLine())!=null)
    if(line.startsWith("MemAvailable:"))return Long.parseLong(line.substring(line.indexOf(':')+1).trim().split("\\s+")[0]);}
   catch(Exception ignored){}return -1;
  }
  void check()throws Exception{
   requireCaller();
   need(!ending&&!lease.cancelled()&&lease.current()&&SystemClock.elapsedRealtime()<deadline,"qualification cancelled or expired");
   need(asyncError.get()==null,"qualification asynchronous error: "+asyncError.get());
   need(engine.runtimeGeneration()==baseline,"ordinary runtime changed");baseline.source.unchanged();
   if(vd!=null)need(!releasing&&displayId>1&&vd.getDisplay()!=null&&vd.getDisplay().isValid()
    &&vd.getDisplay().getDisplayId()==displayId&&dm.getDisplay(displayId)!=null,"original model display no longer live");
  }
  void connect()throws Exception{
   check();lease.dispatched();Intent intent=new Intent(app,LiteRt021Service.class).putExtra("task_id",taskId())
    .putExtra("worker_generation",lease.generation()).putExtra("task_deadline_elapsed_ms",deadline).putExtra("model_only_qualification",true);
   bindAttempted=true;try{bound=app.bindService(intent,connection,Context.BIND_AUTO_CREATE|Context.BIND_IMPORTANT);}finally{lease.bindReturned();bindReturned=true;}
   need(bound,"bind refused; actual unregister still required");long until=Math.min(deadline-20000,SystemClock.elapsedRealtime()+15000);
   while(!connected.await(100,TimeUnit.MILLISECONDS)){check();need(SystemClock.elapsedRealtime()<until,"service connection deadline");}
   check();need(connectionError==null&&remote!=null&&remote.isBinderAlive(),"service connection failed: "+connectionError);
   need(LiteRt021Contract.DESCRIPTOR.equals(remote.getInterfaceDescriptor()),"service Binder descriptor differs");
  }
  final ServiceConnection connection=new ServiceConnection(){
   public void onServiceConnected(ComponentName name,IBinder binder){
    try{
     need(new ComponentName(app,LiteRt021Service.class).equals(name),"bound component differs");
     synchronized(Run.this){need(remote==null,"unexpected service reconnection");lease.attach(binder);remote=binder;}
     final IBinder held=binder;
     try{held.linkToDeath(()->died(held,"binder_death"),0);}catch(RemoteException failure){if(!held.isBinderAlive())died(held,"binder_already_dead");else throw failure;}
     connected.countDown();if(ending||lease.cancelled()){signalCancel();unbind();}
    }catch(Throwable failure){connectionError=String.valueOf(failure);connected.countDown();failAsync(connectionError);}
   }
   public void onServiceDisconnected(ComponentName name){connectionError="service_disconnected is not Binder death";connected.countDown();}
   public void onBindingDied(ComponentName name){connectionError="binding_died still requires original Binder/PID death";connected.countDown();signalCancel();unbind();}
   public void onNullBinding(ComponentName name){connectionError="null_binding has no acknowledged worker";connected.countDown();signalCancel();unbind();}
  };
  void died(IBinder binder,String observation){
   if(binder!=remote||binder.isBinderAlive())return;lease.observedDeath(binder);if(!lease.deathObserved())return;
   deathObserved=true;deathObservation=observation;death.countDown();
   Rpc rpc=pending;if(rpc!=null){rpc.failure="original worker Binder died";rpc.done.countDown();}unbind();
  }
  void ignoredResponse(String reason,String request,String kind){
   int count=ignoredResponses.incrementAndGet();if(count>8)return;
   // Binder callbacks never perform evidence file I/O; the original cleanup writes this bounded list.
   try{ignoredCallbackObservations.offer(new JSONObject().put("task_id",taskId()).put("worker_generation",lease.generation())
    .put("reason",reason).put("request_id",request==null?JSONObject.NULL:request).put("kind",kind==null?JSONObject.NULL:kind)
    .put("count",count).put("elapsed_ms",SystemClock.elapsedRealtime()));}catch(Exception ignored){}
  }
  final Binder callback=new Binder(){
   @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
    if(code==INTERFACE_TRANSACTION){if(reply!=null)reply.writeString(LiteRt021Contract.CALLBACK);return true;}
    if(code!=LiteRt021Contract.RESULT)return super.onTransact(code,data,reply,flags);
    int fromUid=Binder.getCallingUid(),fromPid=Binder.getCallingPid(),ack=LiteRt021Callback.REJECTED;
    Rpc matched=null;String request=null,kind=null;
    try{
     JSONObject transport=LiteRt021Callback.observe(flags,reply,fromUid,fromPid);lastCallbackTransport=transport;
     LiteRt021Callback.requireSynchronous(flags,reply);
     if(fromUid!=uid)throw new SecurityException("worker UID differs");
     data.enforceInterface(LiteRt021Contract.CALLBACK);
     JSONObject value=LiteRt021Contract.decode(data.readString());request=value.optString("request_id",null);kind=value.optString("kind",null);
     Rpc current=pending;if(current!=null&&current.id.equals(request))matched=current;
     LiteRt021Contract.owner(value,taskId(),lease.generation());
     need(LiteRt021Contract.DESCRIPTOR.equals(value.getString("contract"))&&LiteRt021Pins.MODULE_SHA256.equals(value.getString("module_sha256"))
      &&LiteRt021Pins.SDK_VERSION.equals(value.getString("sdk_version"))&&"litert_lm".equals(value.getString("runtime"))
      &&(app.getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(value.getString("worker_process"))
      &&value.getBoolean("model_only_qualification")&&!value.getBoolean("cleanup_only")
      &&value.getInt("uid")==fromUid&&value.getInt("pid")==fromPid
      &&fromPid>0&&fromPid!=mainPid,"callback model/process/mode identity differs");
     synchronized(Run.this){need(workerPid<0||workerPid==fromPid,"worker PID changed");workerPid=fromPid;}
     LiteRt021Callback.stamp(value,transport);
     if(matched==null||pending!=matched){ack=LiteRt021Callback.IGNORED;ignoredResponse("stale_or_unmatched",request,kind);return true;}
     synchronized(matched){
      if(matched.value!=null||matched.failure!=null){ack=LiteRt021Callback.IGNORED;ignoredResponse("duplicate",request,kind);return true;}
      if(SystemClock.elapsedRealtime()>=matched.deadline){ack=LiteRt021Callback.IGNORED;ignoredResponse("late",request,kind);return true;}
      need(matched.kind.equals(kind)||"failed".equals(kind),"response kind differs");
      matched.value=value;ack=LiteRt021Callback.ACCEPTED;matched.done.countDown();
     }
    }catch(Throwable failure){
     if(matched!=null&&pending==matched){
      boolean reject=false;synchronized(matched){if(matched.value==null&&matched.failure==null){
       matched.failure=String.valueOf(failure);matched.done.countDown();reject=true;}}
      if(reject){asyncError.compareAndSet(null,"matching callback rejected: "+failure);main.post(()->cancel());}
      else ignoredResponse("invalid_duplicate",request,kind);
     }else ignoredResponse("invalid_stale_or_unmatched",request,kind);
    }finally{LiteRt021Callback.acknowledge(reply,flags,ack);}
    return true;
   }
  };
  JSONObject call(int code,String kind,String request,JSONObject body,long until,boolean cleanup)throws Exception{
   Rpc rpc=new Rpc(request,kind,until);synchronized(this){need(pending==null&&remote!=null&&lease.current(),"exclusive model request required");if(!cleanup)check();pending=rpc;}
   try{
    transmit(code,request,body);
    while(!rpc.done.await(100,TimeUnit.MILLISECONDS)){need(SystemClock.elapsedRealtime()<until,"model request deadline");if(!cleanup)check();}
    need(rpc.failure==null&&rpc.value!=null,"model response failure: "+rpc.failure);
    if("failed".equals(rpc.value.getString("kind")))throw new IOException(rpc.value.getJSONObject("body").toString());
    if(!cleanup)check();return rpc.value;
   }finally{synchronized(this){if(pending==rpc)pending=null;}}
  }
  void transmit(int code,String request,JSONObject body)throws Exception{
   IBinder binder=remote;need(binder!=null,"private service not connected");
   String raw=LiteRt021Contract.message("request",taskId(),lease.generation(),request,body).toString();LiteRt021Contract.bytes(raw,LiteRt021Contract.WIRE_LIMIT);
   if(code==LiteRt021Contract.PREPARE||code==LiteRt021Contract.GENERATE)lease.modelRequestDispatched(binder);
   Parcel data=Parcel.obtain();try{data.writeInterfaceToken(LiteRt021Contract.DESCRIPTOR);data.writeString(raw);data.writeStrongBinder(callback);
    need(binder.transact(code,data,null,IBinder.FLAG_ONEWAY),"private transaction rejected");}finally{data.recycle();}
  }
  void signalCancel(){
   if(remote!=null&&cancelSent.compareAndSet(false,true))try{transmit(LiteRt021Contract.CANCEL,id(),new JSONObject());}
    catch(Exception failure){connectionError="cancel failed: "+failure;}
   main.postDelayed(()->unbind(),2500);
  }
  void unbind(){
   synchronized(this){if(!bindAttempted||!bindReturned||unbound||unbinding)return;unbinding=true;}
   try{app.unbindService(connection);lease.connectionUnregistered();unbound=true;}
   catch(Throwable failure){connectionError="actual unregister failed: "+failure;}finally{unbinding=false;}
  }
  void failAsync(String why){asyncError.compareAndSet(null,why);cancel();}
  final DisplayManager.DisplayListener displayListener=new DisplayManager.DisplayListener(){
   public void onDisplayAdded(int id){}public void onDisplayChanged(int id){}
   public void onDisplayRemoved(int id){if(!releasing&&(id==displayId||id==callerDisplay))failAsync("original model/caller display removed");}
  };
  final Application.ActivityLifecycleCallbacks lifecycle=new Application.ActivityLifecycleCallbacks(){
   public void onActivityCreated(Activity a,Bundle b){}public void onActivityStarted(Activity a){}public void onActivityResumed(Activity a){}
   public void onActivityPaused(Activity a){}public void onActivityStopped(Activity a){}public void onActivitySaveInstanceState(Activity a,Bundle b){}
   public void onActivityDestroyed(Activity a){if(a==caller.get()&&!ending)failAsync("original caller Activity destroyed");}
  };
  void finish(){
   if(Looper.myLooper()==Looper.getMainLooper()){
    new Thread(()->finish(),"LiteRt021QualificationCleanup").start();return;
   }
   finishAt(SystemClock.elapsedRealtime()+LiteRt021Contract.CLEANUP_MILLIS);
  }
  void finishAt(long until){
   LiteRt021BindingCleanup.requireOffMain();
   if(!finishing.compareAndSet(false,true)||slotRetired)return;ending=true;
   final int attempt=terminalAttempts.getAndIncrement();
   final String suffix=attempt==0?"":"-recovery-"+attempt;
   try{
    lease.endRequests();
    if(remote!=null&&!deathObserved&&pending==null&&!closeReturned){
     try{
      JSONObject body=new JSONObject().put("task_id",taskId()).put("worker_generation",lease.generation());
      JSONObject result=call(LiteRt021Contract.CLOSE,"closed",id(),body,Math.min(until-3000,SystemClock.elapsedRealtime()+10000),true);
      write("close-result"+suffix+".json",result);closeReturned=result.getJSONObject("body").getBoolean("engine_close_returned");
     }catch(Throwable failure){if(error==null)error="module close failed: "+failure;cancel();}
    }else if(bindAttempted&&!deathObserved)cancel();
    unbind();boolean workerClean=!bindAttempted;
    while(!workerClean&&SystemClock.elapsedRealtime()<until){
     unbind();
     if(!lease.workerAttached()||lease.cleanupBindingActive())try{bindingCleanup.attempt(until,deadline);}catch(Exception unavailable){connectionError=String.valueOf(unavailable);}
     workerClean=bindReturned&&unbound&&lease.cleanupKnown()
      &&(lease.cleanupBindingActive()||!lease.workerAttached()||(deathObserved&&(workerPid>0?workerExited():noWorker())));
     if(!workerClean)SystemClock.sleep(50);
    }
    if(workerClean){
     if(vd!=null){releasing=true;vd.release();long end=SystemClock.elapsedRealtime()+2000;
      while(dm.getDisplay(displayId)!=null&&SystemClock.elapsedRealtime()<end)SystemClock.sleep(25);
      displayAbsent=displayId>1&&dm.getDisplay(displayId)==null;
     }else displayAbsent=true;
     if(displayAbsent){
      if(displayListenerRegistered){dm.unregisterDisplayListener(displayListener);displayListenerRegistered=false;}
      if(reader!=null){reader.close();reader=null;}readerClosed=true;
      if(surfaceThread!=null){surfaceThread.quitSafely();surfaceThread.join(500);threadDrained=!surfaceThread.isAlive();}else threadDrained=true;
     }
    }
    cleanupKnown=workerClean&&displayAbsent&&readerClosed&&threadDrained&&lease.cleanupKnown();
    runtimeUnchanged=engine.runtimeGeneration()==baseline;try{if(baseline.source==null)runtimeUnchanged=false;else baseline.source.unchanged();}catch(Throwable failure){runtimeUnchanged=false;}
    JSONObject result=new JSONObject().put("schema","hepta.litert021.normal-ui-qualification-terminal.v1")
     .put("task_id",taskId()).put("worker_generation",lease.generation()).put("uid",uid).put("main_pid",mainPid).put("worker_pid",workerPid)
     .put("sdk_version",LiteRt021Pins.SDK_VERSION).put("module_sha256",LiteRt021Pins.MODULE_SHA256).put("context_tokens",ctx)
     .put("fixture_name",NAMES[fixture]).put("fixture_sha256",SHAS[fixture]).put("prepare_succeeded",prepared).put("inference_completed",inferred)
     .put("engine_close_returned",closeReturned).put("bind_attempted",bindAttempted).put("bind_returned",bindReturned).put("bind_accepted",bound)
     .put("actual_unbind_returned",unbound).put("original_binder_death_observed",deathObserved)
     .put("cleanup_basis",lease.cleanupBasis())
     .put("cleanup_reconciliation",bindingCleanup.evidence())
     .put("death_observation",deathObservation==null?JSONObject.NULL:deathObservation).put("worker_pid_esrch",pidAbsent)
     .put("own_worker_process_absent",processAbsent).put("owned_display_id",displayId).put("owned_display_absent",displayAbsent)
     .put("reader_closed",readerClosed).put("reader_thread_drained",threadDrained).put("cleanup_known",cleanupKnown)
     .put("last_callback_transport",lastCallbackTransport==null?JSONObject.NULL:lastCallbackTransport)
     .put("ignored_callback_observations",new JSONArray(ignoredCallbackObservations))
     .put("ignored_response_count",ignoredResponses.get()).put("start_mem_available_kib",startAvailableKib)
     .put("ordinary_runtime_config_unchanged",runtimeUnchanged).put("own_tasks_after",am==null?JSONObject.NULL:tasks())
     .put("model_output_executed",false).put("phone_inputs_executed",0).put("schema_host_validation_required",true)
     .put("semantic_task_success_claimed",false).put("business_admission_granted",false).put("ui_visibility_qualified",false)
     .put("error",error==null?JSONObject.NULL:error).put("async_error",asyncError.get()==null?JSONObject.NULL:asyncError.get())
     .put("connection_error",connectionError==null?JSONObject.NULL:connectionError).put("elapsed_ms",SystemClock.elapsedRealtime());
    byte[] bytes=write("terminal"+suffix+".json",result);receiptPath=new File(dir,"terminal"+suffix+".json").getPath();
    if(cleanupKnown){
     LocalInference.TaskCleanup proof=lease.publishTerminal(LiteRt021Contract.sha(bytes));slotRetired=proof.cleanupKnown;
     write("publication"+suffix+".json",new JSONObject().put("task_id",taskId()).put("worker_generation",lease.generation())
      .put("terminal_sha256",LiteRt021Contract.sha(bytes)).put("model_slot_retired",slotRetired).put("elapsed_ms",SystemClock.elapsedRealtime()));
    }else cancel();
   }catch(Throwable failure){
    // A durable terminal and successful original lease retirement are monotonic.
    // Failure of the additional publication receipt still fails qualification.
    cleanupKnown=slotRetired;if(error==null)error="qualification cleanup failed: "+failure;cancel();
    try{write("cleanup-failure"+suffix+".json",new JSONObject().put("task_id",taskId()).put("worker_generation",lease.generation())
     .put("cleanup_known",cleanupKnown).put("model_slot_retired",slotRetired)
     .put("failure_after_slot_retirement",slotRetired).put("error",String.valueOf(failure)).put("elapsed_ms",SystemClock.elapsedRealtime()));}catch(Exception ignored){}
   }finally{
    if(cleanupKnown&&slotRetired){if(lifecycleRegistered){app.unregisterActivityLifecycleCallbacks(lifecycle);lifecycleRegistered=false;}ACTIVE.compareAndSet(this,null);}
    if(!slotRetired&&lease.current()){
     try{lease.retainForUserReconciliation(new LocalModelEngine.RetainedTaskReconciliation(){
      public long windowNanos(){return TimeUnit.MILLISECONDS.toNanos(LiteRt021Contract.CLEANUP_MILLIS);}
      public void reconcile(long submitted,long deadlineNanos){
       long remaining=TimeUnit.NANOSECONDS.toMillis(deadlineNanos-System.nanoTime());
       if(remaining>0&&!finishing.get())finishAt(SystemClock.elapsedRealtime()+remaining);
      }
     });}catch(RuntimeException ignored){}
    }
    finishing.set(false);
    final boolean passed=prepared&&inferred&&closeReturned&&runtimeUnchanged&&cleanupKnown&&slotRetired&&error==null&&asyncError.get()==null;
    main.post(()->{Activity a=caller.get();if(a!=null&&!a.isDestroyed()&&!a.isFinishing()&&a.getTaskId()==callerTask
     &&a.getDisplay()!=null&&a.getDisplay().getDisplayId()==callerDisplay)listener.onFinished(taskId(),passed,cleanupKnown&&slotRetired,receiptPath,error);});
   }
  }
  boolean noWorker(){
   List<ActivityManager.RunningAppProcessInfo> processes=am.getRunningAppProcesses();need(processes!=null,"own process census unavailable");
   for(ActivityManager.RunningAppProcessInfo p:processes)if(p.uid==uid&&(app.getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(p.processName))return false;
   return true;
  }
  boolean workerExited()throws Exception{
   need(deathObserved&&remote!=null&&!remote.isBinderAlive()&&workerPid>0&&workerPid!=mainPid,"real Binder death and acknowledged PID required");
   try{Os.kill(workerPid,0);return false;}catch(ErrnoException e){if(e.errno!=OsConstants.ESRCH)throw e;}
   pidAbsent=true;processAbsent=noWorker();return processAbsent;
  }
  JSONArray tasks(){
   ArrayList<Integer> ids=new ArrayList<Integer>();for(ActivityManager.AppTask t:am.getAppTasks())ids.add(t.getTaskInfo().taskId);
   Collections.sort(ids);JSONArray out=new JSONArray();for(Integer n:ids)out.put(n);return out;
  }
  synchronized byte[] write(String name,JSONObject value)throws Exception{byte[] bytes=(value.toString()+"\n").getBytes(StandardCharsets.UTF_8);writeBytes(name,bytes);return bytes;}
  synchronized void writeBytes(String name,byte[] bytes)throws Exception{
   String stage="receipt_name";
   try{
    stage="receipt_name";need(name.matches("[a-z0-9-]+\\.json"),"fixed private receipt name required");File root=dir.getParentFile();
    stage="receipt_context_root";need(LiteRt021PrivatePaths.files(app).equals(root.getParentFile()),"qualification Context root changed");
    stage="receipt_canonical_before";need(root.getCanonicalFile().equals(root.getAbsoluteFile())&&dir.getCanonicalFile().equals(dir.getAbsoluteFile()),"linked receipt directory");
    stage="receipt_root";if(!root.isDirectory()&&!root.mkdirs())throw new IOException("cannot create qualification receipt root");
    stage="receipt_directory";if(!dir.isDirectory()&&!dir.mkdir())throw new IOException("cannot create qualification receipt directory");
    stage="receipt_canonical_after";need(root.getCanonicalFile().equals(root.getAbsoluteFile())&&dir.getCanonicalFile().equals(dir.getAbsoluteFile()),"linked receipt directory");
    stage="write_new";MobiMindPrivateFiles.writeNew(new File(dir,name),bytes);
   }catch(Exception|Error failure){receiptFailure=stage+" "+dir.getPath()+"/"+String.valueOf(name)+": "+failure;throw failure;}
  }
 }
 private static final class Rpc {
  final String id,kind;final long deadline;final CountDownLatch done=new CountDownLatch(1);volatile JSONObject value;volatile String failure;
  Rpc(String id,String kind,long deadline){this.id=id;this.kind=kind;this.deadline=deadline;}
 }
 private LiteRt021ModelOnlyQualification(){}
}
