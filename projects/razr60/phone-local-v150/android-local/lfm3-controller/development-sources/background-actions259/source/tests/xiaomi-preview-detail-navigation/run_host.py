#!/usr/bin/env python3
"""Host-only real detail navigation regression. No ADB or phone API entry."""
import argparse,hashlib,json,os,pathlib,subprocess,zipfile
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 ap=argparse.ArgumentParser()
 for k in ('source','out','fixture155','fixture156','baseline'):ap.add_argument('--'+k,type=pathlib.Path,required=True)
 ap.add_argument('--compiled-app',type=pathlib.Path);a=ap.parse_args();s=a.source.resolve();o=a.out.resolve();o.mkdir(exist_ok=False)
 prior=pathlib.Path('/home/qq/hepta-razr-941a-20261205');jdk=prior/'toolchains-audit-r1/jdk-17.0.21+9';donor=prior/'candidate149-integrated-r1'
 android=prior/'toolchain-android-r1/platform-api36/android-36/android.jar';jsonjar=prior/'toolchains-audit-r1/json-20240303.jar'
 pins=json.loads((s/'native/calendar-ocr-runtime-pins.json').read_text())
 deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(x['path']).name for x in pins['java_jars']]]
 sources=sorted((s/'src').rglob('*.java'));source_hashes={str(x.relative_to(s)):sha(x) for x in sources}
 fixtures={str(d.resolve()):{str(x.relative_to(d)):sha(x) for x in sorted(d.rglob('*')) if x.is_file()} for d in (a.fixture155,a.fixture156)}
 report={'schema':'hepta.xiaomi157-preview-navigation-qualification.v1','passed':False,'phone_operations':0,'input_or_model_executed':False,
  'sku_reader_qualified':False,'actual_preview_device_execution_claimed':False,'business_success_claimed':False,'source':str(s),'steps':[]}
 def run(name,cmd):
  r=subprocess.run(list(map(str,cmd)),cwd=s,capture_output=True,timeout=180)
  (o/(name+'.stdout')).write_bytes(r.stdout);(o/(name+'.stderr')).write_bytes(r.stderr)
  report['steps'].append({'name':name,'exit_code':r.returncode});(o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps({'step':name,'exit_code':r.returncode}),flush=True)
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-7000:])
 if a.compiled_app:jar=a.compiled_app.resolve()
 else:
  c=o/'production';c.mkdir();run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',c,*sources])
  jar=o/'compiled-app.jar'
  with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
   for p in sorted(c.rglob('*.class')):z.write(p,p.relative_to(c).as_posix())
 t=o/'tests';t.mkdir();tests=[s/'tests/xiaomi-trade-in-detail/XiaomiTradeInDetailReplay.java',s/'tests/xiaomi-preview-detail-navigation/XiaomiPreviewDetailNavigationReplay.java']
 run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[jsonjar,jar,*deps])),'-d',t,*tests])
 with zipfile.ZipFile(jar) as z:
  assert not any(n.startswith('android/') for n in z.namelist())
  assert not set(z.namelist()).intersection(p.relative_to(t).as_posix() for p in t.rglob('*.class'))
 results=[]
 for mode,app in [('baseline',a.baseline.resolve()),('candidate',jar)]:
  p=o/(mode+'.json');run(mode,[jdk/'bin/java','-cp',os.pathsep.join(map(str,[t,jsonjar,app,*deps])),
   'org.trillionnium.hepta.local.XiaomiPreviewDetailNavigationReplay',mode,a.fixture155,a.fixture156,p])
  v=json.loads(p.read_text());assert v['passed'];results.append({'mode':mode,'cases':v['case_count'],'assertions':v['assertions'],'path':str(p),'sha256':sha(p)})
 assert source_hashes=={str(x.relative_to(s)):sha(x) for x in sources}
 assert fixtures=={str(d.resolve()):{str(x.relative_to(d)):sha(x) for x in sorted(d.rglob('*')) if x.is_file()} for d in (a.fixture155,a.fixture156)}
 (o/'source-sha256.json').write_text(json.dumps(source_hashes,indent=2)+'\n');(o/'original-fixture-sha256.json').write_text(json.dumps(fixtures,indent=2)+'\n')
 report.update(passed=True,results=results,compiled_app=str(jar),compiled_app_sha256=sha(jar),source_files=len(sources),
  fixture_files=sum(len(v) for v in fixtures.values()),fixture_unchanged=True,production_class_overrides=False,
  test_sha256={str(x.relative_to(s)):sha(x) for x in tests},source_manifest_sha256=sha(o/'source-sha256.json'),fixture_manifest_sha256=sha(o/'original-fixture-sha256.json'))
 (o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,ensure_ascii=True))
if __name__=='__main__':main()
