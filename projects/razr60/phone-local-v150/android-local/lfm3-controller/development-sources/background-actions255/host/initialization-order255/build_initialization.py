#!/usr/bin/env python3
"""Build a fixed-input initialization order candidate on HOST; no phone API."""
from pathlib import Path
import hashlib,json,os,stat,subprocess,sys,traceback
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parent
OUT=ROOT/'build-r1'
BASE=Path('/home/qq/hepta-2817368e-policy-ephemeral-r1/build-r1/probe.dex')
QUALIFICATION=BASE.parent/'RESULT.json'
ENV={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8','LC_ALL':'C.UTF-8'}
def need(value,message):
 if not value:raise RuntimeError(message)
def raw(path):
 p=Path(path);a=p.lstat();need(stat.S_ISREG(a.st_mode) and p.resolve()==p,'canonical regular file required: '+str(p));b=p.read_bytes();z=p.lstat();need(all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'input changed');return b
def pin(path):
 b=raw(path);return {'path':str(path),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def check(ref):
 need(pin(ref['path'])==ref,'fixed input differs: '+ref['path']);return ref['path']
def save(path,value):
 with path.open('x',encoding='utf-8') as f:f.write(json.dumps(value,ensure_ascii=False,indent=2)+'\n');f.flush();os.fsync(f.fileno())
 return pin(path)
def main():
 need(sys.flags.isolated==1 and sys.flags.optimize==0,'isolated nonoptimized interpreter required')
 need(len(sys.argv)==2,'source manifest SHA required');manifest=ROOT/'SOURCE-INPUTS.json';need(pin(manifest)['sha256']==sys.argv[1],'source manifest mismatch')
 sources=json.loads(raw(manifest))
 def source_guard():
  for x in sources['files']:
   p=Path(x['path']);need(not p.is_absolute() and '..' not in p.parts,'bounded relative source required');check(dict(x,path=str(ROOT/p)))
 source_guard();OUT.mkdir(exist_ok=False)
 report={'schema':'hepta.helper-initialization-host-build.v1','passed':False,'phone_operations':0,'helper_executed':False,'android_api_executed':False,'source_manifest':pin(manifest),'steps':[]}
 try:
  check({'path':str(BASE),'bytes':105732,'sha256':'0c970f66ba7f6782d00e94e40ca9ad1584691c64e437842f250833b7db7b8c76'})
  check({'path':str(QUALIFICATION),'bytes':13437,'sha256':'bf3553a28364d31f21967a9c1bfe2530859aa2e67d226b651c27945d5fddadc7'})
  report['base_helper']=pin(BASE);report['base_qualification']=pin(QUALIFICATION)
  tp=ROOT/'TOOL-PINS.json';pins=json.loads(raw(tp));tools={k:check(v) for k,v in pins['tools'].items()};deps=[check(v) for v in pins['dex_dependencies']];report['tool_pins']=pin(tp)
  box=[tools['bwrap'],'--unshare-net','--ro-bind','/','/','--bind',str(OUT),str(OUT),'--proc','/proc','--dev','/dev','--tmpfs','/tmp','--chdir',str(OUT),'--']
  def run(name,argv):
   cmd=list(map(str,argv));r=subprocess.run(box+cmd,stdin=subprocess.DEVNULL,env=ENV,capture_output=True,timeout=120)
   so=OUT/(name+'.stdout');se=OUT/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
   report['steps'].append({'name':name,'argv':cmd,'exit_code':r.returncode,'stdout':pin(so),'stderr':pin(se)})
   need(r.returncode==0,name+' failed: '+r.stderr.decode('utf-8','replace')[-6000:]);return r.stdout
  classes=OUT/'tool-classes';classes.mkdir();cp=':'.join(deps+[tools['json_jar']])
  run('compile-patcher',[tools['javac'],'--release','17','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-cp',cp,'-d',classes,ROOT/'InsertActivation.java',ROOT/'ReorderInitialization.java'])
  proof=OUT/'DEX-PROOF.json';stdout=run('reorder-and-inverse',[tools['java'],'-Xmx512m','-XX:-UsePerfData','-cp',str(classes)+':'+cp,'ReorderInitialization',BASE,OUT/'probe.dex',proof])
  need(stdout==raw(proof),'exact proof stdout must equal preserved file');d=json.loads(stdout)
  need(d['passed'] is True and d['changed_methods']==1 and d['changed_method_strict_inverse_equal'] is True and d['created_receipt_fsync_preserved'] is True and d['all_deadline_watchdog_lease_stop_and_sync_methods_unchanged'] is True,'qualification mismatch')
  report.update({'proof':pin(proof),'final_dex':pin(OUT/'probe.dex'),'classes':d['classes'],'methods':d['methods'],'unchanged_methods':d['unchanged_methods'],'strict_inverse_equal':True})
  source_guard();check(report['base_helper']);check(report['base_qualification'])
  for x in pins['tools'].values():check(x)
  for x in pins['dex_dependencies']:check(x)
  report.update({'passed':True,'all_inputs_unchanged':True,'network_isolated_build':True})
 except Exception as e:report.update({'error':type(e).__name__+': '+str(e),'traceback':traceback.format_exc()})
 ref=save(OUT/'RESULT.json',report);print(json.dumps({'passed':report['passed'],'result':ref,'error':report.get('error'),'final_dex':report.get('final_dex')},ensure_ascii=False),flush=True)
 return 0 if report['passed'] else 1
if __name__=='__main__':sys.exit(main())
