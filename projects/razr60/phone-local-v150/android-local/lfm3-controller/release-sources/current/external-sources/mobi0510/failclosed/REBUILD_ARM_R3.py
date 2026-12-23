#!/usr/bin/python3
"""Rebuild only Mobi common and its pin-bound worker; no target execution."""
from pathlib import Path
import concurrent.futures, copy, hashlib, importlib.util, json, os, re, shlex
import stat, subprocess, sys, time, traceback, zipfile

import argparse
_parser=argparse.ArgumentParser(description=__doc__)
_parser.add_argument('--locations',type=Path,required=True)
_parser.add_argument('--out',type=Path,required=True)
_args=_parser.parse_args()
_locations=json.loads(_args.locations.read_bytes())
assert set(_locations)=={'candidate_root','original_native_root','original_application_root','replacement_ndk_root'},'exact location keys'
assert all(isinstance(v,str) and Path(v).is_absolute() for v in _locations.values()),'absolute input locations'
assert _args.out.is_absolute(),'absolute fresh output'
R=Path(_locations['candidate_root'])
O=_args.out
N=Path(_locations['original_native_root'])
B=N/'cmake-build'
S=N.parent/'inputs-r2/source'
P=Path(_locations['original_application_root'])
OLD_NDK=N.parent/'ndk-inputs-r1/android-ndk-r28c'
NDK=Path(_locations['replacement_ndk_root'])
BIN=NDK/'toolchains/llvm/prebuilt/linux-x86_64/bin'
WORKER='libhepta_mobi0510_runner.so'
COMMON='libm510a-common.so'
DSP='libm510-htp-v79.so'
SYSTEM={'libc.so','libm.so','libdl.so','liblog.so','libandroid.so','libz.so'}
STATIC=['common/libllama-common-base.a','vendor/cpp-httplib/libcpp-httplib.a',
        'tools/server/libserver-context.a','tools/omni/libvoxcpm2_llm.a',
        'tools/omni/libvoxcpm2_fsq.a','tools/omni/libvoxcpm2_acoustic.a',
        'tools/omni/libvoxcpm2_runtime.a']
TARGETS=STATIC+[str(N/'lib'/COMMON),str(N/'lib'/WORKER)]

def canonical(x):return (json.dumps(x,sort_keys=True,separators=(',',':'))+'\n').encode()
def pin(p):
    p=Path(p);s=p.stat();assert stat.S_ISREG(s.st_mode),str(p)
    h=hashlib.sha256()
    with p.open('rb') as f:
        for b in iter(lambda:f.read(1048576),b''):h.update(b)
    t=p.stat();assert (s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)==(t.st_dev,t.st_ino,t.st_size,t.st_mtime_ns,t.st_ctime_ns),str(p)
    return {'path':str(p),'bytes':s.st_size,'sha256':h.hexdigest()}
def fixed(p,size,sha):
    r=pin(p);assert (r['bytes'],r['sha256'])==(size,sha),str(p);return r
def put(p,b):
    p=Path(p);p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb') as f:f.write(b);f.flush();os.fsync(f.fileno())
    assert p.read_bytes()==b
    return pin(p)
def load(p):return json.loads(Path(p).read_bytes())
def same(ref):assert pin(ref['path'])==ref,ref['path']
def relative(s):
    p=Path(s);assert not p.is_absolute() and '..' not in p.parts and p.parts;return p

