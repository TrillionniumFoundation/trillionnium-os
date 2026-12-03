"""Bind and run the complete business factory after the genuine parent READY."""
from pathlib import Path
import hashlib,json,os,runpy,stat,sys,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
OUT=B/'ordinary118-business-export-factory-mobilemodels-r1'
AUTHOR=dict(path=str(B/'ordinary118-business-author-mobilemodels-r4/SOURCE-MANIFEST.json'),bytes=1270,
 sha256='5e9d9b9d1d344dbeb9541144d3b44ee77666cee05632b1d4393c523d391fa347')
LOADER=dict(path=str(B/'ordinary118-business-author-mobilemodels-r4/business118_loader.py'),bytes=17298,
 sha256='5776c815d33c73de2ab9e318f0995f268fda5ace414ce8d124a3546e286d77c5')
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
 value=json.load(sys.stdin);assert set(value)=={'schema','parent_ready','author'}
 assert value['schema']=='hepta.ordinary118.business-export-input.v1' and value['author']==AUTHOR
 assert value['parent_ready']['path']==str(B/'ordinary118-completed-mobilemodels-r1/READY.json')
 ready=json.loads(read(value['parent_ready']));assert ready['passed']is True and ready['phone_operations']==0
 h=types.ModuleType('prepare_business118_complete_source');h.__file__=LOADER['path'];exec(compile(read(LOADER),h.__file__,'exec'),h.__dict__)
 manifest=h.author(AUTHOR);assert manifest['files']['business118_loader.py']==LOADER
 assert OUT.resolve()==OUT and OUT.parent==B and not OUT.exists();OUT.mkdir(mode=0o700)
 source=put('INPUT.json',value)
 producer=put('bind_business118_bound.py',h.bind_literals(h.read(manifest['files']['bind_business118.py']),dict(INPUT_REF=source,AUTHOR_LOADER_REF=LOADER)))
 put('BUNDLE.json',dict(schema='hepta.ordinary118.business-export-factory.v1',source=source,producer=producer,parent_ready=value['parent_ready'],author=AUTHOR,phone_operations=0))
 sys.argv=[producer['path']];runpy.run_path(producer['path'],run_name='__main__')
if __name__=='__main__':main()
