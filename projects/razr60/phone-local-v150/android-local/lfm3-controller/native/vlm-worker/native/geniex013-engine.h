#ifndef HEPTA_VLM013_ENGINE_H
#define HEPTA_VLM013_ENGINE_H
/* Direct linked llama/MTMD consumer: no opaque GenieX/plugin API is loaded.
 * The pinned ggml-hexagon registry reads these four variables on first use.
 * Set and read them before require_linked_backends(), in cold and resident paths.
 * Readback proves configuration intent only, never NPU operation execution. */
#include <cstdio>
#include <cstdlib>
#include <cstring>
#ifndef HEPTA_GENIEX013_MM_SELECT
#error "An explicit integration engine selection is required"
#endif
#if HEPTA_GENIEX013_MM_SELECT != 2 && HEPTA_GENIEX013_MM_SELECT != 3
#error "Only the reviewed FP16 and W8A8 comparison modes are admitted"
#endif
static bool hepta_vlm013_engine_configured=false;
static bool hepta_vlm013_configure_hexagon() {
    if(hepta_vlm013_engine_configured)return false;
    const char *names[]={"GGML_HEXAGON_MM_SELECT","GGML_HEXAGON_MM_FWHT","GGML_HEXAGON_FA_SELECT","GGML_HEXAGON_POWER_MODE"};
    const char *values[]={HEPTA_GENIEX013_MM_SELECT==2?"2":"3","0","2","sustained_high_performance"};
    for(unsigned i=0;i<4;i++) {
        const int rc=setenv(names[i],values[i],1);
        const char *actual=rc==0?getenv(names[i]):nullptr;
        if(rc!=0||!actual||std::strcmp(actual,values[i])) {
            std::fprintf(stderr,"HEPTA_VLM013_ENGINE readback_refused variable=%s set_rc=%d\n",names[i],rc);
            return false;
        }
    }
    hepta_vlm013_engine_configured=true;
    std::fprintf(stderr,"HEPTA_VLM013_ENGINE configured_before_linked_registry=true mm=%d fwht=0 fa=2 power=sustained_high_performance device_execution_proven_by_readback=false\n",HEPTA_GENIEX013_MM_SELECT);
    return true;
}
#endif
