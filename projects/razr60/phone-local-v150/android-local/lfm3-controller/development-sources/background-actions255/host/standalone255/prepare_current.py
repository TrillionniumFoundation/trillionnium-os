#!/usr/bin/env python3
"""Retain the exact qualified 255 product in a new standalone HOST directory."""
import argparse,ast,hashlib,importlib.util,io,json,os,stat,sys,zipfile
from pathlib import Path

BASE=Path('/home/qq/hepta-2817368e-integrated255-r2')
ROOT=Path('/home/qq/hepta-2817368e-production255-r1')
TEMPLATE=Path('/home/qq/hepta-2817368e-production254-r1')
BUILDER_PIN=(12234,'5080ff5f188df170cc4e56522a63b90310b224a7160761b1be1a7e0577905200')
TEMPLATE_PIN=(241249,'5ce56119bbda573248a55095844105f69cd01533e8aad429c1b0a9b5a2e4f27c')
PINS={
 'CLOSURE.json':(243589,'fdfd75c30301363466df73abaf043e2a5f8218bea069e1c5510cb44618fdb45e'),
 'SOURCE-MANIFEST.json':(226102,'dbf568293a537bec6104c16e4ba93ac1082ccfb7bfda8b4c62ad45b10524cb08'),
 'build-r1/RESULT.json':(63552,'b2308e8955f659ef5ba3913b4d35b7283f172f645ac92fd6ed9d8ceb9541a801'),
 'FINAL-GATES.json':(1799,'8b0e6befc6ad9db9a71f9a9f36b4feff0b1c69784ad1e01a4e93541d4501d46f')}
JAR=dict(path=str(BASE/'build-r1/compiled-app.jar'),bytes=5254506,sha256='65451dccfb7d88bca5da7c58d4b2a1a53f8f65fe52d32a6f31038610d0071156')
APK=dict(path=str(BASE/'build-r1/current-unsigned.apk'),bytes=48067199,sha256='1a4a52ed9777a937bf16f6f48d6175ae049e21ec0888ed30052aa8849a4c6525')

def need(ok,message):
 if not ok:raise RuntimeError(message)

def sha(data):return hashlib.sha256(data).hexdigest()

