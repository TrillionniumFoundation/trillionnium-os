"""Exact SDK118 owner/profile proof plus full independent Python scope test.

HOST only. No ADB, device read, Android port, APK update or actor import.
"""
from pathlib import Path
import hashlib,json,os,stat,subprocess,sys,time
ROOT=Path('/home/qq/hepta-razr-root1876-20261129/ordinary118-notes-choice-candidate-mobilemodels-r1')
SDK=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/actual118-complete-sdk-classes/actual118-sdk-classes.jar')
SDK_PIN=dict(bytes=3619851,sha256='fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92')
JDK=Path('/home/qq/hepta-razr-root1876-20261129/toolchains/jdk-17.0.21+9')
JSON=Path('/home/qq/hepta-razr-root1876-20261129/toolchains/json-20240303.jar')
JSON_PIN=dict(bytes=78332,sha256='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed')
NAMES={'candidate-r1/automatic_choice_original.py','candidate-r1/automatic_choice118_notes.py','candidate-r1/DERIVATION.json',
 'build_candidate.py','notes118_scope.txt','ManagedNotes118ScopeSdk.java','test_notes118_scope.py','owner.txt'}
def need(value,why):
    if not value:raise ValueError(why)
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def read(path):
    a=path.lstat();need(path.is_absolute()and path.resolve()==path and stat.S_ISREG(a.st_mode)and a.st_nlink==1,'canonical one-link file')
    raw=path.read_bytes();z=path.lstat();need(all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'full stable read');return raw
def ref(path):return dict(path=str(path),**pin(read(path)))
def put(path,raw):
    need(ROOT in path.parents and path.resolve()==path,'new private HOST candidate output')
    path.parent.mkdir(exist_ok=True,parents=True)
    with path.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    need(read(path)==raw,'full readback');return ref(path)
def encoded(v):return(json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def main():
    payload=json.load(sys.stdin);need(set(payload)=={'schema','files'}and payload['schema']=='hepta.managed-notes118.scope-host-input.v1'and set(payload['files'])==NAMES,'closed full source input')
    need(pin(read(SDK))==SDK_PIN and pin(read(JSON))==JSON_PIN,'real SDK118/JSON byte identity')
    need(not ROOT.exists(),'new independent output; reconcile existing request without retry')
    os.umask(0o077);ROOT.mkdir()
    report=dict(schema='hepta.actual118.managed-notes-choice-host-execution.v1',all_pass=False,phone_operations=0,
      source_only_candidate=True,actual118_installed=False,actual118_ACK=False,business_qualified=False,
      sdk=ref(SDK),json=ref(JSON),production_overlays=False,android_ports=[],processes=[],inputs=[])
    try:
        for name,item in sorted(payload['files'].items()):
            raw=item['text'].encode();need(pin(raw)==item['pin'],'full source input '+name);report['inputs'].append(put(ROOT/name,raw))
        classes=ROOT/'classes';classes.mkdir();empty=ROOT/'empty';empty.mkdir()
        cp=str(SDK)+os.pathsep+str(JSON)
        env=dict(os.environ,JAVA_HOME=str(JDK),PATH=str(JDK/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1')
        for k in('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(k,None)
        commands=[('compile',[str(JDK/'bin/javac'),'-J-Xmx256m','--release','8','-encoding','UTF-8','-proc:none','-sourcepath',str(empty),'-cp',cp,'-d',str(classes),str(ROOT/'ManagedNotes118ScopeSdk.java')]),
          ('sdk',[str(JDK/'bin/java'),'-Xmx128m','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.ManagedNotes118ScopeSdk',str(SDK),str(ROOT/'owner.txt'),str(ROOT/'SDK-RESULT.json')]),
          ('scope',['/usr/bin/python3','-I','-B',str(ROOT/'test_notes118_scope.py'),str(ROOT/'SDK-RESULT.json'),str(ROOT/'SCOPE-RESULT.json')])]
        for label,argv in commands:
            started=time.monotonic();p=subprocess.run(argv,cwd=ROOT,env=env,capture_output=True,timeout=90)
            report['processes'].append(dict(label=label,argv=argv,exit_code=p.returncode,wall_seconds=time.monotonic()-started,
              stdout=put(ROOT/(label+'.stdout'),p.stdout),stderr=put(ROOT/(label+'.stderr'),p.stderr)))
            need(p.returncode==0,label+' failed: '+p.stderr.decode('utf-8','replace')[-4000:])
        sdk=json.loads(read(ROOT/'SDK-RESULT.json'));scope=json.loads(read(ROOT/'SCOPE-RESULT.json'))
        need(sdk['all_pass']is True and scope['all_pass']is True,'real actualSDK and complete candidate function regressions')
        need(pin(read(SDK))==SDK_PIN and pin(read(JSON))==JSON_PIN,'SDK dependencies unchanged')
        for row in report['inputs']:need(ref(Path(row['path']))==row,'whole inputs unchanged')
        report.update(all_pass=True,sdk_result=ref(ROOT/'SDK-RESULT.json'),scope_result=ref(ROOT/'SCOPE-RESULT.json'),
          candidate=ref(ROOT/'candidate-r1/automatic_choice118_notes.py'),source_derivation=ref(ROOT/'candidate-r1/DERIVATION.json'),
          sdk_checks=sdk['checks'],host_cases=scope['cases'],host_cases_passed=scope['cases_passed'],original_inputs_unchanged=True)
    except BaseException as e:report['error']=type(e).__name__+': '+str(e)
    result=put(ROOT/'RESULT.json',encoded(report))
    print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),result=result,
      sdk_result=report.get('sdk_result'),scope_result=report.get('scope_result'),sdk_checks=report.get('sdk_checks'),host_cases=report.get('host_cases'),
      processes=[dict(label=x['label'],exit_code=x['exit_code'])for x in report['processes']],phone_operations=0),ensure_ascii=False),flush=True)
    return 0 if report['all_pass']else 1
if __name__=='__main__':raise SystemExit(main())
