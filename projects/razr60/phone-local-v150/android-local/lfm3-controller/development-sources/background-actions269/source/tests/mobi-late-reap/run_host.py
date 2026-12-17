#!/usr/bin/env python3
"""mobi_late_reap final-JAR gate. Read-only actual phone artifacts; no phone calls."""
import argparse,hashlib,json,os,pathlib,subprocess,zipfile
B=pathlib.Path('/home/qq/hepta-razr-20261207-6a4173');P=pathlib.Path('/home/qq/hepta-razr-941a-20261205')
TASK='debd54f6192348c4bd3565b0cee3fa39';GEN='ac670f1d1c984008925e0d0f59240eb9';LOGICAL='0d49803e31ad4c08a043942c0206d4f1'
EXPORT_SHA='6970fa633b96b87154bdeb345461dfec90b1696cf3138f36c07cb9527817f23c'
BUSINESS_SHA='c58c519097d1a343bc68b9a07cb0f5bde0c27546a4ff47b1cf4c7ad1177dfe43'
CURRENT_SHA='78a791c770eca55df52cd5847e0fdbbc25999e6fdc04be838a557fb0c2aff2bd'
def sha(path):return hashlib.sha256(pathlib.Path(path).read_bytes()).hexdigest()
def pin(path,expected):
 p=pathlib.Path(path);assert p.is_file() and not p.is_symlink() and sha(p)==expected,(str(p),expected);return p
