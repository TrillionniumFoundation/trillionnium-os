"""UNBOUND full official118 completion replay API; no new Phone operation."""
from pathlib import Path
import hashlib,stat,sys,types
CONTRACT_REF=None
BOUND_CONFIG=None
def verify_result(result_ref):
 if not(type(CONTRACT_REF) is dict and type(BOUND_CONFIG) is dict and BOUND_CONFIG.get('ready') is True
  and BOUND_CONFIG.get('phase') in ('CLEARED','ACKNOWLEDGED')):
  raise ValueError('UNBOUND: exact actual official118 phase and completed owned cleanup are required')
 p=Path(CONTRACT_REF['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 if not(set(CONTRACT_REF)=={'path','bytes','sha256'} and p.is_absolute() and p.resolve()==p
  and stat.S_ISREG(a.st_mode) and a.st_nlink==1
  and (len(raw),hashlib.sha256(raw).hexdigest())==(CONTRACT_REF['bytes'],CONTRACT_REF['sha256'])
  and all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
  raise ValueError('complete official118 completion source changed')
 m=types.ModuleType('official118_complete_recorded_cleanup');m.__file__=str(p);sys.modules[m.__name__]=m
 exec(compile(raw,str(p),'exec'),m.__dict__);m.BOUND_CONFIG=BOUND_CONFIG
 return m.verify_result(result_ref)
