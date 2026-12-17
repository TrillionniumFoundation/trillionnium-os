#!/usr/bin/env python3
"""Freeze and qualify a coherent 0.13 comparison APK. HOST only, unsigned only."""
import argparse, difflib, hashlib, importlib.util, json, os, re, shutil, subprocess, sys, traceback, zipfile
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path('/home/qq/hepta-ede0-geniex013-candidate-r1/runtime013-integration-r1')
SDK=ROOT.parent;BASE=Path('/home/qq/hepta-ede0-combined216-moto-affinity-r1/source')
TEXT=SDK/'worker-build-r2';NDK=SDK/'toolchain-r28c/android-ndk-r28c';BIN=NDK/'toolchains/llvm/prebuilt/linux-x86_64/bin'
SDK_COMMIT='4049bea75d67e4e4c5b376baba7da3c4f5990c53';LLAMA_COMMIT='56354d960f6da37d0de1d52f3cc5254b24298423'
OLD_SDK='04825a3613e3e7277bcc7e18036bf63621df0ef1';OLD_LLAMA='ee4671584cbb7da8a281e7ee846c61083fb63f58'
BASE_APK=BASE.parent/'apk-r1/hepta-local-0.216.0.apk';BASE_APK_SHA='42c4b3e64d22901e3a624b1002c34535fe77fe4bdb977a9c51370a7b811aff72'
BASE_JAR=BASE.parent/'qualification/combined-business-r1/compiled-app.jar';BASE_JAR_SHA='66085c9a5a95dbfb6dbdb656020be23297ba450e50d8366457def572472595fb'
INPUTS=Path('/home/qq/hepta-ede0-release211-general-r1/retained-inputs/inputs/BUILD-INPUTS.json')
INPUTS_SHA='420657c5dbefd29f1eafbaf06de136601d0b4d4b2fcf90056d4fe536343d1dcd'
def need(v,m):
    if not v:raise ValueError(m)
def sha(p):
    h=hashlib.sha256()
    with Path(p).open('rb')as f:
        for b in iter(lambda:f.read(1048576),b''):h.update(b)
    return h.hexdigest()
def shab(b):return hashlib.sha256(b).hexdigest()
def ref(p):
    p=Path(p);return dict(path=str(p),bytes=p.stat().st_size,sha256=sha(p))
def dump(p,v):p.write_text(json.dumps(v,sort_keys=True,ensure_ascii=False,indent=2)+'\n')
def manifest(root):
    ps=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in ps),'source aliases')
    return {str(p.relative_to(root)):sha(p)for p in ps if p.is_file()}
def base_guard():
    p=ROOT/'audit-r2/SOURCE-MANIFEST216.json';need(sha(p)=='3721955189e46fadea4ca0d05e0630aa89b6c80e6e909e1dd95f1cf7364575a7','216 manifest')
    need(manifest(BASE)==json.loads(p.read_bytes()),'216 source changed')
    need(sha(BASE_APK)==BASE_APK_SHA and sha(BASE_JAR)==BASE_JAR_SHA,'216 artifact input changed')
def once(s,a,b):need(s.count(a)==1,'source occurrence '+repr(a));return s.replace(a,b)
def mod(path,name):
    spec=importlib.util.spec_from_file_location(name,path);v=importlib.util.module_from_spec(spec);spec.loader.exec_module(v);return v
def run(out,label,args,steps,env=None,timeout=240):
    tmp=out/'tmp';tmp.mkdir(exist_ok=True);env=dict(os.environ if env is None else env);env['TMPDIR']=str(tmp)
    args=list(map(str,args));p=subprocess.run(args,capture_output=True,env=env,timeout=timeout)
    (out/(label+'.stdout')).write_bytes(p.stdout);(out/(label+'.stderr')).write_bytes(p.stderr)
    steps.append(dict(label=label,argv=args,returncode=p.returncode,stdout=ref(out/(label+'.stdout')),stderr=ref(out/(label+'.stderr'))))
    need(p.returncode==0,label+' failed: '+p.stderr.decode('utf-8','replace')[-2500:]);return p.stdout
def file_rows(source,paths):return [dict(path=str(p.relative_to(source)),bytes=p.stat().st_size,sha256=sha(p))for p in sorted(set(paths))if p.is_file()]

VERIFY=r'''"""Exact 0.13 native packaging gate. No inference or external access."""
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
  old=list(sys.path);sys.path.insert(0,str(source/'native'))
  try:
   spec=importlib.util.spec_from_file_location('g13_verify_generator',source/'native/generate_adapter.py');g=importlib.util.module_from_spec(spec);spec.loader.exec_module(g)
   with tempfile.TemporaryDirectory(prefix='g13-native-verify-')as d:
    a=g.generate(source,Path(d))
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
'''

