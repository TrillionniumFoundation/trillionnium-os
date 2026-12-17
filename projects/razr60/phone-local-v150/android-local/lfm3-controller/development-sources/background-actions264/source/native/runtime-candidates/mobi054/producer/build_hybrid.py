#!/usr/bin/python3
"""Build a private Mobi054 candidate from a sealed source tree inside bwrap.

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
OUT=Path('/home/qq/hepta-2817368e-mobi054-native-r4')
COMMIT='eb2589f3790ea8fb1bfa04856ef461f945fb7620'
HOST_LIBS={'ggml-base':'libm054-base.so','ggml-cpu':'libm054-cpu.so','ggml':'libm054.so','llama':'libm054a.so','llama-common':'libm054a-common.so','omni':'libm05o.so','mtmd':'libm05t.so'}
WORKER='libhepta_mobi054_runner.so'
DSP='libm054-htp-v79.so'
SYSTEM={'libc.so','libm.so','libdl.so','liblog.so','libandroid.so','libz.so'}
EXPECTED=set(HOST_LIBS.values())|{WORKER,DSP,'libm054-hexagon.so','libm54.so'}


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
    lock=json_read(HERE/'INPUT-LOCK.json')
    assert lock['commit']==COMMIT
    platform=json_read(HERE/'TARGET-PLATFORM.json')
    assert platform['schema']=='hepta.mobi054.target-platform.v1'
    assert platform['page_size_bytes']==4096 and platform['page_size_stdout'] in ('4096','4096\n','4096\r\n')
    for name in ('TARGET-PLATFORM.json','TARGET-PAGE-PROOF.json'):
        ref=lock['target_platform_inputs'][name]
        p=HERE/name
        assert p.stat().st_size==ref['bytes'] and hashfile(p)==ref['sha256']
    assert platform['phone_proof_sha256']==lock['target_platform_inputs']['TARGET-PAGE-PROOF.json']['sha256']
    OUT.mkdir(parents=True,exist_ok=False)
    for name in ('build_hybrid.py','elf_audit.py','hepta-hybrid.cmake','INPUT-LOCK.json','NATIVE-SCOPE.json','TARGET-PLATFORM.json','TARGET-PAGE-PROOF.json'):
        put(OUT/'producer'/name,(HERE/name).read_bytes())
    (OUT/'logs').mkdir();(OUT/'lib').mkdir();(OUT/'generated').mkdir()
    report={'schema':'hepta.mobi054.hybrid-prepare.v1','passed':False,'phone_operations':0,'model_operations':0,'originals_modified':False,'commit':COMMIT,'started_unix':time.time(),'source_changes':[]}
    try:
        for label,ref in lock['reports'].items():
            p=check(ref);put(OUT/'inputs'/(label+'.json'),p.read_bytes())
        source_receipt=json_read(OUT/'inputs/source_result.json');assert source_receipt['passed'] is True and source_receipt['complete_source_closure'] is True
        ndk_receipt=json_read(OUT/'inputs/ndk_result.json');assert ndk_receipt['passed'] is True
        source_manifest=check(source_receipt['source_manifest']);manifest=json_read(source_manifest)
        assert manifest['commit']==COMMIT and manifest['tree']==lock['tree'] and len(manifest['files'])==7088
        put(OUT/'inputs/MOBI-SOURCE-MANIFEST.json',source_manifest.read_bytes())
        source=Path(lock['upstream_source'])
        changes=report['source_changes']
        overlay=(HERE/'hepta-hybrid.cmake').read_bytes()
        for row in manifest['files']:
            rel=safe_relative(row['path']);p=source/rel;dest=OUT/'upstream'/rel
            if row['mode']=='120000':
                b=os.readlink(p).encode();assert len(b)==row['bytes'] and digest(b)==row['sha256']
                dest.parent.mkdir(parents=True,exist_ok=True)
                assert not os.path.isabs(b.decode()) and (dest.parent/b.decode()).resolve().is_relative_to((OUT/'upstream').resolve())
                os.symlink(b.decode(),dest);continue
            b=p.read_bytes();assert len(b)==row['bytes'] and digest(b)==row['sha256']
            assert hashlib.sha1(b'blob '+str(len(b)).encode()+b'\0'+b).hexdigest()==row['git_blob_sha1']
            after=b
            if str(rel)=='CMakeLists.txt':after=b+b'\n# BEGIN HEPTA ISOLATED HYBRID CANDIDATE\n'+overlay
            if str(rel)=='ggml/src/ggml-backend-reg.cpp':
                before='    void register_backend(ggml_backend_reg_t reg, dl_handle_ptr handle = nullptr) {\n        if (!reg) {\n            return;\n        }\n'
                after=replace_exact(b.decode(),before,before+'        GGML_ASSERT(reg->api_version == GGML_BACKEND_API_VERSION);\n').encode()
            put(dest,after,0o755 if row['mode']=='100755' else 0o644)
            if after!=b:
                diff=''.join(difflib.unified_diff(b.decode().splitlines(True),after.decode().splitlines(True),fromfile='upstream/'+str(rel),tofile='candidate/'+str(rel)))
                changes.append({'path':str(rel),'before_sha256':digest(b),'after_sha256':digest(after),'diff':put(OUT/'patches'/(str(rel).replace('/','_')+'.patch'),diff.encode())})
        kmanifest=check(source_receipt['kleidiai_manifest']);put(OUT/'inputs/KLEIDIAI-SOURCE-MANIFEST.json',kmanifest.read_bytes())
        ksource=Path(source_receipt['kleidiai_source']).parent
        for row in json_read(kmanifest)['files']:
            rel=safe_relative(row['path']);p=ksource/rel;b=p.read_bytes();assert len(b)==row['bytes'] and digest(b)==row['sha256'];put(OUT/'kleidiai'/rel,b)
        report['kleidiai_source']=str(OUT/'kleidiai'/Path(source_receipt['kleidiai_source']).name)
        ndk=Path(ndk_receipt['ndk_root']);nmanifest=check(ndk_receipt['manifest']);put(OUT/'inputs/NDK-SOURCE-MANIFEST.json',nmanifest.read_bytes())
        nrows=json_read(nmanifest)['files'];assert len(nrows)==8449
        for row in nrows:
            rel=safe_relative(row['path']);p=ndk.parent/rel
            if 'symlink' in row:
                assert p.is_symlink() and os.readlink(p)==row['symlink'] and p.resolve().is_relative_to(ndk)
            else:
                assert p.stat().st_size==row['bytes'] and hashfile(p)==row['sha256'],str(p)
        for ref in lock['host_tools']:check(ref)
        for ref in ndk_receipt['selected_tools']:check(ref)
        report['ndk_full_manifest_verified_files']=len(nrows)
        apk=check(lock['official_apk'])
        transforms=[]
        with zipfile.ZipFile(apk) as z:
            for row in lock['official_pair']:
                b=z.read(row['member']);assert len(b)==row['bytes'] and digest(b)==row['sha256']
                original=OUT/'original-native'/Path(row['member']).name;put(original,b)
                after=b.replace(b'libggml',b'libm054');assert len(after)==len(b) and b'libggml' not in after
                name=original.name.replace('libggml','libm054',1);put(OUT/'lib'/name,after)
                before_elf,after_elf=Elf(original),Elf(OUT/'lib'/name)
                assert after_elf.needed==[n.replace('libggml','libm054',1) for n in before_elf.needed]
                assert after_elf.soname==[name]
                transforms.append({'original':pin(original),'candidate':pin(OUT/'lib'/name),'replacements':{'libggml':b.count(b'libggml')},'needed_before':before_elf.needed,'needed_after':after_elf.needed})
        omp=check(lock['ndk_openmp']);b=omp.read_bytes();original=OUT/'original-native/libomp.so';put(original,b)
        after=b.replace(b'libomp',b'libm54');assert len(after)==len(b) and b'libomp' not in after
        put(OUT/'lib/libm54.so',after);assert Elf(OUT/'lib/libm54.so').soname==['libm54.so']
        transforms.append({'original':pin(original),'candidate':pin(OUT/'lib/libm54.so'),'replacements':{'libomp':b.count(b'libomp')},'needed_before':Elf(original).needed,'needed_after':Elf(OUT/'lib/libm54.so').needed})
        backend=(OUT/'lib/libm054-hexagon.so').read_bytes()
        assert b'libm054-htp-v' in backend and b'htp_iface_abi_version' in backend
        assert b'host/skel wire ABI mismatch' in backend and b'host/skel wire ABI negotiated' in backend
        report['official_wire_abi_guard_strings_present']=True
        report['namespace_transforms']=transforms
        report['target_platform']=platform
        report['portable_to_16k_page_devices']=False
        report['vendor_host_alignment_exception']={'member':'libm054-hexagon.so','minimum_page_size_bytes':4096,'condition':'fixed target phone getconf PAGE_SIZE equals 4096; original ELF layout preserved'}
        selected=json_read(OUT/'inputs/abi_result.json')['hepta_worker_source_closure']
        wanted_bridge={'generation-bridge.c','guard-io.h','sha256-dispatch.h','parent-death-guard.h','private-io.inc','owned-generation.inc'}
        worker_rows=[]
        for row in selected:
            rel=safe_relative(row['relative'])
            if '/vlm-worker/' in str(rel) and rel.name not in wanted_bridge:continue
            p=check(row);b=p.read_bytes();put(OUT/'hepta-original'/rel,b)
            newrel=PurePosixPath(str(rel).replace('runtime-candidates/mobi047/','runtime-candidates/mobi054/'))
            after=b
            if rel.name=='controller-runtime.cpp':
                after=replace_exact(b.decode(),'    p.n_ubatch = 128;\n','    p.n_ubatch = 128;\n    p.prefill_short_batch = 0;\n').encode()
            elif rel.name=='worker-protocol.h':
                text=replace_exact(b.decode(),'hepta.mobi047.','hepta.mobi054.')
                text=replace_exact(text,'constexpr const char * source_commit = "61b9a2c37a702eec985703434e7e4a440a413b41";',f'constexpr const char * source_commit = "{COMMIT}";\nconstexpr const char * model_source_commit = "61b9a2c37a702eec985703434e7e4a440a413b41";')
                after=text.encode()
            elif rel.name=='mobi-worker.cpp':
                text=b.decode()
                for before,value,count in [('--hepta-mobi047-task-v1','--hepta-mobi054-task-v1',1),('libhepta_mobi047_runner.so',WORKER,1),('hepta.mobi047.','hepta.mobi054.',2),('mobi047-terminal.json','mobi054-terminal.json',1),('{"source_commit", source_commit},','{"source_commit", source_commit}, {"model_source_commit", model_source_commit},',3)]:
                    text=replace_exact(text,before,value,count)
                assert text.count('/mobi047-model')==b.decode().count('/mobi047-model')==5
                after=text.encode()
            put(OUT/'hepta-source'/newrel,after)
            worker_rows.append({'original_relative':str(rel),'candidate_relative':str(newrel),'before_sha256':digest(b),'after_sha256':digest(after),'bytes':len(after)})
            if after!=b:
                diff=''.join(difflib.unified_diff(b.decode().splitlines(True),after.decode().splitlines(True),fromfile=str(rel),tofile=str(newrel)))
                changes.append({'path':str(newrel),'before_sha256':digest(b),'after_sha256':digest(after),'diff':put(OUT/'patches'/('hepta_'+rel.name+'.patch'),diff.encode())})
        assert len(worker_rows)==12
        models=(OUT/'hepta-source/native/runtime-candidates/mobi054/model-pins.h').read_text()
        matches=re.findall(r'\{"([^"]+)",(\d+)ULL,"([0-9a-f]{64})"\}',models)
        assert len(matches)==43 and sum(int(n) for _,n,_ in matches)==17769032040
        report['model_identity']={'files':43,'bytes':17769032040,'source_header_sha256':digest(models.encode()),'model_directory':'mobi047-model','weights_read_or_downloaded':False}
        report['worker_sources']=worker_rows
        staged=[]
        for top in ('upstream','kleidiai','hepta-source','producer','lib'):
            for p in sorted((OUT/top).rglob('*')):
                if p.is_symlink():staged.append({'path':p.relative_to(OUT).as_posix(),'symlink':os.readlink(p)})
                elif p.is_file():staged.append({'path':p.relative_to(OUT).as_posix(),'bytes':p.stat().st_size,'sha256':hashfile(p)})
        report['staged_manifest']=put(OUT/'STAGED-MANIFEST.json',canonical({'files':staged}))
        report['parent_netns']=os.readlink('/proc/self/ns/net')
        report['passed']=True
    except Exception as e:
        report['error']=type(e).__name__+': '+str(e)
    report['finished_unix']=time.time()
    ref=put(OUT/'PREPARE-RESULT.json',canonical(report))
    print(json.dumps({'stage':'prepare','passed':report['passed'],'result':ref}),flush=True)
    if not report['passed']:return 70
    ndk=Path(lock['ndk_root'])
    argv=['/usr/bin/bwrap','--unshare-net','--die-with-parent','--new-session','--ro-bind','/','/','--tmpfs','/home/qq','--bind',str(OUT),str(OUT),'--ro-bind',str(ndk),str(ndk),'--proc','/proc','--dev','/dev','--tmpfs','/tmp','--clearenv','--setenv','PATH','/usr/bin:/bin','--setenv','LC_ALL','C','--setenv','TMPDIR','/tmp','--setenv','SOURCE_DATE_EPOCH','0','--chdir',str(OUT),'/usr/bin/python3','-I','-B',str(OUT/'producer/build_hybrid.py'),'--compile']
    with (OUT/'logs/sandbox.stdout').open('xb') as stdout,(OUT/'logs/sandbox.stderr').open('xb') as stderr:
        r=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=stdout,stderr=stderr,timeout=7200)
    result=OUT/'BUILD-RESULT.json'
    execution={'schema':'hepta.mobi054.hybrid-execution.v1','passed':r.returncode==0 and result.is_file() and json_read(result).get('passed') is True,'argv':argv,'exit_code':r.returncode,'stdout':pin(OUT/'logs/sandbox.stdout'),'stderr':pin(OUT/'logs/sandbox.stderr'),'prepare_result':ref,'build_result':pin(result) if result.exists() else None,'phone_operations':0,'business_success':False}
    ref=put(OUT/'EXECUTION-RESULT.json',canonical(execution));print(json.dumps({'stage':'execution','passed':execution['passed'],'result':ref}),flush=True)
    return 0 if execution['passed'] else 70


def compile_candidate():
    lock=json_read(HERE/'INPUT-LOCK.json');ndk=Path(lock['ndk_root']);binroot=ndk/'toolchains/llvm/prebuilt/linux-x86_64/bin'
    prep=json_read(OUT/'PREPARE-RESULT.json');records=[]
    report={'schema':'hepta.mobi054.hybrid-native-build.v1','passed':False,'phone_operations':0,'model_operations':0,'target_execution':False,'business_success':False,'apk_integrated':False,'commit':COMMIT,'started_unix':time.time(),'records':records}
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
                if e.path.name=='libm054-hexagon.so':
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
        hidden=['/home/qq/hepta-2817368e-production255-r1','/home/qq/hepta-2817368e-integrated255-r2','/home/qq/hepta-2817368e-mobi054-inputs-r1/source-r1','/home/qq/hepta-2817368e-mobi054-inputs-r1/source-r2','/home/qq/hepta-91ae-general157d-ndk-r28c-r1']
        assert all(not Path(p).exists() for p in hidden)
        ndk_mounts=[line.split() for line in Path('/proc/self/mountinfo').read_text().splitlines() if line.split()[4]==str(ndk)]
        assert len(ndk_mounts)==1 and 'ro' in ndk_mounts[0][5].split(',')
        report['isolation']={'network_namespace_isolated':True,'hidden_roots':hidden,'ndk_read_only':True,'build_root':str(OUT)}
        for row in json_read(check(prep['staged_manifest']))['files']:
            p=OUT/safe_relative(row['path'])
            if 'symlink' in row:assert p.is_symlink() and os.readlink(p)==row['symlink']
            else:assert p.stat().st_size==row['bytes'] and hashfile(p)==row['sha256'],str(p)
        build=OUT/'cmake-build';flags='-O2 -ffunction-sections -fdata-sections -ffile-prefix-map='+str(OUT)+'=/hepta/mobi054'
        defs={'CMAKE_TOOLCHAIN_FILE':str(ndk/'build/cmake/android.toolchain.cmake'),'ANDROID_ABI':'arm64-v8a','ANDROID_PLATFORM':'android-30','ANDROID_STL':'c++_static','CMAKE_BUILD_TYPE':'Release','CMAKE_MAKE_PROGRAM':'/usr/bin/ninja','CMAKE_POSITION_INDEPENDENT_CODE':'ON','CMAKE_C_FLAGS':flags,'CMAKE_CXX_FLAGS':flags,'CMAKE_SHARED_LINKER_FLAGS':'-Wl,-z,max-page-size=16384','CMAKE_EXE_LINKER_FLAGS':'-Wl,-z,max-page-size=16384','BUILD_SHARED_LIBS':'ON','LLAMA_BUILD_COMMON':'ON','LLAMA_BUILD_TOOLS':'ON','LLAMA_BUILD_SERVER':'ON','LLAMA_BUILD_TESTS':'OFF','LLAMA_BUILD_EXAMPLES':'OFF','LLAMA_BUILD_APP':'OFF','LLAMA_BUILD_UI':'OFF','LLAMA_USE_PREBUILT_UI':'OFF','LLAMA_OPENSSL':'OFF','LLAMA_LLGUIDANCE':'OFF','LLAMA_BUILD_VOXCPM2':'OFF','LLAMA_BUILD_ANDROID_SERVER':'OFF','LLAMA_TOOLS_INSTALL':'OFF','LLAMA_BUILD_NUMBER':'0','LLAMA_BUILD_COMMIT':COMMIT,'GGML_CPU':'ON','GGML_CPU_ALL_VARIANTS':'OFF','GGML_CPU_KLEIDIAI':'ON','GGML_CPU_ARM_ARCH':'armv8.6-a+dotprod+i8mm+fp16+bf16','GGML_NATIVE':'OFF','GGML_BACKEND_DL':'OFF','GGML_OPENMP':'ON','GGML_HEXAGON':'OFF','GGML_VULKAN':'OFF','GGML_OPENCL':'OFF','GGML_CUDA':'OFF','GGML_METAL':'OFF','GGML_SYCL':'OFF','GGML_BLAS':'OFF','GGML_RPC':'OFF','GGML_CCACHE':'OFF','GGML_LLAMAFILE':'OFF','ENABLE_COREML':'OFF','FETCHCONTENT_FULLY_DISCONNECTED':'ON','FETCHCONTENT_SOURCE_DIR_KLEIDIAI_DOWNLOAD':prep['kleidiai_source'],'OpenMP_C_FLAGS':'-fopenmp','OpenMP_CXX_FLAGS':'-fopenmp','OpenMP_C_LIB_NAMES':'omp','OpenMP_CXX_LIB_NAMES':'omp','OpenMP_omp_LIBRARY':str(OUT/'lib/libm54.so'),'HEPTA_ROOT':str(OUT)}
        run('configure',['/usr/bin/cmake','-S',OUT/'upstream','-B',build,'-G','Ninja']+['-D'+k+'='+v for k,v in defs.items()])
        cache=(build/'CMakeCache.txt').read_text()
        for expected in ('GGML_OPENMP_ENABLED:INTERNAL=ON','GGML_HEXAGON:BOOL=OFF','GGML_VULKAN:BOOL=OFF','GGML_BACKEND_DL:BOOL=OFF'):assert expected in cache,expected
        report['cmake_cache']=pin(build/'CMakeCache.txt')
        run('build-host-libraries',['/usr/bin/cmake','--build',build,'--target',*HOST_LIBS.keys(),'--parallel','4'],3600)
        for name in HOST_LIBS.values():run('strip-'+name,[binroot/'llvm-strip','--strip-unneeded',OUT/'lib'/name])
        host_names=sorted(set(EXPECTED)-{WORKER})
        assert {p.name for p in (OUT/'lib').iterdir()}==set(host_names)
        first_audit=audit(host_names,'HOST-ABI')
        assert Elf(OUT/'lib/libm054a-common.so').pointer_string('LLAMA_COMMIT').get('value')==COMMIT
        hexagon=Elf(OUT/'lib/libm054-hexagon.so');base_exports={s['name'] for s in Elf(OUT/'lib/libm054-base.so').exports}
        ggml_imports={s['name'] for s in hexagon.undefined if s['name'].startswith('ggml_')}
        assert ggml_imports<=base_exports
        assert 'ggml_backend_hexagon_reg' in {s['name'] for s in hexagon.exports}
        assert 'ggml_backend_cpu_reg' in {s['name'] for s in Elf(OUT/'lib/libm054-cpu.so').exports}
        deps=[{'name':n,'bytes':(OUT/'lib'/n).stat().st_size,'sha256':hashfile(OUT/'lib'/n)} for n in host_names]
        identity={'schema':'hepta.mobi054.runtime-dependencies.v1','source_commit':COMMIT,'source_manifest_sha256':lock['source_manifest_sha256'],'official_apk_sha256':lock['official_apk']['sha256'],'ndk_archive_sha256':lock['ndk_archive_sha256'],'official_host_dsp_pair':lock['official_pair'],'target_page_size_bytes':4096,'vendor_host_requires_4k':True,'libraries':deps}
        manifest_ref=put(OUT/'runtime-dependencies.json',canonical(identity))
        header='#pragma once\nstatic const char * mobi_runtime_manifest_sha256="'+manifest_ref['sha256']+'";\nstatic const MobiPin mobi_runtime_pins[]={\n'
        for row in deps:header+='  {'+json.dumps(row['name'])+','+str(row['bytes'])+'ULL,'+json.dumps(row['sha256'])+'},\n'
        header+='};\n';put(OUT/'generated/runtime-pins.h',header.encode())
        run('build-private-worker',['/usr/bin/cmake','--build',build,'--target','hepta_mobi054_runner','--parallel','4'],3600)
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
        report.update({'passed':True,'member_count':11,'rebuilt_host_libraries':7,'private_worker_rebuilt':True,'official_prebuilt_host_dsp_imports':2,'ndk_openmp_imports':1,'runtime_dependencies':manifest_ref,'host_abi':first_audit,'final_abi':final_audit,'hexagon_ggml_imports_resolved_to_new_base':sorted(ggml_imports),'candidate_members':[pin(OUT/'lib'/n) for n in sorted(EXPECTED)],'compiled_objects':compiled,'compile_commands':pin(build/'compile_commands.json'),'native_scope':json_read(HERE/'NATIVE-SCOPE.json'),'model_identity':prep['model_identity'],'source_changes':prep['source_changes'],'target_platform':prep['target_platform'],'portable_to_16k_page_devices':False,'vendor_host_alignment_exception':prep['vendor_host_alignment_exception']})
    except Exception as e:
        report['error']=type(e).__name__+': '+str(e)
        report['error_traceback']=traceback.format_exc()
    report['finished_unix']=time.time();ref=put(OUT/'BUILD-RESULT.json',canonical(report));print(json.dumps({'stage':'build','passed':report['passed'],'result':ref}),flush=True)
    return 0 if report['passed'] else 70


if __name__=='__main__':
    a=argparse.ArgumentParser(description=__doc__);a.add_argument('--compile',action='store_true');x=a.parse_args()
    raise SystemExit(compile_candidate() if x.compile else prepare())
