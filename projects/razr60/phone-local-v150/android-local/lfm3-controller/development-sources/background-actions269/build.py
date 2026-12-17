#!/usr/bin/python3
"""Build reviewed269 source; retain 268 Java except receiver routes and the two worker pins."""
import copy, hashlib, importlib.util, json, os, re, subprocess, sys, time, zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parent
BASE=Path('/home/qq/hepta-71b9-production264-r1')
SOURCE=ROOT/'source'
VERSION='0.269.0-local-bg-resident'
ADMISSION_SHA='08ea8d1a7af02e080eabec442e5d09c4049006f4490a32f59a9596f21c9d0a98'
WORKER_SHA='5ba4d736fa6c1fb88c463e7fe57a8473319323e41070119ac7480e5443bf6150'
WORKER_BYTES=250920
def sha(b): return hashlib.sha256(b).hexdigest()
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def enc(v):return (json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def need(v,m):
 if not v:raise RuntimeError(m)
def smap(p):
 return {str(x.relative_to(p)):sha(x.read_bytes()) for x in sorted(p.rglob('*')) if x.is_file() and '__pycache__' not in x.parts and x.suffix!='.pyc'}
def zmap(p):
 with zipfile.ZipFile(p) as z:
  need(len(z.namelist())==len(set(z.namelist())),'duplicate ZIP members')
  return {n:dict(bytes=len(z.read(n)),sha256=sha(z.read(n))) for n in z.namelist()}
def main():
 out=ROOT/'build';out.mkdir(mode=0o700);steps=[];beg=time.monotonic()
 report=dict(schema='hepta.269.complete-build.v1',passed=False,installed=False,signed=False,model_executions=0,phone_operations=0,steps=steps)
 def run(name,args,timeout=240):
  compiler_tmp=ROOT/'compiler-tmp';compiler_tmp.mkdir(mode=0o700,exist_ok=True)
  need(compiler_tmp.resolve()==compiler_tmp and compiler_tmp.is_dir(),'private compiler temporary directory required')
  actual_args=list(map(str,args))
  if Path(actual_args[0]).name=='javac':actual_args.insert(1,'-J-Djava.io.tmpdir='+str(compiler_tmp))
  elif Path(actual_args[0]).name=='java':actual_args.insert(1,'-Djava.io.tmpdir='+str(compiler_tmp))
  r=subprocess.run(actual_args,stdin=subprocess.DEVNULL,capture_output=True,timeout=timeout,env=dict(os.environ,LANG='C.UTF-8',TMPDIR=str(compiler_tmp)))
  (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
  steps.append(dict(name=name,argv=actual_args,compiler_temporary_directory=str(compiler_tmp),returncode=r.returncode,stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
  need(r.returncode==0,name+' failed')
  return r.stdout
 try:
  lock=json.loads((BASE/'CLOSURE.json').read_text())
  tools={n:Path(v['path']) for n,v in lock['external_tools'].items()}
  for n,v in lock['external_tools'].items(): need(ref(tools[n])['sha256']==v['sha256'],'tool changed: '+n)
  deps=[BASE/n for n in lock['compiler_dependencies']]
  for p in deps:
   pin=lock['retained_files'][str(p.relative_to(BASE))]
   need(ref(p)['sha256']==pin['sha256'],'compiler dependency changed')
  admission_path=ROOT/'SOURCE-ADMISSION.json'
  need(ref(admission_path)['sha256']==ADMISSION_SHA,'reviewed source/native admission changed')
  admission=json.loads(admission_path.read_bytes())
  need(admission['schema']=='hepta.269.exact-source-native-admission.v1','269 source admission domain')
  for key in ('baseline267_build','baseline267_source_manifest','baseline267_compiled_app','frozen_source_manifest','delta_from267'):
   value=admission[key];need(ref(Path(value['path']))==value,'admission input changed: '+key)
  for key in ('baseline268_build','baseline268_signed','baseline268_source_manifest','baseline268_compiled_app','delta_from268','receiver_qualification','pinset_qualification'):
   value=admission[key];need(ref(Path(value['path']))==value,'269 admission input changed: '+key)
  map268=json.loads(Path(admission['baseline268_source_manifest']['path']).read_bytes())
  need(smap(Path(admission['baseline268_source_root']))==map268,'frozen268 source changed')
  map267=json.loads(Path(admission['baseline267_source_manifest']['path']).read_bytes())
  need(smap(Path(admission['baseline267_source_root']))==map267,'frozen267 source changed')
  baseline_map=smap(BASE/'source');source_map=smap(SOURCE)
  need(source_map==json.loads(Path(admission['frozen_source_manifest']['path']).read_bytes()),'candidate source changed after review')
  delta267={n:dict(before=map267.get(n),after=source_map.get(n)) for n in sorted(set(map267)|set(source_map)) if map267.get(n)!=source_map.get(n)}
  need(delta267==json.loads(Path(admission['delta_from267']['path']).read_bytes()),'source delta is outside reviewed269 change')
  delta268={n:dict(before=map268.get(n),after=source_map.get(n)) for n in sorted(set(map268)|set(source_map)) if map268.get(n)!=source_map.get(n)}
  need(delta268==json.loads(Path(admission['delta_from268']['path']).read_bytes()),'source delta outside fixed269 changes')
  special={'native/vlm-worker/native/vlm-worker.cpp','native/vlm-worker/SOURCE.json','native/local-vlm-runtime-pins.json',
      'provenance/sico2b-general/VLM-BUILD.json','provenance/sico2b-general/COMPONENT-BUILD.json',
      'provenance/resident-pinset269/VLM-BUILD.json','provenance/resident-pinset269/COMPONENT-BUILD.json',
      'provenance/resident-pinset269/QUALIFICATION.json'}
  need(set(admission['reviewed_native_and_provenance'])==special,'exact native/provenance scope required')
  worker=Path(admission['worker']['path']);need(ref(worker)==admission['worker'],'qualified worker changed')
  need(worker.name=='libhepta_local_vlm_runner.so' and worker.stat().st_size==WORKER_BYTES
       and ref(worker)['sha256']==WORKER_SHA,'qualified resident pinset worker identity')
  need(ref(SOURCE/'native/local-vlm-runtime-pins.json')==admission['native_pins'],'current component pins changed')
  component=json.loads((SOURCE/'provenance/resident-pinset269/COMPONENT-BUILD.json').read_bytes())
  need(component['schema']=='hepta.vlm.rebuilt-component-cohort.v1' and component['passed'] is True
       and component['rebuilt_components']==['vlm_worker'] and component['sdk_cohort_rebuilt'] is False
       and component['phone_operations']==0,'scoped actual worker build evidence required')
  receipt=json.loads((SOURCE/'provenance/resident-pinset269/VLM-BUILD.json').read_bytes())
  need(ref(SOURCE/'provenance/resident-pinset269/VLM-BUILD.json')==component['rebuilt_vlm_receipt'],'actual worker build receipt changed')
  need(component['vlm']['worker']==receipt['worker'] and receipt['sdk_cpp_undefined_closure_complete'] is True,'component/compiler mismatch')
  spec=importlib.util.spec_from_file_location('native_component269',SOURCE/'tools/verify_native_upgrade_pack.py')
  verifier=importlib.util.module_from_spec(spec);spec.loader.exec_module(verifier)
  component_check=verifier.verify_component(SOURCE,'vlm',worker.parent)
  (out/'NATIVE-COMPONENT-CHECK.json').write_bytes(enc(dict(passed=True,component='vlm',
      qualified_worker=ref(worker),result=json.loads(json.dumps(component_check,default=str)),
      sdk_cohort_rebuilt=False,phone_operations=0)))
  native_expected=copy.deepcopy(lock['native_payload_inventory'])
  worker_member='lib/arm64-v8a/'+worker.name
  need(worker_member in native_expected and len(native_expected)==45,'fixed original native membership')
  native_expected[worker_member]=dict(bytes=worker.stat().st_size,sha256=ref(worker)['sha256'])
  delta={n:dict(before=baseline_map.get(n),after=source_map.get(n)) for n in sorted(set(baseline_map)|set(source_map)) if baseline_map.get(n)!=source_map.get(n)}
  need(delta and all(n=='AndroidManifest.xml' or n.startswith(('src/','tests/')) or n in special for n in delta),'unreviewed resource/native edit')
  (out/'SOURCE-MANIFEST.json').write_bytes(enc(source_map));(out/'SOURCE-DELTA.json').write_bytes(enc(delta))
  java=sorted((SOURCE/'src').rglob('*.java'));classes=out/'classes';classes.mkdir()
  run('javac',[tools['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',classes,*java])
  jar=out/'compiled-app.jar'
  with zipfile.ZipFile(jar,'x',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
   for p in sorted(classes.rglob('*.class')):
    info=zipfile.ZipInfo(str(p.relative_to(classes)),(1980,1,1,0,0,0));info.external_attr=33188<<16
    z.writestr(info,p.read_bytes(),compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
  oldclasses=zmap(BASE/'build-r1/compiled-app.jar');newclasses=zmap(jar)
  prefixes=[n[4:-5] for n in delta if n.startswith('src/') and n.endswith('.java')]
  changed=[n for n in sorted(set(oldclasses)|set(newclasses)) if oldclasses.get(n)!=newclasses.get(n)]
  need(all(any(n==p+'.class' or n.startswith(p+'$') for p in prefixes) for n in changed),'unmodified source generated different classes')
  need(set(oldclasses)<=set(newclasses),'class removed')
  classes267=zmap(Path(admission['baseline267_compiled_app']['path']))
  changed267=[n for n in sorted(set(classes267)|set(newclasses)) if classes267.get(n)!=newclasses.get(n)]
  prefixes267=[n[4:-5] for n in delta267 if n.startswith('src/') and n.endswith('.java')]
  need(all(any(n==p+'.class' or n.startswith(p+'$') for p in prefixes267) for n in changed267),'unmodified267 source generated different classes')
  need(set(classes267)<=set(newclasses),'267 class removed')
  physical_prefixes=['org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence',
      'org/trillionnium/hepta/background/ProfileOwnedTask']
  physical_classes=[n for n in classes267 if any(n==p+'.class' or n.startswith(p+'$') for p in physical_prefixes)]
  need(physical_classes and all(classes267[n]==newclasses.get(n) for n in physical_classes),'267 physical task classes changed')
  (out/'CLASS-CONTINUITY267.json').write_bytes(enc(dict(passed=True,baseline=admission['baseline267_compiled_app'],
      changed_classes=changed267,unchanged_classes=len(classes267)-len([n for n in classes267 if classes267[n]!=newclasses.get(n)]),
      exact_physical_classes={n:newclasses[n] for n in sorted(physical_classes)})))
  classes268=zmap(Path(admission['baseline268_compiled_app']['path']))
  changed268=[n for n in sorted(set(classes268)|set(newclasses)) if classes268.get(n)!=newclasses.get(n)]
  prefixes268=[n[4:-5] for n in delta268 if n.startswith('src/') and n.endswith('.java')]
  expected_source_families=['org/trillionnium/hepta/local/'+n for n in ('LocalModelReceiveFile','LocalModelReceiveProvider','LocalModelStagedSource','VlmPins')]
  need(sorted(prefixes268)==sorted(expected_source_families),'269 production Java source scope differs')
  inlining_consumers=['org/trillionnium/hepta/local/VlmInferenceAdapter']
  need(source_map['src/'+inlining_consumers[0]+'.java']==map268['src/'+inlining_consumers[0]+'.java']=='6b4c4699211f6aee29b70376ea35837add5dc2baf9d38e9de8f54c63e013f976','constant consumer source changed')
  need(all(any(n==p+'.class' or n.startswith(p+'$') for p in prefixes268+inlining_consumers) for n in changed268),'269 Java outside reviewed source and inlined pin consumers')
  need(set(classes268)<=set(newclasses),'268 class removed')
  (out/'CLASS-CONTINUITY268.json').write_bytes(enc(dict(passed=True,baseline=admission['baseline268_compiled_app'],
      changed_classes=changed268,changed_source_families=prefixes268,permitted_constant_inlining_consumers=inlining_consumers,
      unchanged_classes=len(classes268)-len([n for n in classes268 if classes268[n]!=newclasses.get(n)]))))
  dex=out/'dex';dex.mkdir()
  android=BASE/'compiler-dependencies/android.jar'
  cmd=[tools['java'],'-Xmx768m','-cp',tools['d8'],'com.android.tools.r8.D8','--release','--min-api','30','--lib',android,'--output',dex]
  for p in deps:
   if p.name not in ('android.jar','json-20240303.jar'):cmd+=['--classpath',p]
  run('d8',cmd+[jar])
  need(sorted(p.name for p in dex.iterdir())==['classes.dex'],'unexpected DEX layout')
  run('aapt-compile',[tools['aapt2'],'compile','--dir',SOURCE/'res','-o',out/'resources.zip'])
  run('aapt-link',[tools['aapt2'],'link','-I',android,'--manifest',SOURCE/'AndroidManifest.xml','-o',out/'resources.apk','--debug-mode',out/'resources.zip'])
  spec=importlib.util.spec_from_file_location('build_identity269',SOURCE/'tools/build_identity.py');identity=importlib.util.module_from_spec(spec);spec.loader.exec_module(identity)
  asset=enc(dict(schema='hepta.actual-build-inputs.v1',version_code=269,source_inputs=identity.source_inputs(SOURCE),build_configuration=identity.build_configuration(SOURCE,'diagnostic')))
  donor=BASE/'build-r1/current-unsigned.apk'
  oldpayload=zmap(donor);newresources=zmap(out/'resources.apk')
  overrides={'classes.dex':(dex/'classes.dex').read_bytes(),'assets/hepta-build-identity.json':asset,worker_member:worker.read_bytes()}
  with zipfile.ZipFile(donor) as z,zipfile.ZipFile(out/'resources.apk') as resources,zipfile.ZipFile(out/'unaligned.apk','x') as target:
   need(all(n in z.namelist() for n in newresources),'unexpected new resource')
   for info in z.infolist():
    n=info.filename;data=overrides[n] if n in overrides else resources.read(n) if n in newresources else z.read(n)
    target.writestr(copy.copy(info),data)
  apk=out/'hepta-local-0.269.0-local-bg-resident-unsigned.apk'
  run('zipalign',[tools['zipalign'],'-p','4',out/'unaligned.apk',apk])
  run('alignment',[tools['zipalign'],'-c','-p','4',apk])
  payload=zmap(apk);allowed={'classes.dex','assets/hepta-build-identity.json','AndroidManifest.xml',worker_member}
  need(set(payload)==set(oldpayload),'payload members changed')
  need(all(payload[n]==oldpayload[n] for n in payload if n not in allowed),'retained payload changed')
  need({n:v for n,v in payload.items() if n.startswith('lib/')}==native_expected,'native inventory outside exact one-worker replacement')
  badge=run('badging',[tools['aapt2'],'dump','badging',apk]).decode()
  need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badge)==[('org.trillionnium.hepta.local','269',VERSION)],'version mismatch')
  permissions=run('permissions',[tools['aapt2'],'dump','permissions',apk]).decode()
  need('android.permission.INTERNET' not in permissions,'unexpected network permission')
  need(smap(SOURCE)==source_map,'source changed during build')
  report.update(passed=True,java_sources=len(java),java_classes=len(newclasses),unchanged_classes=len(oldclasses)-len([n for n in oldclasses if oldclasses[n]!=newclasses.get(n)]),changed_classes=changed,compiled_app=ref(jar),unsigned_apk=ref(apk),payload=payload,source_manifest=ref(out/'SOURCE-MANIFEST.json'),source_delta=ref(out/'SOURCE-DELTA.json'),native_members_unchanged=44,native_members_replaced=1,qualified_worker=ref(worker),native_component_check=ref(out/'NATIVE-COMPONENT-CHECK.json'),class_continuity267=ref(out/'CLASS-CONTINUITY267.json'),class_continuity268=ref(out/'CLASS-CONTINUITY268.json'),source_admission=ref(admission_path),no_internet_permission=True,version_code=269,version_name=VERSION)
 except Exception as e:
  import traceback
  report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
 report['elapsed_seconds']=time.monotonic()-beg;(out/'RESULT.json').write_bytes(enc(report))
 print(json.dumps(dict(passed=report['passed'],result=ref(out/'RESULT.json'),error=report.get('error'),java_sources=report.get('java_sources'),java_classes=report.get('java_classes'))))
 return 0 if report['passed'] else 1
if __name__=='__main__':sys.exit(main())

