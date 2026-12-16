#!/usr/bin/env python3
"""Coherent GenieX 0.13 integration from frozen216; HOST-only, no signing/device IO."""
import argparse, difflib, hashlib, importlib.util, json, os, re, shutil, subprocess, sys, traceback
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path('/home/qq/hepta-ede0-geniex013-candidate-r1/runtime013-integration-r1')
SDK=ROOT.parent
BASE=Path('/home/qq/hepta-ede0-combined216-moto-affinity-r1/source')
OLD_SDK='04825a3613e3e7277bcc7e18036bf63621df0ef1'
OLD_LLAMA='ee4671584cbb7da8a281e7ee846c61083fb63f58'
SDK_COMMIT='4049bea75d67e4e4c5b376baba7da3c4f5990c53'
LLAMA_COMMIT='56354d960f6da37d0de1d52f3cc5254b24298423'
TEXT=SDK/'worker-build-r2'
NDK=SDK/'toolchain-r28c/android-ndk-r28c'
BIN=NDK/'toolchains/llvm/prebuilt/linux-x86_64/bin'
BASE_MANIFEST_SHA='3721955189e46fadea4ca0d05e0630aa89b6c80e6e909e1dd95f1cf7364575a7'
ARM_RECEIPT_SHA='7c23d9fad0d409d5a77c0c4fa9312a00ae3d1de378f0c7dddf556cc4cee3474e'

def need(v,m):
    if not v:raise ValueError(m)
def sha(p):
    h=hashlib.sha256()
    with Path(p).open('rb')as f:
        for b in iter(lambda:f.read(1048576),b''):h.update(b)
    return h.hexdigest()
def ref(p):
    p=Path(p);return dict(path=str(p),bytes=p.stat().st_size,sha256=sha(p))
def dump(p,v):p.write_text(json.dumps(v,sort_keys=True,ensure_ascii=False,indent=2)+'\n')
def manifest(root):
    paths=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in paths),'source symlink')
    return {str(p.relative_to(root)):sha(p)for p in paths if p.is_file()}
def rows(root,paths):return [dict(path=str(p.relative_to(root)),bytes=p.stat().st_size,sha256=sha(p))for p in sorted(paths)if p.is_file()]
def base_guard():
    p=ROOT/'audit-r2/SOURCE-MANIFEST216.json';need(sha(p)==BASE_MANIFEST_SHA,'baseline manifest pin')
    m=json.loads(p.read_bytes());need(manifest(BASE)==m,'frozen216 source drift');return m
def once(s,a,b,n=1):
    need(s.count(a)==n,'unexpected source cardinality '+repr(a));return s.replace(a,b)
def edit(p,pairs):
    s=p.read_text()
    for a,b,n in pairs:s=once(s,a,b,n)
    p.write_text(s)
def mod(path,name):
    spec=importlib.util.spec_from_file_location(name,path);v=importlib.util.module_from_spec(spec);spec.loader.exec_module(v);return v
def run(out,label,args,steps,env=None,timeout=240):
    temporary=out/'tmp';temporary.mkdir(exist_ok=True)
    env=dict(os.environ if env is None else env);env['TMPDIR']=str(temporary)
    args=list(map(str,args));p=subprocess.run(args,capture_output=True,timeout=timeout,env=env)
    (out/(label+'.stdout')).write_bytes(p.stdout);(out/(label+'.stderr')).write_bytes(p.stderr)
    steps.append(dict(label=label,argv=args,returncode=p.returncode,stdout=ref(out/(label+'.stdout')),stderr=ref(out/(label+'.stderr'))))
    need(p.returncode==0,label+' failed: '+p.stderr.decode('utf-8','replace')[-2400:]);return p.stdout
def runtime():
    p=TEXT/'android-build-r1/RESULT.json';need(sha(p)==ARM_RECEIPT_SHA,'text worker actual ARM receipt')
    result=json.loads(p.read_bytes());need(result['passed'],'text worker ARM failed')
    result=result['runtime_closure']['libraries'];need(len(result)==11,'0.13 SDK closure count')
    for row in result:need(ref(row['path'])==row,'0.13 SDK input changed')
    return [dict(name=Path(x['path']).name,bytes=x['bytes'],sha256=x['sha256'])for x in result]

