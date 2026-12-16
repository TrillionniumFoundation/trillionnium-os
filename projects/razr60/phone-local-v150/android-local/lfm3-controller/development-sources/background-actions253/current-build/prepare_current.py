#!/usr/bin/env python3
"""Copy the reviewed current product into one independently rebuildable closure."""
import argparse,hashlib,importlib.util,json,os,re,sys
from pathlib import Path
sys.dont_write_bytecode=True
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--build-result',type=Path,required=True); p.add_argument('--build-result-sha256',required=True); p.add_argument('--build-result-bytes',type=int,required=True)
p.add_argument('--output',type=Path,required=True); a=p.parse_args()
here=Path(__file__).resolve().parent; builder=here/'build_current.py'
expected_builder='2f15e52d864c5e671c4d4a7c33ed2427d9ca2a93945e8625c34719c8bc5c4917'
if hashlib.sha256(builder.read_bytes()).hexdigest()!=expected_builder: raise RuntimeError('current rebuild source differs')
spec=importlib.util.spec_from_file_location('current_closure_build',builder); b=importlib.util.module_from_spec(spec); spec.loader.exec_module(b)
b.need(sys.flags.isolated==1 and not sys.flags.optimize,'python3 -I -B required')
b.need(re.fullmatch(r'/home/qq/hepta-2817368e-integrated253-r[0-9]+/build-r[0-9]+/RESULT.json',str(a.build_result)) and a.output==Path('/home/qq/hepta-2817368e-production253-r1') and not a.output.exists(),'exact reviewed253 input and fresh current destination required')
report=json.loads(b.checked(a.build_result,(a.build_result_bytes,a.build_result_sha256)))
b.need(report['passed'] is True and report['version_code']==253 and report['java_sources']==390 and report['java_classes']==1767 and report['signed'] is False and report['installed'] is False,'completed full253 build required')
base=a.build_result.parent
def pinned(row):
    path=Path(row['path']); b.need(path.parent==base,'current build input escaped'); return b.checked(path,(row['bytes'],row['sha256']))
manifest_bytes=pinned(report['source_manifest']); manifest=json.loads(manifest_bytes)
b.need(b.source_map(base/'source')==manifest,'complete current source tree differs')
jar=pinned(report['compiled_app']); apk=pinned(report['unsigned_apk'])
dependency_file=Path('/home/qq/hepta-2817368e-integrated252-r1/MINIMUM-DEPENDENCIES.json')
dependency_bytes=b.checked(dependency_file,(7835,'1a5641027812430db4b707897e62e7fca70286f2e31206d3a1ce10ad622555ae'))
deps=json.loads(dependency_bytes)
b.need(len(deps['compiler_files'])==8 and len(report['native_payload_inventory'])==44,'current dependency scope differs')
out=a.output; out.mkdir(mode=0o700); retained={}
def publish(name,data):
    target=b.relative(out,name); target.parent.mkdir(parents=True,exist_ok=True)
    with target.open('xb') as f: f.write(data); f.flush(); os.fsync(f.fileno())
    ref=b.reference(target); b.need(ref['sha256']==b.digest(data),'retained copy differs')
    retained[name]=dict(bytes=ref['bytes'],sha256=ref['sha256'])
for name,digest in manifest.items():
    data=b.raw_file(b.relative(base/'source',name)); b.need(b.digest(data)==digest,'source input changed during consolidation'); publish('source/'+name,data)
publish('build_current.py',b.raw_file(builder)); publish('prepare_current.py',b.raw_file(Path(__file__).resolve()))
publish('payload.apk',apk); publish('compiled-app.jar',jar)
publish('evidence/BUILD-RESULT.json',b.raw_file(a.build_result)); publish('evidence/SOURCE-MANIFEST.json',manifest_bytes)
compiler=[]
for row in deps['compiler_files']:
    name=row['path']; path=Path('/home/qq/hepta-ede0-final226-unified-staging-r1')/name
    b.need(Path(name).parent==Path('compiler-dependencies'),'unexpected compiler dependency path')
    publish(name,b.checked(path,(row['bytes'],row['sha256']))); compiler.append(name)
lock=dict(schema='hepta.current-product-closure.v1',version_code=253,version_name=report['version_name'],java_sources=report['java_sources'],java_classes=report['java_classes'],source_files=manifest,retained_files={n:v for n,v in retained.items() if not n.startswith('source/')},compiler_dependencies=compiler,external_tools=deps['external_tools'],runtime_module_image=deps['runtime_module_image'],toolchain_root=deps['keep_complete_toolchain_root'],native_rebuilt=False,native_payload_inventory=report['native_payload_inventory'],historical_builder_dependencies=[],phone_operations=0,model_executions=0)
b.inputs(out,lock); b.need(b.source_map(base/'source')==manifest,'current source changed during copy'); b.checked(a.build_result,(a.build_result_bytes,a.build_result_sha256))
b.put(out/'CLOSURE.json',lock)
receipt=dict(schema='hepta.current-product-consolidation.v1',passed=True,closure=b.reference(out/'CLOSURE.json'),builder=b.reference(out/'build_current.py'),original_build=b.reference(a.build_result),source_files=len(manifest),java_sources=390,java_classes=1767,retained_bytes=sum(v['bytes'] for v in retained.values()),deleted_bytes=0,rebuild_verified=False,phone_operations=0,installed=False,business_verified=False)
b.put(out/'PREPARATION.json',receipt); print(json.dumps(receipt))
