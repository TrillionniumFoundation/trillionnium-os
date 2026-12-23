#!/usr/bin/python3
"""Build an independent Mini5 Mobi0511 candidate from a sealed source tree inside bwrap.

The target executable is never run. This producer does not use ADB, phone
tools, signing keys, models, historical native outputs or network downloads.
"""
import argparse
import difflib
import gzip
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import subprocess
import sys
import time
import traceback
import zipfile
sys.path.insert(0,str(Path(__file__).resolve().parent))
from elf_audit import Elf

HERE=Path(__file__).resolve().parent
OUT=None # Explicit --out, never an existing build directory.
OPTIONS=None
COMMIT='750fcc23fda34a689eb69e36a123370c0b17b5d2'
HOST_LIBS={'ggml-base':'libm511-base.so','ggml-cpu':'libm511-cpu.so','ggml':'libm511.so','llama':'libm511a.so','llama-common':'libm511a-common.so','omni':'libm511o.so','mtmd':'libm511t.so'}
WORKER='libhepta_minicpm5_moe15b_runner.so'
DSP='libm511-htp-v79.so'
SYSTEM={'libc.so','libm.so','libdl.so','liblog.so','libandroid.so','libz.so'}
EXPECTED=set(HOST_LIBS.values())|{WORKER,DSP,'libm511-hexagon.so','libm55.so'}


def canonical(o):return (json.dumps(o,sort_keys=True,separators=(',',':'))+'\n').encode()
def digest(b):return hashlib.sha256(b).hexdigest()
def hashfile(p):
    h=hashlib.sha256()
    with Path(p).open('rb') as f:
        for b in iter(lambda:f.read(1048576),b''):h.update(b)
    return h.hexdigest()
def pin(p):return {'path':str(p),'bytes':p.stat().st_size,'sha256':hashfile(p)}
def put(p,b,mode=0o644):
    p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb') as f:f.write(b);f.flush();os.fsync(f.fileno())
    os.chmod(p,mode)
    assert p.read_bytes()==b
    return pin(p)
def check(ref):
    p=Path(ref['path']);assert p.stat().st_size==ref['bytes'] and hashfile(p)==ref['sha256'],str(p)
    return p
def safe_relative(s):
    p=PurePosixPath(s);assert not p.is_absolute() and '..' not in p.parts and p.parts
    return p
def replace_exact(text,before,after,count=1):
    assert text.count(before)==count,repr(before)
    return text.replace(before,after)
def json_read(p):return json.loads(p.read_bytes())


