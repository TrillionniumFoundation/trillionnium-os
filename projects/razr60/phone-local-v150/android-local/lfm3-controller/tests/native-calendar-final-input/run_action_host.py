#!/usr/bin/env python3
"""Current actual private calendar ActionWork/final fence with explicit host IO ports.
Runs no historical standalone suite and no Phone/model. Old generation code is
reused only to extract current complete members; optional unrelated routes refuse.
"""
import argparse,ast,hashlib,importlib.util,json,os,subprocess,sys,time,traceback,textwrap
from pathlib import Path
sys.dont_write_bytecode=True
HERE=Path(__file__).resolve().parent
JDK=Path('/home/alex/hepta-razr-resume-20261121-c98f4b30-r1/toolchains/temurin17.0.21-r1/extracted/jdk-17.0.21+9')
JAR=Path('/home/alex/hepta-model-runtime-20261127-model-r1/json-20240303.jar')
P=Path('src/org/trillionnium/hepta/local')
def need(v,m):
 if not v:raise ValueError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def mod(p,n):
 s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def write(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as f:f.write(b if isinstance(b,bytes) else b.encode())
def save(p,v):write(p,json.dumps(v,ensure_ascii=False,indent=2,allow_nan=False)+'\n')
def once(t,a,b):
 need(t.count(a)==1,'one fixed source splice '+a[:80]);return t.replace(a,b,1)
def main():
 ap=argparse.ArgumentParser()
 for k in ('source','output','base-source'):ap.add_argument('--'+k,type=Path,required=True)
 a=ap.parse_args();S=a.source.resolve();O=a.output.resolve();B=a.base_source.resolve();O.mkdir(parents=True,exist_ok=False)
 report=dict(schema='hepta.calendar083.final-input-production-gate.v1',all_pass=False,stages=[],phone_operations=0,model_executions=0,
 synthetic_pixel_capture=True,synthetic_lifecycle_authority=True,synthetic_clock_costs_not_device_performance=True)
 originals=[];paths=[];tools=[JDK/'bin/java',JDK/'bin/javac',JDK/'lib/modules',JDK/'lib/ct.sym',JAR,Path(sys.executable).resolve()]
 try:
  generator=S/'tests/native-calendar-date-actions/run_host.py';g=mod(generator,'calendar083_action_generator')
  text=generator.read_text();need(sha(text.encode())=='c952139b2daea9d8671609965b3ca9f8a89fe399e542e91ffa5d6a4b531b580d','fixed existing extraction generator')
  start=text.index("  helper=S/'tests/native-calendar-date-model/run_host.py';")
  end=text.index("  report['source_inputs_before']=",start)
  prefix='if True:\n'+text[start:end]
  ns=dict(g.__dict__);ns.update(S=S,O=O,report=report,originals=originals,__file__=str(generator))
  exec(compile(prefix,str(generator)+'#current-member-generation','exec'),ns)
  paths=list(ns['paths']);originals=list(ns['originals']);selected={ns['base'].classname(p):p for p in paths}
  # Reuse the canonical081/082 fixture ABI extension. Exactly the enclosing
  # generated path and already-present diagnostic port differ from runtime stage.
  adapter=S/'tests/native-calendar-source-admission/fixture_current.py';at=adapter.read_text()
  need(len(at.encode())==9358 and sha(at.encode())=='809abbb17ef0cd94771ca86291dd9bc4c9eea6249ed546bd6b71e4c45bdf5637','fixed actual canonical closure')
  at=at.replace("O/'runtime-bridge/","O/'fresh-bridge/")
  begin=at.index(' # The visual runtime fixture never supplies')
  finish=at.index(" h=O/'fresh-bridge/",begin)
  at=at[:begin]+at[finish:]
  stale='    private void recordXiaomiInitialGraphStale('
  begin=at.index(stale);finish=at.index('\n    }\n',begin)+len('\n    }\n')
  at=at[:begin]+at[finish:]
  ans={'__file__':str(adapter)};exec(compile(at,str(adapter)+'#calendar-action-ABI','exec'),ans)
  paths,originals=ans['adapt'](S,O,paths,originals,report)
  service=O/'fresh-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
  st=service.read_text()
  for symbol in ['private boolean xiaomiHomeSamplingProofCurrent(', 'private void requireXiaomiHomeSamplingCapture(', 'private static Map<String,Object> xiaomiHomeSamplingSummary(']:
   need(symbol not in st,'unexpected existing HOME sampling port')
  ports="\n    // Calendar-only host ports: production returns immediately with no HOME\n    // proof. Any entered Xiaomi proof route is explicitly unavailable here.\n    private boolean xiaomiHomeSamplingProofCurrent(ObservationRequest request,Map<String,Object> proof){\n        throw new AssertionError(\"Xiaomi sampling authority is unavailable in this calendar fixture\");\n    }\n    private void requireXiaomiHomeSamplingCapture(ObservationRequest request,ObservationProduct product){\n        if(product.xiaomiHomeSamplingProof==null)return;\n        throw new AssertionError(\"Xiaomi sampling capture is unavailable in this calendar fixture\");\n    }\n    private static Map<String,Object> xiaomiHomeSamplingSummary(Map<String,Object> proof,File path,int bytes,String digest){\n        throw new AssertionError(\"Xiaomi sampling history is unavailable in this calendar fixture\");\n    }\n\n    private void recordXiaomiHomeScreenshotRefusal(ObservationRequest request,ObservationProduct product,Graph after,String reason){\n        if(request.trace==null||request.initialController==null||product==null||product.xiaomiHomeSamplingProof==null)return;\n        throw new AssertionError(\"Xiaomi screenshot diagnostics are unavailable in this calendar fixture\");\n    }\n"
  if 'private void recordXiaomiHomeScreenshotRefusal(' in st:raise RuntimeError('unexpected existing screenshot diagnostic port')
  service.write_text(st[:st.rfind('}')]+ports+'}\n')
  report['xiaomi_sampling_ports']=dict(production_null_proof_noop_preserved=True,nonnull_proof_always_refused=True,generated=ref(service),actual_calendar_members_unchanged=True)
  selected={ns['base'].classname(p):p for p in paths}
  # Fixed compile-only OCR boundary already checked against the actual synchronous
  # engine JAR in the legacy qualification fixture. Never import/execute that
  # runner, and never construct an OCR engine/result in these final-input cases.
  ocr_fixture=S/'tests/qualification-scope/prepare_fixture.py';ocr_fixture_raw=ocr_fixture.read_bytes()
  need(len(ocr_fixture_raw)==76318 and sha(ocr_fixture_raw)=='682e0936019645bbfcb0d8ecd74f556c6e1c8fde304c0ce5c1717e15ddf590c9','fixed actual085 OCR refusal ABI source')
  ocr_literals={}
  for node in ast.walk(ast.parse(ocr_fixture_raw)):
   if isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name) and node.targets[0].id in ('ocr_bridge_ports','ocr_service_ports'):
    name=node.targets[0].id;need(name not in ocr_literals,'one complete fixed OCR ABI literal')
    ocr_literals[name]=ast.literal_eval(node.value)
  need(set(ocr_literals)=={'ocr_bridge_ports','ocr_service_ports'},'both reviewed OCR type boundaries')
  need(sha(ocr_literals['ocr_bridge_ports'].encode())=='2d17197e6d0b2f769d93c69d88afc9baee676d1c04814759cb8fc449136c61c0'
    and sha(ocr_literals['ocr_service_ports'].encode())=='ef8424c8fed7cfb021fe4d92488a49aa4e0f0bb0c5242bcbb10ae2736e14ec7f','whole reviewed OCR ABI literal differs')
  ocr_port=O/'ocr-type-ports/org/trillionnium/hepta/ocr/PpOcrTinyBridge.java';write(ocr_port,ocr_literals['ocr_bridge_ports'])
  need('org.trillionnium.hepta.ocr.PpOcrTinyBridge' not in selected,'one compile-only OCR bridge')
  selected['org.trillionnium.hepta.ocr.PpOcrTinyBridge']=ocr_port
  ocr_value_sources=[]
  for name in ('NativeCalendarOcrCancellation','NativeCalendarOcrEvidence'):
   path=S/P/(name+'.java');key=ns['base'].classname(path)
   need(key not in selected,'one actual OCR value/cancellation source')
   selected[key]=path;originals.append(path);ocr_value_sources.append(ref(path))
  st=service.read_text();need('getApplicationContext(' not in st,'one unavailable Android OCR context port')
  service.write_text(st[:st.rfind('}')]+ocr_literals['ocr_service_ports']+'}\n')
  controller=selected['org.trillionnium.hepta.local.LocalTaskController'];ct=controller.read_text()
  actual_controller=S/P/'LocalTaskController.java';slot='    private NativeCalendarOcrCancellation activeCalendarOcr;\n'
  need(actual_controller.read_text().count(slot)==1 and slot not in ct,'exact actual null-initialized OCR slot declaration')
  controller.write_text(ct[:ct.rfind('}')]+slot+'}\n')
  originals.append(ocr_fixture)
  report['ocr_compile_only_ports']=dict(source=ref(ocr_fixture),bridge=ref(ocr_port),
    bridge_literal_sha256=sha(ocr_literals['ocr_bridge_ports'].encode()),context_literal_sha256=sha(ocr_literals['ocr_service_ports'].encode()),
    actual_value_sources=ocr_value_sources,actual_null_initialized_slot=slot.strip(),
    all_runtime_and_output_constructors_refuse=True,ocr_executed=False,actual_calendar_members_unchanged=True)
  # Compile the unchanged actual production PNG codec; no always-success codec.
  bitmap=S/P/'NativeCalendarDateBitmap.java';selected[ns['base'].classname(bitmap)]=bitmap;originals.append(bitmap)
  bp=selected['android.graphics.Bitmap'];bt=bp.read_text()
  need('static Bitmap createBitmap(' not in bt,'one synthetic Bitmap factory port')
  factory="""
 public static Bitmap createBitmap(int[] argb,int width,int height,Config config){
  if(config!=Config.ARGB_8888||width<=0||height<=0||argb.length!=Math.multiplyExact(width,height))
   throw new IllegalArgumentException("exact synthetic ARGB dimensions required");
  java.awt.image.BufferedImage value=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
  value.setRGB(0,0,width,height,argb,0,width);return new Bitmap(value);
 }
"""
  bp.write_text(bt[:bt.rfind('}')]+factory+'}\n')
  # Explicit synthetic installed-check cost and durable-journal steering ports.
  original_test=S/'tests/native-calendar-date-actions/NativeCalendarDateActionHostTest.java'
  tt=original_test.read_text()
  timing=json.loads((HERE/'ACTUAL-ACTION-TIMING.json').read_bytes())
  fresh_permit=HERE/timing['fixture']['path'];q=ref(fresh_permit)
  need(q['bytes']==timing['fixture']['bytes'] and q['sha256']==timing['fixture']['sha256'],'actual082 complete timing source')
  observed=json.loads(fresh_permit.read_bytes())['protocol_consumption']['fresh_capture']['source_frame']['actual_profile_window']
  need(observed['observed_elapsed_ms']==timing['actual_window_observed_elapsed_ms'] and observed['expires_elapsed_ms']==timing['actual_window_expires_elapsed_ms'],'actual complete window lifetime')
  window_ms=observed['expires_elapsed_ms']-observed['observed_elapsed_ms']
  need(window_ms==3954 and timing['actual_queue_age_ms']==1394,'actual082 known bounded window and queue age')
  tt=once(tt,'profile.fullUid,SystemClock.now,SystemClock.now+1000);','profile.fullUid,SystemClock.now,SystemClock.now+'+str(window_ms)+');')
  originals.extend([HERE/'ACTUAL-ACTION-TIMING.json',fresh_permit])
  report['actual_window_timing_source']=dict(manifest=ref(HERE/'ACTUAL-ACTION-TIMING.json'),original=timing['original'],fixture=q,synthetic_window_port_duration_ms=window_ms)
  tt=once(tt,'        int installedChecks;','        int installedChecks;long installedCostMs;Runnable afterInputJournal;')
  tt=once(tt,'()->{installedChecks++;},','()->{installedChecks++;SystemClock.now+=installedCostMs;},')
  tt=once(tt,'                    if(expireOnSelectionJournal&&"native-calendar-selection-evidence.json".equals(leaf))',
   '                    if("native-calendar-input-attempt.json".equals(leaf)&&afterInputJournal!=null)afterInputJournal.run();\n                    if(expireOnSelectionJournal&&"native-calendar-selection-evidence.json".equals(leaf))')
  test=O/'final-input-fixture/org/trillionnium/hepta/local/NativeCalendarDateActionHostTest.java';write(test,tt)
  selected[ns['base'].classname(test)]=test
  newtest=HERE/'CalendarFinalInputHost.java';selected[ns['base'].classname(newtest)]=newtest
  originals+= [generator,adapter,original_test,newtest,Path(__file__).resolve()]
  report['generation_derivation']=dict(generator=ref(generator),only_current_members_generated=True,old_main_not_executed=True,
    canonical_fixture_adapter=ref(adapter),adapted_function_bytes=len(at.encode()),adapted_function_sha256=sha(at.encode()),
    fixture_original=ref(original_test),fixture_current=ref(test),ports=['synthetic installed-check cost','after actual durable input journal'])
  paths=list(selected.values());originals=list(dict.fromkeys(originals))
  report['source_inputs_before']=[ref(p) for p in originals];report['compile_inputs']=[ref(p) for p in paths];report['tools_before']=[ref(p) for p in tools]
  C=O/'classes';C.mkdir()
  env={**os.environ,'PATH':str(JDK/'bin')+':/usr/bin:/bin','PYTHONDONTWRITEBYTECODE':'1'}
  for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE'):env.pop(k,None)
  def stage(name,args,cwd=O):
   ts=time.monotonic();p=subprocess.run(list(map(str,args)),cwd=cwd,env=env,capture_output=True,timeout=180)
   write(O/(name+'.stdout'),p.stdout);write(O/(name+'.stderr'),p.stderr)
   report['stages'].append(dict(name=name,argv=list(map(str,args)),cwd=str(cwd),exit_code=p.returncode,elapsed_seconds=time.monotonic()-ts,stdout=ref(O/(name+'.stdout')),stderr=ref(O/(name+'.stderr'))))
   need(p.returncode==0,'actual stage failed: '+name)
  stage('compile',[JDK/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',JAR,'-d',C,*paths])
  current=O/'current';current.mkdir()
  stage('current',[JDK/'bin/java','-Djava.awt.headless=true','-cp',str(C)+os.pathsep+str(JAR),'org.trillionnium.hepta.local.CalendarFinalInputHost',current,current/'work',S/'tests/vlm-contract/fixtures/gui-owl-chat-template.jinja'])
  report['current_cases']=json.loads((current/'CASES.json').read_bytes());need(report['current_cases']['all_pass'],'current producer cases')
  # The same cost vector with actual frozen082 NAS and its exact two Service
  # members demonstrates the original repeated-verification refusal. This is a
  # counterfactual host clock exercise, never a rerun of the actual phone task.
  oldnas=B/P/'NativeAppSession.java';oldh=B/P/'HeptaAccessibilityService.java'
  need(ref(oldnas)['sha256']=='93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6','actual frozen082 NAS')
  need(ref(oldh)['sha256']=='6b49cc3109a4f38ee8eaa0d7214e79612de5cf6e12f4294f840d5cb350f6474c','actual frozen082 Service')
  currentH=selected['org.trillionnium.hepta.local.HeptaAccessibilityService'];ht=currentH.read_text();nt=(S/P/'NativeAppSession.java').read_text()
  source_splices=HERE/'final-fence-splices.json';proof=json.loads(source_splices.read_bytes())
  need(proof['base_head']=='53dec89d937022fd69daccdba6186807a47fd2d4' and len(proof['splices'])==5,'five exact original final-fence splices')
  diffs=[]
  for splice in reversed(proof['splices']):
   oldfile=oldnas if splice['path'].endswith('NativeAppSession.java') else oldh
   need(oldfile.read_text().count(splice['before'])==1,'complete original before member in actual082')
   if oldfile==oldnas:nt=once(nt,splice['after'],splice['before'])
   else:ht=once(ht,splice['after'],splice['before'])
   diffs.append(dict(path=splice['path'],old_sha256=sha(splice['before'].encode()),current_sha256=sha(splice['after'].encode())))
  hcopy=O/'counterfactual/org/trillionnium/hepta/local/HeptaAccessibilityService.java';write(hcopy,ht)
  ncopy=O/'counterfactual/org/trillionnium/hepta/local/NativeAppSession.java';write(ncopy,nt)
  beforepaths=dict(selected);beforepaths['org.trillionnium.hepta.local.NativeAppSession']=ncopy;beforepaths['org.trillionnium.hepta.local.HeptaAccessibilityService']=hcopy
  BC=O/'baseline-classes';BC.mkdir();baseline=O/'baseline';baseline.mkdir()
  report['baseline_counterfactual']=dict(actual_native_session=ref(oldnas),actual_service=ref(oldh),selected_member_inverse=diffs,current_other_sources_unchanged=True,generated=ref(hcopy),generated_session=ref(ncopy),source_splices=ref(source_splices),whole_nas_equals_actual082=nt==oldnas.read_text())
  stage('baseline-compile',[JDK/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',JAR,'-d',BC,*beforepaths.values()])
  stage('baseline',[JDK/'bin/java','-Djava.awt.headless=true','-cp',str(BC)+os.pathsep+str(JAR),'org.trillionnium.hepta.local.CalendarFinalInputHost',baseline,baseline/'work',S/'tests/vlm-contract/fixtures/gui-owl-chat-template.jinja','baseline'])
  report['baseline_cases']=json.loads((baseline/'CASES.json').read_bytes());need(report['baseline_cases']['all_pass'],'old actual guard expected refusal')
  report['all_pass']=True
 except Exception as e:
  report['error']=type(e).__name__+': '+str(e);report['traceback']=traceback.format_exc()
 finally:
  if 'source_inputs_before' in report:
   report['source_inputs_after']=[ref(p) for p in originals];report['tools_after']=[ref(p) for p in tools]
   report['source_inputs_unchanged']=report['source_inputs_before']==report['source_inputs_after'];report['tools_unchanged']=report['tools_before']==report['tools_after']
   report['all_pass'] &= report['source_inputs_unchanged'] and report['tools_unchanged']
  report['artifacts']=[ref(p) for p in sorted(O.rglob('*')) if p.is_file()]
  save(O/'RESULT.json',report)
 print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),result=ref(O/'RESULT.json'))))
 return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
