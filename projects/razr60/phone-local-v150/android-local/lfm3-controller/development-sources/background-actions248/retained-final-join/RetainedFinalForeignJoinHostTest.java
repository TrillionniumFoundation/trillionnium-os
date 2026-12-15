package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** HOST ONLY. Complete saved phone HOME/hidden-history text is unmodified.
 * Binder/DM/task/clock are explicit synthetic framework IO. The two callbacks
 * select the same actual physical-capture overloads as the production broker.
 * No mocked refusal stands in for the missing-join baseline failure. */
public final class RetainedFinalForeignJoinHostTest {
    static int assertions;
    static final List<String> cases=new ArrayList<String>();
    static final Map<String,String> refused=new LinkedHashMap<String,String>();
    interface Work {void run()throws Exception;}
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static Exception reject(Work work)throws Exception{
        try{work.run();}catch(Exception e){return e;}
        throw new AssertionError("EXPECTED_REFUSAL");
    }
    static void reject(String code,Work work)throws Exception{
        Exception e=reject(work);yes(code.equals(e.getMessage()),"expected "+code+" got "+e);
    }
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);System.out.println("PASS "+name);}

    /** Actual broker read==null decision, with only hardware/clock IO authored. */
    static final class BrokerPhysicalHandle implements ProfileOwnedTask.RetiredDisplay {
        final RetainedForeignCombinationHostTest.Rig rig;
        final ProfileOwnedTask.RetiredDisplay joined;
        final long deadline;
        final String mutation;
        int plainReads,typedReads,rootAbsentSamples,postAbsenceSamples;
        boolean mutated;
        ProfileOwnedTask.RetainedPhysicalRead last;
        BrokerPhysicalHandle(RetainedForeignCombinationHostTest.Rig rig,long deadline,String mutation){
            this.rig=rig;this.deadline=deadline;this.mutation=mutation;
            joined=rig.handle(deadline);
        }
        public void beginFreshSample(long began,long sampleDeadline)throws Exception{
            joined.beginFreshSample(began,sampleDeadline);
            if(rig.display&&!rig.root){
                rootAbsentSamples++;
                if(rootAbsentSamples==3&&!mutation.isEmpty()){
                    mutated=true;
                    if(mutation.equals("deadline"))rig.now=deadline;
                    else if(mutation.equals("root_reappeared"))rig.root=true;
                    else if(!mutation.equals("stale_physical"))rig.foreignFault=mutation;
                }
            }
        }
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> physicalFacts(){
            Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts=
                    new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
            facts.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",1,1,0,1224,2992));
            facts.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1001",1,1,2,1080,1272));
            return facts;
        }
        public void requireState(boolean before)throws Exception{
            plainReads++;
            yes(before==rig.display,"original display phase");
            // Matches BackgroundDisplayBroker -> PhysicalReader.read(target)
            // -> capture(..., target), without a retained current carrier.
            PublicOwnGroupPhysicalFence.capture(rig.activities(),rig.saved.wm,
                    rig.recentRaw(),physicalFacts(),RetainedForeignCombinationHostTest.TARGET);
        }
        public void requireState(boolean before,ProfileOwnedTask.RetainedPhysicalRead read)throws Exception{
            yes(read!=null,"joined callback must receive its live typed carrier");
            typedReads++;last=read;
            if(mutated&&mutation.equals("stale_physical")&&rootAbsentSamples==3)rig.now+=1500;
            // Existing test IO calls actual captureRetainedCleanup, including
            // currentForeign, full ATM/WM parsing and requireRetiredResolved.
            joined.requireState(before,read);
            if(!before)postAbsenceSamples++;
        }
        public void releaseOriginalHandle()throws Exception{throw new AssertionError("BOUNDED_RELEASE_ONLY");}
        public void releaseOriginalHandle(long began,long end)throws Exception{
            yes(end==deadline&&rootAbsentSamples>=3,"last joined census before release");
            joined.releaseOriginalHandle(began,end);
        }
        public void awaitAbsent()throws Exception{joined.awaitAbsent();}
    }

    static RetainedForeignCombinationHostTest.Rig failed(Path raw,boolean leafAlreadyReturned)throws Exception{
        RetainedForeignCombinationHostTest.Rig r=new RetainedForeignCombinationHostTest.Rig(raw);
        if(leafAlreadyReturned){
            yes(r.owner.observe(),"live original leaf is observed before ordinary cleanup");
            r.normalTimeoutAfterReturned=true;r.normalDeadline=r.now+1000;
            reject(()->r.owner.retire(r.normalDeadline));
            yes(r.removes==1&&r.deletes==0&&r.releases==0&&!r.app&&!r.recent&&r.root,
                    "original returned leaf is absent; exact root and display retained");
            r.normalTimeoutAfterReturned=false;
        }else r.failBeforeObserve();
        yes(!r.owner.cleanupKnown(),"original failure remains failed");
        return r;
    }
    static void evidence(Path claim)throws Exception{
        byte[] bytes=Files.readAllBytes(claim);
        yes(bytes.length==5031&&ProfileIdentity.sha(bytes).equals(
                "2fd7d51aa162c399bdb490d29df4ac099ea9945d06a28a3e06d95a3b2e6bcb26"),"exact original native claim");
        JSONObject all=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        JSONObject response=all.getJSONObject("response");
        yes(all.getBoolean("root_peer_authenticated")&&all.getInt("peer_pid")==31946
                &&!all.getBoolean("request_replayed"),"original authenticated one-shot claim");
        yes(response.getBoolean("claimed")&&response.getBoolean("entered")&&response.getBoolean("finished")
                &&!response.getBoolean("current_absence_verified"),"actual claim was consumed without full absence");
        yes("PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED".equals(response.getString("failure")),"exact actual first failure");
        JSONObject diagnostic=response.getJSONObject("prior_normal_cleanup_diagnostic")
                .getJSONObject("observation");
        JSONObject phase=diagnostic.getJSONObject("normal_cleanup_phase");
        yes(phase.getLong("leaf_effect_returned_elapsed_ms")==2725389221L
                &&phase.getLong("root_effect_entered_elapsed_ms")==-1L
                &&phase.getLong("display_effect_entered_elapsed_ms")==-1L,"original cached normal effects stay historical");
        yes(!diagnostic.getJSONObject("profile_cleanup").getBoolean("cleanup_known")
                &&phase.getBoolean("failed"),"diagnostic is not retroactive cleanup authority");
    }
    public static void main(String[] args)throws Exception{
        final boolean candidate=args[0].equals("candidate");
        final Path raw=Paths.get(args[1]),claim=Paths.get(args[2]);
        test("original Shopping246 one-shot failure is preserved as evidence",()->evidence(claim));
        for(final boolean returned:new boolean[]{true,false}){
            test((returned?"returned original leaf":"first retained leaf removal")
                    +" with unrelated HOME and hidden history",()->{
                RetainedForeignCombinationHostTest.Rig r=failed(raw,returned);
                String original=new JSONObject(r.history.evidence()).toString();
                long until=r.now+1000;
                BrokerPhysicalHandle h=new BrokerPhysicalHandle(r,until,"");
                if(!candidate){
                    reject("PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED",()->r.owner.cleanupRetained(until,h));
                    yes(h.plainReads==1&&h.rootAbsentSamples==2,"baseline takes actual unjoined final callback");
                    yes(r.removes==1&&r.deletes==1&&r.releases==0&&!r.root&&!r.app&&!r.recent&&r.display,
                            "baseline deletes exact root but retains empty original display");
                    reject("PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE",()->r.owner.cleanupRetained(until,h));
                    yes(r.removes==1&&r.deletes==1&&r.releases==0,"consumed baseline claim is not replayed");
                }else{
                    ProfileOwnedTask.RetainedCleanupProof proof=r.owner.cleanupRetained(until,h);
                    r.assertUntouched();
                    yes(h.plainReads==0&&h.rootAbsentSamples==3&&h.postAbsenceSamples==2,
                            "last fresh joined read plus two independent post-release absence samples");
                    yes(h.typedReads==r.physicalReads&&r.foreignReads>=h.typedReads,
                            "all physical reads carry current foreign proof");
                    yes(original.equals(new JSONObject(r.history.evidence()).toString()),"original failed business history remains immutable");
                    JSONObject facts=new JSONObject(proof.evidence());
                    yes(facts.getBoolean("current_tasks_absent")&&facts.getBoolean("current_display_absent")
                            &&!facts.getBoolean("business_admission_restored")&&!facts.getBoolean("old_failure_rewritten"),
                            "new interval proves cleanup only");
                    yes(facts.getBoolean("leaf_remove_attempted")==!returned
                            &&facts.getBoolean("root_delete_attempted")&&facts.getBoolean("original_display_release_attempted"),
                            "interval records only actual remaining effects");
                    reject(()->h.last.raw(RetainedForeignCombinationHostTest.TARGET,r.now));
                    reject("PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE",()->r.owner.cleanupRetained(until,h));
                    yes(r.removes==1&&r.deletes==1&&r.releases==1,"no leaf root or display effect can replay");
                }
            });
        }
        if(candidate){
            for(final String fault:Arrays.asList("missing","raw_changed","wrong_target","wrong_start",
                    "wrong_deadline","home_display_present","stale_physical","deadline","root_reappeared")){
                test("last complete pre-release read rejects "+fault+" with zero display effects",()->{
                    RetainedForeignCombinationHostTest.Rig r=failed(raw,true);
                    long until=r.now+1000;BrokerPhysicalHandle h=new BrokerPhysicalHandle(r,until,fault);
                    Exception error=reject(()->r.owner.cleanupRetained(until,h));
                    yes(h.mutated&&h.rootAbsentSamples==3,"fault applies to new final complete read");
                    yes(h.plainReads==0&&error.getMessage()!=null,"strict typed path refuses");
                    refused.put(fault,error.getMessage());
                    yes(r.removes==1&&r.deletes==1&&r.releases==0&&r.display,
                            "original effects accepted once; release is not entered after changed or stale evidence");
                    yes(!r.owner.cleanupKnown(),"failure never becomes business success");
                    reject("PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE",()->r.owner.cleanupRetained(until,h));
                    yes(r.removes==1&&r.deletes==1&&r.releases==0,"failed claim cannot replay prior effects");
                });
            }
        }
        JSONObject result=new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("fixture_support_assertions",RetainedForeignCombinationHostTest.checks)
                .put("refusal_codes",refused).put("phone_operations",0)
                .put("fixture_origin","Saved complete real HOME/hidden-history raw; explicitly synthetic Binder/DM/task/clock. Actual physical overloads, no injected baseline refusal.")
                .put("production_origin",ProfileOwnedTask.class.getProtectionDomain().getCodeSource().getLocation().toString())
                .put("physical_origin",PublicOwnGroupPhysicalFence.class.getProtectionDomain().getCodeSource().getLocation().toString())
                .put("history_origin",PublicProfileRecentHistory.class.getProtectionDomain().getCodeSource().getLocation().toString())
                .put("foreign_origin",PublicRetiredForeignObservation.class.getProtectionDomain().getCodeSource().getLocation().toString());
        System.out.println(result.toString());
    }
}
