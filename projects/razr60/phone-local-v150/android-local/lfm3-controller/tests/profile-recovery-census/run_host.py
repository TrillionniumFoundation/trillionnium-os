#!/usr/bin/env python3
"""Actual pure census + existing identity gates; optional explicit old-source semantic red."""
import argparse,hashlib,json,subprocess,time
from pathlib import Path
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
DEFUNCT_FIXTURE_SHA = '8481b42312a2690dc2df994de30e68d8a09c65b276a960c4a3a976ee280763fd'
DEFUNCT_FIXTURE_FILES = ['BootstrapPresenceHost.java', 'DefunctCensusHost.java', 'defunct-fixture/actual-rows/cmdline-1.raw', 'defunct-fixture/actual-rows/cmdline-2.raw', 'defunct-fixture/actual-rows/cmdline-3.raw', 'defunct-fixture/actual-rows/stat-1.raw', 'defunct-fixture/actual-rows/stat-2.raw', 'defunct-fixture/actual-rows/stat-3.raw', 'defunct-fixture/actual-rows/stat-4.raw', 'defunct-fixture/actual-rows/stat-5.raw', 'defunct-fixture/actual-rows/stat-6.raw', 'defunct-fixture/actual-rows/status-1.raw', 'defunct-fixture/actual-rows/status-2.raw', 'defunct-fixture/actual-rows/status-3.raw', 'defunct-fixture/actual-rows/status-4.raw', 'defunct-fixture/actual-rows/status-5.raw', 'defunct-fixture/actual-rows/status-6.raw', 'defunct-fixture/component/BootstrapRecoveryKernel.java', 'defunct-fixture/original/ProfileRecoveryProcesses.java']
DEFUNCT_CASE_NAMES = ['actual_full_pair_1', 'actual_full_pair_2', 'actual_full_pair_3', 'ordinary_counts_record_as_present', 'business_closing_census_counts_record_as_present', 'helper_measurement_same_shared_classification', 'non_zombie_stat_S', 'non_zombie_stat_R', 'non_zombie_stat_D', 'non_zombie_stat_T', 'non_zombie_stat_X', 'leader_zombie_live_sibling_stat', 'leader_zombie_live_sibling_status', 'status_not_zombie', 'pf_exiting_required', 'status_reject_Kthread', 'status_reject_TracerPid', 'status_reject_FDSize', 'status_reject_PPid', 'missing_Threads', 'missing_Kthread', 'missing_State', 'missing_TracerPid', 'missing_FDSize', 'missing_PPid', 'duplicate_typed_field', 'post_read_live_sibling', 'post_read_live_state', 'uid_changed', 'start_changed', 'directory_changed', 'directory_uid_mismatch', 'status_pid_mismatch', 'status_tgid_mismatch', 'parent_changed', 'positive_broker_command_not_hidden', 'positive_generation_not_hidden', 'positive_native_worker_not_hidden', 'incomplete_nonempty_command_not_hidden', 'self_cannot_be_defunct', 'helper_self_cannot_be_defunct', 'recorded_pid_cannot_use_defunct_classification', 'recorded_original_command_required', 'deadline_unchanged']

PROCESS_EVIDENCE_KEYS_SHA = "a781bdfd85ae9d9b7104889da576149b09ed1daa2add5affd04f510adb0b3c3a"
PROCESS_EVIDENCE_PRELAUNCH_SHA = '9b7da9ddb6f0e6e03b37dbe093d6297af15f270d2ad7fe56de57786c38b79098'
PROCESS_EVIDENCE_CASE_NAMES = ["legacy_standard_exact_keys","legacy_worker_exact_keys","typed_empty_standard","typed_empty_worker","typed_standard_present","typed_worker_present","typed_long_values","typed_pid_int32_max","legacy_return_immutable","typed_return_immutable","missing_present_defunct_count","missing_present_defunct_pids","missing_present_defunct_are_absence","only_present_defunct_count","only_present_defunct_pids","only_present_defunct_are_absence","extra_legacy_key","extra_typed_key","worker_field_on_standard_legacy","worker_field_on_standard_typed","missing_worker_field_legacy","missing_worker_field_typed","negative_count","count_list_mismatch","count_exceeds_inspected","inspected_exceeds_total","zero_inspected","total_exceeds_bound","count_double","count_string","count_big_integer","inspected_double","total_string","absence_flag_true","absence_flag_string","absence_flag_number","absence_flag_null","pid_list_non_array","pid_list_null","pid_zero","pid_negative","pid_over_int32","pid_self","pid_string","pid_double","pid_float","pid_boolean","pid_null","pid_big_integer","pid_big_decimal","pid_short","duplicate_pid","descending_pid","self_zero","self_negative","self_over_int32","self_double","returned_set_has_independent_membership","returned_iteration_preserves_ascending_pids"]