def prepare():
    capsule=HERE.parent
    def short(b):return {'bytes':len(b),'sha256':digest(b)}
    def verify_bytes(b,row):assert short(b)=={k:row[k] for k in ('bytes','sha256')}
    cm=json_read(capsule/'CAPSULE-MANIFEST.json')
    actual={p.relative_to(capsule).as_posix() for p in capsule.rglob('*') if p.is_file()}
    assert actual==set(cm['files'])|{'CAPSULE-MANIFEST.json'}
    for rel,row in cm['files'].items():
        p=capsule/safe_relative(rel);assert not p.is_symlink();verify_bytes(p.read_bytes(),row)
    upstream=OPTIONS.upstream.resolve(strict=True)
    kleidiai=OPTIONS.kleidiai.resolve(strict=True)
    ndk=OPTIONS.ndk.resolve(strict=True)
    apk=OPTIONS.official_apk.resolve(strict=True)
    assert OUT!=capsule and not OUT.exists()
    spec=json_read(capsule/'inputs/REBUILD-INPUTS.json')
    assert spec['commit']==COMMIT and spec['target_page_size_bytes']==4096
    verify_bytes(apk.read_bytes(),spec['official_apk'])
    um=json_read(capsule/'inputs/UPSTREAM-SOURCE-MANIFEST.json')
    km=json_read(capsule/'inputs/KLEIDIAI-SOURCE-MANIFEST.json')
    tm=json_read(capsule/'inputs/NDK-SUBSET-MANIFEST.json')
    assert len(um['files'])==5407 and len(km['files'])==745 and len(tm['files'])==2968
    def source_bytes(root,row,key):
        rel=safe_relative(row[key]);p=root/rel
        if 'symlink' in row:
            assert p.is_symlink() and os.readlink(p)==row['symlink']
            target=row['symlink'];assert not target.startswith('/') and (p.parent/target).resolve().is_relative_to(root)
            b=target.encode()
        else:
            b=p.read_bytes()
        if 'bytes' in row:verify_bytes(b,row)
        if 'git_blob_sha1' in row:
            assert hashlib.sha1(b'blob '+str(len(b)).encode()+b'\0'+b).hexdigest()==row['git_blob_sha1']
        return rel,b
    for row in um['files']:source_bytes(upstream,row,'relative')
    for row in km['files']:source_bytes(kleidiai,row,'path')
    for row in tm['files']:source_bytes(ndk,row,'relative')
    OUT.mkdir()
    for name in ('logs','lib','generated','producer','inputs','tmp','planner-host','patches'):(OUT/name).mkdir()
    report={'schema':'hepta.mini5.public-native-prepare.v1','passed':False,'phone_operations':0,
            'model_operations':0,'source_changes':[],'commit':COMMIT,'target_platform_observed':False,
            'target_platform':{'page_size_bytes':4096},'runtime_page_size_check':4096,
            'phone_qualified':False,'toolchain_whole_archive_verified':False,
            'vendor_host_alignment_exception':{'member':'libm511-hexagon.so','minimum_page_size_bytes':4096,
             'condition':'actual worker sysconf must equal4096 before model load'}}
    overlay=(HERE/'hepta-hybrid.cmake').read_bytes()
    for row in um['files']:
        rel,b=source_bytes(upstream,row,'relative');dest=OUT/'upstream'/rel
        if 'symlink' in row:
            dest.parent.mkdir(parents=True,exist_ok=True);os.symlink(row['symlink'],dest);continue
        after=b
        if str(rel)=='CMakeLists.txt':after=b+b'\n# BEGIN HEPTA ISOLATED MINI5 0511 CANDIDATE\n'+overlay
        if str(rel)=='ggml/src/ggml-backend-reg.cpp':
            before='    void register_backend(ggml_backend_reg_t reg, dl_handle_ptr handle = nullptr) {\n        if (!reg) {\n            return;\n        }\n'
            after=replace_exact(b.decode(),before,before+'        GGML_ASSERT(reg->api_version == GGML_BACKEND_API_VERSION);\n').encode()
        put(dest,after,0o755 if row['mode']=='100755' else 0o644)
        if after!=b:
            expected=next(x for x in spec['upstream_changes'] if x['relative']==str(rel))
            assert digest(b)==expected['before_sha256'] and digest(after)==expected['after_sha256']
            report['source_changes'].append(expected)
    for row in km['files']:
        rel,b=source_bytes(kleidiai,row,'path');put(OUT/'kleidiai'/rel,b)
    report['kleidiai_source']=str(OUT/'kleidiai'/'kleidiai-v1.24.0')
    for rel,row in cm['files'].items():
        if rel.startswith(('hepta-source/','planner-host/','producer/')) or rel=='inputs/experts-manifest.json':
            p=capsule/rel;put(OUT/rel,p.read_bytes(),0o755 if p.suffix=='.py' else 0o644)
    for name in ('REBUILD-INPUTS.json','APPROVED-NATIVE-OUTPUTS.json'):
        put(OUT/'inputs'/name,(capsule/'inputs'/name).read_bytes())
    put(OUT/'inputs/FROZEN-RUNTIME-PINS.h',(capsule/'generated/runtime-pins.h').read_bytes())
    with zipfile.ZipFile(apk) as z:
        assert len(z.namelist())==len(set(z.namelist()))
        for row in spec['official_pair']:
            b=z.read(row['member']);verify_bytes(b,row)
            candidate=b.replace(b'libggml',b'libm511')
            assert len(candidate)==len(b) and b'libggml' not in candidate
            verify_bytes(candidate,row['transformed'])
            put(OUT/'lib'/row['transformed_name'],candidate)
    omp=ndk/'toolchains/llvm/prebuilt/linux-x86_64/lib/clang/19/lib/linux/aarch64/libomp.so'
    b=omp.read_bytes();verify_bytes(b,spec['openmp_original'])
    candidate=b.replace(b'libomp',b'libm55');verify_bytes(candidate,spec['openmp_transformed'])
    assert len(candidate)==len(b) and b'libomp' not in candidate
    put(OUT/'lib/libm55.so',candidate)
    lock={'commit':COMMIT,'ndk_root':str(ndk),'source_manifest_sha256':spec['historical_source_receipt_sha256'],
          'official_apk':spec['official_apk'],'ndk_subset_receipt':spec['historical_ndk_subset_receipt'],
          'official_pair':spec['official_pair']}
    put(OUT/'producer/INPUT-LOCK.json',canonical(lock))
    put(OUT/'producer/NATIVE-SCOPE.json',canonical({'model_id':'MiniCPM5-15B-A2.5B-Q3_K-compact',
         'source_commit':COMMIT,'runtime_qualified':False,'full_model_downloaded':False,
         'actual_htp_execution':False}))
    report['worker_derivation']=spec['historical_worker_derivation']
    report['model_identity']=spec['model_identity']
    report['parent_netns']=os.readlink('/proc/self/ns/net')
    staged=[]
    for top in ('upstream','kleidiai','hepta-source','producer','lib','inputs','planner-host'):
        for p in sorted((OUT/top).rglob('*')):
            if p.is_symlink():staged.append({'path':p.relative_to(OUT).as_posix(),'symlink':os.readlink(p)})
            elif p.is_file():staged.append({'path':p.relative_to(OUT).as_posix(),'bytes':p.stat().st_size,'sha256':hashfile(p)})
    report['staged_manifest']=put(OUT/'STAGED-MANIFEST.json',canonical({'files':staged}))
    report['passed']=True
    prepared=put(OUT/'PREPARE-RESULT.json',canonical(report))
    print(json.dumps({'stage':'prepare','passed':True,'result':prepared,'target_execution':False}),flush=True)
    if OPTIONS.prepare_only:return 0
    argv=['/usr/bin/bwrap','--unshare-net','--die-with-parent','--new-session','--ro-bind','/','/',
          '--bind',str(OUT),str(OUT),'--ro-bind',str(ndk),str(ndk),'--proc','/proc','--dev','/dev',
          '--tmpfs','/tmp','--clearenv','--setenv','PATH','/usr/bin:/bin','--setenv','LC_ALL','C',
          '--setenv','TMPDIR',str(OUT/'tmp'),'--setenv','SOURCE_DATE_EPOCH','0','--chdir',str(OUT),
          '/usr/bin/python3','-I','-B',str(OUT/'producer/build_hybrid.py'),'--compile','--out',str(OUT)]
    with (OUT/'logs/sandbox.stdout').open('xb') as a,(OUT/'logs/sandbox.stderr').open('xb') as b:
        p=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=a,stderr=b,timeout=7200)
    print(json.dumps({'stage':'execution','exit_code':p.returncode,'result':str(OUT/'BUILD-RESULT.json')}),flush=True)
    return p.returncode

