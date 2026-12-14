#!/usr/bin/env python3
"""Real production diagnostic regression, external actual values, no device I/O."""
import argparse,hashlib,json,os,pathlib,subprocess,zipfile
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--source',type=pathlib.Path,required=True);ap.add_argument('--out',type=pathlib.Path,required=True);ap.add_argument('--fixture',type=pathlib.Path,required=True);ap.add_argument('--baseline',type=pathlib.Path,required=True);ap.add_argument('--compiled-app',type=pathlib.Path);a=ap.parse_args()
 s=a.source.resolve();o=a.out.resolve();o.mkdir(exist_ok=False)
 prior=pathlib.Path('/home/qq/hepta-razr-941a-20261205');jdk=prior/'toolchains-audit-r1/jdk-17.0.21+9'
 android=prior/'toolchain-android-r1/platform-api36/android-36/android.jar';donor=prior/'candidate149-integrated-r1';jsonjar=prior/'toolchains-audit-r1/json-20240303.jar'
 pins=json.loads((s/'native/calendar-ocr-runtime-pins.json').read_text());jars=[donor/'ocr-java'/pathlib.Path(x['path']).name for x in pins['java_jars']]
 deps=[android,donor/'compile-only-window-infos.jar',*jars]
 report={'schema':'hepta.xiaomi153-first-rejection-qualification.v1','passed':False,'phone_operations':0,'source':str(s),'fixture':str(a.fixture),'fixture_sha256':sha(a.fixture),'first_lost_real_pair_reconstructed':False,'steps':[]}
 def run(name,cmd):
  r=subprocess.run(list(map(str,cmd)),cwd=s,capture_output=True,timeout=180)
  (o/(name+'.stdout')).write_bytes(r.stdout);(o/(name+'.stderr')).write_bytes(r.stderr)
  report['steps'].append({'name':name,'exit_code':r.returncode})
  (o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-4000:])
  print(json.dumps({'step':name,'passed':True}),flush=True)
 sources=sorted((s/'src').rglob('*.java'))
 if a.compiled_app:jar=a.compiled_app.resolve()
 else:
  c=o/'production';c.mkdir()
  run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',c,*sources])
  jar=o/'compiled-app.jar'
  with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
   for p in sorted(c.rglob('*.class')):z.write(p,p.relative_to(c).as_posix())
 with zipfile.ZipFile(jar) as z:assert not any(x.startswith('android/') for x in z.namelist())
 platform=o/'platform';platform.mkdir()
 run('compile-clock-port',[jdk/'bin/javac','--release','8','-proc:none','-d',platform,s/'tests/xiaomi-first-rejected-pair/platform/android/os/SystemClock.java'])
 assert sorted(p.relative_to(platform).as_posix() for p in platform.rglob('*.class'))==['android/os/SystemClock.class']
 t=o/'tests';t.mkdir()
 run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[jsonjar,jar,*deps])),'-d',t,s/'tests/xiaomi-first-rejected-pair/XiaomiFirstRejectedPairHostTest.java'])
 with zipfile.ZipFile(jar) as z:
  assert not set(z.namelist()).intersection(p.relative_to(t).as_posix() for p in t.rglob('*.class'))
 results=[]
 for mode,app in [('baseline',a.baseline),('candidate',jar)]:
  result=o/(mode+'.json')
  run(mode,[jdk/'bin/java','-cp',os.pathsep.join(map(str,[platform,t,jsonjar,app,*deps])),'org.trillionnium.hepta.local.XiaomiFirstRejectedPairHostTest',mode,a.fixture,result])
  v=json.loads(result.read_text());assert v['passed'];results.append({'mode':mode,'cases':v['cases'],'assertions':v['assertions'],'result':str(result),'sha256':sha(result)})
 assert sha(a.fixture)==report['fixture_sha256']
 report.update(passed=True,compiled_app=str(jar),compiled_app_sha256=sha(jar),source_files=len(sources),results=results,fixture_unchanged=True,production_class_overrides=False,model_executed=False,business_completed=False)
 (o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,ensure_ascii=False))
if __name__=='__main__':main()
