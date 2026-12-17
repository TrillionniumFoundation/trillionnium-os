#!/usr/bin/env python3
"""Exact current recents and immutable731 recovery contracts; no phone calls."""
import argparse,hashlib,json,os,subprocess,zipfile
from pathlib import Path

def pin(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 p=argparse.ArgumentParser()
 for k in ('compiled-app','java-home','android-jar','json-jar','census-dir','task-dir','current-dir','installed','out'):
  p.add_argument('--'+k,type=Path,required=True)
 p.add_argument('--baseline-app',type=Path)
 a=p.parse_args();a.out.mkdir(parents=True,exist_ok=False)
 root=Path(__file__).resolve().parent;tests=root.parent
 src=[root/'ports/android/os/Process.java',root/'NotesInitialFailureActualReplay.java',tests/'omitted-profile-home/OmittedProfileHomeActualReplay.java',
      tests/'profile-system-home-history/ProfileSystemHomeHistoryHostTest.java',
      tests/'profile-finishing-recent-init/src/org/trillionnium/hepta/background/PublicPhysicalAuditHostTest.java']
 originals=sorted(p for p in a.task_dir.iterdir() if p.is_file())
 if len(originals)!=10:raise AssertionError('Exact original ten-file export required')
 originals += [a.current_dir/'background-session.active.json',a.current_dir/'control-session.json',a.installed]
 originals += [a.census_dir/x for x in ('RESULT.json','recents.stdout','activities.stdout','windows.stdout','display.stdout')]
 initial=[pin(p) for p in originals]
 cp=os.pathsep.join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
 classes=a.out/'test-classes';classes.mkdir()
 report={'schema':'hepta.notes159-recent-and-initial-failure-qualification.v1','passed':False,'phone_operations':0,
  'actual_business_or_cleanup_success_claimed':False,'source_files':[pin(x) for x in src],
  'compiled_app':pin(a.compiled_app),'original_inputs':initial,'stages':[],'results':[]}
 def save(): (a.out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
 def run(name,argv):
  r=subprocess.run(list(map(str,argv)),capture_output=True,timeout=60)
  (a.out/(name+'.stdout')).write_bytes(r.stdout);(a.out/(name+'.stderr')).write_bytes(r.stderr)
  report['stages'].append({'name':name,'argv':list(map(str,argv)),'exit_code':r.returncode,
    'stdout':pin(a.out/(name+'.stdout')),'stderr':pin(a.out/(name+'.stderr'))});save()
  if r.returncode: raise RuntimeError(name+': '+r.stderr.decode(errors='replace')[-7000:]+'\n'+r.stdout.decode(errors='replace')[-2000:])
  return r.stdout.decode()
 try:
  run('compile-tests',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes,*src])
  names={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
  with zipfile.ZipFile(a.compiled_app)as z:overlap=names&set(z.namelist())
  ports={n for n in names if n.startswith('android/')}
  if overlap or ports!={'android/os/Process.class'}:raise AssertionError('Only declared Process.myUid host port; no production shadows')
  report['class_shadow_check']={'production_overlap':[],'platform_overrides':['android.os.Process.myUid=10481'],'android_io_executed':False}
  for mode,app in ([('baseline',a.baseline_app)] if a.baseline_app else [])+[('candidate',a.compiled_app)]:
   cp=os.pathsep.join(map(str,[classes,app,a.json_jar,a.android_jar]))
   for key,main,args in [
    ('home','org.trillionnium.hepta.background.OmittedProfileHomeActualReplay',[mode,a.census_dir]),
    ('notes','org.trillionnium.hepta.local.NotesInitialFailureActualReplay',[mode,a.task_dir,a.current_dir,a.installed])]:
    dest=a.out/(mode+'-'+key+'.json')
    run(mode+'-'+key,[a.java_home/'bin/java','-ea','-cp',cp,main,*args,dest])
    value=json.loads(dest.read_text())
    if value.get('passed')is not True:raise AssertionError('Host replay not passed')
    report['results'].append({'name':mode+'-'+key,'case_count':value['case_count'],'assertions':value['assertions'],'report':pin(dest)})
  cp=os.pathsep.join(map(str,[classes,a.compiled_app,a.json_jar,a.android_jar]))
  dest=a.out/'existing-profile-home.json'
  run('existing-profile-home',[a.java_home/'bin/java','-ea','-cp',cp,'org.trillionnium.hepta.background.ProfileSystemHomeHistoryHostTest',dest])
  v=json.loads(dest.read_text());assert v['passed']
  report['results'].append({'name':'existing-profile-home','case_count':v['case_count'],'assertions':v['assertions'],'report':pin(dest)})
  out=run('existing-physical',[a.java_home/'bin/java','-ea','-cp',cp,'org.trillionnium.hepta.background.PublicPhysicalAuditHostTest'])
  v=json.loads(out.strip().splitlines()[-1]);assert v['all_pass']
  dest=a.out/'existing-physical.json';dest.write_text(json.dumps(v,indent=2)+'\n')
  report['results'].append({'name':'existing-physical','case_count':v['cases'],'assertions':v['assertions'],'report':pin(dest)})
  if initial!=[pin(p) for p in originals]:raise AssertionError('Original fixture changed')
  if report['source_files']!=[pin(p) for p in src]:raise AssertionError('Test source changed during run')
  report['all_original_inputs_unchanged']=True;report['passed']=True
 finally:
  save();print(json.dumps({k:report[k] for k in ['passed','results']}),flush=True)
if __name__=='__main__': main()
