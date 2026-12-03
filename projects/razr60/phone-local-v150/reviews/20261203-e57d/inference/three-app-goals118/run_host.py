#!/usr/bin/env python3
"""Run only the exact three immutable owner parsers from compiled SDK118."""
import hashlib,json,os,pathlib,stat,subprocess,sys,time
ROOT=pathlib.Path('/home/qq/hepta-three-app-goals118-e57dd0181fd1-20261203-r1')
SDK=pathlib.Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/actual118-sdk-classes.jar')
SDK_PIN={'bytes':3619851,'sha256':'fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'}
JDK=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/jdk-17.0.21+9')
JSON=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/json-20240303.jar')
JSON_PIN={'bytes':78332,'sha256':'3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'}
def need(value,why):
    if not value:raise RuntimeError(why)
def pin(raw):return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def read(path):
    a=path.lstat();need(stat.S_ISREG(a.st_mode)and a.st_nlink==1 and path.resolve()==path,'regular canonical input')
    b=path.read_bytes();z=path.lstat()
    key=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(key(a)==key(z)and len(b)==a.st_size,'stable complete bytes');return b
def ref(path):return {'path':str(path),**pin(read(path))}
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    need(read(path)==raw,'write readback');return ref(path)
payload=json.load(sys.stdin)
need(payload['schema']=='hepta.three-goals118.host-input.v1','input schema')
need(set(payload['files'])=={'Goal118ParserProof.java','tasks/ctrip.txt','tasks/xiaomi.txt','tasks/notes.txt','TASKS.json'},'closed input names')
need(pin(read(SDK))==SDK_PIN and pin(read(JSON))==JSON_PIN,'exact production SDK and JSON')
need(not ROOT.exists(),'fresh output root required')
os.umask(0o077);ROOT.mkdir()
report={'schema':'hepta.actual118.three-owner-parser-host.v1','all_pass':False,'phone_operations':0,
        'sdk':ref(SDK),'json':ref(JSON),'production_overlays':False,'android_ports':[],
        'javac':ref((JDK/'bin/javac').resolve()),'java':ref((JDK/'bin/java').resolve()),'stages':[]}
try:
    rows=[]
    for name,item in sorted(payload['files'].items()):
        raw=item['text'].encode('utf-8');need(pin(raw)==item['pin'],'input pin '+name);rows.append(write(ROOT/name,raw))
    report['inputs']=rows
    env=dict(os.environ,JAVA_HOME=str(JDK),PATH=str(JDK/'bin')+':/usr/bin:/bin')
    for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(key,None)
    classes=ROOT/'classes';classes.mkdir();empty=ROOT/'empty';empty.mkdir()
    classpath=str(SDK)+os.pathsep+str(JSON)
    commands=[('compile',[str(JDK/'bin/javac'),'-J-Xmx256m','--release','8','-encoding','UTF-8','-proc:none',
                         '-sourcepath',str(empty),'-cp',classpath,'-d',str(classes),str(ROOT/'Goal118ParserProof.java')]),
              ('parse',[str(JDK/'bin/java'),'-Xmx128m','-cp',str(classes)+os.pathsep+classpath,
                        'org.trillionnium.hepta.local.Goal118ParserProof',str(ROOT/'tasks'),str(SDK),str(ROOT/'PARSE-RESULT.json')])]
    for name,argv in commands:
        begin=time.monotonic();p=subprocess.run(argv,cwd=ROOT,env=env,capture_output=True,timeout=60)
        row={'name':name,'argv':argv,'exit_code':p.returncode,'wall_seconds':time.monotonic()-begin,
             'stdout':write(ROOT/(name+'.stdout'),p.stdout),'stderr':write(ROOT/(name+'.stderr'),p.stderr)}
        report['stages'].append(row)
        need(p.returncode==0,name+' failed: '+p.stderr.decode('utf-8','replace')[-5000:])
    parsed=json.loads(read(ROOT/'PARSE-RESULT.json'));need(parsed['all_pass']and len(parsed['goals'])==3,'three actual parser results')
    need(pin(read(SDK))==SDK_PIN and pin(read(JSON))==JSON_PIN,'dependencies unchanged')
    for row in rows:need(ref(pathlib.Path(row['path']))==row,'inputs unchanged')
    report.update(all_pass=True,parser_result=ref(ROOT/'PARSE-RESULT.json'),goals=parsed['goals'],negative_checks=parsed['negative_checks'])
except Exception as error:report['error']=type(error).__name__+': '+str(error)
finally:
    result=write(ROOT/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode('utf-8'))
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'result':result,
                      'parser_result':report.get('parser_result'),'stages':[(r['name'],r['exit_code'])for r in report['stages']]},ensure_ascii=False),flush=True)
raise SystemExit(0 if report['all_pass']else 1)
