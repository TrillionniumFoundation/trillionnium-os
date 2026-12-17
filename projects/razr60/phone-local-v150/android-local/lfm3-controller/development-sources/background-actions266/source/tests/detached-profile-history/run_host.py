#!/usr/bin/env python3
"""Test the supplied, pinned complete production JAR; never compile a shadow.

All structured Binder/live/process inputs in these tests are labelled HOST
fixtures. Original device dumps and original task files are read-only inputs.
"""
import argparse,hashlib,json,pathlib,subprocess,sys,time
sys.dont_write_bytecode=True
def sha(raw):return hashlib.sha256(raw).hexdigest()
def pin(path):
 raw=path.read_bytes();return {'path':str(path),'bytes':len(raw),'sha256':sha(raw)}
def need(ok,message):
 if not ok:raise RuntimeError(message)
def main():
 p=argparse.ArgumentParser()
 for name in ('compiled-jar','jar-sha256','java','javac','android-jar','json-jar','fixture-dir','notes-task-dir','notes-current-dir','notes-attempt','out'):
  p.add_argument('--'+name,required=True)
 a=p.parse_args();here=pathlib.Path(__file__).resolve().parent;out=pathlib.Path(a.out).resolve()
 need(not out.exists(),'fresh HOST output directory required');out.mkdir(parents=True)
 jar=pathlib.Path(a.compiled_jar).resolve();android=pathlib.Path(a.android_jar).resolve();jsonjar=pathlib.Path(a.json_jar).resolve()
 tests=[here/'DetachedHistory180HostTest.java',here/'NotesRecoverySampleContext180HostTest.java'];stages=[]
 result={'schema':'hepta.detached-history180.complete-jar-host.v1','passed':False,'phone_operations':0,'stages':stages,
         'production_shadow_classes':[],'compiled_production_sources':False,'sample_structures_are_host_authored':True}
 def run(name,argv):
  before=time.monotonic();done=subprocess.run([str(x) for x in argv],capture_output=True,timeout=120)
  stdout=out/(name+'.stdout');stderr=out/(name+'.stderr');stdout.write_bytes(done.stdout);stderr.write_bytes(done.stderr)
  stage={'name':name,'argv':[str(x) for x in argv],'exit_code':done.returncode,'seconds':time.monotonic()-before,'stdout':pin(stdout),'stderr':pin(stderr)}
  stages.append(stage);print(json.dumps(stage),flush=True);return done
 try:
  before=pin(jar);need(before['sha256']==a.jar_sha256,'supplied production JAR pin')
  need(sha(jsonjar.read_bytes())=='6d053659cf6f795951c7c255b9e0d9e70de783f7b380f299aceb52caacbe96f5','exact Android16 JSON implementation')
  need(sha(android.read_bytes())=='d9eb9da824d9e247a352f570f01e1169e725b2954bca9e283a71786c59b59f9a','Android36 API pin')
  source_before=[pin(x) for x in tests];result.update(candidate_jar=before,test_sources=source_before,runner=pin(pathlib.Path(__file__).resolve()),dependencies=[pin(jsonjar),pin(android)])
  classes=out/'classes';classes.mkdir();cp=':'.join(map(str,[jsonjar,jar,android]))
  compile_run=run('compile-tests',[a.javac,'-encoding','UTF-8','-source','17','-target','17','-implicit:none','-sourcepath','',
                                  '-classpath',cp,'-d',classes]+tests)
  need(compile_run.returncode==0,'compile only two test families')
  for path in classes.rglob('*.class'):
   need(str(path.relative_to(classes)).startswith('org/trillionnium/hepta/background/') and path.name.startswith(('DetachedHistory180HostTest','NotesRecoverySampleContext180HostTest')),'no production class shadow')
  cp=':'.join(map(str,[classes,jsonjar,jar,android]));fixture=pathlib.Path(a.fixture_dir).resolve()
  first=run('detached-history',[a.java,'-cp',cp,'org.trillionnium.hepta.background.DetachedHistory180HostTest',fixture,out/'detached-history.json'])
  second=run('notes-recovery',[a.java,'-cp',cp,'org.trillionnium.hepta.background.NotesRecoverySampleContext180HostTest',
             a.notes_task_dir,a.notes_current_dir,a.notes_attempt,fixture/'before-tap-recents.txt',fixture/'before-tap-parsed.json',out/'notes-recovery.json'])
  reports=[]
  for name in ('detached-history.json','notes-recovery.json'):
   path=out/name
   if path.exists():reports.append({'pin':pin(path),'result':json.loads(path.read_bytes())})
  result['reports']=reports
  need(pin(jar)==before and [pin(x) for x in tests]==source_before,'JAR and test source postguard')
  result['current_postguard']=True
  need(first.returncode==0 and second.returncode==0 and len(reports)==2 and all(x['result'].get('passed') is True for x in reports),'both complete production-JAR test groups')
  result['case_count']=sum(x['result'].get('case_count',x['result'].get('cases',0)) for x in reports)
  result['assertions']=sum(x['result'].get('checks',x['result'].get('assertions',0)) for x in reports)
  result['passed']=True
 except BaseException as e:result['error']=type(e).__name__+': '+str(e)
 (out/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({'passed':result['passed'],'result':pin(out/'RESULT.json'),'error':result.get('error')}),flush=True)
 return 0 if result['passed'] else 1
if __name__=='__main__':sys.exit(main())
