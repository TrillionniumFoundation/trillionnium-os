package org.trillionnium.hepta.local;

/** Fixed model/runtime identity, with a small explicit local hardware configuration. */
public final class LocalRuntimeConfig {
    public static final String MODEL_ID = "LiquidAI/LFM3-1.7B-GGUF";
    public static final String MODEL_FILE = "LFM3-1.7B-QAD-Q4_0.gguf";
    public static final String MODEL_SHA256 = "43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452";
    public static final long MODEL_BYTES = 1049615680L;
    public static final String RUNTIME = "llama_cpp";
    public static final String MODE = "llm";
    public static final String SDK_VERSION = "0.13.0";
    public static final String SDK_COMMIT = "4049bea75d67e4e4c5b376baba7da3c4f5990c53";
    public static final int GENERATION_TOKENS = 256;
    /** Closed ordinary GUI2B capacity; independent model-only v2 stays 8192. */
    public static final int GUI_OWL_GENERAL_CONTEXT_TOKENS = 4096;
    public static boolean matchesSdkVersion(Object version) {
        return SDK_VERSION.equals(version) || ("v"+SDK_VERSION).equals(version);
    }
    public final String compute;
    public final ModelProfile profile;
    public final int contextTokens, threads;
    public final boolean visualObservationOnly;
    final boolean modelOnlyQualification;

    public LocalRuntimeConfig(String compute, int contextTokens, int threads) {
        this(ModelProfile.LFM3,compute,contextTokens,threads);
    }

    public LocalRuntimeConfig(ModelProfile profile,String compute, int contextTokens, int threads) {
        this(profile,compute,contextTokens,threads,false);
        if(profile==ModelProfile.LFM3_VL_2B)
            throw new IllegalArgumentException("LFM3-VL requires an explicit observe or tools mode");
        if(profile==ModelProfile.SICO_GUI_4B||profile==ModelProfile.SICO_GUI_2B)
            throw new IllegalArgumentException("Sico visual requires an explicit observe or tools mode");
        if(profile==ModelProfile.GUI_OWL_2B_Q8)
            throw new IllegalArgumentException("GUI-Owl 2B requires an explicit tools mode");
        if(profile==ModelProfile.GEMMA4_E2B_VL)
            throw new IllegalArgumentException("Gemma4 E2B visual requires an explicit tools mode");
    }
    public LocalRuntimeConfig(ModelProfile profile,String compute,int contextTokens,int threads,boolean visualObservationOnly) {
        if(profile==null)throw new IllegalArgumentException("model profile is required");
        if(!profile.runtimeAdmissionAvailable)
            throw new IllegalArgumentException("selected artifact is metadata-only; runtime memory qualification is incomplete");
        if (!"npu".equals(compute) && !"gpu".equals(compute))
            throw new IllegalArgumentException("compute must be exactly npu or gpu; no automatic fallback");
        if (contextTokens != 4096 && contextTokens != 8192
                && !(profile==ModelProfile.GEMMA4_E2B_LITERT021_2K&&contextTokens==LiteRt021LowMemoryCandidate.CONTEXT_TOKENS))
            throw new IllegalArgumentException("context_tokens must be 4096 or 8192, or exactly 2048 for the explicit LiteRT 2K profile");
        if (threads < 1 || threads > 8)
            throw new IllegalArgumentException("threads must be 1..8");
        if(profile.visual()&&(!"npu".equals(compute)
                ||contextTokens!=(profile==ModelProfile.GUI_OWL_2B_Q8?GUI_OWL_GENERAL_CONTEXT_TOKENS:8192)||threads!=4))
            throw new IllegalArgumentException("visual profile requires HTP0, its fixed context (GUI-Owl2B 4096; other profiles 8192) and four threads");
        if(profile.mini5Moe()&&(!"npu".equals(compute)||contextTokens!=8192||threads!=4||visualObservationOnly))
            throw new IllegalArgumentException("Mini5 MoE requires its exact text-only owned worker configuration");
        if(profile.mobi047()&&(!"npu".equals(compute)||contextTokens!=8192||threads!=4))
            throw new IllegalArgumentException("Mobi047 requires explicit Hexagon, context 8192 and four threads");
        if(profile.qwen4CompactV2()&&(!"npu".equals(compute)||contextTokens!=8192||threads!=4))
            throw new IllegalArgumentException("Qwen4 Compact v2 requires its explicit bound Hexagon worker, context 8192 and four threads");
        if(profile.litert021()&&(!"gpu".equals(compute)||contextTokens!=profile.litert021ContextTokens()||threads!=4))
            throw new IllegalArgumentException("LiteRT General candidate requires explicit GPU, its exact profile context and four threads");
        if(visualObservationOnly&&!profile.visual())throw new IllegalArgumentException("observation-only mode requires a visual profile");
        if(visualObservationOnly&&profile==ModelProfile.GEMMA4_E2B_VL)
            throw new IllegalArgumentException("Gemma4 E2B visual is admitted only through explicit tools mode");
        if(visualObservationOnly&&profile==ModelProfile.GUI_OWL_2B_Q8)
            throw new IllegalArgumentException("ordinary GUI-Owl 2B configuration requires tools mode; model-only qualification requires its private permit");
        this.compute = compute;
        this.profile = profile;
        this.contextTokens = contextTokens;
        this.threads = threads;
        this.visualObservationOnly=visualObservationOnly;
        this.modelOnlyQualification=false;
    }