def raw(path,pin=None):
 path=Path(path)
 need(path.is_absolute() and path.resolve()==path,'absolute nonsymlink input required')
 before=path.lstat()
 need(stat.S_ISREG(before.st_mode) and before.st_nlink==1,'single-link regular input required')
 data=path.read_bytes();after=path.lstat()
 need(len(data)==after.st_size and all(getattr(before,k)==getattr(after,k) for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'input changed while reading')
 if pin is not None:need((len(data),sha(data))==tuple(pin),'pinned input differs: '+str(path))
 return data

def pin(data):return dict(bytes=len(data),sha256=sha(data))

def ref(path):return dict(path=str(path),**pin(raw(path)))

def relative(name):
 p=Path(name)
 need(name and not p.is_absolute() and '..' not in p.parts and p.as_posix()==name,'unsafe relative path')
 return p

def js(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()

def write(path,data):
 need(path.is_absolute() and ROOT in path.parents and path.resolve()==path,'write outside the new root refused')
 path.parent.mkdir(mode=0o700,parents=True,exist_ok=True)
 with path.open('xb') as f:
  f.write(data);f.flush();os.fsync(f.fileno())
 need(raw(path)==data,'new file read-back differs')
 dfd=os.open(path.parent,os.O_RDONLY|os.O_DIRECTORY)
 try:os.fsync(dfd)
 finally:os.close(dfd)

def sources(root):
 result={}
 for path in sorted(root.rglob('*')):
  need(not path.is_symlink(),'source symlink refused')
  if path.is_file():result[path.relative_to(root).as_posix()]=sha(raw(path))
  else:need(path.is_dir(),'special source object refused')
 return result

def zip_members(data):
 result={}
 with zipfile.ZipFile(io.BytesIO(data)) as z:
  for item in z.infolist():
   need(item.filename not in result and not item.is_dir(),'duplicate/directory archive member')
   relative(item.filename)
   result[item.filename]=pin(z.read(item))
 return result

def signature_member(name):
 upper=name.upper()
 return upper=='META-INF/MANIFEST.MF' or (upper.startswith('META-INF/') and (upper.endswith(('.SF','.RSA','.DSA','.EC')) or upper.split('/')[-1].startswith('SIG-')))

def read_reference(value):return raw(Path(value['path']),(value['bytes'],value['sha256']))

def main():
 parser=argparse.ArgumentParser(description=__doc__)
 parser.add_argument('--self-sha256',required=True)
 args=parser.parse_args()
 need(sys.flags.isolated==1 and sys.dont_write_bytecode and not sys.flags.optimize,'python3 -I -B required')
 need(ROOT.is_dir() and ROOT.resolve()==ROOT and not ROOT.is_symlink(),'new standalone root required')
 need(set(p.name for p in ROOT.iterdir())=={'prepare_current.py','build_current.py'},'new root may contain only the reviewed bootstrap pair')
 here=Path(__file__).resolve()
 need(here==ROOT/'prepare_current.py','run the preparer in the new root')
 selfraw=raw(here);need(sha(selfraw)==args.self_sha256,'reviewed preparer hash differs')
 builder=raw(ROOT/'build_current.py',BUILDER_PIN);ast.parse(builder)
 originals={name:raw(BASE/relative(name),expected) for name,expected in PINS.items()}
 template_raw=raw(TEMPLATE/'CLOSURE.json',TEMPLATE_PIN)
 old=json.loads(originals['CLOSURE.json']);built=json.loads(originals['build-r1/RESULT.json'])
 gates=json.loads(originals['FINAL-GATES.json']);template=json.loads(template_raw)
 need(old['schema']=='hepta.product255-closed-build.v1' and old['version_code']==255 and old['version_name']=='0.255.0-geniex013-bg-actions','wrong qualified current product')
 need(template['schema']=='hepta.current-product-closure.v1' and template['version_code']==254,'wrong standalone template')
 need(built['schema']=='hepta.product255-complete-build.v1' and built['passed'] is True and built['version_code']==255 and built['version_name']==old['version_name'],'complete 255 build qualification missing')
 need(built['closure_sha256']==PINS['CLOSURE.json'][1] and built['compiled_app']==JAR and built['unsigned_apk']==APK,'qualified product identity differs')
 need(built['source_manifest']==dict(path=str(BASE/'SOURCE-MANIFEST.json'),bytes=PINS['SOURCE-MANIFEST.json'][0],sha256=PINS['SOURCE-MANIFEST.json'][1]),'qualified source manifest identity differs')
 need(built['java_sources']==built['whole_java_sources_compiled']==391 and built['java_classes']==1781 and built['payload_members']==68 and built['native_members_retained']==44,'qualified source/class/payload census differs')
 need(built['native_rebuilt_by_this_builder'] is False and built['phone_operations']==0 and built['model_executions']==0 and built['business_verified'] is False and built['installed'] is False,'HOST build scope differs')
 need(built['all_unrelated_classes_byte_identical'] is True and built['all_unrelated_apk_payload_members_byte_identical'] is True and built['apk_payload_delta']['native_changed']==[],'unrelated retained product qualification differs')
 need(old['native_overrides']=={} and old['native_payload_inventory']==template['native_payload_inventory'],'255 native payload is not the retained 254 payload')
 need(len(old['source_files'])==1529 and old['java_sources']==391 and sources(BASE/'source')==old['source_files'] and json.loads(originals['SOURCE-MANIFEST.json'])==old['source_files'],'complete current source census differs')
 need(gates['schema']=='hepta255.final-product-gates.v1' and gates['passed'] is True and gates['product']==JAR and gates['production_recompiled'] is False,'same-product final gates missing')
 need(gates['phone_operations']==0 and gates['model_executions']==0 and gates['business_success_verified'] is False and gates['native_members_byte_identical_to254']==44,'final-gate scope differs')
 need(set(gates['qualifications'])=={'mobi','proc_diagnostic','physical','qwen','timing'},'exact affected gate index differs')
 for key in ['compiler_dependencies','external_tools','runtime_module_image','toolchain_root']:
  need(old[key]==template[key],'fixed compiler input changed: '+key)
 need(len(old['compiler_dependencies'])==8,'eight compiler dependencies required')
 for p in old['external_tools'].values():read_reference(p)
 read_reference(old['runtime_module_image'])
 jar=read_reference(JAR);payload=read_reference(APK)
 jar_map=zip_members(jar);payload_map=zip_members(payload)
 need(len(jar_map)==1781 and all(n.endswith('.class') for n in jar_map),'current JAR class inventory differs')
 need(len(payload_map)==68 and not any(signature_member(n) for n in payload_map),'unsigned current APK inventory required')
 native={n:p for n,p in payload_map.items() if n.startswith('lib/')}
 need(len(native)==44 and native==old['native_payload_inventory'],'current native payload pins differ')
 need('classes.dex' in payload_map and 'classes2.dex' in payload_map,'both retained APK DEX members required')
 deps={}
 for name in old['compiler_dependencies']:
  p=old['retained_files'][name]
  deps[name]=raw(BASE/relative(name),(p['bytes'],p['sha256']))
 gate_raw={}
 for kind,p in gates['qualifications'].items():
  data=read_reference(p);item=json.loads(data)
  need(item.get('passed') is True,'retained gate is not passing: '+kind)
  if 'product' in item:need(item['product']==JAR,'gate product differs: '+kind)
  gate_raw[kind]=data
 timing_raw=read_reference(gates['timing_runner_receipt'])
 supplemental={}
 for name in ['INTEGRATION-INPUTS.json','SOURCE-BOUNDARIES.json']:
  p=old['retained_files'][name]
  supplemental[name]=raw(BASE/relative(name),(p['bytes'],p['sha256']))
 # Every external input is checked before the first product data is created.
 retained={'build_current.py':pin(builder),'prepare_current.py':pin(selfraw)}
 def keep(name,data):
  write(ROOT/relative(name),data);retained[name]=pin(data)
 for name,h in old['source_files'].items():
  data=raw(BASE/'source'/relative(name))
  need(sha(data)==h,'source changed during copy: '+name)
  write(ROOT/'source'/relative(name),data)
 keep('SOURCE-MANIFEST.json',originals['SOURCE-MANIFEST.json'])
 keep('compiled-app.jar',jar);keep('payload.apk',payload)
 for name,data in deps.items():keep(name,data)
 for source,dest in [('CLOSURE.json','evidence/QUALIFIED-CLOSURE.json'),('build-r1/RESULT.json','evidence/BUILD-RESULT.json'),('SOURCE-MANIFEST.json','evidence/SOURCE-MANIFEST.json'),('FINAL-GATES.json','evidence/FINAL-GATES.json')]:
  keep(dest,originals[source])
 keep('evidence/TEMPLATE-CLOSURE.json',template_raw)
 for name,data in supplemental.items():keep('evidence/'+name,data)
 evidence_index={}
 for kind,data in gate_raw.items():
  name='evidence/gates/'+kind+'-RESULT.json';keep(name,data)
  evidence_index[kind]=dict(original=gates['qualifications'][kind],current_relative_path=name,**pin(data))
 keep('evidence/gates/timing-INHERITED-RESULT.json',timing_raw)
 evidence_index['timing_runner_receipt']=dict(original=gates['timing_runner_receipt'],current_relative_path='evidence/gates/timing-INHERITED-RESULT.json',**pin(timing_raw))
 keep('evidence/GATE-INDEX.json',js(evidence_index))
 keep('PAYLOAD-MANIFEST.json',js(payload_map))
 hidden=[str(BASE),str(TEMPLATE),'/home/qq/hepta-2817368e-integrated254-r1']
 lock=dict(schema='hepta.current-product-closure.v1',version_code=255,version_name=old['version_name'],source_files=old['source_files'],retained_files=retained,compiler_dependencies=old['compiler_dependencies'],external_tools=old['external_tools'],runtime_module_image=old['runtime_module_image'],toolchain_root=old['toolchain_root'],java_sources=391,java_classes=1781,payload_members=68,native_payload_inventory=native,secondary_dex=payload_map['classes2.dex'],historical_builder_dependencies=[],historical_roots_hidden=hidden,phone_operations=0,model_executions=0,native_rebuilt=False)
 write(ROOT/'CLOSURE.json',js(lock))
 spec=importlib.util.spec_from_file_location('hepta_current255_inputs',ROOT/'build_current.py')
 module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);module.inputs(ROOT,lock)
 need(sources(BASE/'source')==old['source_files'],'qualified source changed during preparation')
 for name,p in PINS.items():raw(BASE/relative(name),p)
 raw(TEMPLATE/'CLOSURE.json',TEMPLATE_PIN);raw(ROOT/'build_current.py',BUILDER_PIN)
 need(raw(here)==selfraw,'preparer changed during preparation')
 read_reference(JAR);read_reference(APK)
 result=dict(schema='hepta255.current-product-stage.v1',passed=True,root=str(ROOT),source_members=1529,java_sources=391,java_classes=1781,compiler_dependencies=8,payload_members=68,native_members=44,classes2_dex_retained=True,closure=ref(ROOT/'CLOSURE.json'),builder=ref(ROOT/'build_current.py'),preparer=ref(here),source_manifest=ref(ROOT/'SOURCE-MANIFEST.json'),payload_manifest=ref(ROOT/'PAYLOAD-MANIFEST.json'),jar=ref(ROOT/'compiled-app.jar'),payload=ref(ROOT/'payload.apk'),qualified_closure=ref(ROOT/'evidence/QUALIFIED-CLOSURE.json'),qualified_build_result=ref(ROOT/'evidence/BUILD-RESULT.json'),final_gates=ref(ROOT/'evidence/FINAL-GATES.json'),production_source_changes=0,historical_builder_dependencies=[],phone_operations=0,model_executions=0,native_rebuilt=False,installed=False,business_verified=False,rebuild_pending=True,signing_keys_or_helpers_copied=False)
 write(ROOT/'PREPARE-RESULT.json',js(result))
 print(json.dumps(result,sort_keys=True))

if __name__=='__main__':main()
