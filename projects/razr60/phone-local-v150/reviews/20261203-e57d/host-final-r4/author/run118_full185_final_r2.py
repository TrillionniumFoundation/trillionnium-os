"""Run the entire original185 sequence on the independently repaired HOST tree."""
from pathlib import Path
import ast,hashlib,json,os,runpy,subprocess,sys,time,traceback
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1');F=R/'hostfix-r4';S=F/'source';O=F/'full185-run-r1'
B=Path('/home/qq/hepta-razr-root1876-20261129');IMAGE='sha256:d66b366dac61b575bee2aef07e9c26e8070096fbe84a3d4d3eb0da069b5d76db';NAME='hepta-current118-final185-e57dd0181fd1-r2'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 return ref(p)
def snapshot():return [dict(path=p.relative_to(S).as_posix(),**pin(p.read_bytes()))for p in sorted(S.rglob('*'))if p.is_file()]
template=sys.stdin.buffer.read();need(pin(template)==dict(bytes=18579,sha256='9e7566da7bcebf63f5f216c299e99a5bc24eb5910c1b86287862bce54d910e02'),'entire original185 collector author')
os.umask(0o077);need(os.getuid()==1000 and not O.exists(),'ordinary UID and fresh complete185 output')
manifest_path=F/'SOURCE-MANIFEST.json';manifest_ref=ref(manifest_path);need(pin(manifest_path.read_bytes())==dict(bytes=974247,sha256='bb45d3ea2be936d035698c786e874b63cb0061cb1a2945efb3d655d9e26b8058'),'exact independent16-HOST source manifest')
manifest=json.loads(manifest_path.read_bytes());before=snapshot();need(before==manifest['files']and len(before)==3864 and len(manifest['production_inputs'])==897,'complete immutable3864/897 current source')
prepare=json.loads((F/'PREPARE-RESULT.json').read_bytes());need(prepare['passed']and prepare['source_manifest']==manifest_ref and prepare['host_changed_files']==16 and prepare['production_changes']==0,'complete cumulative16 helper/897 production proof')
compiler=json.loads((R/'COMPILER-SOURCE-MANIFEST.json').read_bytes());need(manifest['actual_compiler_source_manifest']==ref(R/'COMPILER-SOURCE-MANIFEST.json')and manifest['production_inputs']==compiler['production_inputs'],'exact actual full production compiler binding')
sdk=runpy.run_path(str(S/'tools/current114_sdk.py'))['load'](S);need(sdk.receipt()==json.loads((F/'SDK-DEPENDENCY.json').read_bytes())and ref(F/'SDK-DEPENDENCY.json')==manifest['actual_sdk118_dependency'],'actual1248 complete SDK with exact897 source join')
focus_path=R/'hostfix-r3/focused-r1/RESULT.json';focus_raw=focus_path.read_bytes();need(pin(focus_raw)==dict(bytes=34707,sha256='cf71d4afc72c0948a0641cfe3f9781b3dc4b28a33f59f0d42e94008ce5df9cd0'),'entire actual focused20/21 failure remains unchanged')
focus=json.loads(focus_raw);need(focus['passed']is False and focus['source_manifest']==ref(R/'hostfix-r3/SOURCE-MANIFEST.json') and focus['actual_gates']==21 and focus['passed_gates']==20 and focus['source_inputs_unchanged']is True and not focus['validator_errors']and len(focus['validated'])==6 and [r['name']for r in focus['executions']if r['exit_code']]==['native-calendar-final-input'],'exact20 passing focused gates and six actual validators; calendar still requires original ordered185 execution')
calendar_failure_path=R/'hostfix-r3/focused-r1/gates/native-calendar-final-input/RESULT.json';calendar_failure=json.loads(calendar_failure_path.read_bytes());need(calendar_failure['error']=='ValueError: actual current projection gate must complete before final-input gate'and calendar_failure['commands']==[],'focused scheduling failure occurred before any calendar child execution')
for row in focus['executions']:
 for kind in ('stdout','stderr'):need(ref(Path(row[kind]['path']))==row[kind],'real required execution stream bytes')
calendar_pass_path=R/'hostfix-r4-calendar/focused-calendar-r1/RESULT.json';need(pin(calendar_pass_path.read_bytes())==dict(bytes=4893,sha256='23f1cac387737eb44ae3eb6c3410641e6d1613248121fcff30aefef553ef38f5'),'complete real calendar repair execution')
calendar_pass=json.loads(calendar_pass_path.read_bytes());need(calendar_pass['passed']is True and calendar_pass['actual_gates']==calendar_pass['passed_gates']==2 and not calendar_pass['validator_errors']and calendar_pass['source_inputs_unchanged']is True and [r['name']for r in calendar_pass['executions']]==['native-calendar-projection','native-calendar-final-input']and all(r['exit_code']==0 for r in calendar_pass['executions']),'real ordered projection/calendar and original outer validation passed')
for row in calendar_pass['executions']:
 for kind in ('stdout','stderr'):need(ref(Path(row[kind]['path']))==row[kind],'every real calendar execution stream retained')
