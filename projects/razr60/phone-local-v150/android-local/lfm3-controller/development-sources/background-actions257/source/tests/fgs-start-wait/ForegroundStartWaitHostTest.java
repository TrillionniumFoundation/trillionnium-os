package org.trillionnium.hepta.local;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import org.json.JSONObject;

/** Executes the production pending-start timing state and real journal queue.
 * The clock/executor are deterministic host inputs, not Android lifecycle proof. */
public final class ForegroundStartWaitHostTest {
    private static int cases,assertions;
    private static final List<String> names=new ArrayList<String>();
    private interface Checked {void run()throws Exception;}
    private static final class ManualExecutor implements Executor {
        final ArrayDeque<Runnable> tasks=new ArrayDeque<Runnable>();
        public void execute(Runnable work){tasks.add(work);}
        void one(){tasks.remove().run();}
    }
    public static void main(String[] args)throws Exception{
        run("not_ready_at_old_350ms_boundary_still_waits",()->{
            LocalTaskSession.ForegroundStartWait w=begun(0,350);
            eq(100,w.nextDelay(0,false));eq(100,w.nextDelay(350,false));eq(100,w.nextDelay(900,false));
            eq(0,w.nextDelay(1200,true));
        });
        run("ready_does_not_skip_original_500ms_stability_delay",()->{
            LocalTaskSession.ForegroundStartWait w=begun(1000,500);
            eq(500,w.nextDelay(1000,true));eq(1,w.nextDelay(1499,true));eq(0,w.nextDelay(1500,true));
        });
        run("minimum_stability_delay_retained",()->{
            LocalTaskSession.ForegroundStartWait w=begun(0,-20);
            eq(350,w.nextDelay(0,true));eq(0,w.nextDelay(350,true));
        });
        run("last_millisecond_wait_is_bounded",()->{
            LocalTaskSession.ForegroundStartWait w=begun(0,500);
            eq(1,w.nextDelay(2999,false));eq(-1,w.nextDelay(3000,false));eq(-1,w.nextDelay(3001,true));
        });
        run("ready_exactly_at_three_seconds_accepted",()->{
            LocalTaskSession.ForegroundStartWait w=begun(100,500);eq(0,w.nextDelay(3100,true));
        });
        run("first_ready_after_deadline_never_starts",()->{
            LocalTaskSession.ForegroundStartWait w=begun(100,500);
            eq(-1,w.nextDelay(3101,true));eq(-1,w.nextDelay(3200,true));
        });
        run("deadline_is_not_extended_by_polling",()->{
            LocalTaskSession.ForegroundStartWait w=begun(50,350);
            for(long now=50;now<3050;now+=100)eq(100,w.nextDelay(now,false));
            eq(-1,w.nextDelay(3050,false));
        });
        run("longer_existing_stability_delay_requires_timely_ready",()->{
            LocalTaskSession.ForegroundStartWait w=begun(10,5000);
            eq(5000,w.nextDelay(10,true));eq(2000,w.nextDelay(3010,true));eq(0,w.nextDelay(5010,true));
        });
        run("lost_ready_is_terminal_not_a_new_request",()->{
            LocalTaskSession.ForegroundStartWait w=begun(0,500);
            eq(500,w.nextDelay(0,true));eq(-1,w.nextDelay(100,false));eq(-1,w.nextDelay(200,true));
        });
        run("uncommitted_start_cannot_become_ready",()->{
            LocalTaskSession.ForegroundStartWait w=new LocalTaskSession.ForegroundStartWait();
            eq(-1,w.nextDelay(100,true));ok(!w.reservationCompleted(101,500),"failed timing cannot be revived");
        });
        run("duplicate_commit_cannot_extend_deadline",()->{
            LocalTaskSession.ForegroundStartWait w=begun(0,500);
            ok(!w.reservationCompleted(2000,500),"second reservation refused");eq(-1,w.nextDelay(2000,true));
        });
        run("backwards_clock_is_terminal",()->{
            LocalTaskSession.ForegroundStartWait w=begun(1000,350);
            eq(-1,w.nextDelay(999,true));eq(-1,w.nextDelay(1400,true));
        });
        run("clock_and_delay_overflow_do_not_start",()->{
            ok(!new LocalTaskSession.ForegroundStartWait().reservationCompleted(-1,350),"negative clock");
            ok(!new LocalTaskSession.ForegroundStartWait().reservationCompleted(Long.MAX_VALUE-2999,350),"deadline overflow");
            ok(!new LocalTaskSession.ForegroundStartWait().reservationCompleted(1,Long.MAX_VALUE),"stability overflow");
        });
        run("actual_journal_ack_starts_clock_after_slow_io",()->{
            ManualExecutor io=new ManualExecutor(),main=new ManualExecutor();
            SessionJournalQueue journal=new SessionJournalQueue(io,main);
            LocalTaskSession.ForegroundStartWait w=new LocalTaskSession.ForegroundStartWait();
            long[] clock={100};boolean[] committed={false};
            ok(journal.submit(()->{},result->{
                ok(result.success&&!journal.pending(),"real queue acknowledged actual write before callback");
                committed[0]=w.reservationCompleted(clock[0],500);
            }),"journal submitted once");
            clock[0]=7000;io.one();ok(journal.pending()&&!committed[0],"write alone is not main acknowledgement");
            clock[0]=9000;main.one();ok(committed[0],"actual completion starts fresh readiness interval");
            eq(100,w.nextDelay(9000,false));eq(1,w.nextDelay(11999,false));eq(0,w.nextDelay(12000,true));
        });
        run("failed_journal_never_arms_wait",()->{
            ManualExecutor io=new ManualExecutor(),main=new ManualExecutor();
            SessionJournalQueue journal=new SessionJournalQueue(io,main);
            LocalTaskSession.ForegroundStartWait w=new LocalTaskSession.ForegroundStartWait();
            boolean[] committed={false};
            journal.submit(()->{throw new IOException("fixture write failure");},result->{
                if(result.success)committed[0]=w.reservationCompleted(1000,500);
            });
            io.one();main.one();ok(journal.failed()&&!committed[0],"failure does not arm retention start");eq(-1,w.nextDelay(1000,true));
        });
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("passed",true);
        result.put("cases",cases);result.put("assertions",assertions);result.put("case_names",names);
        result.put("production_timing_state_executed",true);result.put("production_journal_queue_executed",true);
        result.put("android_lifecycle_executed",false);result.put("phone_operations",0);
        result.put("controller_started",false);result.put("business_verified",false);
        System.out.println(new JSONObject(result).toString());
    }
    private static LocalTaskSession.ForegroundStartWait begun(long now,long delay){
        LocalTaskSession.ForegroundStartWait result=new LocalTaskSession.ForegroundStartWait();
        ok(result.reservationCompleted(now,delay),"initial reservation completed");return result;
    }
    private static void run(String name,Checked body)throws Exception{body.run();cases++;names.add(name);}
    private static void ok(boolean value,String label){assertions++;if(!value)throw new AssertionError(label);}
    private static void eq(long expected,long actual){ok(expected==actual,"expected "+expected+", got "+actual);}
}
