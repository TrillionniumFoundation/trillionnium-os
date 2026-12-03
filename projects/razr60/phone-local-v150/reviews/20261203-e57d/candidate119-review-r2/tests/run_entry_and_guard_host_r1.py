#!/usr/bin/env python3
"""Exercise the complete candidate Session private guard with existing HOST ports.

This intentionally reuses a pinned, passed SDK118 detail-scroll gate. It creates
only an independent HOST test directory. The existing guard regression declares its synthetic reflected page handoff.
The added ordinary entry regression uses the original model selector effect
factory without reflected page or protocol injection. Neither qualifies a real SKU.
"""
import base64,gzip,hashlib,json,os,pathlib,stat,subprocess,sys,time

ROOT=pathlib.Path('/home/qq/hepta-order-preview119-entry-e57dd0181fd1-20261203-r1')
R=pathlib.Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
G=R/'full185-run-r2/collection/gates/native-xiaomi-detail-scroll'
BASE_RESULT={'path':str(G/'RESULT.json'),'bytes':397321,'sha256':'5ea45d44b4bc29c9a521a3a226ff3b37f5d2dc96bea730260716b6ddbea891d6'}
JDK=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/jdk-17.0.21+9')
SDK=R/'actual118-complete-sdk-classes/actual118-sdk-classes.jar'
JSON=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/toolchains/json-20240303.jar')
AOSP_JSON=pathlib.Path('/home/qq/hepta-razr-root1876-20261129/recovery114-full-sdk-verifiers-369b-r1/aosp-json-android34.jar')
SOURCE_PREFIX='src/org/trillionnium/hepta/local/'
NAMES={SOURCE_PREFIX+n for n in ('NativeXiaomiOrderPreviewProtocol.java','NativeActionSnapshotCheck.java','NativeAppDomain.java','NativeAppSession.java')}
NAMES.add('tests/NativeXiaomiOrderPreviewGuardHostTest.java')
NAMES.add('tests/NativeXiaomiOrderPreviewEntryHostTest.java')
PREVIEW=R/'package-source/tests/native-xiaomi-preview-navigation/PreviewNavigationHostTest.java'
PREVIEW_PIN={'bytes':23346,'sha256':'56bf7140d8b0135c159c2a471186fd7d855ed377cf66e4c09c3bd746b6aa53d3'}
BASES={
 'NativeAppSession.java':{'bytes':239091,'sha256':'80b20cd5d78ea65cbd324e1bb438f296081e75b3809db6109539f6ce39189157'},
 'NativeAppDomain.java':{'bytes':25678,'sha256':'85c5bce149c7f93de10305c5f25b68d04eb55d76eef7132516572890655a0e51'},
 'NativeActionSnapshotCheck.java':{'bytes':103255,'sha256':'dc2d4d60bafb10b28af931e07f692c7ad87eeedd84423ad032a18bf7501f8898'}}

def need(value,reason):
    if not value:raise RuntimeError(reason)
def pin(raw):return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def read(path):
    a=path.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and path.resolve()==path,'stable canonical regular file: '+str(path))
    raw=path.read_bytes();z=path.lstat()
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns) and len(raw)==a.st_size,'file changed during read')
    return raw
def ref(path):return {'path':str(path),**pin(read(path))}
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb') as handle:handle.write(raw);handle.flush();os.fsync(handle.fileno())
    need(read(path)==raw,'create-only complete readback');return ref(path)
def baseline_classes(rows):
    need(isinstance(rows,list) and len(rows)==598,'recorded passed gate complete class inventory')
    actual={str(p)for p in (G/'classes').rglob('*.class')}
    need(actual=={r['path']for r in rows},'original HOST class membership')
    for row in rows:need(ref(pathlib.Path(row['path']))==row,'original HOST class changed')

