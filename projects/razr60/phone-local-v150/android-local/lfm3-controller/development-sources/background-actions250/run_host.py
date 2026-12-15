#!/usr/bin/env python3
"""Actual249 baseline plus inert preparation tests; never signs or calls a phone."""
import argparse,hashlib,json,os,subprocess,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parent
BASE=Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1/compiled-app.jar')
BASE_SHA='6f0a5c64983b6d7fbaf687236c1a85a0b96d8bb5729501ccb5895ace715e76ca'
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
SDK=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
CLOCK=Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1/source/tests/profile-finishing-recent-init/src/android/os/SystemClock.java')
SESSION=Path('/home/qq/hepta-2817368e-ordinary247-r1/source/sessions/business247-2817368e-notally-lfm3-r1')
TERMINAL=SESSION/'entry-1797364507131021904-general-poll/original-008-RESULT.json'
EXPORT=SESSION/'entry-1797364523791606128-general-export'
ATTEMPT=EXPORT/'original-016-attempt-6abeb598-238d-4677-9723-025f3a053023.result.json'
FRESH=EXPORT/'original-023-observation-1c2598fa888440228e4d2063347af271.json'
def ref(path):
 b=path.read_bytes();return dict(path=str(path),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def need(v,m):
 if not v:raise RuntimeError(m)
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',type=Path,required=True)
 ap.add_argument('--product-jar',type=Path);ap.add_argument('--product-sha256');a=ap.parse_args()
 out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
 report=dict(schema='hepta.back-preparation-after249-regression.v1',passed=False,phone_operations=0,models_started=0,
  actual_phone_business_success=False,source_review_not_live_authority=True,stages=[])
 def run(name,cmd):
  r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=240)
  so=out/(name+'.stdout');se=out/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=name,exit_code=r.returncode,stdout=ref(so),stderr=ref(se)))
  need(r.returncode==0,name+': '+r.stderr.decode(errors='replace')[-12000:]);return r.stdout.decode()
 try:
  need(ref(BASE)['sha256']==BASE_SHA,'frozen249 product changed')
  expected={TERMINAL:'2467b46f385f6c8d408238254965fd442547506a72e01e50203c6462b1b215b0',
   ATTEMPT:'de17c8fdbefec79726d129acef7857870fe2aabdf0148e9d39aead23f2788ae6',
   FRESH:'6bdcd22f9637ee6164fab466cca2b54df33d4a0644b934498c84e2c147a74b81',
   CLOCK:'6345d5dfd84a839aefc7af9d423e43a505e80dc0ec897781c505293bbd883df5'}
  for p,sha in expected.items():need(ref(p)['sha256']==sha,'original fixture changed '+str(p))
  manifest=json.loads((ROOT/'CANDIDATE.json').read_text());sources=[];families=[]
  for row in manifest['sources']:
   name=Path(row['path']).name;p=ROOT/'src/org/trillionnium/hepta/local'/name
   need(ref(p)['sha256']==row['sha256'] and ref(p)['bytes']==row['bytes'],'candidate source changed')
   before=BASE.parent/'source/src/org/trillionnium/hepta/local'/name
   need(ref(before)['sha256']==row['preimage_sha256'],'wrong baseline source')
   sources.append(p);families.append('org/trillionnium/hepta/local/'+name[:-5])
  report['inputs']=[ref(p) for p in [BASE,ROOT/'CANDIDATE.json',ROOT/'test/BackPreparationHostTest.java',SDK/'android.jar',SDK/'json-20240303.jar',*expected,*sources]]
  cp=os.pathsep.join(map(str,[BASE,SDK/'json-20240303.jar',SDK/'android.jar']))
  if a.product_jar:
   product=a.product_jar.resolve();need(a.product_sha256 and ref(product)['sha256']==a.product_sha256,'full product pin differs')
   for p in sources:need(ref(product.parent/'source/src/org/trillionnium/hepta/local'/p.name)['sha256']==ref(p)['sha256'],'whole product source differs')
   report.update(production_sources_compiled=0,candidate_overlay=False)
  else:
   production=out/'candidate-classes';production.mkdir()
   run('compile-two-production-sources',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',production,*sources])
   entries={p.relative_to(production).as_posix():p.read_bytes() for p in production.rglob('*.class')}
   belongs=lambda name:any(name==f+'.class' or name.startswith(f+'$') for f in families)
   need(entries and all(belongs(name) for name in entries),'compiled unrelated production family')
   product=out/'candidate-overlay.jar'
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as new:
    for name in old.namelist():
     if not belongs(name):new.writestr(name,old.read(name))
    for name,raw in sorted(entries.items()):new.writestr(name,raw)
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(product) as new:
    unchanged=[name for name in old.namelist() if not belongs(name)]
    need(all(old.read(name)==new.read(name) for name in unchanged),'unrelated class changed')
   report.update(production_sources_compiled=2,candidate_overlay=True,unchanged_other_product_entries=len(unchanged))
  report['product']=ref(product)
  testclasses=out/'test-classes';testclasses.mkdir();cp=os.pathsep.join(map(str,[product,SDK/'json-20240303.jar',SDK/'android.jar']))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',testclasses,CLOCK,ROOT/'test/BackPreparationHostTest.java'])
  for jar in [BASE,product]:
   with zipfile.ZipFile(jar) as z:overlap=set(z.namelist())&{p.relative_to(testclasses).as_posix() for p in testclasses.rglob('*.class')}
   need(not overlap,'fixture shadows production '+str(overlap))
  report['production_classes_shadowed']=False
  for mode,jar in [('baseline',BASE),('candidate',product)]:
   cp=os.pathsep.join(map(str,[testclasses,jar,SDK/'json-20240303.jar',SDK/'android.jar']))
   destination=out/(mode+'.json')
   run(mode,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.local.BackPreparationHostTest',mode,TERMINAL,ATTEMPT,FRESH,jar,destination])
   report[mode]=json.loads(destination.read_text());need(report[mode]['passed'],mode+' refused')
  resource=run('javap-resource',[JAVA/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppResource'])
  prepared=run('javap-prepared',[JAVA/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppResource$PreparedBack'])
  observation=run('javap-observation',[JAVA/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppObservation'])
  part=resource[resource.index(' prepareBack('):resource.index('static long preparedBackDeadline(')]
  need('BrokerProtocol$Request.parse:' in part and 'exchangeGeneralBackWithPeer:' not in part,'prepare must parse and never enter transport')
  part=observation[observation.index(' dispatchSystemBack('):observation.index('static long backPreparationDeadline(')]
  need(part.index('GeneralAppResource.prepareBack:')<part.index('Run.claimAction:'),'claim precedes preparation')
  need(part.index('PreparedBack.requireReady:')<part.index('Run.claimAction:'),'readiness must precede claim')
  capture=observation[observation.index(' captureOnce('):observation.index(' compareGraphRows(')]
  need(capture.count('Graph.read:')==3 and 'GENERAL_APP_BACK_GRAPH_CHANGED_AFTER_PROOF' in capture,
       'Back must completely recheck AX after final privileged proof')
  need(observation.count('PreparedBack.send:')==1 and resource.count('exchangeGeneralBackWithPeer:')==1,'duplicate send path')
  part=prepared[prepared.index('synchronized org.json.JSONObject send('):]
  need(part.index('requireReady:')<part.index('Field entered:Z')<part.index('invokestatic'),'send must mark entry before outer transport accessor')
  previous=(BASE.parent/'source/src/org/trillionnium/hepta/local/GeneralAppResource.java').read_text()
  current=(ROOT/'src/org/trillionnium/hepta/local/GeneralAppResource.java').read_text()
  marker='            BackgroundSession.RootRpcReply result=null;String failure=null;'
  last='        PublicOwnGroupPolicy.AppDisplay appDisplay('
  need(previous[previous.index(marker):previous.index(last)]==current[current.index(marker):current.index(last)],'root result and failure receipt body changed')
  need(previous[previous.index(last):]==current[current.index(last):],'resource lifecycle or cleanup changed')
  previous=(BASE.parent/'source/src/org/trillionnium/hepta/local/GeneralAppObservation.java').read_text()
  current=(ROOT/'src/org/trillionnium/hepta/local/GeneralAppObservation.java').read_text()
  post_graph=current[current.index('            if(backPreparation){'):current.index('            freshNeed(first.taskTokenId.equals(last.taskTokenId)')]
  need('c=Graph.read(run,deadline);' in post_graph and 'freshNeed(b.sha256.equals(c.sha256)&&b.window.same(c.window)' in post_graph
       and 'last.requireMatches(' in post_graph and 'b.close();b=c;c=null;' in post_graph,
       'final full graph must match and replace the older retained AX handles only in Back preparation')
  first='    JSONObject dispatch(ActionDecision action,String modelRunId)throws Exception{';last='    /** Back has no invented AX node.'
  need(previous[previous.index(first):previous.index(last)]==current[current.index(first):current.index(last)],'AX node dispatch changed')
  report['compiled_source_boundaries']=dict(prepare_parses_before_claim=True,prepare_has_no_RootRpc=True,
   exactly_one_claim_send_callsite=True,entered_mark_precedes_transport=True,original_v6_reply_and_error_receipts_unchanged=True,
   original_resource_cleanup_unchanged=True,AX_node_dispatch_unchanged=True,original_total_deadline_not_extended=True,
   Back_only_complete_AX_read_after_final_proof=True,post_proof_graph_equality_not_relaxed=True)
  need(all(ref(Path(r['path']))==r for r in report['inputs']),'qualification input changed')
  need(ref(product)==report['product'],'candidate product changed during checks');report['passed']=True
 except BaseException as error:report['error']=type(error).__name__+': '+str(error)
 (out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps(dict(passed=report['passed'],result=ref(out/'RESULT.json'),error=report.get('error')),ensure_ascii=False),flush=True)
 return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