def write(path,data):path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
def main():
 a=argparse.ArgumentParser();a.add_argument('--compiled-app',type=pathlib.Path,required=True);a.add_argument('--out',type=pathlib.Path,required=True)
 a.add_argument('--source',type=pathlib.Path,default=pathlib.Path(__file__).resolve().parents[2])
 a.add_argument('--baseline-app',type=pathlib.Path,default=B/'integration159/build159-r1/compiled-app.jar')
 a.add_argument('--native-export',type=pathlib.Path,default=B/'model159-mobi-audit-r1/debd54-native-exact-r1/RESULT.json')
 a.add_argument('--current-worker',type=pathlib.Path,default=B/'model159-mobi-audit-r1/debd54-current-worker-read-r1')
 a.add_argument('--task-dir',type=pathlib.Path,default=B/'task155-originals'/f'{TASK}-r1/exact-task-originals/files/control-tasks'/TASK)
 a.add_argument('--java-home',type=pathlib.Path,default=P/'toolchains-audit-r1/jdk-17.0.21+9')
 a.add_argument('--android-jar',type=pathlib.Path,default=P/'toolchain-android-r1/platform-api36/android-36/android.jar')
 a.add_argument('--json-jar',type=pathlib.Path,default=P/'toolchains-audit-r1/json-20240303.jar')
 x=a.parse_args();x.out.mkdir(parents=True,exist_ok=False);report={'schema':'hepta.mobi160.late-reap-qualification.v1','passed':False,'phone_operations':0,'compiled_app':str(x.compiled_app),'compiled_app_sha256':sha(x.compiled_app),'stages':[]}
 def run(name,argv):
  p=subprocess.run(list(map(str,argv)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=45)
  (x.out/(name+'.stdout')).write_bytes(p.stdout);(x.out/(name+'.stderr')).write_bytes(p.stderr)
  report['stages'].append({'name':name,'argv':list(map(str,argv)),'exit_code':p.returncode})
  if p.returncode:raise RuntimeError(name+' failed: '+p.stderr.decode(errors='replace')[-3500:])
 try:
  pin(x.native_export,EXPORT_SHA);export=json.loads(x.native_export.read_text());files=export['files'];assert len(files)==35
  original={}
  for key,row in files.items():
   p=pin(row['path'],row['sha256']);assert p.stat().st_size==row['bytes'];original[str(p)]=row['sha256']
  task_files=sorted(p for p in x.task_dir.iterdir() if p.is_file());assert len(task_files)==32
  for p in task_files:assert not p.is_symlink();original[str(p)]=sha(p)
  pin(x.task_dir/'result.json',BUSINESS_SHA);pin(x.current_worker/'RESULT.json',CURRENT_SHA)
  current=json.loads((x.current_worker/'RESULT.json').read_text())
  manifest={}
  for key,rel in {'aggregate':f'files/runs/{GEN}/mobi047-task-terminal.json','worker':f'files/runs/{GEN}/mobi047-worker-terminal.json',
                  'pending':f'files/runs/{LOGICAL}/mobi047-task-pending.json','control':f'files/runs/{GEN}/control.ndjson'}.items():
   manifest[key]={k:files[rel][k] for k in ('path','bytes','sha256')}
  for key,name in [('identity','worker-generation.identity'),('terminal','mobi047-terminal.json')]:
   row=current['files'][name];p=pin(x.current_worker/name,row['sha256']);assert p.stat().st_size==row['bytes'];original[str(p)]=row['sha256']
   manifest[key]={'path':str(p),'bytes':p.stat().st_size,'sha256':row['sha256']}
  manifest['business']={'path':str(x.task_dir/'result.json'),'bytes':(x.task_dir/'result.json').stat().st_size,'sha256':BUSINESS_SHA}
  write(x.out/'BOUND-INPUTS.json',manifest);write(x.out/'ORIGINALS-BEFORE.json',original)
  # Native admission/cancellation/proof semantics remain byte-identical in the final JAR.
  prefixes=['org/trillionnium/hepta/local/'+n for n in ['WorkerGenerationProof','OwnedWorkerCancellation','Mobi047Contract','Mobi047ProcessSession','Mobi047Pins']]
  unchanged=[]
  with zipfile.ZipFile(x.baseline_app) as before,zipfile.ZipFile(x.compiled_app) as after:
   for name in before.namelist():
    if any(name==p+'.class' or name.startswith(p+'$') for p in prefixes):
     assert before.read(name)==after.read(name),name;unchanged.append(name)
  assert len(unchanged)>=12;report['unchanged_contract_classes']=unchanged
  native=x.source/'native/owned-generation.inc';assert sha(native)=='03a827537c6ebdb13cbeb66f8d79fcaa132dc4482626f1408151fffb5a9157ce'
  report['unchanged_native_generation_source_sha256']=sha(native)
  # The currently bound task UI is republished; no Activity retained by a callback.
  d=x.source/'src/org/trillionnium/hepta/local';main=(d/'MainActivity.java').read_text();session=(d/'LocalTaskSession.java').read_text()
  assert 'engine.cancelActiveFromUser(tasks::modelRecoveryPresentationChanged)' in main
  assert 'void modelRecoveryPresentationChanged(){main.post(new Runnable(){public void run(){publish();}});}' in session
  report['ui_notification_source_checked']=True;report['ui_render_or_live_android_io_executed']=False
  classes=x.out/'test-classes';classes.mkdir();test=pathlib.Path(__file__).with_name('MobiLateReapActualHostTest.java')
  cp=os.pathsep.join(map(str,[x.compiled_app,x.json_jar,x.android_jar]))
  run('compile-host-test',[x.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes,test])
  assert all(p.relative_to(classes).as_posix().startswith('org/trillionnium/hepta/local/MobiLateReapActualHostTest') for p in classes.rglob('*.class'))
  run('actual-contract-and-engine',[x.java_home/'bin/java','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.MobiLateReapActualHostTest',x.out/'BOUND-INPUTS.json',x.out/'HOST-CASES.json'])
  detail=json.loads((x.out/'HOST-CASES.json').read_text());assert detail['passed'] is True;report['cases']=detail['cases'];report['assertions']=detail['assertions']
  for p,digest in original.items():assert sha(p)==digest,p
  report.update(passed=True,original_files_unchanged=len(original),original_task_files=32,original_native_export_files=35,
    original_task_remains='blocked / cleanup unknown / not business success',live_late_reap_on_phone_verified=False,
    full_generation_helper_executed=False,test_sha256=sha(test),runner_sha256=sha(pathlib.Path(__file__)),host_cases_sha256=sha(x.out/'HOST-CASES.json'))
 except Exception as e:report['error']=str(e)
 write(x.out/'RESULT.json',report);print(json.dumps({'path':str(x.out/'RESULT.json'),'sha256':sha(x.out/'RESULT.json'),'passed':report['passed'],'cases':report.get('cases'),'error':report.get('error')},ensure_ascii=False))
 raise SystemExit(0 if report['passed'] else 1)
if __name__=='__main__':main()
