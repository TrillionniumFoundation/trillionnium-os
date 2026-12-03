"""Run all original185 gates/outer validators against the actual119 frozen HOST closure."""
from pathlib import Path
import ast,hashlib,json,os,runpy,subprocess,sys,time,traceback
F=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r3');S=F/'source';O=F/'full185-run-r1'
B=Path('/home/qq/hepta-razr-root1876-20261129')
R118=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
R119=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
IMAGE='sha256:d66b366dac61b575bee2aef07e9c26e8070096fbe84a3d4d3eb0da069b5d76db'
NAME='hepta-current119-full185-e57dd0181fd1-r3';LABEL='current119-full185-e57dd0181fd1-r3'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def ref(p):
 need(p.is_absolute() and p.resolve(strict=True)==p and p.is_file() and not p.is_symlink() and p.stat().st_nlink==1,'whole regular HOST reference required')
 return dict(path=str(p),**pin(p.read_bytes()))
def save(p,v):
 raw=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as stream:stream.write(raw);stream.flush();os.fsync(stream.fileno())
 return ref(p)
def snapshot():return [dict(path=p.relative_to(S).as_posix(),**pin(p.read_bytes()))for p in sorted(S.rglob('*'))if p.is_file()]
os.umask(0o077);need(os.getuid()==1000 and not O.exists(),'ordinary UID and fresh complete185 output')
request=json.loads(sys.stdin.buffer.read());need(set(request)=={'source_manifest','prepare_result'},'explicit final119 preparation bindings')
manifest_path=F/'SOURCE-MANIFEST.json';manifest_ref=ref(manifest_path);need(manifest_ref==request['source_manifest'] and ref(F/'PREPARE-RESULT.json')==request['prepare_result'],'whole actual preparation refs')
manifest=json.loads(manifest_path.read_bytes());before=snapshot();need(before==manifest['files'] and len(before)==3867 and len(manifest['production_inputs'])==900 and manifest['version_code']==119,'complete immutable3867/900 current source')
prepare=json.loads((F/'PREPARE-RESULT.json').read_bytes());need(prepare['passed'] is True and prepare['source_manifest']==manifest_ref and prepare['host_changed_files']==32 and prepare['production_changes']==0 and prepare['production_classes']==1263,'complete32 helper/900 production proof')
compiler=json.loads((R119/'COMPILER-SOURCE-MANIFEST.json').read_bytes());need(manifest['actual_compiler_source_manifest']==ref(R119/'COMPILER-SOURCE-MANIFEST.json') and manifest['production_inputs']==compiler['production_inputs'],'exact actual119 full compiler binding')
sdk=runpy.run_path(str(S/'tools/current114_sdk.py'))['load'](S);need(sdk.receipt()==json.loads((F/'SDK-DEPENDENCY.json').read_bytes()) and ref(F/'SDK-DEPENDENCY.json')==manifest['actual_sdk119_dependency'],'actual1263 complete SDK with exact900 source join')
failures=manifest['original_failed_results']
for row in failures:need(ref(Path(row['path']))==row,'every old actual failure retained')
prior_path=F/'PRIOR-FAILURE-EVIDENCE.json';prior=json.loads(prior_path.read_bytes());missing=prior['missing_child_results'];need(all(not Path(p).exists() for p in missing),'original failed child absence retained')
historical_ref=prior['historical118_full185_pass'];need(ref(Path(historical_ref['path']))==historical_ref,'original118 pass retained as historical only')
template_path=F/'author/original185_collector.py';template=template_path.read_bytes();need(pin(template)==dict(bytes=18579,sha256='9e7566da7bcebf63f5f216c299e99a5bc24eb5910c1b86287862bce54d910e02'),'entire original185 collector author')
phone=S/'tools/phone076_checks.py';raw=phone.read_bytes();tree=ast.parse(raw);fn=next(x for x in tree.body if isinstance(x,ast.FunctionDef)and x.name=='run_checks');loops=[n for n in ast.walk(fn)if isinstance(n,ast.For)and any(isinstance(c,ast.Call)and isinstance(c.func,ast.Name)and c.func.id=='run'for c in ast.walk(n))];need(len(loops)==1,'one actual imported185 gate loop');line=loops[0].lineno
text=template.decode();edits=[('BASE=R/__FINAL_HOST_BASENAME__','BASE=Path('+repr(str(F))+')'),("OUT=BASE/'full-current185-final-r1'","OUT=BASE/'full185-run-r1/collection'"),('__HOST_MANIFEST_PIN__',repr({k:manifest_ref[k] for k in ('bytes','sha256')})),("manifest['version_code']==116","manifest['version_code']==119"),("manifest['production_inputs_count']==897","manifest['production_inputs_count']==900"),('production_inputs_count=897','production_inputs_count=900'),('actual_sdk116_dependency','actual_sdk119_dependency'),('current116185','current119185'),('current_version=116','current_version=119'),("{'bytes': 69203, 'sha256': 'a0c32e717130949fa627cd960ab9c9d685c5fd1f279792c08dc3f4ab4983a749'}",repr(pin(raw))),('module_loops[0].lineno==353','module_loops[0].lineno=='+str(line)),('"line":353','"line":'+str(line)),('original_loop_line=353','original_loop_line='+str(line)),('T=R/__FINAL_TMP_BASENAME__',"T=OUT/'tmp'")]
changes=[]
for a,b in edits:
 n=text.count(a);need(n>0,'exact collector binding seam');text=text.replace(a,b,n);changes.append(dict(before=a,after=b,count=n))
