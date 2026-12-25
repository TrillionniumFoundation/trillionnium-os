package org.trillionnium.hepta.local;
import android.app.ActivityManager;
import android.content.*;
import android.os.*;
import android.os.Process;
import android.system.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Cleanup-only reconnection retains the original task slot until real owned exit. */
final class LiteRt021BindingCleanup {
    /** Actual lease event gate; HOST tests exercise failed/late bind orderings. */
    static final class Events {
        private Object binder;
        private boolean dispatched,returned,unregistered,drained,requested,death;
        private boolean recovery,recoveryReturned,recoveryUnregistered,recoveryDrained,recoveryRetired;
        synchronized void dispatch(){if(dispatched)throw new IllegalStateException("duplicate bind dispatch");dispatched=true;}
        synchronized void returned(){requireDispatch();returned=true;}
        synchronized void unregister(){requireDispatch();if(!returned)throw new IllegalStateException("bind call in flight");unregistered=true;}
        synchronized void drain(){if(!returned||!unregistered)throw new IllegalStateException("unbind must precede callback drain");drained=true;}
        synchronized void attach(Object actual){
            requireDispatch();if(recovery||actual==null||binder!=null)throw new IllegalStateException("foreign original binder");
            binder=actual;
        }
        synchronized void request(Object actual){
            if(recovery||binder==null||binder!=actual)throw new IllegalStateException("model request needs original held binder");
            requested=true;
        }
        synchronized void death(Object actual){if(binder==actual&&actual!=null)death=true;}
        synchronized boolean recoveryEligible(){
            return dispatched&&returned&&unregistered&&drained&&!requested
                &&(!recovery?binder==null:recoveryReturned&&recoveryUnregistered&&recoveryDrained&&(binder==null||death));
        }
        synchronized void beginRecovery(){
            if(!recoveryEligible())throw new IllegalStateException("original pre-native connection is not sealed");
            recovery=true;recoveryReturned=false;recoveryUnregistered=false;recoveryDrained=false;recoveryRetired=false;
            binder=null;death=false;
        }
        synchronized void recoveryReturned(){if(!recovery)throw new IllegalStateException("no cleanup bind");recoveryReturned=true;}
        synchronized void attachRecovery(Object actual){
            if(!recovery||actual==null||binder!=null)throw new IllegalStateException("foreign cleanup binder");binder=actual;
        }
        synchronized void unregisterRecovery(){if(!recoveryReturned)throw new IllegalStateException("cleanup bind in flight");recoveryUnregistered=true;}
        synchronized void drainRecovery(){if(!recoveryUnregistered)throw new IllegalStateException("cleanup binding registered");recoveryDrained=true;}
        synchronized void retireRecovery(Object actual){
            if(!recovery||binder!=actual||!death||!recoveryReturned||!recoveryUnregistered||!recoveryDrained)
                throw new IllegalStateException("cleanup binding exit is incomplete");
            recoveryRetired=true;
        }
        synchronized boolean known(){
            return !dispatched||(binder!=null&&death&&unregistered
                &&(!recovery||recoveryReturned&&recoveryUnregistered&&recoveryDrained&&recoveryRetired));
        }
        synchronized String basis(){
            if(!dispatched)return "not_dispatched";
            if(known())return recovery?"cleanup_only_binding_death_and_pid_absence":"original_binder_death_and_unregistered";
            return "unknown";
        }
        synchronized boolean wasDispatched(){return dispatched;}
        synchronized boolean hasReturned(){return returned;}
        synchronized boolean wasUnregistered(){return unregistered;}
        synchronized boolean attached(){return binder!=null;}
        synchronized Object binder(){return binder;}
        synchronized boolean death(){return death;}
        synchronized boolean requested(){return requested;}
        synchronized boolean recovering(){return recovery;}
        private void requireDispatch(){if(!dispatched)throw new IllegalStateException("no bind dispatch");}
    }
    static final class Retirement {
        final String task,worker;final IBinder binder;final int pid;final JSONObject evidence;
        private Retirement(String task,String worker,IBinder binder,int pid,JSONObject evidence){
            this.task=task;this.worker=worker;this.binder=binder;this.pid=pid;this.evidence=evidence;
        }
    }
    private final Context context;
    private final LocalModelEngine.ServiceTaskLease lease;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final CountDownLatch originalDrain=new CountDownLatch(1);
    private boolean originalDrainPosted;
    private volatile String drainError;
    private Recovery recovery;
    private long attemptedWindow=-1;
    private int attempts;
    LiteRt021BindingCleanup(Context context,LocalModelEngine.ServiceTaskLease lease){
        this.context=context.getApplicationContext();this.lease=lease;
    }
    static void requireOffMain(){
        if(Looper.myLooper()==Looper.getMainLooper())throw new IllegalStateException("Binder cleanup must not block the main callback thread");
    }
    boolean attempt(long deadline,long originalDeadline)throws Exception{
        requireOffMain();
        if(!lease.current()||!lease.dispatchedAny()||!lease.bindCallReturned()||!lease.connectionWasUnregistered()
                ||(!lease.cleanupBindingActive()&&lease.workerAttached()))return false;
        synchronized(this){
            if(!originalDrainPosted){
                originalDrainPosted=true;
                if(!main.post(()->{try{if(lease.current())lease.connectionCallbacksDrained();}
                    catch(RuntimeException failure){drainError=String.valueOf(failure);}finally{originalDrain.countDown();}})){
                    drainError="original callback drain not accepted";originalDrain.countDown();
                }
            }
        }
        if(!originalDrain.await(Math.min(100,Math.max(1,deadline-SystemClock.elapsedRealtime())),TimeUnit.MILLISECONDS)
                ||drainError!=null||SystemClock.elapsedRealtime()>=deadline)return false;
        if(recovery!=null)recovery.observe(deadline);
        if(lease.cleanupKnown())return true;
        if(attemptedWindow!=deadline&&lease.cleanupBindingEligible()&&deadline-SystemClock.elapsedRealtime()>2500){
            attemptedWindow=deadline;
            Recovery next=new Recovery(++attempts,deadline,originalDeadline);
            lease.beginCleanupBinding();recovery=next;next.bind();
        }
        if(recovery!=null)recovery.observe(deadline);
        return lease.cleanupKnown();
    }
    JSONObject evidence(){
        try{return new JSONObject().put("schema","hepta.litert021.cleanup-binding.v1")
            .put("task_id",lease.taskId).put("worker_generation",lease.generation()).put("attempt_count",attempts)
            .put("original_callback_drain_returned",originalDrain.getCount()==0&&drainError==null)
            .put("model_request_ever_dispatched",lease.modelRequestDispatched()).put("cleanup_basis",lease.cleanupBasis())
            .put("last_attempt",recovery==null?JSONObject.NULL:recovery.evidence())
            .put("current_absence_alone_retires_slot",false);
        }catch(JSONException impossible){throw new IllegalStateException(impossible);}
    }
    private final class Recovery {
        final int number;final long deadline,originalDeadline;final String request=UUID.randomUUID().toString().replace("-","");
        final CountDownLatch drained=new CountDownLatch(1);
        volatile boolean bindReturned,bound,unbinding,unbound,drainPosted,drainConfirmed,death,pidAbsent,processAbsent,responseSeen;
        volatile IBinder binder;volatile int pid=-1;volatile String error;volatile JSONObject response,lastCallbackTransport;
        Recovery(int number,long deadline,long originalDeadline){this.number=number;this.deadline=deadline;this.originalDeadline=originalDeadline;}
        void bind(){
            Intent intent=new Intent(context,LiteRt021Service.class).setAction("org.trillionnium.hepta.local.LITERT021_CLEANUP_ONLY").putExtra("task_id",lease.taskId)
                .putExtra("worker_generation",lease.generation()).putExtra("task_deadline_elapsed_ms",originalDeadline)
                .putExtra("model_only_qualification",lease.modelOnlyQualification).putExtra("cleanup_only",true)
                .putExtra("cleanup_deadline_elapsed_ms",deadline);
            try{bound=context.bindService(intent,connection,Context.BIND_AUTO_CREATE|Context.BIND_IMPORTANT);
                if(!bound)error="cleanup-only bind refused";}
            catch(Throwable failure){error=String.valueOf(failure);}
            finally{lease.cleanupBindReturned();bindReturned=true;}
            if(!bound)unbind();
        }
        final ServiceConnection connection=new ServiceConnection(){
            public void onServiceConnected(ComponentName name,IBinder actual){
                try{
                    if(!new ComponentName(context,LiteRt021Service.class).equals(name))throw new SecurityException("cleanup component changed");
                    synchronized(Recovery.this){if(binder!=null)throw new IllegalStateException("cleanup binder reconnected");
                        lease.attachCleanupBinder(actual);binder=actual;}
                    final IBinder held=actual;
                    try{held.linkToDeath(()->died(held),0);}catch(RemoteException gone){died(held);}
                    close();
                }catch(Throwable failure){error=String.valueOf(failure);unbind();}
            }
            public void onServiceDisconnected(ComponentName name){error="cleanup service disconnected";unbind();}
            public void onBindingDied(ComponentName name){error="cleanup binding died";unbind();}
            public void onNullBinding(ComponentName name){error="cleanup null binding";unbind();}
        };
        void died(IBinder held){
            if(held==binder&&!held.isBinderAlive()){lease.observedDeath(held);death=lease.deathObserved();unbind();}
        }
        void close()throws Exception{
            if(SystemClock.elapsedRealtime()>=deadline||!lease.current())throw new IllegalStateException("cleanup window expired");
            JSONObject body=new JSONObject().put("task_id",lease.taskId).put("worker_generation",lease.generation());
            String raw=LiteRt021Contract.message("request",lease.taskId,lease.generation(),request,body).toString();
            Parcel data=Parcel.obtain();
            try{data.writeInterfaceToken(LiteRt021Contract.DESCRIPTOR);data.writeString(raw);data.writeStrongBinder(callback);
                if(!binder.transact(LiteRt021Contract.CLOSE,data,null,IBinder.FLAG_ONEWAY))throw new RemoteException("cleanup CLOSE rejected");}
            finally{data.recycle();}
        }
        final Binder callback=new Binder(){
            @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
                if(code==INTERFACE_TRANSACTION){if(reply!=null)reply.writeString(LiteRt021Contract.CALLBACK);return true;}
                if(code!=LiteRt021Contract.RESULT)return super.onTransact(code,data,reply,flags);
                int actualUid=Binder.getCallingUid(),actualPid=Binder.getCallingPid(),ack=LiteRt021Callback.REJECTED;
                boolean unregister=false;
                try{
                    JSONObject transport=LiteRt021Callback.observe(flags,reply,actualUid,actualPid);lastCallbackTransport=transport;
                    LiteRt021Callback.requireSynchronous(flags,reply);
                    if(actualUid!=context.getApplicationInfo().uid)throw new SecurityException("cleanup caller UID changed");
                    unregister=true;
                    data.enforceInterface(LiteRt021Contract.CALLBACK);
                    JSONObject value=LiteRt021Contract.decode(data.readString());
                    LiteRt021Contract.owner(value,lease.taskId,lease.generation());
                    if(!request.equals(value.getString("request_id"))){unregister=false;ack=LiteRt021Callback.IGNORED;return true;}
                    String kind=value.getString("kind");
                    if(!"closed".equals(kind)&&!"failed".equals(kind))throw new SecurityException("cleanup response kind differs");
                    if(actualPid<=0||actualPid==Process.myPid()||value.getInt("pid")!=actualPid||value.getInt("uid")!=actualUid
                        ||!value.getBoolean("cleanup_only")||value.getBoolean("model_only_qualification")!=lease.modelOnlyQualification
                        ||!LiteRt021Contract.DESCRIPTOR.equals(value.getString("contract"))
                        ||!LiteRt021Pins.MODULE_SHA256.equals(value.getString("module_sha256"))
                        ||!LiteRt021Pins.SDK_VERSION.equals(value.getString("sdk_version"))
                        ||!"litert_lm".equals(value.getString("runtime"))
                        ||!(context.getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(value.getString("worker_process")))
                        throw new SecurityException("cleanup worker identity changed");
                    LiteRt021Callback.stamp(value,transport);
                    synchronized(Recovery.this){
                        if(pid>0&&pid!=actualPid)throw new SecurityException("cleanup worker PID changed");
                        pid=actualPid;
                        if(!responseSeen){response=value;responseSeen=true;ack=LiteRt021Callback.ACCEPTED;}
                        else ack=LiteRt021Callback.IGNORED;
                    }
                }catch(Throwable failure){error=String.valueOf(failure);}
                finally{
                    LiteRt021Callback.acknowledge(reply,flags,ack);
                    // ACK is written locally; no claim that the sender has read it yet.
                    // AMS unbind and its callback drain stay off the synchronous callback stack.
                    if(unregister&&!main.post(()->unbind()))error="cleanup unregister queue rejected";
                }
                return true;
            }
        };
        void unbind(){
            synchronized(this){if(!bindReturned||unbound||unbinding)return;unbinding=true;}
            try{context.unbindService(connection);lease.cleanupConnectionUnregistered();unbound=true;}
            catch(Throwable failure){error="cleanup unregister failed: "+failure;}
            finally{unbinding=false;}
            if(unbound&&!drainPosted){
                drainPosted=true;
                if(!main.post(()->{try{if(lease.current()){lease.cleanupCallbacksDrained();drainConfirmed=true;}}
                    catch(Throwable failure){error=String.valueOf(failure);}finally{drained.countDown();}})){
                    error="cleanup callback drain not accepted";drained.countDown();
                }
            }
        }
        void observe(long until)throws Exception{
            if(!bound||responseSeen||death||SystemClock.elapsedRealtime()>=Math.min(until,deadline)-2000)unbind();
            IBinder held=binder;
            if(held!=null&&!held.isBinderAlive())died(held);
            if(!death||!unbound||!drainConfirmed||drained.getCount()!=0||held==null||pid<=0||pid==Process.myPid())return;
            try{Os.kill(pid,0);return;}catch(ErrnoException failure){if(failure.errno!=OsConstants.ESRCH)throw failure;}
            pidAbsent=true;
            ActivityManager manager=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            if(manager==null)throw new IllegalStateException("cleanup process census unavailable");
            List<ActivityManager.RunningAppProcessInfo> list=manager.getRunningAppProcesses();
            if(list==null)throw new IllegalStateException("cleanup process census unavailable");
            boolean mainSeen=false,workerSeen=false;
            for(ActivityManager.RunningAppProcessInfo item:list){
                if(item==null)throw new IllegalStateException("cleanup process census incomplete");
                if(item.uid==Process.myUid()&&item.pid==Process.myPid()&&context.getPackageName().equals(item.processName))mainSeen=true;
                if(item.uid==Process.myUid()&&(context.getPackageName()+LiteRt021Contract.PROCESS_SUFFIX).equals(item.processName))workerSeen=true;
            }
            processAbsent=mainSeen&&!workerSeen;
            if(processAbsent)lease.retireCleanupBinding(new Retirement(lease.taskId,lease.generation(),held,pid,evidence()));
        }
        JSONObject evidence()throws JSONException{
            return new JSONObject().put("attempt",number).put("task_id",lease.taskId).put("worker_generation",lease.generation())
                .put("cleanup_only",true).put("original_task_deadline_elapsed_ms",originalDeadline).put("cleanup_deadline_elapsed_ms",deadline)
                .put("bind_returned",bindReturned).put("bind_accepted",bound).put("actual_unbind_returned",unbound)
                .put("connection_callbacks_drained",drained.getCount()==0&&drainConfirmed).put("binder_attached",binder!=null)
                .put("original_binder_death_observed",death).put("acknowledged_worker_pid",pid).put("worker_pid_esrch",pidAbsent)
                .put("same_uid_worker_process_absent",processAbsent).put("prepare_or_generate_sent",false)
                .put("last_callback_transport",lastCallbackTransport==null?JSONObject.NULL:lastCallbackTransport)
                .put("close_response",response==null?JSONObject.NULL:response)
                .put("engine_close_returned",response!=null&&"closed".equals(response.optString("kind"))
                    &&response.optJSONObject("body")!=null&&response.optJSONObject("body").optBoolean("engine_close_returned",false))
                .put("model_never_initialized",response!=null&&response.optJSONObject("body")!=null
                    &&response.optJSONObject("body").optBoolean("model_never_initialized",false))
                .put("error",error==null?JSONObject.NULL:error).put("observed_elapsed_ms",SystemClock.elapsedRealtime());
        }
    }
}
