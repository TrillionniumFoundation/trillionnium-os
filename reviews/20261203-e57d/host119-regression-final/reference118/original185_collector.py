#!/usr/bin/env python3
"""Execute every original gate in order; failures remain failures, never canonical185 PASS.

Only orchestration exception handling is changed in an in-memory AST copy.
The current116 immutable source tree and every case file stay exact during this run.
Prior host-only migrations are recorded in the pinned source-manifest chain.
Every original loop containing a run call catches each failed iteration so later original gates still run.
Each original validator statement still executes in order; its own error is retained
before continuing to later independent gates. Dependent validation failures cannot
be upgraded into a passing aggregate.
"""
from pathlib import Path
import ast,copy,hashlib,importlib.util,json,os,sys,traceback

R=Path('/home/qq/hepta-razr-root1876-20261129')
BASE=R/__FINAL_HOST_BASENAME__
SOURCE=BASE/'source'
DRIVER=SOURCE/'tools/run_host_checks.py'
OUT=BASE/'full-current185-final-r1'
AUTHOR=R/'host185-current108-continue-author-369b-r2'
CURRENT_AUTHOR=Path(__file__).resolve().parent
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def ref(p):return dict(path=str(p),**pin(p.read_bytes()))
def unchanged(manifest):
 for row in manifest['files']:
  p=SOURCE/row['path'];b=p.read_bytes()
  if pin(b)!={k:row[k]for k in ('bytes','sha256')}:raise RuntimeError('immutable original input changed: '+row['path'])

manifest_bytes=(BASE/'SOURCE-MANIFEST.json').read_bytes()
assert pin(manifest_bytes)==__HOST_MANIFEST_PIN__
manifest=json.loads(manifest_bytes);unchanged(manifest)
assert manifest['version_code']==116 and manifest['production_inputs_count']==897
assert ref(BASE/'SDK-DEPENDENCY.json')==manifest['actual_sdk116_dependency']
raw=DRIVER.read_bytes()
assert pin(raw)=={'bytes': 148333, 'sha256': '4e1b9b1b3efa1b6c26d9ecbcc878772121114cbd63ce09093b4d85d018d4c584'}
expected_raw=(AUTHOR/'EXPECTED185.json').read_bytes()
assert pin(expected_raw)==dict(bytes=5639,sha256='239deae1f83850bebf299647f3161121ed577188331a5915dd44d2238a06e978')
expected=json.loads(expected_raw);assert len(expected)==185 and len(set(expected))==185
tree=ast.parse(raw.decode());original=copy.deepcopy(tree)
main=next(x for x in tree.body if isinstance(x,ast.FunctionDef)and x.name=='main')
run=next(x for x in main.body if isinstance(x,ast.FunctionDef)and x.name=='run')
block=next(x for x in main.body if isinstance(x,ast.Try))
old_body=list(block.body)
original_body=copy.deepcopy(old_body)
gate_loops=[node for statement in old_body for node in ast.walk(statement)
    if isinstance(node,ast.For) and any(isinstance(call,ast.Call) and isinstance(call.func,ast.Name)
        and call.func.id=='run' for call in ast.walk(node))]
assert len(gate_loops)>=2,'all original run-containing loop bodies required'
loop_records=[]
for loop in gate_loops:
    original_dump=ast.dump(loop,include_attributes=False)
    line=loop.lineno
    loop_records.append(dict(line=line,original_ast_sha256=hashlib.sha256(original_dump.encode()).hexdigest()))
    handler=ast.parse('report["collector_errors"].append({"kind":"original_gate_loop_iteration","line":'+str(line)+',"last_actual_gate":report["checks"][-1]["name"] if report["checks"] else None,"exception":type(_collector_loop_error).__name__,"message":str(_collector_loop_error)})').body
    loop.body=[ast.Try(body=loop.body,handlers=[ast.ExceptHandler(
        type=ast.Name(id='Exception',ctx=ast.Load()),name='_collector_loop_error',body=handler)],orelse=[],finalbody=[])]
