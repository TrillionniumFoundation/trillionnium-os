#!/usr/bin/env python3
"""Compile only three test harnesses against the actual complete final633 JAR."""
import argparse,hashlib,json,os,re,subprocess,sys,time,zipfile
from pathlib import Path
sys.dont_write_bytecode=True
HERE=Path(__file__).resolve().parent
TESTS=('ProductResultsStageHost','GeneralAppSettingsBlockedHost','FullJarBusinessContractsHost')
PREFIX='org/trillionnium/hepta/local/'

def need(value,message):
    if not value:raise ValueError(message)
def pin(path):
    raw=Path(path).read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def load(path):return json.loads(Path(path).read_bytes())
def dump(path,value):
    with Path(path).open('x',encoding='utf-8')as f:json.dump(value,f,ensure_ascii=False,sort_keys=True,indent=2);f.write('\n')

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--candidate-root',type=Path,required=True)
    p.add_argument('--config',type=Path,required=True)
    p.add_argument('--build-result',type=Path,required=True)
    p.add_argument('--out',type=Path,required=True)
    args=p.parse_args();root=args.candidate_root.resolve(strict=True);cfg_path=args.config.resolve(strict=True)
    build_path=args.build_result.resolve(strict=True);out=args.out.absolute()
    need(not out.exists()and root not in out.parents and out not in root.parents,'fresh output outside production source required')
    out.mkdir(parents=True,mode=0o700)
    report={'schema':'hepta.final633.business-full-jar-qualification.v1','passed':False,'version_code':633,
            'production_overlay':False,'production_stubs':False,'production_source_compiled_by_tests':False,
            'phone_operations':0,'model_executions':0,'network_calls':0,'android_runtime_io_executed':False,
            'business_success_claimed':False,'prior_qualification_reused_as_new':False,'commands':[]}
    inputs={}
    try:
        capsule=load(HERE/'MANIFEST.json')
        need(capsule.get('schema')=='hepta.final633.business-host-capsule.v1','harness capsule schema')
        for name,expected in capsule['files'].items():
            need(not Path(name).is_absolute() and '..'not in Path(name).parts,'harness relative path')
            need(pin(HERE/name)==expected,'harness pin changed: '+name)
        lock_path=root/'EXTERNAL-INPUTS.json';manifest_path=root/'PUBLIC-SOURCE-MANIFEST.json'
        lock=load(lock_path);manifest=load(manifest_path);cfg=load(cfg_path);built=load(build_path)
        need(lock['version_code']==manifest['version_code']==built['version_code']==633
             and lock['source_manifest']==pin(manifest_path),'actual final633 source identity required')
        need(built['schema']=='hepta.successor-initial-build.v1'and built['passed']is True
             and built['production_classes_built']is True and built['application_dex_built']is True
             and built['source_scope']['source_verified']is True
             and built['source_scope']['source_count']==manifest['source_count']
             and built['source_scope']['java_source_count']==manifest['java_source_count'],
             'complete final successor build required; no earlier partial JAR')
        jar=(build_path.parent/'compiled-app.jar').resolve(strict=True)
        need(pin(jar)==built['compiled_app'],'actual complete JAR differs from new build result')
        before=load(build_path.parent/'BUILD-INPUTS.json')
        need(pin(build_path.parent/'BUILD-INPUTS.json')==built['build_inputs'],'build input record pin')
        for path in (manifest_path,lock_path,cfg_path):
            need(before.get(str(path))==pin(path),'build did not bind current input: '+str(path))
        outputs=load(build_path.parent/'BUILD-OUTPUT-PINS.json')
        need(pin(build_path.parent/'BUILD-OUTPUT-PINS.json')==built['output_pins']
             and outputs['compiled_app']==pin(jar)and outputs['version_code']==633,'actual output pins differ')
        for name in ('java','javac'):
            need(pin(cfg['tools'][name])==lock['tools'][name],'JDK identity changed: '+name)
        for name in lock['compiler_order']:
            need(pin(cfg['compiler_dependencies'][name])==lock['compiler_dependencies'][name],
                 'complete compiler dependency pin differs: '+name)
        with zipfile.ZipFile(jar)as z:
            names=z.namelist();need(len(names)==len(set(names)),'duplicate production archive member')
            need(not any(PREFIX+name+'.class'in names for name in TESTS),'production JAR contains a harness shadow')
        sources=[HERE/'java'/PREFIX/(name+'.java')for name in TESTS]
        need(all(path.is_file()for path in sources),'closed three-test-source set')
        classes=out/'test-classes';classes.mkdir();empty=out/'empty-source';empty.mkdir()
        deps=[Path(cfg['compiler_dependencies'][name]).resolve(strict=True)for name in lock['compiler_order']]
        classpath=os.pathsep.join(map(str,[jar]+deps))
        inputs={str(path):pin(path)for path in [jar,build_path,manifest_path,lock_path,cfg_path,HERE/'MANIFEST.json',*sources,*deps,Path(cfg['tools']['java']),Path(cfg['tools']['javac'])]}
        dump(out/'TEST-INPUTS.json',inputs)
        report.update(production_jar={'path':str(jar),**pin(jar)},build_result={'path':str(build_path),**pin(build_path)},
                      source_manifest={'path':str(manifest_path),**pin(manifest_path)},test_inputs=pin(out/'TEST-INPUTS.json'))
        env=dict(os.environ)
        for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS','LD_PRELOAD','LD_LIBRARY_PATH','PYTHONPATH'):env.pop(key,None)
        env.update(LANG='C.UTF-8',LC_ALL='C.UTF-8',TZ='UTC')
        def run(name,argv):
            dump(out/(name+'.ARGV.json'),argv);began=time.monotonic()
            result=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,env=env,timeout=120,check=False)
            for suffix,raw in (('stdout',result.stdout),('stderr',result.stderr)):(out/(name+'.'+suffix)).write_bytes(raw)
            report['commands'].append({'name':name,'exit_code':result.returncode,'seconds':time.monotonic()-began,
                'argv':pin(out/(name+'.ARGV.json')),'stdout':pin(out/(name+'.stdout')),'stderr':pin(out/(name+'.stderr'))})
            need(result.returncode==0,name+' failed; original stderr is preserved')
        run('javac',[cfg['tools']['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath',str(empty),
                     '-encoding','UTF-8','-classpath',classpath,'-d',str(classes),*map(str,sources)])
        generated=sorted(path.relative_to(classes).as_posix()for path in classes.rglob('*')if path.is_file())
        pattern=re.compile(re.escape(PREFIX)+'(?:'+'|'.join(TESTS)+r')(?:\$[^/]+)?\.class')
        need(generated and all(pattern.fullmatch(name)for name in generated),'javac must produce authored test classes only')
        dump(out/'TEST-CLASSES.json',{name:pin(classes/name)for name in generated})
        run('java',[cfg['tools']['java'],'-cp',str(classes)+os.pathsep+classpath,
                    'org.trillionnium.hepta.local.FullJarBusinessContractsHost',str(jar),str(out/'CASES.json')])
        cases=load(out/'CASES.json')
        need(cases['passed']is True and cases['all_production_classes_from_final_jar']is True
             and cases['phone_operations']==0 and cases['model_executions']==0
             and cases['production_overlay']is False and cases['production_stubs']is False,'full-JAR case proof missing')
        counts={name:cases[name]['cases']for name in ('product_results_stage','settings_blocked','moto_v3_literal_contract')}
        need(all(type(v)is int and v>0 for v in counts.values())and sum(counts.values())==cases['case_count'],
             'case count must be derived from the actual fresh suite outputs')
        need(all(Path(location).resolve()==jar for location in cases['production_code_sources'].values()),'foreign production CodeSource')
        need(all(pin(path)==value for path,value in inputs.items()),'an input changed during qualification')
        report.update(passed=True,case_count=cases['case_count'],suite_case_counts=counts,cases=pin(out/'CASES.json'),
            production_code_sources=cases['production_code_sources'],all_production_classes_from_final_jar=True,
            test_class_count=len(generated),test_classes=pin(out/'TEST-CLASSES.json'),
            android_producer_dispatch_executed=False,producer_completion_expression_executed=False)
    except Exception as error:report['error']=type(error).__name__+': '+str(error)
    dump(out/'RESULT.json',report)
    print(json.dumps({'passed':report['passed'],'result':str(out/'RESULT.json'),'case_count':report.get('case_count'),
                      'suite_case_counts':report.get('suite_case_counts'),'error':report.get('error')},ensure_ascii=False))
    return 0 if report['passed']else 1

if __name__=='__main__':raise SystemExit(main())
