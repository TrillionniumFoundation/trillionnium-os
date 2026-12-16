#!/usr/bin/python3
"""Compile four exact candidate classes into a separate 257-derived test JAR.
Run actual methods; do not execute Android operations or change a product tree.
Optional --full-product validates and reruns against root's complete 258 JAR.
"""
import argparse, hashlib, json, os, re, subprocess, sys, time, traceback, zipfile
from pathlib import Path

PRODUCT=Path('/home/qq/hepta-71b9-production257-r1')
TOOLCHAIN=Path('/home/qq/hepta-d930-retained218-r1/toolchain')
JDK=TOOLCHAIN/'jdk-17.0.21+9'
FAMILIES=('org/trillionnium/hepta/background/ProfileOwnedTask','org/trillionnium/hepta/background/BackgroundDisplayBroker',
          'org/trillionnium/hepta/local/GeneralAppResource','org/trillionnium/hepta/local/GeneralAppObservation')
FIXTURES=('org.trillionnium.hepta.background.GeneralWindowLifetime258HostTest','org.trillionnium.hepta.local.BackAttemptBudget258HostTest')
def need(value,message):
    if not value:raise AssertionError(message)
def pin(path):
    data=path.read_bytes();return {'path':str(path),'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
def family(name):return any(name==f+'.class' or name.startswith(f+'$') for f in FAMILIES)
def method(text,signature):
    start=text.index(signature);i=text.index('{',start);depth=0;quote=None;line=False;block=False
    while i<len(text):
        c=text[i];n=text[i+1:i+2]
        if line:
            if c=='\n':line=False
        elif block:
            if c=='*' and n=='/':block=False;i+=1
        elif quote:
            if c=='\\':i+=1
            elif c==quote:quote=None
        elif c=='/' and n=='/':line=True;i+=1
        elif c=='/' and n=='*':block=True;i+=1
        elif c in ('"',"'"):quote=c
        elif c=='{':depth+=1
        elif c=='}':
            depth-=1
            if depth==0:return text[start:i+1]
        i+=1
    raise AssertionError('unterminated method '+signature)
def bytecode_method(text,name):
    lines=text.splitlines();start=next(i for i,l in enumerate(lines) if re.match(r'^  \S',l) and name+'(' in l)
    end=next((i for i in range(start+1,len(lines)) if re.match(r'^  \S',lines[i])),len(lines))
    return '\n'.join(lines[start:end])
def instructions(text):
    out=[]
    for line in text.splitlines():
        m=re.match(r'^\s*(\d+):\s+([a-z0-9_]+)\s*(.*)$',line)
        if m:out.append((int(m[1]),m[2],m[3]))
    need(out,'empty bytecode');return out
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
def source_checks(root,pins):
    texts={r['name']:(root/'candidate'/r['name']).read_text() for r in pins['files']}
    old={r['name']:(PRODUCT/r['product_relative_path'].replace('src/','source/src/',1)).read_text() for r in pins['files']}
    checks=[]
    unchanged={
      'ProfileOwnedTask.java':['public synchronized WindowOwnership window(', 'private BackgroundOwnedSingleTask.Task observeTree(boolean visible)',
          'private BackgroundOwnedSingleTask.Task observeTreeSample(boolean visible,ProfilePermissionTransient.ReadChanged pinned)',
          'private void requireRootIdentity(', 'private void requireLeaf(BackgroundOwnedSingleTask.Task current,ProfileTaskPolicy.Snapshot global,'],
      'BackgroundDisplayBroker.java':['private boolean backGeneralApp(', 'private void requireGeneralBackPrepared(', 'private void guard(',
          'private void requireUnlocked(', 'private byte[] response('],
      'GeneralAppResource.java':['static long preparedBackDeadline(', 'void requireReady()', 'private JSONObject sendBack('],
      'GeneralAppObservation.java':['private static GeneralAppObservation capture(GeneralAppSession.Run run,boolean modelInput,',
          'private static GeneralAppObservation captureOnce(', 'private JSONObject dispatchSystemBack(']}
    for name,sigs in unchanged.items():
        for sig in sigs:
            need(method(texts[name],sig)==method(old[name],sig),'protected method changed '+name+' '+sig);checks.append({'file':name,'signature':sig,'byte_identical_source':True})
    capture=method(texts['GeneralAppObservation.java'],'private static GeneralAppObservation capture(GeneralAppSession.Run run,boolean modelInput,')
    need('start+(image?25000:16000)' in capture,'capture original 16s/25s bound missing')
    new=method(texts['ProfileOwnedTask.java'],'public synchronized WindowOwnership windowForGeneralObservation(')
    need(new.count('observeTree(true)')==1 and new.count('platform.guard()')==2 and 'long at=platform.now();' in new
         and 'at,Math.min(config.expiresElapsedMs,at+10000)' in new,'new producer read/timestamp/lifetime differs')
    need('config.generalAppLease' in new and 'config.publicOwnGroupScope!=null' in new and 'publicHistory!=null' in new,'new producer scope missing')
    need('windowForGeneralObservation' not in old['BackgroundDisplayBroker.java']
         and texts['BackgroundDisplayBroker.java'].count('windowForGeneralObservation(')==1,'producer not confined to one lifecycle branch')
    return checks
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--inside',action='store_true');ap.add_argument('--output',type=Path,required=True)
    ap.add_argument('--full-product',type=Path);args=ap.parse_args();root=Path(__file__).resolve().parent;out=args.output
    need(out.is_absolute() and out.parent==root and not out.exists(),'new direct test output directory required')
    if not args.inside:
        env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',HEPTA_BACK258_PARENT_NETNS=os.readlink('/proc/self/ns/net'))
        command=['/usr/bin/bwrap','--die-with-parent','--unshare-net','--ro-bind','/','/','--tmpfs','/home/qq','--tmpfs','/tmp',
                 '--dir',str(TOOLCHAIN.parent),'--ro-bind',str(TOOLCHAIN),str(TOOLCHAIN),'--ro-bind',str(PRODUCT),str(PRODUCT),
                 '--bind',str(root),str(root),'--dev','/dev','--proc','/proc','--chdir',str(root)]
        if args.full_product:
            full=args.full_product.resolve();need(full.name=='compiled-app.jar' and full.parent.name.startswith('build-'),'complete product JAR required')
            fullroot=full.parent.parent;need(fullroot!=PRODUCT and fullroot!=root,'separate complete product root required')
            command+=['--ro-bind',str(fullroot),str(fullroot)]
        command+=['--','/usr/bin/python3','-I','-B',str(Path(__file__).resolve()),'--inside','--output',str(out)]
        if args.full_product:command+=['--full-product',str(args.full_product)]
        return subprocess.call(command,env=env)
    need(sys.flags.isolated and sys.dont_write_bytecode,'isolated Python required')
    parent=os.environ.get('HEPTA_BACK258_PARENT_NETNS','');need(parent.startswith('net:[') and parent!=os.readlink('/proc/self/ns/net'),'network isolation required')
    out.mkdir(mode=0o700);(out/'tmp').mkdir();start=time.monotonic()
    report={'schema':'hepta.back-budget258.actual-production-qualification.v1','passed':False,'steps':[],
            'phone_operations':0,'model_runs':0,'input_effects':0,'actual_android_binder_executed':False,'actual_rpc_executed':False,
            'network_namespace_isolated':True,'product_mounts_read_only':True,'optional_retry_patch_included':False}
    try:
        sources=json.loads((root/'SOURCE-PINS.json').read_text());fixed=[pin(root/'SOURCE-PINS.json'),pin(Path(__file__).resolve())]
        for row in sources['files']:
            original=PRODUCT/'source'/row['product_relative_path'];candidate=root/'candidate'/row['name']
            need({k:v for k,v in pin(original).items() if k!='path'}==row['baseline'],'baseline source differs '+row['name'])
            need({k:v for k,v in pin(candidate).items() if k!='path'}==row['candidate'],'candidate source differs '+row['name'])
            fixed.extend([pin(original),pin(candidate)])
        protected=source_checks(root,sources)
        baseline=PRODUCT/'build-r1/compiled-app.jar';need(pin(baseline)['sha256']=='d389c9a220de73c98ca7d0d6b9edb6fb27bbb601ec425fad35b3731dff263bfc','257 JAR changed')
        deps=sorted((PRODUCT/'compiler-dependencies').glob('*.jar'),key=lambda p:(p.name!='json-20240303.jar',p.name));need(len(deps)==8,'expected complete eight compiler deps')
        fixtures=[root/'tests'/name.rsplit('.',1)[-1] for name in FIXTURES];fixtures=[p.with_suffix('.java') for p in fixtures]
        fixed+=[pin(baseline)]+[pin(p) for p in deps+fixtures]+[pin(JDK/'bin/java'),pin(JDK/'bin/javac'),pin(JDK/'bin/javap'),pin(JDK/'lib/modules')]
        env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp'))
        def run(label,argv):
            argv=list(map(str,argv));r=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=180,env=env,cwd=root)
            stdout=out/(label+'.stdout');stderr=out/(label+'.stderr');stdout.write_bytes(r.stdout);stderr.write_bytes(r.stderr)
            report['steps'].append({'label':label,'argv':argv,'exit_code':r.returncode,'stdout':pin(stdout),'stderr':pin(stderr)})
            need(r.returncode==0,label+' failed: '+r.stderr.decode(errors='replace')[-2500:]);return r.stdout.decode()
        classes=out/'candidate-classes';classes.mkdir()
        run('compile-four-actual-production-classes',[JDK/'bin/javac','-J-XX:-UsePerfData','--release','8','-proc:none','-implicit:none','-sourcepath','',
            '-encoding','UTF-8','-cp',os.pathsep.join(map(str,[baseline]+deps)),'-d',classes]+[root/'candidate'/r['name'] for r in sources['files']])
        built={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')};need(built and all(family(n) for n in built),'unexpected production class family')
        overlay=out/'candidate-app.jar'
        with zipfile.ZipFile(baseline) as z,zipfile.ZipFile(overlay,'x',zipfile.ZIP_DEFLATED) as o:
            need(len(z.namelist())==len(set(z.namelist())),'duplicate baseline entries')
            for name in z.namelist():
                if not family(name):o.writestr(name,z.read(name))
            for name,data in sorted(built.items()):o.writestr(name,data)
        with zipfile.ZipFile(baseline) as a,zipfile.ZipFile(overlay) as b:
            unchanged={n for n in a.namelist() if not family(n)};need(unchanged=={n for n in b.namelist() if not family(n)},'unrelated membership changed')
            need(all(a.read(n)==b.read(n) for n in unchanged),'unrelated class bytes changed')
        candidate=overlay
        if args.full_product:
            candidate=args.full_product;fullroot=candidate.parent.parent
            for row in sources['files']:need((fullroot/'source'/row['product_relative_path']).read_bytes()==(root/'candidate'/row['name']).read_bytes(),'full product source differs '+row['name'])
            with zipfile.ZipFile(candidate) as z:need(set(built)=={n for n in z.namelist() if family(n)},'full product candidate class family differs')
            fixed.append(pin(candidate))
        fc=out/'fixture-classes';fc.mkdir()
        run('compile-fixtures',[JDK/'bin/javac','-J-XX:-UsePerfData','--release','8','-proc:none','-implicit:none','-sourcepath','',
            '-encoding','UTF-8','-cp',os.pathsep.join(map(str,[candidate]+deps)),'-d',fc]+fixtures)
        testnames={p.relative_to(fc).as_posix() for p in fc.rglob('*.class')};modes={}
        for mode,jar in [('baseline',baseline),('candidate',candidate)]:
            with zipfile.ZipFile(jar) as z:need(not testnames.intersection(z.namelist()),'test shadows production')
            modes[mode]=[]
            for index,name in enumerate(FIXTURES):
                result=out/(mode.upper()+'-'+str(index)+'.json')
                run('run-'+mode+'-'+str(index),[JDK/'bin/java','-XX:-UsePerfData','-Djava.io.tmpdir='+str(out/'tmp'),'-cp',os.pathsep.join(map(str,[fc,jar]+deps)),name,mode,jar,result])
                data=json.loads(result.read_text());need(data['passed'],'fixture reported failure');modes[mode].append({'fixture':name,'result':pin(result),'cases':data['case_count'],'assertions':data['assertions']})
        javaps={}
        for mode,jar in [('baseline',baseline),('candidate',candidate)]:
            javaps[mode]={}
            for name in ('org.trillionnium.hepta.background.ProfileOwnedTask','org.trillionnium.hepta.local.GeneralAppResource','org.trillionnium.hepta.local.GeneralAppObservation'):
                javaps[mode][name]=run('javap-'+mode+'-'+name.rsplit('.',1)[-1],[JDK/'bin/javap','-p','-c','-classpath',jar,name])
        legacy=[bytecode_method(javaps[m]['org.trillionnium.hepta.background.ProfileOwnedTask'],'window') for m in ('baseline','candidate')]
        normalized=[re.sub(r'#\d+','#CP',s).strip() for s in legacy];need(normalized[0]==normalized[1],'legacy window bytecode semantics changed')
        rb=bytecode_method(javaps['candidate']['org.trillionnium.hepta.local.GeneralAppResource'],'window');rows=instructions(rb);dom=dominators(rows)
        decode=[at for at,op,arg in rows if 'WindowOwnership.fromWire:' in arg];gate=[at for at,op,arg in rows if 'requireWindowReadReturn:' in arg]
        matches=[at for at,op,arg in rows if 'WindowOwnership.requireMatches:' in arg];returns=[at for at,op,arg in rows if op=='areturn']
        need(len(decode)==len(gate)==len(matches)==len(returns)==1 and decode[0]<gate[0]<matches[0]<returns[0]
             and gate[0] in dom[returns[0]],'strict acceptance gate does not dominate parsed proof return')
        db=bytecode_method(javaps['candidate']['org.trillionnium.hepta.local.GeneralAppObservation'],'dispatchSystemBack');rows=instructions(db);dom=dominators(rows)
        budgets=[at for at,op,arg in rows if 'backPreparationDeadline:' in arg];captures=[at for at,op,arg in rows if re.search(r'Method capture:',arg)]
        need(len(budgets)==1 and len(captures)==1 and budgets[0] in dom[captures[0]],'new attempt budget not fixed before capture')
        need(all(pin(Path(r['path']))==r for r in fixed),'input changed during qualification')
        report.update(passed=True,inputs=fixed,modes=modes,protected_methods=protected,legacy_window_source_identical=True,
            legacy_window_normalized_bytecode_identical=True,unchanged_surrounding_class_count=len(unchanged),four_production_class_family_count=len(built),
            actual_complete_product_classes_executed=True,candidate=pin(candidate),independent_overlay=pin(overlay),final_candidate_is_full_product=bool(args.full_product),
            capture_16s_25s_unchanged=True,root_back_and_owner_input_guards_source_unchanged=True,
            post_decode_original_read_deadline_gate_dominates_proof_return=True,back_budget_precedes_and_dominates_capture=True,
            static_control_flow_scope='normal-return bytecode only; no Binder/socket/Android execution',copied_production_algorithms=False)
    except BaseException as error:report.update(error=repr(error),traceback=traceback.format_exc())
    report['elapsed_seconds']=time.monotonic()-start;result=out/'RESULT.json';result.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'passed':report['passed'],'result':pin(result),'error':report.get('error')},ensure_ascii=False),flush=True)
    return 0 if report['passed'] else 70
if __name__=='__main__':raise SystemExit(main())
