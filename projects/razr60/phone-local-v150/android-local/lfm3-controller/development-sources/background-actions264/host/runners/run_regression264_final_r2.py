#!/usr/bin/python3
"""Actual final264 fixture replay with exact source inverse and unchanged fixture pins.
The former baseline/candidate executions are not repeated. Only fixture classes compile."""
import argparse,hashlib,importlib.util,json,os,re,subprocess,sys,time,traceback,zipfile
from pathlib import Path
ROOT=Path('/home/qq/hepta-71b9-final264-existing-host-r1')
PRODUCT=Path('/home/qq/hepta-71b9-production264-r1')
PRIOR=Path('/home/qq/hepta-71b9-production263-r1')
TOOLS=Path('/home/qq/hepta-d930-retained218-r1/toolchain')
WINDOW_HELPER=Path('/home/qq/hepta-71b9-final263-existing-host-r1/run_window263_final.py')
WINDOW_SHA='fe7a7a0483d56cdfbf175c5b2122afe78666fbb470175a688eaaeec8f193b470'
BASE_JAR='6ed756ad6578faa69593a82fe69b4c705ce1beb2ed4f01518b6ee590c778110f'
GATES=('diagnostics','generic','observation','ordering','permission','recovery','snapshot','timing','trace','vl','window')
def need(v,s):
 if not v:raise AssertionError(s)
def pin(p):
 p=Path(p);a=p.lstat();need(p.is_absolute() and p.resolve()==p and p.is_file() and a.st_nlink==1,'canonical regular file')
 b=p.read_bytes();z=p.lstat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'changed file')
 return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def checked(row):
 p=Path(row['path']);need(pin(p)==row,'qualified pin differs '+str(p));return p.read_bytes()
def refs(value):
 result={}
 def visit(x):
  if isinstance(x,dict):
   if {'path','bytes','sha256'}<=set(x) and isinstance(x['path'],str) and x['path'].startswith('/'):
    row={k:x[k] for k in ('path','bytes','sha256')};old=result.get(row['path']);need(old is None or old==row,'conflicting prior ref');result[row['path']]=row
   for y in x.values():visit(y)
  elif isinstance(x,list):
   for y in x:visit(y)
 visit(value);return result
def strings(value):
 if isinstance(value,str):yield value
 elif isinstance(value,dict):
  for v in value.values():yield from strings(v)
 elif isinstance(value,list):
  for v in value:yield from strings(v)
def put(p,b):
 p=Path(p)
 with p.open('xb') as f:f.write(b);f.flush();os.fsync(f.fileno())
 return pin(p)