DIRECT_HEADER=r'''#ifndef HEPTA_VLM013_ENGINE_H
#define HEPTA_VLM013_ENGINE_H
/* Direct linked llama/MTMD consumer: no opaque GenieX/plugin API is loaded.
 * The pinned ggml-hexagon registry reads these four variables on first use.
 * Set and read them before require_linked_backends(), in cold and resident paths.
 * Readback proves configuration intent only, never NPU operation execution. */
#include <cstdio>
#include <cstdlib>
#include <cstring>
#ifndef HEPTA_GENIEX013_MM_SELECT
#error "An explicit integration engine selection is required"
#endif
#if HEPTA_GENIEX013_MM_SELECT != 2 && HEPTA_GENIEX013_MM_SELECT != 3
#error "Only the reviewed FP16 and W8A8 comparison modes are admitted"
#endif
static bool hepta_vlm013_engine_configured=false;
static bool hepta_vlm013_configure_hexagon() {
    if(hepta_vlm013_engine_configured)return false;
    const char *names[]={"GGML_HEXAGON_MM_SELECT","GGML_HEXAGON_MM_FWHT","GGML_HEXAGON_FA_SELECT","GGML_HEXAGON_POWER_MODE"};
    const char *values[]={HEPTA_GENIEX013_MM_SELECT==2?"2":"3","0","2","sustained_high_performance"};
    for(unsigned i=0;i<4;i++) {
        const int rc=setenv(names[i],values[i],1);
        const char *actual=rc==0?getenv(names[i]):nullptr;
        if(rc!=0||!actual||std::strcmp(actual,values[i])) {
            std::fprintf(stderr,"HEPTA_VLM013_ENGINE readback_refused variable=%s set_rc=%d\n",names[i],rc);
            return false;
        }
    }
    hepta_vlm013_engine_configured=true;
    std::fprintf(stderr,"HEPTA_VLM013_ENGINE configured_before_linked_registry=true mm=%d fwht=0 fa=2 power=sustained_high_performance device_execution_proven_by_readback=false\n",HEPTA_GENIEX013_MM_SELECT);
    return true;
}
#endif
'''