inverse=text
for e in reversed(changes):need(inverse.count(e['after'])==e['count'],'unique collector whole inverse');inverse=inverse.replace(e['after'],e['before'],e['count'])
need(inverse.encode()==template,'all original collector assertions,185 commands/timeouts and validator AST bodies retained');ast.parse(text)
collector=F/'author/collect_current119_full185.py';save(collector,text.encode())
binding=save(F/'author/COLLECTOR119-BINDINGS.json',dict(original=pin(template),original_ref=ref(template_path),candidate=ref(collector),edits=changes,whole_original_restored=True,assertions_removed=0,all_original185_commands_and_timeout_AST_preserved=True,phone_operations=0))
O.mkdir(mode=0o700)
save(O/'PREPARE-RESULT.json',dict(passed=True,source_manifest=manifest_ref,collector=ref(collector),collector_binding=binding,prior_failure_evidence=ref(prior_path),historical118_full185_pass=historical_ref,historical118_pass_is_not119_acceptance=True,source_files=3867,production_inputs=900,production_classes=1263,execution_order='original serial185; every original validator actually executed',phone_operations=0))
wrapper='''from pathlib import Path
import json,os,runpy,sys
out=Path(%r);prior_umask=os.umask(0o077)
status={s.split(':',1)[0]:s.split(':',1)[1].strip()for s in Path('/proc/self/status').read_text().splitlines()if ':'in s}
v=dict(uid=os.getuid(),gid=os.getgid(),pid=os.getpid(),pid_namespace=os.readlink('/proc/self/ns/pid'),network_interfaces=sorted(p.name for p in Path('/sys/class/net').iterdir()),CapEff=status['CapEff'],CapPrm=status['CapPrm'],CapBnd=status['CapBnd'],NoNewPrivs=status['NoNewPrivs'],previous_umask=prior_umask,umask=0o077)
assert v['uid']==1000 and v['gid']==1000 and v['pid']>1 and v['pid_namespace']!=%r and v['network_interfaces']==['lo']
assert all(int(v[k],16)==0 for k in ('CapEff','CapPrm','CapBnd'))and v['NoNewPrivs']=='1'
test=out/'private-mode-probe';test.mkdir();f=test/'file';f.write_bytes(b'HOST permission probe');v['new_directory_mode']=test.stat().st_mode&0o777;v['new_file_mode']=f.stat().st_mode&0o777
assert v['new_directory_mode']==0o700 and v['new_file_mode']==0o600
with(out/'CONTAINER-ISOLATION.json').open('x')as stream:json.dump(v,stream,sort_keys=True,indent=2)
sys.argv=[%r];runpy.run_path(sys.argv[0],run_name='__main__')
'''%(str(O),os.readlink('/proc/self/ns/pid'),str(collector))
save(O/'container_gate.py',wrapper.encode())
argv=['/usr/bin/docker','run','--rm','--name',NAME,'--pull=never','--init','--user','1000:1000','--cap-drop=ALL','--security-opt=no-new-privileges=true','--read-only','--network=none','--pids-limit=512','--memory=8589934592','--label=hepta.review='+LABEL,'--tmpfs','/tmp:rw,nosuid,nodev,size=1073741824,mode=1777','--env','PYTHONDONTWRITEBYTECODE=1','--env','PATH=/usr/bin:/bin']
for p in (Path('/usr/bin'),Path('/usr/lib'),Path('/usr/libexec'),Path('/usr/include'),Path('/usr/share'),Path('/etc/alternatives'),B,R118,R119,Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r1'),Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r2'),F):argv+=['--mount','type=bind,src='+str(p)+',dst='+str(p)+',readonly']
# Only the four exact public HOST failure logs are mounted; no whole job or
# private runtime state directory is exposed to the isolated compiler process.
for job_id in ('1a23cdb5205-e37d-5f03','1a23cf29336-e37d-60a5'):
 for name in ('stdout.log','stderr.log'):
  p=Path('/home/qq/.local/state/hepta-runtime-mac-worker/jobs')/job_id/name
  need(any(r['path']==str(p) and ref(p)==r for r in failures),'exact preserved failed preparation log')
  argv+=['--mount','type=bind,src='+str(p)+',dst='+str(p)+',readonly']
