#!/usr/bin/env python3
"""Qualify the complete247 product without recompiling any production class."""
import argparse,hashlib,json,subprocess,zipfile
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--product-jar',required=True)
p.add_argument('--product-sha256',required=True)
p.add_argument('--source-root',required=True)
p.add_argument('--output',required=True)
a=p.parse_args()
sha=lambda b:hashlib.sha256(b).hexdigest()
def ref(path):
 path=Path(path).resolve();raw=path.read_bytes();return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
jar=Path(a.product_jar).resolve();root=Path(a.source_root).resolve()
assert sha(jar.read_bytes())==a.product_sha256
oldroot=Path('/home/qq/hepta-2817368e-integrated246-r1/build-r1/source')
rel=Path('src/org/trillionnium/hepta/local')
old=(oldroot/rel/'GeneralAppObservation.java').read_text()
new=(root/rel/'GeneralAppObservation.java').read_text()
oldsession=(oldroot/rel/'GeneralAppSession.java').read_text()
session=(root/rel/'GeneralAppSession.java').read_text()
assert sha(old.encode())=='9aff5da1eed6506736fdbfc963814b0cb455295355251f1e1303a8bc7c21f4c3'
assert sha(oldsession.encode())=='27506a28ac210cb9327f93d16f5647bbce1134c48619d39ec46530e30158a8af'
assert sha(new.encode())=='8918e92fc4e727463c0f381848a2eabc7704b912ad0f88767e627cdca0b99135'
assert sha(session.encode())=='139f43b8f2fdffc653c33d994a3c87785f998bdd8803fbd82c52aff011ab02f8'
def dispatch(t):return t.split('    JSONObject dispatch(ActionDecision action,String modelRunId)',1)[1].split('    static final class StaleFrame',1)[0]
assert dispatch(old)==dispatch(new)
original_capture=old.split('        HeptaAccessibilityService service=run.service;',1)[1].split('    /** Same explicit-domain predicate',1)[0]
new_capture=new.split('    private static GeneralAppObservation captureOnce(',1)[1].split('        HeptaAccessibilityService service=run.service;',1)[1].split('    /** Describe the first rejected pair',1)[0]
new_capture=new_capture.replace("            b=Graph.read(run,deadline);\n            if(!a.sha256.equals(b.sha256)||!a.window.same(b.window))recordFirstGraphDifference(run,a,b);\n            freshNeed(a.sha256.equals(b.sha256)&&a.window.same(b.window),\"GENERAL_APP_GRAPH_CHANGED\");","            b=Graph.read(run,deadline);freshNeed(a.sha256.equals(b.sha256)&&a.window.same(b.window),\"GENERAL_APP_GRAPH_CHANGED\");")
assert original_capture==new_capture,'complete two-graph capture body changed'
fields='\n        final JSONArray observationReadiness=new JSONArray();int observationReadinessDropped;\n        volatile JSONObject lastWindowRead;\n        JSONObject firstGraphDifference;'
terminal='\n                            .put("observation_readiness",observationReadiness).put("observation_readiness_dropped",observationReadinessDropped)\n                            .put("last_window_read",lastWindowRead==null?JSONObject.NULL:lastWindowRead)\n                            .put("first_graph_difference",firstGraphDifference==null?JSONObject.NULL:firstGraphDifference)'
assert session.count(fields)==1 and session.count(terminal)==1
assert session.replace(fields,'').replace(terminal,'')==oldsession,'Session changed beyond additive diagnostics'
for guard in ['w.getDisplayId()==run.resource.display&&w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION',
 'requireFreshRootOwner(root,w.getId(),run.resource.target().packageName)',
 'GeneralAppWindowSet.checked(raw,run.resource.display,run.resource.target().packageName)']:
 assert old.count(guard)==1 and new.count(guard)==1,guard
out=Path(a.output).resolve();out.mkdir(parents=True,exist_ok=False);classes=out/'test-classes';classes.mkdir()
jdk=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
deps=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
cp=':'.join(map(str,[jar,deps/'json-20240303.jar',deps/'android.jar']))
tests=[
 Path('/home/qq/hepta-2817368e-observation247-r2/test/org/trillionnium/hepta/local/ObservationSettlingRegression.java'),
 Path('/home/qq/hepta-2817368e-observation246-r2/test/org/trillionnium/hepta/local/RootFreshnessRegression.java'),
 Path('/home/qq/hepta-2817368e-observation246-r2/test/android/view/accessibility/AccessibilityNodeInfo.java')]
assert [sha(t.read_bytes()) for t in tests]==[
 '0711788e4e7891c79aff994ea83de4a367051a9ef9935590e65085715056c08a',
 '9579b3023068e37711bec315b509f66d55d3a2893f0535beda61259dfd2e1c2f',
 '6b7cff581488c9a14276c0555fb1c81dc35cdc9d067700aec2eae132663d9f1f']
