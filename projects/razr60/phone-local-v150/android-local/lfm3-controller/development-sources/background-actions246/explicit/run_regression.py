#!/usr/bin/env python3
import argparse, hashlib, json, os, pathlib, subprocess, sys, zipfile
ap=argparse.ArgumentParser();ap.add_argument('--root',type=pathlib.Path,default=pathlib.Path('/home/qq/hepta-2817368e-explicit246-r1'))
ap.add_argument('--jar',type=pathlib.Path);ap.add_argument('--sha256');ap.add_argument('--output',type=pathlib.Path,required=True)
a=ap.parse_args();r=a.root;out=a.output;out.mkdir(parents=True,exist_ok=False)
base=pathlib.Path('/home/qq/hepta-2817368e-integrated245-r3/build-r1')
jdk=pathlib.Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
deps=pathlib.Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
manifest=json.loads((r/'MANIFEST.json').read_bytes())
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
for row in manifest['sources']+manifest['consumers']:assert ref(pathlib.Path(row['path']))==row
empty=out/'empty';empty.mkdir();classes=out/'test-classes';classes.mkdir()
record=dict(schema='hepta246.explicit-target-regression.v1',passed=False,phone_operations=0,model_executions=0,
 manifest=ref(r/'MANIFEST.json'),steps=[],production_sources_compiled=0,actual_phone_or_model_quality_verified=False)
def run(name,args):
 v=subprocess.run(list(map(str,args)),capture_output=True,timeout=180)
 for ext,b in [('stdout',v.stdout),('stderr',v.stderr)]:(out/(name+'.'+ext)).write_bytes(b)
 record['steps'].append(dict(name=name,exit_code=v.returncode,stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
 if v.returncode:raise RuntimeError(v.stderr.decode(errors='replace')[-7000:])
 return v.stdout
try:
 if a.jar is None:
  assert ref(base/'compiled-app.jar')==manifest['baseline_product']
  product=out/'candidate-overlay.jar';pc=out/'candidate-classes';pc.mkdir()
  cp=os.pathsep.join(map(str,[base/'compiled-app.jar',deps/'json-20240303.jar',deps/'android.jar']))
  sources=[pathlib.Path(row['path']) for row in manifest['sources']]
  run('compile-candidate',[jdk/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',cp,'-d',pc]+sources)
  overlay={str(p.relative_to(pc)):p.read_bytes() for p in pc.rglob('*.class')}
  with zipfile.ZipFile(base/'compiled-app.jar') as src,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as dst:
   for name in src.namelist():dst.writestr(name,overlay.pop(name,src.read(name)))
   for name,b in overlay.items():dst.writestr(name,b)
  record.update(production_sources_compiled=len(sources),candidate_overlay_not_final_product=True)
 else:
  product=a.jar;assert a.sha256 and ref(product)['sha256']==a.sha256
  for row in manifest['sources']:
   source=product.parent/'source/src/org/trillionnium/hepta/local'/pathlib.Path(row['path']).name
   assert ref(source)['sha256']==row['sha256']
  record['candidate_overlay_not_final_product']=False
 record['product']=ref(product)
 cp=os.pathsep.join(map(str,[product,deps/'json-20240303.jar',deps/'android.jar']))
 tests=[r/'test/Selector245Regression.java',r/'test/Explicit246Regression.java']
 run('compile-test',[jdk/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',cp,'-d',classes]+tests)
 record['test_classes']=[str(p.relative_to(classes)) for p in classes.rglob('*.class')]
 assert all('/Selector245Regression' in p or '/Explicit246Regression' in p for p in record['test_classes'])
 calc=pathlib.Path('/home/qq/hepta-2817368e-ordinary245-r1/source/sessions/business245-2817368e-calculator-lfm3-r1/entry-1797354788542234297-general-export/original-001-OFFER.json')
 note=pathlib.Path('/home/qq/hepta-2817368e-ordinary245-r1/source/sessions/business245-2817368e-notally-lfm3-r1/entry-1797354995835793409-general-export/original-001-OFFER.json')
 record['saved_inputs']=[ref(calc),ref(note)]
 run('old-selector-java',[jdk/'java','-Xmx512m','-cp',str(classes)+':'+cp,'org.trillionnium.hepta.local.Selector245Regression',calc,out/'old-selector',product,product,note])
 run('explicit-java',[jdk/'java','-Xmx512m','-cp',str(classes)+':'+cp,'org.trillionnium.hepta.local.Explicit246Regression',calc,note,out/'JAVA-RESULT.json',product])
 run('consumer',[sys.executable,r/'test/consumer246_regression.py','--root',r,'--output',out/'CONSUMER-RESULT.json'])
 before=(r/'original/GeneralAppSession.java').read_text()
 after=pathlib.Path(next(row['path'] for row in manifest['sources'] if row['path'].endswith('/GeneralAppSession.java'))).read_text()
 if a.jar is not None:after=(product.parent/'source/src/org/trillionnium/hepta/local/GeneralAppSession.java').read_text()
 anchor='        GeneralAppConfirmation awaitConfirmation('
 assert before[before.index(anchor):]==after[after.index(anchor):]
 a0='    static final class DispatchGate {';a1='    static final class Run extends Operation implements GeneralAppResource.Owner {'
 assert before[before.index(a0):before.index(a1)]==after[after.index(a0):after.index(a1)]
 old_model=before[before.index('            DecisionGrammar grammar=DecisionGrammar.createGeneralAppSelection('):before.index(anchor)]
 new_model=after[after.index('            DecisionGrammar grammar=DecisionGrammar.createGeneralAppSelection('):after.index(anchor)]
 assert old_model==new_model
 assert after.index('automaticOffer.consumeExplicit(gate.frame())')<after.index('DecisionGrammar.createGeneralAppSelection(')
 assert after.index('recheckCatalogue();requireCurrent();',after.index('automaticOffer.consumeExplicit'))<after.index('new File(routingDirectory,"EXPLICIT.json")')
 assert after.count('new File(routingDirectory,"EXPLICIT.json")')==1
 record['source_boundary']={'DispatchGate_DispatchClaim_Operation_unchanged':True,'awaitConfirmation_to_eof_unchanged':True,
   'original_model_selector_body_unchanged':True,'explicit_before_selector_request':True,'fresh_catalogue_resolve_before_explicit_evidence':True,
   'run_loop_dispatch_cleanup_terminal_fields_unchanged':True}
 j=run('javap-session',[jdk/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppSession$Run']).decode()
 block=j[j.index('private void selectAutomaticApp()'):j.index('org.trillionnium.hepta.local.GeneralAppConfirmation awaitConfirmation(')]
 assert block.index('consumeExplicit')<block.index('createGeneralAppSelection')
 assert 'EXPLICIT.json' in block and 'deterministic_explicit_target' in block
 record['compiled_explicit_branch_before_original_model_request']=True
 record['java']=json.loads((out/'JAVA-RESULT.json').read_bytes());record['old_selector']=json.loads((out/'old-selector/JAVA-RESULT.json').read_bytes())
 record['consumer']=json.loads((out/'CONSUMER-RESULT.json').read_bytes())
 record['passed']=all(record[k]['passed'] for k in ['java','old_selector','consumer'])
 assert ref(product)==record['product']
except BaseException as e:record['error']=type(e).__name__+': '+str(e)
p=out/'RESULT.json';p.write_text(json.dumps(record,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
print(json.dumps(dict(passed=record['passed'],result=ref(p),error=record.get('error'),java_cases=record.get('java',{}).get('cases'),consumer_cases=record.get('consumer',{}).get('cases'))))
sys.exit(0 if record['passed'] else 1)
