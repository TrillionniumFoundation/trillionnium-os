#!/usr/bin/env python3
"""Exact-jar qualification of initial permission-window readonly convergence.
No phone. No production or Android class is replaced. The missing first AX
sample of task 59e4 is not reconstructed; callback/clock ports are explicit.
"""
import argparse, hashlib, json, os, subprocess, tempfile, zipfile
from pathlib import Path

B=Path('/home/qq/hepta-razr-20261207-6a4173')
P=Path('/home/qq/hepta-razr-941a-20261205')
BASE=B/'integration162/source'
BASE_JAR=B/'integration162/build162-r1/compiled-app.jar'
REFERENCE=B/'ctrip162-permission-census163/compile-r1/compiled-app.jar'
BASE_HEAD='38448fdac9d7c038066a76cf5ad093256c9c06b5'
JAR_BASE_SHA='e2ecbda982a1fdeaad92833b46029f091e6afa7bf5c0a71992548a22d11f624d'
JAR_REFERENCE_SHA='c05a339610b1570c9be07d09b872da4123ea1ad5aa487194bf0933d4d955b9d1'
PRODUCTION={
 'src/org/trillionnium/hepta/local/ProfilePermissionAndroidAdapter.java':'581943c080f07865d07b32e7ac6f59d64bee2b917199ce65d19877c7678c3b92',
 'src/org/trillionnium/hepta/local/ProfilePermissionUiSession.java':'4f1bf5da66d921b5fc2a92f89d7cb1b9223be6527e65af546e820846d4c0a941',
}
TASK='59e40ccbc70a4aeb99d87f9dd3f2dae2'
ORIGINAL_RESULT_SHA='c76e57a48fded337ad1ca0d45a21585f41f0889d56b060af551ea85c9be17f35'
PURE_FAMILIES=[
 'org/trillionnium/hepta/local/ProfilePermissionInitialization',
 'org/trillionnium/hepta/local/BackgroundSession',
 'org/trillionnium/hepta/background/PermissionWindowObservation',
 'org/trillionnium/hepta/background/ProfilePermissionTransient',
]
CHANGED_FAMILIES=[
 'org/trillionnium/hepta/local/ProfilePermissionAndroidAdapter',
 'org/trillionnium/hepta/local/ProfilePermissionUiSession',
]
def sha(data): return hashlib.sha256(data).hexdigest()
def pin(path):
 raw=path.read_bytes()
 return {'path':str(path),'bytes':len(raw),'sha256':sha(raw)}
def need(value,message):
 if not value: raise AssertionError(message)
def body(text,anchor):
 start=text.index(anchor); pos=text.index('{',start); depth=0
 quote=None; escape=False; line=False; block=False
 for i in range(pos,len(text)):
  c=text[i]; nxt=text[i+1:i+2]
  if line:
   if c=='\n': line=False
   continue
  if block:
   if c=='*' and nxt=='/': block=False
   continue
  if quote:
   if escape: escape=False
   elif c=='\\': escape=True
   elif c==quote: quote=None
   continue
  if c in ('"',"'"): quote=c;continue
  if c=='/' and nxt=='/': line=True;continue
  if c=='/' and nxt=='*': block=True;continue
  if c=='{': depth+=1
  elif c=='}':
   depth-=1
   if depth==0:return text[pos:i+1]
 raise AssertionError('unclosed method '+anchor)
def members(jar,prefix):
 return {n:sha(jar.read(n)) for n in jar.namelist()
         if n==prefix+'.class' or (n.startswith(prefix+'$') and n.endswith('.class'))}
