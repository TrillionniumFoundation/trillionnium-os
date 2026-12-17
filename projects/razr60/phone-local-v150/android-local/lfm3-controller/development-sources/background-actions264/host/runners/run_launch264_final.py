#!/usr/bin/python3
"""Run the qualified launch fixture against one actual final264 JAR, without recompiling product classes."""
import argparse,hashlib,importlib.util,json,os,subprocess,sys,time,traceback,zipfile
from pathlib import Path
ROOT=Path('/home/qq/hepta-71b9-final264-existing-host-r1')
PRODUCT=Path('/home/qq/hepta-71b9-production264-r1')
ORIGINAL=Path('/home/qq/hepta-71b9-general-launch264-r3')
TOOLS=Path('/home/qq/hepta-d930-retained218-r1/toolchain')
RUNNER_SHA='3e934aa9919e7715462d4e90b114db6532c4c0b2f0990b0f995a6044e5320992'
QUALIFIED_RESULT_SHA='df0c59c05a92ff0a355100774b20fa03ed77f975be81a51823bd77f63bdc31dc'
PERMISSION_EDITS_SHA='1e40021eb2350c61d30f160e061991342b0b0035fe2eb5576bc3d0c4fbaff9b3'
BROKER='src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java'
OWNED='src/org/trillionnium/hepta/background/ProfileOwnedTask.java'
OWNED_SHA='3934e2dec4339bc1e5ec125dff1cb2b8a5d5eb335be27d520063a1da48c0a942'
LAUNCH_BROKER_SHA='b03ea1768ddac04cbd22e3c77be816158927877834a84935f0be80bfeb8b8adb'
FINAL_BROKER_SHA='ee47246228b4b5e57e6ba033b5d443493055bd8faac9dc6b9b34d344a84323fd'
FIXTURE='org.trillionnium.hepta.background.GeneralLaunchPhase264HostTest'
def need(v,c):
 if not v:raise AssertionError(c)
