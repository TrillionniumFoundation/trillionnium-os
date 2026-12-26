"""Exact 0.13 native packaging gate. No inference or external access."""
import hashlib,importlib.util,json,re,sys,tempfile
from pathlib import Path
def _read(p,row):
 p=Path(p)
 if not p.is_file()or p.is_symlink()or p.resolve()!=p:raise ValueError('regular canonical input required: '+str(p))
 b=p.read_bytes()
 if len(b)!=row['bytes']or hashlib.sha256(b).hexdigest()!=row['sha256']:raise ValueError('pinned bytes changed: '+str(p))
 return b
def verify_component(source,component,runtime):
 source=Path(source).resolve(strict=True);runtime=Path(runtime).resolve(strict=True)
 names={'text':'local-text-runtime-pins.json','ui_venus':'ui-venus-runtime-pins.json','vlm':'local-vlm-runtime-pins.json'}
 p=json.loads((source/'native'/names[component]).read_bytes())
 if p.get('schema')!='hepta.geniex013.worker-packaging.v1'or p.get('component')!=component or p.get('sdk_version')!='0.13.0':raise ValueError('current component scope')
 if p['sdk_commit']!='4049bea75d67e4e4c5b376baba7da3c4f5990c53'or p['llama_commit']!='56354d960f6da37d0de1d52f3cc5254b24298423':raise ValueError('current component ABI')
 if component=='text':
  if p.get('text_source_root')!='native/runtime-candidates/nonwarm-owned-cancel/build-source':raise ValueError('exact text source lineage required')
  text_source=source/p['text_source_root']
  if not text_source.is_dir()or text_source.is_symlink()or text_source.resolve()!=text_source:raise ValueError('canonical text source root')
  actual_files=list(text_source.rglob('*'))
  if any(q.is_symlink()for q in actual_files):raise ValueError('text source aliases')
  actual_names={str(q.relative_to(source))for q in actual_files if q.is_file()}
  expected_names={row['path']for row in p['source_files']}
  if len(p['source_files'])!=40 or len(expected_names)!=40 or actual_names!=expected_names:raise ValueError('exact forty text source membership')
 for row in p['source_files']:
  relative=Path(row['path'])
  if relative.is_absolute()or'..'in relative.parts:raise ValueError('unsafe source path')
  _read(source/relative,row)
 receipt=json.loads(_read(source/p['native_build_receipt']['path'],p['native_build_receipt']))
 if not receipt.get('passed')or receipt['mm_select']!=p['mm_select']or receipt.get('phone_operations')!=0:raise ValueError('actual HOST build receipt')
 worker=p['worker'];built=receipt[component]['worker']
 if any(worker[k]!=built[k]for k in('bytes','sha256')):raise ValueError('worker/compiler mismatch')
 _read(runtime/worker['apk_name'],worker)
 if component in ('ui_venus','vlm'):
  java=(source/'src/org/trillionnium/hepta/local'/('UiVenusPins.java'if component=='ui_venus'else'VlmPins.java')).read_text()
  if re.findall(r'\bWORKER_SHA\s*=\s*"([0-9a-f]{64})"',java)!=[worker['sha256']]or re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L',java)!=[str(worker['bytes'])]:raise ValueError('Java worker pin mismatch')
 if component=='text':
  old=list(sys.path);sys.path.insert(0,str(text_source/'native'))
  try:
   spec=importlib.util.spec_from_file_location('g13_verify_generator',text_source/'native/generate_adapter.py');g=importlib.util.module_from_spec(spec);spec.loader.exec_module(g)
   with tempfile.TemporaryDirectory(prefix='g13-native-verify-')as d:
    a=g.generate(text_source,Path(d))
    if a['adapted_sha256']!=p['generated_source_sha256']or a['sdk_version']!='0.13.0'or a['llama_source_commit']!=p['llama_commit']:raise ValueError('generated text mismatch')
  finally:sys.path[:]=old
 return {worker['apk_name']:{**worker,'path':runtime/worker['apk_name'],'provenance':'geniex013_complete216_native_build'}}
def native_pack_members(source,manifest_path):
 source=Path(source).resolve(strict=True);manifest_path=Path(manifest_path).resolve(strict=True);pack=manifest_path.parent
 m=json.loads(manifest_path.read_bytes());sdk=json.loads((source/'native/geniex-runtime-pins.json').read_bytes())
 if m.get('schema')!='hepta.geniex013.complete-native-pack.v1'or sdk.get('sdk_version')!='0.13.0'or len(sdk['files'])!=11:raise ValueError('complete 0.13 family required')
 expected={r['name']:r for r in sdk['files']}
 for component in('text','ui_venus','vlm'):
  for name,row in verify_component(source,component,pack/'runtime').items():expected[name]={k:row[k]for k in('bytes','sha256')};expected[name]['name']=name
 if len(m['files'])!=14 or len(expected)!=14 or {r['name']for r in m['files']}!=set(expected):raise ValueError('exact11SDK+3worker membership')
 if {p.name for p in(pack/'runtime').iterdir()}!=set(expected):raise ValueError('runtime membership differs')
 result={}
 for row in m['files']:
  name=row['name']
  if row['path']!='runtime/'+name or row['apk_path']!='lib/arm64-v8a/'+name or {k:row[k]for k in('name','bytes','sha256')}!=expected[name]:raise ValueError('native member identity')
  result[row['apk_path']]=_read(pack/row['path'],row)
 return result,{'schema':'hepta.geniex013.native-pack-check.v1','passed':True,'members':14,'mm_select':m['mm_select'],'phone_contacted':False,'ordinary_app_runtime_qualified':False}
