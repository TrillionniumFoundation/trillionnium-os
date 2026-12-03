"""Exact final090 UI compiler membership and actual089 runner proof copies.

Every current Java source and runner remains the executed input. The retained
original report is an immutable complete original, used only for its closed
176-member compiler inventory. No historical sources are written or compiled.
"""
from pathlib import Path
import hashlib,json,importlib.util
HERE=Path(__file__).resolve().parent
RUNNER_PATH="tests/xiaomi-vl-auto/run_host.py"
RUNNER_089={'bytes': 17776, 'sha256': '4ccd1e24425f811e984e80f75bc53c33bf410a5b16e9173f1ce57548153d6faf'}
RUNNER_090={'bytes': 19016, 'sha256': '7c9b4d08932e00435a1deddf9c2a29bd6871ea217de4ab3730c26fa8670f2b8b'}
RUNNER_SEAMS=[('\ndef main():\n', "\ndef current089_qualification(root):\n    import importlib.util\n    from pathlib import Path\n    paths=[Path(root)/'tests/source089-qualification'/n for n in ('predecessor.py','source-splices.json')]\n    pins=((7837, 'aced8ce43f1027f9e2f8bd9fdcecd91e0eb08667e9e11dbc7bdce0b8e05f038a'),\n          (131837, '56a858da308a8860b47cf023af5ff812613eed281a99695fd590e46c53ead506'))\n    for path,pin in zip(paths,pins):\n        raw=path.read_bytes()\n        if (len(raw),hashlib.sha256(raw).hexdigest())!=pin:\n            raise RuntimeError('exact089 qualification author and data required')\n    spec=importlib.util.spec_from_file_location('current089_complete_source_qualification',paths[0])\n    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)\n    return module\n\ndef main():\n"), ("        r['source082_qualification_inputs']=[ref(source082_path),ref(source082_data)]\n        for rel,h in FIXED.items():\n            current=(source/rel).read_bytes();qualified=current\n            if rel=='src/org/trillionnium/hepta/local/MainActivity.java':\n                qualified,source087_proof=source087.predecessor(current)\n                r['source087_UI_qualification']=source087_proof\n", "        r['source082_qualification_inputs']=[ref(source082_path),ref(source082_data)]\n        current089=current089_qualification(source)\n        r['source089_inputs']=[ref(p) for p in current089.source_inputs(source)]\n        for rel,h in FIXED.items():\n            current=(source/rel).read_bytes();qualified=current\n            if rel in ('src/org/trillionnium/hepta/local/MainActivity.java','src/org/trillionnium/hepta/local/BackgroundAutoTargetPreferences.java','src/org/trillionnium/hepta/local/RuntimeConfigTransaction.java','tests/native-auto-target/host_ports.py'):\n                qualified,current_proof=current089.predecessor(current,rel)\n                r.setdefault('source089_qualification',{})[rel]=current_proof\n            if rel=='src/org/trillionnium/hepta/local/MainActivity.java':\n                qualified,source087_proof=source087.predecessor(qualified)\n                r['source087_UI_qualification']=source087_proof\n"), ("        r['fixed_sources']=[ref(source/x) for x in FIXED]\n        r['source_head']=subprocess.check_output(['git','rev-parse','HEAD'],cwd=source,text=True).strip()\n        r['source_status_before']=subprocess.check_output(['git','status','--porcelain'],cwd=source,text=True)\n        canonical=load(source/'tests/native-auto-target/run_host.py','actual_auto_for_stageA')\n", "        r['fixed_sources']=[ref(source/x) for x in FIXED]\n        r['source_head']=None\n        r['source_identity_kind']='complete_filesystem_snapshot_no_git_commit_claimed'\n        r['source_status_before']=current089.snapshot(source)\n        canonical=load(source/'tests/native-auto-target/run_host.py','actual_auto_for_stageA')\n"), ("             r['bundle_import_UI_source_proof']['actual_source'],'current UI source changed')\n        r['source_status_after']=subprocess.check_output(['git','status','--porcelain'],cwd=source,text=True)\n        need(r['source_status_after']==r['source_status_before'],'source changed')\n", "             r['bundle_import_UI_source_proof']['actual_source'],'current UI source changed')\n        r['source_status_after']=current089.snapshot(source)\n        need(r['source_status_after']==r['source_status_before'],'source changed')\n")]
ORIGINAL_REPORT={'bytes': 207736, 'sha256': '0fc9870c510ad5e2bfabee3b05faccfe9022a08fb7ef4b4fe52273fe5bdf1cf5'}
ORIGINAL_PATH=Path("/home/alex/hepta-razr-root1876-20261129/host185-current089-r1/diagnostic-r1/xiaomi-vl-automatic/RESULT.json")
ORIGINAL_SOURCE=Path("/home/alex/hepta-razr-root1876-20261129/host185-current089-r1/source")
ENTRY="src/org/trillionnium/hepta/local/PublicProfileRetainedPreparationCleanupMain.java"
ENTRY_PIN={"bytes":23261,"sha256":"3df915bea980d32d9a56474dc25c7197b8279714c65bddda9413a2bd3204e5cd"}
CURRENT108_RETAINED={'src/org/trillionnium/hepta/background/RetainedRecentIdentity.java': {'bytes': 8868, 'sha256': '7d34bb1470bd7079199ba714c223faa9459be6c2f4554407545d45b7168239cf'}, 'src/org/trillionnium/hepta/background/PreservedTargetRecents.java': {'bytes': 6964, 'sha256': '87c3a8b210e45744feb4660c4e145765c991c755dd5d432f4ae43b8681de1eb7'}, 'src/org/trillionnium/hepta/background/PublicDormantRecentRead.java': {'bytes': 15587, 'sha256': 'b783460d840f9eba62f8255bf268a7e94070ec20cfeb5f380f400a4820d35b1e'}, 'src/org/trillionnium/hepta/background/RetainedLiveRecovery.java': {'bytes': 32832, 'sha256': 'd0ebaa991a60e1c73befa790f07548bca9d05f5cab090dbc53a11ec4bd8914f3'}}
def need(ok,why):
    if not ok:raise RuntimeError("exact090 UI qualification: "+why)
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
CURRENT114_RETAINED={
    'src/org/trillionnium/hepta/background/RetainedPreparationPresentationOrigin.java':
        {'bytes':14405,'sha256':'7924f89d6165f765403684c39d76c93dd493db606e038f3630ddf94fb1c9cabf'},
    'src/org/trillionnium/hepta/background/RetainedPreparationPermissionExitOrigin.java':
        {'bytes':19279,'sha256':'868e0321f27ad74d05d47c0f01f0ac04bf4b867e458fe3b3100d413fbb3b38f8'},
}
SDK114_HELPER={'bytes': 17244, 'sha256': 'c17d5613829773575a41310ca02ea6b5696749e8ecf2aea8daf0f58c442313f4'}

