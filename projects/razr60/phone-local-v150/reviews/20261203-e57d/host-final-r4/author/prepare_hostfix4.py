"""Copy complete current118 HOST inputs and two reviewed qualification repairs."""
from pathlib import Path
import ast,hashlib,json,os,runpy,zipfile
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
OLD=R/'hostfix-r3';F=R/'hostfix-r4';S=F/'source';PKG=R/'package-source'
BUNDLE=R/'author/HOSTFIX4-JOINT-r1.zip'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
 need(p.is_absolute()and p.resolve(strict=True)==p and p.is_file()and not p.is_symlink()and p.stat().st_nlink==1,'canonical regular input '+str(p));a=p.stat();b=p.read_bytes();z=p.stat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'stable complete input');return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def save(p,v):
 b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 need(read(p)==b,'complete write readback');return ref(p)
def snap(root):
 paths=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in paths),'no source links');return [dict(path=p.relative_to(root).as_posix(),**pin(read(p)))for p in paths if p.is_file()]
def transform(raw,edits,back=False):
 t=raw.decode()
 for e in reversed(edits)if back else edits:
  a,b=(e['after'],e['before'])if back else(e['before'],e['after']);position='offset_after'if back else'offset_before'
  if position in e:
   at=e[position];need(t[at:at+len(a)]==a,'exact positioned source seam');t=t[:at]+b+t[at+len(a):]
  else:need(t.count(a)==e['count'],'exact whole source seam');t=t.replace(a,b,e['count'])
 return t.encode()
