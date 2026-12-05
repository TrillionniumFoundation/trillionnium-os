#!/usr/bin/env python3
"""Current complete compiled-app qualification; preserves the original baseline comparison runner."""
from pathlib import Path
import argparse,hashlib,importlib.util,json,os,re,subprocess,sys,time,zipfile
sys.dont_write_bytecode=True
p=argparse.ArgumentParser(description=__doc__)
for k in ('compiled-app','jdk','android-jar','json-jar','out'):p.add_argument('--'+k,type=Path,required=True)
a=p.parse_args();source=Path(__file__).resolve().parents[2];tests=source/'tests'
assert not a.out.exists() and source not in a.out.resolve().parents
a.out.mkdir(parents=True);gen=a.out/'generated';gen.mkdir();classes=a.out/'classes';classes.mkdir()
def ref(x):return {'path':str(x),'bytes':x.stat().st_size,'sha256':hashlib.sha256(x.read_bytes()).hexdigest()}
helper=tests/'profile-permission-transient/run_host.py'
spec=importlib.util.spec_from_file_location('current_permission_pair_ports',helper);h=importlib.util.module_from_spec(spec);spec.loader.exec_module(h)
platform=source/'src/org/trillionnium/hepta/background/ProfileTaskPlatform.java'
generated,receipt=h.prepare_permission_pair_adapters(platform,gen)
# The public historical helper predates this actual production field. Copy its
# exact declaration into that helper's generated current read adapter; never
# replace any production class or alter the extracted method bodies.
field='    private volatile java.util.Map<String,Object> firstPermissionActivityIdentityFailure=java.util.Collections.emptyMap();'
assert platform.read_text().count(field)==1
current_adapter=next(x for x in generated if Path(x).name=='PermissionPairReadHostAdapter.java')
adapter_text=current_adapter.read_text()
anchor='final class PermissionPairReadHostAdapter implements PermissionPairReadDiagnosticPort {\n'
assert adapter_text.count(anchor)==1 and field not in adapter_text
current_adapter.write_text(adapter_text.replace(anchor,anchor+field+'\n',1))
receipt['additional_actual_field']={'source':str(platform),'declaration_sha256':hashlib.sha256(field.encode()).hexdigest(),
 'copied_verbatim_from_complete_production_source':True,'historical_helper_unchanged':True}
fixture=tests/'profile-permission-transient/fixtures/synthetic-activities.txt'
assert fixture.stat().st_size==2306 and ref(fixture)['sha256']=='7f8adcb158486f74a1ebe342e54902b9fc7550ed7b0dd7bf11b36d1d97ab63f0'
files=[tests/x for x in ('profile-broker/ProfileBrokerHostTest.java',
 'profile-permission-transient/ProfilePermissionTransientHostTest.java',
 'profile-permission-transient/ProfileStateSettleHostTest.java',
 'profile-permission-ready-confirmation/ProfileReadyConfirmationHostTest.java',
 'profile-permission-launch-cookie-exit/ProfilePermissionLaunchCookieExitHostTest.java',
 'profile-permission-initialization/PhysicalDisplayFenceHostTest.java',
 'profile-permission-root-lag/ProfilePermissionRootLagExitHostTest.java')]
cp=[a.compiled_app,a.json_jar,a.android_jar]
inputs=files+cp+[fixture,helper,platform,Path(__file__).resolve(),
 source/'src/org/trillionnium/hepta/background/ProfilePermissionTransient.java']
for x in files:
    assert not re.search(r'new\s+ProcessBuilder\s*\(|Runtime\.getRuntime\(\)\.exec|System\.load(?:Library)?\s*\(',x.read_text())
report={'schema':'hepta.permission-root-lag.current-full-jar-host.v1','passed':False,
 'inputs':[ref(x) for x in inputs],'phone_operations':0,'production_class_override':False,
 'framework_rows_time_and_physical_callback_port_are_synthetic':True,
 'actual_android_framework_reader_executed':False,'original_method_extraction':receipt,
 'historical_baseline_comparison_repeated':False,'steps':[]}
env=dict(os.environ);env['JAVA_HOME']=str(a.jdk);env['PATH']=str(a.jdk/'bin')+':/usr/bin:/bin'
for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(k,None)
def run(name,argv):
    argv=list(map(str,argv));t=time.monotonic();x=subprocess.run(argv,capture_output=True,env=env,timeout=120)
    for k in ('stdout','stderr'):(a.out/(name+'.'+k)).write_bytes(getattr(x,k))
    row={'name':name,'argv':argv,'exit_code':x.returncode,'elapsed_seconds':time.monotonic()-t,
         'stdout':ref(a.out/(name+'.stdout')),'stderr':ref(a.out/(name+'.stderr'))}
    row['summaries']=[json.loads(s) for s in x.stdout.decode().splitlines() if s.startswith('{')]
    report['steps'].append(row);(a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
    if x.returncode:raise SystemExit(x.returncode)
run('compile',[a.jdk/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','',
 '-cp',os.pathsep.join(map(str,cp)),'-d',classes,*files,*generated])
with zipfile.ZipFile(a.compiled_app) as z:
    names=set(z.namelist())
    assert 'org/trillionnium/hepta/background/ProfilePermissionTransient.class' in names
    assert not any(x.relative_to(classes).as_posix() in names for x in classes.rglob('*.class'))
for name,main,args in [
 ('root-lag','ProfilePermissionRootLagExitHostTest',[fixture]),
 ('original-transient','ProfilePermissionTransientHostTest',[fixture,'synthetic']),
 ('original-state','ProfileStateSettleHostTest',[fixture]),
 ('original-cookie-exit','ProfilePermissionLaunchCookieExitHostTest',[fixture,a.out/'COOKIE.json']),
 ('original-physical-fence','PhysicalDisplayFenceHostTest',[])]:
    run(name,[a.jdk/'bin/java','-cp',os.pathsep.join(map(str,[classes,*cp])),
              'org.trillionnium.hepta.background.'+main,*args])
assert report['inputs']==[ref(x) for x in inputs]
totals=[s for row in report['steps'][1:] for s in row['summaries'] if 'cases' in s and 'assertions' in s]
assert len(totals)==5 and sum(s['cases'] for s in totals)==288 and sum(s['assertions'] for s in totals)==3487
report.update(passed=True,cases=288,assertions=3487,inputs_unchanged=True)
(a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps({'passed':True,'cases':288,'assertions':3487,'phone_operations':0}))
