#!/usr/bin/env python3
"""Replay immutable 088 captured native AX; exact current provider/session code, no phone IO."""
from pathlib import Path
import argparse,hashlib,importlib.util,json,os,subprocess,time,traceback
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def ref(p):return {'path':str(p),'bytes':p.stat().st_size,'sha256':sha(p)}
def module(p,name):
 s=importlib.util.spec_from_file_location(name,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--source',type=Path,required=True);ap.add_argument('--baseline-source',type=Path)
 ap.add_argument('--output',type=Path,required=True);ap.add_argument('--java-home',type=Path,required=True);ap.add_argument('--json-jar',type=Path,required=True)
 a=ap.parse_args();S=a.source.resolve();O=a.output.resolve();O.mkdir(parents=True,exist_ok=False)
 fixtures=S/'tests/native-ctrip-promotion/fixtures/campaign-20261130';manifest=json.loads((fixtures/'ORIGINALS.json').read_bytes())
 for row in manifest['files']:
  p=fixtures/row['file']
  if p.stat().st_size!=row['bytes'] or sha(p)!=row['sha256']:raise RuntimeError('unaltered actual fixture required')
 if sha(a.json_jar)!='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':raise RuntimeError('pinned JSON JAR required')
 result={'schema':'hepta.root1876.ctrip-campaign-caption-validation.v1','all_pass':False,'stages':[],'runs':[],'phone_operations':0,'canonical185_pass_claimed':False}
 env=dict(os.environ,PYTHONDONTWRITEBYTECODE='1',PATH=str(a.java_home/'bin')+':'+os.environ.get('PATH',''))
 for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS'):env.pop(key,None)
 def run(name,argv):
  start=time.monotonic()
  with (O/(name+'.stdout')).open('xb') as so,(O/(name+'.stderr')).open('xb') as se:
   p=subprocess.run(list(map(str,argv)),stdout=so,stderr=se,stdin=subprocess.DEVNULL,env=env,timeout=120)
  result['stages'].append({'name':name,'argv':list(map(str,argv)),'exit_code':p.returncode,'elapsed_seconds':time.monotonic()-start,'stdout':ref(O/(name+'.stdout')),'stderr':ref(O/(name+'.stderr'))})
  if p.returncode:raise RuntimeError(name+' failed')
 try:
  roots=([('baseline',a.baseline_source.resolve())] if a.baseline_source else [])+[('candidate',S)]
  for label,root in roots:
   provider=root/'tests/native-app-provider';out=O/label;out.mkdir()
   closure=module(root/'tests/native-search-planning/host_closure.py','promotion_closure_'+label)
   tests=[provider/(n+'.java') for n in ('NativeAppProviderHostTest','NativeCtripLoginLoadingHostTest','NativeCtripLoginExitHostTest','NativeCtripDateReservationHostTest')]
   tests += [root/'tests/native-app-fixtures/NativeXmlFixture.java',root/'src/org/trillionnium/hepta/local/NativeCtripFormObservation.java',
             root/'tests/native-ctrip-promotion/NativeCtripPromotionHostTest.java',S/'tests/native-ctrip-promotion/NativeCtripPromotionCtaHostTest.java']
   paths,provenance=closure.prepare(root,out/'closure',tests);paths=list(dict.fromkeys(paths))
   before=[ref(p) for p in paths];(out/'COMPILE-INPUTS.json').write_text(json.dumps({'files':before,'provenance':provenance},indent=2)+'\n')
   classes=out/'classes';classes.mkdir()
   run(label+'-compile',[a.java_home/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-d',classes,'-classpath',a.json_jar,*paths])
   run(label+'-replay',[a.java_home/'bin/java','-cp',str(classes)+os.pathsep+str(a.json_jar),'org.trillionnium.hepta.local.NativeCtripPromotionCtaHostTest',provider/'fixtures',fixtures,label,out/'RESULT.json'])
   actual=json.loads((out/'RESULT.json').read_bytes())
   if actual.get('all_pass') is not True or [ref(p) for p in paths]!=before:raise RuntimeError('real replay or exact source stability differs')
   result['runs'].append({'mode':label,'result':ref(out/'RESULT.json'),'actual':actual,'production_provider':ref(root/'src/org/trillionnium/hepta/local/NativeCtripFlightPage.java'),'inputs_unchanged':True})
  if len(result['runs'])==2 and result['runs'][0]['actual']['original_promotion_assertions_retained']!=result['runs'][1]['actual']['original_promotion_assertions_retained']:raise RuntimeError('all original promotion assertions must remain identical')
  result['all_pass']=True
 except BaseException as e:result['error']=type(e).__name__+': '+str(e);result['traceback']=traceback.format_exc()
 (O/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
 print(json.dumps({'all_pass':result['all_pass'],'result':ref(O/'RESULT.json'),'error':result.get('error')}),flush=True)
 return 0 if result['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