def enc(v):return (json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def family(n,p):return n==p+'.class' or n.startswith(p+'$')
def helper():
 need(pin(WINDOW_HELPER)['sha256']==WINDOW_SHA,'approved window bytecode inspector')
 spec=importlib.util.spec_from_file_location('window264_inspection',WINDOW_HELPER);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def original(name):
 need(pin(ROOT/'PRIOR-RESULTS.json')['sha256']=='ad5afbb2d8e4b7b6898201e6914d66a27b4c7858ff29d676e625595c60fd99f2','sealed prior fixture index')
 p=json.loads((ROOT/'PRIOR-RESULTS.json').read_bytes())[name];v=json.loads(checked(p));need(v['passed'] is True,'original qualification failed');return p,v
def source_closure(jar,expected):
 buildp=jar.parent/'RESULT.json';build=json.loads(buildp.read_bytes());lockp=PRODUCT/'CLOSURE.json';lock=json.loads(lockp.read_bytes())
 need(build['passed'] is True and build['version_code']==264 and build['version_name']=='0.264.0-local-bg-launch-cleanup'
  and build['compiled_app']==pin(jar) and pin(jar)['sha256']==expected and build['closure_sha256']==pin(lockp)['sha256'],'actual264 build/JAR')
 need(pin(PRIOR/'build-r1/compiled-app.jar')['sha256']==BASE_JAR,'frozen263 baseline')
 need(lock['native_baseline263_inventory']==lock['native_payload_inventory'] and len(lock['native_payload_inventory'])==45,'unchanged45 native cohort')
 changes=json.loads((PRODUCT/'overlay264-evidence/ORDERED-CHANGES.json').read_bytes())
 originals=json.loads((PRIOR/'SOURCE-MANIFEST.json').read_bytes());bound=[]
 for rel in lock['delta_from_frozen263']:
  if not rel.startswith('src/') or not rel.endswith('.java'):continue
  p=PRODUCT/'source'/rel;data=p.read_bytes();need(hashlib.sha256(data).hexdigest()==lock['source_files'][rel],'complete source pin')
  es=[e for e in changes if e['path']==rel]
  if rel not in originals:
   need(not es,'new source has inverse edits');bound.append(dict(path=rel,new=True,source=pin(p)));continue
  text=data.decode()
  for e in reversed(es):
   need(text.count(e['after'])==e['count'],'unique complete inverse '+rel);text=text.replace(e['after'],e['before'])
  need(hashlib.sha256(text.encode()).hexdigest()==originals[rel] and text.encode()==(PRIOR/'source'/rel).read_bytes(),'whole264 inverse differs '+rel)
  bound.append(dict(path=rel,new=False,source=pin(p),baseline=pin(PRIOR/'source'/rel)))
 return buildp,lockp,lock,bound
def manual_steps(name,old,out):
 cp=':'.join([str(PRIOR/'build-r1/compiled-app.jar')]+[str(PRIOR/p) for p in json.loads((PRIOR/'CLOSURE.json').read_bytes())['compiler_dependencies']])
 jdk=TOOLS/'jdk-17.0.21+9/bin';fc=out/'fixture-classes'
 fixture=old['fixture']['path'];javac=[str(jdk/'javac'),'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',str(fc),fixture]
 if name=='permission':
  r=Path(fixture).parent
  java=[str(jdk/'java'),'-cp',str(fc)+':'+cp,'org.trillionnium.hepta.background.PermissionFragments263Host','candidate',str(r/'originals'),str(out/'candidate-RESULT.json'),str(PRIOR/'build-r1/compiled-app.jar')]
 else:
  r=Path(fixture).parent
  java=[str(jdk/'java'),'-cp',str(fc)+':'+cp,'org.trillionnium.hepta.local.RecoveryExpiry263Host',str(PRIOR/'build-r1/compiled-app.jar'),str(r/'original-journal.json'),str(out/'HOST-RESULT.json')]
 return [dict(label='compile-fixture',argv=javac),dict(label='actual-candidate',argv=java)]
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--gate',choices=GATES,required=True);ap.add_argument('--full-product',type=Path,required=True)
 ap.add_argument('--expected-jar-sha256',required=True);ap.add_argument('--output',type=Path,required=True);ap.add_argument('--inside',action='store_true')
 a=ap.parse_args();out=a.output;jar=a.full_product
 need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize,'isolated Python')
 need(out.parent==ROOT and out.resolve()==out and not out.exists(),'fresh output');need(jar.parent.parent==PRODUCT and jar.name=='compiled-app.jar','actual complete264')
 op,old=original(a.gate);before=Path(op['path']).parent
 if not a.inside:
  roots={str(PRODUCT),str(PRIOR),str(ROOT),str(WINDOW_HELPER.parent)}
  values=list(strings(old))+[op['path']]
  if a.gate=='recovery':values.append(str(Path(old['fixture']['path']).parent/'original-journal.json'))
  for value in values:
   for match in re.finditer(r'/home/qq/[A-Za-z0-9_.-]+',value):roots.add(match.group())
  roots.discard(str(TOOLS.parent));roots.add(str(TOOLS))
  argv=['/usr/bin/bwrap','--die-with-parent','--unshare-net','--ro-bind','/','/','--tmpfs','/home/qq','--tmpfs','/tmp','--dir',str(TOOLS.parent)]
  for r in sorted(roots):argv+=['--bind' if r==str(ROOT) else '--ro-bind',r,r]
  argv+=['--dev','/dev','--proc','/proc','--chdir',str(ROOT),'--','/usr/bin/python3','-I','-B',str(Path(__file__).resolve()),'--inside',
   '--gate',a.gate,'--full-product',str(jar),'--expected-jar-sha256',a.expected_jar_sha256,'--output',str(out)]
  return subprocess.call(argv,env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',HEPTA_REPLAY264_NETNS=os.readlink('/proc/self/ns/net')))
 need(os.environ['HEPTA_REPLAY264_NETNS']!=os.readlink('/proc/self/ns/net'),'network isolation')
 out.mkdir(mode=0o700);(out/'tmp').mkdir();start=time.monotonic()
 report=dict(schema='hepta264.actual-complete-product-regression.v1',gate=a.gate,passed=False,phone_operations=0,model_executions=0,
  production_compiled=False,production_shadowed=False,old_baseline_reexecuted=False,product_read_only=True,network_namespace_isolated=True,steps=[])
 try:
  buildp,lockp,lock,inverse=source_closure(jar,a.expected_jar_sha256);m=helper()
  report.update(product=pin(jar),build_result=pin(buildp),closure=pin(lockp),prior_qualified_result=op,complete_source_inverse=inverse)
  fixed=refs(old)
  for p in [Path(__file__).resolve(),ROOT/'PRIOR-RESULTS.json',WINDOW_HELPER,buildp,lockp,jar,PRODUCT/'overlay264-evidence/ORDERED-CHANGES.json']:
   fixed[str(p)]=pin(p)
  if a.gate=='recovery':
   p='/home/qq/hepta-71b9-recovery-ui263-r3/original-journal.json'
   fixed[p]=dict(path=p,bytes=15911,sha256='d1c8873923535564cba195596bc18e16cf81c56b9fb6e251fd37699c6fc6a5f3')
  for row in fixed.values():checked(row)
  # Old full-JAR tests have declared fixture source/record pins; only their command
  # destination and actual product path are remapped. No generated product classes.
  steps=manual_steps(a.gate,old,before) if a.gate in ('permission','recovery') else old['steps']
  need(steps and all(isinstance(s.get('argv'),list) and s['argv'] for s in steps),'recorded original fixture commands required')
  fixture_dirs=set();outputs={};extra={}
  unchanged_families={
   'observation':['org/trillionnium/hepta/local/GeneralAppObservation'],
   'ordering':['org/trillionnium/hepta/local/GeneralAppObservation'],
   'timing':['org/trillionnium/hepta/local/GeneralAppObservation'],
   'snapshot':['org/trillionnium/hepta/background/PublicProfileRecentHistory'],
   'permission':['org/trillionnium/hepta/background/ProfilePermissionTransient','org/trillionnium/hepta/background/ProfileTaskFragments'],
   'trace':['org/trillionnium/hepta/background/GeneralAppStartupTrace','org/trillionnium/hepta/background/PublicOwnGroupScreenLease','org/trillionnium/hepta/local/HeptaAccessibilityService']}
  with zipfile.ZipFile(PRIOR/'build-r1/compiled-app.jar') as z,zipfile.ZipFile(jar) as n:
   names=set(n.namelist());families=unchanged_families.get(a.gate,[])
   for f in families:
    oldfam={k:z.read(k) for k in z.namelist() if family(k,f)};newfam={k:n.read(k) for k in n.namelist() if family(k,f)}
    need(oldfam and oldfam==newfam,'unchanged source class family differs '+f)
  report['unchanged_product_families']=unchanged_families.get(a.gate,[])
  if a.gate=='window':
   b='src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java';owned='src/org/trillionnium/hepta/background/ProfileOwnedTask.java'
   for sig in ['private WindowOwnership readGeneralWindow(', 'private boolean backGeneralApp(', 'private void requireGeneralBackPrepared(', 'private GeneralAppBackPreparation.State generalBackPreparedState(',
    'private void guard(', 'private void profileActiveGuard(', 'private void requireUnlockedRead(', 'private void verifyDisplay(']:
    need(m.method((PRODUCT/'source'/b).read_text(),sig)==m.method((PRIOR/'source'/b).read_text(),sig),'protected window method source '+sig)
   for sig in ['public synchronized WindowOwnership window(', 'public synchronized WindowOwnership windowForGeneralObservation(']:
    need(m.method((PRODUCT/'source'/owned).read_text(),sig)==m.method((PRIOR/'source'/owned).read_text(),sig),'owned window bracket unchanged')
  env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp'))
  for s in steps:
   label=s['label'];oldargv=s['argv'];argv=[x.replace(str(before),str(out)).replace(str(PRIOR),str(PRODUCT)) for x in oldargv]
   exe=Path(argv[0]);need(exe.parent==TOOLS/'jdk-17.0.21+9/bin' and exe.name in ('javac','java','javap'),'only qualified JVM fixture tools')
   need(str(jar) in ' '.join(argv),'actual final JAR missing')
   if exe.name=='javac':
    need('-implicit:none' in argv and '-sourcepath' in argv and argv[argv.index('-sourcepath')+1]=='','implicit production compile refused')
    fd=Path(argv[argv.index('-d')+1]);need(fd.parent==out,'fixture output must be isolated');fd.mkdir(exist_ok=True);fixture_dirs.add(fd)
    for x in oldargv:
     if x.endswith('.java'):
      p=Path(x);need(p.is_file() and ('/tests/' in x or '/tests-' in x or '/source/tests/' in x or '/support/' in x or p.name in ('PermissionFragments263Host.java','RecoveryExpiry263Host.java')),'only known fixture source')
      got=pin(p);need(x in fixed and fixed[x]==got,'fixture missing original immutable pin '+x);extra[x]=got
   for x in oldargv:
    if x.endswith('.json') and x.startswith(str(before)+'/') and Path(x).is_file():
     v=json.loads(Path(x).read_bytes())
     if isinstance(v,dict) and v.get('passed') is True:outputs[x]=v
   p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=180,env=env,cwd=ROOT)
   so=put(out/(label+'.stdout'),p.stdout);se=put(out/(label+'.stderr'),p.stderr)
   report['steps'].append(dict(label=label,original_argv=oldargv,argv=argv,exit_code=p.returncode,stdout=so,stderr=se))
   need(p.returncode==0,label+' failed '+p.stderr.decode(errors='replace')[-4000:])
   if exe.name=='javac':
    need(not names.intersection(x.relative_to(fd).as_posix() for x in fd.rglob('*.class')),'fixture shadows production')
   if exe.name=='javap':
    outputs_code=p.stdout.decode()
    if argv[-1] in ('org.trillionnium.hepta.local.GeneralAppObservation','org.trillionnium.hepta.local.HeptaAccessibilityService'):
     need(p.stdout==checked(s['stdout']),'unchanged actual class bytecode inspection differs')
    if a.gate=='window':
     block=m.rows(m.bytecode_method(outputs_code,'readGeneralWindow'));dom=m.dominators(block)
     binding=[at for at,op2,arg in block if 'requireGeneralWindowRequest:' in arg]
     reads=[at for at,op2,arg in block if 'ProfileOwnedTask.window:' in arg or 'ProfileOwnedTask.windowForGeneralObservation:' in arg]
     matches=[at for at,op2,arg in block if 'WindowOwnership.requireMatches:' in arg];returns=[at for at,op2,arg in block if op2=='areturn']
     need(len(binding)==2 and len(reads)==2 and len(matches)==1 and len(returns)==1,'actual window reader shape')
     need(all(binding[0] in dom[r] for r in reads) and binding[1] in dom[returns[0]] and matches[0] in dom[returns[0]],'actual request/proof checks dominate')
     need(m.bytecode_method(outputs_code,'backGeneralApp').count('Method readGeneralWindow:')==2
      and m.bytecode_method(outputs_code,'perform').count('Method readGeneralWindow:')==1,'actual window and Back call counts')
     report['actual_bytecode_window_binding_dominance']=True
  # All recorded successful actual fixture JSON outputs must exist with the same
  # concrete case/assertion census. No historical failure is rewritten or skipped.
  results=[]
  for oldpath,b in outputs.items():
   dest=Path(oldpath.replace(str(before),str(out)));v=json.loads(dest.read_bytes());need(v.get('passed') is True,'actual fixture result')
   counters={k:b[k] for k in ('cases','case_count','assertions','checks') if k in b}
   need(counters and all(v.get(k)==value for k,value in counters.items()),'original case/assertion census differs '+str(dest))
   for k in ('control_results','compatibility_sha256','normalized_semantics_sha256','read_counts','refusals'):
    if k in b:need(v.get(k)==b[k],'original behavioral control differs '+k)
   results.append(dict(result=pin(dest),prior_result=pin(oldpath),census=counters))
  need(results,'no actual fixture output')
  for row in fixed.values():checked(row)
  need(pin(jar)['sha256']==a.expected_jar_sha256,'final product changed')
  report.update(passed=True,actual_results=results,revalidated_original_inputs=list(fixed.values()),additional_inputs=list(extra.values()),
   no_android_or_business_success_claim=True,original_guards_and_deadlines_validated_by_actual_fixture=True)
 except BaseException as e:report.update(error=type(e).__name__,message=str(e),traceback=traceback.format_exc())
 report['elapsed_seconds']=time.monotonic()-start
 result=put(out/'RESULT.json',enc(report));print(json.dumps(dict(gate=a.gate,passed=report['passed'],result=result,error=report.get('message'))),flush=True)
 return 0 if report['passed'] else 2
if __name__=='__main__':raise SystemExit(main())
