"""Replay every unchanged185 outer assertion on the immutable actual119 archive.

No test/process/phone is run. The original run function only consumes the exact
same ordered argv and complete stdout/stderr. Original compiler-copy generators
run as pure computations: an explicit finite output list compares their entire
in-memory bytes against the existing sealed originals, without opening for write.
"""
from pathlib import Path
import ast,copy,hashlib,io,json,os,runpy,stat,subprocess,sys,time,traceback,types

F=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r3')
S=F/'source';A=F/'full185-run-r1';C=A/'collection';G=C/'gates'
R=Path('/home/qq/hepta-current119-outer-replay-e57dd0181fd1-20261203-r2')
O=R/'runs/replay-r1';B=Path('/home/qq/hepta-razr-root1876-20261129')
J=B/'toolchains/jdk-17.0.21+9';JSON= B/'toolchains/json-20240303.jar'
EXPECTED=B/'host185-current108-continue-author-369b-r2/EXPECTED185.json'
DRIVER=S/'tools/run_host_checks.py';HELPER=S/'tools/host_gate086.py'
SOURCE_PIN={'bytes':1218691,'sha256':'78477869b554278cf0b93d2e28307497ae4c1250f789b230b8e00e55a9986575'}
OUTER_PIN={'bytes':2740,'sha256':'414bdd5743be664cb02e0e34af39c3761293a74956c39e08551d5a33669ef187'}
INNER_PIN={'bytes':271539,'sha256':'bab7028653f736f50b8ef3daf00ca3163a830c05d773be32be577625aad9e7a2'}
CHECKS_PIN={'bytes':1190017,'sha256':'0a10f980e271115eb40b770adf5e57d24c5a1a058ff56cd4cfc788fe48bd5118'}
DRIVER_PIN={'bytes':148333,'sha256':'4e1b9b1b3efa1b6c26d9ecbcc878772121114cbd63ce09093b4d85d018d4c584'}
CANDIDATE_PIN={'bytes':91771,'sha256':'ee83b93be88e48a7f3be2540e071d2ae00aae9f141a402588a7f21c71a1c9403'}
PATCH_PIN={'bytes':4915,'sha256':'014cc1adc8835da9f85358ed761461ef4d67082293e364763d86d9e91b1f21bf'}
EXPECTED_ERROR={'ast_sha256':'afc3f73787d52e8b97e8c98ef632340fdab138f3ff433fb4acd14648034ca803','exception':'RuntimeError','kind':'original_validator_statement','line':1659,'message':'gate bytes changed: '+str(S/'tests/observation-diagnostics/run_host.py'),'ordinal':381}

def need(v,m):
    if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def regular(p):
    p=Path(p)
    need(p.is_absolute() and p.resolve(strict=True)==p,'absolute unaliased path required')
    st=p.lstat();need(stat.S_ISREG(st.st_mode) and st.st_nlink==1,'regular single-link file required')
    return p
def read(p,expected=None):
    p=regular(p);a=p.stat();raw=p.read_bytes();z=p.stat()
    sig=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns,s.st_nlink)
    need(sig(a)==sig(z) and len(raw)==a.st_size,'file changed during full read')
    if expected is not None:need(pin(raw)==expected,'complete bytes differ: '+str(p))
    return raw
def ref(p):return dict(path=str(p),**pin(read(p)))
def save(p,v):
    raw=v if isinstance(v,bytes)else(json.dumps(v,sort_keys=True,indent=2)+'\n').encode()
    with p.open('xb')as stream:stream.write(raw);stream.flush();os.fsync(stream.fileno())
    return ref(p)
def snapshot(root):
    if root==A:
        observations=json.loads(read(R/'LINK-OBSERVATIONS.json',{'bytes': 38322, 'sha256': 'fa7b1179b5f982df7fcb8ceca9c070c5763443ccc0a21df65b9aa0abbf868874'}))
        reader_path=R/'author/archival_inventory119.py'
        reader_raw=read(reader_path,{'bytes': 5845, 'sha256': '93d6d659fda8a655a9f2d14ff7a0d1a0fd414597c37f3444bfe0e8785348ced6'})
        namespace={'__name__':'bounded_actual119_archival_inventory','__file__':str(reader_path)}
        exec(compile(reader_raw,str(reader_path),'exec'),namespace)
        return namespace['inventory'](root,observations)
    rows=[]
    for p in sorted(root.rglob('*')):
        need(not p.is_symlink(),'no archive/source links')
        if p.is_file():rows.append(dict(path=p.relative_to(root).as_posix(),**pin(read(p))))
    return rows