def _same(left,right):
    return json.dumps(left,sort_keys=True,separators=(',',':'),allow_nan=False)==json.dumps(right,sort_keys=True,separators=(',',':'),allow_nan=False)

def _read114(row):
    import os,stat
    need(type(row)is dict and set(row)=={'path','bytes','sha256'}
         and type(row['path'])is str and type(row['bytes'])is int
         and row['bytes']>=0 and type(row['sha256'])is str
         and len(row['sha256'])==64 and all(c in '0123456789abcdef' for c in row['sha256']),
         'complete exact SDK114 input reference')
    p=Path(row['path'])
    need(p.is_absolute() and p.resolve(strict=True)==p and not p.is_symlink(),
         'canonical unaliased SDK114 input')
    with os.fdopen(os.open(p,os.O_RDONLY|os.O_NOFOLLOW),'rb') as f:
        before=os.fstat(f.fileno());raw=f.read();after=os.fstat(f.fileno())
    stamp=lambda x:(x.st_dev,x.st_ino,x.st_size,x.st_mtime_ns,x.st_ctime_ns)
    need(stat.S_ISREG(before.st_mode) and before.st_nlink==1 and stamp(before)==stamp(after)
         and pin(raw)=={k:row[k] for k in ('bytes','sha256')},'complete stable SDK114 bytes')
    return raw

