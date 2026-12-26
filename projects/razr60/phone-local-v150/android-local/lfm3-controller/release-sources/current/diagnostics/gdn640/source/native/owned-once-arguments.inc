/* Explicit one-shot diagnostic ownership. No warm protocol or General task.
 * Uses the actual request id and current canonical private runs directory.
 * The existing six-field generation entry remains the signal authority. */
#ifndef HEPTA_OWNED_ONCE_ARGUMENTS_H
#define HEPTA_OWNED_ONCE_ARGUMENTS_H
#include <stdbool.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/stat.h>
#include <fcntl.h>
typedef struct {
    bool enabled;
    char directory[PATH_MAX];
    char request_id[33];
    char result_file[PATH_MAX];
    char text_file[PATH_MAX];
} HeptaOwnedOnce;
static bool hepta_once_id(const char *s) {
    if(!s||strlen(s)!=32)return false;
    for(unsigned i=0;i<32;i++)if(!((s[i]>='0'&&s[i]<='9')||(s[i]>='a'&&s[i]<='f')))return false;
    return true;
}
static bool hepta_once_path_text(const char *path) {
    if(!path||path[0]!='/')return false;
    size_t n=strnlen(path,PATH_MAX);
    if(n<2||n>=PATH_MAX)return false;
    const char *part=path+1;
    for(const char *p=part;;++p){
        if(*p!='/'&&*p)continue;
        size_t size=(size_t)(p-part);
        if(!size||(size==1&&part[0]=='.')
                ||(size==2&&part[0]=='.'&&part[1]=='.'))return false;
        if(!*p)return true;
        part=p+1;
    }
}
static bool hepta_once_same_directory(const struct stat *a,const struct stat *b) {
    return S_ISDIR(a->st_mode)&&S_ISDIR(b->st_mode)
        &&a->st_dev==b->st_dev&&a->st_ino==b->st_ino
        &&a->st_uid==b->st_uid&&a->st_gid==b->st_gid&&a->st_mode==b->st_mode;
}
/* Android's context path and getcwd may use different parent aliases.
 * Resolve the supplied output parent and require this same held run directory.
 * Never carry an alias into the existing per-component O_NOFOLLOW publisher. */
static bool hepta_once_output(const char *supplied,const char *name,
        const char *directory,const struct stat *held,char normalized[PATH_MAX]) {
    if(!hepta_once_path_text(supplied))return false;
    const char *last=strrchr(supplied,'/');
    if(!last||last==supplied||strcmp(last+1,name))return false;
    size_t n=(size_t)(last-supplied);char parent[PATH_MAX],canonical[PATH_MAX];
    memcpy(parent,supplied,n);parent[n]=0;
    struct stat before,after,resolved;
    if(lstat(parent,&before)!=0||!hepta_once_same_directory(held,&before)
            ||!realpath(parent,canonical)||strcmp(canonical,directory)
            ||lstat(canonical,&resolved)!=0||!hepta_once_same_directory(held,&resolved)
            ||lstat(parent,&after)!=0||!hepta_once_same_directory(&before,&after))return false;
    int count=snprintf(normalized,PATH_MAX,"%s/%s",directory,name);
    return count>0&&count<PATH_MAX;
}
static bool hepta_take_owned_once_arguments(int *argc,char **argv,bool warm,HeptaOwnedOnce *out) {
    if(!argc||!argv||!out||*argc<1)return false;
    memset(out,0,sizeof(*out));
    int marker=-1;
    for(int i=1;i<*argc;i++){
        if(!argv[i])return false;
        if(!strcmp(argv[i],"--hepta-owned-once-v1")){
            if(marker>=0)return false;
            marker=i;
        }
    }
    if(marker<0)return true; /* Historical no-scope and warm callers are unchanged. */
    if(warm||*argc>128)return false;
    const char *request=NULL,*result=NULL,*text=NULL;
    int result_index=-1,text_index=-1;
    for(int i=1;i<*argc;i++){
        const char **slot=NULL;
        if(!strcmp(argv[i],"--request-id"))slot=&request;
        else if(!strcmp(argv[i],"--result-file"))slot=&result;
        else if(!strcmp(argv[i],"--text-file"))slot=&text;
        if(slot){
            if(*slot||i+1>=*argc||!argv[i+1])return false;
            *slot=argv[++i];
            if(slot==&result)result_index=i;
            else if(slot==&text)text_index=i;
        }
    }
    if(!hepta_once_id(request)||!result||!text)return false;
    const char *required=getenv("HEPTA_WORKER_SCOPE_REQUIRED");
    const char *task=getenv("HEPTA_WORKER_SCOPE_TASK");
    const char *generation=getenv("HEPTA_WORKER_SCOPE_GENERATION");
    if(!required||strcmp(required,"v1")||!task||strcmp(task,request)
            ||!generation||strcmp(generation,request))return false;
    int fd=open(".",O_RDONLY|O_DIRECTORY|O_CLOEXEC|O_NOFOLLOW);
    if(fd<0)return false;
    struct stat held,after,named;char cwd[PATH_MAX];
    bool valid=fstat(fd,&held)==0&&held.st_uid==getuid()&&(held.st_mode&0777)==0700
        &&getcwd(cwd,sizeof(cwd))&&realpath(cwd,out->directory)
        &&lstat(out->directory,&named)==0&&hepta_once_same_directory(&held,&named);
    const char *leaf=valid?strrchr(out->directory,'/'):NULL;
    size_t parent=leaf?(size_t)(leaf-out->directory):0;
    valid=valid&&leaf&&!strcmp(leaf+1,request)&&parent>=5
        &&!strncmp(out->directory+parent-5,"/runs",5)
        &&hepta_once_output(result,"native-result.json",out->directory,&held,out->result_file)
        &&hepta_once_output(text,"raw-text.txt",out->directory,&held,out->text_file)
        &&fstat(fd,&after)==0&&hepta_once_same_directory(&held,&after);
    if(close(fd)!=0)valid=false;
    if(!valid)return false;
    memcpy(out->request_id,request,33);
    argv[result_index]=out->result_file;
    argv[text_index]=out->text_file;
    for(int i=marker;i<*argc;i++)argv[i]=argv[i+1];
    --*argc;out->enabled=true;return true;
}
#endif