class ReplayRefusal(BaseException):pass
DENIED=[];CORE_ACTIVE=False
def refuse(message):
    DENIED.append(message);raise ReplayRefusal(message)
def audit(event,args):
    if event in ('subprocess.Popen','os.system','os.posix_spawn','os.spawn','pty.spawn','os.fork','os.forkpty','os.exec') or event.startswith('socket.'):
        refuse('read-only replay effect refused: '+event)
    if event=='open':
        path,mode,flags=args
        writes=(isinstance(mode,str)and any(c in mode for c in 'wax+'))or(isinstance(flags,int)and flags&(os.O_WRONLY|os.O_RDWR|os.O_CREAT|os.O_TRUNC|os.O_APPEND))
        if writes:
            if CORE_ACTIVE or not isinstance(path,(str,bytes,os.PathLike)) or Path(path).parent!=O:
                refuse('actual write refused during immutable replay')
    if event in ('os.remove','os.rmdir','os.rename','os.link','os.symlink','os.chmod','os.chown','os.truncate','os.mkdir'):
        refuse('read-only replay mutation refused: '+event)

DIRECTORIES={G,G/'classes',G/'grammar',G/'calendar-legacy-types',G/'native-generated',G/'publish-contract-host-tmp',G/'prompt-budget-host-tmp'}
COMPARE_FILES={G/'WebTaskDomain.java',*[G/'calendar-legacy-types'/n for n in ('NativeAppSession.java','NativeCalendarDateEnvelope.java','NativeCalendarDateIntent.java')],*[G/'publish-contract-host-tmp'/n for n in ('publish_contract.c','SOURCE-INVERSE.json')],*[G/'prompt-budget-host-tmp'/n for n in ('prompt_budget_contract.c','SOURCE-INVERSE.json')],*[G/'native-generated'/n for n in ('worker-appuid.c','worker-adapter.diff','worker-adapter.json')]}
COMPARED=[];CHECKED_DIRS=[]
ORIGINAL_OPEN=Path.open;ORIGINAL_MKDIR=Path.mkdir
class CompareWriter:
    def __init__(self,path,mode,encoding,errors,newline):
        self.path=path;self.binary='b'in mode;self.encoding=encoding or 'utf-8';self.errors=errors or 'strict';self.newline=newline
        if mode not in ('w','wb','x','xb') or path not in COMPARE_FILES or any(r['path']==str(path)for r in COMPARED):
            refuse('non-finite or duplicate generated-output comparison')
        regular(path)
        self.buffer=io.BytesIO()if self.binary else io.StringIO(newline=newline)
        self.closed=False
    def write(self,data):return self.buffer.write(data)
    def flush(self):return None
    def __enter__(self):return self
    def close(self):
        if self.closed:return
        value=self.buffer.getvalue();raw=value if self.binary else value.encode(self.encoding,self.errors)
        if read(self.path)!=raw:refuse('recomputed generated bytes differ: '+str(self.path))
        COMPARED.append(dict(path=str(self.path),**pin(raw)));self.buffer.close();self.closed=True
    def __exit__(self,t,v,tb):
        if t is None:self.close()
        else:self.buffer.close();self.closed=True
        return False
def comparison_open(path,mode='r',buffering=-1,encoding=None,errors=None,newline=None):
    if any(c in mode for c in 'wax+'):
        return CompareWriter(Path(path),mode,encoding,errors,newline)
    return ORIGINAL_OPEN(path,mode,buffering,encoding,errors,newline)
def comparison_mkdir(path,mode=0o777,parents=False,exist_ok=False):
    path=Path(path)
    if path not in DIRECTORIES or path.resolve(strict=True)!=path or not path.is_dir():refuse('non-finite original output directory comparison')
    st=path.stat()
    if st.st_uid!=1000 or st.st_gid!=1000 or stat.S_IMODE(st.st_mode)!=0o700:refuse('original output directory ownership/mode differs')
    CHECKED_DIRS.append(str(path))

