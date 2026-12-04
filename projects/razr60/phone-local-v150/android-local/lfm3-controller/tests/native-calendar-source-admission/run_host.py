#!/usr/bin/env python3
"""Narrow source-admission regression through real Session/LTC/Router/Adapter/fresh producer.
Only Android/native return and scheduling are synthetic ports; no Phone or model.
"""
import argparse,hashlib,importlib.util,json,os,subprocess,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def mod(p,n):
 s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def one(s,a,b):
 if s.count(a)!=1:raise RuntimeError('nonunique complete fixture splice '+a[:80])
 return s.replace(a,b,1)
def main():
 a=argparse.ArgumentParser(description=__doc__)
 for k in ['source','output','java-home','json-jar']:a.add_argument('--'+k,required=True,type=Path)
 a.add_argument('--original-reproduction',action='store_true');x=a.parse_args()
 S=x.source.resolve();O=x.output.resolve();J=x.java_home.resolve();jar=x.json_jar.resolve()
 O.mkdir(parents=True,exist_ok=False)
 assert sha(jar.read_bytes())=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
 runtime=S/'tests/native-calendar-runtime-adapter/run_host.py';r=mod(runtime,'calendar_admission_original_runtime')
 report=dict(schema='hepta.calendar081.source-admission-regression.v1',all_pass=False,original_reproduction=x.original_reproduction,source=str(S),phone_operations=0,model_executions=0,android_inputs=0,stages=[])
 original=[]
 try:
  paths,original=r.prepare(S,O,report)
  current=mod(Path(__file__).resolve().parent/"fixture_current.py","calendar081_current_fixture")
  paths,original=current.adapt(S,O,paths,original,report)
  service=O/'runtime-bridge/org/trillionnium/hepta/local/HeptaAccessibilityService.java'
  st=service.read_text()
  for symbol in ['private boolean xiaomiHomeSamplingProofCurrent(', 'private void requireXiaomiHomeSamplingCapture(', 'private static Map<String,Object> xiaomiHomeSamplingSummary(']:
   if symbol in st:raise RuntimeError('unexpected existing HOME sampling port')
  ports="\n    // Calendar-only host ports: production returns immediately with no HOME\n    // proof. Any entered Xiaomi proof route is explicitly unavailable here.\n    private boolean xiaomiHomeSamplingProofCurrent(ObservationRequest request,Map<String,Object> proof){\n        throw new AssertionError(\"Xiaomi sampling authority is unavailable in this calendar fixture\");\n    }\n    private void requireXiaomiHomeSamplingCapture(ObservationRequest request,ObservationProduct product){\n        if(product.xiaomiHomeSamplingProof==null)return;\n        throw new AssertionError(\"Xiaomi sampling capture is unavailable in this calendar fixture\");\n    }\n    private static Map<String,Object> xiaomiHomeSamplingSummary(Map<String,Object> proof,File path,int bytes,String digest){\n        throw new AssertionError(\"Xiaomi sampling history is unavailable in this calendar fixture\");\n    }\n\n    private void recordXiaomiHomeScreenshotRefusal(ObservationRequest request,ObservationProduct product,Graph after,String reason){\n        if(request.trace==null||request.initialController==null||product==null||product.xiaomiHomeSamplingProof==null)return;\n        throw new AssertionError(\"Xiaomi screenshot diagnostics are unavailable in this calendar fixture\");\n    }\n"
  if 'private void recordXiaomiHomeScreenshotRefusal(' in st:raise RuntimeError('unexpected existing screenshot diagnostic port')
  service.write_text(st[:st.rfind('}')]+ports+'}\n')
  report['xiaomi_sampling_ports']=dict(production_null_proof_noop_preserved=True,nonnull_proof_always_refused=True,generated=ref(service),actual_calendar_members_unchanged=True)
  fixture=O/'runtime-bridge/org/trillionnium/hepta/local/RuntimeCalendarFixture.java'
  before=fixture.read_text()
  # Current LTC admits only the actual projected model path. The original
  # synthetic Android graph/native-return ports now include all six week rows;
  # no production guard or native callback is replaced.
  after=one(before,'            source=new LocalInference.CurrentFrame(', '            LocalInference.CurrentFrame originalSource=new LocalInference.CurrentFrame(')
  after=one(after,'NativeCalendarDateEnvelope envelope=NativeCalendarDateEnvelope.capture(goal,actual,source,profile,adapter.configuration(),clock);',
   'NativeCalendarDateEnvelope envelope=NativeCalendarDateEnvelope.capture(goal,actual,originalSource,profile,adapter.configuration(),clock)\\n                .projectForModel(new NativeCalendarProjectionAdapterHostTest.Codec(),clock);source=envelope.modelImage();'.replace('\\n','\n'))
  after=one(after,'            raw=bytes("\\n"+NativeCalendarDateSessionHostTest.raw(envelope)+" \\n");',
   '            raw=NativeCalendarDateModelHostTest.projectedRaw(envelope,1);')
  if after.count('NativeCalendarDateSessionHostTest.calendarNodes()')!=2:raise RuntimeError('exact source/fresh graph fixture ports required')
  after=after.replace('NativeCalendarDateSessionHostTest.calendarNodes()','projectedCalendarNodes()')
  rows="""    static java.util.List<NativeAppEvidence.Node> projectedCalendarNodes(){
        java.util.List<NativeAppEvidence.Node> nodes=NativeCalendarDateSessionHostTest.calendarNodes();
        for(int row=0;row<6;row++)nodes.add(NativeCalendarDateSessionHostTest.node("n"+(20+row),"0/0/"+(2+row),
                "android.view.View","android.widget.ListView","","",50,300+row*250,1174,500+row*250,false));
        return nodes;
    }
"""
  after=after[:after.rfind('}')]+rows+'}\n'
  after=one(after,'            offer=session.offerCalendarDate(envelope,router,clock,START+30000);',
   '            SystemClock.now=START+200+1658; // Explicit actual080 age, not real host time.\n            offer=session.offerCalendarDate(envelope,router,clock,START+30000);')
  after=one(after,'offer=session.offerCalendarDate(envelope,router,clock,START+30000);grammar=offer.grammar();',
   'offer=session.offerCalendarDate(envelope,router,clock,START+30000);grammar=offer.grammar();\n            SystemClock.now=START+200+4172; // Synthetic work gap after initial grammar, before actual LTC waiter.')
  fixture.write_text(after)
  derivation=dict(original_bytes=len(before.encode()),original_sha256=sha(before.encode()),derived=ref(fixture),
   synthetic_scheduling_after_actual_first_grammar=True,source_admission_age_ms=1658,later_age_ms=4172,
   synthetic_pixel_graph_native_return_and_lifecycle_authority=True,synthetic_visible_day_transcription=True,actual_projectForModel=True,no_production_method_replaced=True)
  (O/'CLOCK-FIXTURE-DERIVATION.json').write_text(json.dumps(derivation,indent=2)+'\n')
  test=Path(__file__).resolve().parent/'NativeCalendarSourceAdmissionHostTest.java'
  paths=list(dict.fromkeys(paths+[test]));original=list(dict.fromkeys(original+[test,Path(__file__).resolve()]))
  report['source_inputs_before']=[ref(p) for p in original];report['compile_inputs']=[ref(p) for p in paths]
  tools=[J/'bin/java',J/'bin/javac',J/'lib/modules',J/'lib/ct.sym',jar,Path(sys.executable).resolve()]
  report['tools_before']=[ref(p) for p in tools];report['fixture_derivation']=ref(O/'CLOCK-FIXTURE-DERIVATION.json')
  C=O/'classes';C.mkdir();env=os.environ.copy()
  for k in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE']:env.pop(k,None)
  env.update(JAVA_HOME=str(J),PATH=str(J/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
  java=[J/'bin/java','-Djava.awt.headless=true','-cp',str(C)+os.pathsep+str(jar)]
  main=['org.trillionnium.hepta.local.NativeCalendarSourceAdmissionHostTest',O,O/'work',S/'tests/vlm-contract/fixtures/gui-owl-chat-template.jinja',S/'tests/vlm-contract/fixtures/lfm3-vl-chat-template.jinja']
  if x.original_reproduction:main+=['original-reproduction']
  commands=[('compile',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',jar,'-d',C,*paths]),('admission',java+main)]
  if not x.original_reproduction:
   session=O/'original-session';session.mkdir()
   commands.append(('original-session',java+['org.trillionnium.hepta.local.NativeCalendarDateSessionHostTest',session,session/'work']))
  for label,args in commands:
   now=time.monotonic();p=subprocess.run(list(map(str,args)),cwd=O,env=env,capture_output=True,timeout=180)
   for k,b in [('stdout',p.stdout),('stderr',p.stderr)]:(O/(label+'.'+k)).write_bytes(b)
   report['stages'].append(dict(name=label,argv=list(map(str,args)),exit_code=p.returncode,elapsed_seconds=time.monotonic()-now,stdout=ref(O/(label+'.stdout')),stderr=ref(O/(label+'.stderr'))))
   if p.returncode:
    if label=='admission' and x.original_reproduction:break
    raise RuntimeError('actual stage failed: '+label)
  cases=json.loads((O/'CASES.json').read_bytes());report['cases']=cases
  if x.original_reproduction:
   assert cases['cases']==1 and not cases['all_pass']
   assert 'calendar grammar requires the still-fresh source and original task clock' in cases['case_results'][0]['error']
   report['original_failure_reproduced']=True;report['all_pass']=True
  else:
   assert cases['cases']==16 and cases['all_pass']
   original_cases=json.loads((O/'original-session/CASES.json').read_bytes())
   assert original_cases['cases']==18 and original_cases['all_pass']
   report['original_session_cases']=original_cases;report['all_pass']=True
 except Exception as e:report['error']=type(e).__name__+': '+str(e)
 finally:
  if 'source_inputs_before' in report:
   report['source_inputs_after']=[ref(p) for p in original];report['source_unchanged']=report['source_inputs_after']==report['source_inputs_before']
   report['tools_after']=[ref(p) for p in tools];report['tools_unchanged']=report['tools_after']==report['tools_before']
   report['all_pass'] &= report['source_unchanged'] and report['tools_unchanged']
  report['artifacts']=[ref(p) for p in sorted(O.rglob('*')) if p.is_file() and p.name!='RESULT.json']
  (O/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps(dict(result=ref(O/'RESULT.json'),all_pass=report['all_pass'],error=report.get('error'),cases=report.get('cases',{}).get('cases'),assertions=report.get('cases',{}).get('assertions'))))
 return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
