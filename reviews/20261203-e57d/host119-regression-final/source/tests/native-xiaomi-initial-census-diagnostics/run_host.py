#!/usr/bin/env python3
"""Compile current diagnostic producer methods and full tracker; no Phone or business authority."""
import argparse,json,hashlib,os,subprocess,time,runpy
from pathlib import Path
PKG=Path('src/org/trillionnium/hepta/local');TEST=Path('tests/native-xiaomi-initial-census-diagnostics')
PURE=['ObservationDiagnostics.java','NativeActionSnapshotCheck.java','NativeXiaomiOrderPreviewProtocol.java','ObservedChildText.java','ActionExecutionState.java','TaskCancellationQueue.java','ObservedTargetLabels.java','ObservedImeEnter.java','ObservedWindowMetadata.java','ObservationCaptureEvidence.java','ObservationStabilityGate.java','NativeCtripFormObservation.java','NativeXiaomiSearchInputObservation.java']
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
def stage(name,argv,out):
 begin=time.monotonic_ns()
 with (out/(name+'.stdout')).open('xb') as so,(out/(name+'.stderr')).open('xb') as se:p=subprocess.run(argv,stdout=so,stderr=se,timeout=120,check=False)
 return {'name':name,'argv':argv,'exit_code':p.returncode,'elapsed_ns':time.monotonic_ns()-begin,'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))}
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--source',type=Path,required=True);ap.add_argument('--output',type=Path,required=True);ap.add_argument('--java-home',type=Path,required=True);ap.add_argument('--json-jar',type=Path,required=True);a=ap.parse_args()
 src=a.source.resolve();out=a.output.absolute();out.mkdir(parents=True,exist_ok=False);jdk=a.java_home.resolve();jar=a.json_jar.resolve()
 assert jar.stat().st_size==78332 and sha(jar.read_bytes())=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
 tools=[jdk/'bin/javac',jdk/'bin/java',jdk/'lib/modules',jdk/'lib/ct.sym',jar]
 inputs=[src/PKG/'HeptaAccessibilityService.java']+[src/PKG/x for x in PURE]+[src/TEST/x for x in ['run_host.py','XiaomiInitialCensusHostTest.java','InitialDiagnosticServiceHost.template','source-splices.json','legacy_initial_census.py']]+[src/'tests/observation-diagnostics'/x for x in ['DiagnosticGraphHost.template','DiagnosticChecks.java']]
 source083=[src/'tests/source083-qualification/predecessor.py',src/'tests/source083-qualification/source-splices.json']
 source085=[src/"tests/source085-qualification/predecessor.py",src/"tests/source085-qualification/source-splices.json"]
 source086=[src/"tests/source086-observation-qualification/predecessor.py",src/"tests/source086-observation-qualification/source-splices.json"]
 source087=[src/'tests/source087-qualification'/n for n in ('bootstrap_app_sources.py','bootstrap-app-splices.json')]
 inputs+=source083+source085+source086+source087
 source098=src/"tests/source098-qualification/source098.py"
 assert (source098.stat().st_size,sha(source098.read_bytes()))==(7204,"533638e7012ae037d815f3a0e0a524a249a4b6389ece64349ae928a26a57110e"),"complete exact098 qualifier"
 current098=runpy.run_path(str(source098));inputs+=current098["source_inputs"](src)
 source099=src/"tests/source099-qualification/source099.py"
 assert (source099.stat().st_size,sha(source099.read_bytes()))==(12784,'de46be18a3b8ea217c84b2421fa931ef41abe0ecebbcb06a83d5609032a2f70a'),"complete exact099 qualifier"
 current099=runpy.run_path(str(source099));inputs+=current099["source_inputs"](src)
 diagnostic_author=src/'tests/observation-diagnostics/run_host.py';diagnostic=runpy.run_path(str(diagnostic_author))
 inputs+=[diagnostic_author]+diagnostic['source115_proof_inputs']()
 before=[ref(p) for p in inputs];tb=[ref(p) for p in tools]
 r={'schema':'hepta.xiaomi-initial-census-diagnostics.host.v1','all_pass':False,'stages':[],'input_before':before,'tools_before':tb,'phone_operations':0,'android_execution':False,'business_completion_verified':False,'additional_node_samples':0,'boundary':'Actual immutable full tracker, Service census adapter and two new recording methods. Android graph/clock and unchanged owner result are explicit host ports; not a device run.'}
 try:
  service=(src/PKG/'HeptaAccessibilityService.java').read_text();spec=json.loads((src/TEST/'source-splices.json').read_text())
  assert sha(source083[0].read_bytes())=='28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d'
  assert sha(source083[1].read_bytes())=='10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61'
  assert sha(source085[0].read_bytes())=='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b'
  assert sha(source085[1].read_bytes())=='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277'
  current85=runpy.run_path(str(source085[0]))
  assert sha(source086[0].read_bytes())=='5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f' and sha(source086[1].read_bytes())=='b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60'
  assert sha(source087[0].read_bytes())=='92676b0ede6b1bc554ad2ad8dae54e3b17bc67bb89651c3b3094a0736536556c' and sha(source087[1].read_bytes())=='2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437'
  service114,source115_service_proof=diagnostic['source115_predecessor'](service.encode(),str(PKG/'HeptaAccessibilityService.java'))
  assert source115_service_proof is not None,'exact current115 Service prefix before unchanged legacy proofs'
  r['source115_service_proof']=source115_service_proof
  service86=runpy.run_path(str(source087[0]))['predecessor'](service114,str(PKG/'HeptaAccessibilityService.java'))
  source087_service_proof=dict(inputs=[ref(p) for p in source087],current_bytes=len(service.encode()),current_sha256=sha(service.encode()),predecessor_bytes=len(service86),predecessor_sha256=sha(service86),proof_copy_only=True,actual_current_methods_execution_required=True)
  service85,source086_service_proof=runpy.run_path(str(source086[0]))['predecessor'](service86)
  service84,source085_service_proof=current85['predecessor'](service85,'HeptaAccessibilityService')
  diagnostics097,source098_diagnostics_proof=current098['maybe_predecessor']((src/PKG/'ObservationDiagnostics.java').read_bytes(),str(PKG/'ObservationDiagnostics.java'))
  diagnostics84,source085_diagnostics_proof=current85['predecessor'](diagnostics097,'ObservationDiagnostics')
  service098,source099_service_proof=current099['maybe_predecessor'](service114,str(PKG/'HeptaAccessibilityService.java'))
  service097,source098_service_proof=current098['maybe_predecessor'](service098,str(PKG/'HeptaAccessibilityService.java'))
  assert source098_diagnostics_proof is not None and source098_service_proof is not None,'whole current098 diagnostic and Service proofs'
  proof_raw,source083_proof=runpy.run_path(str(source083[0]))['predecessor'](service84,'HeptaAccessibilityService')
  proof_service=proof_raw.decode()
  for item in spec['splices']:
   raw=(proof_service if item['file']==str(PKG/'HeptaAccessibilityService.java') else
        diagnostics84.decode() if item['file']==str(PKG/'ObservationDiagnostics.java') else (src/item['file']).read_text())
   assert raw.count(item['after'])==1,('actual production splice missing',item['name'])
  owner=body(service,'    private boolean xiaomiObservationDiagnosticOwner(ObservationRequest request){')
  qualification_owner=body(service84.decode(),'    private boolean xiaomiHomeOwner(ObservationRequest request){')
  assert sha(qualification_owner.encode())==spec['unchanged_owner_method_sha256']
  samplecall='recordXiaomiInitialSampleCensus(request,graph,formStart,formEnd,formCompletedAt);requireObservationWork(request);'
  assert service.count(samplecall)==1
  actual={}
  for key,sig in [('native_census','    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(Graph graph){'),('watermark','    private static Map<String,Object> observationDiagnosticWatermark(ObservationEventWatermark value){'),('sample','    private void recordXiaomiInitialSampleCensus(ObservationRequest request,Graph graph,'),('stale','    private void recordXiaomiInitialGraphStale(ObservationRequest request,String stage,StaleObservation failure,')]:
   actual[key]=body(service,sig)
   assert body(service097.decode(),sig)==body(proof_service,sig),'whole098-qualified complete diagnostic predecessor differs from reviewed producer'
   assert service.count(actual[key])==1,'complete actual098 diagnostic method is extracted verbatim'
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
  old_owner_port='private boolean xiaomiHomeOwner(ObservationRequest r){'
  current_owner_port='private boolean xiaomiObservationDiagnosticOwner(ObservationRequest r){if(r.initialController==null)return false;'
  assert ports.count(old_owner_port)==1 and current_owner_port not in ports,'one original state-only owner-result IO port'
  original_ports=ports;ports=ports.replace(old_owner_port,current_owner_port,1)
  assert ports.replace(current_owner_port,old_owner_port,1)==original_ports,'whole original case template inverse'
  for key in ['watermark','sample','stale']:ports=ports.replace('{{'+key+'}}',actual[key])
  assert '{{' not in ports
  write(generated/'InitialDiagnosticServiceHost.java',ports)
  save(out/'EXTRACTION.json',{'source099_service_proof':source099_service_proof,'historical_production_compiled':False,'source098_service_proof':source098_service_proof,'source098_diagnostics_proof':source098_diagnostics_proof,'owner_io_port_renamed_only':False,'owner_io_port_keeps_legacy_initial_only_scope':True,'ordinary_owner_authority_constructible':False,'original_all_case_bodies_unchanged':True,'source087_service_proof':source087_service_proof,'source086_service_proof':source086_service_proof,'source085_service_proof':source085_service_proof,'source085_diagnostics_proof':source085_diagnostics_proof,'source083_proof':source083_proof,'template_qualification':template_proof,'methods':{k:{'bytes':len(v.encode()),'sha256':sha(v.encode())} for k,v in actual.items()},'qualification_owner_method':{'bytes':len(qualification_owner.encode()),'sha256':sha(qualification_owner.encode())},'current_owner_method':{'bytes':len(owner.encode()),'sha256':sha(owner.encode())},'owner_method_executed':False,'recording_methods_and_census_adapter_verbatim':True,'current_full_tracker_compiled':True,'framework_reads_in_new_methods':False})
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
