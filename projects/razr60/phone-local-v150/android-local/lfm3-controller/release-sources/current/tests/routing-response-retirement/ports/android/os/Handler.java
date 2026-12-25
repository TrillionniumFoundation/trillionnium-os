package android.os;
/** Explicit queued host callback port. Tests decide when to drain; never synchronous post. */
public class Handler {
    public static final java.util.List<Runnable> queued=new java.util.ArrayList<Runnable>();
    public Handler(){} public Handler(Looper l){}
    public boolean post(Runnable r){queued.add(r);return true;}
    public boolean postDelayed(Runnable r,long d){queued.add(r);return true;}
    public void removeCallbacks(Runnable r){queued.remove(r);}
    public void removeCallbacksAndMessages(Object token){queued.clear();}
    public static void clear(){queued.clear();}
}
