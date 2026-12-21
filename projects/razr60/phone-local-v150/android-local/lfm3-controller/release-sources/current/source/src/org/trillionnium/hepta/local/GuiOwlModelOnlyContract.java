package org.trillionnium.hepta.local;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fixed experimental budget and result domain. This class grants no model or input lease. */
final class GuiOwlModelOnlyContract {
    static final String SCHEMA="hepta.gui-owl-model-only-qualification.v2";
    static final String PROFILE="gui-owl-1.5-2b-instruct-i1-q4_0-q8-projector";
    static final String OBSERVATION_SCHEMA="hepta.gui-owl-model-only-observation.v2";
    static final long GIB=1L<<30,QUANTUM=GIB/4;
    static final long LANGUAGE_BYTES=1056784160L,PROJECTOR_BYTES=445053216L;
    static final long ESTIMATED_F16_KV_BYTES=28L*2L*8L*128L*8192L*2L;
    // These are explicit unmeasured engineering reserves, not a claim that the
    // worker fits below them. No RSS/mapping/file-size credit is added to free RAM.
    static final long COLD_UNKNOWN_WORKSPACE_AND_SYSTEM_RESERVE=2L*GIB;
    static final long WARM_UNKNOWN_WORKSPACE_AND_SYSTEM_RESERVE=3L*GIB/2L;
    static final long COLD_MINIMUM=roundUp(LANGUAGE_BYTES+PROJECTOR_BYTES+ESTIMATED_F16_KV_BYTES
            +COLD_UNKNOWN_WORKSPACE_AND_SYSTEM_RESERVE);
    static final long WARM_MINIMUM=roundUp(ESTIMATED_F16_KV_BYTES+WARM_UNKNOWN_WORKSPACE_AND_SYSTEM_RESERVE);
    static final int CONTEXT_TOKENS=8192,THREADS=4,MAX_OUTPUT_TOKENS=128;
    static final int COLD_CYCLES=2,ROUNDS_PER_CYCLE=3;
    static final long REQUEST_MILLIS=75000L,CLEANUP_RESERVE_MILLIS=65000L;

    private GuiOwlModelOnlyContract(){}
    private static long roundUp(long value){
        if(value<=0||value>Long.MAX_VALUE-QUANTUM)throw new IllegalArgumentException("bounded nonzero memory budget required");
        return ((value+QUANTUM-1)/QUANTUM)*QUANTUM;
    }
    static Map<String,Object> memoryBudget(){
        Map<String,Object> out=new LinkedHashMap<>();
        out.put("schema","hepta.gui-owl-model-only-memory-budget.v2");
        out.put("profile",PROFILE);out.put("context_tokens",CONTEXT_TOKENS);out.put("threads",THREADS);
        out.put("language_bytes",LANGUAGE_BYTES);out.put("projector_bytes",PROJECTOR_BYTES);
        out.put("estimated_dense_f16_kv_bytes",ESTIMATED_F16_KV_BYTES);
        out.put("kv_is_estimate_not_native_allocation_measurement",true);
        out.put("cold_unknown_workspace_and_system_reserve_bytes",COLD_UNKNOWN_WORKSPACE_AND_SYSTEM_RESERVE);
        out.put("warm_unknown_workspace_and_system_reserve_bytes",WARM_UNKNOWN_WORKSPACE_AND_SYSTEM_RESERVE);
        out.put("cold_minimum_available_bytes",COLD_MINIMUM);out.put("warm_minimum_available_bytes",WARM_MINIMUM);
        out.put("warm_requires_original_live_child_and_accepted_request_history",true);
        out.put("measurement_required","valid fresh physical MemAvailable and lowMemory=false");
        out.put("cold_peak_measured",false);out.put("warm_incremental_peak_measured",false);
        out.put("threshold_guarantees_fit",false);out.put("resident_bytes_credited_to_free_memory",0L);
        out.put("automatic_memory_gate_lowering",false);out.put("ordinary_runtime_admission_granted",false);
        return Collections.unmodifiableMap(out);
    }
    // Read-only qualification keeps its private Permit even when this same
    // immutable artifact is separately admitted for ordinary tools. The profile
    // flag alone can never construct a qualification config or grant dispatch.
    static void requirePinnedQualificationProfile(ModelProfile profile){
        if(profile!=ModelProfile.GUI_OWL_2B_Q8||!PROFILE.equals(profile.id)
                ||(profile.runtimeAdmissionAvailable?profile.minimumAvailableBytes!=COLD_MINIMUM:profile.minimumAvailableBytes!=0L))
            throw new IllegalStateException("only the pinned GUI-Owl2B profile and its exact declared memory floor can enter this qualification domain");
        if(COLD_MINIMUM<=0||WARM_MINIMUM<=0||WARM_MINIMUM>COLD_MINIMUM)
            throw new IllegalStateException("explicit nonzero qualification budgets required");
    }
    static void requireNoDispatch(LocalRuntimeConfig configuration,LocalInference inference){
        requirePinnedQualificationProfile(configuration.profile);
        if(!configuration.modelOnlyQualification||!configuration.visualObservationOnly||!"npu".equals(configuration.compute)
                ||configuration.contextTokens!=CONTEXT_TOKENS||configuration.threads!=THREADS
                ||configuration.generalGuiOwlToolsConfiguration()||configuration.generalSicoToolsConfiguration()
                ||configuration.generalAppTextToolsConfiguration()||configuration.nativeCalendarToolsConfiguration()
                ||inference==null||inference.configuration()!=configuration||inference.modelOutputDispatchAllowed())
            throw new IllegalStateException("model-only qualification cannot dispatch or enter ordinary task routes");
    }

    /** Diagnostic accounting only. VmHWM is kernel process RSS high water,
     * not total model allocations, HTP memory or all device memory consumption. */
    static final class MemorySummary {
        private Long processRssHighWater,lowestSampledSystemAvailable;
        private int samples;
        void add(Map<String,?> actualNativeSample){
            if(actualNativeSample==null)throw new IllegalArgumentException("actual native sample required");
            Long hwm=nonnegativeIntegerOrNull(actualNativeSample.get("process_hwm_bytes"));
            Long avail=nonnegativeIntegerOrNull(actualNativeSample.get("system_mem_available_bytes"));
            if(hwm!=null&&(processRssHighWater==null||hwm>processRssHighWater))processRssHighWater=hwm;
            if(avail!=null&&(lowestSampledSystemAvailable==null||avail<lowestSampledSystemAvailable))lowestSampledSystemAvailable=avail;
            samples++;
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<>();
            out.put("native_memory_sample_count",samples);
            out.put("kernel_process_rss_high_water_bytes",processRssHighWater);
            out.put("lowest_sampled_system_mem_available_bytes",lowestSampledSystemAvailable);
            out.put("rss_high_water_includes_process_lifetime_before_this_round",true);
            out.put("total_model_cpu_npu_gpu_peak_bytes",null);
            out.put("total_model_cpu_npu_gpu_peak_measured",false);
            out.put("system_memory_minimum_is_sampled_not_continuous",true);
            out.put("diagnostic_samples_grant_memory_admission",false);
            return Collections.unmodifiableMap(out);
        }
        private static Long nonnegativeIntegerOrNull(Object value){
            if(value==null)return null;
            if(!(value instanceof Long)&&!(value instanceof Integer))
                throw new IllegalArgumentException("memory measurement must be integer bytes or unknown");
            long n=((Number)value).longValue();
            if(n<0)throw new IllegalArgumentException("memory measurement cannot be negative");
            return n;
        }
    }
}
