package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Cancellation notification only. A cancelled token or detached callback is
 * never evidence that an OCR/native call has returned or released its resources. */
final class NativeCalendarOcrCancellation implements AutoCloseable {
    private final AtomicBoolean ownerCancelled;
    private final List<Registration> registrations=new ArrayList<Registration>();
    private boolean requested,closed;
    private RuntimeException callbackFailure;
    NativeCalendarOcrCancellation(AtomicBoolean ownerCancelled){
        if(ownerCancelled==null)throw new IllegalArgumentException("original task cancellation required");
        this.ownerCancelled=ownerCancelled;
    }
    synchronized boolean isCancelled(){return requested||closed||ownerCancelled.get();}
    Registration register(Runnable callback){
        if(callback==null)throw new IllegalArgumentException("cancellation callback required");
        Registration registration=new Registration(this,callback);boolean notify;
        synchronized(this){notify=isCancelled();if(!notify)registrations.add(registration);}
        if(notify)registration.fire();
        return registration;
    }
    void cancel(){
        List<Registration> pending;
        synchronized(this){requested=true;pending=new ArrayList<Registration>(registrations);registrations.clear();}
        for(Registration registration:pending)registration.fire();
    }
    synchronized void requireHealthy(){
        if(callbackFailure!=null)throw new IllegalStateException("OCR cancellation notification failed",callbackFailure);
    }
    @Override public void close(){
        List<Registration> pending;
        synchronized(this){closed=true;pending=new ArrayList<Registration>(registrations);registrations.clear();}
        for(Registration registration:pending)registration.close();
    }
    static final class Registration implements AutoCloseable {
        private final NativeCalendarOcrCancellation owner;private final Runnable callback;
        private boolean closed,fired;
        Registration(NativeCalendarOcrCancellation owner,Runnable callback){this.owner=owner;this.callback=callback;}
        synchronized void fire(){
            if(closed||fired)return;fired=true;
            try{callback.run();}catch(RuntimeException error){synchronized(owner){if(owner.callbackFailure==null)owner.callbackFailure=error;}}
        }
        @Override public void close(){
            synchronized(this){closed=true;}
            synchronized(owner){owner.registrations.remove(this);}
        }
    }
}
