#!/usr/bin/env python3
"""Run 16 exact ordinary-AX receipt boundary cases against complete production632."""
import argparse,hashlib,json,os,re,subprocess,time,zipfile
from pathlib import Path
HERE=Path(__file__).resolve().parent
NAMES=('MotoNoteHistoryHost','MotoReceiptCompatibilityHost')
PREFIX='org/trillionnium/hepta/local/'
def need(ok,message):
    if not ok:raise ValueError(message)
def pin(p):
    b=Path(p).read_bytes();return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def load(p):return json.loads(Path(p).read_bytes())
def dump(p,v):
    with Path(p).open('x',encoding='utf-8')as f:json.dump(v,f,ensure_ascii=False,sort_keys=True,indent=2);f.write('\n')
def main():
    p=argparse.ArgumentParser(description=__doc__)
    for n in ('candidate-root','config','build-result','out'):p.add_argument('--'+n,type=Path,required=True)
    a=p.parse_args();root=a.candidate_root.resolve(strict=True);out=a.out.absolute()
    need(not out.exists()and root not in out.parents and out not in root.parents,'fresh external output')
    out.mkdir(parents=True,mode=0o700)
    report=dict(schema='hepta632.moto-receipt-compat.full-jar-qualification.v1',passed=False,version_code=632,
        production_overlay=False,production_stubs=False,production_source_compiled_by_tests=False,
        phone_operations=0,model_executions=0,phone_business_claimed=False,commands=[])
    try:
        capsule=load(HERE/'MANIFEST.json');need(capsule['schema']=='hepta632.moto-receipt-host-capsule.v1','exact test capsule')
        for n,row in capsule['files'].items():
            need('/'not in n and n not in ('.','..')and pin(HERE/n)==row,'authored harness member changed')
        lock=load(root/'EXTERNAL-INPUTS.json');manifest=load(root/'PUBLIC-SOURCE-MANIFEST.json');cfg=load(a.config);built=load(a.build_result)
        need(manifest['version_code']==lock['version_code']==built['version_code']==632,'complete632 identity')
        need(lock['source_manifest']==pin(root/'PUBLIC-SOURCE-MANIFEST.json')and lock['source_manifest']['sha256']=='938e831d9fdf2b02aa955e6f25e804e491d7bbb640b7ba0a062917bee0a127bc','frozen reviewed632 source')
        need(built['passed']is True and built['production_classes_built']is True and built['application_dex_built']is True
             and built['source_scope']['source_verified']is True,'whole successful production build required')
        jar=a.build_result.resolve(strict=True).parent/'compiled-app.jar';need(pin(jar)==built['compiled_app'],'complete built JAR pin')
        outputs=load(jar.parent/'BUILD-OUTPUT-PINS.json');need(pin(jar.parent/'BUILD-OUTPUT-PINS.json')==built['output_pins']and outputs['compiled_app']==pin(jar)and outputs['source_manifest']==lock['source_manifest'],'build output binding')
        inputs=load(jar.parent/'BUILD-INPUTS.json');need(pin(jar.parent/'BUILD-INPUTS.json')==built['build_inputs'],'build input binding')
        for path in (root/'PUBLIC-SOURCE-MANIFEST.json',root/'EXTERNAL-INPUTS.json',a.config.resolve(strict=True)):
            need(inputs.get(str(path))==pin(path),'current source and config were actually built')
        need(pin(HERE/'MotoNoteHistoryHost.java')==pin(root/'tests/moto-note-history/MotoNoteHistoryHost.java'),'original46 fixture with actual parent field is shared exactly')
        for n in ('java','javac'):need(pin(cfg['tools'][n])==lock['tools'][n],'pinned JDK')
        for n in lock['compiler_order']:need(pin(cfg['compiler_dependencies'][n])==lock['compiler_dependencies'][n],'pinned compiler dependency')
        with zipfile.ZipFile(jar)as z:
            need(len(z.namelist())==len(set(z.namelist()))and not any(PREFIX+n+'.class'in z.namelist()for n in NAMES),'no harness shadow in production')
        classes=out/'test-classes';classes.mkdir();empty=out/'empty-source';empty.mkdir()
        sources=[HERE/(n+'.java')for n in NAMES]
        deps=[Path(cfg['compiler_dependencies'][n])for n in lock['compiler_order']]
        classpath=os.pathsep.join(map(str,[jar]+deps))
        refs=[jar,a.build_result.resolve(strict=True),root/'PUBLIC-SOURCE-MANIFEST.json',root/'EXTERNAL-INPUTS.json',a.config.resolve(strict=True),HERE/'MANIFEST.json',*sources,*deps,Path(cfg['tools']['java']),Path(cfg['tools']['javac'])]
        pins={str(path):pin(path)for path in refs};dump(out/'INPUTS.json',pins)
        report.update(production_jar=dict(path=str(jar),**pin(jar)),build_result=dict(path=str(a.build_result.resolve(strict=True)),**pin(a.build_result)),source_manifest=dict(path=str(root/'PUBLIC-SOURCE-MANIFEST.json'),**lock['source_manifest']),harnesses={p.name:pin(p)for p in sources},test_inputs=pin(out/'INPUTS.json'))
        env=dict(os.environ)
        for n in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS','LD_PRELOAD','LD_LIBRARY_PATH','PYTHONPATH'):env.pop(n,None)
        def run(name,argv):
            dump(out/(name+'.ARGV.json'),argv);start=time.monotonic()
            v=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=120,env=env)
            for label,raw in (('stdout',v.stdout),('stderr',v.stderr)):(out/(name+'.'+label)).write_bytes(raw)
            report['commands'].append(dict(name=name,exit_code=v.returncode,seconds=time.monotonic()-start,argv=pin(out/(name+'.ARGV.json')),stdout=pin(out/(name+'.stdout')),stderr=pin(out/(name+'.stderr'))))
            need(v.returncode==0,name+' failed; retained actual stderr')
        run('javac',[cfg['tools']['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath',str(empty),'-encoding','UTF-8','-cp',classpath,'-d',str(classes),*map(str,sources)])
        names=[p.relative_to(classes).as_posix()for p in classes.rglob('*.class')]
        pattern=re.compile(re.escape(PREFIX)+'(?:'+'|'.join(NAMES)+r')(?:\$[^/]+)?\.class')
        need(names and all(pattern.fullmatch(n)for n in names),'only authored test classes were compiled')
        run('java',[cfg['tools']['java'],'-cp',str(classes)+os.pathsep+classpath,PREFIX.replace('/','.')+'MotoReceiptCompatibilityHost',str(jar),str(out/'CASES.json')])
        cases=load(out/'CASES.json')
        need(cases['passed']is True and cases['case_count']==16 and len(cases['cases'])==16 and all(r['passed']is True for r in cases['cases']),'all16 explicit boundaries')
        need(cases['checks']==cases['case_checks']+cases['global_checks']and cases['global_checks']==5,'complete check accounting')
        need(cases['all_production_classes_from_complete_jar']is True and cases['phone_operations']==0 and cases['model_executions']==0,'HOST scope only')
        need(all(Path(p).resolve()==jar for p in cases['production_code_sources'].values()),'production CodeSource exact JAR')
        need(all(pin(path)==row for path,row in pins.items()),'qualification input changed')
        report.update(passed=True,case_count=16,checks=cases['checks'],case_checks=cases['case_checks'],global_checks=5,cases=pin(out/'CASES.json'),production_code_sources=cases['production_code_sources'])
    except Exception as e:report['error']=type(e).__name__+': '+str(e)
    dump(out/'RESULT.json',report);print(json.dumps(dict(passed=report['passed'],result=str(out/'RESULT.json'),case_count=report.get('case_count'),error=report.get('error'))))
    return 0 if report['passed']else 1
if __name__=='__main__':raise SystemExit(main())
