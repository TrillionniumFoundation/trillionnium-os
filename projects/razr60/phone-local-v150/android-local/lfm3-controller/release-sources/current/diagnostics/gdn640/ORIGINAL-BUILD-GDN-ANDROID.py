#!/usr/bin/python3
"""Two isolated ARM64 diagnostic workers using the six original native steps.
No phone, signing, installation, model execution or network operation.
"""
import argparse, hashlib, importlib.util, json, os, pathlib, re, stat, struct, subprocess, sys, time, traceback
P=pathlib.Path
HOST_PREFIX='/home/qq/hepta-razr-568758292343/npu-numerical-gate-review-r1'
SOURCE_ROOT=P(HOST_PREFIX)/'gdn-diagnostic-candidate-r1'
OUTPUT_ROOT=P(HOST_PREFIX)/'gdn-diagnostic-android-r1'
PARENT_SHA='5e158a16b040c8a48494f4d843b53806a095a9984d016dcf711e20140817e19c'
PARENT_BINARY='d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3'
def need(ok,message):
    if not ok:raise RuntimeError(message)
def pin(path,b=None):
    path=P(path);b=path.read_bytes() if b is None else b
    return dict(path=str(path),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def fixed(q):
    p=P(q['path']);need(p.is_absolute() and p.resolve()==p,'canonical fixed path')
    s=p.lstat();need(stat.S_ISREG(s.st_mode) and s.st_nlink==1,'single regular input')
    fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW)
    try:
        fs=os.fstat(fd);need((s.st_dev,s.st_ino)==(fs.st_dev,fs.st_ino),'input inode changed');parts=[]
        while True:
            data=os.read(fd,1024*1024)
            if not data:break
            parts.append(data)
        a=os.fstat(fd)
    finally:os.close(fd)
    b=b''.join(parts);need((fs.st_dev,fs.st_ino,fs.st_size,fs.st_mtime_ns,fs.st_ctime_ns)==(a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns),'stable input')
    need(pin(p,b)==q,'input pin mismatch: '+str(p));return b
def save(path,value):
    b=value if isinstance(value,bytes) else (json.dumps(value,ensure_ascii=False,indent=2)+'\n').encode()
    with P(path).open('xb') as f:f.write(b);f.flush();os.fsync(f.fileno())
    return pin(path,b)