FETCH=r'''#!/usr/bin/env python3
"""Extract the pinned cached 0.13 AAR into the one supported runtime closure."""
import argparse,hashlib,json,zipfile
from pathlib import Path,PurePosixPath
SHA256='c17fbc62efd09f2c56e4dbd1147e71319a56781b2ceb40e3654642904462cafe'
BYTES=95441574
URL='https://github.com/qualcomm/GenieX/releases/download/v0.13.0/geniex-android-aar-v0.13.0.aar'
def fetch(destination,archive):
 destination=Path(destination).resolve();archive=Path(archive).resolve(strict=True)
 if archive.stat().st_size!=BYTES or hashlib.sha256(archive.read_bytes()).hexdigest()!=SHA256:raise ValueError('fixed AAR mismatch')
 pins=json.loads((Path(__file__).resolve().parents[1]/'native/geniex-runtime-pins.json').read_bytes())
 if pins['sdk_version']!='0.13.0'or len(pins['files'])!=11:raise ValueError('0.13 fixed closure')
 destination.mkdir(parents=True,exist_ok=False)
 with zipfile.ZipFile(archive)as z:
  for r in pins['files']:
   if PurePosixPath(r['name']).name!=r['name']or not r['name'].endswith('.so'):raise ValueError('fixed file name')
   match=[i for i in z.infolist()if not i.is_dir()and PurePosixPath(i.filename).name==r['name']]
   if len(match)!=1 or match[0].file_size!=r['bytes']:raise ValueError('unique pinned AAR member required')
   b=z.read(match[0])
   if hashlib.sha256(b).hexdigest()!=r['sha256']:raise ValueError('AAR library mismatch')
   with(destination/r['name']).open('xb')as f:f.write(b)
   (destination/r['name']).chmod(0o755)
 return pins
if __name__=='__main__':
 p=argparse.ArgumentParser(description=__doc__);p.add_argument('--destination',type=Path,required=True);p.add_argument('--archive',type=Path,required=True);a=p.parse_args();print(json.dumps(fetch(a.destination,a.archive)))
'''

