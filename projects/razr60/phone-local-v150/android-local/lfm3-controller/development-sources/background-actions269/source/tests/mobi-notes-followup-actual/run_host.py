#!/usr/bin/env python3
"""Host-only archived Notes prompt regression, never device/model/input execution."""
import argparse, hashlib, json, os, pathlib, subprocess, traceback, zipfile

def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
def manifest(root):
    return {p.relative_to(root).as_posix(): sha(p) for p in sorted(root.rglob('*')) if p.is_file()}

def main():
    a=argparse.ArgumentParser()
    for key in ('source','out','mobi-task','mobi-settings','notes-task','notes-settings','native-requests','baseline'):
        a.add_argument('--'+key,type=pathlib.Path,required=True)
    a.add_argument('--compiled-app',type=pathlib.Path)
    x=a.parse_args();S=x.source.resolve();O=x.out.resolve();O.mkdir(exist_ok=False)
    T=pathlib.Path('/home/qq/hepta-razr-941a-20261205');jdk=T/'toolchains-audit-r1/jdk-17.0.21+9';donor=T/'candidate149-integrated-r1'
    android=T/'toolchain-android-r1/platform-api36/android-36/android.jar';jsonjar=T/'toolchains-audit-r1/json-20240303.jar'
    ocr=json.loads((S/'native/calendar-ocr-runtime-pins.json').read_text())
    deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(p['path']).name for p in ocr['java_jars']]]
    sources=sorted((S/'src').rglob('*.java'));source_hashes={p.relative_to(S).as_posix():sha(p) for p in sources}
    roots={'mobi_task':x.mobi_task.resolve(),'notes_task':x.notes_task.resolve(),'native_requests':x.native_requests.resolve()}
    originals={k:manifest(v) for k,v in roots.items()}
    settings={str(p.resolve()):sha(p.resolve()) for p in (x.mobi_settings,x.notes_settings)}
    tests=[S/'tests/mobi-notes-followup-actual/MobiNotesFollowupActualReplay.java',
           S/'tests/xiaomi-scroll-prompt-actual/ports/android/graphics/Rect.java']
    testhashes={p.relative_to(S).as_posix():sha(p) for p in tests}
    report={'schema':'hepta.mobi-notes-followup-qualification.v1','passed':False,'source':str(S),'phone_operations':0,
            'native_model_executed':False,'speed_qualified':False,'live_authority_created':False,'steps':[]}
    def save(): (O/'RESULT.json').write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n')
    def run(name,cmd):
        p=subprocess.run(list(map(str,cmd)),cwd=S,capture_output=True,timeout=180)
        (O/(name+'.stdout')).write_bytes(p.stdout);(O/(name+'.stderr')).write_bytes(p.stderr)
        report['steps'].append({'name':name,'exit_code':p.returncode});save()
        print(json.dumps({'step':name,'exit_code':p.returncode}),flush=True)
        if p.returncode: raise RuntimeError(name+' failed: '+p.stderr.decode(errors='replace')[-8000:])
    try:
        assert len(originals['mobi_task'])==32 and len(originals['notes_task'])==42
        assert originals['mobi_task']['result.json']=='c58c519097d1a343bc68b9a07cb0f5bde0c27546a4ff47b1cf4c7ad1177dfe43'
        assert originals['notes_task']['result.json']=='770ca46ebd6c30ad21828b5a6449c2c0d75f66d96592b553fadb8e14892b397c'
        assert sha(x.mobi_settings)=='9075b83906ba6e285d42f04f913ef7314840b4bdad31d2e5a01f13100b2f577d'
        assert sha(x.baseline)=='9307d192fe563c18fdeb1c1c38224a17b8118837e420a06446c360ac17e7556c'
        assert len(sources)>=301 and (S/'src/org/trillionnium/hepta/local/MobiNotesFollowupPrompt.java').is_file()
        if x.compiled_app: jar=x.compiled_app.resolve()
        else:
            prod=O/'production';prod.mkdir()
            run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',prod,*sources])
            jar=O/'compiled-app.jar'
            with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
                for p in sorted(prod.rglob('*.class')):z.write(p,p.relative_to(prod).as_posix())
        jarsha=sha(jar);baseline=x.baseline.resolve();basesha=sha(baseline)
        classes=O/'tests';classes.mkdir()
        run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[jsonjar,jar,*deps])),'-d',classes,*tests])
        testclasses={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
        for prod in (baseline,jar):
            with zipfile.ZipFile(prod) as z:
                assert not any(v.startswith('android/') for v in z.namelist())
                assert not set(z.namelist()).intersection(testclasses),'no production class may be shadowed'
        assert sorted(v for v in testclasses if v.startswith('android/'))==['android/graphics/Rect.class']
        results=[]
        for mode,app in [('baseline',baseline),('candidate',jar)]:
            run(mode,[jdk/'bin/java','-cp',os.pathsep.join(map(str,[classes,jsonjar,app,*deps])),
                'org.trillionnium.hepta.local.MobiNotesFollowupActualReplay',mode,roots['mobi_task'],x.mobi_settings.resolve(),
                roots['notes_task'],x.notes_settings.resolve(),roots['native_requests'],O/mode])
            v=json.loads((O/mode/'RESULT.json').read_text());assert v['passed']
            results.append({'mode':mode,'cases':v['case_count'],'assertions':v['assertions'],'result':str(O/mode/'RESULT.json'),
                            'sha256':sha(O/mode/'RESULT.json'),'measurements':v['measurements']})
        base={v['fixture']:v for v in results[0]['measurements']}
        for v in results[1]['measurements']:
            b=base[v['fixture']]
            assert all(v[k]==b[k] for k in ['grammar_sha256','actions','statuses','nodes','events','phase','visible_text_omitted'])
            assert v['prompt_utf8_bytes']<b['prompt_utf8_bytes'] and v['system_utf8_bytes']<b['system_utf8_bytes']
        assert source_hashes=={p.relative_to(S).as_posix():sha(p) for p in sources}
        assert originals=={k:manifest(v) for k,v in roots.items()}
        assert settings=={p:sha(pathlib.Path(p)) for p in settings}
        assert testhashes=={p.relative_to(S).as_posix():sha(p) for p in tests}
        assert jarsha==sha(jar) and basesha==sha(baseline)
        for name,data in [('source-sha256.json',source_hashes),('original-sha256.json',originals),('settings-sha256.json',settings),('test-sha256.json',testhashes)]:
            (O/name).write_text(json.dumps(data,indent=2)+'\n')
        report.update(passed=True,source_files=len(sources),compiled_app=str(jar),compiled_app_sha256=jarsha,
            baseline=str(baseline),baseline_sha256=basesha,results=results,originals_unchanged=True,settings_unchanged=True,
            production_class_overrides=False,platform_ports=['android.graphics.Rect'],source_manifest_sha256=sha(O/'source-sha256.json'),
            original_manifest_sha256=sha(O/'original-sha256.json'),settings_manifest_sha256=sha(O/'settings-sha256.json'),test_manifest_sha256=sha(O/'test-sha256.json'))
    except Exception as error:
        report['error']=str(error);(O/'failure.txt').write_text(traceback.format_exc());save();raise
    save();print(json.dumps({'passed':True,'result':str(O/'RESULT.json'),'sha256':sha(O/'RESULT.json')},ensure_ascii=False))

if __name__=='__main__':main()
