#!/usr/bin/env python3
"""Actual preference/UI/configuration flow with a verbatim StageA execution guard.
The original Android/package/model/schedule ports are explicit. No phone actions.
"""
import argparse, hashlib, importlib.util, json, os, subprocess, time
from pathlib import Path

FIXED={
 'tests/native-auto-target/run_host.py':'0614cf09b3c53b1eda797c869b1991d4c76e58f361b4d0203900ad8c6adf246d',
 'tests/native-auto-target/host_ports.py':'a670fb220a564e999c03f185a5d979c256c47490b62f17d2b5404fe2ab8dc6ab',
 'src/org/trillionnium/hepta/local/MainActivity.java':'75dc1107cffc5d9145651b3f9654909ed2158885ba032de5e6cf37f1a649c7d7',
 'src/org/trillionnium/hepta/local/BackgroundAutoTargetPreferences.java':'f7b6c0377bdf3ad1f59a1d5550b96602e279f5da82f485c93a9210fe4f319664',
 'src/org/trillionnium/hepta/local/RuntimeConfigTransaction.java':'c3932b896aa3f95131126f16411b1200b076ec05b63f0f5809be9e5c0b307b02'}
GUARD_SHA='aca1a72a1033863b80cca1bbf3193abc4d5e39fa67ca5bfa1fc6344f8bb17d08'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def need(ok,why):
    if not ok:raise ValueError(why)
def ref(p):
    raw=p.read_bytes();return dict(path=str(p),bytes=len(raw),sha256=sha(raw))
def load(p,n):
    s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def write(p,raw):
    p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb') as f:f.write(raw)
def bundle_import_ui_predecessor(raw):
    # Qualification copy only. The canonical automatic fixture still extracts current MainActivity.
    need(type(raw) is bytes and len(raw)==109472
         and sha(raw)=='798dea75eb4c03347ba4ae611c4c27d8bdbdfb69e26b57ddbaa046ae92f91529',
         'exact reviewed bundle import UI source required')
    changes=[('new AlertDialog.Builder(this).setTitle("选择要导入的模型文件").setItems(labels,(dialog,which)->{', 'new AlertDialog.Builder(this).setTitle("选择模型文件或整包").setItems(labels,(dialog,which)->{'), ('LocalModelImportAsset asset=assets.get(which);pendingImportAsset=asset.pin.id;', 'LocalModelImportAsset asset=assets.get(which);pendingImportAsset=asset.id;'), ('try{startActivityForResult(picker,MODEL_FILE_REQUEST);localModelImportState.setText("请选择手机中的 "+asset.pin.filename);}', 'try{startActivityForResult(picker,MODEL_FILE_REQUEST);localModelImportState.setText(asset.pickerHint());}')]
    text=raw.decode('utf-8')
    for previous,current in reversed(changes):
        need(text.count(current)==1,'unique bundle import UI source seam required')
        text=text.replace(current,previous,1)
    prior=text.encode('utf-8')
    need(len(prior)==109504 and sha(prior)=='75dc1107cffc5d9145651b3f9654909ed2158885ba032de5e6cf37f1a649c7d7',
         'complete original automatic UI source must be restored')
    return prior,dict(current_bytes=len(raw),current_sha256=sha(raw),prior_bytes=len(prior),
        prior_sha256=sha(prior),inverse_operations=3,whole_source_inverse_verified=True,
        proof_copy_only=True,actual_current_MainActivity_extracted=True,historical_MainActivity_compiled=False)

