#!/usr/bin/env python3
"""Exact161 historical freshness +162 private verification capability; host only."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile
from pathlib import Path
p=argparse.ArgumentParser()
for n in ('source','compiled-app','baseline-app','out','task'):p.add_argument('--'+n,type=Path,required=True)
a=p.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False);classes=out/'test-classes';classes.mkdir()
B=Path('/home/qq/hepta-razr-20261207-6a4173');P=Path('/home/qq/hepta-razr-941a-20261205')
J=P/'toolchains-audit-r1/jdk-17.0.21+9';A=P/'toolchain-android-r1/platform-api36/android-36/android.jar';D=P/'candidate149-integrated-r1'
Q=P/'toolchains-audit-r1/json-20240303.jar';jars=[D/'ocr-java'/n for n in ['ppocr6-sync-engine.jar','opencv453-ocr.jar','onnxruntime-android-1.21.1.jar','kotlin-stdlib-2.1.0.jar','annotations-23.0.0.jar']]
test=Path(__file__).resolve().with_name('CalendarPreparationVerificationReplay.java')
def ref(p):
 p=p.resolve();b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def refs(ps):return [ref(x) for x in sorted(set(ps))]
files=sorted(x for x in a.task.iterdir() if x.is_file())
assert a.task.name=='4d555c48a521446185e8f4c9065dd4ff' and len(files)==59
pins={'result.json':'7f1c1c4167d19477d3aba17f5d024e7a029ab8dc15db33f6dae4ad978093c26c',
'initial-failure.json':'b21bcae04feb5ef82a62e90fc31de93896a8afbbde1f14303c56ab8205c1fefd',
'step-03-action.json':'c1b4377bc109c755c90e289ff56382a8021290e4774edeff8e480d096f414c32',
'native-calendar-input-attempt.json':'df5245aa4f34839cbc56f3145b8f64deb8f4c102ce1c06973761affc8e393598',
'native-calendar-permit-attempt.json':'26b014ce4bb59a5e23c80a6758531133af461368b3b80605f7a7a38d5a3b50df',
'native-calendar-fresh-read-attempt.json':'e20506486cb0eca587db3c9103a780e53cbfa8384303b737bcecc249126bb1b5',
'native-calendar-fresh-frame-7dbd0a9bb5904f8790cd3c141959d6a0.json':'eb96a334ec659f112551e3280dcf96645c113c6d6b1e4988b3e4bf88dcdf2c70',
'7dbd0a9bb5904f8790cd3c141959d6a0.png':'298539070a768b0fe4dba6ad2ff89796a20eacc0ebfbd206845b5f0eef284837'}
for leaf,sha in pins.items():assert ref(a.task/leaf)['sha256']==sha,leaf
S=a.source/'src/org/trillionnium/hepta/local';base=B/'integration161/source/src/org/trillionnium/hepta/local'
prod=[S/'NativeAppSession.java',S/'HeptaAccessibilityService.java']
source_pins={'NativeAppSession.java':'1d74194ed595ca2ebf7b1667f96938ce2d01f6b1e00f6cfb5d714903a5808186',
'HeptaAccessibilityService.java':'b14da2217f0bdbff89754e92af94f88e44cd19cc8a87589654e239e7ed05d931'}
for f in prod:assert ref(f)['sha256']==source_pins[f.name],f.name
# The frozen candidate sources are audited separately from the supplied final integrated JAR.
# Actual Java guards below run exclusively from that JAR; no production/platform overrides.
session=prod[0].read_text();service=prod[1].read_text()
unchanged=['NativeCalendarDateEnvelope.java','NativeCalendarDateProjection.java','NativeCalendarDateProtocol.java',
'NativeCalendarDateIntent.java','NativeCalendarOcrEvidence.java','BackgroundSession.java','LocalTaskController.java']
for name in unchanged:assert (S/name).read_bytes()==(base/name).read_bytes(),'unchanged deadline/parser/send source '+name
def section(text,start,end):
 x=text.index(start);y=text.index(end,x+len(start));return text[x:y]
accept=section(session,'acceptFreshObservation(', 'private static void requireFreshAt')
assert 'requireOriginal(session,background)' not in accept and accept.count('requirePublicationOwner(session,background,')==2
read=section(service,'NativeCalendarDateEnvelope readEnvelope(', 'Map<String,Object> evidence(')
assert 'read.requireOriginal' not in read and 'read.requirePublicationOwner' in read
final=section(session,'void requireInputOriginal(', 'private Map<String,Object> inputValues')
required=['inputOriginalVerificationAttempted=true','actual.requirePermitProducer(this,false)','requireForAction(read.session,read.background)',
'readRecord("native-calendar-permit-attempt.json",attempt)','readRecord("native-calendar-input-attempt.json",inputRecord)',
'long verified=read.model.offer.requireArrivalDeadline','requireInputPure(actionProducer,actual,verified)',
'inputOriginalVerification=new VerifiedInput']
ix=[final.index(x) for x in required];assert ix==sorted(ix) and 'catch(Exception refused){close();throw refused;}' in final
assert session.count('new VerifiedInput(')==1
for name in ('beginBrokerCall','requireBeforeSend'):
 sec=section(service,('Map<String,Object> '+name+'(') if name=='beginBrokerCall' else ('void '+name+'('),
             ('void requireBeforeSend(') if name=='beginBrokerCall' else ('private synchronized void workerDrained('))
 assert 'permit.requireVerifiedInputForSend' in sec
run=section(service,'private void runNativeCalendarDate(', 'private ')
seq=['input.prepare()','requireCalendarInputGraph(work,permit,input)','permit.requireInputOriginal(input)',
'enterActionEffect(work)','input.requirePermitProducer(permit,true)','work.background.performCalendarDate(input,work.cancel)']
order=[run.index(x) for x in seq];assert order==sorted(order)
# No production authority method is duplicated by host fixture classes.
originals=refs(files+[a.baseline_app,A,Q,D/'compile-only-window-infos.jar',*jars])
source_refs=refs(prod+[S/x for x in unchanged]);code_refs=refs([test,Path(__file__)]);jar=ref(a.compiled_app)
report={'schema':'hepta.calendar-preparation162-qualification.v1','passed':False,'stages':[],
'actual_task_files':len(files),'originals':originals,'source_files':source_refs,'test_sources':code_refs,'compiled_app':jar,
'phone_operations':0,'platform_shadows':False,'production_class_overrides':False,
'positive_scope':'exact historical full31-node Frame/window clock through production pure requireFreshAt; authored private seal boundaries only',
'full_original_pm_verifier_executed':False,'live_action_or_socket_executed':False,'actual_business_success':False,
'timing_improvement_measured':False,'source_wiring_checks':{'three_preparation_full_rpcs_removed':True,'one_real_post_graph_full_verification':True,
'two_original_send_gates_require_same_seal':True,'full_original_profile_policy_send_and_2s_8s_bounds_preserved':True}}
def cp(app):return os.pathsep.join(map(str,[classes,Q,app,A,D/'compile-only-window-infos.jar',*jars]))
def runstage(name,cmd):
 began=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=60)
 (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
 report['stages'].append({'name':name,'exit_code':r.returncode,'seconds':time.monotonic()-began,'argv':list(map(str,cmd)),
 'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
 print(json.dumps({'stage':name,'exit_code':r.returncode,'stdout':r.stdout.decode(errors='replace')[-1000:],
 'stderr':r.stderr.decode(errors='replace')[-5000:] if r.returncode else ''}),flush=True)
 if r.returncode:raise RuntimeError(name+' failed')
try:
 runstage('compile-tests',[J/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp(a.compiled_app),'-d',classes,test])
 generated={x.relative_to(classes).as_posix() for x in classes.rglob('*.class')}
 with zipfile.ZipFile(a.compiled_app) as z:assert not generated.intersection(z.namelist()),'no production class shadow'
 assert not any(x.startswith(('android/','org/json/')) for x in generated)
 for mode,app in [('baseline',a.baseline_app),('candidate',a.compiled_app)]:
  dest=out/(mode.upper()+'.json')
  runstage(mode,[J/'bin/java','-Xmx512m','-cp',cp(app),'org.trillionnium.hepta.local.CalendarPreparationVerificationReplay',mode,dest,a.task,a.source])
  report[mode]=json.loads(dest.read_text());assert report[mode]['passed']
 assert originals==refs(files+[a.baseline_app,A,Q,D/'compile-only-window-infos.jar',*jars])
 assert source_refs==refs(prod+[S/x for x in unchanged]) and code_refs==refs([test,Path(__file__)]) and jar==ref(a.compiled_app)
 report['originals_sources_and_artifacts_unchanged']=True;report['passed']=True
except BaseException as e:report['error']=repr(e)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),'result':ref(out/'RESULT.json'),
'baseline':[report.get('baseline',{}).get('cases'),report.get('baseline',{}).get('assertions')],
'candidate':[report.get('candidate',{}).get('cases'),report.get('candidate',{}).get('assertions')]}),flush=True)
sys.exit(0 if report['passed'] else 1)
