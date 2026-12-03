"""UNBOUND pure official118 ACK execution index; never repeats a checker."""
from pathlib import Path
import hashlib,json,stat,sys,types
STAGE_SOURCE_REF=None
INPUT_REF=None
R=Path('/home/qq/hepta-razr-root1876-20261129')
HISTORY_LOADER=dict(path=str(R/'notes112-recovery114-ack-successor-author-369b-r1/historical_stage.py'),bytes=31318,
 sha256='40b9ae7ce090a5028ad5cf6799b9903f0b8dff9df77b04e51a14e3c079928dd0')
def read(row):
 if type(row) is not dict or set(row)!={'path','bytes','sha256'}:raise ValueError('UNBOUND closed stage input/source')
 p=Path(row['path']);a=p.lstat()
 if not(p.is_absolute() and p.resolve()==p and R in p.parents and stat.S_ISREG(a.st_mode) and a.st_nlink==1 and a.st_size==row['bytes']<=4*1024*1024):
  raise ValueError('canonical bounded complete stage source/input')
 raw=p.read_bytes();z=p.lstat()
 if (len(raw),hashlib.sha256(raw).hexdigest())!=(row['bytes'],row['sha256']) or any(getattr(a,k)!=getattr(z,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')):
  raise ValueError('stage source/input changed')
 return raw
def module(row,name):
 raw=read(row);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,m.__file__,'exec'),m.__dict__);return m
def main():
 raw=read(INPUT_REF);read(STAGE_SOURCE_REF);value=json.loads(raw)
 if value.get('loader')!=STAGE_SOURCE_REF or value.get('history_loader')!=HISTORY_LOADER:
  raise ValueError('exact fixed stage and historical file-contract sources')
 def audit(event,args):
  if event in ('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.connect','socket.bind','fcntl.flock','os.system','os.fork','os.exec'):
   raise ValueError('ordinary recovery indexing has no process, network, lock or Phone capability')
 sys.addaudithook(audit)
 access=module(value['history_access'],'ordinary118_pinned_historical_access')
 helper=access.load(module(HISTORY_LOADER,'ordinary118_original_file_reader'))
 stage=module(STAGE_SOURCE_REF,'ordinary118_bound_complete_ack_index')
 result=stage.produce(INPUT_REF,helper)
 print(json.dumps(dict(passed=True,stage=result,phone_operations=0,historical_replay_repeated=False),sort_keys=True))
if __name__=='__main__':main()
