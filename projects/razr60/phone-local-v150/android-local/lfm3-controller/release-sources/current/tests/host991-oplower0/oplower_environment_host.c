#define _GNU_SOURCE 1
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static unsigned checks, sets, gets;
static int fault;
int __real_setenv(const char *, const char *, int);
char *__real_getenv(const char *);
int __wrap_setenv(const char *key, const char *value, int overwrite) {
    sets++;
    if ((fault == 1 && !strcmp(key,"GGML_HEXAGON_GDN_SELECT")) ||
        (fault == 2 && !strcmp(key,"GGML_HEXAGON_OPLOWER"))) { errno=ENOMEM; return -1; }
    return __real_setenv(key,value,overwrite);
}
char *__wrap_getenv(const char *key) {
    gets++;
    if (sets && !strcmp(key,"GGML_HEXAGON_GDN_SELECT")) {
        if (fault==3) return "2";
        if (fault==5) return NULL;
    }
    if (sets && !strcmp(key,"GGML_HEXAGON_OPLOWER")) {
        if (fault==4) return "1";
        if (fault==6) return NULL;
    }
    if (sets && fault==7 && !strcmp(key,"GGML_HEXAGON_SSM_SELECT")) return "2";
    return __real_getenv(key);
}
#include "prefill-oplower0-triage.h"
#define CHECK(x) do { checks++; if (!(x)) { fprintf(stderr,"check failed at %d: %s\n",__LINE__,#x); return 1; } } while (0)
static int prepare(void) {
    return hepta_prefill_gdn_prepare(true,false,"htp-default",false,true,false,"qwen3.5-4b-q4_0");
}
int main(int argc,char **argv) {
    static const char *names[]={"clean","disabled","cpu","warm","not-owned","already-configured",
        "htp16","htp31","htp32","null-case","wrong-profile","null-profile",
        "ambient-oplower0","ambient-oplower1","ambient-gdn1","ambient-ssm2","ambient-ggml-other",
        "ambient-llama","gdn-setter-fails","oplower-setter-fails","gdn-readback-wrong",
        "oplower-readback-wrong","gdn-readback-null","oplower-readback-null","ssm-appears",
        "second-prepare","metadata-oplower1","metadata-oplower-absent","metadata-gdn2",
        "metadata-ssm2","harmless-environment"};
    if(argc!=2)return 2;
    char *end=NULL;long n=strtol(argv[1],&end,10);
    if(!end||*end||n<0||n>=(long)(sizeof(names)/sizeof(names[0])))return 2;
    CHECK(clearenv()==0);
    int rc;
    if(n==1) {
        CHECK(hepta_prefill_gdn_prepare(false,false,NULL,true,false,true,NULL)==78);
        CHECK(sets==0&&gets==0&&!hepta_prefill_gdn_applied);
    } else if(n>=2&&n<=11) {
        bool cpu=n==2,warm=n==3,owned=n!=4,configured=n==5;
        const char *which=n==6?"htp16":n==7?"htp31":n==8?"htp32":n==9?NULL:"htp-default";
        const char *profile=n==10?"lfm3-1.7b-qad-q4_0":n==11?NULL:"qwen3.5-4b-q4_0";
        CHECK(hepta_prefill_gdn_prepare(true,cpu,which,warm,owned,configured,profile)==78);
        CHECK(sets==0&&gets==0&&!hepta_prefill_gdn_applied);
    } else if(n>=12&&n<=17) {
        const char *keys[]={"GGML_HEXAGON_OPLOWER","GGML_HEXAGON_OPLOWER","GGML_HEXAGON_GDN_SELECT",
            "GGML_HEXAGON_SSM_SELECT","GGML_OTHER","LLAMA_ARG_CTX_SIZE"};
        const char *values[]={"0","1","1","2","value","8192"};
        CHECK(__real_setenv(keys[n-12],values[n-12],1)==0);
        CHECK(prepare()==78);CHECK(sets==0&&!hepta_prefill_gdn_applied);
        CHECK(!strcmp(__real_getenv(keys[n-12]),values[n-12]));
    } else if(n>=18&&n<=24) {
        fault=(int)n-17;CHECK(prepare()==78);CHECK(!hepta_prefill_gdn_applied);
        CHECK(sets==(n==18?1u:2u));
    } else {
        if(n==30)CHECK(__real_setenv("LANG","C.UTF-8",1)==0);
        rc=prepare();CHECK(rc==0);CHECK(sets==2&&hepta_prefill_gdn_applied);
        CHECK(!strcmp(__real_getenv("GGML_HEXAGON_GDN_SELECT"),"1"));
        CHECK(!strcmp(__real_getenv("GGML_HEXAGON_OPLOWER"),"0"));
        CHECK(__real_getenv("GGML_HEXAGON_SSM_SELECT")==NULL);
        CHECK(hepta_prefill_oplower_set_rc==0&&hepta_prefill_oplower_before_plugin==0);
        if(n==25){CHECK(prepare()==78);CHECK(sets==2);}
        if(n==26)CHECK(__real_setenv("GGML_HEXAGON_OPLOWER","1",1)==0);
        if(n==27)CHECK(unsetenv("GGML_HEXAGON_OPLOWER")==0);
        if(n==28)CHECK(__real_setenv("GGML_HEXAGON_GDN_SELECT","2",1)==0);
        if(n==29)CHECK(__real_setenv("GGML_HEXAGON_SSM_SELECT","2",1)==0);
    }
    printf("{\"case\":\"%s\",\"passed\":true,\"checks\":%u,\"sets\":%u,\"contract\":{",names[n],checks,sets);
    hepta_prefill_gdn_write_contract(stdout);
    fputs("\"host_only\":true}}\n",stdout);
    return 0;
}
