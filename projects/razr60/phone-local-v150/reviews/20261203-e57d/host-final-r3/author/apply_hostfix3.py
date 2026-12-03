"""Create an independent complete HOST tree; keep the signed118 source frozen."""
from pathlib import Path
import ast,hashlib,json,os,runpy,zipfile
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
F=R/'hostfix-r3';S=F/'source';OLD=R/'source';PACKAGE=R/'package-source'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
 p=Path(p);need(p.is_absolute()and p.resolve(strict=True)==p and p.is_file()and not p.is_symlink()and p.stat().st_nlink==1,'canonical regular input '+str(p));a=p.stat();b=p.read_bytes();z=p.stat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'stable full read');return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 need(read(p)==b,'write readback');return ref(p)
def snapshot(root):
 paths=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in paths),'no source links');return [dict(path=p.relative_to(root).as_posix(),**pin(read(p)))for p in paths if p.is_file()]
def pinned(p,w):
 b=read(p);need(pin(b)==w,'whole pinned input '+str(p));return b
def inverse(raw,edits):
 t=raw.decode()
 for e in reversed(edits):
  if 'offset_after'in e:
   at=e['offset_after'];need(t[at:at+len(e['after'])]==e['after'],'positioned exact inverse');t=t[:at]+e['before']+t[at+len(e['after']):]
  else:need(t.count(e['after'])==e['count'],'whole unique inverse');t=t.replace(e['after'],e['before'],e['count'])
 return t.encode()
def forward(raw,edits):
 t=raw.decode()
 for e in edits:
  if 'offset_before'in e:
   at=e['offset_before'];need(t[at:at+len(e['before'])]==e['before'],'positioned exact forward');t=t[:at]+e['after']+t[at+len(e['before']):]
  else:need(t.count(e['before'])==e['count'],'whole unique forward');t=t.replace(e['before'],e['after'],e['count'])
 return t.encode()
