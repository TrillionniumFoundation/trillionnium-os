"""Lossless create-only bundle of exact119 textual build reports, no binaries."""
from pathlib import Path
import hashlib,json,os,stat,sys,zipfile
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
OUT=R/'review-publication-r1'
rows=json.load(sys.stdin)
assert type(rows)is dict and rows
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
payload={};manifest=[]
for name,row in sorted(rows.items()):
 assert type(name)is str and not name.startswith('/') and '..'not in Path(name).parts
 assert Path(name).suffix in('.json','.py','.stdout','.stderr')
 assert type(row)is dict and set(row)=={'path','bytes','sha256'}
 p=Path(row['path']);assert p.is_absolute() and p.resolve()==p and R in p.parents
 a=p.lstat();assert stat.S_ISREG(a.st_mode)and a.st_nlink==1 and 0<=a.st_size<=4*1024*1024
 raw=p.read_bytes();z=p.lstat()
 assert all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))
 assert (len(raw),sha(raw))==(row['bytes'],row['sha256'])
 text=raw.decode('utf-8');assert 'BEGIN PRIVATE KEY'not in text and 'BEGIN RSA PRIVATE KEY'not in text
 if name.endswith('.json'):json.loads(text)
 payload[name]=raw;manifest.append(dict(member=name,original=row))
proof=dict(schema='hepta.candidate119.original-text-build-reports.v1',files=manifest,
 all_original_bytes_preserved=True,apk_or_model_or_native_or_key_binaries_included=False,
 phone_data_copied=False,phone_operations=0,host_reports_only=True)
payload['ORIGINAL-BUILD-REPORTS-MANIFEST.json']=encoded(proof)
os.umask(0o077);OUT.mkdir(mode=0o700)
target=OUT/'ORIGINAL-BUILD-REPORTS119.zip'
with zipfile.ZipFile(target,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=9)as archive:
 for name,raw in sorted(payload.items()):
  info=zipfile.ZipInfo(name,(1980,1,1,0,0,0));info.create_system=3;info.external_attr=0o100644<<16
  info.compress_type=zipfile.ZIP_DEFLATED;archive.writestr(info,raw,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
with zipfile.ZipFile(target)as archive:
 assert archive.namelist()==sorted(payload)
 for name,raw in payload.items():assert archive.read(name)==raw
raw=target.read_bytes()
result=dict(schema='hepta.candidate119.original-build-reports-export.v1',passed=True,report_count=len(manifest),
 raw_report_bytes=sum(row['original']['bytes']for row in manifest),
 archive=dict(path=str(target),bytes=len(raw),sha256=sha(raw)),phone_operations=0,
 all_original_bytes_preserved=True,private_binaries_included=False,phone_data_copied=False,
 manifest_sha256=sha(payload['ORIGINAL-BUILD-REPORTS-MANIFEST.json']))
p=OUT/'RESULT.json';raw=encoded(result)
with p.open('xb')as f:f.write(raw)
print(json.dumps(dict(result=dict(path=str(p),bytes=len(raw),sha256=sha(raw)),**result),sort_keys=True))
