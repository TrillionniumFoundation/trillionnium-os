#!/usr/bin/python3
"""Original physical/raw and same-read fixtures against complete product JARs; no phone."""
import argparse,hashlib,importlib.util,json,os,subprocess,sys,time,traceback,zipfile
from pathlib import Path

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ('root','jar','out'):parser.add_argument('--'+name,type=Path,required=True)
    args=parser.parse_args();root,jar,out=args.root,args.jar,args.out
    assert sys.flags.isolated==1 and sys.dont_write_bytecode and not sys.flags.optimize
    assert root.is_absolute() and root.resolve()==root and jar.resolve()==jar
    assert out.is_absolute() and out.resolve()==out and out.parent==jar.parent and jar.parent.parent==root and not out.exists()
    lock=json.loads((root/'CLOSURE.json').read_bytes());producer=root/'build_candidate.py';data=producer.read_bytes()
    pin=lock['retained_files']['build_candidate.py']
    assert (len(data),hashlib.sha256(data).hexdigest())==(pin['bytes'],pin['sha256'])
    spec=importlib.util.spec_from_file_location('qualified_current_builder',producer);core=importlib.util.module_from_spec(spec);spec.loader.exec_module(core)
    raw,ref,checked,put,need,encoded=core.raw,core.ref,core.checked,core.put,core.need,core.encoded
    out.mkdir(mode=0o700);(out/'tmp').mkdir();started=time.monotonic()
    report={'schema':'hepta.product263.same-product-qualification.v1','passed':False,'steps':[],
        'phone_operations':0,'model_executions':0,'business_success':False,'target_execution':False}
    try:
        need(lock['schema']=='hepta.product263.closed-candidate.v1' and lock['version_code']==263,'fixed 263 closure required')
        source=root/'source/tests/launch256-current-history';sources=sorted(source.glob('*.java'))
        need([p.name for p in sources]==['CurrentHistorySnapshot256Regression.java','ProfileTransient255FixtureSupport.java',
            'ProfileTransient255PublicProbe.java','ProfileTransient255Regression.java'],'reviewed complete fixtures required')
        refs=[]
        for path in sources+[Path(__file__).resolve()]:
            pin=ref(path);need(pin['sha256']==lock['source_files'][path.relative_to(root/'source').as_posix()],'fixture source changed');refs.append(pin)
        qpath=root/'QUALIFICATION-INPUTS.json';checked(qpath,lock['retained_files']['QUALIFICATION-INPUTS.json']);refs.append(ref(qpath))
        qualification=json.loads(raw(qpath));samples=root/'qualification-inputs/raw'
        need(qualification['schema']=='hepta.product256.qualification-inputs.v1' and len(qualification['saved_raw'])==10,'complete before/after raw required')
        need({p.name for p in samples.iterdir()}=={r['name'] for r in qualification['saved_raw']},'saved raw membership differs')
        for row in qualification['saved_raw']:checked(samples/row['name'],row);refs.append(ref(samples/row['name']))
        deps=[root/name for name in lock['compiler_dependencies']]
        for path in deps:checked(path,lock['retained_files'][path.relative_to(root).as_posix()]);refs.append(ref(path))
        tools={}
        for name in ('javac','java'):
            pin=lock['external_tools'][name];tools[name]=Path(pin['path']);checked(tools[name],pin);refs.append(ref(tools[name]))
        baseline=root/'reference255/compiled-app.jar';checked(baseline,lock['retained_files']['reference255/compiled-app.jar'])
        refs.extend([ref(baseline),ref(jar)]);classes=out/'classes';classes.mkdir()
        ordered=sorted(deps,key=lambda p:(p.name!='json-20240303.jar',str(p)))
        env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp'))
        def run(label,argv):
            argv=list(map(str,argv));p=subprocess.run(argv,stdin=subprocess.DEVNULL,env=env,capture_output=True,timeout=180)
            stdout=put(out/(label+'.stdout'),p.stdout);stderr=put(out/(label+'.stderr'),p.stderr)
            report['steps'].append({'label':label,'argv':argv,'exit_code':p.returncode,'stdout':stdout,'stderr':stderr})
            need(p.returncode==0,'qualification failed: '+label)
        run('compile-fixtures',[tools['javac'],'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8',
            '-cp',os.pathsep.join(map(str,[jar]+ordered)),'-d',classes,*sources])
        fixture_names={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')};need(fixture_names,'compiled fixtures absent')
        for product in (baseline,jar):
            with zipfile.ZipFile(product) as z:need(not fixture_names.intersection(z.namelist()),'fixture shadows production class')
        prefix='org.trillionnium.hepta.background.';cp=os.pathsep.join(map(str,[classes,jar]+ordered))
        run('raw-public',[tools['java'],'-cp',cp,prefix+'ProfileTransient255PublicProbe','candidate',samples,out/'RAW-PUBLIC.json'])
        public=json.loads(raw(out/'RAW-PUBLIC.json'))
        need(public['passed'] is True and len(public['cases'])==2 and public['assertions']==14,'raw14 qualification differs')
        run('physical',[tools['java'],'-cp',cp,prefix+'ProfileTransient255Regression',samples,jar,jar,out/'PHYSICAL.json'])
        physical=json.loads(raw(out/'PHYSICAL.json'))
        need(physical['passed'] is True and physical['cases']==23 and physical['assertions']==101,'physical23/101 qualification differs')
        histories={}
        for mode,product in [('baseline',baseline),('candidate',jar)]:
            cp=os.pathsep.join(map(str,[classes,product]+ordered));path=out/('HISTORY-'+mode.upper()+'.json')
            run('history-'+mode,[tools['java'],'-cp',cp,prefix+'CurrentHistorySnapshot256Regression',samples,product,mode,path])
            history=json.loads(raw(path));need(history['passed'] is True and history['cases']==5 and len(history['read_counts'])==2,'same-read history fixture failed')
            expected=1 if mode=='candidate' else 2
            need(all(all(row[k]==expected for k in ('recents_reads','activity_reads','retained_foreign_reads')) for row in history['read_counts']),'complete projection count differs')
            need(history['deadline_extended'] is False and history['performance_wall_time_measured'] is False,'authored clock is not phone timing')
            histories[mode]={'result':ref(path),'cases':history['cases'],'assertions':history['assertions'],'read_counts':history['read_counts'],'results':history['results']}
        for pin in refs:need(ref(Path(pin['path']))==pin,'qualification input changed')
        report.update(passed=True,product=ref(jar),baseline_product=ref(baseline),inputs=refs,production_sources_compiled=0,
            production_shadowing=False,test_class_count=len(fixture_names),raw_public={'result':ref(out/'RAW-PUBLIC.json'),'cases':2,'assertions':14},
            physical={'result':ref(out/'PHYSICAL.json'),'cases':23,'assertions':101},current_history=histories,
            saved_raw_nearby_not_checker_instant=True,Binder_and_clock_are_HOST_constructed=True,
            full_android_binder_checker_executed=False,deadline_extended=False,performance_wall_time_measured=False)
    except BaseException as failure:report.update(error=type(failure).__name__+': '+str(failure),traceback=traceback.format_exc())
    report['elapsed_seconds']=time.monotonic()-started;result=put(out/'RESULT.json',encoded(report))
    print(json.dumps({'passed':report['passed'],'result':result,'error':report.get('error')}),flush=True)
    return 0 if report['passed'] else 70

if __name__=='__main__':raise SystemExit(main())
