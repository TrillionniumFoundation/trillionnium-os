#!/usr/bin/env python3
"""Execute Gemma settings/memory/router boundaries against current full original settings classes."""
import argparse,hashlib,importlib.util,json,os,re,stat,subprocess,time,traceback
from pathlib import Path
def sha(b):return hashlib.sha256(b).hexdigest()
def need(v,m):
    if not v:raise ValueError(m)
def main():
    p=argparse.ArgumentParser()
    for arg in ('source','output','java-home','json-jar','settings-result','baseline-source'):p.add_argument('--'+arg,type=Path,required=True)
    a=p.parse_args();W=a.source.resolve();O=a.output.absolute();J=a.java_home.resolve();B=a.baseline_source.resolve()
    need(not O.exists() and W not in O.parents and os.getuid()!=0,'fresh independent host output');O.mkdir(parents=True)
    taken={};report=dict(schema='hepta.gemma4visual086.settings-run.v1',all_pass=False,commands=[],phone_operations=0,model_inference=False,android_runtime=False)
    def take(p):
        p=Path(p);s=p.lstat();need(stat.S_ISREG(s.st_mode) and s.st_nlink==1,'regular single-link input');b=p.read_bytes()
        if str(p)in taken:need(taken[str(p)]==b,'input changed: '+str(p))
        taken[str(p)]=b;return b
    def ref(p):
        p=Path(p);b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
    def exact(r):
        b=take(r['path']);need(len(b)==r['bytes']and sha(b)==r['sha256'],'exact full input: '+r['path']);return b
    def put(p,b):
        p.parent.mkdir(parents=True,exist_ok=True)
        with p.open('xb')as f:f.write(b)
        return p
    env=os.environ.copy()
    for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE'):env.pop(k,None)
    env.update(PATH=str(J/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    def run(name,argv):
        argv=list(map(str,argv));t=time.monotonic();v=subprocess.run(argv,capture_output=True,env=env,cwd=O,timeout=120)
        so=put(O/(name+'.stdout'),v.stdout);se=put(O/(name+'.stderr'),v.stderr)
        report['commands'].append(dict(name=name,argv=argv,exit_code=v.returncode,elapsed_seconds=time.monotonic()-t,stdout=ref(so),stderr=ref(se)))
        need(v.returncode==0,name+' failed: '+v.stderr.decode('utf-8','replace')[-6000:])
    parent_classes=[]
    try:
        take(Path(__file__).resolve());take(J/'bin/javac');take(J/'bin/java')
        need(sha(take(a.json_jar))=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','exact JSON')
        parent=json.loads(take(a.settings_result));parent_out=a.settings_result.resolve().parent
        need(parent['all_pass']and parent['inputs_unchanged']and parent['cases']['cases']==34 and parent['cases']['assertions']==289,'all original 34/289 visual settings required')
        need(parent['original_settings_cases_retained']and parent['engine_host_type_boundary']['all_fields_and_method_bodies_unchanged'],'actual full original Engine/settings required')
        need(len(parent['stages'])==4 and all(s['exit_code']==0 for s in parent['stages']),'all actual original stages')
        for r in parent['source_inputs']:exact(r)
        for s in parent['stages']:exact(s['stdout']);exact(s['stderr'])
        original=json.loads(exact(parent['original_settings_result']))
        for name,cases,assertions in [('transaction',43,196),('generation',15,100),('context_files',8,36)]:
            v=original['cases'][name];need(v['passed']and v['cases']==cases and v['assertions']==assertions,'original '+name+' retained')
        spec=json.loads(take(W/'tests/gemma4-visual/source-splices.json'));need(spec['base_head']=='d915bd21fc33b83a1dd41a60a68f04f7681f7802'and len(spec['files'])==8,'exact parent full-source proof')
        for item in spec['files']:
            raw=take(W/item['path']);old=take(B/item['path'])
            need(len(raw)==item['after']['bytes']and sha(raw)==item['after']['sha256'],'actual current source')
            need(len(old)==item['before']['bytes']and sha(old)==item['before']['sha256'],'actual fixed parent source')
            value=raw.decode()
            for seam in reversed(item['splices']):
                need(value.count(seam['new'])==1,'unique whole inverse');value=value.replace(seam['new'],seam['old'],1)
            need(value.encode()==old,'complete inverse; history not executed')
        helper=W/'tests/local-model-settings-visual/run_host.py';take(helper)
        s=importlib.util.spec_from_file_location('gemma_settings_actual_extractor',helper);h=importlib.util.module_from_spec(s);s.loader.exec_module(h)
        old_ui=take(B/'src/org/trillionnium/hepta/local/MainActivity.java').decode()
        current_ui=take(W/'src/org/trillionnium/hepta/local/MainActivity.java').decode()
        signature='private void chooseLocalModelFromOwnerButton()'
        old_method=h.method(old_ui,signature);current_method=h.method(current_ui,signature)
        need(parent['production_methods']['ui_choose']==dict(bytes=len(current_method.encode()),sha256=sha(current_method.encode())),'original settings fixture uses current full owner-button method')
        old_array=re.search(r'final String\[\] labels=\{(.*?)\};',old_method,re.S);new_array=re.search(r'final String\[\] labels=\{(.*?)\};',current_method,re.S)
        need(old_array is not None and new_array is not None,'exact literal menu arrays')
        strings=lambda x:[json.loads(m.group())for m in re.finditer(r'"(?:\\.|[^"\\])*"',x.group(1))]
        old_labels,new_labels=strings(old_array),strings(new_array)
        need(len(old_labels)==10 and len(new_labels)==11 and new_labels[:10]==old_labels,'complete ten-label prefix retained byte-for-byte')
        prior=put(O/'PRIOR-MENU.json',(json.dumps(old_labels,ensure_ascii=False,indent=2)+'\n').encode());take(prior)
        compile_stage=next(s for s in parent['stages']if s['name']=='compile');argv=compile_stage['argv'];parent_dir=Path(argv[argv.index('-d')+1])
        need(parent_dir==parent_out/'classes'and parent_dir.is_dir(),'actual original compile class directory')
        parent_classes=[ref(x)for x in sorted(parent_dir.rglob('*.class'))];need(len(parent_classes)>0,'actual complete compiled classes')
        test=W/'tests/gemma4-visual/Gemma4SettingsHostTest.java';take(test)
        classes=O/'classes';classes.mkdir();cp=str(parent_dir)+os.pathsep+str(a.json_jar)
        run('compile',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',cp,'-d',classes,test])
        run('cases',[J/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.Gemma4SettingsHostTest',O/'cases',prior])
        cases=json.loads((O/'cases/RESULT.json').read_text())
        need(cases['all_pass']and cases['case_count']==10 and len(cases['cases'])==10 and all(x['passed']for x in cases['cases']),'complete actual Gemma settings cases')
        need(sum(x['assertions']for x in cases['cases'])==cases['assertions'],'real assertion count')
        report.update(all_pass=True,parent_result=ref(a.settings_result),parent_gate_rerun=False,parent_classes_before=parent_classes,cases=ref(O/'cases/RESULT.json'),case_count=10,assertions=cases['assertions'],prior_labels=ref(prior),original_10_labels_preserved=True,complete_current_owner_button_verified=True,complete_ram_peak_measured=False)
        report['parent_classes_after']=[ref(x)for x in sorted(parent_dir.rglob('*.class'))]
        need(parent_classes==report['parent_classes_after'],'original compiled classes not mutated')
    except Exception as e:report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
    finally:
        report['inputs_before']=[dict(path=p,bytes=len(b),sha256=sha(b))for p,b in sorted(taken.items())];report['inputs_after']=[ref(p)for p in sorted(taken)]
        report['inputs_unchanged']=report['inputs_before']==report['inputs_after'];report['all_pass']=report['all_pass']and report['inputs_unchanged']
        put(O/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode())
        print(json.dumps(dict(all_pass=report['all_pass'],result=ref(O/'RESULT.json'),error=report.get('error'))),flush=True)
    return 0 if report['all_pass']else 1
if __name__=='__main__':raise SystemExit(main())
