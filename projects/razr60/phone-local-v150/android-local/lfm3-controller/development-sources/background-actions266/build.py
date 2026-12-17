#!/usr/bin/python3
"""Compile the complete current source; retain the exact installed native cohort."""
import copy, hashlib, importlib.util, json, os, re, subprocess, sys, time, zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parent
BASE=Path('/home/qq/hepta-71b9-production264-r1')
SOURCE=ROOT/'source'
VERSION='0.266.0-local-bg-inference'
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
 report=dict(schema='hepta.266.complete-build.v1',passed=False,installed=False,signed=False,model_executions=0,phone_operations=0,steps=steps)
 def run(name,args,timeout=240):
  r=subprocess.run(list(map(str,args)),stdin=subprocess.DEVNULL,capture_output=True,timeout=timeout,env=dict(os.environ,LANG='C.UTF-8'))
  (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
  steps.append(dict(name=name,returncode=r.returncode,stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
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
  baseline_map=smap(BASE/'source');source_map=smap(SOURCE)
  delta={n:dict(before=baseline_map.get(n),after=source_map.get(n)) for n in sorted(set(baseline_map)|set(source_map)) if baseline_map.get(n)!=source_map.get(n)}
  need(delta and all(n=='AndroidManifest.xml' or n.startswith(('src/','tests/')) for n in delta),'unreviewed resource/native edit')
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
  dex=out/'dex';dex.mkdir()
  android=BASE/'compiler-dependencies/android.jar'
  cmd=[tools['java'],'-Xmx768m','-cp',tools['d8'],'com.android.tools.r8.D8','--release','--min-api','30','--lib',android,'--output',dex]
  for p in deps:
   if p.name not in ('android.jar','json-20240303.jar'):cmd+=['--classpath',p]
  run('d8',cmd+[jar])
  need(sorted(p.name for p in dex.iterdir())==['classes.dex'],'unexpected DEX layout')
  run('aapt-compile',[tools['aapt2'],'compile','--dir',SOURCE/'res','-o',out/'resources.zip'])
  run('aapt-link',[tools['aapt2'],'link','-I',android,'--manifest',SOURCE/'AndroidManifest.xml','-o',out/'resources.apk','--debug-mode',out/'resources.zip'])
  spec=importlib.util.spec_from_file_location('build_identity266',SOURCE/'tools/build_identity.py');identity=importlib.util.module_from_spec(spec);spec.loader.exec_module(identity)
  asset=enc(dict(schema='hepta.actual-build-inputs.v1',version_code=266,source_inputs=identity.source_inputs(SOURCE),build_configuration=identity.build_configuration(SOURCE,'diagnostic')))
  donor=BASE/'build-r1/current-unsigned.apk'
  oldpayload=zmap(donor);newresources=zmap(out/'resources.apk')
  overrides={'classes.dex':(dex/'classes.dex').read_bytes(),'assets/hepta-build-identity.json':asset}
  with zipfile.ZipFile(donor) as z,zipfile.ZipFile(out/'resources.apk') as resources,zipfile.ZipFile(out/'unaligned.apk','x') as target:
   need(all(n in z.namelist() for n in newresources),'unexpected new resource')
   for info in z.infolist():
    n=info.filename;data=overrides[n] if n in overrides else resources.read(n) if n in newresources else z.read(n)
    target.writestr(copy.copy(info),data)
  apk=out/'hepta-local-0.266.0-local-bg-inference-unsigned.apk'
  run('zipalign',[tools['zipalign'],'-p','4',out/'unaligned.apk',apk])
  run('alignment',[tools['zipalign'],'-c','-p','4',apk])
  payload=zmap(apk);allowed={'classes.dex','assets/hepta-build-identity.json','AndroidManifest.xml'}
  need(set(payload)==set(oldpayload),'payload members changed')
  need(all(payload[n]==oldpayload[n] for n in payload if n not in allowed),'retained payload changed')
  need({n:v for n,v in payload.items() if n.startswith('lib/')}==lock['native_payload_inventory'],'native inventory changed')
  badge=run('badging',[tools['aapt2'],'dump','badging',apk]).decode()
  need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badge)==[('org.trillionnium.hepta.local','266',VERSION)],'version mismatch')
  permissions=run('permissions',[tools['aapt2'],'dump','permissions',apk]).decode()
  need('android.permission.INTERNET' not in permissions,'unexpected network permission')
  need(smap(SOURCE)==source_map,'source changed during build')
  report.update(passed=True,java_sources=len(java),java_classes=len(newclasses),unchanged_classes=len(oldclasses)-len([n for n in oldclasses if oldclasses[n]!=newclasses.get(n)]),changed_classes=changed,compiled_app=ref(jar),unsigned_apk=ref(apk),payload=payload,source_manifest=ref(out/'SOURCE-MANIFEST.json'),source_delta=ref(out/'SOURCE-DELTA.json'),native_members_unchanged=45,no_internet_permission=True,version_code=266,version_name=VERSION)
 except Exception as e:
  import traceback
  report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
 report['elapsed_seconds']=time.monotonic()-beg;(out/'RESULT.json').write_bytes(enc(report))
 print(json.dumps(dict(passed=report['passed'],result=ref(out/'RESULT.json'),error=report.get('error'),java_sources=report.get('java_sources'),java_classes=report.get('java_classes'))))
 return 0 if report['passed'] else 1
if __name__=='__main__':sys.exit(main())