class RestoreGateLoops(ast.NodeTransformer):
    def visit_For(self,node):
        if len(node.body)==1 and isinstance(node.body[0],ast.Try):
            wrapper=node.body[0]
            if len(wrapper.handlers)==1 and wrapper.handlers[0].name=='_collector_loop_error':
                assert not wrapper.orelse and not wrapper.finalbody
                node.body=wrapper.body
        return self.generic_visit(node)
restored=RestoreGateLoops().visit(ast.Module(body=copy.deepcopy(old_body),type_ignores=[]))
assert ast.dump(restored,include_attributes=False)==ast.dump(ast.Module(body=original_body,type_ignores=[]),include_attributes=False),'complete original loop/body inverse differs'
run_code='''def run(name,command,timeout=180):
        started=time.monotonic()
        expected_index=len(report["checks"])
        if expected_index>=len(_collector_expected)or _collector_expected[expected_index]!=name:
            report["collector_errors"].append({"kind":"gate_order", "index":expected_index+1,"actual":name,
                "expected":_collector_expected[expected_index]if expected_index<len(_collector_expected)else None})
        argv=[str(x)for x in command]
        error=None
        try:
            result=subprocess.run(argv,cwd=ROOT,capture_output=True,timeout=timeout,check=False)
        except subprocess.TimeoutExpired as failure:
            error="TimeoutExpired"
            result=subprocess.CompletedProcess(argv,124,failure.stdout or b"",failure.stderr or b"")
        except OSError as failure:
            error=type(failure).__name__+": "+str(failure)
            result=subprocess.CompletedProcess(argv,127,b"",error.encode())
        (out/(name+".stdout")).write_bytes(result.stdout)
        (out/(name+".stderr")).write_bytes(result.stderr)
        row={"name":name,"exit_code":result.returncode,"elapsed_s":time.monotonic()-started,
            "stdout_sha256":hashlib.sha256(result.stdout).hexdigest(),"stderr_sha256":hashlib.sha256(result.stderr).hexdigest(),
            "stdout_bytes":len(result.stdout),"stderr_bytes":len(result.stderr),"argv":argv,
            "collector_execution_error":error,"current_harness_case_file_unchanged_during_execution":True}
        report["checks"].append(row)
        progress={"schema":"hepta.original185.continue-progress.v1","canonical185_pass_claimed":False,
            "completed":len(report["checks"]),"expected":len(_collector_expected),
            "passed":sum(x["exit_code"]==0 for x in report["checks"]),
            "failed":[{"name":x["name"],"exit_code":x["exit_code"]}for x in report["checks"]if x["exit_code"]!=0],
            "last":name,"validation_errors":len(report["collector_errors"]),"phone_operations":0}
        (out/"COLLECTION-PROGRESS.json").write_text(json.dumps(progress,indent=2)+"\\n")
        return result
'''
replacement=ast.parse(run_code).body[0]
index=main.body.index(run)
setup=ast.parse('''report["collector_errors"]=[]
report["canonical185_pass_claimed"]=False
report["fail_fast_semantics_modified_for_collection"]=True
report["original_gate_commands_use_current_immutable_source"]=True
report["all_gate_loop_iterations_collected_individually"]=True
report["original_legacy185_pass_claimed"]=False
report["collector_expected185_names"]=_collector_expected
''').body
main.body[index:index+1]=setup+[replacement]
wrapped=[]
for i,statement in enumerate(old_body):
    line=statement.lineno;statement_hash=hashlib.sha256(ast.dump(statement,include_attributes=False).encode()).hexdigest()
    handler=ast.parse('''except_placeholder=0''').body
    handler=ast.parse('''report["collector_errors"].append({"kind":"original_validator_statement","ordinal":ORDINAL,"line":LINE,"ast_sha256":HASH,"exception":type(_collector_error).__name__,"message":str(_collector_error)})
'''.replace('ORDINAL',str(i)).replace('LINE',str(line)).replace('HASH',repr(statement_hash))).body
    wrapped.append(ast.Try(body=[statement],handlers=[ast.ExceptHandler(type=ast.Name(id='Exception',ctx=ast.Load()),name='_collector_error',body=handler)],orelse=[],finalbody=[]))
