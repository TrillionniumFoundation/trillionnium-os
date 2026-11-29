package android.app;
import android.content.Context;
import android.content.Intent;
public final class PendingIntent {
    public static final int FLAG_IMMUTABLE=1,FLAG_UPDATE_CURRENT=2;
    public static final java.util.Map<String,PendingIntent> existing=new java.util.HashMap<>();
    public Intent intent;public final int flags;
    private PendingIntent(Intent intent,int flags){this.intent=intent;this.flags=flags;}
    public static PendingIntent getService(Context context,int requestCode,Intent intent,int flags){
        String key=requestCode+"|"+intent.identity();PendingIntent old=existing.get(key);
        if(old!=null){if((flags&FLAG_UPDATE_CURRENT)!=0)old.intent=intent;return old;}
        PendingIntent created=new PendingIntent(intent,flags);existing.put(key,created);return created;
    }
}