os.umask(0o077);need(os.getuid()==1000 and not F.exists(),'ordinary UID and new HOST copy')
cm_path=R/'COMPILER-SOURCE-MANIFEST.json';cm=json.loads(pinned(cm_path,dict(bytes=960324,sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')))
old_manifest_path=R/'SOURCE-MANIFEST.json';old_manifest=json.loads(pinned(old_manifest_path,dict(bytes=959420,sha256='5303c4ec58949c13f2b34b83910bdb448398147a5c6a172d501f263e99f10528')))
old_before=snapshot(OLD);need(old_before==old_manifest['files'] and snapshot(PACKAGE)==cm['files'],'both frozen HOST and complete compiler tree exact')
need(len(old_before)==len(cm['files'])==3864 and len(cm['production_inputs'])==897,'closed whole source/compiler membership')
bundle=R/'author/HOSTFIX3-r1.zip';bundle_raw=pinned(bundle,dict(bytes=110760,sha256='e2b7c61a897896cccebd0cedff23fdec523451b5e892d281c585d5c5178ebb9d'))
with zipfile.ZipFile(bundle)as z:
 patches=json.loads(z.read('PATCHES.json'));new={row['path']:row for row in patches['changes']}
 need(len(new)==9 and len(z.namelist())==10 and set(z.namelist())=={'PATCHES.json'}|{'overlay/'+p for p in new},'closed9 HOST repairs')
 payload={p:z.read('overlay/'+p)for p in new}
prior=json.loads(read(R/'author/HOST-BINDINGS.json'))['files']+json.loads(read(R/'author/HOST-BINDINGS-EXTRA.json'))
existing={row['path']:row for row in prior};need(len(existing)==len(prior)==10,'original exact10 HOST changes')
allowed=set(existing)|set(new);production={r['path']for r in cm['production_inputs']}
need(len(allowed)==16 and not allowed.intersection(production),'exact16 distinct HOST helpers; no production/class/test mutation')
for relative,row in new.items():
 a=read(OLD/relative);b=payload[relative]
 need(pin(a)==row['original']and pin(b)==row['candidate']and inverse(b,row['edits'])==a and forward(a,row['edits'])==b,'all patch preconditions before new tree creation')
S.mkdir(parents=True,mode=0o700)
for row in old_before:
 b=read(OLD/row['path']);need(pin(b)=={k:row[k]for k in('bytes','sha256')},'stable old member')
 if row['path']in new:
  p=new[row['path']];need(pin(b)==p['original'] and pin(payload[row['path']])==p['candidate'],'complete reviewed before/after HOST bytes')
  candidate=payload[row['path']];need(inverse(candidate,p['edits'])==b and forward(b,p['edits'])==candidate,'whole HOST repair roundtrip');ast.parse(candidate);b=candidate
 save(S/row['path'],b)
after=snapshot(S);compiled={r['path']:r for r in cm['files']};changes=[]
for relative in sorted(allowed):
 a=read(PACKAGE/relative);b=read(S/relative);edits=[]
 if relative in existing:edits+=existing[relative]['edits']
 if relative in new:edits+=new[relative]['edits']
 need(inverse(b,edits)==a and forward(a,edits)==b and a!=b,'complete cumulative compiler-to-HOST roundtrip '+relative)
 changes.append(dict(path=relative,original=pin(a),candidate=pin(b),edits=edits,whole_original_restored=True))
need({r['path']for r in after if r!=compiled[r['path']]}==allowed,'exact complete16 helper delta only')
for row in cm['production_inputs']:need(pin(read(S/row['path']))=={k:compiled[row['path']][k]for k in('bytes','sha256')},'all897 production bytes unchanged')
sdk=runpy.run_path(str(S/'tools/current114_sdk.py'))['load'](S);sdk_ref=save(F/'SDK-DEPENDENCY.json',sdk.receipt())
old_failures=old_manifest['original_failed_results'];failures=list(old_failures)
for row in old_failures:need(ref(Path(row['path']))==row,'preserved original failed artifact')
outer=R/'full185-run-r2/RESULT.json';inner=R/'full185-run-r2/collection/RESULT.json';checks=R/'full185-run-r2/collection/gates/HOST-CHECKS.json'
pinned(outer,dict(bytes=8170,sha256='b174ffe2a18108e3bab9e9b29cc8b890d37f7577eec5b7dfecb1df3ad0ce4713'));inner_value=json.loads(pinned(inner,dict(bytes=34291,sha256='86fa82073fe45a8e580ba3a172d75bbae784b560fd50969c86b387569ef7333d')))
pinned(checks,dict(bytes=1162333,sha256='b593d67314ae3381da6c4168594505088249165503b130176a83542aa2ffab96'));need(inner_value['actual_gates']==185 and inner_value['passed_gates']==171 and len(inner_value['failed_gates'])==14 and len(inner_value['validator_errors'])==20,'preserve exact original actual118 failure')
failures += [ref(outer),ref(inner),ref(checks)]
missing=[]
for row in inner_value['failed_gates']:
 for kind in ('stdout','stderr'):
  p=checks.parent/(row['name']+'.'+kind);f=ref(p);need(f['bytes']==row[kind+'_bytes']and f['sha256']==row[kind+'_sha256'],'original real failed stream');failures.append(f)
 child=checks.parent/row['name']/'RESULT.json'
 if child.exists():failures.append(ref(child))
 else:missing.append(str(child))
failures=list({r['path']:r for r in failures}.values())
hostchange=save(F/'HOST-CHANGES.json',dict(schema='hepta.current118.host-only-binding-delta.v1',changes=changes,complete_compiler_manifest=ref(cm_path),no_production_changes=True,no_assertions_removed=True,phone_operations=0))
repair=save(F/'HOST-REPAIR-PROOF.json',dict(schema='hepta.current118.focused-host-repair-proof.v1',bundle=ref(bundle),patches=patches,cumulative_host_changes=hostchange,original_host_manifest=ref(old_manifest_path),crop_counter_audit=ref(R/'host-crop-counter-audit-r2/RESULT.json'),r2_failed_result=ref(inner),missing_failed_child_results=missing,original_java_tests_changed=False,original_java_templates_changed=False,phone_operations=0))
overlay=save(F/'PRODUCTION-OVERLAY.json',dict(schema='hepta.current118.complete-production-build-not-overlay.v1',production_overlay=False,all897_current_inputs_compiled=True,production_classes=1248,actual_sdk=sdk_ref,source_delta=ref(R/'author/DELTA117-TO118.json'),source_inputs_unchanged=True,phone_operations=0))
tree=hashlib.sha256(json.dumps(after,sort_keys=True,separators=(',',':')).encode()).hexdigest()
mf=save(F/'SOURCE-MANIFEST.json',dict(schema='hepta.current118.complete-host-source-freeze.v1',version_code=118,version_name='0.118.0',source_root=str(S),files=after,file_count=3864,production_inputs_count=897,production_inputs=cm['production_inputs'],tree_sha256=tree,actual_sdk118_dependency=sdk_ref,actual_compiler_source_manifest=ref(cm_path),host_changes=hostchange,production_overlay=overlay,original_failed_results=failures,phone_operations=0))
need(snapshot(OLD)==old_before and snapshot(PACKAGE)==cm['files']and snapshot(S)==after,'all source snapshots unchanged across qualification')
rr=save(F/'PREPARE-RESULT.json',dict(schema='hepta.current118.hostfix3.preparation.v1',passed=True,source_manifest=mf,host_changes=hostchange,repair_proof=repair,production_changes=0,host_changed_files=16,source_files=3864,production_inputs=897,production_classes=1248,original_sources_unchanged=True,original_failed_artifacts_unchanged=True,phone_operations=0,full185_pass_claimed=False))
print(json.dumps(dict(passed=True,result=rr,source_manifest=mf,host_changed_files=16,phone_operations=0)),flush=True)
