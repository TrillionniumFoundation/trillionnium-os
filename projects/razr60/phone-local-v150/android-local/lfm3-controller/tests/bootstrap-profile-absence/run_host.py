#!/usr/bin/env python3
"""Current bootstrap-failure request/absence and durable journal-CAS host gate.
No Phone, native execution, filesystem deletion or recovery acknowledgement.
The exact current foreground closure is compiled; only new focused cases run.
"""
import argparse,hashlib,json,os,stat,subprocess,time,traceback
from pathlib import Path
JSON_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
BACKGROUND='src/org/trillionnium/hepta/background/'
LOCAL='src/org/trillionnium/hepta/local/'
PRODUCTION=[BACKGROUND+'BootstrapRecoveryOrigin.java',BACKGROUND+'BootstrapProfileAbsenceRecovery.java',
 BACKGROUND+'BootstrapProfileAbsenceMain.java',LOCAL+'BootstrapProfileRecoveryClient.java',
 LOCAL+'BackgroundSession.java',LOCAL+'LocalTaskSession.java',LOCAL+'HeptaAccessibilityService.java']
def need(value,message):
 if not value:raise RuntimeError(message)
def ref(path):
 p=Path(path);st=p.lstat()
 need(stat.S_ISREG(st.st_mode) and st.st_nlink==1 and p.absolute()==p.resolve(),'regular single-link exact input: '+str(p))
 b=p.read_bytes();after=p.lstat()
 need((st.st_dev,st.st_ino,st.st_size,st.st_mtime_ns,st.st_ctime_ns)==(after.st_dev,after.st_ino,after.st_size,after.st_mtime_ns,after.st_ctime_ns),'input changed while reading')
 return dict(path=str(p.resolve()),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read_ref(r):
 actual=ref(r['path']);need(actual==r,'complete input differs: '+r['path']);return Path(r['path']).read_bytes()
def sha(b):return hashlib.sha256(b).hexdigest()
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--source',type=Path,required=True);ap.add_argument('--output',type=Path,required=True)
 ap.add_argument('--base-gate',type=Path,required=True);ap.add_argument('--java-home',type=Path,required=True);ap.add_argument('--json-jar',type=Path,required=True)
 a=ap.parse_args();s=a.source.resolve();o=a.output.resolve();own=Path(__file__).resolve().parent
 need(own==s/'tests/bootstrap-profile-absence','runner must be current source-tree member')
 o.mkdir(parents=True,exist_ok=False)
 result=dict(schema='hepta.bootstrap-profile-absence-host.v1',all_pass=False,phone_operations=0,android_execution=False,
  native_execution=False,device_cleanup_claimed=False,original_acknowledgement_executed=False,stages=[])
 source_before={};actual_before={};generated=[]
 try:
  parent_ref=ref(a.base_gate);parent=json.loads(read_ref(parent_ref));result['base_gate']=parent_ref
  need(parent.get('schema')=='hepta.foreground-concurrency-host.v1' and parent.get('all_pass') is True and parent.get('source_inputs_unchanged') is True
   and parent.get('phone_operations')==0 and parent.get('strict_release8') is True,'complete actual foreground parent required')
  stages=parent['stages'];need(stages and stages[0]['name']=='compile' and all(x['exit_code']==0 for x in stages),'parent actual stages')
  evidence=[parent_ref]
  for row in stages:
   for key in ('stdout','stderr'):
    read_ref(row[key]);evidence.append(row[key])
   if 'result' in row:read_ref(row['result']);evidence.append(row['result'])
  recipe=stages[0]['argv'];need(recipe[1:4]==['--release','8','-encoding'] and '-Werror' in recipe,'original strict compiler recipe')
  need(Path(recipe[0]).resolve()==(a.java_home/'bin/javac').resolve(),'same actual javac')
  jar=ref(a.json_jar.resolve());need(jar['sha256']==JSON_SHA and Path(recipe[recipe.index('-cp')+1]).resolve()==a.json_jar.resolve(),'same complete json jar')
  inputs=parent['source_inputs']
  for key,r in inputs.items():
   need(key==r['path'],'parent source key differs');read_ref(r);source_before[key]=r
  java_files=[Path(x) for x in recipe if x.endswith('.java')];need(len(java_files)>=98 and len(set(java_files))==len(java_files),'complete current foreground Java inputs')
  parent_output=Path(recipe[recipe.index('-d')+1]).resolve().parent
  for p in java_files:
   need(str(p) in inputs,'parent Java missing complete input ref')
   need(p.is_relative_to(s) or p.is_relative_to(parent_output),'Java outside current source or exact generated parent ports')
   if p.is_relative_to(s):need(p.is_relative_to(s/'src') or p.is_relative_to(s/'tests'),'source scope')
  for rel in PRODUCTION:
   p=s/rel;source_before[str(p)]=ref(p)
  for name in ('run_host.py','BootstrapAppRecoveryHost.java','BootstrapJournalCasHost.template','SOURCE-SPLICES.json','ACTUAL-EVIDENCE.json'):
   p=own/name;source_before[str(p)]=ref(p)
  source_before[jar['path']]=jar
  spec=json.loads((own/'SOURCE-SPLICES.json').read_text())
  need(spec['schema']=='hepta.bootstrap-app-integration-splices.v1' and len(spec['files'])==3,'fixed integration derivation')
  integration=[];coordinator=None;edit_count=0
  for f in spec['files']:
   p=s/f['path'];current=p.read_text();inverse=current
   for edit in reversed(f['splices']):
    need(inverse.count(edit['new'])==1,'complete current integration member changed: '+f['path'])
    inverse=inverse.replace(edit['new'],edit['old'],1);edit_count+=1
   need(len(inverse.encode())==f['before']['bytes'] and sha(inverse.encode())==f['before']['sha256'],'whole predecessor inverse differs')
   roundtrip=inverse
   for edit in f['splices']:
    need(roundtrip.count(edit['old'])==1,'forward splice not unique')
    roundtrip=roundtrip.replace(edit['old'],edit['new'],1)
   need(roundtrip==current,'whole current roundtrip differs')
   integration.append(dict(source=ref(p),predecessor=f['before'],whole_roundtrip=True))
   if p.name=='BackgroundSession.java':
    block=f['splices'][0]['new'];marker='\n\n    static Cleanup reconcileBusiness('
    need(block.count(marker)==1,'complete coordinator boundary')
    coordinator=block[:block.index(marker)]+'\n'
    need(current.count(coordinator)==1,'current coordinator not exact')
  need(edit_count==5 and coordinator is not None,'exact five integration splices')
  cas=o/'BootstrapJournalCasHost.java';template=(own/'BootstrapJournalCasHost.template').read_text()
  need(template.count('/* CURRENT_COMPLETE_COORDINATOR */')==1,'CAS host port insertion')
  cas.write_text(template.replace('/* CURRENT_COMPLETE_COORDINATOR */',coordinator));generated=[ref(cas)]
  ev=json.loads((own/'ACTUAL-EVIDENCE.json').read_text())
  need(ev['schema']=='hepta.bootstrap-profile-fixed-original-inputs.v1' and len(ev['files'])==14,'fixed actual evidence closure')
  for r in ev['files']:
   read_ref(r);need(r['path'] not in actual_before,'duplicate evidence');actual_before[r['path']]=r
  raw=Path(ev['raw_root']);facts=ev['facts'];read_ref(facts)
  need(facts['path'] in actual_before and facts['sha256']=='fb187c2dcefc0f76d4267c6e2ef92c7c4943af80d307f05aeed5f3ff503be831','actual facts identity')
  facts_object=json.loads(read_ref(facts));expected={str(raw/'private'/p) for p in facts_object['files']}|{str(raw/'recents.raw'),str(raw/'sockets.raw'),facts['path']}
  need(set(actual_before)==expected and len(facts_object['files'])==11,'exact original eleven plus recents/socket/facts')
  classes=o/'classes';classes.mkdir()
  need(s/BACKGROUND/'BootstrapRecoveryOrigin.java' in java_files and s/BACKGROUND/'BootstrapProfileAbsenceRecovery.java' in java_files,'both complete current pure contracts required in parent')
  extra=[own/'BootstrapAppRecoveryHost.java',cas]
  need(not set(extra)&set(java_files),'duplicate current compile source')
  compiled=[ref(p) for p in java_files+extra]
  prefix=recipe[:recipe.index('-d')+1]
  compile_argv=prefix+[str(classes)]+list(map(str,java_files+extra))
  java=str((a.java_home/'bin/java').resolve());cp=str(classes)+os.pathsep+jar['path']
  commands=[('compile',compile_argv),('origin-and-current-absence',[java,'-ea','-cp',cp,'org.trillionnium.hepta.background.BootstrapAppRecoveryHost',str(raw),facts['path']]),
   ('journal-cas',[java,'-ea','-cp',cp,'org.trillionnium.hepta.local.BootstrapJournalCasHost',str(raw/'private/background-session.active.json')])]
  result.update(source_inputs=source_before,actual_evidence_inputs=actual_before,parent_evidence=evidence,compiled_sources=compiled,generated_sources=generated,
   integration_proof=integration,coordinator_method_sha256=sha(coordinator.encode()),same_current_parent=True,old_parent_suites_reexecuted=False,strict_release8=True,compiled_java_source_count=len(compiled),parent_java_source_count=len(java_files))
  for name,argv in commands:
   started=time.monotonic_ns();run=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=120)
   stdout=o/(name+'.stdout');stderr=o/(name+'.stderr');stdout.write_bytes(run.stdout);stderr.write_bytes(run.stderr)
   row=dict(name=name,argv=argv,exit_code=run.returncode,started_monotonic_ns=started,finished_monotonic_ns=time.monotonic_ns(),stdout=ref(stdout),stderr=ref(stderr))
   if name!='compile' and run.returncode==0:
    parsed=json.loads(run.stdout);child=o/(name+'.json');child.write_text(json.dumps(parsed,ensure_ascii=False,indent=2)+'\n');row['result']=ref(child);result[name]=parsed
   result['stages'].append(row)
   if run.returncode:break
  result['source_inputs_after']={p:ref(p) for p in source_before};result['actual_evidence_after']={p:ref(p) for p in actual_before}
  result['inputs_unchanged']=source_before==result['source_inputs_after'] and actual_before==result['actual_evidence_after'] and generated==[ref(cas)]
  result['compiled_classes']=[dict(path=str(p.relative_to(classes)),bytes=p.stat().st_size,sha256=ref(p)['sha256']) for p in sorted(classes.rglob('*.class'))]
  complete=len(result['stages'])==3 and all(x['exit_code']==0 for x in result['stages'])
  if complete:
   v=result['origin-and-current-absence'];c=result['journal-cas']
   need(v['passed'] is True and v['cases']==48 and v['assertions']==64 and v['actual_eleven_files_verified']==11 and v['actual_current_socket_and_recents_refused'] is True
    and v['startup_and_absence_positive_fixtures_are_counterfactual'] is True and v['device_cleanup_claimed'] is False,'actual origin gate contract')
   need(c['all_pass'] is True and c['cases']==19 and c['current_complete_production_member_executed'] is True and c['android_file_process_ports_synthetic'] is True
    and c['real_file_deletions']==0 and c['device_cleanup_claimed'] is False,'actual CAS gate contract')
  result['all_pass']=complete and result['inputs_unchanged']
 except BaseException as e:
  result['error']=type(e).__name__+': '+str(e);result['traceback']=traceback.format_exc()
  if source_before:
   result['source_inputs']=source_before
   try:result['source_inputs_after']={p:ref(p) for p in source_before}
   except Exception as changed:result['source_after_error']=str(changed)
 result_path=o/'RESULT.json';result_path.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps(dict(result=ref(result_path),all_pass=result['all_pass'],error=result.get('error'),stages=[dict(name=x['name'],exit_code=x['exit_code']) for x in result['stages']])))
 return 0 if result['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
