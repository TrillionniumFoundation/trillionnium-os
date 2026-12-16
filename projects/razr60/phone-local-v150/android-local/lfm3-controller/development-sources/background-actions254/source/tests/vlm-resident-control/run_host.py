#!/usr/bin/env python3
from pathlib import Path
import argparse,hashlib,json,shutil,subprocess,sys
ROOT=Path(__file__).resolve().parents[2]
def pin(p):
 b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def main():
 p=argparse.ArgumentParser();p.add_argument('--out',type=Path,required=True)
 p.add_argument('--java-home',type=Path,default=Path('/home/qq/hepta-razr-941a-20261205/toolchains-audit-r1/jdk-17.0.21+9'))
 p.add_argument('--production-jar',type=Path);a=p.parse_args();o=a.out.resolve()
 jdk=a.java_home.resolve(strict=True);javac=jdk/'bin/javac';java_exe=jdk/'bin/java'
 if not javac.is_file() or not java_exe.is_file():raise ValueError('explicit JDK required')
 if o.exists() or o==ROOT or ROOT in o.parents:raise ValueError('new output outside source required')
 o.mkdir(parents=True,mode=0o700)
 java=ROOT/'src/org/trillionnium/hepta/local';here=Path(__file__).resolve().parent
 files=[java/'VlmResidentProcessSession.java',java/'OwnedWorkerCancellation.java',here/'ResidentProcessHost.java',here/'worker_host.py',Path(__file__).resolve()]
 before=[pin(x) for x in files]
 r={'schema':'hepta.vlm.resident-control-host.v1','passed':False,'sources':before,'commands':[],'phone_contacted':False,'android_generation_cleanup_executed':False}
 def run(argv,name,timeout=90):
  q=subprocess.run(list(map(str,argv)),capture_output=True,timeout=timeout)
  so=o/(name+'.stdout');se=o/(name+'.stderr');so.write_bytes(q.stdout);se.write_bytes(q.stderr)
  r['commands'].append({'argv':list(map(str,argv)),'exit_code':q.returncode,'stdout':pin(so),'stderr':pin(se)})
  if q.returncode:raise RuntimeError(name+': '+q.stderr.decode('utf8','replace')[-5000:])
  return q.stdout
 try:
  classes=o/'classes';classes.mkdir()
  jar=a.production_jar.resolve(strict=True) if a.production_jar else None
  r['java_home']=str(jdk);r['production_jar']=pin(jar) if jar else None
  if jar:
   classpath=str(jar)+':'+str(classes)
  else:
   run([javac,'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-d',classes,*files[:2]],'compile-production')
   classpath=str(classes)
  negatives=[]
  for label,expression in [('retirement','new VlmResidentProcessSession.Retirement(null,"a","b","c",1,1L,2L,"d",1L)'),('exit','new VlmResidentProcessSession.Exit(null,true,Integer.valueOf(0),false,true,1L,2L,2L)'),('pre_session_abort','new VlmResidentProcessSession.PreSessionAbortExit(null,null,"a","b",null,true,1L,2L,1L,2L,null)')]:
   source=o/('PrivateCtor_'+label+'.java')
   source.write_text('package org.trillionnium.hepta.local; final class PrivateCtor_'+label+' { Object forge(){ return '+expression+'; } }'+chr(10))
   argv=[str(javac),'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',classpath,'-d',str(classes),str(source)]
   q=subprocess.run(argv,capture_output=True,timeout=30)
   so=o/('negative-'+label+'.stdout');se=o/('negative-'+label+'.stderr');so.write_bytes(q.stdout);se.write_bytes(q.stderr)
   negatives.append({'source':pin(source),'argv':argv,'exit_code':q.returncode,'stdout':pin(so),'stderr':pin(se)})
   if q.returncode==0 or b'private access' not in q.stderr:raise ValueError('actual private-constructor source negative differs: '+label)
  r['private_constructor_source_compile_negatives']=negatives
  run([javac,'-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',classpath,'-d',classes,files[2]],'compile-fixture')
  result=json.loads(run([java_exe,'-cp',classpath,'org.trillionnium.hepta.local.ResidentProcessHost',sys.executable,files[3]],'execute'))
  if jar and pin(jar)!=r['production_jar']:raise ValueError('production JAR changed')
  if not result.get('passed') or result.get('cases')!=26 or not result.get('real_host_processes_used'):raise ValueError('actual lifecycle fixture result differs')
  r['result']=result;r['sources_unchanged']=[pin(x) for x in files]==before
  if not r['sources_unchanged']:raise ValueError('source changed')
  r['passed']=True
 except Exception as error:r['error']=str(error)
 (o/'RESULT.json').write_text(json.dumps(r,indent=2)+'\n');print(json.dumps({k:r.get(k) for k in ['passed','result','error']}))
 return 0 if r['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
