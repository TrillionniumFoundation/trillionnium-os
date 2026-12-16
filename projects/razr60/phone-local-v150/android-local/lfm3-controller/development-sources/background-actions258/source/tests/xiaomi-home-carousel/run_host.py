#!/usr/bin/env python3
"""Complete-jar HOME comparator regression; retained private inputs are explicit external arguments."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time
import zipfile

parser=argparse.ArgumentParser(description=__doc__)
for name in ('java-home','app-jar','baseline-jar','android-jar','json-jar','header-jar','census-json','task-result-json','out'):
    parser.add_argument('--'+name,type=Path,required=True)
parser.add_argument('--runtime-jar',type=Path,action='append',default=[])
parser.add_argument('--census-sha256',required=True)
parser.add_argument('--task-result-sha256',required=True)
args=parser.parse_args()
root=Path(__file__).resolve().parent
out=args.out.resolve()
out.mkdir(parents=True,exist_ok=False)
classes=out/'classes';classes.mkdir()
sources=[root/'XiaomiActualHintReplay.java',root/'XiaomiHomeCarouselHostTest.java']
def ref(path):
    path=path.resolve();raw=path.read_bytes()
    return {'path':str(path),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
inputs=sources+[args.app_jar,args.baseline_jar,args.android_jar,args.json_jar,args.header_jar,args.census_json,args.task_result_json]+args.runtime_jar
original=[ref(p)for p in inputs]
report={'schema':'hepta.xiaomi-home-carousel-portable.v1','passed':False,'stages':[],'inputs':original,
    'production_class_override':False,'phone_operations':0,'Android_lifecycle_executed':False,
    'private_inputs_copied_to_source_tree':False,'retained_input_nodes_are_actual_not_synthetic':True,
    'negative_node_mutations_are_synthetic':True,'observation_id_and_Intent_are_comparator_fixtures':True,
    'SEARCH_ICON_fresh_action_policy_changed':False,'business_verified':False}
def cp(app):return os.pathsep.join(map(str,[classes,args.json_jar,app,args.android_jar,args.header_jar]+args.runtime_jar))
def run(name,argv):
    argv=list(map(str,argv));started=time.monotonic();p=subprocess.run(argv,capture_output=True,timeout=180)
    (out/(name+'.stdout')).write_bytes(p.stdout);(out/(name+'.stderr')).write_bytes(p.stderr)
    report['stages'].append({'name':name,'argv':argv,'exit_code':p.returncode,'elapsed_seconds':time.monotonic()-started,
        'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
    if p.returncode:raise RuntimeError(name+': '+p.stderr.decode(errors='replace')[-6000:])
try:
    assert ref(args.census_json)['sha256']==args.census_sha256,'external census SHA differs'
    assert ref(args.task_result_json)['sha256']==args.task_result_sha256,'external task result SHA differs'
    for p in (args.census_json,args.task_result_json):
        assert not p.resolve().is_relative_to(root),'private input must remain outside public source directory'
    run('compile-tests',[args.java_home/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','',
        '-encoding','UTF-8','-cp',cp(args.app_jar),'-d',classes,*sources])
    names={p.relative_to(classes).as_posix()for p in classes.rglob('*.class')}
    for jar in (args.app_jar,args.baseline_jar):
        with zipfile.ZipFile(jar)as z:assert not names.intersection(z.namelist()),'production class shadow'
    assert not any(n.startswith('android/')for n in names),'no framework replacement is needed'
    for mode,jar in [('baseline',args.baseline_jar),('candidate',args.app_jar)]:
        run(mode,[args.java_home/'bin/java','-cp',cp(jar),'org.trillionnium.hepta.local.XiaomiHomeCarouselHostTest',
            args.census_json,args.task_result_json,mode,out/(mode+'.json')])
        value=json.loads((out/(mode+'.json')).read_text());report[mode]=value
        assert value['passed'] and value['original_node_values_unchanged']
        assert value['phone_operations']==0 and value['input_dispatched']is False and value['business_verified']is False
        assert value['Android_lifecycle_executed']is False
    assert report['candidate']['cases']==59 and report['candidate']['assertions']==219
    assert report['baseline']['cases']==58 and report['baseline']['assertions']>0
    before=report['baseline']['actual_search_action_comparison'];after=report['candidate']['actual_search_action_comparison']
    assert before==after,'existing SEARCH action comparison changed'
    assert after['grants_dispatch']is False and after['live_node_chain_window_and_one_effect_recheck_required']is True
    assert len(after['changed_paths'])==11 and after['changed_paths_truncated']is False
    report['actual_search_action_comparator_output_identical']=True
    assert original==[ref(p)for p in inputs],'qualification inputs changed'
    report['inputs_unchanged']=True;report['passed']=True
except BaseException as error:
    report['error']=str(error)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),
    'candidate_cases':report.get('candidate',{}).get('cases'),'candidate_assertions':report.get('candidate',{}).get('assertions'),
    'baseline_cases':report.get('baseline',{}).get('cases'),'baseline_assertions':report.get('baseline',{}).get('assertions'),
    'phone_operations':0},ensure_ascii=False))
raise SystemExit(0 if report['passed']else 1)
