"""Profile one fresh, complete actual118 metadata load; never construct Phone.

No original source, evidence, live state or globals are modified. Audit hooks
deny subprocesses, sockets and writes outside this new result directory. The
normal source-pinned loader and its final installation validator run intact.
"""
from pathlib import Path
import ast, collections, cProfile, hashlib, io, json, os, pstats, stat, sys, time, traceback, types

B = Path('/home/qq/hepta-razr-root1876-20261129')
ROOT = B / 'ordinary118-completed-mobilemodels-r1'
OUT = Path('/home/qq/hepta-loader118-performance-e57dd0181fd1-20261203-r1')
LOADER = dict(path=str(ROOT/'ordinary118_handoff.py'), bytes=13090,
              sha256='80e11fc31305da36735442f226d9c9f9fb19ad5f6adbef4b76da78ac52ae94de')
BINDING = dict(path=str(ROOT/'HANDOFF-BINDING.json'), bytes=2358,
               sha256='507d72c82d63a84037dc6ecface31edddfeabec8d0248db6692a986e072b2ddf')
ATTRS = ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')
opens = collections.Counter()
open_sizes = {}
effects = []
active = False

def need(ok, message):
    if not ok: raise ValueError(message)

def sha(raw): return hashlib.sha256(raw).hexdigest()

def read(row):
    p=Path(row['path']);need(p.is_absolute() and p.resolve()==p,'canonical input')
    a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1,'one-link regular input')
    raw=p.read_bytes();z=p.lstat()
    need(tuple(getattr(a,k)for k in ATTRS)==tuple(getattr(z,k)for k in ATTRS),'input changed')
    need(len(raw)==row['bytes'] and sha(raw)==row['sha256'],'whole input pin')
    return raw

def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()

def publish(name, raw):
    p=OUT/name
    with p.open('xb')as f:f.write(raw)
    os.chmod(p,0o600)
    return dict(path=str(p),bytes=len(raw),sha256=sha(raw))

def audit(event,args):
    if not active:return
    if event in ('subprocess.Popen','os.system','os.posix_spawn','os.posix_spawnp','os.fork','os.forkpty') or event.startswith('socket.'):
        effects.append(dict(event=event));raise RuntimeError('HOST profile refuses every process/network/phone effect: '+event)
    if event=='open':
        path,mode,flags=args
        if not isinstance(path,(str,bytes)):return
        path=os.fsdecode(path)
        writable=bool((flags or 0)&(os.O_WRONLY|os.O_RDWR|os.O_CREAT|os.O_TRUNC|os.O_APPEND))
        if writable:
            need(Path(path).is_absolute() and OUT in Path(path).parents,'profile forbids writes outside its own result directory')
        else:
            opens[path]+=1
            if path not in open_sizes:
                try:open_sizes[path]=os.stat(path).st_size
                except OSError:open_sizes[path]=None
    if event in ('os.remove','os.rename','os.rmdir','os.link','os.symlink','os.chmod','os.chown','os.truncate','os.mkdir'):
        need(bool(args) and isinstance(args[0],(str,bytes)) and OUT in Path(os.fsdecode(args[0])).parents,
             'profile forbids mutation outside its own result directory: '+event)

def stats_report(profiler):
    values=[]
    for (filename,line,function),(primitive,calls,total,cumulative,callers)in pstats.Stats(profiler).stats.items():
        values.append(dict(file=filename,line=line,function=function,primitive_calls=primitive,calls=calls,
          self_seconds=total,cumulative_seconds=cumulative,callers=[dict(file=k[0],line=k[1],function=k[2],counts=list(v)if isinstance(v,tuple)else v)
            for k,v in callers.items()]))
    return sorted(values,key=lambda x:x['cumulative_seconds'],reverse=True)