def verify_sdk114(root,receipt,commands):
    """Replay fixed SDK preparation against actual recorded Java commands, without executing them."""
    root=Path(root)
    need(root.is_absolute() and root.resolve(strict=True)==root,'actual source root')
    path=root/'tools/current114_sdk.py'
    raw=_read114(dict(path=str(path),**SDK114_HELPER))
    spec=importlib.util.spec_from_file_location('_ui_current114_complete_sdk',path)
    module=importlib.util.module_from_spec(spec);exec(compile(raw,str(path),'exec'),module.__dict__)
    sdk=module.load(root)
    need(type(receipt)is dict,'complete actual114 SDK dependency receipt')
    expected=sdk.receipt()
    need(set(receipt)==set(expected)
         and _same({k:v for k,v in receipt.items() if k!='prepared_classpath_commands'},
                   {k:v for k,v in expected.items() if k!='prepared_classpath_commands'}),
         'all actual119 source, full1263 production classes, zero host entries, inputs and scope match')
    need(type(commands)is list and all(type(c)is dict for c in commands),
         'complete actual command sequence')
    java=[]
    for command in commands:
        argv=command.get('argv')
        need(type(argv)is list and bool(argv) and all(type(x)is str and x and '\x00' not in x for x in argv),
             'complete actual command argv')
        if Path(argv[0]).name in ('java','javac'):
            need(argv[0] in (sdk.java,sdk.javac) and type(command.get('exit_code'))is int
                 and command['exit_code']==0,'actual successful pinned JDK invocation')
            java.append(command)
    recipes=receipt['prepared_classpath_commands']
    need(type(recipes)is list and len(recipes)==len(java)>0,
         'every actual Java command has one SDK114 preparation recipe')
    seen=set()
    for recipe,command in zip(recipes,java):
        need(type(recipe)is dict and set(recipe)=={'original','with_actual_sdk116'}
             and all(type(recipe[k])is list and bool(recipe[k])
                     and all(type(x)is str and x and '\x00' not in x for x in recipe[k])
                     for k in recipe),'closed complete SDK114 argv recipe')
        need(recipe['original'][0] in (sdk.java,sdk.javac),'original explicit pinned JDK')
        prepared=sdk.argv(recipe['original'])
        need(prepared==recipe['with_actual_sdk116']==command['argv'],
             'exact preparation retains original fixture and appends SDK114 in the actual argv')
        key=tuple(prepared)
        need(key not in seen,'one distinct actual Java invocation per recipe');seen.add(key)
    need(_same(sdk.receipt(),receipt),'complete SDK receipt and ordered recipes replay exactly')
    inputs=receipt['inputs']
    need(set(inputs)=={'actual_class_inventory','actual_compile_result','full_builder_COMPILE-RESULT.json','full_builder_SDK-CLASS-INVENTORY.json','full_builder_SDK-CONFIG.json','full_builder_actual-build-inputs-r1.json','full_builder_compile119_mac.py','full_builder_compiler-source-manifest.json','full_builder_evidence/base-badging.stderr','full_builder_evidence/base-badging.stdout','full_builder_evidence/base-manifest.stderr','full_builder_evidence/base-manifest.stdout','full_builder_evidence/base-permissions.stderr','full_builder_evidence/base-permissions.stdout','full_builder_evidence/compile-complete-android.stderr','full_builder_evidence/compile-complete-android.stdout','full_builder_evidence/java-version.stderr','full_builder_evidence/java-version.stdout','full_builder_evidence/javac-version.stderr','full_builder_evidence/javac-version.stdout','full_builder_mac-build-receipt.json','helper','jar','java_only_compile','java_only_inventory','json_runtime','ready','sdk_import','source_manifest'},'closed actual119 full compiler/import/stage input references')
    for row in inputs.values():_read114(row)
    return dict(schema='hepta.current119.sdk-parent-replay.v1',inputs=dict(inputs),
        production_source_join=receipt['production_source_join'],actual_java_command_count=len(java),
        prepared_classpath_commands=recipes,actual_command_argv_verified=True,
        dependency_preparation_is_not_execution=True,phone_operations=0)

def verify_actual114_sdk(value,root):
    """The legacy field name is retained only when its entire receipt is explicitly SDK114."""
    fields=[k for k in ('actual_sdk_114','actual_sdk_111') if k in value]
    need(len(fields)==1,'one recorded SDK dependency field')
    keys=[k for k in ('commands','stages') if k in value]
    need(len(keys)==1,'one complete actual command list')
    result=verify_sdk114(root,value[fields[0]],value[keys[0]])
    result['recorded_field']=fields[0]
    return result

def _core():
    p=HERE/"source090.py";raw=p.read_bytes()
    need(pin(raw)=={"bytes":10635,"sha256":"a8982fb171c9796d1d745ec691929688e94e70d666b2f095b8adbcd10e6ff6b5"},"actual final090 author")
    spec=importlib.util.spec_from_file_location("_ui090_actual_source_core",p)
    m=importlib.util.module_from_spec(spec);exec(compile(raw,str(p),"exec"),m.__dict__)
    return m
