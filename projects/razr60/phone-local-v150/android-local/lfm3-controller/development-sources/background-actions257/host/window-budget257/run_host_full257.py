#!/usr/bin/python3
"""Actual production-class host regression plus compiled Graph C control flow.
The candidate source is compiled unchanged into a separate complete product JAR.
Android capture is not executed; budget, settling and proof methods are executed.
"""
import difflib,hashlib,json,os,re,subprocess,sys,time,traceback,zipfile
from pathlib import Path
ROOT=Path('/home/qq/hepta-71b9-window257-tests')
PRODUCT=Path('/home/qq/hepta-2817368e-production256-r3')
JDK=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9')
PREFIX='org/trillionnium/hepta/local/GeneralAppObservation'
def need(value,message):
    if not value:raise AssertionError(message)
def pin(path):
    data=path.read_bytes();return {'path':str(path),'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
def belongs(name):return name==PREFIX+'.class' or name.startswith(PREFIX+'$')
def bytecode_method(text,name):
    lines=text.splitlines();start=next(i for i,line in enumerate(lines) if re.match(r'^  \S',line) and name+'(' in line)
    end=next((i for i in range(start+1,len(lines)) if re.match(r'^  \S',lines[i])),len(lines))
    return '\n'.join(lines[start:end])
def instructions(text):
    out=[]
    for line in text.splitlines():
        m=re.match(r'^\s*(\d+):\s+([a-z0-9_]+)\s*(.*)$',line)
        if m:out.append((int(m[1]),m[2],m[3]))
    need(out,'no bytecode instructions');return out
def dominators(rows):
    keys=[r[0] for r in rows];following=dict(zip(keys,keys[1:]));succ={}
    for at,op,arg in rows:
        need(op not in ('tableswitch','lookupswitch','jsr','ret'),'unsupported control flow '+op)
        if op.startswith('if'):succ[at]=[int(arg.split()[0]),following[at]]
        elif op in ('goto','goto_w'):succ[at]=[int(arg.split()[0])]
        elif op.endswith('return') or op=='athrow':succ[at]=[]
        else:succ[at]=[following[at]] if at in following else []
    reachable=set();pending=[keys[0]]
    while pending:
        at=pending.pop()
        if at not in reachable:reachable.add(at);pending.extend(succ[at])
    pred={at:set() for at in reachable}
    for at in reachable:
        for target in succ[at]:
            if target in reachable:pred[target].add(at)
    dom={at:({at} if at==keys[0] else set(reachable)) for at in reachable};changed=True
    while changed:
        changed=False
        for at in reachable-{keys[0]}:
            value={at}|set.intersection(*(dom[p] for p in pred[at]))
            if value!=dom[at]:dom[at]=value;changed=True
    return dom
def source_method(text,signature):
    start=text.index(signature);i=text.index('{',start);depth=0;quote=None;line=False;block=False
    while i<len(text):
        c=text[i];nxt=text[i+1:i+2]
        if line:
            if c=='\n':line=False
        elif block:
            if c=='*' and nxt=='/':block=False;i+=1
        elif quote:
            if c=='\\':i+=1
            elif c==quote:quote=None
        elif c=='/' and nxt=='/':line=True;i+=1
        elif c=='/' and nxt=='*':block=True;i+=1
        elif c in ('"',"'"):quote=c
        elif c=='{':depth+=1
        elif c=='}':
            depth-=1
            if depth==0:return text[start:i+1]
        i+=1
    raise AssertionError('unterminated source method')
def main():
    need(sys.flags.isolated and sys.dont_write_bytecode,'python -I -B required')
    original=json.loads((ROOT/'INPUTS.json').read_text())
    need(os.readlink('/proc/self/ns/net')!=original['parent_network_namespace'],'network namespace not isolated')
    for expected in original['files']:need(pin(Path(expected['path']))==expected,'staged file changed')
    out=ROOT/'run-r1';out.mkdir(mode=0o700);start=time.monotonic()
    report={'schema':'hepta.window-budget257.host-review.v1','passed':False,'steps':[],
        'phone_operations':0,'model_runs':0,'input_effects':0,'actual_capture_once_executed':False,
        'android_accessibility_or_binder_executed':False,'production_algorithm_copies':False,
        'network_namespace_isolated':True,'production_paths_read_only':True,
        'surrounding_production_classes_retained_from_baseline':True}
    try:
        baseline=PRODUCT/'build-r1/compiled-app.jar';oldsource=PRODUCT/'source/src/org/trillionnium/hepta/local/GeneralAppObservation.java'
        source=ROOT/'source/GeneralAppObservation.java';fixture=ROOT/'tests/WindowReadBudget257HostTest.java'
        deps=sorted((PRODUCT/'compiler-dependencies').glob('*.jar'),key=lambda p:(p.name!='json-20240303.jar',p.name))
        need(len(deps)==8,'expected 8 compiler dependencies')
        full=Path('/home/qq/hepta-71b9-production257-r1/build-r1/compiled-app.jar')
        fullsource=Path('/home/qq/hepta-71b9-production257-r1/source/src/org/trillionnium/hepta/local/GeneralAppObservation.java')
        need(source.read_bytes()==fullsource.read_bytes(),'full 257 source differs from reviewed source')
        fixed=[pin(p) for p in [baseline,oldsource,source,fixture,Path(__file__).resolve(),full,fullsource]+deps+[JDK/'bin/java',JDK/'bin/javac',JDK/'bin/javap',JDK/'lib/modules']]
        env={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8','LC_ALL':'C.UTF-8','TMPDIR':str(out)}
        def run(label,args):
            args=list(map(str,args));r=subprocess.run(args,capture_output=True,stdin=subprocess.DEVNULL,timeout=180,env=env,cwd=ROOT)
            stdout=out/(label+'.stdout');stderr=out/(label+'.stderr');stdout.write_bytes(r.stdout);stderr.write_bytes(r.stderr)
            report['steps'].append({'label':label,'argv':args,'exit_code':r.returncode,'stdout':pin(stdout),'stderr':pin(stderr)})
            need(r.returncode==0,label+' failed: '+r.stderr.decode(errors='replace')[-2500:]);return r.stdout.decode()
        classes=out/'candidate-classes';classes.mkdir()
        run('compile-full-production-class',[JDK/'bin/javac','-J-XX:-UsePerfData','--release','8','-proc:none','-implicit:none','-sourcepath','',
            '-encoding','UTF-8','-cp',os.pathsep.join(map(str,[baseline]+deps)),'-d',classes,source])
        built={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
        need(built and all(belongs(n) for n in built),'unexpected compiled production family')
        candidate=out/'candidate-app.jar'
        with zipfile.ZipFile(baseline) as zin,zipfile.ZipFile(candidate,'x',zipfile.ZIP_DEFLATED) as zout:
            names=zin.namelist();need(len(names)==len(set(names)),'duplicate baseline entries')
            for name in names:
                if not belongs(name):zout.writestr(name,zin.read(name))
            for name,data in sorted(built.items()):zout.writestr(name,data)
        with zipfile.ZipFile(baseline) as a,zipfile.ZipFile(candidate) as b:
            unrelated={n for n in a.namelist() if not belongs(n)}
            need(unrelated=={n for n in b.namelist() if not belongs(n)},'unrelated production membership changed')
            need(all(a.read(n)==b.read(n) for n in unrelated),'unrelated production bytes changed')
        overlay=candidate
        candidate=full
        with zipfile.ZipFile(candidate) as fulljar:
            need(set(built)=={n for n in fulljar.namelist() if belongs(n)},'full 257 class family differs')
            family_equal=all(fulljar.read(n)==b for n,b in built.items())
        fc=out/'fixture-classes';fc.mkdir()
        run('compile-fixture',[JDK/'bin/javac','-J-XX:-UsePerfData','--release','8','-proc:none','-implicit:none','-sourcepath','',
            '-encoding','UTF-8','-cp',os.pathsep.join(map(str,[candidate]+deps)),'-d',fc,fixture])
        tests={p.relative_to(fc).as_posix() for p in fc.rglob('*.class')};modes={};javaps={}
        for mode,jar in [('baseline',baseline),('candidate',candidate)]:
            with zipfile.ZipFile(jar) as z:need(not tests.intersection(z.namelist()),'fixture shadows production')
            target=out/(mode.upper()+'.json')
            run('run-'+mode,[JDK/'bin/java','-XX:-UsePerfData','-cp',os.pathsep.join(map(str,[fc,jar]+deps)),
                'org.trillionnium.hepta.local.WindowReadBudget257HostTest',mode,jar,target])
            value=json.loads(target.read_text());need(value['passed'] and value['case_count']==16,'unexpected fixture result')
            modes[mode]={'result':pin(target),'cases':value['case_count'],'assertions':value['assertions']}
            javaps[mode]=run('javap-'+mode,[JDK/'bin/javap','-p','-c','-classpath',jar,'org.trillionnium.hepta.local.GeneralAppObservation'])
        static=[]
        for mode in ('baseline','candidate'):
            block=bytecode_method(javaps[mode],'captureOnce');rows=instructions(block);dom=dominators(rows)
            graphs=[at for at,op,arg in rows if op=='invokestatic' and 'GeneralAppObservation$Graph.read:' in arg]
            windows=[at for at,op,arg in rows if op=='invokevirtual' and 'GeneralAppResource.window:' in arg]
            budgets=[at for at,op,arg in rows if op=='invokestatic' and 'finalWindowReadDeadline:' in arg]
            freshness=[at for at,op,arg in rows if op=='invokevirtual' and 'WindowOwnership.requireMatches:' in arg]
            constructors=[at for at,op,arg in rows if op=='new' and re.search(r'// class '+re.escape(PREFIX)+r'$',arg)]
            need(len(graphs)==3 and len(windows)==2 and len(freshness)==1 and len(constructors)==1,'capture invocation census')
            need(len(budgets)==(2 if mode=='candidate' else 1),'proof budget invocation count')
            ctor=constructors[0];third=graphs[2];fresh=freshness[0]
            need(windows[1]<third<fresh<ctor,'proof/Graph C/freshness/publication order')
            compare=[at for at,op,arg in rows if op=='invokestatic' and 'freshNeed:' in arg and third<at<fresh]
            need(len(compare)==1 and '_GRAPH_CHANGED_AFTER_PROOF' in block,'post-proof graph equality gate')
            expected=mode=='candidate'
            need((third in dom[ctor])==expected,'Graph C normal-path dominance')
            need((fresh in dom[ctor])==expected,'proof freshness normal-path dominance')
            need((compare[0] in dom[ctor])==expected,'graph equality normal-path dominance')
            static.append({'mode':mode,'graph_read_calls':len(graphs),'window_proof_calls':len(windows),'budget_helper_calls':len(budgets),
                'graph_c_dominates_observation_constructor':third in dom[ctor],
                'graph_c_equality_dominates_constructor':compare[0] in dom[ctor],
                'fresh_proof_check_dominates_constructor':fresh in dom[ctor],
                'graph_c_offset':third,'last_proof_offset':windows[1],'fresh_proof_offset':fresh,'observation_constructor_offset':ctor,
                'exception_edges_analyzed':False,'scope':'compiled normal-return control flow, not Android execution'})
        new=source.read_text();old=oldsource.read_text();sig='private static GeneralAppObservation capture(GeneralAppSession.Run run,boolean modelInput,'
        need(source_method(new,sig)==source_method(old,sig),'outer capture interval changed')
        need('start+(image?25000:16000)' in source_method(new,sig),'16s/25s capture bounds absent')
        sig='static Graph read(GeneralAppSession.Run run,long deadline)'
        need(source_method(new,sig)==source_method(old,sig),'complete graph read changed')
        delta=''.join(difflib.unified_diff(old.splitlines(True),new.splitlines(True),fromfile=str(oldsource),tofile=str(source)))
        (out/'production-source.diff').write_text(delta)
        need(all(pin(Path(r['path']))==r for r in fixed),'input changed during qualification')
        report.update(passed=True,inputs=fixed,modes=modes,compiled_graph_c_control_flow=static,
            outer_capture_16s_25s_unchanged=True,complete_graph_reader_unchanged=True,production_source_count_compiled=1,
            production_family_class_count=len(built),baseline_product=pin(baseline),candidate_product=pin(candidate),
            independently_compiled_overlay=pin(overlay),full257_family_matches_independent_compile=family_equal,
            final_candidate_is_full257_build=True,
            source_diff=pin(out/'production-source.diff'),fixture_class_count=len(tests),fixture_production_shadowing=False,
            actual_methods_executed=['finalWindowReadDeadline','actionPreparationDeadline','backPreparationDeadline','settleObservation','WindowOwnership.requireMatches'])
    except BaseException as error:report.update(error=repr(error),traceback=traceback.format_exc())
    report['elapsed_seconds']=time.monotonic()-start
    result=out/'RESULT.json';result.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'passed':report['passed'],'result':pin(result),'error':report.get('error')},ensure_ascii=False),flush=True)
    return 0 if report['passed'] else 70
if __name__=='__main__':raise SystemExit(main())
