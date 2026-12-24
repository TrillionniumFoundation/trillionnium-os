#!/usr/bin/env python3
"""HOST-only helper composition, never executes a helper or Android API."""
from pathlib import Path
import json,hashlib,subprocess,sys,zipfile,time,difflib,traceback,argparse
ROOT=Path(__file__).resolve().parent
SOURCE=ROOT/'source'
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--config',type=Path,required=True)
parser.add_argument('--out',type=Path,required=True)
args=parser.parse_args()
BUILD=args.out.resolve()
assert not BUILD.exists() and ROOT not in BUILD.parents and BUILD not in ROOT.parents
BASE_SHA='310da171a5904e82aa8647f28936e38bef647f70edb647b70060073bc72dc576'
def pin(p):
 p=Path(p); b=p.read_bytes()
 return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def verified(p,n,h):
 x=pin(p);assert x['bytes']==n and x['sha256']==h,x;return x
compiler=ROOT/'EXTERNAL-INPUTS.json'
C=json.loads(compiler.read_text())
source_manifest=ROOT/'SOURCE-MANIFEST.json'
declared=json.loads(source_manifest.read_text())
assert set(declared)=={str(p.relative_to(SOURCE)) for p in SOURCE.rglob('*.java')}
for name,x in declared.items(): verified(SOURCE/name,x['bytes'],x['sha256'])
config=json.loads(args.config.read_text())
assert set(config)=={'tools','libraries','baseline_dex'}
assert set(config['tools'])==set(C['tools'])=={'java','javac','d8'}
assert set(config['libraries'])==set(C['libraries'])
refs=[pin(compiler),pin(source_manifest),pin(args.config)]
for section in ['tools','libraries']:
 for name,x in C[section].items():
  refs.append(verified(config[section][name],x['bytes'],x['sha256']))
JAVA=config['tools']['java'];JAVAC=config['tools']['javac'];R8=config['tools']['d8']
ANDROID=config['libraries']['android.jar'];JSON=config['libraries']['json-20240303.jar']
names=['baksmali-2.5.2.jar','dexlib2-2.5.2.jar','error_prone_annotations-2.2.0.jar','failureaccess-1.0.1.jar','guava-27.1-android.jar','j2objc-annotations-1.1.jar','jcommander-1.64.jar','jsr305-3.0.2.jar','listenablefuture-9999.0-empty-to-avoid-conflict-with-guava.jar','util-2.5.2.jar']
assert set(C['libraries'])==set(names)|{'android.jar','json-20240303.jar'}
toolrefs=[verified(config['libraries'][n],C['libraries'][n]['bytes'],C['libraries'][n]['sha256']) for n in names]
CP=':'.join(x['path'] for x in toolrefs)+':'+JSON
BASELINE=Path(config['baseline_dex']).resolve()
verified(BASELINE,109736,BASE_SHA)
BUILD.mkdir(mode=0o700,exist_ok=False)
for d in ['donor-classes','donor-dex','tool-classes']: (BUILD/d).mkdir()
inputpins=[pin(p) for p in sorted(SOURCE.rglob('*.java'))]+refs+toolrefs+[pin(BASELINE)]
(BUILD/'BUILD-INPUTS.json').write_text(json.dumps({'compiler_manifest':pin(compiler),'exact_inputs':inputpins,'java_installation_required':str(Path(JAVA).parent.parent),'original_java_reconstructed':False},indent=2)+'\n')
steps=[]
def run(name,args,timeout=90):
 t=time.monotonic();p=subprocess.run(args,cwd=ROOT,capture_output=True,text=True,timeout=timeout)
 (BUILD/(name+'.stdout')).write_text(p.stdout);(BUILD/(name+'.stderr')).write_text(p.stderr)
 steps.append({'name':name,'argv':args,'exit_code':p.returncode,'seconds':round(time.monotonic()-t,3),'stdout':pin(BUILD/(name+'.stdout')),'stderr':pin(BUILD/(name+'.stderr'))})
 print(json.dumps({'step':name,'exit_code':p.returncode}),flush=True)
 if p.returncode:raise RuntimeError(name+': '+p.stderr[-4000:])
 return p.stdout
