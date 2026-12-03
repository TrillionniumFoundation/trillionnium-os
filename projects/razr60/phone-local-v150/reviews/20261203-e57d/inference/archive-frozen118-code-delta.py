#!/usr/bin/env python3
"""Package only 14 exact frozen production text files for a review-area archive.
No phone, Git operation, build, vendor/runtime binary, key or private app data.
"""
from pathlib import Path,PurePosixPath
import hashlib,io,json,os,stat,sys,zipfile

SOURCE=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/source')
OUTPUT=Path('/home/qq/hepta-frozen118-code-delta-e57dd0181fd1-20261203-r1')
MANIFEST='PUBLIC114-TO-FROZEN118-CODE-DELTA.json'
ARCHIVE='PUBLIC114-TO-FROZEN118-CODE-DELTA.zip'
PUBLIC='18e63298b59d67229ba1b93c4b1e6ba04217bfbe'
TREE='354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'
def need(ok,why):
    if not ok:raise RuntimeError(why)
def pin(raw):return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def read(path):
    a=path.lstat();need(path.is_absolute()and path.resolve()==path and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical single-link regular source '+str(path))
    b=path.read_bytes();z=path.lstat();key=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(key(a)==key(z)and len(b)==a.st_size,'unchanged complete bytes '+str(path));return b
def write(path,raw):
    with path.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    need(read(path)==raw,'output complete readback');return {'path':str(path),**pin(raw)}
def archive(members):
    stream=io.BytesIO()
    with zipfile.ZipFile(stream,'w',compression=zipfile.ZIP_STORED,allowZip64=False)as z:
        for name,raw in sorted(members.items()):
            info=zipfile.ZipInfo(name,date_time=(1980,1,1,0,0,0));info.create_system=3
            info.compress_type=zipfile.ZIP_STORED;info.external_attr=(stat.S_IFREG|0o644)<<16
            info.comment=b'';info.extra=b'';z.writestr(info,raw)
        z.comment=b''
    return stream.getvalue()

payload=json.load(sys.stdin)
need(payload['schema']=='hepta.frozen118.production-delta-archive-input.v1','closed payload schema')
manifest_raw=payload['manifest_text'].encode('utf-8');need(pin(manifest_raw)==payload['manifest_pin'],'exact root-reviewed delta bytes')
delta=json.loads(manifest_raw)
need(delta['schema']=='hepta.public114-to-frozen118.code-delta.v1'and delta['public_commit']==PUBLIC
     and delta['source_tree']==TREE and delta['changes']==14 and len(delta['changed'])==14,'exact delta identity/count')
need(not OUTPUT.exists(),'fresh independent output directory')
members={MANIFEST:manifest_raw};rows=[];seen=set()
for row in delta['changed']:
    name=row['path'];rel=PurePosixPath(name)
    need(not rel.is_absolute()and '..'not in rel.parts and str(rel)==name and name not in seen,'safe distinct source path')
    need(name=='AndroidManifest.xml'or(name.startswith('src/org/trillionnium/hepta/')and name.endswith('.java')),'production text-only allowlist')
    seen.add(name);expected=row['frozen118'];need(expected['path']==name,'source path binding')
    raw=read(SOURCE/name);raw.decode('utf-8','strict')
    need(b'\0'not in raw and pin(raw)=={k:expected[k]for k in('bytes','sha256')},'full frozen source pin '+name)
    member='source/'+name;members[member]=raw
    rows.append({'source_path':str(SOURCE/name),'member':member,**pin(raw)})
need(len(members)==15,'exactly 14 sources plus unchanged delta')
raw=archive(members);need(raw==archive(members),'byte-deterministic archive re-encoding')
with zipfile.ZipFile(io.BytesIO(raw))as z:
    need(z.namelist()==sorted(members)and z.testzip()is None,'closed sorted archive and CRC')
    for name,body in members.items():need(z.read(name)==body,'whole member readback '+name)
for row in rows:need(pin(read(Path(row['source_path'])))=={k:row[k]for k in('bytes','sha256')},'source unchanged after archive '+row['member'])
os.umask(0o077);OUTPUT.mkdir()
result=write(OUTPUT/ARCHIVE,raw);manifest=write(OUTPUT/MANIFEST,manifest_raw)
receipt={'schema':'hepta.frozen118.production-delta-archive-receipt.v1','passed':True,'archive':result,'manifest':manifest,
         'public_commit':PUBLIC,'source_tree_reference':TREE,'whole_tree_rehashed_by_this_packager':False,
         'source_files':rows,'source_count':14,'member_count':15,'sources_unchanged':True,'full_file_hashes_verified':True,
         'deterministic':True,'zip_compression':'stored','zip_timestamp':'1980-01-01T00:00:00','zip_order':'lexicographic',
         'phone_operations':0,'git_operations':0,'build_performed':False,'full_build_bundle':False,
         'vendor_binaries_included':False,'keys_included':False,'phone_data_included':False,'purpose':'review-area exact full source delta; not public114 direct replacement build'}
receipt_ref=write(OUTPUT/'ARCHIVE-RECEIPT.json',(json.dumps(receipt,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode('utf-8'))
print(json.dumps({'passed':True,'archive':result,'receipt':receipt_ref,'source_count':14,'phone_operations':0,'git_operations':0},ensure_ascii=False),flush=True)
