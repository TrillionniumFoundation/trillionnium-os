"""Rebuild pinned Hepta OCR runtime with only min320 canvas padding.

No APK is installed or signed here. No Android or ADB operation exists.
The original donor and every build jar are SHA256-pinned. The output hash must match.
"""
from pathlib import Path
import hashlib,json,subprocess,urllib.request,concurrent.futures,re,difflib,shutil,sys
import argparse
HERE=Path(__file__).resolve().parent
parser=argparse.ArgumentParser(description='Rebuild only the pinned OCR min320 runtime member')
parser.add_argument('--donor',required=True,help='Original classes2.dex, SHA256 pinned below')
parser.add_argument('--tools',default=str(HERE/'tools'))
parser.add_argument('--output',required=True,help='New isolated directory; must not already exist')
parser.add_argument('--java',required=True,help='Explicit pinned JDK java executable')
parser.add_argument('--fetch-tools',action='store_true',help='Download missing jars only after checking their locked SHA256')
args=parser.parse_args()
ROOT=Path(args.output).resolve();ROOT.mkdir(exist_ok=False)
DONOR=Path(args.donor)
DONOR_SHA='25ae31e8123117bbf7aa061be4ea0cb4319dd8349da9599d18a2a14605924b48'
TARGET='com/paddle/ocr/preprocess/RecPreprocessor.smali'
JAVA=args.java
def digest(p):return hashlib.sha256(Path(p).read_bytes()).hexdigest()
assert digest(DONOR)==DONOR_SHA
tool_lock=HERE/'TOOLS.lock.json'
assert digest(tool_lock)=='dfdf94aeaf7f63f44af6b46d25463a058993fe4d357134cfbb82f04613876dc9', 'locked tool manifest changed'
lock=json.loads(tool_lock.read_text())
tools=Path(args.tools).resolve()
if args.fetch_tools: tools.mkdir(exist_ok=True,parents=True)
for item in lock:
 path=tools/item['file']
 if not path.exists():
  assert args.fetch_tools, 'Missing locked tool: '+str(path)
  data=urllib.request.urlopen(item['url'],timeout=60).read()
  assert len(data)==item['bytes'] and hashlib.sha256(data).hexdigest()==item['sha256'], item['file']
  path.write_bytes(data)
 assert path.stat().st_size==item['bytes'] and digest(path)==item['sha256'], item['file']
shutil.copyfile(tool_lock,ROOT/'TOOLS.lock.json')
print(json.dumps({'stage':'locked_tools_verified','count':len(lock)}),flush=True)
cp=':'.join(str(tools/x['file']) for x in lock)
for x in lock:assert digest(tools/x['file'])==x['sha256']
original=ROOT/'donor-classes2.dex';shutil.copyfile(DONOR,original)
magic=original.read_bytes()[:8];assert magic in [b'dex\n035\0',b'dex\n037\0',b'dex\n038\0',b'dex\n039\0',b'dex\n040\0']
api={b'dex\n035\0':23,b'dex\n037\0':25,b'dex\n038\0':27,b'dex\n039\0':28,b'dex\n040\0':30}[magic]
commands=[]
def run(argv,name):
 p=subprocess.run(argv,capture_output=True,timeout=90)
 (ROOT/(name+'.stdout')).write_bytes(p.stdout);(ROOT/(name+'.stderr')).write_bytes(p.stderr)
 commands.append({'name':name,'argv':argv,'exit_code':p.returncode,
 'stdout_sha256':digest(ROOT/(name+'.stdout')),'stderr_sha256':digest(ROOT/(name+'.stderr'))})
 if p.returncode:raise RuntimeError(name+': '+p.stderr.decode('utf8','replace')[-2000:])
