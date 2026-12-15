package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import org.json.JSONObject;

/** Explicit synthetic framework latency; actual product owner/phase/history.
 * No production replacement in the test class path, no phone operations. */
public final class NormalCloseBudgetHostTest {
    interface Work {void run()throws Exception;}
    static int checks;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static long actualPreDisplayOffset;
    static void yes(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static Exception refuse(Work w)throws Exception{try{w.run();}catch(Exception e){return e;}throw new AssertionError("EXPECTED_REFUSAL");}
    static final class Run {
        final RetirementBudgetHostTest.Rig rig;final long start;
        int displayCalls,finalReads;boolean gone;
        Run(boolean general,boolean oldApi,long requestBudget)throws Exception{
            rig=new RetirementBudgetHostTest.Rig();start=rig.now();rig.setup(1400,100,false);
            rig.normal=oldApi?rig.owner.beginNormalCleanup(start,start+requestBudget,()->true)
                    :rig.owner.beginNormalCleanup(start,start+requestBudget,()->true,general);
            yes(rig.normal!=null,"eligible original owner gets one normal close phase");
            yes(rig.normal.originalDeadline==start+1400&&rig.normal.readDeadline()==start+1400,
                    "unactivated first leaf deadline remains 1400ms");
        }
        void retire()throws Exception{
            rig.owner.retire(rig.normal.originalDeadline);
            yes(rig.owner.cleanupKnown()&&rig.removes==1&&rig.deletes==1,"actual original leaf and empty root retired once");
            yes(!rig.f.app&&!rig.f.root&&!rig.f.recentsApp,"original resources actually absent in synthetic framework");
        }
        void displayStage(long offset,int eachReadLatency)throws Exception{
            yes(rig.now()<=start+offset,"task phase finishes before authored post-root timing");
            rig.f.now=start+offset;rig.delay=eachReadLatency;
            rig.owner.prepareNormalDisplayRelease(rig.normal);
            rig.normal.claimDisplay(rig.owner);
            displayCalls++;gone=true;
            rig.normal.returnedDisplay(rig.owner);
        }
        void finalCensus()throws Exception{
            rig.normal.beginRead(rig.owner);
            ProfileInstallation target=rig.recheck(false);
            rig.snapshot().requireDedicatedEmpty(target);
            long began=rig.now(),deadline=rig.normal.ioDeadline();
            String raw=rig.publicRecentsDump();
            ProfileTaskPolicy.Snapshot global=rig.snapshot();
            rig.history.requireCurrentTargetAbsent(raw,target,global,began,deadline,rig::now);
            rig.normal.requireFresh(rig.owner);finalReads++;
        }
        Map<String,Object> report(String name,String code){
            Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);row.put("passed",true);
            row.put("elapsed_ms",rig.now()-start);row.put("initial_budget_ms",rig.normal.originalDeadline-start);
            row.put("fixed_convergence_ms",rig.normal.convergenceDeadline-start);row.put("watchdog_offset_ms",rig.normal.watchdogDeadline()-start);
            row.put("actual_notally_final_sample_offset_ms",actualPreDisplayOffset);
            row.put("leaf_remove_calls",rig.removes);row.put("root_delete_calls",rig.deletes);row.put("display_release_calls",displayCalls);
            row.put("final_complete_censuses",finalReads);row.put("refusal_code",code);row.put("phase",rig.normal.evidence());return row;
        }
    }
    static void actualTiming(String path)throws Exception{
        JSONObject terminal=null;
        for(String line:Files.readAllLines(Paths.get(path),StandardCharsets.UTF_8))if(line.startsWith("{")){
            JSONObject value=new JSONObject(line);
            if("hepta.background-broker-terminal.v1".equals(value.optString("schema"))){terminal=value;break;}
        }
        yes(terminal!=null,"saved actual Notally terminal present");
        JSONObject failure=terminal.getJSONObject("profile_cleanup_diagnostics").getJSONObject("first_failure");
        JSONObject phase=terminal.getJSONObject("profile_cleanup").getJSONObject("normal_cleanup_phase");
        long start=failure.getLong("cleanup_started_elapsed_ms");
        actualPreDisplayOffset=phase.getLong("last_sample_started_elapsed_ms")-start;
        yes("DISPLAY_RELEASE".equals(failure.getString("phase"))&&"PROFILE_RECENTS_DEADLINE".equals(failure.getString("code")),
                "real first failure is pre-display census deadline");
        yes(phase.getLong("leaf_effect_returned_elapsed_ms")>start&&phase.getLong("root_effect_returned_elapsed_ms")>start
                &&phase.getLong("display_effect_entered_elapsed_ms")==-1,"real task effects returned, display effect never entered");
        yes(phase.getLong("bounded_convergence_deadline_elapsed_ms")-start==3000
                &&actualPreDisplayOffset>2000&&actualPreDisplayOffset<3000,"authored test stage is anchored to recorded old phase");
    }
    public static void main(String[] args)throws Exception{
        boolean candidate="candidate".equals(args[0]);actualTiming(args[1]);
        {
            Run r=new Run(false,true,7000);r.retire();
            yes(r.rig.normal.convergenceDeadline==r.start+3000&&r.rig.normal.watchdogDeadline()==r.start+3100,
                    "original API retains 3000ms and 3100ms watchdog");
            Exception e=refuse(()->r.displayStage(actualPreDisplayOffset,200));
            yes(r.displayCalls==0&&!r.gone,"old bound refuses further display effect");
            cases.add(r.report("unchanged legacy API refuses real-shaped late display census",e.getMessage()));
        }
        {
            Run r=new Run(candidate,!candidate,7000);r.retire();
            if(candidate){
                r.displayStage(actualPreDisplayOffset,200);r.finalCensus();
                yes(r.rig.now()-r.start>3000&&r.rig.now()<r.start+5000&&r.displayCalls==1&&r.finalReads==1,
                        "complete task, display, final history sequence needs and fits fixed General interval");
                yes(r.rig.normal.convergenceDeadline==r.start+5000&&r.rig.normal.watchdogDeadline()==r.start+5100,
                        "new total interval fixed at original close start, not refreshed after effects");
                cases.add(r.report("General 5000ms completes original task/display/final census sequence",null));
            }else{
                Exception e=refuse(()->r.displayStage(actualPreDisplayOffset,200));
                yes(r.displayCalls==0&&r.finalReads==0,"baseline cannot complete same sequence");
                cases.add(r.report("baseline244 same late sequence cannot release display",e.getMessage()));
            }
        }
        if(candidate){
            {
                Run r=new Run(false,false,7000);r.retire();
                yes(r.rig.normal.convergenceDeadline==r.start+3000,"explicit non-General binding retains old interval");
                cases.add(r.report("new overload with false does not widen old domain",null));
            }
            {
                Run r=new Run(true,false,7000);r.rig.delay=500;
                Exception e=refuse(r::retire);
                yes(r.rig.removes==0&&r.rig.deletes==0&&r.displayCalls==0
                        &&r.rig.normal.readDeadline()==r.start+1400,"long first sample cannot activate convergence or mutate");
                cases.add(r.report("General phase still refuses late first leaf before any effect",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.rig.leafCallbackDelay=1400;
                Exception e=refuse(r::retire);
                yes(r.rig.removes==0&&r.rig.deletes==0&&r.rig.normal.watchdogDeadline()==r.start+1500,
                        "first leaf effect callback remains bounded, no actual return activation");
                cases.add(r.report("late leaf callback cannot use future 5000ms convergence",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.rig.rootCallbackDelay=1500;
                Exception e=refuse(r::retire);
                yes(r.rig.removes==1&&r.rig.deletes==0&&r.displayCalls==0,"stale complete root sample has no new root effect");
                cases.add(r.report("activated General root effect still requires fresh 1500ms sample",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.retire();
                Exception e=refuse(()->r.displayStage(2200,800));
                yes(r.displayCalls==0&&r.rig.now()<r.start+5000,"per-sample limit refuses before total interval expires");
                cases.add(r.report("display census over 1500ms refused inside larger total budget",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.retire();r.rig.delay=0;
                r.rig.owner.prepareNormalDisplayRelease(r.rig.normal);r.rig.f.now+=1500;
                Exception e=refuse(()->r.rig.normal.claimDisplay(r.rig.owner));
                yes(r.displayCalls==0,"late effect entry after valid census has no display effect");
                cases.add(r.report("display effect callback independently refuses stale sample",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.retire();r.rig.f.now=r.start+5000;
                Exception e=refuse(()->r.displayStage(5000,0));
                yes(r.displayCalls==0&&r.rig.normal.convergenceDeadline==r.start+5000,"expired fixed interval never renews itself");
                cases.add(r.report("absolute General deadline expires without a later display effect",e.getMessage()));
            }
            {
                Run r=new Run(true,false,3200);r.retire();
                yes(r.rig.normal.convergenceDeadline==r.start+3050,"short original request retains 150ms margin");
                Exception e=refuse(()->r.displayStage(actualPreDisplayOffset,200));
                yes(r.displayCalls==0,"long General default cannot override shorter original request");
                cases.add(r.report("shorter authenticated request still blocks late display effect",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.retire();r.rig.normal.fail();
                Exception e=refuse(()->r.displayStage(actualPreDisplayOffset,0));
                yes(r.displayCalls==0,"latched quarantine cannot be recovered by larger budget");
                cases.add(r.report("failed custody remains monotonic under General budget",e.getMessage()));
            }
            {
                Run r=new Run(true,false,7000);r.retire();r.displayStage(2200,0);
                r.rig.delay=800;Exception e=refuse(r::finalCensus);
                yes(r.displayCalls==1&&r.finalReads==0,"late final proof is refused, display effect not replayed");
                cases.add(r.report("final publication still rejects a stale complete census",e.getMessage()));
            }
        }
        Map<String,Object> origins=new LinkedHashMap<String,Object>();
        for(Class<?> c:new Class<?>[]{ProfileOwnedTask.class,ProfileOwnedTask.CleanupPhase.class,PublicProfileRecentHistory.class,ProfileTaskPolicy.class})
            origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",checks)
                .put("phone_operations",0).put("actual_notally_timing_source",args[1])
                .put("fixture_scope","authored framework latency; exact saved failure anchors stage timing only")
                .put("production_origins",origins).toString());
    }
}