def main():
    O.mkdir(mode=0o700,exist_ok=False)
    for n in ['lib','original-lib','objects','deps','logs','generated','tmp']:(O/n).mkdir(mode=0o700)
    report={'schema':'hepta.mobi0510.grammar-failclosed-arm-build.v1','passed':False,
            'phone_operations':0,'model_operations':0,'target_execution':False,
            'apk_generated':False,'production_roots_modified':False,'started_unix_ns':time.time_ns(),
            'commands':[]}
    inputs=[];source_refs={};depfiles={};compile_plans=[]
    env=dict(os.environ);env['TMPDIR']=str(O/'tmp')
    def run(label,argv):
        argv=list(map(str,argv));start=time.monotonic()
        a=O/'logs'/(label+'.stdout');b=O/'logs'/(label+'.stderr')
        with a.open('xb') as out,b.open('xb') as err:
            proc=subprocess.run(argv,cwd=O,env=env,stdin=subprocess.DEVNULL,stdout=out,stderr=err,timeout=1800)
        record={'label':label,'argv':argv,'exit_code':proc.returncode,'elapsed_seconds':time.monotonic()-start,'stdout':pin(a),'stderr':pin(b)}
        report['commands'].append(record)
        assert proc.returncode==0,label
        return record
    try:
        expected=[
          (N/'BUILD-RESULT.json',171104,'f600056812832d782c53950a612b876654e6322c93340a16e7ac10d175d3b8f3'),
          (N/'PREPARE-RESULT.json',12294,'53eef47880736ba08249d91ddf88ec54b5350a28fdc3887d430953b175b19a0d'),
          (N/'STAGED-MANIFEST.json',1342589,'df905cacab80048b58c22a8bdf024cd2fed700f5029afbfd7238f6c68f92f66d'),
          (B/'compile_commands.json',1353571,'7ac9bf377f2fe345132058173ebe65aa6124bde772f8212d78256079f16a7e44'),
          (B/'build.ninja',1591955,'ac28b0e00df5ef589311d8c63961883745856d49ae95c45fbd3ffedb1364d2a1'),
          (N/'inputs/NDK-SOURCE-MANIFEST.json',1843959,'8831cef0bb93afed3f217eb4210c4c0abbcb3f8f57990aad2fd869771622f77d'),
          (N/'runtime-dependencies.json',1928,'cf2fe03c356938f297ed1e73c88d3ab778c0372b1488199b3f21dab4359c805b'),
          (N/'generated/runtime-pins.h',1166,'5f0b72f3a25dca2ded29697d963d7dea027aab98606bc5880fa45b671e47efb9'),
          (N/'producer/elf_audit.py',6105,'82153dd17982e7571e5d631e8b4f4bb41eff23ab9b96f9d4de01fde4ced590c7'),
          (B/'common/build-info.cpp',920,'fc22aadb0e90a5c22a72e94c740014861ce702ccb11cdc9cd5cd2d0accb64286'),
          (R/'candidate/sampling.cpp',51186,'efc8acab118b0474111019604420f18f2f220e621dec35d8cc9f3ae18d91f44c'),
          (NDK.parent.parent/'native0511-r1/inputs/TOOLCHAIN-SUBSET-RECEIPT.json',4480,'d254e0caad8a6a34521e6131631a8a0bbee9a5508807f0f091b3c50444f0b6b6'),
          (NDK.parent.parent/'toolchain-completion-r2/VERIFIED-NDK-SUBSET.json',1188357,'647dcde21791fe2606a1e16a96cbc039dfeb9c12bf187b4f0f06981bd9fb1919'),
          (P/'source/native/runtime-candidates/mobi0510/packaged-runtime.json',6011,'e8c059e7bb4629c8300ed5a434285066044ceff2c2d882f27549840d72c5c937'),
          (P/'build-r1/hepta-local-0.538.0-local-bg-litert-unsigned.apk',80084813,'b0c55dcc8316880af102a762b4da3beb05d3a1be860b642ae1ef6c90e8975931')]
        inputs=[fixed(*row)for row in expected]
        assert load(N/'BUILD-RESULT.json')['passed'] is True
        prep=load(N/'PREPARE-RESULT.json');assert prep['passed'] is True
        assert prep['staged_manifest']==inputs[2]
        staged={r['path']:r for r in load(N/'STAGED-MANIFEST.json')['files']}
        ndk_rows={r['path']:r for r in load(N/'inputs/NDK-SOURCE-MANIFEST.json')['files']}
        generated={str(B/'common/build-info.cpp'):inputs[9],str(R/'candidate/sampling.cpp'):inputs[10]}
        def check_source(p):
            p=Path(p).resolve();key=str(p)
            if key in source_refs:return source_refs[key]
            ref=pin(p)
            if key in generated:exp=generated[key]
            elif p.is_relative_to(S):exp=staged['upstream/'+p.relative_to(S).as_posix()]
            elif p.is_relative_to(N/'hepta-source'):exp=staged[p.relative_to(N).as_posix()]
            elif p.is_relative_to(NDK) or p.is_relative_to(OLD_NDK):
                root=NDK if p.is_relative_to(NDK) else OLD_NDK
                exp=ndk_rows['android-ndk-r28c/'+p.relative_to(root).as_posix()]
                if 'symlink' in exp:raise AssertionError('resolved NDK source row must be regular: '+key)
            elif p==O/'generated/runtime-pins.h':exp=report['generated_runtime_header']
            else:raise AssertionError('unclassified consumed source '+key)
            assert (ref['bytes'],ref['sha256'])==(exp['bytes'],exp['sha256']),key
            source_refs[key]=ref;return ref
        # Fixed real NDK tools, including resolved symlink targets, are content-bound.
        for name in ['clang++','clang','llvm-ar','llvm-strip']:
            check_source(BIN/name)
        packaged=load(P/'source/native/runtime-candidates/mobi0510/packaged-runtime.json')
        members=packaged['members'];assert len(members)==11
        names={r['name']for r in members};assert {COMMON,WORKER,DSP}<=names
        original_apk={}
        with zipfile.ZipFile(inputs[-1]['path']) as z:
            for name in sorted(z.namelist()):
                if name.startswith(('lib/','assets/litert021/native/')) and name.endswith('.so'):
                    data=z.read(name);original_apk[name]={'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
            assert len(original_apk)==71
            assert len([n for n in original_apk if n.startswith('lib/arm64-v8a/')])==67
            assert {n for n in original_apk if n.startswith('assets/')}=={
                'assets/litert021/native/libLiteRt.so','assets/litert021/native/libLiteRtClGlAccelerator.so',
                'assets/litert021/native/liblitert_jni.so','assets/litert021/native/liblitertlm_jni.so'}
            for row in members:
                data=z.read(row['apk_member']);ref=row['original']
                assert (len(data),hashlib.sha256(data).hexdigest())==(ref['bytes'],ref['sha256'])
                dest=O/('original-lib' if row['name']in(COMMON,WORKER)else'lib')/row['name']
                put(dest,data)
        report['original_apk_native_members']=original_apk
        # Read the recorded Ninja link graph, never configure or mutate the old build.
        ninja=(B/'build.ninja').read_text();blocks={}
        for target in TARGETS:
            pat=re.compile(r'^build '+re.escape(target)+r': ([^\n]+)\n((?:  [^\n]*\n)*)',re.M)
            found=list(pat.finditer(ninja));assert len(found)==1,target
            tokens=shlex.split(found[0].group(1));objects=[]
            for x in tokens[1:]:
                if x in ('|','||'):break
                assert x.endswith('.o'),x;objects.append(x)
            variables={}
            for line in found[0].group(2).splitlines():
                k,v=line.strip().split('=',1);variables[k.strip()]=v.strip()
            blocks[target]={'objects':objects,'variables':variables,'original':found[0].group(0)}
        objects={o for b in blocks.values()for o in b['objects']}
        cc=load(B/'compile_commands.json');byout={str(Path(r['output']).relative_to(B)):r for r in cc}
        assert objects<=byout.keys()
        assert len(objects)==54,len(objects)
        def remap(token):
            return token.replace(str(OLD_NDK),str(NDK)).replace(str(N/'upstream'),str(S)).replace(str(N/'generated'),str(O/'generated'))
        for i,obj in enumerate(sorted(objects)):
            row=byout[obj];assert row['directory']==str(B)
            argv=shlex.split(row['command']);argv=[remap(x)for x in argv]
            file=Path(remap(row['file']))
            if row['file']==str(N/'upstream/common/sampling.cpp'):
                assert argv.count(str(file))==1
                argv[argv.index(str(file))]=str(R/'candidate/sampling.cpp');file=R/'candidate/sampling.cpp'
            check_source(file)
            out=O/'objects'/relative(obj);out.parent.mkdir(parents=True,exist_ok=True)
            assert argv.count('-o')==1 and argv.count('-c')==1
            argv[argv.index('-o')+1]=str(out)
            dep=O/'deps'/(str(i)+'.d');depfiles[obj]=dep
            # Same virtual source names as the original prefix map; added paths are relocations only.
            argv+=['-ffile-prefix-map='+str(S)+'=/hepta/mobi0510/upstream',
                   '-ffile-prefix-map='+str(R/'candidate/sampling.cpp')+'=/hepta/mobi0510/upstream/common/sampling.cpp',
                   '-MD','-MF',str(dep)]
            compile_plans.append({'index':i,'object':obj,'source':str(file),'argv':argv,
                                  'original':row,'worker':'hepta_mobi0510_runner.dir/'in obj})
        report['compile_plan']=put(O/'COMPILE-PLAN.json',canonical(compile_plans))
        report['original_link_blocks']=put(O/'ORIGINAL-LINK-BLOCKS.json',canonical(blocks))
        def compile_one(row):return run('compile-'+str(row['index']),row['argv'])
        with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
            list(pool.map(compile_one,[r for r in compile_plans if not r['worker']]))
        for i,target in enumerate(STATIC):
            out=O/relative(target);out.parent.mkdir(parents=True,exist_ok=True)
            run('archive-'+str(i),[BIN/'llvm-ar','qc',out,*[O/'objects'/o for o in blocks[target]['objects']]])
            run('archive-index-'+str(i),[BIN/'llvm-ar','s',out])
        def link(target,name):
            block=blocks[target];v=block['variables'];flags=shlex.split(v.get('FLAGS',v.get('LANGUAGE_COMPILE_FLAGS','')))
            linkflags=shlex.split(v['LINK_FLAGS'])
            linkflags=[x.replace('--dependency-file=','--dependency-file='+str(O)+'/')for x in linkflags]
            libs=[]
            for x in shlex.split(v['LINK_LIBRARIES']):
                if x.startswith(str(N/'lib')+'/'):x=str(O/'lib'/Path(x).name)
                elif not x.startswith('-'):x=str(O/relative(x))
                libs.append(x)
            if v.get('DEP_FILE'):(O/v['DEP_FILE']).parent.mkdir(parents=True,exist_ok=True)
            argv=[BIN/'clang++','--target=aarch64-none-linux-android30','--sysroot='+str(BIN.parent/'sysroot'),*flags,*linkflags]
            if name==COMMON:argv+=['-Wl,-soname,'+COMMON]
            argv+=['-o',O/'lib'/name,*[O/'objects'/o for o in block['objects']],*libs]
            run('link-'+name,argv);run('strip-'+name,[BIN/'llvm-strip','--strip-unneeded',O/'lib'/name])
        link(str(N/'lib'/COMMON),COMMON)
        original_runtime=load(N/'runtime-dependencies.json');runtime=copy.deepcopy(original_runtime)
        for row in runtime['libraries']:
            ref=pin(O/'lib'/row['name'])
            if row['name']==COMMON:row.update(bytes=ref['bytes'],sha256=ref['sha256'])
            else:assert (row['bytes'],row['sha256'])==(ref['bytes'],ref['sha256'])
        assert [r['name']for r in runtime['libraries']]==sorted(names-{WORKER})
        report['runtime_dependencies']=put(O/'runtime-dependencies.json',canonical(runtime))
        header='#pragma once\nstatic const char * mobi_runtime_manifest_sha256="'+report['runtime_dependencies']['sha256']+'";\nstatic const MobiPin mobi_runtime_pins[]={\n'
        for row in runtime['libraries']:header+='  {'+json.dumps(row['name'])+','+str(row['bytes'])+'ULL,'+json.dumps(row['sha256'])+'},\n'
        header+='};\n';report['generated_runtime_header']=put(O/'generated/runtime-pins.h',header.encode())
        with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
            list(pool.map(compile_one,[r for r in compile_plans if r['worker']]))
        link(str(N/'lib'/WORKER),WORKER)
        # Verify all actual compiler dependencies against the frozen source/NDK manifests.
        for dep in depfiles.values():
            text=dep.read_text().replace('\\\n',' ');body=text.split(':',1)[1]
            for item in shlex.split(body):check_source(Path(item))
        derived_link_inputs={}
        for target in TARGETS[-2:]:
            dep=O/blocks[target]['variables']['DEP_FILE']
            body=dep.read_text().replace('\\\n',' ').split(':',1)[1]
            for item in shlex.split(body):
                p=Path(item)
                if not p.is_absolute():p=O/p
                p=p.resolve()
                if p.is_relative_to(O):derived_link_inputs[str(p)]=pin(p)
                else:check_source(p)
        report['derived_link_inputs']=put(O/'LINK-INPUTS.json',canonical(sorted(derived_link_inputs.values(),key=lambda r:r['path'])))
        spec=importlib.util.spec_from_file_location('mobi_original_elf_audit',N/'producer/elf_audit.py')
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);Elf=module.Elf
        libs={n:Elf(O/'lib'/n)for n in sorted(names)};platform={};resolution=[]
        for name,e in libs.items():
            dsp=e.machine==164;assert e.bits==(32 if dsp else 64) and e.machine==(164 if dsp else 183)
            assert set(e.needed)<=({'libc.so','libgcc.so'}if dsp else names|SYSTEM),name
            if name!=WORKER:assert e.soname==[name],name
            if dsp:assert e.flags&255==0x79
            else:
                minimum=4096 if name=='libm510-hexagon.so' else 16384
                assert all(s['align']>=minimum and(s['address']-s['offset'])%minimum==0 for s in e.segments if s['type']==1),name
                for needed in e.needed:
                    if needed in SYSTEM and needed not in platform:
                        f=BIN.parent/'sysroot/usr/lib/aarch64-linux-android/30'/needed
                        check_source(f);platform[needed]=Elf(f)
        for name,e in libs.items():
            if name==DSP:continue
            reachable=set();pending=[name]
            while pending:
                x=pending.pop()
                if x in reachable:continue
                reachable.add(x);item=libs.get(x)or platform.get(x);assert item is not None,x
                pending.extend(n for n in item.needed if n in libs or n in platform)
            exports={s['name']for x in reachable for s in(libs.get(x)or platform[x]).exports}
            missing=sorted(s['name']for s in e.undefined if s['binding']==1 and s['name']not in exports)
            resolution.append({'member':name,'dependency_closure':sorted(reachable),'strong_imports':sum(s['binding']==1 for s in e.undefined),'missing':missing})
            assert not missing,(name,missing)
        old=Elf(O/'original-lib'/COMMON);new=libs[COMMON]
        assert old.needed==new.needed and old.soname==new.soname
        assert {s['name']for s in old.exports}<={s['name']for s in new.exports}
        oldworker=Elf(O/'original-lib'/WORKER);newworker=libs[WORKER]
        assert oldworker.needed==newworker.needed and newworker.kind==3 and newworker.entry>0
        assert new.pointer_string('LLAMA_COMMIT').get('value')=='b43cab0818e76515766c2df6ecce8fad8624301a'
        assert report['runtime_dependencies']['sha256'].encode() in newworker.data
        for row in runtime['libraries']:assert row['sha256'].encode()in newworker.data
        abi={'schema':'hepta.mobi0510.targeted-native-abi.v1','passed':True,
             'members':[e.metadata(False)for e in libs.values()],'resolution':resolution,
             'original_public_symbols_retained':True,'worker_dependency_order_preserved':True,
             'platform_stubs':[pin(e.path)for e in platform.values()],'hardware_execution_verified':False}
        report['abi']=put(O/'ABI.json',canonical(abi))
        changes=[]
        for name in [COMMON,WORKER]:
            before=pin(O/'original-lib'/name);after=pin(O/'lib'/name);assert before['sha256']!=after['sha256']
            changes.append({'apk_member':'lib/arm64-v8a/'+name,'before':before,'after':after})
        assert len(original_apk)-len(changes)==69
        for row in members:
            if row['name']not in(COMMON,WORKER):
                cur=pin(O/'lib'/row['name']);assert(cur['bytes'],cur['sha256'])==(row['original']['bytes'],row['original']['sha256'])
        for ref in inputs+list(source_refs.values()):same(ref)
        report['source_closure']=put(O/'CONSUMED-INPUTS.json',canonical({'files':sorted(source_refs.values(),key=lambda r:r['path'])}))
        report.update(passed=True,inputs=inputs,objects=len(objects),rebuilt_members=changes,
                      preserved_mobi_members=9,preserved_apk_native_members=69,total_apk_native_members=71,
                      mini5_all_eleven_unchanged=True,source_inputs_unchanged=True,
                      original_build_info_retained=True,model_pins_header_unchanged=check_source(N/'hepta-source/native/runtime-candidates/mobi0510/model-pins.h'))
    except Exception as e:
        report.update(error=repr(e),traceback=traceback.format_exc(),inputs=inputs)
    report['commands'].sort(key=lambda r:r['label'])
    report['finished_unix_ns']=time.time_ns();result=put(O/'RESULT.json',canonical(report))
    print(json.dumps({'passed':report['passed'],'result':result,'error':report.get('error'),'rebuilt_members':report.get('rebuilt_members')},sort_keys=True))
    return 0 if report['passed']else 1

if __name__=='__main__':sys.exit(main())
