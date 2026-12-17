#!/usr/bin/env python3
"""Only compile HOST fixtures; execute exact whole product JARs, never shadows."""
import argparse,hashlib,json,os,stat,subprocess,sys
from pathlib import Path
ROOT=Path('/home/qq/hepta-71b9-clean-exit-recovery-next-r1')
BASE=Path('/home/qq/hepta-71b9-production263-r1')
INITIAL_JAR='b71a2935ac769dcf53e097ced374ce0308dd7b1f1ad1fbbbd74886e109e33997'
BASE_JAR='6ed756ad6578faa69593a82fe69b4c705ce1beb2ed4f01518b6ee590c778110f'
FIXTURES={'CompletedRecovery264HostTest.java':'org.trillionnium.hepta.background.CompletedRecovery264HostTest',
'CompletedRecovery264LegacyHostTest.java':'org.trillionnium.hepta.background.CompletedRecovery264LegacyHostTest',
'CompletedRecovery264LifecycleHostTest.java':'org.trillionnium.hepta.local.CompletedRecovery264LifecycleHostTest'}
SUPPORT='tests/profile-system-home-history/ProfileSystemHomeHistoryHostTest.java'
def need(v,m):
    if not v:raise RuntimeError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def raw(p):
    p=Path(p);a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1,'regular single file '+str(p));b=p.read_bytes();z=p.lstat()
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns) and len(b)==a.st_size,'unstable file');return b
def pin(p):
    b=raw(p);return dict(path=str(p),bytes=len(b),sha256=sha(b))
