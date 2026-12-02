#!/usr/bin/env python3
import argparse,hashlib,importlib.util,json,os,pathlib,subprocess,time
def sha(x):return hashlib.sha256(x).hexdigest()
def ref(p):
 b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def module(p,n):
 s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def write(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as f:f.write(b)
def main():
 q=argparse.ArgumentParser()
 q.add_argument('--source',type=pathlib.Path,required=True);q.add_argument('--output',type=pathlib.Path,required=True)
 q.add_argument('--java-home',type=pathlib.Path,required=True);q.add_argument('--json-jar',type=pathlib.Path,required=True)
 a=q.parse_args();s=a.source.resolve();out=a.output.resolve();out.mkdir(exist_ok=False)
 jdk=a.java_home.resolve();jar=a.json_jar.resolve()
 assert sha(jar.read_bytes())=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
 helper=s/'tests/native-auto-target/run_host.py'
 helper_current=helper.read_bytes()
 proof_helper=s/'tests/source085-qualification/predecessor.py'
 proof_data=proof_helper.with_name('source-splices.json')
 assert len(proof_helper.read_bytes())==2232 and sha(proof_helper.read_bytes())=='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b'
 assert len(proof_data.read_bytes())==237454 and sha(proof_data.read_bytes())=='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277'
 helper_qualified,helper_qualification=module(proof_helper,'managed_notes_fixed085_qualification').predecessor(helper_current,'tests/native-auto-target/run_host.py')
 assert len(helper_qualified)==9404 and sha(helper_qualified)=='0614cf09b3c53b1eda797c869b1991d4c76e58f361b4d0203900ad8c6adf246d'
 current_dependency=b"'LocalModelSettings','TaskDisplayText','RuntimeConfigTransaction'"
 previous_dependency=b"'LocalModelSettings','RuntimeConfigTransaction'"
 assert helper_qualified.count(current_dependency)==1
 helper_previous=helper_qualified.replace(current_dependency,previous_dependency,1)
 assert sha(helper_previous)=='7580bb5552a725d2dcce322d1dc0b351109f2716aa92fa94674dd257b0b6214b'
 record={'schema':'hepta.managed-notes.automatic-runner.v1','all_pass':False,'phone_operations':0,'android_runtime':False,'model_inference':False,'business_verified':False,'stages':[]}
 def source_refs():
  return [ref(p) for prefix in ('src','tests','tools','native') for p in sorted((s/prefix).rglob('*')) if p.is_file() and '__pycache__' not in p.parts and p.suffix!='.pyc']
 before=source_refs();record['source_inputs_before']=before
 record['current_helper_qualification']={'current_helper':ref(helper),'proof_helper':ref(proof_helper),'proof_data':ref(proof_data),'inverse':helper_qualification,'current_helper_imported_for_execution':True,'historical_helper_imported_for_execution':False}
 env=dict(os.environ,JAVA_HOME=str(jdk),PATH=str(jdk/'bin')+':/usr/local/bin:/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
 for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(k,None)
 def run(name,argv):
  start=time.monotonic();failure=None;rc=None
  with (out/(name+'.stdout')).open('xb') as stdout,(out/(name+'.stderr')).open('xb') as stderr:
   try:rc=subprocess.run(list(map(str,argv)),cwd=out,env=env,stdout=stdout,stderr=stderr,timeout=150).returncode
   except subprocess.TimeoutExpired as caught:failure=caught
  record['stages'].append({'name':name,'argv':list(map(str,argv)),'returncode':rc,'timed_out':failure is not None,'elapsed_seconds':time.monotonic()-start,'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
  if failure is not None:raise failure
  if rc:
   print((out/(name+'.stdout')).read_text(errors='replace')[-8000:]);print((out/(name+'.stderr')).read_text(errors='replace')[-12000:]);raise RuntimeError(name+' failed')
 try:
  auto=module(helper,'managed_notes_actual_auto');inputs,extract=auto.prepare(s,out)
  extra=s/'src/org/trillionnium/hepta/background/ProfileNotesTarget.java'
  if extra not in inputs:inputs.append(extra)
  original=s/'tests/native-auto-target/AutomaticTargetHostTest.java'
  assert sha(original.read_bytes())=='af25f688f8dc4fae90220f14b0019c4e257188f9903a5d029be3589d01bbd638'
  new=pathlib.Path(__file__).resolve().parent/'ManagedNotesAutomaticHostTest.java'
  inputs.extend([original,new]);record['fixture_extraction']=extract;record['compile_inputs_before']=[ref(x) for x in inputs]
  record['runner']=ref(pathlib.Path(__file__).resolve());record['json_dependency']=ref(jar)
  classes=out/'classes';classes.mkdir();empty=out/'empty';empty.mkdir()
  run('compile',[jdk/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-sourcepath',empty,'-cp',jar,'-d',classes,*inputs])
  run('managed-cases',[jdk/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(classes)+':'+str(jar),'org.trillionnium.hepta.local.ManagedNotesAutomaticHostTest',out/'managed-cases'])
  result=json.loads((out/'managed-cases/RESULT.json').read_text());assert result['all_pass'] and result['case_count']==13
  record['managed_cases']=ref(out/'managed-cases/RESULT.json');record['case_count']=result['case_count'];record['assertions']=result['assertions']
  legacy=s/'tests/native-auto-target/fixtures/legacy-ctrip-gui.json'
  assert sha(legacy.read_bytes())=='a81058189584615f52dea098d79ba7d78fef59f996e38456009a1e1eb36949d7'
  run('original-cases',[jdk/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(classes)+':'+str(jar),'org.trillionnium.hepta.local.AutomaticTargetHostTest',out/'original-cases',legacy])
  old=json.loads((out/'original-cases/RESULT.json').read_text());assert old['all_pass'];record['original_cases']=ref(out/'original-cases/RESULT.json')
  record['compile_inputs_after']=[ref(x) for x in inputs];assert record['compile_inputs_before']==record['compile_inputs_after'];record['all_pass']=True
 except Exception as e:record['error']=type(e).__name__+': '+str(e)
 finally:
  record['source_inputs_after']=source_refs();record['source_unchanged']=before==record['source_inputs_after'];record['all_pass']=record['all_pass'] and record['source_unchanged']
  write(out/'RESULT.json',(json.dumps(record,ensure_ascii=False,indent=2)+'\n').encode())
  print(json.dumps({'all_pass':record['all_pass'],'error':record.get('error'),'result':ref(out/'RESULT.json')},ensure_ascii=False))
 return 0 if record['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
