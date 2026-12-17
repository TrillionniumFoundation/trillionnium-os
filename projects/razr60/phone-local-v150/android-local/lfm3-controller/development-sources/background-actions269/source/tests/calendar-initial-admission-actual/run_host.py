#!/usr/bin/env python3
"""Compile complete production sources and replay fixed 164 inputs. Host only."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
p=argparse.ArgumentParser()
for n in ('source','baseline-app','out','task','settings-xml'):p.add_argument('--'+n,type=Path,required=True)
p.add_argument('--compiled-app',type=Path)
a=p.parse_args();s=a.source.resolve();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
here=Path(__file__).resolve().parent;test=here/'CalendarInitialAdmissionActualReplay.java'
P=Path('/home/qq/hepta-razr-941a-20261205');J=P/'toolchains-audit-r1/jdk-17.0.21+9';A=P/'toolchain-android-r1/platform-api36/android-36/android.jar'
D=P/'candidate149-integrated-r1';Q=P/'toolchains-audit-r1/json-20240303.jar'
deps=[A,D/'compile-only-window-infos.jar',*[D/'ocr-java'/x for x in ('ppocr6-sync-engine.jar','opencv453-ocr.jar','onnxruntime-android-1.21.1.jar','kotlin-stdlib-2.1.0.jar','annotations-23.0.0.jar')]]
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def refs(paths):return [ref(x) for x in sorted(set(paths))]
base='ed10ab47b5c64008d148f8f62b0452dc3190405e'
def original(rel):return subprocess.check_output(['git','-C',str(s),'show',base+':'+rel])
S='src/org/trillionnium/hepta/local/'
session=(s/(S+'NativeAppSession.java')).read_text();controller=(s/(S+'LocalTaskController.java')).read_text()
baseline_session=original(S+'NativeAppSession.java').decode()
def section(t,start,end):return t[t.index(start):t.index(end,t.index(start)+len(start))]
guard=section(session,'    private void requireCalendarOffer(', '    /** Post-model identity')
assert guard==section(baseline_session,'    private void requireCalendarOffer(', '    /** Post-model identity'),'full admission gate unchanged'
off=section(session,'    CalendarOffer offerCalendarDate(', '    private void requireCalendarOffer(')
assert 'live();verifyInstalled();' not in off and off.count('offer.requireForGrammar(frame)')==1
assert off.index('calendarDateOffer=offer')<off.index('offer.requireForGrammar(frame)')<off.index('journal.write')
protected=['NativeCalendarDateEnvelope.java','NativeCalendarDateProjection.java','NativeCalendarDateProtocol.java','NativeCalendarDateIntent.java',
 'NativeCalendarOcrEvidence.java','HeptaAccessibilityService.java','BackgroundSession.java']
for leaf in protected:assert (s/(S+leaf)).read_bytes()==original(S+leaf),leaf
for leaf in ['BackgroundDisplayBroker.java','InputChannelIsolation.java']:
 rel='src/org/trillionnium/hepta/background/'+leaf;assert (s/rel).read_bytes()==original(rel),leaf
roundtext=section(controller,'    private CalendarRound runNativeCalendarRound(', '    /** Synchronous local recognition')
assert roundtext.index('CalendarPhaseTiming.OFFER_BEGIN')<roundtext.index('offer=nativeTask.offerCalendarDate')<roundtext.index('CalendarPhaseTiming.OFFER_END')<roundtext.index('calendarTiming.end()')
assert 'calendar_offer_begin' in controller and 'calendar_offer_end' in controller
files=sorted(x for x in a.task.iterdir() if x.is_file())
assert a.task.name=='e5a19f4eee864538890121bd4e2e339c' and len(files)==46
assert ref(a.task/'result.json')['sha256']=='1b3073c977d57a95d18d478f8f8dfa32c36bd8c3205216b8a28904df3b8736d1'
assert ref(a.settings_xml)['sha256']=='f681b911e56dfadf61eb33a6e0ce6671325558d0b136c78d0b887622af947bed'
settings=ET.fromstring(a.settings_xml.read_bytes()).find("string[@name='settings']").text
assert json.loads(settings)['sha256']=='cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347'
settings_path=out/'actual-settings.json';settings_path.write_text(settings,encoding='utf-8')
originals=refs(files+[a.settings_xml,a.baseline_app,Q,*deps])
sources=sorted((s/'src').rglob('*.java'));source_refs=refs(sources)
old_ports=s/'tests/automatic-start-lifecycle/ports'
ports=[old_ports/'android/os/Process.java',*[old_ports/('android/system/'+x+'.java') for x in ('Os','StructStat','OsConstants','ErrnoException')],here/'ports/android/os/SystemClock.java']
test_refs=refs([test,Path(__file__),*ports])
report={'schema':'hepta.calendar-initial-admission-qualification.v1','passed':False,'base_head':base,'stages':[],
 'originals':originals,'production_source_count':len(sources),'production_sources':source_refs,'test_sources':test_refs,
 'source_checks':{'entire_complete_initial_admission_gate_unchanged':True,'complete_verifier_before_journal_and_return':True,
 'sole_offer_reserved_before_final_validation':True,'capture_action_and_input_isolation_contracts_unchanged':True,'offer_timing_is_memory_only':True},
 'phone_operations':0,'full_android_pm_verifier_executed':False,'phone_performance_measured':False,
 'historical_result_remains_failed':True}
def stage(name,cmd,timeout=120):
 start=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=timeout)
 (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
 report['stages'].append({'name':name,'exit_code':r.returncode,'seconds':time.monotonic()-start,'argv':list(map(str,cmd)),
  'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
 print(json.dumps({'stage':name,'exit_code':r.returncode,'stdout':r.stdout.decode(errors='replace')[-400:],
  'stderr':r.stderr.decode(errors='replace')[-6000:] if r.returncode else ''}),flush=True)
 if r.returncode:raise RuntimeError(name+' failed')
try:
 if a.compiled_app:app=a.compiled_app.resolve()
 else:
  prod=out/'production-classes';prod.mkdir()
  stage('compile-complete-production',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','',
     '-cp',os.pathsep.join(map(str,[a.baseline_app,*deps])),'-d',prod,*sources],180)
  app=out/'compiled-app.jar'
  with zipfile.ZipFile(app,'w',zipfile.ZIP_DEFLATED) as z:
   for f in sorted(prod.rglob('*.class')):z.write(f,f.relative_to(prod).as_posix())
 report['compiled_app']=ref(app);classes=out/'test-classes';classes.mkdir()
 cp=lambda jar:os.pathsep.join(map(str,[classes,Q,jar,*deps]))
 stage('compile-tests',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','',
   '-cp',cp(app),'-d',classes,*ports,test])
 generated={f.relative_to(classes).as_posix() for f in classes.rglob('*.class')}
 with zipfile.ZipFile(app) as z:assert not generated.intersection(z.namelist()),'no production class override'
 for mode,jar in [('baseline',a.baseline_app),('candidate',app)]:
  dest=out/(mode.upper()+'.json')
  stage(mode,[J/'bin/java','--add-opens=java.base/java.io=ALL-UNNAMED','-Djava.awt.headless=true','-Dhost.uid='+str(os.getuid()),
   '-Xmx768m','-cp',cp(jar),'org.trillionnium.hepta.local.CalendarInitialAdmissionActualReplay',mode,dest,a.task,settings_path,out/(mode+'-work')])
  report[mode]=json.loads(dest.read_text());assert report[mode]['passed']
 assert originals==refs(files+[a.settings_xml,a.baseline_app,Q,*deps]) and source_refs==refs(sources) and test_refs==refs([test,Path(__file__),*ports])
 report['originals_sources_and_test_inputs_unchanged']=True;report['passed']=True
except BaseException as e:report['error']=repr(e)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),'result':ref(out/'RESULT.json'),
 'baseline':[report.get('baseline',{}).get('cases'),report.get('baseline',{}).get('assertions')],
 'candidate':[report.get('candidate',{}).get('cases'),report.get('candidate',{}).get('assertions')]}),flush=True)
sys.exit(0 if report['passed'] else 1)