assert all(ast.dump(x.body[0],include_attributes=False)==ast.dump(y,include_attributes=False)for x,y in zip(wrapped,old_body))
block.body=wrapped+ast.parse('''report["schema"]="hepta.current116185.continue-collection.v1"
report["canonical185_pass_claimed"]=False
report["original185_membership_complete"]=[x["name"]for x in report["checks"]]==_collector_expected
report["all_pass"]=report["original185_membership_complete"] and not report["collector_errors"] and all(x["exit_code"]==0 for x in report["checks"])
''').body
def calls(t):
 nodes=[n for n in ast.walk(t)if isinstance(n,ast.Call)and isinstance(n.func,ast.Name)and n.func.id=='run']
 # Compare original lexical source positions. Added exception wrappers alter BFS depth, never execution order.
 nodes.sort(key=lambda n:(n.lineno,n.col_offset))
 return [ast.dump(n,include_attributes=False)for n in nodes]
assert calls(tree)==calls(original),'original run invocation AST/order differs'
ast.fix_missing_locations(tree)
OUT.mkdir(mode=0o700,exist_ok=False)
generated=ast.unparse(tree)+'\n';(OUT/'ORCHESTRATION-AST.py').write_text(generated)
# phone076 owns four real gate invocations inside one imported For. Its old
# external-origin validator can fail after the second gate; the main driver's
# loop wrappers cannot reach into that imported function. Preserve the whole
# original module and all its validators, catching only at each loop boundary.
module_path=SOURCE/'tools/phone076_checks.py'
module_raw=module_path.read_bytes()
assert pin(module_raw)=={'bytes': 69203, 'sha256': 'a0c32e717130949fa627cd960ab9c9d685c5fd1f279792c08dc3f4ab4983a749'}
module_tree=ast.parse(module_raw.decode());module_original=copy.deepcopy(module_tree)
module_run=next(x for x in module_tree.body if isinstance(x,ast.FunctionDef)and x.name=='run_checks')
module_loops=[n for n in ast.walk(module_run)if isinstance(n,ast.For)and any(
    isinstance(c,ast.Call)and isinstance(c.func,ast.Name)and c.func.id=='run'for c in ast.walk(n))]
assert len(module_loops)==1 and module_loops[0].lineno==353
module_loop=module_loops[0]
module_loop_hash=hashlib.sha256(ast.dump(module_loop,include_attributes=False).encode()).hexdigest()
handler=ast.parse('report["collector_errors"].append({"kind":"original_imported_gate_loop_iteration","module":"phone076_checks","line":353,"gate":name,"last_actual_gate":report["checks"][-1]["name"] if report["checks"] else None,"exception":type(_collector_loop_error).__name__,"message":str(_collector_loop_error)})').body
module_loop.body=[ast.Try(body=module_loop.body,handlers=[ast.ExceptHandler(
    type=ast.Name(id='Exception',ctx=ast.Load()),name='_collector_loop_error',body=handler)],orelse=[],finalbody=[])]
module_restored=RestoreGateLoops().visit(copy.deepcopy(module_tree))
assert ast.dump(module_restored,include_attributes=False)==ast.dump(module_original,include_attributes=False),'whole imported original module inverse differs'
assert calls(module_tree)==calls(module_original),'original imported gate invocation AST/order differs'
ast.fix_missing_locations(module_tree)
(OUT/'ORCHESTRATION-PHONE076-AST.py').write_text(ast.unparse(module_tree)+'\n')
module_transformation=dict(module=ref(module_path),run_containing_loops=1,original_loop_line=353,
    original_loop_ast_sha256=module_loop_hash,whole_original_module_inverse_identical=True,
    original_gate_call_ast_and_order_identical=True,all_original_validator_bodies_retained=True,
    every_original_iteration_attempted=True,all_iteration_failures_preserved=True,
    generated=ref(OUT/'ORCHESTRATION-PHONE076-AST.py'),source_file_modified=False)

