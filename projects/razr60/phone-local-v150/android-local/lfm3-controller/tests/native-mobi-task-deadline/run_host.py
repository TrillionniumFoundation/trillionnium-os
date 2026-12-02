#!/usr/bin/env python3
"""Original full adapter + original12 lifecycle, deterministic late-budget regression, no Phone."""
import argparse,hashlib,importlib.util,json,os,pathlib,subprocess,time
P=pathlib.Path
ORIGINAL_RUNNER_SHA='36770542b86c96d957290d1b52058d16e445f330897f46ad1582ee2fde5446dc'
OLD_ADAPTER_SHA='039320ee2b7276b2416019d09fd5637637385b75facf5fef4429e621ec394bf7'
CLOCK='''package android.os;
public final class SystemClock {public static long elapsedRealtime(){return System.nanoTime()/1000000L;}public static long elapsedRealtimeNanos(){return System.nanoTime();}}
'''
CONTROLLED='''package android.os;
/** Explicit host-only elapsed clock. Original monotonic nano clock remains real. */
public final class SystemClock {
 private static volatile long elapsed=-1;
 public static void set(long now){if(now<0)throw new IllegalArgumentException("negative host clock");elapsed=now;}
 public static void reset(){elapsed=-1;}
 public static long elapsedRealtime(){long now=elapsed;return now<0?System.nanoTime()/1000000L:now;}
 public static long elapsedRealtimeNanos(){return System.nanoTime();}
}
'''
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
    b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def need(v,m):
    if not v:raise ValueError(m)
