#!/usr/bin/env python3
from pathlib import Path
import hashlib,json,re
root=Path(__file__).resolve().parents[1]
code=(root/'native/vlm-worker.cpp').read_text()
section=code.split('const Pin runtime_pins[] = {',1)[1].split('\n};',1)[0]
runtime=[{'name':name,'bytes':int(size),'sha256':sha} for name,size,sha in re.findall(r'\{"([^"\n]+)",(\d+),"([a-f0-9]{64})"\}',section)]
assert len(runtime)==10
files=[]
for sub in ['native','vendor','tools','tests']:
    for p in sorted((root/sub).rglob('*')):
        if p.is_file() and '__pycache__' not in p.parts:
            b=p.read_bytes();files.append({'path':str(p.relative_to(root)),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()})
data={'schema':'hepta.vlm.source.v1','llama_source_commit':'56354d960f6da37d0de1d52f3cc5254b24298423',
      'geniex_source_commit':'4049bea75d67e4e4c5b376baba7da3c4f5990c53','files':files,'runtime':runtime,
      'actions_dispatched':False,'phone_contacted':False}
(root/'SOURCE.json').write_text(json.dumps(data,indent=2)+'\n')
print(json.dumps({'files':len(files),'source_manifest_sha256':hashlib.sha256((root/'SOURCE.json').read_bytes()).hexdigest()}))
