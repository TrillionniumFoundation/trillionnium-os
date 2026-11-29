#!/usr/bin/env python3
"""Compile current diagnostic producer methods and full tracker; no Phone or business authority."""
import argparse,json,hashlib,os,subprocess,time,runpy
from pathlib import Path
PKG=Path('src/org/trillionnium/hepta/local');TEST=Path('tests/native-xiaomi-initial-census-diagnostics')
PURE=['ObservationDiagnostics.java','NativeActionSnapshotCheck.java','ObservedChildText.java','ActionExecutionState.java','TaskCancellationQueue.java','ObservedTargetLabels.java','ObservedImeEnter.java','ObservedWindowMetadata.java','ObservationCaptureEvidence.java','ObservationStabilityGate.java','NativeCtripFormObservation.java','NativeXiaomiSearchInputObservation.java']
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def write(p,b):
 p.parent.mkdir(parents=True,exist_ok=True)
 if isinstance(b,str):b=b.encode()
 with p.open('xb') as f:f.write(b)
def save(p,v):write(p,json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
def body(raw,start):
    if raw.count(start)!=1:raise RuntimeError('nonunique body anchor: '+start)
    first=raw.index(start);i=raw.index('{',first);depth=0;mode='code';escape=False
    while i<len(raw):
        c=raw[i];pair=raw[i:i+2]
        if mode=='line':
            if c=='\n':mode='code'
        elif mode=='comment':
            if pair=='*/':mode='code';i+=1
        elif mode in ('string','char'):
            if escape:escape=False
            elif c=='\\':escape=True
            elif c==('"' if mode=='string' else "'"):mode='code'
        elif pair=='//':mode='line';i+=1
        elif pair=='/*':mode='comment';i+=1
        elif c=='"':mode='string'
        elif c=="'":mode='char'
        elif c=='{':depth+=1
        elif c=='}':
            depth-=1
            if depth==0:return raw[first:i+1]
        i+=1
    raise RuntimeError('unterminated body')
def repair_predecessor(raw,spec):
    """Exact whole-source proof copy only; all compiled methods remain actual."""
    assert spec['schema']=='hepta.xiaomi082.diagnostic-latch-source.v1'
    base=spec['base_service'];candidate=spec['candidate_service']
    if len(raw.encode())==base['bytes'] and sha(raw.encode())==base['sha256']:
        return raw,dict(applied=False,original082_baseline=True,sha256=base['sha256'])
    assert len(raw.encode())==candidate['bytes'] and sha(raw.encode())==candidate['sha256'], 'exact actual repaired Service source required'
    assert len(spec['changes'])==1,'one complete diagnostic helper source insertion'
    change=spec['changes'][0];assert raw.count(change['after'])==1
    previous=raw.replace(change['after'],change['before'],1)
    assert len(previous.encode())==base['bytes'] and sha(previous.encode())==base['sha256'], 'whole original082 Service inverse'
    assert previous.count(change['before'])==1 and previous.replace(change['before'],change['after'],1)==raw
    return previous,dict(applied=True,whole_inverse=True,base_sha256=base['sha256'],candidate_sha256=candidate['sha256'],proof_copy_only=True)
def stage(name,argv,out):
 begin=time.monotonic_ns()
 with (out/(name+'.stdout')).open('xb') as so,(out/(name+'.stderr')).open('xb') as se:p=subprocess.run(argv,stdout=so,stderr=se,timeout=120,check=False)
 return {'name':name,'argv':argv,'exit_code':p.returncode,'elapsed_ns':time.monotonic_ns()-begin,'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))}
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--source',type=Path,required=True);ap.add_argument('--output',type=Path,required=True);ap.add_argument('--java-home',type=Path,required=True);ap.add_argument('--json-jar',type=Path,required=True);ap.add_argument('--baseline-service',type=Path);a=ap.parse_args()
 src=a.source.resolve();out=a.output.absolute();out.mkdir(parents=True,exist_ok=False);jdk=a.java_home.resolve();jar=a.json_jar.resolve()
 assert jar.stat().st_size==78332 and sha(jar.read_bytes())=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
 tools=[jdk/'bin/javac',jdk/'bin/java',jdk/'lib/modules',jdk/'lib/ct.sym',jar]
 service_path=a.baseline_service.resolve() if a.baseline_service else src/PKG/'HeptaAccessibilityService.java'
 inputs=[service_path]+[src/PKG/x for x in PURE]+[src/TEST/x for x in ['run_host.py','XiaomiInitialCensusHostTest.java','InitialDiagnosticServiceHost.template','source-splices.json','legacy_initial_census.py','latch-source-splices.json']]+[src/'tests/observation-diagnostics'/x for x in ['DiagnosticGraphHost.template','DiagnosticChecks.java']]
 integrated_inputs=[src/'tests/integrated082-qualification'/n for n in ('predecessor.py','source-splices.json')]
 inputs+=integrated_inputs
 before=[ref(p) for p in inputs];tb=[ref(p) for p in tools]
 r={'schema':'hepta.xiaomi-initial-census-diagnostic-latch.host.v1','all_pass':False,'stages':[],'input_before':before,'tools_before':tb,'phone_operations':0,'android_execution':False,'business_completion_verified':False,'additional_node_samples':0,'original082_baseline_requested':bool(a.baseline_service),'boundary':'Complete actual Service note, event watermark, initial owner, Xiaomi HOME owner, two recording methods and exact stale note-to-helper caller tail; current full tracker. Framework objects and task state are explicit value ports, never an owner-result boolean or device run.'}
 try:
  service=service_path.read_text();spec=json.loads((src/TEST/'source-splices.json').read_text())
  repair=json.loads((src/TEST/'latch-source-splices.json').read_text())
  assert [sha(p.read_bytes()) for p in integrated_inputs]==['ec936984b3f101092b25ac19671e1f33c7f00d28a4fbb4798d44ac3f7ad56df0','253dd4a2795c5b62c4a14a93e6e76d9b748cdf72214a584ea67351bfeeef6e62']
  if a.baseline_service:
   qualification=service;integrated_proof=None
  else:
   qualification,integrated_proof=runpy.run_path(str(integrated_inputs[0]))['predecessor'](service.encode(),'service_xiaomi')
   qualification=qualification.decode()
  previous,repair_proof=repair_predecessor(qualification,repair)
  assert bool(a.baseline_service)==(not repair_proof['applied']), 'explicit original baseline or repaired source required'
  for item in spec['splices']:
   raw=previous if item['file'].endswith('/HeptaAccessibilityService.java') else (src/item['file']).read_text()
   assert raw.count(item['after'])==1,('actual production splice missing',item['name'])
  # Only the complete qualified historical copy satisfies the original owner pin.
  # The actual current owner below is still extracted and compiled verbatim.
  qualified_owner=body(qualification,'    private boolean xiaomiHomeOwner(ObservationRequest request){')
  owner=body(service,'    private boolean xiaomiHomeOwner(ObservationRequest request){')
  assert sha(qualified_owner.encode())==spec['unchanged_owner_method_sha256']
  samplecall='recordXiaomiInitialSampleCensus(request,graph,formStart,formEnd,formCompletedAt);requireObservationWork(request);'
  assert service.count(samplecall)==1
  actual={}
  for key,sig in [('native_census','    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(Graph graph){'),('watermark','    private static Map<String,Object> observationDiagnosticWatermark(ObservationEventWatermark value){'),('sample','    private void recordXiaomiInitialSampleCensus(ObservationRequest request,Graph graph,'),('stale','    private void recordXiaomiInitialGraphStale(ObservationRequest request,String stage,StaleObservation failure,'),('initial_owner','    private synchronized boolean initialObservationOwner(ObservationRequest request){'),('home_owner','    private boolean xiaomiHomeOwner(ObservationRequest request){'),('note_short','        synchronized void note(ObservationDiagnostics.Event event){'),('note_typed','        synchronized void note(ObservationDiagnostics.Event event,boolean typedChildUnavailable){'),('note_full','        synchronized void note(ObservationDiagnostics.Event event,boolean typedChildUnavailable,PostEffectChildWindowCheck rechecked){'),('event_watermark','        synchronized ObservationEventWatermark eventWatermark(){'),('reject_post_effect','        void rejectPostEffectIdentity(){')]:
   actual[key]=body(service,sig)
  clear_home_anchor='        synchronized void clearXiaomiHomeSample(){'
  actual['clear_home']=body(service,clear_home_anchor) if not a.baseline_service else ''
  diagnostic_anchor='    private boolean xiaomiInitialDiagnosticOwner(ObservationRequest request){'
  actual['diagnostic_owner']=body(service,diagnostic_anchor) if repair_proof['applied'] else ''
  tail=next(x['after'] for x in spec['splices'] if x['name']=='screenshot_stale_cause')
  assert tail.endswith('\n                }') and service.count(tail)==1
  actual['stale_caller']=tail[:-len('\n                }')]
  assert actual['stale_caller'].index('request.note(')<actual['stale_caller'].index('recordXiaomiInitialGraphStale(')
  generated=out/'generated';generated.mkdir()
  template=(src/'tests/observation-diagnostics/DiagnosticGraphHost.template').read_text()
  template_proof={'current_sha256':sha(template.encode()),'prior_sha256':'d8bc2463ca2113e73f1e80300e6cfceafda932efaa1b53785b11670c793bc669','inverse_applied':False,'proof_copy_only':True,'actual_current_template_compiled':True}
  if sha(template.encode())!='d8bc2463ca2113e73f1e80300e6cfceafda932efaa1b53785b11670c793bc669':
   assert sha(template.encode())=='6e7d61fec4ec920ad781d83a3bf3a5163cb3360471b4caa18e70360163e0c9d2'
   changes=[("        Map<String,Object> queryCensusRetry;\n        final Object notesCreateFresh=null; // No fresh Notes capability in legacy diagnostics.\n","        Map<String,Object> queryCensusRetry;\n"),
            ("    static Map<String,Object> notesCreateFreshEvidence(ActionWork work){\n        throw new AssertionError(\"legacy diagnostics cannot grant or serialize fresh Notes authority\");\n    }\n{{native_stamp}}\n","{{native_stamp}}\n")]
   prior=template
   for current,previous in reversed(changes):
    assert prior.count(current)==1,'exact Notes-incapable template port'
    prior=prior.replace(current,previous,1)
   assert sha(prior.encode())==template_proof['prior_sha256']
   replay=prior
   for current,previous in changes:
    assert replay.count(previous)==1
    replay=replay.replace(previous,current,1)
   assert replay==template,'full template roundtrip'
   template_proof['inverse_applied']=True
  template=template[:template.index('    static void fullCensusTests()')]+ '}\n'
  template=template.replace(body(template,'    static JSONObject delta(ObservationDiagnostics d)throws Exception{'),'')
  for marker in ['native_stamp','stale_record','action_evidence']:template=template.replace('{{'+marker+'}}','')
  template=template.replace('{{native_census}}',actual['native_census']);assert '{{' not in template
  write(generated/'DiagnosticGraphHost.java',template)
  ports=(src/TEST/'InitialDiagnosticServiceHost.template').read_text()
  for key in ['watermark','sample','stale','initial_owner','home_owner','note_short','note_typed','note_full','event_watermark','reject_post_effect','clear_home','diagnostic_owner','stale_caller']:ports=ports.replace('{{'+key+'}}',actual[key])
  ports=ports.replace('{{diagnostic_scope_probe}}','return '+('xiaomiInitialDiagnosticOwner' if repair_proof['applied'] else 'xiaomiHomeOwner')+'(r);')
  assert '{{' not in ports
  assert ports.count(actual['home_owner'])==1,'complete actual current owner must compile'
  if actual['clear_home']:assert ports.count(actual['clear_home'])==1,'complete current HOME reset must compile'
  write(generated/'InitialDiagnosticServiceHost.java',ports)
  save(out/'EXTRACTION.json',{'template_qualification':template_proof,'repair_proof':repair_proof,'integrated_source_qualification':integrated_proof,'methods':{k:{'bytes':len(v.encode()),'sha256':sha(v.encode())} for k,v in actual.items()},'unchanged_owner_method':{'bytes':len(qualified_owner.encode()),'sha256':sha(qualified_owner.encode()),'proof_copy_only':True},'actual_current_owner_method':{'bytes':len(owner.encode()),'sha256':sha(owner.encode())},'owner_method_executed':True,'original_note_to_recording_caller_tail_executed':True,'original_initial_owner_executed':True,'recording_methods_and_census_adapter_verbatim':True,'current_full_tracker_compiled':True,'framework_reads_in_new_methods':False,'original_baseline_compiled':bool(a.baseline_service)})
  classes=out/'classes';classes.mkdir()
  sources=[src/PKG/x for x in PURE]+[src/'tests/observation-diagnostics/DiagnosticChecks.java',src/TEST/'XiaomiInitialCensusHostTest.java']+sorted(generated.glob('*.java'))
  st=stage('compile',[str(jdk/'bin/javac'),'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',str(jar),'-d',str(classes)]+list(map(str,sources)),out);r['stages'].append(st);assert st['exit_code']==0,'actual production diagnostic compilation failed'
  st=stage('cases',[str(jdk/'bin/java'),'-cp',str(classes)+os.pathsep+str(jar),'org.trillionnium.hepta.local.XiaomiInitialCensusHostTest',str(out/'CASES.json')],out);r['stages'].append(st);assert st['exit_code']==0,'actual diagnostic cases failed'
  cases=json.loads((out/'CASES.json').read_text());assert cases['all_pass'] and cases['cases']==len(set(cases['case_names']))
  r.update({'all_pass':True,'case_count':cases['cases'],'assertions':cases['assertions'],'cases':ref(out/'CASES.json'),'extraction':ref(out/'EXTRACTION.json'),'generated_sources':[ref(p) for p in sorted(generated.glob('*.java'))],'classes':[ref(p) for p in sorted(classes.rglob('*.class'))]})
 except Exception as e:r['error']={'type':type(e).__name__,'message':str(e)}
 finally:
  r['input_after']=[ref(p) for p in inputs];r['tools_after']=[ref(p) for p in tools];r['inputs_unchanged']=r['input_after']==before;r['tools_unchanged']=r['tools_after']==tb;r['all_pass']=bool(r['all_pass'] and r['inputs_unchanged'] and r['tools_unchanged']);save(out/'RESULT.json',r)
 print(json.dumps({'all_pass':r['all_pass'],'result':ref(out/'RESULT.json'),'error':r.get('error')},ensure_ascii=False));return 0 if r['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
