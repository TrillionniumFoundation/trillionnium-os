/* Fixed-43, same-UID, single-member entry. No retries, recursive deletion,
 * chmod/chown, model commands or root transition. The existing Root controller
 * must hold its original canonical lock and supply fresh original guard
 * receipts through a live challenge/reply pipe at every checkpoint.
 * All final approval references remain late-bound; no acceptance is invented.
 */
#include "RETIRE_MEMBER.review.c"
#undef _GNU_SOURCE
#include "M47_IO.h"
#include <sys/random.h>

#define M47_SCOPE_SHA "716bd3245ca600cc262179904e1c1fd8a72ef774860a428a6699551ee6699309"
#define M47_MANIFEST_SHA "83426555d38a848cbbf87f0bd69de48f243efbb29537a13af49e467be73b1dd8"
#define M47_LOG_DIRECTORY ".hepta-mini47-retirement-v1"
#define M47_COMMAND_NS UINT64_C(30000000000)
#define M47_SESSION_NS (UINT64_C(43)*M47_COMMAND_NS)

struct m47_binding {
 char operation[33],serial[128],boot[64],version_name[128],apk_path[PATH_MAX],app_files[PATH_MAX];
 char apk_sha[65],runtime_sha[65],self_sha[65],probe_sha[65],guard_source_sha[65];
 char mini5_terminal_sha[65],mini5_native_sha[65],qwen_ui_sha[65];
 char controller_sha[65],installation_sha[65],final_choice_sha[65];
 uint64_t uid,version_code,apk_bytes,runtime_bytes,self_bytes,valid_from,valid_until;
 struct m47_stat_record app,model,experts,files[M47_PIN_COUNT];
};
struct m47_context {
 struct m47_binding b;
 int binding_fd,probe_fd,app_fd,log_fd,apk_fd,runtime_fd;
 unsigned index,sequence;
 uint64_t until;
 char binding_sha[65],last_guard_sha[65],last_receipt_sha[65],intent_sha[65],previous_outcome_sha[65];
 char binding_bytes[M47_SMALL_LIMIT+1];
 size_t binding_length;
 struct stat binding_identity,probe_identity,apk_identity,runtime_identity;
 struct m47_fresh fresh;
 char probe_kernel[128],probe_context[256];
 uint64_t probe_grace,probe_fstype;
 struct m47_root_environment root_environment;
};
static int m47_parse_binding(struct m47_context *c){
 char copy[M47_SMALL_LIMIT+1],*p=copy;strcpy(copy,c->binding_bytes);
 const char *head="HEPTA-M47-APPROVAL-1\n";
 if(strncmp(p,head,strlen(head)))return m47_bad(EPROTO);p+=strlen(head);
 struct m47_binding *b=&c->b;
 if(m47_key_line(&p,"operation",b->operation,sizeof(b->operation))||!m47_hex(b->operation,32)
  ||m47_key_uint(&p,"uid",&b->uid)||b->uid<10000||b->uid>UINT32_MAX
  ||m47_key_line(&p,"serial",b->serial,sizeof(b->serial))||!m47_clean_ascii(b->serial,sizeof(b->serial))
  ||m47_key_line(&p,"boot",b->boot,sizeof(b->boot))||strlen(b->boot)!=36
  ||m47_key_uint(&p,"version_code",&b->version_code)||!b->version_code
  ||m47_key_line(&p,"version_name",b->version_name,sizeof(b->version_name))||!m47_clean_ascii(b->version_name,sizeof(b->version_name))
  ||m47_key_line(&p,"apk_path",b->apk_path,sizeof(b->apk_path))
  ||strncmp(b->apk_path,"/data/app/",10)||!strstr(b->apk_path,"/org.trillionnium.hepta.local-")
  ||strlen(b->apk_path)<9||strcmp(b->apk_path+strlen(b->apk_path)-9,"/base.apk")
  ||m47_key_uint(&p,"apk_bytes",&b->apk_bytes)||b->apk_bytes>128*1024*1024
  ||m47_key_sha(&p,"apk_sha256",b->apk_sha)
  ||m47_key_line(&p,"app_files",b->app_files,sizeof(b->app_files))
  ||m47_key_uint(&p,"runtime_bytes",&b->runtime_bytes)||b->runtime_bytes>M47_SMALL_LIMIT
  ||m47_key_sha(&p,"runtime_sha256",b->runtime_sha)
  ||m47_key_uint(&p,"self_bytes",&b->self_bytes)||b->self_bytes>8*1024*1024
  ||m47_key_sha(&p,"self_sha256",b->self_sha)
  ||m47_key_sha(&p,"probe_receipt_sha256",b->probe_sha)
  ||m47_key_sha(&p,"guard_source_sha256",b->guard_source_sha)
  ||m47_key_sha(&p,"mini5_terminal_sha256",b->mini5_terminal_sha)
  ||m47_key_sha(&p,"mini5_native_consumer_sha256",b->mini5_native_sha)
  ||m47_key_sha(&p,"qwen_ui_readback_sha256",b->qwen_ui_sha)
  ||m47_key_sha(&p,"controller_binding_sha256",b->controller_sha)
  ||m47_key_sha(&p,"installation_result_sha256",b->installation_sha)
  ||m47_key_sha(&p,"final_choice_sha256",b->final_choice_sha)
  ||m47_expect(&p,"scope_header_sha256",M47_SCOPE_SHA)
  ||m47_expect(&p,"exact43_manifest_sha256",M47_MANIFEST_SHA)
  ||m47_expect(&p,"retained_selected_profile","qwen3.5-4b-q4_0")
  ||m47_expect(&p,"retained_backend","npu")||m47_expect(&p,"retained_context","8192")
  ||m47_expect(&p,"retained_threads","4")
  ||m47_key_uint(&p,"valid_from_boottime_ns",&b->valid_from)
  ||m47_key_uint(&p,"valid_until_boottime_ns",&b->valid_until)
  ||!b->valid_from||b->valid_until<=b->valid_from||b->valid_until-b->valid_from>M47_SESSION_NS
  ||m47_expect(&p,"leaf_command_seconds","30")||m47_expect(&p,"maximum_lease_seconds","15")
  ||m47_key_stat(&p,"app_files_stat",&b->app)
  ||m47_key_stat(&p,"model_root_stat",&b->model)
  ||m47_key_stat(&p,"experts_stat",&b->experts))return m47_bad(EPROTO);
 for(unsigned i=0;i<M47_PIN_COUNT;i++){
  char key[32];snprintf(key,sizeof(key),"file_%02u_stat",i);
  if(m47_key_stat(&p,key,&b->files[i]))return -1;
  struct m47_stat_record *s=&b->files[i];
  if((s->v[2]&0170000)!=0100000||(s->v[2]&07777)!=0600
   ||s->v[3]!=b->uid||s->v[5]!=1||s->v[6]!=M47_PINS[i].bytes)return m47_bad(EPERM);
 }
 if(*p||b->model.v[3]!=b->uid||b->experts.v[3]!=b->uid||b->app.v[3]!=b->uid
  ||(b->model.v[2]&07777)!=0700||(b->experts.v[2]&07777)!=0700
  ||b->model.v[0]!=b->app.v[0]||b->experts.v[0]!=b->app.v[0])return m47_bad(EPERM);
 return 0;
}