def detail_scroll_controller_predecessor(raw):
    # Whole-source qualification copy; compile the actual current guard below.
    need(type(raw) is bytes and len(raw)==331868
         and sha(raw)=='36cdfcf2a42be7e55559c7df322e56a41542602b8cb86ffe7bdd682dd5a5c1cd',
         'exact reviewed detail-scroll Controller source required')
    seams=[('finalStatus="partial";summary="已保存订单预览测试采集原件；页面导航尚未绑定，未提交订单或支付。";', 'finalStatus="partial";summary="已保存商品详情的实际页面原件；规格面板、数量和订单确认仍未核实，未提交订单或支付。";'), ('goal.toolCeiling.equals(new java.util.TreeSet<String>(java.util.Arrays.asList("open","click","type","back","wait","done")))', 'goal.toolCeiling.equals(new java.util.TreeSet<String>(java.util.Arrays.asList("open","click","type","scroll","back","wait","done")))'), ('scrolls=nativeDomain.noNodeActions(scrolls);', 'scrolls=nativeDomain.scrolls(scrolls);')]
    text=raw.decode('utf-8')
    for before,after in reversed(seams):
        need(text.count(after)==1,'unique reviewed detail-scroll Controller seam required')
        text=text.replace(after,before,1)
    prior=text.encode('utf-8')
    need(len(prior)==331838 and sha(prior)=='6895d3de323174d08915201bfa52c912e11da308235305d8a7c6656d03f15af0',
         'complete original integrated Controller inverse required')
    forward=prior.decode('utf-8')
    for before,after in seams:
        need(forward.count(before)==1,'unique forward detail-scroll Controller seam required')
        forward=forward.replace(before,after,1)
    need(forward.encode('utf-8')==raw,'complete detail-scroll Controller round trip required')
    return prior,dict(current_bytes=len(raw),current_sha256=sha(raw),prior_bytes=len(prior),
        prior_sha256=sha(prior),inverse_operations=3,whole_source_inverse_verified=True,
        proof_copy_only=True,actual_current_guard_compiled=True,historical_Controller_compiled=False)