def prepare(out):
    original=base_guard();source=ROOT/'source-common';need(manifest(source)==original,'fresh copied216 source required')
    source_before=manifest(source);sdkrows=runtime();native=source/'native'
    # Reuse only the previously compiled and verified text migration source.
    stage=json.loads((TEXT/'STAGE.json').read_bytes())
    for row in stage['source_inputs']:
        p=BASE/row['relative'];need(p.stat().st_size==row['bytes']and sha(p)==row['sha256'],'215/216 text source mismatch')
    migrated=TEXT/'candidate-source/native'
    text_names=['generate_adapter.py','geniex013_abi.py','geniex013-bootstrap.h','probe-worker.c','model-profile.h','prompt-budget.h','prompt-evidence.inc']
    for name in text_names:shutil.copyfile(migrated/name,native/name)
    edit(native/'probe-worker.c',[('#include "geniex013-bootstrap.h"','#include "geniex013-selected.h"\n#include "geniex013-bootstrap.h"',1)])
    # Header closure is fetched at the same immutable llama commit as the SDK.
    hdr=ROOT/'headers-r1';need(sha(hdr/'RESULT.json')=='c017c455005bff252f575a7fd28467ce9edee1c279f06a1a001f02d79933f1d6','direct header receipt')
    hp=json.loads((hdr/'vendor/llama/PIN.json').read_bytes());need(hp['commit']==LLAMA_COMMIT,'llama headers commit')
    for row in hp['files']:
        p=hdr/'vendor/llama'/row['path'];need(p.stat().st_size==row['bytes']and sha(p)==row['sha256'],'matched header identity')
    c_names={p.name for p in (native/'vendor/llama').iterdir()if p.is_file()and p.suffix=='.h'}|{'LICENSE'}
    subset=[r for r in hp['files']if r['path']in c_names];need({r['path']for r in subset}==c_names,'matched C header closure')
    ui=native/'ui-venus012-worker';vlm=native/'vlm-worker'
    for target in [native/'vendor',ui/'native/vendor']:
        shutil.copyfile(SDK/'headers-and-linkage-r1/vendor/geniex.h',target/'geniex.h')
        for row in subset:shutil.copyfile(hdr/'vendor/llama'/row['path'],target/'llama'/row['path'])
        dump(target/'llama/PIN.json',dict(hp,files=subset))
    shutil.rmtree(vlm/'vendor/llama');shutil.copytree(hdr/'vendor/llama',vlm/'vendor/llama')
    shutil.copyfile(migrated/'geniex013-bootstrap.h',ui/'native/geniex013-bootstrap.h')
    edit(ui/'native/probe-worker.c',[
        ('#include "parent-death-guard.h"','#include "parent-death-guard.h"\n#include "../../geniex013-selected.h"\n#include "geniex013-bootstrap.h"',1),
        ('    probe_plugin_handle = dlopen(plugin, RTLD_NOW | RTLD_GLOBAL);','    if (hepta_geniex013_configure_hexagon() != 0) return 78;\n    probe_plugin_handle = dlopen(plugin, RTLD_NOW | RTLD_GLOBAL);',1),
        ('0.12.1','0.13.0',2)])
    edit(ui/'native/worker-venus.c',[(OLD_SDK,SDK_COMMIT,1),('0.12.1','0.13.0',3),
        ('    venus_write_contract(f,o,profile,generated);','    hepta_write_hexagon_engine_contract(f);\n    venus_write_contract(f,o,profile,generated);',1)])
    # Direct C++ ABI change: same four input/templated-token decisions, new method.
    vp=vlm/'native/vlm-worker.cpp';text=vp.read_text();original_profiles=text[text.index('const Profile profiles[]'):text.index('const Pin runtime_pins[]')]
    text=once(text,'#include "stage-clock.h"','#include "stage-clock.h"\n#include "../../geniex013-selected.h"\n#include "geniex013-engine.h"')
    text=once(text,'!part.is_input','!part.is_input()',4)
    start=text.index('const Pin runtime_pins[] = {');end=text.index('\n};',start)+3
    oldpins=json.loads((BASE/'native/local-vlm-runtime-pins.json').read_bytes())['runtime'];byname={r['name']:r for r in sdkrows}
    vrows=[byname[r['name']]for r in oldpins if r['name']!='libomp.so'];need(len(vrows)==9,'direct VLM runtime membership')
    text=text[:start]+'const Pin runtime_pins[] = {\n'+',\n'.join('    {"%s",%d,"%s"}'%(r['name'],r['bytes'],r['sha256'])for r in vrows)+'\n};'+text[end:]
    text=once(text,'const auto selected=hepta_vlm::require_linked_backends();','need(hepta_vlm013_configure_hexagon(),"explicit Hexagon configuration readback failed");\n    const auto selected=hepta_vlm::require_linked_backends();',2)
    need(text[text.index('const Profile profiles[]'):text.index('const Pin runtime_pins[]')]==original_profiles,'VLM model/profile change')
    vp.write_text(text);(vlm/'native/geniex013-engine.h').write_text(DIRECT_HEADER)
    edit(vlm/'tools/freeze.py',[(OLD_SDK,SDK_COMMIT,1),(OLD_LLAMA,LLAMA_COMMIT,1)])
    # Java consumer migration changes identities only; no task/dispatch/UI code.
    java=source/'src/org/trillionnium/hepta/local'
    edit(java/'LocalRuntimeConfig.java',[('"0.12.1"','"0.13.0"',1),(OLD_SDK,SDK_COMMIT,1)])
    edit(java/'ModelProfile.java',[(OLD_LLAMA,LLAMA_COMMIT,1)])
    p=java/'UiVenusPins.java';s=p.read_text();s=once(s,OLD_SDK,SDK_COMMIT);s=once(s,OLD_LLAMA,LLAMA_COMMIT)
    a=s.index('    public static FilePin[] sdk(){');b=s.index('    public static boolean workerQualified()',a)
    s=s[:a]+'    public static FilePin[] sdk(){return new FilePin[]{\n'+',\n'.join('        new FilePin("%s",%dL,"%s")'%(r['name'],r['bytes'],r['sha256'])for r in sdkrows)+'};}\n'+s[b:];p.write_text(s)
    edit(source/'tools/model_profiles.py',[(OLD_LLAMA,LLAMA_COMMIT,1)])
    # Candidate build has one documented HOST entrypoint. Legacy frozen release
    # drivers remain preserved, and explicitly refuse this new native family.
    for rel in ['build_mac.py','assemble_pocket4.py']:
        p=source/rel;old=p.read_text();guard='\nif __name__ == "__main__":\n    raise SystemExit("GenieX 0.13 comparison candidate: use tools/build_geniex013.py with its explicit frozen-input manifest; this preserved 216 release driver does not build or sign candidate217.")\n'
        pos=old.find('\nfrom pathlib import Path');need(pos>=0,'legacy driver import anchor');p.write_text(old[:pos]+guard+old[pos:])
    aar=list(SDK.glob('*.aar'));need(len(aar)==1 and ref(aar[0])['sha256']=='c17fbc62efd09f2c56e4dbd1147e71319a56781b2ceb40e3654642904462cafe','fixed AAR')
    sdkpins=dict(schema='hepta.geniex.runtime-pins.v1',sdk_version='0.13.0',sdk_commit=SDK_COMMIT,llama_commit=LLAMA_COMMIT,
        archive=dict(url='https://github.com/qualcomm/GenieX/releases/download/v0.13.0/geniex-android-aar-v0.13.0.aar',bytes=95441574,sha256=sha(aar[0]),format='aar'),files=sdkrows)
    dump(native/'geniex-runtime-pins.json',sdkpins);dump(ui/'tools/sdk-runtime-pins.json',sdkpins)
    # Source manifest is finalized per engine, after the fixed selection header.
    libs=ROOT/'runtime-common';libs.mkdir()
    for row in sdkrows:shutil.copyfile(TEXT/'android-build-r1/runtime'/row['name'],libs/row['name']);(libs/row['name']).chmod(0o755)
    after=manifest(source);changed=sorted(k for k in source_before.keys()|after.keys()if source_before.get(k)!=after.get(k))
    diff=''
    for rel in changed:
        a=(BASE/rel).read_text(errors='replace').splitlines(True)if (BASE/rel).is_file()else[]
        b=(source/rel).read_text(errors='replace').splitlines(True)if (source/rel).is_file()else[]
        diff+=''.join(difflib.unified_diff(a,b,fromfile='216/'+rel,tofile='013-common/'+rel))
    (out/'SOURCE-CHANGES.diff').write_text(diff);dump(out/'SOURCE-MANIFEST.json',after)
    base_guard()
    return dict(passed=True,schema='hepta.geniex013.full216-common-migration.v1',source=str(source),source_manifest=ref(out/'SOURCE-MANIFEST.json'),changed_files=changed,
        source_diff=ref(out/'SOURCE-CHANGES.diff'),sdk_libraries=sdkrows,vlm_runtime=vrows,all24_text_baseline_inputs_exact216=True,
        direct_vlm_api_changes=dict(is_input_field_to_method=4),model_profile_table_preserved=True,vlm_receipt_schemas_unchanged=True,
        phone_operations=0,baseline216_unchanged=True,android_executed=False)

