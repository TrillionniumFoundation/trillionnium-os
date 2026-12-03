"""Retry only the projection-dependent calendar gate in original order."""
from pathlib import Path
import ast,hashlib,importlib,json,os,subprocess,sys,time,traceback
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1');F=R/'hostfix-r3';S=F/'source';O=F/'focused-calendar-r2';G=O/'gates'
B=Path('/home/qq/hepta-razr-root1876-20261129');J=B/'toolchains/jdk-17.0.21+9';JAR=B/'toolchains/json-20240303.jar';OLD=R/'full185-run-r2/collection/gates'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def save(p,v):
 p.parent.mkdir(parents=True,exist_ok=True);b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode()
 with p.open('xb')as f:f.write(b)
 return ref(p)
def snap():return [dict(path=p.relative_to(S).as_posix(),**pin(p.read_bytes()))for p in sorted(S.rglob('*'))if p.is_file()]
os.umask(0o077);need(os.getuid()==1000 and not G.exists(),'ordinary UID and fresh output');G.mkdir(mode=0o700)
mf=ref(F/'SOURCE-MANIFEST.json');manifest=json.loads((F/'SOURCE-MANIFEST.json').read_bytes());before=snap();need(before==manifest['files'],'unchanged16-HOST source snapshot')
prior_path=F/'focused-r1/RESULT.json';prior_raw=prior_path.read_bytes();need(pin(prior_raw)==dict(bytes=34707,sha256='cf71d4afc72c0948a0641cfe3f9781b3dc4b28a33f59f0d42e94008ce5df9cd0'),'complete preserved focused failure')
prior=json.loads(prior_raw);need(prior['passed']is False and prior['actual_gates']==21 and prior['passed_gates']==20 and prior['source_manifest']==mf and not prior['validator_errors']and len(prior['validated'])==6 and prior['source_inputs_unchanged']is True and [r['name']for r in prior['executions']if r['exit_code']]==['native-calendar-final-input'],'only original parent scheduling failure remains')
for row in prior['executions']:
 for stream in ('stdout','stderr'):need(ref(Path(row[stream]['path']))==row[stream],'every initial actual gate stream retained')
failure=json.loads((F/'focused-r1/gates/native-calendar-final-input/RESULT.json').read_bytes());need(failure['error']=='ValueError: actual current projection gate must complete before final-input gate'and failure['commands']==[],'initial calendar failed before any child execution')
original=(OLD/'HOST-CHECKS.json').read_bytes();need(pin(original)==dict(bytes=1162333,sha256='b593d67314ae3381da6c4168594505088249165503b130176a83542aa2ffab96'),'actual185 command inventory unchanged')
names=['native-calendar-projection','native-calendar-final-input'];rows={r['name']:r for r in json.loads(original)['checks']if r['name']in names};need(set(rows)==set(names),'two original commands')
tmp=O/'tmp';tmp.mkdir(mode=0o700);os.environ['TMPDIR']=str(tmp);env=dict(os.environ,PATH=str(J/'bin')+':/usr/bin:/bin',JAVA_HOME=str(J),PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','PYTHONPATH'):env.pop(key,None)
results=[];errors=[];validators=[]
for name in names:
 argv=[str(x).replace(str(R/'source'),str(S)).replace(str(OLD),str(G))for x in rows[name]['argv']];timeout=180 if name==names[0] else 720;started=time.monotonic()
 try:
  process=subprocess.run(argv,cwd=S,env=env,capture_output=True,timeout=timeout);code=process.returncode;a=process.stdout;b=process.stderr
 except subprocess.TimeoutExpired as e:code=124;a=e.stdout or b'';b=e.stderr or b''
 result=dict(name=name,argv=argv,timeout_seconds=timeout,exit_code=code,stdout=save(G/(name+'.stdout'),a),stderr=save(G/(name+'.stderr'),b),elapsed_seconds=time.monotonic()-started)
 result['execution']=save(G/(name+'.EXECUTION.json'),result);results.append(result);print(json.dumps(dict(name=name,exit_code=code)),flush=True)
try:
 need(all(r['exit_code']==0 for r in results),'both actual parent and child must pass')
 sys.path.insert(0,str(S/'tools'));value=importlib.import_module('host_gate083').calendar(S,G,J,JAR,before);validators.append(dict(name='calendar-final-input original outer',passed=True,result=value))
except BaseException:errors.append(dict(name='calendar-final-input original outer',error=traceback.format_exc()))
unchanged=snap()==before;result=dict(schema='hepta.current118.hostfix3.calendar-dependent-retry.v1',passed=unchanged and all(r['exit_code']==0 for r in results)and not errors,source_manifest=mf,actual_gates=2,passed_gates=sum(r['exit_code']==0 for r in results),executions=results,validator_errors=errors,validated=validators,initial_focused_result=ref(prior_path),source_inputs_unchanged=unchanged,phone_operations=0,canonical185_pass_claimed=False)
rr=save(O/'RESULT.json',result)
if result['passed']:
 required=set(prior['failed14'])|set(prior['validator_gate_names']);latest={r['name']:r for r in prior['executions']if r['name']in required};latest[names[1]]=results[1]
 need(len(required)==len(latest)==18 and all(r['exit_code']==0 for r in latest.values()),'all original14 failures and four validator gates now really passed')
 closure=save(F/'FOCUSED-CLOSURE.json',dict(schema='hepta.current118.hostfix3.focused-remediation-closure.v1',passed=True,source_manifest=mf,initial_failed_focus=ref(prior_path),dependent_retry=rr,required_gate_count=18,original_failed_gate_count=14,original_validator_gate_count=4,latest_required_executions=[latest[k]for k in sorted(latest)],actual_original_validators_passed=prior['validated']+validators,all_required_actual_executions_passed=True,initial_failure_preserved=True,source_inputs_unchanged=True,phone_operations=0,canonical185_pass_claimed=False))
 result['closure']=closure
print(json.dumps(dict(result=rr,passed=result['passed'],errors=errors,closure=result.get('closure'))),flush=True)
raise SystemExit(0 if result['passed'] else 1)
