#!/usr/bin/env python3
"""Current complete Java/resource rebuild; retained native libraries, no phone or network."""
import argparse,copy,hashlib,importlib.util,json,os,re,stat,subprocess,sys,time,traceback,zipfile
from pathlib import Path
def need(ok, reason):
    if not ok:
        raise RuntimeError(reason)

def digest(raw):
    return hashlib.sha256(raw).hexdigest()

def raw_file(path):
    path = Path(path)
    need(path.is_absolute() and path.resolve() == path, 'absolute nonsymlink file required')
    before = path.lstat()
    need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1, 'regular single-link file required')
    raw = path.read_bytes()
    after = path.lstat()
    need(all((getattr(before, k) == getattr(after, k) for k in ('st_dev', 'st_ino', 'st_size', 'st_mtime_ns', 'st_ctime_ns'))) and len(raw) == after.st_size, 'input changed while reading')
    return raw

def reference(path):
    raw = raw_file(path)
    return dict(path=str(path), bytes=len(raw), sha256=digest(raw))

def checked(path, expected):
    raw = raw_file(path)
    need((len(raw), digest(raw)) == tuple(expected), 'pinned input differs: ' + str(path))
    return raw

def write_new(path, payload):
    """Write a new file once, fsync it and retain any interrupted evidence."""
    path = Path(path)
    with path.open('xb') as out:
        out.write(payload)
        out.flush()
        os.fsync(out.fileno())
    need(raw_file(path) == payload, 'new file read-back differs')
    dfd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(dfd)
    finally:
        os.close(dfd)
    return reference(path)

def put(path, value):
    """Publish one create-only JSON receipt; no cleanup or success-marker file."""
    payload = (json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True) + "\n").encode()
    return write_new(path, payload)

def source_map(root):
    result = {}
    for path in sorted(root.rglob('*')):
        need(not path.is_symlink(), 'source symlink is forbidden')
        if path.is_file():
            result[path.relative_to(root).as_posix()] = digest(raw_file(path))
        else:
            need(path.is_dir(), 'special source object is forbidden')
    return result

def signature_member(name):
    upper = name.upper()
    return upper == 'META-INF/MANIFEST.MF' or (upper.startswith('META-INF/') and (upper.endswith(('.SF', '.RSA', '.DSA', '.EC')) or upper.split('/')[-1].startswith('SIG-')))

def zip_map(path):
    result = {}
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            need(info.filename not in result and (not info.is_dir()), 'duplicate/directory archive member')
            raw = archive.read(info)
            result[info.filename] = dict(bytes=len(raw), sha256=digest(raw))
    return result

def relative(root,name):
    p=Path(name)
    need(not p.is_absolute() and '..' not in p.parts and p.as_posix()==name,'unsafe relative name')
    return root/p

def inputs(root,lock):
    need(lock['version_code']==255 and lock['version_name']=='0.255.0-geniex013-bg-actions','current version identity differs')
    need(len(lock['source_files'])==1529 and lock['java_sources']==391 and lock['java_classes']==1781,'current source/class census differs')
    need(lock['historical_builder_dependencies']==[],'historical builders are not current inputs')
    need(source_map(root/'source')==lock['source_files'],'complete current source differs')
    need(json.loads(raw_file(root/'SOURCE-MANIFEST.json'))==lock['source_files'],'independent source manifest differs')
    for name,pin in lock['retained_files'].items(): checked(relative(root,name),(pin['bytes'],pin['sha256']))
    for pin in lock['external_tools'].values(): checked(Path(pin['path']),(pin['bytes'],pin['sha256']))
    p=lock['runtime_module_image']; checked(Path(p['path']),(p['bytes'],p['sha256']))
    need(len(lock['compiler_dependencies'])==8,'eight compiler dependencies required')
    return [relative(root,n) for n in lock['compiler_dependencies']],{n:Path(p['path']) for n,p in lock['external_tools'].items()}

