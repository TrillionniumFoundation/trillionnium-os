#!/usr/bin/env python3
"""Real189 facts and production190 private guards, HOST only with fixed input JARs."""
import argparse,hashlib,json,os,shutil,subprocess,traceback,zipfile
from pathlib import Path
BASELINE='775376486a55c69c435a628c3600e57ed2d8b2347d8efb177f6e0045cee2e682'
PREFIX='org/trillionnium/hepta/local/'
MAIN=PREFIX.replace('/','.')+'CalendarSelectionRequestActual189HostTest'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def classes(p):
    with zipfile.ZipFile(p) as z:
        assert len(z.namelist())==len(set(z.namelist())),'duplicate entries'
        return {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.endswith('.class')}
def main():
    p=argparse.ArgumentParser()
    for n in ['source','baseline-app','candidate-jar','task188','task189','out','java-home','android-jar','json-jar']:p.add_argument('--'+n,type=Path,required=True)
    p.add_argument('--dependency',action='append',type=Path,default=[]);a=p.parse_args()
    out=a.out.resolve();assert not out.exists(),'fresh output required';out.mkdir(parents=True)
    for n in ['classes','tmp']:(out/n).mkdir()
    r={'schema':'hepta.calendar-selection-request190-qualification.v1','passed':False,'phone_operations':0,'model_executions':0,'stages':[],'groups':[]}
    try:
        baseline=a.baseline_app.resolve();candidate=a.candidate_jar.resolve();source=a.source.resolve();jdk=a.java_home.resolve()
        assert sha(baseline)==BASELINE,'exact frozen189 baseline required'
        old,new=classes(baseline),classes(candidate);changed=sorted(n for n in old.keys()|new.keys() if old.get(n)!=new.get(n))
        assert changed and not old.keys()-new.keys(),'nonempty additive reviewed change required'
        assert all(any(n==PREFIX+f+'.class' or n.startswith(PREFIX+f+'$') for f in ['LocalTaskController','HeptaAccessibilityService']) for n in changed),'unreviewed production family'
        r['class_comparison']={'changed':changed,'unchanged_other_classes':True,'before':len(old),'after':len(new)}
        r['baseline_app']={'path':str(baseline),'sha256':sha(baseline)};r['candidate_app']={'path':str(candidate),'sha256':sha(candidate)}
        deps=[a.json_jar.resolve(),a.android_jar.resolve()]+[x.resolve() for x in a.dependency];assert all(x.is_file() for x in deps)
        bw=shutil.which('bwrap');assert bw,'bubblewrap required'
        def run(n,cmd):
            argv=[bw,'--die-with-parent','--unshare-net','--ro-bind','/','/','--dev','/dev','--proc','/proc','--bind',str(out),str(out),'--bind',str(out/'tmp'),'/tmp','--chdir',str(out),'--']+list(map(str,cmd))
            q=subprocess.run(argv,cwd=out,text=True,capture_output=True,timeout=180)
            (out/(n+'.stdout')).write_text(q.stdout);(out/(n+'.stderr')).write_text(q.stderr)
            r['stages'].append({'name':n,'argv':argv,'cwd':str(out),'returncode':q.returncode})
            if q.returncode:raise RuntimeError(n+': '+q.stderr[-6000:]+q.stdout[-1000:])
        root=source/'tests/calendar-selection-request-actual189'
        tests=[source/'tests/calendar-selection-read-actual188/CalendarSelectionReadActual188HostTest.java',root/'CalendarSelectionRequestActual189HostTest.java',root/'host-ports/android/os/SystemClock.java']
        r['test_sources']={str(f.relative_to(source)):sha(f) for f in tests}
        run('compile-tests',[jdk/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[candidate]+deps)),'-d',out/'classes']+tests)
        emitted=[str(f.relative_to(out/'classes')) for f in (out/'classes').rglob('*.class')]
        assert all('CalendarSelectionRequestActual189HostTest' in n or 'CalendarSelectionReadActual188HostTest' in n or n=='android/os/SystemClock.class' for n in emitted),'production shadow in tests'
        result=out/'CANDIDATE.json'
        run('candidate-main',[jdk/'bin/java','-Djava.io.tmpdir='+str(out/'tmp'),'-cp',os.pathsep.join(map(str,[out/'classes',candidate]+deps)),MAIN,result,a.task188.resolve(),a.task189.resolve(),candidate])
        q=json.loads(result.read_text());assert q['passed'] is True
        r['groups'].append({'main':MAIN,'actual_executed':True,'cases':q['cases'],'assertions':q['assertions'],'result':str(result),'sha256':sha(result)})
        r['passed']=True
    except Exception:r['error']=traceback.format_exc()
    target=out/'RESULT.json';target.write_text(json.dumps(r,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'passed':r['passed'],'result':str(target),'sha256':sha(target),'groups':r['groups'],'error':r.get('error')},ensure_ascii=False))
    return 0 if r['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