def enc(v):return (json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def put(p,b):
    p=Path(p);p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb') as f:f.write(b);f.flush();os.fsync(f.fileno())
    return pin(p)
def match(p,e):
    q=pin(p);need((q['bytes'],q['sha256'])==(e['bytes'],e['sha256']),'pin '+str(p));return q
def exe(argv,out,label,timeout=90):
    p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=timeout,env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp')))
    return dict(argv=argv,exit_code=p.returncode,stdout=put(out/(label+'.stdout'),p.stdout),stderr=put(out/(label+'.stderr'),p.stderr))
def unchanged_blocks(source):
    candidate=Path(source);base=Path('/home/qq/hepta-71b9-general-permission-initialization-r1/candidate/source')
    checks={}
    specs={
      'src/org/trillionnium/hepta/background/GeneralAppContract.java':[('        public void requireExpired(', '    /** The authenticated root producer'),('    private static PublicProfileRecentHistory.HistoryContext sample(', '    public static String sha(')],
      'src/org/trillionnium/hepta/background/GeneralAppRecoveryMain.java':[('    private static JSONObject sample(', '    private static JSONObject liveEvidence('),('    private static JSONObject liveEvidence(', '    private static JSONObject displays('),('    private static JSONObject displays(', '    private static '),('    private static final class AndroidProc',None)],
      'src/org/trillionnium/hepta/local/GeneralAppResource.java':[('        void closeDisplay(', '        boolean finishCleanup('),('        boolean finishCleanup(', '        /** Capture in memory'),('    static final class BrokerCloseObservation', '    /** Snapshot flags'),('    static final class BrokerOutput', '    private static String quote')],
      'src/org/trillionnium/hepta/local/GeneralAppRecoveryClient.java':[('    private static void cleanupOnce(', '    private static void requireClaim(')]
    }
    for name,regions in specs.items():
      a=raw(base/name).decode();b=raw(candidate/name).decode()
      for start,end in regions:
        def block(s):
          at=s.index(start);stop=len(s) if end is None else s.index(end,at+len(start));return s[at:stop]
        x,y=block(a),block(b);need(x==y,'unchanged original guard '+name+' '+start)
        checks[name+'::'+start.strip()]=dict(bytes=len(x.encode()),sha256=sha(x.encode()))
    return checks
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--full-product');ap.add_argument('--expected-jar-sha256');ap.add_argument('--output');args=ap.parse_args()
    final=bool(args.full_product)
    if final:
        need(args.expected_jar_sha256 and args.output,'final exact jar/output');jar=Path(args.full_product)
        need(sha(raw(jar))==args.expected_jar_sha256,'final jar pin');out=Path(args.output);source=jar.parent.parent/'source'
        fixture_manifest=json.loads(raw(ROOT/'HOST-FIXTURES-r2.json'))
        fixtures={n:Path(row['path']) for n,row in fixture_manifest.items()}
        for n,row in fixture_manifest.items():match(Path(row['path']),row)
    else:
        payload=json.loads(sys.stdin.read());need(set(payload)=={'runner','fixtures'} and set(payload['fixtures'])==set(FIXTURES),'fixture input')
        put(ROOT/'run_host_r2.py',payload['runner'].encode())
        fixture_manifest={n:put(ROOT/'tests-r2'/n,v.encode()) for n,v in payload['fixtures'].items()}
        support=raw(BASE/'source'/SUPPORT)
        expected=json.loads(raw(BASE/'SOURCE-MANIFEST.json'))[SUPPORT];need(sha(support)==expected,'old raw fixture identity')
        fixture_manifest[Path(SUPPORT).name]=put(ROOT/'tests-r2'/Path(SUPPORT).name,support)
        put(ROOT/'HOST-FIXTURES-r2.json',enc(fixture_manifest))
        fixtures={n:Path(row['path']) for n,row in fixture_manifest.items()}
        jar=ROOT/'compile-r1/compiled-app.jar';need(sha(raw(jar))==INITIAL_JAR,'candidate jar')
        out=ROOT/'host-r2';source=ROOT/'candidate-r1/source'
    need(not out.exists(),'create-only HOST output');out.mkdir();(out/'tmp').mkdir();classes=out/'fixture-classes';classes.mkdir()
    need(sha(raw(BASE/'build-r1/compiled-app.jar'))==BASE_JAR,'263 baseline')
    exact=json.loads(raw(ROOT/'candidate-r1/EXACT-CHANGES.json'))
    for name,e in exact['final_pins'].items():match(source/name,e)
    blocks=unchanged_blocks(source)
    closure=json.loads(raw(BASE/'CLOSURE.json'));deps=[]
    for name in closure['compiler_dependencies']:
        p=BASE/name;match(p,closure['retained_files'][name]);deps.append(p)
    tools={}
    for name in ('javac','java'):
        e=closure['external_tools'][name];p=Path(e['path']);match(p,e);tools[name]=p
    historical=json.loads(raw(ROOT/'historical-inputs/INPUTS.json'))
    for name,e in historical['files'].items():match(Path(e['path']),e)
    report=dict(schema='hepta.completed-recovery264.host-bundle.v1',passed=False,full_product_jar_executed=True,executed_jar=pin(jar),
        final_product_mode=final,source_inverse=pin(ROOT/'candidate-r1/EXACT-CHANGES.json'),original_guard_blocks=blocks,
        historical_inputs=pin(ROOT/'historical-inputs/INPUTS.json'),fixtures=fixture_manifest,production_classes_shadowed=False,
        android_classes_shadowed=False,phone_operations=0,model_executed=False,apk_built=False,signed=False,installed=False,
        main_looper_runtime_admission_executed=False,root_census_executed=False,modes={})
    argv=[str(tools['javac']),'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8',
        '-cp',os.pathsep.join(map(str,[jar]+deps)),'-d',str(classes)]+list(map(str,fixtures.values()))
    report['compile']=exe(argv,out,'compile')
    if report['compile']['exit_code']==0:
        compiled=sorted(classes.rglob('*.class'))
        allowed=[Path(n).stem for n in fixtures]
        need(compiled and all(any(p.stem==n or p.stem.startswith(n+'$') for n in allowed) for p in compiled),'no production shadow')
        report['fixture_class_count']=len(compiled)
        modes={'candidate':jar} if final else {'baseline':BASE/'build-r1/compiled-app.jar','candidate':jar}
        for mode,current in modes.items():
            jobs={}
            names=['CompletedRecovery264LegacyHostTest.java'] if mode=='baseline' else (['CompletedRecovery264HostTest.java','CompletedRecovery264LifecycleHostTest.java'] if final else ['CompletedRecovery264HostTest.java'])
            for name in names:
                output=out/(mode+'-'+Path(name).stem+'.json')
                argv=[str(tools['java']),'-cp',os.pathsep.join(map(str,[classes,current]+deps)),FIXTURES[name]]
                if name.endswith('LifecycleHostTest.java'):argv+=[str(current),str(ROOT/'historical-inputs/journal.json'),str(output)]
                else:argv+=[mode,str(current),str(ROOT/'historical-inputs'),str(output)]
                e=exe(argv,out,mode+'-'+Path(name).stem)
                if output.exists():
                    data=json.loads(raw(output));need(data['full_product_jar']==str(current),'actual jar in fixture')
                    e.update(result=pin(output),passed=data['passed'],case_count=data['case_count'],assertions=data['assertions'])
                else:e['passed']=False
                jobs[name]=e
            report['modes'][mode]=dict(jar=pin(current),fixtures=jobs)
        good=all(e['passed'] is True and e['exit_code']==0 for m in report['modes'].values() for e in m['fixtures'].values())
        if not final and good:
            a=json.loads(raw(report['modes']['baseline']['fixtures']['CompletedRecovery264LegacyHostTest.java']['result']['path']))
            b=json.loads(raw(report['modes']['candidate']['fixtures']['CompletedRecovery264HostTest.java']['result']['path']))
            need(a['control_results']==b['control_results'],'legacy controls changed')
            report['legacy_control_results_identical']=True
        if not final:
            previous=ROOT/'host-r1/candidate-CompletedRecovery264LifecycleHostTest.json';p=json.loads(raw(previous))
            need(p['passed'] is True and p['case_count']==18 and p['assertions']==51 and p['full_product_jar']==str(jar),'actual retained lifecycle gate')
            old=json.loads(raw(ROOT/'host-r1/RESULT.json'));record=old['modes']['candidate']['fixtures']['CompletedRecovery264LifecycleHostTest.java']
            match(previous,record['result']);need(record['exit_code']==0,'retained lifecycle exit')
            report['retained_actual_lifecycle']=dict(result=pin(previous),original_bundle=pin(ROOT/'host-r1/RESULT.json'),passed=True,executed_jar=pin(jar),case_count=18,assertions=51)
        report['passed']=good
    result=put(out/'RESULT.json',enc(report))
    print(json.dumps(dict(passed=report['passed'],result=result,modes={k:{n:{x:e.get(x) for x in ('exit_code','passed','case_count','assertions')} for n,e in m['fixtures'].items()} for k,m in report['modes'].items()})))
    return 0 if report['passed'] else 2
if __name__=='__main__':raise SystemExit(main())