def freeze(engine,native_result,out):
    base_guard();n=json.loads(native_result.read_bytes());need(n['passed']and n['mm_select']==engine,'actual native build first')
    source=Path(n['source']);need(manifest(source)==json.loads((native_result.parent/'SOURCE-PREBUILD-MANIFEST.json').read_bytes()),'native source postguard')
    provenance=source/'provenance/geniex013';provenance.mkdir();shutil.copyfile(native_result,provenance/'NATIVE-BUILD.json')
    historical=provenance/'previous-tools';historical.mkdir()
    for rel in ['tools/fetch_pinned_runtime.py','tools/verify_native_upgrade_pack.py','tools/verify_ui_venus_runtime.py','tools/verify_vlm_runtime.py']:
        shutil.copyfile(source/rel,historical/Path(rel).name)
    (source/'tools/verify_native_upgrade_pack.py').write_text(VERIFY)
    (source/'tools/fetch_pinned_runtime.py').write_text(FETCH)
    for kind,name,function in [('ui_venus','verify_ui_venus_runtime.py','verify_ui_venus_runtime'),('vlm','verify_vlm_runtime.py','verify_vlm_runtime')]:
        (source/'tools'/name).write_text('"""Current coherent 0.13 component gate; prior implementation retained in provenance."""\nfrom verify_native_upgrade_pack import verify_component\ndef '+function+'(source_root,runtime_dir):\n    return verify_component(source_root,"'+kind+'",runtime_dir)\n')
    shutil.copyfile(Path(__file__),source/'tools/build_geniex013.py')
    shutil.copyfile(ROOT/'host-tools/integrate_native_r2.py',source/'tools/geniex013_integrate_native.py')
    bi=source/'tools/build_identity.py';s=bi.read_text();s=once(s,'    paths.update(root / "compile-only/window-infos" / name for name in (','    paths.update(root / "tools" / name for name in ("build_geniex013.py", "geniex013_integrate_native.py"))\n    paths.update(root / "compile-only/window-infos" / name for name in (');bi.write_text(s)
    java=source/'src/org/trillionnium/hepta/local'
    for key,name in [('ui_venus','UiVenusPins.java'),('vlm','VlmPins.java')]:
        p=java/name;s=p.read_text();new=n[key]['worker'];s,count=re.subn(r'(\bWORKER_SHA\s*=\s*")[0-9a-f]{64}(";)',lambda m:m[1]+new['sha256']+m[2],s);need(count==1,'Java SHA cardinality')
        s,count=re.subn(r'(\bWORKER_BYTES\s*=\s*)\d+(L;)',lambda m:m[1]+str(new['bytes'])+m[2],s);need(count==1,'Java bytes cardinality');p.write_text(s)
    native=source/'native';sdkpins=json.loads((native/'geniex-runtime-pins.json').read_bytes());sdkrows=sdkpins['files']
    compile_sources={
      'text':[p for p in native.iterdir()if p.is_file()and p.suffix in('.c','.h','.inc','.py')]+list((native/'vendor').rglob('*'))+[native/'vlm-worker/native/private-io.inc'],
      'ui_venus':list((native/'ui-venus012-worker/native').rglob('*')),
      'vlm':list((native/'vlm-worker/native').rglob('*'))+list((native/'vlm-worker/vendor').rglob('*'))+[native/'vlm-worker/SOURCE.json',native/'vlm-worker/tools/build_android.py']}
    names={'text':'libhepta_local_runner.so','ui_venus':'libhepta_ui_venus_runner.so','vlm':'libhepta_local_vlm_runner.so'}
    paths={'text':'local-text-runtime-pins.json','ui_venus':'ui-venus-runtime-pins.json','vlm':'local-vlm-runtime-pins.json'}
    for kind in names:
        worker=n[kind]['worker'];need(ref(worker['path'])==worker,'actual built worker pin')
        old=json.loads((BASE/'native'/paths[kind]).read_bytes())
        value=dict(schema='hepta.geniex013.worker-packaging.v1',component=kind,sdk_version='0.13.0',sdk_commit=SDK_COMMIT,llama_commit=LLAMA_COMMIT,
            sdk_source_commit=SDK_COMMIT,llama_source_commit=LLAMA_COMMIT,mm_select=engine,mm_fwht=0,fa_select=2,
            worker=dict(apk_name=names[kind],source_name=names[kind],bytes=worker['bytes'],sha256=worker['sha256'],needed=n[kind]['needed'],runpath='$ORIGIN'),
            native_build_receipt=dict(path='provenance/geniex013/NATIVE-BUILD.json',bytes=native_result.stat().st_size,sha256=sha(native_result)),
            source_files=file_rows(source,compile_sources[kind]),worker_build_qualified=True,ordinary_app_runtime_qualified=False,phone_contacted=False,geniex_release_member=False)
        if kind=='text':value['generated_source_sha256']=n['generated_text']['sha256']
        if kind=='ui_venus':value.update(model_profile=old['model_profile'],model=old['model'],mmproj=old['mmproj'],runtime=sdkrows)
        if kind=='vlm':value.update(profiles=old['profiles'],runtime=[r for r in sdkrows if r['name']not in ('libgeniex.so','libgeniex_plugin_llama_cpp.so')],source_manifest_sha256=sha(native/'vlm-worker/SOURCE.json'),reference_build_receipt=ref(n['vlm_build_receipt']['path']))
        dump(native/paths[kind],value)
    pack=out/'native-pack';(pack/'runtime').mkdir(parents=True)
    packrows=[]
    for r in sdkrows:
        p=ROOT/'runtime-common'/r['name'];need(ref(p)['sha256']==r['sha256']and p.stat().st_size==r['bytes'],'SDK pin before pack');shutil.copyfile(p,pack/'runtime'/r['name']);packrows.append(dict(r,path='runtime/'+r['name'],apk_path='lib/arm64-v8a/'+r['name']))
    for k,name in names.items():
        p=Path(n[k]['worker']['path']);shutil.copyfile(p,pack/'runtime'/name);r=n[k]['worker'];packrows.append(dict(name=name,path='runtime/'+name,apk_path='lib/arm64-v8a/'+name,bytes=r['bytes'],sha256=r['sha256']))
    for p in(pack/'runtime').iterdir():p.chmod(0o755)
    dump(pack/'MANIFEST.json',dict(schema='hepta.geniex013.complete-native-pack.v1',sdk_version='0.13.0',sdk_commit=SDK_COMMIT,llama_commit=LLAMA_COMMIT,mm_select=engine,mm_fwht=0,fa_select=2,files=packrows))
    # Metadata/control and all business/UI source must remain exact216.
    baseline_java={str(p.relative_to(BASE)):sha(p)for p in(BASE/'src').rglob('*.java')};current_java={str(p.relative_to(source)):sha(p)for p in(source/'src').rglob('*.java')}
    changed_java=sorted(k for k in baseline_java if baseline_java[k]!=current_java[k]);expected=['src/org/trillionnium/hepta/local/'+name+'.java'for name in ['LocalRuntimeConfig','ModelProfile','UiVenusPins','VlmPins']]
    need(set(baseline_java)==set(current_java)and changed_java==expected,'only four Java identity owners may change')
    need((java/'ModelProfile.java').read_text().replace(LLAMA_COMMIT,OLD_LLAMA)==(BASE/'src/org/trillionnium/hepta/local/ModelProfile.java').read_text(),'all model profiles preserved')
    need((java/'LocalRuntimeConfig.java').read_text().replace(SDK_COMMIT,OLD_SDK).replace('"0.13.0"','"0.12.1"')==(BASE/'src/org/trillionnium/hepta/local/LocalRuntimeConfig.java').read_text(),'runtime behavioral configuration preserved')
    (source/'GENIEX013-CANDIDATE.md').write_text('''# GenieX 0.13 comparison candidate217

This complete source is derived from the frozen216 source. Only the four Java runtime/worker identity owners change; all background display, ownership, tool routing and business logic remain byte exact216. This is a HOST-qualified unsigned comparison build, not a device or business qualification.

The supported candidate entrypoint is `tools/build_geniex013.py qualify --freeze-result <FREEZE-RESULT.json> --out <fresh-output>`. It verifies the complete source, runs the production-helper regressions, compiles every Java source, verifies unrelated class-byte closure, generates the app DEX, and assembles the unsigned APK with exactly14 declared native replacements. The frozen216 `build_mac.py` and `assemble_pocket4.py` entrypoints refuse this candidate; their older release/signing workflow is not a candidate build path. Earlier native 0.12 metadata remains historical evidence. Current packaging uses the three `hepta.geniex013.worker-packaging.v1` pin files and the exact14-member native pack.

The native build is reproducible through the delivered `geniex013_integrate_native.py` and its pinned HOST input paths. The11 runtime libraries come from the verified v0.13 AAR. The29 other native APK members, including libomp and separate Mobi/MNN runtimes, are preserved byte exact216 and are not represented as 0.13 SDK members. Matmul choice is explicit in the three identical selected headers and the version suffix; FWHT=0, FA=2 and sustained performance are fixed. Configuration readback is not accelerator execution proof.

No signing, phone access, model inference or business execution is performed by these scripts. ROOT must compare real device initialization, HTP0/GPUOpenCL placement, total tokens, latency, memory/thermal behavior, cancellation and background-only tools before choosing a final engine.
''')
    source_manifest=manifest(source);dump(out/'SOURCE-MANIFEST.json',source_manifest)
    baseline=manifest(BASE);delta=sorted(k for k in baseline.keys()|source_manifest.keys()if baseline.get(k)!=source_manifest.get(k));diff=[]
    for rel in delta:
        a=(BASE/rel).read_text(errors='replace').splitlines(True)if (BASE/rel).is_file()else[];b=(source/rel).read_text(errors='replace').splitlines(True)if(source/rel).is_file()else[]
        diff.extend(difflib.unified_diff(a,b,fromfile='216/'+rel,tofile='217-mm'+str(engine)+'/'+rel))
    (out/'SOURCE-CHANGES.diff').write_text(''.join(diff));base_guard()
    return dict(schema='hepta.geniex013.complete-source-freeze.v1',passed=True,source=str(source),mm_select=engine,source_manifest=ref(out/'SOURCE-MANIFEST.json'),native_pack_manifest=ref(pack/'MANIFEST.json'),native_build_result=ref(native_result),source_diff=ref(out/'SOURCE-CHANGES.diff'),changed_java_files=changed_java,unchanged_java_files=len(current_java)-4,changed_source_files=delta,baseline216_unchanged=True,phone_operations=0)

