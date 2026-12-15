#!/usr/bin/env python3
"""Validate missing AX handles without compiling any Hepta production class."""
import argparse, hashlib, json, pathlib, re, subprocess, zipfile

p=argparse.ArgumentParser()
p.add_argument('--product-jar',required=True)
p.add_argument('--product-sha256',required=True)
p.add_argument('--source',required=True)
p.add_argument('--source-sha256',required=True)
p.add_argument('--session-source',required=True)
p.add_argument('--baseline-source',required=True)
p.add_argument('--baseline-session-source',required=True)
p.add_argument('--output',required=True)
a=p.parse_args()
sha=lambda b:hashlib.sha256(b).hexdigest()
def ref(path):
    path=pathlib.Path(path).resolve();raw=path.read_bytes()
    return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
jar=pathlib.Path(a.product_jar).resolve()
source=pathlib.Path(a.source).resolve()
assert sha(jar.read_bytes())==a.product_sha256
assert sha(source.read_bytes())==a.source_sha256
old=pathlib.Path(a.baseline_source).read_text()
new=source.read_text()
assert sha(old.encode())=='7c8e048f81f9ac5417c6617eae53cc7d4690db0907b346d6529f310e457a9e92'
def dispatch(text):
    return text.split('    JSONObject dispatch(ActionDecision action,String modelRunId)',1)[1].split('    static final class StaleFrame',1)[0]
assert dispatch(old)==dispatch(new),'dispatch and single-use claim logic changed'
session=pathlib.Path(a.session_source).read_bytes()
baseline_session=pathlib.Path(a.baseline_session_source).read_bytes()
def observation_loop(raw):
    text=raw.decode();return text.split('                for(int step=0;step<MAX_ROUNDS;step++){',1)[1].split('                if(notes.exactTask()&&reportedComplete&&!goal)',1)[0]
assert observation_loop(session)==observation_loop(baseline_session),'bounded observation loop or final read changed'
assert 'MAX_ROUNDS=20;' in session.decode()
assert 'if(!GeneralAppObservation.stale(changed))throw changed;' in session.decode()
assert 'long workDeadline(){return resource.expires-30000;}' in session.decode()
out=pathlib.Path(a.output).resolve();out.mkdir(parents=True,exist_ok=False)
classes=out/'test-classes';classes.mkdir()
jdk=pathlib.Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
deps=pathlib.Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
classpath=':'.join(map(str,[jar,deps/'json-20240303.jar',deps/'android.jar']))
tests=sorted((pathlib.Path(__file__).parent/'test').rglob('*.java'))
def command(args,name):
    r=subprocess.run(list(map(str,args)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=60)
    (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
    assert r.returncode==0,(name,r.returncode,r.stderr.decode(errors='replace'))
    return r.stdout.decode()
command([jdk/'javac','-encoding','UTF-8','-cp',classpath,'-d',classes,*tests],'javac-test')
compiled=sorted(str(x.relative_to(classes)) for x in classes.rglob('*.class'))
assert compiled and all(x.startswith('org/trillionnium/hepta/local/RootFreshnessRegression')
    or x=='android/view/accessibility/AccessibilityNodeInfo.class' for x in compiled),compiled
runtime=json.loads(command([jdk/'java','-cp',str(classes)+':'+classpath,
    'org.trillionnium.hepta.local.RootFreshnessRegression',jar],'java-test'))
assert runtime['status']=='PASS'
disassembly=command([jdk/'javap','-c','-p','-classpath',jar,
    'org.trillionnium.hepta.local.GeneralAppObservation$Window'],'javap-window')
assert 'GeneralAppObservation.requireFreshRootOwner' in disassembly
assert 'GENERAL_APP_ROOT_UNAVAILABLE' not in disassembly,'legacy hard failure preempts typed root guard'
graph=command([jdk/'javap','-c','-p','-classpath',jar,
    'org.trillionnium.hepta.local.GeneralAppObservation$Graph'],'javap-graph')
assert graph.count('GeneralAppObservation.requireCurrentChild')==2,'graph and pre-claim target path must both use current child reads'
with zipfile.ZipFile(jar) as z:
    names=['org/trillionnium/hepta/local/GeneralAppObservation.class',
        'org/trillionnium/hepta/local/GeneralAppObservation$Window.class',
        'org/trillionnium/hepta/local/GeneralAppObservation$Graph.class',
        'org/trillionnium/hepta/local/GeneralAppObservation$StaleFrame.class',
        'org/trillionnium/hepta/local/GeneralAppSession$Run.class']
    origins=[dict(class_name=n,sha256=sha(z.read(n))) for n in names]
result=dict(schema='hepta.actual-product-missing-ax-node-regression.v2',status='PASS',
    product=ref(jar),source=ref(source),session_source=ref(a.session_source),
    baseline_source=ref(a.baseline_source),baseline_session_source=ref(a.baseline_session_source),
    runtime=runtime,test_classes=compiled,class_origins=origins,production_classes_compiled=0,
    dispatch_byte_source_unchanged=True,session_observation_loop_unchanged=True,
    original_task_lease_unchanged=True,max_session_rounds=20,
    observed_245_errors=['GENERAL_APP_ROOT_UNAVAILABLE after one accepted new-note action','GENERAL_APP_CHILD_UNAVAILABLE before any shopping tool round'],
    original_business_result_sha256=['a5ba82e752b3278e517b5f532e666dabca94b2c0ed59ad94cbabf14aefb8ce62','e687241ee4aae692343d8adb9311c189300d6141c045df0eeea0c8e79e432e31'],
    phone_success_demonstrated=False,
    interpretation='Missing roots, children and pre-claim target paths discard the whole graph within the original bounded loop. Fresh foreign owners remain hard failures. Accepted actions are not replayed; actual handset completion is separately required.')
(out/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps(result))
