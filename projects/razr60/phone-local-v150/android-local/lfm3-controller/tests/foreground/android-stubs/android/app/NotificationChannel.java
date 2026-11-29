package android.app;
public final class NotificationChannel {
    public final String id;public final int importance;public Object sound=new Object();public boolean vibration=true,badge=true;
    public NotificationChannel(String id,CharSequence name,int importance){this.id=id;this.importance=importance;}
    public void setDescription(String description){}
    public void setSound(Object sound,Object attributes){this.sound=sound;}
    public void enableVibration(boolean vibration){this.vibration=vibration;}
    public void setShowBadge(boolean badge){this.badge=badge;}
}
