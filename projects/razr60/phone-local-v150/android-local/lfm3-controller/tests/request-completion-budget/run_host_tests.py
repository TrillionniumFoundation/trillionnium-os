#!/usr/bin/env python3
"""Compile production cancellation and verbatim controller budget admission with deterministic host boundaries."""
import argparse,hashlib,json,os,shutil,subprocess,time
from pathlib import Path
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--source',required=True,type=Path)
    ap.add_argument('--output',required=True,type=Path)
    ap.add_argument('--java-home',required=True,type=Path)
    args=ap.parse_args();root=args.source.resolve();out=args.output.resolve()
    if out.is_relative_to(root): raise ValueError('test output must be outside source')
    out.mkdir(parents=True,exist_ok=False);(out/'classes').mkdir()
    pkg=root/'src/org/trillionnium/hepta/local'
    controller=pkg/'LocalTaskController.java';lines=controller.read_text().splitlines()
    def exact(needle):
        found=[s.strip() for s in lines if needle in s]
        if len(found)!=1: raise ValueError('nonunique production budget guard')
        return found[0]
    general=exact('if(completionGrace<');calendar=exact('if(grace<')
    port=out/'Admission.java'
    port.write_text('package org.trillionnium.hepta.local;\nfinal class Admission {\n'
        ' static int cancelled;\n static final class Handle { void cancel(){cancelled++;} }\n'
        ' static final class CleanupUnknown extends Exception { private static final long serialVersionUID=1L; CleanupUnknown(String value){super(value);} }\n'
        ' static void general(long completionGrace)throws CleanupUnknown {Handle handle=new Handle();'+general+'}\n'
        ' static void calendar(long grace)throws CleanupUnknown {Handle handle=new Handle();'+calendar+'}\n}\n')
    test=Path(__file__).resolve().parent/'CompletionBudgetHostTest.java'
    inputs=[controller,pkg/'OwnedWorkerCancellation.java',pkg/'WarmProcessSession.java',test,Path(__file__).resolve(),port]
    pins={str(p):sha(p) for p in inputs}
    commands=[('compile',[str(args.java_home/'bin/javac'),'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-d',str(out/'classes'),str(pkg/'OwnedWorkerCancellation.java'),str(pkg/'WarmProcessSession.java'),str(test),str(port)]),
              ('budget',[str(args.java_home/'bin/java'),'-cp',str(out/'classes'),'org.trillionnium.hepta.local.CompletionBudgetHostTest'])]
    report={'schema':'hepta.request-completion-budget-host.v1','passed':False,'source_inputs':pins,'phone_tested':False,'sdk_executed':False,'clock_and_process':'deterministic fixtures','controller_guards_copied_verbatim':True,'stages':[]}
    for name,cmd in commands:
        before=time.monotonic();r=subprocess.run(cmd,capture_output=True,timeout=60)
        (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
        report['stages'].append({'name':name,'exit_code':r.returncode,'elapsed_s':time.monotonic()-before})
        if r.returncode: break
    report['inputs_unchanged']=all(sha(Path(p))==v for p,v in pins.items())
    report['passed']=len(report['stages'])==2 and all(x['exit_code']==0 for x in report['stages']) and report['inputs_unchanged']
    (out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps({'passed':report['passed'],'result':str(out/'RESULT.json')}))
    return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
