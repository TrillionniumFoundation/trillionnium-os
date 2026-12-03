"""Run the real14 failed gates, four validator gates and three actual parents."""
from pathlib import Path
import ast,concurrent.futures,hashlib,importlib,json,os,subprocess,sys,time,traceback
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1');F=R/'hostfix-r3';S=F/'source'
O=F/'focused-r1';G=O/'gates';OLD=R/'full185-run-r2/collection/gates'
B=Path('/home/qq/hepta-razr-root1876-20261129');J=B/'toolchains/jdk-17.0.21+9';JSON=B/'toolchains/json-20240303.jar'
FAILED={'mobi047-native-packaging','qualification-scope','owner-authorization','ime-submit','fixed-intent-integration','task-completion','calculator-completion-pure','observation-collection','profile-permission-ui','notes-fixed-intent-fresh','native-xiaomi-preview-navigation','native-calendar-final-input','mobi-notes-prompt','native-xiaomi-ordinary-preview'}
VALIDATORS={'private-write-timing','native-calendar-crop-candidates','native-ctrip-city-probe','native-ctrip-post-effect-read'}
PARENTS={'xiaomi-vl-automatic','xiaomi-home-initial-sampling','native-calendar-projection'}
DEPENDENT={'native-calendar-crop-candidates','mobi-notes-prompt','native-xiaomi-ordinary-preview'}
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b)
 return ref(p)
def snap():return [dict(path=p.relative_to(S).as_posix(),**pin(p.read_bytes()))for p in sorted(S.rglob('*'))if p.is_file()]
os.umask(0o077);need(os.getuid()==1000 and O.is_dir()and not G.exists(),'ordinary UID and fresh focus gates');G.mkdir(mode=0o700)
manifest=json.loads((F/'SOURCE-MANIFEST.json').read_bytes());before=snap();need(before==manifest['files'] and len(before)==3864,'exact complete focused source')
oldraw=(OLD/'HOST-CHECKS.json').read_bytes();need(pin(oldraw)==dict(bytes=1162333,sha256='b593d67314ae3381da6c4168594505088249165503b130176a83542aa2ffab96'),'whole actual185 original command inventory')
old=json.loads(oldraw);need(len(old['checks'])==185,'complete185 actual executed command inventory');selected=FAILED|VALIDATORS|PARENTS;rows=[r for r in old['checks']if r['name']in selected];need(len(rows)==len(selected)==21,'closed21 focused commands')
source=(S/'tools/run_host_checks.py').read_bytes();need(pin(source)==dict(bytes=148333,sha256='4e1b9b1b3efa1b6c26d9ecbcc878772121114cbd63ce09093b4d85d018d4c584'),'unchanged original driver/validators')
driver=ast.parse(source);main=next(n for n in driver.body if isinstance(n,ast.FunctionDef)and n.name=='main')
timeouts={}
for node in ast.walk(main):
 if isinstance(node,ast.Call)and isinstance(node.func,ast.Name)and node.func.id=='run'and node.args and isinstance(node.args[0],ast.Constant)and isinstance(node.args[0].value,str):
  timeouts[node.args[0].value]=next((ast.literal_eval(k.value)for k in node.keywords if k.arg=='timeout'),180)
