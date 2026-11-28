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
        sources.append(source/'tests/mobi047-startup-terminal/Mobi047StartupTerminalHostTest.java')
        if len(set(sources))!=len(sources):raise ValueError('duplicate compiler source')
        before=[ref(x) for x in sorted(set(sources+inputs+[helper,Path(__file__).resolve(),a.json_jar.resolve()]))]
        report['source_inputs']=before
        classes=out/'classes';classes.mkdir()
        classpath=str(classes)+':'+str(a.json_jar.resolve())
        commands=[('compile',[str(a.java_home/'bin/javac'),'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',str(a.json_jar),'-d',str(classes),*map(str,sources)]),
                  ('startup-terminal',[str(a.java_home/'bin/java'),'-ea','-cp',classpath,'org.trillionnium.hepta.local.Mobi047StartupTerminalHostTest']),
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
