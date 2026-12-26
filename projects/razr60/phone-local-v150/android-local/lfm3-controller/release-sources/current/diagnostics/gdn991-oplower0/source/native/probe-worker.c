/* Fixed LFM3 app adapter. Upstream worker and exact GenieX 0.13.0 ABI stay vendored. */
#define _GNU_SOURCE 1
#define _POSIX_C_SOURCE 200809L
#define _XOPEN_SOURCE 700
#include "vendor/geniex.h"
#include "vendor/llama/llama.h"
#include <dlfcn.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/syscall.h>
#include <linux/fs.h>
#include "prompt-budget.h"
#include "model-profile.h"
#include "parent-death-guard.h"
#include "geniex013-selected.h"
#include "geniex013-bootstrap.h"
#include "prefill-oplower0-triage.h"

static void *probe_plugin_handle;
static int probe_bootstrap(void) {
    const char *dir = getenv("HEPTA_LOCAL_NATIVE_LIB_DIR");
    char canonical[PATH_MAX], executable[PATH_MAX], plugin[PATH_MAX];
    if (!dir || !realpath(dir, canonical) || strcmp(canonical, dir)) {
        fputs("HEPTA_APPUID_BOOTSTRAP invalid native library directory\n", stderr); return 78;
    }
    ssize_t n = readlink("/proc/self/exe", executable, sizeof(executable)-1);
    if (n <= 0 || (size_t)n >= sizeof(executable)-1) return 78;
    executable[n] = 0;
    char *last = strrchr(executable, '/');
    if (!last) return 78;
    *last = 0;
    if (strcmp(executable, canonical)) {
        fputs("HEPTA_APPUID_BOOTSTRAP runner is outside installed library directory\n", stderr); return 78;
    }
    if (snprintf(plugin, sizeof(plugin), "%s/libgeniex_plugin_llama_cpp.so", dir) >= (int)sizeof(plugin)) return 78;
    // The plugin constructor registers GGML backends immediately and rewrites
    // ADSP_LIBRARY_PATH from GENIEX_PLUGIN_PATH. Set it before create_plugin.
    if (setenv("GENIEX_PLUGIN_PATH", dir, 1) != 0) return 78;
    if (hepta_geniex013_configure_hexagon() != 0) return 78;
    probe_plugin_handle = dlopen(plugin, RTLD_NOW | RTLD_GLOBAL);
    if (!probe_plugin_handle) { fprintf(stderr,"HEPTA_APPUID_BOOTSTRAP dlopen: %s\n",dlerror()); return 78; }
    geniex_plugin_id_func id = (geniex_plugin_id_func)dlsym(probe_plugin_handle, "plugin_id");
    geniex_create_plugin_func create = (geniex_create_plugin_func)dlsym(probe_plugin_handle, "create_plugin");
    if (!id || !create || strcmp(id(), "llama_cpp")) { fputs("HEPTA_APPUID_BOOTSTRAP plugin export identity failed\n",stderr); return 78; }
    int32_t register_rc = geniex_register_plugin(id, create);
    fprintf(stderr,"HEPTA_APPUID_BOOTSTRAP uid=%lu euid=%lu pid=%ld plugin=llama_cpp register_rc=%d runtime=%s\n",
        (unsigned long)getuid(), (unsigned long)geteuid(), (long)getpid(), register_rc, dir);
    fflush(stderr);
    return register_rc == 0 ? 0 : 78;
}


