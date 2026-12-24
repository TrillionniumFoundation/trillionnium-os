#ifndef HEPTA_M47_IO_H
#define HEPTA_M47_IO_H
#define _GNU_SOURCE 1
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <inttypes.h>
#include <limits.h>
#include <poll.h>
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/file.h>
#include <sys/prctl.h>
#include <sys/random.h>
#include <sys/stat.h>
#include <sys/statfs.h>
#include <sys/types.h>
#include <sys/utsname.h>
#include <time.h>
#include <unistd.h>
#include "sha256-dispatch.h"

#define M47_SMALL_LIMIT 65536u
#define M47_STAT_FIELDS 11u
struct m47_stat_record { uint64_t v[M47_STAT_FIELDS]; };
static int m47_bad(int e) { errno=e?e:EPROTO; return -1; }
static uint64_t m47_ns(clockid_t kind) {
    struct timespec t;
    if(clock_gettime(kind,&t)||t.tv_sec<0||t.tv_nsec<0||t.tv_nsec>=1000000000L)
        return 0;
    if((uint64_t)t.tv_sec>UINT64_MAX/UINT64_C(1000000000))return 0;
    return (uint64_t)t.tv_sec*UINT64_C(1000000000)+(uint64_t)t.tv_nsec;
}
static int m47_hex(const char *s,size_t n) {
    if(!s||strlen(s)!=n)return 0;
    int nonzero=0;
    for(size_t i=0;i<n;i++){
        if(!((s[i]>='0'&&s[i]<='9')||(s[i]>='a'&&s[i]<='f')))return 0;
        if(s[i]!='0')nonzero=1;
    }
    return nonzero;
}
static int m47_uint(const char *s,uint64_t *out) {
    if(!s||!*s||(*s=='0'&&s[1]))return m47_bad(EINVAL);
    for(const char *p=s;*p;p++)if(*p<'0'||*p>'9')return m47_bad(EINVAL);
    errno=0;char *end=NULL;unsigned long long n=strtoull(s,&end,10);
    if(errno||!end||*end)return m47_bad(EOVERFLOW);
    *out=(uint64_t)n;return 0;
}
static int m47_clean_ascii(const char *s,size_t max) {
    size_t n=s?strlen(s):0;
    if(!n||n>=max)return 0;
    for(size_t i=0;i<n;i++)if((unsigned char)s[i]<33||(unsigned char)s[i]>126)return 0;
    return 1;
}
static void m47_digest(const void *p,size_t n,char out[65]) {
    Sha256 h;sha_init(&h);sha_update(&h,p,n);sha_finish(&h,out);
}
static int m47_stat_get(const struct stat *s,struct m47_stat_record *r) {
    if(s->st_size<0||s->st_mtim.tv_sec<0||s->st_ctim.tv_sec<0
        ||s->st_mtim.tv_nsec<0||s->st_mtim.tv_nsec>=1000000000L
        ||s->st_ctim.tv_nsec<0||s->st_ctim.tv_nsec>=1000000000L)return m47_bad(ESTALE);
    uint64_t v[M47_STAT_FIELDS]={(uint64_t)s->st_dev,(uint64_t)s->st_ino,
        (uint64_t)s->st_mode,(uint64_t)s->st_uid,(uint64_t)s->st_gid,
        (uint64_t)s->st_nlink,(uint64_t)s->st_size,
        (uint64_t)s->st_mtim.tv_sec,(uint64_t)s->st_mtim.tv_nsec,
        (uint64_t)s->st_ctim.tv_sec,(uint64_t)s->st_ctim.tv_nsec};
    memcpy(r->v,v,sizeof(v));return 0;
}
static int m47_stat_equal(const struct stat *s,const struct m47_stat_record *r) {
    struct m47_stat_record now;
    return !m47_stat_get(s,&now)&&!memcmp(now.v,r->v,sizeof(now.v));
}
static int m47_stat_same(const struct stat *a,const struct stat *b) {
    struct m47_stat_record x,y;
    return !m47_stat_get(a,&x)&&!m47_stat_get(b,&y)&&!memcmp(x.v,y.v,sizeof(x.v));
}
static int m47_dir_equal(const struct stat *s,const struct m47_stat_record *r) {
    return S_ISDIR(s->st_mode)&&(uint64_t)s->st_dev==r->v[0]
        &&(uint64_t)s->st_ino==r->v[1]&&(uint64_t)s->st_mode==r->v[2]
        &&(uint64_t)s->st_uid==r->v[3]&&(uint64_t)s->st_gid==r->v[4];
}
static int m47_parse_stat(char *s,struct m47_stat_record *r) {
    char *p=s;
    for(unsigned i=0;i<M47_STAT_FIELDS;i++){
        char *end=strchr(p,',');
        if((i+1<M47_STAT_FIELDS&&!end)||(i+1==M47_STAT_FIELDS&&end))return m47_bad(EINVAL);
        if(end)*end=0;
        if(m47_uint(p,&r->v[i]))return -1;
        p=end?end+1:p+strlen(p);
    }
    if(!r->v[1]||r->v[8]>=1000000000||r->v[10]>=1000000000)return m47_bad(EINVAL);
    return 0;
}
static int m47_print_stat(char *b,size_t n,const struct stat *s) {
    struct m47_stat_record r;if(m47_stat_get(s,&r))return -1;
    int z=snprintf(b,n,
        "%" PRIu64 ",%" PRIu64 ",%" PRIu64 ",%" PRIu64 ",%" PRIu64
        ",%" PRIu64 ",%" PRIu64 ",%" PRIu64 ",%" PRIu64 ",%" PRIu64 ",%" PRIu64,
        r.v[0],r.v[1],r.v[2],r.v[3],r.v[4],r.v[5],r.v[6],r.v[7],r.v[8],r.v[9],r.v[10]);
    return z>0&&(size_t)z<n?z:m47_bad(EOVERFLOW);
}
static int m47_write_all(int fd,const void *b,size_t n,uint64_t until) {
    const unsigned char *p=b;
    while(n){
        uint64_t now=m47_ns(CLOCK_MONOTONIC);
        if(!now||now>=until)return m47_bad(ETIMEDOUT);
        ssize_t z=write(fd,p,n);
        if(z<=0)return m47_bad(errno?errno:EIO);
        p+=z;n-=(size_t)z;
    }
    return 0;
}
static int m47_read_small_fd(int fd,char *b,size_t cap,uid_t owner,
        int private_file,struct stat *identity,size_t *bytes) {
    struct stat before,after;
    if(cap<2||cap>M47_SMALL_LIMIT+1||fstat(fd,&before))return -1;
    if(!S_ISREG(before.st_mode)||before.st_nlink!=1||before.st_size<=0
        ||(uint64_t)before.st_size>=cap||before.st_uid!=owner
        ||(private_file&&(before.st_mode&07777)!=0600))return m47_bad(EPERM);
    size_t have=0;
    while(have<(size_t)before.st_size){
        ssize_t n=pread(fd,b+have,(size_t)before.st_size-have,(off_t)have);
        if(n<=0)return m47_bad(errno?errno:EIO);
        have+=(size_t)n;
    }
    char extra;ssize_t tail=pread(fd,&extra,1,before.st_size);
    if(tail!=0||fstat(fd,&after)||!m47_stat_same(&before,&after))return m47_bad(ESTALE);
    if(memchr(b,0,have)||memchr(b,'\r',have))return m47_bad(EILSEQ);
    b[have]=0;if(identity)*identity=before;if(bytes)*bytes=have;return 0;
}
static int m47_read_path(const char *path,char *b,size_t cap) {
    int fd=open(path,O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
    if(fd<0)return -1;
    ssize_t n=read(fd,b,cap-1);int e=errno;
    if(n<=0||(size_t)n>=cap-1){close(fd);return m47_bad(e?e:EOVERFLOW);}
    char extra;ssize_t z=read(fd,&extra,1);e=errno;
    if(z!=0||close(fd)){return m47_bad(e?e:EOVERFLOW);}
    if(memchr(b,0,(size_t)n))return m47_bad(EILSEQ);
    b[n]=0;return (int)n;
}
static int m47_read_selinux_context(char *b,size_t cap) {
    if(!b||cap<2||cap>M47_SMALL_LIMIT+1)return m47_bad(EINVAL);
    int fd=open("/proc/self/attr/current",O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
    if(fd<0)return -1;
    ssize_t n=read(fd,b,cap-1);int e=errno;
    if(n<=0||(size_t)n>=cap-1){close(fd);return m47_bad(e?e:EOVERFLOW);}
    char extra;ssize_t z=read(fd,&extra,1);e=errno;
    if(z!=0||close(fd)){return m47_bad(e?e:EOVERFLOW);}
    /* SELinux procattr may include one final NUL; no other path uses this rule. */
    if(b[n-1]==0)n--;
    if(n<=0||memchr(b,0,(size_t)n))return m47_bad(EILSEQ);
    b[n]=0;return (int)n;
}
static int m47_read_decimal_path(const char *path,uint64_t *out) {
    char b[64];int n=m47_read_path(path,b,sizeof(b));if(n<0)return -1;
    if(n&&b[n-1]=='\n')b[--n]=0;return m47_uint(b,out);
}
static int m47_component(const char *p) {
    if(!p||!*p||!strcmp(p,".")||!strcmp(p,"..")||strlen(p)>255)return 0;
    for(const char *q=p;*q;q++)
        if(!((*q>='a'&&*q<='z')||(*q>='A'&&*q<='Z')||(*q>='0'&&*q<='9')
            ||*q=='_'||*q=='-'||*q=='.'||*q=='~'||*q=='='||*q=='+'))return 0;
    return 1;
}
static int m47_open_absolute(const char *path,int leaf_flags) {
    if(!path||path[0]!='/'||strlen(path)>=PATH_MAX||path[strlen(path)-1]=='/')return m47_bad(EINVAL);
    char buf[PATH_MAX];strcpy(buf,path+1);
    int fd=open("/",O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
    if(fd<0)return -1;
    char *p=buf;
    while(*p){
        char *slash=strchr(p,'/');if(slash)*slash=0;
        if(!m47_component(p)){close(fd);return m47_bad(EINVAL);}
        int next=openat(fd,p,slash?(O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC):
            (leaf_flags|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK),0);
        int e=errno;if(close(fd)&&next>=0){e=errno;close(next);return m47_bad(e);}
        if(next<0)return m47_bad(e);
        fd=next;if(!slash)return fd;p=slash+1;
    }
    close(fd);return m47_bad(EINVAL);
}
static int m47_open_app_files(const char *path,uid_t uid) {
    if(strcmp(path,"/data/user/0/org.trillionnium.hepta.local/files")
        &&strcmp(path,"/data/data/org.trillionnium.hepta.local/files"))return m47_bad(EPERM);
    int fd=m47_open_absolute(path,O_RDONLY|O_DIRECTORY);
    if(fd<0)return -1;
    struct stat s;
    if(fstat(fd,&s)||!S_ISDIR(s.st_mode)||s.st_uid!=uid||(s.st_mode&0022)){
        int e=errno;close(fd);return m47_bad(e?e:EPERM);
    }
    return fd;
}
static int m47_no_caps(uid_t uid) {
    if(uid<10000||uid==0||getuid()!=uid||geteuid()!=uid||getgid()!=uid||getegid()!=uid)return m47_bad(EPERM);
    char b[16384];if(m47_read_path("/proc/self/status",b,sizeof(b))<0)return -1;
    const char *keys[]={"CapInh:","CapPrm:","CapEff:","CapAmb:"};
    for(unsigned i=0;i<4;i++){
        char *p=strstr(b,keys[i]);if(!p||(p!=b&&p[-1]!='\n'))return m47_bad(EPROTO);
        p+=strlen(keys[i]);while(*p=='\t'||*p==' ')p++;
        char *end=strchr(p,'\n');if(!end||end-p!=16)return m47_bad(EPROTO);
        for(char *q=p;q<end;q++)if(*q!='0')return m47_bad(EPERM);
    }
    char *u=strstr(b,"Uid:");unsigned a,c,d,e;char extra;
    if(!u||sscanf(u,"Uid:\t%u\t%u\t%u\t%u%c",&a,&c,&d,&e,&extra)!=5
        ||extra!='\n'||a!=uid||c!=uid||d!=uid||e!=uid)return m47_bad(EPERM);
    DIR *tasks=opendir("/proc/self/task");if(!tasks)return -1;
    unsigned count=0;struct dirent *de;
    errno=0;while((de=readdir(tasks)))if(strcmp(de->d_name,".")&&strcmp(de->d_name,".."))count++;
    int saved=errno;if(closedir(tasks)||saved||count!=1)return m47_bad(saved?saved:EBUSY);
    return 0;
}
static int m47_new_record(int dir,const char *name,const void *b,size_t n,uint64_t until) {
    if(!m47_component(name)||n==0||n>M47_SMALL_LIMIT)return m47_bad(EINVAL);
    int fd=openat(dir,name,O_WRONLY|O_CREAT|O_EXCL|O_NOFOLLOW|O_CLOEXEC,0600);
    if(fd<0)return -1;
    int ok=0,save=0;struct stat s;
    if(fstat(fd,&s)||!S_ISREG(s.st_mode)||s.st_uid!=geteuid()
        ||s.st_nlink!=1||(s.st_mode&07777)!=0600||s.st_size!=0
        ||m47_write_all(fd,b,n,until)||fsync(fd)||fstat(fd,&s)
        ||s.st_size!=(off_t)n){save=errno?errno:EIO;ok=-1;}
    if(close(fd)&&!ok){save=errno;ok=-1;}
    if(!ok&&fsync(dir)){save=errno;ok=-1;}
    if(ok)return m47_bad(save);return 0;
}
static int m47_small_at(int dir,const char *name,char *b,size_t cap,
        struct stat *identity,size_t *bytes) {
    if(!m47_component(name))return m47_bad(EINVAL);
    int fd=openat(dir,name,O_RDONLY|O_NOFOLLOW|O_CLOEXEC|O_NONBLOCK);
    if(fd<0)return -1;
    int rc=m47_read_small_fd(fd,b,cap,geteuid(),1,identity,bytes),save=errno;
    if(close(fd)&&!rc){rc=-1;save=errno;}
    if(rc)return m47_bad(save);return 0;
}
static int m47_key_line(char **cursor,const char *key,char *out,size_t cap) {
    char *s=*cursor,*end=s?strchr(s,'\n'):NULL;
    size_t keylen=strlen(key);
    if(!s||!end||strncmp(s,key,keylen)||s[keylen]!='='
        ||(size_t)(end-s-keylen-1)>=cap)return m47_bad(EPROTO);
    size_t n=(size_t)(end-s-keylen-1);memcpy(out,s+keylen+1,n);out[n]=0;
    *cursor=end+1;return 0;
}
static int m47_key_uint(char **cursor,const char *key,uint64_t *out) {
    char b[32];return m47_key_line(cursor,key,b,sizeof(b))||m47_uint(b,out)?-1:0;
}
static int m47_key_sha(char **cursor,const char *key,char out[65]) {
    return m47_key_line(cursor,key,out,65)||!m47_hex(out,64)?m47_bad(EPROTO):0;
}
static int m47_key_stat(char **cursor,const char *key,struct m47_stat_record *out) {
    char b[384];return m47_key_line(cursor,key,b,sizeof(b))||m47_parse_stat(b,out)?-1:0;
}
static int m47_hash_aux_fd(int fd,uint64_t expected,uint64_t maximum,char out[65],
        struct stat *identity,uint64_t until) {
    struct stat a,b;unsigned char buf[65536],extra;Sha256 h;uint64_t at=0;
    if(!expected||expected>maximum||fstat(fd,&a)||!S_ISREG(a.st_mode)
        ||a.st_nlink!=1||(uint64_t)a.st_size!=expected)return m47_bad(ESTALE);
    sha_init(&h);
    while(at<expected){
        uint64_t now=m47_ns(CLOCK_MONOTONIC);if(!now||now>=until)return m47_bad(ETIMEDOUT);
        size_t want=(size_t)(expected-at<sizeof(buf)?expected-at:sizeof(buf));
        ssize_t got=pread(fd,buf,want,(off_t)at);
        if(got<=0)return m47_bad(errno?errno:EIO);
        sha_update(&h,buf,(size_t)got);at+=(uint64_t)got;
    }
    if(pread(fd,&extra,1,(off_t)expected)!=0||fstat(fd,&b)||!m47_stat_same(&a,&b))
        return m47_bad(ESTALE);
    sha_finish(&h,out);if(identity)*identity=a;return 0;
}

static int m47_expect(char **p,const char *key,const char *value){
 char b[PATH_MAX];return m47_key_line(p,key,b,sizeof(b))||strcmp(b,value)?m47_bad(EPROTO):0;
}
static int m47_guard_write(const char *b,size_t n,uint64_t until){
 while(n){
  uint64_t now=m47_ns(CLOCK_MONOTONIC);if(!now||now>=until)return m47_bad(ETIMEDOUT);
  struct pollfd p={.fd=STDOUT_FILENO,.events=POLLOUT};
  int ms=(int)((until-now+999999)/1000000);
  int rc=poll(&p,1,ms);
  if(rc<=0)return m47_bad(rc<0?errno:ETIMEDOUT);
  if(!(p.revents&POLLOUT)||(p.revents&(POLLERR|POLLNVAL|POLLHUP)))return m47_bad(EPIPE);
  ssize_t got=write(STDOUT_FILENO,b,n);
  if(got<=0)return m47_bad(errno?errno:EIO);
  b+=got;n-=(size_t)got;
 }
 return 0;
}
static int m47_guard_read(char *b,size_t cap,uint64_t until){
 size_t used=0;
 while(used+1<cap){
  uint64_t now=m47_ns(CLOCK_MONOTONIC);if(!now||now>=until)return m47_bad(ETIMEDOUT);
  struct pollfd p={.fd=STDIN_FILENO,.events=POLLIN};
  int rc=poll(&p,1,(int)((until-now+999999)/1000000));
  if(rc<=0)return m47_bad(rc<0?errno:ETIMEDOUT);
  if(!(p.revents&POLLIN)||(p.revents&(POLLERR|POLLNVAL)))return m47_bad(EPIPE);
  ssize_t n=read(STDIN_FILENO,b+used,1);
  if(n!=1)return m47_bad(n<0?errno:EPIPE);
  if(b[used]==0||b[used]=='\r')return m47_bad(EILSEQ);
  used++;
  if(used>=2&&b[used-1]=='\n'&&b[used-2]=='\n'){b[used-1]=0;return (int)(used-1);}
 }
 return m47_bad(EOVERFLOW);
}


struct m47_root_environment {
 uint64_t enabled,grace,enforcing,sample_start_lo,sample_start_hi,sample_end_lo,sample_end_hi;
 char receipt_sha[65];
};
static int m47_root_environment_parse(char **p,struct m47_root_environment *e){
 memset(e,0,sizeof(*e));
 if(m47_key_sha(p,"root_environment_receipt_sha256",e->receipt_sha)
  ||m47_key_uint(p,"sample_started_boottime_lo_ns",&e->sample_start_lo)
  ||m47_key_uint(p,"sample_started_boottime_hi_ns",&e->sample_start_hi)
  ||m47_key_uint(p,"sample_finished_boottime_lo_ns",&e->sample_end_lo)
  ||m47_key_uint(p,"sample_finished_boottime_hi_ns",&e->sample_end_hi)
  ||m47_key_uint(p,"leases_enabled",&e->enabled)||e->enabled!=1
  ||m47_key_uint(p,"lease_break_seconds",&e->grace)||e->grace<=15
  ||m47_key_uint(p,"selinux_enforcing",&e->enforcing)||e->enforcing!=1)return m47_bad(EPROTO);
 return 0;
}
static int m47_root_environment_current(const struct m47_root_environment *e,uint64_t expected_grace){
 uint64_t now=m47_ns(CLOCK_BOOTTIME);
 return !e||!now||!e->sample_start_lo||e->sample_start_hi<=e->sample_start_lo
  ||e->sample_start_hi-e->sample_start_lo!=UINT64_C(10000000)
  ||e->sample_end_hi<=e->sample_end_lo||e->sample_end_hi-e->sample_end_lo!=UINT64_C(10000000)
  ||e->sample_start_lo>e->sample_end_lo||e->sample_start_hi>e->sample_end_hi
  ||e->sample_end_hi>now||now-e->sample_start_lo>UINT64_C(2000000000)
  ||!m47_hex(e->receipt_sha,64)||e->enabled!=1||e->enforcing!=1||e->grace<=15
  ||(expected_grace&&e->grace!=expected_grace)?m47_bad(ESTALE):0;
}

static int m47_open_input_directory(const char *app_files,int create){
 int app=m47_open_app_files(app_files,getuid());if(app<0)return -1;
 const char *name=".hepta-mini47-retirement-input-v1";
 if(create&&mkdirat(app,name,0700)&&errno!=EEXIST){int e=errno;close(app);return m47_bad(e);}
 int directory=openat(app,name,O_RDONLY|O_DIRECTORY|O_NOFOLLOW|O_CLOEXEC);
 struct stat held,named;int rc=directory<0?-1:0;
 if(!rc&&(fstat(directory,&held)||fstatat(app,name,&named,AT_SYMLINK_NOFOLLOW)
  ||!m47_stat_same(&held,&named)||!S_ISDIR(held.st_mode)
  ||held.st_uid!=getuid()||(held.st_mode&07777)!=0700))rc=m47_bad(EPERM);
 if(!rc&&create&&fsync(app))rc=-1;
 int e=errno;if(close(app)&&!rc){rc=-1;e=errno;}
 if(rc){if(directory>=0)close(directory);return m47_bad(e);}
 return directory;
}

#endif
