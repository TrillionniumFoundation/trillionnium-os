package android.app;
import android.content.Intent;
public class Service extends android.content.Context {
    public static final int START_NOT_STICKY=2,STOP_FOREGROUND_REMOVE=1;
    public static Application application;
    public boolean rejectPromotion;public int promotions,stops,removed,lastType,stopResultCalls,lastStartId;
    public Application getApplication(){return application;}
    public void onCreate(){}
    public int onStartCommand(Intent intent,int flags,int startId){return START_NOT_STICKY;}
    public void onDestroy(){}
    public void onTaskRemoved(Intent intent){}
    public android.os.IBinder onBind(Intent intent){return null;}
    public void startForeground(int id,Notification notification){if(rejectPromotion)throw new SecurityException("denied");promotions++;NotificationManager.instance.notify(id,notification);lastType=0;}
    public void startForeground(int id,Notification notification,int type){startForeground(id,notification);lastType=type;}
    public void stopForeground(int flags){removed++;}
    public void stopSelf(){stops++;}
    public boolean stopSelfResult(int startId){stopResultCalls++;if(startId==lastStartId){stops++;return true;}return false;}
}
