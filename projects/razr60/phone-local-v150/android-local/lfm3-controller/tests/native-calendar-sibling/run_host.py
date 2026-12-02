#!/usr/bin/env python3
"""Actual historical sibling calendar graph plus necessary synthetic refusals.

The original full protocol gate is retained. This runner adds no phone API,
current lease, model run, dispatcher, date selection or business success proof.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import time

def ref(p):
    p=Path(p).resolve();raw=p.read_bytes()
    return {'path':str(p),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}

def main():
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','output','java-home','json-jar'):p.add_argument('--'+key,required=True,type=Path)
    p.add_argument('--baseline-classes',type=Path)
    a=p.parse_args();source=a.source.resolve();out=a.output.resolve();jdk=a.java_home.resolve();jar=a.json_jar.resolve()
    if out.exists() or source in out.parents:raise RuntimeError('fresh external output required')
    out.mkdir(parents=True)
    testdir=source/'tests/native-calendar-sibling';test=testdir/'ActualCalendarSiblingHostTest.java';fixtures=testdir/'fixtures'
    mode='baseline' if a.baseline_classes else 'candidate'
    json_source=source/'src/org/trillionnium/hepta/local/VlmResultContract.java'
    inputs=[source/'src/org/trillionnium/hepta/local/NativeCalendarDateEnvelope.java',json_source,test,Path(__file__).resolve(),*sorted(fixtures.iterdir())]
    before=[ref(x) for x in inputs]
    report={'schema':'hepta.native-calendar-sibling-focus.v1','all_pass':False,'mode':mode,'source_inputs_before':before,
      'stages':[],'phone_actions':0,'model_runs':0,'date_or_business_verified':False,'host_only':True}
    env=dict(os.environ);env['PATH']=str(jdk/'bin')+':/usr/bin:/bin';env['PYTHONDONTWRITEBYTECODE']='1'
    for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(k,None)
    def run(name,argv,timeout=180):
        begin=time.monotonic();r=subprocess.run(list(map(str,argv)),cwd=out,env=env,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout,check=False)
        for leaf,raw in [(name+'.stdout',r.stdout),(name+'.stderr',r.stderr)]:
            with (out/leaf).open('xb') as f:f.write(raw)
        report['stages'].append({'name':name,'argv':list(map(str,argv)),'elapsed_seconds':time.monotonic()-begin,
          'exit_code':r.returncode,'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
        if r.returncode:raise RuntimeError(name+' failed')
    try:
        if a.baseline_classes:
            classes=a.baseline_classes.resolve();report['baseline_class_inventory']=[ref(p) for p in sorted(classes.rglob('*.class'))]
        else:
            run('original-protocol',[sys.executable,'-B',source/'tests/native-calendar-date-protocol/run_host.py','--source',source,'--output',out/'original-protocol',
              '--java-home',jdk,'--json-jar',jar])
            original=json.loads((out/'original-protocol/RESULT.json').read_bytes())
            if original['all_pass'] is not True or original['cases']['cases']!=20:raise RuntimeError('original protocol cases must remain fully passed')
            report['original_protocol_result']=ref(out/'original-protocol/RESULT.json');classes=out/'original-protocol/classes'
        extra=out/'extra-classes';extra.mkdir()
        cp=str(classes)+os.pathsep+str(jar)
        run('compile-actual-sibling',[jdk/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',cp,'-d',extra,json_source,test],90)
        caseout=out/'actual-cases';caseout.mkdir()
        run('actual-sibling',[jdk/'bin/java','-Djava.awt.headless=true','-cp',str(extra)+os.pathsep+cp,
          'org.trillionnium.hepta.local.ActualCalendarSiblingHostTest',fixtures,caseout,mode],90)
        result=json.loads((caseout/'CASES.json').read_bytes());report['cases']=result
        if result['all_pass'] is not True or result['cases']!=(1 if mode=='baseline' else 12):raise RuntimeError('exact actual/synthetic case set differs')
        report['all_pass']=True
    except Exception as error:report['error']=type(error).__name__+': '+str(error)
    finally:
        report['source_inputs_after']=[ref(x) for x in inputs];report['source_inputs_unchanged']=report['source_inputs_after']==before
        report['all_pass']=report['all_pass'] and report['source_inputs_unchanged']
        if (out/'actual-cases/CASES.json').exists():report['cases']=json.loads((out/'actual-cases/CASES.json').read_bytes())
        with (out/'RESULT.json').open('x') as f:json.dump(report,f,ensure_ascii=False,indent=2)
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'cases':report.get('cases',{}).get('cases'),
      'assertions':report.get('cases',{}).get('assertions'),'result':str(out/'RESULT.json')}))
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
