package android.app;
import android.content.Context;
public final class Notification {
    public static final String CATEGORY_SERVICE="service";public static final int VISIBILITY_PRIVATE=0,FOREGROUND_SERVICE_IMMEDIATE=1;
    public String title,text,channel;public int defaults=-1;public android.net.Uri sound;public long[] vibrate;public boolean ongoing,onlyOnce,localOnly;public final java.util.List<Action> actions=new java.util.ArrayList<>();
    public static final class Action {
        public final PendingIntent pending;
        Action(PendingIntent pending){this.pending=pending;}
        public static final class Builder {private final PendingIntent pending;public Builder(int icon,CharSequence title,PendingIntent pending){this.pending=pending;}public Action build(){return new Action(pending);}}
    }
    public static final class Builder {
        private final Notification value=new Notification();public Builder(Context context,String channel){value.channel=channel;}
        public Builder setSmallIcon(int icon){return this;}
        public Builder setContentTitle(CharSequence title){value.title=title.toString();return this;}
        public Builder setContentText(CharSequence text){value.text=text.toString();return this;}
        public Builder setCategory(String category){return this;}
        public Builder setOngoing(boolean ongoing){value.ongoing=ongoing;return this;}
        public Builder setOnlyAlertOnce(boolean once){value.onlyOnce=once;return this;}
        public Builder setDefaults(int defaults){value.defaults=defaults;return this;}
        public Builder setSound(android.net.Uri sound){value.sound=sound;return this;}
        public Builder setVibrate(long[] pattern){value.vibrate=pattern;return this;}
        public Builder setShowWhen(boolean show){return this;}
        public Builder setLocalOnly(boolean local){value.localOnly=local;return this;}
        public Builder setVisibility(int visibility){return this;}
        public Builder setForegroundServiceBehavior(int behavior){return this;}
        public Builder addAction(Action action){value.actions.add(action);return this;}
        public Notification build(){return value;}
    }
}
