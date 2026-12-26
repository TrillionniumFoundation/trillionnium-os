#define _GNU_SOURCE 1
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <errno.h>
#include <limits.h>
#include <fcntl.h>
#include <unistd.h>
#include <time.h>
#include <sys/stat.h>
#include <sys/syscall.h>
#include <linux/fs.h>
#include "guard-io.h"
#include "sha256-dispatch.h"
#include PRIVATE_IO
int __real_fstat(int,struct stat *);
uid_t __real_getuid(void);
static int checks,errors,cases,comma,armed,seen,fired,mutation,wrong_owner;
static char root[PATH_MAX],hook_path[PATH_MAX];
static struct stat before_stat,after_stat;
static void ck(bool v,const char *s){++checks;if(!v){++errors;fprintf(stderr,"FAIL %s\n",s);}}
static void die(const char *s){perror(s);exit(90);}
static void path(char *o,const char *a,const char *b){int n=snprintf(o,PATH_MAX,"%s/%s",a,b);if(n<0||n>=PATH_MAX)die("path");}
static void file(const char *p,const char *s){int f=open(p,O_CREAT|O_EXCL|O_WRONLY|O_CLOEXEC,0600);if(f<0||write(f,s,strlen(s))!=(ssize_t)strlen(s)||close(f))die("file");}
static void dir(char *p,const char *s){path(p,root,s);if(mkdir(p,0700))die("mkdir");}
uid_t __wrap_getuid(void){return __real_getuid()+(wrong_owner?1:0);}
static void mutate(void){
 char p[PATH_MAX],q[PATH_MAX];struct timespec ns={0,2000000};nanosleep(&ns,0);
 if(mutation==1){path(p,hook_path,"request-02");if(mkdir(p,0700))die("child");}
 else if(mutation==2){if(chmod(hook_path,0700))die("chmod");}
 else if(mutation==3){path(p,hook_path,"input");file(p,"body");}
 else if(mutation==4||mutation==7){
  int n=snprintf(p,sizeof(p),"%s-old",hook_path);if(n<0||n>=(int)sizeof(p)||rename(hook_path,p))die("rename");
  if(mutation==4){if(mkdir(hook_path,0700))die("replace");}
  else{path(q,root,"link-target");if(mkdir(q,0700)||symlink(q,hook_path))die("link");}
 }else if(mutation==5){if(chmod(hook_path,0755))die("public mode");}
 else if(mutation==6){if(chmod(hook_path,02700))die("special mode");}
 else if(mutation==8){if(rmdir(hook_path))die("remove");}
 else die("mutation");
 memset(&after_stat,0,sizeof(after_stat));(void)lstat(hook_path,&after_stat);
}
int __wrap_fstat(int fd,struct stat *s){
 int r=__real_fstat(fd,s);
 if(r==0&&armed){char proc[64],p[PATH_MAX];snprintf(proc,sizeof(proc),"/proc/self/fd/%d",fd);ssize_t n=readlink(proc,p,sizeof(p)-1);
  if(n>0){p[n]=0;if(!strcmp(p,hook_path)&&++seen==2){before_stat=*s;armed=0;fired=1;mutate();}}}
 return r;
}
static void report(const char *s,int e){if(comma)printf(",");comma=1;printf("{\"name\":\"%s\",\"passed\":%s}",s,errors==e?"true":"false");++cases;}
static void boundary(const char *name,int kind){
 int e=errors;char p[PATH_MAX];struct stat s;bool benign=kind<=3;dir(p,name);ck(private_directory_stat(p,&s),"initial");
 strcpy(hook_path,p);mutation=kind;seen=fired=0;armed=1;bool v=private_directory_stat(p,&s);armed=0;
 ck(fired==1&&seen==2,"real mutation after held fstat before named stat");ck(v==(benign&&CANDIDATE),"expected production result");
 if(benign){
  ck(before_stat.st_dev==after_stat.st_dev&&before_stat.st_ino==after_stat.st_ino,"same device inode");
  ck(before_stat.st_mode==after_stat.st_mode&&before_stat.st_uid==after_stat.st_uid&&before_stat.st_gid==after_stat.st_gid,"same mode uid gid");
  ck(before_stat.st_nlink!=after_stat.st_nlink||before_stat.st_size!=after_stat.st_size||before_stat.st_mtim.tv_sec!=after_stat.st_mtim.tv_sec||before_stat.st_mtim.tv_nsec!=after_stat.st_mtim.tv_nsec||before_stat.st_ctim.tv_sec!=after_stat.st_ctim.tv_sec||before_stat.st_ctim.tv_nsec!=after_stat.st_ctim.tv_nsec,"real metadata changed");
  ck(private_directory_stat(p,&s),"subsequent nonoverlapping check accepts even baseline");
  if(kind==1)ck(after_stat.st_nlink==before_stat.st_nlink+1,"child increments links");
 }report(name,e);
}
static void basic(void){
 int e;char p[PATH_MAX],q[PATH_MAX],r[PATH_MAX];struct stat s;dir(p,"plain");
 e=errors;ck(private_directory_stat(p,&s),"0700 directory");report("private_directory",e);
 e=errors;if(chmod(p,0755))die("chmod");ck(!private_directory_stat(p,&s),"insecure initial mode");if(chmod(p,0700))die("chmod");report("insecure_directory_mode",e);
 e=errors;wrong_owner=1;ck(!private_directory_stat(p,&s),"wrong current uid port");wrong_owner=0;report("owner_uid_port_rejection",e);
 e=errors;path(q,root,"directory-link");if(symlink(p,q))die("symlink");ck(!private_directory_stat(q,&s),"final symlink");report("final_symlink",e);
 e=errors;path(r,p,"leaf");if(mkdir(r,0700))die("leaf");path(r,q,"leaf");ck(!private_directory_stat(r,&s),"ancestor symlink");report("ancestor_symlink",e);
 e=errors;path(q,p,".");ck(!private_directory_stat(q,&s),"dot");report("noncanonical_dot",e);
 e=errors;path(q,root,"plain/../plain");ck(!private_directory_stat(q,&s),"dotdot");report("noncanonical_parent",e);
 e=errors;path(q,root,"regular");file(q,"body");ck(!private_directory_stat(q,&s),"file directory");report("not_directory",e);
}
static void identity(void){
 int e=errors;char p[PATH_MAX];struct stat a,b;dir(p,"identity");if(stat(p,&a))die("stat");
#define NEG(F) do{b=a;b.F+=1;ck(!IDENTITY_COMPARE(&a,&b),"changed " #F);}while(0)
 NEG(st_dev);NEG(st_ino);NEG(st_uid);NEG(st_gid);NEG(st_mode);
 b=a;b.st_mode=(b.st_mode&~S_IFMT)|S_IFREG;ck(!IDENTITY_COMPARE(&a,&b),"changed type");
#undef NEG
 report("six_authored_security_stat_controls",e);
}
static void held_file(const char *name,int kind){
 int e=errors;char p[PATH_MAX],q[PATH_MAX];path(p,root,name);file(p,"original");
 Input in={0};in.fd=-1;ck(read_input(&in,p,100,true),"original file");ck(input_unchanged(&in),"file held");
 struct timespec ns={0,2000000};nanosleep(&ns,0);
 if(kind==1){int fd=open(p,O_WRONLY);if(fd<0||write(fd,"changed!",8)!=8||close(fd))die("modify");}
 else if(kind==2){if(chmod(p,0600))die("file chmod");}
 else{int n=snprintf(q,sizeof(q),"%s-other",p);if(n<0||n>=(int)sizeof(q))die("path");
  if(kind==3){if(link(p,q))die("hardlink");}else{if(rename(p,q))die("replace file");file(p,"original");}}
 ck(!input_unchanged(&in),"file complete identity remains strict");input_free(&in);report(name,e);
}
static void reject_files(void){
 char p[PATH_MAX],q[PATH_MAX];Input in;int e;
 e=errors;path(p,root,"public-file");file(p,"body");chmod(p,0644);memset(&in,0,sizeof(in));in.fd=-1;ck(!read_input(&in,p,100,true),"public file");input_free(&in);report("file_mode",e);
 e=errors;path(p,root,"hard-file");path(q,root,"hard-file-link");file(p,"body");if(link(p,q))die("link");memset(&in,0,sizeof(in));in.fd=-1;ck(!read_input(&in,p,100,true),"linked file");input_free(&in);report("file_hardlink",e);
 e=errors;path(q,root,"file-symlink");if(symlink(p,q))die("symlink");memset(&in,0,sizeof(in));in.fd=-1;ck(!read_input(&in,q,100,true),"symlink file");input_free(&in);report("file_symlink",e);
}
int main(int argc,char **argv){
 if(argc!=2||strlen(argv[1])>=sizeof(root))return 91;strcpy(root,argv[1]);printf("{\"candidate\":%s,\"cases_detail\":[",CANDIDATE?"true":"false");
 basic();boundary("second_request_child_creation",1);boundary("same_value_chmod",2);boundary("new_input_in_directory",3);
 boundary("inode_replacement",4);boundary("mode_change",5);boundary("special_mode_change",6);boundary("symlink_replacement",7);boundary("directory_removed",8);
 identity();held_file("held_content_changed",1);held_file("held_file_noop_chmod",2);held_file("held_hardlink_added",3);held_file("held_inode_replaced",4);reject_files();
 printf("],\"cases\":%d,\"checks\":%d,\"failures\":%d,\"passed\":%s}\n",cases,checks,errors,errors?"false":"true");return errors?1:0;
}
