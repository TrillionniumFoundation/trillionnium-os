"""Prepare an independent actual119 HOST-only full185 source closure."""
from pathlib import Path, PurePosixPath
import ast, base64, difflib, hashlib, io, json, os, runpy, shutil, sys, zipfile

R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
B=Path('/home/qq/hepta-razr-root1876-20261129')
R118=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
OLD=R118/'hostfix-r4'
FIRST=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r1')
SECOND=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r2')
F=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r3')
EXPECTED_HOST_PATHS=['tests/current116-fixture-closure/initial_child.py', 'tests/exact-admission/prepare_fixture.py', 'tests/gemma4-visual/run_host.py', 'tests/native-app/legacy-boundary/prepare_search_pure.py', 'tests/native-calendar-final-input/run_action_host.py', 'tests/native-ctrip-form-history-evidence/run_host.py', 'tests/native-ctrip-form-observation/run_observer_host.py', 'tests/native-ctrip-form-observation/run_phone_host.py', 'tests/native-ctrip-form-observation/run_pure_host.py', 'tests/native-ctrip-home-observation/run_host.py', 'tests/native-ctrip-post-effect-read/run_host.py', 'tests/native-form-history-actions/run_host.py', 'tests/native-xiaomi-home-observation/run_host.py', 'tests/native-xiaomi-home-observation/run_phone_host.py', 'tests/native-xiaomi-initial-census-diagnostics/run_host.py', 'tests/native-xiaomi-ordinary-preview/run_host.py', 'tests/observation-diagnostics/run_host.py', 'tests/observation-pipeline/run_host_tests.py', 'tests/profile-permission-ui/run_host.py', 'tests/qualification-scope/prepare_fixture.py', 'tests/source089-qualification/ui_current090.py', 'tests/xiaomi-vl-auto/run_host.py', 'tools/current114_mobi_component.py', 'tools/current114_provenance.py', 'tools/current114_sdk.py', 'tools/current115_host_provenance.py', 'tools/host_gate083.py', 'tools/host_gate085.py', 'tools/host_gate086.py', 'tools/host_gate087.py', 'tools/phone076_checks.py', 'tools/private_write_timing_checks.py']
S=F/'source'
def need(v,m):
 if not v: raise RuntimeError(m)
def pin(raw): return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def read(p, expected=None):
 p=Path(p);need(p.is_absolute() and p.resolve(strict=True)==p and p.is_file() and not p.is_symlink() and p.stat().st_nlink==1,'whole regular original file required: '+str(p))
 before=p.stat();raw=p.read_bytes();after=p.stat();need((before.st_dev,before.st_ino,before.st_size,before.st_mtime_ns,before.st_ctime_ns)==(after.st_dev,after.st_ino,after.st_size,after.st_mtime_ns,after.st_ctime_ns),'concurrent original mutation')
 if expected is not None: need(pin(raw)==expected,'whole original file pin: '+str(p))
 return raw
def ref(p): return dict(path=str(p),**pin(read(p)))
def save(p,v):
 raw=v if isinstance(v,bytes) else (json.dumps(v,sort_keys=True,indent=2)+'\n').encode();p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as stream: stream.write(raw);stream.flush();os.fsync(stream.fileno())
 return ref(p)
def snapshot(root):
 rows=[]
 for p in sorted(root.rglob('*')):
  need(not p.is_symlink(),'no source symlinks')
  if p.is_file(): rows.append(dict(path=p.relative_to(root).as_posix(),**pin(read(p))))
 return rows
