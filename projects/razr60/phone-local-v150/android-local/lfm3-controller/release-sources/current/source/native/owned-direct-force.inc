#ifndef HEPTA_OWNED_DIRECT_FORCE_INC
#define HEPTA_OWNED_DIRECT_FORCE_INC
/* Separate direct-child capability. The generation-absence helper and its
 * leader refusal are deliberately unchanged. No numeric PID or group signal. */
static int hdf_pidfd_open(long pid) {
#if defined(SYS_pidfd_open)
    return (int)syscall(SYS_pidfd_open,(pid_t)pid,0U);
#else
    (void)pid;errno=ENOSYS;return -1;
#endif
}
static int hdf_send(int fd,int sig) {
#if defined(SYS_pidfd_send_signal)
    return (int)syscall(SYS_pidfd_send_signal,fd,sig,NULL,0U);
#else
    (void)fd;(void)sig;errno=ENOSYS;return -1;
#endif
}
static bool hdf_fd_pid(int fd,long expected) {
    char path[80];unsigned char raw[4097];size_t n=0;
    if(snprintf(path,sizeof(path),"/proc/self/fdinfo/%d",fd)>=(int)sizeof(path)
            ||hg_read_at(AT_FDCWD,path,raw,4096,&n)||!n||memchr(raw,0,n))return false;
    char *save=NULL,*line=strtok_r((char*)raw,"\n",&save);int count=0;
    while(line){
        if(!strncmp(line,"Pid:",4)){
            const char *p=line+4;while(*p==' '||*p=='\t')p++;
            uint64_t pid;if(++count!=1||!hg_decimal(p,INT_MAX,&pid)||pid!=(uint64_t)expected)return false;
        }
        line=strtok_r(NULL,"\n",&save);
    }
    return count==1;
}
static bool hdf_executable(HgProcess *p) {
    int a=open("/proc/self/exe",O_RDONLY|O_CLOEXEC);
    int b=openat(p->fd,"exe",O_RDONLY|O_CLOEXEC);
    struct stat sa,sb;bool ok=a>=0&&b>=0&&fstat(a,&sa)==0&&fstat(b,&sb)==0
        &&S_ISREG(sa.st_mode)&&S_ISREG(sb.st_mode)&&sa.st_dev==sb.st_dev
        &&sa.st_ino==sb.st_ino&&sa.st_size==sb.st_size&&sa.st_size>0;
    if(a>=0)close(a);if(b>=0)close(b);return ok;
}
static bool hdf_argv(HgProcess *p,const HgIdentity *id,const char *directory) {
    unsigned char raw[HG_ENV_LIMIT+1];size_t n=0,at=0;unsigned count=0;
    if(hg_read_at(p->fd,"cmdline",raw,HG_ENV_LIMIT,&n)||!n)return false;
    const char *names[]={"--warm-generation","--warm-task-id","--warm-session-dir","--expected-parent-pid"};
    char parent[32];snprintf(parent,sizeof(parent),"%ld",id->app_pid);
    const char *values[]={id->generation,id->task,directory,parent};unsigned seen[4]={0};
    while(at<n){
        unsigned char *end=memchr(raw+at,0,n-at);if(!end||++count>128)return false;
        size_t len=(size_t)(end-(raw+at));if(!len)return false;
        for(unsigned i=0;i<4;i++)if(len==strlen(names[i])&&!memcmp(raw+at,names[i],len)){
            size_t next=at+len+1;if(next>=n)return false;
            unsigned char *vEnd=memchr(raw+next,0,n-next);
            if(!vEnd||++seen[i]!=1||(size_t)(vEnd-(raw+next))!=strlen(values[i])
                    ||memcmp(raw+next,values[i],strlen(values[i])))return false;
        }
        at+=len+1;
    }
    return count>=9&&seen[0]==1&&seen[1]==1&&seen[2]==1&&seen[3]==1;
}
static bool hdf_same_leader(HgProcess *p,const HgIdentity *id,const char *directory,int pidfd) {
    HgProcess again=*p;bool exact=false,tagged=false;
    return hg_proc_stat(&again)&&hg_proc_uid(&again)
        &&again.pid==id->leader_pid&&again.pid==p->pid&&again.start==id->leader_start
        &&again.start==p->start&&again.ppid==id->app_pid&&again.pgid==id->pgid
        &&again.uid==id->uid&&again.state!='Z'&&again.state!='X'
        &&hg_environment(&again,id,&exact,&tagged)&&exact
        &&hdf_argv(&again,id,directory)&&hdf_executable(&again)
        &&hdf_fd_pid(pidfd,id->leader_pid);
}
static bool hdf_claim(const char *directory,const char *path,const char *nonce,
        const HgIdentity *id,const char *sha,uint64_t start,uint64_t grace,uint64_t deadline,
        bool *created) {
    char body[2048];int n=snprintf(body,sizeof(body),
        "{\"schema\":\"hepta.worker-direct-force.claim.v1\",\"task_id\":\"%s\","
        "\"worker_generation\":\"%s\",\"scope_token\":\"%s\",\"identity_sha256\":\"%s\","
        "\"force_nonce\":\"%s\",\"leader_pid\":%ld,\"leader_start_ticks\":%" PRIu64 ","
        "\"boot_id\":\"%s\",\"termination_started_monotonic_ns\":%" PRIu64 ","
        "\"grace_deadline_monotonic_ns\":%" PRIu64 ",\"deadline_monotonic_ns\":%" PRIu64 "}\n",
        id->task,id->generation,id->token,sha,nonce,id->leader_pid,id->leader_start,id->boot,start,grace,deadline);
    if(n<=0||(size_t)n>=sizeof(body))return false;
    int dir=open(directory,O_RDONLY|O_DIRECTORY|O_CLOEXEC|O_NOFOLLOW);if(dir<0)return false;
    int fd=openat(dir,"worker-direct-force.claim.v1.json",O_RDWR|O_CREAT|O_EXCL|O_CLOEXEC|O_NOFOLLOW,0600);
    if(fd<0){close(dir);return false;}*created=true;
    struct stat s;bool ok=fstat(fd,&s)==0&&S_ISREG(s.st_mode)&&s.st_nlink==1
        &&s.st_uid==getuid()&&(s.st_mode&0777)==0600&&write_all(fd,body,(size_t)n)&&fsync(fd)==0;
    if(close(fd)!=0)ok=false;if(fsync(dir)!=0)ok=false;if(close(dir)!=0)ok=false;
    (void)path;return ok;
}
static int hepta_owned_direct_force(int argc,char **argv) {
    if(argc!=15||strcmp(argv[1],"--hepta-owned-direct-force-v1")
            ||prctl(PR_GET_DUMPABLE,0,0,0,0)!=1)return 78;
    for(unsigned i=0;i<6;i++)if(getenv(hg_env_keys[i]))return 78;
    const char *files=argv[2],*generation=argv[3],*task=argv[4],*token=argv[5],*boot=argv[8];
    const char *sha=argv[9],*nonce=argv[11];
    uint64_t app_pid,app_start,leader_pid,start,grace,deadline;
    if(!id_ok(generation)||!id_ok(task)||!id_ok(token)||!id_ok(nonce)||!hg_uuid(boot)
        ||!hg_decimal(argv[6],INT_MAX,&app_pid)||app_pid<=1
        ||!hg_decimal(argv[7],UINT64_MAX,&app_start)||!app_start
        ||!hg_decimal(argv[10],INT_MAX,&leader_pid)||leader_pid<=1
        ||!hg_decimal(argv[12],UINT64_MAX,&start)||!start
        ||!hg_decimal(argv[13],UINT64_MAX,&grace)||grace<=start
        ||!hg_decimal(argv[14],UINT64_MAX,&deadline)||deadline<=grace
        ||(grace-start!=UINT64_C(8000000000)&&grace-start!=UINT64_C(30000000000))
        ||deadline-grace!=UINT64_C(8000000000)||strlen(sha)!=64)return 78;
    for(unsigned i=0;i<64;i++)if(!((sha[i]>='0'&&sha[i]<='9')||(sha[i]>='a'&&sha[i]<='f')))return 78;
    uint64_t began=hg_now();if(!began||began<grace||began>=deadline)return 78;
    char runs[PATH_MAX],directory[PATH_MAX],identity_path[PATH_MAX],receipt_path[PATH_MAX],claim_path[PATH_MAX];
    if(snprintf(runs,sizeof(runs),"%s/runs",files)>=(int)sizeof(runs)
        ||snprintf(directory,sizeof(directory),"%s/%s",runs,generation)>=(int)sizeof(directory)
        ||snprintf(identity_path,sizeof(identity_path),"%s/worker-generation.identity",directory)>=(int)sizeof(identity_path)
        ||snprintf(receipt_path,sizeof(receipt_path),"%s/worker-direct-force-%s.json",directory,nonce)>=(int)sizeof(receipt_path)
        ||snprintf(claim_path,sizeof(claim_path),"%s/worker-direct-force.claim.v1.json",directory)>=(int)sizeof(claim_path)
        ||!hg_private_directory(files)||!hg_private_directory(runs)||!hg_private_directory(directory))return 78;
    Input identity={.fd=-1},claim={.fd=-1};HgIdentity id;HgProcess leader={.fd=-1},self={.fd=-1};
    if(!read_input(&identity,identity_path,HG_ID_LIMIT-1,true)
        ||!hg_parse_identity(identity.bytes,identity.size,&id)||strcmp(identity.digest,sha)
        ||strcmp(id.task,task)||strcmp(id.generation,generation)||strcmp(id.token,token)
        ||strcmp(id.boot,boot)||id.app_pid!=(long)app_pid||id.app_start!=app_start
        ||id.leader_pid!=(long)leader_pid||id.pgid==(long)getpgrp()||id.leader_pid==(long)getpid()
        ||!hg_caller(&id)||hepta_arm_parent_death_guard((pid_t)app_pid)!=0){
        input_free(&identity);return 78;
    }
    uint64_t helper_start=0;
    if(hg_open_process((long)getpid(),&self)==0){
        if(hg_proc_stat(&self)&&hg_proc_uid(&self)&&self.uid==id.uid&&self.ppid==id.app_pid)helper_start=self.start;
        close(self.fd);
    }
    if(!helper_start){input_free(&identity);return 78;}
    int pidfd=-1,kill_rc=-1,kill_errno=0;bool opened=false,created=false,published=false,attempted=false;
    uint64_t validated=0,dispatched=0;const char *failure="leader_open";
    if(hg_open_process(id.leader_pid,&leader)!=0)goto record;
    if(!hg_proc_stat(&leader)||!hg_proc_uid(&leader)||leader.start!=id.leader_start
            ||leader.uid!=id.uid||leader.ppid!=id.app_pid||leader.pgid!=id.pgid){failure="leader_identity";goto record;}
    pidfd=hdf_pidfd_open(id.leader_pid);if(pidfd<0){failure="pidfd_open";goto record;}opened=true;
    if(!hdf_same_leader(&leader,&id,directory,pidfd)||hdf_send(pidfd,0)!=0
        ||!hg_caller(&id)||!input_unchanged(&identity)||!hg_now()||hg_now()>=deadline){
        failure="before_claim_identity_or_deadline";goto record;
    }
    if(!hdf_claim(directory,claim_path,nonce,&id,sha,start,grace,deadline,&created)){
        failure="once_claim_unavailable";goto record;
    }
    published=true;
    if(!read_input(&claim,claim_path,2047,true)){failure="claim_readback";goto record;}
    if(!hdf_same_leader(&leader,&id,directory,pidfd)||!hg_caller(&id)
        ||!input_unchanged(&identity)||!input_unchanged(&claim)
        ||!(validated=hg_now())||validated>=deadline){
        failure="before_signal_identity_or_deadline";goto record;
    }
    /* All target reads are through the held proc directory; the effect uses
     * the genuine pidfd. The absolute original deadline is sampled adjacent. */
    dispatched=hg_now();if(!dispatched||dispatched<grace||dispatched>=deadline){failure="signal_deadline";goto record;}
    attempted=true;errno=0;kill_rc=hdf_send(pidfd,SIGKILL);kill_errno=kill_rc==0?0:errno;
    failure=kill_rc==0?"none":"pidfd_signal";
record:;
    uint64_t ended=hg_now();
    if(!ended||ended>=deadline||!hg_caller(&id)||!input_unchanged(&identity)
            ||(published&&!input_unchanged(&claim)))failure="final_identity_or_deadline";
    char *record=NULL;size_t bytes=0;FILE *f=open_memstream(&record,&bytes);
    bool written=false;
    if(f){
        fprintf(f,"{\"schema\":\"hepta.worker-direct-force.v1\",\"task_id\":\"%s\","
            "\"worker_generation\":\"%s\",\"scope_token\":\"%s\",\"app_uid\":%lu,"
            "\"app_pid\":%ld,\"app_start_ticks\":%" PRIu64 ",\"leader_pid\":%ld,"
            "\"leader_start_ticks\":%" PRIu64 ",\"pgid\":%ld,\"boot_id\":\"%s\","
            "\"identity_sha256\":\"%s\",\"force_nonce\":\"%s\",\"helper_pid\":%ld,"
            "\"helper_start_ticks\":%" PRIu64 ",\"helper_pgid\":%ld,\"helper_uid\":%lu,\"helper_parent_pid\":%ld,"
            "\"termination_started_monotonic_ns\":%" PRIu64 ",\"grace_deadline_monotonic_ns\":%" PRIu64 ","
            "\"deadline_monotonic_ns\":%" PRIu64 ",\"started_monotonic_ns\":%" PRIu64 ","
            "\"validated_monotonic_ns\":%" PRIu64 ",\"signal_monotonic_ns\":%" PRIu64 ",\"ended_monotonic_ns\":%" PRIu64 ","
            "\"pidfd_opened\":%s,\"claim_created\":%s,\"claim_published\":%s,\"claim_sha256\":\"%s\","
            "\"kill_attempted\":%s,\"signal\":9,\"kill_result\":%d,\"kill_errno\":%d,"
            "\"numeric_pid_signal_used\":false,\"group_signal_used\":false,\"sdk_called\":false,"
            "\"worker_started\":false,\"process_exit_observed\":false,\"generation_cleanup_known\":false,\"failure\":\"%s\"}\n",
            id.task,id.generation,id.token,id.uid,id.app_pid,id.app_start,id.leader_pid,id.leader_start,id.pgid,id.boot,
            identity.digest,nonce,(long)getpid(),helper_start,(long)getpgrp(),(unsigned long)getuid(),(long)getppid(),
            start,grace,deadline,began,validated,dispatched,ended,opened?"true":"false",created?"true":"false",
            published?"true":"false",claim.fd>=0?claim.digest:"",attempted?"true":"false",kill_rc,kill_errno,failure);
        written=fflush(f)==0&&!ferror(f);if(fclose(f)!=0)written=false;
        if(written)written=hg_publish_bytes(receipt_path,nonce,record,bytes);
    }
    free(record);if(pidfd>=0)close(pidfd);if(leader.fd>=0)close(leader.fd);
    input_free(&claim);input_free(&identity);
    return written&&attempted&&kill_rc==0&&!strcmp(failure,"none")?0:78;
}
#endif
