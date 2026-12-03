#!/usr/bin/env python3
"""Actual JDK17/SDK118 dependencies; compile candidate pure classes and tests.
No Android ports, device process, UI, network model, production source mutation.
"""
import hashlib,json,os,pathlib,stat,subprocess,sys,time
ROOT=pathlib.Path('/home/qq/hepta-order-preview119-census-e57dd0181fd1-20261203-r1')
R=pathlib.Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
SDK=R/'actual118-complete-sdk-classes/actual118-sdk-classes.jar'
JDK=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/jdk-17.0.21+9')
JSON=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/json-20240303.jar')
NAMES={'src/org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol.java',
       'src/org/trillionnium/hepta/local/NativeActionSnapshotCheck.java',
       'tests/NativeXiaomiOrderPreviewProtocolHostTest.java','tests/NativeXiaomiOrderPreviewCensusHostTest.java'}
def need(ok,why):
    if not ok:raise RuntimeError(why)
def pin(raw):return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def read(path):
    a=path.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and path.resolve()==path,'canonical regular input')
    raw=path.read_bytes();z=path.lstat()
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns) and len(raw)==a.st_size,'stable complete input')
    return raw
def ref(path):return {'path':str(path),**pin(read(path))}
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
    need(read(path)==raw,'write readback');return ref(path)
payload=json.load(sys.stdin)
need(payload['schema']=='hepta.candidate119.census-host-input.v1' and set(payload['files'])==NAMES,'closed source payload')
need(pin(read(SDK))=={'bytes':3619851,'sha256':'fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'},'actual complete SDK118')
need(pin(read(JSON))=={'bytes':78332,'sha256':'3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'},'JSON dependency')
base=R/'package-source/src/org/trillionnium/hepta/local/NativeActionSnapshotCheck.java'
need(pin(read(base))=={'bytes':103255,'sha256':'dc2d4d60bafb10b28af931e07f692c7ad87eeedd84423ad032a18bf7501f8898'},'unmodified actual118 comparison baseline')
need(not ROOT.exists(),'new independent host output root')
os.umask(0o077);ROOT.mkdir()
report={'schema':'hepta.candidate119.order-preview-census-host-run.v1','all_pass':False,'phone_operations':0,
        'android_runtime':False,'android_ports':[],'complete_sdk119_built':False,'production_service_integration_tested':False,
        'real_page_contract_qualified':False,'business_verified':False,'sdk':ref(SDK),'json':ref(JSON),'actual118_baseline':ref(base),
        'javac':ref((JDK/'bin/javac').resolve()),'java':ref((JDK/'bin/java').resolve()),'stages':[]}
try:
    refs=[]
    for name,row in sorted(payload['files'].items()):
        raw=row['text'].encode('utf8');need(pin(raw)=={'bytes':row['bytes'],'sha256':row['sha256']},'exact source bytes '+name)
        refs.append(write(ROOT/name,raw))
    report['inputs']=refs
    classes=ROOT/'classes';classes.mkdir();empty=ROOT/'empty';empty.mkdir()
    env=dict(os.environ,JAVA_HOME=str(JDK),PATH=str(JDK/'bin')+':/usr/bin:/bin')
    for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(key,None)
    cp=str(SDK)+os.pathsep+str(JSON)
    commands=[('compile',[str(JDK/'bin/javac'),'-J-Xmx384m','--release','8','-encoding','UTF-8','-proc:none','-sourcepath',str(empty),'-cp',cp,'-d',str(classes)]+[str(ROOT/name) for name in sorted(NAMES)]),
              ('protocol',[str(JDK/'bin/java'),'-Xmx128m','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.NativeXiaomiOrderPreviewProtocolHostTest']),
              ('census',[str(JDK/'bin/java'),'-Xmx128m','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.NativeXiaomiOrderPreviewCensusHostTest',str(SDK)])]
    for name,argv in commands:
        start=time.monotonic();p=subprocess.run(argv,cwd=ROOT,env=env,capture_output=True,timeout=60)
        row={'name':name,'argv':argv,'exit_code':p.returncode,'wall_seconds':time.monotonic()-start,
             'stdout':write(ROOT/(name+'.stdout'),p.stdout),'stderr':write(ROOT/(name+'.stderr'),p.stderr)}
        report['stages'].append(row);need(p.returncode==0,name+': '+p.stderr.decode('utf8','replace')[-6000:])
        if name!='compile':
            value=json.loads(p.stdout);need(value['all_pass'] and value['phone_operations']==0 and not value['business_verified'],'actual pure-host test result');row['result']=value
    for row in refs:need(ref(pathlib.Path(row['path']))==row,'input changed')
    need(ref(SDK)==report['sdk'] and ref(base)==report['actual118_baseline'],'production baseline changed')
    report['all_pass']=True
except Exception as error:report['error']=type(error).__name__+': '+str(error)
finally:
    result=write(ROOT/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode())
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'result':result,
                      'stages':[{'name':s['name'],'exit_code':s['exit_code'],'result':s.get('result')} for s in report['stages']]},ensure_ascii=False),flush=True)
raise SystemExit(0 if report['all_pass'] else 1)