def compile_candidate():
    lock=json_read(HERE/'INPUT-LOCK.json');ndk=Path(lock['ndk_root']);binroot=ndk/'toolchains/llvm/prebuilt/linux-x86_64/bin'
    prep=json_read(OUT/'PREPARE-RESULT.json');records=[]
    report={'schema':'hepta.minicpm5-moe15b.hybrid-native-build.v1','passed':False,'phone_operations':0,'model_operations':0,'target_execution':False,'business_success':False,'apk_integrated':False,'planner_integrated':True,'vision_enabled':False,'draft_enabled':False,'phone_qualified':False,'commit':COMMIT,'started_unix':time.time(),'records':records}
    def run(name,args,timeout=1800):
        args=list(map(str,args));started=time.monotonic()
        with (OUT/'logs'/(name+'.stdout')).open('xb') as stdout,(OUT/'logs'/(name+'.stderr')).open('xb') as stderr:
            p=subprocess.run(args,stdin=subprocess.DEVNULL,stdout=stdout,stderr=stderr,cwd=OUT,timeout=timeout)
        records.append({'name':name,'argv':args,'exit_code':p.returncode,'seconds':time.monotonic()-started,'stdout':pin(OUT/'logs'/(name+'.stdout')),'stderr':pin(OUT/'logs'/(name+'.stderr'))})
        assert p.returncode==0,name
    def audit(names,label):
        libs={name:Elf(OUT/'lib'/name) for name in names}
        platform={}
        for e in libs.values():
            dsp=e.machine==164
            assert e.bits==(32 if dsp else 64) and e.machine==(164 if dsp else 183)
            assert set(e.needed)<=({'libc.so','libgcc.so'} if dsp else set(names)|SYSTEM),e.path.name
            if e.path.name!=WORKER:assert e.soname==[e.path.name],e.path.name
            if dsp:assert e.flags&255==0x79
            else:
                minimum=16384
                if e.path.name=='libm511-hexagon.so':
                    assert prep['target_platform']['page_size_bytes']==4096
                    minimum=4096
                assert all(p['align']>=minimum and (p['address']-p['offset'])%minimum==0 for p in e.segments if p['type']==1),e.path.name
                for name in e.needed:
                    if name in SYSTEM and name not in platform:
                        platform[name]=Elf(ndk/'toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/30'/name)
        resolutions=[]
        for name,e in libs.items():
            if name==DSP:continue
            reachable=set();pending=[name]
            while pending:
                item=pending.pop()
                if item in reachable:continue
                reachable.add(item);candidate=libs.get(item) or platform.get(item)
                assert candidate is not None,item
                for needed in candidate.needed:
                    if needed in libs or needed in platform:pending.append(needed)
            exported={s['name'] for item in reachable for s in (libs.get(item) or platform[item]).exports}
            missing=sorted(s['name'] for s in e.undefined if s['binding']==1 and s['name'] not in exported)
            resolutions.append({'member':name,'strong_imports':sum(s['binding']==1 for s in e.undefined),'resolved_dependency_closure':sorted(reachable),'missing':missing})
        full={'libraries':[e.metadata() for e in libs.values()],'strong_symbol_resolution':resolutions,'platform_stub_pins':[pin(e.path) for e in platform.values()]}
        data=canonical(full);ref=put(OUT/(label+'.json'),data);gz=put(OUT/(label+'.json.gz'),gzip.compress(data,mtime=0))
        assert all(not x['missing'] for x in resolutions),'strong symbol closure differs; see '+str(ref['path'])
        return {'complete':ref,'compressed':gz,'members':[e.metadata(False) for e in libs.values()],'symbol_resolution':resolutions}
    try:
        assert prep['passed'] is True and os.readlink('/proc/self/ns/net')!=prep['parent_netns']
        hidden=[] # Public rebuild uses explicit inputs, not deployment roots.
        ndk_mounts=[line.split() for line in Path('/proc/self/mountinfo').read_text().splitlines() if line.split()[4]==str(ndk)]
        assert len(ndk_mounts)==1 and 'ro' in ndk_mounts[0][5].split(',')
        report['isolation']={'network_namespace_isolated':True,'hidden_roots':hidden,'ndk_read_only':True,'build_root':str(OUT)}
        for row in json_read(check(prep['staged_manifest']))['files']:
            p=OUT/safe_relative(row['path'])
            if 'symlink' in row:assert p.is_symlink() and os.readlink(p)==row['symlink']
            else:assert p.stat().st_size==row['bytes'] and hashfile(p)==row['sha256'],str(p)
        # Execute the original finite planner scenarios against this exact new header cohort.
        cpp=OUT/'planner-host/plan-host.cpp';exe=OUT/'planner-host/mini5-plan-host'
        cxx=Path('/usr/bin/g++').resolve(strict=True)
        report['host_planner_compiler']=pin(cxx)
        run('planner-compiler-version',[cxx,'--version'],30)
        inc=OUT/'hepta-source/native/runtime-candidates/minicpm5-moe15b';src=OUT/'upstream'
        run('planner-compile',[cxx,'-std=c++17','-O2','-pipe','-Wall','-Wextra','-Werror','-MMD','-MF',OUT/'planner-host/native.d',
            '-I',inc,'-I',src,'-I',src/'ggml/include','-I',src/'vendor','-I',src/'vendor/nlohmann',
            '-I',src/'Android-App/MobiInfer-Android/app/src/main/cpp',cpp,'-o',exe],300)
        run('planner-scenarios',[exe,OUT/'inputs/experts-manifest.json'],60)
        n=json_read(OUT/'logs/planner-scenarios.stdout')
        assert n['passed']is True and n['checks']==28 and len(n['negative_cases'])==19 and len(n['plans'])==6
        assert n['descriptor']['source_commit']==COMMIT and n['model_loaded']is False
        deptext=(OUT/'planner-host/native.d').read_text().replace('\\\n',' ')
        inputs=[pin(Path(v))for v in deptext.split(':',1)[1].split()]
        planner_result=put(OUT/'planner-host/RESULT.json',canonical({'schema':'hepta.mini5.actual0511.planner-host.v1',
            'passed':True,'source_commit':COMMIT,'native_summary':n,'input_headers':inputs,'harness':pin(cpp),
            'records':records[:3],'model_loaded':False,'phone_operations':0,'runtime_qualified':False}))
        build=OUT/'cmake-build';flags='-O2 -pipe -ffunction-sections -fdata-sections -ffile-prefix-map='+str(OUT)+'=/hepta/minicpm5-moe15b'
        defs={'CMAKE_TOOLCHAIN_FILE':str(ndk/'build/cmake/android.toolchain.cmake'),'ANDROID_ABI':'arm64-v8a','ANDROID_PLATFORM':'android-30','ANDROID_STL':'c++_static','CMAKE_BUILD_TYPE':'Release','CMAKE_MAKE_PROGRAM':'/usr/bin/ninja','CMAKE_POSITION_INDEPENDENT_CODE':'ON','CMAKE_C_FLAGS':flags,'CMAKE_CXX_FLAGS':flags,'CMAKE_SHARED_LINKER_FLAGS':'-Wl,-z,max-page-size=16384','CMAKE_EXE_LINKER_FLAGS':'-Wl,-z,max-page-size=16384','BUILD_SHARED_LIBS':'ON','LLAMA_BUILD_COMMON':'ON','LLAMA_BUILD_TOOLS':'ON','LLAMA_BUILD_SERVER':'ON','LLAMA_BUILD_TESTS':'OFF','LLAMA_BUILD_EXAMPLES':'OFF','LLAMA_BUILD_APP':'OFF','LLAMA_BUILD_UI':'OFF','LLAMA_USE_PREBUILT_UI':'OFF','LLAMA_OPENSSL':'OFF','LLAMA_LLGUIDANCE':'OFF','LLAMA_BUILD_VOXCPM2':'OFF','LLAMA_BUILD_ANDROID_SERVER':'OFF','LLAMA_TOOLS_INSTALL':'OFF','LLAMA_BUILD_NUMBER':'0','LLAMA_BUILD_COMMIT':COMMIT,'GGML_CPU':'ON','GGML_CPU_ALL_VARIANTS':'OFF','GGML_CPU_KLEIDIAI':'ON','GGML_CPU_ARM_ARCH':'armv8.6-a+dotprod+i8mm+fp16+bf16','GGML_NATIVE':'OFF','GGML_BACKEND_DL':'OFF','GGML_OPENMP':'ON','GGML_HEXAGON':'OFF','GGML_VULKAN':'OFF','GGML_OPENCL':'OFF','GGML_CUDA':'OFF','GGML_METAL':'OFF','GGML_SYCL':'OFF','GGML_BLAS':'OFF','GGML_RPC':'OFF','GGML_CCACHE':'OFF','GGML_LLAMAFILE':'OFF','ENABLE_COREML':'OFF','FETCHCONTENT_FULLY_DISCONNECTED':'ON','FETCHCONTENT_SOURCE_DIR_KLEIDIAI_DOWNLOAD':prep['kleidiai_source'],'OpenMP_C_FLAGS':'-fopenmp','OpenMP_CXX_FLAGS':'-fopenmp','OpenMP_C_LIB_NAMES':'omp','OpenMP_CXX_LIB_NAMES':'omp','OpenMP_omp_LIBRARY':str(OUT/'lib/libm55.so'),'HEPTA_ROOT':str(OUT)}
        run('configure',['/usr/bin/cmake','-S',OUT/'upstream','-B',build,'-G','Ninja']+['-D'+k+'='+v for k,v in defs.items()])
        cache=(build/'CMakeCache.txt').read_text()
        for expected in ('GGML_OPENMP_ENABLED:INTERNAL=ON','GGML_HEXAGON:BOOL=OFF','GGML_VULKAN:BOOL=OFF','GGML_BACKEND_DL:BOOL=OFF'):assert expected in cache,expected
        report['cmake_cache']=pin(build/'CMakeCache.txt')
        run('build-host-libraries',['/usr/bin/cmake','--build',build,'--target',*HOST_LIBS.keys(),'--parallel','4'],3600)
        for name in HOST_LIBS.values():run('strip-'+name,[binroot/'llvm-strip','--strip-unneeded',OUT/'lib'/name])
        host_names=sorted(set(EXPECTED)-{WORKER})
        assert {p.name for p in (OUT/'lib').iterdir()}==set(host_names)
        first_audit=audit(host_names,'HOST-ABI')
        assert Elf(OUT/'lib/libm511a-common.so').pointer_string('LLAMA_COMMIT').get('value')==COMMIT
        hexagon=Elf(OUT/'lib/libm511-hexagon.so');base_exports={s['name'] for s in Elf(OUT/'lib/libm511-base.so').exports}
        ggml_imports={s['name'] for s in hexagon.undefined if s['name'].startswith('ggml_')}
        assert ggml_imports<=base_exports
        assert 'ggml_backend_hexagon_reg' in {s['name'] for s in hexagon.exports}
        assert 'ggml_backend_cpu_reg' in {s['name'] for s in Elf(OUT/'lib/libm511-cpu.so').exports}
        deps=[{'name':n,'bytes':(OUT/'lib'/n).stat().st_size,'sha256':hashfile(OUT/'lib'/n)} for n in host_names]
        # The historical worker embeds the frozen dependency header. Its opaque
        # manifest digest is retained; private historical locator fields are not
        # published or reconstructed. Rebuilt dependency bytes must match first.
        frozen=(OUT/'inputs/FROZEN-RUNTIME-PINS.h').read_bytes()
        spec=json_read(OUT/'inputs/REBUILD-INPUTS.json')
        assert len(frozen)==spec['runtime_header']['bytes'] and digest(frozen)==spec['runtime_header']['sha256']
        parsed=[{'name':n,'bytes':int(b),'sha256':h} for n,b,h in re.findall(r'\{"([^"]+)",(\d+)ULL,"([0-9a-f]{64})"\}',frozen.decode())]
        assert parsed==deps,'rebuilt dependencies differ from the approved worker inputs'
        manifest_ref=put(OUT/'PUBLIC-RUNTIME-DEPENDENCIES.json',canonical({
            'schema':'hepta.mini5.public-runtime-dependencies.v1','source_commit':COMMIT,
            'libraries':deps,'historical_manifest_sha256':spec['historical_runtime_manifest_sha256'],
            'private_historical_manifest_published':False,'target_page_size_bytes':4096}))
        put(OUT/'generated/runtime-pins.h',frozen)
        run('build-private-worker',['/usr/bin/cmake','--build',build,'--target','hepta_minicpm5_moe15b_runner','--parallel','4'],3600)
        run('strip-private-worker',[binroot/'llvm-strip','--strip-unneeded',OUT/'lib'/WORKER])
        # Ninja can relink shared dependencies while building the worker.
        # Freeze the final packaged bytes after its last link, then require
        # exact equality with the dependency pins already embedded in it.
        for name in HOST_LIBS.values():run('final-strip-'+name,[binroot/'llvm-strip','--strip-unneeded',OUT/'lib'/name])
        assert {p.name for p in (OUT/'lib').iterdir()}==EXPECTED
        final_audit=audit(sorted(EXPECTED),'FINAL-ABI')
        for row in deps:assert (OUT/'lib'/row['name']).stat().st_size==row['bytes'] and hashfile(OUT/'lib'/row['name'])==row['sha256'],'final runtime dependency differs: '+row['name']
        worker=Elf(OUT/'lib'/WORKER);assert worker.kind==3 and worker.entry>0
        reachable=next(r['resolved_dependency_closure'] for r in final_audit['symbol_resolution'] if r['member']==WORKER)
        assert set(host_names)-{DSP}<=set(reachable)
        command_rows=json_read(build/'compile_commands.json');compiled=[]
        for row in command_rows:
            path=Path(row['file']);assert path.resolve().is_relative_to(OUT)
            output=row.get('output')
            if output and (Path(row['directory'])/output).is_file():compiled.append({'source':str(path),'object':pin(Path(row['directory'])/output)})
        assert len([r for r in compiled if '/hepta-source/' in r['source']])==3
        for source_name in ('server-chat.cpp','server-task.cpp','server-queue.cpp','server-common.cpp','server-context.cpp','q4-rs-probe.cpp','server-tools.cpp'):
            assert any(r['source']==str(OUT/'upstream/tools/server'/source_name) for r in compiled),source_name
        for row in json_read(check(prep['staged_manifest']))['files']:
            p=OUT/safe_relative(row['path'])
            if 'symlink' in row:assert p.is_symlink() and os.readlink(p)==row['symlink']
            else:assert p.stat().st_size==row['bytes'] and hashfile(p)==row['sha256'],str(p)
        approved=json_read(OUT/'inputs/APPROVED-NATIVE-OUTPUTS.json')['files']
        assert set(approved)==EXPECTED
        for name,row in approved.items():
            assert (OUT/'lib'/name).stat().st_size==row['bytes'] and hashfile(OUT/'lib'/name)==row['sha256'], 'rebuild output differs: '+name
        report['staged_inputs_post_verified']=True
        report['worker_source_derivation']=prep['worker_derivation']
        report['runtime_qualified']=False
        report.update({'passed':True,'member_count':11,'rebuilt_host_libraries':7,'private_worker_rebuilt':True,'official_prebuilt_host_dsp_imports':2,'ndk_openmp_imports':1,'runtime_dependencies':manifest_ref,'host_abi':first_audit,'final_abi':final_audit,'hexagon_ggml_imports_resolved_to_new_base':sorted(ggml_imports),'candidate_members':[pin(OUT/'lib'/n) for n in sorted(EXPECTED)],'compiled_objects':compiled,'compile_commands':pin(build/'compile_commands.json'),'native_scope':json_read(HERE/'NATIVE-SCOPE.json'),'planner_host_qualification':planner_result,'model_identity':prep['model_identity'],'source_changes':prep['source_changes'],'target_platform':prep['target_platform'],'portable_to_16k_page_devices':False,'vendor_host_alignment_exception':prep['vendor_host_alignment_exception']})
    except Exception as e:
        report['error']=type(e).__name__+': '+str(e)
        report['error_traceback']=traceback.format_exc()
    report['finished_unix']=time.time();ref=put(OUT/'BUILD-RESULT.json',canonical(report));print(json.dumps({'stage':'build','passed':report['passed'],'result':ref}),flush=True)
    return 0 if report['passed'] else 70


if __name__=='__main__':
    a=argparse.ArgumentParser(description=__doc__)
    a.add_argument('--out',type=Path,required=True)
    a.add_argument('--upstream',type=Path)
    a.add_argument('--kleidiai',type=Path)
    a.add_argument('--ndk',type=Path)
    a.add_argument('--official-apk',type=Path)
    a.add_argument('--prepare-only',action='store_true')
    a.add_argument('--compile',action='store_true',help=argparse.SUPPRESS)
    OPTIONS=a.parse_args();OUT=OPTIONS.out.resolve()
    if not OPTIONS.compile:
        for key in ('upstream','kleidiai','ndk','official_apk'):
            if getattr(OPTIONS,key) is None:a.error('--'+key.replace('_','-')+' is required')
    raise SystemExit(compile_candidate() if OPTIONS.compile else prepare())
