#!/usr/bin/python3
"""Create one isolated complete264 from frozen263 and exact reviewed Java overlays.
This preparer has no Android/ADB/model/signing/Git operation."""
import copy,hashlib,json,os,stat,sys,zipfile
from pathlib import Path
BASE=Path('/home/qq/hepta-71b9-production263-r1')
ROOT=Path('/home/qq/hepta-71b9-production264-r1')
INPUT=Path('/home/qq/hepta-71b9-production264-inputs-r1/INPUTS.json')
VERSION='0.264.0-local-bg-launch-cleanup'
QUALIFIER='tests/launch256-current-history/qualify_complete.py'
BASE_CLOSURE='b1208b85a8ee983e4d03e3848dc877bb5c4927d8d4cff56ae87a3e16a6e4dc56'
BASE_MANIFEST='3d0da8f02bd0f4fa41cd1c377071d35344a0f184a950994097cdf3c00584f568'
BASE_BUILD1='20eef769179e3582f5ec300ec496ac2b6e72c2bfd79ddd8dbfc816d6411c5e75'
BASE_BUILD2='99278ca854c1609f0ecef80dc44bacc5a4253d94f2d64cbb888d21ebea69fadc'
BASE_JAR='6ed756ad6578faa69593a82fe69b4c705ce1beb2ed4f01518b6ee590c778110f'
L='src/org/trillionnium/hepta/local/'
B='src/org/trillionnium/hepta/background/'
ROLE_PATHS={
 'permission':{B+'BackgroundDisplayBroker.java',B+'BrokerProtocol.java',L+'BackgroundSession.java',
  L+'GeneralAppResource.java',L+'GeneralAppSession.java',L+'MainActivity.java',
  L+'ProfilePermissionAndroidAdapter.java',L+'ProfilePermissionUiSession.java',
  B+'GeneralAppPermissionRequest.java',L+'GeneralAppPermissionPreparation.java'},
 'launch':{B+'BackgroundDisplayBroker.java',B+'ProfileOwnedTask.java'},
 'cleanup':{L+'GeneralAppResource.java',L+'GeneralAppSession.java',L+'GeneralAppRecoveryClient.java',
  B+'GeneralAppContract.java',B+'GeneralAppRecoveryMain.java',B+'GeneralAppCompletedRecovery.java'}}
NEW={B+'GeneralAppPermissionRequest.java',L+'GeneralAppPermissionPreparation.java',B+'GeneralAppCompletedRecovery.java'}
def need(ok,message):
 if not ok:raise RuntimeError(message)
