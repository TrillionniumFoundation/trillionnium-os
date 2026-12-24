#define _GNU_SOURCE 1
#include "geniex.h"
#include "llama.h"
#include <sys/syscall.h>
#include <linux/fs.h>
#include "prompt-budget.h"
#include "model-profile.h"
#include "parent-death-guard.h"
#include "geniex013-selected.h"
#include "geniex013-bootstrap.h"
#define main upstream_worker_main
#include "worker-appuid.c"
#undef main
#include "warm-protocol.inc"
#include "owned-generation.inc"
#include "owned-direct-force.inc"
int main(int argc,char **argv){
    if(argc>1&&!strcmp(argv[1],"--hepta-owned-direct-force-v1"))_exit(hepta_owned_direct_force(argc,argv));
    if(argc<2||strcmp(argv[1],"--host-owned-worker"))return 64;
    memmove(argv+1,argv+2,(size_t)(argc-1)*sizeof(*argv));argc--;
    if(hepta_take_warm_arguments(&argc,argv))return 65;
    pid_t parent=0;if(hepta_take_expected_parent(&argc,argv,&parent))return 66;
    if(hepta_arm_parent_death_guard(parent))return 67;
    if(!hepta_owned_generation_enter(hepta_warm_session_dir,hepta_warm_generation,hepta_warm_task_id,parent))return 68;
    signal(SIGTERM,SIG_IGN); /* Deliberate HOST fixture: bootstrap/prefill ignores TERM. */
    if(!hepta_warm_announce_ready())return 69;
    char line[16];while(fgets(line,sizeof(line),stdin)){if(!strcmp(line,"EXIT\n"))_exit(0);}
    _exit(0);
}
