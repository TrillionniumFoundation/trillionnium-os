package org.trillionnium.hepta.local;

/** Independent15B/2.5B-active candidate. No current ModelProfile is rebound. */
final class Mini5MoeModelDescriptor {
    static final String MODEL_ID="minicpm5-moe15b-q3k-compact-r1";
    static final String ARCH="minicpm5_moe";
    static final String SOURCE_COMMIT="750fcc23fda34a689eb69e36a123370c0b17b5d2";
    static final String MODEL_REVISION="002278bc16840280ee9771cb790879dc72adbcff";
    static final String MANIFEST_SHA256="eb5663e3e414b495edfbe570f3fff7969f4da447d4ec62403a85a8e40e22e839";
    static final String BASE_SHA256="e92a5cdc9b483e4e1d87225f6facbacb1c66822973acdfd1c6a966d4dd6970be";
    static final String PLAN_SCHEMA="hepta.minicpm5-moe15b.static-memory-plan.v1";
    static final String WORKER="libhepta_minicpm5_moe15b_runner.so";
    static final String WORKER_ARGUMENT="--hepta-minicpm5-moe15b-task-v1";
    static final String CONTROL_SCHEMA="hepta.minicpm5-moe15b.control.v1";
    static final String REQUEST_SCHEMA="hepta.minicpm5-moe15b.request.v1";
    static final String TERMINAL_SCHEMA="hepta.minicpm5-moe15b.task-terminal.v1";
    static final String MODEL_DIRECTORY="minicpm5-moe15b-q3k-compact";
    static final int CONTEXT_TOKENS=8192,ATTENTION_LAYERS=28,ROUTED_LAYERS=27,EXPERTS=160,TOP_K=16;
    static final long BASE_BYTES=986587680L,DENSE_BYTES=981443456L,MODEL_REQUIRED_BYTES=6825993673L;
    static final boolean WORKER_ARTIFACT_BOUND=Mini5MoePins.ADAPTIVE_WORKER_BOUND;
    static final boolean RUNTIME_ADMISSION_AVAILABLE=WORKER_ARTIFACT_BOUND;
    static final boolean ON_DEVICE_QUALIFIED=false;
    static final String REPOSITORY="fengerhu1/MiniCPM5-15B-A2.5B-gguf-hexagon-q3k-compact";
    static final String BASE_FILE="minicpm5-les-hexagon.gguf";
    static final String RUNTIME_PLAN_SCHEMA="hepta.minicpm5-moe15b.runtime-memory-plan.v1";
    private Mini5MoeModelDescriptor(){}
    static void requireRegisteredRuntime(){
        if(!RUNTIME_ADMISSION_AVAILABLE)throw new IllegalStateException("MiniCPM5 MoE15B has no bound Android runtime artifacts");
        Mini5MoePins.requireBuilt();
    }
}