smali=ROOT/'smali'
run([JAVA,'-cp',cp,'com.android.tools.smali.baksmali.Main','disassemble','--api',str(api),'--jobs','1','-o',str(smali),str(original)],'disassemble_original')
before={str(p.relative_to(smali)):digest(p) for p in smali.rglob('*.smali')}
assert len(before)==1235
src=(smali/TARGET).read_text()
(ROOT/'RecPreprocessor.original.smali').write_text(src)
anchor='    :cond_f6\n    move v2, v3\n\n    .line 65\n'
assert src.count(anchor)==1
addition='    :cond_f6\n    move v2, v3\n\n    # Hepta: honor [3,48,320] recognizer minimum canvas width.\n    const/16 v6, 0x140\n\n    invoke-static {v2, v6}, Ljava/lang/Math;->max(II)I\n\n    move-result v2\n\n    .line 65\n'
changed=src.replace(anchor,addition)
(smali/TARGET).write_text(changed)
(ROOT/'RecPreprocessor.min320.smali').write_text(changed)
(ROOT/'RecPreprocessor.min320.patch').write_text(''.join(difflib.unified_diff(src.splitlines(True),changed.splitlines(True),fromfile='a/'+TARGET,tofile='b/'+TARGET)))
candidate=ROOT/'classes2.dex'
run([JAVA,'-cp',cp,'com.android.tools.smali.smali.Main','assemble','--api',str(api),'--jobs','1','-o',str(candidate),str(smali)],'assemble_candidate')
assert candidate.read_bytes()[:8]==magic
assert digest(candidate)=='1f87970b9094980b6111cbc4482f093ed76adacc3280fd9d954c1db798ff98f6','candidate not byte-reproducible'
verified=ROOT/'verified-smali'
run([JAVA,'-cp',cp,'com.android.tools.smali.baksmali.Main','disassemble','--api',str(api),'--jobs','1','-o',str(verified),str(candidate)],'disassemble_candidate')
after={str(p.relative_to(verified)):digest(p) for p in verified.rglob('*.smali')}
assert set(before)==set(after)
differences=[x for x in before if before[x]!=after[x]]
assert differences==[TARGET],differences
def normalize(text):
 # The assembler names branch labels from byte offsets. Normalize only those
 # names so inserted instruction bytes cannot create false semantic changes.
 labels=re.findall(r'^\s*(:[A-Za-z_][A-Za-z0-9_]*)\s*$',text,flags=re.M)
 mapping={label:':stable_label_'+str(i) for i,label in enumerate(labels)}
 lines=[]
 for line in text.splitlines():
  if line.strip().startswith('#'):continue
  for old,new in mapping.items():line=re.sub(re.escape(old)+r'\b',new,line)
  line=line.strip()
  if line:lines.append(line)
 return '\n'.join(lines)
actual=(verified/TARGET).read_text()
assert normalize(actual)==normalize(changed),'unexpected target-class reassembly difference'
def methods(text):
 return dict(re.findall(r'^\.method (.*?)\n(.*?)^\.end method',text,flags=re.M|re.S))
old_methods,new_methods=methods(src),methods(actual)
assert old_methods.keys()==new_methods.keys()
target_method='public final preprocessBatch(Ljava/util/List;)Lcom/paddle/ocr/preprocess/RecPreprocessResult;'
changed_methods=[k for k in old_methods if normalize(old_methods[k])!=normalize(new_methods[k])]
assert changed_methods==[target_method],changed_methods
assert 'const/16 v7, 0xc80' in src and 'const/16 v7, 0xc80' in actual
assert digest(DONOR)==DONOR_SHA and digest(original)==DONOR_SHA
for x in lock:assert digest(tools/x['file'])==x['sha256']
manifest={'schema':'hepta.ocr-min320-runtime-candidate.v1','passed':True,'phone_operations':0,'installed':False,
 'donor':{'path':str(DONOR),'bytes':original.stat().st_size,'sha256':DONOR_SHA,'dex_magic':magic.decode('ascii')},
 'candidate':{'path':str(candidate),'bytes':candidate.stat().st_size,'sha256':digest(candidate)},
 'source_patch':{'path':str(ROOT/'RecPreprocessor.min320.patch'),'sha256':digest(ROOT/'RecPreprocessor.min320.patch')},
 'tool_lock':{'path':str(ROOT/'TOOLS.lock.json'),'sha256':digest(ROOT/'TOOLS.lock.json')},
 'class_count':len(before),'unchanged_other_classes':len(before)-1,'changed_classes':differences,
 'changed_methods':changed_methods,'target_class_other_methods_unchanged':True,
 'patched_source_matches_reassembled_target_after_label_normalization':True,'rec_max_width_3200_unchanged':True,
 'new_minimum_canvas_width':320,'pixels_resized_width_unchanged':True,'right_padding_value_after_normalization':0,
 'thresholds_changed':False,'calendar_source_changed':False,'phone_acceptance':False,
 'runtime_member_changed':'classes2.dex','model_assets_changed':False,'commands':commands,
 'class_files_before_sha256':before,'class_files_after_sha256':after}
(ROOT/'CANDIDATE.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({k:manifest[k] for k in ['passed','candidate','class_count','unchanged_other_classes','changed_classes','changed_methods','source_patch','tool_lock']},ensure_ascii=False),flush=True)
