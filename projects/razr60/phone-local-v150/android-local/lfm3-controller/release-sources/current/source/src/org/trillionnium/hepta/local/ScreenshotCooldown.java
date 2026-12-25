package org.trillionnium.hepta.local;

import java.util.ArrayDeque;

/** One queue per actual AccessibilityService instance. This is scheduling only:
 * every caller retains its original live read checks, deadline and buffer owner.
 * The platform limits requests using uptime; task deadlines use elapsed time.
 * Neither clock is substituted for the other and no failed request is retried. */
final class ScreenshotCooldown {
    static final long MINIMUM_GAP_MILLIS=334L;
    private static final int MAX_QUEUED_READS=32;
    interface Port {
        long uptime();
        long elapsed();
        boolean onMain();
        boolean post(Runnable operation,long delayMillis);
    }
    abstract static class Read {
        final long deadline;
        Read(long deadline){this.deadline=deadline;}
        abstract boolean pending();
        abstract boolean validate()throws Exception;
        abstract boolean begin(long elapsed);
        abstract void invoke()throws Exception;
        abstract void failed(Exception failure);
    }
    private static final class Clock {
        final long uptime,elapsed;
        Clock(long uptime,long elapsed){this.uptime=uptime;this.elapsed=elapsed;}
    }
    private final Port port;
    private final ArrayDeque<Read> reads=new ArrayDeque<>();
    private long lastUptime=-1,lastElapsed=-1,notBeforeUptime;
    private boolean wakePending;
    private Exception poisoned;
    ScreenshotCooldown(Port port){if(port==null)throw new IllegalArgumentException("screenshot clock/queue required");this.port=port;}

    void submit(final Read read){
        if(read==null)throw new IllegalArgumentException("original screenshot read required");
        try{
            if(!port.post(()->enqueue(read),0))read.failed(failure("MAIN_QUEUE_UNAVAILABLE"));
        }catch(RuntimeException error){read.failed(error);}
    }
    private void enqueue(Read read){
        if(!port.onMain()){read.failed(failure("MAIN_THREAD_REQUIRED"));return;}
        if(poisoned!=null){read.failed(poisoned);return;}
        if(reads.size()>=MAX_QUEUED_READS){read.failed(failure("QUEUE_BOUND"));return;}
        reads.add(read);
        if(!wakePending)pump();
    }
    private Clock clock(){
        long uptime=port.uptime(),elapsed=port.elapsed();
        if(uptime<0||elapsed<0||uptime<lastUptime||elapsed<lastElapsed)
            throw failure("CLOCK_CHANGED");
        lastUptime=uptime;lastElapsed=elapsed;return new Clock(uptime,elapsed);
    }
    private void pump(){
        if(!port.onMain()){poison(failure("MAIN_THREAD_REQUIRED"));return;}
        while(!reads.isEmpty()){
            Read read=reads.peek();
            Clock now;
            try{now=clock();}catch(RuntimeException unknown){poison(unknown);return;}
            if(!read.pending()){reads.remove();continue;}
            if(read.deadline<=0||now.elapsed>=read.deadline){reads.remove();read.failed(failure("ORIGINAL_DEADLINE"));continue;}
            long delay=notBeforeUptime>now.uptime?notBeforeUptime-now.uptime:0;
            // Equality is too late: the existing deadline is strictly exclusive.
            if(delay>=read.deadline-now.elapsed){reads.remove();read.failed(failure("COOLDOWN_EXCEEDS_ORIGINAL_DEADLINE"));continue;}
            if(delay>0){
                wakePending=true;
                boolean queued;
                try{queued=port.post(()->{wakePending=false;pump();},delay);}
                catch(RuntimeException error){wakePending=false;poison(error);return;}
                if(!queued){wakePending=false;poison(failure("MAIN_QUEUE_UNAVAILABLE"));}
                return;
            }
            reads.remove();boolean invoked=false;
            try{
                // This executes after the wait, on the original main queue.
                // validate must not mark a request issued or create authority.
                if(!read.validate())continue;
                Clock ready=clock();
                if(ready.elapsed>=read.deadline)throw failure("ORIGINAL_DEADLINE");
                if(!read.pending()||!read.begin(ready.elapsed))continue;
                invoked=true;
                read.invoke();
            }catch(Exception error){read.failed(error);}
            finally{
                if(invoked){
                    try{
                        Clock returned=clock();
                        if(returned.uptime>Long.MAX_VALUE-MINIMUM_GAP_MILLIS)
                            throw failure("CLOCK_BOUND");
                        // IAccessibilityServiceConnection.takeScreenshot is a
                        // synchronous Binder call. Its server admission precedes
                        // this return, even when callback delivery is later.
                        notBeforeUptime=returned.uptime+MINIMUM_GAP_MILLIS;
                    }catch(RuntimeException unknown){read.failed(unknown);poison(unknown);return;}
                }
            }
        }
    }
    private void poison(Exception error){
        poisoned=error;
        while(!reads.isEmpty())reads.remove().failed(error);
    }
    private static IllegalStateException failure(String code){
        return new IllegalStateException("ACCESSIBILITY_SCREENSHOT_SCHEDULE_"+code);
    }
}