def defunct_inputs(source_root):
 """Complete recorded bytes, with explicit host directory and clock ports."""
 here=Path(__file__).resolve().parent
 manifest=here/'defunct-fixture/ORIGINALS.json'
 if sha(manifest)!=DEFUNCT_FIXTURE_SHA:raise RuntimeError('Defunct fixture source map differs')
 data=json.loads(manifest.read_bytes());members={}
 if set(data['files'])!=set(DEFUNCT_FIXTURE_FILES):
  raise RuntimeError('Complete fixed defunct fixture membership differs')
 for name,row in data['files'].items():
  p=here/name
  if p.resolve()!=p or p.is_symlink() or not p.is_file() or p.stat().st_nlink!=1:
   raise RuntimeError('Regular exact defunct fixture required')
  raw=p.read_bytes()
  if len(raw)!=row['bytes'] or hashlib.sha256(raw).hexdigest()!=row['sha256']:
   raise RuntimeError('Complete defunct fixture bytes differ: '+name)
  members[name]=p
 current=source_root/'src/org/trillionnium/hepta/background/ProfileRecoveryProcesses.java'
 if sha(current)!=data['current_processes']['sha256'] or current.stat().st_size!=data['current_processes']['bytes']:
  raise RuntimeError('Actual full present-defunct producer differs')
 old=members['defunct-fixture/original/ProfileRecoveryProcesses.java']
 if sha(old)!='736ce29d462ac2a2f42ca58a1c0ace1f7ef0cf0df1081b8a4979ac968c1fa7c0':
  raise RuntimeError('Whole original counterfactual changed')
 def body(text):
  anchor='    static final class PresenceCensus {'
  if text.count(anchor)!=1:raise RuntimeError('One complete helper component required')
  start=text.index(anchor);i=text.index('{',start);depth=0;quote=None;escaped=False;line=False;block=False
  while i<len(text):
   ch=text[i];nx=text[i+1] if i+1<len(text) else ''
   if line:
    if ch=='\n':line=False
   elif block:
    if ch=='*' and nx=='/':block=False;i+=1
   elif quote:
    if escaped:escaped=False
    elif ch=='\\':escaped=True
    elif ch==quote:quote=None
   elif ch=='/' and nx=='/':line=True;i+=1
   elif ch=='/' and nx=='*':block=True;i+=1
   elif ch in ('"',"'"):quote=ch
   elif ch=='{':depth+=1
   elif ch=='}':
    depth-=1
    if depth==0:
     value=text[start:i+1]
     if hashlib.sha256(value.encode()).hexdigest()!='d859a356a70f5eb90f14c1adf91fbae9a8a1e7acdbd27732e33b14a6b94c7a5b':
      raise RuntimeError('Complete exact helper component differs')
     return value
   i+=1
  raise RuntimeError('Unclosed helper component')
 if body(members['BootstrapPresenceHost.java'].read_text())!=body(members['defunct-fixture/component/BootstrapRecoveryKernel.java'].read_text()):
  raise RuntimeError('Helper component is not complete actual producer bytes')
 return data,manifest,members

