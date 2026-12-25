/* Leader-only fallback; the original generation cleanup is unchanged.
 * The original private identity and held leader FD provide authority.
 * A fixed durable intent makes an ambiguous attempt non-repeatable. */
#ifndef HEPTA_OWNED_FORCE_H
#define HEPTA_OWNED_FORCE_H
#define HF_BUDGET_NS UINT64_C(2000000000)
#define HF_INTENT_NAME "worker-force.intent"
typedef struct {int fd;struct stat before;bool created,durable;} HfIntent;

static bool hf_time(uint64_t deadline) {
    uint64_t now=hg_now();
    return now&&now<deadline;
}
static bool hf_sha(const char *text) {
    if(!text||strlen(text)!=64)return false;
    for(unsigned i=0;i<64;i++)if(!((text[i]>='0'&&text[i]<='9')||(text[i]>='a'&&text[i]<='f')))return false;
    return true;
}
static bool hf_same_leader(HgProcess *held,const HgIdentity *id) {
    HgProcess fresh=*held;bool exact=false,tagged=false;
    if(held->fd<0||held->pid!=id->leader_pid
        ||!hg_proc_stat(&fresh)||!hg_proc_uid(&fresh)
        ||fresh.pid!=id->leader_pid||fresh.start!=id->leader_start
        ||fresh.uid!=id->uid||fresh.ppid!=id->app_pid
        ||fresh.pgid!=id->pgid||fresh.pgid!=fresh.pid
        ||fresh.state=='Z'||fresh.state=='X'
        ||!hg_environment(&fresh,id,&exact,&tagged)||!exact||!tagged)return false;
    *held=fresh;return true;
}
static bool hf_intent_unchanged(const HfIntent *intent,const Destination *receipt) {
    struct stat held,named;
    return intent->created&&intent->durable&&intent->fd>=0&&destination_unchanged(receipt)
        &&fstat(intent->fd,&held)==0
        &&fstatat(receipt->dir,HF_INTENT_NAME,&named,AT_SYMLINK_NOFOLLOW)==0
        &&same_stat(&intent->before,&held)&&same_stat(&held,&named)
        &&S_ISREG(held.st_mode)&&held.st_nlink==1&&held.st_uid==getuid()
        &&(held.st_mode&0777)==0600;
}
static bool hf_create_intent(HfIntent *intent,const Destination *receipt,const HgIdentity *id,
        const char *sha,const char *nonce,uint64_t began,uint64_t deadline,
        long helper_pid,uint64_t helper_start) {
    char record[2048];
    int size=snprintf(record,sizeof(record),
        "{\"schema\":\"hepta.worker-leader.force-intent.v1\",\"task_id\":\"%s\","
        "\"worker_generation\":\"%s\",\"scope_token\":\"%s\",\"boot_id\":\"%s\","
        "\"identity_sha256\":\"%s\",\"force_nonce\":\"%s\",\"app_uid\":%lu,"
        "\"app_pid\":%ld,\"app_start_ticks\":%" PRIu64 ",\"leader_pid\":%ld,"
        "\"leader_start_ticks\":%" PRIu64 ",\"pgid\":%ld,\"helper_pid\":%ld,"
        "\"helper_start_ticks\":%" PRIu64 ",\"started_monotonic_ns\":%" PRIu64 ","
        "\"deadline_monotonic_ns\":%" PRIu64 ",\"signal\":9}\n",
        id->task,id->generation,id->token,id->boot,sha,nonce,id->uid,id->app_pid,
        id->app_start,id->leader_pid,id->leader_start,id->pgid,helper_pid,helper_start,began,deadline);
    if(size<=0||(size_t)size>=sizeof(record)||!destination_unchanged(receipt)||!hf_time(deadline))return false;
    intent->fd=openat(receipt->dir,HF_INTENT_NAME,O_WRONLY|O_CREAT|O_EXCL|O_CLOEXEC|O_NOFOLLOW,0600);
    if(intent->fd<0)return false;
    intent->created=true;
    struct stat held,named;
    if(fstat(intent->fd,&held)!=0||!S_ISREG(held.st_mode)||held.st_nlink!=1
        ||held.st_uid!=getuid()||(held.st_mode&0777)!=0600
        ||!write_all(intent->fd,record,(size_t)size)||fsync(intent->fd)!=0||fsync(receipt->dir)!=0
        ||fstat(intent->fd,&held)!=0||held.st_size!=size
        ||fstatat(receipt->dir,HF_INTENT_NAME,&named,AT_SYMLINK_NOFOLLOW)!=0
        ||!same_stat(&held,&named)||!destination_unchanged(receipt)||!hf_time(deadline))return false;
    intent->before=held;intent->durable=true;
    return hf_intent_unchanged(intent,receipt);
}
static bool hf_receipt(Destination *out,const HgIdentity *id,const Input *identity,
        const char *nonce,const HgProcess *self,uint64_t began,uint64_t deadline,uint64_t ended,
        bool attempted,int signal_errno,bool capability,bool intent_created,bool intent_durable,
        const char *error) {
    char record[4096];
    int size=snprintf(record,sizeof(record),
        "{\"schema\":\"hepta.worker-leader.force.v1\",\"task_id\":\"%s\","
        "\"worker_generation\":\"%s\",\"scope_token\":\"%s\",\"boot_id\":\"%s\","
        "\"identity_sha256\":\"%s\",\"force_nonce\":\"%s\",\"app_uid\":%lu,"
        "\"app_pid\":%ld,\"app_start_ticks\":%" PRIu64 ",\"leader_pid\":%ld,"
        "\"leader_start_ticks\":%" PRIu64 ",\"pgid\":%ld,\"helper_pid\":%ld,"
        "\"helper_uid\":%lu,\"helper_parent_pid\":%ld,\"helper_start_ticks\":%" PRIu64 ","
        "\"helper_pgid\":%ld,\"started_monotonic_ns\":%" PRIu64 ","
        "\"deadline_monotonic_ns\":%" PRIu64 ",\"ended_monotonic_ns\":%" PRIu64 ","
        "\"signal\":9,\"signal_attempted\":%s,\"signal_errno\":%d,"
        "\"held_proc_fd_used\":true,\"pidfd_supported\":%s,\"intent_created\":%s,"
        "\"intent_durable\":%s,\"numeric_pid_signal_used\":false,\"group_signal_used\":false,"
        "\"sdk_called\":false,\"worker_started\":false,\"process_exit_observed\":false,"
        "\"cleanup_known\":false,\"error\":\"%s\"}\n",
        id->task,id->generation,id->token,id->boot,identity->digest,nonce,id->uid,
        id->app_pid,id->app_start,id->leader_pid,id->leader_start,id->pgid,
        self->pid,self->uid,self->ppid,self->start,self->pgid,began,deadline,ended,
        attempted?"true":"false",signal_errno,capability?"true":"false",
        intent_created?"true":"false",intent_durable?"true":"false",error);
    return size>0&&(size_t)size<sizeof(record)&&write_all(out->fd,record,(size_t)size)&&publish(out);
}
static int hepta_owned_worker_force(int argc,char **argv) {
    if(argc!=12||strcmp(argv[1],"--hepta-owned-worker-force-v1")
        ||prctl(PR_GET_DUMPABLE,0,0,0,0)!=1)return 78;
    for(unsigned i=0;i<6;i++)if(getenv(hg_env_keys[i]))return 78;
    const char *files=argv[2],*generation=argv[3],*task=argv[4],*token=argv[5],*boot=argv[8];
    const char *sha=argv[9],*nonce=argv[10];
    uint64_t app_pid=0,app_start=0,deadline=0,began=hg_now();
    if(!id_ok(generation)||!id_ok(task)||!id_ok(token)||!id_ok(nonce)||!hg_uuid(boot)||!hf_sha(sha)
        ||!hg_decimal(argv[6],INT_MAX,&app_pid)||app_pid<=1
        ||!hg_decimal(argv[7],UINT64_MAX,&app_start)||!app_start
        ||!hg_decimal(argv[11],UINT64_MAX,&deadline)||!began||deadline<=began
        ||deadline-began>HF_BUDGET_NS)return 78;
    char runs[PATH_MAX],directory[PATH_MAX],identity_path[PATH_MAX],receipt_path[PATH_MAX];
    if(snprintf(runs,sizeof(runs),"%s/runs",files)>=(int)sizeof(runs)
        ||snprintf(directory,sizeof(directory),"%s/%s",runs,generation)>=(int)sizeof(directory)
        ||snprintf(identity_path,sizeof(identity_path),"%s/worker-generation.identity",directory)>=(int)sizeof(identity_path)
        ||snprintf(receipt_path,sizeof(receipt_path),"%s/worker-force-%s.json",directory,nonce)>=(int)sizeof(receipt_path)
        ||!hg_private_directory(files)||!hg_private_directory(runs)||!hg_private_directory(directory))return 78;
    Input identity={.fd=-1};HgIdentity id;
    if(!read_input(&identity,identity_path,HG_ID_LIMIT-1,true)){input_free(&identity);return 78;}
    if(!hg_parse_identity(identity.bytes,identity.size,&id)||strcmp(identity.digest,sha)
        ||strcmp(id.task,task)||strcmp(id.generation,generation)||strcmp(id.token,token)||strcmp(id.boot,boot)
        ||id.app_pid!=(long)app_pid||id.app_start!=app_start||!hg_caller(&id)
        ||id.pgid==(long)getpgrp()||id.leader_pid==(long)getpid()
        ||hepta_arm_parent_death_guard((pid_t)app_pid)!=0){input_free(&identity);return 78;}
    HgProcess self={.fd=-1},leader={.fd=-1};Destination receipt={.dir=-1,.fd=-1};
    HfIntent intent={.fd=-1};bool attempted=false,capability=false,written=false;
    int signal_errno=0;const char *error="helper_identity";
    if(hg_open_process((long)getpid(),&self)!=0||!hg_proc_stat(&self)||!hg_proc_uid(&self)
        ||self.uid!=id.uid||self.ppid!=id.app_pid||self.pgid==id.pgid)goto done;
    if(!hf_time(deadline)||!input_unchanged(&identity)||!hg_caller(&id)){error="owner_identity_or_deadline";goto done;}
    if(hg_open_process(id.leader_pid,&leader)!=0||!hf_same_leader(&leader,&id)){error="leader_identity_unavailable";goto done;}
    if(!hf_time(deadline)||!hg_caller(&id)||!input_unchanged(&identity)){error="owner_identity_or_deadline";goto done;}
    /* Signal 0 is a capability check only, on the same held leader directory. */
    if(hg_pidfd_signal(leader.fd,0)!=0){error="pidfd_unsupported_or_denied";goto done;}
    capability=true;
    if(!reserve_destination(&receipt,receipt_path,nonce)){error="receipt_not_exclusive";goto done;}
    if(!hf_create_intent(&intent,&receipt,&id,sha,nonce,began,deadline,self.pid,self.start)){
        error="force_intent_not_exclusive_or_durable";goto record;
    }
    if(!hf_intent_unchanged(&intent,&receipt)||!input_unchanged(&identity)
        ||!hg_caller(&id)||!hf_same_leader(&leader,&id)||!hf_time(deadline)){
        error="identity_or_deadline_changed_before_signal";goto record;
    }
    /* The only real signal site. Never retry, including EINTR, and never fall
     * back to a numeric PID or process-group signal. */
    attempted=true;
    if(hg_pidfd_signal(leader.fd,SIGKILL)!=0)signal_errno=errno;
    error=signal_errno==0?"none":signal_errno==ESRCH?"leader_gone_on_held_fd":"pidfd_signal_failed";
record:
    {
        uint64_t ended=hg_now();
        if(!ended||ended>deadline||!hg_caller(&id)||!input_unchanged(&identity)
            ||(intent.durable&&!hf_intent_unchanged(&intent,&receipt)))
            error="post_signal_owner_identity_or_deadline";
        written=hf_receipt(&receipt,&id,&identity,nonce,&self,began,deadline,ended,
                attempted,signal_errno,capability,intent.created,intent.durable,error);
    }
done:
    if(intent.fd>=0)close(intent.fd);
    destination_close(&receipt);
    if(leader.fd>=0)close(leader.fd);
    if(self.fd>=0)close(self.fd);
    input_free(&identity);
    return written&&attempted&&(signal_errno==0||signal_errno==ESRCH)
        &&(!strcmp(error,"none")||!strcmp(error,"leader_gone_on_held_fd"))&&hf_time(deadline)?0:78;
}
#endif
