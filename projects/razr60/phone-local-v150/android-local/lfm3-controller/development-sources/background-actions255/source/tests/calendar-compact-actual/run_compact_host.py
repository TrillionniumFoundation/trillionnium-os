#!/usr/bin/env python3
"""Original GUI157 failure -> unchanged native rejection and compact159 pure contracts. No phone/model."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile
from pathlib import Path
p=argparse.ArgumentParser()
for name in ('source','compiled-app','baseline-app','out','task','settings','diagnostic'):p.add_argument('--'+name,type=Path,required=True)
a=p.parse_args();out=a.out.resolve();out.mkdir(exist_ok=False,parents=True);classes=out/'test-classes';classes.mkdir()
T=Path('/home/qq/hepta-razr-941a-20261205');B=Path('/home/qq/hepta-razr-20261207-6a4173')
J=T/'toolchains-audit-r1/jdk-17.0.21+9';A=T/'toolchain-android-r1/platform-api36/android-36/android.jar';D=T/'candidate149-integrated-r1';Q=T/'toolchains-audit-r1/json-20240303.jar'
pins=json.loads((a.source/'native/calendar-ocr-runtime-pins.json').read_text());jars=[D/'ocr-java'/Path(v['path']).name for v in pins['java_jars']]
def ref(p):
 p=p.resolve();b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def refs(ps):return [ref(x) for x in sorted(set(ps))]
test=Path(__file__).resolve().parent/'CalendarCompactActualInputsReplay.java'
helper=a.source/'tests/calendar-transcription-actual/CalendarTranscriptionActualInputsReplay.java'
tasks=[x for x in a.task.iterdir() if x.is_file()];diagnostics=[x for x in a.diagnostic.parents[4].rglob('*') if x.is_file()]
assert len(tasks)==51 and len(diagnostics)==34,'exact original task and diagnostic export memberships'
assert ref(a.task/'result.json')['sha256']=='776dc4b0434e59c2d4638ff3cc57b0013fd7e3d886b8d110e22a4ed67f351527'
assert ref(a.diagnostic/'raw.txt')['sha256']=='d43acfcfe1d9e1cdcbce76d757bb14d60bc0414633251f4b54f9750637eac23b'
assert ref(a.diagnostic/'native-result.json')['sha256']=='f44084ea6184297a3247853fbf1ff48f574b407484d06d01a32af39f9238d05c'
assert ref(a.settings)['sha256']=='520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248'
originals=refs(tasks+diagnostics+[a.settings,a.baseline_app,A,Q,D/'compile-only-window-infos.jar',*jars])
sources=sorted((a.source/'src').rglob('*.java'));assert len(sources)==300
source_refs=refs(sources);code_refs=refs([test,helper]);jar=ref(a.compiled_app)
unchanged=['NativeCalendarDateEnvelope.java','VlmInferenceAdapter.java','VlmResultContract.java','LocalRuntimeConfig.java']
for name in unchanged:
 rel=Path('src/org/trillionnium/hepta/local')/name
 assert (a.source/rel).read_bytes()==(B/'integration158/source'/rel).read_bytes(),'unchanged original capture/receipt/runtime '+name
for rel in ('native/vlm-worker/native/vlm-worker.cpp','native/vlm-worker/native/admission.h'):
 assert (a.source/rel).read_bytes()==(B/'integration158/source'/rel).read_bytes(),'unchanged native token/deadline admission'
report={'schema':'hepta.calendar-compact159-actual-gui-qualification.v1','passed':False,'stages':[],
        'actual_task_files':len(tasks),'actual_diagnostic_files':len(diagnostics),'originals':originals,'production_sources':source_refs,
        'test_sources':code_refs,'compiled_app':jar,'unchanged_capture_receipt_runtime':unchanged,
        'phone_operations':0,'model_execution':False,'actual_business_or_date_success':False,
        'actual_raw_and_failure_receipt_not_rewritten':True,'production_class_override':False,'platform_shadow_classes':False}
def cp(app):return os.pathsep.join(map(str,[classes,Q,app,A,D/'compile-only-window-infos.jar',*jars]))
def run(name,cmd,timeout=90):
 began=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=timeout)
 (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
 report['stages'].append({'name':name,'exit_code':r.returncode,'seconds':time.monotonic()-began,'command':list(map(str,cmd)),
                         'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
 print(json.dumps({'stage':name,'exit_code':r.returncode,'stdout':r.stdout.decode(errors='replace')[-1200:],
                   'stderr':r.stderr.decode(errors='replace')[-5000:] if r.returncode else ''}),flush=True)
 if r.returncode:raise RuntimeError(name+' failed')
try:
 run('javac-tests',[J/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp(a.compiled_app),'-d',classes,helper,test])
 generated={x.relative_to(classes).as_posix() for x in classes.rglob('*.class')}
 with zipfile.ZipFile(a.compiled_app) as z:assert not generated.intersection(z.namelist()),'test cannot shadow production'
 assert not any(x.startswith(('android/','org/json/')) for x in generated),'no platform class shadow'
 for mode,app in (('baseline',a.baseline_app),('candidate',a.compiled_app)):
  result=out/(mode.upper()+'.json')
  run(mode,[J/'bin/java','-Xmx1g','-cp',cp(app),'org.trillionnium.hepta.local.CalendarCompactActualInputsReplay',mode,result,a.task,a.settings,a.diagnostic,a.diagnostic])
  report[mode]=json.loads(result.read_text());assert report[mode]['passed']
 assert originals==refs(tasks+diagnostics+[a.settings,a.baseline_app,A,Q,D/'compile-only-window-infos.jar',*jars])
 assert source_refs==refs(sources) and code_refs==refs([test,helper]) and jar==ref(a.compiled_app)
 report['all_originals_sources_and_artifacts_unchanged']=True;report['passed']=True
except BaseException as e:report['error']=repr(e)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),'result':ref(out/'RESULT.json'),
                  'baseline':[report.get('baseline',{}).get('cases'),report.get('baseline',{}).get('assertions')],
                  'candidate':[report.get('candidate',{}).get('cases'),report.get('candidate',{}).get('assertions')]}),flush=True)
sys.exit(0 if report['passed'] else 1)
