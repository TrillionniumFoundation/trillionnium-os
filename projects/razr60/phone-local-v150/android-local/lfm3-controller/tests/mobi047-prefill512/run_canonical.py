#!/usr/bin/env python3
"""Current512 versus exact original256 protocol boundaries; host-only synthetic IO."""
import argparse,hashlib,importlib.util,json,re,shutil,subprocess,sys,time
from pathlib import Path

def ref(path):
    raw=path.read_bytes()
    return {'path':str(path),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def load(path,name):
    spec=importlib.util.spec_from_file_location(name,path)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);return module
def main():
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','output','java-home','json-jar'):p.add_argument('--'+key,type=Path,required=True)
    a=p.parse_args();root=a.source.resolve(strict=True);out=a.output.resolve()
    if out.exists() or root==out or root in out.parents:raise ValueError('new external output required')
    out.mkdir(parents=True,mode=0o700)
    report={'schema':'hepta.mobi047.prefill512.canonical-host.v1','passed':False,
        'phone_operations':0,'model_or_accelerator_execution':False,'strict_release8':True,
        'throughput_improvement_measured':False,'new_accelerator_memory_measured':False,'records':[]}
    def run(name,argv):
        started=time.monotonic();cp=subprocess.run(list(map(str,argv)),cwd=root,capture_output=True,timeout=90)
        so,se=out/(name+'.stdout'),out/(name+'.stderr');so.write_bytes(cp.stdout);se.write_bytes(cp.stderr)
        report['records'].append({'name':name,'argv':list(map(str,argv)),'returncode':cp.returncode,
            'elapsed_seconds':time.monotonic()-started,'stdout':ref(so),'stderr':ref(se)})
        if cp.returncode:raise RuntimeError(name+': '+cp.stderr.decode('utf-8','replace')[-5000:])
        return cp.stdout
    try:
        helper=root/'tools/mobi047_prefill512_source.py'
        proof=load(helper,'canonical512_exact_original_source')
        production=['native/runtime-candidates/mobi047/controller-runtime.cpp',
            'native/runtime-candidates/mobi047/worker-protocol.h','native/runtime-candidates/mobi047/mobi-worker.cpp',
            'src/org/trillionnium/hepta/local/Mobi047Contract.java','src/org/trillionnium/hepta/local/Mobi047Pins.java']
        old={}
        for rel in production:old[rel]=proof.predecessor((root/rel).read_bytes(),rel)
        report['whole_five_source_inverse_equal']=True
        fixture=root/'tests/mobi047/run_adapter_host.py'
        if ref(fixture)['sha256']!='36770542b86c96d957290d1b52058d16e445f330897f46ad1582ee2fde5446dc':
            raise ValueError('original adapter compiler fixture required')
        jar=a.json_jar.resolve(strict=True)
        if ref(jar)['sha256']!='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
            raise ValueError('original JSON dependency required')
        prepare=load(fixture,'canonical512_original_platform_ports')
        java=out/'java';java.mkdir();sources,inputs=prepare.prepare(root,java)
        previous=old[production[3]].decode();renamed=previous.replace('Mobi047Contract','Mobi047Contract256')
        if renamed.replace('Mobi047Contract256','Mobi047Contract')!=previous:
            raise ValueError('whole original contract namespace inverse differs')
        oldfile=java/'Mobi047Contract256.java';oldfile.write_text(renamed)
        sources += [root/'tests/Mobi047ContractHostTest.java',root/'tests/mobi047/Mobi047ProcessHostAssertions.java',
            root/'tests/mobi047-prefill512/Mobi047Prefill512CrossProfileTest.java',oldfile]
        if len(sources)!=len(set(sources)):raise ValueError('duplicate current compiler input')
        native=root/'native/runtime-candidates/mobi047'
        original=native/'test-worker-protocol.cpp'
        if ref(original)['sha256']!='d695d30d9867a6cc7edee66de3a910a19dab1b95c92bb69e4682e90f6c4b412f':
            raise ValueError('unchanged original62 protocol cases required')
        text=original.read_text();marker='    std::cout<<"PASS "<<checks'
        if text.count(marker)!=1:raise ValueError('unique protocol reporting seam required')
        text=text.replace(marker,'    auto legacy=run;legacy["schema"]="hepta.mobi047.control.v1";rejected([&]{parse_control(legacy.dump());});\n'+marker,1)
        unit=out/'worker-protocol512.cpp';unit.write_text(text)
        paths=set(sources+inputs+[helper,*proof.source_inputs(root),fixture,jar,Path(__file__).resolve(),
            original,unit]+[root/rel for rel in production]+[native/rel for rel in
            ('controller-runtime.h','controller-contract.h','vendor/nlohmann/json.hpp','vendor/nlohmann/json_fwd.hpp')])
        before=[ref(path) for path in sorted(paths)];report['source_inputs']=before
        classes=java/'classes';classes.mkdir()
        run('compile-cross-profile',[a.java_home/'bin/javac','--release','8','-encoding','UTF-8','-Xlint:all','-Werror',
            '-cp',jar,'-d',classes,*sources])
        output=run('cross-profile',[a.java_home/'bin/java','-ea','-cp',str(classes)+':'+str(jar),
            'Mobi047Prefill512CrossProfileTest']).decode()
        if output!='Mobi047Prefill512CrossProfileTest PASS 14 checks; synthetic=true; phone_operations=0\n':
            raise ValueError('all current/old protocol cases required')
        report['cross_profile_checks']=14
        run('compile-native-profile',[shutil.which('c++'),'-std=c++17','-O2','-Wall','-Wextra','-Werror','-pedantic',
            '-I'+str(native),'-isystem'+str(native/'vendor'),unit,'-o',out/'native-profile'])
        output=run('native-profile',[out/'native-profile']).decode()
        if not output.startswith('PASS 63 strict private IPC cases;'):
            raise ValueError('original62 and exact256-schema native refusal required')
        report['native_protocol_checks']=63
        report['original_native_protocol_cases_preserved']=62
        report['new_native_original256_rejection_cases']=1
        report['source_files_unchanged']=before==[ref(path) for path in sorted(paths)]
        report['passed']=report['source_files_unchanged']
    except Exception as failure:report['error']=type(failure).__name__+': '+str(failure)
    target=out/'RESULT.json';target.write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps({'passed':report['passed'],'result':ref(target),'error':report.get('error')}))
    return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
