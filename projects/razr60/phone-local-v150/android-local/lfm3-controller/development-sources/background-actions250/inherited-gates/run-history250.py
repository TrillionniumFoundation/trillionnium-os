#!/usr/bin/env python3
"""Saved actual247 loop regression on a candidate overlay or exact full product."""
import argparse,hashlib,json,os,subprocess,sys,zipfile
from pathlib import Path
assert hashlib.sha256((Path(__file__).resolve().parent/'back_source250.py').read_bytes()).hexdigest()=='19efe49a2503b0649cc3c99a96e6f93b718ddc795d5fcfb4df024b3c34b0c1aa'
from back_source250 import BackSource250
ROOT=Path('/home/qq/hepta-2817368e-history249-r1')
BASE=Path('/home/qq/hepta-2817368e-integrated248-r2/build-r1')
BASE_SHA='00aed8ff1794c4783bb9754105bc8618ef06a9b9d30f9990506cfa7867aa5b28'
JDK=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
DEPS=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
ORIGINAL=Path('/home/qq/hepta-2817368e-ordinary247-r1/source/sessions/business247-2817368e-calculator-lfm3-r1/entry-1797364920250964553-general-export')
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 p=argparse.ArgumentParser();p.add_argument('--output',type=Path,required=True);p.add_argument('--jar',type=Path,required=True);p.add_argument('--sha256');a=p.parse_args();out=a.output;out.mkdir(parents=True,exist_ok=False)
 empty=out/'empty-sourcepath';empty.mkdir();tests=out/'test-classes';tests.mkdir()
 result=dict(schema='hepta250.inherited-accepted-history-calculator-regression.v1',passed=False,phone_operations=0,model_executions=0,steps=[],actual_business_quality_verified=False)
 def run(name,cmd):
  r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=180)
  (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
  result['steps'].append(dict(name=name,exit_code=r.returncode,stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
  if r.returncode:raise RuntimeError(name+': '+r.stderr.decode(errors='replace')[-12000:])
  return r.stdout
 try:
  assert ref(BASE/'compiled-app.jar')['sha256']==BASE_SHA
  manifest=json.loads((ROOT/'CANDIDATE.json').read_bytes());sources=[];families=[]
  for row in manifest['sources']:
   source=ROOT/row['relative'];actual=ref(source);assert actual['bytes']==row['bytes'] and actual['sha256']==row['sha256'];sources.append(actual)
   families.append(row['relative'][4:-5]);pre=BASE/'source'/row['relative']
   if row['preimage_sha256'] is None:assert not pre.exists()
   else:assert ref(pre)['sha256']==row['preimage_sha256']
  result['source_pins']=sources;result['base_product']=ref(BASE/'compiled-app.jar')
  cp=os.pathsep.join(map(str,(BASE/'compiled-app.jar',DEPS/'json-20240303.jar',DEPS/'android.jar')))
  if a.jar:
   assert a.sha256 and ref(a.jar)['sha256']==a.sha256;product=a.jar
   back=BackSource250(product);result['exact_back_inverse']=back.evidence
   for row in manifest['sources']:
    current=product.parent/'source'/row['relative'];assert hashlib.sha256(back.source_text(current).encode()).hexdigest()==row['sha256']
   families.append('org/trillionnium/hepta/local/GeneralAppResource')
   result.update(production_sources_compiled=0,candidate_overlay_not_final_product=False)
  else:
   classes=out/'candidate-classes';classes.mkdir()
   run('compile-candidate',[JDK/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',cp,'-d',classes]+[r['path'] for r in sources])
   new={str(p.relative_to(classes)):p.read_bytes() for p in classes.rglob('*.class')}
   family=lambda n:any(n==f+'.class' or n.startswith(f+'$') for f in families)
   assert new and all(family(n) for n in new);product=out/'candidate-overlay.jar'
   with zipfile.ZipFile(BASE/'compiled-app.jar') as before,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as after:
    for n in before.namelist():
     if not family(n):after.writestr(n,before.read(n))
    for n,b in sorted(new.items()):after.writestr(n,b)
   result.update(production_sources_compiled=4,candidate_overlay_not_final_product=True,changed_class_families=families)
  result['product']=ref(product)
  candidate=ROOT/'src/org/trillionnium/hepta/local'
  before=(BASE/'source/src/org/trillionnium/hepta/local/GeneralAppSession.java').read_text();after=(candidate/'GeneralAppSession.java').read_text()
  for added in ('        final GeneralAppActionHistory actionHistory;\n','            actionHistory=new GeneralAppActionHistory(task,intent.ownerSha256);\n','                        actionHistory.record(step+1,view.evidence,action,reply.modelRunId,effect);\n'):
   assert after.count(added)==1;after=after.replace(added,'',1)
  assert after==before
  before=(BASE/'source/src/org/trillionnium/hepta/local/GeneralAppObservation.java').read_text();after=(candidate/'GeneralAppObservation.java').read_text()
  for added in ('        if(GeneralAppCalculatorKeys.allows(run.resource.target(),action,node))return GeneralAppActionPolicy.Verdict.ALLOW;\n','        run.actionHistory.appendPrompt(prompt,MAX_PROMPT_UTF8);\n'):
   assert after.count(added)==1;after=after.replace(added,'',1)
  assert after==before
  with zipfile.ZipFile(BASE/'compiled-app.jar') as first,zipfile.ZipFile(product) as second:
   for name in first.namelist():
    if not any(name==f+'.class' or name.startswith(f+'$') for f in families):assert first.read(name)==second.read(name),name
  result['source_boundary_scope']='original249 guards after exact approved250 Back inverse'
  result['source_boundary']=dict(existing_Session_exact_after_three_insertions_removed=True,existing_Observation_exact_after_two_insertions_removed=True,
   dispatch_implementation_byte_source_unchanged=True,generic_action_policy_unchanged=True,confirmation_and_claims_unchanged=True,
   original_lease_model_deadlines_and_Max20_unchanged=True,accepted_history_has_no_action_or_native_calls=True)
  cp=os.pathsep.join(map(str,(product,DEPS/'json-20240303.jar',DEPS/'android.jar')))
  run('compile-tests',[JDK/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',cp,'-d',tests,ROOT/'test/TaskHistory249Regression.java'])
  assert all('TaskHistory249Regression' in str(p.relative_to(tests)) for p in tests.rglob('*.class'))
  for mode,jar in [('baseline',BASE/'compiled-app.jar'),('candidate',product)]:
   runtime_cp=os.pathsep.join(map(str,(tests,jar,DEPS/'json-20240303.jar',DEPS/'android.jar')))
   run(mode,[JDK/'java','-Xmx512m','-cp',runtime_cp,'org.trillionnium.hepta.local.TaskHistory249Regression',mode,ORIGINAL,out/(mode.upper()+'.json'),jar])
   result[mode]=json.loads((out/(mode.upper()+'.json')).read_bytes())
  bytecode=run('javap-run',[JDK/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppSession$Run']).decode()
  assert bytecode.index('GeneralAppObservation.dispatch:')<bytecode.index('GeneralAppActionHistory.record:')
  observation=run('javap-observation',[JDK/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppObservation']).decode()
  assert 'GeneralAppActionHistory.appendPrompt:' in observation and 'GeneralAppCalculatorKeys.allows:' in observation
  result['compiled_actual_call_sites_bound']=True
  result['actual_saved_inputs']=[ref(ORIGINAL/n) for n in ('original-011-RESULT.json','original-060-task-owner.json','original-064-prompt.txt','original-071-prompt.txt')]
  assert result['actual_saved_inputs'][0]['sha256']=='7ca42fdba812f668c770c8218a42d46a2db07f634ce24729acea67ae08d2496d'
  result['passed']=result['baseline']['passed'] and result['candidate']['passed'];assert ref(product)==result['product'];back.verify()
 except BaseException as e:result['error']=type(e).__name__+': '+str(e)
 (out/'RESULT.json').write_text(json.dumps(result,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
 print(json.dumps(dict(passed=result['passed'],result=ref(out/'RESULT.json'),error=result.get('error')),ensure_ascii=False),flush=True)
 return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