ENGINE_TEST=r'''#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <map>
static std::map<std::string,std::string> values;
static const char *mode;
static int sets=0,gets=0;
static void need(bool v){if(!v)std::exit(91);}
static int test_setenv(const char *name,const char *value,int overwrite){
 int i=sets++;need(overwrite==1);std::string selected="set"+std::to_string(i);
 if(selected==mode)return -1;values[name]=value;return 0;
}
static const char *test_getenv(const char *name){
 int i=gets++;if("null"+std::to_string(i)==mode)return nullptr;
 if("wrong"+std::to_string(i)==mode)return "unapproved";return values[name].c_str();
}
#define setenv test_setenv
#define getenv test_getenv
#include "geniex013-engine.h"
#undef setenv
#undef getenv
int main(int argc,char **argv){
 need(argc==2);mode=argv[1];bool ok=hepta_vlm013_configure_hexagon();bool success=std::strcmp(mode,"success")==0;need(ok==success);
 if(success){need(sets==4&&gets==4);need(values["GGML_HEXAGON_MM_SELECT"]==(HEPTA_GENIEX013_MM_SELECT==2?"2":"3"));need(!hepta_vlm013_configure_hexagon());need(sets==4&&gets==4);}
 else {int i=mode[std::strlen(mode)-1]-'0';need(sets==i+1);need(gets==(mode[0]=='s'?i:i+1));need(!hepta_vlm013_engine_configured);}
 std::printf("{\"passed\":true,\"scenario\":\"%s\",\"sets\":%d,\"gets\":%d,\"mm_select\":%d,\"backend_mocked\":true}\n",mode,sets,gets,HEPTA_GENIEX013_MM_SELECT);
}
'''

