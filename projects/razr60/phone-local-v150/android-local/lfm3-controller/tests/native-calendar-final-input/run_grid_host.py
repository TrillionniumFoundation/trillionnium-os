#!/usr/bin/env python3
"""Actual082 full census/crop -> current whole calendar values and actual LTC prompt.
All new model readings and lifecycle clocks are synthetic; no Phone/model/input.
"""
import argparse,hashlib,importlib.util,json,os,subprocess,sys,time,traceback
from pathlib import Path
HERE=Path(__file__).resolve().parent
JDK=Path('/home/alex/hepta-razr-resume-20261121-c98f4b30-r1/toolchains/temurin17.0.21-r1/extracted/jdk-17.0.21+9')
JAR=Path('/home/alex/hepta-model-runtime-20261127-model-r1/json-20240303.jar')
def need(x,m):
 if not x:raise ValueError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def checked(q):
 b=Path(q['path']).read_bytes();need(len(b)==q['bytes'] and sha(b)==q['sha256'],'complete source '+q['path']);return b
def put(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as f:f.write(b)
def save(p,v):put(p,(json.dumps(v,ensure_ascii=False,indent=2,allow_nan=False)+'\n').encode())
def refs(v):
 out=[]
 if isinstance(v,dict):
  if {'path','bytes','sha256'}<=v.keys() and isinstance(v['path'],str) and v['path'].startswith('/'):out.append({k:v[k] for k in ['path','bytes','sha256']})
  for w in v.values():out.extend(refs(w))
 elif isinstance(v,list):
  for w in v:out.extend(refs(w))
 return out
def mod(p,n):
 sp=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(sp);sp.loader.exec_module(m);return m
def main():
 a=argparse.ArgumentParser()
 for k in ['source','output','base-gate','base-source']:a.add_argument('--'+k,type=Path,required=True)
 x=a.parse_args();S=x.source.resolve();O=x.output.resolve();O.mkdir(exist_ok=False,parents=True)
 result=dict(schema='hepta.calendar083.visible-grid-gate.v1',all_pass=False,stages=[],cases=[],phone_operations=0,
 model_executions=0,synthetic_model_transcription=True,synthetic_lifecycle_authority=True,actual_pixel_capture=True,
 date_selection_verified=False,business_verified=False)
 inp=[];tools=[]
 try:
  need(x.base_source.resolve()==S,'same current source root for the inherited actual projection classes')
  gate=json.loads(x.base_gate.read_bytes());need(gate['all_pass'] is True and gate['source_inputs_unchanged'] is True and gate['tools_unchanged'] is True,'actual complete base projection gate')
  pool={}
  for q in refs(gate):
   need(pool.setdefault(q['path'],q)==q,'one original ref per path');checked(q)
  base=x.base_gate.parent/'classes';classes=[ref(p) for p in sorted(base.rglob('*.class'))]
  need(classes and all(pool.get(q['path'])==q for q in classes),'every inherited class in complete original gate')
  P=S/'src/org/trillionnium/hepta/local'
  changed={'NativeAppSession.java','HeptaAccessibilityService.java','NativeCalendarDateIntent.java','NativeCalendarDateProjection.java','NativeCalendarDateProtocol.java','LocalTaskController.java'}
  closure=[]
  for q in pool.values():
   try:rel=Path(q['path']).relative_to(x.base_source)
   except ValueError:continue
   if not str(rel).startswith('src/'):continue
   current=ref(S/rel)
   need((q['bytes'],q['sha256'])==(current['bytes'],current['sha256']),'same current compiled dependency '+str(rel))
   closure.append(dict(base=q,current=current,current_changed=Path(rel).name in changed))
  need(closure and any(q['current']['path'].endswith('/NativeCalendarDateEnvelope.java') for q in closure),'complete actual current projection production closure')
  result['base_gate']=ref(x.base_gate);result['base_classes']=classes;result['source_closure']=closure
  fix=json.loads((HERE/'ACTUAL-FIXTURE.json').read_bytes());config={'mode':'visible-days'}
  for name,q in fix['files'].items():
   p=HERE/q['path'];r=ref(p);need(r['bytes']==q['bytes'] and r['sha256']==q['sha256'],'actual fixture '+name);config[name]=r
  parser=mod(S/'tests/native-calendar-date-actions/run_host.py','calendar083_actual_member_parser')
  controller=(P/'LocalTaskController.java').read_text()
  begin=controller.index('    private static final String NATIVE_CALENDAR_SYSTEM=')
  end=controller.index('    private boolean nativeCalendarRoundRequested(',begin)
  actual=controller[begin:end]
  need(actual.count('private static JSONObject calendarModelPrompt(')==1,'one actual projected prompt producer')
  helper='package org.trillionnium.hepta.local;\nimport org.json.JSONObject;\nfinal class CalendarPromptHost{\n'+actual+'''
 static JSONObject prompt(String task,String owner,String goal,NativeCalendarDateEnvelope source){
  return calendarModelPrompt(task,owner,goal,source);}
 static String system(){return NATIVE_CALENDAR_SYSTEM;}
}
'''
  prompt=O/'generated/org/trillionnium/hepta/local/CalendarPromptHost.java';put(prompt,helper.encode())
  actual_round=parser.body(controller,'    private CalendarRound runNativeCalendarRound(')
  need(actual_round.index('if(envelope.projection==null)')<actual_round.index('nativeTask.offerCalendarDate('),'nonprojected refused before offer/grammar/model')
  need(actual_round.count('JSONObject payload=calendarModelPrompt(')==1 and '.put("original_instruction",instruction)' not in actual_round,'actual caller invokes isolated read prompt')
  result['actual_controller_prompt']=dict(source=ref(P/'LocalTaskController.java'),bytes=len(actual.encode()),sha256=sha(actual.encode()),generated=ref(prompt),verbatim=True,
   run_round_bytes=len(actual_round.encode()),run_round_sha256=sha(actual_round.encode()),nonprojected_model_dispatch_refused=True)
  java=[P/'NativeCalendarDateIntent.java',P/'NativeCalendarDateProjection.java',P/'NativeCalendarDateProtocol.java',prompt,HERE/'CalendarVisibleDaysHost.java']
  inp=[ref(p) for p in java]+[ref(P/'LocalTaskController.java'),ref(HERE/'run_grid_host.py'),ref(HERE/'ACTUAL-FIXTURE.json')]+list(config.values())[1:]
  need(all(isinstance(q,dict) for q in inp),'complete input refs')
  tools=[ref(JDK/'bin/java'),ref(JDK/'bin/javac'),ref(JAR)];need(tools[-1]['sha256']=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','real JSON ABI')
  result['inputs_before']=inp;result['tools_before']=tools
  save(O/'CONFIG.json',config);C=O/'classes';C.mkdir()
  env=dict(os.environ)
  for k in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE']:env.pop(k,None)
  cp=str(base)+':'+str(JAR)
  stages=[('compile',[JDK/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',cp,'-d',C,*java]),
   ('production',[JDK/'bin/java','-Djava.awt.headless=true','-cp',str(C)+':'+cp,'org.trillionnium.hepta.local.CalendarVisibleDaysHost',O/'CONFIG.json',O/'replayed'])]
  for label,argv in stages:
   start=time.monotonic();p=subprocess.run(list(map(str,argv)),capture_output=True,env=env,cwd=O,timeout=120)
   put(O/(label+'.stdout'),p.stdout);put(O/(label+'.stderr'),p.stderr)
   result['stages'].append(dict(name=label,argv=list(map(str,argv)),exit_code=p.returncode,elapsed_seconds=time.monotonic()-start,stdout=ref(O/(label+'.stdout')),stderr=ref(O/(label+'.stderr'))))
   need(p.returncode==0,'actual '+label+' failed: '+p.stderr.decode(errors='replace'))
  actual=json.loads((O/'replayed/RESULT.json').read_bytes());need(actual['all_pass'] is True,'complete actual value replay')
  result['producer']=ref(O/'replayed/RESULT.json');result['cases']=actual['cases'];result['checks']=actual['checks']
  recognizer=mod(S/'tests/native-calendar-crop-candidates/gbnf_recognizer.py','calendar083_real_gbnf').Recognizer
  old=recognizer(checked(config['grammar']));current=recognizer(actual['grammar'])
  raw=checked(config['model_raw']).decode()
  for name,ok in [('old082_grammar_accepted_wrong_first_rectangle',old.accepts(raw)),
      ('new_grid_grammar_refuses_old_rectangle',not current.accepts(raw)),
      ('current_grammar_accepts_explicit_synthetic_reading',current.accepts(actual['synthetic_good_raw'])),
      ('grammar_does_not_force_a_nonzero_target_answer',current.accepts(actual['synthetic_good_raw'].replace('22,23,24,25,26,27,28;29,30,0,0,0,0,0','0,0,0,0,0,0,0;0,0,0,0,0,0,0')))]:
   need(ok,name);result['cases'].append(dict(name=name,passed=True))
  for q in inp+tools+classes:checked(q)
  result['inputs_after']=[ref(q['path']) for q in inp];result['tools_after']=[ref(q['path']) for q in tools]
  result['inputs_unchanged']=result['inputs_after']==inp;result['tools_unchanged']=result['tools_after']==tools
  need(result['inputs_unchanged'] and result['tools_unchanged'],'source/tool bytes remained exact')
  result['class_files']=[ref(p) for p in sorted(C.rglob('*.class'))];result['all_pass']=True
 except BaseException as e:result['error']=type(e).__name__+': '+str(e);result['traceback']=traceback.format_exc()
 result['case_count']=len(result['cases']);save(O/'RESULT.json',result)
 print(json.dumps(dict(result=ref(O/'RESULT.json'),all_pass=result['all_pass'],cases=result['case_count'],error=result.get('error')),ensure_ascii=False))
 return 0 if result['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
