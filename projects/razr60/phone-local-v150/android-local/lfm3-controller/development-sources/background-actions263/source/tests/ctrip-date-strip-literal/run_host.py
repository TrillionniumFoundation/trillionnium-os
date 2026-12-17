#!/usr/bin/env python3
"""Actual complete Ctrip155 records; no device operations or production shadows."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import time
import zipfile

p=argparse.ArgumentParser()
for name in ('source','compiled-app','baseline-app','out','task','settings'):
    p.add_argument('--'+name,type=Path,required=True)
a=p.parse_args()
P=Path('/home/qq/hepta-razr-941a-20261205')
J=P/'toolchains-audit-r1/jdk-17.0.21+9'
A=P/'toolchain-android-r1/platform-api36/android-36/android.jar'
D=P/'candidate149-integrated-r1'
Q=P/'toolchains-audit-r1/json-20240303.jar'
pins=json.loads((a.source/'native/calendar-ocr-runtime-pins.json').read_text())
jars=[D/'ocr-java'/Path(x['path']).name for x in pins['java_jars']]
out=a.out.resolve();out.mkdir(exist_ok=False,parents=True)
classes=out/'classes';classes.mkdir()
test=Path(__file__).resolve().parent/'CtripDateStripActualReplay.java'

def ref(path):
    path=path.resolve();data=path.read_bytes()
    return {'path':str(path),'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}

inputs=[a.compiled_app,a.baseline_app,A,Q,D/'compile-only-window-infos.jar',*jars,test,a.settings]
original_refs=[ref(x) for x in inputs]
fixture_refs=[ref(x) for x in sorted(a.task.iterdir()) if x.is_file()]
assert len(fixture_refs)==237,'exact exported task membership differs'
assert ref(a.task/'result.json')['sha256']=='16513c7f02642edcdc4219a593b7c2ca0b437f3aa533bea79e7c1d1f9204cbea'
assert ref(a.settings)['sha256']=='126ffd86955cbb60565f054a15996c9c58bd539cb279d5bce1844a0ee69fdb3e'
report={'schema':'hepta.ctrip-date-strip-qualification.v1','passed':False,'stages':[],
        'phone_operations':0,'production_class_override':False,'platform_ports':[],
        'inputs':original_refs,'complete_original_task':fixture_refs,'business_goal_complete':False}

def cp(app):
    return os.pathsep.join(map(str,[classes,Q,app,A,D/'compile-only-window-infos.jar',*jars]))

def run(name,args):
    began=time.monotonic();r=subprocess.run(list(map(str,args)),capture_output=True,timeout=180)
    (out/(name+'.stdout')).write_bytes(r.stdout);(out/(name+'.stderr')).write_bytes(r.stderr)
    report['stages'].append({'name':name,'exit_code':r.returncode,'seconds':time.monotonic()-began,
        'command':list(map(str,args)),'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
    print(json.dumps({'stage':name,'exit_code':r.returncode,'stdout':r.stdout.decode(errors='replace')[-1500:],
                      'stderr':r.stderr.decode(errors='replace')[-3000:] if r.returncode else ''}),flush=True)
    if r.returncode:raise RuntimeError(name+' failed')

try:
    run('javac-tests',[J/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','',
        '-encoding','UTF-8','-cp',cp(a.compiled_app),'-d',classes,test])
    test_classes={x.relative_to(classes).as_posix() for x in classes.rglob('*.class')}
    with zipfile.ZipFile(a.compiled_app)as z:
        assert not test_classes.intersection(z.namelist()),'production class shadow'
    assert not any(x.startswith(('android/','org/json/')) for x in test_classes)
    for mode,app in [('baseline',a.baseline_app),('candidate',a.compiled_app)]:
        result=out/(mode.upper()+'.json')
        run(mode,[J/'bin/java','-Xmx1g','-cp',cp(app),'org.trillionnium.hepta.local.CtripDateStripActualReplay',
                  mode,result,a.task,a.settings])
        report[mode]=json.loads(result.read_text());assert report[mode]['passed']
    assert original_refs==[ref(x) for x in inputs]
    assert fixture_refs==[ref(x) for x in sorted(a.task.iterdir()) if x.is_file()]
    report['all_inputs_and_237_original_files_unchanged']=True
    report['passed']=True
except BaseException as e:
    report['error']=repr(e)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),
 'baseline':[report.get('baseline',{}).get('cases'),report.get('baseline',{}).get('assertions')],
 'candidate':[report.get('candidate',{}).get('cases'),report.get('candidate',{}).get('assertions')],
 'result':ref(out/'RESULT.json')}),flush=True)
sys.exit(0 if report['passed'] else 1)