def sha(data):return hashlib.sha256(data).hexdigest()
def raw(path):
 p=Path(path);need(p.is_absolute() and p.resolve()==p,'canonical path required')
 before=p.lstat();need(stat.S_ISREG(before.st_mode) and before.st_nlink==1,'single-link file required')
 data=p.read_bytes();after=p.lstat()
 need(len(data)==after.st_size and all(getattr(before,k)==getattr(after,k)
  for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'changed read '+str(p))
 return data
def ref(p):
 data=raw(p);return dict(path=str(p),bytes=len(data),sha256=sha(data))
def pin(p):return {k:v for k,v in ref(p).items() if k!='path'}
def checked(p,want):
 data=raw(p)
 if isinstance(want,str):need(sha(data)==want,'SHA changed '+str(p))
 else:need((len(data),sha(data))==(want['bytes'],want['sha256']),'pin changed '+str(p))
 return data
def encoded(x):return (json.dumps(x,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def relative(root,name):
 p=Path(name);need(name and not p.is_absolute() and '..' not in p.parts and p.as_posix()==name,'invalid relative path')
 return root/p
def put(path,data):
 p=Path(path);need(p.is_absolute() and p.resolve()==p,'canonical destination required')
 p.parent.mkdir(mode=0o700,parents=True,exist_ok=True)
 with p.open('xb') as f:
  os.chmod(p,0o600);f.write(data);f.flush();os.fsync(f.fileno())
 need(raw(p)==data,'published bytes differ')
 fd=os.open(p.parent,os.O_RDONLY|os.O_DIRECTORY)
 try:os.fsync(fd)
 finally:os.close(fd)
 return ref(p)
def normalize(spec):
 if isinstance(spec,list):entries=spec
 else:entries=spec.get('edits',spec.get('changes'))
 need(isinstance(entries,list) and entries,'nonempty exact source transformations required')
 out=[]
 for e in entries:
  name=e.get('path',e.get('file'));before=e.get('before',e.get('old'));after=e.get('after',e.get('new'));count=e.get('count',1)
  need(isinstance(name,str) and isinstance(before,str) and before and isinstance(after,str)
   and type(count) is int and 0<count<=64,'malformed source transformation')
  out.append(dict(path=name,before=before,after=after,count=count))
 return out
def transform(raw_bytes,edits,reverse=False):
 t=raw_bytes.decode()
 for e in reversed(edits) if reverse else edits:
  old,new=(e['after'],e['before']) if reverse else (e['before'],e['after'])
  need(t.count(old)==e['count'],'ambiguous exact source anchor '+e['path'])
  t=t.replace(old,new)
 return t.encode()
def main():
 need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize,'python3 -I -B required')
 need(len(sys.argv)==2 and sha(raw(INPUT))==sys.argv[1],'exact reviewed input SHA required')
 inputs=json.loads(raw(INPUT));need(inputs['schema']=='hepta.product264.reviewed-inputs.v1'
  and inputs['version_code']==264 and inputs['version_name']==VERSION,'input version differs')
 checked(Path(__file__).resolve(),inputs['preparer'])
 old_raw=checked(BASE/'CLOSURE.json',BASE_CLOSURE);old=json.loads(old_raw)
 checked(BASE/'SOURCE-MANIFEST.json',BASE_MANIFEST)
 need(old['version_code']==263 and old['version_name']=='0.263.0-local-bg-compact-vl'
  and old['source_members']==1599 and old['java_sources']==405 and old['payload_members']==69,'complete frozen263 required')
 need(len(old['native_payload_inventory'])==45,'complete native cohort required')
 for name,want in old['source_files'].items():checked(relative(BASE/'source',name),want)
 for name,want in old['retained_files'].items():checked(relative(BASE,name),want)
 for want in list(old['external_tools'].values())+[old['runtime_module_image']]:checked(Path(want['path']),want)
 build1=checked(BASE/'build-r1/RESULT.json',BASE_BUILD1);build2=checked(BASE/'build-r2/RESULT.json',BASE_BUILD2)
 jar=checked(BASE/'build-r1/compiled-app.jar',BASE_JAR);need(checked(BASE/'build-r2/compiled-app.jar',BASE_JAR)==jar,'frozen full JAR mismatch')
 for data in (build1,build2):
  value=json.loads(data);need(value['passed'] is True and value['closure_sha256']==BASE_CLOSURE,'qualified baseline builds required')
 overlays={};evidence={};fixed=[];reviewed={};all_changes=[]
 def take(row):
  p=Path(row['path']);value=checked(p,row);fixed.append(ref(p));return value
 need(set(inputs['java_overlays'])==set(ROLE_PATHS),'exact Java overlay roles required')
 for role in ('permission','launch','cleanup'):
  item=inputs['java_overlays'][role];need(set(item['sources'])==ROLE_PATHS[role],'overlay source membership differs '+role)
  spec_bytes=take(item['exact_changes']);spec=json.loads(spec_bytes);changes=normalize(spec)
  need({e['path'] for e in changes}==ROLE_PATHS[role]-NEW,'exact existing source changes differ '+role)
  for index,h in enumerate(item['host_results']):
   data=take(h);value=json.loads(data);need(value['passed'] is True
    and value.get('phone_operations',0)==0 and value.get('model_executions',0)==0,'HOST qualification failed '+role)
   evidence[role+'/HOST-'+str(index)+'.json']=data
  need(item['host_results'],'qualified actual methods required')
  role_results={}
  for name,row in item['sources'].items():
   candidate=take(row['candidate']);edits=[e for e in changes if e['path']==name]
   if name in NEW:
    need(row['baseline'] is None and not edits and name not in old['source_files'] and name not in overlays,'new source collision')
    final=candidate
   else:
    before=take(row['baseline'])
    need(transform(candidate,edits,True)==before,'qualified inverse differs '+role+':'+name)
    ordered=overlays[name] if name in overlays else raw(BASE/'source'/name)
    if ordered!=before:
     need(role=='launch' and name==B+'BackgroundDisplayBroker.java','unexpected ordered overlay baseline '+role+':'+name)
    final=transform(ordered,edits)
    need(transform(final,edits,True)==ordered,'composed inverse differs '+name)
   overlays[name]=final
   role_results[name]=dict(qualified_source=row['candidate'],qualified_baseline=row['baseline'],
    ordered_result=dict(bytes=len(final),sha256=sha(final)))
  evidence[role+'/EXACT-CHANGES.json']=spec_bytes
  evidence[role+'/reviewed.patch']=take(item['patch'])
  evidence[role+'/DELIVERY.json']=take(item['delivery'])
  reviewed[role]=dict(sources=role_results,host_results=item['host_results'],exact_changes=item['exact_changes'],delivery=item['delivery'])
  all_changes.extend([dict(e,role=role) for e in changes])
 # Exact class closure comes from the already-qualified full cleanup+permission
 # JAR. Launch adds no class; the combined full compiler must reproduce this set.
 class_jar=take(inputs['class_closure_jar']);import io
 with zipfile.ZipFile(io.BytesIO(jar)) as z:base_classes=set(z.namelist())
 with zipfile.ZipFile(io.BytesIO(class_jar)) as z:qualified_classes=set(z.namelist())
 need(len(base_classes)==1828 and base_classes<=qualified_classes,'qualified class closure missing old members')
 added_classes=sorted(qualified_classes-base_classes)
 need(added_classes and added_classes==inputs['expected_added_classes_from_frozen263'],'exact added class list differs')
 allowed=[p[len('src/'):-len('.java')] for p in set().union(*ROLE_PATHS.values())]
 need(all(any(n==p+'.class' or n.startswith(p+'$') for p in allowed) for n in added_classes),'unapproved class addition')
 migration_bytes=take(inputs['build_migration']);migration=json.loads(migration_bytes)
 builder=take(inputs['builder']);qualifier=take(inputs['qualifier'])
 for before,candidate,entries,label in [
   (raw(BASE/'build_candidate.py'),builder,migration['builder_replacements'],'builder'),
   (raw(BASE/'source'/QUALIFIER),qualifier,migration['qualifier_replacements'],'qualifier')]:
  t=before.decode()
  for e in entries:
   need(t.count(e['before'])==e['count'],'mechanical migration ambiguity '+label);t=t.replace(e['before'],e['after'])
  need(t.encode()==candidate,'unreviewed build mutation '+label)
 overlays[QUALIFIER]=qualifier
 need(not ROOT.exists(),'fresh production264 output required');ROOT.mkdir(mode=0o700)
 for name in sorted(set(old['source_files'])|set(overlays)):
  data=overlays[name] if name in overlays else raw(relative(BASE/'source',name))
  if name=='AndroidManifest.xml':
   need(data.count(b'android:versionCode="263"')==1 and data.count(b'0.263.0-local-bg-compact-vl')==1,'original manifest differs')
   data=data.replace(b'android:versionCode="263"',b'android:versionCode="264"').replace(b'0.263.0-local-bg-compact-vl',VERSION.encode())
  put(relative(ROOT/'source',name),data)
 for name in old['retained_files']:
  if name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'):continue
  put(relative(ROOT,name),builder if name=='build_candidate.py' else raw(relative(BASE,name)))
 additions={
  'reference263/CLOSURE.json':old_raw,'reference263/SOURCE-MANIFEST.json':raw(BASE/'SOURCE-MANIFEST.json'),
  'reference263/compiled-app.jar':jar,'reference263/BUILD-RESULT-r1.json':build1,'reference263/BUILD-RESULT-r2.json':build2,
  'OVERLAY264-INPUTS.json':raw(INPUT),'prepare264.py':raw(Path(__file__).resolve()),
  'overlay264-evidence/BUILD-MIGRATION.json':migration_bytes,'overlay264-evidence/ORDERED-CHANGES.json':encoded(all_changes),
  'overlay264-evidence/QUALIFIED-CLASS-JAR.json':encoded(inputs['class_closure_jar'])}
 additions.update({'overlay264-evidence/'+name:data for name,data in evidence.items()})
 for name,data in additions.items():
  need(name not in old['retained_files'],'retained evidence collision');put(relative(ROOT,name),data)
 source_map={}
 for p in sorted((ROOT/'source').rglob('*')):
  need(not p.is_symlink() and (p.is_file() or p.is_dir()),'nonregular source')
  if p.is_file():source_map[p.relative_to(ROOT/'source').as_posix()]=sha(raw(p))
 added=sorted(set(source_map)-set(old['source_files']))
 changed=sorted(n for n in old['source_files'] if source_map.get(n)!=old['source_files'][n])
 need(set(old['source_files'])<=set(source_map) and set(added)==NEW
  and set(changed)|set(added)==set(overlays)|{'AndroidManifest.xml'},'unexpected complete source change')
 need(len(source_map)==1602 and sum(n.startswith('src/') and n.endswith('.java') for n in source_map)==408,'complete source count differs')
 lock=copy.deepcopy(old)
 lock.update(schema='hepta.product264.closed-candidate.v1',version_code=264,version_name=VERSION,source_files=source_map,
  source_members=len(source_map),java_sources=408,candidate_kind='Same-phase General launch read consolidation; deny-only owned General permission initialization; new typed completed-process readonly absence recovery',
  delta_from_frozen263=sorted(changed+added),frozen263_closure_sha256=BASE_CLOSURE,overlay264_inputs_sha256=sys.argv[1],
  reviewed264_overlays=reviewed,native_baseline263_inventory=copy.deepcopy(old['native_payload_inventory']),
  expected_added_classes_from_frozen263=added_classes)
 lock['source_delta']['added']=sorted(set(lock['source_delta']['added'])|set(added))
 lock['source_delta']['changed']=sorted((set(lock['source_delta']['changed'])|set(changed))-set(lock['source_delta']['added']))
 for name in ('delta_from_qualified_qwen258','delta_from_frozen259','delta_from_frozen260','delta_from_frozen261','delta_from_frozen262'):
  lock[name]=sorted(set(lock[name])|set(changed)|set(added))
 lock['historical_roots_hidden']=sorted(set(lock['historical_roots_hidden'])|{str(BASE),str(INPUT.parent)}|set(inputs['overlay_roots_hidden']))
 for name in ['build_candidate.py']+list(additions):lock['retained_files'][name]=pin(ROOT/name)
 put(ROOT/'SOURCE-MANIFEST.json',encoded(source_map));put(ROOT/'SOURCE-DELTA.json',encoded(lock['source_delta']))
 for name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'):lock['retained_files'][name]=pin(ROOT/name)
 need(lock['native_payload_inventory']==old['native_payload_inventory'] and lock['native_source_paths']==old['native_source_paths'],
  'unreviewed native change')
 for row in fixed:need(ref(row['path'])==row,'reviewed input changed during preparation')
 closure=put(ROOT/'CLOSURE.json',encoded(lock))
 result=put(ROOT/'PREPARE-RESULT.json',encoded(dict(schema='hepta.product264.prepared-candidate.v1',passed=True,closure=closure,
  source_manifest=ref(ROOT/'SOURCE-MANIFEST.json'),delta_from_frozen263=lock['delta_from_frozen263'],
  source_members=len(source_map),java_sources=408,expected_new_classes=added_classes,native_members_preserved_from263=45,
  phone_operations=0,model_executions=0,signed=False,installed=False)))
 print(json.dumps(dict(passed=True,result=result,closure=closure)),flush=True)
if __name__=='__main__':main()