def sha(b):return hashlib.sha256(b).hexdigest()
def pin(p):
 p=Path(p);need(p.is_absolute() and p.resolve()==p and p.is_file() and p.stat().st_nlink==1,'regular canonical input')
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def put(p,value):
 with p.open('xb') as f:
  f.write((json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode());f.flush();os.fsync(f.fileno())
 return pin(p)
def load_helpers():
 path=ORIGINAL/'run_host.py';need(pin(path)['sha256']==RUNNER_SHA,'approved launch helper code')
 spec=importlib.util.spec_from_file_location('qualified_launch264',path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--full-product',type=Path,required=True);ap.add_argument('--expected-jar-sha256',required=True)
 ap.add_argument('--output',type=Path,required=True);ap.add_argument('--inside',action='store_true')
 a=ap.parse_args();out=a.output;jar=a.full_product
 need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize,'isolated Python required')
 need(out.is_absolute() and out.resolve()==out and out.parent==ROOT and not out.exists(),'fresh isolated output')
 need(jar.is_absolute() and jar.resolve()==jar and jar.parent.parent==PRODUCT and jar.name=='compiled-app.jar','exact complete264 JAR')
 if not a.inside:
  env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',HEPTA_FINAL264_PARENT_NETNS=os.readlink('/proc/self/ns/net'))
  cmd=['/usr/bin/bwrap','--die-with-parent','--unshare-net','--ro-bind','/','/','--tmpfs','/home/qq','--tmpfs','/tmp',
   '--dir',str(TOOLS.parent),'--ro-bind',str(TOOLS),str(TOOLS),'--ro-bind',str(PRODUCT),str(PRODUCT),
   '--ro-bind',str(ORIGINAL),str(ORIGINAL),'--bind',str(ROOT),str(ROOT),'--dev','/dev','--proc','/proc','--chdir',str(ROOT),
   '--','/usr/bin/python3','-I','-B',str(Path(__file__).resolve()),'--inside','--full-product',str(jar),
   '--expected-jar-sha256',a.expected_jar_sha256,'--output',str(out)]
  return subprocess.call(cmd,env=env)
 need(os.environ['HEPTA_FINAL264_PARENT_NETNS']!=os.readlink('/proc/self/ns/net'),'network isolation')
 out.mkdir(mode=0o700);(out/'tmp').mkdir();started=time.monotonic()
 result=dict(schema='hepta.launch264.final-complete-product-host.v1',passed=False,phone_operations=0,model_executions=0,
  android_executed=False,android_performance_measured=False,product_compiled=False,product_shadowed=False,
  old_baseline_rerun=False,network_namespace_isolated=True,product_read_only=True,steps=[])
 try:
  helper=load_helpers();qpath=ORIGINAL/'host-r1/RESULT.json';need(pin(qpath)['sha256']==QUALIFIED_RESULT_SHA,'qualified original fixture result')
  qualified=json.loads(qpath.read_bytes());need(qualified['passed'] is True,'original launch qualification')
  build_path=jar.parent/'RESULT.json';build=json.loads(build_path.read_bytes());lock_path=PRODUCT/'CLOSURE.json';lock=json.loads(lock_path.read_bytes())
  need(build['passed'] is True and build['version_code']==264 and build['version_name']=='0.264.0-local-bg-launch-cleanup'
   and build['compiled_app']==pin(jar) and build['closure_sha256']==pin(lock_path)['sha256']
   and pin(jar)['sha256']==a.expected_jar_sha256,'actual final build and JAR binding')
  smpath=PRODUCT/'SOURCE-MANIFEST.json';sm=json.loads(smpath.read_bytes());need(sm==lock['source_files'],'final source manifest')
  edits_path=PRODUCT/'overlay264-evidence/permission/EXACT-CHANGES.json';need(pin(edits_path)['sha256']==PERMISSION_EDITS_SHA,'reviewed permission transformations')
  edits=json.loads(edits_path.read_bytes())['edits']
  final_b=(PRODUCT/'source'/BROKER).read_bytes();final_o=(PRODUCT/'source'/OWNED).read_bytes()
  need(sha(final_b)==sm[BROKER]==FINAL_BROKER_SHA and sha(final_o)==sm[OWNED]==OWNED_SHA,'exact combined launch source pins')
  restored=final_b.decode()
  broker_edits=[e for e in edits if e['path']==BROKER]
  need(broker_edits,'permission Broker overlay is present')
  for e in reversed(broker_edits):
   need(restored.count(e['new'])==e['count'],'unique inverse permission edit')
   restored=restored.replace(e['new'],e['old'])
  need(sha(restored.encode())==LAUNCH_BROKER_SHA and restored.encode()==(ORIGINAL/'candidate'/BROKER).read_bytes(),'only reviewed permission delta over qualified Broker')
  need(final_o==(ORIGINAL/'candidate'/OWNED).read_bytes(),'qualified owned task unchanged')
  # Reapply the existing concrete source/call-count assertions to the approved
  # launch projection; the compiled methods below execute the actual merged JAR.
  before=helper.method(final_o.decode(),'public synchronized void beforeGeneralDispatch(')
  need(before.count('platform.guard()')==2 and before.count('requirePrepared()')==1 and 'readRecents()' not in before,'one prepared/current-history call')
  need(before.index('platform.guard()')<before.index('actual(true)')<before.index('requirePrepared()')<before.rindex('platform.guard()')<before.index('dispatchMarked=true'),'before/after full guards preserved')
  bridge=helper.method(final_b.decode(),'private void prepareGeneralProfileDispatch(')
  need(bridge.count('requireGeneralProfileDispatch(')==2 and bridge.count('beforeGeneralDispatch(')==1 and 'guard(' not in bridge,'single owned preparation')
  launch=helper.method(final_b.decode(),'private boolean launchProfile(BrokerProtocol.Request r,boolean initialization)')
  need('if(config.generalAppLease&&!initialization)prepareGeneralProfileDispatch(r,initial);' in launch,'actual normal launch routing')
  need('else{\n                guard(r,true);\n                if(!initial.same(profileReadback.activity))throw new BrokerProtocol.Refusal("PROFILE_ACTIVITY_INFO_CHANGED");\n                profileOwnedTask.beforeDispatch();\n            }' in launch,'legacy/initialization branch preserved')
  deps=[PRODUCT/p for p in lock['compiler_dependencies']];need(len(deps)==8,'eight compiler dependencies')
  java=Path(lock['external_tools']['java']['path']);javac=Path(lock['external_tools']['javac']['path']);javap=javac.parent/'javap'
  for k,p in [('java',java),('javac',javac)]:need(pin(p)==lock['external_tools'][k],'compiler input differs')
  fixtures=sorted((ORIGINAL/'tests').rglob('*.java'));need(len(fixtures)==2,'two qualified fixtures only')
  approved={p['path']:p for p in qualified['inputs']}
  for p in fixtures:need(pin(p)==approved[str(p)],'exact original fixture bytes')
  fixed=[pin(p) for p in [Path(__file__).resolve(),ORIGINAL/'run_host.py',qpath,build_path,lock_path,smpath,jar,edits_path,
   PRODUCT/'source'/BROKER,PRODUCT/'source'/OWNED,java,javac,javap]+deps+fixtures]
  fc=out/'fixture-classes';fc.mkdir();cp=os.pathsep.join(map(str,[jar]+deps))
  env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp'))
  def run(label,argv):
   argv=list(map(str,argv));p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=180,env=env,cwd=ROOT)
   so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(p.stdout);se.write_bytes(p.stderr)
   result['steps'].append(dict(label=label,argv=argv,exit_code=p.returncode,stdout=pin(so),stderr=pin(se)))
   need(p.returncode==0,label+' failed '+p.stderr.decode(errors='replace')[-3000:]);return p.stdout.decode()
  run('compile-fixtures-only',[javac,'-J-XX:-UsePerfData','--release','8','-proc:none','-implicit:none','-sourcepath','',
   '-encoding','UTF-8','-cp',cp,'-d',fc,*fixtures])
  with zipfile.ZipFile(jar) as z:production_names=set(z.namelist())
  need(not production_names.intersection(p.relative_to(fc).as_posix() for p in fc.rglob('*.class')),'no production class shadow')
  actual=out/'actual-full264-HOST.json'
  run('actual-full264',[java,'-XX:-UsePerfData','-Djava.io.tmpdir='+str(out/'tmp'),'-cp',str(fc)+os.pathsep+cp,FIXTURE,'candidate',jar,actual])
  host=json.loads(actual.read_bytes());need(host['passed'] is True and host['cases']==28 and host['assertions']==240,'complete actual launch fixture result')
  byte=run('actual-owned-bytecode',[javap,'-c','-p','-classpath',jar,'org.trillionnium.hepta.background.ProfileOwnedTask'])
  bm=helper.bc_method(byte,'beforeGeneralDispatch');need(bm.count('InterfaceMethod org/trillionnium/hepta/background/ProfileOwnedTask$Platform.guard:')==2
   and bm.count('// Method requirePrepared:')==1 and '// Method readRecents:' not in bm,'compiled new method has two guards and one history')
  need(helper.bc_method(byte,'requirePrepared').count('// Method readRecents:')==1,'compiled full current-history retained')
  byte=run('actual-broker-bytecode',[javap,'-c','-p','-classpath',jar,'org.trillionnium.hepta.background.BackgroundDisplayBroker'])
  bm=helper.bc_method(byte,'prepareGeneralProfileDispatch');need(bm.count('// Method requireGeneralProfileDispatch:')==2
   and bm.count('ProfileOwnedTask.beforeGeneralDispatch:')==1,'compiled phase identity checks retained')
  for row in fixed:need(pin(Path(row['path']))==row,'input changed during qualification')
  result.update(passed=True,product=pin(jar),build_result=pin(build_path),source_manifest=pin(smpath),original_qualification=pin(qpath),
   permission_overlay_inverse_to_launch_exact=True,actual_host=pin(actual),cases=host['cases'],assertions=host['assertions'],inputs=fixed,
   scope='Original real launch fixture; synthetic I/O ports/clock; no Android timing or business success assertion')
 except BaseException as e:result.update(error=type(e).__name__,message=str(e),traceback=traceback.format_exc())
 result['elapsed_seconds']=time.monotonic()-started
 saved=put(out/'RESULT.json',result);print(json.dumps(dict(passed=result['passed'],result=saved,error=result.get('message'))),flush=True)
 return 0 if result['passed'] else 2
if __name__=='__main__':raise SystemExit(main())
