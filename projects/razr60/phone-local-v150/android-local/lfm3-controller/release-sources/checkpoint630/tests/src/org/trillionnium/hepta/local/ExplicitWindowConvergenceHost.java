package org.trillionnium.hepta.local;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.json.JSONArray;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.WindowOwnership;
import org.trillionnium.hepta.local.ExplicitReadOnlyObservation.ReadRounds;
import org.trillionnium.hepta.local.ExplicitReadOnlyObservation.WindowTuple;
import org.trillionnium.hepta.local.ExplicitReadOnlyObservation.WindowChanged;

/** Authored HOST boundary cases; no Android screenshot, AX or Phone lifecycle is simulated. */
public final class ExplicitWindowConvergenceHost {
    interface Checked { void run() throws Exception; }
    static int checks; static final List<String> cases=new ArrayList<String>();
    static ExplicitProfileTarget target; static String generation;
    static final String TOKEN="11111111-1111-4111-8111-111111111111";
    static final String OTHER="22222222-2222-4222-8222-222222222222";
    static final String PROOF="33333333-3333-4333-8333-333333333333";
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    static void rejects(String message,Checked run)throws Exception{
        try{run.run();throw new AssertionError("accepted: "+message);}
        catch(Exception e){check(e.getMessage()!=null&&e.getMessage().contains(message),"wrong refusal: "+e);}
    }
    static void test(String name,Checked run)throws Exception{run.run();cases.add(name);}
    static WindowTuple tuple(int window){return new WindowTuple(415,3683,window);}
    static WindowOwnership proof(int window,long at,long expires){
        return proof(target,generation,TOKEN,415,window,3683,632,at,expires);
    }
    static WindowOwnership proof(ExplicitProfileTarget t,String gen,String token,int display,int window,int task,int parent,long at,long expires){
        return new WindowOwnership(t,gen,display,window,task,parent,token,PROOF,
                t.profile.userId,t.profile.serial,t.fullUid,at,expires);
    }
    static ReadRounds ready()throws Exception{
        ReadRounds r=new ReadRounds(1000,16000,1100);r.begin(1100);r.first(tuple(1200),proof(1200,1200,9000),1200);return r;
    }
    static WindowChanged changed(int round,String stage,WindowTuple before,WindowTuple after,WindowOwnership first){
        return new WindowChanged(round,stage,before,after,first);
    }
    static void firstChange(ReadRounds r,String stage,long at)throws Exception{
        r.rejected(changed(1,stage,tuple(1200),tuple(1201),proof(1200,1200,9000)),at);
    }
    static void restarted(ReadRounds r)throws Exception{
        firstChange(r,"before_capture",1300);r.begin(1400);r.first(tuple(1201),proof(1201,1450,9000),1450);
    }
    static ExplicitProfileTarget target(int user,long serial,int uid,long version){
        return new ExplicitProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),uid,
                target.packageName,target.component,version,target.apkHashes,target.signerSha256);
    }
    public static void main(String[] args)throws Exception{
        JSONObject original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),java.nio.charset.StandardCharsets.UTF_8));
        target=ExplicitProfileTarget.fromWire(original.getString("target_wire"));generation=original.getString("generation");
        JSONArray origins=new JSONArray();
        for(Class<?> type:new Class<?>[]{ExplicitReadOnlyObservation.class,ReadRounds.class,WindowChanged.class,WindowTuple.class,
                WindowOwnership.class,ExplicitProfileTarget.class}){
            String source=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
            String expected=type.getName().startsWith("org.trillionnium.hepta.local.ExplicitReadOnlyObservation")?args[1]:args[2];
            check(Paths.get(source).toRealPath().equals(Paths.get(expected).toRealPath()),"wrong CodeSource "+type.getName());
            origins.put(new JSONObject().put("class",type.getName()).put("path",source));
        }
        test("stable_single_round",()->{ReadRounds r=ready();r.complete(1400);check(r.round==1&&r.finished,"stable completion");});
        test("before_capture_change_requires_complete_new_round",()->{
            ReadRounds r=ready();restarted(r);r.complete(1550);check(r.round==2&&r.finished,"second full round");});
        test("after_ax_change_requires_complete_new_round",()->{
            ReadRounds r=ready();firstChange(r,"after_ax",1500);r.begin(1600);
            r.first(tuple(1201),proof(1201,1700,9000),1700);r.complete(2000);check(r.round==2&&r.finished,"after AX round");});
        test("second_change_stops_and_preserves_both_window_diagnostics",()->{
            ReadRounds r=ready();restarted(r);
            WindowChanged c=changed(2,"after_ax",tuple(1201),tuple(1202),proof(1201,1450,9000));
            rejects("EXPLICIT_OBSERVATION_ROUND_LIMIT",()->r.rejected(c,1700));
            String s=r.failure(c);check(s.contains("round=1")&&s.contains("round=2")&&s.contains("gate=after_ax")
                    &&s.contains("window=1200")&&s.contains("window=1201")&&s.contains("window=1202"),"complete rejection tuples");});
        test("fresh_retained_identity_substitutions_refused",()->{
            WindowOwnership[] alternatives={
                proof(target,generation,OTHER,415,1201,3683,632,1450,9000),
                proof(target,OTHER,TOKEN,415,1201,3683,632,1450,9000),
                proof(target,generation,TOKEN,415,1201,3683,633,1450,9000),
                proof(target(10,10,target.fullUid,target.versionCode+1),generation,TOKEN,415,1201,3683,632,1450,9000),
                proof(target(10,10,target.fullUid+1,target.versionCode),generation,TOKEN,415,1201,3683,632,1450,9000),
                proof(target(10,11,target.fullUid,target.versionCode),generation,TOKEN,415,1201,3683,632,1450,9000)
            };
            for(WindowOwnership p:alternatives){
                ReadRounds r=ready();firstChange(r,"before_capture",1300);r.begin(1400);
                rejects("EXPLICIT_OBSERVATION_RESTART_RETAINED_TASK_CHANGED",()->r.first(tuple(1201),p,1450));
            }
        });
        test("physical_mixed_task_and_unknown_change_stages_refused",()->{
            WindowTuple[] bad={new WindowTuple(0,3683,1201),new WindowTuple(1,3683,1201),
                new WindowTuple(416,3683,1201),new WindowTuple(415,3684,1201),new WindowTuple(415,3683,-1)};
            for(WindowTuple t:bad){ReadRounds r=ready();rejects("EXPLICIT_OBSERVATION_RESTART_ONLY_SAME_TASK_WINDOW",
                    ()->r.rejected(changed(1,"before_capture",tuple(1200),t,proof(1200,1200,9000)),1300));}
            ReadRounds r=ready();rejects("EXPLICIT_OBSERVATION_RESTART_ONLY_SAME_TASK_WINDOW",
                    ()->r.rejected(changed(1,"unknown",tuple(1200),tuple(1201),proof(1200,1200,9000)),1300));
        });
        test("next_round_must_be_the_exact_observed_successor",()->{
            ReadRounds r=ready();firstChange(r,"before_capture",1300);r.begin(1400);
            rejects("EXPLICIT_OBSERVATION_RESTART_WINDOW_OR_DEADLINE_CHANGED",()->r.first(tuple(1202),proof(1202,1450,9000),1450));
        });
        test("original_four_second_initial_window_is_not_reset",()->{
            ReadRounds r=ready();firstChange(r,"before_capture",5099);r.begin(5099);
            rejects("EXPLICIT_OBSERVATION_RESTART_WINDOW_OR_DEADLINE_CHANGED",()->r.first(tuple(1201),proof(1201,5100,9000),5100));
            ReadRounds s=ready();rejects("EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE",()->firstChange(s,"after_ax",5100));
            check(r.initialDeadline==5100&&r.deadline==16000,"immutable original deadlines");
        });
        test("original_capture_and_shorter_lease_deadlines_preserved",()->{
            rejects("EXPLICIT_OBSERVATION_DEADLINE",()->new ReadRounds(1000,16001,1100));
            ReadRounds r=ready();rejects("EXPLICIT_OBSERVATION_ROUND_CLOCK_OR_DEADLINE",()->r.complete(16000));
            ReadRounds s=new ReadRounds(1000,2000,1100);s.begin(1100);s.first(tuple(1200),proof(1200,1200,1900),1200);
            rejects("EXPLICIT_OBSERVATION_ROUND_CLOCK_OR_DEADLINE",()->s.complete(2000));
        });
        test("stale_predating_and_expired_original_proofs_refused",()->{
            ReadRounds r=new ReadRounds(1000,16000,1100);r.begin(1100);
            rejects("EXPLICIT_OBSERVATION_RESTART_PROOF_PREDATES_CAPTURE",()->r.first(tuple(1200),proof(1200,999,9000),1200));
            ReadRounds s=new ReadRounds(1000,16000,1100);s.begin(1100);
            rejects("EXPLICIT_OBSERVATION_RESTART_PROOF_STALE_OR_DIFFERENT",()->s.first(tuple(1200),proof(1200,1100,1200),1200));
            ReadRounds u=new ReadRounds(1000,16000,1100);u.begin(1100);
            WindowOwnership old=proof(1200,1200,1400);u.first(tuple(1200),old,1200);
            u.rejected(changed(1,"before_capture",tuple(1200),tuple(1201),old),1300);u.begin(1350);
            rejects("EXPLICIT_OBSERVATION_RESTART_PROOF_STALE_OR_DIFFERENT",()->u.first(tuple(1201),proof(1201,1450,9000),1450));
        });
        test("clock_reversal_unadmitted_and_third_round_refused",()->{
            ReadRounds r=new ReadRounds(1000,16000,1100);rejects("EXPLICIT_OBSERVATION_ROUND_CLOCK_OR_DEADLINE",()->r.begin(1099));
            ReadRounds s=ready();rejects("EXPLICIT_OBSERVATION_ROUND_LIMIT",()->s.begin(1300));
            ReadRounds u=ready();restarted(u);rejects("EXPLICIT_OBSERVATION_ROUND_LIMIT",()->u.begin(1500));
            ReadRounds v=ready();v.complete(1400);rejects("EXPLICIT_OBSERVATION_ROUND_CLOCK_OR_DEADLINE",()->v.begin(1500));
        });
        test("contacts_domain_field_fault_is_not_ignored",()->{
            WindowOwnership p=proof(1201,1450,9000);
            java.lang.reflect.Field f=WindowOwnership.class.getDeclaredField("scopeSha256");f.setAccessible(true);
            f.set(p,"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
            ReadRounds r=ready();firstChange(r,"before_capture",1300);r.begin(1400);
            rejects("EXPLICIT_OBSERVATION_RESTART_RETAINED_TASK_CHANGED",()->r.first(tuple(1201),p,1450));
        });
        JSONObject pair=new JSONObject().put("target",new JSONObject(target.evidence()))
                .put("first",new JSONObject(proof(1200,1200,9000).evidence()))
                .put("last",new JSONObject(proof(1200,1500,9000).evidence()))
                .put("other_window",new JSONObject(proof(1201,1500,9000).evidence()))
                .put("other_token",new JSONObject(proof(target,generation,OTHER,415,1200,3683,632,1500,9000).evidence()));
        JSONObject out=new JSONObject().put("passed",true).put("case_count",cases.size()).put("checks",checks)
                .put("case_names",new JSONArray(cases)).put("code_sources",origins).put("paired_fixture",pair)
                .put("fixture_kind","author_synthetic_window_proofs_with_original_target_identity")
                .put("phone_actions",0).put("real_screenshot_ax_executed",false);
        System.out.println(out);
    }
}