def compile_current(root,out,lock,deps,tools,report):
    source=root/'source'; donor=root/'payload.apk'; expected_jar=root/'compiled-app.jar'
    env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp'))
    def run(label,command):
        command=list(map(str,command)); p=subprocess.run(command,env=env,stdin=subprocess.DEVNULL,capture_output=True,timeout=300)
        write_new(out/(label+'.stdout'),p.stdout); write_new(out/(label+'.stderr'),p.stderr)
        report['steps'].append(dict(label=label,argv=command,exit_code=p.returncode)); need(p.returncode==0,'build failed: '+label)
        return p.stdout
    classes=out/'classes'; classes.mkdir(); sources=sorted((source/'src').rglob('*.java'))
    need(len(sources)==lock['java_sources'],'Java source count differs')
    run('javac',[tools['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',classes,*sources])
    jar=out/'compiled-app.jar'
    with zipfile.ZipFile(jar,'x',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for p in sorted(classes.rglob('*.class')):
            i=zipfile.ZipInfo(p.relative_to(classes).as_posix(),(1980,1,1,0,0,0)); i.external_attr=33188<<16
            z.writestr(i,p.read_bytes(),compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
    need(raw_file(jar)==raw_file(expected_jar),'complete Java JAR is not byte-identical')
    need(len(zip_map(jar))==lock['java_classes'],'complete class count differs')
    spec=importlib.util.spec_from_file_location('current_build_identity',source/'tools/build_identity.py')
    identity=importlib.util.module_from_spec(spec); spec.loader.exec_module(identity)
    asset=(json.dumps(dict(schema='hepta.actual-build-inputs.v1',version_code=lock['version_code'],source_inputs=identity.source_inputs(source),build_configuration=identity.build_configuration(source,'diagnostic')),ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
    android=next(p for p in deps if p.name=='android.jar'); dex=out/'app-dex'; dex.mkdir()
    command=[tools['java'],'-Xmx768m','-cp',tools['d8'],'com.android.tools.r8.D8','--release','--min-api','30','--lib',android,'--output',dex]
    for p in deps:
        if p.name not in ('android.jar','json-20240303.jar'): command+=['--classpath',p]
    run('d8',command+[jar]); need(sorted(p.name for p in dex.iterdir())==['classes.dex'],'one application DEX required')
    run('aapt-compile',[tools['aapt2'],'compile','--dir',source/'res','-o',out/'resources.zip'])
    run('aapt-link',[tools['aapt2'],'link','-I',android,'--manifest',source/'AndroidManifest.xml','-o',out/'resources.apk','--debug-mode',out/'resources.zip'])
    resources=zip_map(out/'resources.apk'); payload=zip_map(donor)
    need(len(payload)==lock['payload_members']==68,'complete APK payload census differs')
    native={n:p for n,p in payload.items() if n.startswith('lib/')}
    need(len(native)==44 and native==lock['native_payload_inventory'],'44 retained native payload pins differ')
    need(payload.get('classes2.dex')==lock['secondary_dex'],'retained secondary DEX differs')
    names={n for n in payload if n in ('AndroidManifest.xml','resources.arsc') or n.startswith('res/')}
    need(set(resources)==names and all(resources[n]==payload[n] for n in names),'current resource bytes differ')
    overrides={'classes.dex':raw_file(dex/'classes.dex'),'assets/hepta-build-identity.json':asset}
    unaligned=out/'current-unaligned.apk'
    with zipfile.ZipFile(donor) as src,zipfile.ZipFile(out/'resources.apk') as res,zipfile.ZipFile(unaligned,'x',zipfile.ZIP_DEFLATED) as dst:
        need(not any(signature_member(n) for n in src.namelist()),'unsigned current donor required')
        for i in src.infolist(): dst.writestr(copy.copy(i),overrides[i.filename] if i.filename in overrides else res.read(i.filename) if i.filename in resources else src.read(i))
    need(zip_map(unaligned)==payload,'complete rebuilt APK payload differs')
    apk=out/'current-unsigned.apk'; run('zipalign',[tools['zipalign'],'-p','4',unaligned,apk]); run('alignment',[tools['zipalign'],'-c','-p','4',apk])
    need(zip_map(apk)==payload,'aligned payload differs')
    need(raw_file(apk)==raw_file(donor),'whole unsigned APK is not byte-identical')
    permissions=run('permissions',[tools['aapt2'],'dump','permissions',apk]).decode(); need('android.permission.INTERNET' not in permissions,'external networking permission present')
    badging=run('badging',[tools['aapt2'],'dump','badging',apk]).decode()
    need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badging)==[('org.trillionnium.hepta.local',str(lock['version_code']),lock['version_name'])],'actual package identity differs')
    inputs(root,lock)
    report.update(passed=True,compiled_app=reference(jar),unsigned_apk=reference(apk),source_manifest=reference(root/'SOURCE-MANIFEST.json'),version_code=lock['version_code'],version_name=lock['version_name'],source_members=len(lock['source_files']),java_sources=len(sources),java_classes=lock['java_classes'],whole_java_sources_compiled=len(sources),all_classes_byte_identical=True,whole_compiled_jar_byte_identical=True,all_apk_payload_members_byte_identical=True,whole_unsigned_apk_byte_identical=True,payload_members=len(payload),native_members_retained=len(native),classes2_dex_retained=True,no_internet_permission=True)


def main():
    p=argparse.ArgumentParser(description=__doc__); p.add_argument('--lock-sha256',required=True); p.add_argument('--output',type=Path,required=True); p.add_argument('--inside',action='store_true'); a=p.parse_args()
    need(sys.flags.isolated==1 and sys.dont_write_bytecode and not sys.flags.optimize,'python3 -I -B required')
    here=Path(__file__).resolve(); root=here.parent; out=a.output
    lockraw=raw_file(root/'CLOSURE.json'); need(digest(lockraw)==a.lock_sha256,'closure lock differs'); lock=json.loads(lockraw)
    need(lock['schema']=='hepta.current-product-closure.v1' and out.parent==root and out.resolve()==out and re.fullmatch('rebuild-[a-z0-9-]+',out.name) and not out.exists(),'fresh direct rebuild output required')
    deps,tools=inputs(root,lock)
    if not a.inside:
        toolroot=Path(lock['toolchain_root']); env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',HEPTA_CURRENT_PARENT_NETNS=os.readlink('/proc/self/ns/net'))
        cmd=[str(tools['bwrap']),'--die-with-parent','--unshare-net','--ro-bind','/','/','--tmpfs','/home/qq','--tmpfs','/tmp','--dir',str(toolroot.parent),'--ro-bind',str(toolroot),str(toolroot),'--bind',str(root),str(root),'--dev','/dev','--proc','/proc','--chdir',str(root),'--','/usr/bin/python3','-I','-B',str(here),'--inside','--lock-sha256',a.lock_sha256,'--output',str(out)]
        return subprocess.call(cmd,env=env)
    parent=os.environ.get('HEPTA_CURRENT_PARENT_NETNS',''); need(parent.startswith('net:[') and parent!=os.readlink('/proc/self/ns/net') and os.stat('/home/qq').st_dev!=os.stat(root).st_dev,'isolated network and home required')
    hidden=lock['historical_roots_hidden']
    need(hidden and all(Path(p).is_absolute() and not Path(p).exists() for p in hidden),'a historical build root is visible')
    out.mkdir(mode=0o700); (out/'tmp').mkdir(); started=time.monotonic()

    report=dict(schema='hepta.current-product-rebuild.v1',passed=False,steps=[],phone_operations=0,model_executions=0,native_rebuilt=False,installed=False,business_verified=False,historical_build_roots_visible=False,historical_roots_checked_hidden=hidden,network_namespace_isolated=True,receipt_publication='create-only-fsync-readback-no-cleanup',closure_sha256=a.lock_sha256,builder=reference(here))
    try: compile_current(root,out,lock,deps,tools,report)
    except BaseException as e: report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
    report['elapsed_seconds']=time.monotonic()-started; put(out/'RESULT.json',report); print(json.dumps(dict(passed=report['passed'],result=reference(out/'RESULT.json'),error=report.get('error')))); return 0 if report['passed'] else 1

if __name__=='__main__': raise SystemExit(main())