# The original startup module runs linked-backends and then startup-terminal
# in one imported loop. Retain its exact whole AST and validator bodies, but
# record a failed iteration before attempting the next original gate.
startup_path=SOURCE/'tools/mobi047_startup_checks.py'
startup_raw=startup_path.read_bytes()
assert pin(startup_raw)=={'bytes': 8136, 'sha256': '9aaefad13dc4f77b23e4728e83ecb0063e62725f5e4afaa0253540ad4cd2e753'}
startup_tree=ast.parse(startup_raw.decode());startup_original=copy.deepcopy(startup_tree)
startup_run=next(x for x in startup_tree.body if isinstance(x,ast.FunctionDef)and x.name=='run_checks')
startup_loops=[n for n in ast.walk(startup_run)if isinstance(n,ast.For)and any(
    isinstance(c,ast.Call)and isinstance(c.func,ast.Name)and c.func.id=='run'for c in ast.walk(n))]
assert len(startup_loops)==1 and startup_loops[0].lineno==36
startup_loop=startup_loops[0]
startup_loop_hash=hashlib.sha256(ast.dump(startup_loop,include_attributes=False).encode()).hexdigest()
startup_handler=ast.parse('report["collector_errors"].append({"kind":"original_imported_gate_loop_iteration","module":"mobi047_startup_checks","line":36,"gate":name,"last_actual_gate":report["checks"][-1]["name"] if report["checks"] else None,"exception":type(_collector_loop_error).__name__,"message":str(_collector_loop_error)})').body
startup_loop.body=[ast.Try(body=startup_loop.body,handlers=[ast.ExceptHandler(
    type=ast.Name(id='Exception',ctx=ast.Load()),name='_collector_loop_error',body=startup_handler)],orelse=[],finalbody=[])]
startup_restored=RestoreGateLoops().visit(copy.deepcopy(startup_tree))
assert ast.dump(startup_restored,include_attributes=False)==ast.dump(startup_original,include_attributes=False),'whole imported startup module inverse differs'
assert calls(startup_tree)==calls(startup_original),'original startup gate invocation AST/order differs'
ast.fix_missing_locations(startup_tree)
(OUT/'ORCHESTRATION-MOBI-STARTUP-AST.py').write_text(ast.unparse(startup_tree)+'\n')
startup_transformation=dict(module=ref(startup_path),run_containing_loops=1,original_loop_line=36,
    original_loop_ast_sha256=startup_loop_hash,whole_original_module_inverse_identical=True,
    original_gate_call_ast_and_order_identical=True,all_original_validator_bodies_retained=True,
    every_original_iteration_attempted=True,all_iteration_failures_preserved=True,
    generated=ref(OUT/'ORCHESTRATION-MOBI-STARTUP-AST.py'),source_file_modified=False)

transformation=dict(schema='hepta.original185.orchestration-only-transform.v1',driver=ref(DRIVER),source_manifest=ref(BASE/'SOURCE-MANIFEST.json'),
 author=ref(Path(__file__)),expected185=ref(AUTHOR/'EXPECTED185.json'),original_run_invocations=len(calls(tree)),original_run_call_ast_identical=True,
 original_validator_statements=len(old_body),original_validator_ast_retained=True,current_harness_manifest_captures_all_prior_adaptations=True,production_modified=False,
 all_gate_loop_bodies_whole_inverse_identical=True,gate_loop_iteration_errors_preserved=True,gate_loops=loop_records,
 imported_gate_module=module_transformation,imported_mobi_startup_gate_module=startup_transformation,phone_operations=0,canonical185_pass_claimed=False,generated=ref(OUT/'ORCHESTRATION-AST.py'))
(OUT/'TRANSFORMATION.json').write_text(json.dumps(transformation,indent=2)+'\n')
T=R/__FINAL_TMP_BASENAME__;T.mkdir(mode=0o700,exist_ok=False)
for name in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH'):
    os.environ.pop(name,None)
