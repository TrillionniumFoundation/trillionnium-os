package org.trillionnium.hepta.local;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Process priority for an already-authorized, in-memory task; never a work dispatcher. */
public final class LocalTaskForegroundService extends Service implements TaskForegroundOwner.ServiceHandle {
    private static final String START="org.trillionnium.hepta.local.fgs.START";
    private static final String STOP="org.trillionnium.hepta.local.fgs.STOP";
    private static final String TOKEN="lease_token",GENERATION="lease_generation";
    private static final String CHANNEL="hepta_local_task_v1";
    private static final int NOTIFICATION_ID=0x485450;
    private static final long PROMOTION_TIMEOUT_MS=4000;
    private TaskForegroundOwner owner;
    private long heldGeneration=-1;
    private String heldToken;
    private boolean foreground;

    static TaskForegroundOwner createOwner(final Context context,TaskForegroundOwner.Cancellation cancellation){
        final Handler main=new Handler(Looper.getMainLooper());
        final TaskForegroundOwner[] result=new TaskForegroundOwner[1];
        result[0]=new TaskForegroundOwner(new TaskForegroundOwner.Starter(){public void start(final TaskForegroundOwner.Lease lease){
            if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("visible Start must run on main thread");
            // This is invoked synchronously by ordinary UI schedule, before its disk reservation.
            // No instruction, target, tool grant or replay payload is placed in the Intent.
            Intent intent=new Intent(context,LocalTaskForegroundService.class).setAction(START)
                    .putExtra(TOKEN,lease.token).putExtra(GENERATION,lease.generation);
            context.startForegroundService(intent);
            if(!main.postDelayed(new Runnable(){public void run(){
                result[0].promotionExpired(lease.generation,lease.token);
            }},PROMOTION_TIMEOUT_MS))throw new IllegalStateException("foreground readiness watchdog unavailable");
        }},cancellation);
        return result[0];
    }
    @Override public void onCreate(){
        super.onCreate();
        owner=((LocalProbeApplication)getApplication()).taskSession().foregroundOwner();
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Hepta 本机任务",NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("用户启动的本地推理、后台应用任务及其退出清理");
        channel.setSound(null,null);channel.enableVibration(false);channel.setShowBadge(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        final String action=intent==null?null:intent.getAction();
        final String token=intent==null?null:intent.getStringExtra(TOKEN);
        final long generation=intent==null?-1:intent.getLongExtra(GENERATION,-1);
        if(STOP.equals(action)){
            owner.requestStop(generation,token,"owner_notification_stop");
            stopIfUnowned(startId);return START_NOT_STICKY;
        }
        if(!START.equals(action)){
            // START_NOT_STICKY recreation/null/malformed intents cannot recover an old task.
            stopIfUnowned(startId);return START_NOT_STICKY;
        }
        try{
            TaskForegroundOwner.Lease current=owner.current();
            // Satisfy Android's short promotion deadline before any app/session work.
            // An obsolete command never changes an already-owned newer notification.
            if(!foreground){
                Notification notification=notification(current,TaskForegroundOwner.State.WAITING);
                if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION_ID,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                else startForeground(NOTIFICATION_ID,notification);
                foreground=true;
            }
            if(owner.matches(generation,token)){
                heldGeneration=generation;heldToken=token;
                owner.promoted(generation,token,this);
            }else{
                // Track for teardown only. The matching Start is still required for READY.
                TaskForegroundOwner.Lease provisional=owner.trackUnreadyService(this);
                if(provisional!=null){heldGeneration=provisional.generation;heldToken=provisional.token;}
            }
            stopIfUnowned(startId);
        }catch(RuntimeException failure){
            // Android start/promotion refusal cannot be converted into permission to run the model.
            owner.promotionFailed(generation,token,"foreground_promotion_failed:"+failure.getClass().getSimpleName());
            if(!owner.ownsService(this)){
                if(foreground){stopForeground(STOP_FOREGROUND_REMOVE);foreground=false;}
                stopSelfResult(startId);
            }
        }
        return START_NOT_STICKY;
    }
    private void stopIfUnowned(int startId){
        if(owner.ownsService(this)||owner.expectsPromotion())return;
        if(foreground){stopForeground(STOP_FOREGROUND_REMOVE);foreground=false;}
        stopSelfResult(startId);
    }
    private Notification notification(TaskForegroundOwner.Lease lease,TaskForegroundOwner.State state){
        String text=state==TaskForegroundOwner.State.UNKNOWN?"退出状态待确认；原任务不会自动重做"
                :state==TaskForegroundOwner.State.STOPPING?"正在停止任务并核验退出"
                :state==TaskForegroundOwner.State.WAITING?"正在准备本机任务":"正在本机执行任务";
        Notification.Builder builder=new Notification.Builder(this,CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim).setContentTitle("Hepta 手机任务")
                .setContentText(text).setCategory(Notification.CATEGORY_SERVICE).setOngoing(true)
                .setOnlyAlertOnce(true).setDefaults(0).setSound(null).setVibrate(new long[0])
                .setShowWhen(false).setLocalOnly(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE);
        if(Build.VERSION.SDK_INT>=31)builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        if(lease!=null){
            Intent stop=new Intent(this,LocalTaskForegroundService.class).setAction(STOP)
                    .setData(Uri.parse("hepta-task://stop/"+lease.generation+"/"+lease.token))
                    .putExtra(TOKEN,lease.token).putExtra(GENERATION,lease.generation);
            PendingIntent pending=PendingIntent.getService(this,0,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"停止",pending).build());
        }
        // No content/full-screen Intent, Activity launch, overlay, sound, vibration or wake lock.
        return builder.build();
    }
    @Override public void describe(TaskForegroundOwner.Lease lease,TaskForegroundOwner.State state){
        if(heldGeneration!=lease.generation||!lease.token.equals(heldToken)||!foreground)return;
        try{getSystemService(NotificationManager.class).notify(NOTIFICATION_ID,notification(lease,state));}
        catch(RuntimeException diagnostic){android.util.Log.w("HeptaTaskForeground","notification update unavailable",diagnostic);}
    }
    @Override public void close(TaskForegroundOwner.Lease lease){
        if(heldGeneration!=lease.generation||!lease.token.equals(heldToken))return;
        heldGeneration=-1;heldToken=null;
        if(foreground){stopForeground(STOP_FOREGROUND_REMOVE);foreground=false;}
        stopSelf();
    }
    @Override public void onDestroy(){
        if(owner!=null&&heldToken!=null)owner.serviceDestroyed(heldGeneration,heldToken,this);
        heldGeneration=-1;heldToken=null;foreground=false;super.onDestroy();
    }
    @Override public void onTaskRemoved(Intent rootIntent){
        // Removing the UI task is not an instruction to cancel its separately owned task.
        super.onTaskRemoved(rootIntent);
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
