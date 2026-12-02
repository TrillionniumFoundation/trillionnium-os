#!/usr/bin/env python3
"""Actual startup-control class with captured failure bytes and synthetic IO."""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import subprocess
import time


def ref(path):
    data=path.read_bytes()
    return {'path':str(path),'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}



def prepare_profiles(source,out,report):
    """Retain original256 raw vectors; separately label synthetic512 equivalents."""
    import re
    profile_helper=source/'tools/mobi047_prefill512_source.py'
    spec=importlib.util.spec_from_file_location('startup_exact_profile_inverse',profile_helper)
    proof=importlib.util.module_from_spec(spec);spec.loader.exec_module(proof)
    package=source/'src/org/trillionnium/hepta/local'
    contract_path=package/'Mobi047Contract.java'
    session_path=package/'Mobi047ProcessSession.java'
    fixture_path=source/'tests/mobi047-startup-terminal/Mobi047StartupTerminalHostTest.java'
    fixture=fixture_path.read_bytes()
    if len(fixture)!=11758 or hashlib.sha256(fixture).hexdigest()!='d02ef2863b9b433c8a00a5be515a7e6c94b31bbb843736a08449fce5b5f6133d':
        raise ValueError('complete original captured startup fixture required')
    old=proof.predecessor(contract_path.read_bytes(),'src/org/trillionnium/hepta/local/Mobi047Contract.java')
    generated=out/'profile-vectors';generated.mkdir()
    renames={'Mobi047Contract':'Mobi047Contract256','Mobi047ProcessSession':'Mobi047ProcessSession256',
             'Mobi047StartupTerminalHostTest':'Mobi047StartupTerminalHostTest256'}
    def renamed(raw):
        text=raw.decode('utf-8')
        for a,b in renames.items():
            if b in text:raise ValueError('historical class name already present')
            text=re.sub(r'\b'+a+r'\b',b,text)
        check=text
        for a,b in reversed(list(renames.items())):check=re.sub(r'\b'+b+r'\b',a,check)
        if check.encode()!=raw:raise ValueError('whole source rename inverse differs')
        return text.encode()
    sources=[]
    for name,raw in [('Mobi047Contract256.java',old),
                     ('Mobi047ProcessSession256.java',session_path.read_bytes()),
                     ('Mobi047StartupTerminalHostTest256.java',fixture)]:
        target=generated/name;target.write_bytes(renamed(raw));sources.append(target)
    text=fixture.decode()
    def value(name):
        match=re.search(r'private static final String '+name+r'="((?:\\.|[^"\\])*)";',text)
        if match is None:raise ValueError('exact original raw vector absent')
        return json.loads('"'+match.group(1)+'"')
    original_control=value('ACTUAL_CONTROL');original_receipt=value('ACTUAL_RECEIPT')
    receipt_value=json.loads(original_receipt)
    if receipt_value.get('schema')!='hepta.mobi047.task-terminal.v1' or 'context_checkpoints' in receipt_value:
        raise ValueError('unaltered original256 native receipt required')
    receipt_value['schema']='hepta.mobi047.prefill512.checkpoint0.task-terminal.v1'
    receipt_value['context_checkpoints']=0
    synthetic_receipt=json.dumps(receipt_value,sort_keys=True,separators=(',',':'))+'\n'
    old_receipt_sha=hashlib.sha256(original_receipt.encode()).hexdigest()
    new_receipt_sha=hashlib.sha256(synthetic_receipt.encode()).hexdigest()
    synthetic_control=original_control.replace('hepta.mobi047.control.v1','hepta.mobi047.prefill512.checkpoint0.control.v1').replace(old_receipt_sha,new_receipt_sha)
    for name,value_text in [('ACTUAL_CONTROL',synthetic_control),('ACTUAL_RECEIPT',synthetic_receipt)]:
        match=re.search(r'private static final String '+name+r'="((?:\\.|[^"\\])*)";',text)
        text=text[:match.start()]+'private static final String '+name+'='+json.dumps(value_text,ensure_ascii=True)+';'+text[match.end():]
    def once(a,b):
        nonlocal text
        if text.count(a)!=1:raise ValueError('unique synthetic protocol fixture seam required: '+a)
        text=text.replace(a,b,1)
    once(hashlib.sha256(original_control.encode()).hexdigest(),hashlib.sha256(synthetic_control.encode()).hexdigest())
    once(old_receipt_sha,new_receipt_sha)
    once('m.put("bank",256);m.put("ubatch",256);','m.put("bank",256);m.put("batch",512);m.put("ubatch",512);m.put("context_checkpoints",0);')
    once('duplicate.trace.data.size()==620','duplicate.trace.data.size()=='+str(2*len(synthetic_control.encode())))
    once('tail.trace.data.size()==311','tail.trace.data.size()=='+str(len(synthetic_control.encode())+1))
    once(r'\"actual_native_bytes_replayed\":true',r'\"actual_native_bytes_replayed\":false')
    text=text.replace('ACTUAL_CONTROL','SYNTHETIC_CONTROL').replace('ACTUAL_RECEIPT','SYNTHETIC_RECEIPT')
    text=text.replace('Actual captured failure bytes, actual IPC class, explicitly synthetic Process/IO.',
                      'Synthetic512 protocol vectors; original captured256 bytes run separately with exact original parser.')
    text=text.replace('unaltered actual control bytes','exact synthetic512 control bytes').replace('unaltered actual native terminal bytes','exact synthetic512 native-format terminal bytes')
    text=text.replace('actual evidence remains a failed startup','synthetic512 evidence remains a failed startup')
    current=generated/'Mobi047StartupTerminalHostTest.java';current.write_text(text);sources.insert(0,current)
    report['historical_startup_provenance']={'fixture':ref(fixture_path),'original256_contract_sha256':hashlib.sha256(old).hexdigest(),
        'original256_parser_whole_inverse':True,'original_captured_control_sha256':hashlib.sha256(original_control.encode()).hexdigest(),
        'original_captured_receipt_sha256':old_receipt_sha,'historical_raw_vectors_unchanged':True,
        'historical_process_io_synthetic':True,'current512_raw_vectors_synthetic':True,'current_context_checkpoints':0,
        'current512_control_sha256':hashlib.sha256(synthetic_control.encode()).hexdigest(),
        'current512_receipt_sha256':new_receipt_sha,'generated_sources':[ref(p) for p in sources]}
    inputs=[*proof.source_inputs(source),fixture_path]
    return sources,inputs


def main():
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','output','java-home','json-jar'):p.add_argument('--'+key,type=Path,required=True)
    a=p.parse_args();source=a.source.resolve(strict=True);out=a.output.resolve();out.mkdir(parents=True,exist_ok=False)
    report={'schema':'hepta.mobi047.startup-terminal-host.v1','all_pass':False,'phone_operations':0,
            'android_runtime':False,'native_process_launched':False,'native_inference':False,
            'strict_release8':True,'actual_ipc_class_compiled_and_executed':False,'records':[]}
    try:
        helper=source/'tests/mobi047/run_adapter_host.py'
        if ref(helper)['sha256']!='36770542b86c96d957290d1b52058d16e445f330897f46ad1582ee2fde5446dc':
            raise ValueError('exact original adapter compiler fixture required')
        if ref(a.json_jar)['sha256']!='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
            raise ValueError('fixed original org.json dependency required')
        spec=importlib.util.spec_from_file_location('startup_original_mobi_adapter_fixture',helper)
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        sources,inputs=module.prepare(source,out)
        profile_sources,profile_inputs=prepare_profiles(source,out,report)
        sources+=profile_sources;inputs+=profile_inputs
        if len(set(sources))!=len(sources):raise ValueError('duplicate compiler source')
        before=[ref(x) for x in sorted(set(sources+inputs+[helper,Path(__file__).resolve(),a.json_jar.resolve()]))]
        report['source_inputs']=before
        classes=out/'classes';classes.mkdir()
        classpath=str(classes)+':'+str(a.json_jar.resolve())
        commands=[('compile',[str(a.java_home/'bin/javac'),'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',str(a.json_jar),'-d',str(classes),*map(str,sources)]),
                  ('startup-terminal',[str(a.java_home/'bin/java'),'-ea','-cp',classpath,'org.trillionnium.hepta.local.Mobi047StartupTerminalHostTest']),
                  ('historical256-startup-terminal',[str(a.java_home/'bin/java'),'-ea','-cp',classpath,'org.trillionnium.hepta.local.Mobi047StartupTerminalHostTest256']),
                  ('original-adapter-lifecycle',[str(a.java_home/'bin/java'),'-ea','-cp',classpath,'org.trillionnium.hepta.local.Mobi047AdapterHostTest',str(out/'data'),str(out/'ADAPTER-CASES.json')])]
        for name,argv in commands:
            start=time.monotonic();r=subprocess.run(argv,cwd=source,capture_output=True,timeout=90)
            so,se=out/(name+'.stdout'),out/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
            report['records'].append({'name':name,'argv':argv,'returncode':r.returncode,'elapsed_seconds':time.monotonic()-start,'stdout':ref(so),'stderr':ref(se)})
            if r.returncode:raise RuntimeError(name+' failed: '+r.stderr.decode(errors='replace')[-7000:])
        tests=json.loads((out/'startup-terminal.stdout').read_text())
        if tests.get('passed') is not True or tests.get('cases')!=16 or tests.get('assertions')!=86 or tests.get('phone_operations')!=0 or tests.get('startup_failure_remains_failure') is not True:
            raise ValueError('all captured startup/refusal cases required')
        adapter=json.loads((out/'ADAPTER-CASES.json').read_text())
        if adapter.get('all_pass') is not True or len(adapter.get('cases',[]))!=12 or adapter.get('assertions')!=44 or not all(x.get('passed') is True for x in adapter['cases']):
            raise ValueError('all unchanged original adapter cases required')
        historical=json.loads((out/'historical256-startup-terminal.stdout').read_text())
        expected={'passed':True,'cases':16,'assertions':86,'phone_operations':0,
                  'actual_native_bytes_replayed':True,'process_io_synthetic':True,'startup_failure_remains_failure':True}
        if historical!=expected or tests!=dict(expected,actual_native_bytes_replayed=False):
            raise ValueError('historical actual256 and current synthetic512 must remain distinct')
        report['historical256_startup_cases']=historical
        report['startup_cases']=tests;report['original_adapter_cases']=adapter
        report['original_adapter_receipt']=ref(out/'ADAPTER-CASES.json')
        report['source_files_unchanged']=all(ref(Path(x['path']))==x for x in before)
        report['actual_ipc_class_compiled_and_executed']=True
        report['all_pass']=report['source_files_unchanged']
    except Exception as error:report['error']=type(error).__name__+': '+str(error)
    path=out/'RESULT.json';path.write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps({'all_pass':report['all_pass'],'result':ref(path),'error':report.get('error')}))
    return 0 if report['all_pass'] else 1


if __name__=='__main__':raise SystemExit(main())
