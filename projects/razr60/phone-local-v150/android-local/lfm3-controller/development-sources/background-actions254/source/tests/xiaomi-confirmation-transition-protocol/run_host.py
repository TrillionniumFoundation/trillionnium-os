#!/usr/bin/env python3
"""Pure authored confirmation protocol state tests; no page, device or model."""
import argparse, hashlib, json, os, pathlib, subprocess, traceback, zipfile

def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
    ap=argparse.ArgumentParser()
    for key in ('source','out','baseline'): ap.add_argument('--'+key,type=pathlib.Path,required=True)
    ap.add_argument('--compiled-app',type=pathlib.Path)
    a=ap.parse_args();s=a.source.resolve();out=a.out.resolve();out.mkdir(exist_ok=False)
    prior=pathlib.Path('/home/qq/hepta-razr-941a-20261205')
    jdk=prior/'toolchains-audit-r1/jdk-17.0.21+9';android=prior/'toolchain-android-r1/platform-api36/android-36/android.jar'
    js=prior/'toolchains-audit-r1/json-20240303.jar';donor=prior/'candidate149-integrated-r1'
    pins=json.loads((s/'native/calendar-ocr-runtime-pins.json').read_text())
    deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(x['path']).name for x in pins['java_jars']]]
    sources=sorted((s/'src').rglob('*.java'));source_hashes={p.relative_to(s).as_posix():sha(p) for p in sources}
    test=s/'tests/xiaomi-confirmation-transition-protocol/ConfirmationTransitionProtocolHostTest.java';test_sha=sha(test)
    baseline=a.baseline.resolve();baseline_sha=sha(baseline)
    r={'schema':'hepta.confirmation163-authored-protocol-qualification.v1','passed':False,'source':str(s),'source_files':len(sources),
       'fixture_kind':'authored_pure_protocol_values_not_device_pages','phone_operations':0,'model_inference':False,
       'actual_confirmation_page_observed':False,'reader_qualified':False,'Session_final_success_wired':False,
       'business_success_claimed':False,'input_API_invoked':False,'production_class_overrides':False,'steps':[]}
    def save(): (out/'RESULT.json').write_text(json.dumps(r,indent=2)+'\n')
    def run(label,cmd):
        cmd=list(map(str,cmd));p=subprocess.run(cmd,cwd=s,capture_output=True,timeout=180)
        (out/(label+'.stdout')).write_bytes(p.stdout);(out/(label+'.stderr')).write_bytes(p.stderr)
        r['steps'].append({'name':label,'argv':cmd,'exit_code':p.returncode});save()
        print(json.dumps({'step':label,'exit_code':p.returncode}),flush=True)
        if p.returncode:raise RuntimeError(label+' failed: '+p.stderr.decode(errors='replace')[-6000:])
    try:
        assert baseline_sha=='e2ecbda982a1fdeaad92833b46029f091e6afa7bf5c0a71992548a22d11f624d','formal162 complete baseline'
        if a.compiled_app: jar=a.compiled_app.resolve()
        else:
            prod=out/'production';prod.mkdir()
            run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',prod,*sources])
            jar=out/'compiled-app.jar'
            with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
                for p in sorted(prod.rglob('*.class')):z.write(p,p.relative_to(prod).as_posix())
        jar_sha=sha(jar);classes=out/'tests';classes.mkdir()
        run('compile-test',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[js,jar,*deps])),'-d',classes,test])
        tc={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
        for app in (baseline,jar):
            with zipfile.ZipFile(app) as z:
                assert not tc.intersection(z.namelist()),'no shadow production class'
                assert not any(x.startswith('android/') for x in z.namelist())
        assert not any(x.startswith('android/') for x in tc),'no platform IO ports needed by pure protocol'
        results=[]
        for mode,app in [('baseline',baseline),('candidate',jar)]:
            dst=out/(mode+'.json')
            run(mode,[jdk/'bin/java','-cp',os.pathsep.join(map(str,[classes,js,app,*deps])),
                'org.trillionnium.hepta.local.ConfirmationTransitionProtocolHostTest',mode,dst])
            v=json.loads(dst.read_text());assert v['passed']
            results.append({'mode':mode,'cases':v['case_count'],'assertions':v['assertions'],'path':str(dst),'sha256':sha(dst)})
        assert source_hashes=={p.relative_to(s).as_posix():sha(p) for p in sources}
        assert test_sha==sha(test) and jar_sha==sha(jar) and baseline_sha==sha(baseline)
        (out/'source-sha256.json').write_text(json.dumps(source_hashes,indent=2)+'\n')
        r.update(passed=True,compiled_app=str(jar),compiled_app_sha256=jar_sha,baseline=str(baseline),
            baseline_sha256=baseline_sha,test_source_sha256=test_sha,results=results,android_platform_ports=[],
            source_unchanged=True,test_unchanged=True,source_manifest_sha256=sha(out/'source-sha256.json'))
    except Exception as e:
        r['error']=str(e);(out/'failure.txt').write_text(traceback.format_exc());save();raise
    save();print(json.dumps(r))
if __name__=='__main__': main()

