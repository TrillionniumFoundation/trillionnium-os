package org.trillionnium.hepta.local;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Retains an already admitted local task when its Activity is no longer visible.
 * Never starts, restores or retries a controller/model/app operation. */
public final class LocalTaskForegroundService extends Service implements LocalTaskSession.Listener {
    private static final String START = "org.trillionnium.hepta.local.KEEP_CURRENT_TASK";
    private static final String STOP = "org.trillionnium.hepta.local.STOP_CURRENT_TASK";
    private static final String EPOCH = "session_generation";
    private static final String SERVICE_INSTANCE = "service_instance";
    private static final String CHANNEL = "local_task_execution";
    private static final int NOTIFICATION_ID = 7301;
    private static volatile LocalTaskForegroundService live;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String instance = java.util.UUID.randomUUID().toString();
    private LocalTaskSession session;
    private long generation = -1;
    private boolean foreground, retiring;
    private final Runnable refresh = new Runnable() {
        public void run() {
            if(retiring || session==null)return;
            if(!session.foregroundWorkPending()) { retire(); return; }
            // A terminal journal may finish without a visible Activity. Do not keep an idle FGS.
            main.postDelayed(this, 1000);
        }
    };

    static void request(Context context) {
        try {
            if(context.startForegroundService(new Intent(context, LocalTaskForegroundService.class).setAction(START))==null)
                throw new IllegalStateException("foreground service component unavailable");
        } catch(RuntimeException error) {
            throw new IllegalStateException("Android 未允许本地任务在后台运行；请打开 Hepta 后重新开始。", error);
        }
    }

    static boolean readyFor(LocalTaskSession expected) {
        LocalTaskForegroundService current=live;
        return current!=null && current.foreground && !current.retiring && current.session==expected
                && current.generation==expected.foregroundGeneration();
    }

    @Override public void onCreate() {
        super.onCreate();
        try {
            NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel=new NotificationChannel(CHANNEL,"本地任务运行",NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("仅在你启动的本地任务执行期间显示，可随时停止任务。");
            channel.setSound(null,null);
            channel.enableVibration(false);
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
            promote(notification(null,-1));
            foreground=true;
        } catch(RuntimeException error) {
            android.util.Log.e("HeptaTaskService","Foreground retention rejected; no controller will be started",error);
            retire();
        }
    }

    private void promote(Notification notification) {
        if(Build.VERSION.SDK_INT>=34)
            startForeground(NOTIFICATION_ID,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(NOTIFICATION_ID,notification);
    }

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(retiring || !foreground) { stopSelf(); return START_NOT_STICKY; }
        if(intent==null) { retire(); return START_NOT_STICKY; }
        if(STOP.equals(intent.getAction())) {
            // A retained old PendingIntent can create a fresh Service after process death.
            // It must neither recreate a task nor leave an idle foreground notification behind.
            if(session==null) { retire(); return START_NOT_STICKY; }
            if(session!=null && instance.equals(intent.getStringExtra(SERVICE_INSTANCE))
                    && intent.getLongExtra(EPOCH,-1)==generation
                    && generation==session.foregroundGeneration())session.stop();
            onSessionChanged();
            return START_NOT_STICKY;
        }
        if(!START.equals(intent.getAction())) {
            if(session==null || !session.foregroundWorkPending())retire();
            return START_NOT_STICKY;
        }
        LocalTaskSession selected=((LocalProbeApplication)getApplication()).taskSession();
        if(session!=null && session!=selected)session.unbind(this);
        session=selected;
        generation=selected.foregroundGeneration();
        live=this;
        try { promote(notification(selected,generation)); }
        catch(RuntimeException error) {
            android.util.Log.e("HeptaTaskService","Foreground notification update failed; retiring current task service",error);
            retire();
            return START_NOT_STICKY;
        }
        session.bind(this);
        return START_NOT_STICKY;
    }

    private Notification notification(LocalTaskSession selected,long epoch) {
        Notification.Builder builder=new Notification.Builder(this,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle("Hepta 正在执行本地任务")
                .setContentText("模型在本机运行；可在 Hepta 中查看进度或停止任务。")
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false);
        // No content/full-screen Intent: a task notification must never move the main display.
        if(selected!=null) {
            Intent stop=new Intent(this,LocalTaskForegroundService.class).setAction(STOP)
                    .putExtra(EPOCH,epoch).putExtra(SERVICE_INSTANCE,instance);
            // Distinct data prevents a late notification for a previous task cancelling its successor.
            stop.setData(android.net.Uri.parse("hepta-local-task://stop/"+instance+"/"+epoch));
            PendingIntent action=PendingIntent.getService(this,0,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(new Notification.Action.Builder(null,"停止任务",action).build());
        }
        return builder.build();
    }

    @Override public void onSessionChanged() {
        main.removeCallbacks(refresh);
        if(!retiring && session!=null)main.post(refresh);
    }

    private void retire() {
        retiring=true;
        main.removeCallbacks(refresh);
        if(foreground)stopForeground(STOP_FOREGROUND_REMOVE);
        foreground=false;
        stopSelf();
    }

    @Override public void onDestroy() {
        boolean wasOwner=live==this;
        if(wasOwner)live=null;
        main.removeCallbacks(refresh);
        LocalTaskSession previous=session;
        session=null;
        if(previous!=null)previous.unbind(this);
        if(wasOwner && previous!=null)previous.foregroundServiceLost(generation);
        foreground=false;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
