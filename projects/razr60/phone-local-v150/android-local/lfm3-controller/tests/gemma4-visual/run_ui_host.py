#!/usr/bin/env python3
"""Compile current Gemma UI/configuration sources using the exact actual 085 source fixture.
Android/package/asset/process/scheduling remain the original explicit host ports.
Historical Java is used only for complete source qualification, never execution.
"""
import argparse,hashlib,importlib.util,json,os,stat,subprocess,time,traceback
from pathlib import Path

BASE_HEAD='d915bd21fc33b83a1dd41a60a68f04f7681f7802'
BASE_RESULT_SHA='24455b086aa0910df863854b08d9241a3c1a6333acceba64888b8bd383512cce'
BASE_RESULT_BYTES=193473
DEFAULT_RESULT=Path('/home/alex/hepta-razr-phone085-hostfix-root31de-20261129-model-r4/canonical-final-r1/checks/xiaomi-vl-automatic/RESULT.json')
def sha(b):return hashlib.sha256(b).hexdigest()
def need(ok,msg):
    if not ok:raise ValueError(msg)
def load(path,name):
    s=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def main():
    p=argparse.ArgumentParser(description=__doc__)
    for arg in ('source','output','java-home','json-jar'):p.add_argument('--'+arg,type=Path,required=True)
    p.add_argument('--fixture-result',type=Path,default=DEFAULT_RESULT)
    a=p.parse_args();W=a.source.resolve();O=a.output.absolute();J=a.java_home.resolve();jar=a.json_jar.resolve()
    need(os.getuid()!=0 and W not in O.parents and not O.exists(),'fresh outside-source output on non-root host')
    O.mkdir(parents=True);taken={};report=dict(schema='hepta.gemma4visual086.actual-ui-host.v1',all_pass=False,commands=[],phone_operations=0,native_model_executed=False,business_verified=False,historical_production_compiled=False,declared_android_package_asset_process_and_schedule_ports=True)
    def take(path):
        path=Path(path);st=path.lstat();need(stat.S_ISREG(st.st_mode) and st.st_nlink==1,'regular single-link source: '+str(path))
        raw=path.read_bytes()
        if str(path) in taken:need(taken[str(path)]==raw,'source changed during read: '+str(path))
        taken[str(path)]=raw;return raw
    def ref(path):
        path=Path(path);raw=path.read_bytes();return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
    def exact(row):
        raw=take(row['path']);need(len(raw)==row['bytes'] and sha(raw)==row['sha256'],'full input pin: '+row['path']);return raw
    def put(path,raw):
        path.parent.mkdir(parents=True,exist_ok=True)
        with path.open('xb')as f:f.write(raw)
        return path
    env=os.environ.copy()
    for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE'):env.pop(k,None)
    env.update(PATH=str(J/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    def run(name,argv):
        argv=list(map(str,argv));start=time.monotonic();v=subprocess.run(argv,cwd=O,env=env,capture_output=True,timeout=180)
        so=put(O/(name+'.stdout'),v.stdout);se=put(O/(name+'.stderr'),v.stderr)
        report['commands'].append(dict(name=name,argv=argv,exit_code=v.returncode,elapsed_seconds=time.monotonic()-start,stdout=ref(so),stderr=ref(se)))
        need(v.returncode==0,name+' failed: '+v.stderr.decode('utf-8','replace')[-6000:])
    try:
        take(Path(__file__).resolve());take(J/'bin/javac');take(J/'bin/java')
        need(sha(take(jar))=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','exact JSON jar')
        parent_raw=take(a.fixture_result.resolve())
        need(len(parent_raw)==BASE_RESULT_BYTES and sha(parent_raw)==BASE_RESULT_SHA,'exact actual 085 full UI receipt')
        parent=json.loads(parent_raw);need(parent['all_pass'] is True and parent['source_head']==BASE_HEAD,'actual complete 085 source gate')
        need(len(parent['commands'])==3 and all(x['exit_code']==0 for x in parent['commands']),'actual original compile and both test commands')
        for row in parent['commands']:
            exact(row['stdout']);exact(row['stderr'])
        need(parent['compile_inputs_before']==parent['compile_inputs_after'] and len(parent['compile_inputs_before'])==169,'complete actual 169-input source fixture')
        parent_out=a.fixture_result.resolve().parent
        parent_root=Path(parent['stage_A_guard']['source']['path']).parents[5]
        need(parent_root.name=='repo' and (parent_root/'src/org/trillionnium/hepta/local/LocalTaskController.java').is_file(),'exact recorded parent root')
        for row in parent['fixed_sources']:exact(row)
        exact(parent['stage_A_guard']['source'])
        spec_path=W/'tests/gemma4-visual/source-splices.json';spec=json.loads(take(spec_path))
        need(spec['schema']=='hepta.gemma4visual086.java-source-splices.v1' and spec['base_head']==BASE_HEAD and len(spec['files'])==8,'exact eight current Java successors')
        proofs={}
        for item in spec['files']:
            rel=item['path'];current=take(W/rel);old=take(parent_root/rel)
            need(len(current)==item['after']['bytes'] and sha(current)==item['after']['sha256'],'exact current whole source: '+rel)
            need(len(old)==item['before']['bytes'] and sha(old)==item['before']['sha256'],'exact actual 085 whole source: '+rel)
            text=current.decode()
            for seam in reversed(item['splices']):
                need(text.count(seam['new'])==1,'unique reverse current seam: '+rel);text=text.replace(seam['new'],seam['old'],1)
            need(text.encode()==old,'complete inverse to actual 085: '+rel)
            for seam in item['splices']:
                need(text.count(seam['old'])==1,'unique forward source seam: '+rel);text=text.replace(seam['old'],seam['new'],1)
            need(text.encode()==current,'complete source roundtrip: '+rel)
            proofs[rel]=dict(actual=ref(W/rel),parent=ref(parent_root/rel),whole_inverse_verified=True,roundtrip_verified=True,historical_source_not_executed=True)
        query_path=W/'tests/web-flight/run_query_host_tests.py';ports_path=W/'tests/native-auto-target/host_ports.py'
        for path in (query_path,ports_path):
            need(take(path)==take(parent_root/path.relative_to(W)),'unchanged original source extraction helper')
        need(sha(take(ports_path))=='a670fb220a564e999c03f185a5d979c256c47490b62f17d2b5404fe2ab8dc6ab','exact original UI IO ports')
        query=load(query_path,'gemma086_actual_java_block');ports=load(ports_path,'gemma086_actual_ui_ports')
        def ui_raw(root):
            raw=take(root/'src/org/trillionnium/hepta/local/MainActivity.java');text=raw.decode()
            begin=text.index('    /** One visible Start, never restored');end=text.index('    private void renderProbe(',begin)
            fragment=text[begin:end];signatures=['private boolean beginTask(','@Override public void onLocalModelSettingsChanged()','@Override public void onWindowFocusChanged(','@Override protected void onStop()','@Override protected void onStart()']
            return (ports.UI_HEADER[:ports.UI_HEADER.rfind('}')]+fragment+'\n'.join(query.java_block(raw,s) for s in signatures)+'\n}\n').encode(),fragment
        old_ui,old_fragment=ui_raw(parent_root);new_ui,new_fragment=ui_raw(W)
        original_ui=parent_out/'generated/org/trillionnium/hepta/local/MainActivity.java'
        need(take(original_ui)==old_ui,'regenerated complete 085 fixture matches real compiled bytes')
        meta=parent['canonical_fixture']['extraction']
        need(len(meta)==27,'complete recorded method extraction')
        for row in meta:
            raw=take(row['source']);need(sha(raw)==row['source_sha256'],'original full extraction source')
            body=old_fragment if row['signature']=='complete AutomaticStart through cancelAutomaticStart region' else query.java_block(raw,row['signature'])
            need(len(body.encode())==row['bytes'] and sha(body.encode())==row['sha256'],'original complete member extraction')
            if not row['source'].endswith('/MainActivity.java'):
                rel=Path(row['source']).relative_to(parent_root);need(take(W/rel)==raw,'non-UI extracted source unchanged')
        old_controller=take(parent_root/'src/org/trillionnium/hepta/local/LocalTaskController.java')
        current_controller=take(W/'src/org/trillionnium/hepta/local/LocalTaskController.java')
        old_guard=query.java_block(old_controller,'static void requireLfm3VlToolsSelection(')
        current_guard=query.java_block(current_controller,'static void requireLfm3VlToolsSelection(')
        need(len(old_guard.encode())==parent['stage_A_guard']['method_bytes'] and sha(old_guard.encode())==parent['stage_A_guard']['method_sha256'],'actual original complete guard')
        original_guard=parent_out/'selection-guard/LocalTaskController.java'
        guard_wrapper=lambda g:('package org.trillionnium.hepta.local;\nimport org.json.JSONObject;\nfinal class LocalTaskController {\n'+g+'\n}\n').encode()
        need(take(original_guard)==guard_wrapper(old_guard),'exact actual compiled original guard wrapper')
        files=[];lineage=[]
        for row in parent['compile_inputs_before']:
            path=Path(row['path']);raw=exact(row)
            if path.is_relative_to(parent_root):
                rel=path.relative_to(parent_root);target=W/rel;actual=take(target)
                need(actual==raw or str(rel) in proofs,'only exact qualified current production may differ')
                kind='current_source'
            else:
                need(path.is_relative_to(parent_out),'no ambient source fixture inputs')
                rel=path.relative_to(parent_out);actual=new_ui if path==original_ui else guard_wrapper(current_guard) if path==original_guard else raw
                kind='actual_current_complete_UI' if path==original_ui else 'actual_current_complete_selection_guard' if path==original_guard else 'unchanged_declared_host_port'
                target=put(O/'fixture'/rel,actual);take(target)
            files.append(target);lineage.append(dict(parent=row,current=ref(target),kind=kind))
        newtest=W/'tests/gemma4-visual/Gemma4ToolsHostTest.java';take(newtest);files.append(newtest)
        report.update(parent_result=ref(a.fixture_result),whole_source_qualification=proofs,compile_lineage=lineage,actual_current_UI=ref(O/'fixture/generated/org/trillionnium/hepta/local/MainActivity.java'),actual_current_guard=dict(source=ref(W/'src/org/trillionnium/hepta/local/LocalTaskController.java'),method_bytes=len(current_guard.encode()),method_sha256=sha(current_guard.encode())),historical_source_fixture_ports_reused=True,all_169_sources_recompiled=True)
        classes=O/'classes';classes.mkdir();empty=O/'empty';empty.mkdir()
        compile_before=[ref(f) for f in files]
        run('compile',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-sourcepath',empty,'-cp',jar,'-d',classes,*files])
        for name,clazz,count in [('original-transitions','TransitionAppHostTest',18),('xiaomi-visual','XiaomiVisualAutoHostTest',14),('gemma-tools','Gemma4ToolsHostTest',16)]:
            run(name,[J/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(classes)+os.pathsep+str(jar),'org.trillionnium.hepta.local.'+clazz,O/(name+'-cases')])
            value=json.loads((O/(name+'-cases/RESULT.json')).read_text());need(value['all_pass'] and len(value['cases'])==count,'complete '+name+' cases')
            if name!='gemma-tools':
                need([x['name'] for x in value['cases']]==[x['name'] for x in parent[name]['cases']],'all original case names retained')
                need(value['assertions']==parent[name]['assertions'],'all original assertions retained')
            report[name]=dict(result=ref(O/(name+'-cases/RESULT.json')),case_count=count,assertions=value['assertions'])
        report['compile_inputs_before']=compile_before;report['compile_inputs_after']=[ref(f) for f in files]
        need(report['compile_inputs_before']==report['compile_inputs_after'],'actual compile inputs unchanged')
        report['all_pass']=True
    except Exception as e:report.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
    finally:
        report['inputs_before']=[dict(path=p,bytes=len(b),sha256=sha(b)) for p,b in sorted(taken.items())]
        report['inputs_after']=[ref(p) for p in sorted(taken)]
        report['inputs_unchanged']=report['inputs_before']==report['inputs_after'];report['all_pass']=report['all_pass'] and report['inputs_unchanged']
        put(O/'RESULT.json',(json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode())
        print(json.dumps(dict(all_pass=report['all_pass'],result=ref(O/'RESULT.json'),error=report.get('error')),ensure_ascii=False),flush=True)
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