def native_host_tests(source,engine,out,steps):
    host=out/'native-host';host.mkdir();cases=[]
    for name,path,anchor in [('text',source/'native','\n#define main upstream_worker_main'),('ui_venus',source/'native/ui-venus012-worker/native','\n#define main venus_worker_main')]:
        work=host/name;work.mkdir();s=(path/'probe-worker.c').read_text();start=s.index('static void *probe_plugin_handle;');end=s.index(anchor,start)
        (work/'actual-probe-bootstrap.inc').write_text(s[start:end]+'\n');binary=work/'bootstrap'
        run(work,'compile',['cc','-std=c11','-O2','-Wall','-Wextra','-Werror','-DHEPTA_GENIEX013_MM_SELECT='+str(engine),'-I'+str(path),'-I'+str(work),TEXT/'tests/bootstrap_test.c','-o',binary],steps)
        for scenario in ['success','setter_error','getter_error','wrong_mm','wrong_fwht','wrong_fa','dlopen_error','wrong_plugin','register_error']:
            env=dict(os.environ,HEPTA_LOCAL_NATIVE_LIB_DIR=str(work));v=json.loads(run(work,scenario,[binary,scenario],steps,env=env));need(v['passed'],'bootstrap scenario');cases.append(dict(component=name,**v))
    vroot=source/'native/vlm-worker';work=host/'direct-engine';work.mkdir();(work/'test.cpp').write_text(ENGINE_TEST);binary=work/'test'
    run(work,'compile',['c++','-std=c++17','-O2','-Wall','-Wextra','-Werror','-Wno-misleading-indentation','-DHEPTA_GENIEX013_MM_SELECT='+str(engine),'-I'+str(vroot/'native'),work/'test.cpp','-o',binary],steps)
    for mode in ['success']+[name+str(i)for name in ['set','null','wrong']for i in range(4)]:
        v=json.loads(run(work,mode,[binary,mode],steps));need(v['passed'],'direct engine case');cases.append(dict(component='vlm_direct_engine',**v))
    # New C++ prompt part ABI: template text, user input, media input boundaries.
    cpp=work/'chat-part.cpp';cpp.write_text('#include "common/chat.h"\n#include <cassert>\nint main(){common_chat_prompt_part a{"t",0},b{"u",COMMON_CHAT_MARK_INPUT},c{"m",COMMON_CHAT_MARK_MEDIA};assert(!a.is_input());assert(b.is_input());assert(c.is_input());assert(!b.is_media());assert(c.is_media());}\n')
    run(work,'compile-chat-part',['c++','-std=c++17','-O2','-isystem'+str(vroot/'vendor/llama'),'-isystem'+str(vroot/'vendor/llama/common'),cpp,'-o',work/'chat-part'],steps);run(work,'chat-part',[work/'chat-part'],steps)
    source_text=(vroot/'native/vlm-worker.cpp').read_text();need(source_text.count('need(hepta_vlm013_configure_hexagon(),"explicit Hexagon configuration readback failed");\n    const auto selected=hepta_vlm::require_linked_backends();')==2,'both linked registry paths preceded by configuration')
    tests=[]
    for name in ['test_hash_fence','test_resident_policy','test_resident_resources','test_runtime_pins','test_stage_clock']:
        dest=host/name;run(host,name,[sys.executable,'-I','-B',vroot/'tools'/(name+'.py'),'--out',dest],steps,timeout=240);r=json.loads((dest/'RESULT.json').read_bytes());need(r.get('passed')is True,name+' actual result');tests.append(ref(dest/'RESULT.json'))
    abi=work/'abi';run(work,'compile-abi',['cc','-std=c11','-Wall','-Wextra','-Werror','-I'+str(source/'native'),TEXT/'tests/abi_layout.c','-o',abi],steps);layout=json.loads(run(work,'abi',[abi],steps));need([layout[x]for x in ['ModelConfig','LlmCreateInput','VlmCreateInput']]==[104,136,152],'SDK layout')
    dump(host/'RESULT.json',dict(schema='hepta.geniex013.integration-native-host.v1',passed=True,cases=cases,case_count=len(cases),vlm_regressions=tests,chat_part_actual_header_checks=5,abi=layout,production_registry_order_paths=2,phone_operations=0,actual_sdk_executed=False));return ref(host/'RESULT.json')

def compiler_inputs():
    need(sha(INPUTS)==INPUTS_SHA,'retained compiler dependency manifest');j=json.loads(INPUTS.read_bytes());bundle=INPUTS.parent.parent
    deps=[bundle/x['path']for x in j['compiler_dependencies']]
    for p,x in zip(deps,j['compiler_dependencies']):need(p.stat().st_size==x['bytes']and sha(p)==x['sha256'],'compiler dependency pin')
    tools={k:Path(j['external_tools'][k]['path'])for k in ['java','javac','aapt2','d8','zipalign','bwrap']}
    for k,p in tools.items():need(ref(p)==j['external_tools'][k],'compiler tool pin '+k)
    return bundle,deps,tools
def zmap(p):
    with zipfile.ZipFile(p)as z:
        need(len(z.namelist())==len(set(z.namelist())),'duplicate zip member');return {n:dict(bytes=len(z.read(n)),sha256=shab(z.read(n)))for n in sorted(z.namelist())}
def sig(n):return n.startswith('META-INF/')and(n.upper().endswith(('.SF','.RSA','.DSA','.EC'))or n.upper()=='META-INF/MANIFEST.MF')

