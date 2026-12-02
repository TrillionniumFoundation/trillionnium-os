#!/usr/bin/env python3
"""Actual saved081 crop -> current production transcription prompt/Protocol/GBNF.
No phone, model inference, input authority, successful date or business claim.
The actual source PNG/census are historical; generated proposals/lifecycle ports
are explicitly synthetic. The parent actual failed raw remains a rejection.
"""
import argparse,hashlib,json,os,re,subprocess,sys,time,traceback
from pathlib import Path
HERE=Path(__file__).resolve().parent
JDK=Path('/home/alex/hepta-razr-resume-20261121-c98f4b30-r1/toolchains/temurin17.0.21-r1/extracted/jdk-17.0.21+9')
JSON=Path('/home/alex/hepta-model-runtime-20261127-model-r1/json-20240303.jar')
def need(ok,why):
 if not ok:raise RuntimeError(why)
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 p=Path(p);b=p.read_bytes();return {'path':str(p.resolve()),'bytes':len(b),'sha256':sha(b)}
def checked(q):
 b=Path(q['path']).read_bytes();need(len(b)==q['bytes'] and sha(b)==q['sha256'],'whole input '+q['path']);return b
def put(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as f:f.write(b)
def js(p,v):put(p,(json.dumps(v,ensure_ascii=False,indent=2,allow_nan=False)+'\n').encode())
def nested(v):
 out=[]
 if isinstance(v,dict):
  if {'path','bytes','sha256'}<=v.keys() and isinstance(v['path'],str) and v['path'].startswith('/'):
   out.append({k:v[k] for k in ['path','bytes','sha256']})
  for w in v.values():out+=nested(w)
 elif isinstance(v,list):
  for w in v:out+=nested(w)
 return out
def run(root,out,base_gate,base_source):
 root=root.resolve();out=out.resolve();out.mkdir(exist_ok=False)
 result={'schema':'hepta.calendar-crop-candidates.focus.v2','all_pass':False,'phone_operations':0,'model_executions':0,'date_selection_verified':False,'business_verified':False,'actual_android_platform_tested':False,'synthetic_pixel_capture':False,'synthetic_model_proposals':True,'synthetic_lifecycle_authority':True,'source_root':str(root),'base_source':str(base_source),'started_host_wall_ms':int(time.time()*1000),'cases':[],'stages':[]}
 def case(name,ok):
  need(ok,name);result['cases'].append({'name':name,'passed':True})
 try:
  gate_bytes=base_gate.read_bytes();g=json.loads(gate_bytes)
  need(g.get('all_pass') is True and g.get('source_inputs_unchanged') is True and g.get('tools_unchanged') is True,'actual complete projection base gate')
  result['base_gate']=ref(base_gate)
  pool={}
  for q in nested(g):
   old=pool.setdefault(q['path'],q);need(old==q,'same source ref');checked(q)
  base=base_gate.parent/'classes'
  classes0=[ref(p) for p in sorted(base.rglob('*.class'))]
  need(classes0 and all(q['path'] in pool and pool[q['path']]==q for q in classes0),'every parent compiled class in complete gate')
  product=root/'src/org/trillionnium/hepta/local'
  names=['NativeCalendarDateProjection.java','NativeCalendarDateProtocol.java','LocalTaskController.java']
  allowed={str(Path('src/org/trillionnium/hepta/local')/n) for n in names}
  source_proof=[]
  for q in pool.values():
   p=Path(q['path'])
   try:rel=p.relative_to(base_source)
   except ValueError:continue
   if not str(rel).startswith('src/'):continue
   current=ref(root/rel)
   if str(rel) not in allowed:need(current['bytes']==q['bytes'] and current['sha256']==q['sha256'],'uncompiled production dependency changed: '+str(rel))
   source_proof.append({'base':q,'current':current,'compiled_or_literal_delta':str(rel) in allowed})
  need(source_proof,'actual production closure membership')
  fixture=json.loads((HERE/'ACTUAL-FIXTURE.json').read_bytes());spec={'mode':'candidates'}
  fixture_refs=[]
  for name,row in fixture['files'].items():
   p=HERE/row['path'];r=ref(p);need(r['bytes']==row['bytes'] and r['sha256']==row['sha256'],'actual fixture '+name)
   spec[name]=r;fixture_refs.append(r)
  java_sources=[product/n for n in names[:2]]+[HERE/'CalendarCropCandidatesHost.java']
  inputs=[ref(p) for p in java_sources]+[ref(product/names[2]),ref(HERE/'ACTUAL-FIXTURE.json'),ref(HERE/'run_host.py'),ref(HERE/'gbnf_recognizer.py')]+fixture_refs
  tools=[ref(JDK/'bin/java'),ref(JDK/'bin/javac'),ref(JSON)]
  need(tools[-1]['sha256']=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','pinned JSON ABI')
  result['source_inputs_before']=inputs;result['tools_before']=tools;result['source_closure']=source_proof
  classes=out/'classes';classes.mkdir()
  env=dict(os.environ)
  for k in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE']:env.pop(k,None)
  argv=[str(JDK/'bin/javac'),'--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',str(base)+':'+str(JSON),'-d',str(classes),*[str(p) for p in java_sources]]
  p=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=90,env=env,check=False)
  put(out/'compile.stdout',p.stdout);put(out/'compile.stderr',p.stderr)
  result['stages'].append({'stage':'compile_current_production','argv':argv,'exit_code':p.returncode,'stdout':ref(out/'compile.stdout'),'stderr':ref(out/'compile.stderr')})
  need(p.returncode==0,'current production compile: '+p.stderr.decode())
  js(out/'CONFIG.json',spec)
  argv=[str(JDK/'bin/java'),'-Djava.awt.headless=true','-cp',str(classes)+':'+str(base)+':'+str(JSON),'org.trillionnium.hepta.local.CalendarCropCandidatesHost',str(out/'CONFIG.json'),str(out/'replayed')]
  p=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=90,env=env,check=False)
  put(out/'producer.stdout',p.stdout);put(out/'producer.stderr',p.stderr)
  result['stages'].append({'stage':'actual_full_census_pixel_producer','argv':argv,'exit_code':p.returncode,'stdout':ref(out/'producer.stdout'),'stderr':ref(out/'producer.stderr')})
  need(p.returncode==0 and not p.stderr,'actual production replay: '+p.stderr.decode())
  actual=json.loads((out/'replayed/RESULT.json').read_bytes());need(json.loads(p.stdout)==actual,'same whole persisted producer result')
  result['producer']=ref(out/'replayed/RESULT.json');result['checks']=actual['checks']
  case('actual_complete_29_nodes_28_retained_and_original_png_crop_replayed',actual['actual_source_full_census']['complete_nodes']==29 and actual['actual_source_full_census']['retained_nodes']==28 and actual['actual_source_and_crop_pngs_used'] is True)
  case('actual081_admission_1802ms_preserved',actual['actual_source_admission_age_ms']==1802)
  case('actual_old_rectangle_refused_by_current_transcription_contract',actual['original_raw_refusal']=='exact calendar visible-day transcription fields required' and actual['legacy_all_coordinate_proposals_rejected'] is True)
  case('model_prompt_hides_screen_coordinates',not any(k in json.dumps(actual['model_prompt']) for k in ['source_rect','screen_bounds','screen_y_equals_model_y_plus']))
  private=actual['projection']
  case('private_source_transform_retained',private['geometry']['source_rect']=={'left':0,'top':508,'right':1224,'bottom':973} and private['screen_y_equals_model_y_plus']==508)
  controller=(product/'LocalTaskController.java').read_text()
  a=controller.index('    private static final String NATIVE_CALENDAR_SYSTEM=');z=controller.index(';',a)
  block=controller[a:z];literals=re.findall(r'"(?:\\.|[^"\\])*"',block)
  system=''.join(json.loads(x) for x in literals)
  put(out/'current-system.txt',system.encode())
  case('actual_controller_system_reads_all_observed_slots_without_target_hint',all(x in system for x in ['calendar.read_days','observed_week_rows','visible_days','空白或看不清写0','不提供请求的日期']) and 'candidate_cells' not in system)
  from gbnf_recognizer import Recognizer
  old_recognizer=Recognizer(checked(spec['old_grammar']));grammar=actual['grammar'];recognizer=Recognizer(grammar)
  old_raw=checked(spec['model_raw']).decode()
  case('original081_grammar_accepts_actual_bad_rectangle',old_recognizer.accepts(old_raw))
  case('new_grammar_refuses_actual_bad_rectangle',not recognizer.accepts(old_raw))
  proposals=actual['candidate_proposals'];case('all_observed_rows_have_all_seven_columns',len(proposals)==14 and len(actual['model_prompt']['observed_week_rows'])==2 and actual['model_prompt']['columns_per_week']==7 and 'candidate_cells' not in actual['model_prompt'])
  for row in proposals:case('synthetic_transcribed_slot_%02d_accepted_old_rectangle_rejected'%row['index'],recognizer.accepts(row['raw']) and row['legacy_rejected'] is True and not recognizer.accepts(row['legacy_raw']))
  base_value=json.loads(proposals[8]['raw'])
  def raw(value):return json.dumps(value,ensure_ascii=False,separators=(',',':'))
  changes=[
   ('whole_crop',dict(left=0,top=0,right=1224,bottom=465)),
   ('whole_week',dict(left=15,top=120,right=1209,bottom=273)),
   ('cross_column',dict(left=15,top=120,right=356,bottom=273)),
   ('cross_week',dict(left=186,top=120,right=356,bottom=441)),
   ('source_offset',dict(left=186,top=796,right=356,bottom=949)),
   ('empty_rectangle',dict(left=186,top=288,right=186,bottom=441)),
   ('negative_coordinate',dict(left=-1)),
   ('out_of_crop',dict(bottom=8192)),
   ('not_a_whole_candidate',dict(left=187)),
   ('wrong_date',dict(date='2026-11-29')),
   ('wrong_observation',dict(observation_id='0'*32)),
   ('wrong_goal',dict(goal_sha256='0'*64)),
   ('wrong_png',dict(screen_sha256='0'*64)),
   ('numeric_string',dict(left='186')),
  ]
  for name,delta in changes:case('reject_'+name,not recognizer.accepts(raw(dict(base_value,**delta))))
  case('no_automatic_failed_proposal_reuse',actual['synthetic_lifecycle_authority'] is True and actual['synthetic_visible_day_transcription'] is True and actual['date_selection_verified'] is False)
  for q in inputs+tools:checked(q)
  for q in classes0:checked(q)
  result['source_inputs_after']=[ref(Path(q['path'])) for q in inputs];result['tools_after']=[ref(Path(q['path'])) for q in tools]
  result['source_inputs_unchanged']=result['source_inputs_after']==inputs;result['tools_unchanged']=result['tools_after']==tools
  result['base_class_files']=classes0;result['class_files']=[ref(p) for p in sorted(classes.rglob('*.class'))]
  result['all_pass']=True;result['case_count']=len(result['cases'])
 except BaseException as error:
  result['error']=type(error).__name__+': '+str(error);result['traceback']=traceback.format_exc()
 finally:
  result['finished_host_wall_ms']=int(time.time()*1000);js(out/'RESULT.json',result)
 print(json.dumps({'all_pass':result['all_pass'],'case_count':len(result['cases']),'checks':result.get('checks'),'result':ref(out/'RESULT.json'),'error':result.get('error')},ensure_ascii=False))
 return 0 if result['all_pass'] else 1
if __name__=='__main__':
 ap=argparse.ArgumentParser();ap.add_argument('--root',required=True,type=Path);ap.add_argument('--out','--output',dest='out',required=True,type=Path);ap.add_argument('--base-gate',type=Path);ap.add_argument('--base-source',type=Path);a=ap.parse_args()
 raise SystemExit(run(a.root,a.out,a.base_gate or a.out.parent/'native-calendar-projection/RESULT.json',a.base_source or a.root))