need((S/'tests/native-calendar-final-input/run_action_host.py').read_bytes()==(R/'hostfix-r4-calendar/source/tests/native-calendar-final-input/run_action_host.py').read_bytes(),'same complete qualified calendar runner for the new185')
failures=manifest['original_failed_results']
for row in failures:need(ref(Path(row['path']))==row,'every old actual failure retained')
prior=json.loads((R/'PRIOR-FAILURE-EVIDENCE-r2.json').read_bytes());repair=json.loads((F/'HOST-REPAIR-PROOF.json').read_bytes());missing=[r['path']for r in prior['missing_child_results']]+repair['missing_failed_child_results'];need(all(not Path(p).exists()for p in missing),'original failed child RESULT absence retained')
oldstderr=R/'upstream/FAILED118-LAUNCH-r1.stderr';oldstderr_ref=ref(oldstderr);need(pin(oldstderr.read_bytes())==dict(bytes=700,sha256='c0fd41d881546ec5f8c958615290cf924b4c6027accd75222b7657aabcd732ec'),'whole original118 pre-execution failure preserved')
prior_ref=save(F/'PRIOR-FAILURE-EVIDENCE-final-r2.json',dict(schema='hepta.current118.original-failure-evidence.v2',inherited_prior=ref(R/'PRIOR-FAILURE-EVIDENCE-r2.json'),previous_full185_failure_evidence=ref(R/'hostfix-r3/PRIOR-FAILURE-EVIDENCE-final-r1.json'),actual184_failed_result=ref(R/'hostfix-r3/full185-run-r1/RESULT.json'),calendar_qualified_host_execution=ref(calendar_pass_path),host_repair_proof=ref(F/'HOST-REPAIR-PROOF.json'),all_pinned_original_artifacts=failures,missing_child_results=missing,focused_initial_failed_result=ref(focus_path),focused_calendar_unexecuted_child_failure=ref(calendar_failure_path),focused_retry_request_job='1a23c65bf53-e37d-5449',focused_retry_launch_unknown_not_replayed=True,calendar_requires_complete_original_ordered185_execution=True,phone_operations=0))
phone=S/'tools/phone076_checks.py';raw=phone.read_bytes();tree=ast.parse(raw);fn=next(x for x in tree.body if isinstance(x,ast.FunctionDef)and x.name=='run_checks');loops=[n for n in ast.walk(fn)if isinstance(n,ast.For)and any(isinstance(c,ast.Call)and isinstance(c.func,ast.Name)and c.func.id=='run'for c in ast.walk(n))];need(len(loops)==1,'one actual imported185 gate loop');line=loops[0].lineno
text=template.decode();edits=[('BASE=R/__FINAL_HOST_BASENAME__','BASE=Path('+repr(str(F))+')'),("OUT=BASE/'full-current185-final-r1'","OUT=BASE/'full185-run-r1/collection'"),('__HOST_MANIFEST_PIN__',repr({k:manifest_ref[k]for k in('bytes','sha256')})),("manifest['version_code']==116","manifest['version_code']==118"),('actual_sdk116_dependency','actual_sdk118_dependency'),('current116185','current118185'),('current_version=116','current_version=118'),("{'bytes': 69203, 'sha256': 'a0c32e717130949fa627cd960ab9c9d685c5fd1f279792c08dc3f4ab4983a749'}",repr(pin(raw))),('module_loops[0].lineno==353','module_loops[0].lineno=='+str(line)),('"line":353','"line":'+str(line)),('original_loop_line=353','original_loop_line='+str(line)),('T=R/__FINAL_TMP_BASENAME__',"T=OUT/'tmp'")]
changes=[]
for a,b in edits:
 n=text.count(a);need(n>0,'exact collector binding seam');text=text.replace(a,b,n);changes.append(dict(before=a,after=b,count=n))
