"""Run the complete actual source-bound candidate in a fresh HOST process.

All subprocess/network/Phone-lock effects are denied. The original complete
metadata proof must equal the real completed118 proof, aside from the reviewed
new source/binding references. READY is create-only and only follows success.
"""
from pathlib import Path
import ast,copy,cProfile,hashlib,json,os,pstats,stat,sys,time,traceback,types

B=Path('/home/qq/hepta-razr-root1876-20261129')
ROOT=B/'ordinary118-readonce-e57dd0181fd1-20261203-r4'
OUT=ROOT/'actual-roundtrip-r1'
OLD_READY=dict(path=str(B/'ordinary118-completed-mobilemodels-r1/READY.json'),bytes=4325,
 sha256='c5b9317a5b88bbd879cd77e263df9b3f65750c6b914fead906e61f2e43cb3766')
ATTRS=('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')
CACHE_TESTS=dict(path='/home/qq/hepta-loader118-cache-tests-e57dd0181fd1-20261203-r4/RESULT.json',bytes=685,
 sha256='85394194f68683ebdb3164260ac467f13f0abe20c00a88b742e78f69c01a09cb')
denied=[];active=False
def need(ok,message):
 if not ok:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def read(row):
 need(type(row)is dict and set(row)=={'path','bytes','sha256'},'one complete immutable ref')
 p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 need(p.is_absolute() and p.resolve()==p and (B in p.parents or row==CACHE_TESTS) and stat.S_ISREG(a.st_mode)and a.st_nlink==1
  and all(getattr(a,k)==getattr(z,k)for k in ATTRS)and(len(raw),sha(raw))==(row['bytes'],row['sha256']),
  'complete original/source reference changed')
 return raw
def put(root,name,value):
 raw=value if type(value)is bytes else encoded(value);p=root/name
 with p.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
 need(p.read_bytes()==raw,'whole exclusive output readback')
 return dict(path=str(p),bytes=len(raw),sha256=sha(raw))
def audit(event,args):
 if not active:return
 if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','os.fork','os.exec','os.system',
  'os.kill','os.killpg','fcntl.flock')or event.startswith('socket.'):
  denied.append(event);raise ValueError('HOST roundtrip refuses all process/network/Phone/operation-lock effects')
 if event=='open':
  path,mode,flags=args
  if(flags or 0)&(os.O_WRONLY|os.O_RDWR|os.O_CREAT|os.O_TRUNC|os.O_APPEND):
   need(type(path)in(str,bytes)and OUT in Path(os.fsdecode(path)).parents,'write outside independent HOST roundtrip')
 if event in('os.remove','os.rename','os.rmdir','os.link','os.symlink','os.chmod','os.chown','os.truncate','os.mkdir','os.utime'):
  denied.append(event);raise ValueError('HOST roundtrip refuses filesystem mutation beyond its create-only reports')

request=json.load(sys.stdin);need(set(request)=={'schema','source_result','cache_tests'},'closed actual roundtrip input')
need(request['schema']=='hepta.readonce.actual-roundtrip-input.v1','actual roundtrip request schema')
source=json.loads(read(request['source_result']));old=json.loads(read(OLD_READY))
need(source['schema']=='hepta.ordinary118.readonce-source-export.v1'and source['passed']is True
 and source['actual_handoff_executed']is False and source['READY_created']is False,
 'source-only derivation is not a qualification')
need(source['old_ready']==OLD_READY,'real original full handoff')
loader_raw=read(source['loader']);read(source['binding']);core_raw=read(source['core']);cache_raw=read(source['cache_source'])
derivation=json.loads(read(source['source_derivation']));manifest=json.loads(read(source['author']))
need(derivation['cache_source']==source['cache_source']and cache_raw in core_raw,'complete helper sidecar is the exact executed embedded source')
need(request['cache_tests']==CACHE_TESTS,'one exact external HOST test result')
tests=json.loads(read(request['cache_tests']))
need(tests['passed']is True and tests['cases']==25 and tests['inputs']['cache']['sha256']==source['cache_source']['sha256'],
 'same complete cache source passed the actual Python3.14 HOST refusal suite')
for row in manifest['files'].values():read(row)
os.umask(0o077);sys.dont_write_bytecode=True;OUT.mkdir(mode=0o700)
sys.addaudithook(audit);active=True
result=dict(schema='hepta.ordinary118.readonce-actual-roundtrip.v1',passed=False,source_result=request['source_result'],
 old_ready=OLD_READY,cache_tests=request['cache_tests'],fresh_interpreter=True,phone_operations=0,Phone_constructed=False,operation_locks=0,
 original_sealed_sources_modified=False,original_Phone_UI_TTL_functions_changed=False,denied_effects=denied,
 phases=[],READY_created=False,business_roundtrip_pending=True)