def sequential_diff(old,new):
 a=old.decode();b=new.decode();al=a.splitlines(keepends=True);bl=b.splitlines(keepends=True);ao=[0];bo=[0]
 for line in al:ao.append(ao[-1]+len(line))
 for line in bl:bo.append(bo[-1]+len(line))
 edits=[]
 for tag,i,j,k,l in reversed(difflib.SequenceMatcher(None,al,bl,autojunk=False).get_opcodes()):
  if tag!='equal': edits.append(dict(before=a[ao[i]:ao[j]],after=b[bo[k]:bo[l]],count=1,offset_before=ao[i],offset_after=ao[i]))
 forward=a
 for e in edits:
  at=e['offset_before'];need(forward[at:at+len(e['before'])]==e['before'],'whole forward position');forward=forward[:at]+e['after']+forward[at+len(e['before']):]
 need(forward==b,'whole candidate forward')
 inverse=b
 for e in reversed(edits):
  at=e['offset_after'];need(inverse[at:at+len(e['after'])]==e['after'],'whole inverse position');inverse=inverse[:at]+e['before']+inverse[at+len(e['after']):]
 need(inverse==a,'whole original restored')
 return edits

os.umask(0o077);need(os.getuid()==1000 and not F.exists(),'ordinary host UID and new independent119 root')
payload=json.loads(sys.stdin.buffer.read());need(set(payload)=={'bundle','bundle_pin','author','author_pin'},'closed preparation payload')
bundle=base64.b64decode(payload['bundle'],validate=True);author=base64.b64decode(payload['author'],validate=True)
need(pin(bundle)==payload['bundle_pin'] and pin(author)==payload['author_pin'],'whole author/bundle transport pins')
compiler_path=R/'COMPILER-SOURCE-MANIFEST.json'
compiler_raw=read(compiler_path,dict(bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf'));compiler=json.loads(compiler_raw)
need(compiler['schema']=='hepta.candidate119.complete-compiler-source-manifest.v1' and compiler['candidate_version_code']==119 and len(compiler['files'])==3867 and len(compiler['production_inputs'])==900 and compiler['tree_sha256']=='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c','actual full119 compiler manifest')
before=snapshot(R/'source');need(before==compiler['files'],'every actual frozen119 source byte')
old_manifest_path=OLD/'SOURCE-MANIFEST.json';old_manifest=json.loads(read(old_manifest_path,dict(bytes=974247,sha256='bb45d3ea2be936d035698c786e874b63cb0061cb1a2945efb3d655d9e26b8058')))
old_before=snapshot(OLD/'source')
old_cache=dict(path='tools/__pycache__/host_external_inputs.cpython-314.pyc',bytes=34059,sha256='3004ee857e335a9caff96afd6289d4ce5dcbfbca6267bf5ae66e52986dc4bc88')
need([r for r in old_before if r['path']!=old_cache['path']]==old_manifest['files'] and [r for r in old_before if r['path']==old_cache['path']]==[old_cache],'all3864 historical input bytes plus sole observed postrun cache')
old_changes_path=OLD/'HOST-CHANGES.json';old_changes=json.loads(read(old_changes_path,dict(bytes=55779,sha256='537dd1808e4dccc9a3f9738ff44a3c0d19f963fff487a7e79ca38f02b0a8751f')))
old_rows={r['path']:r for r in old_changes['changes']};need(len(old_rows)==16,'exact historical16 helper set')
old_pass_path=OLD/'full185-run-r1/RESULT.json';old_pass=json.loads(read(old_pass_path,dict(bytes=2707,sha256='b7791d3c80f872b9e0c9500e31ebfd38b685b489593372cd943ca3986f70b46d')))
need(old_pass['passed'] is True and old_pass['actual_gates']==old_pass['passed_gates']==185 and not old_pass['validator_errors'],'actual118 full185 historical pass retained separately')
failures=list(old_manifest['original_failed_results'])
initial_failed_job=Path('/home/qq/.local/state/hepta-runtime-mac-worker/jobs/1a23cdb5205-e37d-5f03')
read(initial_failed_job/'stderr.log',dict(bytes=494,sha256='e88daa95d6f52fccc57f2b0a35dc2d681581fde4f023790b52a904abcc351bcb'))
read(initial_failed_job/'stdout.log',dict(bytes=0,sha256='e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'))
failures.extend([ref(initial_failed_job/'stdout.log'),ref(initial_failed_job/'stderr.log')])
count_failed_job=Path('/home/qq/.local/state/hepta-runtime-mac-worker/jobs/1a23cf29336-e37d-60a5')
read(count_failed_job/'stderr.log',dict(bytes=979,sha256='e87ddf2afd65441642f9e8ac2dad8ca93249a5c6c8307273f8927d1dee2e6997'))
read(count_failed_job/'stdout.log',dict(bytes=0,sha256='e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'))
failures.extend([ref(count_failed_job/'stdout.log'),ref(count_failed_job/'stderr.log')])
first_out=FIRST/'full185-run-r1';first_gates=first_out/'collection/gates'
first_outer_path=first_out/'RESULT.json';first_outer=json.loads(read(first_outer_path,dict(bytes=1971,sha256='31a284780684feed0ddea68b248700109e2d1727d2dd5e53da43d52ced50db56')))
need(first_outer['passed'] is False and first_outer['exit_code']==1 and first_outer['source_unchanged'] is True,'actual119 first failed run retained')
first_checks_path=first_gates/'HOST-CHECKS.json';first_checks=json.loads(read(first_checks_path,dict(bytes=991347,sha256='a35f544b503f883c2cbe63ff2f2358507e606e88af45435eb1996057bdf9e040')))
need(len(first_checks['checks'])==185 and sum(r['exit_code']==0 for r in first_checks['checks'])==100 and len(first_checks['collector_errors'])==35 and first_checks['all_pass'] is False,'actual185 first run100pass85fail35validator errors')
first_refs=[ref(first_outer_path),ref(first_checks_path),ref(first_gates/'COLLECTION-PROGRESS.json'),ref(first_out/'docker.stdout'),ref(first_out/'docker.stderr'),ref(FIRST/'SOURCE-MANIFEST.json'),ref(FIRST/'HOST-CHANGES.json'),ref(FIRST/'HOST-REPAIR-PROOF.json'),ref(FIRST/'SDK-DEPENDENCY.json'),ref(FIRST/'author/COLLECTOR119-BINDINGS.json'),ref(FIRST/'author/collect_current119_full185.py')]
first_missing=[]
for row in first_checks['checks']:
 for stream in ('stdout','stderr'):
  p=first_gates/(row['name']+'.'+stream);r=ref(p)
  need(r['bytes']==row[stream+'_bytes'] and r['sha256']==row[stream+'_sha256'],'every actual first-run gate stream')
  first_refs.append(r)
 result=first_gates/row['name']/'RESULT.json'
 if result.exists():first_refs.append(ref(result))
 else:first_missing.append(str(result))
need(not (first_out/'collection/RESULT.json').exists(),'first-run inner summary was never produced')
first_missing.append(str(first_out/'collection/RESULT.json'))
known={r['path'] for r in failures}
failures.extend(r for r in first_refs if r['path'] not in known)
first_evidence=dict(schema='hepta.current119.actual-failed185-preservation.v1',outer=ref(first_outer_path),host_checks=ref(first_checks_path),actual_gates=185,passed_gates=100,failed_gates=85,validator_errors=35,complete_streams=370,all_refs=first_refs,missing_child_results=first_missing,original_failed_inner_created=False,phone_operations=0)
second_manifest_path=SECOND/'SOURCE-MANIFEST.json';second_manifest=json.loads(read(second_manifest_path,dict(bytes=1097335,sha256='f8c69f08a785ba86b4c6a2285b9ce339cae22b8504a81edd09ac80310f71b399')))
second_before=snapshot(SECOND/'source');need(second_before==second_manifest['files'],'entire unchanged failed r2 source')
second_out=SECOND/'full185-run-r1';second_gates=second_out/'collection/gates'
second_outer_path=second_out/'RESULT.json';second_outer=json.loads(read(second_outer_path,dict(bytes=4806,sha256='83d054d27d3775ba24c5b0c10761b3cbedc50f2de1b212cdf393841df0a05098')))
second_inner_path=second_out/'collection/RESULT.json';second_inner=json.loads(read(second_inner_path,dict(bytes=154848,sha256='99d02a10e88427064c40e566b49bf61050a59a4c4426514c416f538dc0a25909')))
need(second_outer['passed'] is False and second_outer['exit_code']==1 and second_outer['source_unchanged'] is True and second_outer['actual_gates']==185 and second_outer['passed_gates']==183 and len(second_outer['validator_errors'])==8 and second_outer['collection_result']==ref(second_inner_path),'actual r2 failed185 outer and complete inner')
need(second_inner['aggregate_passed'] is False and second_inner['actual_gates']==185 and second_inner['passed_gates']==183 and len(second_inner['validator_errors'])==8 and [row['name']for row in second_inner['failed_gates']]==['native-xiaomi-ordinary-preview','native-ctrip-post-effect-read'],'exact actual second-run183/185 and two failures')
second_checks_path=second_gates/'HOST-CHECKS.json';second_checks=json.loads(read(second_checks_path,dict(bytes=1188427,sha256='f39cba5a1510fcb4bba0896dff387bc94e4c787781d8d8b07ec9d5461721734c')))
need(len(second_checks['checks'])==185 and sum(row['exit_code']==0 for row in second_checks['checks'])==183 and len(second_checks['collector_errors'])==8 and second_checks['all_pass'] is False,'exact r2 full185 checks')
second_refs=[ref(second_outer_path),ref(second_inner_path),ref(second_checks_path),ref(second_gates/'COLLECTION-PROGRESS.json'),ref(second_out/'docker.stdout'),ref(second_out/'docker.stderr'),ref(second_manifest_path),ref(SECOND/'HOST-CHANGES.json'),ref(SECOND/'HOST-REPAIR-PROOF.json'),ref(SECOND/'SDK-DEPENDENCY.json'),ref(SECOND/'PRIOR-FAILURE-EVIDENCE.json'),ref(SECOND/'author/COLLECTOR119-BINDINGS.json'),ref(SECOND/'author/collect_current119_full185.py')]
second_missing=[]
for row in second_checks['checks']:
 for stream in ('stdout','stderr'):
  stream_path=second_gates/(row['name']+'.'+stream);stream_ref=ref(stream_path)
  need(stream_ref['bytes']==row[stream+'_bytes'] and stream_ref['sha256']==row[stream+'_sha256'],'every actual r2 original gate stream')
  second_refs.append(stream_ref)
 result_path=second_gates/row['name']/'RESULT.json'
 if result_path.exists():second_refs.append(ref(result_path))
 else:second_missing.append(str(result_path))
known={row['path']for row in failures};failures.extend(row for row in second_refs if row['path']not in known)
second_evidence=dict(schema='hepta.current119.actual-failed185-preservation.v1',outer=ref(second_outer_path),inner=ref(second_inner_path),host_checks=ref(second_checks_path),actual_gates=185,passed_gates=183,failed_gates=2,validator_errors=8,complete_streams=370,all_refs=second_refs,missing_child_results=second_missing,original_failed_inner_created=True,phone_operations=0)
for row in failures: need(ref(Path(row['path']))==row,'all original failed artifacts retained')
prior_path=OLD/'PRIOR-FAILURE-EVIDENCE-final-r2.json';prior=json.loads(read(prior_path,dict(bytes=28931,sha256='78e0fc9fbb19c48200a78e19340adcec2afc5081d190dbc588af4fb25b159303')))
missing=list(prior['missing_child_results'])+first_missing+second_missing;need(all(not Path(p).exists() for p in missing),'old missing child results stay absent')
F.mkdir(mode=0o700);save(F/'author/prepare119_host185.py',author);save(F/'author/HOST119-PAYLOAD.zip',bundle)
members={}
with zipfile.ZipFile(io.BytesIO(bundle)) as z:
 need(len(z.namelist())==len(set(z.namelist())),'unique payload members')
 for name in z.namelist():
  p=PurePosixPath(name);need(not p.is_absolute() and all(part not in ('','..','.') for part in p.parts) and not name.endswith('/'),'closed relative bundle members')
  need(name.startswith(('overlay/','author/','proofs/')),'only explicit source/proof/author members')
  members[name]=z.read(name)
need({n[8:] for n in members if n.startswith('overlay/')}==set(EXPECTED_HOST_PATHS),'exact32 reviewed HOST helper paths')
shutil.copytree(R/'source',S,copy_function=shutil.copy2)
production={r['path'] for r in compiler['production_inputs']};need(not production.intersection(EXPECTED_HOST_PATHS),'all HOST helpers outside production compiler inputs')
changes=[];incremental=[]
for relative in EXPECTED_HOST_PATHS:
 current=read(R/'source'/relative);old_row=old_rows.get(relative)
 if old_row is not None:need(pin(current)==old_row['original'],'119 compiler retains original historical HOST input')
 historical=read(OLD/'source'/relative)
 need(pin(historical)==(old_row['candidate'] if old_row is not None else pin(current)),'old passing HOST helper identity')
 target=members['overlay/'+relative];ast.parse(target.decode(),filename=relative)
 (S/relative).write_bytes(target)
 changes.append(dict(path=relative,original=pin(current),candidate=pin(target),edits=sequential_diff(current,target),whole_original_restored=True))
 if historical!=target:incremental.append(dict(path=relative,original=pin(historical),candidate=pin(target),edits=sequential_diff(historical,target),whole_original_restored=True))
for name,raw in members.items():
 if not name.startswith('overlay/'): save(F/name,raw)
delta=json.loads(read(F/'proofs/SOURCE119-TO118.json',dict(bytes=42887,sha256='e8cd4b23b8c18d242ac55193e53ab4f31ed918a53d613db83a7e7baf0de41721')))
namespace=runpy.run_path(str(S/'tools/current114_provenance.py'));rows=namespace['_CURRENT119'];need(len(rows)==9 and sum(r['new_file'] for r in rows)==3,'closed actual9-member production delta')
qualifications=[]
for row in rows:
 raw=read(S/row['path'],row['candidate'])
 if row['new_file']:
  need(not (R118/'package-source'/row['path']).exists(),'actual new119 class has no invented predecessor')
  result,proof=namespace['candidate119_predecessor'](raw,row['path'],optional=True);need(result==raw and proof is None,'new class remains actual119 compiler member')
  qualifications.append(dict(path=row['path'],new_class=True,historical_predecessor_created=False))
 else:
  previous,proof=namespace['candidate119_predecessor'](raw,row['path']);need(previous==read(R118/'package-source'/row['path'],row['original']),'real complete118 predecessor bytes')
  qualifications.append(dict(path=row['path'],new_class=False,proof=proof))
sdk=runpy.run_path(str(S/'tools/current114_sdk.py'))['load'](S);sdk_ref=save(F/'SDK-DEPENDENCY.json',sdk.receipt())
need(sdk.receipt()['candidate_version']==119 and sdk.receipt()['complete_sdk_production_classes']==1263,'actual119 full SDK execution closure')
change_ref=save(F/'HOST-CHANGES.json',dict(schema='hepta.current119.host-only-binding-delta.v1',complete_compiler_manifest=ref(compiler_path),changes=changes,no_assertions_removed=True,no_production_changes=True,phone_operations=0))
repair_ref=save(F/'HOST-REPAIR-PROOF.json',dict(schema='hepta.current119.host-binding-preparation.v1',first119_failed185_source_manifest=ref(FIRST/'SOURCE-MANIFEST.json'),second119_failed185_source_manifest=ref(second_manifest_path),remaining_host_repairs=ref(F/'proofs/HOSTFIX119-R3-DELTA.json'),reviewed_host_paths=EXPECTED_HOST_PATHS,prior_passing118_manifest=ref(old_manifest_path),prior_host_changes=ref(old_changes_path),prior_host_repair_proof=ref(OLD/'HOST-REPAIR-PROOF.json'),prior118_actual_full185=ref(old_pass_path),all_900_production_inputs_unchanged=True,original_java_tests_changed=False,original_java_templates_changed=False,historical118_unqualified_postrun_cache=old_cache,historical118_cache_not_executed=True,initial_preparation_failed_before_source_copy=True,cumulative_host_changes=change_ref,incremental119_host_changes=incremental,production_qualification_copy_only=True,production_source_delta=ref(F/'proofs/SOURCE119-TO118.json'),actual_source_qualifications=qualifications,full_sdk_dependency=sdk_ref,phone_operations=0))
first_evidence_ref=save(F/'FIRST119-FAILED185-EVIDENCE.json',first_evidence)
second_evidence_ref=save(F/'SECOND119-FAILED185-EVIDENCE.json',second_evidence)
prior_ref=save(F/'PRIOR-FAILURE-EVIDENCE.json',dict(schema='hepta.current119.inherited-original-failure-evidence.v1',first119_failed185=first_evidence_ref,second119_failed185=second_evidence_ref,inherited_prior=ref(prior_path),all_pinned_original_artifacts=failures,missing_child_results=missing,historical118_full185_pass=ref(old_pass_path),historical118_pass_is_not119_acceptance=True,phone_operations=0))
overlay_ref=save(F/'PRODUCTION-OVERLAY.json',dict(schema='hepta.current119.complete-sdk-execution.v1',production_overlays=[],android_ports=[],source_manifest=ref(compiler_path),actual_sdk119_dependency=sdk_ref,full_sdk_classes=1263,production_inputs=900,actual119_source_compiled=True,source_qualification_is_detached_copy_only=True,phone_operations=0))
files=snapshot(S);need(len(files)==3867,'full source file count remains3867')
current={r['path']:r for r in files};original={r['path']:r for r in compiler['files']}
need({p for p in current if current[p]!=original[p]}==set(EXPECTED_HOST_PATHS),'only exact32 HOST helper modifications')
for row in compiler['production_inputs']:need(current[row['path']]==original[row['path']],'every real119 production byte unchanged')
manifest=dict(schema='hepta.current119.complete-host-source-freeze.v1',version_code=119,version_name='0.119.0',source_root=str(S),files=files,file_count=3867,production_inputs_count=900,production_inputs=compiler['production_inputs'],tree_sha256=hashlib.sha256(json.dumps(files,sort_keys=True,separators=(',',':')).encode()).hexdigest(),actual_compiler_source_manifest=ref(compiler_path),actual_sdk119_dependency=sdk_ref,host_changes=change_ref,host_repair_proof=repair_ref,production_overlay=overlay_ref,original_failed_results=failures,prior_failure_evidence=prior_ref,historical118_full185_pass=ref(old_pass_path),phone_operations=0)
manifest_ref=save(F/'SOURCE-MANIFEST.json',manifest)
need(snapshot(R/'source')==before and snapshot(OLD/'source')==old_before and snapshot(SECOND/'source')==second_before,'all immutable119/118 and prior r2 sources unchanged')
for row in failures:need(ref(Path(row['path']))==row,'old failure evidence not changed')
need(all(not Path(p).exists() for p in missing),'old missing children remain absent')
result=dict(schema='hepta.current119.host185.preparation.v1',passed=True,source_manifest=manifest_ref,host_changes=change_ref,repair_proof=repair_ref,source_files=3867,production_inputs=900,production_classes=1263,host_changed_files=32,production_changes=0,original_sources_unchanged=True,full185_pass_claimed=False,phone_operations=0)
rr=save(F/'PREPARE-RESULT.json',result);print(json.dumps(dict(result=rr,**result)),flush=True)
