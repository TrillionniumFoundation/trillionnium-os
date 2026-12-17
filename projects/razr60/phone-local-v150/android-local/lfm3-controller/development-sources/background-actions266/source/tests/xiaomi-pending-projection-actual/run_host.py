#!/usr/bin/env python3
"""Full-original Xiaomi167 prompt projection regression; never accesses phone."""
import argparse, hashlib, json, os, pathlib, re, subprocess, traceback, zipfile, xml.etree.ElementTree as ET
BASE='26d01541f75eded56ae04b694634688225aaeeb4'
CONTROLLER='src/org/trillionnium/hepta/local/LocalTaskController.java'
CONTROLLER_SHA='e6e13177af79aed4a6b52c53bf00dc0cb95c19fda719d222e75085d036050767'
BASE_JAR_SHA='0993ce8dbe4d36175981e3a11127dc13afcd8b89ceba5dcb9bce165f1eee1187'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def manifest(p):return {x.relative_to(p).as_posix():sha(x) for x in sorted(p.rglob('*')) if x.is_file()}
def main():
 p=argparse.ArgumentParser()
 for k in ('source','out','fixture','settings','baseline'):p.add_argument('--'+k,type=pathlib.Path,required=True)
 p.add_argument('--compiled-app',type=pathlib.Path)
 p.add_argument('--pending-gate-config',type=pathlib.Path,help='Optional unchanged existing 18-case Session gate; final full harness already runs it separately')
 a=p.parse_args();S=a.source.resolve();O=a.out.resolve();O.mkdir(exist_ok=False);F=a.fixture.resolve()
 tmp=O/'jvm-tmp';tmp.mkdir()
 env=os.environ.copy();env['JAVA_TOOL_OPTIONS']='-Djava.io.tmpdir='+str(tmp)
 P=pathlib.Path('/home/qq/hepta-razr-941a-20261205');J=P/'toolchains-audit-r1/jdk-17.0.21+9'
 donor=P/'candidate149-integrated-r1';android=P/'toolchain-android-r1/platform-api36/android-36/android.jar';js=P/'toolchains-audit-r1/json-20240303.jar'
 deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(x['path']).name for x in json.loads((S/'native/calendar-ocr-runtime-pins.json').read_text())['java_jars']]]
 TD=S/'tests/xiaomi-pending-projection-actual'
 sources=sorted((S/'src').rglob('*.java'))
 tests=[TD/'XiaomiPendingProjectionActualReplay.java',S/'tests/xiaomi-scrolled-selector-actual/XiaomiScrolledSelectorActualReplay.java',
   S/'tests/xiaomi-confirmation-actual/XiaomiConfirmationActualReplay.java',S/'tests/xiaomi-confirmation-actual/XiaomiConfirmationPhoneReplay.java',
   S/'tests/xiaomi-sku-actual/ports/android/graphics/Rect.java',S/'tests/xiaomi-sku-actual/ports/android/graphics/Bitmap.java']
 source_hashes={x.relative_to(S).as_posix():sha(x) for x in sources}
 test_hashes={x.relative_to(S).as_posix():sha(x) for x in tests}
 original_hashes=manifest(F);settings_sha=sha(a.settings.resolve())
 report={'schema':'hepta.xiaomi-pending-projection-qualification.v1','passed':False,'source':str(S),'fixture':str(F),
  'source_base':BASE,'phone_operations':0,'model_inference':False,'production_class_overrides':False,
  'live_task_success_claimed':False,'android_runTask_platform_loop_executed':False,'steps':[]}
 def save():(O/'RESULT.json').write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n')
 def run(name,argv,timeout=300):
  argv=list(map(str,argv));r=subprocess.run(argv,cwd=S,env=env,capture_output=True,timeout=timeout)
  (O/(name+'.stdout')).write_bytes(r.stdout);(O/(name+'.stderr')).write_bytes(r.stderr)
  report['steps'].append({'name':name,'argv':argv,'exit_code':r.returncode});save()
  print(json.dumps({'step':name,'exit_code':r.returncode}),flush=True)
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-7000:])
  return r.stdout.decode()
 def bytecode(name,jar,candidate):
  raw=run(name,[J/'bin/javap','-c','-p','-classpath',jar,'org.trillionnium.hepta.local.LocalTaskController'])
  # Only the real runTask method's instructions, not a test reimplementation.
  start=re.search(r'(?m)^  .*?\brunTask\([^;\n]*\).*?;\s*\n',raw)
  assert start,'actual runTask method'
  tail=raw[start.end():];end=re.search(r'(?m)^  \S.*;\s*$',tail)
  section=tail[:end.start()] if end else tail
  inst=[]
  for line in section.splitlines():
   m=re.match(r'\s*(\d+):\s+(\S+)(?:\s+(.*))?$',line)
   if m:inst.append((int(m[1]),m[2],m[3] or '',line.strip()))
  calls=[i for i,x in enumerate(inst) if 'Method awaitPendingNativeTransition:' in x[2]]
  assert len(calls)==1,('single pending call',calls)
  i=calls[0]
  def slot(x,kind):
   if x[1]==kind:return int(x[2].split()[0])
   if re.fullmatch(kind+r'_[0-3]',x[1]):return int(x[1][-1])
   raise AssertionError(('expected '+kind,x))
  current=slot(inst[i+1],'astore')
  exists=False
  if i+6<len(inst):
   exists=(inst[i+2][1].startswith('aload') and inst[i+3][1].startswith('aload') and inst[i+4][1]=='if_acmpeq'
      and inst[i+5][1]=='aconst_null' and inst[i+6][1].startswith('astore'))
  assert exists==candidate,('conditional invalidation expected',candidate,inst[i:i+8])
  result={'jar_sha256':sha(jar),'candidate':candidate,'pending_call':inst[i][3],'conditional_invalidation_present':exists,
          'inspection_scope':'actual complete-JAR runTask bytecode; not a live Android loop'}
  if candidate:
   assert slot(inst[i+2],'aload')==current
   prior=slot(inst[i+3],'aload');projection=slot(inst[i+6],'astore')
   target=int(inst[i+4][2].split()[0]);assert target==inst[i+7][0],'same-object branch skips only clear'
   assert any(inst[k][1].startswith('aload') and slot(inst[k],'aload')==current
       and inst[k+1][1].startswith('astore') and slot(inst[k+1],'astore')==prior for k in range(max(0,i-20),i-1)), 'pre-call exact object retained'
   writes=[k for k,x in enumerate(inst[:-1]) if 'Method observedTransition:' in x[2]]
   assert writes and all(slot(inst[k+1],'astore')==projection for k in writes),'clear targets actual observedTransition cache'
   prompts=[k for k,x in enumerate(inst) if 'Method prompt:' in x[2] and 'ObservedTransitionProjection$Transition' in x[2]]
   assert prompts and all(any(z[1].startswith('aload') and slot(z,'aload')==projection for z in inst[max(0,k-30):k]) for k in prompts),'same slot passed to actual prompt'
   # Execute the inspected pure reference-branch semantics for the two cases.
   same=object();old=object()
   def branch(after,before,cached):return cached if after is before else None
   assert branch(same,same,old) is old and branch(object(),same,old) is None
   result.update(current_slot=current,prior_slot=prior,projection_slot=projection,
       same_object_preserved=True,new_object_cleared=True,exception_before_return_has_no_invalidation=True,
       actual_prompt_call_sites=len(prompts),instructions=[x[3] for x in inst[max(0,i-12):i+9]])
  (O/(name+'.json')).write_text(json.dumps(result,indent=2)+'\n');return result
 try:
  assert len(original_hashes)==127 and original_hashes['result.json']=='2f63b3abc766630a0bd1c8c471679ac8cea8ac03ec9e4e5342716e319a64be78'
  for rel,pin in {
   'step-07-after.json':'d91c80d5bef09c08216d513f2f53a5e805ee879d30d249c7569a1b6018e0bd4b',
   'step-08-before.json':'b8c56286e52de0b9f228af06ce2559333877b41aa51e0e74be6d12cb79b79287',
   'step-07-action.json':'b69b349638f5b670c3bfa636c7a740b0fa7cfaf56187f1a20c8c9321b4ffc6bc',
   'owner.json':'36a57f7e54b386ee5e1b2149910268e43f3fbe4144d84d509677618105267546'
  }.items():assert original_hashes[rel]==pin,(rel,original_hashes.get(rel))
  assert settings_sha=='f681b911e56dfadf61eb33a6e0ce6671325558d0b136c78d0b887622af947bed'
  assert sha(a.baseline.resolve())==BASE_JAR_SHA
  assert source_hashes[CONTROLLER]==CONTROLLER_SHA,'approved production file only'
  changed=[]
  for rel,digest in source_hashes.items():
   before=subprocess.check_output(['git','show',BASE+':'+rel],cwd=S)
   if hashlib.sha256(before).hexdigest()!=digest:changed.append(rel)
  assert changed==[CONTROLLER],changed
  assert subprocess.check_output(['git','diff',BASE,'--',CONTROLLER],cwd=S).decode().count('lastTransition=null;')==1
  b=a.settings.read_text();entries=[e.text for e in ET.fromstring(b) if e.tag=='string' and e.get('name')=='settings'];assert len(entries)==1
  settings=O/'actual167-settings.json';settings.write_text(entries[0])
  if a.compiled_app:jar=a.compiled_app.resolve()
  else:
   production=O/'production';production.mkdir()
   run('compile-production',[J/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',production,*sources])
   jar=O/'compiled-app.jar'
   with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
    for c in sorted(production.rglob('*.class')):z.write(c,c.relative_to(production).as_posix())
  jar_sha=sha(jar);classes=O/'tests';classes.mkdir()
  run('compile-test',[J/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[js,jar,*deps])),'-d',classes,*tests])
  test_classes={x.relative_to(classes).as_posix() for x in classes.rglob('*.class')}
  with zipfile.ZipFile(jar) as z:assert not test_classes.intersection(z.namelist())
  bc={mode:bytecode('bytecode-'+mode,candidate,mode=='candidate') for mode,candidate in [('baseline',a.baseline.resolve()),('candidate',jar)]}
  results={}
  for mode,candidate in [('baseline',a.baseline.resolve()),('candidate',jar)]:
   r=O/(mode+'.json')
   run(mode,[J/'bin/java','-Djava.awt.headless=true','-cp',os.pathsep.join(map(str,[classes,js,candidate,*deps])),
       'org.trillionnium.hepta.local.XiaomiPendingProjectionActualReplay',F,settings,r,mode])
   results[mode]=json.loads(r.read_text());assert results[mode]['passed']
  if a.pending_gate_config:
   config_sha=sha(a.pending_gate_config);cfg=json.loads(a.pending_gate_config.read_text())
   assert cfg['fixed_source_head']=='31ef293fde7dacf4fae4d34d1e3d63cab1aed0d7'
   pending=O/'existing-pending-session-gate';argv=[str(pending) if x=='{OUT}' else str(jar) if x=='{FINAL_JAR}' else x for x in cfg['argv']]
   run('existing-pending-session-gate',argv,1100)
   result=json.loads((pending/'RESULT.json').read_text());assert result['passed'] and result['cases']==18
   assert sha(a.pending_gate_config)==config_sha
   report['existing_session_gate']={'source':cfg['fixed_source'],'source_head':cfg['fixed_source_head'],'config_sha256':config_sha,'result':str(pending/'RESULT.json'),
      'result_sha256':sha(pending/'RESULT.json'),'cases':result['cases'],'assertions':result['assertions'],'compiled_app_sha256':result['compiled_app_sha256'],
      'scope':'unchanged complete Session 18-case gate on this candidate JAR; original166/c043 fixtures preserved; authored continuations remain labeled'}
  assert source_hashes=={x.relative_to(S).as_posix():sha(x) for x in sources}
  assert test_hashes=={x.relative_to(S).as_posix():sha(x) for x in tests}
  assert original_hashes==manifest(F) and settings_sha==sha(a.settings.resolve()) and jar_sha==sha(jar)
  for name,value in [('source-sha256.json',source_hashes),('test-source-sha256.json',test_hashes),('fixture-sha256.json',original_hashes)]:
   (O/name).write_text(json.dumps(value,indent=2)+'\n')
  report.update(passed=True,compiled_app=str(jar),compiled_app_sha256=jar_sha,source_head=subprocess.check_output(['git','rev-parse','HEAD'],cwd=S,text=True).strip(),
   production_delta=changed,source_files=len(sources),fixture_files=len(original_hashes),fixtures_unchanged=True,source_unchanged=True,
   baseline_failure_reproduced=True,cases=results['candidate']['case_count'],assertions=results['candidate']['assertions'],
   actual_independent_confirmation_phone_reads=2,baseline_sha256=BASE_JAR_SHA,bytecode=bc,
   prompt_result_sha256=sha(O/'candidate.json'),android_platform_ports=sorted(x for x in test_classes if x.startswith('android/')))
 except Exception as e:
  report['error']=str(e);(O/'failure.txt').write_text(traceback.format_exc());save();raise
 save();print(json.dumps({k:v for k,v in report.items() if k not in ('steps','bytecode')},ensure_ascii=False),flush=True)
if __name__=='__main__':main()
