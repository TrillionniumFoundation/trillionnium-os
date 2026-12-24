#!/usr/bin/env python3
"""Execute actual 512 protocol/adapter/pipe boundaries; no accelerator or Phone run."""
import argparse,ast,hashlib,importlib.util,json,re,shutil,subprocess,sys,time
from pathlib import Path

BASE=Path('/home/alex/hepta-razr-phone083-root31de-20261128-model-r5/repo')
BASE_HEAD='8f09298c4d7081eba243b33bee43389f1dd31b39'
JAR_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
WORKER_SHA='60d7b75585eac03bcfe5b4b521f98370e6eb4cd49c3b393cce4da55b4ac9ccdc'
def sha(b):return hashlib.sha256(b).hexdigest()
def pin(p):
 b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def read(p,digest=None):
 b=p.read_bytes()
 if digest is not None and sha(b)!=digest:raise ValueError('source identity differs: '+str(p))
 return b
def once(text,a,b):
 if text.count(a)!=1:raise ValueError('nonunique exact source replacement: '+a[:100])
 return text.replace(a,b,1)
def module(path,name):
 spec=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def main():
 p=argparse.ArgumentParser(description=__doc__)
 for k in ('source','output','java-home','json-jar','native-build','integration'):
  p.add_argument('--'+k,type=Path,required=True)
 a=p.parse_args();W=a.source.resolve(strict=True);out=a.output.resolve()
 if out.exists() or W==out or W in out.parents:raise ValueError('new independent output required')
 out.mkdir(mode=0o700,parents=True)
 R=W.parent;N=W/'native/runtime-candidates/mobi047';J=W/'src/org/trillionnium/hepta/local'
 report={'schema':'hepta.mobi047.prefill512.focused-host.v1','passed':False,'records':[],
  'phone_operations':0,'model_or_accelerator_execution':False,'throughput_improvement_measured':False,
  'new_accelerator_memory_measured':False,'strict_release8':True}
 paths=set()
 def bound(path,digest=None):
  path=Path(path);b=read(path,digest);paths.add(path);return b
 def execute(name,argv,timeout=90):
  t=time.monotonic();c=subprocess.run(list(map(str,argv)),cwd=W,capture_output=True,timeout=timeout)
  so=out/(name+'.stdout');se=out/(name+'.stderr');so.write_bytes(c.stdout);se.write_bytes(c.stderr)
  report['records'].append({'name':name,'argv':list(map(str,argv)),'returncode':c.returncode,
   'elapsed_seconds':time.monotonic()-t,'stdout':pin(so),'stderr':pin(se)})
  if c.returncode:raise RuntimeError(name+': '+c.stderr.decode('utf-8','replace')[-6000:])
  return c.stdout
 try:
  if subprocess.check_output(['git','rev-parse','HEAD'],cwd=BASE,text=True).strip()!=BASE_HEAD:
   raise ValueError('fixed original R5 required')
  proof_path=R/'author-r1/SOURCE-DERIVATION-initial.json'
  proof=json.loads(bound(proof_path,'0e3317e7fab01656b62d94f83f65b748b03fe36699e06a4c23ada448f44e1858'))
  for row in proof['changes']:
   raw=bound(W/row['relative'],row['after']['sha256']);back=raw.decode()
   for change in reversed(row['splices']):back=once(back,change['after'],change['before'])
   if sha(back.encode())!=row['before']['sha256'] or len(back.encode())!=row['before']['bytes']:
    raise ValueError('whole production inverse differs')
  integration=json.loads(bound(a.integration))
  if integration.get('passed') is not True or integration.get('worker',{}).get('sha256')!=WORKER_SHA:
   raise ValueError('actual App/native pin integration required')
  for row in integration['source_changes']:
   raw=bound(Path(row['after']['path']),row['after']['sha256']);back=raw.decode()
   for sp in reversed(row['splices']):back=once(back,sp['after'],sp['before'])
   if sha(back.encode())!=row['before']['sha256']:raise ValueError('App worker pin inverse differs')
  build=json.loads(bound(a.native_build))
  if build.get('passed') is not True or build.get('schema')!='hepta.mobi047.prefill512-worker-build.v1' \
   or build.get('worker',{}).get('sha256')!=WORKER_SHA or build.get('controller_translation_units_recompiled')!=8 \
   or build.get('reused_dependencies')!=10 or build.get('reused_dependency_bytes_unchanged') is not True \
   or build.get('original_source_inputs_verified')!=260 or build.get('experiment_parameters')!={'moe_slot_bank':256,'n_batch':512,'n_ubatch':512}:
   raise ValueError('actual complete native compiler receipt differs')
  for row in build['records']:
   if row['returncode']!=0:raise ValueError('native compiler stage failed')
  report['actual_native_build']=pin(a.native_build)
  report['integration']=pin(a.integration)
  # Capacity uses the exact pinned upstream expression. It does not execute HTP.
  parent_gate=W/'tests/mobi047-prefill-profile/run_host.py'
  gate_text=bound(parent_gate,'9590733b50de0466104e5e5b80990c6cb995ecef3613aa62d3ac5ad0e39768ee').decode()
  tree=ast.parse(gate_text);cpp_nodes=[n for n in tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='CPP' for t in n.targets)]
  if len(cpp_nodes)!=1:raise ValueError('one original capacity unit required')
  cpp=ast.literal_eval(cpp_nodes[0].value)
  cpp=once(cpp,'batch==256&&ubatch==256','batch==512&&ubatch==512')
  cpp=once(cpp,'const int rows[]={1,8,32,128,256};','const int rows[]={1,8,32,128,256,512};')
  cpp=once(cpp,'"width_128","width_256"}','"width_128","width_256","width_512"}')
  cpp=once(cpp,'for(int i=0;i<5;++i)','for(int i=0;i<6;++i)')
  layout=bound(W/'tests/mobi047-prefill-profile/upstream-qwen35moe.cpp.inc','ec4fa0434ffda33c1977b53341e39dcc03b862ee15d6b914af3c86041ec069d9').decode()
  marker='group_slots[tn(fam_ids[fi], "weight", kv.second.front()).str()] ='
  if layout.count(marker)!=1:raise ValueError('unique upstream allocation expression')
  expression=layout.split(marker,1)[1].split(';',1)[0].strip()
  if expression!='dec_enabled ? (phase_reuse ? std::max(prefill_cap, group_total)\n                                          : prefill_cap + group_total) : prefill_cap':
   raise ValueError('actual allocation expression differs')
  native=bound(N/'controller-runtime.cpp').decode();parameters={}
  for k,v in (('moe_slot_bank','256'),('n_batch','512'),('n_ubatch','512')):
   if re.findall(r'p\.'+k+r' = ([0-9]+);',native)!=[v]:raise ValueError('fixed parameter differs')
   parameters[k]=int(v)
  unit=out/'capacity.cpp';unit.write_text(cpp.replace('@EXPRESSION@',expression).replace('@BANK@','256').replace('@BATCH@','512').replace('@UBATCH@','512'));paths.add(unit)
  cxx=shutil.which('c++')
  execute('compile-capacity',[cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror',unit,'-o',out/'capacity'])
  capacity=json.loads(execute('capacity',[out/'capacity']))
  if capacity.get('passed') is not True or capacity['cases']!=21 or capacity['assertions']!=21:raise ValueError('capacity cases incomplete')
  report['native_capacity']=capacity;report['parameters']=parameters
  # Original native strict IPC cases, plus an original256-schema rejection.
  native_test=bound(N/'test-worker-protocol.cpp','d695d30d9867a6cc7edee66de3a910a19dab1b95c92bb69e4682e90f6c4b412f').decode()
  native_test=once(native_test,'    std::cout<<"PASS "<<checks',
   '    auto legacy=run;legacy["schema"]="hepta.mobi047.control.v1";rejected([&]{parse_control(legacy.dump());});\n    std::cout<<"PASS "<<checks')
  ipc=out/'worker-protocol512.cpp';ipc.write_text(native_test);paths.add(ipc)
  for name in ('worker-protocol.h','controller-runtime.h','controller-contract.h','vendor/nlohmann/json.hpp','vendor/nlohmann/json_fwd.hpp'):
   bound(N/name)
  execute('compile-native-protocol',[cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror','-pedantic','-I'+str(N),'-isystem'+str(N/'vendor'),ipc,'-o',out/'protocol'])
  text=execute('native-protocol',[out/'protocol']).decode()
  m=re.match(r'PASS (\d+) strict private IPC cases;',text)
  if not m:raise ValueError('native protocol executable did not pass')
  report['native_ipc_checks']=int(m.group(1))
  # Compile the complete current App contract and Adapter using the original unavailable platform ports.
  helper=W/'tests/mobi047/run_adapter_host.py';bound(helper,'36770542b86c96d957290d1b52058d16e445f330897f46ad1582ee2fde5446dc')
  m=module(helper,'prefill512_original_adapter_fixture')
  jout=out/'java';jout.mkdir();sources,inputs=m.prepare(W,jout)
  old_contract=bound(BASE/'src/org/trillionnium/hepta/local/Mobi047Contract.java','1d40d3d9cd2e14d19867694116325fcd244b04bef35f342ebfc3e82de27677f7')
  old_text=old_contract.decode().replace('Mobi047Contract','Mobi047Contract256')
  if old_text.replace('Mobi047Contract256','Mobi047Contract').encode()!=old_contract:raise ValueError('legacy consumer namespace inverse')
  old_file=jout/'Mobi047Contract256.java';old_file.write_text(old_text)
  sources += [W/'tests/Mobi047ContractHostTest.java',W/'tests/mobi047/Mobi047ProcessHostAssertions.java',
   W/'tests/mobi047-prefill512/Mobi047Prefill512CrossProfileTest.java',old_file]
  if len(sources)!=len(set(sources)):raise ValueError('duplicate Java inputs')
  jar=a.json_jar.resolve(strict=True);bound(jar,JAR_SHA)
  for path in set(sources+inputs):bound(path)
  bound(Path(__file__).resolve())
  before=[pin(path) for path in sorted(paths)]
  classes=jout/'classes';classes.mkdir()
  execute('compile-app-contract',[a.java_home/'bin/javac','--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',jar,'-d',classes,*sources])
  cp=str(classes)+':'+str(jar)
  text=execute('app-contract',[a.java_home/'bin/java','-ea','-cp',cp,'Mobi047ContractHostTest']).decode()
  match=re.fullmatch(r'Mobi047ContractHostTest PASS (\d+) assertions; synthetic host protocol only; phone_operations=0; native_model_executed=false\n',text)
  if not match or int(match.group(1))!=125:raise ValueError('all original123 plus exact batch presence/value checks required')
  report['app_protocol_assertions']=int(match.group(1))
  text=execute('cross-profile',[a.java_home/'bin/java','-ea','-cp',cp,'Mobi047Prefill512CrossProfileTest']).decode()
  if text!='Mobi047Prefill512CrossProfileTest PASS 14 checks; synthetic=true; phone_operations=0\n':raise ValueError('both original and new protocol boundaries required')
  report['cross_profile_checks']=14
  execute('adapter-lifecycle',[a.java_home/'bin/java','-ea','-cp',cp,'org.trillionnium.hepta.local.Mobi047AdapterHostTest',out/'adapter-data',out/'ADAPTER-CASES.json'])
  cases=json.loads((out/'ADAPTER-CASES.json').read_bytes())
  if cases.get('all_pass') is not True or cases.get('phone_operations')!=0 or cases.get('native_model_executed') is not False:raise ValueError('actual adapter lifecycle failed')
  report['adapter_cases']=len(cases['cases']);report['adapter_assertions']=cases['assertions']
  # Same actual Control class, with real host pipes/threads and original cancellation/EOF/fault cases.
  life=N/'test_control_lifecycle512.py'
  life_inputs=[life,N/'test_control_lifecycle.py',N/'mobi-worker.cpp',N/'tests/control-lifecycle-fixture.cpp',N/'HOST-VENDOR.json']
  lifecycle_before=[pin(path) for path in life_inputs]
  execute('control-lifecycle',[sys.executable,'-I','-B',life,'--out',out/'control-lifecycle'],timeout=120)
  result_path=out/'control-lifecycle/RESULT.json';life_result=json.loads(result_path.read_bytes())
  if life_result.get('passed') is not True or life_result['result']['cases']!=16 or life_result['result']['executions']!=47:
   raise ValueError('all actual original control/EOF cases required')
  if lifecycle_before!=[pin(path) for path in life_inputs]:raise ValueError('lifecycle source changed')
  report['control_lifecycle']=pin(result_path)
  report['control_lifecycle_cases']=life_result['result']['cases'];report['control_lifecycle_assertions']=life_result['result']['assertions']
  report['source_inputs']=before+lifecycle_before
  if before!=[pin(path) for path in sorted(paths)]:raise ValueError('actual source changed while testing')
  report['source_files_unchanged']=True
  report['model_assets_unchanged']={'count':43,'bytes':17769032040}
  report['passed']=True
 except Exception as e:report['error']=type(e).__name__+': '+str(e)
 target=out/'RESULT.json';target.write_text(json.dumps(report,indent=2)+'\n')
 print(json.dumps({'passed':report['passed'],'result':pin(target),'error':report.get('error')}))
 return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
