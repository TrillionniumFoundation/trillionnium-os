package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/** Real production owner, adversarial event orderings; no Android/device dependency. */
public final class TaskForegroundOwnerTest {
    static int checks,cases;
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static String token(int n){return String.format("%032x",n);}
    static final class Handle implements TaskForegroundOwner.ServiceHandle {
        int closes,descriptions;TaskForegroundOwner.State state;
        Runnable onClose;
        public void describe(TaskForegroundOwner.Lease lease,TaskForegroundOwner.State state){descriptions++;this.state=state;}
        public void close(TaskForegroundOwner.Lease lease){closes++;if(onClose!=null)onClose.run();}
    }
    static final class Harness {
        final List<String> events=new ArrayList<>();int cancellations,starts,dispatches;
        boolean rejectStart;
        final TaskForegroundOwner owner=new TaskForegroundOwner(lease->{
            starts++;events.add("fg-request:"+lease.generation);
            if(rejectStart)throw new IllegalStateException("framework start refused");
        },(lease,reason)->{cancellations++;events.add("cancel:"+lease.generation+":"+reason);});
        TaskForegroundOwner.Lease begin(long g,int t){return owner.begin(g,token(t));}
        void committed(TaskForegroundOwner.Lease lease){events.add("journal-committed");owner.reservationCommitted(lease,()->{dispatches++;events.add("dispatch-permitted");});}
        void ready(TaskForegroundOwner.Lease lease,Handle handle){events.add("platform-promoted");owner.promoted(lease.generation,lease.token,handle);}
    }
    static void caseRun(Runnable test){test.run();cases++;}
    public static void main(String[] args)throws Exception{
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,1);h.committed(l);
            check(h.dispatches==0&&!h.owner.claimWork(l),"disk commit must not substitute for foreground promotion");
            h.ready(l,new Handle());check(h.dispatches==1&&h.owner.claimWork(l),"both barriers permit one start");
            check(!h.owner.claimWork(l),"controller start cannot be claimed twice");
            check(h.events.indexOf("dispatch-permitted")>h.events.indexOf("platform-promoted"),"dispatch follows actual promotion");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,2);Handle s=new Handle();h.ready(l,s);
            check(h.dispatches==0&&!h.owner.claimWork(l),"promotion must not bypass durable reservation");
            h.committed(l);h.ready(l,s);check(h.dispatches==1,"duplicate Android delivery cannot dispatch twice");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,3);
            h.owner.requestStop(1,l.token,"stop");h.committed(l);h.ready(l,new Handle());
            check(h.dispatches==0&&!h.owner.claimWork(l),"cancel before late promotion/commit forbids work");
            check(h.cancellations==1,"stop callback occurs once");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,4);h.committed(l);
            h.owner.promotionExpired(1,l.token);h.ready(l,new Handle());
            check(h.cancellations==1&&h.dispatches==0,"readiness timeout never starts a model on late delivery");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,5);h.ready(l,new Handle());h.committed(l);
            h.owner.promotionExpired(1,l.token);check(h.cancellations==0,"old watchdog cannot stop already-promoted work");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease old=h.begin(1,6);Handle oldService=new Handle();h.ready(old,oldService);h.committed(old);
            check(h.owner.finish(old,true,true,true),"completed old lease closes");
            TaskForegroundOwner.Lease next=h.begin(2,7);Handle nextService=new Handle();h.ready(next,nextService);h.committed(next);
            h.owner.requestStop(old.generation,old.token,"stale-stop");
            h.owner.serviceDestroyed(old.generation,old.token,oldService);
            check(h.cancellations==0&&h.owner.claimWork(next),"old Stop and onDestroy cannot touch successor");
            check(!h.owner.promoted(old.generation,old.token,oldService),"old Start rejected");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease next=h.begin(2,8);Handle s=new Handle();
            h.owner.trackUnreadyService(s);h.committed(next);
            check(h.dispatches==0&&!h.owner.claimWork(next),"stale-start-created Service is teardown-only");
            h.owner.promotionExpired(2,next.token);check(h.cancellations==1,"provisional handle does not disable timeout");
            check(h.owner.finish(next,true,true,true)&&s.closes==1,"cancelled provisional service is closed");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,9);Handle s=new Handle();h.ready(l,s);h.committed(l);h.owner.claimWork(l);
            h.owner.serviceDestroyed(1,l.token,s);
            check(h.owner.state(l)==TaskForegroundOwner.State.UNKNOWN&&h.cancellations==1,"lost FGS stops owned work and records uncertainty");
            Handle replacement=new Handle();h.ready(l,replacement);
            check(!h.owner.claimWork(l)&&h.dispatches==1,"replacement service cannot resume stopped work");
            check(!h.owner.finish(l,true,false,true)&&replacement.closes==0,"STOP_UNKNOWN is not terminal cleanup");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,10);Handle s=new Handle();h.ready(l,s);h.committed(l);h.owner.claimWork(l);
            check(!h.owner.finish(l,false,true,true),"live workers retain FGS");
            check(!h.owner.finish(l,true,true,false),"uncommitted terminal journal retains FGS");
            check(!h.owner.finish(l,true,false,true),"unknown resource cleanup retains FGS");
            check(s.closes==0&&h.owner.hasLease(),"all incomplete endings still owned");
            check(h.owner.finish(l,true,true,true)&&s.closes==1&&!h.owner.hasLease(),"fully drained known terminal retires once");
            check(!h.owner.finish(l,true,true,true)&&s.closes==1,"duplicate terminal delivery is inert");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,11);Handle s=new Handle();h.ready(l,s);
            s.onClose=()->h.owner.serviceDestroyed(l.generation,l.token,s);
            h.owner.finish(l,true,true,true);check(h.cancellations==0,"normal teardown onDestroy cannot invent cancellation");
        });
        caseRun(()->{
            Harness h=new Harness();h.rejectStart=true;boolean threw=false;
            try{h.begin(1,12);}catch(IllegalStateException expected){threw=true;}
            check(threw&&!h.owner.hasLease(),"framework start exception retires pending authority");
            check(!h.owner.promoted(1,token(12),new Handle()),"late accepted Android delivery cannot recover rejected lease");
        });
        caseRun(()->{
            Harness h=new Harness();check(!h.owner.promoted(90,token(13),new Handle()),"new process has no replayable task");
            h.owner.requestStop(90,token(13),"old notification");check(h.starts==0&&h.cancellations==0,"old notification in fresh process creates no work");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,14);h.committed(l);
            h.owner.promotionFailed(1,l.token,"missing FGS permission");h.ready(l,new Handle());
            check(h.dispatches==0&&!h.owner.claimWork(l)&&h.cancellations==1,"promotion failure is never a fallback to unprotected execution");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,15);h.ready(l,new Handle());h.committed(l);h.owner.claimWork(l);
            h.owner.requestStop(1,l.token,"stop");h.owner.requestStop(1,l.token,"duplicate stop");
            check(h.cancellations==1&&h.owner.hasLease(),"Stop requests cancellation and does not pretend cleanup completed");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,16);h.committed(l);boolean threw=false;
            try{h.committed(l);}catch(IllegalStateException expected){threw=true;}
            check(threw&&h.dispatches==0,"duplicate reservation callback cannot add a second start continuation");
        });
        caseRun(()->{
            Harness h=new Harness();TaskForegroundOwner.Lease l=h.begin(1,17);h.owner.finish(l,true,true,true);boolean threw=false;
            try{h.begin(1,18);}catch(IllegalArgumentException expected){threw=true;}
            check(threw,"generation reuse is refused even with a new token");
        });
        Harness threaded=new Harness();TaskForegroundOwner.Lease lease=threaded.begin(1,19);AtomicReference<Throwable> observed=new AtomicReference<>();
        Thread t=new Thread(()->{check(threaded.owner.hasLease(),"worker can read ownership");try{threaded.owner.requestStop(1,lease.token,"off-main");}catch(Throwable failure){observed.set(failure);}});
        t.start();t.join();check(observed.get() instanceof IllegalStateException&&threaded.cancellations==0,"worker cannot mutate main-thread service ownership");cases++;
        System.out.println("{\"suite\":\"task-foreground-owner\",\"cases\":"+cases+",\"checks\":"+checks+",\"status\":\"PASS\"}");
    }
}