def clone_variant(engine,out):
    common=ROOT/'source-common';proof=json.loads((ROOT/'migration-r1/RESULT.json').read_bytes());need(proof['passed'],'common migration')
    need(manifest(common)==json.loads(Path(proof['source_manifest']['path']).read_bytes()),'common source changed')
    source=ROOT/('source-'+out.name);shutil.copytree(common,source)
    h='''#ifndef HEPTA_GENIEX013_SELECTED_H
#define HEPTA_GENIEX013_SELECTED_H
#if defined(HEPTA_GENIEX013_MM_SELECT) && HEPTA_GENIEX013_MM_SELECT != %d
#error "Compiler and candidate engine selection disagree"
#endif
#ifndef HEPTA_GENIEX013_MM_SELECT
#define HEPTA_GENIEX013_MM_SELECT %d
#endif
#endif
'''%(engine,engine)
    (source/'native/geniex013-selected.h').write_text(h)
    for rel in ['native/ui-venus012-worker/native/probe-worker.c','native/vlm-worker/native/vlm-worker.cpp']:
        p=source/rel
        edit(p,[('#include "../../geniex013-selected.h"','#include "geniex013-selected.h"',1)])
        (p.parent/'geniex013-selected.h').write_text(h)
    edit(source/'AndroidManifest.xml',[('android:versionCode="216"','android:versionCode="217"',1),('android:versionName="0.216.0"','android:versionName="0.217.0-geniex013-mm'+str(engine)+'"',1)])
    vr=source/'native/vlm-worker';recipe=json.loads((vr/'SOURCE.json').read_bytes())
    recipe.update(schema='hepta.vlm.source.v1',llama_source_commit=LLAMA_COMMIT,geniex_source_commit=SDK_COMMIT,runtime=proof['vlm_runtime'])
    recipe['files']=rows(vr,[p for p in vr.rglob('*')if p.is_file()and p.name!='SOURCE.json'and '__pycache__'not in p.parts])
    dump(vr/'SOURCE.json',recipe)
    dump(out/'SOURCE-PREBUILD-MANIFEST.json',manifest(source));return source