/* Isolated prefill diagnostic. Ordinary invocations do not enter this path. */
#include "sdk-exception-boundary.h"
static bool hepta_prefill_enabled,hepta_prefill_cpu,hepta_prefill_creating;
static int hepta_prefill_ubatch;
static const char *hepta_prefill_case;
static char hepta_prefill_dir[PATH_MAX],hepta_prefill_id[33];
static unsigned hepta_prefill_contexts,hepta_prefill_batch,hepta_prefill_actual_ubatch;
static bool hepta_prefill_batch_seen,hepta_prefill_ubatch_seen;
static int32_t hepta_prefill_create(const geniex_LlmCreateInput *,geniex_LLM **);
static int32_t hepta_prefill_generate(geniex_LLM *,const geniex_LlmGenerateInput *,geniex_LlmGenerateOutput *);
static void hepta_prefill_log(geniex_LogLevel level,const char *message) {
    if(!message)return;
    flockfile(stderr);
    fprintf(stderr,"HEPTA_PREFILL_SDK level=%d %s\n",(int)level,message);
    if(hepta_prefill_creating) {
        const char *p;unsigned value=0;
        if((p=strstr(message,"llama_context: n_ctx "))&&sscanf(p,"llama_context: n_ctx = %u",&value)==1){
            hepta_prefill_contexts++;
            hepta_prefill_batch_seen=hepta_prefill_ubatch_seen=false;
        }
        if((p=strstr(message,"llama_context: n_batch "))&&sscanf(p,"llama_context: n_batch = %u",&value)==1){
            hepta_prefill_batch=value;hepta_prefill_batch_seen=true;
        }
        if((p=strstr(message,"llama_context: n_ubatch "))&&sscanf(p,"llama_context: n_ubatch = %u",&value)==1){
            hepta_prefill_actual_ubatch=value;hepta_prefill_ubatch_seen=true;
        }
    }
    funlockfile(stderr);
}
static int32_t hepta_prefill_create(const geniex_LlmCreateInput *in,geniex_LLM **out) {
    if(!hepta_prefill_enabled)return geniex_llm_create(in,out);
    geniex_LlmCreateInput copy=*in;
    copy.config.n_batch=0;copy.config.n_ubatch=hepta_prefill_ubatch;
    if(geniex_set_log_level(GENIEX_LOG_LEVEL_DEBUG)!=0)return -1;
    flockfile(stderr);
    hepta_prefill_contexts=0;hepta_prefill_batch_seen=hepta_prefill_ubatch_seen=false;
    hepta_prefill_creating=true;
    fprintf(stderr,"HEPTA_PREFILL_CREATE_BEGIN case=%s requested_n_batch=0 requested_n_ubatch=%d ctx=%d threads=%d\n",
        hepta_prefill_case,hepta_prefill_ubatch,copy.config.n_ctx,copy.config.n_threads);
    funlockfile(stderr);
    int32_t rc=geniex_llm_create(&copy,out);
    flockfile(stderr);
    hepta_prefill_creating=false;
    fprintf(stderr,"HEPTA_PREFILL_CREATE_RETURN rc=%d context_blocks=%u actual_params_observed=%s n_batch=%u n_ubatch=%u\n",
        rc,hepta_prefill_contexts,hepta_prefill_batch_seen&&hepta_prefill_ubatch_seen?"true":"false",
        hepta_prefill_batch,hepta_prefill_actual_ubatch);
    fflush(stderr);funlockfile(stderr);
    return rc;
}
static int hepta_take_prefill_arguments(int *argc,char **argv) {
    for(int i=1;i<*argc;i++){
        if(strcmp(argv[i],"--hepta-prefill-diagnostic-v1"))continue;
        if(hepta_prefill_enabled||i+1>=*argc)return -1;
        const char *v=argv[i+1];
        if(!strcmp(v,"cpu"))hepta_prefill_cpu=true;
        else if(!strcmp(v,"htp16"))hepta_prefill_ubatch=16;
        else if(!strcmp(v,"htp31"))hepta_prefill_ubatch=31;
        else if(!strcmp(v,"htp32"))hepta_prefill_ubatch=32;
        else if(strcmp(v,"htp-default"))return -1;
        hepta_prefill_enabled=true;hepta_prefill_case=v;
        for(int j=i;j+2<=*argc;j++)argv[j]=argv[j+2];
        *argc-=2;i--;
    }
    if(hepta_prefill_enabled){
        const char *compute=NULL;
        for(int i=1;i+1<*argc;i++)if(!strcmp(argv[i],"--compute"))compute=argv[i+1];
        if(!compute||strcmp(compute,hepta_prefill_cpu?"cpu":"npu"))return -1;
    }
    return 0;
}

#define geniex_llm_create hepta_prefill_create
#define hepta_guarded_llm_generate hepta_prefill_generate
#define main upstream_worker_main
#include "worker-appuid.c"
#undef main
#undef hepta_guarded_llm_generate
#undef geniex_llm_create

/* One complete multi-token prefill; requesting every output position would
 * cause the pinned NPU LastPerSequence path to chunk at one token. */
