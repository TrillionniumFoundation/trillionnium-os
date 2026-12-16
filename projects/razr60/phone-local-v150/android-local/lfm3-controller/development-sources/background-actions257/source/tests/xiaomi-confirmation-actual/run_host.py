#!/usr/bin/env python3
"""Bounded host-only actual confirmation and explicit continuation regression."""
import argparse,hashlib,json,os,pathlib,subprocess,tempfile,traceback,zipfile
P=pathlib.Path('/home/qq/hepta-razr-941a-20261205')
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def manifest(p):return {x.relative_to(p).as_posix():sha(x) for x in sorted(p.rglob('*')) if x.is_file()}
def main():
 ap=argparse.ArgumentParser()
 for n in ('source','out','fixture','settings','baseline'):ap.add_argument('--'+n,required=True,type=pathlib.Path)
 ap.add_argument('--compiled-app',type=pathlib.Path)
 a=ap.parse_args();source=a.source.resolve();out=a.out.resolve();out.mkdir(exist_ok=False)
 t=source/'tests/xiaomi-confirmation-actual';jdk=P/'toolchains-audit-r1/jdk-17.0.21+9';donor=P/'candidate149-integrated-r1'
 jsonjar=P/'toolchains-audit-r1/json-20240303.jar';android=P/'toolchain-android-r1/platform-api36/android-36/android.jar'
 deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/p for p in ['ppocr6-sync-engine.jar','opencv453-ocr.jar','onnxruntime-android-1.21.1.jar','kotlin-stdlib-2.1.0.jar','annotations-23.0.0.jar']]]
 report={'schema':'hepta.confirmation-candidate-host-qualification.v1','passed':False,'phone_operations':0,'model_inference':False,'business_success_claimed':False,
 'actual_confirmation_observations':1,'host_authored_later_frames':True,'host_authored_public_Android_IO_ports':True,
 'restored_recorded_pending_outcome_host_state_port':True,'private_ActionGuard_NodeRef_or_Service_currentness_constructed':False,'steps':[]}
 def save():(out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
 def run(name,args,limit=180):
  r=subprocess.run(list(map(str,args)),cwd=source,capture_output=True,timeout=limit)
  (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
  report['steps'].append({'name':name,'exit_code':r.returncode,'stdout_sha256':sha(out/(name+'.stdout')),'stderr_sha256':sha(out/(name+'.stderr')),'argv':list(map(str,args))});save()
  print(json.dumps({'step':name,'exit_code':r.returncode}),flush=True)
  if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-4000:])
 try:
  fixed=a.fixture.resolve().parents[3]/'RESULT.json'
  fixed_sha=sha(fixed);assert fixed_sha=='a960fa65fc621cba063a0bd57a8d8aac0c89daefc03c3022dd500bd73751d013'
  archived=json.loads(fixed.read_text());prefix='files/control-tasks/c043dd62f06741cd8409f747aa4009bc/'
  assert archived['schema']=='hepta.exact-terminal-task-originals-export.v1' and archived['task_id']=='c043dd62f06741cd8409f747aa4009bc'
  assert archived['task_status']=='failed' and archived['file_count']==135 and len(archived['files'])==135
  assert pathlib.Path(archived['exact_root']).resolve()==a.fixture.resolve()
  expected={}
  for row in archived['files']:
   assert row['path'].startswith(prefix)
   leaf=row['path'][len(prefix):];assert leaf and '/' not in leaf and leaf not in expected
   expected[leaf]=row['sha256'];assert (a.fixture/leaf).stat().st_size==row['bytes']
  originals=manifest(a.fixture);assert len(originals)==135 and originals==expected
  assert sum((a.fixture/name).stat().st_size for name in originals)==archived['original_bytes']
  report['fixed_original_archive']={'path':str(fixed),'sha256':fixed_sha,'files':135,'membership_bytes_and_sha256_verified':True}
  report['actual_first_confirmation_captured_elapsed_ms']=2147144131
  report['actual_first_confirmation_published_elapsed_ms']=2147145153
  report['host_first_acceptance_elapsed_ms']=2147145163
  report['original_transition_deadline_elapsed_ms']=2147152410
  assert originals['de69513f7a404f0788b2de94343899a2.png']=='eb218ea5e82c23bfafc656fac61389879d03684195d51ce507259d0f2bbc973d'
  assert originals['de69513f7a404f0788b2de94343899a2-pixels-native-census.json']=='62fd909cfada16572faead78be605d75f48cd8bfb74aacdd20e780e950131a93'
  baseline=a.baseline.resolve();assert sha(baseline)=='f4194602b06ff1986a18a0dd9d688dd5bc34581c793699455f7df2498c0739a1'
  settings_sha=sha(a.settings);assert settings_sha=='520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248'
  sources=sorted((source/'src').rglob('*.java'));source_pins={str(p.relative_to(source)):sha(p) for p in sources}
  tests=[source/'tests/xiaomi-scrolled-selector-actual/XiaomiScrolledSelectorActualReplay.java',source/'tests/xiaomi-sku-actual/XiaomiSkuActualReplay.java',
    source/'tests/xiaomi-confirmation-transition-protocol/ConfirmationTransitionProtocolHostTest.java',t/'ConfirmationActualReplay.java',t/'ConfirmationBaselineActualReplay.java',
    source/'tests/xiaomi-sku-actual/ports/android/graphics/Rect.java',source/'tests/xiaomi-sku-actual/ports/android/graphics/Bitmap.java',*sorted((t/'ports').rglob('*.java'))]
  test_pins={str(p.relative_to(source)):sha(p) for p in tests}
  with tempfile.TemporaryDirectory(prefix='hepta-confirmation-host-',dir='/tmp') as tmp:
   work=pathlib.Path(tmp)
   if a.compiled_app:jar=a.compiled_app.resolve()
   else:
    classes=work/'production';classes.mkdir()
    run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',classes,*sources])
    jar=out/'compiled-app.jar'
    with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
     for p in sorted(classes.rglob('*.class')):z.write(p,p.relative_to(classes).as_posix())
   jar_sha=sha(jar);report.update(compiled_app=str(jar),compiled_app_sha256=jar_sha,production_sources=len(sources));save()
   classes=work/'tests';classes.mkdir()
   run('compile-test',[jdk/'bin/javac','-source','8','-target','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[jsonjar,jar,*deps])),'-d',classes,*tests])
   test_classes={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
   for app in [baseline,jar]:
    with zipfile.ZipFile(app) as z:assert not set(z.namelist())&test_classes,'no production class shadow';assert not any(x.startswith('android/') for x in z.namelist())
   allowed_ports=['android/app/KeyguardManager.class','android/content/ContentResolver.class','android/content/Context.class','android/graphics/Bitmap.class','android/graphics/Rect.class',
     'android/hardware/display/DisplayManager.class','android/os/Looper.class','android/os/Process.class','android/os/SystemClock.class','android/provider/Settings.class',
     'android/provider/Settings$Global.class','android/view/Display.class']
   assert sorted(x for x in test_classes if x.startswith('android/'))==sorted(allowed_ports)
   results=[]
   for name,app,main,args in [
     ('baseline',baseline,'ConfirmationBaselineActualReplay',[a.fixture,out/'baseline.json']),
     ('candidate',jar,'ConfirmationActualReplay',[a.fixture,a.settings,out/'candidate.json']),
     ('legacy-protocol',jar,'ConfirmationTransitionProtocolHostTest',['candidate',out/'legacy-protocol.json'])]:
    run(name,[jdk/'bin/java','-cp',os.pathsep.join(map(str,[classes,jsonjar,app,*deps])),'org.trillionnium.hepta.local.'+main,*args])
    v=json.loads((out/(name+'.json')).read_text());assert v['passed']
    results.append({'name':name,'cases':v['case_count'],'assertions':v['assertions'],'report':str(out/(name+'.json')),'sha256':sha(out/(name+'.json'))})
   assert sha(jar)==jar_sha
  assert source_pins=={str(p.relative_to(source)):sha(p) for p in sources}
  assert test_pins=={str(p.relative_to(source)):sha(p) for p in tests}
  assert originals==manifest(a.fixture) and sha(a.settings)==settings_sha and sha(fixed)==fixed_sha
  for n,v in [('source-pins.json',source_pins),('test-pins.json',test_pins),('original-pins.json',originals)]:
   (out/n).write_text(json.dumps(v,indent=2)+'\n')
  report.update(passed=True,results=results,original_files=135,originals_unchanged=True,settings_unchanged=True,
    source_unchanged=True,test_sources_unchanged=True,production_class_overrides=False,android_platform_io_ports=allowed_ports,
    source_manifest_sha256=sha(out/'source-pins.json'),test_manifest_sha256=sha(out/'test-pins.json'),original_manifest_sha256=sha(out/'original-pins.json'))
 except Exception as e:
  report['error']=str(e);(out/'failure.txt').write_text(traceback.format_exc());save();raise
 save();print(json.dumps(report))
if __name__=='__main__':main()
