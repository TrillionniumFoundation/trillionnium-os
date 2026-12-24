package org.trillionnium.hepta.local;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;

/** Executes the actual Android service adapter against deterministic platform lifecycle doubles. */
public final class LocalTaskForegroundServiceTest {
    static int cases,checks;
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static String token(int n){return String.format("%032x",n);}
    static final class Harness {
        int dispatched,cancelled;final TaskForegroundOwner owner;LocalTaskForegroundService service;
        Harness(){
            Context.starts.clear();Handler.delayed.clear();PendingIntent.existing.clear();Build.VERSION.SDK_INT=35;
            LocalProbeApplication app=new LocalProbeApplication();Service.application=app;
            owner=LocalTaskForegroundService.createOwner(app,(lease,reason)->cancelled++);app.tasks.owner=owner;
            service=newService();
        }
        LocalTaskForegroundService newService(){LocalTaskForegroundService s=new LocalTaskForegroundService();s.onCreate();return s;}
        TaskForegroundOwner.Lease begin(long generation,int value){return owner.begin(generation,token(value));}
        void committed(TaskForegroundOwner.Lease lease){owner.reservationCommitted(lease,()->{check(service.promotions>0,"actual startForeground must precede continuation");dispatched++;});}
        int deliver(Intent intent,int id){service.lastStartId=id;return service.onStartCommand(intent,0,id);}
    }
    static void run(Runnable test){test.run();cases++;}
    public static void main(String[] args){
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,1);h.committed(l);
            check(h.dispatched==0&&Context.starts.size()==1,"requesting FGS alone cannot dispatch");
            Intent start=Context.starts.get(0);check(start.extras.size()==2&&!start.extras.containsKey("owner"),"service intent contains identity only, never task payload");
            check(h.deliver(start,1)==Service.START_NOT_STICKY,"service cannot be sticky/replayed");
            check(h.dispatched==1&&h.service.lastType==android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,"target35 uses declared specialUse type");
            NotificationManager n=NotificationManager.instance;
            check(n.channel.importance==NotificationManager.IMPORTANCE_LOW&&n.channel.sound==null&&!n.channel.vibration&&!n.channel.badge,"channel cannot cause sound/vibration/heads-up defaults");
            check(n.notification.defaults==0&&n.notification.sound==null&&n.notification.vibrate.length==0
                    &&n.notification.onlyOnce&&n.notification.ongoing,"ongoing status uses silent platform notification defaults");
            check(n.notification.actions.size()==1&&(n.notification.actions.get(0).pending.flags&PendingIntent.FLAG_IMMUTABLE)!=0,"only immutable Stop action");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease old=h.begin(1,2);h.committed(old);h.deliver(Context.starts.get(0),1);
            PendingIntent oldStop=NotificationManager.instance.notification.actions.get(0).pending;
            h.owner.finish(old,true,true,true);h.service=h.newService();
            TaskForegroundOwner.Lease next=h.begin(2,3);h.committed(next);h.deliver(Context.starts.get(1),2);
            PendingIntent newStop=NotificationManager.instance.notification.actions.get(0).pending;
            check(oldStop!=newStop&&!oldStop.intent.getData().toString().equals(newStop.intent.getData().toString()),"new notification cannot mutate old PendingIntent identity");
            h.deliver(oldStop.intent,3);check(h.cancelled==0&&h.owner.claimWork(next),"old notification cannot stop successor");
            check(h.service.stops==0,"stale Stop cannot stop successor service");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease old=h.begin(1,4);h.committed(old);Intent late=Context.starts.get(0);
            h.owner.requestStop(old.generation,old.token,"cancel");h.owner.finish(old,true,true,true);
            h.deliver(late,1);check(h.dispatched==0&&!h.owner.hasLease(),"late Start after terminal cannot revive work");
            check(h.service.promotions==1&&h.service.stops==1,"late FGS delivery promptly promotes then tears down without timeout crash");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease old=h.begin(1,5);Intent stale=Context.starts.get(0);h.owner.finish(old,true,true,true);
            TaskForegroundOwner.Lease next=h.begin(2,6);h.committed(next);
            h.deliver(stale,1);check(h.dispatched==0&&h.owner.state(next)==TaskForegroundOwner.State.WAITING,"old Start cannot satisfy successor readiness");
            h.deliver(Context.starts.get(1),2);check(h.dispatched==1,"matching successor command still starts once");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,7);h.committed(l);h.service.rejectPromotion=true;
            h.deliver(Context.starts.get(0),1);check(h.cancelled==1&&h.dispatched==0&&!h.owner.claimWork(l),"framework promotion failure prevents native work");
            check(h.service.stops==1,"failed foreground attempt does not leave started service hanging");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,8);h.committed(l);Handler.runDelayed();
            check(h.cancelled==1,"readiness watchdog requests exact lease cancellation");
            h.deliver(Context.starts.get(0),1);check(h.dispatched==0,"late service after watchdog cannot dispatch");
            h.owner.finish(l,true,true,true);check(h.service.stops==1,"only proven cancellation drain releases service");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease old=h.begin(1,9);h.committed(old);h.deliver(Context.starts.get(0),1);
            Intent stop=NotificationManager.instance.notification.actions.get(0).pending.intent;
            Harness fresh=new Harness();fresh.deliver(stop,1);
            check(fresh.cancelled==0&&fresh.dispatched==0&&Context.starts.isEmpty(),"old Stop delivered to fresh process creates no task");
            check(fresh.service.promotions==0&&fresh.service.stops==1,"old Stop does not create a new FGS");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,10);h.committed(l);h.deliver(Context.starts.get(0),1);h.owner.claimWork(l);
            h.service.onDestroy();check(h.cancelled==1&&h.owner.state(l)==TaskForegroundOwner.State.UNKNOWN,"unexpected Android destruction cancels and preserves uncertainty");
            check(!h.owner.finish(l,true,false,true),"service destruction is not cleanup proof");
        });
        run(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,11);h.committed(l);h.deliver(Context.starts.get(0),1);
            h.service.onTaskRemoved(null);check(h.cancelled==0&&h.owner.hasLease(),"removing UI task keeps separately owned execution");
            h.deliver(null,2);check(h.dispatched==1&&h.service.stops==0,"null intent cannot restart or terminate valid in-memory task");
        });
        run(()->{
            Harness h=new Harness();Build.VERSION.SDK_INT=30;TaskForegroundOwner.Lease l=h.begin(1,12);h.committed(l);h.deliver(Context.starts.get(0),1);
            check(h.dispatched==1&&h.service.lastType==0,"API30 uses supported foreground overload without API34 type");
        });
        System.out.println("{\"suite\":\"task-foreground-service-host-adapter\",\"cases\":"+cases+",\"checks\":"+checks+",\"status\":\"PASS\",\"android_runtime_test\":false}");
    }
}