def qualify(freeze_result,out,report):
    f=json.loads(freeze_result.read_bytes());need(f['passed'],'source freeze');source=Path(f['source']);engine=f['mm_select'];manifest_file=Path(f['source_manifest']['path'])
    need(ref(manifest_file)==f['source_manifest'],'frozen source manifest identity');frozen=json.loads(manifest_file.read_bytes());guard=lambda:need(manifest(source)==frozen,'complete frozen candidate source drift')
    guard();base_guard();steps=report['steps'];report.update(source=str(source),mm_select=engine,freeze_result=ref(freeze_result))
    (out/'tmp').mkdir(exist_ok=True);os.environ['TMPDIR']=str(out/'tmp')
    # Compile and execute native policy/control helpers against actual migrated sources.
    report['native_host']=native_host_tests(source,engine,out,steps)
    sys.path.insert(0,str(source/'tools'))
    try:
        verifier=mod(source/'tools/verify_native_upgrade_pack.py','g13_pack_'+str(engine));replacements,packcheck=verifier.native_pack_members(source,Path(f['native_pack_manifest']['path']))
    finally:sys.path.pop(0)
    report['native_pack_check']=packcheck
    bundle,deps,tools=compiler_inputs();toolroot=tools['java'].parents[2];android=next(p for p in deps if p.name=='android.jar')
    clean=dict(os.environ)
    for key in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','LD_PRELOAD','LD_LIBRARY_PATH','HEPTA_APK_SIGN_PASSWORD']:clean.pop(key,None)
    clean.update(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8')
    def isolated(label,args,timeout=300):
        cmd=[tools['bwrap'],'--die-with-parent','--unshare-net','--ro-bind','/','/','--tmpfs','/home/qq','--dir',toolroot.parent,'--ro-bind',toolroot,toolroot,'--dir',bundle.parent,'--ro-bind',bundle,bundle,'--dir',ROOT.parent,'--ro-bind',ROOT,ROOT,'--bind',out,out,'--dev','/dev','--proc','/proc','--bind',out/'tmp','/tmp','--chdir',out,'--',*args]
        return run(out,label,cmd,steps,env=clean,timeout=timeout)
    (out/'tmp').mkdir(exist_ok=True);classes=out/'classes';classes.mkdir();sources=sorted((source/'src').rglob('*.java'));need(len(sources)==362,'complete362Java membership')
    isolated('javac',[tools['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',classes,*sources])
    class_files=sorted(classes.rglob('*.class'));need(class_files,'empty Java output')
    jar=out/'compiled-app.jar';baseline_classes=zmap(BASE_JAR)
    with zipfile.ZipFile(jar,'x',zipfile.ZIP_DEFLATED,compresslevel=9)as z:
        for p in class_files:
            name=str(p.relative_to(classes));need(name in baseline_classes,'program class absent from frozen216 full JAR')
            info=zipfile.ZipInfo(name,(1980,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;info.external_attr=0o100644<<16;z.writestr(info,p.read_bytes(),compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
    baseline_classes=zmap(BASE_JAR);actual_classes=zmap(jar);need(set(actual_classes)==set(baseline_classes),'same full app class membership')
    changed_classes=sorted(k for k in actual_classes if actual_classes[k]!=baseline_classes[k])
    owner={'LocalRuntimeConfig','ModelProfile','UiVenusPins','VlmPins'};allowed=set(owner)
    pattern=re.compile(r'LocalRuntimeConfig\.(?:SDK_VERSION|SDK_COMMIT)|ModelProfile\.LLAMA_COMMIT|UiVenusPins\.(?:WORKER_SHA|WORKER_BYTES|SDK_COMMIT|LLAMA_COMMIT)|VlmPins\.(?:WORKER_SHA|WORKER_BYTES)')
    evidence=[]
    for p in sources:
        matches=pattern.findall(p.read_text())
        if matches:allowed.add(p.stem);evidence.append(dict(path=str(p.relative_to(source)),constants=sorted(set(matches))))
    unexpected=[name for name in changed_classes if Path(name).name.split('$')[0].removesuffix('.class')not in allowed];need(not unexpected,'unrelated class bytes differ: '+str(unexpected))
    report['java_class_closure']=dict(total_classes=len(actual_classes),changed_classes=changed_classes,unchanged_classes=len(actual_classes)-len(changed_classes),allowed_constant_owner_families=sorted(allowed),constant_reference_evidence=evidence,unrelated_byte_changes=[])
    identity=mod(source/'tools/build_identity.py','g13_identity_'+str(engine));compiler=dict(schema='hepta.geniex013.complete-java-build.v1',passed=True,source_inputs=identity.source_inputs(source),build_configuration=identity.build_configuration(source,'diagnostic'),compiled_app=ref(jar),java_sources=len(sources),java_classes=len(actual_classes),native_pack_manifest=f['native_pack_manifest'],phone_operations=0)
    dump(out/'COMPILER-RECEIPT.json',compiler);report['compiler_receipt']=ref(out/'COMPILER-RECEIPT.json');report['compiled_app']=ref(jar)
    # Fixture executes the complete compiled production classes; no alternate
    # runtime/contract class is compiled into the fixture classpath.
    fixture=out/'Runtime013Fixture.java';checks=r'''import org.trillionnium.hepta.local.*;
import java.nio.file.*;import java.security.*;import java.util.*;
public class Runtime013Fixture {
static int checks;static void require(boolean v){checks++;if(!v)throw new AssertionError("check "+checks);}
static String hash(Path p)throws Exception{byte[]b=Files.readAllBytes(p);byte[]h=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();for(byte x:h)s.append(String.format("%02x",x&255));return s.toString();}
static void reject(Runnable r){try{r.run();throw new AssertionError("invalid config accepted");}catch(IllegalArgumentException expected){checks++;}}
public static void main(String[]args)throws Exception{
 require(LocalRuntimeConfig.matchesSdkVersion("0.13.0"));require(LocalRuntimeConfig.matchesSdkVersion("v0.13.0"));require(!LocalRuntimeConfig.matchesSdkVersion("0.12.1"));require(!LocalRuntimeConfig.matchesSdkVersion("v0.12.1"));require(!LocalRuntimeConfig.matchesSdkVersion(null));
 require(LocalRuntimeConfig.SDK_COMMIT.equals("4049bea75d67e4e4c5b376baba7da3c4f5990c53"));require(ModelProfile.LLAMA_COMMIT.equals("56354d960f6da37d0de1d52f3cc5254b24298423"));
 LocalRuntimeConfig c=LocalRuntimeConfig.defaults();require(c.profile==ModelProfile.LFM3);require(c.contextTokens==8192&&c.threads==4);require(c.expectedDevice().equals("HTP0"));require(c.matchesResolvedDevice("HTP0",false,99));require(!c.matchesResolvedDevice("CPU",false,99));require(!c.matchesResolvedDevice("HTP0",true,99));require(!c.matchesResolvedDevice("HTP0",false,0));
 require(new LocalRuntimeConfig("gpu",4096,1).expectedDevice().equals("GPUOpenCL"));reject(()->new LocalRuntimeConfig("cpu",8192,4));reject(()->new LocalRuntimeConfig("npu",2048,4));reject(()->new LocalRuntimeConfig("npu",8192,0));reject(()->new LocalRuntimeConfig("npu",8192,9));reject(()->new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"gpu",8192,4));
 require(UiVenusPins.sdk().length==11);require(UiVenusPins.workerQualified());require(VlmPins.RESIDENT_LIFECYCLE_V2);require(VlmPins.COMPLETION_GRACE_MILLIS==24000L);require(VlmPins.IMAGE_BYTES_LIMIT==32*1024*1024);
 Path root=Paths.get(args[0]);for(UiVenusPins.FilePin p:UiVenusPins.sdk()){Path f=root.resolve(p.name);require(Files.size(f)==p.bytes);require(hash(f).equals(p.sha256));require(!p.name.equals("libomp.so"));}
 require(Files.size(root.resolve(UiVenusPins.WORKER))==UiVenusPins.WORKER_BYTES);require(hash(root.resolve(UiVenusPins.WORKER)).equals(UiVenusPins.WORKER_SHA));require(Files.size(root.resolve(VlmPins.WORKER))==VlmPins.WORKER_BYTES);require(hash(root.resolve(VlmPins.WORKER)).equals(VlmPins.WORKER_SHA));
 require(UiVenusPins.models()[0].sha256.equals("2e881d6e74899b47b1f0c9052abeeb0a7ff55913dfb18d942a3de3cadb3d1adb"));require(ModelProfile.QWEN35_4B_FRAQTL_V2.sha256.equals("b1f0dd85921d06f8e2a908ba6d1d65e1644ba3e06701812fb2bc3279e5fcaa67"));
 System.out.println("{\"passed\":true,\"checks\":"+checks+",\"full_production_jar\":true,\"phone_operations\":0}");}}
''';fixture.write_text(checks);fixture_classes=out/'fixture-classes';fixture_classes.mkdir()
    isolated('compile-runtime-fixture',[tools['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',jar,'-d',fixture_classes,fixture])
    fixture_text=isolated('runtime-fixture',[tools['java'],'-cp',str(fixture_classes)+os.pathsep+str(jar),'Runtime013Fixture',Path(f['native_pack_manifest']['path']).parent/'runtime']).decode();report['runtime_fixture']=dict(stdout=fixture_text,actual_complete_production_jar=True)
    fixture_value=json.loads(fixture_text);need(fixture_value.get('passed')is True and fixture_value.get('checks',0)>=60,'runtime fixture output');report['runtime_fixture']['result']=fixture_value
    # APK assembly uses the frozen216 package and changes only declared members.
    asset=identity.actual_build_identity(source,compiler);need(json.loads(asset)['version_code']==217,'candidate217 identity');(out/'hepta-build-identity.json').write_bytes(asset)
    dexdir=out/'app-dex';dexdir.mkdir();cmd=[tools['java'],'-Xmx768m','-cp',tools['d8'],'com.android.tools.r8.D8','--release','--min-api','30','--lib',android,'--output',dexdir]
    for p in deps:
        if p.name not in('android.jar','json-20240303.jar'):cmd+=['--classpath',p]
    isolated('d8',cmd+[jar]);need(sorted(p.name for p in dexdir.iterdir())==['classes.dex'],'single app DEX')
    isolated('aapt-compile',[tools['aapt2'],'compile','--dir',source/'res','-o',out/'resources.zip'])
    isolated('aapt-link',[tools['aapt2'],'link','-I',android,'--manifest',source/'AndroidManifest.xml','-o',out/'resource-base.apk','--debug-mode',out/'resources.zip'])
    base=zmap(BASE_APK);resources=zmap(out/'resource-base.apk');expected_res={n:r for n,r in base.items()if n in('AndroidManifest.xml','resources.arsc')or n.startswith('res/')}
    need(set(resources)==set(expected_res)and all(resources[n]==expected_res[n]for n in resources if n!='AndroidManifest.xml'),'all non-manifest resources exact216')
    badging=isolated('aapt-badging',[tools['aapt2'],'dump','badging',out/'resource-base.apk']).decode();version='0.217.0-geniex013-mm'+str(engine);need("versionCode='217'"in badging and "versionName='"+version+"'"in badging,'visible engine identity')
    permissions=isolated('aapt-permissions',[tools['aapt2'],'dump','permissions',out/'resource-base.apk']).decode();need('android.permission.INTERNET'not in permissions,'no INTERNET permission')
    xml=isolated('aapt-xmltree',[tools['aapt2'],'dump','xmltree','--file','AndroidManifest.xml',out/'resource-base.apk']).decode();need(identity.compiled_debuggable(xml)is True,'preserved diagnostic build')
    unaligned=out/('hepta-local-'+version+'-unaligned.apk');overrides={'classes.dex':(dexdir/'classes.dex').read_bytes(),'assets/hepta-build-identity.json':asset,**replacements}
    with zipfile.ZipFile(BASE_APK)as old,zipfile.ZipFile(out/'resource-base.apk')as res,zipfile.ZipFile(unaligned,'x',zipfile.ZIP_DEFLATED)as new:
        for info in old.infolist():
            name=info.filename
            if sig(name):continue
            data=overrides[name]if name in overrides else res.read(name)if name in resources else old.read(name);new.writestr(info,data)
    payload=zmap(unaligned);need(set(payload)=={n for n in base if not sig(n)},'payload membership exact216')
    expected_changes=sorted(['AndroidManifest.xml','assets/hepta-build-identity.json','classes.dex',*replacements]);changes=sorted(n for n in payload if payload[n]!=base[n]);need(changes==expected_changes,'only declared17 payload changes')
    native_names=[n for n in payload if n.startswith('lib/')];unaffected=[n for n in native_names if n not in replacements];need(len(native_names)==43 and len(unaffected)==29 and all(payload[n]==base[n]for n in unaffected),'29 other native members exact216');need(payload['classes2.dex']==base['classes2.dex'],'dependency DEX exact216')
    aligned=out/('hepta-local-'+version+'-unsigned.apk');isolated('zipalign',[tools['zipalign'],'-p','-f','4',unaligned,aligned]);isolated('verify-alignment',[tools['zipalign'],'-c','-p','4',aligned]);need(zmap(aligned)==payload,'aligned payload closure')
    dump(out/'APK-MEMBER-MANIFEST.json',payload);guard();base_guard()
    report.update(passed=True,unsigned_apk=ref(aligned),signed=False,version_name=version,version_code=217,app_dex=ref(dexdir/'classes.dex'),build_identity=ref(out/'hepta-build-identity.json'),changed_payload_members=changes,unchanged_native_members=unaffected,dependency_dex_byte_exact=True,all_other_payloads_exact216=True,complete_source_unchanged=True,baseline216_unchanged=True,apk_member_manifest=ref(out/'APK-MEMBER-MANIFEST.json'))
    return report

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('action',choices=['freeze','qualify']);p.add_argument('--mm',type=int,choices=[2,3]);p.add_argument('--native-result',type=Path);p.add_argument('--freeze-result',type=Path);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
    need(not a.out.exists(),'fresh output required');a.out.mkdir(parents=True,mode=0o700);r=dict(schema='hepta.geniex013.full-host-qualification.v1',passed=False,steps=[],phone_operations=0,signed=False,model_inference_performed=False,ordinary_app_runtime_qualified=False,business_execution_verified=False)
    try:r=freeze(a.mm,a.native_result,a.out)if a.action=='freeze'else qualify(a.freeze_result,a.out,r)
    except BaseException as e:r.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
    dump(a.out/'RESULT.json',r);print(json.dumps(dict(passed=r['passed'],result=ref(a.out/'RESULT.json'),unsigned_apk=r.get('unsigned_apk'),error=r.get('error'),phone_operations=0)));return 0 if r['passed']else 1
if __name__=='__main__':raise SystemExit(main())
