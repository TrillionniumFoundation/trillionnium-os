package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Actual production budget/return methods; numeric intervals are authored
 * boundary inputs, not phone timing measurements or socket execution. */
public final class BackAttemptBudget258HostTest {
    interface Work{void run()throws Exception;}
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();static int assertions;static boolean candidate;
    static void check(boolean value,String code){assertions++;if(!value)throw new AssertionError(code);}
    static void test(String name,Work work){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false);row.put("exception",error.getClass().getName());row.put("message",String.valueOf(error.getMessage()));}cases.add(row);}
    static void reject(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("EXPECTED_REJECTION");}catch(IllegalStateException error){check(code==null||code.equals(error.getMessage()),"WRONG_REJECTION_"+error.getMessage());}}
    static long back(long now,long frame,long work,long lease){return GeneralAppObservation.backPreparationDeadline(now,frame,work,lease);}
    static long action(long now,long frame,long work,long lease){return GeneralAppObservation.actionPreparationDeadline(now,frame,work,lease);}
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"MODE");Path product=Paths.get(args[1]).toRealPath();
        Map<String,String> origins=new LinkedHashMap<String,String>();
        for(Class<?> type:new Class<?>[]{GeneralAppObservation.class,GeneralAppResource.class}){
            Path path=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();check(product.equals(path),"ACTUAL_PRODUCTION_CLASS_ORIGIN");origins.put(type.getName(),path.toString());}
        test("only_new_back_attempt_gets_26s_action_remains_16s",()->{
            check(back(10000,1000,200000,210000)==(candidate?36000:26000),"BACK_ALLOCATION");check(action(10000,1000,200000,210000)==26000,"ACTION_UNCHANGED");});
        test("work_lease_original_90s_frame_and_1500ms_minimum",()->{
            check(back(10000,1000,18000,210000)==18000,"WORK_BOUND");check(back(10000,1000,200000,17000)==17000,"LEASE_BOUND");
            check(back(88000,0,200000,210000)==90000,"FRAME_BOUND");check(back(10000,1000,11500,210000)==11500,"EXACT_MINIMUM");
            for(long work:new long[]{-1,10000,11499})reject("GENERAL_APP_BACK_PREPARATION_BUDGET",()->back(10000,1000,work,210000));});
        test("invalid_expired_or_reversed_planning_clock",()->{
            reject("GENERAL_APP_BACK_PREPARATION_CLOCK_OR_FRAME",()->back(-1,0,200000,210000));
            reject("GENERAL_APP_BACK_PREPARATION_CLOCK_OR_FRAME",()->back(1000,-1,200000,210000));
            reject("GENERAL_APP_BACK_PREPARATION_CLOCK_OR_FRAME",()->back(999,1000,200000,210000));
            reject("GENERAL_APP_BACK_PREPARATION_CLOCK_OR_FRAME",()->back(90000,0,200000,210000));});
        test("back_long_boundary_and_overflow",()->{
            long budget=candidate?26000:16000;long now=Long.MAX_VALUE-budget;
            check(back(now,Long.MAX_VALUE-90000,Long.MAX_VALUE,Long.MAX_VALUE)==Long.MAX_VALUE,"SAFE_SUM");
            reject("GENERAL_APP_BACK_PREPARATION_CLOCK_OR_FRAME",()->back(now+1,Long.MAX_VALUE-90000,Long.MAX_VALUE,Long.MAX_VALUE));
            reject("GENERAL_APP_BACK_PREPARATION_CLOCK_OR_FRAME",()->back(Long.MAX_VALUE-1000,Long.MAX_VALUE-89000,Long.MAX_VALUE,Long.MAX_VALUE));});
        test("action_old_boundary_unchanged",()->{
            check(action(Long.MAX_VALUE-16000,Long.MAX_VALUE-90000,Long.MAX_VALUE,Long.MAX_VALUE)==Long.MAX_VALUE,"ACTION_BOUNDARY");
            reject("GENERAL_APP_ACTION_PREPARATION_CLOCK_OR_FRAME",()->action(Long.MAX_VALUE-15999,Long.MAX_VALUE-90000,Long.MAX_VALUE,Long.MAX_VALUE));
            reject("GENERAL_APP_ACTION_PREPARATION_BUDGET",()->action(10000,1000,11499,210000));});
        test("window_rpc_9500_and_fixed_capture_deadline",()->{
            for(boolean preparing:new boolean[]{false,true}){
                check(GeneralAppObservation.finalWindowReadDeadline(preparing,10000,26000)==19500,"RPC_9500");
                check(GeneralAppObservation.finalWindowReadDeadline(preparing,21000,26000)==26000,"CAPTURE_CLIP");
                check(GeneralAppObservation.finalWindowReadDeadline(preparing,25999,26000)==26000,"LAST_MILLISECOND");}
            reject("GENERAL_APP_WINDOW_READ_BUDGET",()->GeneralAppObservation.finalWindowReadDeadline(true,26000,26000));
            reject("GENERAL_APP_WINDOW_READ_BUDGET",()->GeneralAppObservation.finalWindowReadDeadline(false,Long.MAX_VALUE-9499,Long.MAX_VALUE));});
        test("actual_back_packet_9500_cap_under_all_bounds",()->{
            check(GeneralAppResource.preparedBackDeadline(10000,100000,50000,60000)==19500,"RPC_CAP");
            check(GeneralAppResource.preparedBackDeadline(10000,17000,50000,60000)==17000,"LEASE_CLIP");
            check(GeneralAppResource.preparedBackDeadline(10000,100000,16000,60000)==16000,"PROOF_CLIP");
            check(GeneralAppResource.preparedBackDeadline(10000,100000,50000,15000)==15000,"ORIGINAL_ATTEMPT_WORK_FRAME_CLIP");});
        test("actual_packet_minimum_and_overflow",()->{
            check(GeneralAppResource.preparedBackDeadline(10000,100000,11500,60000)==11500,"MINIMUM");
            reject(null,()->GeneralAppResource.preparedBackDeadline(10000,100000,11499,60000));reject(null,()->GeneralAppResource.preparedBackDeadline(-1,100000,50000,60000));
            check(GeneralAppResource.preparedBackDeadline(Long.MAX_VALUE-9500,Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE)==Long.MAX_VALUE,"SAFE_BOUNDARY");
            reject(null,()->GeneralAppResource.preparedBackDeadline(Long.MAX_VALUE-9499,Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE));});
        test("stored_packet_deadline_never_grows_at_require_ready",()->{
            long fixed=GeneralAppResource.preparedBackDeadline(10000,100000,50000,60000);
            check(GeneralAppResource.preparedBackDeadline(11000,100000,50000,fixed)==fixed,"STORED_DEADLINE");
            reject(null,()->GeneralAppResource.preparedBackDeadline(fixed-1499,100000,50000,fixed));});
        test("expanding_outer_attempt_alone_cannot_defeat_old_proof_cap",()->{
            check(GeneralAppResource.preparedBackDeadline(20700,210000,26000,back(10000,1000,200000,210000))==26000,"OLD_PROOF_CAP");});
        test("joint_fix_still_respects_observation_age_no_9500_guarantee",()->{
            long actual=GeneralAppResource.preparedBackDeadline(20700,210000,28000,back(10000,1000,200000,210000));
            check(actual==(candidate?28000:26000),"AUTHORED_10_7S_CAPTURE_MATH");check(actual-20700<9500,"NO_FULL_RPC_PROMISE");});
        if(candidate){
            test("post_parse_return_requires_strict_original_read_deadline",()->{
                GeneralAppResource.requireWindowReadReturn(11999,12000);check(true,"LAST_MILLISECOND");
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(12000,12000));
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(12001,12000));});
            test("proof_still_live_does_not_admit_late_rpc",()->{
                long proofExpiry=15000;check(12000<proofExpiry,"AUTHORED_LIVE_PROOF");
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(12000,12000));});
            test("return_clock_and_deadline_extremes",()->{
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(-1,1000));
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(0,0));
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(1000,Long.MIN_VALUE));
                GeneralAppResource.requireWindowReadReturn(Long.MAX_VALUE-1,Long.MAX_VALUE);check(true,"SAFE_NO_ADDITION");
                reject("GENERAL_APP_WINDOW_READ_DEADLINE",()->GeneralAppResource.requireWindowReadReturn(Long.MAX_VALUE,Long.MAX_VALUE));});
        }else test("baseline_return_helper_absent",()->{
            try{GeneralAppResource.class.getDeclaredMethod("requireWindowReadReturn",long.class,long.class);throw new AssertionError("UNEXPECTED_API");}
            catch(NoSuchMethodException expected){check(true,"BASELINE_ABSENT");}});
        int failures=0;for(Map<String,Object> row:cases)if(!Boolean.TRUE.equals(row.get("passed")))failures++;
        JSONObject result=new JSONObject().put("schema","hepta.back-budget258.actual-production-host.v1").put("mode",args[0]).put("passed",failures==0)
            .put("case_count",cases.size()).put("assertions",assertions).put("cases",cases).put("production_class_origins",origins)
            .put("actual_production_budget_and_return_methods_executed",true).put("copied_production_algorithms",false)
            .put("numeric_intervals_authored",true).put("actual_capture_executed",false).put("actual_rpc_executed",false)
            .put("phone_operations",0).put("model_runs",0).put("input_effects",0);
        Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result);if(failures>0)System.exit(1);
    }
}