def dump(p,v):p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
def main():
    q=argparse.ArgumentParser();q.add_argument('--source',required=True,type=P);q.add_argument('--output',required=True,type=P)
    q.add_argument('--java-home',required=True,type=P);q.add_argument('--json-jar',required=True,type=P);q.add_argument('--original-adapter',type=P);a=q.parse_args()
    source=a.source.resolve();out=a.output.resolve();need(not out.is_relative_to(source),'external output')
    out.mkdir(parents=True,exist_ok=False)
    result=dict(schema='hepta.mobi047.task-deadline-regression.v1',all_pass=False,phone_operations=0,native_model_executed=False,
                native_process_launched=False,actual_native_RUN_sent=False,actual080_third_cause_proven=False,commands=[])
    inputs=[]
    try:
        helper=source/'tests/mobi047/run_adapter_host.py';need(sha(helper.read_bytes())==ORIGINAL_RUNNER_SHA,'original full generator unchanged')
        proof=source/'tests/native-mobi-task-deadline/source-splices.json'
        need(sha(proof.read_bytes())=='13a5380f4c32f019bf37590eec8b1cb416781bf13dd5b87e685841a131fbc8b3','fixed complete deadline derivation')
        if a.original_adapter is None:
            derivation=json.loads(proof.read_bytes())
            actual=(source/'src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java').read_bytes()
            need(sha(actual)==derivation['after']['sha256'] and len(actual)==derivation['after']['bytes'],'actual entire new Adapter')
            original=actual.decode()
            for span in reversed(derivation['splices']):
                need(original.count(span['after'])==1,'exact historical full inverse')
                original=original.replace(span['after'],span['before'],1)
            need(sha(original.encode())==OLD_ADAPTER_SHA,'reconstructed entire original Adapter')
            a.original_adapter=out/'original-qualified/Mobi047InferenceAdapter.java'
            a.original_adapter.parent.mkdir()
            a.original_adapter.write_text(original)
        need(sha(a.original_adapter.read_bytes())==OLD_ADAPTER_SHA,'actual immutable080 adapter bytes')
        need(sha(a.json_jar.read_bytes())=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed','fixed JSON')
        spec=importlib.util.spec_from_file_location('original_mobi_adapter_fixture',helper);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
        sources,dependencies=m.prepare(source,out)
        original_extraction=out/'EXTRACTION.json'
        (out/'ORIGINAL-EXTRACTION.json').write_bytes(original_extraction.read_bytes())
        clock=out/'fixture/android/os/SystemClock.java';need(clock.read_text()==CLOCK,'one exact original clock port')
        clock.write_text(CONTROLLED)
        driver=source/'tests/native-mobi-task-deadline/MobiDeadlineHostTest.java';sources.append(driver)
        before_source=out/'historical-original/Mobi047InferenceAdapter.java';before_source.parent.mkdir();before_source.write_bytes(a.original_adapter.read_bytes())
        current=source/'src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java'
        need(sources.count(current)==1,'actual entire current adapter compile')
        old_sources=[before_source if p==current else p for p in sources]
        java=a.java_home/'bin/java';javac=a.java_home/'bin/javac'
        paths=sorted(set(sources+dependencies+[a.json_jar,a.original_adapter,before_source,proof,P(__file__).resolve(),javac,java,original_extraction,out/'ORIGINAL-EXTRACTION.json']))
        inputs=[ref(p) for p in paths];result['inputs_before']=inputs
        dump(out/'DEADLINE-EXTRACTION.json',dict(original_extraction=ref(out/'ORIGINAL-EXTRACTION.json'),
            clock_before_sha256=sha(CLOCK.encode()),clock_after=ref(clock),only_port_change='controlled elapsedRealtime; elapsedRealtimeNanos and System.nanoTime remain original',
            actual_adapter=current.as_posix(),historical_adapter=ref(before_source),adapter_production_source_is_not_extracted=True))
        current_classes=out/'classes';current_classes.mkdir();old_classes=out/'historical-classes';old_classes.mkdir()
        flags=['--release','8','-encoding','UTF-8','-proc:none','-Xlint:all','-Werror','-cp',str(a.json_jar)]
        env=dict(os.environ)
        for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(k,None)
        commands=[
          ('compile-current',[str(javac),*flags,'-d',str(current_classes),*map(str,sources)]),
          ('original-lifecycle',[str(java),'-cp',str(current_classes)+':'+str(a.json_jar),'org.trillionnium.hepta.local.Mobi047AdapterHostTest',str(out/'lifecycle-data'),str(out/'LIFECYCLE-CASES.json')]),
          ('deadline-current',[str(java),'-cp',str(current_classes)+':'+str(a.json_jar),'org.trillionnium.hepta.local.MobiDeadlineHostTest',str(out/'deadline-data'),str(out/'DEADLINE-CASES.json'),'current']),
          ('compile-historical',[str(javac),*flags,'-d',str(old_classes),*map(str,old_sources)]),
          ('original-race-reproduced',[str(java),'-cp',str(old_classes)+':'+str(a.json_jar),'org.trillionnium.hepta.local.MobiDeadlineHostTest',str(out/'historical-data'),str(out/'HISTORICAL-CASE.json'),'old'])]
        for name,argv in commands:
            started=time.monotonic();r=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,env=env,timeout=90,check=False)
            so=out/(name+'.stdout');se=out/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
            result['commands'].append(dict(name=name,argv=argv,exit_code=r.returncode,seconds=time.monotonic()-started,stdout=ref(so),stderr=ref(se)))
            need(r.returncode==0,'actual '+name+' failed: '+r.stderr.decode(errors='replace')[-2500:])
        cases=[]
        for name,expected in [('LIFECYCLE-CASES.json',12),('DEADLINE-CASES.json',11),('HISTORICAL-CASE.json',1)]:
            v=json.loads((out/name).read_bytes());need(v['all_pass'] is True and len(v['cases'])==expected,'actual cases '+name)
            cases.append(dict(file=ref(out/name),case_count=len(v['cases']),assertions=v['assertions']))
        need([ref(p) for p in paths]==inputs,'all inputs unchanged')
        result.update(all_pass=True,inputs_after=inputs,inputs_unchanged=True,case_results=cases,total_cases=sum(c['case_count'] for c in cases),
                      total_assertions=sum(c['assertions'] for c in cases),actual_current_adapter=ref(current),
                      actual_historical_adapter=ref(before_source),actual_original_lifecycle_tests_unchanged=ref(source/'tests/mobi047/Mobi047AdapterHostTest.java'),
                      execution_scope='full current Adapter and original lifecycle fixture; other qualification sources are recorded separately',
                      all_generated_class_files=[ref(p) for d in (current_classes,old_classes) for p in sorted(d.rglob('*.class'))])
    except Exception as e:result['error']=type(e).__name__+': '+str(e)
    dump(out/'RESULT.json',result)
    print(json.dumps({k:v for k,v in result.items() if k not in ('inputs_before','inputs_after','all_generated_class_files','commands')},ensure_ascii=False))
    return 0 if result['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
