package android.os;
public class Handler {
    public static final java.util.List<Runnable> queued=new java.util.ArrayList<Runnable>();
    public static long lastDelay;
    public Handler(){}
    public Handler(Looper ignored){}
    public boolean post(Runnable r){r.run();return true;}
    public boolean postDelayed(Runnable r,long delay){lastDelay=delay;queued.add(r);return true;}
    public void removeCallbacks(Runnable r){queued.remove(r);}
}
