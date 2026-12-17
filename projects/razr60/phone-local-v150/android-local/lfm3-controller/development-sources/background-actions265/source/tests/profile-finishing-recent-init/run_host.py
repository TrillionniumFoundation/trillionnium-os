#!/usr/bin/env python3
"""Complete production initialization chain using explicit host Android IO ports.
Requires a real full application class jar. No ADB or phone operations.
"""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
def pin(p):
 raw=p.read_bytes();return {'path':str(p),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 for name in ('compiled-app','android-jar','json-jar','java-home','out'):ap.add_argument('--'+name,required=True,type=pathlib.Path)
 ap.add_argument('--baseline-app',type=pathlib.Path)
 a=ap.parse_args();root=pathlib.Path(__file__).resolve().parent
 a.out=a.out.resolve();a.out.mkdir(parents=True,exist_ok=False)
 classes=a.out/'classes';classes.mkdir()
 sources=sorted((root/'src').rglob('*.java'))
 inputs=[pin(p)for p in sources]+[pin(a.compiled_app),pin(a.android_jar),pin(a.json_jar)]
 if a.baseline_app:inputs.append(pin(a.baseline_app))
 report={'schema':'hepta.finishing-recent-portable-host.v1','passed':False,'phone_operations':0,'stages':[],'inputs':inputs,
  'scope':'Complete production producer/reader/owner/coordinator; explicit Android IO fixtures, no actual Android lifecycle or phone proof'}
 def execute(name,argv):
  argv=list(map(str,argv));before=time.monotonic();r=subprocess.run(argv,capture_output=True,timeout=180)
  (a.out/(name+'.stdout')).write_bytes(r.stdout);(a.out/(name+'.stderr')).write_bytes(r.stderr)
  report['stages'].append({'name':name,'argv':argv,'exit_code':r.returncode,'seconds':time.monotonic()-before,
   'stdout':pin(a.out/(name+'.stdout')),'stderr':pin(a.out/(name+'.stderr'))})
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-4000:])
 try:
  if len(sources)<3:raise RuntimeError('complete host test and Android IO fixture required')
  cp=os.pathsep.join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
  execute('compile',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes]+sources)
  names={p.relative_to(classes).as_posix()for p in classes.rglob('*.class')}
  for mode,jar in ([('baseline',a.baseline_app)]if a.baseline_app else [])+[('candidate',a.compiled_app)]:
   with zipfile.ZipFile(jar)as z:
    overlap=names&set(z.namelist())
    if overlap:raise RuntimeError('test classes shadow production: '+repr(sorted(overlap)))
   cp=os.pathsep.join(map(str,[classes,jar,a.json_jar,a.android_jar]));out=a.out/(mode.upper()+'.json')
   execute(mode,[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.FinishingRecentHostTest',mode,out])
   value=json.loads(out.read_text());expected=(6,68)if mode=='baseline'else(38,450)
   if not value['all_pass']or(value['cases'],value['assertions'])!=expected:raise RuntimeError('unexpected qualification count')
   report[mode]=value;report[mode+'_result']=pin(out)
  if not all(pin(pathlib.Path(v['path']))==v for v in inputs):raise RuntimeError('input changed during qualification')
  report.update(passed=True,production_shadow_classes=False,test_class_count=len(names))
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps({'passed':report['passed'],'result':pin(a.out/'RESULT.json')}),flush=True)
 return 0
if __name__=='__main__':raise SystemExit(main())
