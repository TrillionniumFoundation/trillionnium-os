#!/usr/bin/env python3
"""Compile complete candidate production classes against actual Android and SDK118.
This is an intermediate integration compile, not a signed/qualified 119 APK.
"""
import base64,gzip,hashlib,json,os,pathlib,stat,subprocess,sys,time
ROOT=pathlib.Path('/Users/qianqi/hepta-order-preview119-publication-c-entry-e57dd0181fd1-20261203-r6')
JDK=pathlib.Path('/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home')
DEPENDENCIES=[
 {'path':'/Users/qianqi/Library/Android/sdk/platforms/android-34/android.jar','bytes':26361808,'sha256':'6cea1df3efb77103ac3e2beb9bf4718964b0e0869ab16d39d29d5cbae1c147ad'},
 {'path':'/Users/qianqi/hepta-razr-successor116-369b-20261203-r1/android-build-diagnostic116-integrated-r1/compile-only-window-infos.jar','bytes':2084,'sha256':'c3bf6be8ee64d7a3e20d1e0ee70b5401ca9c6945c06ec1fac613d5489e04a4b7'},
 {'path':'/Users/qianqi/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/actual118-sdk-classes.jar','bytes':3619851,'sha256':'fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'}]
DEPENDENCIES.extend([
 {'path':'/Users/qianqi/hepta-order-preview119-dependency-copies-e57dd0181fd1-20261203-r1/ppocr6-sync-engine.jar','bytes':91781,'sha256':'f82c267dc995244445b9050cbc3fec37d714d6784baae8041bb1d2d28ad2727c'},
])
NAMES={'HeptaAccessibilityService.java','LocalTaskController.java','NativeActionSnapshotCheck.java','NativeAppDomain.java','NativeAppSession.java','NativeXiaomiOrderPreviewProtocol.java','NativeAxPublicationCensus.java','NativeAxPublicationStorage.java'}
def need(ok,why):
    if not ok:raise RuntimeError(why)
def pin(raw):return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def read(path):
    a=path.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and path.resolve()==path,'regular canonical input')
    b=path.read_bytes();z=path.lstat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns) and len(b)==a.st_size,'stable bytes');return b
def ref(path):return {'path':str(path),**pin(read(path))}
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    need(read(path)==raw,'create-only write readback');return ref(path)
outer=json.load(sys.stdin);need(outer['schema']=='hepta.candidate119.production-compile-input.v1','closed compile schema')
packed=base64.b64decode(outer['gzip_base64'],validate=True);need(pin(packed)==outer['compressed'],'compressed payload pin')
raw=gzip.decompress(packed);need(len(raw)<=4*1024*1024 and pin(raw)==outer['uncompressed'],'bounded payload pin')
payload=json.loads(raw);need(set(payload)==NAMES,'eight complete production candidate files only')
for row in DEPENDENCIES:need(ref(pathlib.Path(row['path']))==row,'actual compile dependency pin')
need(not ROOT.exists(),'new independent build directory');os.umask(0o077);ROOT.mkdir()
report={'schema':'hepta.candidate119.production-guards-compile.v1','all_pass':False,'phone_operations':0,'dependencies':DEPENDENCIES,
        'android_ports':[],'complete_sdk119_built':False,'apk_built':False,'deployment_ready':False,
        'page_contract_bound':False,'normal_business_page_transition_connected':False,'ordinary_entry_connected':True,'complete_publication_C_persistence_added':True,
        'description':'Complete changed production classes, with unchanged remaining SDK118 class dependencies; intermediate candidate guards only.'}
try:
    refs=[]
    for name,row in sorted(payload.items()):
        if 'baseline' in row:
            before=row['baseline'];base=pathlib.Path(before['path']);need(ref(base)==before,'exact prior complete candidate source')
            b=read(base);value=b.decode('utf8')
            for change in row['edits']:
                need(value.count(change['before'])==1,'unique exact reviewed source change')
                value=value.replace(change['before'],change['after'],1)
            b=value.encode('utf8')
        else:b=row['text'].encode('utf8')
        need(pin(b)==row['pin'],'complete candidate source pin');refs.append(write(ROOT/'source/org/trillionnium/hepta/local'/name,b))
    report['inputs']=refs
    classes=ROOT/'classes';classes.mkdir();empty=ROOT/'empty';empty.mkdir()
    cp=os.pathsep.join(row['path'] for row in DEPENDENCIES)
    argv=[str(JDK/'bin/javac'),'-J-Xmx1024m','-encoding','UTF-8','--release','8','-proc:none','-sourcepath',str(empty),'-classpath',cp,'-d',str(classes)]+[r['path']for r in refs]
    env=dict(os.environ,JAVA_HOME=str(JDK),PATH=str(JDK/'bin')+':/usr/bin:/bin')
    for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(key,None)
    begin=time.monotonic();p=subprocess.run(argv,env=env,cwd=ROOT,capture_output=True,timeout=120)
    report['compile']={'argv':argv,'exit_code':p.returncode,'wall_seconds':time.monotonic()-begin,
                       'stdout':write(ROOT/'compile.stdout',p.stdout),'stderr':write(ROOT/'compile.stderr',p.stderr)}
    need(p.returncode==0,'production compile failed: '+p.stderr.decode('utf8','replace')[-12000:])
    for row in refs:need(ref(pathlib.Path(row['path']))==row,'source unchanged')
    for row in DEPENDENCIES:need(ref(pathlib.Path(row['path']))==row,'dependencies unchanged')
    report['classes']=[ref(p)for p in sorted(classes.rglob('*.class'))];report['all_pass']=True
except Exception as error:report['error']=type(error).__name__+': '+str(error)
finally:
    result=write(ROOT/'RESULT.json',(json.dumps(report,indent=2)+'\n').encode())
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'result':result,'class_count':len(report.get('classes',[]))}),flush=True)
raise SystemExit(0 if report['all_pass']else 1)