try:
 package=SOURCE/'org/trillionnium/hepta/displayprobe'
 run('compile-donor',[JAVAC,'--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-cp',ANDROID+':'+JSON,'-d',str(BUILD/'donor-classes')]+[str(p) for p in sorted(package.glob('*.java'))])
 jar=BUILD/'donor.jar'
 with zipfile.ZipFile(jar,'x') as z:
  for p in sorted((BUILD/'donor-classes').rglob('*.class')):
   info=zipfile.ZipInfo(str(p.relative_to(BUILD/'donor-classes')),(1980,1,1,0,0,0));z.writestr(info,p.read_bytes())
 run('dex-donor',[JAVA,'-Xmx512m','-XX:-UsePerfData','-cp',R8,'com.android.tools.r8.D8','--min-api','29','--lib',ANDROID,'--output',str(BUILD/'donor-dex'),str(jar)])
 run('compile-transform',[JAVAC,'--release','17','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','','-cp',CP,'-d',str(BUILD/'tool-classes'),str(SOURCE/'InsertActivation.java'),str(SOURCE/'CensusConsistencyMerge.java')])
 run('transform',[JAVA,'-Xmx512m','-XX:-UsePerfData','-cp',str(BUILD/'tool-classes')+':'+CP,'CensusConsistencyMerge',str(BASELINE),str(BUILD/'donor-dex/classes.dex'),str(BUILD/'probe.dex'),str(BUILD/'DEX-PROOF.json')])
 for kind,p in [('original',BASELINE),('candidate',BUILD/'probe.dex')]:
  run('disassemble-'+kind,[JAVA,'-Xmx256m','-XX:-UsePerfData','-cp',CP,'org.jf.baksmali.Main','disassemble',str(p),'-o',str(BUILD/('smali-'+kind)),'-j','1'])
 before=BUILD/'smali-original';after=BUILD/'smali-candidate'
 diffs=[]
 for rel in sorted({str(p.relative_to(before)) for p in before.rglob('*.smali')}|{str(p.relative_to(after)) for p in after.rglob('*.smali')}):
  a=(before/rel).read_text().splitlines(True) if (before/rel).exists() else []
  b=(after/rel).read_text().splitlines(True) if (after/rel).exists() else []
  if a!=b:diffs.extend(difflib.unified_diff(a,b,fromfile='original/'+rel,tofile='candidate/'+rel))
 (BUILD/'DEX-SEMANTIC.patch').write_text(''.join(diffs))
 for x in inputpins:verified(x['path'],x['bytes'],x['sha256'])
 proof=json.loads((BUILD/'DEX-PROOF.json').read_text());assert proof['passed'] and proof['inverse_original_bytes_equal']
 verified(BUILD/'probe.dex',111940,'c418464c4b9ed7ac55c9d444ca6428c0e7a3cc22bb05a238d6ea447cc377a489')
 result={'schema':'hepta.outer-census-helper-build.v1','passed':True,'phone_operations':0,'android_executed':False,'helper_executed':False,'tests_pending':True,'candidate':pin(BUILD/'probe.dex'),'dex_proof':pin(BUILD/'DEX-PROOF.json'),'dex_diff':pin(BUILD/'DEX-SEMANTIC.patch'),'inputs':pin(BUILD/'BUILD-INPUTS.json'),'steps':steps}
except BaseException as e:
 result={'schema':'hepta.outer-census-helper-build.v1','passed':False,'phone_operations':0,'error':repr(e),'traceback':traceback.format_exc(),'steps':steps}
(BUILD/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps({'passed':result['passed'],'result':pin(BUILD/'RESULT.json'),'candidate':result.get('candidate'),'error':result.get('error')}),flush=True)
if not result['passed']:sys.exit(1)
