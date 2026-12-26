package org.trillionnium.hepta.local;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.function.BooleanSupplier;
import java.util.function.LongPredicate;

/** The sole takeScreenshot API site. Callers supply their existing live scope
 * checks; the scheduler never manufactures a window, task, permit or deadline. */
final class AccessibilityScreenshotCapture {
    interface Guard {boolean validate()throws Exception;}
    interface Failure {void rejected(Exception error);}
    private static final class Connection {
        final WeakReference<AccessibilityService> service;
        final ScreenshotCooldown queue;
        Connection(AccessibilityService service){
            this.service=new WeakReference<>(service);
            final Handler main=new Handler(Looper.getMainLooper());
            queue=new ScreenshotCooldown(new ScreenshotCooldown.Port(){
                public long uptime(){return SystemClock.uptimeMillis();}
                public long elapsed(){return SystemClock.elapsedRealtime();}
                public boolean onMain(){return Looper.myLooper()==Looper.getMainLooper();}
                public boolean post(Runnable read,long delay){return main.postDelayed(read,delay);}
            });
        }
    }
    private static final ArrayList<Connection> connections=new ArrayList<>();
    private static synchronized ScreenshotCooldown queue(AccessibilityService service){
        for(Iterator<Connection> i=connections.iterator();i.hasNext();){
            Connection value=i.next();AccessibilityService current=value.service.get();
            if(current==null)i.remove();else if(current==service)return value.queue;
        }
        Connection value=new Connection(service);connections.add(value);return value.queue;
    }
    static void request(final AccessibilityService service,final int display,final long deadline,
            final BooleanSupplier pending,final Guard guard,final LongPredicate begin,
            final AccessibilityService.TakeScreenshotCallback callback,final Failure rejected){
        if(service==null||pending==null||guard==null||begin==null||callback==null||rejected==null)
            throw new IllegalArgumentException("original screenshot service, owner and callback required");
        queue(service).submit(new ScreenshotCooldown.Read(deadline){
            boolean pending(){return pending.getAsBoolean();}
            boolean validate()throws Exception{return guard.validate();}
            boolean begin(long elapsed){return begin.test(elapsed);}
            void invoke(){service.takeScreenshot(display,service.getMainExecutor(),callback);}
            void failed(Exception failure){rejected.rejected(failure);}
        });
    }
    private AccessibilityScreenshotCapture(){}
}
