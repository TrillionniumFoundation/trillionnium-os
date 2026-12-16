#!/usr/bin/env python3
"""Actual current-code HOST regression; no phone commands or Android input."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile,shutil,sys
def sha(p):return hashlib.sha256(pathlib.Path(p).read_bytes()).hexdigest()
def pin(p):
 p=pathlib.Path(p);return {'path':str(p),'bytes':p.stat().st_size,'sha256':sha(p)}
def main():
 ap=argparse.ArgumentParser()
 ap.add_argument('--source',required=True);ap.add_argument('--baseline-jar',required=True)
 ap.add_argument('--candidate-jar');ap.add_argument('--toolchain',required=True)
 ap.add_argument('--task',required=True);ap.add_argument('--old-task',required=True);ap.add_argument('--out',required=True)
 a=ap.parse_args();S=pathlib.Path(a.source).resolve();R=pathlib.Path(a.out).resolve();T=pathlib.Path(a.toolchain).resolve()
 B=pathlib.Path('/home/qq/hepta-razr-803165-20261210')
 if R.exists():raise RuntimeError('Output must be a new directory; preserve prior execution evidence')
 if B not in R.parents or S==R or S in R.parents:raise RuntimeError('Output outside new 187 qualification area')
 R.mkdir(parents=True);(R/'tmp').mkdir()
 baseline=pathlib.Path(a.baseline_jar).resolve()
 if sha(baseline)!='9c50250938d50e0abefa3edf4047e69dcecdd933d2cc2b2c607d30822e2131b5':raise RuntimeError('186 baseline identity')
 task=pathlib.Path(a.task).resolve();oldtask=pathlib.Path(a.old_task).resolve()
 inputs=[baseline,task/'step-04-action.json',task/'result.json',task/'native-calendar-input-attempt.json']
 if sha(task/'step-04-action.json')!='019b0ade28b631f20ffe4bda8b56d1f436563e7cc63b486890efeab96b89101c':raise RuntimeError('Actual raw input identity')
 dep=[T/'json-20240303.jar',T/'android-36/android.jar',T/'extra-recovery-r1/compile-only-window-infos.jar',
      T/'compile-dependencies/kotlin-stdlib-2.1.0.jar',T/'compile-dependencies/annotations-23.0.0.jar',
      T/'compile-dependencies/onnxruntime-android-1.21.1.jar',
      T/'dex-recovery-r4/ocr-dex-derived-host-only.jar',T/'dex-recovery-r4/opencv-dex-derived-host-only.jar']
 java=T/'jdk-17.0.21+9/bin/java';javac=T/'jdk-17.0.21+9/bin/javac'
 for p in inputs+dep+[java,javac]:
  if not p.is_file():raise FileNotFoundError(p)
 report={'schema':'hepta.topmost-owned-calendar-host-qualification.v1','passed':False,
  'phone_operations':0,'input_events':0,'source':str(S),'baseline_jar':pin(baseline),
  'fixture_pins':[pin(x)for x in inputs[1:]],'dependencies':[pin(x)for x in dep],
  'source_files':[],'stages':[],'results':{},'writes_confined_to':str(R),
  'ocr_dependency_qualification':'Last two jars are HOST type surrogates; no original OCR artifact or runtime inference claim.'}
 stageNo=0
 def save():(R/'RESULT.json').write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n')
 def run(name,argv):
  nonlocal stageNo
  stageNo+=1
  argv=[str(x)for x in argv]
  safe=['/usr/bin/bwrap','--ro-bind','/','/','--bind',str(R),str(R),'--bind',str(R/'tmp'),'/tmp',
        '--tmpfs','/run','--proc','/proc','--dev','/dev','--unshare-user','--unshare-pid','--unshare-net',
        '--chdir',str(R),'--']+argv
  begin=time.monotonic()
  env=dict(os.environ);env['TMPDIR']=str(R/'tmp')
  p=subprocess.run(safe,cwd=R,env=env,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)
  stdout=R/('%02d-%s.stdout'%(stageNo,name));stderr=R/('%02d-%s.stderr'%(stageNo,name))
  stdout.write_bytes(p.stdout);stderr.write_bytes(p.stderr)
  item={'name':name,'argv':argv,'sandbox_argv':safe,'cwd':str(R),'exit_code':p.returncode,
        'seconds':round(time.monotonic()-begin,3),'stdout':pin(stdout),'stderr':pin(stderr),'actual_executed':True}
  report['stages'].append(item);save()
  print(json.dumps({'stage':name,'exit_code':p.returncode,'stdout_tail':p.stdout.decode(errors='replace')[-2000:],
                    'stderr_tail':p.stderr.decode(errors='replace')[-3000:]}),flush=True)
  if p.returncode:raise RuntimeError('Stage failed: '+name)
 try:
  if a.candidate_jar:
   candidate=pathlib.Path(a.candidate_jar).resolve()
   report['candidate_kind']='complete_external_compiled_jar'
  else:
   sources=[S/'src/org/trillionnium/hepta/background'/('%s.java'%n)for n in
            ['InputChannelIsolation','WindowInfosCapture','BackgroundDisplayBroker']]
   report['source_files']=[pin(x)for x in sources]
   classes=R/'production-classes';classes.mkdir()
   run('compile-three-production-files',[javac,'--release','8','-proc:none','-implicit:none','-encoding','UTF-8',
       '-sourcepath','','-classpath',os.pathsep.join(map(str,[baseline]+dep)),'-d',classes]+sources)
   candidate=R/'candidate-host-overlay.jar'
   prefixes=['org/trillionnium/hepta/background/'+n for n in ['InputChannelIsolation','WindowInfosCapture','BackgroundDisplayBroker']]
   with zipfile.ZipFile(baseline)as src,zipfile.ZipFile(candidate,'w',zipfile.ZIP_DEFLATED)as dst:
    for info in src.infolist():
     n=info.filename
     if any(n==p+'.class'or n.startswith(p+'$')and n.endswith('.class')for p in prefixes):continue
     dst.writestr(info,src.read(n))
    for p in sorted(classes.rglob('*.class')):dst.write(p,str(p.relative_to(classes)))
   report['candidate_kind']='host_overlay_of_three_recompiled_production_families_on_frozen_186_not_full_187_build'
  report['candidate_jar']=pin(candidate)
  test=S/'tests/input-channel-topmost-owned-replay/TopmostOwnedCalendarActualReplay.java'
  old=S/'tests/input-channel-refusal-census/InputChannelRefusalCensusReplay.java'
  report['test_sources']=[pin(test),pin(old)]
  classes=R/'test-classes';classes.mkdir()
  run('compile-new-and-unchanged-legacy-replays',[javac,'--release','8','-proc:none','-implicit:none','-encoding','UTF-8',
      '-sourcepath','','-classpath',os.pathsep.join(map(str,[candidate]+dep)),'-d',classes,test,old])
  for mode,jar in [('baseline',baseline),('candidate',candidate)]:
   out=R/(mode+'-actual-RESULT.json')
   run(mode+'-actual-raw',[java,'-Djava.io.tmpdir='+str(R/'tmp'),'-classpath',
       os.pathsep.join(map(str,[classes,jar]+dep)),'org.trillionnium.hepta.background.TopmostOwnedCalendarActualReplay',
       mode,task,out])
   report['results'][mode]=json.loads(out.read_text());report['results'][mode+'_file']=pin(out);save()
  oldout=R/'legacy-v1-refusal-RESULT.json'
  run('unchanged-legacy-v1-refusal-census',[java,'-Djava.io.tmpdir='+str(R/'tmp'),'-classpath',
      os.pathsep.join(map(str,[classes,candidate]+dep)),'org.trillionnium.hepta.background.InputChannelRefusalCensusReplay',
      'candidate',oldtask,oldout])
  report['results']['legacy']=json.loads(oldout.read_text());report['results']['legacy_file']=pin(oldout)
  report['inputs_unchanged']=all(pin(x)==old for x,old in zip(inputs[1:],report['fixture_pins'])) and sha(baseline)==report['baseline_jar']['sha256']
  if not report['inputs_unchanged']:raise RuntimeError('Input bytes changed')
  report['passed']=True;save()
  print(json.dumps({'passed':True,'result':pin(R/'RESULT.json'),'candidate_kind':report['candidate_kind'],
      'new_cases':report['results']['candidate']['case_count'],'new_assertions':report['results']['candidate']['assertions'],
      'legacy_assertions':report['results']['legacy'].get('assertions')}),flush=True)
 except BaseException as e:
  report['failure']={'class':type(e).__name__,'message':str(e)};save();raise
if __name__=='__main__':main()
