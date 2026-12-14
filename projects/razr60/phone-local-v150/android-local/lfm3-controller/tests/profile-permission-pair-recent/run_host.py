#!/usr/bin/env python3
"""Use real production app classes and the existing full-reader Android IO ports."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
def pin(p):
 d=p.read_bytes();return {'path':str(p),'bytes':len(d),'sha256':hashlib.sha256(d).hexdigest()}
def main():
 ap=argparse.ArgumentParser()
 for n in ('compiled-app','baseline-app','android-jar','json-jar','java-home','out'):ap.add_argument('--'+n,required=True,type=pathlib.Path)
 a=ap.parse_args();root=pathlib.Path(__file__).resolve().parent
 a.out.mkdir(parents=True,exist_ok=False);classes=a.out/'classes';classes.mkdir()
 sources=sorted((root.parent/'profile-finishing-recent-init'/'src').rglob('*.java'))+sorted(root.glob('*.java'))
 inputs=[pin(p)for p in sources]+[pin(a.compiled_app),pin(a.baseline_app),pin(a.android_jar),pin(a.json_jar)]
 report={'schema':'hepta.permission-pair-recent-portable-host.v1','passed':False,'phone_operations':0,'inputs':inputs,'stages':[]}
 def run(name,argv):
  argv=list(map(str,argv));start=time.monotonic();r=subprocess.run(argv,capture_output=True,timeout=180)
  for label,data in [('stdout',r.stdout),('stderr',r.stderr)]:(a.out/(name+'.'+label)).write_bytes(data)
  report['stages'].append({'name':name,'argv':argv,'exit_code':r.returncode,'seconds':time.monotonic()-start})
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-4000:])
 try:
  cp=os.pathsep.join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
  run('compile-tests',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
  names={p.relative_to(classes).as_posix()for p in classes.rglob('*.class')}
  for mode,app in [('baseline',a.baseline_app),('candidate',a.compiled_app)]:
   with zipfile.ZipFile(app)as z:
    if names&set(z.namelist()):raise RuntimeError('test production class overlap')
   cp=os.pathsep.join(map(str,[classes,app,a.json_jar,a.android_jar]))
   dest=a.out/(mode.upper()+'.json')
   run(mode,[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.PermissionPairRecentHostTest',mode,dest])
   value=json.loads(dest.read_text())
   if not value['all_pass'] or len(value['names'])!=value['cases']:raise RuntimeError('qualification incomplete')
   report[mode]=value;report[mode+'_result']=pin(dest)
  cp=os.pathsep.join(map(str,[classes,a.compiled_app,a.json_jar,a.android_jar]))
  dest=a.out/'EXISTING-FINISHING.json'
  run('existing-finishing',[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.FinishingRecentHostTest','candidate',dest])
  value=json.loads(dest.read_text())
  if not value['all_pass']or(value['cases'],value['assertions'])!=(38,450):raise RuntimeError('existing full-reader regression changed')
  report['existing_finishing']=value;report['existing_finishing_result']=pin(dest)
  dest=a.out/'ACCEPTED-STATE.json'
  run('accepted-state',[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.PermissionPreparationStateHostTest',dest])
  value=json.loads(dest.read_text())
  if not value['all_pass']or len(value['names'])!=value['cases']:raise RuntimeError('accepted-state regression incomplete')
  report['accepted_state']=value;report['accepted_state_result']=pin(dest)
  if any(pin(pathlib.Path(v['path']))!=v for v in inputs):raise RuntimeError('input changed')
  report.update(passed=True,production_shadow_classes=False,actual_android_lifecycle_executed=False)
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
  print(json.dumps({'passed':report['passed'],'result':pin(a.out/'RESULT.json')}),flush=True)
 return 0
if __name__=='__main__':raise SystemExit(main())
