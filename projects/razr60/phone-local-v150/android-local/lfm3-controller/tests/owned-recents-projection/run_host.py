#!/usr/bin/env python3
"""Compile current owned-recents producers with the real foreground-concurrency closure.
No device access. Actual dumps are immutable; Binder/PM/global/clock are host ports.
"""
import argparse, hashlib, json, os, subprocess, sys, time
from pathlib import Path
BASE = Path('/home/alex/hepta-razr-gemma4-visual086-20261129-model-r3/repo')
PARENT = Path('/home/alex/hepta-razr-gemma4-visual086-20261129-model-r3/canonical-final-r1/checks/foreground-concurrency/RESULT.json')
PARENT_SHA = '29f5d827a36d4ade867838fe8d4f0ba62dcf0955bc7784302eb00ddac6f052c5'
JSON_SHA = '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
CHANGED = {'PublicOwnGroupPhysicalFence.java','PublicProfileRecentHistory.java','ProfileOwnedTask.java','ProfilePermissionTransient.java'}
def need(value, message):
    if not value: raise RuntimeError(message)
def ref(path):
    path=Path(path);b=path.read_bytes()
    return dict(path=str(path.resolve()),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def read_ref(value):
    p=Path(value['path']);b=p.read_bytes()
    need(len(b)==value['bytes'] and hashlib.sha256(b).hexdigest()==value['sha256'],'full source ref differs: '+str(p))
    return b
def inventory(path):
    return [dict(path=str(p.relative_to(path)),bytes=p.stat().st_size,sha256=ref(p)['sha256']) for p in sorted(path.rglob('*.class'))]
def parse_output(raw):
    text=raw.decode('utf-8')
    try:return json.loads(text)
    except ValueError:
        for line in reversed(text.splitlines()):
            if line.startswith('{'):
                try:return json.loads(line)
                except ValueError:pass
        return None
def main():
    ap=argparse.ArgumentParser()
    ap.add_argument('--source',type=Path,required=True);ap.add_argument('--output',type=Path,required=True)
    ap.add_argument('--base-gate',type=Path,default=PARENT)
    a=ap.parse_args();s=a.source.resolve();out=a.output.resolve()
    out.mkdir(parents=True,exist_ok=False);own=Path(__file__).resolve().parent
    result=dict(schema='hepta.owned-recents-projection-gate.v1',all_pass=False,phone_operations=0,
        android_runtime=False,cleanup_executed=False,binder_global_pm_clock_ports_synthetic=True,
        actual_raw_is_not_a_historical_first_failure_reconstruction=True,stages=[])
    before={}
    try:
        parent_ref=ref(a.base_gate)
        parent=json.loads(read_ref(parent_ref));result['parent']=parent_ref
        need(parent.get('schema')=='hepta.foreground-concurrency-host.v1' and parent.get('all_pass') is True
            and parent.get('source_inputs_unchanged') is True and parent.get('phone_operations')==0
            and parent.get('strict_release8') is True,'original foreground parent not complete')
        stages=parent['stages'];need(stages[0]['name']=='compile' and all(t['exit_code']==0 for t in stages),'original parent stages')
        recipe=stages[0]['argv'];need(recipe[1:4]==['--release','8','-encoding'] and '-Werror' in recipe,'original strict compiler')
        inputs=parent['source_inputs']
        for r in inputs.values():read_ref(r)
        before.update(inputs);jar=Path(recipe[recipe.index('-cp')+1]);need(ref(jar)['sha256']==JSON_SHA,'exact json jar')
        before[str(jar)]=ref(jar)
        classes=out/'classes';classes.mkdir()
        java_files=[Path(x) for x in recipe if x.endswith('.java')]
        need(len(java_files)>=98 and all(str(p) in inputs for p in java_files),'complete original Java inputs')
        cross_root=any(str(p).startswith(str(BASE)+'/src/') for p in java_files) and s!=BASE
        splices=json.loads((own/'SOURCE-SPLICES.json').read_text())
        need(splices['schema']=='hepta.owned-recents-source-splices.v1','source qualification schema')
        mapping={}
        for p in java_files:
            if p.is_relative_to(BASE):
                new=s/p.relative_to(BASE)
                if str(p)==str(new):mapping[str(p)]=new;continue
                raw=new.read_text();old=p.read_text()
                if p.name in CHANGED:
                    for edit in reversed(splices['changes']):
                        if edit['file']==p.name:
                            need(raw.count(edit['new'])==1,'whole inverse splice not unique: '+p.name)
                            raw=raw.replace(edit['new'],edit['old'])
                    need(raw==old,'complete current producer does not invert to parent: '+p.name)
                else:need(new.read_bytes()==p.read_bytes(),'unqualified parent source changed: '+str(new))
                mapping[str(p)]=new
            elif p.is_relative_to(s):
                mapping[str(p)]=p
            else:
                # Exact generated Android/IO ports from this complete parent only.
                need(p.is_relative_to(Path(stages[0]['argv'][stages[0]['argv'].index('-d')+1]).parent),
                    'compile input outside current source or exact parent output')
                mapping[str(p)]=p
        if cross_root:need(parent_ref['sha256']==PARENT_SHA,'cross-root recipe must be fixed actual086 original')
        test=own/'OwnedRecentsProjectionHostTest.java'
        visibility=own/'OwnedRecentsVisibilityHostTest.java'
        fixture=own/'fixture';manifest=json.loads((fixture/'MANIFEST.json').read_text())
        for item in manifest['files']:
            path=fixture/item['name'];need(ref(path)['bytes']==item['bytes'] and ref(path)['sha256']==item['sha256'],'actual fixture bytes changed')
            before[str(path)]=ref(path)
        for p in mapping.values():before[str(p)]=ref(p)
        for p in (Path(__file__).resolve(),test,visibility,own/'SOURCE-SPLICES.json',fixture/'MANIFEST.json'):before[str(p)]=ref(p)
        argv=list(recipe[:recipe.index('-d')+1])+[str(classes)]+[str(mapping[str(p)]) for p in java_files]+[str(test),str(visibility)]
        # The historical compiler recipe is the closure only; every changed class above is current.
        commands=[('compile',argv)]
        old_classes=recipe[recipe.index('-d')+1]
        for stage in stages[1:]:
            cmd=[x.replace(old_classes,str(classes)) for x in stage['argv']]
            if stage['name']=='custody':cmd[-1]=str(out/'actual-producer-samples')
            commands.append((stage['name'],cmd))
        java=Path(recipe[0]).with_name('java')
        commands.append(('owned-projection',[str(java),'-cp',str(classes)+os.pathsep+str(jar),
            'org.trillionnium.hepta.background.OwnedRecentsProjectionHostTest',str(fixture)]))
        commands.append(('owned-visibility',[str(java),'-cp',str(classes)+os.pathsep+str(jar),
            'org.trillionnium.hepta.background.OwnedRecentsVisibilityHostTest',str(fixture)]))
        result['source_inputs_before']=before
        for name,cmd in commands:
            started=time.monotonic();run=subprocess.run(cmd,capture_output=True,timeout=120)
            stdout=out/(name+'.stdout');stderr=out/(name+'.stderr')
            stdout.write_bytes(run.stdout);stderr.write_bytes(run.stderr)
            row=dict(name=name,argv=cmd,exit_code=run.returncode,elapsed_seconds=time.monotonic()-started,
                stdout=ref(stdout),stderr=ref(stderr))
            parsed=parse_output(run.stdout)
            if parsed is not None:
                child=out/(name+'.json');child.write_text(json.dumps(parsed,ensure_ascii=False,indent=2)+'\n')
                row['result']=ref(child);result[name]=parsed
            result['stages'].append(row)
            if run.returncode:break
        after={p:ref(p) for p in before};result['source_inputs_after']=after
        result['inputs_unchanged']=before==after;result['compiled_classes']=inventory(classes)
        result['all_pass']=len(result['stages'])==len(commands) and all(t['exit_code']==0 for t in result['stages']) and result['inputs_unchanged']
        need(not result['all_pass'] or result['owned-projection']['all_pass'] is True,'actual host cases failed')
    except BaseException as e:
        result['error']=type(e).__name__+': '+str(e)
        if before:
            result['source_inputs_before']=before
            result['source_inputs_after']={p:ref(p) for p in before}
            result['inputs_unchanged']=before==result['source_inputs_after']
    p=out/'RESULT.json';p.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps(dict(result=ref(p),all_pass=result['all_pass'],error=result.get('error'),
        stages=[dict(name=x['name'],exit_code=x['exit_code']) for x in result['stages']],
        cases=result.get('owned-projection',{}).get('case_count'),
        failed=result.get('owned-projection',{}).get('failed_cases'))))
    return 0 if result['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