    private LocalRuntimeConfig(GuiOwlModelOnlySession.Permit permit){
        if(permit==null)throw new IllegalArgumentException("private model-only permit required");
        permit.requireConfigurationConstruction();
        GuiOwlModelOnlyContract.requirePinnedQualificationProfile(ModelProfile.GUI_OWL_2B_Q8);
        profile=ModelProfile.GUI_OWL_2B_Q8;compute="npu";
        contextTokens=GuiOwlModelOnlyContract.CONTEXT_TOKENS;threads=GuiOwlModelOnlyContract.THREADS;
        visualObservationOnly=true;modelOnlyQualification=true;
    }
    static LocalRuntimeConfig modelOnlyQualification(GuiOwlModelOnlySession.Permit permit){
        return new LocalRuntimeConfig(permit);
    }

    /** Used only when no saved runtime configuration exists. Legacy constructors
     * and v1/v2/v3 decoders continue to honor the owner's saved configuration. */
    public static LocalRuntimeConfig defaults() { return new LocalRuntimeConfig(ModelProfile.QWEN35_4B, "npu", 8192, 4); }
    /** Explicit General-mode text model admission. This is routing capability,
     * not a claim of device, model-quality or business qualification. The
     * selected artifact, memory floor, runtime generation and native grammar
     * bindings still come from the existing local inference path. */
    public boolean litert021TextToolsConfiguration() {
        return profile.litert021()&&!visualObservationOnly&&!modelOnlyQualification&&"gpu".equals(compute)
                &&contextTokens==profile.litert021ContextTokens()&&threads==4;
    }
    public boolean generalAppTextToolsConfiguration() {
        return !visualObservationOnly && !profile.visual() && !profile.mobi047()
                && (profile==ModelProfile.QWEN35_4B || profile==ModelProfile.LFM3
                    || profile==ModelProfile.LFM25_8B_A1B);
    }
    /** Closed model/configuration contract only; task and per-action ownership
     * still come from the original native session and current-frame permits. */
    /** Family codec admission for General; no legacy provider permission is added. */
    public boolean generalGuiOwlToolsConfiguration() {
        return profile==ModelProfile.GUI_OWL_2B_Q8&&profile.runtimeAdmissionAvailable
                &&!modelOnlyQualification&&!visualObservationOnly&&"npu".equals(compute)&&contextTokens==GUI_OWL_GENERAL_CONTEXT_TOKENS&&threads==4;
    }
    public boolean generalSicoToolsConfiguration() {
        return (profile==ModelProfile.SICO_GUI_4B||profile==ModelProfile.SICO_GUI_2B)
                &&!visualObservationOnly&&"npu".equals(compute)&&contextTokens==8192&&threads==4;
    }
    public boolean nativeCalendarToolsConfiguration() {
        return (profile==ModelProfile.GUI_OWL_4B||profile==ModelProfile.LFM3_VL_2B||profile==ModelProfile.GEMMA4_E2B_VL||profile==ModelProfile.SICO_GUI_4B)
                &&!visualObservationOnly&&"npu".equals(compute)&&contextTokens==8192&&threads==4;
    }
    /** The pinned Qwen and LFM3 text tasks may use the independent local calendar
     * OCR tool. Each still receives text through its original task-bound worker;
     * the current pixel frame, OCR evidence and fresh action permit stay separate.
     * This admits routing only, not image inference or model-quality acceptance. */
    public boolean nativeCalendarOcrOnlyConfiguration() {
        return (profile==ModelProfile.QWEN35_4B||profile==ModelProfile.LFM3)&&!visualObservationOnly
                &&"npu".equals(compute)&&contextTokens==8192&&threads==4;
    }
    public boolean nativeCalendarPixelToolsConfiguration() {
        return nativeCalendarToolsConfiguration()||nativeCalendarOcrOnlyConfiguration();
    }
    public static LocalRuntimeConfig fromFields(java.util.Map<String,?> value){
        if(value==null)throw new IllegalArgumentException("runtime config required");
        boolean legacy="hepta.local-runtime.v1".equals(value.get("schema"));
        boolean visualSchema="hepta.local-runtime.v3".equals(value.get("schema"));
        if(!legacy&&!visualSchema&&!"hepta.local-runtime.v2".equals(value.get("schema")))throw new IllegalArgumentException("unknown runtime-config schema");
        java.util.Set<String> keys=new java.util.HashSet<>(java.util.Arrays.asList("schema","compute","context_tokens","threads"));
        if(!legacy)keys.add("model_profile");
        if(visualSchema)keys.add("visual_mode");
        if(!keys.equals(value.keySet()))throw new IllegalArgumentException("missing or unknown runtime-config field");
        if(!(value.get("compute") instanceof String)||!(value.get("context_tokens") instanceof Integer)
                ||!(value.get("threads") instanceof Integer)||(!legacy&&!(value.get("model_profile") instanceof String)))
            throw new IllegalArgumentException("runtime-config types differ");
        ModelProfile selected=legacy?ModelProfile.LFM3:ModelProfile.named((String)value.get("model_profile"));
        if(selected.visual()!=visualSchema)throw new IllegalArgumentException("visual profiles require explicit v3 visual_mode");
        if(visualSchema&&!"observe".equals(value.get("visual_mode"))&&!"tools".equals(value.get("visual_mode")))
            throw new IllegalArgumentException("visual_mode must be exactly observe or tools");
        return new LocalRuntimeConfig(selected,(String)value.get("compute"),(Integer)value.get("context_tokens"),(Integer)value.get("threads"),
                visualSchema&&"observe".equals(value.get("visual_mode")));
    }
    public String expectedDevice() { return profile.litert021() ? "LiteRT-GPU" : "npu".equals(compute) ? "HTP0" : "GPUOpenCL"; }
    public boolean matchesResolvedDevice(String device, boolean warningPresent, int gpuLayers) {
        return !profile.litert021() && expectedDevice().equals(device) && !warningPresent && gpuLayers != 0;
    }
}
