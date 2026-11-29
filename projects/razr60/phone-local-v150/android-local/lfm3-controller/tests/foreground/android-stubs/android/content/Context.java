package android.content;
public class Context {
    public static final java.util.List<Intent> starts=new java.util.ArrayList<>();
    public Context getApplicationContext(){return this;}
    public ComponentName startForegroundService(Intent intent){starts.add(intent);return new ComponentName();}
    public <T>T getSystemService(Class<T> type){return type.cast(android.app.NotificationManager.instance);}
}
