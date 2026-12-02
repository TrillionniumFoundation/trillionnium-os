#!/usr/bin/env python3
"""Canonical wrapper for current calendar grid and private final-input gates."""
import argparse,hashlib,json,os,subprocess,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
HERE=Path(__file__).resolve().parent
BASE=Path('/home/alex/hepta-razr-phone082-root31de-20261128-model-r3/repo')
# Each canonical run reuses its already-complete current projection sibling.
JDK=Path('/home/alex/hepta-razr-resume-20261121-c98f4b30-r1/toolchains/temurin17.0.21-r1/extracted/jdk-17.0.21+9')
JAR=Path('/home/alex/hepta-model-runtime-20261127-model-r1/json-20240303.jar')
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def need(v,m):
 if not v:raise ValueError(m)
def main():
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument('--source',type=Path,required=True);p.add_argument('--output',type=Path,required=True)
 p.add_argument('--java-home',type=Path,default=JDK);p.add_argument('--json-jar',type=Path,default=JAR)
 p.add_argument('--base-source',type=Path,default=BASE);p.add_argument('--base-gate',type=Path)
 a=p.parse_args();S=a.source.resolve();O=a.output.resolve();O.mkdir(exist_ok=False,parents=True)
 report=dict(schema='hepta.calendar083.final-input-canonical.v1',all_pass=False,commands=[],phone_operations=0,model_executions=0,
 synthetic_lifecycle_authority=True,synthetic_model_transcription=True,device_date_selection_verified=False)
 files=[];tool=[]
 try:
  need(a.java_home.resolve()==JDK.resolve() and a.json_jar.resolve()==JAR.resolve(),'same fixed actual Java/JSON tools as child gates')
  projection_gate=a.base_gate.resolve() if a.base_gate is not None else O.parent/'native-calendar-projection/RESULT.json'
  need(projection_gate.is_file(),'actual current projection gate must complete before final-input gate')
  report['current_projection_gate']=ref(projection_gate)
  report['counterfactual_source_root']=str(a.base_source.resolve())
  files=sorted(x for x in HERE.rglob('*') if x.is_file())
  files += [S/'src/org/trillionnium/hepta/local'/n for n in ['NativeCalendarDateIntent.java','NativeCalendarDateProjection.java','NativeCalendarDateProtocol.java','NativeAppSession.java','HeptaAccessibilityService.java','LocalTaskController.java']]
  report['source_inputs_before']=[ref(x) for x in files];tool=[JDK/'bin/java',JDK/'bin/javac',JDK/'lib/modules',JDK/'lib/ct.sym',JAR]
  report['tools_before']=[ref(x) for x in tool]
  env=dict(os.environ)
  for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE'):env.pop(k,None)
  todo=[('visible-grid',[sys.executable,'-B',HERE/'run_grid_host.py','--source',S,'--output',O/'visible-grid','--base-source',S,'--base-gate',projection_gate]),
        ('final-action',[sys.executable,'-B',HERE/'run_action_host.py','--source',S,'--output',O/'final-action','--base-source',a.base_source])]
  for name,args in todo:
   started=time.monotonic();r=subprocess.run(list(map(str,args)),env=env,cwd=S,capture_output=True,timeout=360)
   (O/(name+'.stdout')).write_bytes(r.stdout);(O/(name+'.stderr')).write_bytes(r.stderr)
   entry=dict(name=name,argv=list(map(str,args)),returncode=r.returncode,elapsed_seconds=time.monotonic()-started,stdout=ref(O/(name+'.stdout')),stderr=ref(O/(name+'.stderr')))
   if (O/name/'RESULT.json').exists():entry['result']=ref(O/name/'RESULT.json')
   # Child folder spelling is explicit; result membership never inferred from rc.
   q=O/('visible-grid' if name=='visible-grid' else 'final-action')/'RESULT.json'
   if q.exists():entry['result']=ref(q)
   report['commands'].append(entry);need(r.returncode==0 and q.exists(),'actual child failed '+name)
   result=json.loads(q.read_bytes());need(result['all_pass'] is True,'child original failed '+name)
   if name=='visible-grid':
    need(result['case_count']==39 and len(result['cases'])==39 and all(c['passed'] is True for c in result['cases']),'complete visible grid cases')
    report['grid_cases']=39
   else:
    need(result['current_cases']['all_pass'] is True and result['current_cases']['cases']==18 and result['baseline_cases']['all_pass'] is True and result['baseline_cases']['cases']==1,'actual final action and counterfactual cases')
    report['action_cases']=18;report['counterfactual_cases']=1
  report['source_inputs_after']=[ref(x) for x in files];report['tools_after']=[ref(x) for x in tool]
  report['source_inputs_unchanged']=report['source_inputs_before']==report['source_inputs_after'];report['tools_unchanged']=report['tools_before']==report['tools_after']
  need(report['source_inputs_unchanged'] and report['tools_unchanged'],'original source/tool bytes stable')
  report['case_count']=58;report['all_pass']=True
 except Exception as e:report['error']=type(e).__name__+': '+str(e)
 (O/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2,allow_nan=False)+'\n')
 print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),result=ref(O/'RESULT.json'))))
 return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