static int m47_parse_probe(struct m47_context *c){
 char b[M47_SMALL_LIMIT+1],*p=b,digest[65],nonce[33],app[PATH_MAX],machine[32],boot[64];
 struct m47_stat_record probe_app;
 size_t n=0;uint64_t u=0,x=0,read_signals=0,write_signals=0;
 if(m47_read_small_fd(c->probe_fd,b,sizeof(b),(uid_t)c->b.uid,1,&c->probe_identity,&n))return -1;
 m47_digest(b,n,digest);if(strcmp(digest,c->b.probe_sha))return m47_bad(ESTALE);
 const char *head="HEPTA-M47-LEASE-PROBE-2\n";
 if(strncmp(p,head,strlen(head)))return m47_bad(EPROTO);p+=strlen(head);
 if(m47_expect(&p,"guard_source_sha256",c->b.guard_source_sha)
  ||m47_key_sha(&p,"environment_before_receipt_sha256",digest)
  ||m47_key_sha(&p,"environment_after_receipt_sha256",digest)
  ||m47_expect(&p,"serial",c->b.serial)
  ||m47_key_uint(&p,"version_code",&u)||u!=c->b.version_code
  ||m47_expect(&p,"version_name",c->b.version_name)
  ||m47_expect(&p,"apk_path",c->b.apk_path)||m47_expect(&p,"apk_sha256",c->b.apk_sha)
  ||m47_expect(&p,"runtime_sha256",c->b.runtime_sha)
  ||m47_key_uint(&p,"uid",&u)||u!=c->b.uid
  ||m47_key_line(&p,"nonce",nonce,sizeof(nonce))||!m47_hex(nonce,32)
  ||m47_key_line(&p,"app_files",app,sizeof(app))||strcmp(app,c->b.app_files)
  ||m47_key_stat(&p,"app_files_stat",&probe_app)
  ||m47_key_line(&p,"boot",boot,sizeof(boot))||strcmp(boot,c->b.boot)
  ||m47_key_line(&p,"kernel",c->probe_kernel,sizeof(c->probe_kernel))||!m47_clean_ascii(c->probe_kernel,sizeof(c->probe_kernel))
  ||m47_key_line(&p,"machine",machine,sizeof(machine))||strcmp(machine,"aarch64")
  ||m47_key_line(&p,"selinux",c->probe_context,sizeof(c->probe_context))||!m47_clean_ascii(c->probe_context,sizeof(c->probe_context))
  ||m47_expect(&p,"enforcing","1")||m47_expect(&p,"leases_enabled","1")
  ||m47_key_uint(&p,"lease_break_seconds",&c->probe_grace)||c->probe_grace<=15
  ||m47_key_uint(&p,"filesystem_type",&c->probe_fstype)
  ||m47_key_uint(&p,"reader_conflict_errno",&x)||x!=EAGAIN
  ||m47_key_uint(&p,"writer_conflict_errno",&x)||x!=EAGAIN
  ||m47_key_uint(&p,"mapping_conflict_errno",&x)||x!=EAGAIN
  ||m47_key_uint(&p,"new_reader_errno",&x)||x!=EAGAIN
  ||m47_key_uint(&p,"new_reader_sigio",&read_signals)||!read_signals
  ||m47_key_uint(&p,"new_writer_errno",&x)||x!=EAGAIN
  ||m47_key_uint(&p,"new_writer_sigio",&write_signals)||!write_signals
  ||m47_expect(&p,"disposable_removed","1")||m47_expect(&p,"error","0")||*p)return m47_bad(EPROTO);
 for(unsigned i=0;i<5;i++)if(probe_app.v[i]!=c->b.app.v[i])return m47_bad(ESTALE);
 return 0;
}
static int m47_held_unchanged(int fd,const struct stat *expected){
 struct stat got;return fstat(fd,&got)||!m47_stat_same(expected,&got)?m47_bad(ESTALE):0;
}
static int m47_current_basics(struct m47_context *c){
 uint64_t now=m47_ns(CLOCK_BOOTTIME),mono_now=m47_ns(CLOCK_MONOTONIC);
 if(!now||!mono_now||now<c->b.valid_from||now>=c->b.valid_until||mono_now>=c->until
  ||m47_no_caps((uid_t)c->b.uid)
  ||m47_held_unchanged(c->binding_fd,&c->binding_identity)
  ||m47_held_unchanged(c->probe_fd,&c->probe_identity)
  ||m47_held_unchanged(c->apk_fd,&c->apk_identity)
  ||m47_held_unchanged(c->runtime_fd,&c->runtime_identity))return m47_bad(ESTALE);
 char boot[64],digest[65];
 int n=m47_read_path("/proc/sys/kernel/random/boot_id",boot,sizeof(boot));
 if(n<0)return -1;if(n&&boot[n-1]=='\n')boot[--n]=0;
 /* Serial and PackageManager version/path come from the original privileged
  * read-only controller, not guessed App UID APIs. Its live channel verifies
  * all seven fields at every checkpoint; this process never elevates UID. */
 if(strcmp(boot,c->b.boot))return m47_bad(ESTALE);
 int apk=m47_open_absolute(c->b.apk_path,O_RDONLY);struct stat current;
 if(apk<0)return -1;
 int rc=fstat(apk,&current)||!m47_stat_same(&current,&c->apk_identity);
 int saved=errno;if(close(apk)&&!rc){rc=-1;saved=errno;}if(rc)return m47_bad(saved?saved:ESTALE);
 int model=openat(c->app_fd,"model",O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
 if(model<0)return -1;
 int config=openat(model,"runtime-config.json",O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
 int e=errno;close(model);if(config<0)return m47_bad(e);
 rc=fstat(config,&current)||!m47_stat_same(&current,&c->runtime_identity)
  ||m47_hash_aux_fd(config,c->b.runtime_bytes,M47_SMALL_LIMIT,digest,NULL,c->until)
  ||strcmp(digest,c->b.runtime_sha);
 saved=errno;if(close(config)&&!rc){rc=-1;saved=errno;}if(rc)return m47_bad(saved?saved:ESTALE);
 struct stat s;if(fstat(c->app_fd,&s)||!m47_dir_equal(&s,&c->b.app))return m47_bad(ESTALE);
 int named=m47_open_app_files(c->b.app_files,(uid_t)c->b.uid);if(named<0)return -1;
 rc=fstat(named,&s)||!m47_dir_equal(&s,&c->b.app);saved=errno;
 if(close(named)&&!rc){rc=-1;saved=errno;}
 return rc?m47_bad(saved?saved:ESTALE):0;
}
static int m47_local_lease_environment(struct m47_context *c){
 char context[256];struct utsname kernel;struct statfs fs;
 if(!c||m47_no_caps((uid_t)c->b.uid)
  ||m47_read_selinux_context(context,sizeof(context))<0
  ||uname(&kernel)||strcmp(kernel.release,c->probe_kernel)||strcmp(kernel.machine,"aarch64")
  ||fstatfs(c->app_fd,&fs)||(uint64_t)fs.f_type!=c->probe_fstype)return m47_bad(EPERM);
 size_t n=strlen(context);if(n&&context[n-1]=='\n')context[n-1]=0;
 if(strcmp(context,c->probe_context))return m47_bad(ESTALE);
 return 0;
}
int m47_require_android_lease_environment(void *v){
 struct m47_context *c=v;
 return !c||m47_local_lease_environment(c)
  ||m47_root_environment_current(&c->root_environment,c->probe_grace)?-1:0;
}

static int m47_list_closed(int fd,int experts,unsigned removed){
 int duplicate=fcntl(fd,F_DUPFD_CLOEXEC,3);if(duplicate<0)return -1;
 DIR *dir=fdopendir(duplicate);if(!dir){close(duplicate);return -1;}
 unsigned found[M47_PIN_COUNT]={0},extra_dir=0;struct dirent *de;int error=0;
 errno=0;
 while((de=readdir(dir))){
  const char *name=de->d_name;if(!strcmp(name,".")||!strcmp(name,".."))continue;
  if(!experts&&!strcmp(name,"experts-htp-tiled")){if(extra_dir++)error=EPROTO;continue;}
  int index=-1;
  for(unsigned i=0;i<M47_PIN_COUNT;i++){
   const char *path=M47_PINS[i].relative;int nested=!strncmp(path,"experts-htp-tiled/",18);
   if(nested==experts&&!strcmp(name,nested?path+18:path)){index=(int)i;break;}
  }
  if(index<0||(unsigned)index<removed||found[index]++)error=EPROTO;
 }
 if(errno)error=errno;
 if(closedir(dir)&&!error)error=errno;
 if(!experts&&extra_dir!=1)error=EPROTO;
 for(unsigned i=removed;i<M47_PIN_COUNT;i++){
  int nested=!strncmp(M47_PINS[i].relative,"experts-htp-tiled/",18);
  if(nested==experts&&found[i]!=1)error=EPROTO;
 }
 return error?m47_bad(error):0;
}
static int m47_closed43(struct m47_context *c,unsigned removed){
 int model=openat(c->app_fd,"mobi047-model",O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
 if(model<0)return -1;
 int experts=openat(model,"experts-htp-tiled",O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
 if(experts<0){int e=errno;close(model);return m47_bad(e);}
 struct stat app,root,expert,named;int result=0;
 if(fstat(c->app_fd,&app)||fstat(model,&root)||fstat(experts,&expert)
  ||!m47_dir_equal(&app,&c->b.app)||!m47_dir_equal(&root,&c->b.model)||!m47_dir_equal(&expert,&c->b.experts)
  ||m47_list_closed(model,0,removed)||m47_list_closed(experts,1,removed))result=-1;
 for(unsigned i=0;!result&&i<M47_PIN_COUNT;i++){
  const char *path=M47_PINS[i].relative;int nested=!strncmp(path,"experts-htp-tiled/",18);
  errno=0;int rc=fstatat(nested?experts:model,nested?path+18:path,&named,AT_SYMLINK_NOFOLLOW);
  if(i<removed){if(rc==0||errno!=ENOENT)result=m47_bad(ESTALE);}
  else if(rc||!m47_stat_equal(&named,&c->b.files[i]))result=m47_bad(ESTALE);
  else if(i==c->index){
   c->fresh.app_files=app;c->fresh.model_root=root;c->fresh.parent=nested?expert:root;c->fresh.file=named;
  }
 }
 int save=errno;if(close(experts)&&!result){result=-1;save=errno;}
 if(close(model)&&!result){result=-1;save=errno;}
 return result?m47_bad(save):0;
}
static uint64_t m47_checkpoint_until(struct m47_context *c){
 uint64_t deadline=c->until;
 /* The original core epoch starts before its first lease. Guard transport may
  * consume remaining time, but it may neither reset nor extend that epoch. */
 if(started>0){
  double end=started+MAX_HOLD_SECONDS;
  if(end<=0||end>(double)UINT64_MAX/1e9)return 0;
  uint64_t lease_end=(uint64_t)(end*1e9);
  if(lease_end<deadline)deadline=lease_end;
 }
 return deadline;
}
int m47_require_bound_authority(void *v,const char *stage,unsigned index){
 struct m47_context *c=v;
 if(!c||index!=c->index||index>=M47_PIN_COUNT
  ||(strcmp(stage,"admission")&&strcmp(stage,"before_open")&&strcmp(stage,"before_intent")
      &&strcmp(stage,"before_unlink")&&strcmp(stage,"after_unlink")))return m47_bad(EPERM);
 unsigned removed=index+(!strcmp(stage,"after_unlink")?1u:0u);
 if(m47_current_basics(c)||m47_local_lease_environment(c)||m47_closed43(c,removed))return -1;
 unsigned char random[16];if(getrandom(random,sizeof(random),0)!=(ssize_t)sizeof(random))return -1;
 char challenge[33];for(unsigned i=0;i<16;i++)snprintf(challenge+i*2,3,"%02x",random[i]);
 char request[2048],response[8192],number[32];unsigned next=c->sequence+1;
 uint64_t until=m47_checkpoint_until(c),sent=m47_ns(CLOCK_MONOTONIC);
 if(!until||!sent||sent>=until)return m47_bad(ETIMEDOUT);
 int n=snprintf(request,sizeof(request),
  "HEPTA-M47-GUARD-REQUEST-2\noperation=%s\nsequence=%u\nchallenge=%s\nstage=%s\nindex=%u\n"
  "native_pid=%ld\nremaining_ns=%" PRIu64 "\nbinding_sha256=%s\nguard_source_sha256=%s\n\n",
  c->b.operation,next,challenge,stage,index,(long)getpid(),until-sent,c->binding_sha,c->b.guard_source_sha);
 if(n<=0||(size_t)n>=sizeof(request)||!until||m47_guard_write(request,(size_t)n,until))return -1;
 int count=m47_guard_read(response,sizeof(response),until);if(count<0)return -1;
 m47_digest(response,(size_t)count,c->last_guard_sha);
 char *p=response;const char *head="HEPTA-M47-GUARD-OBSERVATION-2\n";
 if(strncmp(p,head,strlen(head)))return m47_bad(EPROTO);p+=strlen(head);
 uint64_t numeric=0;char digest[65];
 snprintf(number,sizeof(number),"%u",next);
 if(m47_expect(&p,"operation",c->b.operation)||m47_expect(&p,"sequence",number)
  ||m47_expect(&p,"challenge",challenge)||m47_expect(&p,"stage",stage))return -1;
 snprintf(number,sizeof(number),"%u",index);
 if(m47_expect(&p,"index",number)||m47_expect(&p,"binding_sha256",c->binding_sha)
  ||m47_expect(&p,"guard_source_sha256",c->b.guard_source_sha)
  ||m47_root_environment_parse(&p,&c->root_environment)
  ||m47_key_sha(&p,"original_guard_receipt_sha256",c->last_receipt_sha)
  ||m47_key_sha(&p,"held_canonical_lock_receipt_sha256",digest)
  ||m47_key_sha(&p,"taskless_idle_receipt_sha256",digest)
  ||m47_key_sha(&p,"native_workers_receipt_sha256",digest)
  ||m47_key_sha(&p,"display_idle_receipt_sha256",digest)
  ||m47_expect(&p,"serial",c->b.serial)||m47_expect(&p,"phone_boot",c->b.boot)
  ||m47_key_uint(&p,"uid",&numeric)||numeric!=c->b.uid
  ||m47_key_uint(&p,"version_code",&numeric)||numeric!=c->b.version_code
  ||m47_expect(&p,"version_name",c->b.version_name)
  ||m47_expect(&p,"apk_path",c->b.apk_path)||m47_expect(&p,"apk_sha256",c->b.apk_sha)
  ||m47_expect(&p,"runtime_sha256",c->b.runtime_sha)
  ||m47_expect(&p,"controller_binding_sha256",c->b.controller_sha)
  ||m47_expect(&p,"installation_result_sha256",c->b.installation_sha)
  ||m47_expect(&p,"mini5_terminal_sha256",c->b.mini5_terminal_sha)
  ||m47_expect(&p,"mini5_native_consumer_sha256",c->b.mini5_native_sha)
  ||m47_expect(&p,"qwen_ui_readback_sha256",c->b.qwen_ui_sha)
  ||m47_expect(&p,"final_choice_sha256",c->b.final_choice_sha)||*p
  ||m47_require_android_lease_environment(c))return m47_bad(EPROTO);
 if(m47_ns(CLOCK_MONOTONIC)>=until||m47_current_basics(c)||m47_closed43(c,removed))return m47_bad(ESTALE);
 c->sequence=next;return 0;
}

static int m47_log_directory_current(struct m47_context *c){
 struct stat held,named;
 if(c->log_fd<0||fstat(c->log_fd,&held)
  ||fstatat(c->app_fd,M47_LOG_DIRECTORY,&named,AT_SYMLINK_NOFOLLOW)
  ||!S_ISDIR(held.st_mode)||held.st_uid!=c->b.uid||(held.st_mode&07777)!=0700
  ||held.st_dev!=named.st_dev||held.st_ino!=named.st_ino||held.st_mode!=named.st_mode
  ||held.st_uid!=named.st_uid||held.st_gid!=named.st_gid)return m47_bad(ESTALE);
 return 0;
}
int m47_append_intent_fsync(void *v,const struct m47_pin *pin,
        const struct m47_fresh *fresh,unsigned index){
 struct m47_context *c=v;
 if(!c||!fresh||index!=c->index||pin!=&M47_PINS[index]
  ||m47_log_directory_current(c)||!m47_hex(c->last_guard_sha,64)
  ||!m47_hex(c->last_receipt_sha,64))return m47_bad(EPERM);
 char body[4096],name[32],st[384];
 if(m47_print_stat(st,sizeof(st),&fresh->file)<0)return -1;
 int n=snprintf(body,sizeof(body),
  "HEPTA-M47-INTENT-1\noperation=%s\nbinding_sha256=%s\nindex=%u\nrelative=%s\n"
  "bytes=%" PRIu64 "\nsha256=%s\noriginal_stat=%s\nprevious_outcome_sha256=%s\n"
  "guard_frame_sha256=%s\noriginal_guard_receipt_sha256=%s\n",
  c->b.operation,c->binding_sha,index,pin->relative,pin->bytes,pin->sha256,st,
  c->previous_outcome_sha,c->last_guard_sha,c->last_receipt_sha);
 if(n<=0||(size_t)n>=sizeof(body))return m47_bad(EOVERFLOW);
 snprintf(name,sizeof(name),"intent-%02u",index);
 if(m47_new_record(c->log_fd,name,body,(size_t)n,m47_checkpoint_until(c)))return -1;
 m47_digest(body,(size_t)n,c->intent_sha);
 return m47_log_directory_current(c);
}
int m47_append_outcome_fsync(void *v,const struct m47_outcome *out){
 struct m47_context *c=v;
 if(!c||!out||out->index!=c->index||!out->intent_durable||!m47_hex(c->intent_sha,64)
  ||m47_log_directory_current(c))return m47_bad(EPERM);
 char body[4096],name[32];
 int n=snprintf(body,sizeof(body),
  "HEPTA-M47-OUTCOME-1\noperation=%s\nbinding_sha256=%s\nindex=%u\nintent_sha256=%s\n"
  "result=%d\nintent_durable=%d\nunlink_attempted=%d\nunlink_returned=%d\n"
  "directory_fsynced=%d\noriginal_name_absent=%d\noriginal_nlink_zero=%d\n"
  "lease_closed=%d\nsignal_count=%d\nerror=%d\n"
  "guard_frame_sha256=%s\noriginal_guard_receipt_sha256=%s\n",
  c->b.operation,c->binding_sha,out->index,c->intent_sha,(int)out->result,
  out->intent_durable,out->unlink_attempted,out->unlink_returned,out->directory_fsynced,
  out->original_name_absent,out->original_nlink_zero,out->lease_closed,out->signal_count,
  out->error_number,c->last_guard_sha,c->last_receipt_sha);
 if(n<=0||(size_t)n>=sizeof(body))return m47_bad(EOVERFLOW);
 snprintf(name,sizeof(name),"outcome-%02u",out->index);
 /* Lease is already closed. The original 30-second command deadline remains. */
 return m47_new_record(c->log_fd,name,body,(size_t)n,c->until)
  ||m47_log_directory_current(c)?-1:0;
}

static int m47_prior_pair(struct m47_context *c,unsigned index){
 char intent[4096],outcome[4096],name[32],number[32],digest[65],proof[65],*p;
 size_t ni=0,no=0;struct m47_stat_record recorded;
 snprintf(name,sizeof(name),"intent-%02u",index);
 if(m47_small_at(c->log_fd,name,intent,sizeof(intent),NULL,&ni))return -1;
 m47_digest(intent,ni,digest);
 p=intent;const char *head="HEPTA-M47-INTENT-1\n";
 if(strncmp(p,head,strlen(head)))return m47_bad(EPROTO);p+=strlen(head);
 snprintf(number,sizeof(number),"%u",index);
 uint64_t bytes=0;
 if(m47_expect(&p,"operation",c->b.operation)||m47_expect(&p,"binding_sha256",c->binding_sha)
  ||m47_expect(&p,"index",number)||m47_expect(&p,"relative",M47_PINS[index].relative)
  ||m47_key_uint(&p,"bytes",&bytes)||bytes!=M47_PINS[index].bytes
  ||m47_expect(&p,"sha256",M47_PINS[index].sha256)
  ||m47_key_stat(&p,"original_stat",&recorded)
  ||memcmp(recorded.v,c->b.files[index].v,sizeof(recorded.v))
  ||m47_expect(&p,"previous_outcome_sha256",c->previous_outcome_sha)
  ||m47_key_sha(&p,"guard_frame_sha256",proof)
  ||m47_key_sha(&p,"original_guard_receipt_sha256",proof)||*p)return m47_bad(EPROTO);
 snprintf(name,sizeof(name),"outcome-%02u",index);
 if(m47_small_at(c->log_fd,name,outcome,sizeof(outcome),NULL,&no))return -1;
 char saved_sha[65];m47_digest(outcome,no,saved_sha);
 p=outcome;head="HEPTA-M47-OUTCOME-1\n";
 if(strncmp(p,head,strlen(head)))return m47_bad(EPROTO);p+=strlen(head);
 if(m47_expect(&p,"operation",c->b.operation)||m47_expect(&p,"binding_sha256",c->binding_sha)
  ||m47_expect(&p,"index",number)||m47_expect(&p,"intent_sha256",digest)
  ||m47_expect(&p,"result","0")||m47_expect(&p,"intent_durable","1")
  ||m47_expect(&p,"unlink_attempted","1")||m47_expect(&p,"unlink_returned","1")
  ||m47_expect(&p,"directory_fsynced","1")||m47_expect(&p,"original_name_absent","1")
  ||m47_expect(&p,"original_nlink_zero","1")||m47_expect(&p,"lease_closed","1")
  ||m47_expect(&p,"signal_count","0")||m47_expect(&p,"error","0")
  ||m47_key_sha(&p,"guard_frame_sha256",proof)
  ||m47_key_sha(&p,"original_guard_receipt_sha256",proof)||*p)return m47_bad(EPROTO);
 strcpy(c->previous_outcome_sha,saved_sha);return 0;
}
static int m47_log_closed(struct m47_context *c){
 int duplicate=fcntl(c->log_fd,F_DUPFD_CLOEXEC,3);if(duplicate<0)return -1;
 DIR *d=fdopendir(duplicate);if(!d){close(duplicate);return -1;}rewinddir(d);
 unsigned binding=0,intents[M47_PIN_COUNT]={0},outcomes[M47_PIN_COUNT]={0};
 struct dirent *de;int error=0;errno=0;
 while((de=readdir(d))){
  const char *name=de->d_name;if(!strcmp(name,".")||!strcmp(name,".."))continue;
  if(!strcmp(name,"approval")){if(binding++)error=EPROTO;continue;}
  int known=0;
  for(unsigned i=0;i<c->index;i++){
   char n[32];snprintf(n,sizeof(n),"intent-%02u",i);
   if(!strcmp(n,name)){if(intents[i]++)error=EPROTO;known=1;break;}
   snprintf(n,sizeof(n),"outcome-%02u",i);
   if(!strcmp(n,name)){if(outcomes[i]++)error=EPROTO;known=1;break;}
  }
  if(!known)error=EPROTO;
 }
 if(errno)error=errno;
 if(closedir(d)&&!error)error=errno;
 if(binding!=1)error=EPROTO;
 for(unsigned i=0;i<c->index;i++)if(intents[i]!=1||outcomes[i]!=1)error=EPROTO;
 return error?m47_bad(error):0;
}
static int m47_open_log(struct m47_context *c){
 if(c->index==0){
  /* This mkdir is the global once claim. Existing/partial directories refuse. */
  if(mkdirat(c->app_fd,M47_LOG_DIRECTORY,0700)||fsync(c->app_fd))return -1;
 }
 c->log_fd=openat(c->app_fd,M47_LOG_DIRECTORY,O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
 if(c->log_fd<0||m47_log_directory_current(c)||flock(c->log_fd,LOCK_EX|LOCK_NB))return -1;
 if(c->index==0&&m47_new_record(c->log_fd,"approval",c->binding_bytes,c->binding_length,c->until))return -1;
 char body[M47_SMALL_LIMIT+1],digest[65];size_t n=0;
 if(m47_small_at(c->log_fd,"approval",body,sizeof(body),NULL,&n))return -1;
 m47_digest(body,n,digest);
 if(strcmp(digest,c->binding_sha)||n!=c->binding_length||memcmp(body,c->binding_bytes,n)
  ||m47_log_closed(c))return m47_bad(ESTALE);
 strcpy(c->previous_outcome_sha,"GENESIS");
 for(unsigned i=0;i<c->index;i++)if(m47_prior_pair(c,i))return -1;
 return m47_log_directory_current(c);
}

static int m47_initialize(struct m47_context *c,int argc,char **argv){
 if(argc<2)return m47_bad(EINVAL);
 int file_mode=argc==5&&!strcmp(argv[1],"--retire-one-files");
 if((!file_mode&&(argc!=6||strcmp(argv[1],"--retire-one")))||!m47_hex(argv[4],64))
  return m47_bad(EINVAL);
 uint64_t index=0,bfd=0,pfd=0;
 if(m47_uint(argv[2],&index)||index>=M47_PIN_COUNT)return m47_bad(EINVAL);
 c->index=(unsigned)index;
 if(file_mode){
  if(m47_no_caps(getuid()))return -1;
  int directory=m47_open_input_directory(argv[3],0);if(directory<0)return -1;
  c->binding_fd=openat(directory,"approval",O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
  c->probe_fd=openat(directory,"probe",O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
  int e=errno,rc=c->binding_fd<0||c->probe_fd<0;
  if(close(directory)&&!rc){rc=-1;e=errno;}
  if(rc)return m47_bad(e?e:EIO);
 }else{
  if(m47_uint(argv[3],&bfd)||bfd<3||bfd>INT_MAX
   ||m47_uint(argv[5],&pfd)||pfd<3||pfd>INT_MAX||pfd==bfd)return m47_bad(EINVAL);
  c->binding_fd=(int)bfd;c->probe_fd=(int)pfd;
 }
 strcpy(c->binding_sha,argv[4]);
 uint64_t now=m47_ns(CLOCK_MONOTONIC);if(!now)return -1;c->until=now+M47_COMMAND_NS;
 if(m47_no_caps(getuid()))return -1;
 struct stat input,output;
 if(fstat(STDIN_FILENO,&input)||fstat(STDOUT_FILENO,&output)
  ||(!S_ISFIFO(input.st_mode)&&!S_ISSOCK(input.st_mode))
  ||(!S_ISFIFO(output.st_mode)&&!S_ISSOCK(output.st_mode)))return m47_bad(EPERM);
 /* Prevent a stalled control channel from holding a lease past the old bound. */
 int flags=fcntl(STDIN_FILENO,F_GETFL);
 if(flags<0||fcntl(STDIN_FILENO,F_SETFL,flags|O_NONBLOCK)<0)return -1;
 flags=fcntl(STDOUT_FILENO,F_GETFL);
 if(flags<0||fcntl(STDOUT_FILENO,F_SETFL,flags|O_NONBLOCK)<0)return -1;
 if((fcntl(c->binding_fd,F_GETFL)&O_ACCMODE)!=O_RDONLY
  ||(fcntl(c->probe_fd,F_GETFL)&O_ACCMODE)!=O_RDONLY)return m47_bad(EPERM);
 if(m47_read_small_fd(c->binding_fd,c->binding_bytes,sizeof(c->binding_bytes),
       getuid(),1,&c->binding_identity,&c->binding_length))return -1;
 char digest[65];m47_digest(c->binding_bytes,c->binding_length,digest);
 if(strcmp(digest,c->binding_sha)||m47_parse_binding(c)||m47_no_caps((uid_t)c->b.uid)
  ||m47_parse_probe(c)||(file_mode&&strcmp(c->b.app_files,argv[3])))return m47_bad(EPERM);
 c->app_fd=m47_open_app_files(c->b.app_files,(uid_t)c->b.uid);
 if(c->app_fd<0)return -1;
 /* /proc/self/exe is the sole intentional procfs magic link. No input path
  * or model symlink is followed; the bytes must match the approved binary. */
 int self=open("/proc/self/exe",O_RDONLY|O_CLOEXEC);
 if(self<0)return -1;
 int rc=m47_hash_aux_fd(self,c->b.self_bytes,8*1024*1024,digest,NULL,c->until);
 int saved=errno;if(close(self)&&!rc){rc=-1;saved=errno;}
 if(rc||strcmp(digest,c->b.self_sha))return m47_bad(rc?saved:ESTALE);
 c->apk_fd=m47_open_absolute(c->b.apk_path,O_RDONLY);
 if(c->apk_fd<0||m47_hash_aux_fd(c->apk_fd,c->b.apk_bytes,128*1024*1024,
      digest,&c->apk_identity,c->until)||strcmp(digest,c->b.apk_sha))return m47_bad(ESTALE);
 int model=openat(c->app_fd,"model",O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
 if(model<0)return -1;
 c->runtime_fd=openat(model,"runtime-config.json",O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
 saved=errno;if(close(model)&&c->runtime_fd>=0)return -1;
 if(c->runtime_fd<0)return m47_bad(saved);
 if(m47_hash_aux_fd(c->runtime_fd,c->b.runtime_bytes,M47_SMALL_LIMIT,
       digest,&c->runtime_identity,c->until)||strcmp(digest,c->b.runtime_sha)
  ||c->runtime_identity.st_uid!=c->b.uid||(c->runtime_identity.st_mode&07777)!=0600
  ||m47_require_bound_authority(c,"admission",c->index)
  ||m47_open_log(c))return -1;
 return 0;
}
static int m47_close_owned(struct m47_context *c){
 int error=0;
 int *fds[]={&c->runtime_fd,&c->apk_fd,&c->probe_fd,&c->binding_fd,&c->log_fd,&c->app_fd};
 for(unsigned i=0;i<sizeof(fds)/sizeof(fds[0]);i++){
  if(*fds[i]>=0&&close(*fds[i])&&!error)error=errno?errno:EIO;
  *fds[i]=-1;
 }
 return error?m47_bad(error):0;
}
int main(int argc,char **argv){
 struct m47_context c;memset(&c,0,sizeof(c));
 c.binding_fd=c.probe_fd=c.app_fd=c.log_fd=c.apk_fd=c.runtime_fd=-1;
 umask(0077);
 if(m47_initialize(&c,argc,argv)){
  int saved=errno?errno:EPROTO;
  (void)m47_close_owned(&c);
  fprintf(stderr,"M47_REFUSED_BEFORE_MEMBER index=%u errno=%d; no automatic retry\n",c.index,saved);
  return 10;
 }
 struct m47_outcome outcome;
 enum m47_result result=m47_retire_one(&c,c.app_fd,c.index,&c.fresh,&outcome);
 int close_error=m47_close_owned(&c);
 if(close_error&&result==M47_REMOVED_AND_RECORDED)result=M47_UNCERTAIN_AFTER_ATTEMPT;
 char text[1024];
 int n=snprintf(text,sizeof(text),
  "HEPTA-M47-MEMBER-RESULT-1\noperation=%s\nbinding_sha256=%s\nindex=%u\n"
  "logical_bytes=%" PRIu64 "\nresult=%d\nintent_durable=%d\nunlink_attempted=%d\n"
  "unlink_returned=%d\nlease_closed=%d\nsignal_count=%d\nerror=%d\n"
  "auxiliary_close_error=%d\nall43_atomic=0\n\n",
  c.b.operation,c.binding_sha,c.index,M47_PINS[c.index].bytes,(int)result,
  outcome.intent_durable,outcome.unlink_attempted,outcome.unlink_returned,
  outcome.lease_closed,outcome.signal_count,outcome.error_number,close_error?1:0);
 if(n<=0||(size_t)n>=sizeof(text)||m47_guard_write(text,(size_t)n,c.until))
  return outcome.unlink_attempted?20:10;
 return (int)result;
}