def inspect_elf(out,label,path,steps,expected):
    data=run(out,label+'-elf',[BIN/'llvm-readelf','-h','-l','-d','--dyn-syms','-W',path],steps).decode()
    deps=re.findall(r'\(NEEDED\).*?\[([^\]]+)\]',data);rp=re.findall(r'\((?:RUNPATH|RPATH)\).*?\[([^\]]+)\]',data)
    align=[int(line.split()[-1],16)for line in data.splitlines()if line.strip().startswith('LOAD ')]
    need(deps==expected and rp==['$ORIGIN']and '(RPATH)'not in data and 'AArch64'in data and 'PIE'in data and align and min(align)>=16384,label+' ELF mismatch')
    return dict(worker=ref(path),needed=deps,runpath='$ORIGIN',load_alignments=align,device_tested=False)

def native_build(engine,out):
    base_guard();source=clone_variant(engine,out);steps=[];native=source/'native';libs=ROOT/'runtime-common';cc=BIN/'aarch64-linux-android30-clang';cpp=BIN/'aarch64-linux-android30-clang++'
    need('Pkg.Revision = 28.2.13676358'in(NDK/'source.properties').read_text(),'NDK revision')
    run(out,'compiler-version',[cc,'--version'],steps)
    # Re-run generation from the complete216-derived candidate source.
    generated=out/'generated-text';generated.mkdir();sys.path.insert(0,str(native))
    try:adapter=mod(native/'generate_adapter.py','g013_'+str(engine)).generate(source,generated)
    finally:sys.path.pop(0)
    need((generated/'worker-appuid.c').read_bytes()==(TEXT/'preparation-r1/generated013/worker-appuid.c').read_bytes(),'text generated contract drift')
    boundary=out/'sdk-exception.o';obj=out/'worker-text.o';target=out/'libhepta_local_runner.so'
    run(out,'compile-text-boundary',[cpp,'-std=c++11','-O2','-fPIC','-fexceptions','-Wall','-Wextra','-DHEPTA_SDK_EXCEPTION_BOUNDARY=1','-I'+str(native),'-c',native/'sdk-exception-boundary.cpp','-o',boundary],steps)
    run(out,'compile-text',[cc,'-std=c11','-O2','-fPIE','-fexceptions','-Wall','-Wextra','-DHEPTA_SDK_EXCEPTION_BOUNDARY=1','-I'+str(native/'vendor'),'-I'+str(native),'-I'+str(generated),'-c',native/'probe-worker.c','-o',obj],steps)
    run(out,'link-text',[cpp,'-fPIE','-pie','-nostdlib++',obj,boundary,'-L'+str(libs),'-lgeniex','-lllama',libs/'libggml-base.so','-ldl','-lm','-Wl,-rpath,$ORIGIN','-Wl,-rpath-link,'+str(libs),'-Wl,-z,max-page-size=16384','-o',target],steps)
    symbols=run(out,'text-unstripped-symbols',[BIN/'llvm-nm',target],steps).decode();need('hepta_guarded_llm_generate'in symbols and 'hepta_sdk_generate_exception'in symbols,'exception boundary')
    run(out,'strip-text',[BIN/'llvm-strip',target],steps)
    text_result=inspect_elf(out,'text',target,steps,['libgeniex.so','libllama.so','libggml-base.so','libdl.so','libm.so','libc.so'])
    # UI-Venus retains its private app-entry and one-generate boundary.
    un=native/'ui-venus012-worker/native';ut=out/'libhepta_ui_venus_runner.so'
    run(out,'compile-ui-venus',[cc,'-std=c11','-O2','-fPIE','-pie','-Wall','-Wextra','-Werror','-I'+str(un/'vendor'),'-I'+str(un),un/'probe-worker.c','-L'+str(libs),'-lgeniex','-lllama','-ldl','-lm','-Wl,-rpath,$ORIGIN','-Wl,-rpath-link,'+str(libs),'-Wl,-z,max-page-size=16384','-o',ut],steps)
    dis=run(out,'ui-venus-disassembly',[BIN/'llvm-objdump','-d','--no-show-raw-insn',ut],steps).decode();owners={};owner=None
    for line in dis.splitlines():
        match=re.search(r'<([^>]+)>:$',line)
        if match:owner=match.group(1)
        if re.search(r'\bsha256(?:h2|h|su0|su1)\b',line):owners[owner]=owners.get(owner,0)+1
    need(sum(owners.values())>=4 and all(k and k.startswith('hepta_sha256_armv8_blocks')for k in owners),'UI SHA dispatch')
    run(out,'strip-ui-venus',[BIN/'llvm-strip',ut],steps)
    ui_result=inspect_elf(out,'ui-venus',ut,steps,['libgeniex.so','libllama.so','libdl.so','libm.so','libc.so']);ui_result['sha2_instruction_owners']=owners
    # Existing direct VLM builder performs meaningful production-helper HOST
    # tests, exact C++ symbol closure, explicit-backend and no-fallback checks.
    vo=out/'vlm';run(out,'build-direct-vlm',[sys.executable,'-I','-B',native/'vlm-worker/tools/build_android.py','--source',native/'vlm-worker','--ndk',NDK,'--libs',libs,'--out',vo],steps,timeout=480)
    vr=json.loads((vo/'BUILD-RECEIPT.json').read_bytes());need(vr['sdk_cpp_undefined_closure_complete'],'direct C++ closure')
    vt=vo/'libhepta_local_vlm_runner.so';vlm_result=inspect_elf(out,'direct-vlm',vt,steps,['libllama-common.so','libmtmd.so','libllama.so','libggml.so','libggml-base.so','libdl.so','libm.so','libc.so'])
    need(manifest(source)==json.loads((out/'SOURCE-PREBUILD-MANIFEST.json').read_bytes()),'source changed during native build')
    base_guard()
    return dict(passed=True,schema='hepta.geniex013.coherent-native-build.v1',source=str(source),mm_select=engine,mm_fwht=0,fa_select=2,power_mode='sustained_high_performance',steps=steps,
        text=text_result,ui_venus=ui_result,vlm=vlm_result,vlm_build_receipt=ref(vo/'BUILD-RECEIPT.json'),generated_text=ref(generated/'worker-appuid.c'),adapter=adapter,
        sdk_libraries=runtime(),phone_operations=0,android_executed=False,model_inference_performed=False,baseline216_unchanged=True)

def main():
    ap=argparse.ArgumentParser();ap.add_argument('action',choices=['prepare','build-native']);ap.add_argument('--mm',type=int,choices=[2,3]);ap.add_argument('--out',type=Path,required=True);a=ap.parse_args()
    need(not a.out.exists(),'fresh receipt/output required');a.out.mkdir(parents=True,mode=0o700)
    report=dict(passed=False,phone_operations=0)
    try:report=prepare(a.out)if a.action=='prepare'else native_build(a.mm,a.out)
    except BaseException as e:report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
    dump(a.out/'RESULT.json',report);print(json.dumps(dict(passed=report['passed'],result=ref(a.out/'RESULT.json'),error=report.get('error'),phone_operations=0)));return 0 if report['passed']else 1
if __name__=='__main__':raise SystemExit(main())