static int32_t hepta_prefill_generate(geniex_LLM *handle,const geniex_LlmGenerateInput *in,geniex_LlmGenerateOutput *out) {
    if(!hepta_prefill_enabled)return hepta_guarded_llm_generate(handle,in,out);
    if(!in->input_ids||in->input_ids_count<=32||!hepta_prompt_evidence_complete||!fence(PH_GENERATE)){
        fputs("HEPTA_PREFILL_REFUSED exact input IDs must contain more than 32 tokens\n",stderr);return -1;
    }
    Destination logits={.dir=-1,.fd=-1},meta={.dir=-1,.fd=-1};
    char logits_path[PATH_MAX],meta_path[PATH_MAX],digest[65]={0};
    if(snprintf(logits_path,sizeof(logits_path),"%s/prefill-logits.f32",hepta_prefill_dir)>=(int)sizeof(logits_path)||
       snprintf(meta_path,sizeof(meta_path),"%s/prefill-logits.json",hepta_prefill_dir)>=(int)sizeof(meta_path))return -1;
    if(!reserve_destination(&logits,logits_path,hepta_prefill_id)||!reserve_destination(&meta,meta_path,hepta_prefill_id)){
        destination_close(&logits);destination_close(&meta);return -1;
    }
    geniex_LlmForwardLogitsInput input={.input_ids=in->input_ids,.input_ids_count=in->input_ids_count,
        .all_positions=false,.top_n=0,.prompt_utf8=NULL};
    geniex_LlmForwardLogitsOutput output={0};
    fprintf(stderr,"HEPTA_PREFILL_FORWARD_BEGIN input_ids_count=%d all_positions=false top_n=0 calls=1\n",in->input_ids_count);
    int32_t rc=geniex_llm_forward_logits(handle,&input,&output);
    size_t bytes=0,nonfinite=0;bool shape=false,published=false,metadata=false;
    if(rc==0&&output.logits&&!output.token_ids&&output.n_rows==1&&output.row_width>0&&
       output.row_width==output.vocab_size&&(uint64_t)output.row_width*4u<=OUTPUT_LIMIT&&sizeof(float)==4){
        bytes=(size_t)output.row_width*4u;shape=true;
        for(int32_t i=0;i<output.row_width;i++)if(!isfinite(output.logits[i]))nonfinite++;
        hash_bytes(output.logits,bytes,digest);
        published=fence(PH_GENERATE)&&write_all(logits.fd,output.logits,bytes)&&publish(&logits);
    }
    FILE *file=fdopen(dup(meta.fd),"w");
    if(file){
        fputs("{\"schema\":\"hepta.prefill-boundary-diagnostic.v1\",\"request_id\":",file);json_string(file,hepta_prefill_id);
        fputs(",\"case\":",file);json_string(file,hepta_prefill_case);
        fputs(",\"compute\":",file);json_string(file,hepta_prefill_cpu?"cpu":"npu");
        fputs(",\"model_profile\":",file);json_string(file,hepta_model_profile->id);
        fputs(",\"model_sha256\":",file);json_string(file,hepta_verified_model_sha);
        fprintf(file,",\"requested_n_batch\":0,\"requested_n_ubatch\":%d,\"context_blocks\":%u,\"actual_params_observed\":%s,\"actual_n_batch\":",
            hepta_prefill_ubatch,hepta_prefill_contexts,hepta_prefill_batch_seen&&hepta_prefill_ubatch_seen?"true":"false");
        if(hepta_prefill_batch_seen)fprintf(file,"%u",hepta_prefill_batch);else fputs("null",file);
        fputs(",\"actual_n_ubatch\":",file);
        if(hepta_prefill_ubatch_seen)fprintf(file,"%u",hepta_prefill_actual_ubatch);else fputs("null",file);
        fprintf(file,",\"input_ids_count\":%d,\"input_ids_sha256\":",in->input_ids_count);
        json_string(file,hepta_prompt_budget.input_ids_sha256);
        fprintf(file,",\"forward_calls\":1,\"all_positions\":false,\"top_n\":0,\"forward_rc\":%d,\"n_rows\":%d,\"row_width\":%d,\"vocab_size\":%d,",
            rc,output.n_rows,output.row_width,output.vocab_size);
        fprintf(file,"\"shape_valid\":%s,\"nonfinite_count\":%zu,\"logits_published\":%s,\"logits_bytes\":%zu,\"logits_sha256\":",
            shape?"true":"false",nonfinite,published?"true":"false",bytes);
        json_string(file,published?digest:NULL);
        fputs(",\"logits_encoding\":\"IEEE754-float32-little-endian\",\"final_context_source\":\"SDK DEBUG llama_context during successful create\",",file);
        hepta_prefill_gdn_write_contract(file);
        fputs("\"diagnostic_only\":true,\"business_action_authorized\":false,\"does_not_prove_worker_exit_or_cleanup\":true}\n",file);
        metadata=fflush(file)==0&&!ferror(file);if(fclose(file)!=0)metadata=false;
        metadata=metadata&&fence(PH_GENERATE)&&publish(&meta);
    }
    geniex_free(output.logits);geniex_free(output.token_ids);
    destination_close(&logits);destination_close(&meta);
    fprintf(stderr,"HEPTA_PREFILL_FORWARD_RETURN rc=%d shape=%d published=%d nonfinite=%zu metadata=%d\n",
        rc,shape,published,nonfinite,metadata);
    if(rc||!shape||!published||!metadata||nonfinite||!fence(PH_GENERATE))return rc?rc:-1;
    int32_t generated=hepta_guarded_llm_generate(handle,in,out);
    fprintf(stderr,"HEPTA_PREFILL_GENERATE_RETURN rc=%d calls=1\n",generated);
    return generated;
}

