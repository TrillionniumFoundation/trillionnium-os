#!/usr/bin/env python3
"""Execute current Notes freshness production with declared host framework/native IO ports."""
from pathlib import Path
import argparse,hashlib,importlib.util,json,subprocess,time,traceback,sys
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
    b=Path(p).read_bytes();return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def write(p,b):
    with p.open('xb') as f:f.write(b)
def j(p,o):write(p,(json.dumps(o,ensure_ascii=False,indent=2)+'\n').encode())
def main():
    p=argparse.ArgumentParser();p.add_argument('--source',type=Path,required=True);p.add_argument('--output',type=Path,required=True)
    p.add_argument('--java-home',type=Path,required=True);p.add_argument('--compile-only',action='store_true');p.add_argument('--unfixed-baseline',action='store_true')
    a=p.parse_args();S=a.source.resolve();O=a.output.resolve();O.mkdir(parents=True)
    report={'schema':'hepta.notes-fixed-intent-fresh.host.v1','all_pass':False,'compile_only':a.compile_only,'phone_operations':0,
        'android_framework_and_native_are_host_ports':True,'unfixed_baseline_expected':a.unfixed_baseline,'stages':[]}
    try:
        helper=S/'tests/notes-fixed-intent-fresh/prepare.py';spec=importlib.util.spec_from_file_location('notes_fresh_actual_fixture',helper)
        m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
        # Whole production inputs are captured even when this host closure uses exact members.
        sources=sorted((S/'src').rglob('*.java'))+sorted((S/'tests/qualification-scope').rglob('*.java'))+sorted((S/'tests/qualification-scope').glob('*.py'))+sorted((S/'tests/qualification-scope').glob('*.template'))+sorted((S/'tests/notes-fixed-intent-fresh').rglob('*'))
        sources=[p for p in sources if p.is_file()]
        before=[ref(p) for p in sources];j(O/'SOURCE-BEFORE.json',before)
        files,proof=m.prepare(S,O/'prepared');j(O/'EXTRACTION.json',proof)
        files.append(S/'tests/fixed-intent-tools/FixedIntentIntegrationHostTest.java')
        test=S/'tests/notes-fixed-intent-fresh/NotesFixedIntentFreshHostTest.java'
        if not a.compile_only:files.append(test)
        if len(set(files))!=len(files):raise RuntimeError('duplicate compiler input')
        compiler_before=[ref(p) for p in files];j(O/'COMPILER-INPUTS.json',compiler_before)
        C=O/'classes';C.mkdir()
        cmds=[('compile',[str(a.java_home/'bin/javac'),'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-d',str(C),*map(str,files)])]
        if not a.compile_only:cmds.append(('actual-production',[str(a.java_home/'bin/java'),'-cp',str(C),'org.trillionnium.hepta.local.NotesFixedIntentFreshHostTest',str(O/'cases'),str(S/'tests/notes-fixed-intent-fresh/ACTUAL-INPUTS.json')]+(['--unfixed-baseline'] if a.unfixed_baseline else [])))
        for name,argv in cmds:
            t=time.monotonic();q=subprocess.run(argv,capture_output=True,timeout=180)
            write(O/(name+'.stdout'),q.stdout);write(O/(name+'.stderr'),q.stderr)
            report['stages'].append({'name':name,'argv':argv,'returncode':q.returncode,'elapsed_s':time.monotonic()-t,'stdout':ref(O/(name+'.stdout')),'stderr':ref(O/(name+'.stderr'))})
            if q.returncode:break
        after=[ref(p) for p in sources];j(O/'SOURCE-AFTER.json',after)
        report['source_unchanged']=before==after
        report['compiler_inputs_unchanged']=compiler_before==[ref(p) for p in files]
        report['source_before']=ref(O/'SOURCE-BEFORE.json');report['source_after']=ref(O/'SOURCE-AFTER.json')
        report['compiler_inputs']=ref(O/'COMPILER-INPUTS.json');report['extraction']=ref(O/'EXTRACTION.json')
        report['all_pass']=len(report['stages'])==len(cmds) and all(x['returncode']==0 for x in report['stages']) and report['source_unchanged'] and report['compiler_inputs_unchanged']
        if report['all_pass'] and not a.compile_only:
            cases=json.loads((O/'cases/RESULT.json').read_text());report['case_count']=cases['case_count'];report['assertions']=cases['assertions'];report['cases']=ref(O/'cases/RESULT.json')
    except Exception:report['error']=traceback.format_exc()
    j(O/'RESULT.json',report)
    print(json.dumps({'result':ref(O/'RESULT.json'),'all_pass':report['all_pass'],'compile_only':a.compile_only,'error':report.get('error'),'stages':[{'name':x['name'],'returncode':x['returncode'],'stderr':x['stderr']} for x in report['stages']]},ensure_ascii=False))
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
