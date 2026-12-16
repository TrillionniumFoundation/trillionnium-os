#include <assert.h>
#include <string.h>
#include "../model-profile.h"
int main(void){
    const HeptaModelProfile *p=hepta_find_profile("nanbeige4.2-3b-q4_k_m");
    assert(p&&p->exact_tokens&&p->bytes==UINT64_C(2684023968)&&p->bytes>INT32_MAX);
    assert(!strcmp(p->filename,"Nanbeige_Nanbeige4.2-3B-Q4_K_M.gguf"));
    assert(!strcmp(p->architecture,"nanbeige"));
    assert(!strcmp(p->sha256,"b92d2e35c9876b0c4bc671996360204f4149d0546c23d5954d5eb3b106c81f24"));
    assert(!hepta_find_profile("nanbeige")&&!hepta_find_profile("Nanbeige4.2-3B"));
    assert(!hepta_find_profile("../Nanbeige_Nanbeige4.2-3B-Q4_K_M.gguf")&&!hepta_find_profile(NULL));
    char *args[]={"runner","--model-profile","nanbeige4.2-3b-q4_k_m","--compute","npu",NULL};int argc=5;
    assert(hepta_take_model_profile(&argc,args)==0&&hepta_model_profile==p&&argc==3&&args[3]==NULL);
    assert(!strcmp(args[1],"--compute")&&!strcmp(args[2],"npu"));
    char *duplicate[]={"runner","--model-profile","nanbeige4.2-3b-q4_k_m","--model-profile","orvena-4b-q4_k_m",NULL};argc=5;
    assert(hepta_take_model_profile(&argc,duplicate)!=0);
    char *missing[]={"runner","--model-profile",NULL};argc=2;assert(hepta_take_model_profile(&argc,missing)!=0);
    assert(!strcmp(hepta_profiles[0].id,"lfm3-1.7b-qad-q4_0")&&hepta_profiles[0].exact_tokens);
    const char *expected_ids[]={
        "lfm3-1.7b-qad-q4_0",
        "minicpm5-2b-q4_k_m",
        "spark-x2.6-4b-q4_k_m",
        "gemma4-e4b-qat-q4_0",
        "gemma4-e2b-qat-q4_0",
        "nemotron-3.5-bolt-e4b-q4_k_m",
        "lfm2.5-8b-a1b-q4_0",
        "qwen3.5-4b-q4_0",
        "qwen3.5-4b-fraqtl-q4_0-v2",
        "qwen3.5-9b-q4_0",
        "bonsai2-9b-q2_0",
        "orvena-4b-q4_k_m",
        "nanbeige4.2-3b-q4_k_m"
    };
    assert(sizeof(hepta_profiles)/sizeof(hepta_profiles[0])==13);
    assert(sizeof(expected_ids)/sizeof(expected_ids[0])==13);
    for(size_t i=0;i<13;i++){
        assert(!strcmp(hepta_profiles[i].id,expected_ids[i]));
        assert(hepta_find_profile(expected_ids[i])==&hepta_profiles[i]);
    }
    return 0;
}
