"""Create-only HOST business export from the complete actual readonce r4 READY."""
from pathlib import Path
import hashlib,json,os,runpy,stat,sys,time
B=Path('/home/qq/hepta-razr-root1876-20261129')
OUT=B/'ordinary118-readonce-business-factory-e57dd0181fd1-r4'
AUTHOR={"path":"/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-business-author-e57dd0181fd1-r4/SOURCE-MANIFEST.json","bytes":1315,"sha256":"0f91a19a32e1fd68f594a0c1ac5b66c2b0e59dc7af6f5e24903c5b68c13e02a2"}
LOADER={"path":"/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-business-author-e57dd0181fd1-r4/business118_loader.py","bytes":17308,"sha256":"7a634fec416a2c43ff31e207323910a418b3fb117d65e679039f1ed419b2ac2d"}
READY={"path":"/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-e57dd0181fd1-20261203-r4/READY.json","bytes":4358,"sha256":"e0105fd527b3efdf7c22c6dc04b20bfd66965171a55cd110ce97561113a72c26"}
def read(row):
 assert type(row)is dict and set(row)=={'path','bytes','sha256'}
 p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 assert p.is_absolute() and p.resolve()==p and B in p.parents and stat.S_ISREG(a.st_mode) and a.st_nlink==1
 assert(len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256'])
 assert all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))
 return raw
def put(name,value):
 p=OUT/name;raw=value if type(value)is bytes else(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
 fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
 assert p.read_bytes()==raw
 return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def main():
 import types
 ready=json.loads(read(READY));assert ready['passed']is True and ready['phone_operations']==0
 h=types.ModuleType('prepare_readonce_business118_source');h.__file__=LOADER['path']
 exec(compile(read(LOADER),h.__file__,'exec'),h.__dict__)
 manifest=h.author(AUTHOR);assert manifest['files']['business118_loader.py']==LOADER
 assert OUT.resolve()==OUT and OUT.parent==B and not OUT.exists();OUT.mkdir(mode=0o700)
 request=put('INPUT.json',dict(schema='hepta.ordinary118.business-export-input.v1',parent_ready=READY,author=AUTHOR))
 producer=put('bind_business118_bound.py',h.bind_literals(h.read(manifest['files']['bind_business118.py']),dict(INPUT_REF=request,AUTHOR_LOADER_REF=LOADER)))
 put('BUNDLE.json',dict(schema='hepta.ordinary118.business-export-factory.v1',source=request,producer=producer,parent_ready=READY,author=AUTHOR,phone_operations=0))
 started=time.perf_counter();sys.argv=[producer['path']]
 try:runpy.run_path(producer['path'],run_name='__main__')
 except SystemExit as e:
  if e.code not in(None,0):raise
 result=put('FACTORY-TIMING.json',dict(schema='hepta.ordinary118.actual-readonce-business-factory-timing.v1',passed=True,parent_ready=READY,author=AUTHOR,elapsed_seconds=time.perf_counter()-started,profiling_enabled=False,phone_operations=0))
 print(json.dumps(dict(passed=True,timing=result,phone_operations=0)))
if __name__=='__main__':main()

