#!/usr/bin/env python3
"""Host-only actual Notes4400 list regression; no device or model execution."""
import argparse,hashlib,json,os,pathlib,subprocess,traceback,zipfile

def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def manifest(root):return {p.relative_to(root).as_posix():sha(p) for p in sorted(root.rglob('*')) if p.is_file()}
def main():
 a=argparse.ArgumentParser()
 for k in ('source','out','task','settings','baseline'):a.add_argument('--'+k,type=pathlib.Path,required=True)
 a.add_argument('--compiled-app',type=pathlib.Path)
 a.add_argument('--source-java-count',type=int,required=True)
 a.add_argument('--replay-support',type=pathlib.Path,default=pathlib.Path('/home/qq/hepta-razr-20261207-6a4173/mobi-notes-compact161/source/tests/mobi-notes-followup-actual/MobiNotesFollowupActualReplay.java'))
 x=a.parse_args();S=x.source.resolve();O=x.out.resolve();O.mkdir(exist_ok=False)
 T=pathlib.Path('/home/qq/hepta-razr-941a-20261205');jdk=T/'toolchains-audit-r1/jdk-17.0.21+9';donor=T/'candidate149-integrated-r1'
 android=T/'toolchain-android-r1/platform-api36/android-36/android.jar';jsonjar=T/'toolchains-audit-r1/json-20240303.jar'
 ocr=json.loads((S/'native/calendar-ocr-runtime-pins.json').read_text())
 deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(p['path']).name for p in ocr['java_jars']]]
 sources=sorted((S/'src').rglob('*.java'));source_hashes={p.relative_to(S).as_posix():sha(p) for p in sources}
 original=manifest(x.task);settings_sha=sha(x.settings)
 tests=[S/'tests/notes-current-title-actual/NotesCurrentTitleActualReplay.java',x.replay_support.resolve(),
        S/'tests/notes-pair-identity/NotesPairHostTest.java',S/'tests/xiaomi-scroll-prompt-actual/ports/android/graphics/Rect.java']
 testhashes={str(p):sha(p) for p in tests}
 report={'schema':'hepta.notes-current-title-qualification.v1','passed':False,'source':str(S),'phone_operations':0,'native_model_executed':False,
         'business_verified_on_phone':False,'original_result_preserved':False,'steps':[]}
 def save():(O/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
 def run(name,argv):
  argv=list(map(str,argv));p=subprocess.run(argv,cwd=S,capture_output=True,timeout=180)
  (O/(name+'.stdout')).write_bytes(p.stdout);(O/(name+'.stderr')).write_bytes(p.stderr)
  report['steps'].append({'name':name,'argv':argv,'exit_code':p.returncode});save()
  print(json.dumps({'step':name,'exit_code':p.returncode}),flush=True)
  if p.returncode:raise RuntimeError(name+' failed: '+p.stderr.decode(errors='replace')[-10000:])
 try:
  assert len(sources)==x.source_java_count and x.source_java_count>=302
  assert source_hashes['src/org/trillionnium/hepta/local/NotesCompletionEvidence.java']=='b913c96f4d456e7b4363f75077d1ad44672aa9de0de355b0e0b3b3361765e6db'
  assert len(original)==32
  assert original['result.json']=='69cc2e71276fdceb6776495bba2501317923b3578bf3a2c20e72cd60408fa472'
  assert original['step-03-before.json']=='bfc2dbf22aa1d3c696008a77f75bdc1d529aa3fc29e86fe70b110f982bd42cf2'
  assert settings_sha=='520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248'
  assert sha(x.baseline)=='a80e9947f4bc969be6981c9515a372a78a0e61532bd350e54711277f41309553'
  assert sha(x.replay_support)=='edb1cff050292bd391d284f79cb71bccc960b93e1be0c1acafc00525db553685'
  assert sha(tests[2])=='6efd6aa73216987a8c178d558529095de268e93ec58f7e1066b31ccc07c05b51'
  assert sha(tests[3])=='05391d78bacfe4a8a25112a42f1a95c7eb9c2e156fe3335b94be52f91b547f60'
  if x.compiled_app:jar=x.compiled_app.resolve()
  else:
   prod=O/'production';prod.mkdir()
   run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',prod,*sources])
   jar=O/'compiled-app.jar'
   with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
    for p in sorted(prod.rglob('*.class')):z.write(p,p.relative_to(prod).as_posix())
  jarsha=sha(jar);classes=O/'tests';classes.mkdir()
  run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[jsonjar,jar,*deps])),'-d',classes,*tests])
  classnames={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
  for app in (x.baseline,jar):
   with zipfile.ZipFile(app) as z:
    assert not classnames.intersection(z.namelist()),'production classes must not be shadowed'
    assert not any(p.startswith('android/') for p in z.namelist())
  assert sorted(p for p in classnames if p.startswith('android/'))==['android/graphics/Rect.class']
  results=[]
  for mode,app in [('baseline',x.baseline),('candidate',jar)]:
   cp=os.pathsep.join(map(str,[classes,jsonjar,app,*deps]))
   run(mode,[jdk/'bin/java','-cp',cp,'org.trillionnium.hepta.local.NotesCurrentTitleActualReplay',mode,x.task.resolve(),x.settings.resolve(),O/mode])
   v=json.loads((O/mode/'RESULT.json').read_text());assert v['passed']
   results.append({'mode':mode,'case_count':v['case_count'],'assertions':v['assertions'],'original_restoration_assertions':v['original_restoration_assertions'],
                   'phase':v['phase'],'click_ids':v['click_ids'],'grammar_actions':v['grammar_actions'],'result':str(O/mode/'RESULT.json'),'sha256':sha(O/mode/'RESULT.json')})
  run('unchanged-notes-pair-cases',[jdk/'bin/java','-cp',os.pathsep.join(map(str,[classes,jsonjar,jar,*deps])),
        'org.trillionnium.hepta.local.NotesPairHostTest',O/'UNCHANGED-NOTES-PAIR.json'])
  pair=json.loads((O/'UNCHANGED-NOTES-PAIR.json').read_text());assert pair['passed']
  assert original==manifest(x.task) and settings_sha==sha(x.settings)
  assert source_hashes=={p.relative_to(S).as_posix():sha(p) for p in sources}
  assert testhashes=={str(p):sha(p) for p in tests}
  assert jarsha==sha(jar)
  for name,value in [('original-sha256.json',original),('source-sha256.json',source_hashes),('test-sha256.json',testhashes)]:
   (O/name).write_text(json.dumps(value,indent=2)+'\n')
  report.update(passed=True,source_files=len(sources),compiled_app=str(jar),compiled_app_sha256=jarsha,baseline=str(x.baseline.resolve()),
      baseline_sha256=sha(x.baseline),original_file_count=len(original),original_result_preserved=True,originals_unchanged=True,settings_unchanged=True,
      test_sources_unchanged=True,results=results,unchanged_notes_pair={'cases':pair['case_count'],'assertions':pair['assertions'],'sha256':sha(O/'UNCHANGED-NOTES-PAIR.json')},
      production_class_overrides=False,platform_ports=['android.graphics.Rect'],original_manifest_sha256=sha(O/'original-sha256.json'))
 except Exception as e:
  report['error']=str(e);(O/'failure.txt').write_text(traceback.format_exc());save();raise
 save();print(json.dumps({'passed':True,'result':str(O/'RESULT.json'),'sha256':sha(O/'RESULT.json')},ensure_ascii=False))
if __name__=='__main__':main()
