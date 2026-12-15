#!/usr/bin/env python3
"""Exercise only the public verifier with a standalone reader; never load signing/credential helpers."""
import hashlib,importlib.util,json,stat,time,zipfile
from pathlib import Path
from types import SimpleNamespace
ROOT=Path(__file__).resolve().parent
SIGNER_SHA='46d224e3442c15c7e4281d12d4ff34ef79d972d7713decd4f9178d74f4415a0c'
def need(ok,why):
    if not ok:raise RuntimeError(why)
def raw(path):
    path=Path(path)
    need(path.is_absolute() and path.resolve()==path,'absolute nonsymlink public file required')
    need(path.name not in ('sign240.py','inject_and_sign240.py') and path.suffix not in ('.key','.jks','.keystore'),
         'Private signing or credential input forbidden in preparation')
    before=path.lstat();need(stat.S_ISREG(before.st_mode) and before.st_nlink==1,'regular public file required')
    data=path.read_bytes();after=path.lstat()
    need(all(getattr(before,k)==getattr(after,k) for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'public input changed')
    return data
def file_ref(path):
    data=raw(path);return dict(path=str(path),bytes=len(data),sha256=hashlib.sha256(data).hexdigest())
def checked(path,size,sha):
    ref=file_ref(path);need((ref['bytes'],ref['sha256'])==(size,sha),'Pinned public file differs: '+str(path));return ref
def read_ref(ref):checked(Path(ref['path']),ref['bytes'],ref['sha256']);return raw(Path(ref['path']))
def source_map(root):return {p.relative_to(root).as_posix():file_ref(p)['sha256'] for p in sorted(root.rglob('*')) if p.is_file()}
def signature_member(name):
    name=name.upper();return name=='META-INF/MANIFEST.MF' or name.startswith('META-INF/') and (name.endswith(('.SF','.RSA','.DSA','.EC')) or name.split('/')[-1].startswith('SIG-'))
def zip_map(path):
    out={}
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            need(not info.is_dir() and info.filename not in out,'Duplicate archive member')
            data=archive.read(info);out[info.filename]=dict(bytes=len(data),sha256=hashlib.sha256(data).hexdigest())
    return out
signer=ROOT/'sign250.py';need(file_ref(signer)['sha256']==SIGNER_SHA,'Prepared signer differs')
spec=importlib.util.spec_from_file_location('prepared250_public_verifier',signer)
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
h=SimpleNamespace(need=need,file_ref=file_ref,checked=checked,read_ref=read_ref,source_map=source_map,zip_map=zip_map,signature_member=signature_member)
began=time.monotonic();report=dict(schema='hepta250.public-signing-preflight-test.v1',passed=False,signer=file_ref(signer),signing_main_called=False,signing_helpers_loaded=False,credential_helpers_read=False,keys_read=False,signing_operations=0,phone_operations=0)
try:
    ref,b,payload,refs=m.verify(SimpleNamespace(build_result=ROOT/'build-r1/RESULT.json'),h)
    report.update(passed=True,build_result=ref,compiled_app=b['compiled_app'],qualification_refs=refs,payload_members=len(payload))
except Exception as error:report.update(error=type(error).__name__+': '+str(error))
report['elapsed_seconds']=time.monotonic()-began
out=ROOT/'SIGNER-PUBLIC-PREFLIGHT.json';need(not out.exists(),'Preserve original public preflight receipt')
out.write_text(json.dumps(report,sort_keys=True,indent=2)+'\n')
print(json.dumps(dict(passed=report['passed'],report=file_ref(out),error=report.get('error'))))
raise SystemExit(0 if report['passed'] else 1)
