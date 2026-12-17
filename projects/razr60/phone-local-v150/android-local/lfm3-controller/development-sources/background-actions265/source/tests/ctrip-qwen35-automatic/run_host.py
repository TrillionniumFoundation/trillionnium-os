#!/usr/bin/env python3
"""Run the original host contract against complete application bytecode."""
import argparse,hashlib,json,pathlib,subprocess,zipfile
MODE='ctrip-qwen35'
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def pin(p):return {'path':str(p),'bytes':p.stat().st_size,'sha256':digest(p)}
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 for name in ('compiled-app','java-home','android-jar','out'):ap.add_argument('--'+name,required=True,type=pathlib.Path)
 if MODE=='dense':ap.add_argument('--evidence',required=True,type=pathlib.Path)
 else:
  ap.add_argument('--baseline-app',required=True,type=pathlib.Path)
  ap.add_argument('--json-jar',required=True,type=pathlib.Path)
 a=ap.parse_args();root=pathlib.Path(__file__).resolve().parent
 a.out=a.out.resolve();a.out.mkdir(parents=True,exist_ok=False);classes=a.out/'classes';classes.mkdir()
 klass='DenseQwen35SingleTurnInputTest' if MODE=='dense' else 'CtripQwenAutomaticTargetHostTest'
 package='org.trillionnium.hepta.mobi048.' if MODE=='dense' else 'org.trillionnium.hepta.local.'
 test=root/(klass+'.java');files=[test,a.compiled_app,a.android_jar]
 if MODE=='dense':files += [a.evidence/name for name in ('chat-template.txt','system.txt','user.txt','formatted-prompt.txt')]
 else:files += [a.baseline_app,a.json_jar]
 inputs=[pin(p)for p in files]
 report={'schema':'hepta.'+MODE+'-portable-host.v1','passed':False,'phone_operations':0,
  'native_inference':False,'Android_UI_executed':False,'stages':[],'inputs':inputs}
 def run(name,args):
  args=list(map(str,args));p=subprocess.run(args,capture_output=True,timeout=180)
  (a.out/(name+'.stdout')).write_bytes(p.stdout);(a.out/(name+'.stderr')).write_bytes(p.stderr)
  report['stages'].append({'name':name,'argv':args,'exit_code':p.returncode,
   'stdout':pin(a.out/(name+'.stdout')),'stderr':pin(a.out/(name+'.stderr'))})
  if p.returncode:raise RuntimeError(name+' failed; original output retained')
  return p.stdout
 try:
  tail=[a.android_jar] if MODE=='dense' else [a.json_jar,a.android_jar]
  cp=':'.join(map(str,[a.compiled_app,*tail]))
  run('compile',[a.java_home/'bin/javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,test])
  names={p.relative_to(classes).as_posix()for p in classes.rglob('*.class')}
  cases=[('candidate',a.compiled_app)]
  if MODE!='dense':cases.insert(0,('baseline',a.baseline_app))
  for mode,jar in cases:
   with zipfile.ZipFile(jar)as z:
    if names.intersection(z.namelist()):raise ValueError('production shadow is forbidden')
   args=[a.java_home/'bin/java','-cp',':'.join(map(str,[classes,jar,*tail])),package+klass]
   args += [a.evidence] if MODE=='dense' else ['proposed' if mode=='candidate' else 'baseline']
   value=json.loads(run(mode,args))
   expected=29 if MODE=='dense' else 37 if mode=='candidate' else 12
   if value.get('passed')is not True or value.get('checks')!=expected:raise ValueError('unexpected original contract result')
   report[mode]=value
  if MODE!='dense' and report['candidate']['existing_preferences']!=report['baseline']['existing_preferences']:
   raise ValueError('existing preference bytes or labels changed')
  if any(pin(pathlib.Path(v['path']))!=v for v in inputs):raise ValueError('input changed')
  report.update(passed=True,production_class_override=False,inputs_unchanged=True)
 except BaseException as e:report['error']=repr(e)
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps({'passed':report['passed'],'result':pin(a.out/'RESULT.json')}))
 return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