def command(args,name):
 r=subprocess.run(list(map(str,args)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=60)
 (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
 assert r.returncode==0,(name,r.returncode,r.stderr.decode(errors='replace'))
 return r.stdout.decode()
command([jdk/'javac','-encoding','UTF-8','-cp',cp,'-d',classes,*tests],'javac-test')
compiled=sorted(str(x.relative_to(classes)) for x in classes.rglob('*.class'))
assert all(x.startswith(('org/trillionnium/hepta/local/ObservationSettlingRegression','org/trillionnium/hepta/local/RootFreshnessRegression')) or x=='android/view/accessibility/AccessibilityNodeInfo.class' for x in compiled)
runtime={}
for name in ['RootFreshnessRegression','ObservationSettlingRegression']:
 runtime[name]=json.loads(command([jdk/'java','-cp',str(classes)+':'+cp,'org.trillionnium.hepta.local.'+name,jar],name))
 assert runtime[name]['status']=='PASS'
window=command([jdk/'javap','-c','-p','-classpath',jar,'org.trillionnium.hepta.local.GeneralAppObservation$Window'],'javap-window')
for needle in ['GeneralAppObservation.requireWindowRows','GeneralAppObservation.requireFreshRootOwner','WindowReadAudit.returned','WindowReadAudit.finish']:
 assert needle in window,needle
observation=command([jdk/'javap','-c','-p','-classpath',jar,'org.trillionnium.hepta.local.GeneralAppObservation'],'javap-observation')
assert 'settleObservation' in observation and 'captureOnce' in observation
run=command([jdk/'javap','-c','-p','-classpath',jar,'org.trillionnium.hepta.local.GeneralAppSession$Run'],'javap-session-run')
assert 'last_window_read' in run and 'observation_readiness' in run
baseline=oldroot.parent/'compiled-app.jar'
assert sha(baseline.read_bytes())=='ac4d2f6d6efb948b9a632e2e59daf1cda499f637bef3352ec062582ad4397682'
origins=[];differences=[]
with zipfile.ZipFile(baseline) as oldzip,zipfile.ZipFile(jar) as newzip:
 oldnames={x for x in oldzip.namelist() if x.endswith('.class')}
 newnames={x for x in newzip.namelist() if x.endswith('.class')}
 for name in sorted(oldnames|newnames):
  before=sha(oldzip.read(name)) if name in oldnames else None
  after=sha(newzip.read(name)) if name in newnames else None
  if before!=after:
   family=name[:-6].split('$',1)[0]
   assert family in ('org/trillionnium/hepta/local/GeneralAppObservation','org/trillionnium/hepta/local/GeneralAppSession','org/trillionnium/hepta/background/ProfileOwnedTask','org/trillionnium/hepta/background/BackgroundDisplayBroker'),name
   differences.append(dict(class_name=name,before_sha256=before,sha256=after))
 for name in sorted(newnames):
  if name.startswith(('org/trillionnium/hepta/local/GeneralAppObservation','org/trillionnium/hepta/local/GeneralAppSession')):
   origins.append(dict(class_name=name,sha256=sha(newzip.read(name))))
result=dict(schema='hepta.actual-product-observation-settling-regression.v1',status='PASS',
 product=ref(jar),baseline_product=ref(baseline),source=ref(root/rel/'GeneralAppObservation.java'),
 session_source=ref(root/rel/'GeneralAppSession.java'),tests=[ref(t) for t in tests],
 runtime=runtime,test_classes=compiled,production_classes_compiled=0,class_origins=origins,
 changed_classes_from246=differences,unchanged_production_class_count=len(oldnames)-sum(x['before_sha256'] is not None for x in differences),
 dispatch_source_unchanged=True,complete_two_graph_checks_unchanged_with_additive_first_difference_diagnostic=True,
 session_diagnostics_only_added=True,foreign_window_owner_checks_unchanged=True,
 original_task_ttl_ms=300000,max_session_rounds=20,original_capture_budget_ms=dict(text=16000,image=25000),
 maximum_settle_wait_ms=4000,maximum_stale_reads=32,physical_input_count=0,phone_success_demonstrated=False,
 original_notes246_result_sha256='1930b6f64a0a864e2c54986c583446f48c6c9ce8e46b48164f64955bb31e1bfa',
 original_notes246_failed_window_inventory_available=False)
raw=(json.dumps(result,indent=2)+'\n').encode();(out/'RESULT.json').write_bytes(raw)
print(json.dumps(dict(status='PASS',result=ref(out/'RESULT.json'),runtime=runtime,changed_class_count=len(differences),unchanged_class_count=result['unchanged_production_class_count'])),flush=True)
