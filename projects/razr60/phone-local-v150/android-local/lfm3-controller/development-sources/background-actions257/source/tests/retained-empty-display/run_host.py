#!/usr/bin/env python3
"""Production retained cleanup and controller regressions with explicit host IO ports; no phone operations."""
import argparse,hashlib,json,os,subprocess,zipfile
from pathlib import Path
def pin(p):
 raw=p.read_bytes();return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def main():
 ap=argparse.ArgumentParser()
 for name in ('compiled-app','java-home','android-jar','json-jar','out'):ap.add_argument('--'+name,type=Path,required=True)
 a=ap.parse_args();root=Path(__file__).resolve().parent
 legacy=root.parent/'profile-finishing-recent-init'/'src';control=root.parent/'background-control-permission-init'/'src'
 excluded={'android/content/Intent.java','android/content/pm/ActivityInfo.java'}
 sources=sorted(p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in excluded)
 sources+=sorted(control.rglob('*.java'))+sorted((root/'src').rglob('*.java'))
 a.out.mkdir(parents=True,exist_ok=False);classes=a.out/'classes';classes.mkdir()
 inputs=[pin(p) for p in [a.compiled_app,a.android_jar,a.json_jar,*sources]]
 report=dict(schema='hepta.retained-empty-display-qualification.v1',passed=False,phone_operations=0,inputs=inputs,stages=[])
 def run(label,argv):
  r=subprocess.run(list(map(str,argv)),capture_output=True,timeout=180)
  (a.out/(label+'.stdout')).write_bytes(r.stdout);(a.out/(label+'.stderr')).write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(a.out/(label+'.stdout')),stderr=pin(a.out/(label+'.stderr'))))
  if r.returncode:raise RuntimeError(label+': '+r.stderr.decode(errors='replace')[-8000:]+'\n'+r.stdout.decode(errors='replace')[-4000:])
  return r.stdout.decode()
 try:
  cp=os.pathsep.join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
  run('compile',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
  with zipfile.ZipFile(a.compiled_app) as z:
   overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
  if overlap:raise RuntimeError('Production classes shadowed: '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  cp=os.pathsep.join(map(str,[classes,a.compiled_app,a.json_jar,a.android_jar]))
  for label,name,extra in [('retained','RetainedEmptyDisplayHostTest',[]),('controller','BackgroundControlPermissionHostTest',[]),('physical','PublicPhysicalAuditHostTest',[]),('finishing','FinishingRecentHostTest',['candidate',a.out/'FINISHING.json'])]:
   output=run(label,[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.'+name,*extra])
   value=json.loads((a.out/'FINISHING.json').read_text()) if label=='finishing' else json.loads(output.strip().splitlines()[-1])
   if not value['all_pass']:raise RuntimeError(label+' not passed')
   report[label]=value
  if not all(pin(Path(x['path']))==x for x in inputs):raise RuntimeError('qualification input changed')
  report['passed']=True
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps({'passed':report['passed'],'result':str(a.out/'RESULT.json'),'cases':{k:v.get('cases') for k,v in report.items() if isinstance(v,dict)}}),flush=True)
if __name__=='__main__':main()
