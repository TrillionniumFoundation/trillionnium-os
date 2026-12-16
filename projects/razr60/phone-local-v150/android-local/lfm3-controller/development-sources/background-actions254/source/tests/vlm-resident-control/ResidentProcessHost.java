package org.trillionnium.hepta.local;
import java.io.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public final class ResidentProcessHost {
    static final String G=repeat('a'),T=repeat('b'),L=repeat('c'),R=repeat('d'),N=repeat('f'),H=hash('1');
    static String python,helper;static int cases,checks;
    static String name;
    static String repeat(char c){return new String(new char[32]).replace('\0',c);}
    static String hash(char c){return new String(new char[64]).replace('\0',c);}
    static void check(boolean v){checks++;if(!v)throw new AssertionError(name+" check "+checks);}
    static void rejected(Checked work)throws Exception{
        boolean rejected=false;try{work.run();}catch(Exception expected){rejected=true;}check(rejected);
    }
    interface Checked{void run()throws Exception;}
    static final VlmResidentProcessSession.Guard GUARD=new VlmResidentProcessSession.Guard(){public void requireCurrent(){}};
    static void begin(String v){name=v;cases++;}
    static Process child(String mode)throws Exception{
        return new ProcessBuilder(python,"-u",helper,mode,G,T).redirectError(ProcessBuilder.Redirect.INHERIT).start();
    }
    static final class Setup{
        final Process child;final OwnedWorkerCancellation cancellation;final VlmResidentProcessSession session;
        Setup(String mode)throws Exception{
            child=child(mode);cancellation=new OwnedWorkerCancellation(G,T);
            session=new VlmResidentProcessSession(child,G,T,L,cancellation);
        }
        VlmResidentProcessSession.Retirement run(String request,String nonce,int sequence,long millis)throws Exception{
            long submitted=System.nanoTime();
            return session.exchange(request,nonce,sequence,H,submitted,submitted+TimeUnit.MILLISECONDS.toNanos(millis),GUARD);
        }
        VlmResidentProcessSession.Exit finish(boolean graceful)throws Exception{
            long submitted=System.nanoTime();
            VlmResidentProcessSession.Exit end=session.finish(submitted,submitted+TimeUnit.SECONDS.toNanos(22),graceful);
            end.requireHeld(session,child);check(end.observed&&!child.isAlive());check(end.channelsDrained);return end;
        }
    }
    static void failed(String mode,long millis)throws Exception{
        begin(mode);Setup s=new Setup(mode);rejected(()->s.run(R,N,1,millis));
        check(s.session.failed());VlmResidentProcessSession.Exit end=s.finish(false);
        check(!end.closeSubmitted);check(end.code!=null);check(!s.child.isAlive());
    }
    public static void main(String[] args)throws Exception{
        python=args[0];helper=args[1];
        begin("private-capability-constructors");
        for(Class<?> c:new Class<?>[]{VlmResidentProcessSession.Retirement.class,VlmResidentProcessSession.Exit.class,VlmResidentProcessSession.PreSessionAbortExit.class}){
            int declared=0;
            for(Constructor<?> constructor:c.getDeclaredConstructors()){
                if(constructor.isSynthetic())continue; // Java 8's enclosing-class access bridge is not a source constructor.
                declared++;check(Modifier.isPrivate(constructor.getModifiers()));
            }
            check(declared==1);
        }

        begin("two-requests-same-real-child-fresh-sequence-real-close");
        Setup first=new Setup("ok");
        VlmResidentProcessSession.Retirement a=first.run(R,N,1,5000);
        a.requireHeld(first.session,first.child,true);
        check(first.child.isAlive());check(a.workerPid==first.child.pid());check(first.session.requestsSent()==1);
        check(!first.cancellation.snapshot().exitObserved);
        VlmResidentProcessSession.Retirement b=first.run(repeat('2'),repeat('3'),2,5000);
        b.requireHeld(first.session,first.child,true);
        check(first.child.isAlive()&&b.workerPid==a.workerPid);
        rejected(()->a.requireHeld(first.session,first.child,true));
        VlmResidentProcessSession.Exit normal=first.finish(true);
        check(normal.closeSubmitted&&Integer.valueOf(0).equals(normal.code)&&!normal.forceSent&&normal.protocolValid);
        rejected(()->b.requireHeld(first.session,first.child,false));
        check(new String(first.session.controlTranscript(),java.nio.charset.StandardCharsets.US_ASCII).contains("HEPTA_VLM_V2_RETIRED"));

        begin("foreign-process-cannot-use-live-retirement");
        Setup owner=new Setup("ok");Process other=child("no-reply");
        try{
            VlmResidentProcessSession.Retirement proof=owner.run(R,N,1,5000);
            rejected(()->proof.requireHeld(owner.session,other,true));
        }finally{other.destroyForcibly();other.waitFor();owner.finish(true);}

        for(String mode:new String[]{"bad-ready","exit-after-ready","wrong-request","wrong-sequence","old-protocol","bad-byte","truncated"})
            failed(mode,3000);
        failed("slow-ready",100);
        failed("no-reply",200);
        // READY and inference together exceed D although each part individually fits it.
        failed("cumulative",500);

        begin("duplicate-control-frame-cannot-remain-current");
        Setup dup=new Setup("duplicate");boolean rejected=false;
        try{
            VlmResidentProcessSession.Retirement proof=dup.run(R,N,1,3000);
            long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(1);
            while(System.nanoTime()<until){
                try{proof.requireHeld(dup.session,dup.child,true);}catch(IOException expected){rejected=true;break;}
                Thread.yield();
            }
        }catch(Exception expected){rejected=true;}
        check(rejected);dup.session.cancel();dup.finish(false);

        begin("request-nonce-not-reused");
        Setup reuse=new Setup("ok");reuse.run(R,N,1,5000);
        rejected(()->reuse.run(repeat('2'),N,2,5000));
        check(reuse.session.failed());reuse.finish(false);

        begin("owner-guard-failure-cannot-accept");
        Setup guard=new Setup("ok");long submitted=System.nanoTime();
        rejected(()->guard.session.exchange(R,N,1,H,submitted,submitted+TimeUnit.SECONDS.toNanos(3),
                new VlmResidentProcessSession.Guard(){public void requireCurrent()throws Exception{throw new IOException("owner changed");}}));
        guard.finish(false);

        begin("original-submission-window-not-recomputed");
        Setup late=new Setup("ok");long old=System.nanoTime()-TimeUnit.SECONDS.toNanos(1);
        rejected(()->late.session.exchange(R,N,1,H,old,old+TimeUnit.MILLISECONDS.toNanos(500),GUARD));
        check(late.session.requestsSent()==0);late.finish(false);

        begin("cancel-idle-revokes-private-retirement");
        Setup stop=new Setup("ok");VlmResidentProcessSession.Retirement prior=stop.run(R,N,1,5000);
        stop.session.cancel();rejected(()->prior.requireHeld(stop.session,stop.child,false));stop.finish(false);

        for(String mode:new String[]{"extra-close","bad-close-byte"}){
            begin(mode+"-cannot-prove-normal-close");
            Setup closing=new Setup(mode);closing.run(R,N,1,5000);
            VlmResidentProcessSession.Exit finalExit=closing.finish(true);
            check(finalExit.observed&&Integer.valueOf(0).equals(finalExit.code));
            check(!finalExit.protocolValid);
        }

        for(boolean preattached:new boolean[]{false,true}){
            begin(preattached?"failed-launch-after-cancel-attach-before-session":"failed-launch-before-cancel-attach");
            Process child=child("ok");OwnedWorkerCancellation cancellation=new OwnedWorkerCancellation(G,T);
            if(preattached)cancellation.attach(child,G,T);
            long original=System.nanoTime(),deadline=original+TimeUnit.SECONDS.toNanos(22);
            VlmResidentProcessSession.PreSessionAbortExit abort=VlmResidentProcessSession.abortBeforeSession(child,cancellation,G,T,original,deadline);
            abort.requireHeld(child,cancellation,G,T);
            check(abort.observed&&!child.isAlive()&&abort.channelsClosed&&abort.withinOriginalDeadline);
            check(cancellation.snapshot().requested&&cancellation.snapshot().termAttempts==1&&cancellation.snapshot().forceAttempts==0);
            check(abort.submitted==original&&abort.deadline==deadline);
            rejected(()->abort.requireHeld(child,cancellation,repeat('7'),T));
        }
        begin("created-session-before-lease-bind-cannot-claim-normal-close");
        Setup notBound=new Setup("ok");VlmResidentProcessSession.Exit early=notBound.finish(false);
        check(notBound.session.requestsSent()==0&&!early.closeSubmitted);
        check(notBound.cancellation.snapshot().requested&&!notBound.child.isAlive());

        begin("pre-session-expired-deadline-still-cancels-without-new-proof");
        Process expiredChild=child("ok");OwnedWorkerCancellation expiredCancel=new OwnedWorkerCancellation(G,T);
        long oldStart=System.nanoTime()-TimeUnit.SECONDS.toNanos(2),oldEnd=oldStart+TimeUnit.SECONDS.toNanos(1);
        VlmResidentProcessSession.PreSessionAbortExit expiredAbort=VlmResidentProcessSession.abortBeforeSession(expiredChild,expiredCancel,G,T,oldStart,oldEnd);
        rejected(()->expiredAbort.requireHeld(expiredChild,expiredCancel,G,T));
        check(expiredCancel.isCancellationRequested()&&!expiredAbort.withinOriginalDeadline);
        check(expiredChild.waitFor(5,TimeUnit.SECONDS));check(!expiredChild.isAlive());

        begin("pre-session-cleanup-clock-regression-cannot-prove-retirement");
        Process backwards=child("ok");OwnedWorkerCancellation backwardsCancel=new OwnedWorkerCancellation(G,T);
        final long clockStart=System.nanoTime();final AtomicInteger clockReads=new AtomicInteger();
        VlmResidentProcessSession.PreSessionAbortExit backwardsAbort=VlmResidentProcessSession.abortBeforeSession(backwards,backwardsCancel,G,T,
                clockStart,clockStart+TimeUnit.SECONDS.toNanos(22),()->clockReads.getAndIncrement()==0?clockStart:clockStart-1);
        check(backwardsAbort.observed&&!backwards.isAlive());
        rejected(()->backwardsAbort.requireHeld(backwards,backwardsCancel,G,T));

        begin("foreign-cancellation-owner-refused-before-any-signal");
        Process unbound=child("ok"),foreign=child("ok");OwnedWorkerCancellation foreignCancel=new OwnedWorkerCancellation(G,T);
        foreignCancel.attach(foreign,G,T);long start=System.nanoTime();
        try{
            rejected(()->VlmResidentProcessSession.abortBeforeSession(unbound,foreignCancel,G,T,start,start+TimeUnit.SECONDS.toNanos(22)));
            check(unbound.isAlive()&&foreign.isAlive()&&!foreignCancel.isCancellationRequested());
        }finally{unbound.destroyForcibly();foreign.destroyForcibly();unbound.waitFor();foreign.waitFor();}

        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"checks\":"+checks+
            ",\"real_host_processes_used\":true,\"same_process_retirement_executed\":true,\"real_exit_observed\":true"+
            ",\"android_generation_cleanup_executed\":false,\"sdk_inference_executed\":false,\"phone_contacted\":false}");
    }
}
