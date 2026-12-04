package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Exact public process-evidence format boundaries. No device/process I/O. */
public final class ProcessEvidenceKeysHost {
    private static int assertions;
    private static final JSONArray cases=new JSONArray();
    private interface Probe { void run() throws Exception; }
    private static void require(boolean value,String message) {
        assertions++;
        if(!value)throw new AssertionError(message);
    }
    private static void run(String name,Probe probe)throws Exception {
        probe.run();
        cases.put(new JSONObject().put("case",name).put("passed",true));
    }
    private static JSONArray ids(int... values) {
        JSONArray out=new JSONArray();
        for(int value:values)out.put(value);
        return out;
    }
    private static JSONObject legacy(boolean worker)throws Exception {
        JSONObject row=new JSONObject().put("complete",true).put("old_creator_absent",true)
            .put("started_elapsed_ms",1).put("finished_elapsed_ms",2)
            .put("self_pid",2).put("self_start_ticks",100)
            .put("process_count",7).put("inspected_count",4)
            .put("inventory_sha256","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        if(worker)row.put("model_worker_absent",true);
        return row;
    }
    private static JSONObject typed(boolean worker,JSONArray present)throws Exception {
        return legacy(worker).put("present_defunct_count",present.length())
            .put("present_defunct_pids",present).put("present_defunct_are_absence",false);
    }
    private static void reject(JSONObject row,boolean worker,String reason)throws Exception {
        try {
            ProfilePrelaunchRecovery.processEvidenceKeys(row,worker);
            throw new AssertionError("Accepted malformed process evidence: "+reason);
        } catch(IOException refused) {
            require(reason.equals(refused.getMessage()),"Unexpected refusal: "+refused.getMessage());
        } catch(JSONException refused) {
            require("JSON_ARRAY".equals(reason),"Unexpected JSON refusal: "+refused.getMessage());
        }
    }
    private static void immutable(Set<Integer> result) {
        try {
            result.add(2147483000);
            throw new AssertionError("Mutable process-evidence result");
        } catch(UnsupportedOperationException refused) {
            require(true,"unmodifiable result");
        }
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=0)throw new IllegalArgumentException("No external or device arguments");
        run("legacy_standard_exact_keys",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(legacy(false),false).isEmpty(), "legacy_standard_exact_keys");
        }});
        run("legacy_worker_exact_keys",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(legacy(true),true).isEmpty(), "legacy_worker_exact_keys");
        }});
        run("typed_empty_standard",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(typed(false,new JSONArray()),false).isEmpty(), "typed_empty_standard");
        }});
        run("typed_empty_worker",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(typed(true,new JSONArray()),true).isEmpty(), "typed_empty_worker");
        }});
        run("typed_standard_present",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(typed(false,ids(19970,19971)),false).equals(new java.util.TreeSet<Integer>(Arrays.asList(19970,19971))), "typed_standard_present");
        }});
        run("typed_worker_present",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(typed(true,ids(19970,19971)),true).equals(new java.util.TreeSet<Integer>(Arrays.asList(19970,19971))), "typed_worker_present");
        }});
        run("typed_long_values",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Long.valueOf(19970L))).put("present_defunct_count",Long.valueOf(1L)).put("inspected_count",Long.valueOf(4L)).put("process_count",Long.valueOf(7L)).put("self_pid",Long.valueOf(2L));require(ProfilePrelaunchRecovery.processEvidenceKeys(r,false).contains(19970),"typed_long_values");
        }});
        run("typed_pid_int32_max",new Probe(){public void run()throws Exception{
                require(ProfilePrelaunchRecovery.processEvidenceKeys(typed(false,new JSONArray().put(Integer.MAX_VALUE)),false).contains(Integer.MAX_VALUE), "typed_pid_int32_max");
        }});
        run("legacy_return_immutable",new Probe(){public void run()throws Exception{
                immutable(ProfilePrelaunchRecovery.processEvidenceKeys(legacy(false),false));
        }});
        run("typed_return_immutable",new Probe(){public void run()throws Exception{
                immutable(ProfilePrelaunchRecovery.processEvidenceKeys(typed(false,ids(19970,19971)),false));
        }});
        run("missing_present_defunct_count",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.remove("present_defunct_count");
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("missing_present_defunct_pids",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.remove("present_defunct_pids");
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("missing_present_defunct_are_absence",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.remove("present_defunct_are_absence");
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("only_present_defunct_count",new Probe(){public void run()throws Exception{
                JSONObject r=legacy(false);r.put("present_defunct_count",1);
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("only_present_defunct_pids",new Probe(){public void run()throws Exception{
                JSONObject r=legacy(false);r.put("present_defunct_pids",ids(19970));
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("only_present_defunct_are_absence",new Probe(){public void run()throws Exception{
                JSONObject r=legacy(false);r.put("present_defunct_are_absence",false);
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("extra_legacy_key",new Probe(){public void run()throws Exception{
                JSONObject r=legacy(false);r.put("unknown_process_field",false);
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("extra_typed_key",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("unknown_process_field",false);
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("worker_field_on_standard_legacy",new Probe(){public void run()throws Exception{
                JSONObject r=legacy(false);r.put("model_worker_absent",true);
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("worker_field_on_standard_typed",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("model_worker_absent",true);
                reject(r,false,"RECOVERY_FIELDS_DIFFER");
        }});
        run("missing_worker_field_legacy",new Probe(){public void run()throws Exception{
                JSONObject r=legacy(true);r.remove("model_worker_absent");
                reject(r,true,"RECOVERY_FIELDS_DIFFER");
        }});
        run("missing_worker_field_typed",new Probe(){public void run()throws Exception{
                JSONObject r=typed(true,ids(19970));r.remove("model_worker_absent");
                reject(r,true,"RECOVERY_FIELDS_DIFFER");
        }});
        run("negative_count",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_count",-1);
                reject(r,false,"RECOVERY_DEFUNCT_COUNT");
        }});
        run("count_list_mismatch",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_count",2);
                reject(r,false,"RECOVERY_DEFUNCT_COUNT");
        }});
        run("count_exceeds_inspected",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970,19971));r.put("inspected_count",1);
                reject(r,false,"RECOVERY_DEFUNCT_COUNT");
        }});
        run("inspected_exceeds_total",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("inspected_count",8);
                reject(r,false,"RECOVERY_DEFUNCT_COUNT");
        }});
        run("zero_inspected",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray());r.put("inspected_count",0);
                reject(r,false,"RECOVERY_DEFUNCT_COUNT");
        }});
        run("total_exceeds_bound",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("process_count",65537);
                reject(r,false,"RECOVERY_DEFUNCT_COUNT");
        }});
        run("count_double",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_count",Double.valueOf(1.0));
                reject(r,false,"RECOVERY_INTEGER_present_defunct_count");
        }});
        run("count_string",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_count","1");
                reject(r,false,"RECOVERY_INTEGER_present_defunct_count");
        }});
        run("count_big_integer",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_count",new java.math.BigInteger("1"));
                reject(r,false,"RECOVERY_INTEGER_present_defunct_count");
        }});
        run("inspected_double",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("inspected_count",Double.valueOf(4.0));
                reject(r,false,"RECOVERY_INTEGER_inspected_count");
        }});
        run("total_string",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("process_count","7");
                reject(r,false,"RECOVERY_INTEGER_process_count");
        }});
        run("absence_flag_true",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_are_absence",true);
                reject(r,false,"RECOVERY_DEFUNCT_NOT_ABSENCE");
        }});
        run("absence_flag_string",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_are_absence","false");
                reject(r,false,"RECOVERY_DEFUNCT_NOT_ABSENCE");
        }});
        run("absence_flag_number",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_are_absence",0);
                reject(r,false,"RECOVERY_DEFUNCT_NOT_ABSENCE");
        }});
        run("absence_flag_null",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_are_absence",JSONObject.NULL);
                reject(r,false,"RECOVERY_DEFUNCT_NOT_ABSENCE");
        }});
        run("pid_list_non_array",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_pids","19970");
                reject(r,false,"JSON_ARRAY");
        }});
        run("pid_list_null",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("present_defunct_pids",JSONObject.NULL);
                reject(r,false,"JSON_ARRAY");
        }});
        run("pid_zero",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Integer.valueOf(0)));
                reject(r,false,"RECOVERY_DEFUNCT_PID");
        }});
        run("pid_negative",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Integer.valueOf(-1)));
                reject(r,false,"RECOVERY_DEFUNCT_PID");
        }});
        run("pid_over_int32",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Long.valueOf(2147483648L)));
                reject(r,false,"RECOVERY_DEFUNCT_PID");
        }});
        run("pid_self",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Integer.valueOf(2)));
                reject(r,false,"RECOVERY_DEFUNCT_PID");
        }});
        run("pid_string",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put("19970"));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_double",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Double.valueOf(19970.0)));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_float",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Float.valueOf(19970.0f)));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_boolean",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Boolean.TRUE));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_null",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(JSONObject.NULL));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_big_integer",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(new java.math.BigInteger("19970")));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_big_decimal",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(new java.math.BigDecimal("19970")));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("pid_short",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,new JSONArray().put(Short.valueOf((short)123)));
                reject(r,false,"RECOVERY_DEFUNCT_PID_TYPE");
        }});
        run("duplicate_pid",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970,19970));
                reject(r,false,"RECOVERY_DEFUNCT_PID");
        }});
        run("descending_pid",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19971,19970));
                reject(r,false,"RECOVERY_DEFUNCT_PID");
        }});
        run("self_zero",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("self_pid",0);
                reject(r,false,"RECOVERY_DEFUNCT_SELF_PID");
        }});
        run("self_negative",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("self_pid",-1);
                reject(r,false,"RECOVERY_DEFUNCT_SELF_PID");
        }});
        run("self_over_int32",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("self_pid",Long.valueOf(2147483648L));
                reject(r,false,"RECOVERY_DEFUNCT_SELF_PID");
        }});
        run("self_double",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));r.put("self_pid",Double.valueOf(2.0));
                reject(r,false,"RECOVERY_INTEGER_self_pid");
        }});
        run("returned_set_has_independent_membership",new Probe(){public void run()throws Exception{
                JSONObject r=typed(false,ids(19970));Set<Integer> result=ProfilePrelaunchRecovery.processEvidenceKeys(r,false);r.getJSONArray("present_defunct_pids").put(19971);require(result.equals(java.util.Collections.singleton(19970)),"returned_set_has_independent_membership");
        }});
        run("returned_iteration_preserves_ascending_pids",new Probe(){public void run()throws Exception{
                Set<Integer> result=ProfilePrelaunchRecovery.processEvidenceKeys(typed(false,ids(19970,19971)),false);require(new java.util.ArrayList<Integer>(result).equals(Arrays.asList(19970,19971)),"returned_iteration_preserves_ascending_pids");
        }});
        if(cases.length()!=59||assertions!=59)throw new AssertionError("Complete fixed case inventory");
        System.out.println(new JSONObject().put("schema","hepta.process-evidence-keys-host.v1")
            .put("passed",true).put("case_count",cases.length()).put("assertions",assertions)
            .put("cases",cases).put("actual_complete_validator_compiled",true)
            .put("legacy_value_validation_claimed",false)
            .put("present_defunct_are_absence",false).put("device_qualification",false)
            .put("phone_operations",0).put("signal_operations",0).toString());
    }
}
