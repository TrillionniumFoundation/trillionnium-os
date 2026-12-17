#!/usr/bin/env python3
"""Compile production or use the exact merged JAR, then replay immutable 165 inputs.
No phone, model execution, external request, business action or live proof creation."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
p=argparse.ArgumentParser()
for n in ('source','baseline-app','out','task','settings-xml','request'):p.add_argument('--'+n,type=Path,required=True)
p.add_argument('--compiled-app',type=Path)
a=p.parse_args();s=a.source.resolve();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
here=Path(__file__).resolve().parent;test=here/'CalendarGridAnchorsActualReplay.java'
helper=s/'tests/calendar-transcription-actual/CalendarTranscriptionActualInputsReplay.java'
P=Path('/home/qq/hepta-razr-941a-20261205');J=P/'toolchains-audit-r1/jdk-17.0.21+9';A=P/'toolchain-android-r1/platform-api36/android-36/android.jar'
D=P/'candidate149-integrated-r1';Q=P/'toolchains-audit-r1/json-20240303.jar'
deps=[A,D/'compile-only-window-infos.jar',*[D/'ocr-java'/x for x in ('ppocr6-sync-engine.jar','opencv453-ocr.jar','onnxruntime-android-1.21.1.jar','kotlin-stdlib-2.1.0.jar','annotations-23.0.0.jar')]]
BASE='fc27ba2096316f06cdd4c3061035889018315ec2'
def ref(path):
 path=Path(path).resolve();b=path.read_bytes();return {'path':str(path),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def refs(paths):return [ref(x) for x in sorted(set(paths))]
def original(rel):return subprocess.check_output(['git','-C',str(s),'show',BASE+':'+rel])
def section(text,start,end):return text[text.index(start):text.index(end,text.index(start)+len(start))]
S='src/org/trillionnium/hepta/local/'
session=(s/(S+'NativeAppSession.java')).read_text();controller=(s/(S+'LocalTaskController.java')).read_text()
protocol=(s/(S+'NativeCalendarDateProtocol.java')).read_text()
ocr=(s/(S+'NativeCalendarOcrEvidence.java')).read_text();oldocr=original(S+'NativeCalendarOcrEvidence.java').decode()
# Only the bounded presentation block gains slot coordinates. All original
# provenance checks, whole-box assignment and rejection authority remain exact.
oldstart='            org.json.JSONArray namedRows=new org.json.JSONArray();'
newstart='            // These are the existing inner pixel bounds of every original'
assert ocr[:ocr.index(newstart)]==oldocr[:oldocr.index(oldstart)],'original complete OCR validation and box assignment unchanged'
ocrtail='            snapshotSha256=sha(snapshotUtf8);snapshotBytes=snapshotUtf8.length;'
assert ocr[ocr.index(ocrtail):]==oldocr[oldocr.index(ocrtail):],'original OCR requireFor/target veto/datePixelBands/evidence unchanged'
oldsession=original(S+'NativeAppSession.java').decode();oldcontroller=original(S+'LocalTaskController.java').decode()
for start,end in [('    CalendarOffer offerCalendarDate(','    private void requireCalendarOffer('),
                  ('    private void requireCalendarOffer(','    /** Post-model identity')]:
 assert section(session,start,end)==section(oldsession,start,end),'complete original initial admission gate unchanged'
for leaf in ('NativeCalendarDateEnvelope.java','NativeCalendarDateProjection.java','NativeCalendarDateIntent.java',
             'VlmInferenceAdapter.java','VlmResultContract.java','ConservativeTokenBudget.java','LocalRuntimeConfig.java',
             'HeptaAccessibilityService.java','BackgroundSession.java'):
 assert (s/(S+leaf)).read_bytes()==original(S+leaf),'unchanged authority/capture/runtime '+leaf
for rel in ('src/org/trillionnium/hepta/background/InputChannelIsolation.java',
            'src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java',
            'native/vlm-worker/native/vlm-worker.cpp','native/vlm-worker/native/admission.h'):
 assert (s/rel).read_bytes()==original(rel),'unchanged input/native token admission '+rel
tail='    /** Consumes the sole local protocol claim'
oldprotocol=original(S+'NativeCalendarDateProtocol.java').decode()
assert protocol[protocol.index(tail):]==oldprotocol[oldprotocol.index(tail):],'fresh claim/grammar path unchanged'
registration=section(session,'        synchronized CalendarModelRequest registerModelReply()','        private long requireArrivalDeadline(')
assert registration.index('actual.accepted.requireBound')<registration.index('session.usedRuns.add')<registration.index('protocol.proposeRecorded')<registration.index('originalOcr.requireConsistent')
assert registration.index('session.journal.write(leaf,value)')<registration.index('requireArrivalDeadline(actual,actual.receivedElapsed);',registration.index('session.journal.write(leaf,value)'))
callback=section(session,'        synchronized VlmInferenceAdapter.AcceptedRequestCallback modelCallback(', '        /** Keep the original task router')
assert 'journal.write' not in callback and '.parse(' not in callback,'callback retains no parsing or file IO'
assert protocol.index('journal.write("native-calendar-model-raw-')<protocol.index('intent=NativeCalendarDateIntent.parse')
roundstart='    private CalendarRound runNativeCalendarRound('
roundend='        NativeAppSession.CalendarPermit permit=null;'
assert section(controller,roundstart,roundend)==section(oldcontroller,roundstart,roundend),'no new work before initial admission'
roundtext=section(controller,roundstart,'    /** Synchronous local recognition')
assert roundtext.index('calendarTiming.end()')<roundtext.index('long gridStarted')<roundtext.index('offer.bindOriginalOcr')<roundtext.index('long promptCompleted')
taskfiles=sorted(x for x in a.task.iterdir() if x.is_file());requestfiles=sorted(x for x in a.request.iterdir() if x.is_file())
assert len(taskfiles)==49 and len(requestfiles)==17,'complete actual membership'
assert ref(a.task/'result.json')['sha256']=='95d143ac53c577ea38e8abdadbac6d80a89583cf4e72cdb414665ccaa439fb54'
assert ref(a.request/'raw.txt')['sha256']=='14c75c09c314d33bf93491f948edcf9a4b2f5b301738c54412102af762265a7c'
assert ref(a.request/'screen.png')['sha256']=='35a28142c05cebf1a4d9880bc9831f78940a173da151d67d4f9397dc7655217a'
assert ref(a.baseline_app)['sha256']=='a6c1ca9b6d10407b4c47c9519544c1e6d673318787ae8dce311d34b3cdd7c09d'
assert ref(a.settings_xml)['sha256']=='f681b911e56dfadf61eb33a6e0ce6671325558d0b136c78d0b887622af947bed'
settings=ET.fromstring(a.settings_xml.read_bytes()).find("string[@name='settings']").text
assert json.loads(settings)['sha256']=='cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347'
settings_path=out/'actual-settings.json';settings_path.write_text(settings,encoding='utf-8')
old_ports=s/'tests/automatic-start-lifecycle/ports'
ports=[old_ports/'android/os/Process.java',*[old_ports/('android/system/'+x+'.java') for x in ('Os','StructStat','OsConstants','ErrnoException')],
 s/'tests/calendar-initial-admission-actual/ports/android/os/SystemClock.java']
originals=refs(taskfiles+requestfiles+[a.settings_xml,a.baseline_app,Q,*deps])
sources=sorted((s/'src').rglob('*.java'));assert len(sources)>=305
source_refs=refs(sources);test_refs=refs([test,helper,Path(__file__),*ports])
report={'schema':'hepta.calendar-grid-anchors-qualification.v1','passed':False,'base_head':BASE,
 'source_head':subprocess.check_output(['git','-C',str(s),'rev-parse','HEAD'],text=True).strip(),'stages':[],
 'originals':originals,'production_source_count':len(sources),'production_sources':source_refs,'test_sources':test_refs,
 'actual_task_files':len(taskfiles),'actual_request_files':len(requestfiles),
 'source_checks':{'entire_initial_admission_gate_unchanged':True,'no_new_work_before_initial_admission':True,
  'actual_opaque_proof_checked_before_raw_recording':True,'raw_persisted_before_semantic_parse':True,
  'actual_callback_has_no_parse_or_file_io':True,'arrival_deadline_rechecked_after_raw_file_io':True,
  'spacing_target_ocr_fresh_claim_input_permit_and_native_token_gates_unchanged':True,
  'entire_original_ocr_validation_assignment_and_rejection_authority_unchanged':True},
 'phone_operations':0,'model_execution':False,'full_android_binder_lifecycle_executed':False,
 'historical_failed_model_output_not_corrected':True,'actual_new_model_prompt_success_verified':False}
def stage(name,cmd,timeout=180):
 start=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=timeout)
 (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
 report['stages'].append({'name':name,'exit_code':r.returncode,'seconds':time.monotonic()-start,'argv':list(map(str,cmd)),
  'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
 print(json.dumps({'stage':name,'exit_code':r.returncode,'stdout':r.stdout.decode(errors='replace')[-700:],
  'stderr':r.stderr.decode(errors='replace')[-9000:] if r.returncode else ''}),flush=True)
 if r.returncode:raise RuntimeError(name+' failed')
try:
 if a.compiled_app:app=a.compiled_app.resolve()
 else:
  prod=out/'production-classes';prod.mkdir()
  stage('compile-complete-production',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','',
   '-cp',os.pathsep.join(map(str,[a.baseline_app,*deps])),'-d',prod,*sources])
  app=out/'compiled-app.jar'
  with zipfile.ZipFile(app,'w',zipfile.ZIP_DEFLATED) as z:
   for f in sorted(prod.rglob('*.class')):z.write(f,f.relative_to(prod).as_posix())
 report['compiled_app']=ref(app);classes=out/'test-classes';classes.mkdir()
 cp=lambda jar:os.pathsep.join(map(str,[classes,Q,jar,*deps]))
 stage('compile-tests',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','',
  '-cp',cp(app),'-d',classes,*ports,helper,test])
 generated={f.relative_to(classes).as_posix() for f in classes.rglob('*.class')}
 with zipfile.ZipFile(app) as z:assert not generated.intersection(z.namelist()),'no production class override'
 assert not any(x.startswith('org/json/') for x in generated),'no JSON parser override'
 for mode,jar in [('baseline',a.baseline_app),('candidate',app)]:
  dest=out/(mode.upper()+'.json')
  stage(mode,[J/'bin/java','--add-opens=java.base/java.io=ALL-UNNAMED','-Djava.awt.headless=true','-Dhost.uid='+str(os.getuid()),
   '-Xmx768m','-cp',cp(jar),'org.trillionnium.hepta.local.CalendarGridAnchorsActualReplay',mode,dest,a.task,settings_path,a.request,out/(mode+'-work'),s])
  report[mode]=json.loads(dest.read_text());assert report[mode]['passed']
 assert originals==refs(taskfiles+requestfiles+[a.settings_xml,a.baseline_app,Q,*deps])
 assert source_refs==refs(sources) and test_refs==refs([test,helper,Path(__file__),*ports]) and report['compiled_app']==ref(app)
 report['all_originals_sources_and_artifacts_unchanged']=True;report['passed']=True
except BaseException as e:report['error']=repr(e)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),'result':ref(out/'RESULT.json'),
 'baseline':[report.get('baseline',{}).get('cases'),report.get('baseline',{}).get('assertions')],
 'candidate':[report.get('candidate',{}).get('cases'),report.get('candidate',{}).get('assertions')]}),flush=True)
sys.exit(0 if report['passed'] else 1)