def source_inputs(root,actual114=False):
    base=Path(root)/"tests/source089-qualification"
    rows=[base/"ui_current090.py",base/"provenance/ui-actual089-host-result.bin"]+_core().source_inputs(root)+[Path(root)/rel for rel in CURRENT108_RETAINED]
    if actual114:rows += [Path(root)/"tools/current114_sdk.py"]+[Path(root)/rel for rel in CURRENT114_RETAINED]
    return rows
def runner_predecessor_091(raw):
    """Qualification copy only; actual current runner/Java remain executed."""
    need(type(raw)is bytes,"complete current runner bytes")
    if pin(raw)==RUNNER_090:return raw
    need(pin(raw)=={'bytes': 19016, 'sha256': '67f8b1434bc719238fd1944ea2135b64464760ea2f3e69d927bfc61d0133ec8b'},"exact current091 runner")
    seams=((b"    import importlib.util\n    from pathlib import Path\n    paths=[Path(root)/'tests/source089-qualification'/n for n in ('predecessor.py','source-splices.json')]\n    pins=((7837, 'aced8ce43f1027f9e2f8bd9fdcecd91e0eb08667e9e11dbc7bdce0b8e05f038a'),\n          (131837, '56a858da308a8860b47cf023af5ff812613eed281a99695fd590e46c53ead506'))\n    for path,pin in zip(paths,pins):\n        raw=path.read_bytes()\n", b"    import importlib.util\n    from pathlib import Path\n    paths=[Path(root)/'tests/source089-qualification'/n for n in ('predecessor.py','source-splices.json')]\n    pins=((8378, '5dd41a40ebbe68263361d7cf4fdb9da1f9d2234ed8141b656e16f44c949b4ff0'),\n          (131837, '56a858da308a8860b47cf023af5ff812613eed281a99695fd590e46c53ead506'))\n    for path,pin in zip(paths,pins):\n        raw=path.read_bytes()\n"), (b"        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_081)\n        proof_path=source/'tests/xiaomi-vl-auto/combined_calendar_proof.py'\n        proof_ref=ref(proof_path)\n        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='24bf796b9790609865e72c2e8c0546e0b6d9724f07cfe6010e9efc25428ec82a',\n             'exact reviewed independent merge proof required')\n        proof_module=load(proof_path,'actual_stageA_calendar_merge_proof')\n        guard_reviewed,guard_proof=proof_module.historical_stage_guard_source(source,guard_prior)\n", b"        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_081)\n        proof_path=source/'tests/xiaomi-vl-auto/combined_calendar_proof.py'\n        proof_ref=ref(proof_path)\n        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='78720e1663b97e043e171673db0ea34b19e71744dc3114352f8eef3540d0c3dd',\n             'exact reviewed independent merge proof required')\n        proof_module=load(proof_path,'actual_stageA_calendar_merge_proof')\n        guard_reviewed,guard_proof=proof_module.historical_stage_guard_source(source,guard_prior)\n"))
    previous=raw
    for old,new in reversed(seams):
        need(previous.count(new)==1,"unique current091 runner inverse")
        previous=previous.replace(new,old,1)
    need(pin(previous)==RUNNER_090,"whole actual090 runner predecessor")
    restored=previous
    for old,new in seams:
        need(restored.count(old)==1,"unique current091 runner forward")
        restored=restored.replace(old,new,1)
    need(restored==raw,"whole actual current091 runner roundtrip")
    return previous

def runner_predecessor(raw):
    raw=runner_predecessor_091(raw)
    need(type(raw)is bytes and pin(raw)==RUNNER_090,"complete actual current runner")
    recorded=_core()._data()[1][RUNNER_PATH]
    need({k:recorded[k]for k in ("bytes","sha256")}==RUNNER_089,"actual compiled089 runner predecessor")
    text=raw.decode("utf-8")
    for old,new in reversed(RUNNER_SEAMS):
        need(text.count(new)==1,"unique complete runner inverse seam")
        text=text.replace(new,old,1)
    previous=text.encode("utf-8")
    need(pin(previous)==RUNNER_089,"whole actual089 runner predecessor")
    for old,new in RUNNER_SEAMS:
        need(text.count(old)==1,"unique complete runner forward seam")
        text=text.replace(old,new,1)
    need(text.encode("utf-8")==raw,"whole current runner roundtrip")
    return previous
