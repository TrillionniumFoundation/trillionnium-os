#!/usr/bin/env python3
"""Host lifecycle regression only. No adb, phone input, model, install or APK mutation."""
import argparse, hashlib, json, os, pathlib, subprocess, sys, time, zipfile

def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def run(argv, out, stem):
    p=subprocess.run([str(x) for x in argv],capture_output=True,timeout=100)
    (out/(stem+'.stdout')).write_bytes(p.stdout)
    (out/(stem+'.stderr')).write_bytes(p.stderr)
    (out/(stem+'-argv.json')).write_text(json.dumps([str(x) for x in argv],ensure_ascii=False,indent=2)+'\n')
    if p.returncode: raise RuntimeError(stem+' failed '+str(p.returncode)+': '+p.stderr.decode(errors='replace')[-6000:])
    return p
def main():
    a=argparse.ArgumentParser()
    for flag in ['source','compiled-app','baseline-app','settings','task-dir','xiaomi-task-dir','ctrip-task-dir','java-home','android-jar','json-jar','out']: a.add_argument('--'+flag,required=True,type=pathlib.Path)
    v=a.parse_args();out=v.out.resolve();out.mkdir(parents=True,exist_ok=False)
    src=pathlib.Path(__file__).resolve().parent
    report={'schema':'hepta.automatic-start-lifecycle-host.v1','passed':False,'phone_operations':0,'inference':False}
    try:
        owner=v.task_dir/'owner.json'
        xiaomi=v.xiaomi_task_dir/'owner.json';ctrip=v.ctrip_task_dir/'owner.json'
        expected_originals={owner:'0d90af1d193d3fcebf29d9c5aca25a7a2a894b32f7ba59684556e5af4af9b009',
            xiaomi:'48548195263c5bbe8f2aeed501d4ebefd68225b43e8bc13560be85bee1a6be8b',
            ctrip:'3121c1ccaa61ce99bb5f210c4bd9ad95a54e4ae2aec8e21a971d6caaa2157fee'}
        if any(sha(p)!=h for p,h in expected_originals.items()):raise RuntimeError('reviewed original owner bytes changed')
        if sha(v.settings)!='520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248':raise RuntimeError('actual archived settings changed')
        actual=json.loads(owner.read_text());target=actual['task_authorization']['execution_target']['automatic_target_resolution']
        if target['saved_target_list_sha256']!='cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347':raise RuntimeError('actual owner/saved list mismatch')
        if actual['instruction_utf8_sha256']!=hashlib.sha256(actual['instruction'].encode()).hexdigest():raise RuntimeError('actual owner text/hash mismatch')
        refs=[owner,xiaomi,ctrip,v.settings,v.compiled_app,v.baseline_app,v.android_jar,v.json_jar]
        report['inputs']=[{'path':str(p.resolve()),'bytes':p.stat().st_size,'sha256':sha(p)}for p in refs]
        report['source_java_count']=len(list((v.source/'src').rglob('*.java')))
        report['production_files']={n:sha(v.source/'src/org/trillionnium/hepta/local'/n) for n in ['MainActivity.java','LocalTaskSession.java','LocalModelSettings.java','LocalProbeApplication.java','AutomaticStartSession.java']}
        # New test ports never replace an application production class.
        port_sources=sorted((src/'ports').rglob('*.java'))
        if any(not p.relative_to(src/'ports').parts[0]=='android' for p in port_sources):raise RuntimeError('unexpected non-platform port')
        ports=out/'ports';ports.mkdir();testclasses=out/'tests';testclasses.mkdir();baselineclasses=out/'baseline-tests';baselineclasses.mkdir()
        javac=v.java_home/'bin/javac';java=v.java_home/'bin/java'
        run([javac,'-encoding','UTF-8','-classpath',v.android_jar,'-d',ports]+port_sources,out,'ports-compile')
        cp=os.pathsep.join(map(str,[ports,v.compiled_app,v.json_jar,v.android_jar]))
        run([javac,'-encoding','UTF-8','-classpath',cp,'-d',testclasses,src/'AutomaticStartLifecycleActualReplay.java'],out,'candidate-compile')
        bcp=os.pathsep.join(map(str,[ports,v.baseline_app,v.json_jar,v.android_jar]))
        run([javac,'-encoding','UTF-8','-classpath',bcp,'-d',baselineclasses,src/'AutomaticStartBaselineLifecycleReplay.java'],out,'baseline-compile')
        options=['--add-opens','java.base/java.io=ALL-UNNAMED','-Dhost.uid='+str(os.getuid())]
        before={str(p):sha(p)for p in [owner,xiaomi,ctrip,v.settings]}
        b=run([java]+options+['-cp',str(baselineclasses)+os.pathsep+bcp,'org.trillionnium.hepta.local.AutomaticStartBaselineLifecycleReplay'],out,'baseline')
        report['baseline']=json.loads(b.stdout)
        c=run([java]+options+['-cp',str(testclasses)+os.pathsep+cp,'org.trillionnium.hepta.local.AutomaticStartLifecycleActualReplay',v.compiled_app,v.settings,owner,out/'actual-replay',xiaomi,ctrip],out,'candidate')
        report['candidate']=json.loads(c.stdout)
        report['originals_unchanged']=all(sha(pathlib.Path(p))==h for p,h in before.items())
        report['passed']=bool(report['originals_unchanged']and report['baseline']['passed']and report['candidate']['passed'])
        report['limits']=['Actual Main lifecycle and actual internal settings completion methods executed on host.',
            'The post-settings platform and scheduling boundary is an explicit port; no real task reservation or model load is claimed.',
            'Read-only host Os port binds real file paths/FD attributes; no Android filesystem or framework provenance is claimed.',
            'Actual null-controller framework fence is a separately reported existing production regression; host success is not device qualification.',
            'Screen-off, process death persistence, physical-screen concurrency and USB disconnected runs remain separate device qualifications.']
    except Exception as e:report['error']=repr(e)
    (out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'passed':report['passed'],'result':str(out/'RESULT.json'),'sha256':sha(out/'RESULT.json'),'error':report.get('error'),'candidate':report.get('candidate')},ensure_ascii=False))
    return 0 if report['passed']else 1
if __name__=='__main__':sys.exit(main())
