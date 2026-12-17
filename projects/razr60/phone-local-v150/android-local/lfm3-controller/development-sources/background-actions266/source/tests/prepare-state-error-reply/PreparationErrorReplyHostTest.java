package org.trillionnium.hepta.background;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PreparationErrorReplyHostTest {
    private static int assertions,cases;
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static PublicPreparationErrorReply gate(Object request,Object peer,long deadline){
        return PublicPreparationErrorReply.authenticated(true,"prepare_state",request,peer,1000,deadline);
    }
    public static void main(String[] args)throws Exception{
        Object request=new Object(),peer=new Object();
        check(PublicPreparationErrorReply.authenticated(false,"prepare_state",request,peer,1000,4000)==null,"private scope ineligible");cases++;
        for(String op:new String[]{"prepare","prepare_done","permission_click","close","display_policy"}){
            check(PublicPreparationErrorReply.authenticated(true,op,request,peer,1000,4000)==null,"only prepare_state is eligible");cases++;
        }
        check(PublicPreparationErrorReply.authenticated(true,"prepare_state",null,peer,1000,4000)==null,"missing authenticated request");cases++;
        check(PublicPreparationErrorReply.authenticated(true,"prepare_state",request,null,1000,4000)==null,"missing original peer");cases++;
        check(PublicPreparationErrorReply.authenticated(true,"prepare_state",request,peer,1000,1000)==null,"expired admission");cases++;
        PublicPreparationErrorReply g=gate(request,peer,5000);
        check(!g.pending(peer,1100,0)&&!g.expired(peer,6000,0),"successful/unarmed requests receive no protection");cases++;
        check(!g.arm(new Object(),peer,1100,1500,false,false,false,false),"same-value replacement request cannot arm");cases++;
        check(!g.arm(request,new Object(),1100,1500,false,false,false,false),"replacement connection cannot arm");cases++;
        for(int i=0;i<4;i++){
            boolean closing=i==0,dispatched=i==1,requestDispatched=i==2,effect=i==3;
            check(!g.arm(request,peer,1100,1500,closing,dispatched,requestDispatched,effect),"closing or any entered effect cannot arm");cases++;
        }
        check(!g.arm(request,peer,5000,1500,false,false,false,false),"original request deadline is decisive");cases++;
        check(!g.arm(request,peer,1100,0,false,false,false,false),"zero cleanup budget rejects");cases++;
        check(g.arm(request,peer,1100,1500,false,false,false,false),"original failed read arms before retirement");
        check(!g.pending(peer,1099,0),"clock cannot precede failure");
        check(g.pending(peer,1100,0)&&g.pending(peer,2599,0),"bounded wait before cleanupAt publication");
        check(!g.pending(peer,2600,0)&&g.expired(peer,2600,0),"original 1500ms cleanup bound is exclusive");cases++;
        check(g.pending(peer,1499,1500)&&!g.pending(peer,1500,1500)&&g.expired(peer,1500,1500),"actual earlier cleanup watchdog wins");cases++;
        check(!g.pending(peer,2600,8000),"later cleanup phase cannot extend failure budget");cases++;
        check(!g.pending(new Object(),1200,0)&&!g.expired(new Object(),9000,0),"protection and close stay on exact peer");cases++;
        check(!g.arm(request,peer,2000,9000,false,false,false,false),"no second arm extends reply");cases++;
        PublicPreparationErrorReply shortRequest=gate(request,peer,1250);
        check(shortRequest.arm(request,peer,1100,1500,false,false,false,false),"short request arms");
        check(shortRequest.pending(peer,1249,8000)&&!shortRequest.pending(peer,1250,8000)&&shortRequest.expired(peer,1250,8000),"request bound wins during closing");cases++;
        PublicPreparationErrorReply overflow=PublicPreparationErrorReply.authenticated(true,"prepare_state",request,peer,Long.MAX_VALUE-10,Long.MAX_VALUE);
        check(!overflow.arm(request,peer,Long.MAX_VALUE-9,1500,false,false,false,false),"deadline overflow rejects");cases++;

        // Deterministic interleaving of the actual production gate: monitor is
        // already in flight before retirement, then returns after arm. No sleep,
        // Android Binder or successful cleanup is simulated by this test.
        PublicPreparationErrorReply race=gate(request,peer,5000);
        CountDownLatch entered=new CountDownLatch(1),retired=new CountDownLatch(1);
        AtomicBoolean monitorClosed=new AtomicBoolean(),expiredClosed=new AtomicBoolean();
        Thread monitor=new Thread(()->{
            entered.countDown();try{retired.await();}catch(InterruptedException e){throw new AssertionError(e);}
            if(!race.pending(peer,1102,2601))monitorClosed.set(true);
            if(race.expired(peer,2600,2601))expiredClosed.set(true);
        });
        monitor.start();entered.await();check(race.arm(request,peer,1100,1500,false,false,false,false),"failure is published before retirement");
        retired.countDown();monitor.join();check(!monitorClosed.get(),"late retirement monitor does not preempt original error reply");
        check(expiredClosed.get(),"same socket is closed at old bound despite closing state");cases++;
        System.out.println("{\"schema\":\"hepta.prepare-state-error-reply-host-test.v1\",\"passed\":true,\"cases\":"+cases+",\"assertions\":"+assertions+",\"phone_operations\":0,\"android_ipc_executed\":false}");
    }
}
