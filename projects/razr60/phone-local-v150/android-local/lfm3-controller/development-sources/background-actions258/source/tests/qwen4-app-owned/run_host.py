#!/usr/bin/env python3
"""Qualify the frozen Qwen4 component using complete product classes and explicit host IO."""
import argparse,hashlib,json,pathlib,subprocess,zipfile
def pin(p):return {'path':str(p),'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()}
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 for name in ('compiled-app','java-home','android-jar','json-jar','header-jar','template','runtime-config','out'):
  ap.add_argument('--'+name,required=True,type=pathlib.Path)
 ap.add_argument('--runtime-jar',action='append',required=True,type=pathlib.Path)
 a=ap.parse_args();a.out=a.out.resolve();a.out.mkdir(parents=True,exist_ok=False)
 for name in ('classes','tmp','fixture-cases','recovery-cases','journal-cases'):(a.out/name).mkdir()
 root=pathlib.Path(__file__).resolve().parent;sources=sorted((root/'src').rglob('*.java'))
 inputs=[pin(p)for p in [*sources,a.compiled_app,a.android_jar,a.json_jar,a.header_jar,*a.runtime_jar,a.template,a.runtime_config]]
 report={'schema':'hepta.qwen4-full-component-public-host.v1','passed':False,'phone_operations':0,
  'actual_31GB_payload_read':False,'Android_UID_SELinux_or_NPU_executed':False,'stages':[],'inputs':inputs,'outputs':{}}
 def run(label,argv):
  argv=list(map(str,argv));p=subprocess.run(argv,capture_output=True,timeout=180)
  (a.out/(label+'.stdout')).write_bytes(p.stdout);(a.out/(label+'.stderr')).write_bytes(p.stderr)
  report['stages'].append({'label':label,'argv':argv,'exit_code':p.returncode,'stdout':pin(a.out/(label+'.stdout')),'stderr':pin(a.out/(label+'.stderr'))})
  if p.returncode:raise RuntimeError(label+' failed; original output retained')
  return p.stdout.decode()
 try:
  if len(sources)!=10:raise ValueError('exact original ten test/helper source files required')
  cp=':'.join(map(str,[a.compiled_app,a.android_jar,a.header_jar,*a.runtime_jar,a.json_jar]))
  run('compile-original-component-tests',[a.java_home/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',a.out/'classes',*sources])
  names={p.relative_to(a.out/'classes').as_posix()for p in(a.out/'classes').rglob('*.class')}
  with zipfile.ZipFile(a.compiled_app)as z:
   if names.intersection(z.namelist()):raise ValueError('test classes cannot replace production classes')
  tcp=str(a.out/'classes')+':'+cp
  entries=[
   ('qwen4-manager-handoff-authority-fixtures','org.trillionnium.hepta.local.Qwen4HandoffAuthorityFixtures',[a.out/'handoff-authorities'],None),
   ('qwen4-manager-bridge-storage-handoff','org.trillionnium.hepta.mobi048.Qwen4ManagerBridgeHandoffHostTest',[a.out/'journal-cases',a.out/'handoff-authorities'],30),
   ('qwen4-real-files-io','org.trillionnium.hepta.mobi048.Qwen4FileComponentsHostTest',[a.out/'fixture-cases',a.template,a.out/'IO-RESULT.json'],89),
   ('qwen4-prior-journal-and-disk','org.trillionnium.hepta.mobi048.Qwen4PriorJournalDiskHostTest',[a.out/'journal-cases'],35),
   ('qwen4-sidecar-recovery','org.trillionnium.hepta.mobi048.Qwen4ModelRecoveryHostTest',[a.out/'recovery-cases'],38),
   ('qwen4-session-native-error-cleanup','org.trillionnium.hepta.mobi048.Qwen4TextSessionHostTest',[a.template,a.runtime_config,a.out/'SESSION-RESULT.json'],94),
   ('qwen4-terminal-and-release','org.trillionnium.hepta.local.Qwen4AppSessionContractTest',[],63),
   ('qwen4-owner-recovery-census','org.trillionnium.hepta.local.Qwen4RecoveryQualificationTest',[],219),
   ('qwen4-actual-host-pipe','org.trillionnium.hepta.mobi048.Qwen4AppOwnedPipeProtocolTest',[],13)]
  for label,entry,args,count in entries:
   text=run(label,[a.java_home/'bin/java','-Djava.io.tmpdir='+str(a.out/'tmp'),'-cp',tcp,entry,*args]);report['outputs'][label]=text
   if text.startswith('{'):
    value=json.loads(text)
    if value.get('passed')is not True or(count is not None and value.get('checks')!=count):raise ValueError(label+' original checks differ')
   elif count is None or not text.startswith('PASS '+str(count)+' '):raise ValueError(label+' original checks differ')
  if any(pin(pathlib.Path(r['path']))!=r for r in inputs):raise ValueError('qualification input changed')
  report.update(passed=True,inputs_unchanged=True,production_class_override=False)
 except BaseException as e:report['error']=repr(e)
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps({'passed':report['passed'],'result':pin(a.out/'RESULT.json')}))
 return 0 if report['passed']else 1
if __name__=='__main__':raise SystemExit(main())
