#!/usr/bin/env python3
"""Same-sample memory feedback through actual automatic UI and settings methods."""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import time

def need(ok,why):
    if not ok:raise RuntimeError(why)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def ref(path):
    raw=path.read_bytes();return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb') as stream:stream.write(raw)
def load(path,name):
    spec=importlib.util.spec_from_file_location(name,path);module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);return module

def main():
    parser=argparse.ArgumentParser()
    for name in ('source','output','java-home','json-jar'):parser.add_argument('--'+name,type=Path,required=True)
    a=parser.parse_args();source=a.source.resolve();out=a.output.resolve();jdk=a.java_home.resolve();jar=a.json_jar.resolve()
    need(source.is_dir() and not out.exists() and source not in out.parents,'new host-only output outside source')
    out.mkdir(parents=True);test=source/'tests/ui-memory-feedback'
    result=dict(schema='hepta.ui-memory-feedback-host.v1',all_pass=False,phone_operations=0,android_runtime=False,layout_rendered=False,model_inference=False,commands=[])
    tracked={}
    def take(path):
        raw=path.read_bytes()
        if path in tracked:need(tracked[path]==raw,'source changed '+str(path))
        tracked[path]=raw;return raw
    env=dict(os.environ,PATH=str(jdk/'bin')+':/usr/local/bin:/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','PYTHONPATH'):env.pop(key,None)
    def run(name,argv):
        started=time.time_ns();child=subprocess.run(list(map(str,argv)),cwd=out,env=env,capture_output=True,timeout=180)
        write(out/(name+'.stdout'),child.stdout);write(out/(name+'.stderr'),child.stderr)
        result['commands'].append(dict(name=name,argv=list(map(str,argv)),returncode=child.returncode,started_host_wall_ns=started,finished_host_wall_ns=time.time_ns(),stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
        need(child.returncode==0,name+' failed')
    try:
        take(Path(__file__).resolve());baseline=json.loads(take(test/'UNCHANGED-PRODUCTION.json'))
        need(baseline['baseline_head']=='bf50cc3ba4826f44a413e42cff960ab14908e169','actual78 baseline')
        need(set(baseline['files'])=={'LocalModelEngine.java','MemoryAvailability.java','ModelProfile.java','RuntimeConfigTransaction.java'},'original admission/configuration/rollback closure')
        qualification=[source/'tests/source086-qualification'/n for n in ('predecessor.py','source-splices.json')]
        qualification_pins=('a8ff293ec4bb98b25addc036e34b793bf4bca6de080ffcbd394f82ba2383be65',
                            '4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b')
        need(all(sha(take(p))==pin for p,pin in zip(qualification,qualification_pins)),
             'complete fixed Gemma086 source qualification')
        qualifier=load(qualification[0],'memory_feedback086_qualification')
        proofs={}
        for name,expected in baseline['files'].items():
            current=take(source/'src/org/trillionnium/hepta/local'/name);historical=current
            if name in ('ModelProfile.java','RuntimeConfigTransaction.java'):
                historical,proof=qualifier.predecessor(current,name[:-5]);proofs[name]=proof
            need(sha(historical)==expected,'complete original production qualification '+name)
        result['historical_admission_and_transaction_sources']=baseline
        result['source086_proof_copy_inverse']=dict(inputs=[ref(p) for p in qualification],proofs=proofs,
            proof_copy_only=True,current_source_execution_required=True,historical_source_used_for_compilation=False)
        runner=source/'tests/native-auto-target/run_host.py';take(runner);take(source/'tests/native-auto-target/host_ports.py')
        automatic=load(runner,'ui79_original_auto');files,metadata=automatic.prepare(source,out)
        engine=out/'generated/org/trillionnium/hepta/local/LocalModelEngine.java';original=engine.read_bytes()
        old=b'MemoryAvailability.fromText(12L<<30,16L<<30,false,null)';new=b'MemoryFeedbackInput.read()'
        need(original.count(old)==1 and new not in original,'one existing declared synthetic memory endpoint')
        changed=original.replace(old,new,1);need(changed.replace(new,old,1)==original,'entire original engine fixture inverse')
        engine.write_bytes(changed)
        result['synthetic_memory_io_boundary']=dict(original_sha256=sha(original),generated=ref(engine),whole_generated_class_inverse_equal=True,only_existing_memory_io_expression_replaced=True,production_engine_modified=False,actual_settings_coordinator_unmodified=True,actual_memory_parser_and_admits_unmodified=True,android_memory_measurement_claimed=False)
        files += [test/'MemoryFeedbackInput.java',test/'MemoryFeedbackHostTest.java']
        for path in files:take(path)
        result['automatic_method_extraction']=metadata
        classes=out/'classes';classes.mkdir();empty=out/'empty';empty.mkdir()
        need(sha(take(jar))=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','original JSON dependency')
        run('compile',[jdk/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-sourcepath',empty,'-cp',jar,'-d',classes,*files])
        run('cases',[jdk/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(classes)+os.pathsep+str(jar),'org.trillionnium.hepta.local.MemoryFeedbackHostTest',out/'cases'])
        cases=json.loads((out/'cases/RESULT.json').read_bytes());result['cases']=cases;result['case_result']=ref(out/'cases/RESULT.json')
        expected=['same_rejected_sample_survives_later_memory_change_and_exact_rollback','invalid_kernel_sample_displays_uncertainty_without_fabricated_numbers','low_memory_flag_retains_system_reason_even_above_minimum','nonmemory_failure_retains_original_detailed_user_feedback','explicit_new_attempt_clears_old_sample_before_any_new_callback','numeric_rounding_is_conservative_and_locale_independent']
        need(cases['schema']=='hepta.ui-memory-feedback-cases.v1' and cases['passed'] is True and cases['cases']==6,'complete memory feedback cases')
        need([r['name'] for r in cases['case_results']]==expected and all(r['passed'] is True for r in cases['case_results']),'complete exact case sequence')
        need(cases['assertions']==sum(r['assertions'] for r in cases['case_results']) and cases['assertions']>=80,'actual assertion accounting')
        need(cases['phone_operations']==0 and cases['model_inference'] is False and cases['android_runtime'] is False and cases['layout_rendered'] is False,'host-only result scope')
        result['all_pass']=True
    except Exception as error:result['error']=type(error).__name__+': '+str(error)
    finally:
        result['source_inputs']=[dict(path=str(p),bytes=len(b),sha256=sha(b)) for p,b in sorted(tracked.items(),key=lambda x:str(x[0]))]
        result['inputs_unchanged']=all(p.read_bytes()==b for p,b in tracked.items())
        result['all_pass']=result['all_pass'] and result['inputs_unchanged']
        write(out/'RESULT.json',(json.dumps(result,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode())
        print(json.dumps(dict(all_pass=result['all_pass'],error=result.get('error'),result=ref(out/'RESULT.json')),ensure_ascii=False),flush=True)
    return 0 if result['all_pass'] else 1

if __name__=='__main__':raise SystemExit(main())