inverse=text
for e in reversed(changes):need(inverse.count(e['after'])==e['count'],'unique collector whole inverse');inverse=inverse.replace(e['after'],e['before'],e['count'])
need(inverse.encode()==template,'all original collector assertions,185 commands/timeouts and validator AST bodies retained');ast.parse(text)
collector=F/'author/collect_current118_full185_final_r2.py';save(collector,text.encode());binding=save(F/'author/COLLECTOR118-BINDINGS-final-r2.json',dict(original=pin(template),candidate=ref(collector),edits=changes,whole_original_restored=True,assertions_removed=0,all_original185_commands_and_timeout_AST_preserved=True,phone_operations=0))
O.mkdir(mode=0o700);save(O/'PREPARE-RESULT.json',dict(passed=True,source_manifest=manifest_ref,collector=ref(collector),collector_binding=binding,focused_precheck=ref(focus_path),focused_precheck_all_pass=False,calendar_qualified_host_execution=ref(calendar_pass_path),prior_failure_evidence=prior_ref,source_files=3864,production_inputs=897,production_classes=1248,execution_order='original serial185; every original validator actually executed',phone_operations=0))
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
argv=['/usr/bin/docker','run','--rm','--name',NAME,'--pull=never','--init','--user','1000:1000','--cap-drop=ALL','--security-opt=no-new-privileges=true','--read-only','--network=none','--pids-limit=512','--memory=8589934592','--label=hepta.review=current118-final185-e57dd0181fd1-r2','--tmpfs','/tmp:rw,nosuid,nodev,size=1073741824,mode=1777','--env','PYTHONDONTWRITEBYTECODE=1','--env','PATH=/usr/bin:/bin']
for p in (Path('/usr/bin'),Path('/usr/lib'),Path('/usr/libexec'),Path('/usr/include'),Path('/usr/share'),Path('/etc/alternatives'),B,R):argv+=['--mount','type=bind,src='+str(p)+',dst='+str(p)+',readonly']
argv+=['--mount','type=bind,src='+str(O)+',dst='+str(O),IMAGE,'/usr/bin/python3.14','-I','-B',str(O/'container_gate.py')]
save(O/'DOCKER-REQUEST.json',dict(argv=argv,phone_operations=0,source_readonly=True,network_none=True,host_pid_not_mounted=True,usb_not_mounted=True,original_gate_timeouts_unchanged=True))
started=time.monotonic();result=dict(schema='hepta.current118.full185.docker-execution.v1',passed=False,phone_operations=0,source_manifest=manifest_ref,container=NAME,image=IMAGE,regression185_binding=binding,prior_failure_evidence=prior_ref,focused_precheck=ref(focus_path),focused_precheck_all_pass=False,calendar_qualified_host_execution=ref(calendar_pass_path),canonical185_pass_claimed=False)
try:
 with(O/'docker.stdout').open('xb')as stdout,(O/'docker.stderr').open('xb')as stderr:completed=subprocess.run(argv,stdout=stdout,stderr=stderr,timeout=6900)
 result['exit_code']=completed.returncode
 p=O/'collection/RESULT.json'
 if p.exists():
  j=json.loads(p.read_bytes());result.update(collection_result=ref(p),actual_gates=j['actual_gates'],passed_gates=j['passed_gates'],failed_gate_names=[x['name']for x in j['failed_gates']],validator_errors=j['validator_errors'],all_current185_gates_and_validators_passed=j['aggregate_passed'])
  result['passed']=completed.returncode==0 and j['aggregate_passed']and j['actual_gates']==j['passed_gates']==185 and not j['validator_errors']
except subprocess.TimeoutExpired:
 result['error']='owned full185 container outer deadline exceeded';q=subprocess.run(['/usr/bin/docker','container','inspect',NAME],capture_output=True,timeout=30)
 if q.returncode==0:
  owner=json.loads(q.stdout)[0];need(owner['Config']['Labels'].get('hepta.review')=='current118-final185-e57dd0181fd1-r2','only exact owned test container cleanup');r=subprocess.run(['/usr/bin/docker','rm','-f',NAME],capture_output=True,timeout=30);result['own_container_removed']=r.returncode==0
except BaseException:result['error']=traceback.format_exc()
finally:
 result.update(elapsed_seconds=time.monotonic()-started,source_unchanged=snapshot()==before,stdout=ref(O/'docker.stdout'),stderr=ref(O/'docker.stderr'));result['original_launcher_failure_unchanged']=ref(oldstderr)==oldstderr_ref;result['original_missing_child_results_unchanged']=all(not Path(p).exists()for p in missing);result['all_original_failed_artifacts_unchanged']=all(ref(Path(r['path']))==r for r in failures);result['passed']=result['passed']and result['source_unchanged']and result['original_launcher_failure_unchanged']and result['original_missing_child_results_unchanged']and result['all_original_failed_artifacts_unchanged'];rr=save(O/'RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],actual=result.get('actual_gates'),gates_passed=result.get('passed_gates'),failed=result.get('failed_gate_names'),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed'] else 1)
