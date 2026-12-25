/* Disposable Android same-UID lease qualification only.
 * Never opens a Mini47 member, model directory, APK or runtime configuration.
 * The parent must use the existing held canonical phone gate; this program
 * proves only its own kernel/filesystem/UID lease behavior, never taskless idle.
 * A failed run preserves its exact disposable file. No retry or fallback.
 */
#define _GNU_SOURCE 1
#include "M47_IO.h"
#include <sys/mman.h>
#include <sys/wait.h>

static volatile sig_atomic_t probe_signals;
static void probe_sigio(int n){(void)n;if(probe_signals<1000000)probe_signals++;}
static int probe_handler(void){
    sigset_t blocked,pending;
    if(sigprocmask(SIG_SETMASK,NULL,&blocked)||sigpending(&pending)
        ||sigismember(&blocked,SIGIO)!=0||sigismember(&pending,SIGIO)!=0)return m47_bad(EBUSY);
    struct sigaction old,a;
    if(sigaction(SIGIO,NULL,&old)||(old.sa_handler!=SIG_DFL&&old.sa_handler!=SIG_IGN))return m47_bad(EBUSY);
    memset(&a,0,sizeof(a));a.sa_handler=probe_sigio;sigemptyset(&a.sa_mask);
    return sigaction(SIGIO,&a,NULL);
}
static int probe_wait_byte(int fd,unsigned char *out,uint64_t until){
    for(;;){
        uint64_t now=m47_ns(CLOCK_MONOTONIC);if(!now||now>=until)return m47_bad(ETIMEDOUT);
        uint64_t left=(until-now+999999)/1000000;
        struct pollfd p={.fd=fd,.events=POLLIN};
        int rc=poll(&p,1,(int)(left>100?100:left));
        if(rc<0){if(errno==EINTR)continue;return -1;}
        if(!rc)continue;
        if(p.revents&(POLLERR|POLLNVAL))return m47_bad(EPIPE);
        ssize_t n=read(fd,out,1);return n==1?0:m47_bad(n<0?errno:EPIPE);
    }
}
static int probe_wait_child(pid_t child,uint64_t until){
    for(;;){
        int status=0;pid_t got=waitpid(child,&status,WNOHANG);
        if(got==child)return WIFEXITED(status)&&WEXITSTATUS(status)==0?0:m47_bad(ECHILD);
        if(got<0)return -1;
        if(m47_ns(CLOCK_MONOTONIC)>=until)return m47_bad(ETIMEDOUT);
        struct timespec tick={.tv_sec=0,.tv_nsec=1000000};
        if(nanosleep(&tick,NULL)&&errno!=EINTR)return -1;
    }
}
/* Child creates a separate file description; inherited parent lease FD is closed.
 * kind 0=read, 1=write, 2=read-only mapping retaining the file after close.
 */
