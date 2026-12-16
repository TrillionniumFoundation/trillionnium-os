#!/usr/bin/env python3
"""HOST-only new adapter compile and exact three-method fe888 transformation."""
from pathlib import Path
import argparse,hashlib,json,os,stat,subprocess,sys,traceback,zipfile
sys.dont_write_bytecode=True
R=Path(__file__).resolve().parent
ENV={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8','LC_ALL':'C.UTF-8'}
BASE_SHA='fe8881466f4f59458ea94b490493d416e9b80c991bc67a784f70bbdff048b540'
PREFIX='org/trillionnium/hepta/displayprobe/'
EXPECTED_CLASSES={PREFIX+'PolicyPublicationRetry'+suffix+'.class' for suffix in ('','$Attempt','$Outcome','$TrackedSink')}
def need(v,m):
 if not v:raise RuntimeError(m)
def raw(p):
 p=Path(p);a=p.lstat();need(p.resolve()==p and stat.S_ISREG(a.st_mode),'canonical regular input required: '+str(p))
 b=p.read_bytes();z=p.lstat();need(all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'input changed')
 return b
def ref(p):
 b=raw(p);return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def check(pin):
 need(ref(pin['path'])==pin,'pinned input differs: '+pin['path']);return pin['path']
def jar(path,root,files):
 with zipfile.ZipFile(path,'x',compression=zipfile.ZIP_DEFLATED) as z:
  for p in sorted(files):
   i=zipfile.ZipInfo(p.relative_to(root).as_posix(),(1980,1,1,0,0,0));i.compress_type=zipfile.ZIP_DEFLATED;z.writestr(i,raw(p))
def save(path,value):
 with path.open('x',encoding='utf-8') as f:f.write(json.dumps(value,ensure_ascii=False,indent=2)+'\n');f.flush();os.fsync(f.fileno())
 return ref(path)
def main():
 p=argparse.ArgumentParser();p.add_argument('--output',required=True);p.add_argument('--manifest-sha256',required=True);p.add_argument('--tool-pins',required=True);a=p.parse_args()
 need(sys.flags.isolated==1 and sys.flags.optimize==0,'isolated Python required')
 manifest=R/'SOURCE-INPUTS.json';need(ref(manifest)['sha256']==a.manifest_sha256,'caller-bound source manifest')
 m=json.loads(raw(manifest));need(m['schema']=='hepta.policy-ephemeral-source-inputs.v1','source manifest schema')
 def source_guard():
  for x in m['files']:
   q=Path(x['path']);need(not q.is_absolute() and '..' not in q.parts,'relative source path');check(dict(x,path=str(R/q)))
 source_guard();out=Path(a.output);need(out.is_absolute() and out.parent.resolve()==out.parent,'absolute canonical output');out.mkdir(exist_ok=False)
 report=dict(schema='hepta.policy-ephemeral-host-build.v1',passed=False,phone_operations=0,android_api_executed=False,helper_executed=False,
  original_java_recompiled=False,semantic_fixture_is_not_production=True,source_manifest=ref(manifest),steps=[])
 try:
  tp=Path(a.tool_pins);pins=json.loads(raw(tp));report['tool_pins']=ref(tp)
  tools={k:check(v) for k,v in pins['tools'].items()};deps=[check(v) for v in pins['dex_dependencies']]
  base=R/'inputs/fixed-current-helper.dex';need(ref(base)['bytes']==101628 and ref(base)['sha256']==BASE_SHA,'actual fixed fe888 input')
  report['fixed_dex']=ref(base)
  box=[tools['bwrap'],'--unshare-net','--ro-bind','/','/','--bind',str(out),str(out),'--proc','/proc','--dev','/dev','--tmpfs','/tmp','--chdir',str(out),'--']
  def run(name,argv,timeout=120):
   argv=list(map(str,argv));d=subprocess.run(box+argv,stdin=subprocess.DEVNULL,env=ENV,capture_output=True,timeout=timeout)
   so=out/(name+'.stdout');se=out/(name+'.stderr');so.write_bytes(d.stdout);se.write_bytes(d.stderr)
   report['steps'].append(dict(name=name,argv=argv,exit=d.returncode,stdout=ref(so),stderr=ref(se)))
   need(d.returncode==0,name+' failed: '+d.stderr.decode('utf-8','replace')[-6000:]);return d.stdout
  abi=out/'abi-classes';abi.mkdir()
  run('compile-abi',[tools['javac'],'-source','8','-target','8','-g','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-d',abi,*sorted((R/'compile-abi').rglob('*.java'))])
  abi_jar=out/'compile-only-abi.jar';jar(abi_jar,abi,abi.rglob('*.class'));report['compile_only_abi']=ref(abi_jar)
  classes=out/'adapter-classes';classes.mkdir()
  run('compile-adapter',[tools['javac'],'-source','8','-target','8','-g','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-cp',abi_jar,'-d',classes,*sorted((R/'source').rglob('*.java'))])
  classfiles=sorted(classes.rglob('*.class'));need({x.relative_to(classes).as_posix() for x in classfiles}==EXPECTED_CLASSES,'exact four new class closure')
  adapter=out/'policy-publication-retry.jar';jar(adapter,classes,classfiles);report['adapter_jar']=ref(adapter)
  fixture=out/'semantic-fixture-classes';fixture.mkdir()
  run('compile-semantic-fixture',[tools['javac'],'--release','17','-g','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-d',fixture,*sorted((R/'test-fixture').rglob('*.java'))])
  need(all(x.name.startswith('PolicyObservationExchange') for x in fixture.rglob('*.class')),'fixture cannot shadow new adapter')
  tests=out/'test-classes';tests.mkdir()
  run('compile-tests',[tools['javac'],'--release','17','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-cp',str(adapter)+':'+str(fixture),'-d',tests,*sorted((R/'host-tests').rglob('*.java'))])
  need(all(x.name.startswith('PolicyPublicationRetryRegression') for x in tests.rglob('*.class')),'tests cannot shadow adapter or original semantic fixture')
  test_result=out/'TEST-RESULT.json'
  traw=run('test-actual-adapter',[tools['java'],'-XX:-UsePerfData','-cp',str(tests)+':'+str(adapter)+':'+str(fixture),'org.trillionnium.hepta.displayprobe.PolicyPublicationRetryRegression',adapter,report['adapter_jar']['sha256'],test_result])
  need(traw==raw(test_result),'regression stdout/result bytes');tr=json.loads(traw)
  need(tr['passed'] is True and tr['actual_adapter_jar']==report['adapter_jar'] and tr['phone_operations']==0 and tr['fixed_dex_executed'] is False and tr['production_abi_stubs_packaged'] is False,'qualified adapter fixture provenance')
  report['regression']=ref(test_result);report['cases']=tr['cases'];report['assertions']=tr['assertions']
  dex=out/'adapter-dex';dex.mkdir()
  run('d8-adapter',[tools['java'],'-Xmx512m','-cp',tools['d8'],'com.android.tools.r8.D8','--min-api','26','--lib',tools['android_jar'],'--classpath',abi_jar,'--no-desugaring','--output',dex,adapter])
  need(sorted(x.name for x in dex.iterdir())==['classes.dex'],'one new adapter DEX')
  report['adapter_dex']=ref(dex/'classes.dex')
  toolclasses=out/'tool-classes';toolclasses.mkdir();toolcp=':'.join(deps+[tools['json_jar']])
  run('compile-patcher',[tools['javac'],'--release','17','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-cp',toolcp,'-d',toolclasses,R/'build-tools/InsertActivation.java',R/'build-tools/InsertPolicyRetry.java'])
  dp=out/'DEX-PROOF.json'
  draw=run('transform-and-independent-inverse',[tools['java'],'-Xmx512m','-cp',str(toolclasses)+':'+toolcp,'InsertPolicyRetry',base,dex/'classes.dex',out/'probe.dex',dp])
  need(draw==raw(dp),'DEX proof stdout/result bytes');d=json.loads(draw)
  need(d['passed'] is True and d['original_dex']==report['fixed_dex'] and d['changed_original_methods']==3 and d['changed_methods_strict_inverse_equal'] is True and d['all_other_durable_sync_calls_preserved'] is True and d['abi_or_semantic_fixture_classes_packaged'] is False,'actual fixed DEX qualification')
  report['dex_proof']=ref(dp);report['final_dex']=ref(out/'probe.dex')
  source_guard();check(report['fixed_dex']);check(report['adapter_jar']);check(report['adapter_dex']);check(report['tool_pins'])
  for v in pins['tools'].values():check(v)
  for v in pins['dex_dependencies']:check(v)
  report['all_inputs_unchanged']=True;report['passed']=True
 except Exception as e:
  report['error']=type(e).__name__+': '+str(e);report['traceback']=traceback.format_exc()
 result=save(out/'RESULT.json',report)
 print(json.dumps(dict(passed=report['passed'],result=result,error=report.get('error'),final_dex=report.get('final_dex'),cases=report.get('cases'),assertions=report.get('assertions')),ensure_ascii=False),flush=True)
 return 0 if report['passed'] else 1
if __name__=='__main__':sys.exit(main())
