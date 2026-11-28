#define _GNU_SOURCE 1
#include <jni.h>
#include <unistd.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <errno.h>
#include <string.h>

static void fail(JNIEnv *env,const char *message){
    jclass type=(*env)->FindClass(env,"java/io/IOException");
    if(type)(*env)->ThrowNew(env,type,message);
}
static jfieldID field(JNIEnv *env){
    jclass type=(*env)->FindClass(env,"java/io/FileDescriptor");
    return type?(*env)->GetFieldID(env,type,"fd","I"):NULL;
}
static int number(JNIEnv *env,jobject descriptor){
    jfieldID id=field(env);return id?(*env)->GetIntField(env,descriptor,id):-1;
}
JNIEXPORT jintArray JNICALL Java_hepta_host_NativePipe_create(JNIEnv *env,jclass type){
    (void)type;int pair[2];if(pipe2(pair,O_CLOEXEC)){fail(env,strerror(errno));return NULL;}
    jintArray out=(*env)->NewIntArray(env,2);if(!out){close(pair[0]);close(pair[1]);return NULL;}
    jint values[2]={pair[0],pair[1]};(*env)->SetIntArrayRegion(env,out,0,2,values);return out;
}
JNIEXPORT jobject JNICALL Java_hepta_host_NativePipe_descriptor(JNIEnv *env,jclass type,jint fd){
    (void)type;jclass c=(*env)->FindClass(env,"java/io/FileDescriptor");
    jmethodID init=(*env)->GetMethodID(env,c,"<init>","()V");
    jobject out=(*env)->NewObject(env,c,init);jfieldID id=field(env);
    if(out&&id)(*env)->SetIntField(env,out,id,fd);
    return out;
}
JNIEXPORT jint JNICALL Java_hepta_host_NativePipe_number(JNIEnv *env,jclass type,jobject fd){
    (void)type;return number(env,fd);
}
JNIEXPORT jlongArray JNICALL Java_hepta_host_NativePipe_stat(JNIEnv *env,jclass type,jobject fd){
    (void)type;struct stat s;if(fstat(number(env,fd),&s)){fail(env,strerror(errno));return NULL;}
    jlong values[7]={s.st_dev,s.st_ino,s.st_mode,s.st_uid,s.st_gid,s.st_nlink,s.st_size};
    jlongArray out=(*env)->NewLongArray(env,7);
    if(out)(*env)->SetLongArrayRegion(env,out,0,7,values);
    return out;
}
JNIEXPORT jint JNICALL Java_hepta_host_NativePipe_fcntl(JNIEnv *env,jclass type,jobject fd,jint command,jint arg){
    (void)type;int value=fcntl(number(env,fd),command,arg);if(value<0)fail(env,strerror(errno));return value;
}
JNIEXPORT void JNICALL Java_hepta_host_NativePipe_close(JNIEnv *env,jclass type,jobject fd){
    (void)type;int value=number(env,fd);if(value<0)return;
    jfieldID id=field(env);if(id)(*env)->SetIntField(env,fd,id,-1);
    if(close(value))fail(env,strerror(errno));
}
JNIEXPORT jboolean JNICALL Java_hepta_host_NativePipe_open(JNIEnv *env,jclass type,jint fd){
    (void)env;(void)type;return fcntl(fd,F_GETFD)>=0?JNI_TRUE:JNI_FALSE;
}
JNIEXPORT jint JNICALL Java_hepta_host_NativePipe_pid(JNIEnv *env,jclass type){
    (void)env;(void)type;return getpid();
}
