#!/usr/bin/env python3
"""Import the complete exact119 snapshot and compile every application Java source.

This produces a complete application SDK JAR, not DEX or a signed APK. The
separate APK build still requires the complete original OCR runtime package.
"""
from pathlib import Path, PurePosixPath
import hashlib, io, json, os, shlex, stat, struct, subprocess, sys, time, types, zipfile

sys.dont_write_bytecode = True
ROOT = Path('/Users/qianqi/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
SOURCE = ROOT / 'source'
BUILD = ROOT / 'actual119-complete-sdk-classes'
JDK = Path('/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home')
ANDROID = Path('/Users/qianqi/Library/Android/sdk/platforms/android-34/android.jar')
PPOCR = Path('/Users/qianqi/hepta-order-preview119-dependency-copies-e57dd0181fd1-20261203-r1/ppocr6-sync-engine.jar')
TOOLS = [
 dict(path=str(JDK/'bin/java'),bytes=28208,sha256='be6cc6b785dcd1893ce4726bf3cd92590d2d31a987c99e00a83e98c114c3d38f'),
 dict(path=str(JDK/'bin/javac'),bytes=28208,sha256='520a565c285dd7d8e7da4979fc6d2e99abee7a7d534693eeb56155e85f4d1005'),
 dict(path=str(JDK/'lib/modules'),bytes=128036083,sha256='31c766f05f2ba6cdb082bf541ee72335e1761361b2e8999f59dd273ec6362d1b'),
 dict(path=str(JDK/'lib/ct.sym'),bytes=8301486,sha256='6f2beae47b3208c75fbdc8ac409b91646dbb8731373c127d29b0196b76e2a984'),
 dict(path=str(JDK/'lib/server/libjvm.dylib'),bytes=18066272,sha256='5d9d90d9ecb03aaa8c61d70e8a3e5bf1fcb23d5324f35dfd1a491fac20a4899d'),
 dict(path=str(JDK/'release'),bytes=1593,sha256='f5ab87cf4fee29f01ab4b1e2164af015113d567f59acda42088630c1cdf9d732'),
 dict(path=str(ANDROID),bytes=26361808,sha256='6cea1df3efb77103ac3e2beb9bf4718964b0e0869ab16d39d29d5cbae1c147ad'),
 dict(path=str(PPOCR),bytes=91781,sha256='f82c267dc995244445b9050cbc3fec37d714d6784baae8041bb1d2d28ad2727c'),
]
SOURCE_TREE = 'da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
AI = '/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/'
IMPORTS = [
 dict(path=AI+'COMPLETE-SOURCE119.zip',bytes=30727906,sha256='1df675a074c2048929715b046e55a1b3f533a6942352138b1d054d4218dc056a'),
 dict(path=AI+'COMPILER-SOURCE-MANIFEST.json',bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf'),
 dict(path=AI+'SOURCE119-FREEZE.json',bytes=4518,sha256='49f21b7766cc3fa01a9d3b7487d7bb0f013414debb382f53ef4aadced715a7b0'),
 dict(path=AI+'SOURCE-PREPARE-RESULT.json',bytes=1227,sha256='930231a68c77672509e6b9eb8b9c161cbd53accdd0c4391a12f417e31b651cde'),
]

def need(ok, why):
    if not ok: raise RuntimeError(why)

def pin(raw): return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())

def read(path, expected=None):
    path=Path(path); a=path.lstat()
    need(path.resolve()==path and stat.S_ISREG(a.st_mode) and a.st_nlink==1,'canonical one-link file: '+str(path))
    raw=path.read_bytes();b=path.lstat()
    stamp=lambda s:(s.st_dev,s.st_ino,s.st_uid,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(a)==stamp(b) and len(raw)==a.st_size,'complete unchanged input')
    if expected is not None:need(pin(raw)==expected,'exact input bytes: '+str(path))
    return raw

def ref(path): return dict(path=str(path),**pin(read(path)))

def put(path,value):
    raw=value if type(value)is bytes else (json.dumps(value,sort_keys=True,indent=2)+'\n').encode()
    path.parent.mkdir(parents=True,exist_ok=True)
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
    with os.fdopen(fd,'wb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    need(read(path)==raw,'complete create-only readback');return ref(path)

def snapshot(root):
    paths=sorted(root.rglob('*'));need(not any(p.is_symlink()for p in paths),'source no symbolic links')
    return [dict(path=p.relative_to(root).as_posix(),**pin(read(p)))for p in paths if not p.is_dir()]

def main():
    need(sys.argv[1:]==[],'no compile overrides')
    need(not ROOT.exists() and not ROOT.is_symlink(),'new independent wholeSDK119 output')
    os.umask(0o077);ROOT.mkdir(mode=0o700);BUILD.mkdir(mode=0o700)
    report=dict(schema='hepta.actual119.complete-application-sdk.v1',passed=False,candidate_code_version=119,
        phone_operations=0,production_overlays=[],android_ports=[],complete_source_import=False,
        complete_sdk119_built=False,dex_built=False,signed_apk_built=False,installed_on_phone=False,
        business_verified=False,real_page_contract_qualified=False,deployment_ready=False,
        external_ocr_runtime_packaging_verified=False,source_tree_sha256=SOURCE_TREE,stages=[])
    try:
        # One existing strict-key SSH connection streams only these four immutable
        # project artifacts. No remote shell script is accepted from user input.
        remote="""from pathlib import Path
import hashlib,json,os,stat,struct,sys
rows=ROWS
payload=[]
for row in rows:
 p=Path(row['path']);a=p.lstat();b=p.read_bytes();z=p.lstat()
 assert p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
 assert (a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns)
 assert len(b)==row['bytes'] and hashlib.sha256(b).hexdigest()==row['sha256']
 payload.append(b)
header=json.dumps(rows,separators=(',',':')).encode()
sys.stdout.buffer.write(struct.pack('>Q',len(header)));sys.stdout.buffer.write(header)
for b in payload:sys.stdout.buffer.write(b)
sys.stdout.buffer.flush()
""".replace('rows=ROWS','rows='+repr(IMPORTS))
        argv=['/usr/bin/ssh','-o','BatchMode=yes','-o','StrictHostKeyChecking=yes','-o','ConnectTimeout=10',
              'ai395-lan',shlex.join(['/usr/bin/python3','-B','-c',remote])]
        start=time.monotonic();p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=150)
        report['transport']=dict(method='existing_strict_host_key_ssh_alias',alias='ai395-lan',exit_code=p.returncode,
                                 seconds=time.monotonic()-start,stderr=put(BUILD/'import.stderr',p.stderr))
        need(p.returncode==0 and p.stderr==b'','exact read-only source import')
        raw=p.stdout;need(len(raw)>=8,'complete framed import header');n=struct.unpack_from('>Q',raw)[0]
        need(0<n<16384 and json.loads(raw[8:8+n])==IMPORTS,'closed immutable import references')
        cursor=8+n;copied=[]
        for row in IMPORTS:
            body=raw[cursor:cursor+row['bytes']];cursor+=row['bytes']
            need(pin(body)=={k:row[k]for k in('bytes','sha256')},'complete framed source artifact')
            copied.append(put(ROOT/'input'/Path(row['path']).name,body))
        need(cursor==len(raw),'no unframed import bytes')
        manifest=json.loads(read(ROOT/'input/COMPILER-SOURCE-MANIFEST.json'))
        freeze=json.loads(read(ROOT/'input/SOURCE119-FREEZE.json'))
        prep=json.loads(read(ROOT/'input/SOURCE-PREPARE-RESULT.json'))
        need(manifest['tree_sha256']==freeze['tree_sha256']==prep['source_tree_sha256']==SOURCE_TREE
             and freeze['frozen']is True and prep['passed']is True and prep['baseline118_unchanged']is True,
             'complete exact frozen119 preparation')
        SOURCE.mkdir(mode=0o700);members={r['path']:r for r in manifest['files']}
        need(len(members)==len(manifest['files'])==3867 and len(manifest['production_inputs'])==900,'entire119 source inventory')
        with zipfile.ZipFile(ROOT/'input/COMPLETE-SOURCE119.zip')as z:
            need(len(z.namelist())==len(set(z.namelist())) and set(z.namelist())==set(members),'complete closed source archive')
            for name,row in members.items():
                rel=PurePosixPath(name)
                need(name==rel.as_posix() and not rel.is_absolute() and '..'not in rel.parts and '\\'not in name,'canonical source member')
                body=z.read(name);need(pin(body)=={k:row[k]for k in('bytes','sha256')},'full source member identity')
                put(SOURCE/name,body)
        before=snapshot(SOURCE);need(before==manifest['files'],'complete imported119 source readback')
        identity_path=SOURCE/'tools/build_identity.py';identity=types.ModuleType('actual119_original_build_identity')
        identity.__file__=str(identity_path);exec(compile(read(identity_path),str(identity_path),'exec'),identity.__dict__)
        need(identity.source_inputs(SOURCE)==manifest['production_inputs'],'original complete production input algorithm')
        report.update(complete_source_import=True,imported_files=copied,source_manifest=ref(ROOT/'input/COMPILER-SOURCE-MANIFEST.json'),
                      source_freeze=ref(ROOT/'input/SOURCE119-FREEZE.json'),source_before=before,
                      production_inputs=manifest['production_inputs'],source_root=str(SOURCE),toolchain_before=[])
        for row in TOOLS:
            pth=Path(row['path']).resolve(strict=True);actual=ref(pth)
            need({k:actual[k]for k in('bytes','sha256')}=={k:row[k]for k in('bytes','sha256')},'exact real compiler dependency')
            report['toolchain_before'].append(dict(requested_path=row['path'],**actual))
        env=dict(os.environ)
        for key in('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','SOURCE_HEAD_SHA'):
            env.pop(key,None)
        env.update(JAVA_HOME=str(JDK),PATH='/usr/bin:/bin:/usr/sbin:/sbin',PYTHONDONTWRITEBYTECODE='1',TMPDIR=str(BUILD/'tmp'))
        (BUILD/'tmp').mkdir(mode=0o700)
        def run(name,argv,timeout=180):
            print(json.dumps(dict(stage=name,status='starting')),flush=True)
            start=time.monotonic();p=subprocess.run(list(map(str,argv)),cwd=SOURCE,env=env,stdin=subprocess.DEVNULL,capture_output=True,timeout=timeout)
            row=dict(name=name,argv=list(map(str,argv)),exit_code=p.returncode,seconds=time.monotonic()-start,
                     stdout=put(BUILD/(name+'.stdout'),p.stdout),stderr=put(BUILD/(name+'.stderr'),p.stderr))
            report['stages'].append(row);need(p.returncode==0,'actual compiler failure: '+name)
        header_root=SOURCE/'compile-only/window-infos';header_names=['android/view/InputWindowHandle.java','android/window/WindowInfosListener.java']
        need(sorted(p.relative_to(header_root).as_posix()for p in header_root.rglob('*')if p.is_file())==header_names,'exact two original compile-only headers')
        headers=BUILD/'framework-header-classes';headers.mkdir(mode=0o700)
        run('compile-original-framework-headers',[JDK/'bin/javac','-J-Xmx512m','-encoding','UTF-8','--release','8','-proc:none',
                                                '-classpath',ANDROID,'-d',headers,*[header_root/n for n in header_names]])
        header_classes=['android/view/InputWindowHandle.class','android/window/WindowInfosListener$DisplayInfo.class','android/window/WindowInfosListener.class']
        need(sorted(p.relative_to(headers).as_posix()for p in headers.rglob('*')if p.is_file())==header_classes,'closed genuine header classes')
        header_jar=BUILD/'compile-only-window-infos.jar'
        with zipfile.ZipFile(header_jar,'x',compression=zipfile.ZIP_STORED)as z:
            for name in header_classes:
                entry=zipfile.ZipInfo(name,(1980,1,1,0,0,0));entry.external_attr=0o100600<<16;z.writestr(entry,read(headers/name))
        classes=BUILD/'classes';classes.mkdir(mode=0o700);empty=BUILD/'empty-sourcepath';empty.mkdir(mode=0o700)
        sources=sorted((SOURCE/'src').rglob('*.java'))
        expected=sorted(r['path']for r in before if r['path'].startswith('src/')and r['path'].endswith('.java'))
        need([p.relative_to(SOURCE).as_posix()for p in sources]==expected and len(sources)==prep['java_source_files']>0,
             'all complete production Java sources, no subset')
        cp=os.pathsep.join(map(str,(ANDROID,header_jar,PPOCR)))
        run('compile-all-application-java',[JDK/'bin/javac','-J-Xmx2048m','-encoding','UTF-8','--release','8','-proc:none',
             '-sourcepath',empty,'-classpath',cp,'-d',classes,*sources],timeout=240)
        inventory=[]
        for p in sorted(classes.rglob('*.class')):
            body=read(p);name=p.relative_to(classes).as_posix()
            need(body[:4]==b'\xca\xfe\xba\xbe'and struct.unpack_from('>H',body,6)[0]==52 and not name.startswith('android/'),
                 'real Java8 application class without framework definitions')
            inventory.append(dict(path=name,**pin(body),major_version=52))
        need(len(inventory)>=1248,'complete production class inventory')
        jar=BUILD/'actual119-sdk-classes.jar'
        with zipfile.ZipFile(jar,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=9)as z:
            for row in inventory:
                entry=zipfile.ZipInfo(row['path'],(1980,1,1,0,0,0));entry.external_attr=0o100600<<16
                z.writestr(entry,read(classes/row['path']),compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
        with zipfile.ZipFile(jar)as z:
            need(z.namelist()==[r['path']for r in inventory],'complete ordered SDK class inventory')
            for row in inventory:need(pin(z.read(row['path']))=={k:row[k]for k in('bytes','sha256')},'full class bytes retained in SDK JAR')
        after=snapshot(SOURCE);need(after==before and identity.source_inputs(SOURCE)==manifest['production_inputs'],'complete source unchanged through all Java compilation')
        tools_after=[]
        for row in TOOLS:tools_after.append(dict(requested_path=row['path'],**ref(Path(row['path']).resolve(strict=True))))
        need(tools_after==report['toolchain_before'],'real compiler dependencies unchanged')
        inv=put(BUILD/'SDK-CLASS-INVENTORY.json',dict(schema='hepta.actual119.application-class-inventory.v1',
                source_tree_sha256=SOURCE_TREE,application_classes=inventory,java_source_count=len(sources),
                framework_header_classes_not_packaged=header_classes,phone_operations=0))
        report.update(passed=True,complete_sdk119_built=True,production_java_source_count=len(sources),
                      application_class_count=len(inventory),jar=ref(jar),class_inventory=inv,source_after=after,
                      source_unchanged=True,toolchain_after=tools_after,
                      compile_only_framework_headers=ref(header_jar),external_java_compile_dependencies=[ref(PPOCR)])
    except BaseException as error:
        import traceback
        report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    result=put(BUILD/'COMPILE-RESULT.json',report)
    print(json.dumps(dict(passed=report['passed'],result=result,jar=report.get('jar'),class_inventory=report.get('class_inventory'),
                         class_count=report.get('application_class_count'),java_source_count=report.get('production_java_source_count'),
                         complete_sdk119_built=report['complete_sdk119_built'],dex_built=False,signed_apk_built=False,
                         error=report.get('error'),phone_operations=0)),flush=True)
    return 0 if report['passed'] else 1

if __name__=='__main__':raise SystemExit(main())