def derive(parent,select,source,generated,out):
    old_source=parent['source_root'];old_out=str(P(parent['binary']['path']).parents[1]);old_gen=str(P(parent['generated_worker']['path']).parent)
    deps={str(P(x['path']).parent) for x in parent['vendor_dependencies']};need(len(deps)==1,'one original dependency directory');dep=next(iter(deps));steps=[]
    for original in parent['steps']:
        argv=[]
        for token in original['argv']:
            if dep not in token:token=token.replace(old_source,str(source)).replace(old_gen,str(generated)).replace(old_out,str(out))
            argv.append(token)
        if original['label']=='compile-text':argv.insert(argv.index('-DHEPTA_SDK_EXCEPTION_BOUNDARY=1')+1,'-DHEPTA_PREFILL_GDN_SELECT='+str(select))
        steps.append(dict(label=original['label'],argv=argv))
    need([x['label'] for x in steps]==['compile-boundary','compile-text','link-text','elf','strip','payload-elf'],'original six steps')
    return steps
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--inputs',required=True);ap.add_argument('--inputs-sha256',required=True);a=ap.parse_args()
    ip=P(a.inputs);need(ip==SOURCE_ROOT/'ARM64-INPUTS.json','fixed input namespace')
    initial=ip.read_bytes();iq=pin(ip,initial);need(iq['sha256']==a.inputs_sha256,'input SHA');v=json.loads(fixed(iq))
    need(v['schema']=='hepta.gdn-diagnostic.android-inputs.v1' and v['output']==str(OUTPUT_ROOT),'fixed schema and output')
    need(v['builder']['path']==str(SOURCE_ROOT/'BUILD_GDN_ANDROID.py') and P(__file__).resolve()==P(v['builder']['path']),'fixed builder');fixed(v['builder'])
    parent=json.loads(fixed(v['parent_build']));need(v['parent_build']['sha256']==PARENT_SHA,'original build SHA')
    need(parent['passed'] is True and parent['phone_operations']==0 and parent['model_executions']==0 and parent['binary']['sha256']==PARENT_BINARY,'original build identity');fixed(parent['binary'])
    need(len(parent['source_manifest'])==40,'original forty sources');boundary=json.loads(fixed(v['source_boundary']))
    need(boundary['parent_manifest']==parent['source_manifest'],'same parent sources')
    need(len(boundary['candidate_manifest'])==41 and boundary['modified']==['native/probe-worker.c'] and boundary['added']==['native/prefill-gdn-triage.h'],'narrow source boundary')
    origins={}
    for name,q in v['candidate_sources'].items():
        need(name in boundary['candidate_manifest'] and q['path']==str(SOURCE_ROOT/'source'/name),'fixed candidate member')
        b=fixed(q);need({k:q[k] for k in ('bytes','sha256')}==boundary['candidate_manifest'][name],'source manifest');origins[name]=b
    need(set(origins)==set(boundary['candidate_manifest']),'closed source set')
    for name,q in parent['source_manifest'].items():
        old=fixed(dict(path=str(P(parent['source_root'])/name),**q))
        if name=='native/probe-worker.c':
            inverse=origins[name].decode()
            for h in boundary['hunks']:
                need(inverse.count(h['after'])==1,'one exact hunk');inverse=inverse.replace(h['after'],h['before'])
            need(inverse.encode()==old,'whole wrapper inverse')
        else:need(origins[name]==old,'unchanged original source')
    for q in parent['original_tools'].values():fixed(q)
    for q in parent['vendor_dependencies']:fixed(q)
    need(v['expected_needed']==parent['needed'] and parent['runpath']=='$ORIGIN','original dynamic ABI')
    source=OUTPUT_ROOT/'source';generated=OUTPUT_ROOT/'generated'
    for select in (2,1):need(v['variants'][str(select)]['steps']==derive(parent,select,source,generated,OUTPUT_ROOT/('build-gdn'+str(select))),'original argv projection')
    need(not OUTPUT_ROOT.exists() and not OUTPUT_ROOT.is_symlink(),'fresh output; never retry an existing namespace')
    OUTPUT_ROOT.mkdir(parents=False);source.mkdir();generated.mkdir()
    save(OUTPUT_ROOT/'CLAIM.json',dict(schema='hepta.gdn-diagnostic.android-once.v1',inputs=iq,output=str(OUTPUT_ROOT),variants=[2,1],phone_operations=0,signing_operations=0,model_executions=0))
    result=dict(schema='hepta.gdn-diagnostic.android-build.v1',passed=False,inputs=iq,builder=v['builder'],parent_build=v['parent_build'],parent_binary=parent['binary'],source_manifest=boundary['candidate_manifest'],source_origins=v['candidate_sources'],variants={},phone_operations=0,model_executions=0,signing_operations=0,installed=False,numerical_equivalence_proven=False,model_or_sdk_or_vendor_upgrade=False)
    env=dict(os.environ)
    for k in ('PYTHONPATH','LD_PRELOAD','LD_LIBRARY_PATH','CC','CFLAGS','CXXFLAGS','LDFLAGS'):env.pop(k,None)
    env.update(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TZ='UTC',PYTHONDONTWRITEBYTECODE='1')
    try:
        for name,b in origins.items():
            dest=source/name;dest.parent.mkdir(parents=True,exist_ok=True);save(dest,b)
        sys.path.insert(0,str(source/'native'));sys.dont_write_bytecode=True
        spec=importlib.util.spec_from_file_location('gdn_diagnostic_exact_generator',source/'native/generate_adapter.py');module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);module.generate(source,generated)
        gen=pin(generated/'worker-appuid.c');need({k:gen[k] for k in ('bytes','sha256')}=={k:parent['generated_worker'][k] for k in ('bytes','sha256')},'generated worker unchanged');result['generated_worker']=gen
        for select in (2,1):
            out=OUTPUT_ROOT/('build-gdn'+str(select));out.mkdir();(out/'payload').mkdir()
            variant=dict(gdn_select=select,passed=False,steps=[],sdk_controls_unchanged=dict(mm_select=2,mm_fwht=0,fa_select=2),hardware_execution_proven=False);result['variants'][str(select)]=variant
            for step in v['variants'][str(select)]['steps']:
                label=step['label'];argv=step['argv'];tool='clang' if label.startswith('compile-') or label=='link-text' else 'strip' if label=='strip' else 'readelf'
                need(pin(P(argv[0]).resolve())==parent['original_tools'][tool],'same native tool')
                if label=='strip':save(out/'payload/libhepta_local_runner.so',(out/'libhepta_local_runner.so').read_bytes())
                started=time.monotonic();rc=None;stdout=b'';stderr=b''
                try:
                    cp=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,env=env,cwd=out,timeout=300);rc=cp.returncode;stdout=cp.stdout;stderr=cp.stderr
                except subprocess.TimeoutExpired as e:stdout=e.stdout or b'';stderr=e.stderr or b''
                variant['steps'].append(dict(label=label,argv=argv,exit_code=rc,timed_out=rc is None,elapsed_seconds=time.monotonic()-started,stdout=save(out/(label+'.stdout'),stdout),stderr=save(out/(label+'.stderr'),stderr)))
                need(rc==0,label+' failed or unknown; no retry')
            binary=out/'payload/libhepta_local_runner.so';raw_binary=binary.read_bytes()
            need(raw_binary[:6]==b'\x7fELF\x02\x01' and struct.unpack_from('<HH',raw_binary,16)==(3,183),'Android AArch64 PIE')
            dyn=(out/'payload-elf.stdout').read_text()
            needed=re.findall(r'(?m)^\s*0x[0-9a-fA-F]+\s+NEEDED\s+Shared library: \[([^\]]+)\]\s*$',dyn)
            runpath=re.findall(r'(?m)^\s*0x[0-9a-fA-F]+\s+(?:RUNPATH|RPATH)\s+Library (?:runpath|rpath): \[([^\]]+)\]\s*$',dyn)
            need(needed==parent['needed'] and runpath==['$ORIGIN'],'unchanged dynamic ABI')
            variant.update(binary=pin(binary),unstripped_binary=pin(out/'libhepta_local_runner.so'),needed=needed,runpath='$ORIGIN',passed=True)
            need(variant['binary']['sha256']!=PARENT_BINARY,'new diagnostic payload')
        need(result['variants']['1']['binary']['sha256']!=result['variants']['2']['binary']['sha256'],'two explicit binary choices')
        for q in parent['original_tools'].values():fixed(q)
        for q in parent['vendor_dependencies']:fixed(q)
        for q in v['candidate_sources'].values():fixed(q)
        for name,q in boundary['candidate_manifest'].items():fixed(dict(path=str(source/name),**q))
        fixed(v['parent_build']);fixed(v['source_boundary']);fixed(v['builder']);fixed(iq)
        result['source_manifest_ref']=save(OUTPUT_ROOT/'NATIVE-SOURCE-MANIFEST.json',boundary['candidate_manifest']);result['passed']=True
    except BaseException as e:
        result['error']=type(e).__name__+': '+str(e);save(OUTPUT_ROOT/'BUILD-ERROR.txt',traceback.format_exc().encode())
    rp=save(OUTPUT_ROOT/'RESULT.json',result);print(json.dumps(dict(passed=result['passed'],result=rp,binaries={k:x.get('binary') for k,x in result['variants'].items()},phone_operations=0,model_executions=0,error=result.get('error'))),flush=True)
    return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