def main():
    p=argparse.ArgumentParser()
    for arg in ('source','output','java-home','json-jar'):p.add_argument('--'+arg,type=Path,required=True)
    p.add_argument('--stage-controller',type=Path)
    a=p.parse_args();source=a.source.resolve();out=a.output.resolve();jdk=a.java_home.resolve();jar=a.json_jar.resolve()
    need(source.is_dir() and not out.exists() and source not in out.parents,'fresh outside-source output')
    out.mkdir(parents=True)
    r=dict(schema='hepta.xiaomi-vl-automatic.host.v1',all_pass=False,phone_operations=0,android_runtime=False,model_inference=False,business_verified=False,commands=[])
    files=[]
    def run(name,argv):
        started=time.monotonic();env=dict(os.environ,PATH=str(jdk/'bin')+':/usr/local/bin:/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
        for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','PYTHONPATH'):env.pop(key,None)
        value=subprocess.run(list(map(str,argv)),cwd=out,env=env,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)
        so=out/(name+'.stdout');se=out/(name+'.stderr');write(so,value.stdout);write(se,value.stderr)
        r['commands'].append(dict(name=name,argv=list(map(str,argv)),exit_code=value.returncode,elapsed_seconds=time.monotonic()-started,stdout=ref(so),stderr=ref(se)))
        need(value.returncode==0,name+' failed')
    try:
        need(sha(jar.read_bytes())=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','JSON jar')
        for rel,h in FIXED.items():
            current=(source/rel).read_bytes();qualified=current
            if rel=='src/org/trillionnium/hepta/local/MainActivity.java':
                qualified,ui_proof=bundle_import_ui_predecessor(current)
                r['bundle_import_UI_source_proof']=dict(ui_proof,actual_source=ref(source/rel))
            need(sha(qualified)==h,'source binding '+rel)
        r['fixed_sources']=[ref(source/x) for x in FIXED]
        r['source_head']=subprocess.check_output(['git','rev-parse','HEAD'],cwd=source,text=True).strip()
        r['source_status_before']=subprocess.check_output(['git','status','--porcelain'],cwd=source,text=True)
        canonical=load(source/'tests/native-auto-target/run_host.py','actual_auto_for_stageA')
        files,metadata=canonical.prepare(source,out);r['canonical_fixture']=metadata
        query=load(source/'tests/web-flight/run_query_host_tests.py','query_stageA')
        guard_source=(a.stage_controller or source/'src/org/trillionnium/hepta/local/LocalTaskController.java').resolve()
        guard_current=guard_source.read_bytes()
        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_current)
        proof_path=source/'tests/xiaomi-vl-auto/combined_calendar_proof.py'
        proof_ref=ref(proof_path)
        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='24bf796b9790609865e72c2e8c0546e0b6d9724f07cfe6010e9efc25428ec82a',
             'exact reviewed independent merge proof required')
        proof_module=load(proof_path,'actual_stageA_calendar_merge_proof')
        guard_reviewed,guard_proof=proof_module.historical_stage_guard_source(source,guard_prior)
        need(sha(guard_reviewed)==GUARD_SHA,'exact separately reviewed StageA source')
        guard=query.java_block(guard_current,'static void requireLfm3VlToolsSelection(')
        prior_guard=query.java_block(guard_prior,'static void requireLfm3VlToolsSelection(')
        need(prior_guard==query.java_block(guard_reviewed,'static void requireLfm3VlToolsSelection('),
             'original merged StageA guard must remain byte-identical to reviewed historical guard')
        previous_tools='goal.toolCeiling.equals(new java.util.TreeSet<String>(java.util.Arrays.asList("open","click","type","back","wait","done")))'
        current_tools='goal.toolCeiling.equals(new java.util.TreeSet<String>(java.util.Arrays.asList("open","click","type","scroll","back","wait","done")))'
        need(prior_guard.count(previous_tools)==1 and guard.count(current_tools)==1
             and guard.replace(current_tools,previous_tools,1)==prior_guard,
             'actual StageA guard may contain only the reviewed detail-scroll tool addition')
        need(ref(proof_path)==proof_ref,'merge proof source changed')
        r['stage_A_detail_scroll_source_proof']=detail_scroll_proof
        r['stage_A_historical_source_proof']=dict(guard_proof,helper=proof_ref,
            actual_guard_extracted_from_current_source=True,historical_java_not_compiled=True)
        r['stage_A_guard']={'source':ref(guard_source),'method_bytes':len(guard.encode()),'method_sha256':sha(guard.encode()),'method_body_verbatim':True,'same_selection_created_by_actual_UI':True}
        need(not any(x.name=='LocalTaskController.java' for x in files),'automatic UI fixture must not shadow a Controller implementation')
        replacement=out/'selection-guard/LocalTaskController.java'
        write(replacement,('package org.trillionnium.hepta.local;\nimport org.json.JSONObject;\nfinal class LocalTaskController {\n'+guard+'\n}\n').encode())
        files.append(replacement)
        manual=source/'src/org/trillionnium/hepta/local/NativeOrderPreviewManual.java'
        if not any(x.name==manual.name for x in files):files.append(manual)
        tests=Path(__file__).resolve().parent
        files += [tests/'TransitionAppHostTest.java',tests/'XiaomiVisualAutoHostTest.java']
        r['compile_inputs_before']=[ref(x) for x in files]
        classes=out/'classes';classes.mkdir();empty=out/'empty';empty.mkdir()
        run('compile',[jdk/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-sourcepath',empty,'-cp',jar,'-d',classes,*files])
        for name,clazz,count in [('original-transitions','TransitionAppHostTest',18),('xiaomi-visual','XiaomiVisualAutoHostTest',14)]:
            run(name,[jdk/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(classes)+os.pathsep+str(jar),'org.trillionnium.hepta.local.'+clazz,out/(name+'-cases')])
            value=json.loads((out/(name+'-cases/RESULT.json')).read_text());need(value['all_pass'] and len(value['cases'])==count,'exact actual '+name+' cases')
            r[name]=value;r[name+'_result']=ref(out/(name+'-cases/RESULT.json'))
        r['compile_inputs_after']=[ref(x) for x in files];need(r['compile_inputs_before']==r['compile_inputs_after'],'compile inputs changed')
        need(ref(guard_source)==r['stage_A_guard']['source'],'guard source changed')
        need(ref(source/'src/org/trillionnium/hepta/local/MainActivity.java')==
             r['bundle_import_UI_source_proof']['actual_source'],'current UI source changed')
        r['source_status_after']=subprocess.check_output(['git','status','--porcelain'],cwd=source,text=True)
        need(r['source_status_after']==r['source_status_before'],'source changed')
        r['all_pass']=True
    except Exception as e:r['error']=type(e).__name__+': '+str(e)
    finally:
        write(out/'RESULT.json',(json.dumps(r,ensure_ascii=False,indent=2)+'\n').encode())
        print(json.dumps(dict(all_pass=r['all_pass'],error=r.get('error'),result=ref(out/'RESULT.json')),ensure_ascii=False))
    return 0 if r['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
