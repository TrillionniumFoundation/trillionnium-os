#include <stddef.h>
#include <stdio.h>
#include <inttypes.h>
#include <assert.h>
#include "model-profile.h"

int main(void){
    const char *id="qwen3.5-4b-fraqtl-q4_0-v2";
    const HeptaModelProfile *value=hepta_find_profile(id);
    assert(value && value->bytes==UINT64_C(2583180384) && value->exact_tokens);
    assert(!strcmp(value->filename,"Qwen3.5-4B-fraQtl-Q4_0-v2.gguf"));
    assert(!strcmp(value->sha256,"b1f0dd85921d06f8e2a908ba6d1d65e1644ba3e06701812fb2bc3279e5fcaa67"));
    assert(hepta_find_profile(value->filename)==NULL && hepta_find_profile(NULL)==NULL);
    char *good[]={"profile-test","--model-profile",(char *)id,"remaining",NULL};int count=4;
    assert(hepta_take_model_profile(&count,good)==0 && count==2 && hepta_model_profile==value && !strcmp(good[1],"remaining"));
    char *missing[]={"profile-test",NULL};count=1;assert(hepta_take_model_profile(&count,missing)==-1);
    char *truncated[]={"profile-test","--model-profile",NULL};count=2;assert(hepta_take_model_profile(&count,truncated)==-1);
    char *unknown[]={"profile-test","--model-profile","qwen3.5-4b-fraqtl-unknown",NULL};count=3;assert(hepta_take_model_profile(&count,unknown)==-1);
    char *duplicate[]={"profile-test","--model-profile",(char *)id,"--model-profile",(char *)id,NULL};count=5;
    assert(hepta_take_model_profile(&count,duplicate)==-1);
    const HeptaModelProfile *old=hepta_find_profile("qwen3.5-4b-q4_0");
    assert(old && old!=value && old->bytes==UINT64_C(2583221408));
    for(size_t i=0;i<sizeof(hepta_profiles)/sizeof(hepta_profiles[0]);i++){
        const HeptaModelProfile *p=&hepta_profiles[i];
        for(size_t j=0;j<i;j++)assert(strcmp(p->id,hepta_profiles[j].id));
        printf("%s\t%s\t%" PRIu64 "\t%s\t%s\t%d\n",p->id,p->filename,p->bytes,p->sha256,p->architecture,p->exact_tokens?1:0);
    }
    return 0;
}