os.environ.update(PATH=str(R/'toolchains/jdk-17.0.21+9/bin')+':/usr/local/bin:/usr/bin:/bin',
    JAVA_HOME=str(R/'toolchains/jdk-17.0.21+9'),TMPDIR=str(T),TMP=str(T),TEMP=str(T),
    PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
sys.dont_write_bytecode=True
sys.argv=[str(DRIVER),'--out',str(OUT/'gates'),'--json-jar',str(R/'toolchains/json-20240303.jar')]
ns={'__name__':'original185_collection','__file__':str(DRIVER),'_collector_expected':expected}
sys.path.insert(0,str(DRIVER.parent))
assert 'mobi047_startup_checks' not in sys.modules,'fresh process must not contain a previous startup gate module'
startup_spec=importlib.util.spec_from_file_location('mobi047_startup_checks',startup_path)
startup_module=importlib.util.module_from_spec(startup_spec)
sys.modules['mobi047_startup_checks']=startup_module
exec(compile(startup_tree,str(startup_path),'exec'),startup_module.__dict__)
assert 'phone076_checks' not in sys.modules,'fresh process must not contain a previous gate-module instance'
module_spec=importlib.util.spec_from_file_location('phone076_checks',module_path)
module=importlib.util.module_from_spec(module_spec)
sys.modules['phone076_checks']=module
exec(compile(module_tree,str(module_path),'exec'),module.__dict__)
exec(compile(tree,str(DRIVER),'exec'),ns)
exit_code=ns['main']()
unchanged(manifest)
# The freeze already read these original failures before execution. Bind every
# same original once more after the complete185, without rewriting any bytes.
failed_originals=manifest['original_failed_results']
assert failed_originals and len({r['path'] for r in failed_originals})==len(failed_originals)
preserved_failed_refs=[]
for row in failed_originals:
    path=Path(row['path'])
    assert path.is_absolute() and path.resolve(strict=True)==path and path.is_file()
    assert not path.is_symlink() and path.stat().st_nlink==1
    before=path.stat();original_bytes=path.read_bytes();after=path.stat()
    stamp=lambda st:(st.st_dev,st.st_ino,st.st_size,st.st_mtime_ns,st.st_ctime_ns)
    assert stamp(before)==stamp(after) and len(original_bytes)==before.st_size
    assert pin(original_bytes)=={k:row[k] for k in ('bytes','sha256')},str(path)
    preserved_failed_refs.append(dict(path=str(path),**pin(original_bytes)))
result_path=OUT/'gates/HOST-CHECKS.json';result=json.loads(result_path.read_text())
summary=dict(schema='hepta.current116185.complete-collection-summary.v1',scope='host_only',phone_operations=0,current_version=116,
 production_inputs_count=897,original_legacy185_pass_claimed=False,source_manifest=ref(BASE/'SOURCE-MANIFEST.json'),
 actual_sdk116_dependency=ref(BASE/'SDK-DEPENDENCY.json'),host_changes=ref(BASE/'HOST-CHANGES.json'),
 production_overlay=ref(BASE/'PRODUCTION-OVERLAY.json'),
 source_inputs_unchanged=True,current_harness_case_files_unchanged=True,original_call_order_unchanged=True,
 original_failed_results_unchanged=True,original_failed_result_refs_after_full_run=preserved_failed_refs,
 canonical185_pass_claimed=False,aggregate_passed=result.get('all_pass',False),
 original185_membership_complete=[x['name']for x in result['checks']]==expected,
 actual_gates=len(result['checks']),passed_gates=sum(x['exit_code']==0 for x in result['checks']),
 failed_gates=[x for x in result['checks']if x['exit_code']!=0],validator_errors=result.get('collector_errors',[]),
 original_failfast_r11_result=ref(R/'host185-current108-369b-r11/canonical-r1/HOST-CHECKS.json'),collection_result=ref(result_path),transformation=ref(OUT/'TRANSFORMATION.json'))
(OUT/'RESULT.json').write_text(json.dumps(summary,indent=2)+'\n')
print(json.dumps(dict(result=ref(OUT/'RESULT.json'),actual=summary['actual_gates'],passed=summary['passed_gates'],
 failed=[dict(name=x['name'],exit_code=x['exit_code'])for x in summary['failed_gates']],validator_errors=len(summary['validator_errors']),
 canonical185_pass_claimed=False,aggregate_passed=summary['aggregate_passed'])))
raise SystemExit(exit_code)

