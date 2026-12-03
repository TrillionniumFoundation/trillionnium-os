"""Actual HOST current/historical execution to attribute one diagnostic check."""
from pathlib import Path
import hashlib,json,os,runpy,subprocess,traceback
R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
S=R/'source';O=R/'host-crop-counter-audit-r2'
G=R/'full185-run-r2/collection/gates/native-calendar-crop-candidates'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def save(p,v):
 p.parent.mkdir(parents=True,exist_ok=True);b=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode()
 with p.open('xb')as f:f.write(b)
 return ref(p)
os.umask(0o077);need(os.getuid()==1000 and not O.exists(),'ordinary UID and fresh output');O.mkdir(mode=0o700)
result=dict(schema='hepta.current118.calendar-crop-counter-causal-host-audit.v1',passed=False,phone_operations=0,original_test_assertions_removed=0,canonical185_pass_claimed=False)
try:
 report=json.loads((G/'RESULT.json').read_bytes());need(report['all_pass']and report['checks']==1928 and report['case_count']==53,'actual complete original53 case result')
 fixture=S/'tests/native-calendar-crop-candidates/CalendarCropCandidatesHost.java';raw=fixture.read_bytes()
 need(pin(raw)==dict(bytes=32908,sha256='6352605008f95306b3307a8ec40b605ed4764588f6d51714fe06afea4c091940'),'complete unchanged original Java cases')
 text=raw.decode();edits=[('    private static int checks;','    private static int checks;\n    private static final Map<String,Integer> checkCounts=new java.util.TreeMap<String,Integer>();'),('private static void need(boolean ok,String why){checks++;','private static void need(boolean ok,String why){Integer count=checkCounts.get(why);checkCounts.put(why,count==null?1:count+1);checks++;'),('result.put("checks",checks);','result.put("checks",checks);result.put("check_counts",checkCounts);')]
 for a,b in edits:need(text.count(a)==1,'exact instrumentation seam');text=text.replace(a,b,1)
 restored=text
 for a,b in reversed(edits):need(restored.count(b)==1,'instrumentation inverse');restored=restored.replace(b,a,1)
 need(restored.encode()==raw,'all original assertions and input behavior byte-exact after inverse')
 helper=S/'tools/current114_provenance.py';need(pin(helper.read_bytes())==dict(bytes=94007,sha256='080689804ff216754dcc697e773517236b190b7cb62010f8a8519cbc92cb32c5'),'exact complete lineage helper')
 q=runpy.run_path(str(helper));outcomes={};sources={}
 for variant in ('actual118','historical114'):
  root=O/variant;classes=root/'classes';classes.mkdir(parents=True);javafile=root/fixture.name;save(javafile,text.encode());inputs=[javafile];sources[variant]=[]
  for name in ('NativeCalendarDateEnvelope.java','NativeCalendarDateProjection.java'):
   relative='src/org/trillionnium/hepta/local/'+name;p=S/relative;b=p.read_bytes();proof=None
   if variant=='historical114':b,proof=q['current115_predecessor'](b,relative)
   target=root/name;save(target,b);inputs.append(target);sources[variant].append(dict(actual=ref(p),compiled=ref(target),historical_proof=proof,historical_execution_only=variant=='historical114'))
  original=report['stages'][0]['argv'];argv=original[:original.index('-d')]+['-d',str(classes)]+list(map(str,inputs))
  for label,command in [('compile',argv)]:
   p=subprocess.run(command,capture_output=True,timeout=60);save(root/(label+'.stdout'),p.stdout);save(root/(label+'.stderr'),p.stderr);need(p.returncode==0,'actual compile '+variant)
  argv=list(report['stages'][1]['argv']);at=argv.index('-cp')+1;argv[at]=str(classes)+os.pathsep+argv[at];argv[-1]=str(root/'replayed')
  p=subprocess.run(argv,capture_output=True,timeout=60);save(root/'execute.stdout',p.stdout);save(root/'execute.stderr',p.stderr);need(p.returncode==0,'actual executable '+variant)
  v=json.loads((root/'replayed/RESULT.json').read_bytes());need(v['all_pass'] and v['checks']==sum(v['check_counts'].values()),'complete diagnostic counter accounting');outcomes[variant]=v
 a,b=outcomes['actual118'],outcomes['historical114'];delta={k:a['check_counts'].get(k,0)-b['check_counts'].get(k,0)for k in sorted(set(a['check_counts'])|set(b['check_counts']))if a['check_counts'].get(k,0)!=b['check_counts'].get(k,0)}
 need(a['checks']==1928 and b['checks']==1929 and delta=={'historical copied original bytes unchanged; no live phone authority':-1},'only one eliminated redundant current-image callback accounts for1929 to1928')
 result.update(passed=True,actual_checks=a['checks'],historical_checks=b['checks'],check_label_delta=delta,production_sources=sources,original_fixture=ref(fixture),all_original_fixture_assertions_preserved=True,all_other_assertion_counts_identical=True,scope='HOST counterfactual causal comparison; original185 result remains failed')
except BaseException:result['error']=traceback.format_exc()
rr=save(O/'RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],error=result.get('error'),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed'] else 1)