class GateReplay:
    def __init__(self,checks,expected):self.checks=checks;self.expected=expected;self.calls=[]
    def run(self,name,command,timeout,report):
        i=len(self.calls)
        if i>=185 or self.expected[i]!=name:refuse('185 order, duplicate or exhaustion violation')
        row=self.checks[i];argv=[str(x)for x in command]
        if row['name']!=name or row['argv']!=argv or type(timeout)is not int or timeout<=0:refuse('original185 argv/timeout mismatch')
        if type(row['exit_code'])is not int or row['exit_code']!=0 or row['collector_execution_error']is not None or row['current_harness_case_file_unchanged_during_execution']is not True:refuse('actual185 execution was not successful')
        streams={}
        for name_stream in ('stdout','stderr'):
            p=G/(name+'.'+name_stream);streams[name_stream]=read(p,dict(bytes=row[name_stream+'_bytes'],sha256=row[name_stream+'_sha256']))
        if len(report['checks'])!=i:refuse('report check prefix differs from original185 order')
        report['checks'].append(copy.deepcopy(row));self.calls.append(dict(ordinal=i+1,name=name,argv=argv,original_timeout_seconds=timeout,exit_code=0,stdout=ref(G/(name+'.stdout')),stderr=ref(G/(name+'.stderr'))))
        return subprocess.CompletedProcess(argv,0,streams['stdout'],streams['stderr'])
    def finish(self):
        if len(self.calls)!=185 or [r['name']for r in self.calls]!=self.expected:refuse('original185 replay not exhausted exactly once')

def module(name,path,raw):
    m=types.ModuleType(name);m.__file__=str(path);sys.modules[name]=m
    exec(compile(raw,str(path),'exec'),m.__dict__);return m