def run_phase(name,fn):
    profiler=cProfile.Profile();wall=time.monotonic();cpu=time.process_time();before=opens.copy()
    profiler.enable()
    try:value=fn()
    finally:
        profiler.disable();elapsed=time.monotonic()-wall;used=time.process_time()-cpu
        stats=stats_report(profiler);raw=encoded(stats)
        statref=publish(name+'-stats.json',raw)
        profiler.dump_stats(str(OUT/(name+'.pstats')))
        reads=[dict(path=p,opens=n,regular_file_size=open_sizes.get(p),estimated_opened_bytes=None if open_sizes.get(p)is None else n*open_sizes[p])
            for p,n in (opens-before).items()]
        reads.sort(key=lambda r:r['estimated_opened_bytes']or 0,reverse=True)
        report=dict(phase=name,wall_seconds=elapsed,cpu_seconds=used,stats=statref,read_opens=reads,
          top_cumulative=stats[:35],top_self=sorted(stats,key=lambda x:x['self_seconds'],reverse=True)[:35])
        reportref=publish(name+'-summary.json',encoded(report))
        print(json.dumps(dict(phase=name,wall_seconds=elapsed,cpu_seconds=used,summary=reportref),sort_keys=True),flush=True)
    return value,report,stats

os.umask(0o077);sys.dont_write_bytecode=True
OUT.mkdir(mode=0o700)
raw=read(LOADER);read(BINDING)
publish('profile_completed_loader.py',Path(__file__).read_bytes()) if '__file__'in globals() and Path(__file__).is_file() else None
sys.addaudithook(audit);active=True
result=dict(schema='hepta.actual118.complete-loader-profile.v1',passed=False,loader=LOADER,binding=BINDING,
            fresh_interpreter=True,original_sources_modified=False,phone_operations=0,Phone_constructed=False,
            cache_added=False,timeout_changed=False,phases=[],denied_effects=effects)
error=None
try:
    m=types.ModuleType('ordinary118_handoff_profile');m.__file__=LOADER['path']
    exec(compile(raw,m.__file__,'exec'),m.__dict__)
    actor,phase,stats=run_phase('load_business_actor',lambda:m.load_business_actor(Path(BINDING['path'])))
    result['phases'].append({k:v for k,v in phase.items()if k not in ('top_cumulative','top_self','read_opens')})
    proof=actor._ordinary118_handoff_proof
    need(proof['verified'] is True and proof['phone_operations']==0 and proof['Phone_constructed']is False
         and proof['operation_locks']==0 and proof['current_idle_verified']is False
         and proof['grants_start_or_input_authority']is False,'original complete loader proof remains metadata-only')
    original_actor=Path(actor.__file__)
    source_text=original_actor.read_text()
    tree=ast.parse(source_text)
    phone_nodes=[n for n in tree.body if isinstance(n,ast.ClassDef)and n.name=='Phone']
    need(len(phone_nodes)==1,'one original Phone class')
    init=[n for n in phone_nodes[0].body if isinstance(n,ast.FunctionDef)and n.name=='__init__']
    need(len(init)==1,'one original Phone constructor')
    phone_line=init[0].lineno
    need(not any(x['file']==str(original_actor) and x['line']==phone_line and x['calls'] for x in stats),
         'Phone constructor was entered during metadata profile')
    binding,phase2,stats2=run_phase('verify_install_binding',actor.verify_install_binding)
    result['phases'].append({k:v for k,v in phase2.items()if k not in ('top_cumulative','top_self','read_opens')})
    need(not any(x['file']==str(original_actor) and x['line']==phone_line and x['calls']for x in stats2),
         'Phone constructor entered during installation metadata profile')
    need(binding==json.loads(read(json.loads(read(BINDING))['current_install_binding'])),'actual completed installation metadata retained')
    result.update(passed=True,original_phone_constructor=dict(file=str(original_actor),line=phone_line,calls=0),
                  actual_handoff_proof_sha256=sha(encoded(proof)),actual_install_binding_sha256=sha(encoded(binding)))
except BaseException as ex:
    error=traceback.format_exc();result['error_type']=type(ex).__name__;result['error']=str(ex)
finally:
    active=False
    if error:result['error_trace']=publish('failure.txt',error.encode())
    result['all_read_opens']=sum(opens.values());result['unique_read_paths']=len(opens)
    row=publish('RESULT.json',encoded(result));print(json.dumps(dict(result=row,passed=result['passed'],error=result.get('error'))),flush=True)
if not result['passed']:sys.exit(1)
