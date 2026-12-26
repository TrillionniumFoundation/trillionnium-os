package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Current absence after a model-only experiment. This never rewrites native exit history. */
public final class LocalToolBenchmarkRecoveryContract {
    public static final String PENDING="local-tool-benchmark-pending.json";
    public static final String SCHEMA="hepta.local-tool-benchmark.current-absence.v1";
    public static final long LIMIT_MS=12000, SAMPLE_GAP_MS=1500;
    public static final int MAX_PENDING=65536;
    private LocalToolBenchmarkRecoveryContract(){}
    public static final class Original {
        private final byte[] bytes;
        public final String sha,benchmark,generation,runtimeSha,profile,originalBootId;
        public final String[] tasks=new String[4];
        public final int uid,pid,boot;
        public final long startTicks,created,deadline;
        public Original(byte[] raw,int owner)throws Exception{
            need(raw!=null&&raw.length>0&&raw.length<=MAX_PENDING,"BENCH_RECOVERY_ORIGINAL_BOUND");
            bytes=raw.clone();sha=ExplicitReadOnlyContract.sha(raw);JSONObject o=ExplicitReadOnlyContract.object(raw);
            need("hepta.local-tool-benchmark.request.v1".equals(o.get("schema")),"BENCH_RECOVERY_ORIGINAL_SCHEMA");
            benchmark=id(o,"benchmark_id");generation=string(o,"recovery_scope_generation");
            need(ProfileIdentity.uuid(generation),"BENCH_RECOVERY_ORIGINAL_GENERATION");
            uid=integer(o,"app_uid");pid=integer(o,"app_pid");boot=integer(o,"original_boot_count");
            startTicks=number(o,"app_start_ticks");created=number(o,"created_elapsed_ms");deadline=number(o,"original_deadline_elapsed_ms");
            originalBootId=string(o,"original_boot_id");
            need(owner>=10000&&owner<90000&&uid==owner&&pid>1&&startTicks>0&&boot>=0
                    &&ProfileIdentity.uuid(originalBootId)&&created>0&&deadline-created==650000,
                    "BENCH_RECOVERY_ORIGINAL_IDENTITY");
            runtimeSha=string(o,"runtime_config_sha256");profile=string(o,"profile");
            need(ProfileIdentity.hash(runtimeSha)&&("qwen3.5-4b-q4_0".equals(profile)||"minicpm5-moe15b-q3k-compact-r1".equals(profile))
                    &&"npu".equals(o.get("compute"))&&number(o,"context_tokens")==8192&&number(o,"threads")==4
                    &&number(o,"model_maximum_tokens")==256&&number(o,"request_timeout_millis")==60000,
                    "BENCH_RECOVERY_ORIGINAL_CONFIGURATION");
            need(number(o,"controller_display_id")>1&&number(o,"controller_task_id")>0
                    &&number(o,"requested_cases")==4&&number(o,"requested_rounds_per_case")==2,
                    "BENCH_RECOVERY_ORIGINAL_SCOPE");
            for(String key:new String[]{"model_output_dispatched","input_actions_authorized","business_success_claimed",
                    "external_model_used","automatic_retry","outer_lease_extension_requested"})
                need(Boolean.FALSE.equals(o.get(key)),"BENCH_RECOVERY_ORIGINAL_AUTHORITY");
            need(number(o,"physical_input_count")==0,"BENCH_RECOVERY_ORIGINAL_INPUT");
            JSONArray a=o.getJSONArray("case_task_ids");need(a.length()==4,"BENCH_RECOVERY_ORIGINAL_TASKS");
            Set<String> used=new HashSet<>();used.add(benchmark);
            for(int i=0;i<4;i++){tasks[i]=a.getString(i);need(tasks[i].matches("[0-9a-f]{32}")&&used.add(tasks[i]),"BENCH_RECOVERY_ORIGINAL_TASKS");}
        }
        public byte[] bytes(){return bytes.clone();}
        public boolean originalLifetime(String currentBoot,int caller,long ticks){
            return originalBootId.equals(currentBoot)&&pid==caller&&startTicks==ticks;
        }
    }
    public static JSONObject require(JSONObject p,Original o,String request,int boot,String bootId,long started,long now,
            int caller,long callerTicks)throws Exception{
        need(p!=null&&o!=null&&ProfileIdentity.uuid(request)&&ProfileIdentity.uuid(bootId)&&caller>1&&callerTicks>0,
                "BENCH_RECOVERY_REQUEST");
        ProfilePrelaunchRecovery.keys(p,"schema","request_id","benchmark_id","journal_sha256","owner_uid",
                "caller_pid","caller_start_ticks","current_boot_count","current_boot_id","request_started_elapsed_ms",
                "deadline_elapsed_ms","finished_elapsed_ms","current_controller","before","after",
                "current_workers_absent","original_cleanup_rewritten","historical_native_exit_asserted",
                "grants_action_authority","automatic_resume","input_count","original_app_relation");
        need(SCHEMA.equals(p.get("schema"))&&request.equals(p.get("request_id"))&&o.benchmark.equals(p.get("benchmark_id"))
                &&o.sha.equals(p.get("journal_sha256"))&&number(p,"owner_uid")==o.uid
                &&number(p,"caller_pid")==caller&&number(p,"caller_start_ticks")==callerTicks
                &&number(p,"current_boot_count")==boot&&bootId.equals(p.get("current_boot_id")),
                "BENCH_RECOVERY_BINDING");
        need(started>=0&&started<=Long.MAX_VALUE-LIMIT_MS&&number(p,"request_started_elapsed_ms")==started
                &&number(p,"deadline_elapsed_ms")==started+LIMIT_MS&&number(p,"finished_elapsed_ms")>=started
                &&number(p,"finished_elapsed_ms")<started+LIMIT_MS&&now>=number(p,"finished_elapsed_ms")
                &&now<=started+LIMIT_MS+1500,"BENCH_RECOVERY_CLOCK");
        need(Boolean.TRUE.equals(p.get("current_workers_absent"))
                &&Boolean.FALSE.equals(p.get("original_cleanup_rewritten"))
                &&Boolean.FALSE.equals(p.get("historical_native_exit_asserted"))
                &&Boolean.FALSE.equals(p.get("grants_action_authority"))&&Boolean.FALSE.equals(p.get("automatic_resume"))
                &&number(p,"input_count")==0,"BENCH_RECOVERY_AUTHORITY");
        String relation=o.originalLifetime(bootId,caller,callerTicks)?"same_original_app_lifetime":"original_app_identity_absent";
        need(relation.equals(p.get("original_app_relation")),"BENCH_RECOVERY_APP_RELATION");
        PublicProfileAbsenceRecovery.requireController(p.getJSONObject("current_controller"),o.uid);
        JSONObject a=p.getJSONObject("before"),b=p.getJSONObject("after");
        sample(a,started,number(p,"finished_elapsed_ms"),caller,callerTicks);
        sample(b,started,number(p,"finished_elapsed_ms"),caller,callerTicks);
        need(number(b,"started_elapsed_ms")-number(a,"finished_elapsed_ms")>=SAMPLE_GAP_MS,
                "BENCH_RECOVERY_SAMPLE_GAP");
        JSONObject ap=a.getJSONObject("processes"),bp=b.getJSONObject("processes");
        need(number(ap,"self_pid")==number(bp,"self_pid")&&number(ap,"self_start_ticks")==number(bp,"self_start_ticks"),
                "BENCH_RECOVERY_CHECKER_LIFETIME");
        return p;
    }
    private static void sample(JSONObject p,long start,long end,int caller,long ticks)throws Exception{
        ProfilePrelaunchRecovery.keys(p,"started_elapsed_ms","finished_elapsed_ms","processes",
                "only_current_app_uid_process","caller_pid","caller_start_ticks","caller_cmdline_sha256","model_markers_absent");
        long a=number(p,"started_elapsed_ms"),b=number(p,"finished_elapsed_ms");
        need(a>=start&&b>=a&&b<=end&&Boolean.TRUE.equals(p.get("only_current_app_uid_process"))
                &&Boolean.TRUE.equals(p.get("model_markers_absent"))&&number(p,"caller_pid")==caller
                &&number(p,"caller_start_ticks")==ticks
                &&ExplicitReadOnlyContract.sha("org.trillionnium.hepta.local\u0000".getBytes(StandardCharsets.UTF_8))
                    .equals(p.get("caller_cmdline_sha256")),"BENCH_RECOVERY_SAMPLE");
        JSONObject r=p.getJSONObject("processes");ProfilePrelaunchRecovery.processEvidenceKeys(r,false);
        need(Boolean.TRUE.equals(r.get("complete"))&&Boolean.TRUE.equals(r.get("old_creator_absent"))
                &&number(r,"started_elapsed_ms")>=a&&number(r,"finished_elapsed_ms")<=b
                &&number(r,"finished_elapsed_ms")>=number(r,"started_elapsed_ms")
                &&number(r,"self_pid")>1&&number(r,"self_start_ticks")>0
                &&number(r,"process_count")>0&&number(r,"process_count")<=65536
                &&number(r,"inspected_count")>0&&number(r,"inspected_count")<=number(r,"process_count")
                &&ProfileIdentity.hash(string(r,"inventory_sha256")),"BENCH_RECOVERY_PROCESS_CENSUS");
    }
    /** Additional model-only scope atop the unchanged complete /proc census. */
    public static boolean requireProcessIdentity(Original o,int caller,long callerTicks,String currentBoot,
            int pid,long ticks,int[] uids)throws Exception{
        need(o!=null&&ProfileIdentity.uuid(currentBoot)&&caller>1&&callerTicks>0&&pid>0&&ticks>=0
                &&uids!=null&&uids.length==4,"BENCH_RECOVERY_PROCESS_IDENTITY");
        boolean own=false;for(int uid:uids){need(uid>=0,"BENCH_RECOVERY_PROCESS_UID");own|=uid==o.uid;}
        if(own){
            need(pid==caller&&ticks==callerTicks,"BENCH_RECOVERY_OTHER_APP_UID_PROCESS");
            for(int uid:uids)need(uid==o.uid,"BENCH_RECOVERY_CALLER_UID");
        }
        if(pid==caller)need(own&&ticks==callerTicks,"BENCH_RECOVERY_CALLER_IDENTITY");
        if(o.originalBootId.equals(currentBoot)&&pid==o.pid&&!o.originalLifetime(currentBoot,caller,callerTicks))
            need(ticks!=o.startTicks||!own,"BENCH_RECOVERY_ORIGINAL_APP_STILL_PRESENT");
        return own;
    }
    public static void requireCommand(Original o,int pid,int caller,byte[] bytes)throws Exception{
        need(o!=null&&pid>0&&caller>1&&bytes!=null&&bytes.length<=65536,"BENCH_RECOVERY_COMMAND_BOUND");
        String command=StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        for(String task:o.tasks)need(!command.contains(task),"BENCH_RECOVERY_MODEL_TASK_STILL_VISIBLE");
        need(!command.contains(o.benchmark)&&!command.contains("--warm-task-id")
                &&!command.contains("libhepta_local_runner.so")&&!command.contains("--hepta-mini5"),
                "BENCH_RECOVERY_MODEL_STILL_VISIBLE");
        if(pid==caller)need("org.trillionnium.hepta.local\u0000".equals(command),"BENCH_RECOVERY_CALLER_COMMAND");
        // Non-caller empty/truncated command policy stays in ProfileRecoveryProcesses.
    }
    public static String string(JSONObject o,String key)throws Exception{
        Object v=o.get(key);need(v instanceof String&&!((String)v).isEmpty(),"BENCH_RECOVERY_STRING");return (String)v;
    }
    public static long number(JSONObject o,String key)throws Exception{
        Object v=o.get(key);need(v instanceof Integer||v instanceof Long,"BENCH_RECOVERY_NUMBER");return ((Number)v).longValue();
    }
    public static int integer(JSONObject o,String key)throws Exception{
        long v=number(o,key);need(v>=0&&v<=Integer.MAX_VALUE,"BENCH_RECOVERY_INTEGER");return (int)v;
    }
    private static String id(JSONObject o,String key)throws Exception{
        String v=string(o,key);need(v.matches("[0-9a-f]{32}"),"BENCH_RECOVERY_ID");return v;
    }
    public static void need(boolean b,String code)throws Exception{ExplicitReadOnlyContract.need(b,code);}
}