static int existing_reference(int directory,const char *name,int held,int kind,
        int *observed_errno,uint64_t until){
    int ready[2],release[2];
    if(pipe2(ready,O_CLOEXEC)||pipe2(release,O_CLOEXEC))return -1;
    pid_t child=fork();if(child<0)return -1;
    if(child==0){
        close(ready[0]);close(release[1]);close(held);
        int fd=openat(directory,name,(kind==1?O_WRONLY:O_RDONLY)|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
        unsigned char ok=fd>=0?'R':'E';void *mapped=MAP_FAILED;
        if(fd>=0&&kind==2){
            mapped=mmap(NULL,4096,PROT_READ,MAP_SHARED,fd,0);
            if(mapped==MAP_FAILED||close(fd))ok='E';fd=-1;
        }
        if(write(ready[1],&ok,1)!=1)_exit(21);
        unsigned char go=0;if(read(release[0],&go,1)!=1||go!='C')_exit(22);
        if(mapped!=MAP_FAILED&&munmap(mapped,4096))_exit(23);
        if(fd>=0&&close(fd))_exit(24);
        _exit(ok=='R'?0:25);
    }
    close(ready[1]);close(release[0]);
    unsigned char msg=0;int rc=probe_wait_byte(ready[0],&msg,until);
    if(!rc&&msg!='R')rc=m47_bad(EIO);
    if(!rc){
        errno=0;
        int value=fcntl(held,F_SETLEASE,kind==1?F_RDLCK:F_WRLCK);
        int e=errno;
        if(value==0){(void)fcntl(held,F_SETLEASE,F_UNLCK);rc=m47_bad(EPROTO);}
        else if(e!=EAGAIN&&e!=EWOULDBLOCK)rc=m47_bad(e?e:EPROTO);
        else *observed_errno=e;
    }
    unsigned char done='C';
    if(write(release[1],&done,1)!=1&&!rc)rc=-1;
    close(release[1]);close(ready[0]);
    if(probe_wait_child(child,until)&&!rc)rc=-1;
    return rc;
}
static int break_reference(int directory,const char *name,int held,int write_open,
        int *open_errno,int *signals,uint64_t until){
    if(probe_signals)return m47_bad(EBUSY);
    if(fcntl(held,F_SETOWN,getpid())<0||fcntl(held,F_SETLEASE,F_RDLCK)<0
        ||fcntl(held,F_GETLEASE)!=F_RDLCK||fcntl(held,F_SETLEASE,F_WRLCK)<0
        ||fcntl(held,F_GETLEASE)!=F_WRLCK)return -1;
    int out[2];if(pipe2(out,O_CLOEXEC))return -1;
    pid_t child=fork();if(child<0)return -1;
    if(child==0){
        close(out[0]);close(held);errno=0;
        int fd=openat(directory,name,(write_open?O_WRONLY:O_RDONLY)|O_NONBLOCK|O_NOFOLLOW|O_CLOEXEC);
        int e=errno;
        if(fd>=0){close(fd);e=0;}
        unsigned char b=(e==EWOULDBLOCK||e==EAGAIN)?(unsigned char)e:0;
        if(write(out[1],&b,1)!=1)_exit(31);
        _exit(b?0:32);
    }
    close(out[1]);unsigned char response=0;
    int rc=probe_wait_byte(out[0],&response,until);close(out[0]);
    if(!rc&&(response!=EAGAIN||probe_signals<=0))rc=m47_bad(EPROTO);
    *open_errno=response;*signals=(int)probe_signals;
    /* Probe-only explicitly ends the deliberately broken epoch; no model FD exists. */
    if(fcntl(held,F_SETLEASE,F_UNLCK)<0||fcntl(held,F_GETLEASE)!=F_UNLCK)rc=-1;
    if(probe_wait_child(child,until)&&!rc)rc=-1;
    return rc;
}

struct m47_probe_binding {
 char serial[128],boot[64],version_name[128],apk_path[PATH_MAX],apk_sha[65],runtime_sha[65];
 uint64_t uid,version_code;
};
static int probe_guard(const char *stage,unsigned sequence,const char *nonce,
 const char *app_files,uint64_t uid,const char *guard_sha,const char *boot,
 struct m47_root_environment *env,struct m47_probe_binding *identity,uint64_t until){
 unsigned char random[16];if(getrandom(random,sizeof(random),0)!=(ssize_t)sizeof(random))return -1;
 char challenge[33],request[2048],response[8192],number[32];
 for(unsigned i=0;i<16;i++)snprintf(challenge+i*2,3,"%02x",random[i]);
 uint64_t sent=m47_ns(CLOCK_MONOTONIC);if(!sent||sent>=until)return m47_bad(ETIMEDOUT);
 int n=snprintf(request,sizeof(request),
  "HEPTA-M47-PROBE-GUARD-REQUEST-2\nnonce=%s\nsequence=%u\nchallenge=%s\nstage=%s\n"
  "native_pid=%ld\nremaining_ns=%" PRIu64 "\nuid=%" PRIu64 "\napp_files=%s\nguard_source_sha256=%s\n\n",
  nonce,sequence,challenge,stage,(long)getpid(),until-sent,uid,app_files,guard_sha);
 if(n<=0||(size_t)n>=sizeof(request)||m47_guard_write(request,(size_t)n,until))return -1;
 if(m47_guard_read(response,sizeof(response),until)<0)return -1;
 char *p=response;const char *head="HEPTA-M47-PROBE-GUARD-OBSERVATION-2\n";
 if(strncmp(p,head,strlen(head)))return m47_bad(EPROTO);p+=strlen(head);
 snprintf(number,sizeof(number),"%u",sequence);
 struct m47_probe_binding now;memset(&now,0,sizeof(now));char digest[65];
 if(m47_expect(&p,"nonce",nonce)||m47_expect(&p,"sequence",number)
  ||m47_expect(&p,"challenge",challenge)||m47_expect(&p,"stage",stage)
  ||m47_expect(&p,"guard_source_sha256",guard_sha)
  ||m47_root_environment_parse(&p,env)
  ||m47_key_sha(&p,"original_guard_receipt_sha256",digest)
  ||m47_key_sha(&p,"held_canonical_lock_receipt_sha256",digest)
  ||m47_key_line(&p,"serial",now.serial,sizeof(now.serial))||!m47_clean_ascii(now.serial,sizeof(now.serial))
  ||m47_key_line(&p,"phone_boot",now.boot,sizeof(now.boot))||strcmp(now.boot,boot)
  ||m47_key_uint(&p,"uid",&now.uid)||now.uid!=uid
  ||m47_key_uint(&p,"version_code",&now.version_code)||!now.version_code
  ||m47_key_line(&p,"version_name",now.version_name,sizeof(now.version_name))
  ||!m47_clean_ascii(now.version_name,sizeof(now.version_name))
  ||m47_key_line(&p,"apk_path",now.apk_path,sizeof(now.apk_path))
  ||strncmp(now.apk_path,"/data/app/",10)||!strstr(now.apk_path,"/org.trillionnium.hepta.local-")
  ||strlen(now.apk_path)<9||strcmp(now.apk_path+strlen(now.apk_path)-9,"/base.apk")
  ||m47_key_sha(&p,"apk_sha256",now.apk_sha)||m47_key_sha(&p,"runtime_sha256",now.runtime_sha)
  ||*p||m47_root_environment_current(env,0)||m47_no_caps((uid_t)uid))return m47_bad(EPROTO);
 if(sequence==1)*identity=now;
 else if(sequence!=2||memcmp(identity,&now,sizeof(now)))return m47_bad(ESTALE);
 return 0;
}
static int stage_input(int argc,char **argv){
 if(argc!=6||strcmp(argv[1],"--stage-input")||!m47_hex(argv[4],64))return 2;
 const char *head=!strcmp(argv[3],"approval")?"HEPTA-M47-APPROVAL-1\n":
   !strcmp(argv[3],"probe")?"HEPTA-M47-LEASE-PROBE-2\n":NULL;
 uint64_t size=0;if(!head||m47_uint(argv[5],&size)||!size||size>M47_SMALL_LIMIT
  ||m47_no_caps(getuid()))return 10;
 uint64_t now=m47_ns(CLOCK_MONOTONIC),until=now+UINT64_C(15000000000);
 if(!now)return 10;
 struct stat channel;if(fstat(STDIN_FILENO,&channel)
  ||(!S_ISFIFO(channel.st_mode)&&!S_ISSOCK(channel.st_mode)))return 10;
 int flags=fcntl(STDIN_FILENO,F_GETFL);
 if(flags<0||fcntl(STDIN_FILENO,F_SETFL,flags|O_NONBLOCK)<0)return 10;
 char bytes[M47_SMALL_LIMIT+1],digest[65];size_t have=0;
 while(have<(size_t)size){
  unsigned char value=0;if(probe_wait_byte(STDIN_FILENO,&value,until))return 10;
  bytes[have++]=(char)value;
 }
 /* Exact EOF is required; an additional byte or stalled writer refuses. */
 unsigned char extra=0;
 if(probe_wait_byte(STDIN_FILENO,&extra,until)==0||errno!=EPIPE)return 10;
 if(memchr(bytes,0,have)||memchr(bytes,'\r',have)||have<strlen(head)
  ||memcmp(bytes,head,strlen(head))||bytes[have-1]!='\n')return 10;
 m47_digest(bytes,have,digest);if(strcmp(digest,argv[4]))return 10;
 int directory=m47_open_input_directory(argv[2],1);if(directory<0)return 10;
 int rc=m47_new_record(directory,argv[3],bytes,have,until),saved=errno;
 if(close(directory)&&!rc){rc=-1;saved=errno;}
 if(rc){errno=saved;return 10;}
 printf("HEPTA-M47-INPUT-STAGED-1\nname=%s\nbytes=%" PRIu64 "\nsha256=%s\n",argv[3],size,digest);
 return 0;
}

int main(int argc,char **argv){
    if(argc>1&&!strcmp(argv[1],"--stage-input"))return stage_input(argc,argv);
    if(argc!=6||strcmp(argv[1],"--probe")||!m47_hex(argv[4],32)||!m47_hex(argv[5],64)){
        fprintf(stderr,"usage: mini47_lease_probe --probe CANONICAL_APP_FILES EXPECTED_UID NONCE32 GUARD_SOURCE_SHA256\n");return 2;
    }
    struct stat input,output;
    if(fstat(STDIN_FILENO,&input)||fstat(STDOUT_FILENO,&output)
        ||(!S_ISFIFO(input.st_mode)&&!S_ISSOCK(input.st_mode))
        ||(!S_ISFIFO(output.st_mode)&&!S_ISSOCK(output.st_mode)))return 10;
    for(int fd=STDIN_FILENO;fd<=STDOUT_FILENO;fd++){
        int flags=fcntl(fd,F_GETFL);
        if(flags<0||fcntl(fd,F_SETFL,flags|O_NONBLOCK)<0)return 10;
    }
    uint64_t u=0;if(m47_uint(argv[3],&u)||u>UINT32_MAX||m47_no_caps((uid_t)u))return 10;
    uint64_t start=m47_ns(CLOCK_MONOTONIC),until=start+UINT64_C(15000000000);
    if(!start||probe_handler())return 10;
    uint64_t enabled=0,grace=0,enforcing=0;
    char boot[64],context[256];struct utsname kernel;struct statfs fs;
    if(m47_read_path("/proc/sys/kernel/random/boot_id",boot,sizeof(boot))<0
        ||m47_read_selinux_context(context,sizeof(context))<0
        ||uname(&kernel)||strcmp(kernel.machine,"aarch64"))return 10;
    size_t z=strlen(boot);if(z&&boot[z-1]=='\n')boot[z-1]=0;
    z=strlen(context);if(z&&context[z-1]=='\n')context[z-1]=0;
    if(!m47_clean_ascii(boot,sizeof(boot))||!m47_clean_ascii(context,sizeof(context)))return 10;
    struct m47_root_environment environment_before,environment_after;
    struct m47_probe_binding identity;memset(&identity,0,sizeof(identity));
    memset(&environment_after,0,sizeof(environment_after));
    if(probe_guard("probe_before",1,argv[4],argv[2],u,argv[5],boot,
        &environment_before,&identity,until))return 10;
    enabled=environment_before.enabled;grace=environment_before.grace;enforcing=environment_before.enforcing;
    int directory=m47_open_app_files(argv[2],(uid_t)u);if(directory<0)return 10;
    struct stat directory_before;
    if(fstat(directory,&directory_before)||fstatfs(directory,&fs)){close(directory);return 10;}
    char name[96];snprintf(name,sizeof(name),".hepta-m47-lease-probe-%s",argv[4]);
    int created=openat(directory,name,O_RDWR|O_CREAT|O_EXCL|O_NOFOLLOW|O_CLOEXEC,0600);
    if(created<0){close(directory);return 10;}
    unsigned char bytes[4096];for(unsigned i=0;i<sizeof(bytes);i++)bytes[i]=(unsigned char)(i%251);
    int err=0,held=-1;struct stat original,final;
    int reader_conflict=0,writer_conflict=0,mapped_conflict=0;
    int read_break=0,read_signals=0,write_break=0,write_signals=0;
    if(m47_write_all(created,bytes,sizeof(bytes),until)||fsync(created)||fstat(created,&original)
        ||!S_ISREG(original.st_mode)||original.st_uid!=u||original.st_nlink!=1
        ||(original.st_mode&07777)!=0600||original.st_size!=4096){err=errno?errno:EPROTO;goto finish;}
    if(close(created)){created=-1;err=errno;goto finish;}created=-1;
    held=openat(directory,name,O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
    if(held<0||fstat(held,&final)||!m47_stat_same(&original,&final)){err=errno?errno:ESTALE;goto finish;}
    if(existing_reference(directory,name,held,0,&reader_conflict,until)
        ||existing_reference(directory,name,held,1,&writer_conflict,until)
        ||existing_reference(directory,name,held,2,&mapped_conflict,until)){
        err=errno?errno:EPROTO;goto finish;
    }
    if(break_reference(directory,name,held,0,&read_break,&read_signals,until)){
        err=errno?errno:EPROTO;goto finish;
    }
    /* A new disposable FD/epoch only. Production break_count is never reset. */
    if(close(held)){held=-1;err=errno;goto finish;}held=-1;
    sigset_t pending;if(sigpending(&pending)||sigismember(&pending,SIGIO)!=0){err=EBUSY;goto finish;}
    probe_signals=0;
    held=openat(directory,name,O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
    if(held<0||fstat(held,&final)||!m47_stat_same(&original,&final)
        ||break_reference(directory,name,held,1,&write_break,&write_signals,until)){
        err=errno?errno:EPROTO;goto finish;
    }
    if(fstat(held,&final)||!m47_stat_same(&original,&final)
        ||fstatat(directory,name,&final,AT_SYMLINK_NOFOLLOW)||!m47_stat_same(&original,&final)
        ||m47_ns(CLOCK_MONOTONIC)>=until){err=errno?errno:ESTALE;goto finish;}
finish:
    if(held>=0){(void)fcntl(held,F_SETLEASE,F_UNLCK);if(close(held)&&!err)err=errno;}
    if(created>=0&&close(created)&&!err)err=errno;
    /* Only the original disposable leaf is removed, only after all observations pass. */
    int removed=0;
    if(!err){
        if(fstatat(directory,name,&final,AT_SYMLINK_NOFOLLOW)||!m47_stat_same(&original,&final)
            ||unlinkat(directory,name,0)||fsync(directory))err=errno?errno:ESTALE;
        else {errno=0;if(fstatat(directory,name,&final,AT_SYMLINK_NOFOLLOW)==0||errno!=ENOENT)err=ESTALE;else removed=1;}
    }
    if(close(directory)&&!err)err=errno;
    if(!err&&(probe_guard("probe_after",2,argv[4],argv[2],u,argv[5],boot,
         &environment_after,&identity,until)
         ||environment_after.grace!=grace||m47_ns(CLOCK_MONOTONIC)>=until))err=errno?errno:ESTALE;
    char directory_record[384];
    if(m47_print_stat(directory_record,sizeof(directory_record),&directory_before)<0)return 20;
    printf("HEPTA-M47-LEASE-PROBE-2\nguard_source_sha256=%s\n"
        "environment_before_receipt_sha256=%s\nenvironment_after_receipt_sha256=%s\n"
        "serial=%s\nversion_code=%" PRIu64 "\nversion_name=%s\napk_path=%s\napk_sha256=%s\nruntime_sha256=%s\n",
        argv[5],environment_before.receipt_sha,environment_after.receipt_sha,
        identity.serial,identity.version_code,identity.version_name,identity.apk_path,identity.apk_sha,identity.runtime_sha);
    printf("uid=%" PRIu64 "\nnonce=%s\napp_files=%s\napp_files_stat=%s\nboot=%s\nkernel=%s\nmachine=%s\nselinux=%s\n"
        "enforcing=%" PRIu64 "\nleases_enabled=%" PRIu64 "\nlease_break_seconds=%" PRIu64 "\n"
        "filesystem_type=%" PRIu64 "\nreader_conflict_errno=%d\nwriter_conflict_errno=%d\nmapping_conflict_errno=%d\n"
        "new_reader_errno=%d\nnew_reader_sigio=%d\nnew_writer_errno=%d\nnew_writer_sigio=%d\n"
        "disposable_removed=%d\nerror=%d\n",
        u,argv[4],argv[2],directory_record,boot,kernel.release,kernel.machine,context,enforcing,enabled,grace,
        (uint64_t)fs.f_type,reader_conflict,writer_conflict,mapped_conflict,
        read_break,read_signals,write_break,write_signals,removed,err);
    return err?20:0;
}