def actual_command(row):return [str(v).replace(str(R/'source'),str(S)).replace(str(OLD),str(G))for v in row['argv']]
commands=[dict(name=r['name'],argv=actual_command(r),timeout_seconds=timeouts.get(r['name'],180),original_command=r['argv'])for r in rows]
save(O/'COMMANDS.json',dict(commands=commands,source_manifest=ref(F/'SOURCE-MANIFEST.json'),original_command_inventory=ref(OLD/'HOST-CHECKS.json'),original_driver=ref(S/'tools/run_host_checks.py'),parallel_limit=4,per_case_private_tmp=True,phone_operations=0))
envbase=dict(os.environ,PATH=str(J/'bin')+':/usr/bin:/bin',JAVA_HOME=str(J),PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','PYTHONPATH'):envbase.pop(key,None)
def run_one(row):
 name=row['name'];tmp=O/'tmp'/name;tmp.mkdir(parents=True,mode=0o700);env=dict(envbase,TMPDIR=str(tmp));start=time.monotonic();error=None
 try:
  value=subprocess.run(row['argv'],cwd=S,env=env,capture_output=True,timeout=row['timeout_seconds']);code=value.returncode;stdout=value.stdout;stderr=value.stderr
 except subprocess.TimeoutExpired as e:code=124;stdout=e.stdout or b'';stderr=e.stderr or b'';error='original case deadline exceeded'
 except BaseException:code=125;stdout=b'';stderr=traceback.format_exc().encode();error='focused orchestration failure'
 a=save(G/(name+'.stdout'),stdout);b=save(G/(name+'.stderr'),stderr)
 result=dict(name=name,argv=row['argv'],timeout_seconds=row['timeout_seconds'],exit_code=code,elapsed_seconds=time.monotonic()-start,stdout=a,stderr=b,tmpdir=str(tmp),error=error)
 save(G/(name+'.EXECUTION.json'),result);print(json.dumps(dict(name=name,exit_code=code,elapsed_seconds=result['elapsed_seconds'])),flush=True);return result
results=[]
for dependent in (False,True):
 group=[r for r in commands if(r['name']in DEPENDENT)==dependent]
 with concurrent.futures.ThreadPoolExecutor(max_workers=4)as pool:
  for value in pool.map(run_one,group):results.append(value)
byname={r['name']:r for r in results};need(len(byname)==21,'each focused command actually executed once')
sys.path.insert(0,str(S/'tools'));report=dict(source_inputs=before,checks=results);validated=[];errors=[]
def validate(label,name,fn):
 os.environ['TMPDIR']=byname[name]['tmpdir']
 try:
  need(byname[name]['exit_code']==0,'actual gate must pass before validator');v=fn();validated.append(dict(name=label,passed=True,result=v))
 except BaseException:errors.append(dict(name=label,error=traceback.format_exc()))
def recorded_run(name,argv,timeout=180):
 row=byname[name];expected=[str(x)for x in argv];need(expected==row['argv']and row['exit_code']==0 and timeout==row['timeout_seconds'],'same actual original command and successful execution');return subprocess.CompletedProcess(expected,0,Path(row['stdout']['path']).read_bytes(),Path(row['stderr']['path']).read_bytes())
def private_write():
 module=importlib.import_module('private_write_timing_checks');module.run_checks(S,G,recorded_run,report,J);return report['private_write_timing_gate']
validate('private-write-timing outer','private-write-timing',private_write)
for label,name,module,func in [('calendar-crop outer','native-calendar-crop-candidates','host_gate083','calendar_crop_current'),('ctrip-city outer','native-ctrip-city-probe','host_gate085','city'),('ctrip-post-effect outer','native-ctrip-post-effect-read','host_gate086','ctrip_read')]:
 validate(label,name,lambda module=module,func=func:getattr(importlib.import_module(module),func)(S,G,J,JSON,before))
def mobi():
 blocks=[n for n in main.body if isinstance(n,ast.Try)];need(len(blocks)==1,'one original gate block')
 nodes=[n for n in blocks[0].body if 526<=n.lineno and n.end_lineno<=553];need(nodes and nodes[0].lineno==526,'exact original Mobi receipt statements')
 ns=dict(ROOT=S,out=G,report=report,hashlib=hashlib,json=json,_current114_readonly=importlib.import_module('current115_host_provenance'))
 exec(compile(ast.fix_missing_locations(ast.Module(body=nodes,type_ignores=[])),str(S/'tools/run_host_checks.py'),'exec'),ns)
 return report['mobi047_native_gate']
validate('mobi047 original receipt statements','mobi047-native-packaging',mobi)
def permission():
 r=json.loads((G/'profile-permission-ui/RESULT.json').read_bytes());need(r['schema']=='hepta.permission-ui-host.v1' and r['all_pass']is True and r['source_inputs_unchanged']is True and r['java_release_api_check']is True and r['phone_contacted']is False and r['android_adapters_compiled']is False,'original permission gate contract')
 for key,cases,assertions in [('checks',23,104),('late_ready_broker',11,22)]:
  v=r[key];need(v['all_pass']is True and type(v['cases'])is int and v['cases']==cases and type(v['assertions'])is int and v['assertions']==assertions and v['android_adapter_executed']is False and v['phone_contacted']is False,'original permission exact cases/assertions')
 return dict(result=ref(G/'profile-permission-ui/RESULT.json'),cases=34,assertions=126)
validate('permission original contract','profile-permission-ui',permission)
unchanged=snap()==before;result=dict(schema='hepta.current118.hostfix3.focused-execution.v1',passed=unchanged and all(r['exit_code']==0 for r in results)and not errors,source_manifest=ref(F/'SOURCE-MANIFEST.json'),failed14=sorted(FAILED),validator_gate_names=sorted(VALIDATORS),parent_gate_names=sorted(PARENTS),actual_gates=21,passed_gates=sum(r['exit_code']==0 for r in results),executions=results,validated=validated,validator_errors=errors,source_inputs_unchanged=unchanged,original_case_files_changed=False,phone_operations=0,canonical185_pass_claimed=False)
rr=save(O/'RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],actual_gates=21,passed_gates=result['passed_gates'],failed=[r['name']for r in results if r['exit_code']],validator_errors=[r['name']for r in errors])),flush=True)
raise SystemExit(0 if result['passed'] else 1)
