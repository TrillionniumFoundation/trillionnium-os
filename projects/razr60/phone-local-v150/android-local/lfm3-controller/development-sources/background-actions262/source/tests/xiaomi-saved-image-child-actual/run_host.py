#!/usr/bin/env python3
"""Exact cd2 retained census plus bounded Service C-discard lifecycle. Host only."""
import argparse, hashlib, json, os, pathlib, subprocess, traceback, zipfile
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def inventory(root): return {p.relative_to(root).as_posix(): sha(p) for p in sorted(root.rglob('*')) if p.is_file()}
def main():
    ap=argparse.ArgumentParser()
    for name in ('source','compiled-app','baseline','fixture','settings','out'):
        ap.add_argument('--'+name,type=pathlib.Path,required=True)
    a=ap.parse_args();s=a.source.resolve();o=a.out.resolve();o.mkdir(exist_ok=False)
    fixture=a.fixture.resolve();settings=a.settings.resolve();app=a.compiled_app.resolve();baseline=a.baseline.resolve()
    p=pathlib.Path('/home/qq/hepta-razr-941a-20261205');donor=p/'candidate149-integrated-r1'
    jdk=p/'toolchains-audit-r1/jdk-17.0.21+9';jsonjar=p/'toolchains-audit-r1/json-20240303.jar'
    pins=json.loads((s/'native/calendar-ocr-runtime-pins.json').read_text())
    deps=[p/'toolchain-android-r1/platform-api36/android-36/android.jar',donor/'compile-only-window-infos.jar',
          *[donor/'ocr-java'/pathlib.Path(x['path']).name for x in pins['java_jars']]]
    td=s/'tests/xiaomi-saved-image-child-actual'
    tests=[td/'XiaomiSavedImageChildActualReplay.java',td/'ports/android/os/SystemClock.java',
           s/'tests/xiaomi-home-carousel/XiaomiActualHintReplay.java',
           s/'tests/xiaomi-sku-actual/ports/android/graphics/Bitmap.java',
           s/'tests/xiaomi-sku-actual/ports/android/graphics/Rect.java']
    originals=inventory(fixture);sources=inventory(s/'src');testhash={str(p):sha(p) for p in tests}
    oldpins={str(x):sha(x) for x in [app,baseline,settings,*deps,jsonjar]}
    report={'schema':'hepta.xiaomi161-saved-image-child-qualification.v1','passed':False,'steps':[],
            'source':str(s),'compiled_app':str(app),'compiled_app_sha256':sha(app),
            'baseline':str(baseline),'baseline_sha256':sha(baseline),'fixture':str(fixture),
            'fixture_files':len(originals),'fixture_hashes':originals,'settings':str(settings),'settings_sha256':sha(settings),
            'source_count':len(sources),'source_sha256s':sources,'test_sha256s':testhash,
            'phone_operations':0,'model_inference':False,'observation_published':False,'business_success':False,
            'actual_first_failed_C_original_A_and_PNG_unavailable':True,
            'retained_later_pair_is_actual':True,'returned_window_result_is_explicit_host_constructor_port':True,
            'fresh_Android_window_or_Binder_read_executed':False,'actual_scheduled_ABC_sampling_executed':False,
            'production_class_overrides':False,'framework_ports':['android.graphics.Bitmap resource lifecycle','android.graphics.Rect integer value','android.os.SystemClock deterministic clock']}
    def save(): (o/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
    def run(name,cmd):
        cmd=list(map(str,cmd));r=subprocess.run(cmd,cwd=s,capture_output=True,timeout=180)
        (o/(name+'.stdout')).write_bytes(r.stdout);(o/(name+'.stderr')).write_bytes(r.stderr)
        report['steps'].append({'name':name,'argv':cmd,'exit_code':r.returncode,'stdout_sha256':sha(o/(name+'.stdout')),'stderr_sha256':sha(o/(name+'.stderr'))})
        save()
        print(json.dumps({'step':name,'exit_code':r.returncode}),flush=True)
        if r.returncode: raise RuntimeError(name+': '+r.stderr.decode(errors='replace')[-6000:])
    try:
        assert len(originals)==15
        assert originals['result.json']=='d2c1d6db536c124f6a63bdf36f36d045fa80e84e25fa9c523316e44faa93f792'
        assert originals['failed-native-census.json']=='f11c19dbdb8225930bd4eef017a04c472a30b7d7148da68ff86b61afdeb0db86'
        assert sha(settings)=='520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248'
        classes=o/'classes';classes.mkdir()
        cp=lambda jar: os.pathsep.join(map(str,[classes,jsonjar,jar,*deps]))
        run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp(app),'-d',classes,*tests])
        names={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
        for jar in [baseline,app]:
            with zipfile.ZipFile(jar)as z:
                assert not names.intersection(z.namelist()),'production class cannot be replaced'
        assert sorted(n for n in names if n.startswith('android/'))==['android/graphics/Bitmap.class','android/graphics/Rect.class','android/os/SystemClock.class']
        report['results']=[]
        for mode,jar in [('baseline',baseline),('candidate',app)]:
            rp=o/(mode+'.json')
            run(mode,[jdk/'bin/java','-cp',cp(jar),'org.trillionnium.hepta.local.XiaomiSavedImageChildActualReplay',mode,fixture,settings,rp])
            value=json.loads(rp.read_text());assert value['passed'] is True and value['mode']==mode
            assert value['phone_operations']==0 and value['fresh_android_window_read_executed'] is False
            report['results'].append({'mode':mode,'path':str(rp),'sha256':sha(rp),'cases':value['cases'],'assertions':value['assertions']})
        assert originals==inventory(fixture),'actual original artifacts changed'
        assert sources==inventory(s/'src'),'production source changed during qualification'
        assert testhash=={str(p):sha(p) for p in tests},'test source changed'
        assert oldpins=={str(x):sha(x) for x in [app,baseline,settings,*deps,jsonjar]},'fixture/dependency bytes changed'
        report.update(passed=True,originals_unchanged=True,source_unchanged=True,tests_unchanged=True)
    except BaseException as e:
        report['error']=str(e);report['traceback']=traceback.format_exc()
    save()
    print(json.dumps({'passed':report['passed'],'error':report.get('error'),'results':report.get('results'),'report_sha256':sha(o/'RESULT.json')}),flush=True)
    raise SystemExit(0 if report['passed'] else 1)
if __name__=='__main__':main()
