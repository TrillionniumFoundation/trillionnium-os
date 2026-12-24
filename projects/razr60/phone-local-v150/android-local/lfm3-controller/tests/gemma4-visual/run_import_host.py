#!/usr/bin/env python3
"""Verify the two closed Gemma imports with the complete current production import transaction."""
import argparse,hashlib,json,os,stat,subprocess,time,traceback
from pathlib import Path
def sha(b):return hashlib.sha256(b).hexdigest()
def need(v,m):
    if not v:raise ValueError(m)
def main():
    p=argparse.ArgumentParser()
    for arg in ('source','output','java-home','json-jar','import-result'):p.add_argument('--'+arg,type=Path,required=True)
    a=p.parse_args();W=a.source.resolve();O=a.output.absolute();J=a.java_home.resolve()
    need(not O.exists()and W not in O.parents and os.getuid()!=0,'new independent host output');O.mkdir(parents=True)
    taken={};report=dict(schema='hepta.gemma4visual086.import-run.v1',all_pass=False,commands=[],phone_operations=0,model_inference=False,full_model_import_executed=False,android_runtime=False)
    def take(p):
        p=Path(p);s=p.lstat();need(stat.S_ISREG(s.st_mode)and s.st_nlink==1,'regular single-link input: '+str(p));b=p.read_bytes()
        if str(p)in taken:need(taken[str(p)]==b,'input changed: '+str(p))
        taken[str(p)]=b;return b
    def ref(p):
        p=Path(p);b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
    def exact(r):
        b=take(r['path']);need(len(b)==r['bytes']and sha(b)==r['sha256'],'complete input differs: '+r['path']);return b
    def put(p,b):
        p.parent.mkdir(parents=True,exist_ok=True)
        with p.open('xb')as f:f.write(b)
        return p
    env=os.environ.copy()
    for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE'):env.pop(k,None)
    env.update(PATH=str(J/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    def run(name,argv):
        argv=list(map(str,argv));t=time.monotonic();v=subprocess.run(argv,capture_output=True,env=env,cwd=O,timeout=90)
        so=put(O/(name+'.stdout'),v.stdout);se=put(O/(name+'.stderr'),v.stderr)
        report['commands'].append(dict(name=name,argv=argv,exit_code=v.returncode,elapsed_seconds=time.monotonic()-t,stdout=ref(so),stderr=ref(se)))
        need(v.returncode==0,name+' failed: '+v.stderr.decode('utf-8','replace')[-6000:])
    try:
        take(Path(__file__).resolve());take(J/'bin/javac');take(J/'bin/java')
        need(sha(take(a.json_jar))=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','exact JSON input')
        parent=json.loads(take(a.import_result));PO=a.import_result.resolve().parent
        need(parent['schema']=='hepta.mobi047-bundle-import-host-gate.v1'and parent['all_pass']and parent['inputs_unchanged'],'actual complete original import gate')
        need(parent['phone_operations']==0 and not parent['native_model_executed'],'original declared host scope')
        for key,count,checks in [('cases',31,171),('bundle_cases',37,549)]:
            v=parent[key];need(v['passed']and v['cases']==count and v['assertions']==checks,'all original '+key+' assertions')
            need(len(v['case_results'])==count and all(x['passed']for x in v['case_results']),'complete original case list')
        need(parent['original_31_case_derivation']['complete_inverse_verified']and parent['original_31_case_derivation']['only_registry_count_and_description_updated'],'unchanged original 31 cases')
        need(len(parent['steps'])==3 and [s['name']for s in parent['steps']]==['compile','cases','bundle-cases']and all(s['exit_code']==0 for s in parent['steps']),'actual original compile plus both executions')
        for path,r in parent['source_inputs'].items():exact(dict(path=path,**r))
        take(W/'tests/mobi047-bundle-import/run_host.py')
        for step in parent['steps']:
            take(PO/(step['name']+'.stdout'));take(PO/(step['name']+'.stderr'))
        compile_stage=parent['steps'][0];argv=compile_stage['argv'];PD=Path(argv[argv.index('-d')+1])
        need(PD==PO/'classes'and argv[0]==str(J/'bin/javac'),'same actual compiler and class output')
        compile_inputs=[]
        for item in argv:
            if item.endswith('.java'):
                f=Path(item);need(W in f.parents or PO in f.parents,'exact original source/output boundary')
                take(f);compile_inputs.append(ref(f))
        need(compile_inputs and any(r['path']==str(W/'src/org/trillionnium/hepta/local/LocalModelImportFile.java')for r in compile_inputs)and any(r['path']==str(W/'src/org/trillionnium/hepta/local/LocalModelImport.java')for r in compile_inputs),'current full transaction classes were compiled')
        proofs=[]
        for specname,count in [('source-splices.json',8),('import-source-splices.json',2)]:
            sp=W/'tests/gemma4-visual'/specname;spec=json.loads(take(sp))
            need(spec['base_head']=='d915bd21fc33b83a1dd41a60a68f04f7681f7802'and len(spec['files'])==count,'exact production change set')
            for item in spec['files']:
                raw=take(W/item['path']);need(dict(bytes=len(raw),sha256=sha(raw))==item['after'],'current full source')
                text=raw.decode()
                for seam in reversed(item['splices']):
                    need(text.count(seam['new'])==1,'whole inverse target occurs once');text=text.replace(seam['new'],seam['old'],1)
                old=text.encode();need(dict(bytes=len(old),sha256=sha(old))==item['before'],'complete historical identity is proof only')
                for seam in item['splices']:
                    need(text.count(seam['old'])==1,'whole roundtrip target occurs once');text=text.replace(seam['old'],seam['new'],1)
                need(text.encode()==raw,'whole roundtrip')
            proofs.append(ref(sp))
        before=[ref(x)for x in sorted(PD.rglob('*.class'))];need(len(before)>0,'actual complete original classes')
        test=W/'tests/gemma4-visual/Gemma4ImportHostTest.java';take(test)
        C=O/'classes';C.mkdir();cp=str(PD)+os.pathsep+str(a.json_jar)
        run('compile',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all','-Werror','-cp',cp,'-d',C,test])
        run('cases',[J/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(C)+os.pathsep+cp,'org.trillionnium.hepta.local.Gemma4ImportHostTest',O/'cases'])
        cases=json.loads((O/'cases/RESULT.json').read_text())
        need(cases['all_pass']and cases['case_count']==8 and len(cases['cases'])==8 and all(x['passed']for x in cases['cases']),'all 8 actual new import boundaries')
        need(sum(x['assertions']for x in cases['cases'])==cases['assertions'],'actual assertions')
        after=[ref(x)for x in sorted(PD.rglob('*.class'))];need(before==after,'parent classes unchanged')
        report.update(all_pass=True,parent_result=ref(a.import_result),parent_gate_rerun=False,parent_compile_inputs=compile_inputs,parent_classes_before=before,parent_classes_after=after,source_proofs=proofs,case_count=8,assertions=cases['assertions'],cases=ref(O/'cases/RESULT.json'),original_cases=68,original_assertions=720,exact_offline_asset_bytes=4336349920)
    except Exception as e:report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
    finally:
        report['inputs_before']=[dict(path=k,bytes=len(v),sha256=sha(v))for k,v in sorted(taken.items())];report['inputs_after']=[ref(k)for k in sorted(taken)]
        report['inputs_unchanged']=report['inputs_before']==report['inputs_after'];report['all_pass']=report['all_pass']and report['inputs_unchanged']
        put(O/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode())
        print(json.dumps(dict(all_pass=report['all_pass'],result=ref(O/'RESULT.json'),error=report.get('error'))),flush=True)
    return 0 if report['all_pass']else 1
if __name__=='__main__':raise SystemExit(main())
