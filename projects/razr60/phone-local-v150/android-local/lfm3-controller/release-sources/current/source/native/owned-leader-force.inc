/* Exact owned-leader escalation, included after owned-generation.inc.
 * Only an original Qwen warm or Mini5 leader is eligible. No SDK call,
 * numeric-PID signal, group signal, descendant cleanup or namespace claim. */
#ifndef HEPTA_OWNED_LEADER_FORCE_H
#define HEPTA_OWNED_LEADER_FORCE_H
static int hf_pidfd_open(long pid) {
#if defined(SYS_pidfd_open)
    return (int)syscall(SYS_pidfd_open,(pid_t)pid,0U);
#else
    (void)pid;errno=ENOSYS;return -1;
#endif
}
static bool hf_pidfd_identity(int fd,long expected) {
    char path[80];unsigned char bytes[4097];size_t size=0;
    if(snprintf(path,sizeof(path),"/proc/self/fdinfo/%d",fd)>=(int)sizeof(path)
            ||hg_read_at(AT_FDCWD,path,bytes,4096,&size)!=0||!size||memchr(bytes,0,size))return false;
    char *save=NULL;unsigned found=0;
    for(char *line=strtok_r((char*)bytes,"\n",&save);line;line=strtok_r(NULL,"\n",&save)){
        if(strncmp(line,"Pid:",4))continue;
        long pid=-1;char extra;
        if(++found!=1||sscanf(line+4," %ld %c",&pid,&extra)!=1||pid!=expected)return false;
    }
    /* NSpid is optional. No assertion of namespace equality is made. */
    return found==1;
}
static bool hf_same_image(HgProcess *target,const char *runner) {
    if(strcmp(runner,"libhepta_local_runner.so")
            &&strcmp(runner,"libhepta_minicpm5_moe15b_runner.so"))return false;
    char self[PATH_MAX],expected[PATH_MAX];ssize_t n=readlink("/proc/self/exe",self,sizeof(self)-1);
    if(n<=0||(size_t)n>=sizeof(self)-1)return false;self[n]=0;
    char *slash=strrchr(self,'/');
    if(!slash||strcmp(slash+1,"libhepta_local_runner.so"))return false;
    *slash=0;
    if(snprintf(expected,sizeof(expected),"%s/%s",self,runner)>=(int)sizeof(expected))return false;
    int actual=openat(target->fd,"exe",O_RDONLY|O_CLOEXEC);
    int pinned=open_canonical(expected,O_RDONLY);
    struct stat a,b;bool same=actual>=0&&pinned>=0&&fstat(actual,&a)==0&&fstat(pinned,&b)==0
        &&S_ISREG(a.st_mode)&&S_ISREG(b.st_mode)&&a.st_dev==b.st_dev&&a.st_ino==b.st_ino
        &&a.st_size==b.st_size&&a.st_size>0;
    if(actual>=0&&close(actual)!=0)same=false;
    if(pinned>=0&&close(pinned)!=0)same=false;
    return same;
}
static bool hf_same_leader(HgProcess *target,const HgIdentity *id,const char *runner) {
    HgProcess again=*target;
    return target->pid==id->leader_pid&&target->pid!=id->app_pid&&target->pid!=(long)getpid()
        &&hg_proc_stat(&again)&&hg_proc_uid(&again)
        &&again.start==id->leader_start&&again.ppid==id->app_pid&&again.pgid==id->pgid
        &&hg_same_held_process(&again,id)&&hf_same_image(&again,runner);
}
static int hepta_owned_leader_force(int argc,char **argv) {
    if(argc!=13||strcmp(argv[1],"--hepta-owned-leader-force-v1")
            ||prctl(PR_GET_DUMPABLE,0,0,0,0)!=1)return 78;
    for(unsigned i=0;i<6;i++)if(getenv(hg_env_keys[i]))return 78;
    const char *files=argv[2],*generation=argv[3],*task=argv[4],*token=argv[5];
    const char *boot=argv[8],*expected_sha=argv[9],*nonce=argv[10],*runner=argv[12];
    uint64_t app_pid,app_start,deadline;
    if(strcmp(runner,"libhepta_local_runner.so")
            &&strcmp(runner,"libhepta_minicpm5_moe15b_runner.so"))return 78;
    if(!id_ok(generation)||!id_ok(task)||!id_ok(token)||!id_ok(nonce)||!hg_uuid(boot)
        ||!hg_decimal(argv[6],INT_MAX,&app_pid)||app_pid<=1
        ||!hg_decimal(argv[7],UINT64_MAX,&app_start)||!app_start
        ||!hg_decimal(argv[11],UINT64_MAX,&deadline)||strlen(expected_sha)!=64)return 78;
    for(unsigned i=0;i<64;i++)if(!((expected_sha[i]>='0'&&expected_sha[i]<='9')
            ||(expected_sha[i]>='a'&&expected_sha[i]<='f')))return 78;
    uint64_t began=hg_now();
    if(!began||deadline<=began||deadline-began>HG_BUDGET_NS)return 78;
    char runs[PATH_MAX],directory[PATH_MAX],path[PATH_MAX],receipt_path[PATH_MAX],intent_path[PATH_MAX];
    if(snprintf(runs,sizeof(runs),"%s/runs",files)>=(int)sizeof(runs)
        ||snprintf(directory,sizeof(directory),"%s/%s",runs,generation)>=(int)sizeof(directory)
        ||snprintf(path,sizeof(path),"%s/worker-generation.identity",directory)>=(int)sizeof(path)
        ||snprintf(receipt_path,sizeof(receipt_path),"%s/leader-force-%s.json",directory,nonce)>=(int)sizeof(receipt_path)
        ||snprintf(intent_path,sizeof(intent_path),"%s/leader-force-%s.intent.json",directory,nonce)>=(int)sizeof(intent_path)
        ||!hg_private_directory(files)||!hg_private_directory(runs)||!hg_private_directory(directory))return 78;
    Input early={.fd=-1},intent_input={.fd=-1};HgIdentity id;
    if(!read_input(&early,path,HG_ID_LIMIT-1,true)){input_free(&early);return 78;}
    if(!hg_parse_identity(early.bytes,early.size,&id)||strcmp(early.digest,expected_sha)
        ||strcmp(id.task,task)||strcmp(id.generation,generation)||strcmp(id.token,token)
        ||strcmp(id.boot,boot)||id.app_pid!=(long)app_pid||id.app_start!=app_start||!hg_caller(&id)
        ||id.pgid==(long)getpgrp()||id.leader_pid==(long)getpid()
        ||id.leader_start<id.app_start||hepta_arm_parent_death_guard((pid_t)app_pid)!=0){
        input_free(&early);return 78;
    }
    HgProcess self={.fd=-1},leader={.fd=-1};uint64_t helper_start=0;
    bool helper_ok=hg_open_process((long)getpid(),&self)==0&&hg_proc_stat(&self)&&hg_proc_uid(&self)
        &&self.uid==id.uid&&self.ppid==id.app_pid&&self.pgid!=id.pgid&&self.start>=id.leader_start;
    if(helper_ok)helper_start=self.start;
    if(self.fd>=0)close(self.fd);
    if(!helper_ok){input_free(&early);return 78;}
    int pidfd=-1,probe_return=-2,probe_error=0,signal_return=-2,signal_error=0;
    bool opened=false,pid_verified=false,attempted=false,delivered=false,intent_written=false;
    const char *failure="leader_identity_unavailable";
    if(hg_open_process(id.leader_pid,&leader)!=0||!hg_proc_stat(&leader)||!hg_proc_uid(&leader)
            ||!hf_same_leader(&leader,&id,runner))goto finish;
    failure="pidfd_open_unavailable";
    pidfd=hf_pidfd_open(id.leader_pid);if(pidfd<0)goto finish;opened=true;
    failure="pidfd_or_original_identity_changed";
    if(!hf_pidfd_identity(pidfd,id.leader_pid)||!hf_same_leader(&leader,&id,runner))goto finish;
    pid_verified=true;errno=0;probe_return=hg_pidfd_signal(pidfd,0);probe_error=probe_return==0?0:errno;
    failure="pidfd_probe_failed";if(probe_return!=0)goto finish;
    failure="owner_or_deadline_changed";
    if(!hg_caller(&id)||!input_unchanged(&early)||!hg_now()||hg_now()>=deadline)goto finish;
    char intent[1536];
    int size=snprintf(intent,sizeof(intent),"{\"schema\":\"hepta.worker-leader.force-intent.v1\","
        "\"task_id\":\"%s\",\"worker_generation\":\"%s\",\"scope_token\":\"%s\","
        "\"app_uid\":%lu,\"app_pid\":%ld,\"app_start_ticks\":%" PRIu64 ","
        "\"leader_pid\":%ld,\"leader_start_ticks\":%" PRIu64 ",\"pgid\":%ld,"
        "\"boot_id\":\"%s\",\"identity_sha256\":\"%s\",\"force_nonce\":\"%s\","
        "\"target_runner\":\"%s\",\"deadline_monotonic_ns\":%" PRIu64 ",\"signal\":9,"
        "\"numeric_pid_signal_used\":false,\"group_signal_used\":false}\n",
        id.task,id.generation,id.token,id.uid,id.app_pid,id.app_start,id.leader_pid,id.leader_start,
        id.pgid,id.boot,early.digest,nonce,runner,deadline);
    failure="intent_not_durable";
    if(size<=0||(size_t)size>=sizeof(intent)||!hg_publish_bytes(intent_path,nonce,intent,(size_t)size)
        ||!read_input(&intent_input,intent_path,sizeof(intent)-1,true)
        ||intent_input.size!=(size_t)size||memcmp(intent_input.bytes,intent,(size_t)size))goto finish;
    intent_written=true;
    failure="identity_changed_before_signal";
    if(!hf_same_leader(&leader,&id,runner)||!hf_pidfd_identity(pidfd,id.leader_pid)
        ||!hg_caller(&id)||!input_unchanged(&early)||!input_unchanged(&intent_input)
        ||!hg_now()||hg_now()>=deadline)goto finish;
    attempted=true;errno=0;
    signal_return=hg_pidfd_signal(pidfd,SIGKILL);signal_error=signal_return==0?0:errno;
    delivered=signal_return==0;failure=delivered?"none":"pidfd_sigkill_failed";
finish:
    if(pidfd>=0)close(pidfd);
    if(leader.fd>=0)close(leader.fd);
    uint64_t ended=hg_now();bool owner_same=hg_caller(&id)&&input_unchanged(&early);
    if(!owner_same||!ended||ended>deadline)failure="owner_or_deadline_changed_after_attempt";
    char *record=NULL;size_t bytes=0;FILE *f=open_memstream(&record,&bytes);
    if(!f){input_free(&intent_input);input_free(&early);return 78;}
    fprintf(f,"{\"schema\":\"hepta.worker-leader.force.v1\","
        "\"task_id\":\"%s\",\"worker_generation\":\"%s\",\"scope_token\":\"%s\","
        "\"app_uid\":%lu,\"app_pid\":%ld,\"app_start_ticks\":%" PRIu64 ","
        "\"leader_pid\":%ld,\"leader_start_ticks\":%" PRIu64 ",\"pgid\":%ld,"
        "\"boot_id\":\"%s\",\"identity_sha256\":\"%s\",\"force_nonce\":\"%s\","
        "\"target_runner\":\"%s\",\"helper_pid\":%ld,\"helper_start_ticks\":%" PRIu64 ",\"helper_uid\":%lu,"
        "\"helper_parent_pid\":%ld,\"helper_pgid\":%ld,\"started_monotonic_ns\":%" PRIu64 ","
        "\"deadline_monotonic_ns\":%" PRIu64 ",\"ended_monotonic_ns\":%" PRIu64 ","
        "\"pidfd_opened\":%s,\"pidfd_pid_verified\":%s,\"probe_return\":%d,\"probe_errno\":%d,"
        "\"intent_published\":%s,\"intent_sha256\":",
        id.task,id.generation,id.token,id.uid,id.app_pid,id.app_start,id.leader_pid,id.leader_start,id.pgid,
        id.boot,early.digest,nonce,runner,(long)getpid(),helper_start,(unsigned long)getuid(),(long)getppid(),
        (long)getpgrp(),began,deadline,ended,opened?"true":"false",pid_verified?"true":"false",
        probe_return,probe_error,intent_written?"true":"false");
    if(intent_written)json_string(f,intent_input.digest);else fputs("null",f);
    fprintf(f,",\"signal\":9,\"signal_attempted\":%s,\"signal_return\":%d,\"signal_errno\":%d,"
        "\"signal_delivered\":%s,\"numeric_pid_signal_used\":false,\"group_signal_used\":false,"
        "\"sdk_called\":false,\"worker_started\":false,\"process_exit_observed\":false,"
        "\"generation_absence_proven\":false,\"namespace_equality_proven\":false,\"failure\":\"%s\"}\n",
        attempted?"true":"false",signal_return,signal_error,delivered?"true":"false",failure);
    bool written=fflush(f)==0&&!ferror(f);if(fclose(f)!=0)written=false;
    if(written)written=hg_publish_bytes(receipt_path,nonce,record,bytes);
    free(record);input_free(&intent_input);input_free(&early);
    return written&&delivered&&owner_same&&ended&&ended<=deadline?0:78;
}
#endif
