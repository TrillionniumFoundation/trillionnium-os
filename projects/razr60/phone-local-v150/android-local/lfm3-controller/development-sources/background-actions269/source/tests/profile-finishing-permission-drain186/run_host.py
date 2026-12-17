#!/usr/bin/env python3
"""Run the exact v185 finishing-row regression with real production classes. No ADB."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
def pin(p):
 raw=p.read_bytes();return {'path':str(p),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 for x in ('compiled-app','baseline-app','android-jar','json-jar','java-home','out'):ap.add_argument('--'+x,required=True,type=pathlib.Path)
 a=ap.parse_args();root=pathlib.Path(__file__).resolve().parent;source=root.parent
 a.out.mkdir(parents=True,exist_ok=False);classes=a.out/'classes';classes.mkdir()
 sources=sorted((source/'profile-finishing-recent-init/src').rglob('*.java'))+[source/'profile-permission-pair-recent/PermissionPairRecentHostTest.java',root/'FinishingPermissionDrain186HostTest.java']
 fixture=root/'fixture/ctrip185-owned-recent.txt'
 inputs=[pin(p)for p in sources+[fixture,a.compiled_app,a.baseline_app,a.android_jar,a.json_jar]]
 report={'schema':'hepta.finishing-drain186-host-run.v1','passed':False,'phone_operations':0,'inputs':inputs,'stages':[]}
 def run(name,argv):
  start=time.monotonic();r=subprocess.run(list(map(str,argv)),capture_output=True,timeout=120)
  for ext,raw in [('stdout',r.stdout),('stderr',r.stderr)]:(a.out/(name+'.'+ext)).write_bytes(raw)
  report['stages'].append({'name':name,'argv':list(map(str,argv)),'exit_code':r.returncode,'seconds':time.monotonic()-start,
     'stdout':pin(a.out/(name+'.stdout')),'stderr':pin(a.out/(name+'.stderr'))})
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-6000:])
 try:
  cp=os.pathsep.join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
  run('compile',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes]+sources)
  names={p.relative_to(classes).as_posix()for p in classes.rglob('*.class')}
  for mode,jar in [('baseline',a.baseline_app),('candidate',a.compiled_app)]:
   with zipfile.ZipFile(jar)as z:
    overlap=names&set(z.namelist())
    if overlap:raise RuntimeError('production shadow classes: '+repr(sorted(overlap)))
   cp=os.pathsep.join(map(str,[classes,jar,a.json_jar,a.android_jar]));result=a.out/(mode.upper()+'.json')
   run(mode,[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.FinishingPermissionDrain186HostTest',mode,result,fixture])
   value=json.loads(result.read_text())
   if not value['passed']:raise RuntimeError(mode+' did not pass')
   report[mode]=value;report[mode+'_result']=pin(result)
  if not all(pin(pathlib.Path(x['path']))==x for x in inputs):raise RuntimeError('input changed during qualification')
  report.update(passed=True,production_shadow_classes=False,test_class_count=len(names))
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps({'passed':report['passed'],'report':pin(a.out/'RESULT.json')}),flush=True)
if __name__=='__main__':main()