def main():
 ap=argparse.ArgumentParser()
 ap.add_argument('--source-root',type=Path,required=True)
 ap.add_argument('--candidate-root',type=Path)
 ap.add_argument('--baseline-processes',type=Path)
 ap.add_argument('--expected-processes',required=True)
 ap.add_argument('--jdk-bin',type=Path,required=True)
 ap.add_argument('--json-jar',type=Path,required=True)
 ap.add_argument('--output',type=Path,required=True)
 a=ap.parse_args();a.output.mkdir(parents=True,exist_ok=False)
 if sha(a.json_jar)!='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':raise RuntimeError('JSON jar pin differs')
 bg=a.source_root/'src/org/trillionnium/hepta/background'
 candidate=(a.candidate_root or a.source_root)/'src/org/trillionnium/hepta/background/ProfileRecoveryProcesses.java'
 if sha(candidate)!=a.expected_processes:raise RuntimeError('Candidate process source differs')
 names=['ProfileIdentity','ProfileTarget', 'ProfileNotesTarget','WindowOwnership','BrokerProtocol','PublicPermissionControllerUi','PublicOwnGroupPolicy','FixedIntentTools','BackgroundOwnedTaskPolicy','BackgroundOwnedSingleTask','ProfileTaskPolicy','ProfileTargetForeground','PublicOwnGroupPhysicalFence','PublicProfileRecentHistory','ProfileOwnedTask','ProfilePermissionTransient','ProfileDisplayCustody','ProfilePrelaunchRecovery']
 common=[bg/(n+'.java') for n in names]
 legacy=a.source_root/'tests/profile-recovery/ProfileRecoveryHostTest.java'
 test=Path(__file__).with_name('ProfileRecoveryCensusHostTest.java')
 business=test.with_name('BusinessRecoveryCensusHostTest.java')
 empty=test.with_name('EmptyCommandRowHostTest.java')
 files=common+[legacy,test,business,empty,candidate]+([a.baseline_processes] if a.baseline_processes else [])
 defunct_data,defunct_manifest,defunct_members=defunct_inputs(a.candidate_root or a.source_root)
 files += [defunct_manifest,*defunct_members.values()]

 process_evidence_test=Path(__file__).with_name('ProcessEvidenceKeysHost.java')
 if sha(process_evidence_test)!=PROCESS_EVIDENCE_KEYS_SHA or sha(bg/'ProfilePrelaunchRecovery.java')!=PROCESS_EVIDENCE_PRELAUNCH_SHA:
  raise RuntimeError('Exact current complete process-evidence validator and test required')
 files += [process_evidence_test]
 pins={str(p):sha(p) for p in files}
 result={'schema':'hepta.census-retry-host-validation.v1','all_pass':False,'phone_contacted':False,'android_runtime':False,
  'source_inputs':pins,'stages':[],'framework_proc_boundary':'synthetic; actual production census and original proof validator'}
 def run(name,argv):
  start=time.monotonic();r=subprocess.run([str(x) for x in argv],capture_output=True,timeout=45)
  (a.output/(name+'.stdout')).write_bytes(r.stdout);(a.output/(name+'.stderr')).write_bytes(r.stderr)
  result['stages'].append({'name':name,'argv':[str(x) for x in argv],'exit_code':r.returncode,
   'elapsed_s':round(time.monotonic()-start,6),'stdout_sha256':hashlib.sha256(r.stdout).hexdigest(),'stderr_sha256':hashlib.sha256(r.stderr).hexdigest()})
  return r
 def compile_sources(label,processes):
  classes=a.output/(label+'-classes');classes.mkdir()
  r=run(label+'-compile',[a.jdk_bin/'javac','--release','8','-Xlint:all,-options','-Werror','-proc:none',
   '-encoding','UTF-8','-cp',a.json_jar,'-d',classes,*common,processes,legacy,test]+([business,empty] if label=='candidate' else []))
  if r.returncode or r.stderr:raise RuntimeError(label+' compile failed')
  return str(classes)+':'+str(a.json_jar)
 def java(label,cp,klass,*args):
  return run(label,[a.jdk_bin/'java','-cp',cp,'org.trillionnium.hepta.background.'+klass,*args])
 try:
  if a.baseline_processes:
   if sha(a.baseline_processes)!='53d9aae0dbbd136d95b3ce3f2a468f30b1781e3c48d541614513384e1f9fa1c1':raise RuntimeError('Explicit original baseline pin differs')
   oldcp=compile_sources('baseline',a.baseline_processes)
   r=java('baseline-one-vanished',oldcp,'ProfileRecoveryCensusHostTest','one-vanished')
   old=json.loads(r.stdout)
   if not(r.returncode==1 and not r.stderr and old['passed'] is False and old['observed_recovery'] is False
    and old['enumerations']==1 and old['typed_process_gone_available'] is False and old['error_type']=='java.io.IOException'):
    raise RuntimeError('Old semantic-red result differs')
   result['baseline_red']=old
  cp=compile_sources('candidate',candidate)
  r=java('candidate-one-vanished',cp,'ProfileRecoveryCensusHostTest','one-vanished')
  one=json.loads(r.stdout)
  if r.returncode or r.stderr or one['passed'] is not True or one['enumerations']!=2 or one['typed_process_gone_available'] is not True:
   raise RuntimeError('Candidate one-disappearance case failed')
  result['candidate_green']=one
  r=java('candidate-census',cp,'ProfileRecoveryCensusHostTest')
  census=json.loads(r.stdout)
  if r.returncode or r.stderr or census['passed'] is not True:raise RuntimeError('Census boundary gate failed')
  result['census']=census
  r=java('business-census',cp,'BusinessRecoveryCensusHostTest')
  business=json.loads(r.stdout)
  if r.returncode or r.stderr or business.get('passed') is not True:raise RuntimeError('Business census cases failed')
  result['business_census']=business
  r=java('empty-command-complete-rows',cp,'EmptyCommandRowHostTest')
  empty_rows=json.loads(r.stdout)
  if r.returncode or r.stderr or empty_rows.get('passed') is not True:raise RuntimeError('Empty-command complete-row gate failed')
  result['empty_command_rows']=empty_rows
  r=java('candidate-legacy',cp,'ProfileRecoveryHostTest')
  legacy_result=json.loads(r.stdout)
  if r.returncode or r.stderr or legacy_result['passed'] is not True:raise RuntimeError('Existing identity/proof gate failed')
  result['legacy']=legacy_result
  # Preserve every original stage above. The new current test uses the same
  # actual candidate classpath; the complete086 class is isolated counterfactual.
  defunct_classes=a.output/'defunct-classes';defunct_classes.mkdir()
  r=run('defunct-compile-current',[a.jdk_bin/'javac','--release','8','-proc:none','-sourcepath','',
       '-Xlint:all,-options','-Werror','-encoding','UTF-8','-cp',cp,'-d',defunct_classes,
       defunct_members['BootstrapPresenceHost.java'],defunct_members['DefunctCensusHost.java']])
  if r.returncode or r.stderr:raise RuntimeError('Current defunct fixture compile failed')
  rows_dir=Path(__file__).resolve().parent/'defunct-fixture/actual-rows'
  defunct_cp=str(defunct_classes)+':'+cp
  r=java('defunct-current',defunct_cp,'DefunctCensusHost',str(rows_dir))
  observed=json.loads(r.stdout)
  if (r.returncode or r.stderr or observed.get('passed') is not True or
      observed.get('case_count')!=44 or observed.get('assertions')!=67 or
      [x.get('case') for x in observed.get('cases',[])]!=DEFUNCT_CASE_NAMES or
      not all(x.get('passed') is True for x in observed['cases']) or
      observed.get('actual_rows_full_bytes') is not True or observed.get('fake_directory_and_clock_ports') is not True or
      observed.get('phone_operations')!=0 or observed.get('signal_operations')!=0 or observed.get('device_qualification') is not False):
   raise RuntimeError('Complete44 present-defunct current cases failed')
  result['present_defunct']=observed
  old_classes=a.output/'defunct-original-classes';old_classes.mkdir()
  old_processes=defunct_members['defunct-fixture/original/ProfileRecoveryProcesses.java']
  r=run('defunct-compile-original',[a.jdk_bin/'javac','--release','8','-proc:none','-sourcepath','',
       '-Xlint:all,-options','-Werror','-encoding','UTF-8','-cp',cp,'-d',old_classes,old_processes])
  if r.returncode or r.stderr:raise RuntimeError('Whole original counterfactual compile failed')
  r=java('defunct-original-failure',str(old_classes)+':'+defunct_cp,'DefunctCensusHost',str(rows_dir),'--original')
  counterfactual=json.loads(r.stdout)
  if r.returncode or r.stderr or counterfactual!=dict(passed=True,cases=2,assertions=4,original_failure_reproduced=True):
   raise RuntimeError('Whole original empty-command failure differs')
  result['present_defunct_original']=counterfactual
  result['present_defunct_source']=dict(
      fixture_manifest=str(defunct_manifest),fixture_manifest_sha256=sha(defunct_manifest),
      current_full_processes=str(candidate),current_full_processes_sha256=sha(candidate),
      original_counterfactual=str(old_processes),original_counterfactual_sha256=sha(old_processes),
      complete_helper_component_sha256='d859a356a70f5eb90f14c1adf91fbae9a8a1e7acdbd27732e33b14a6b94c7a5b',
      helper_component_is_application_production=False,
      original_eighteen_measurement_cases_executed=False,recorded_proc_row_files=15,
      current_classpath=defunct_cp,counterfactual_classpath=str(old_classes)+':'+defunct_cp,
      defunct_rows_are_absence=False,phone_operations=0)
  process_evidence_classes=a.output/'process-evidence-classes';process_evidence_classes.mkdir()
  r=run('process-evidence-compile-current',[a.jdk_bin/'javac','--release','8','-proc:none','-sourcepath','',
       '-Xlint:all,-options','-Werror','-encoding','UTF-8','-cp',cp,'-d',process_evidence_classes,process_evidence_test])
  if r.returncode or r.stderr:raise RuntimeError('Current complete process-evidence validator test compile failed')
  r=java('process-evidence-keys',str(process_evidence_classes)+':'+cp,'ProcessEvidenceKeysHost')
  evidence_keys=json.loads(r.stdout)
  if (r.returncode or r.stderr or evidence_keys.get('schema')!='hepta.process-evidence-keys-host.v1' or
      evidence_keys.get('passed') is not True or evidence_keys.get('case_count')!=59 or evidence_keys.get('assertions')!=59 or
      [x.get('case') for x in evidence_keys.get('cases',[])]!=PROCESS_EVIDENCE_CASE_NAMES or
      not all(x.get('passed') is True for x in evidence_keys['cases']) or
      evidence_keys.get('actual_complete_validator_compiled') is not True or
      evidence_keys.get('legacy_value_validation_claimed') is not False or
      evidence_keys.get('present_defunct_are_absence') is not False or
      evidence_keys.get('device_qualification') is not False or evidence_keys.get('phone_operations')!=0 or
      evidence_keys.get('signal_operations')!=0):
   raise RuntimeError('Complete59 closed process-evidence cases failed')
  result['process_evidence_keys']=evidence_keys
  result['source_inputs_unchanged']=pins=={str(p):sha(p) for p in files}
  if not result['source_inputs_unchanged']:raise RuntimeError('Source changed during host checks')
  result['all_pass']=True
 except Exception as error:result['error']=type(error).__name__+': '+str(error)
 (a.output/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
 print(json.dumps({'all_pass':result['all_pass'],'result':str(a.output/'RESULT.json'),
  'result_sha256':sha(a.output/'RESULT.json'),'census':result.get('census'),'legacy':result.get('legacy'),'error':result.get('error')},indent=2))
 return 0 if result['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
