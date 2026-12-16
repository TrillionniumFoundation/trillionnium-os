#include <jni.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <unistd.h>
#include <errno.h>
#include <stdlib.h>

/* Test support only: unchanged production Java runs against actual isolated
 * HOST lstat/open(O_EXCL|O_NOFOLLOW)/write/fsync/close syscalls. */
static void fail(JNIEnv *e,const char *name,int error){
    jclass type=(*e)->FindClass(e,"android/system/ErrnoException");
    jmethodID ctor=(*e)->GetMethodID(e,type,"<init>","(Ljava/lang/String;I)V");
    jstring text=(*e)->NewStringUTF(e,name);
    jobject exception=(*e)->NewObject(e,type,ctor,text,(jint)error);
    (*e)->Throw(e,exception);
}
static jint fd_value(JNIEnv *e,jobject fd){
    jclass type=(*e)->FindClass(e,"java/io/FileDescriptor");
    return (*e)->GetIntField(e,fd,(*e)->GetFieldID(e,type,"fd","I"));
}
static jobject stat_value(JNIEnv *e,const struct stat *s){
    jclass type=(*e)->FindClass(e,"android/system/StructStat");
    jobject result=(*e)->NewObject(e,type,(*e)->GetMethodID(e,type,"<init>","()V"));
#define LONG_FIELD(field,value) (*e)->SetLongField(e,result,(*e)->GetFieldID(e,type,field,"J"),(jlong)(value))
#define INT_FIELD(field,value) (*e)->SetIntField(e,result,(*e)->GetFieldID(e,type,field,"I"),(jint)(value))
    LONG_FIELD("st_dev",s->st_dev);LONG_FIELD("st_ino",s->st_ino);LONG_FIELD("st_nlink",s->st_nlink);
    LONG_FIELD("st_size",s->st_size);LONG_FIELD("st_mtime",s->st_mtime);LONG_FIELD("st_ctime",s->st_ctime);
    INT_FIELD("st_uid",s->st_uid);INT_FIELD("st_gid",s->st_gid);INT_FIELD("st_mode",s->st_mode);
    return result;
}
JNIEXPORT jint JNICALL Java_android_system_Os_fixtureUid(JNIEnv *e,jclass c){return (jint)getuid();}
JNIEXPORT jobject JNICALL Java_android_system_Os_lstat(JNIEnv *e,jclass c,jstring path){
    const char *p=(*e)->GetStringUTFChars(e,path,NULL);struct stat s;int rc=lstat(p,&s),saved=errno;
    (*e)->ReleaseStringUTFChars(e,path,p);if(rc){fail(e,"lstat",saved);return NULL;}return stat_value(e,&s);
}
JNIEXPORT jobject JNICALL Java_android_system_Os_fstat(JNIEnv *e,jclass c,jobject fd){
    struct stat s;if(fstat(fd_value(e,fd),&s)){fail(e,"fstat",errno);return NULL;}return stat_value(e,&s);
}
JNIEXPORT void JNICALL Java_android_system_Os_mkdir(JNIEnv *e,jclass c,jstring path,jint mode){
    const char *p=(*e)->GetStringUTFChars(e,path,NULL);int rc=mkdir(p,(mode_t)mode),saved=errno;
    (*e)->ReleaseStringUTFChars(e,path,p);if(rc)fail(e,"mkdir",saved);
}
JNIEXPORT void JNICALL Java_android_system_Os_chmod(JNIEnv *e,jclass c,jstring path,jint mode){
    const char *p=(*e)->GetStringUTFChars(e,path,NULL);int rc=chmod(p,(mode_t)mode),saved=errno;
    (*e)->ReleaseStringUTFChars(e,path,p);if(rc)fail(e,"chmod",saved);
}
JNIEXPORT jobject JNICALL Java_android_system_Os_open(JNIEnv *e,jclass c,jstring path,jint flags,jint mode){
    const char *p=(*e)->GetStringUTFChars(e,path,NULL);int value=open(p,flags,(mode_t)mode),saved=errno;
    (*e)->ReleaseStringUTFChars(e,path,p);if(value<0){fail(e,"open",saved);return NULL;}
    jclass type=(*e)->FindClass(e,"java/io/FileDescriptor");jobject result=(*e)->NewObject(e,type,(*e)->GetMethodID(e,type,"<init>","()V"));
    (*e)->SetIntField(e,result,(*e)->GetFieldID(e,type,"fd","I"),value);return result;
}
JNIEXPORT jint JNICALL Java_android_system_Os_write(JNIEnv *e,jclass c,jobject fd,jbyteArray bytes,jint offset,jint length){
    jbyte *buffer=malloc((size_t)length);if(!buffer){fail(e,"malloc",ENOMEM);return -1;}
    (*e)->GetByteArrayRegion(e,bytes,offset,length,buffer);if((*e)->ExceptionCheck(e)){free(buffer);return -1;}
    ssize_t n=write(fd_value(e,fd),buffer,(size_t)length);int saved=errno;free(buffer);if(n<0){fail(e,"write",saved);return -1;}return (jint)n;
}
JNIEXPORT jint JNICALL Java_android_system_Os_read(JNIEnv *e,jclass c,jobject fd,jbyteArray bytes,jint offset,jint length){
    jbyte *buffer=malloc((size_t)length);if(!buffer){fail(e,"malloc",ENOMEM);return -1;}
    ssize_t n=read(fd_value(e,fd),buffer,(size_t)length);int saved=errno;
    if(n>=0)(*e)->SetByteArrayRegion(e,bytes,offset,(jsize)n,buffer);free(buffer);
    if(n<0){fail(e,"read",saved);return -1;}return (jint)n;
}
JNIEXPORT void JNICALL Java_android_system_Os_fsync(JNIEnv *e,jclass c,jobject fd){if(fsync(fd_value(e,fd)))fail(e,"fsync",errno);}
JNIEXPORT void JNICALL Java_android_system_Os_close(JNIEnv *e,jclass c,jobject fd){if(close(fd_value(e,fd)))fail(e,"close",errno);}