#include "warm-protocol.inc"
#include "owned-generation.inc"
#include "owned-once-arguments.inc"

int main(int argc, char **argv) {
    if(argc>1&&!strcmp(argv[1],"--hepta-owned-generation-cleanup-v1"))
        return hepta_owned_generation_cleanup(argc,argv);
    if (argc == 2 && !strcmp(argv[1], "--help")) return upstream_worker_main(argc, argv);
    if(hepta_take_warm_arguments(&argc,argv)!=0)return 78;
    if(hepta_take_prefill_arguments(&argc,argv)!=0)return 78;
    HeptaOwnedOnce once;
    if(!hepta_take_owned_once_arguments(&argc,argv,hepta_warm_enabled,&once))return 78;
    if(hepta_prefill_enabled){
        if(!once.enabled||hepta_warm_enabled)return 78;
        memcpy(hepta_prefill_dir,once.directory,sizeof(hepta_prefill_dir));
        memcpy(hepta_prefill_id,once.request_id,sizeof(hepta_prefill_id));
        if(geniex_set_log(hepta_prefill_log)!=0)return 78;
    }
    pid_t expected_parent = 0;
    if(hepta_take_model_profile(&argc,argv)!=0){
        fputs("HEPTA_MODEL_PROFILE missing, duplicated or unknown pinned profile\n",stderr);return 78;
    }
    if(hepta_model_profile->exact_tokens)hepta_prompt_budget=(HeptaPromptBudget){.exact=true,.model_sha256=hepta_model_profile->sha256};
    if (hepta_take_expected_parent(&argc, argv, &expected_parent) != 0) {
        fputs("HEPTA_PARENT_GUARD missing or invalid expected parent PID\n", stderr); return 78;
    }
    if (hepta_arm_parent_death_guard(expected_parent) != 0) {
        fprintf(stderr, "HEPTA_PARENT_GUARD refused expected=%ld observed=%ld errno=%d\n",
                (long)expected_parent, (long)getppid(), errno); return 78;
    }
    fprintf(stderr, "HEPTA_PARENT_GUARD armed expected=%ld observed=%ld signal=SIGKILL\n",
            (long)expected_parent, (long)getppid());
    fflush(stderr);
    if(!hepta_owned_generation_enter(hepta_warm_enabled?hepta_warm_session_dir:once.enabled?once.directory:NULL,
            hepta_warm_enabled?hepta_warm_generation:once.enabled?once.request_id:NULL,
            hepta_warm_enabled?hepta_warm_task_id:once.enabled?once.request_id:NULL,expected_parent)){
        fputs("HEPTA_OWNED_GENERATION early identity unavailable; SDK not entered\n",stderr);return 78;
    }
    const char *version = geniex_version();
    if (!version || (strcmp(version,"v0.13.0") && strcmp(version,"0.13.0"))) {
        fputs("HEPTA_APPUID_BOOTSTRAP pinned SDK version mismatch\n",stderr); return 78;
    }
    if(!hepta_warm_prepare_control())return 78;
    if(hepta_prefill_gdn_prepare(hepta_prefill_enabled,hepta_prefill_cpu,hepta_prefill_case,
            hepta_warm_enabled,once.enabled,hepta_hexagon_configured,hepta_model_profile->id)!=0)return 78;
    int rc = probe_bootstrap();
    return rc == 0 ? (hepta_warm_enabled?hepta_warm_loop(argc,argv):upstream_worker_main(argc, argv)) : rc;
}
