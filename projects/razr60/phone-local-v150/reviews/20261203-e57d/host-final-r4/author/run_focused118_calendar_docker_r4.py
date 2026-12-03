"""Ordinary UID isolated HOST-only focused execution; no phone/network."""
from pathlib import Path
import hashlib,json,os,subprocess,time,traceback
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1');F=R/'hostfix-r4-calendar';O=F/'focused-calendar-r1'
B=Path('/home/qq/hepta-razr-root1876-20261129')
IMAGE='sha256:d66b366dac61b575bee2aef07e9c26e8070096fbe84a3d4d3eb0da069b5d76db';NAME='hepta-current118-calendar-e57dd0181fd1-r4'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b)
 return ref(p)
os.umask(0o077);need(os.getuid()==1000 and not O.exists(),'ordinary host UID and fresh focused output')
prepare=json.loads((F/'PREPARE-RESULT.json').read_bytes());need(prepare['passed']and prepare['production_changes']==0 and prepare['host_changed_files']==16,'complete independent HOST preparation')
need(ref(F/'SOURCE-MANIFEST.json')==prepare['source_manifest'],'exact bound new HOST manifest')
O.mkdir(mode=0o700);script=R/'author/focused118_calendar_r4.py';need(script.is_file(),'persisted focused author')
wrapper='''from pathlib import Path
import json,os,runpy,sys
out=Path(%r)
previous_umask=os.umask(0o077)
status={s.split(':',1)[0]:s.split(':',1)[1].strip()for s in Path('/proc/self/status').read_text().splitlines()if ':'in s}
v=dict(uid=os.getuid(),gid=os.getgid(),pid=os.getpid(),pid_namespace=os.readlink('/proc/self/ns/pid'),network_interfaces=sorted(p.name for p in Path('/sys/class/net').iterdir()),CapEff=status['CapEff'],CapPrm=status['CapPrm'],CapBnd=status['CapBnd'],NoNewPrivs=status['NoNewPrivs'],previous_umask=previous_umask,umask=0o077)
assert v['uid']==1000 and v['gid']==1000 and v['pid']>1 and v['pid_namespace']!=%r and v['network_interfaces']==['lo']
assert all(int(v[k],16)==0 for k in ('CapEff','CapPrm','CapBnd'))and v['NoNewPrivs']=='1'
test=out/'private-mode-probe';test.mkdir();f=test/'file';f.write_bytes(b'HOST permission probe')
v['new_directory_mode']=test.stat().st_mode&0o777;v['new_file_mode']=f.stat().st_mode&0o777
assert v['new_directory_mode']==0o700 and v['new_file_mode']==0o600
with(out/'CONTAINER-ISOLATION.json').open('x')as stream:json.dump(v,stream,sort_keys=True,indent=2)
sys.argv=[%r]
runpy.run_path(sys.argv[0],run_name='__main__')
'''%(str(O),os.readlink('/proc/self/ns/pid'),str(script))
save(O/'container_gate.py',wrapper.encode())
argv=['/usr/bin/docker','run','--rm','--name',NAME,'--pull=never','--init','--user','1000:1000','--cap-drop=ALL','--security-opt=no-new-privileges=true','--read-only','--network=none','--pids-limit=512','--memory=8589934592','--label=hepta.review=current118-calendar-e57dd0181fd1-r4','--tmpfs','/tmp:rw,nosuid,nodev,size=1073741824,mode=1777','--env','PYTHONDONTWRITEBYTECODE=1','--env','PATH=/usr/bin:/bin']
for p in (Path('/usr/bin'),Path('/usr/lib'),Path('/usr/libexec'),Path('/usr/include'),Path('/usr/share'),Path('/etc/alternatives'),B,R):argv+=['--mount','type=bind,src='+str(p)+',dst='+str(p)+',readonly']
argv+=['--mount','type=bind,src='+str(O)+',dst='+str(O),IMAGE,'/usr/bin/python3.14','-I','-B',str(O/'container_gate.py')]
save(O/'DOCKER-REQUEST.json',dict(argv=argv,source_readonly=True,network_none=True,host_pid_not_mounted=True,usb_not_mounted=True,phone_operations=0))
result=dict(schema='hepta.current118.focused.docker-execution.v1',passed=False,source_manifest=ref(F/'SOURCE-MANIFEST.json'),phone_operations=0,canonical185_pass_claimed=False);started=time.monotonic()
try:
 with(O/'docker.stdout').open('xb')as stdout,(O/'docker.stderr').open('xb')as stderr:p=subprocess.run(argv,stdout=stdout,stderr=stderr,timeout=2300)
 result['exit_code']=p.returncode
 if (O/'RESULT.json').exists():
  value=json.loads((O/'RESULT.json').read_bytes());result.update(focused_result=ref(O/'RESULT.json'),passed=p.returncode==0 and value['passed'],actual_gates=value['actual_gates'],passed_gates=value['passed_gates'],failed=[r['name']for r in value['executions']if r['exit_code']],validator_errors=value['validator_errors'])
except subprocess.TimeoutExpired:
 result['error']='owned focused HOST container outer deadline exceeded';q=subprocess.run(['/usr/bin/docker','container','inspect',NAME],capture_output=True,timeout=30)
 if q.returncode==0:
  owner=json.loads(q.stdout)[0];need(owner['Config']['Labels'].get('hepta.review')=='current118-calendar-e57dd0181fd1-r4','exact owned container only');p=subprocess.run(['/usr/bin/docker','rm','-f',NAME],capture_output=True,timeout=30);result['own_container_removed']=p.returncode==0
except BaseException:result['error']=traceback.format_exc()
finally:
 result.update(elapsed_seconds=time.monotonic()-started,stdout=ref(O/'docker.stdout'),stderr=ref(O/'docker.stderr'));rr=save(O/'DOCKER-RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],actual=result.get('actual_gates'),passed_gates=result.get('passed_gates'),failed=result.get('failed'),error=result.get('error'))),flush=True)
raise SystemExit(0 if result['passed'] else 1)
