#!/usr/bin/env python3
from pathlib import Path
import argparse,hashlib,json,subprocess,sys,os
HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[1]
ORIGINAL=Path('/home/qq/hepta-razr-20261209-96bb/ctrip166-r2/native-requests-export-r1/originals/files/runs/3771b1604bf44742b5d584933c8864bd/vlm/5a4396fdaa904a2ebb9f902ea9e24115')
T=Path('/home/qq/hepta-razr-941a-20261205');J=T/'toolchains-audit-r1/jdk-17.0.21+9'
def pin(p):
 b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',required=True,type=Path)
 ap.add_argument('--production-jar',required=True,type=Path);ap.add_argument('--production-jar-sha256',required=True)
 a=ap.parse_args();out=a.out.resolve();jar=a.production_jar.resolve(strict=True)
 if out.exists() or ROOT in out.parents:raise ValueError('fresh output outside source required')
 out.mkdir(parents=True,mode=0o700);(out/'tmp').mkdir()
 result={'schema':'hepta.vlm.resident-contract-full-content-host.v1','passed':False,'commands':[],
  'production_jar':pin(jar),'phone_contacted':False,'sdk_inference_executed':False,'android_generation_cleanup_executed':False,
  'scope':'actual final-JAR pure contract with real host Process capabilities; full archived content; authored v2 receipts/ownership, never device inference or generation absence proof'}
 def run(argv,name,timeout=120,expect_fail=False):
  p=subprocess.run(list(map(str,argv)),capture_output=True,timeout=timeout,cwd=ROOT)
  so=out/(name+'.stdout');se=out/(name+'.stderr');so.write_bytes(p.stdout);se.write_bytes(p.stderr)
  result['commands'].append({'argv':list(map(str,argv)),'exit_code':p.returncode,'stdout':pin(so),'stderr':pin(se)})
  if expect_fail:
   if p.returncode==0 or b'private access' not in p.stderr:raise RuntimeError(name+' did not reject private source construction: '+p.stderr.decode(errors='replace')[-3000:])
  elif p.returncode:raise RuntimeError(name+': '+p.stderr.decode(errors='replace')[-6000:])
  return p.stdout
 try:
  assert result['production_jar']['sha256']==a.production_jar_sha256,'actual candidate JAR pin differs'
  names=['request.json','owner.json','prompt.txt','system.txt','screen.png','decision.gbnf','task-owner.txt','native-result.json',
         'raw.txt','gguf-chat-template.jinja','formatted-prompt.txt','chunks.json']
  result['original_complete_files']=[pin(ORIGINAL/name) for name in names]
  pins={Path(p['path']).name:p['sha256'] for p in result['original_complete_files']}
  assert pins['native-result.json']=='0ea9639133a441ba98b22b16019bf828c0e82232769a822e21e04a92c958b4cb'
  assert pins['request.json']=='cf654d5bce408c59fa741f83621409d62443e5a0fe89b346f09e470f256cd965'
  files=[HERE/'ResidentContractHost.java',HERE/'worker_host.py',Path(__file__).resolve()]
  result['fixture_files']=[pin(p) for p in files]
  classes=out/'classes';classes.mkdir()
  android=T/'toolchain-android-r1/platform-api36/android-36/android.jar'
  cp=os.pathsep.join(map(str,[jar,classes,android]))
  for name,expr in [
   ('task_retirement','a.new ResidentTaskRetirement(null)'),
   ('accepted_resident_request','a.new AcceptedResidentRequest(null,1L)')]:
   p=out/('PrivateCtor_'+name+'.java')
   p.write_text('package org.trillionnium.hepta.local; final class PrivateCtor_'+name+' { Object forge(VlmInferenceAdapter a){return '+expr+';} }'+chr(10))
   run([J/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-cp',cp,'-d',classes,p],'private-'+name,30,True)
  run([J/'bin/javac','-J-Djava.io.tmpdir='+str(out/'tmp'),'-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,files[0]],'compile-fixture',90)
  value=json.loads(run([J/'bin/java','-Xmx768m','-Djava.io.tmpdir='+str(out/'tmp'),'-cp',cp,
         'org.trillionnium.hepta.local.ResidentContractHost',sys.executable,files[1],ORIGINAL,out/'authored-continuations'],'execute',180))
  result['result']=value
  assert value['passed'] and value['cases']>=70 and value['full_archived_content_used'] and value['lifecycle_receipts_authored']
  assert not value['sdk_inference_executed'] and not value['android_generation_cleanup_executed'] and not value['phone_contacted']
  assert [pin(ORIGINAL/name) for name in names]==result['original_complete_files'],'original source changed'
  assert [pin(p) for p in files]==result['fixture_files'],'test source changed'
  assert pin(jar)==result['production_jar'],'actual JAR changed'
  result['all_originals_and_jar_unchanged']=True;result['passed']=True
 except Exception as error:result['error']=type(error).__name__+': '+str(error)
 (out/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
 print(json.dumps({k:result.get(k) for k in ['passed','error','result']}))
 return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
