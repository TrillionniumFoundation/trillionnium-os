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

/** Retains one already captured Contacts model-read task. Does not launch or restore tasks,
 * bring up an Activity, approve an action, or reuse an old notification Stop. */
public final class ContactsModelReadForegroundService extends Service implements ContactsModelReadSession.Listener {
    private static final String START="org.trillionnium.hepta.local.KEEP_CONTACTS_MODEL_READ";
    private static final String STOP="org.trillionnium.hepta.local.STOP_CONTACTS_MODEL_READ";
    private static final String CHANNEL="contacts_model_read";
    private static final int NOTIFICATION_ID=7304;
    private static volatile ContactsModelReadForegroundService live;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final String instance=java.util.UUID.randomUUID().toString();
    private ContactsModelReadSession session;private String task;private boolean foreground,retiring;
    private final Runnable refresh=new Runnable(){public void run(){
        if(retiring||session==null)return;
        if(!session.ownsForegroundTask(task)){retire();return;}
        try{promote(notification());}catch(RuntimeException failed){session.foregroundLost(task);retire();return;}
        main.postDelayed(this,1000);
    }};
    static void request(Context context,String task){
        if(task==null||!task.matches("[0-9a-f]{32}"))throw new IllegalArgumentException("current general task required");
        if(context.startForegroundService(new Intent(context,ContactsModelReadForegroundService.class).setAction(START).putExtra("task",task))==null)
            throw new IllegalStateException("Android 未允许后台运行服务；请从 Hepta 控制页重新开始。");
    }
    static boolean readyFor(ContactsModelReadSession expected,String task){
        ContactsModelReadForegroundService service=live;
        return service!=null&&service.foreground&&!service.retiring&&service.session==expected&&task.equals(service.task)
                &&expected.ownsForegroundTask(task);
    }
    @Override public void onCreate(){
        super.onCreate();
        try{
            NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel=new NotificationChannel(CHANNEL,"本机模型后台任务",NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);channel.enableVibration(false);channel.setShowBadge(false);manager.createNotificationChannel(channel);
            promote(notification());foreground=true;
        }catch(RuntimeException failure){retire();}
    }
    private void promote(Notification n){
        if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION_ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(NOTIFICATION_ID,n);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(retiring||!foreground||intent==null){retire();return START_NOT_STICKY;}
        if(STOP.equals(intent.getAction())){
            if(session!=null&&instance.equals(intent.getStringExtra("instance"))&&task!=null&&task.equals(intent.getStringExtra("task"))
                    &&session.ownsForegroundTask(task))session.stop();
            if(session==null)retire();else onContactsModelReadChanged();return START_NOT_STICKY;
        }
        if(!START.equals(intent.getAction())){if(session==null)retire();return START_NOT_STICKY;}
        ContactsModelReadSession selected=((LocalProbeApplication)getApplication()).contactsModelReadSession();String requested=intent.getStringExtra("task");
        if(!selected.ownsForegroundTask(requested)){if(session==null)retire();return START_NOT_STICKY;}
        if(session!=null)session.removeListener(this);
        session=selected;task=requested;live=this;session.addListener(this);onContactsModelReadChanged();return START_NOT_STICKY;
    }
    private Notification notification(){
        Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle("Hepta 本机模型后台任务").setContentText(session==null?"正在准备通讯录只读任务":"本机模型正在读取通讯录后台页面；可随时停止。")
                .setCategory(Notification.CATEGORY_SERVICE).setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false);
        // No content/full-screen Intent: never move the user's primary screen.
        if(session!=null&&task!=null){
            Intent stop=new Intent(this,ContactsModelReadForegroundService.class).setAction(STOP).putExtra("task",task).putExtra("instance",instance)
                    .setData(android.net.Uri.parse("hepta-contacts-model://stop/"+instance+"/"+task));
            PendingIntent action=PendingIntent.getService(this,0,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            b.addAction(new Notification.Action.Builder(null,"停止任务",action).build());
        }
        return b.build();
    }
    @Override public void onContactsModelReadChanged(){main.removeCallbacks(refresh);if(!retiring&&session!=null)main.post(refresh);}
    private void retire(){retiring=true;main.removeCallbacks(refresh);if(foreground)stopForeground(STOP_FOREGROUND_REMOVE);foreground=false;stopSelf();}
    @Override public void onDestroy(){
        boolean owner=live==this;if(owner)live=null;main.removeCallbacks(refresh);
        ContactsModelReadSession previous=session;String oldTask=task;session=null;task=null;
        if(previous!=null)previous.removeListener(this);if(owner&&previous!=null)previous.foregroundLost(oldTask);
        foreground=false;super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
