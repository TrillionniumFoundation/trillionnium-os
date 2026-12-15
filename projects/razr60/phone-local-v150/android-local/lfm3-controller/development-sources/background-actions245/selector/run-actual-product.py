#!/usr/bin/env python3
import argparse,pathlib,hashlib,json,subprocess,os,sys,zipfile
ap=argparse.ArgumentParser();ap.add_argument('--jar',required=True,type=pathlib.Path);ap.add_argument('--sha256',required=True);ap.add_argument('--output',required=True,type=pathlib.Path);a=ap.parse_args()
r=pathlib.Path('/home/qq/hepta-2817368e-selector245-r1');out=a.output;out.mkdir(parents=True,exist_ok=False)
classes=out/'test-classes';empty=out/'empty';classes.mkdir();empty.mkdir()
jdk=pathlib.Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin');deps=pathlib.Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
assert ref(a.jar)['sha256']==a.sha256
manifest=json.loads((r/'MANIFEST-v3.json').read_bytes())
for row in manifest['sources']+[manifest['consumer'],manifest['test'],manifest['consumer_test']]:assert ref(pathlib.Path(row['path']))==row
actual=a.jar.parent/'source/src/org/trillionnium/hepta/local'
for name,digest in [('GeneralAppAutoSelection.java','3798af01ead96bc75c6f97eb6738ef4c600a4ec73349c0ea52644bfbef6f0e37'),('DecisionGrammar.java','f9890681e8b85e6c4ec535fef093af6daa8e4ebe2c44b794adf253fc6497cd8e')]:assert ref(actual/name)['sha256']==digest
cp=os.pathsep.join(map(str,[a.jar,deps/'json-20240303.jar',deps/'android.jar']))
base=pathlib.Path('/home/qq/hepta-2817368e-ordinary244-r1/source/sessions')
calc=base/'business244-2817368e-calculator-lfm3-r1/entry-1797352254961953030-general-export/original-001-OFFER.json'
note=base/'business244-2817368e-notally-lfm3-r1/entry-1797352458871199724-general-export/original-001-OFFER.json'
assert ref(calc)['sha256']=='a7500749c00c8f2a89b4e69abe8609eee80f6de4c0e787d5189bf2a79df79ef5'
assert ref(note)['sha256']=='2d34cebf8060973d5ba9455f8b032d7561c2c552fe9447167739ae1bfae5bffc'
record=dict(schema='hepta245.actual-product-selector-regression.v1',passed=False,product=ref(a.jar),manifest=ref(r/'MANIFEST-v3.json'),saved_inputs=[ref(calc),ref(note)],phone_operations=0,model_executions=0,production_sources_compiled=0,model_selection_quality_verified=False,steps=[])
def run(name,args):
 x=subprocess.run(list(map(str,args)),capture_output=True,timeout=120)
 for ext,b in [('stdout',x.stdout),('stderr',x.stderr)]:(out/(name+'.'+ext)).write_bytes(b)
 record['steps'].append(dict(name=name,exit_code=x.returncode,stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
 if x.returncode:raise RuntimeError(x.stderr.decode(errors='replace')[-6000:])
 return x.stdout
try:
 run('compile-test',[jdk/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',cp,'-d',classes,r/'test/Selector245Regression.java'])
 test_classes=[str(p.relative_to(classes)) for p in sorted(classes.rglob('*.class'))]
 assert len(test_classes)==2 and all(p.startswith('org/trillionnium/hepta/local/Selector245Regression') for p in test_classes)
 record['test_classes']=test_classes
 run('java',[jdk/'java','-Xmx512m','-cp',str(classes)+':'+cp,'org.trillionnium.hepta.local.Selector245Regression',calc,out/'java',a.jar,a.jar,note])
 run('consumer',[sys.executable,r/'test/consumer245_regression.py','--java-output',out/'java','--output',out/'CONSUMER-RESULT.json'])
 j=run('javap',[jdk/'javap','-p','-c','-classpath',a.jar,'org.trillionnium.hepta.local.DecisionGrammar']).decode()
 block=j[j.index('static org.trillionnium.hepta.local.DecisionGrammar createGeneralAppSelection('):]
 block=block.split('\n  org.trillionnium.hepta.local.DecisionGrammar compactReasonAndWhitespace',1)[0]
 assert 'GeneralAppAutoSelection$Offer.promptCatalogue' in block and 'GeneralAppAutoSelection$PromptCatalogue.candidateIds' in block
 assert 'GeneralAppAutoSelection$Offer.entries' not in block and 'GeneralAppAutoSelection$Offer.claimGrammar' in block
 record['compiled_grammar_uses_exact_prompt_ids_after_original_claim']=True
 record['java']=json.loads((out/'java/JAVA-RESULT.json').read_bytes())
 record['consumer']=json.loads((out/'CONSUMER-RESULT.json').read_bytes())
 record['passed']=record['java']['passed'] and record['consumer']['passed']
 with zipfile.ZipFile(a.jar) as z:record['production_class_count']=sum(n.endswith('.class') for n in z.namelist())
 assert ref(a.jar)==record['product']
except BaseException as e:record['passed']=False;record['error']=type(e).__name__+': '+str(e)
p=out/'RESULT.json';p.write_text(json.dumps(record,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
print(json.dumps(dict(passed=record['passed'],result=ref(p),error=record.get('error'),java_cases=record.get('java',{}).get('cases'),consumer_cases=record.get('consumer',{}).get('cases'))))
sys.exit(0 if record['passed'] else 1)
