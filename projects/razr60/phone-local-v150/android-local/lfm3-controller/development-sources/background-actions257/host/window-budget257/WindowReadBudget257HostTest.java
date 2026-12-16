package org.trillionnium.hepta.local;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.WindowOwnership;

/** Executes the complete product's actual budget, settling and ownership methods.
 * Fake Readiness is an explicit existing IO port. No Android capture, Binder,
 * socket, service, task effect, real elapsed clock or phone behavior is claimed. */
public final class WindowReadBudget257HostTest {
    interface Work { void run() throws Exception; }
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;
    static boolean candidate;
    static void check(boolean value,String code){assertions++;if(!value)throw new AssertionError(code);}
    static void test(String name,Work work){
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{work.run();row.put("passed",true);}
        catch(Throwable error){row.put("passed",false);row.put("exception",error.getClass().getName());row.put("message",String.valueOf(error.getMessage()));}
        cases.add(row);
    }
    static void reject(Class<? extends Throwable> type,String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("EXPECTED_REJECTION_"+code);}
        catch(Throwable error){
            check(type.isInstance(error),"WRONG_EXCEPTION_TYPE_"+error.getClass().getName());
            check(code.equals(error.getMessage()),"WRONG_REJECTION_"+error.getMessage());
        }
    }
    static long proof(boolean preparing,long now,long deadline){
        return GeneralAppObservation.finalWindowReadDeadline(preparing,now,deadline);
    }
    static final class Value implements AutoCloseable {
        int closes;
        public void close(){closes++;}
    }
    static final class Reader implements GeneralAppObservation.Readiness<Value> {
        long now=1000,finish=9000;int reads,pauses,rejections,currentChecks;
        Exception failure;final Value value=new Value();
        public long now(){return now;}
        public void requireCurrent(){currentChecks++;}
        public Value read()throws Exception{reads++;now=finish;if(failure!=null)throw failure;return value;}
        public void rejected(GeneralAppObservation.StaleFrame failure,int count){rejections=count;}
        public void pause(long millis){pauses++;now+=millis;}
    }
    static ProfileInstallation target(){
        return new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010383,
                "com.motorola.cn.calculator","com.motorola.cn.calculator/com.motorola.cn.calculator.Calculator",601500,
                Collections.singletonMap("base","82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8"),
                Collections.singleton("c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c"));
    }
    static final String GENERATION="10000000-0000-4000-8000-000000000001";
    static final String TOKEN="10000000-0000-4000-8000-000000000002";
    static final String PROOF="10000000-0000-4000-8000-000000000003";
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"MODE");
        final Path product=Paths.get(args[1]).toRealPath();
        Map<String,String> origins=new LinkedHashMap<String,String>();
        for(Class<?> type:new Class<?>[]{GeneralAppObservation.class,GeneralAppObservation.Graph.class,
                GeneralAppObservation.Readiness.class,WindowOwnership.class,ExplicitProfileTarget.class}){
            Path path=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            check(product.equals(path),"ACTUAL_PRODUCTION_CLASS_ORIGIN");origins.put(type.getName(),path.toString());
        }
        test("ordinary_final_proof_cap_baseline_4000_candidate_9500",()->{
            long actual=proof(false,1000,50000);check(actual==(candidate?10500:5000),"ORDINARY_CAP");
            check(actual-1000<10000,"RESOURCE_RPC_10000MS_CEILING");
        });
        test("action_final_proof_cap_remains_9500",()->check(proof(true,1000,50000)==10500,"ACTION_CAP"));
        test("authored_notes_like_second_rpc_interval_exposes_old_4000_limit",()->{
            long secondStarted=1000+3963+100,secondFinished=secondStarted+4001;
            long allowed=proof(false,secondStarted,17000);
            check((secondFinished<allowed)==candidate,"OLD_SECOND_RPC_BUDGET_REPRODUCED");
            check(allowed<=17000,"CAPTURE_BOUND_PRESERVED");
        });
        test("new_proof_gets_own_allocation_under_same_original_deadline",()->{
            long first=proof(false,1000,17000),second=proof(false,11000,17000);
            check(first==(candidate?10500:5000),"FIRST_HELPER_CAP");
            check(second==(candidate?17000:15000),"SECOND_ALLOCATION_AND_TRUNCATION");
            check(first<second&&second<=17000,"NO_OUTER_DEADLINE_EXTENSION");
        });
        test("short_original_deadline_always_truncates_both_modes",()->{
            for(boolean preparing:new boolean[]{false,true}){
                check(proof(preparing,10000,11000)==11000,"SHORT_ORIGINAL_DEADLINE");
                check(proof(preparing,10000,10001)==10001,"ONE_MILLISECOND_BOUND");
            }
        });
        test("image_capture_remaining_budget_is_not_extended",()->{
            check(proof(false,24000,26000)==26000,"IMAGE_ORIGINAL_DEADLINE");
            check(proof(true,24000,26000)==26000,"PREPARATION_ORIGINAL_DEADLINE");
        });
        test("window_budget_rejects_invalid_clock_and_deadline",()->{
            for(boolean preparing:new boolean[]{false,true}){
                reject(IllegalStateException.class,"GENERAL_APP_WINDOW_READ_BUDGET",()->proof(preparing,-1,10000));
                reject(IllegalStateException.class,"GENERAL_APP_WINDOW_READ_BUDGET",()->proof(preparing,1000,1000));
                reject(IllegalStateException.class,"GENERAL_APP_WINDOW_READ_BUDGET",()->proof(preparing,1001,1000));
                reject(IllegalStateException.class,"GENERAL_APP_WINDOW_READ_BUDGET",()->proof(preparing,0,Long.MIN_VALUE));
            }
        });
        test("window_budget_exact_long_boundary_and_overflow_refusal",()->{
            long now=Long.MAX_VALUE-9500;
            check(proof(true,now,Long.MAX_VALUE)==Long.MAX_VALUE,"EXACT_SAFE_ADDITION");
            check(proof(false,now,Long.MAX_VALUE)==(candidate?Long.MAX_VALUE:now+4000),"ORDINARY_SAFE_ADDITION");
            reject(IllegalStateException.class,"GENERAL_APP_WINDOW_READ_BUDGET",()->proof(false,now+1,Long.MAX_VALUE));
            reject(IllegalStateException.class,"GENERAL_APP_WINDOW_READ_BUDGET",()->proof(true,now+1,Long.MAX_VALUE));
        });
        test("preparation_16s_work_lease_and_90s_frame_bounds",()->{
            check(GeneralAppObservation.actionPreparationDeadline(10000,1000,200000,210000)==26000,"ACTION_16_SECONDS");
            check(GeneralAppObservation.backPreparationDeadline(10000,1000,200000,210000)==26000,"BACK_16_SECONDS");
            check(GeneralAppObservation.actionPreparationDeadline(10000,1000,15000,210000)==15000,"WORK_CLIP");
            check(GeneralAppObservation.actionPreparationDeadline(10000,1000,200000,14000)==14000,"LEASE_CLIP");
            check(GeneralAppObservation.actionPreparationDeadline(88000,0,200000,210000)==90000,"FRAME_CLIP");
            check(GeneralAppObservation.actionPreparationDeadline(10000,1000,11500,210000)==11500,"EXACT_MINIMUM_BUDGET");
        });
        test("preparation_insufficient_or_reversed_and_overflow_reject",()->{
            reject(IllegalStateException.class,"GENERAL_APP_ACTION_PREPARATION_BUDGET",()->GeneralAppObservation.actionPreparationDeadline(10000,1000,11499,210000));
            reject(IllegalStateException.class,"GENERAL_APP_ACTION_PREPARATION_CLOCK_OR_FRAME",()->GeneralAppObservation.actionPreparationDeadline(90000,0,200000,210000));
            reject(IllegalStateException.class,"GENERAL_APP_ACTION_PREPARATION_CLOCK_OR_FRAME",()->GeneralAppObservation.actionPreparationDeadline(999,1000,200000,210000));
            reject(IllegalStateException.class,"GENERAL_APP_ACTION_PREPARATION_CLOCK_OR_FRAME",()->GeneralAppObservation.actionPreparationDeadline(Long.MAX_VALUE-10000,Long.MAX_VALUE-89000,Long.MAX_VALUE,Long.MAX_VALUE));
        });
        test("actual_settler_allows_one_successful_read_over_4s_within_original_capture",()->{
            Reader reader=new Reader();Value value=GeneralAppObservation.settleObservation(reader,17000);
            check(value==reader.value&&reader.reads==1&&reader.pauses==0&&reader.rejections==0,"SLOW_FIRST_SUCCESS");
            check(value.closes==0,"SUCCESS_OWNERSHIP_TRANSFER");value.close();
        });
        test("actual_settler_never_replays_rpc_exception",()->{
            Reader reader=new Reader();reader.failure=new IOException("AUTHORED_RPC_DEADLINE");
            reject(IOException.class,"AUTHORED_RPC_DEADLINE",()->GeneralAppObservation.settleObservation(reader,17000));
            check(reader.reads==1&&reader.pauses==0&&reader.rejections==0,"RPC_NOT_REPLAYED");
        });
        test("actual_settler_discards_post_proof_graph_change_after_settle_interval",()->{
            Reader reader=new Reader();reader.failure=new GeneralAppObservation.StaleFrame("GENERAL_APP_CAPTURE_GRAPH_CHANGED_AFTER_PROOF");
            reject(GeneralAppObservation.StaleFrame.class,"GENERAL_APP_CAPTURE_GRAPH_CHANGED_AFTER_PROOF",()->GeneralAppObservation.settleObservation(reader,17000));
            check(reader.reads==1&&reader.pauses==0&&reader.rejections==1,"STALE_READ_NO_LATE_RETRY");
        });
        test("actual_settler_closes_late_result_at_original_deadline",()->{
            Reader reader=new Reader();reader.finish=17000;
            reject(GeneralAppObservation.StaleFrame.class,"GENERAL_APP_OBSERVATION_SETTLE_DEADLINE",()->GeneralAppObservation.settleObservation(reader,17000));
            check(reader.reads==1&&reader.pauses==0&&reader.value.closes==1,"LATE_RESULT_DISCARDED_ONCE");
        });
        test("actual_settler_rejects_clock_reversal_and_closes_value",()->{
            Reader reader=new Reader();reader.finish=999;
            reject(IllegalStateException.class,"GENERAL_APP_OBSERVATION_CLOCK_CHANGED",()->GeneralAppObservation.settleObservation(reader,17000));
            check(reader.value.closes==1&&reader.reads==1,"REVERSED_CLOCK_VALUE_CLOSED");
        });
        test("actual_window_proof_revalidation_expires_after_graph_c",()->{
            ProfileInstallation target=target();WindowOwnership proof=new WindowOwnership(target,GENERATION,584,14,300,200,TOKEN,PROOF,10,10,1010383,10000,12000);
            proof.requireMatches(target,GENERATION,584,14,300,11999);check(true,"LAST_FRESH_MILLISECOND");
            reject(IllegalArgumentException.class,"PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,584,14,300,12000));
            reject(IllegalArgumentException.class,"PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,584,14,300,9999));
            reject(IllegalArgumentException.class,"PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,585,14,300,11000));
            reject(IllegalArgumentException.class,"PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,584,15,300,11000));
            reject(IllegalArgumentException.class,"PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,584,14,301,11000));
        });
        int failures=0;for(Map<String,Object> row:cases)if(!Boolean.TRUE.equals(row.get("passed")))failures++;
        JSONObject out=new JSONObject().put("schema","hepta.window-budget257.actual-production-host.v1")
                .put("mode",args[0]).put("passed",failures==0).put("case_count",cases.size()).put("assertions",assertions)
                .put("cases",cases).put("production_class_origins",origins).put("copied_production_algorithms",false)
                .put("actual_budget_settle_and_proof_methods_executed",true).put("capture_once_executed",false)
                .put("android_accessibility_or_binder_executed",false).put("actual_rpc_executed",false)
                .put("synthetic_readiness_and_clock",true).put("notes_like_interval_authored",true)
                .put("phone_operations",0).put("model_runs",0).put("input_effects",0);
        Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(out.toString());if(failures>0)System.exit(1);
    }
}
