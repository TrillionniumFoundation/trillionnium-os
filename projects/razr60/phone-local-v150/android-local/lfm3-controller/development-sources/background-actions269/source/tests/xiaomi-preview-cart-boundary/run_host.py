#!/usr/bin/env python3
"""Build the changed production type over a complete frozen app and replay real historical AX bytes."""
from pathlib import Path
import argparse, hashlib, json, os, subprocess, time, zipfile

p=argparse.ArgumentParser()
p.add_argument('--base-app',type=Path,required=True)
p.add_argument('--task-dir',type=Path,required=True)
p.add_argument('--jdk',type=Path,required=True)
p.add_argument('--android-jar',type=Path,required=True)
p.add_argument('--json-jar',type=Path,required=True)
p.add_argument('--out',type=Path,required=True)
a=p.parse_args()
source=Path(__file__).resolve().parents[2]
production=source/'src/org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol.java'
test=Path(__file__).resolve().with_name('XiaomiPreviewCartBoundaryTest.java')
expected_head='7eb9f507e392da8172b636df385c1e4e8ea9aa5f'
head=subprocess.check_output(['git','-C',str(source),'rev-parse','HEAD'],text=True).strip()
subprocess.run(['git','-C',str(source),'merge-base','--is-ancestor',expected_head,head],check=True)
changed=subprocess.check_output(['git','-C',str(source),'diff',expected_head,'--name-only','--','src'],text=True).splitlines()
assert changed==['src/org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol.java'],changed
assert not a.out.exists();a.out.mkdir(parents=True)
for name in ['production','tests','empty-source']:(a.out/name).mkdir()
def digest(f):return hashlib.sha256(f.read_bytes()).hexdigest()
def ref(f):return {'path':str(f),'bytes':f.stat().st_size,'sha256':digest(f)}
observations=['cdc20dede9994575b6bc1c08b0e1a193','2e3db1c680414462969c28e5cd226f90']
originals=[a.task_dir/n for n in ['owner.json','result.json']]
originals += [a.task_dir/n for o in observations for n in [o+'-native-ax.json','native-app-frame-'+o+'.json']]
inputs=[a.base_app,production,test,Path(__file__).resolve(),a.android_jar,a.json_jar,*originals]
assert all(x.is_file()for x in inputs)
before={str(x):digest(x)for x in inputs}
report={'schema':'hepta.xiaomi-preview-cart-boundary.qualification.v1','passed':False,
        'source_head':head,'baseline_source_head':expected_head,'inputs':[ref(x)for x in inputs],'steps':[],
        'phone_effects':0,'native_inference':False,'sku_reader_qualified':False,
        'confirmation_reached':False,'business_verified':False,'production_test_shadows':False}
def save():(a.out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
env=dict(os.environ)
for name in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH']:env.pop(name,None)
env['JAVA_HOME']=str(a.jdk);env['PATH']=str(a.jdk/'bin')+':/usr/bin:/bin'
def run(name,argv):
    started=time.monotonic()
    result=subprocess.run(list(map(str,argv)),capture_output=True,env=env,timeout=100)
    for stream in ['stdout','stderr']:(a.out/(name+'.'+stream)).write_bytes(getattr(result,stream))
    report['steps'].append({'name':name,'argv':list(map(str,argv)),'exit_code':result.returncode,
                            'seconds':round(time.monotonic()-started,3),
                            'stdout':ref(a.out/(name+'.stdout')),'stderr':ref(a.out/(name+'.stderr'))})
    save()
    if result.returncode:raise SystemExit(result.returncode)
cp=os.pathsep.join(map(str,[a.json_jar,a.base_app,a.android_jar]))
run('compile-production',[a.jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8',
                          '-sourcepath',a.out/'empty-source','-cp',cp,'-d',a.out/'production',production])
classes={str(x.relative_to(a.out/'production')):x for x in(a.out/'production').rglob('*.class')}
prefix='org/trillionnium/hepta/local/NativeXiaomiOrderPreviewProtocol'
assert classes and all(x==prefix+'.class'or x.startswith(prefix+'$')for x in classes)
candidate=a.out/'compiled-app.jar'
with zipfile.ZipFile(a.base_app)as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED)as new:
    base_names=set(old.namelist())
    for info in old.infolist():
        if info.filename==prefix+'.class'or info.filename.startswith(prefix+'$'):continue
        new.writestr(info,old.read(info.filename))
    for name,f in classes.items():new.writestr(name,f.read_bytes())
assert set(classes)<=base_names
report['complete_base_app']=ref(a.base_app)
report['changed_production_classes']=sorted(classes)
report['candidate_app']=ref(candidate)
run('compile-tests',[a.jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8',
                     '-sourcepath',a.out/'empty-source','-cp',os.pathsep.join(map(str,[a.json_jar,candidate,a.android_jar])),
                     '-d',a.out/'tests',test])
test_classes={str(x.relative_to(a.out/'tests'))for x in(a.out/'tests').rglob('*.class')}
assert not(test_classes & base_names),'test classes must never replace production classes'
for mode,app in [('baseline',a.base_app),('candidate',candidate)]:
    run(mode,[a.jdk/'bin/java','-cp',os.pathsep.join(map(str,[a.out/'tests',a.json_jar,app,a.android_jar])),
              'org.trillionnium.hepta.local.XiaomiPreviewCartBoundaryTest',mode,a.out/(mode+'-CASES.json'),a.task_dir])
    report[mode]=json.loads((a.out/(mode+'-CASES.json')).read_text())
    assert report[mode]['passed']
assert all(digest(Path(name))==value for name,value in before.items()),'original source/input closure changed'
report['original_input_closure_unchanged']=True
report['passed']=True
save()
print(json.dumps({'passed':True,'result':str(a.out/'RESULT.json'),
                  'baseline_cases':report['baseline']['case_count'],'candidate_cases':report['candidate']['case_count'],
                  'candidate_assertions':report['candidate']['assertions'],'phone_effects':0,
                  'sku_reader_qualified':False,'business_verified':False},ensure_ascii=False))