def main():
    global CORE_ACTIVE
    os.umask(0o077);need(os.getuid()==1000 and not O.exists(),'ordinary UID and new independent replay output')
    O.mkdir(mode=0o700)
    status={line.split(':',1)[0]:line.split(':',1)[1].strip()for line in Path('/proc/self/status').read_text().splitlines()if ':'in line}
    need(all(int(status[k],16)==0 for k in ('CapEff','CapPrm','CapBnd'))and status['NoNewPrivs']=='1'and sorted(p.name for p in Path('/sys/class/net').iterdir())==['lo'],'unprivileged no-network read-only container required')
    manifest_path=F/'SOURCE-MANIFEST.json';manifest=json.loads(read(manifest_path,SOURCE_PIN))
    source_before=snapshot(S);need(source_before==manifest['files'] and len(source_before)==3867 and len(manifest['production_inputs'])==900,'complete unchanged3867/900 actual119 source')
    outer_path=A/'RESULT.json';outer=json.loads(read(outer_path,OUTER_PIN));inner_path=C/'RESULT.json';inner=json.loads(read(inner_path,INNER_PIN));checks_path=G/'HOST-CHECKS.json';old_report=json.loads(read(checks_path,CHECKS_PIN))
    need(outer['passed']is False and outer['actual_gates']==outer['passed_gates']==185 and outer['failed_gate_names']==[] and outer['validator_errors']==[EXPECTED_ERROR],'exact original185 PASS/one consumer failure')
    need(inner['actual_gates']==inner['passed_gates']==185 and inner['failed_gates']==[] and inner['validator_errors']==[EXPECTED_ERROR] and inner['aggregate_passed']is False,'original inner failure retained')
    need(old_report['all_pass']is False and old_report['collector_errors']==[EXPECTED_ERROR] and len(old_report['checks'])==185,'complete original collection shape')
    expected=json.loads(read(EXPECTED,dict(bytes=5639,sha256='239deae1f83850bebf299647f3161121ed577188331a5915dd44d2238a06e978')))
    need(len(expected)==len(set(expected))==185 and [r['name']for r in old_report['checks']]==expected and all(type(r['exit_code'])is int and r['exit_code']==0 for r in old_report['checks']),'all actual185 gates passed in original order')
    need(len(old_report['source_inputs'])==3867 and old_report['source_inputs']==[{k:r[k]for k in ('path','sha256')}for r in source_before],'original complete outer source inventory')
    old=read(HELPER);candidate=read(R/'host_gate086.py',CANDIDATE_PIN);patch=json.loads(read(R/'PATCH.json',PATCH_PIN))
    need(patch['original_consumer']==pin(old) and patch['candidate_consumer']==pin(candidate) and len(patch['edits'])==1,'one complete reviewed consumer edit')
    inverse=candidate.decode()
    for e in reversed(patch['edits']):need(inverse.count(e['after'])==e['count']==1,'unique consumer inverse');inverse=inverse.replace(e['after'],e['before'],1)
    need(inverse.encode()==old,'whole original consumer restored exactly')
    diagnostic=read(S/'tests/observation-diagnostics/run_host.py',patch['diagnostic_current']);inv=diagnostic.decode()
    for e in reversed(patch['diagnostic_edits']):need(inv.count(e['after'])==e['count']==1,'unique helper inverse');inv=inv.replace(e['after'],e['before'],1)
    need(pin(inv.encode())==patch['diagnostic_original'],'whole diagnostic helper inverse')
    for e in patch['diagnostic_edits']:need(inv.count(e['before'])==1,'unique helper forward');inv=inv.replace(e['before'],e['after'],1)
    need(inv.encode()==diagnostic,'whole actual helper round trip')
    prior_replay_root=Path('/home/qq/hepta-current119-outer-replay-e57dd0181fd1-20261203-r1')
    prior_replay_rows=[dict(path=str(prior_replay_root/'execution-r1/RESULT.json'),bytes=1097,sha256='1f7aa63f52413b779780b45d35d59329368a26d18dd5a65bbc7956f89b26dea2'),dict(path=str(prior_replay_root/'execution-r1/stderr.log'),bytes=997,sha256='5b8ba52c7bb67bc2be84753c4b2e5aad97e5accbfe19d92b4e12ee68f4cab726'),dict(path=str(prior_replay_root/'execution-r1/stdout.log'),bytes=0,sha256='e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'),dict(path=str(prior_replay_root/'SOURCE-MANIFEST.json'),bytes=937,sha256='eed096c0b57fee305f19b4f7b981a264b79e04b9391a8d802375de6e616d26a2')]
    need(all(ref(Path(row['path']))==row for row in prior_replay_rows)and not(prior_replay_root/'runs/replay-r1/RESULT.json').exists(),'original read-only replay failure and absent inner result retained')
    archive_before=snapshot(A);archive_ref=save(O/'ORIGINAL-ARCHIVE-MANIFEST.json',dict(schema='hepta.current119.full185.original-archive.v2',root=str(A),files=archive_before,archival_link_observations=ref(R/'LINK-OBSERVATIONS.json'),archival_inventory_reader=ref(R/'author/archival_inventory119.py'),symlink_count=42,hardlink_members=4,hardlink_pairs=2,link_targets_inside_same_archive=True,phone_operations=0))
    for r in manifest['original_failed_results']:need(ref(Path(r['path']))==r,'all original failure evidence retained')
    sys.dont_write_bytecode=True
    for name in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):os.environ.pop(name,None)
    os.environ.update(PATH=str(J/'bin')+':/usr/local/bin:/usr/bin:/bin',JAVA_HOME=str(J),TMPDIR=str(C/'tmp'),TMP=str(C/'tmp'),TEMP=str(C/'tmp'),PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    sys.path.insert(0,str(S/'tools'))
    sdk=runpy.run_path(str(S/'tools/current114_sdk.py'))['load'](S)
    need(sdk.receipt()==json.loads(read(F/'SDK-DEPENDENCY.json')) and ref(F/'SDK-DEPENDENCY.json')==manifest['actual_sdk119_dependency'],'actual1263 class SDK119/900 production join')
    original=module('original086_readonly',HELPER,old)
    result=dict(schema='hepta.current119.full185.corrected-outer-readonly.v1',passed=False,scope='host_only',phone_operations=0,actual_gate_processes_launched=0,model_inference=False,business_qualified=False,canonical185_pass_claimed=False,original_failed_result_rewritten=False,
        source_manifest=ref(manifest_path),actual_sdk119_dependency=ref(F/'SDK-DEPENDENCY.json'),host_changes=ref(F/'HOST-CHANGES.json'),host_repair_proof=ref(F/'HOST-REPAIR-PROOF.json'),prior_failure_evidence=ref(F/'PRIOR-FAILURE-EVIDENCE.json'),regression185_binding=ref(F/'author/COLLECTOR119-BINDINGS.json'),
        original_outer=ref(outer_path),original_inner=ref(inner_path),original_host_checks=ref(checks_path),original_archive_manifest=archive_ref,expected185=ref(EXPECTED),original_driver=ref(DRIVER),original_orchestration=ref(C/'ORCHESTRATION-AST.py'),original_transformation=ref(C/'TRANSFORMATION.json'),candidate_consumer=ref(R/'host_gate086.py'),consumer_patch=ref(R/'PATCH.json'),replay_author=ref(Path(__file__).resolve()),
        source_files=3867,production_inputs=900,production_classes=1263,actual_gates=185,passed_gates=185,whole_original_consumer_inverse=True,whole_original_helper_inverse=True,prior_replay_failure=prior_replay_rows,prior_replay_inner_absent=True,replay_derivation=ref(R/'REPLAY-DERIVATION.json'),archival_link_observations=ref(R/'LINK-OBSERVATIONS.json'),archival_inventory_reader=ref(R/'author/archival_inventory119.py'))
    sys.addaudithook(audit)
    try:
        CORE_ACTIVE=True
        # Re-execute only the unchanged, pure AST-construction prefix of the
        # actual collector. Its first OUT.mkdir and every later effect are
        # excluded. This reproduces the actual sealed orchestration, including
        # every original run call/default timeout and full-body inverse checks.
        collector_path=F/'author/collect_current119_full185.py'
        collector_raw=read(collector_path,dict(bytes=18681,sha256='4bcde467351f501c296f54d0dd03bd3e4a2c414d782a76fbd73cab0b567e818c'))
        collector_binding=json.loads(read(F/'author/COLLECTOR119-BINDINGS.json',dict(bytes=2663,sha256='6295476897c655e988df35f28ae3bb444b5354d516ca0b641bcdcee3b618ef5d')))
        template_path=Path(collector_binding['original_ref']['path'])
        template=read(template_path,dict(bytes=18579,sha256='9e7566da7bcebf63f5f216c299e99a5bc24eb5910c1b86287862bce54d910e02'))
        need(collector_binding['candidate']==ref(collector_path) and collector_binding['original_ref']==ref(template_path),'complete original collector binding')
        restored_collector=collector_raw.decode()
        for e in reversed(collector_binding['edits']):
            need(restored_collector.count(e['after'])==e['count'],'exact complete collector inverse edit')
            restored_collector=restored_collector.replace(e['after'],e['before'],e['count'])
        need(restored_collector.encode()==template,'whole original collector inverse')
        collector_tree=ast.parse(collector_raw)
        cuts=[i for i,n in enumerate(collector_tree.body)if isinstance(n,ast.Expr)and isinstance(n.value,ast.Call)and isinstance(n.value.func,ast.Attribute)and isinstance(n.value.func.value,ast.Name)and n.value.func.value.id=='OUT'and n.value.func.attr=='mkdir']
        need(len(cuts)==1,'one first collector output creation boundary')
        prefix=ast.Module(body=collector_tree.body[:cuts[0]],type_ignores=[])
        collector_ns={'__name__':'readonly_actual_collector_ast','__file__':str(collector_path)}
        exec(compile(prefix,str(collector_path),'exec'),collector_ns)
        sealed_tree=ast.parse(read(C/'ORCHESTRATION-AST.py'))
        need(ast.dump(sealed_tree,include_attributes=False)==ast.dump(collector_ns['tree'],include_attributes=False),'complete sealed original orchestration equals actual whole-inverse collector AST')
        result['original_orchestration_reconstructed_from_exact_collector']=True
        result['original_collector_whole_inverse']=True
        result['collector_prefix_ast_sha256']=hashlib.sha256(ast.dump(prefix,include_attributes=False).encode()).hexdigest()
        try:original.ctrip_read(S,G,J,JSON,old_report['source_inputs'])
        except RuntimeError as error:
            need(str(error)==EXPECTED_ERROR['message'],'old consumer must reproduce the exact sole actual failure')
            result['original_failure_reproduced']=str(error)
        else:raise RuntimeError('original stale-pin failure was not reproduced')
        # __file__ remains the recorded original logical source root solely for
        # locating its immutable source dependencies. The executed full bytes
        # are the independently pinned candidate above, never represented as old.
        current=module('host_gate086',HELPER,candidate)
        raw=read(DRIVER,DRIVER_PIN);tree=ast.parse(raw);original_tree=copy.deepcopy(tree)
        fn=next(n for n in tree.body if isinstance(n,ast.FunctionDef)and n.name=='main')
        original_fn=next(n for n in original_tree.body if isinstance(n,ast.FunctionDef)and n.name=='main')
        run=next(n for n in fn.body if isinstance(n,ast.FunctionDef)and n.name=='run')
        replacement=ast.parse('def run(name,command,timeout=180):\n    return _gate_replay.run(name,command,timeout,report)\n').body[0]
        run_index=fn.body.index(run);fn.body[run_index]=replacement
        block=next(n for n in fn.body if isinstance(n,ast.Try));old_statements=copy.deepcopy(block.body)
        statement_rows=[dict(ordinal=i,line=n.lineno,ast_sha256=hashlib.sha256(ast.dump(n,include_attributes=False).encode()).hexdigest())for i,n in enumerate(block.body)]
        wrapped=[]
        for r,n in zip(statement_rows,block.body):wrapped.extend(ast.parse('_statement_seen('+repr(r)+')').body+[n])
        block.body=wrapped
        original_final=copy.deepcopy(block.finalbody)
        target=[n for n in block.finalbody if isinstance(n,ast.Expr)and isinstance(n.value,ast.Call)and isinstance(n.value.func,ast.Attribute)and n.value.func.attr=='write_text']
        need(len(target)==1 and ast.unparse(target[0]).startswith("(out / 'HOST-CHECKS.json').write_text("),'one original final report publication')
        report_index=block.finalbody.index(target[0]);block.finalbody[report_index]=ast.parse('_capture_replay_report(report)').body[0]
        restored=copy.deepcopy(tree);rf=next(n for n in restored.body if isinstance(n,ast.FunctionDef)and n.name=='main');rf.body[run_index]=copy.deepcopy(run);rb=next(n for n in rf.body if isinstance(n,ast.Try));rb.body=copy.deepcopy(old_statements);rb.finalbody=original_final
        need(ast.dump(restored,include_attributes=False)==ast.dump(original_tree,include_attributes=False),'whole original driver AST inverse')
        def calls(t):
            nodes=sorted((n for n in ast.walk(t)if isinstance(n,ast.Call)and isinstance(n.func,ast.Name)and n.func.id=='run'),key=lambda n:(n.lineno,n.col_offset))
            return[ast.dump(n,include_attributes=False)for n in nodes]
        need(calls(tree)==calls(original_tree),'all original185 run invocation AST/order/timeouts preserved')
        ast.fix_missing_locations(tree);generated=ast.unparse(tree)+'\n'
        transformation=dict(schema='hepta.current119.readonly185.ast-inverse.v1',original_driver=ref(DRIVER),original_run_function_ast=ast.dump(run,include_attributes=False),replay_run_function_ast=ast.dump(replacement,include_attributes=False),final_report_statement_original=ast.unparse(target[0]),final_report_statement_replay='_capture_replay_report(report)',whole_original_AST_restored=True,all_original_validator_statements_retained=True,all_original_run_call_AST_order_timeouts_identical=True,original_validator_statements=statement_rows,original_run_invocations=len(calls(tree)),generated=pin(generated.encode()),comparison_only_existing_files=sorted(map(str,COMPARE_FILES)),comparison_only_existing_directories=sorted(map(str,DIRECTORIES)),phone_operations=0)
        replay=GateReplay(old_report['checks'],expected);seen=[];captured=[]
        def seen_statement(row):
            need(len(seen)<len(statement_rows) and statement_rows[len(seen)]==row,'all original validator statements in exact order');seen.append(row)
        def capture_report(report):
            need(not captured,'one independent in-memory replay report');captured.append(copy.deepcopy(report))
        ns={'__name__':'readonly119_original185_driver','__file__':str(DRIVER),'_gate_replay':replay,'_statement_seen':seen_statement,'_capture_replay_report':capture_report}
        sys.argv=[str(DRIVER),'--out',str(G),'--json-jar',str(JSON)]
        Path.open=comparison_open;Path.mkdir=comparison_mkdir
        try:
            exec(compile(tree,str(DRIVER),'exec'),ns);exit_code=ns['main']()
        finally:Path.open=ORIGINAL_OPEN;Path.mkdir=ORIGINAL_MKDIR
        replay.finish();need(exit_code==0 and len(captured)==1 and captured[0]['all_pass']is True and 'error'not in captured[0],'entire original outer validators passed')
        need(seen==statement_rows and {r['path']for r in COMPARED}==set(map(str,COMPARE_FILES)) and len(COMPARED)==len(COMPARE_FILES),'all original assertions and generated-byte comparisons exhausted')
        need(set(CHECKED_DIRS)==set(map(str,DIRECTORIES)),'all original generated directory comparisons exhausted')
        rep=captured[0]
        old_only={'collector_errors','canonical185_pass_claimed','fail_fast_semantics_modified_for_collection','original_gate_commands_use_current_immutable_source','all_gate_loop_iterations_collected_individually','original_legacy185_pass_claimed','collector_expected185_names','original185_membership_complete'}
        need(set(old_report)-set(rep)==old_only and set(rep)-set(old_report)=={'native_ctrip_post_effect_read_gate'},'only explicit collection metadata and corrected Ctrip result differ')
        nonsemantic={'started_host_wall_ms','finished_host_wall_ms','schema','all_pass'}
        compared_keys=sorted((set(old_report)&set(rep))-nonsemantic)
        need(all(old_report[k]==rep[k]for k in compared_keys),'every previously successful outer result remains identical')
        CORE_ACTIVE=False
        result.update(replay_report=save(O/'REPLAY-HOST-CHECKS.json',rep),replay_calls=save(O/'REPLAY-185-CALLS.json',replay.calls),replay_AST=save(O/'READONLY-ORCHESTRATION-AST.py',generated.encode()),replay_transformation=save(O/'AST-INVERSE.json',transformation),all_original_outer_validators_passed=True,all_185_ordered_argv_and_streams_verified=True,all_original185_timeouts_preserved=True,original_validator_statements_executed=len(seen),existing_generated_file_comparisons=COMPARED,previously_successful_outer_result_fields_unchanged=compared_keys,denied_effects=DENIED)
        need(not DENIED,'no denied effect may be swallowed')
        result['passed']=True
    except BaseException:
        CORE_ACTIVE=False;Path.open=ORIGINAL_OPEN;Path.mkdir=ORIGINAL_MKDIR
        result['error']=traceback.format_exc();result['denied_effects']=DENIED
    finally:
        CORE_ACTIVE=False;Path.open=ORIGINAL_OPEN;Path.mkdir=ORIGINAL_MKDIR
        result['source_unchanged']=snapshot(S)==source_before
        result['entire_original_archive_unchanged']=snapshot(A)==archive_before
        result['all_prior_failed_evidence_unchanged']=all(ref(Path(r['path']))==r for r in manifest['original_failed_results'])and all(ref(Path(r['path']))==r for r in prior_replay_rows)and not(prior_replay_root/'runs/replay-r1/RESULT.json').exists()
        result['passed']=result['passed'] and result['source_unchanged'] and result['entire_original_archive_unchanged'] and result['all_prior_failed_evidence_unchanged'] and not DENIED
        result_ref=save(O/'RESULT.json',result)
        print(json.dumps(dict(result=result_ref,passed=result['passed'],actual_gates=185,gate_processes_launched=0,phone_operations=0)),flush=True)
    raise SystemExit(0 if result['passed']else 1)
if __name__=='__main__':main()