os.umask(0o077);need(os.getuid()==1000 and not F.exists(),'ordinary UID and independent fresh HOST copy')
old_manifest=OLD/'SOURCE-MANIFEST.json';need(pin(read(old_manifest))==dict(bytes=970175,sha256='e7372b5957c44ba11f6ad74cf6f10056d1ee054285d9bb89cabec2e3d1d1318e'),'exact frozen failed184 source')
mf=json.loads(read(old_manifest));before=snap(OLD/'source');need(before==mf['files']and len(before)==3864,'whole original HOST source stable')
cm_path=R/'COMPILER-SOURCE-MANIFEST.json';need(pin(read(cm_path))==dict(bytes=960324,sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306'),'actual compiler manifest');cm=json.loads(read(cm_path));need(snap(PKG)==cm['files'],'whole compiled package source stable')
need(pin(read(BUNDLE))=={'bytes': 37525, 'sha256': '48e622af92887e9b974ecf9791847212887ab037e3e0a3a58ea1bb3f4badc85e'},'complete reviewed calendar bundle')
with zipfile.ZipFile(BUNDLE)as z:
 need(set(z.namelist())=={'PATCHES.json','QUALIFIER-REGRESSION.json','overlay/tests/native-calendar-final-input/run_action_host.py','overlay/tools/host_gate085.py'},'closed two-file HOST repair bundle')
 patch=json.loads(z.read('PATCHES.json'));regression=json.loads(z.read('QUALIFIER-REGRESSION.json'));need(regression['passed']is True and regression['cases']==12 and regression['current_Java_fixture_executed']is False,'actual complete qualifier positive/negative proof')
 changes={row['path']:row for row in patch['changes']};need(len(patch['changes'])==len(changes)==2 and set(changes)=={'tests/native-calendar-final-input/run_action_host.py','tools/host_gate085.py'},'exact two reviewed HOST repairs')
 payload={relative:z.read('overlay/'+relative)for relative in changes}
 for relative,change in changes.items():
  candidate=payload[relative];original=read(OLD/'source'/relative)
  need(pin(original)==change['original']and pin(candidate)==change['candidate']and transform(candidate,change['edits'],True)==original and transform(original,change['edits'])==candidate,'whole original and candidate inverse '+relative);ast.parse(candidate)
S.mkdir(parents=True,mode=0o700)
for row in before:
 raw=read(OLD/'source'/row['path']);need(pin(raw)=={k:row[k]for k in('bytes','sha256')},'stable complete original member');save(S/row['path'],payload.get(row['path'],raw))
after=snap(S);need({r['path']for r,q in zip(after,before)if r!=q}==set(changes),'exact two complete HOST files changed')
old_changes_path=OLD/'HOST-CHANGES.json';need(pin(read(old_changes_path))==dict(bytes=52190,sha256='4a3b2fc8195a1e5c55cbdfcd4dc7b2465e3d37d3211d819d571bc4edba05f999'),'complete sixteen prior HOST bindings')
hostchanges=json.loads(read(old_changes_path));rows=hostchanges['changes'];need(len(rows)==16 and len({x['path']for x in rows})==16,'closed cumulative sixteen helpers')
for row in rows:
 if row['path']in changes:
  change=changes[row['path']];need(row['candidate']==change['original'],'exact prior HOST candidate');row['edits']+=change['edits'];row['candidate']=change['candidate']
 a=read(PKG/row['path']);b=read(S/row['path']);need(pin(a)==row['original']and pin(b)==row['candidate']and transform(b,row['edits'],True)==a and transform(a,row['edits'])==b,'complete cumulative source inverse')
compiled={r['path']:r for r in cm['files']};need({r['path']for r in after if r!=compiled[r['path']]}=={r['path']for r in rows},'exact complete compiler to HOST delta')
for row in cm['production_inputs']:need(pin(read(S/row['path']))=={k:compiled[row['path']][k]for k in('bytes','sha256')},'all897 actual production inputs unchanged')
sdk=runpy.run_path(str(S/'tools/current114_sdk.py'))['load'](S);sdkref=save(F/'SDK-DEPENDENCY.json',sdk.receipt())
failure_refs=[]
for path,w in [(OLD/'full185-run-r1/RESULT.json',dict(bytes=4768,sha256='402670f13ef6822e00198db16dc37d00925a709d7d69490dc2ec833674d38039')),(OLD/'full185-run-r1/collection/RESULT.json',dict(bytes=27968,sha256='474e83aaa5fb3852e10b8dc9c2a613fc4c9ac946880a2a9c72d8992a38a0585a')),(OLD/'full185-run-r1/collection/gates/HOST-CHECKS.json',dict(bytes=1181026,sha256='132e8a0ac514f74a77a2e6097cb8b5e50e5cc38f84a9cea2de572d5a7cacae76'))]:
 need(pin(read(path))==w,'actual184 failure retained');failure_refs.append(ref(path))
for name in ('native-calendar-final-input.stdout','native-calendar-final-input.stderr','native-calendar-final-input/RESULT.json','native-calendar-final-input/final-action.stdout','native-calendar-final-input/final-action.stderr','native-calendar-final-input/final-action/RESULT.json','native-xiaomi-preview-navigation.stdout','native-xiaomi-preview-navigation.stderr','native-xiaomi-preview-navigation/RESULT.json','native-xiaomi-ordinary-preview.stdout','native-xiaomi-ordinary-preview.stderr','native-xiaomi-ordinary-preview/RESULT.json'):
 failure_refs.append(ref(OLD/'full185-run-r1/collection/gates'/name))
for row in mf['original_failed_results']:need(ref(Path(row['path']))==row,'all prior failed evidence unchanged')
hc=save(F/'HOST-CHANGES.json',hostchanges)
prior_repair=json.loads(read(OLD/'HOST-REPAIR-PROOF.json'))
repair=save(F/'HOST-REPAIR-PROOF.json',dict(schema='hepta.current118.focused-host-repair-proof.v1',bundle=ref(BUNDLE),patches=patch,qualifier_regression=regression,cumulative_host_changes=hc,original_host_manifest=ref(old_manifest),prior_host_changes=ref(old_changes_path),prior_repair_proof=ref(OLD/'HOST-REPAIR-PROOF.json'),crop_counter_audit=prior_repair['crop_counter_audit'],r2_failed_result=prior_repair['r2_failed_result'],r3_failed_result=ref(OLD/'full185-run-r1/collection/RESULT.json'),actual184_failed_results=failure_refs,missing_failed_child_results=prior_repair['missing_failed_child_results'],all_897_production_inputs_unchanged=True,original_java_tests_changed=False,original_java_templates_changed=False,phone_operations=0))
overlay=json.loads(read(OLD/'PRODUCTION-OVERLAY.json'));overlay['actual_sdk']=sdkref;overlayref=save(F/'PRODUCTION-OVERLAY.json',overlay)
mf.update(source_root=str(S),files=after,tree_sha256=hashlib.sha256(json.dumps(after,sort_keys=True,separators=(',',':')).encode()).hexdigest(),actual_sdk118_dependency=sdkref,host_changes=hc,production_overlay=overlayref,original_failed_results=list({r['path']:r for r in mf['original_failed_results']+failure_refs}.values()))
new_manifest=save(F/'SOURCE-MANIFEST.json',mf)
need(snap(OLD/'source')==before and snap(PKG)==cm['files']and snap(S)==after,'all source snapshots stable')
rr=save(F/'PREPARE-RESULT.json',dict(schema='hepta.current118.hostfix4.preparation.v1',passed=True,source_manifest=new_manifest,host_changes=hc,repair_proof=repair,production_changes=0,host_changed_files=16,source_files=3864,production_inputs=897,production_classes=1248,original_sources_unchanged=True,phone_operations=0,full185_pass_claimed=False))
print(json.dumps(dict(passed=True,result=rr,source_manifest=new_manifest)),flush=True)
