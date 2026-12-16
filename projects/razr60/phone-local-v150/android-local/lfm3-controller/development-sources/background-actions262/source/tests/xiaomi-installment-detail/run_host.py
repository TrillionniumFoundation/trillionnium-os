#!/usr/bin/env python3
"""Actual immutable Xiaomi detail replay; host-only, never invokes ADB or input."""
import argparse,hashlib,json,os,pathlib,subprocess,zipfile
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 ap=argparse.ArgumentParser()
 for key in ('source','out','fixture','baseline'):ap.add_argument('--'+key,type=pathlib.Path,required=True)
 ap.add_argument('--compiled-app',type=pathlib.Path);a=ap.parse_args()
 s=a.source.resolve();o=a.out.resolve();o.mkdir(exist_ok=False)
 prior=pathlib.Path('/home/qq/hepta-razr-941a-20261205');jdk=prior/'toolchains-audit-r1/jdk-17.0.21+9';donor=prior/'candidate149-integrated-r1'
 android=prior/'toolchain-android-r1/platform-api36/android-36/android.jar';jsonjar=prior/'toolchains-audit-r1/json-20240303.jar'
 pins=json.loads((s/'native/calendar-ocr-runtime-pins.json').read_text())
 deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(x['path']).name for x in pins['java_jars']]]
 sources=sorted((s/'src').rglob('*.java'))
 source_hashes={str(x.relative_to(s)):sha(x) for x in sources}
 fixture_hashes={str(x.relative_to(a.fixture)):sha(x) for x in sorted(a.fixture.rglob('*')) if x.is_file()}
 report={'schema':'hepta.xiaomi154-installment-detail-qualification.v1','passed':False,'phone_operations':0,'input_or_model_executed':False,'business_success_claimed':False,'source':str(s),'fixture':str(a.fixture),'steps':[]}
 def run(name,cmd):
  r=subprocess.run(list(map(str,cmd)),cwd=s,capture_output=True,timeout=180)
  (o/(name+'.stdout')).write_bytes(r.stdout);(o/(name+'.stderr')).write_bytes(r.stderr)
  report['steps'].append({'name':name,'exit_code':r.returncode});(o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps({'step':name,'exit_code':r.returncode}),flush=True)
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-5000:])
 if a.compiled_app:jar=a.compiled_app.resolve()
 else:
  c=o/'production';c.mkdir()
  run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',c,*sources])
  jar=o/'compiled-app.jar'
  with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
   for p in sorted(c.rglob('*.class')):z.write(p,p.relative_to(c).as_posix())
 t=o/'tests';t.mkdir();test=s/'tests/xiaomi-installment-detail/XiaomiInstallmentDetailReplay.java'
 run('compile-test',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[jsonjar,jar,*deps])),'-d',t,test])
 with zipfile.ZipFile(jar) as z:
  assert not any(x.startswith('android/') for x in z.namelist())
  assert not set(z.namelist()).intersection(p.relative_to(t).as_posix() for p in t.rglob('*.class'))
 results=[]
 for mode,app in [('baseline',a.baseline.resolve()),('candidate',jar)]:
  result=o/(mode+'.json')
  run(mode,[jdk/'bin/java','-cp',os.pathsep.join(map(str,[t,jsonjar,app,*deps])),'org.trillionnium.hepta.local.XiaomiInstallmentDetailReplay',mode,a.fixture,result])
  v=json.loads(result.read_text());assert v['passed'];results.append({'mode':mode,'cases':v['case_count'],'assertions':v['assertions'],'result':str(result),'sha256':sha(result)})
 assert source_hashes=={str(x.relative_to(s)):sha(x) for x in sources}
 assert fixture_hashes=={str(x.relative_to(a.fixture)):sha(x) for x in sorted(a.fixture.rglob('*')) if x.is_file()}
 (o/'source-sha256.json').write_text(json.dumps(source_hashes,indent=2)+'\n');(o/'original-fixture-sha256.json').write_text(json.dumps(fixture_hashes,indent=2)+'\n')
 report.update(passed=True,compiled_app=str(jar),compiled_app_sha256=sha(jar),source_files=len(sources),results=results,fixture_files=len(fixture_hashes),fixture_unchanged=True,production_class_overrides=False,test_sha256=sha(test),source_manifest_sha256=sha(o/'source-sha256.json'),fixture_manifest_sha256=sha(o/'original-fixture-sha256.json'))
 (o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,ensure_ascii=True))
if __name__=='__main__':main()
