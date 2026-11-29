package android.os;
public final class Handler {
    public static final java.util.List<Runnable> delayed=new java.util.ArrayList<>();
    public Handler(Looper looper){}
    public boolean postDelayed(Runnable runnable,long delay){delayed.add(runnable);return true;}
    public static void runDelayed(){java.util.List<Runnable> copy=new java.util.ArrayList<>(delayed);delayed.clear();for(Runnable r:copy)r.run();}
}
