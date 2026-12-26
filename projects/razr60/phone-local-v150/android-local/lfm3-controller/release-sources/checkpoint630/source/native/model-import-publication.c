#define _GNU_SOURCE 1
#include <jni.h>
#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

/* App-private import publication only. No model SDK, worker, shell, or fallback.
 * Java owns both descriptors and keeps them open through its post-rename checks.
 * This does not claim an inode-CAS syscall: the private directory/reservation,
 * immediate descriptor/path checks and postchecks remain part of the contract.
 */
static int same_file(const struct stat *a,const struct stat *b) {
    return a->st_dev==b->st_dev && a->st_ino==b->st_ino
        && a->st_uid==b->st_uid && a->st_gid==b->st_gid && a->st_mode==b->st_mode
        && a->st_nlink==b->st_nlink && a->st_size==b->st_size
        && a->st_mtim.tv_sec==b->st_mtim.tv_sec && a->st_mtim.tv_nsec==b->st_mtim.tv_nsec
        && a->st_ctim.tv_sec==b->st_ctim.tv_sec && a->st_ctim.tv_nsec==b->st_ctim.tv_nsec;
}
static int safe_destination(const char *name) {
    size_t n=strlen(name);
    if(n<1 || n>255 || !strcmp(name,".") || !strcmp(name,".."))return 0;
    for(size_t i=0;i<n;i++){
        unsigned char c=(unsigned char)name[i];
        if(!((c>='a'&&c<='z')||(c>='A'&&c<='Z')||(c>='0'&&c<='9')
                ||c=='.'||c=='_'||c=='-'))return 0;
    }
    return 1;
}
static int safe_temporary(const char *name) {
    if(strlen(name)!=54 || memcmp(name,".hepta-import-",14)
            ||memcmp(name+46,".partial",8))return 0;
    for(size_t i=14;i<46;i++)if(!((name[i]>='0'&&name[i]<='9')
            ||(name[i]>='a'&&name[i]<='f')))return 0;
    return 1;
}
static int publish_checked(int directory_fd,int source_fd,const char *temporary,
        const char *destination,int64_t expected_bytes) {
    if(directory_fd<0 || source_fd<0 || directory_fd==source_fd || expected_bytes<=0
            ||!safe_temporary(temporary)||!safe_destination(destination)
            ||!strcmp(temporary,destination))return EINVAL;
    uid_t uid=getuid();
    if(uid!=geteuid())return EPERM;
    struct stat directory,held,named,again;
    if(fstat(directory_fd,&directory)<0)return errno;
    if(!S_ISDIR(directory.st_mode)||directory.st_uid!=uid
            ||(directory.st_mode&07777)!=0700||directory.st_nlink<1)return EPERM;
    if(fstat(source_fd,&held)<0)return errno;
    if(!S_ISREG(held.st_mode)||held.st_uid!=uid||(held.st_mode&07777)!=0600
            ||held.st_nlink!=1||held.st_size!=expected_bytes)return EPERM;
    if(fstatat(directory_fd,temporary,&named,AT_SYMLINK_NOFOLLOW)<0)return errno;
    if(!same_file(&held,&named))return ESTALE;
    if(fstat(source_fd,&again)<0)return errno;
    if(!same_file(&held,&again))return ESTALE;
    /* This is the sole publication operation. EEXIST (including a symlink),
     * ENOSYS, EINVAL and every other error are returned without retry/fallback. */
    if(renameat2(directory_fd,temporary,directory_fd,destination,RENAME_NOREPLACE)<0)
        return errno ? errno : EIO;
    return 0;
}

JNIEXPORT jint JNICALL
Java_org_trillionnium_hepta_local_LocalModelImportFile_00024AtomicPublication_renameNoReplace(
        JNIEnv *env,jclass type,jint directory_fd,jint source_fd,jstring temporary,
        jstring destination,jlong expected_bytes) {
    (void)type;
    if(temporary==NULL||destination==NULL)return EINVAL;
    const char *old_name=(*env)->GetStringUTFChars(env,temporary,NULL);
    if(old_name==NULL)return EINVAL; /* pending JNI allocation exception; no operation */
    const char *new_name=(*env)->GetStringUTFChars(env,destination,NULL);
    if(new_name==NULL){(*env)->ReleaseStringUTFChars(env,temporary,old_name);return EINVAL;}
    int result=publish_checked(directory_fd,source_fd,old_name,new_name,(int64_t)expected_bytes);
    (*env)->ReleaseStringUTFChars(env,destination,new_name);
    (*env)->ReleaseStringUTFChars(env,temporary,old_name);
    return result;
}
