#!/usr/bin/env python3
"""Compile only the data helper/tests; run them against the exact production SDK."""
import hashlib,json,os,pathlib,stat,subprocess,sys,time
ROOT=pathlib.Path('/home/qq/hepta-notes-readonly-consumers119-e57dd0181fd1-20261203-r1/build-r1')
SDK=pathlib.Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/actual119-complete-sdk-classes/actual119-sdk-classes.jar')
JDK=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/jdk-17.0.21+9')
JSON=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/json-20240303.jar')
def need(v,why):
    if not v:raise RuntimeError(why)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read(p):
    a=p.lstat();need(stat.S_ISREG(a.st_mode)and a.st_nlink==1 and p.resolve()==p,'canonical regular input')
    b=p.read_bytes();z=p.lstat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns)and len(b)==a.st_size,'complete unchanged read');return b
def ref(p):return dict(path=str(p),**pin(read(p)))
def write(p,b):
    p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb')as f:f.write(b);f.flush();os.fsync(f.fileno())
    need(read(p)==b,'create-only readback');return ref(p)
x=json.load(sys.stdin);need(x['schema']=='hepta.actual119.managed-notes-replay-host-input.v1' and set(x['files'])=={'ManagedNotesLaunchReplay.java','ManagedNotesLaunchReplayHostTest.java'},'closed two-helper source input')
need(pin(read(SDK))=={'bytes':3647645,'sha256':'432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73'},'actual complete SDK119 pin')
need(pin(read(JSON))=={'bytes':78332,'sha256':'3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'},'actual JSON dependency')
need(not ROOT.exists(),'new independent HOST root');os.umask(0o077);ROOT.mkdir()
report=dict(schema='hepta.actual119.managed-notes-replay-host-run.v1',all_pass=False,sdk=ref(SDK),json=ref(JSON),phone_operations=0,android_ports=[],production_overlay_classes=[],business_qualified=False,actual_phone_archive_replayed=False,synthetic_json_tests=True,stages=[])
try:
    inputs=[]
    for name,row in sorted(x['files'].items()):
        b=row['text'].encode();need(pin(b)==row['pin'],'exact helper source');inputs.append(write(ROOT/'source'/name,b))
    report['inputs']=inputs;classes=ROOT/'classes';classes.mkdir();empty=ROOT/'empty';empty.mkdir();cp=str(SDK)+os.pathsep+str(JSON)
    env=dict(os.environ,JAVA_HOME=str(JDK),PATH=str(JDK/'bin')+':/usr/bin:/bin')
    for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(k,None)
    commands=[('compile',[str(JDK/'bin/javac'),'-J-Xmx384m','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all','-Werror','-sourcepath',str(empty),'-cp',cp,'-d',str(classes)]+[r['path']for r in inputs]),
              ('cases',[str(JDK/'bin/java'),'-Xmx256m','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.ManagedNotesLaunchReplayHostTest',str(SDK),str(ROOT/'cases')])]
    for name,argv in commands:
        begin=time.monotonic();p=subprocess.run(argv,cwd=ROOT,env=env,capture_output=True,timeout=90)
        report['stages'].append(dict(name=name,argv=argv,exit_code=p.returncode,wall_seconds=time.monotonic()-begin,stdout=write(ROOT/(name+'.stdout'),p.stdout),stderr=write(ROOT/(name+'.stderr'),p.stderr)))
        need(p.returncode==0,name+': '+p.stderr.decode('utf8','replace')[-7000:])
    cases=json.loads(read(ROOT/'cases/CASES.json'));report['cases']=cases;report['case_ref']=ref(ROOT/'cases/CASES.json')
    need(cases['all_pass']is True and cases['phone_operations']==0 and cases['actual_phone_archive_replayed']is False,'explicit complete synthetic data-only tests')
    for row in inputs:need(ref(pathlib.Path(row['path']))==row,'helper source unchanged')
    need(ref(SDK)==report['sdk'] and ref(JSON)==report['json'],'production dependencies unchanged')
    report['all_pass']=True
except Exception as error:report['error']=type(error).__name__+': '+str(error)
finally:
    result=write(ROOT/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode())
    print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),result=result,cases=report.get('cases',{}).get('cases'),assertions=report.get('cases',{}).get('assertions')),ensure_ascii=False),flush=True)
raise SystemExit(0 if report['all_pass']else 1)
