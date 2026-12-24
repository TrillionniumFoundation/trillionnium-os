package android.app;
public final class NotificationManager {
    public static final int IMPORTANCE_LOW=2;public static final NotificationManager instance=new NotificationManager();
    public NotificationChannel channel;public Notification notification;
    public void createNotificationChannel(NotificationChannel channel){this.channel=channel;}
    public void notify(int id,Notification notification){this.notification=notification;}
}