argv+=['--mount','type=bind,src='+str(O)+',dst='+str(O),IMAGE,'/usr/bin/python3.14','-I','-B',str(O/'container_gate.py')]
save(O/'DOCKER-REQUEST.json',dict(argv=argv,phone_operations=0,source_readonly=True,network_none=True,host_pid_not_mounted=True,usb_not_mounted=True,original_gate_timeouts_unchanged=True))
started=time.monotonic();result=dict(schema='hepta.current119.full185.docker-execution.v1',passed=False,phone_operations=0,source_manifest=manifest_ref,container=NAME,image=IMAGE,regression185_binding=binding,prior_failure_evidence=ref(prior_path),historical118_full185_pass=historical_ref,historical118_pass_is_not119_acceptance=True,canonical185_pass_claimed=False)
try:
 with(O/'docker.stdout').open('xb')as stdout,(O/'docker.stderr').open('xb')as stderr:completed=subprocess.run(argv,stdout=stdout,stderr=stderr,timeout=6900)
 result['exit_code']=completed.returncode;p=O/'collection/RESULT.json'
 if p.exists():
  j=json.loads(p.read_bytes());result.update(collection_result=ref(p),actual_gates=j['actual_gates'],passed_gates=j['passed_gates'],failed_gate_names=[x['name']for x in j['failed_gates']],validator_errors=j['validator_errors'],all_current185_gates_and_validators_passed=j['aggregate_passed'])
  result['passed']=completed.returncode==0 and j['aggregate_passed']and j['actual_gates']==j['passed_gates']==185 and not j['validator_errors']
except subprocess.TimeoutExpired:
 result['error']='owned full185 container outer deadline exceeded';q=subprocess.run(['/usr/bin/docker','container','inspect',NAME],capture_output=True,timeout=30)
 if q.returncode==0:
  owner=json.loads(q.stdout)[0];need(owner['Config']['Labels'].get('hepta.review')==LABEL,'only exact owned test container cleanup');r=subprocess.run(['/usr/bin/docker','rm','-f',NAME],capture_output=True,timeout=30);result['own_container_removed']=r.returncode==0
except BaseException:result['error']=traceback.format_exc()
finally:
 result.update(elapsed_seconds=time.monotonic()-started,source_unchanged=snapshot()==before,stdout=ref(O/'docker.stdout'),stderr=ref(O/'docker.stderr'));result['all_original_failed_artifacts_unchanged']=all(ref(Path(r['path']))==r for r in failures);result['original_missing_child_results_unchanged']=all(not Path(p).exists()for p in missing);result['historical118_pass_unchanged']=ref(Path(historical_ref['path']))==historical_ref
 result['passed']=result['passed'] and result['source_unchanged'] and result['all_original_failed_artifacts_unchanged'] and result['original_missing_child_results_unchanged'] and result['historical118_pass_unchanged']
 rr=save(O/'RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],actual=result.get('actual_gates'),gates_passed=result.get('passed_gates'),failed=result.get('failed_gate_names'),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed']else 1)
