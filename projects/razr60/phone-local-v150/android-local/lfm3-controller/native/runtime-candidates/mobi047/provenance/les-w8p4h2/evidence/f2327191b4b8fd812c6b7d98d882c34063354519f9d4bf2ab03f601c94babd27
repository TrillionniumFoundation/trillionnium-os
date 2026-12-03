#!/usr/bin/env python3
"""Build the isolated ubatch128/cache0 worker; never run an Android binary."""
import concurrent.futures,hashlib,json,os,re,shutil,stat,subprocess,sys,time
from pathlib import Path

M=Path('/Users/qianqi/hepta-razr-root1876-20261129')
CURRENT=M/'source106-integrated-20261202-r1'
OUT=M/'mobi107-memory-native-369b-r1'
REL='native/runtime-candidates/mobi047/'
MANIFEST_SHA='2213e536b21f6ed1ad6dd2526de2c63f3eccdd1a80681a7df899f2483060b16b'
PARENT_SHA='30cb9c68186b0cf554a19d2cba21c4c25bd36e1bb793658b62696b182086c9f5'
RUNTIME_SHA='928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856'
PARAMS={'bank':256,'batch':512,'ubatch':128,'context':8192,'checkpoints':0,
 'decode_window':8,'trained_top_k':8,'prompt_cache_ram_mib':0,
 'startup_reserve_bytes':5368709120,'runtime_reserve_bytes':1610612736}

def need(ok,why):
    if not ok:raise ValueError(why)
def sha(b):return hashlib.sha256(b).hexdigest()
def read(p,row=None):
    p=Path(p);a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1,'regular unique file: '+str(p))
    b=p.read_bytes();z=p.lstat()
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==
         (z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'stable input: '+str(p))
    if row:need(len(b)==row['bytes'] and sha(b)==row['sha256'],'exact input: '+str(p))
    return b
def pin(p):
    b=read(p);return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def copy(p,q,row=None):
    b=read(p,row);q.parent.mkdir(parents=True,exist_ok=True);q.write_bytes(b);return pin(q)