outer=json.load(sys.stdin)
need(outer['schema']=='hepta.candidate119.privateguard-host-input.v1','closed source input schema')
packed=base64.b64decode(outer['gzip_base64'],validate=True);need(pin(packed)==outer['compressed'],'compressed payload pin')
raw=gzip.decompress(packed);need(len(raw)<=2*1024*1024 and pin(raw)==outer['uncompressed'],'bounded source payload pin')
payload=json.loads(raw);need(set(payload)==NAMES,'closed complete source set')
need(ref(G/'RESULT.json')==BASE_RESULT,'exact passed118 baseline result')
original=json.loads(read(G/'RESULT.json'))
need(original['all_pass'] is True and original['inputs_unchanged'] is True and original['phone_operations']==0,'actual completed original HOST gate')
need(len(original['commands'])==2 and all(c['exit_code']==0 for c in original['commands']),'original compile and executable test both passed')
baseline_classes(original['class_files'])
inputs={r['path']:r for r in original['inputs_before']}
sdk_evidence=original['actual_sdk_114']
need(sdk_evidence['candidate_version']==118 and sdk_evidence['complete_class_inventory_verified'] is True,'actual118 SDK evidence in original gate')
for row in sdk_evidence['inputs'].values():
    need(ref(pathlib.Path(row['path']))==row,'actual118 SDK dependency retained')
    need(row['path'] not in inputs or inputs[row['path']]==row,'duplicate dependency identity conflict')
    inputs[row['path']]=row
need(original['inputs_before']==original['inputs_after'],'original input identity retained')
profile=R/'source/tests/xiaomi-profile/NativeProfileIdentityHostTest.java'
detail=R/'source/tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java'
shape=R/'source/tests/native-xiaomi-detail-mirror/detail-shape.json'
fixture_dir=R/'source/tests/native-xiaomi-product/fixtures'
external=[SDK,JSON,AOSP_JSON,profile,detail,shape]+sorted(fixture_dir.glob('*.xml'))
for path in external:need(str(path)in inputs and ref(path)==inputs[str(path)],'recorded baseline dependency: '+str(path))
need(pin(read(SDK))=={'bytes':3619851,'sha256':'fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'},'actual complete SDK118')
need(ref(G/'EXPLICIT-HOST-SYNTHETIC.png')==original['synthetic_png'],'original declared HOST PNG')
base_refs=[]
for name,p in BASES.items():
    path=R/'package-source'/SOURCE_PREFIX/name;need(pin(read(path))==p,'actual unchanged118 source '+name);base_refs.append(ref(path))
need(pin(read(PREVIEW))==PREVIEW_PIN,'exact original selector effect/guard HOST factory')
need(not ROOT.exists(),'new independent HOST output root')
os.umask(0o077);ROOT.mkdir()
report={'schema':'hepta.candidate119.private-order-preview-guard-run.v1','all_pass':False,
        'phone_operations':0,'native_model_inference':False,'android_runtime':False,'complete_sdk119_built':False,
        'real_page_contract_qualified':False,'business_verified':False,'real_service_dispatch_tested':False,
        'normal_business_page_transition_connected':False,'synthetic_page_handoff_reflection_in_test_only':True,
        'original_host_ports_reused':True,'baseline':BASE_RESULT,'actual118_bases':base_refs,'selector_factory':ref(PREVIEW),
        'baseline_class_count':len(original['class_files']),'dependencies':[ref(p)for p in external],
        'original_synthetic_png':original['synthetic_png'],'javac':ref((JDK/'bin/javac').resolve()),'java':ref((JDK/'bin/java').resolve()),'stages':[]}
