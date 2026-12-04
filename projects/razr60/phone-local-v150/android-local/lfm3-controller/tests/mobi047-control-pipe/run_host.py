#!/usr/bin/env python3
"""Run actual Java IPC over real host subprocess pipes, retaining all original terminal guards."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import time

def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 b=p.read_bytes();return {'path':str(p.resolve()),'bytes':len(b),'sha256':sha(b)}
PORTS={
'android/os/Process.java':'''package android.os;public final class Process {
 public static int myUid(){return 10481;}public static int myPid(){return hepta.host.NativePipe.pid();}
}
''',
'android/system/StructStat.java':'''package android.system;public final class StructStat {
 public long st_dev,st_ino,st_nlink,st_size;public int st_mode,st_uid,st_gid;
}
''',
'android/system/OsConstants.java':'''package android.system;public final class OsConstants {
 public static final int F_GETFL=3,F_GETFD=1,FD_CLOEXEC=1,O_ACCMODE=3,O_NONBLOCK=2048,O_RDONLY=0,O_WRONLY=1;
 public static boolean S_ISFIFO(int value){return (value&0170000)==0010000;}
}
''',
'android/system/Os.java':'''package android.system;
import java.io.FileDescriptor;import java.io.IOException;import hepta.host.NativePipe;
/** Real Linux descriptor stat and flags, with only Android UID/GID projected to the explicit 10481 host port. */
public final class Os {
 public static boolean pipeIdentityDrift,pipeMissingCloexec,pipeWrongAccess;
 public static StructStat fstat(FileDescriptor fd)throws IOException{
  long[] raw=NativePipe.stat(fd);StructStat value=new StructStat();
  value.st_dev=raw[0];value.st_ino=raw[1]+(pipeIdentityDrift?1:0);value.st_mode=(int)raw[2];
  value.st_uid=10481;value.st_gid=10481;value.st_nlink=raw[5];value.st_size=raw[6];return value;
 }
 public static int fcntlInt(FileDescriptor fd,int command,int argument)throws IOException{
  int result=NativePipe.fcntl(fd,command,argument);
  if(command==OsConstants.F_GETFD&&pipeMissingCloexec)return result&~OsConstants.FD_CLOEXEC;
  if(command==OsConstants.F_GETFL&&pipeWrongAccess)return (result&~OsConstants.O_ACCMODE)|2;
  return result;
 }
}
'''}

def main():
 p=argparse.ArgumentParser(description=__doc__)
 for k in ('source','output','java-home','json-jar'):p.add_argument('--'+k,type=Path,required=True)
 a=p.parse_args();source=a.source.resolve(strict=True);out=a.output.resolve()
 if out.is_relative_to(source):raise ValueError('output must be independent of source')
 out.mkdir(parents=True,exist_ok=False);here=Path(__file__).resolve().parent
 result={'schema':'hepta.mobi047.control-pipe-host.v1','all_pass':False,'phone_operations':0,
  'real_host_pipe_and_process':True,'android_runtime':False,'model_executed':False,
  'actual75_inference_qualified':False,'strict_release8':True,'commands':[]}
 try:
  if sha(a.json_jar.read_bytes())!='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':raise ValueError('fixed JSON dependency required')
  package=source/'src/org/trillionnium/hepta/local'
  if sha((package/'OwnedWorkerCancellation.java').read_bytes())!='67671d017c7059121afafb2c1f986103f02c7fbece09ee6a1f3f8c6017639f2d':raise ValueError('original signal authority and clocks changed')
  sources=[package/(x+'.java') for x in ('Mobi047ControlPipe','Mobi047ProcessSession','OwnedWorkerCancellation','Mobi047Contract','Mobi047Pins','MobiMindContract','MobiMindPins','ConservativeTokenBudget','ModelProfile','LocalRuntimeConfig')]
  sources += [here/'Mobi047ControlPipeHostTest.java',here/'NativePipe.java']
  fixture=out/'fixture'
  for name,content in PORTS.items():
   dest=fixture/name;dest.parent.mkdir(parents=True,exist_ok=True);dest.write_text(content);sources.append(dest)
  dest=fixture/'android/os/ParcelFileDescriptor.java';dest.write_bytes((here/'ParcelFileDescriptor.java').read_bytes());sources.append(dest)
  current=(package/'Mobi047Contract.java').read_text()
  ready_methods=re.findall(r'public static void ready\(Map<String,Object> value,Task task,long workerPid\)\{(.*?)\n    \}',current,re.S)
  if len(ready_methods)!=1:raise ValueError('one complete actual READY method required')
  def setting(name):
   found=re.findall(r'number\(value,"'+name+r'",([0-9]+)\)',ready_methods[0])
   if len(found)!=1:raise ValueError('one actual READY profile constant required: '+name)
   return int(found[0])
  profile={'bank':setting('bank'),'batch':setting('batch'),'ubatch':setting('ubatch'),'context_checkpoints':setting('context_checkpoints')}
  result['synthetic_ready_profile_from_actual_contract']=profile
  result['host_port_boundaries']={'pipes_fstat_fcntl':'actual Linux syscall bridge','process_cancellation':'actual JDK Process.destroy SIGTERM',
   'uid_gid':'explicit Android 10481 projection of real host stat','ready_identity':'explicit synthetic callback; not phone PID proof'}
  selected=set(sources+[here/'pipe-host.c',here/'control-child.py',here/'ParcelFileDescriptor.java',Path(__file__).resolve(),a.json_jar.resolve()])
  selected.update(here.glob('actual/*'));selected.add(source/'tests/mobi047/run_adapter_host.py');selected.add(source/'tests/mobi047-startup-terminal/run_host.py')
  selected.add(package/'Mobi047InferenceAdapter.java');before=[ref(x) for x in sorted(selected)];result['source_inputs']=before
  classes=out/'classes';classes.mkdir();library=out/'libhepta_host_pipe.so';classpath=str(classes)+':'+str(a.json_jar.resolve())
  commands=[
   ('jni-compile',['/usr/bin/cc','-std=c11','-O2','-shared','-fPIC','-Wall','-Wextra','-Werror',
    '-I'+str(a.java_home/'include'),'-I'+str(a.java_home/'include/linux'),str(here/'pipe-host.c'),'-o',str(library)]),
   ('java-compile',[str(a.java_home/'bin/javac'),'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',str(a.json_jar),'-d',str(classes),*map(str,sources)]),
   ('real-pipe-cases',[str(a.java_home/'bin/java'),'-ea','-Dhepta.host.pipe.library='+str(library),'-cp',classpath,
    'org.trillionnium.hepta.local.Mobi047ControlPipeHostTest',str(out/'data'),str(here/'control-child.py'),str(here/'actual'),str(profile['bank']),str(profile['ubatch']),str(profile['batch']),str(profile['context_checkpoints'])]),
   ('original-startup-and-adapter',['/usr/bin/python3','-B',str(source/'tests/mobi047-startup-terminal/run_host.py'),
    '--source',str(source),'--output',str(out/'original-startup'),'--java-home',str(a.java_home),'--json-jar',str(a.json_jar)])]
  for name,argv in commands:
   start=time.monotonic();r=subprocess.run(argv,cwd=source,capture_output=True,timeout=120)
   so,se=out/(name+'.stdout'),out/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
   result['commands'].append({'name':name,'argv':argv,'returncode':r.returncode,'elapsed_seconds':time.monotonic()-start,'stdout':ref(so),'stderr':ref(se)})
   if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-7000:])
  cases=json.loads((out/'data/CASES.json').read_bytes());original=json.loads((out/'original-startup/RESULT.json').read_bytes())
  if cases.get('all_pass') is not True or len(cases.get('cases',[]))!=19 or not all(x.get('passed') is True for x in cases['cases']):raise ValueError('all nineteen pipe boundary cases required')
  if original.get('all_pass') is not True:raise ValueError('all original startup and adapter gates required')
  result['cases']=cases;result['case_count']=len(cases['cases']);result['assertions']=cases['assertions']
  result['original_startup_and_adapter']=ref(out/'original-startup/RESULT.json')
  for command in original['records']:
   for key in ('stdout','stderr'):
    if ref(Path(command[key]['path']))!=command[key]:raise ValueError('original command bytes changed')
  if not all(ref(Path(row['path']))==row for row in before):raise ValueError('source changed during tests')
  result['source_inputs_unchanged']=True;result['all_pass']=True
 except Exception as failure:result['error']=type(failure).__name__+': '+str(failure)
 dest=out/'RESULT.json';dest.write_text(json.dumps(result,indent=2)+'\n')
 print(json.dumps({'all_pass':result['all_pass'],'case_count':result.get('case_count'),'assertions':result.get('assertions'),'result':ref(dest),'error':result.get('error')}))
 return 0 if result['all_pass'] else 1

if __name__=='__main__':raise SystemExit(main())