error=None
try:
 loader=types.ModuleType('actual118_readonce_handoff');loader.__file__=source['loader']['path']
 exec(compile(loader_raw,loader.__file__,'exec'),loader.__dict__)
 actor=None;all_stats=[]
 for name,fn in [('load_business_actor',lambda:loader.load_business_actor(Path(source['binding']['path']))),
                 ('verify_install_binding',lambda:actor.verify_install_binding())]:
  profiler=cProfile.Profile();start=time.monotonic();cpu=time.process_time();profiler.enable()
  try:value=fn()
  finally:
   profiler.disable();wall=time.monotonic()-start;used=time.process_time()-cpu
   rows=[]
   for(file,line,function),(primitive,calls,total,cumulative,callers)in pstats.Stats(profiler).stats.items():
    rows.append(dict(file=file,line=line,function=function,primitive_calls=primitive,calls=calls,
     self_seconds=total,cumulative_seconds=cumulative))
   rows.sort(key=lambda x:x['cumulative_seconds'],reverse=True);all_stats.extend(rows)
   stats=put(OUT,name+'-stats.json',rows)
   phase=dict(phase=name,wall_seconds=wall,cpu_seconds=used,stats=stats);result['phases'].append(phase)
   print(json.dumps(phase,sort_keys=True),flush=True)
  if name=='load_business_actor':actor=value
  else:loader.same(value,json.loads(read(json.loads(read(source['binding']))['current_install_binding'])),
                   'same complete actual installation binding')
 expected=copy.deepcopy(old['proof']);expected['binding']=source['binding'];expected['author']=source['author']
 loader.same(actor._ordinary118_handoff_proof,expected,'entire original actual handoff proof except reviewed source references')
 original_path=Path(actor.__file__);tree=ast.parse(original_path.read_text())
 phone=[n for n in tree.body if isinstance(n,ast.ClassDef)and n.name=='Phone'];need(len(phone)==1,'one original Phone class')
 constructor=[n for n in phone[0].body if isinstance(n,ast.FunctionDef)and n.name=='__init__'];need(len(constructor)==1,'one original Phone constructor')
 need(not any(x['file']==str(original_path)and x['line']==constructor[0].lineno and x['calls']for x in all_stats),
  'Phone constructor entered during data-only roundtrip')
 core=sys.modules['binding_core118'];replay=core._READ_REPLAY.audit_summary()
 need(replay['has_verified_cache']is True and replay['observer_failures']==[],'complete healthy replay observation')
 need(sum(1 for x in replay['calls']if x['initial_full_verifier'])==1 and len(replay['calls'])>=5,
  'first complete original verifier and subsequent full original rereads must actually run')
 need(all(x['whole_file_reads']>0 and x['whole_bytes_rehashed']>0 and not x['persistent_cache_used']for x in replay['calls']),
  'every actual reuse rereads the full originals')
 need(denied==[],'no blocked effect may be swallowed')
 replay_ref=put(OUT,'COMPLETE-READ-REPLAY-AUDIT.json',replay)
 result.update(passed=True,complete_original_proof_equal=True,original_phone_constructor=dict(path=str(original_path),line=constructor[0].lineno,calls=0),
  cache_audit=replay_ref,cache_helper_full_ref=source['cache_source'],cache_helper_embedded_byte_equal=True,
  monitor_slots_restored=core._READ_REPLAY._monitor_id is None,core_full_calls=sum(1 for x in replay['calls']if x['initial_full_verifier']),
  core_revalidation_calls=len(replay['calls']))
except BaseException as failure:
 error=traceback.format_exc();result['error']=str(failure);result['error_type']=type(failure).__name__
finally:
 active=False
 if error:
  result['error_trace']=put(OUT,'failure.txt',error.encode())
  failed_core=sys.modules.get('binding_core118')
  if failed_core is not None and getattr(failed_core,'_READ_REPLAY',None)is not None:
   result['failure_cache_audit']=put(OUT,'FAILED-CACHE-AUDIT.json',failed_core._READ_REPLAY.audit_summary())
 if result['passed']:
  ready=copy.deepcopy(old);ready['loader']=source['loader'];ready['binding']=source['binding'];ready['proof']=actor._ordinary118_handoff_proof
  result['ready']=put(ROOT,'READY.json',ready);result['READY_created']=True
 row=put(OUT,'RESULT.json',result)
 print(json.dumps(dict(passed=result['passed'],result=row,ready=result.get('ready'),error=result.get('error')),sort_keys=True),flush=True)
if not result['passed']:raise SystemExit(1)