def sources_gate(source):
 results=[]
 def same(file,anchor,work=False):
  a=(BASE/file).read_text(); b=(source/file).read_text()
  if work:
   a=a[a.index('private static final class Work'):];b=b[b.index('private static final class Work'):]
  need(body(a,anchor)==body(b,anchor),'unchanged original method: '+anchor)
  results.append({'check':'original_method_byte_equal','file':file,'method':anchor,
                  'body_sha256':sha(body(a,anchor).encode())})
 adapter='src/org/trillionnium/hepta/local/ProfilePermissionAndroidAdapter.java'
 ui='src/org/trillionnium/hepta/local/ProfilePermissionUiSession.java'
 for anchor in ['private void check()', 'private List<AccessibilityWindowInfo> selectedWindows()',
                'boolean clickOrdinaryDeny(', 'public void close()']:
  same(adapter,anchor)
 for anchor in ['boolean denyFromOwnerButton(', 'void retire(', 'void prepare(', 'public boolean cancelled()',
                'public void check()', 'public void authority()', 'public ProfilePermissionInitialization.Snapshot observe()',
                'public boolean clickOrdinaryDeny(', 'private String write(',
                'public ProfilePermissionInitialization.PublicationReceipt publish(', 'public void reserve(',
                'public void complete(', 'private String state()', 'void waitBriefly()', 'String readyOrPermission()',
                'String confirmReady()', 'private void requireComplete()', 'void await()']:
  same(ui,anchor,anchor not in ['boolean denyFromOwnerButton(', 'void retire(', 'void prepare('])
 a=(BASE/adapter).read_text(); b=(source/adapter).read_text()
 old=body(a,'private void requireSameWindowCensus(')
 new=body(b,'private void requireSameWindowCensus(List<ProfilePermissionInitialization.Window> expected,boolean targetOnly)')
 added='                if(targetOnly)need(root.isVisibleToUser(),"target-only final census root is no longer visible");\n'
 need(new.count(added)==1 and new.replace(added,'')==old,'full original second window census checks retained')
 results.append({'check':'second_actual_window_census_preserves_all_original_identity_and_refresh_checks',
                 'new_requirement':'target-only second root must remain visible'})
 observe=body(b,'ProfilePermissionInitialization.Snapshot observe()')
 anchor='            need(pc!=null&&pcRoot!=null,"owned PermissionController root unavailable");'
 old_observe=body(a,'ProfilePermissionInitialization.Snapshot observe()')
 need(observe[observe.index(anchor):]==old_observe[old_observe.index(anchor):],
      'entire actual permission snapshot/provenance/node read branch unchanged')
 order=['if(pc==null&&pcRoot==null){','need(targetRootsVisible,','targetOnlyTask(census,',
        'requireSameWindowCensus(census,true);check();',
        'new TargetOnlyWindowCensus(this,started,SystemClock.elapsedRealtime(),census)',
        'recycleReadHandles(retainedBefore);throw absent;']
 offsets=[observe.index(x) for x in order]
 need(offsets==sorted(offsets),'typed exception emitted only after both complete actual window reads')
 need(b.count('new TargetOnlyWindowCensus(')==1,'one production token issuer')
 need('targetRootsVisible&=root.isVisibleToUser();' in observe,'all initial target roots visible')
 results.append({'check':'typed_issuer_exact_producer_order_and_one_site','offsets':offsets,
                 'live_android_io_executed':False})
 old_run=body((BASE/ui).read_text(),'@Override public void run()')
 new_run=body((source/ui).read_text(),'@Override public void run()')
 old_line='ProfilePermissionInitialization.Snapshot first=observe();'
 new_lines='ProfilePermissionInitialization.Snapshot first=firstPendingWindow(this);\n                if(first==null)return; // Only authenticated prepare_done COMPLETE can return null.'
 need(new_run.count(new_lines)==1 and new_run.replace(new_lines,old_line)==old_run,
      'Work.run differs only at pre-preview first observation')
 results.append({'check':'original_Run_publication_deny_once_and_finally_unchanged'})
 initial='src/org/trillionnium/hepta/local/ProfilePermissionInitialization.java'
 need((source/initial).read_bytes()==(BASE/initial).read_bytes(),'pure permission policy unchanged')
 results.append({'check':'original_permission_policy_complete_source_unchanged','pin':pin(source/initial)})
 oldfiles=subprocess.check_output(['git','ls-files','tests'],cwd=BASE,text=True).splitlines()
 need(bool(oldfiles),'old tracked test inventory required')
 entries=[]
 for rel in oldfiles:
  need((source/rel).read_bytes()==(BASE/rel).read_bytes(),'existing test modified '+rel)
  entries.append({'path':rel,'sha256':sha((BASE/rel).read_bytes())})
 results.append({'check':'all_existing_tracked_test_files_unchanged','count':len(entries),'files':entries})
 return results
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 ap.add_argument('--source',type=Path,required=True)
 ap.add_argument('--compiled-app',type=Path,required=True)
 ap.add_argument('--out',type=Path,required=True)
 ap.add_argument('--fixture',type=Path,required=True)
 ap.add_argument('--java-home',type=Path,default=P/'toolchains-audit-r1/jdk-17.0.21+9')
 ap.add_argument('--android-jar',type=Path,default=P/'toolchain-android-r1/platform-api36/android-36/android.jar')
 ap.add_argument('--json-jar',type=Path,default=P/'toolchains-audit-r1/json-20240303.jar')
 args=ap.parse_args();args.out.mkdir(parents=True,exist_ok=False)
 root=Path(__file__).resolve().parent
 test=root/'PermissionInitialWindowCoordinationHostTest.java'
 report={'schema':'hepta.permission-initial-window-qualification.v1','passed':False,
         'phone_operations':0,'production_classes_shadowed':False,'android_classes_shadowed':False,
         'actual_first_ax_sample_available':False,'scope':'host readonly coordinator and typed provenance; no Android window/Binder execution',
         'stages':[]}
 inputs=[args.compiled_app,BASE_JAR,REFERENCE,args.android_jar,args.json_jar,test,Path(__file__)]
 originals=sorted(p for p in args.fixture.iterdir() if p.is_file())
 inputs+=originals+[args.source/p for p in PRODUCTION]
 before=[pin(p) for p in inputs];report['inputs']=before
 def run(label,cmd):
  process=subprocess.run([str(x) for x in cmd],capture_output=True,timeout=120)
  (args.out/(label+'.stdout')).write_bytes(process.stdout)
  (args.out/(label+'.stderr')).write_bytes(process.stderr)
  report['stages'].append({'name':label,'returncode':process.returncode,'stdout':pin(args.out/(label+'.stdout')),
                          'stderr':pin(args.out/(label+'.stderr'))})
  need(process.returncode==0,label+' failed: '+process.stderr.decode(errors='replace')[-9000:])
  return process.stdout.decode()
 try:
  need(subprocess.check_output(['git','rev-parse','HEAD'],cwd=BASE,text=True).strip()==BASE_HEAD,'frozen baseline HEAD')
  need(pin(BASE_JAR)['sha256']==JAR_BASE_SHA,'full final162 baseline JAR')
  need(pin(REFERENCE)['sha256']==JAR_REFERENCE_SHA,'full candidate compile reference JAR')
  need(args.fixture.name==TASK and len(originals)==9,'complete exact nine-file historical task')
  need(pin(args.fixture/'result.json')['sha256']==ORIGINAL_RESULT_SHA,'original actual failed result')
  for rel,digest in PRODUCTION.items():need(pin(args.source/rel)['sha256']==digest,'reviewed production source '+rel)
  report['source_contract_checks']=sources_gate(args.source)
  with zipfile.ZipFile(BASE_JAR) as old,zipfile.ZipFile(REFERENCE) as reference,zipfile.ZipFile(args.compiled_app) as final:
   report['unchanged_class_families']={}
   for prefix in PURE_FAMILIES:
    baseline=members(old,prefix);current=members(final,prefix)
    need(baseline and current==baseline,'original pure class family changed '+prefix)
    report['unchanged_class_families'][prefix]=current
   report['reviewed_candidate_class_families']={}
   for prefix in CHANGED_FAMILIES:
    expected=members(reference,prefix);current=members(final,prefix)
    need(expected and current==expected,'candidate full class family does not match reviewed compiled source '+prefix)
    report['reviewed_candidate_class_families'][prefix]=current
  with tempfile.TemporaryDirectory(prefix='hepta-permission163-',dir='/tmp') as temporary:
   classes=Path(temporary)/'classes';classes.mkdir()
   cp=os.pathsep.join(map(str,[args.compiled_app,args.json_jar,args.android_jar]))
   run('compile_test',[args.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',classes,test])
   with zipfile.ZipFile(args.compiled_app) as final:
    overlap=set(final.namelist())&{p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}
   need(not overlap,'test shadows production '+repr(sorted(overlap)))
   report['test_class_sha256']={p.relative_to(classes).as_posix():sha(p.read_bytes()) for p in sorted(classes.rglob('*.class'))}
   for mode,jar in [('baseline',BASE_JAR),('candidate',args.compiled_app)]:
    cp=os.pathsep.join(map(str,[classes,jar,args.json_jar,args.android_jar]))
    output=run(mode,[args.java_home/'bin/java','-cp',cp,
        'org.trillionnium.hepta.local.PermissionInitialWindowCoordinationHostTest',mode,args.fixture])
    result=json.loads(output.strip().splitlines()[-1]);need(result['passed'],mode+' report failed')
    report[mode]=result
  need([pin(p) for p in inputs]==before,'input bytes changed')
  report['originals_unchanged']=True;report['original_file_count']=len(originals)
  report['passed']=True
 except BaseException as error:
  report['error']=repr(error);raise
 finally:
  (args.out/'RESULT.json').write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n')
  print(json.dumps({'passed':report['passed'],'result':pin(args.out/'RESULT.json'),
        'baseline':{k:report.get('baseline',{}).get(k) for k in ['cases','assertions']},
        'candidate':{k:report.get('candidate',{}).get(k) for k in ['cases','assertions']}}))
if __name__=='__main__':main()