def main():
    payload=json.loads(sys.stdin.read());OUT.mkdir(parents=True,exist_ok=False)
    for d in ('source','lib','objects','generated','logs','tmp','host-native'):(OUT/d).mkdir()
    os.environ['TMPDIR']=str(OUT/'tmp')
    (OUT/'INPUT.json').write_text(json.dumps(payload,ensure_ascii=False,indent=2)+'\n')
    records=[];report={'schema':'hepta.mobi047.ubatch128.cache0.native-build.v1','passed':False,
        'phone_operations':0,'model_or_accelerator_execution':False,'started_unix':time.time(),
        'params':PARAMS,'records':records,'original_source_manifest_sha256':MANIFEST_SHA}
    def run(name,argv,timeout=240):
        started=time.monotonic();p=subprocess.run(list(map(str,argv)),capture_output=True,timeout=timeout)
        so=OUT/'logs'/(name+'.stdout');se=OUT/'logs'/(name+'.stderr');so.write_bytes(p.stdout);se.write_bytes(p.stderr)
        records.append({'name':name,'argv':list(map(str,argv)),'exit_code':p.returncode,
            'elapsed_seconds':time.monotonic()-started,'stdout':pin(so),'stderr':pin(se)})
        if p.returncode:raise RuntimeError(name+' failed: '+p.stderr.decode('utf-8','replace')[-6000:])
        return p.stdout.decode('utf-8')
    try:
        need(payload['source_manifest']['sha256']==MANIFEST_SHA and payload['params']==PARAMS,'fixed106/params')
        proof=payload['source_derivation'];need(proof['source_manifest']['sha256']==MANIFEST_SHA and proof['passed'] is True,'whole inverse proof')
        parent_path=CURRENT/(REL+'provenance/prefill512/ANDROID-BUILD-RESULT.json')
        parent_raw=read(parent_path,{'bytes':63201,'sha256':PARENT_SHA});parent=json.loads(parent_raw)
        need(parent['passed'] is True and parent['runtime_manifest_sha256']==RUNTIME_SHA,'original native build')
        parent_inputs=parent['source_inputs'];need(len(parent_inputs)==59,'whole upstream8TU source closure')
        for row in parent_inputs:read(row['path'],row)
        original_current=[];selected={r['path']:r for r in payload['selected_current_inputs']}
        need(len(selected)==12,'all12 actual current native C/C++/headers')
        for rel,row in selected.items():
            original_current.append(pin(CURRENT/rel));copy(CURRENT/rel,OUT/'source'/rel,row)
        changed={REL+n for n in ('controller-runtime.cpp','mobi-worker.cpp','worker-protocol.h')}
        need(set(payload['native_sources'])==changed,'exact3 native overlays')
        mappings=[]
        for rel in sorted(changed):
            hits=[r for r in proof['changes'] if r['relative']==rel];need(len(hits)==1,'unique reviewed source')
            row=hits[0];raw=payload['native_sources'][rel].encode()
            need(len(raw)==row['after']['bytes'] and sha(raw)==row['after']['sha256'],'candidate input')
            back=raw.decode()
            for e in reversed(row['splices']):
                need(back.count(e['after'])==1,'unique inverse');back=back.replace(e['after'],e['before'],1)
            need(back.encode()==read(CURRENT/rel,selected[rel]),'whole inverse exact current106')
            (OUT/'source'/rel).write_bytes(raw)
            mappings.append({'relative':rel,'current106':selected[rel],'compiler_input':pin(OUT/'source'/rel),
                'whole_inverse_equal':True,'splices':row['splices']})
        report['source_mapping']=mappings
        commands={r['name']:r for r in parent['records']};old_worker=commands['hepta-mobi-worker']['argv']
        old_native=Path(old_worker[old_worker.index('-c')+1]).parent
        old_out=Path(parent['worker']['path']).parent.parent
        bridge=commands['compile-existing-generation-bridge']['argv']
        old_bridge=Path(bridge[bridge.index('-c')+1]).parent
        new_native=OUT/'source'/REL;new_bridge=OUT/'source/native/vlm-worker/native'
        manifest=read(old_out/'runtime-dependencies.json',{'bytes':1464,'sha256':RUNTIME_SHA})
        runtime=json.loads(manifest);need(len(runtime['libraries'])==10,'exact10 dependencies')
        (OUT/'runtime-dependencies.json').write_bytes(manifest)
        original_libs=[]
        for row in runtime['libraries']:
            p=old_out/'lib'/row['name'];original_libs.append(pin(p));copy(p,OUT/'lib'/row['name'],row)
        copy(old_out/'generated/runtime-pins.h',OUT/'generated/runtime-pins.h')
        report['runtime_manifest']=pin(OUT/'runtime-dependencies.json')
        # Both files are actual compiler dependencies, not a documentary substitute.
        upstream=Path('/Users/qianqi/hepta-model-runtime-20261127-model-r1/mobi047-source')
        cache_sources=[]
        for rel,digest in [('common/common.h','4f826ddb722af1e91266b64a5c415739007926337f5203dd125202ec6e81662b'),
                           ('tools/server/server-context.cpp','55d405818d666faa21f1129e567c80305733ba7b4d6c7a12f13f09b24b19dceb')]:
            p=upstream/rel;need(sha(read(p))==digest,'exact upstream cache semantics');cache_sources.append(pin(p))
        need('int32_t cache_ram_mib' in read(upstream/'common/common.h').decode() and
             'if (params_base.cache_ram_mib != 0)' in read(upstream/'tools/server/server-context.cpp').decode(),
             'zero disables pinned global cache')
        report['upstream_cache_semantics_inputs']=cache_sources
        compiler=Path(old_worker[0]);compiler_version=run('compiler-version',[compiler,'--version'])
        need(compiler_version==parent['compiler_version'],'same actual NDK compiler')
        report['compiler_version']=compiler_version
        tool_inputs=[]
        for name in (compiler.name,'aarch64-linux-android30-clang','clang','ld.lld','llvm-strip','llvm-readelf'):
            p=compiler.parent/name
            # Tool aliases may be symlinks; record and pin their resolved regular target explicitly.
            target=p.resolve(strict=True);tool_inputs.append({'invoked_path':str(p),'resolved':pin(target)})
        report['toolchain']=tool_inputs
        def mapped(argv):
            return [x.replace(str(old_native),str(new_native)).replace(str(old_bridge),str(new_bridge)).replace(str(old_out),str(OUT)) for x in argv]
        names=['server-server-'+n for n in ('chat','task','queue','common','context')]
        names+=['hepta-controller-runtime','hepta-mobi-worker','compile-existing-generation-bridge']
        source_before={str(p):pin(p) for p in (OUT/'source').rglob('*') if p.is_file()}
        def compile_one(name):
            row=commands[name];need(row['returncode']==0,'original command succeeded')
            return run(name,mapped(row['argv']))
        with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:list(pool.map(compile_one,names))
        for name in ('link-app-uid-worker','strip-app-uid-worker'):run(name,mapped(commands[name]['argv']))
        readelf=compiler.parent/'llvm-readelf';members=[];old_members={x['name']:x for x in parent['members']}
        for p in sorted((OUT/'lib').glob('*.so')):
            text=run('elf-'+p.stem,[readelf,'-h','-l','-d',p]);needed=re.findall(r'Shared library: \[([^\]]+)\]',text)
            need(needed==old_members[p.name]['needed'],'unchanged closed ABI: '+p.name)
            if p.name=='libm047-htp-v79.so':need('Qualcomm Hexagon' in text and re.search(r'Flags:\s+0x79',text),'actualDSP79')
            else:need('AArch64' in text,'actual Android ELF')
            if p.name!='libhepta_mobi047_runner.so':
                r=old_members[p.name];need(p.stat().st_size==r['bytes'] and sha(read(p))==r['sha256'],'byteeq dependency')
            members.append({'name':p.name,**pin(p),'needed':needed})
        need(len(members)==11,'closed11 native runtime')
        # Every actual dependency discovered by the compiler is sealed. Upstream
        # includes are additionally anchored to the unmodified parent closure.
        actual_inputs={str(Path(__file__).resolve()),str(OUT/'INPUT.json'),str(parent_path)}
        for p in (OUT/'objects').glob('*.d'):
            raw=read(p).decode().replace('\\\n',' ').split(':',1)[1]
            for value in raw.split():
                q=Path(value);need(q.is_file(),'actual dependency missing: '+value);actual_inputs.add(str(q.resolve()))
        report['actual_compiler_inputs']=[pin(Path(p)) for p in sorted(actual_inputs)]
        for row in parent_inputs:read(row['path'],row)
        for rel,row in selected.items():read(CURRENT/rel,row)
        need(source_before=={str(p):pin(p) for p in (OUT/'source').rglob('*') if p.is_file()},'new source unchanged')
        for row in original_libs:read(row['path'],row)
        report.update({'passed':True,'parent_build':pin(parent_path),'parent_upstream_inputs_verified':len(parent_inputs),
            'current106_native_inputs':original_current,'current106_source_unchanged':True,
            'runtime_dependencies_unchanged':10,'members':members,'worker':pin(OUT/'lib/libhepta_mobi047_runner.so'),
            'compiled_translation_units':8,'phone_memory_savings_measured':False,
            'model_bundle_unchanged':True,'cpu_fallback_added':False,'historical_worker_used_as_new':False})
    except Exception as e:report['error']=type(e).__name__+': '+str(e)
    finally:
        report['finished_unix']=time.time();p=OUT/'ANDROID-BUILD-RESULT.json';p.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
        print(json.dumps({'passed':report['passed'],'result':pin(p),'worker':report.get('worker'),'error':report.get('error')}))
    return 0 if report['passed'] else 1
if __name__=='__main__':sys.exit(main())
