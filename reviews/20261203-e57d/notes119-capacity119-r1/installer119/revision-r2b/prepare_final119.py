"""Deploy the reviewed complete119 author and its fixed HOST-only bind request.

All future proof fields must be concrete inputs. This author never starts the
phone updater. The separate binder validates the full artifacts and replays the
actual latest118 cleanup before it can publish root's single install request.
"""
from pathlib import Path
import ast,base64,hashlib,json,os,stat,sys,types

B=Path('/home/qq/hepta-razr-root1876-20261129')
ROOT=B/'normal119-author-mobilemodels-r2b'
NAMES={'artifact119.py','normal119_contract.py','install119.py','verify_install119.py','private119.py',
    'PRIVATE-DERIVATION.json','upstream/contract117.py','upstream/replay117.py','upstream/private117.py',
    'ordinary119_handoff.py','ordinary_install_binding119.py','derive_actor119.py','seal119.py','bind119.py'}

def need(v,m):
    if not v:raise ValueError(m)

def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())

def read(row):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'},'every final reference must be bound')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and pin(raw)=={k:row[k]for k in('bytes','sha256')}
        and all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
        'whole immutable final119 author input')
    return raw

def put(path,value):
    raw=value if type(value)is bytes else(json.dumps(value,sort_keys=True,ensure_ascii=False,indent=2)+'\n').encode()
    with path.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    return dict(path=str(path),**pin(raw))

def main():
    need(not sys.argv[1:],'one stdin-bound complete source deployment')
    v=json.loads(sys.stdin.buffer.read())
    need(set(v)=={'schema','files','artifact','parent_ready','business_export','latest_cleanup_result',
        'latest_cleanup_state','latest_cleanup_terminal','owner119_proof','source_checks'}
        and v['schema']=='hepta.normal119.final-author-deployment.v1','closed final119 metadata')
    need(os.getuid()==1000 and set(v['files'])==NAMES and not ROOT.exists() and not ROOT.is_symlink(),
        'new exact normal119 author root')
    need(type(v['artifact'])is dict and v['artifact'].get('full185')is not None,
        'a pending119 regression cannot be deployed as bound')
    for key in('parent_ready','business_export','latest_cleanup_result','latest_cleanup_state',
               'latest_cleanup_terminal','owner119_proof'):read(v[key])
    need(type(v['source_checks'])is list and v['source_checks'],'actual source checks required')
    for row in v['source_checks']:read(row)
    bodies={}
    for name,row in v['files'].items():
        need(set(row)=={'pin','base64'},'complete source payload')
        raw=base64.b64decode(row['base64'],validate=True);need(pin(raw)==row['pin'],'complete source transfer')
        if name.endswith('.py'):ast.parse(raw,filename=name)
        else:json.loads(raw)
        bodies[name]=raw
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect',
            'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise ValueError('author deployment cannot touch phone or operation mutex')
    sys.addaudithook(audit);os.umask(0o077);ROOT.mkdir(mode=0o700)
    source=ROOT/'source';source.mkdir(mode=0o700);(source/'upstream').mkdir(mode=0o700)
    files={name:put(source/name,raw)for name,raw in sorted(bodies.items())}
    manifest=put(ROOT/'SOURCE-MANIFEST.json',dict(schema='hepta.normal119.author-source-freeze.v1',frozen=True,
        source_root=str(source),files=files,source_checks=v['source_checks'],phone_operations=0))
    request={k:v[k]for k in('artifact','parent_ready','business_export','latest_cleanup_result',
        'latest_cleanup_state','latest_cleanup_terminal','owner119_proof')}
    request.update(schema='hepta.normal119.bind-request.v1',author=manifest)
    inputs=put(ROOT/'BIND-INPUT.json',request)
    k=types.ModuleType('normal119_final_author_contract');k.__file__=str(source/'normal119_contract.py')
    exec(compile(bodies['normal119_contract.py'],k.__file__,'exec'),k.__dict__)
    c=types.ModuleType('normal119_final_author_artifact');c.__file__=str(source/'artifact119.py')
    exec(compile(bodies['artifact119.py'],c.__file__,'exec'),c.__dict__)
    entry=put(ROOT/'bind119.py',k.metadata_bind(c,bodies['bind119.py'],dict(INPUT_REF=inputs)))
    host_request=put(ROOT/'BIND-HOST-REQUEST.json',dict(host='ai395',executable='/usr/bin/python3',
        args=['-B',entry['path']],cwd=str(ROOT),timeout_seconds=1800,nice=19,memory_max_bytes=2147483648,
        idempotency_key='mobilemodels-normal119-bounded-r2b-final-origin-bind-'+inputs['sha256'][:16]))
    need(not denied,'no forbidden operation attempted')
    result=put(ROOT/'AUTHOR-RESULT.json',dict(schema='hepta.normal119.final-author-deployment-result.v1',passed=True,
        source_manifest=manifest,inputs=inputs,binder=entry,request=host_request,phone_operations=0,
        current_idle_verified=False,install_REQUEST_created=False,actual119_installation=False))
    print(json.dumps(dict(result=result,request=host_request,phone_operations=0),sort_keys=True));return 0

if __name__=='__main__':raise SystemExit(main())
