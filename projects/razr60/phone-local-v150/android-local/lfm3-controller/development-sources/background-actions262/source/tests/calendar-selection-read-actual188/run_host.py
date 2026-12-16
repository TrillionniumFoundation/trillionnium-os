#!/usr/bin/env python3
"""Execute the real188 read-budget regression against explicit production JARs."""
import argparse, hashlib, json, os, shutil, subprocess, traceback, zipfile
from pathlib import Path

BASELINE_SHA='42543ebe126cc78dc0ed50edfa65bdbcc7d27253e6c3cef5046271911e52509e'
MAIN='org.trillionnium.hepta.local.CalendarSelectionReadActual188HostTest'
FAMILIES=('NativeAppSession','LocalTaskController','HeptaAccessibilityService')
PREFIX='org/trillionnium/hepta/local/'

def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def family(n):return any(n==PREFIX+f+'.class' or n.startswith(PREFIX+f+'$') for f in FAMILIES)
def classes(p):
    with zipfile.ZipFile(p) as z:
        assert len(z.namelist())==len(set(z.namelist())),'duplicate JAR entries'
        return {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.endswith('.class')}

def main():
    p=argparse.ArgumentParser()
    for n in ['source','baseline-app','candidate-jar','task','out','java-home','json-jar','android-jar']:
        p.add_argument('--'+n,required=True,type=Path)
    p.add_argument('--dependency',action='append',default=[],type=Path)
    a=p.parse_args();out=a.out.resolve();source=a.source.resolve();baseline=a.baseline_app.resolve()
    candidate=a.candidate_jar.resolve();task=a.task.resolve()
    assert not out.exists(),'fresh output required'
    out.mkdir(parents=True);(out/'tmp').mkdir();(out/'classes').mkdir()
    r={'schema':'hepta.calendar-selection-read189-qualification.v1','passed':False,'phone_operations':0,
       'model_executions':0,'source':str(source),'stages':[],'groups':[]}
    try:
        assert sha(baseline)==BASELINE_SHA,'exact188 baseline required'
        assert task.name=='40553362673942df99953df4762f61c9','exact188 task required'
        deps=[a.json_jar.resolve(),a.android_jar.resolve()]+[x.resolve() for x in a.dependency]
        assert all(x.is_file() for x in deps),'dependency missing'
        bw=shutil.which('bwrap');assert bw,'bubblewrap required'
        jdk=a.java_home.resolve()
        def run(name,cmd):
            argv=[bw,'--die-with-parent','--unshare-net','--ro-bind','/','/','--dev','/dev','--proc','/proc',
                  '--bind',str(out),str(out),'--bind',str(out/'tmp'),'/tmp','--chdir',str(out),'--']+list(map(str,cmd))
            q=subprocess.run(argv,cwd=out,text=True,capture_output=True,timeout=180)
            (out/(name+'.stdout')).write_text(q.stdout);(out/(name+'.stderr')).write_text(q.stderr)
            r['stages'].append({'name':name,'argv':argv,'cwd':str(out),'returncode':q.returncode,
                               'stdout':str(out/(name+'.stdout')),'stderr':str(out/(name+'.stderr'))})
            if q.returncode:raise RuntimeError(name+': '+q.stderr[-5000:]+q.stdout[-1500:])
        old,new=classes(baseline),classes(candidate)
        changed=sorted(n for n in old.keys()|new.keys() if old.get(n)!=new.get(n))
        assert changed and all(family(n) for n in changed),'unreviewed class change'
        assert not old.keys()-new.keys(),'existing class removed'
        r['class_comparison']={'baseline_count':len(old),'candidate_count':len(new),'changed':changed,
                               'all_other_class_bytes_identical':True}
        r['baseline_app']={'path':str(baseline),'sha256':sha(baseline)}
        r['candidate_app']={'path':str(candidate),'sha256':sha(candidate),'runtime':'explicit JAR used directly, no filtered classpath'}
        test=source/'tests/calendar-selection-read-actual188/CalendarSelectionReadActual188HostTest.java'
        r['test_source_sha256']=sha(test);r['actual_task_root']=str(task)
        run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-implicit:none','-encoding','UTF-8','-sourcepath','',
             '-cp',os.pathsep.join(map(str,[candidate]+deps)),'-d',out/'classes',test])
        assert all('CalendarSelectionReadActual188HostTest' in x.name for x in (out/'classes').rglob('*.class')),'production shadow in tests'
        for mode,jar in [('baseline',baseline),('candidate',candidate)]:
            result=out/(mode+'-RESULT.json')
            run(mode+'-main',[jdk/'bin/java','-Djava.io.tmpdir='+str(out/'tmp'),'-cp',
                 os.pathsep.join(map(str,[out/'classes',jar]+deps)),MAIN,mode,result,task,jar])
            q=json.loads(result.read_text());assert q['passed'] is True and q['mode']==mode
            r['groups'].append({'name':mode,'main':MAIN,'actual_executed':True,'cases':q['cases'],
                               'assertions':q['assertions'],'result':str(result),'result_sha256':sha(result)})
        r['passed']=True
    except Exception:r['error']=traceback.format_exc()
    target=out/'RESULT.json';target.write_text(json.dumps(r,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'passed':r['passed'],'result':str(target),'sha256':sha(target),'groups':r['groups'],
                      'error':r.get('error')},ensure_ascii=False))
    return 0 if r['passed'] else 1

if __name__=='__main__':raise SystemExit(main())