try:
    refs=[]
    for name,row in sorted(payload.items()):
        source=row['text'].encode('utf8');need(pin(source)==row['pin'],'exact candidate source '+name)
        refs.append(write(ROOT/name,source))
    preview_copy=ROOT/'fixture-source/PreviewNavigationHostTest.java';preview_ref=write(preview_copy,read(PREVIEW))
    report['inputs']=refs;report['selector_fixture_copy']=preview_ref
    old=read(profile);a=b'return new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(owner,target.packageName,Collections.singleton(target.packageName),target));'
    b=b'return new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(owner,target.packageName,Collections.singleton(target.packageName),target),true);'
    need(old.count(a)==1 and old.count(b)==0,'exact existing independent profile HOST fixture seam')
    transformed=old.replace(a,b);need(transformed.replace(b,a)==old,'whole-byte inverse of existing test fixture selection adaptation')
    fixed=ROOT/'fixture-source/NativeProfileIdentityHostTest.java';fixture_ref=write(fixed,transformed)
    report['fixture_transformation']={'before':ref(profile),'after':fixture_ref,'production_source_changed':False,
        'description':'Same explicit independent-profile fixture selection constructor already used by original preview-navigation HOST test; original source unmodified.'}
    classes=ROOT/'classes';classes.mkdir();empty=ROOT/'empty';empty.mkdir()
    cp=os.pathsep.join(map(str,[G/'classes',JSON,SDK,AOSP_JSON]))
    env=dict(os.environ,JAVA_HOME=str(JDK),PATH=str(JDK/'bin')+':/usr/bin:/bin')
    for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(key,None)
    commands=[('compile',[str(JDK/'bin/javac'),'-J-Xmx768m','--release','8','-encoding','UTF-8','-proc:none','-sourcepath',str(empty),'-cp',cp,'-d',str(classes)]+[r['path']for r in refs]+[str(fixed),str(preview_copy)]),
        ('guard-cases',[str(JDK/'bin/java'),'-Xmx384m','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.NativeXiaomiOrderPreviewGuardHostTest',str(shape),str(fixture_dir),str(G/'EXPLICIT-HOST-SYNTHETIC.png'),str(ROOT/'cases')]),
        ('entry-cases',[str(JDK/'bin/java'),'-Xmx384m','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.NativeXiaomiOrderPreviewEntryHostTest',str(shape),str(fixture_dir),str(G/'EXPLICIT-HOST-SYNTHETIC.png'),str(ROOT/'entry-cases')])]
    for name,argv in commands:
        begin=time.monotonic();p=subprocess.run(argv,cwd=ROOT,env=env,capture_output=True,timeout=90)
        report['stages'].append({'name':name,'argv':argv,'exit_code':p.returncode,'wall_seconds':time.monotonic()-begin,
            'stdout':write(ROOT/(name+'.stdout'),p.stdout),'stderr':write(ROOT/(name+'.stderr'),p.stderr)})
        need(p.returncode==0,name+' failed: '+p.stderr.decode('utf8','replace')[-6500:])
    cases=json.loads(read(ROOT/'cases/CASES.json'));report['cases']=cases;report['cases_ref']=ref(ROOT/'cases/CASES.json')
    need(cases['all_pass'] is True and cases['phone_operations']==0 and not cases['business_verified'],'actual executed guard cases all pass')
    entry=json.loads(read(ROOT/'entry-cases/CASES.json'));report['entry_cases']=entry;report['entry_cases_ref']=ref(ROOT/'entry-cases/CASES.json')
    need(entry['all_pass'] is True and entry['phone_operations']==0 and not entry['business_verified'] and not entry['reflected_page_or_protocol_injection'],'actual ordinary entry cases all pass')
    need(ref(PREVIEW)==report['selector_factory'] and ref(preview_copy)==preview_ref,'original selector factory unchanged')
    for row in refs+[fixture_ref]:need(ref(pathlib.Path(row['path']))==row,'source input changed')
    for path in external:need(ref(path)==inputs[str(path)],'baseline dependency changed')
    baseline_classes(original['class_files']);need(ref(G/'RESULT.json')==BASE_RESULT,'baseline evidence unchanged')
    report['all_pass']=True
except Exception as error:report['error']=type(error).__name__+': '+str(error)
finally:
    result=write(ROOT/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode())
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'result':result,
        'cases':report.get('cases',{}).get('cases'),'assertions':report.get('cases',{}).get('assertions'),'entry_cases':report.get('entry_cases',{}).get('cases'),'entry_assertions':report.get('entry_cases',{}).get('assertions')},ensure_ascii=False),flush=True)
raise SystemExit(0 if report['all_pass'] else 1)
