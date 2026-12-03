"""Launch the single HOST-only read-only consumer; never execute an185 gate."""
from pathlib import Path
import hashlib,json,os,subprocess,sys,time
R=Path('/home/qq/hepta-current119-outer-replay-e57dd0181fd1-20261203-r2')
F=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r3')
B=Path('/home/qq/hepta-razr-root1876-20261129')
IMAGE='sha256:d66b366dac61b575bee2aef07e9c26e8070096fbe84a3d4d3eb0da069b5d76db'
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def save(p,value):
    with p.open('x')as f:json.dump(value,f,sort_keys=True,indent=2);f.write('\n');f.flush();os.fsync(f.fileno())
    return ref(p)
os.umask(0o077)
assert os.getuid()==1000 and not (R/'execution-r1').exists() and not (R/'runs').exists()
manifest=json.loads((R/'SOURCE-MANIFEST.json').read_bytes())
assert all(ref(R/x['path'])==dict(x,path=str(R/x['path']))for x in manifest['files'])
(R/'execution-r1').mkdir(mode=0o700);(R/'runs').mkdir(mode=0o700);O=R/'execution-r1'
argv=['/usr/bin/docker','run','--rm','--name','hepta-readonly119-outer-e57dd0181fd1-r2','--pull=never','--init','--user','1000:1000','--cap-drop=ALL','--security-opt=no-new-privileges=true','--read-only','--network=none','--pids-limit=128','--memory=4294967296','--tmpfs','/tmp:rw,nosuid,nodev,size=268435456,mode=1777','--env','PYTHONDONTWRITEBYTECODE=1','--env','PATH=/usr/bin:/bin']
for p in (Path('/usr/bin'),Path('/usr/lib'),Path('/usr/libexec'),Path('/usr/include'),Path('/usr/share'),Path('/etc/alternatives'),B,
          Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1'),Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1'),
          Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r1'),Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r2'),F,Path('/home/qq/hepta-current119-outer-replay-e57dd0181fd1-20261203-r1'),R):
    argv+=['--mount','type=bind,src='+str(p)+',dst='+str(p)+',readonly']
for job in ('1a23cdb5205-e37d-5f03','1a23cf29336-e37d-60a5'):
    for name in ('stdout.log','stderr.log'):
        p=Path('/home/qq/.local/state/hepta-runtime-mac-worker/jobs')/job/name
        argv+=['--mount','type=bind,src='+str(p)+',dst='+str(p)+',readonly']
argv+=['--mount','type=bind,src='+str(R/'runs')+',dst='+str(R/'runs'),IMAGE,'/usr/bin/python3.14','-I','-B',str(R/'author/replay_outer119.py')]
request=save(O/'DOCKER-REQUEST.json',dict(argv=argv,source_and_all_original_archives_readonly=True,network_none=True,phone_operations=0,original185_tests_reexecuted=False))
start=time.monotonic()
with (O/'stdout.log').open('xb')as out,(O/'stderr.log').open('xb')as err:
    completed=subprocess.run(argv,stdout=out,stderr=err,timeout=1200)
p=R/'runs/replay-r1/RESULT.json'
result=dict(schema='hepta.current119.readonly-outer-execution.v1',exit_code=completed.returncode,passed=False,elapsed_seconds=time.monotonic()-start,request=request,stdout=ref(O/'stdout.log'),stderr=ref(O/'stderr.log'),phone_operations=0,gate_processes_launched=0,source_manifest=ref(R/'SOURCE-MANIFEST.json'))
if p.exists():
    receipt=json.loads(p.read_bytes());result.update(replay_result=ref(p),passed=completed.returncode==0 and receipt['passed']is True)
r=save(O/'RESULT.json',result);print(json.dumps(dict(result=r,passed=result['passed'],exit_code=completed.returncode,phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed']else 1)
