#!/usr/bin/env python3
"""Create one immutable complete246 build stage from pinned reviewed sources."""
import hashlib,json,os,stat,sys
from pathlib import Path

def need(value,message):
    if not value:raise RuntimeError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def raw(path):
    path=Path(path);need(path.is_absolute() and path.resolve()==path,'absolute nonsymlink input required')
    a=path.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1,'regular single-link input required')
    data=path.read_bytes();b=path.lstat()
    need(all(getattr(a,k)==getattr(b,k) for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'input changed during read')
    return data
def pin(path):
    data=raw(path);return dict(path=str(path),bytes=len(data),sha256=sha(data))
def checked(row):
    data=raw(row['path']);need(len(data)==row['bytes'] and sha(data)==row['sha256'],'pinned input differs: '+row['path']);return data
def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb') as f:f.write(data);f.flush();os.fsync(f.fileno())
    need(raw(path)==data,'published bytes differ');return pin(path)

p=json.load(sys.stdin)
work=Path('/home/qq/hepta-2817368e-integrated246-r1')
need(p['work']==str(work) and not work.exists(),'fresh246 stage required')
manifest=json.loads(p['files']['CANDIDATE-MANIFEST.json'])
plan=json.loads(p['files']['SOURCE-PLAN.json'])
source_paths=json.loads(p['files']['HOST-SOURCES.json'])
need(manifest['version_code']==246 and len(plan)==16 and len(manifest['patches'])==22,'reviewed246 membership required')
need(set(manifest['patches'])==set(source_paths),'patch path membership differs')
before=[]
for row in plan:checked(row['actual245_preimage']);before.append(row['actual245_preimage']);checked(row['candidate'])
payloads={}
for rel,spec in manifest['patches'].items():
    need(rel.startswith(('src/','native/')) and '..' not in Path(rel).parts,'relative source required')
    payloads[rel]=checked(dict(path=source_paths[rel],bytes=spec['bytes'],sha256=spec['sha256']))
work.mkdir(mode=0o700)
published=[]
for name,text in p['files'].items():
    need(Path(name).name==name and name.endswith(('.py','.json')),'top-level reviewed file required')
    published.append(write(work/name,text.encode()))
for rel,data in payloads.items():published.append(write(work/'patches-r1'/rel,data))
for row in before:checked(row)
for rel,spec in manifest['patches'].items():checked(dict(path=source_paths[rel],bytes=spec['bytes'],sha256=spec['sha256']))
report=dict(schema='hepta246.reviewed-source-stage.v1',passed=True,work=str(work),files=published,
    actual245_preimages=before,candidate_java_sources=len(plan),cumulative_patches=len(payloads),
    phone_operations=0,model_executions=0,compiled=False,signed=False)
result=write(work/'STAGE-RESULT.json',(json.dumps(report,indent=2,sort_keys=True)+'\n').encode())
print(json.dumps(dict(passed=True,result=result,files=len(published))),flush=True)
