#!/usr/bin/env python3
"""Actual full old/new Notes retirement closure, only Android IO is synthetic."""
from pathlib import Path
import argparse, hashlib, json, os, subprocess, sys, time
sys.dont_write_bytecode=True
HERE=Path(__file__).resolve().parent
JSON_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
RUNNER_SHA='d51548e283912d87e5b9cfc36a8db0dc71947cf9d81969c1bbbd16489503c7a1'
OLD='b444a879142a807a66757f3d0d658097dad0038a059558fb69a215e25bb109e8'
NEW='650a4f8a7fcf9f44c1aaf6439228185305687dbd5c5ecd47eee6652a4378fd0a'
def need(ok,message):
    if not ok:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def ref(path):
    path=Path(path).resolve(strict=True);raw=path.read_bytes()
    return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def write(path,raw):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
    return ref(path)
def encoded(value):return (json.dumps(value,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def main():
    p=argparse.ArgumentParser()
    for key in ('source','output','java-home','json-jar'):p.add_argument('--'+key,type=Path,required=True)
    a=p.parse_args();s=a.source.resolve(strict=True);out=a.output.absolute();jdk=a.java_home.resolve(strict=True);jar=a.json_jar.resolve(strict=True)
    need(s not in out.parents and out!=s,'output must be outside source');out.mkdir(mode=0o700,parents=True,exist_ok=False)
    original_runner=s/'tests/notes-token-retirement/run_host.py'
    adapter=s/'src/org/trillionnium/hepta/background/PublicPersonalNotesRetirementAdapter.java'
    production_names=('PublicPersonalNotesRetirementAdapter','PublicPersonalNotesRetirement','PublicPersonalNotesCustody',
                      'PublicPersonalNotesReader','PublicOwnGroupPhysicalFence','PublicOwnGroupTaskFence')
    production=[s/'src/org/trillionnium/hepta/background'/(name+'.java') for name in production_names]
    tracked=[*production,original_runner,HERE/'run_host.py',HERE/'NotesPhysicalConcurrencyHostTest.java',HERE/'adapter-change.json',jar,jdk/'bin/javac',jdk/'bin/java',jdk/'lib/ct.sym']
    before=[ref(x) for x in tracked]
    report=dict(schema='hepta.notes-physical-retirement-concurrency-host-gate.v1',all_pass=False,
                phone_operations=0,phone_parallel_use_qualified=False,android_io_synthetic=True,
                original_assertions_changed=False,original_deadlines_changed=False,stages=[],inputs_before=before)
    env=dict(os.environ)
    for key in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):env.pop(key,None)
    env.update(JAVA_HOME=str(jdk),PATH=str(jdk/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    def run(name,argv):
        argv=list(map(str,argv));start=time.monotonic()
        with (out/(name+'.stdout')).open('xb') as stdout,(out/(name+'.stderr')).open('xb') as stderr:
            proc=subprocess.run(argv,cwd=s,env=env,stdout=stdout,stderr=stderr,timeout=180)
        report['stages'].append(dict(name=name,argv=argv,exit_code=proc.returncode,elapsed_seconds=time.monotonic()-start,
                                    stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
        print(json.dumps(dict(stage=name,exit_code=proc.returncode)),flush=True)
        need(proc.returncode==0,name+' failed')
    try:
        need(ref(jar)['sha256']==JSON_SHA and ref(original_runner)['sha256']==RUNNER_SHA,'fixed original test/JSON closure required')
        raw=adapter.read_bytes();need(sha(raw)==NEW,'exact candidate adapter required')
        changes=json.loads((HERE/'adapter-change.json').read_bytes())
        need(changes['schema']=='hepta.notes-physical-adapter-exact-inverse.v1' and
             changes['before_sha256']==OLD and changes['after_sha256']==NEW and len(changes['seams'])==4,'closed adapter inverse required')
        restored=raw.decode()
        for change in reversed(changes['seams']):
            need(set(change)=={'before','after'} and restored.count(change['after'])==1,'exact unique production replacement required')
            restored=restored.replace(change['after'],change['before'],1)
        need(sha(restored.encode())==OLD,'full original adapter inverse differs')
        baseline=out/'baseline-source/org/trillionnium/hepta/background/PublicPersonalNotesRetirementAdapter.java'
        report['original_adapter']=write(baseline,restored.encode())
        # This executes the six unchanged canonical stages and produces their
        # complete production classes plus the existing explicit IO ports.
        run('original-retirement-gate',[sys.executable,'-B',original_runner,'--source',s,'--output',out/'original-gate',
             '--java-home',jdk,'--json-jar',jar])
        original=json.loads((out/'original-gate/RESULT.json').read_bytes())
        need(original['all_pass'] is True and original['inputs_unchanged'] is True and len(original['stages'])==6,'complete original retirement regression required')
        report['original_gate']=ref(out/'original-gate/RESULT.json')
        classes=out/'focused-classes';classes.mkdir();base_classes=out/'baseline-classes';base_classes.mkdir()
        no_sources=out/'empty-sourcepath';no_sources.mkdir()
        port_source=out/'original-gate/android-io-ports/org/trillionnium/hepta/background/PublicOwnGroupPhysicalReader.java'
        # Generated original inert port only: redirect facts to this test's
        # explicit display fixture. The actual production adapter is untouched.
        port_raw=port_source.read_text()
        need(port_raw.count('NotesTokenRetirementHostTest.facts()')==1,'actual original display IO port required')
        port=out/'focused-ports/org/trillionnium/hepta/background/PublicOwnGroupPhysicalReader.java'
        report['original_display_port']=ref(port_source)
        report['focused_display_port']=write(port,port_raw.replace('NotesTokenRetirementHostTest.facts()',
            'NotesPhysicalConcurrencyHostTest.facts()',1).encode())
        common=[jdk/'bin/javac','--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-proc:none','-sourcepath',no_sources]
        parent=out/'original-gate/classes';cp=os.pathsep.join(map(str,(parent,jar)))
        run('compile-focused',[*common,'-cp',cp,'-d',classes,HERE/'NotesPhysicalConcurrencyHostTest.java',port])
        run('compile-original-adapter',[*common,'-cp',os.pathsep.join(map(str,(classes,parent,jar))),'-d',base_classes,baseline])
        for variant,prefix in (('baseline',(base_classes,classes,parent,jar)),('candidate',(classes,parent,jar))):
            name=variant+'-cases';run(name,[jdk/'bin/java','-ea','-cp',os.pathsep.join(map(str,prefix)),
                 'org.trillionnium.hepta.background.NotesPhysicalConcurrencyHostTest',variant])
            result=json.loads((out/(name+'.stdout')).read_text().splitlines()[-1])
            need(result.get('all_pass') is True and result['variant']==variant and result['cases']==20 and
                 result['phone_operations']==0 and result['phone_parallel_use_qualified'] is False,'actual old/new focused boundary report required')
            report[variant]=result
        need(report['baseline']['case_names']==report['candidate']['case_names'],'same old/new scenarios required')
        report['all_pass']=True
    except BaseException as error:report['error']=dict(type=type(error).__name__,message=str(error))
    finally:
        report['inputs_after']=[ref(x) for x in tracked];report['inputs_unchanged']=report['inputs_after']==before
        report['all_pass']=report['all_pass'] and report['inputs_unchanged']
        result_ref=write(out/'RESULT.json',encoded(report))
    print(json.dumps(dict(all_pass=report['all_pass'],error=report.get('error'),result=result_ref)),flush=True)
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