def _members(rows,root,output):
    need(type(rows)is list and all(type(r)is dict for r in rows),"complete input rows")
    paths=[Path(r["path"])for r in rows]
    need(len(paths)==len(set(paths)) and all(p.is_absolute()for p in paths),"unique absolute input paths")
    result=set()
    for p in paths:
        if root in p.parents:label="source/"+p.relative_to(root).as_posix()
        elif output in p.parents:label="output/"+p.relative_to(output).as_posix()
        else:raise RuntimeError("exact090 UI qualification: compiler input outside actual source/generated closure: "+str(p))
        result.add(label)
    need(len(result)==len(rows),"complete normalized compiler member identity")
    return result
def compile_membership(value,root,output):
    root,output=Path(root),Path(output)
    p=HERE/"provenance/ui-actual089-host-result.bin";raw=p.read_bytes()
    need(pin(raw)==ORIGINAL_REPORT,"retained complete real089 result")
    old=json.loads(raw)
    need(old["schema"]=="hepta.xiaomi-vl-automatic.host.v1" and old["all_pass"]is True
         and old["compile_inputs_before"]==old["compile_inputs_after"],"actual passed089 compiler receipt")
    need([r["name"]for r in old["commands"]]==["compile","original-transitions","xiaomi-visual"]
         and all(type(r["exit_code"])is int and r["exit_code"]==0 for r in old["commands"]),"actual original compiler and executables")
    for name,count,assertions in [("original-transitions",18,179),("xiaomi-visual",14,197)]:
        c=old[name]
        need(c["all_pass"]is True and len(c["cases"])==count and c["assertions"]==assertions
             and all(r["passed"]is True for r in c["cases"]),"all original089 UI assertions")
    old_members=_members(old["compile_inputs_before"],ORIGINAL_SOURCE,ORIGINAL_PATH.parent)
    need(len(old_members)==176,"exact original176 complete compiler members")
    need(value["schema"]=="hepta.xiaomi-vl-automatic.host.v1"
         and value["compile_inputs_before"]==value["compile_inputs_after"],"actual current unchanged compiler inputs")
    rows=value["compile_inputs_before"]
    members=_members(rows,root,output)
    entry="source/"+ENTRY
    current108={"source/"+rel for rel in CURRENT108_RETAINED}
    actual114="actual_sdk_114" in value
    sdk114=verify_actual114_sdk(value,root) if actual114 else None
    dependencies=dict(CURRENT108_RETAINED)
    if actual114:dependencies.update(CURRENT114_RETAINED)
    current114={"source/"+rel for rel in CURRENT114_RETAINED} if actual114 else set()
    count=183 if actual114 else 181
    need(entry not in old_members and not current108 & (old_members|{entry})
         and not current114 & (old_members|{entry}|current108)
         and len(rows)==count and members==old_members|{entry}|current108|current114,
         "closed181 original176+Entry+four dependencies, or typed116 closed183 with both complete retained-origin dependencies")
    for relative,expected in dependencies.items():
        matching=[r for r in rows if r["path"]==str(root/relative)]
        need(len(matching)==1 and {k:matching[0][k]for k in ("bytes","sha256")}==expected
             and pin((root/relative).read_bytes())==expected,"complete actual current108 retained dependency")
    added=[r for r in rows if r["path"]==str(root/ENTRY)]
    need(len(added)==1 and {k:added[0][k]for k in ("bytes","sha256")}==ENTRY_PIN,"complete finalr4 Entry identity")
    compilers=[r for r in value["commands"]if r["name"]=="compile"]
    need(len(compilers)==1 and compilers[0]["argv"].count(str(root/ENTRY))==1,"actual compiler consumes sole complete Entry")
    compiled={Path(x)for x in compilers[0]["argv"]if x.endswith(".java")}
    need(compiled=={Path(r["path"])for r in rows},"actual compiler argv equals complete closed inventory")
    if actual114:
        need(len([x for x in compilers[0]["argv"] if x.endswith(".java")])==count,
             "every complete183 source occurs exactly once in the actual compiler argv")
        for row in rows:_read114(row)
    result=dict(original_report=dict(path=str(p),**ORIGINAL_REPORT,original_path=str(ORIGINAL_PATH),
                byte_identical_original_copy=True),original_count=176,current_count=count,
        added=[dict(path=ENTRY,**ENTRY_PIN)]+[dict(path=rel,**value) for rel,value in dependencies.items()],removed=[],all_original_members_retained=True,
        complete_current_compiler_membership_verified=True,proof_copy_only=True,
        historical_source_compiled=False,production_changes=0)
    if actual114:result.update(schema="hepta.current119.ui-compiler-membership.v1",actual_sdk_114=sdk114)
    return result
