"""Consume three actual086 host extensions after the unchanged 178 checks."""
import hashlib,json,os,stat
from pathlib import Path
import host_gate085
import host_external_inputs as _host_inputs
from host_gate082 import need

NAME="gemma4-visual"
PARENTS={"contract":"vlm-result-contract","ui":"xiaomi-vl-automatic",
         "settings":"local-model-settings-visual","import":"mobi047-bundle-import"}
DEPS_SHA="8fb3f726bcaca45a3a21953648ad83f5f1c4fa352e5ea1a61b45f7f7e22d26b2"
SHARED_PROJECTOR=("/home/alex/hepta-razr-gemma4-v79-20261128-model-r1/offline-e2b-r3/assets/gemma-4-E2B-it-mmproj.gguf",
                  986833664,"021059cce659fe7f9170d5599761d7bbaf644b798dab9503aca30dc43e6beb14")
OBSERVATION_NAMES=("native-ctrip-post-effect-read","native-xiaomi-home-initial-seed")
def require_check_order(rows):
    need(type(rows)is list and len(rows)==181,"all original178 and three actual086 checks required")
    host_gate085.require_check_order(rows[:178])
    need([row.get("name")for row in rows[178:]]==[NAME,*OBSERVATION_NAMES]
         and all(type(row.get("exit_code"))is int and row["exit_code"]==0 for row in rows[178:])
         and len({row["name"]for row in rows})==181,
         "exact ordered Gemma, Ctrip read and Xiaomi initial seed extensions")
def _ref(path):
    p=Path(path);b=p.read_bytes()
    return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def _stream(row):
    p=_host_inputs.physical(row["path"],row)
    need(p.is_absolute() and p.resolve()==p and not p.is_symlink(),"unaliased external file")
    with p.open("rb")as f:
        a=os.fstat(f.fileno())
        shared=str(p)==SHARED_PROJECTOR[0] and a.st_size==SHARED_PROJECTOR[1] and a.st_nlink==2
        need(stat.S_ISREG(a.st_mode) and (a.st_nlink==1 or shared),"regular source or exact read-only shared projector")
        h=hashlib.sha256();n=0
        for block in iter(lambda:f.read(4*1024*1024),b""):h.update(block);n+=len(block)
        b=os.fstat(f.fileno())
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns,a.st_nlink)==
         (b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns,b.st_nlink),"external input changed during full read")
    need(type(row["bytes"])is int and n==row["bytes"] and h.hexdigest()==row["sha256"],"complete external bytes/SHA differ: "+str(p))
    if shared:need(h.hexdigest()==SHARED_PROJECTOR[2],"fixed shared projector SHA")
def gemma(root,out,java_home,json_jar,source_inputs):
    root,out,J,jar=Path(root),Path(out),Path(java_home),Path(json_jar).resolve()
    c=host_gate085._Scope(root,out,J,jar,source_inputs);O=out/NAME
    p=O/"RESULT.json";raw=p.read_bytes();r=json.loads(raw)
    need(r.get("schema")=="hepta.gemma4-visual.host.v1" and r.get("all_pass")is True
         and r.get("source_root")==str(root) and r.get("canonical_parent_outputs")is True,
         "actual same-canonical current Gemma result")
    for field in ("android_runtime","native_inference","model_weights_loaded","full_model_import_executed","business_completion_verified"):
        need(r.get(field)is False,"host evidence cannot claim "+field)
    need(r.get("phone_operations")==0 and r.get("inputs_unchanged")is True
         and r.get("inputs_before")==r.get("inputs_after") and r.get("parent_classes_unchanged")is True,
         "complete unchanged host inputs and parent classes")
    need(r.get("case_count")==72 and r.get("template_vector_count")==7 and
         r.get("ui_settings_import_assertions")==400 and r.get("original_ui_settings_import_assertions")==394 and
         r.get("additional_exact_registry_assertions")==6 and r.get("contract_receipt_field_count")==88,
         "all closed Gemma cases and complete receipt contract")
    depfile=root/"tests/gemma4-visual/HOST-DEPENDENCIES.json"
    depref=_ref(depfile);need(depref["sha256"]==DEPS_SHA,"exact reviewed external dependency manifest")
    deps=json.loads(c.file(depref,"source"))
    need(deps.get("dependency_origin")==r.get("current_dependency_origin")=="fresh_fixed_source_current_host_build"
         and deps["historical_replay"]["status"]==r.get("historical_dependency_replay_status")=="BLOCKED_MISSING_ORIGINAL_CMAKE_LOGS"
         and deps["historical_replay"]["original_log_bytes_recreated"]is False,
         "current fixed-source rebuild is distinct from unavailable original log replay")
    need(r["dependency_manifest"]==depref and deps["host_vocabulary_only"]is True
         and deps["phone_operations"]==0,"exact dependency role")
    external={};seen={}
    def admit(row):
        need(type(row)is dict and set(row)=={"path","bytes","sha256"},"complete finite external ref")
        if row["path"]in external:need(external[row["path"]]==row,"external identity collision")
        external[row["path"]]=row
    def verify(row,contents=False):
        need(type(row)is dict and {"path","bytes","sha256"}<=set(row),"full file reference")
        q={k:row[k]for k in ("path","bytes","sha256")};key=q["path"]
        if key in seen:need(seen[key]==q,"same path conflicting complete identity")
        else:
            if key in external:
                need(external[key]==q,"external reference differs from its finite fixed manifest");_stream(q)
            else:c.file(q)
            seen[key]=q
        if contents:
            data=_host_inputs.read(key,q)
            need(len(data)==q["bytes"] and hashlib.sha256(data).hexdigest()==q["sha256"],"parsed file differs from verified full bytes")
            return data
    for key in ("host_source","host_build","assets_receipt","license_file","geniex_license","baseline_ui"):admit(deps[key])
    for row in deps["assets"]:admit(row)
    hs=json.loads(verify(deps["host_source"],True));hb=json.loads(verify(deps["host_build"],True))
    need(hs["commit"]==deps["llama_commit"] and hs["full_git_blob_verification"]is True
         and len(hs["files"])==4167 and len({x["path"]for x in hs["files"]})==4167,
         "complete pinned original upstream source")
    S=Path(hs["source"])
    for item in hs["files"]:
        rel=Path(item["path"])
        need(not rel.is_absolute() and ".."not in rel.parts,"bounded upstream relative member")
        admit(dict(path=str(S/rel),bytes=item["bytes"],sha256=item["sha256"]))
    admit(hs["archive"])
    need(hb["passed"]is True and hb["source_unchanged"]is True and hb["source_manifest"]==deps["host_source"]
         and [x["name"]for x in hb["stages"]]==["configure","build"]
         and all(type(x["exit_code"])is int and x["exit_code"]==0 for x in hb["stages"]),"actual full host common build")
    for stage in hb["stages"]:
        admit(stage["stdout"]);admit(stage["stderr"])
    admit(hb["compiled_command_inventory"])
    need(len(hb["built_libraries"])==5,"exact actual library set")
    for row in hb["built_libraries"]:admit(row)
    cxx=Path("/usr/bin/c++").resolve();admit(_ref(cxx))
    # The new typed UI proof additionally consumes exactly six fixed SDK
    # originals. Validate the complete current parent/argv before registering
    # those identities; source members remain subject to the outer source map.
    ui114_replay=None
    if "current114_ui_compile_membership" in r:
        ui114=host_gate085._actual114_ui_sdk_module(c)
        ui_parent114_path=out/PARENTS["ui"]/"RESULT.json"
        ui_parent114=json.loads(verify(_ref(ui_parent114_path),True))
        ui114_replay=ui114.verify_actual114_sdk(ui_parent114,root)
        need(ui114_replay["recorded_field"]=="actual_sdk_114",
             "actual current114 UI parent SDK field")
        for row in ui114_replay["inputs"].values():
            if root in Path(row["path"]).parents:verify(row)
            else:admit(row)
    # Every permitted external file is enumerated from the fixed manifests. No
    # directory, generic historical production root, or arbitrary /usr prefix is admitted.
    before=r["inputs_before"]
    need(type(before)is list and len({x["path"]for x in before})==len(before),"complete unique input inventory")
    known={x["path"]:x for x in before}
    need(set(external)<=set(known),"the full fixed external closure must have actually been read")
    for row in before:verify(row)
    for item in hs["files"]:
        row=external[str(S/item["path"])]
        data=verify(row,True)
        need(hashlib.sha1(b"blob "+str(len(data)).encode()+b"\0"+data).hexdigest()==item["git_blob"],"exact upstream Git object")
    assets=json.loads(verify(deps["assets_receipt"],True))
    need(assets["all_pass"]is True and assets["commit"]=="675cff42a74c774d6cb76f76d8eacb49b48c9b93"
         and assets["assets"]==deps["assets"] and assets["complete_bytes_sha256_verified"]is True,
         "fixed official two-asset download provenance")
    need(sum(x["bytes"]for x in deps["assets"])==4336349920,"complete separate asset payload")
    # The UI membership proof carries five closed relative source inventory rows.
    # Recompute the complete proof before resolving only these exact typed
    # positions to the actual current source files.
    import importlib.util
    ui090_path=root/"tests/source089-qualification/ui_current090.py"
    ui090_ref=_ref(ui090_path)
    need((ui090_ref["bytes"],ui090_ref["sha256"])==
         (20842, '2b9995500fa67a49666b5e73767228a0c190911790ea3ab255d4b06e62afc1df'),
         "complete pinned current090 UI membership author")
    ui090_raw=verify(ui090_ref,True)
    spec=importlib.util.spec_from_file_location("outer_current090_gemma_ui_membership",ui090_path)
    ui090=importlib.util.module_from_spec(spec)
    exec(compile(ui090_raw,str(ui090_path),"exec"),ui090.__dict__)
    ui_parent_path=out/PARENTS["ui"]/"RESULT.json"
    ui_parent=json.loads(verify(_ref(ui_parent_path),True))
    current114="actual_sdk_114" in ui_parent
    for member in ui090.source_inputs(root,actual114=current114):verify(_ref(member))
    membership=ui090.compile_membership(ui_parent,root,ui_parent_path.parent)
    entry=dict(path="src/org/trillionnium/hepta/local/PublicProfileRetainedPreparationCleanupMain.java",
               bytes=23261,sha256="3df915bea980d32d9a56474dc25c7197b8279714c65bddda9413a2bd3204e5cd")
    added=[entry]+[dict(path=rel,**value) for rel,value in ui090.CURRENT108_RETAINED.items()]
    if current114:
        added += [dict(path=rel,**value) for rel,value in ui090.CURRENT114_RETAINED.items()]
        need(membership.get("schema")=="hepta.current119.ui-compiler-membership.v1"
             and membership.get("current_count")==183 and membership.get("actual_sdk_114")==ui114_replay
             and r.get("current114_ui_compile_membership")==membership,
             "independently reconstructed complete183 source and actual SDK/argv membership")
    need(r.get("current090_ui_compile_membership")==membership and membership.get("added")==added,
         "independently reconstructed original176 and exact closed current dependencies")
    membership_fields=("current114_ui_compile_membership","current090_ui_compile_membership") if current114 else ("current090_ui_compile_membership",)
    relative_rows={(field,"added",index):row for field in membership_fields for index,row in enumerate(added)}
    resolved_relative_rows=[]
    def walk(value,trail=()):
        if isinstance(value,dict):
            if {"path","bytes","sha256"}<=set(value):
                if trail in relative_rows:
                    expected=relative_rows[trail]
                    need(value==expected,"only exact typed current compiler inventory row")
                    verify(dict(value,path=str(root/expected["path"])))
                    resolved_relative_rows.append(trail)
                else:verify(value)
                return
            for key,child in value.items():walk(child,trail+(key,))
        elif isinstance(value,list):
            for index,child in enumerate(value):walk(child,trail+(index,))
    walk(r)
    need(resolved_relative_rows==list(relative_rows),
         "all and only declared closed typed inventory members resolved to complete current sources")
    parents=r["parents"];need(set(parents)==set(PARENTS),"four actual current parent gates")
    for kind,dirname in PARENTS.items():
        parent=parents[kind];rp=out/dirname/"RESULT.json"
        need(parent["result"]["path"]==str(rp) and parent["parent_gate_rerun"]is False
             and parent["all_original_cases_preserved"]is True,"same-canonical original parent only")
        value=json.loads(verify(parent["result"],True))
        need(value.get("all_pass")is True,"actual parent passed")
        stages=value.get("commands",value.get("stages",value.get("steps")))
        need(type(stages)is list and stages and all(type(x["exit_code"])is int and x["exit_code"]==0 for x in stages),"actual original parent commands")
        compile_rows=[x for x in stages if x["name"]=="compile"];need(len(compile_rows)==1,"one real parent compile")
        argv=compile_rows[0]["argv"];need(argv[0]==str(J/"bin/javac") and Path(argv[argv.index("-d")+1])==rp.parent/"classes","same actual Java compiler/classes")
        source_paths=[x for x in argv if x.endswith(".java")]
        need(source_paths==[x["path"]for x in parent["compile_inputs"]],"complete actual parent compile input order")
        for row in parent["compile_inputs"]:
            q=Path(row["path"]);need(q.is_relative_to(root) or q.is_relative_to(rp.parent),"no historical production compiler input")
            need(row["path"]in known and known[row["path"]]==row,"parent compiler input must be in full recorded inventory")
            verify(row)
        before_classes=parent["classes_before"];after_classes=parent["classes_after"]
        need(before_classes==after_classes and before_classes and
             sorted(x["path"]for x in before_classes)==sorted(str(x)for x in (rp.parent/"classes").rglob("*.class")),
             "all actual parent class bytes remained unchanged")
        if kind=="contract":
            need(value["case_count"]==318 and value["native_receipt_field_count"]==88 and
                 value["lfm3vl_profile_assertions"]==52 and value["lfm3vl_template_cases"]==5,"retain complete original VLM/LF3 contract")
        elif kind=="ui":
            need(len(value["original-transitions"]["cases"])==18 and len(value["xiaomi-visual"]["cases"])==14 and
                 value["original-transitions"]["assertions"]+value["xiaomi-visual"]["assertions"]==376,"retain original UI32/376")
        elif kind=="settings":
            need(value["cases"]["cases"]==34 and value["cases"]["assertions"]==289 and
                 value["original_settings_cases_retained"]is True,"retain original visual settings")
        else:
            need(value["cases"]["cases"]==31 and value["cases"]["assertions"]==182 and
                 value["bundle_cases"]["cases"]==37 and value["bundle_cases"]["assertions"]==549,"retain original import cases")
            # Replay the full current fixture inverse against the original31
            # bytes; the parent adds eleven exact registry identity assertions.
            import importlib.util
            runner_path=root/"tests/gemma4-visual/run_host.py"
            runner_raw=verify(_ref(runner_path),True)
            spec=importlib.util.spec_from_file_location("outer_actual_gemma_import_qualification",runner_path)
            runner=importlib.util.module_from_spec(spec)
            exec(compile(runner_raw,str(runner_path),"exec"),runner.__dict__)
            original_path=root/"tests/offline-model-import/OfflineModelImportHostTest.java"
            current_path=rp.parent/"OfflineModelImportHostTest.java"
            original_ref,current_ref=_ref(original_path),_ref(current_path)
            proof=runner.current_import_parent_proof(verify(original_ref,True),
                verify(current_ref,True),value["original_31_case_derivation"])
            need(argv.count(str(current_path))==1 and str(original_path)not in argv,
                 "actual compiler consumes complete current import fixture exactly once")
            need(r.get("current_import_parent_qualification")==dict(proof,
                 original_source=original_ref,compiled_current_source=current_ref),
                 "independent full original31 import inverse and eleven added identity assertions")

    rows=r["commands"]
    names=["template-compile","template-render","contract-compile","contract-cases","ui-compile","ui-cases","settings-compile","settings-cases","import-compile","import-cases"]
    need(type(rows)is list and [x["name"]for x in rows]==names and
         all(type(x["exit_code"])is int and x["exit_code"]==0 for x in rows),"ten actual ordered Gemma commands")
    for row in rows:
        need(type(row["elapsed_seconds"])in (int,float) and row["elapsed_seconds"]>=0,"actual nonnegative execution duration")
        for stream in ("stdout","stderr"):
            need(row[stream]["path"]==str(O/(row["name"]+"."+stream)),"exact actual stage output")
            verify(row[stream])
    native=r["actual_template"];need(native["oracle"]["path"]==str(O/"ORACLE.json") and
         native["raw"]["path"]==str(O/"RAW-TEMPLATE.json") and native["binary"]["path"]==str(O/"actual-template"),"actual template artifacts")
    need(native["vector_count"]==7 and native["vocabulary_loaded"]is True and
         native["architecture_and_tokenizer_verified_from_actual_model"]is True and
         native["pre_tokenizer_key_absence_verified"]is True and native["model_weights_loaded"]is False and
         native["upstream_source_manifest"]==deps["host_source"] and native["upstream_source_files_verified"]==4167 and
         native["upstream_git_blobs_recomputed"]is True and native["host_build"]==deps["host_build"] and
         native["assets"]==deps["assets"] and native["asset_total_bytes"]==4336349920 and
         native["asset_sha256_recomputed"]is True and native["libraries"]==hb["built_libraries"],"actual native template provenance")
    B=Path(hb["built_libraries"][0]["path"]).parent
    expected_aliases=[]
    for lib in hb["built_libraries"]:
        real=_host_inputs.physical(lib["path"],lib);name=real.name.split(".so.")[0]+".so"
        for alias in (real.parent/name,real.parent/(name+".0")):
            need(alias.is_symlink() and alias.resolve()==real,"exact runtime link alias")
            expected_aliases.append(dict(path=str(alias),target=str(real)))
    need(native["library_aliases"]==expected_aliases,"complete actual five-library aliases")
    template=root/"tests/gemma4-visual/fixtures/gemma4-official-chat-template.jinja"
    vectors=root/"tests/gemma4-visual/fixtures/native-template-vectors.json"
    cpp=root/"tests/gemma4-visual/Gemma4ActualTemplateHost.cpp"
    expected_compile=list(map(str,[cxx,"-std=c++17","-O2","-Wall","-Wextra","-Werror","-isystem"+str(_host_inputs.directory(S)),"-isystem"+str(_host_inputs.directory(S/"include")),
       "-isystem"+str(_host_inputs.directory(S/"ggml/include")),cpp,"-L"+str(_host_inputs.directory(B)),"-Wl,-rpath,"+str(_host_inputs.directory(B)),"-lllama-common","-lllama","-lggml","-lggml-base","-o",O/"actual-template"]))
    need(rows[0]["argv"]==expected_compile and rows[1]["argv"]==list(map(str,[O/"actual-template",_host_inputs.physical(deps["assets"][0]["path"],deps["assets"][0]),vectors,O/"RAW-TEMPLATE.json"])),"exact current native compile/render command")
    oracle=json.loads(verify(native["oracle"],True))
    need(native["oracle"]["sha256"]==deps["oracle_sha256"] and oracle["template_sha256"]==deps["template_sha256"] and
         oracle["actual_model_vocabulary_loaded"]is True and oracle["actual_pinned_common_chat_executed"]is True and
         oracle["model_weights_loaded"]is False and oracle["native_inference"]is False and len(oracle["vectors"])==7,"real exact seven-vector oracle")
    expected_counts={"contract":38,"ui":16,"settings":10,"import":8}
    classes={"contract":"Gemma4ContractHostTest","ui":"Gemma4ToolsHostTest","settings":"Gemma4SettingsHostTest","import":"Gemma4ImportHostTest"}
    need(set(r["groups"])==set(classes),"four exact new Gemma groups")
    for index,kind in enumerate(("contract","ui","settings","import")):
        group=r["groups"][kind];classname=classes[kind]
        test=root/"tests/gemma4-visual"/(classname+".java");C=O/(kind+"-classes");PD=out/PARENTS[kind]/"classes"
        cp=str(PD)+(os.pathsep+str(jar)if kind!="contract"else"")
        compile_argv=list(map(str,[J/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all,-options","-Werror","-cp",cp,"-d",C,test]))
        result=O/"CONTRACT-CASES.json"if kind=="contract"else O/(kind+"-cases")/"RESULT.json"
        args=[root/"tests/vlm-contract/fixtures/gui-owl-chat-template.jinja",template,O/"ORACLE.json",result]if kind=="contract"else [O/(kind+"-cases"),O/"PRIOR-MENU.json"]if kind=="settings"else [O/(kind+"-cases")]
        exec_argv=list(map(str,[J/"bin/java","-Dhepta.fixture.host_uid="+str(os.getuid()),"-cp",str(C)+os.pathsep+cp,
                       "org.trillionnium.hepta.local."+classname,*args]))
        need(rows[2+index*2]["argv"]==compile_argv and rows[3+index*2]["argv"]==exec_argv,"complete current Gemma Java test compile/execution")
        need(group["test_source"]==_ref(test) and group["result"]["path"]==str(result) and group["case_count"]==expected_counts[kind],"actual current test and result")
        cases=json.loads(verify(group["result"],True));items=cases["cases"]
        need(cases["all_pass"]is True and len(items)==expected_counts[kind] and
             all(x.get("passed",x.get("pass"))is True for x in items),"every actual Gemma case passed")
        if kind=="contract":
            need(cases["complete_receipt_fields"]==88 and cases["case_count"]==38,"complete receipt contract")
        else:
            checks={"ui":212,"settings":115,"import":73}[kind]
            need(cases["assertions"]==checks and sum(x["assertions"]for x in items)==checks,"all actual boundary assertions retained")
        need(group["classes"] and sorted(x["path"]for x in group["classes"])==sorted(str(x)for x in C.rglob("*.class")),"complete new compiled class set")
    need(r["original_10_menu_labels_preserved"]is True and r["baseline_menu_source"]==deps["baseline_ui"] and
         r["prior_labels"]["path"]==str(O/"PRIOR-MENU.json"),"original default/menu source retained")
    # Independently reconstruct the complete current mapping from actual source;
    # the old installed085 file is proof only and never a compiler input.
    extractor_path=root/"tests/local-model-settings-visual/run_host.py"
    verify(_ref(extractor_path))
    extractor=runner.module(extractor_path,"outer_actual_gemma_menu_extractor")
    old_method=extractor.method(verify(deps["baseline_ui"],True).decode(),"private void chooseLocalModelFromOwnerButton()")
    current_method=extractor.method(verify(_ref(root/"src/org/trillionnium/hepta/local/MainActivity.java"),True).decode(),
                                    "private void chooseLocalModelFromOwnerButton()")
    menu_proof=runner.current_menu_proof(old_method,current_method)
    settings=json.loads(verify(parents["settings"]["result"],True))
    need(settings["production_methods"]["ui_choose"]==dict(bytes=menu_proof["current_method_bytes"],
         sha256=menu_proof["current_method_sha256"]),"actual current complete menu method compiled")
    need(r.get("current_menu_qualification")==menu_proof and
         json.loads(verify(r["prior_labels"],True))==menu_proof["original_labels"],
         "whole original ten labels and exact current twelve profile/compute/mode mapping")

    return dict(path=NAME+"/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                case_count=72,template_vector_count=7,real_commands=10,checked_files=len(seen),
                complete_asset_bytes=4336349920,phone_operations=0,native_inference=False,
                full_model_import_executed=False)

# Both observation consumers read only this canonical tree, this canonical
# output and the exact compiler closure. They never confer phone authority.
def _observation_start(index,root,out,java_home,json_jar,source_inputs,schema):
    root,out,J,jar=Path(root),Path(out),Path(java_home),Path(json_jar).resolve()
    c=host_gate085._Scope(root,out,J,jar,source_inputs)
    O=out/OBSERVATION_NAMES[index];p=O/"RESULT.json"
    raw=c.file(_ref(p),"output");r=json.loads(raw)
    need(r.get("schema")==schema and r.get("all_pass")is True
         and type(r.get("phone_operations"))is int and r["phone_operations"]==0
         and r.get("inputs_unchanged")is True,"actual unchanged current observation gate")
    return c,O,p,raw,r,J,jar

def _same_tools(c,rows,J,jar):
    expected=[J/"bin/java",J/"bin/javac",J/"lib/modules",J/"lib/ct.sym",jar]
    need(type(rows)is list and [x["path"]for x in rows]==list(map(str,expected)),
         "complete ordered original Java/JSON compiler closure")
    c.rows(rows)

def _ordered_stages(c,rows,names,O,nanoseconds=False):
    host_gate085._commands(c,rows,names)
    for stage in rows:
        unit="elapsed_ns"if nanoseconds else"elapsed_seconds"
        need(type(stage.get(unit))in((int,)if nanoseconds else(int,float)) and stage[unit]>=0,
             "actual nonnegative stage duration in its original unit required")
        for key in ("stdout","stderr"):
            need(Path(stage[key]["path"]).parent==O,"stage output outside its actual gate")
    return rows

def _same_java_inputs(c,argv,refs,expected_prefix):
    need(argv[:len(expected_prefix)]==expected_prefix,"complete original compiler argv prefix")
    need(argv[len(expected_prefix):]==[x["path"]for x in refs],
         "every actual Java compiler input in original order")
    need(refs and len({x["path"]for x in refs})==len(refs),"unique complete Java inputs")
    c.rows(refs)
    need(all(Path(x["path"]).suffix==".java" and
             (c.root in Path(x["path"]).parents or c.out in Path(x["path"]).parents)for x in refs),
         "compiler inputs must be current source or current generated output")

def _current_fragment_proof_copy(raw):
    """Keep the original36 fixture pin after its exact host-timing migration.

    The current fragment remains the actual generated Java compiler input. This
    separate copy proves its complete original source, including all cases.
    """
    current = (22019, '1ed61531cf099eac3704bc01944dd21bc34798e0037ca3d9baf20ebae0bbdf14')
    original = (21963, '0e5f2220a1d6fbba596230b3152712f7ce17a546b6b3487d9757075196d3fdd1')
    identity = lambda value: (len(value), hashlib.sha256(value).hexdigest())
    if identity(raw) == original:
        return raw
    need(type(raw) is bytes and identity(raw) == current,
         "complete current20s/45s host fragment required before original36 inverse")
    seams = [('started=SystemClock.now;taskDeadline=started+480000;transition=started+15000;', 'started=SystemClock.now;taskDeadline=started+480000;transition=started+45000;'), ('SystemClock.now=started+(k==1?1639:k==2?5325:k==3?8065:k==4?9400:10711);', 'SystemClock.now=started+(k==1?6639:k==2?10325:k==3?13065:k==4?14400:15711);'), ('SystemClock.now=started+(early?9100:10802);', 'SystemClock.now=started+(early?9100:15802);'), ('SystemClock.now=started+(early?9141:10843);', 'SystemClock.now=started+(early?9141:15843);'), ('for(int i=0;i<60&&!stop.getAsBoolean();i++){', 'for(int i=0;i<110&&!stop.getAsBoolean();i++){'), ('request.failedAt>=started+10843&&request.deadline==started+12000', 'request.failedAt>=started+15843&&request.deadline==started+20000'), ('fresh.deadline==transition&&fresh.deadline<fresh.started+12000', 'fresh.deadline==Math.min(transition,fresh.started+20000)&&fresh.deadline<=transition&&fresh.deadline<=taskDeadline'), ('s.request.deadline==s.started+12000', 's.request.deadline==s.started+20000'), ('for(int i=0;i<110&&!stop.getAsBoolean();i++){', 'for(int i=0;i<240&&!stop.getAsBoolean();i++){')]
    text = raw.decode('utf-8')
    for before, after in reversed(seams):
        need(text.count(after) == 1, "one whole current fragment inverse seam")
        text = text.replace(after, before, 1)
    previous = text.encode('utf-8')
    need(identity(previous) == original, "whole original36 fragment source differs")
    for before, after in seams:
        need(text.count(before) == 1, "one whole current fragment forward seam")
        text = text.replace(before, after, 1)
    need(text.encode('utf-8') == raw, "whole current fragment roundtrip differs")
    return previous



def _posteffect119_host_producer_predecessor(raw):
    identity=lambda value:{'bytes':len(value),'sha256':hashlib.sha256(value).hexdigest()}
    need(identity(raw)=={'bytes': 48542, 'sha256': '4a00d4b78370e9bf8e26b0db985e5a6d3f83c38c9c6c4184489878194a14e692'},'complete actual119 HOST producer before detached inverse')
    text=raw.decode();original=text
    pairs=[("    relative=str(PKG/'HeptaAccessibilityService.java')\n    previous,proof=h.source115_predecessor(service.encode(),relative)\n", "    relative=str(PKG/'HeptaAccessibilityService.java')\n    # Only this historical counterfactual receives the whole119->118 copy.\n    # None of the thirteen exact119 Service changes is extracted into this\n    # FORM fixture. Prove that closed absence before using unchanged115 logic.\n    qualified119=h.source115_qualification()\n    prior119,prefix119=qualified119['candidate119_predecessor'](service.encode(),relative,optional=True)\n    prefix119_record=None\n    if prefix119 is not None:\n        rows119=[row for row in qualified119['_CURRENT119']if row['path']==relative]\n        need(len(rows119)==1 and len(rows119[0]['splices'])==13\n             and rows119[0]['candidate']==dict(bytes=len(service.encode()),sha256=sha(service.encode()))\n             and rows119[0]['original']==dict(bytes=len(prior119),sha256=sha(prior119)),\n             'complete actual119/118 Service pair before historical-only fixture projection')\n        excluded119=[]\n        for ordinal,edit in enumerate(rows119[0]['splices']):\n            need(edit['after'] and text.count(edit['after'])==0,\n                 'every exact119 Service change is outside this unchanged FORM fixture')\n            excluded119.append(dict(ordinal=ordinal,actual119=dict(bytes=len(edit['after'].encode()),sha256=sha(edit['after'].encode())),generated_occurrences=0))\n        prefix119_record=dict(schema='hepta.current119.to118.ctrip-historical-fixture.v1',whole_source_qualification=prefix119,\n            excluded_complete119_contexts=excluded119,generated_before=dict(bytes=len(text.encode()),sha256=sha(text.encode())),\n            generated_after=dict(bytes=len(text.encode()),sha256=sha(text.encode())),whole_generated_unchanged=True,\n            primary_current_compilation_unchanged=True,historical_fixture_only=True,phone_operations=0)\n        service=prior119.decode()\n    previous,proof=h.source115_predecessor(service.encode(),relative)\n"), ("    return previous.decode(),work,dict(schema='hepta.current115.to114.ctrip-historical-fixture.v1',\n", "    return previous.decode(),work,dict(schema='hepta.current115.to114.ctrip-historical-fixture.v1',\n        source119_historical_fixture_prefix=prefix119_record,\n")]
    for before,after in reversed(pairs):
        need(text.count(after)==1,'one full119 HOST inverse context')
        text=text.replace(after,before,1)
    need(identity(text.encode())=={'bytes': 46694, 'sha256': 'de69ad4a5a440f8a353a849aaaa8489016aeb8977c9589b45b6d98bf7c359462'},'complete unchanged original HOST producer')
    previous=text
    for before,after in pairs:
        need(text.count(before)==1,'one complete original HOST forward context')
        text=text.replace(before,after,1)
    need(text==original,'whole actual119 HOST producer roundtrip')
    return previous.encode()

def _posteffect115_host_producer_predecessor(c,raw):
    # A proof copy only: the current primary compiler/executable above is intact.
    identity=lambda value:{'bytes':len(value),'sha256':hashlib.sha256(value).hexdigest()}
    old={'bytes':40260,'sha256':'ceb5da040153dcd461932e56f45773eb26ab8580fbedaeb01ff220b60001d270'}
    if identity(raw)==old:return raw
    need(identity(raw)=={'bytes':46694,'sha256':'de69ad4a5a440f8a353a849aaaa8489016aeb8977c9589b45b6d98bf7c359462'},
         'exact complete actual115 HOST producer and dependency-only repair')
    text=raw.decode();original=text;operations=[]
    first='def counterfactual115_historical_source_projection('
    last='def counterfactual104_historical_source_projection('
    need(text.count(first)==text.count(last)==1,'one complete115 historical-only projection helper')
    member=text[text.index(first):text.index(last)]
    need(identity(member.encode())=={'bytes': 5980, 'sha256': '03646647fa07804051ce92b20d06cfc9e993746c725d3442003914e7d0833b9f'},'complete exact115 historical-only projection body')
    pairs=[(member,''),
        ('    service,text,prefix115=counterfactual115_historical_source_projection(source,service,text,h)\n',''),
        ('        source115_historical_fixture_prefix=prefix115,\n',''),
        ("        service114,source115_service_proof=h.source115_predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))\n        need(source115_service_proof is not None,'exact current115 Service prefix before unchanged legacy proofs')\n        report['source115_service_proof']=source115_service_proof\n        observation086=app_qualifier.predecessor(service114,str(PKG/'HeptaAccessibilityService.java'))\n",
         "        observation086=app_qualifier.predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))\n")]
    for before,after in pairs:
        need(before and text.count(before)==1,'one complete current115 historical proof context')
        at=text.index(before);text=text[:at]+after+text[at+len(before):];operations.append((at,before,after))
    need(identity(text.encode())==old,'complete unchanged40260 historical HOST producer')
    restored=text
    for at,before,after in reversed(operations):
        need(restored[at:at+len(after)]==after,'exact recorded115 HOST forward position')
        restored=restored[:at]+before+restored[at+len(after):]
    need(restored==original,'entire actual115 HOST producer forward roundtrip')
    return text.encode()

def _posteffect_current_host_producer_predecessor(c,raw):
    """Exact existing qualifier routing changes; no case or execution rewrite."""
    raw=_posteffect115_host_producer_predecessor(c,_posteffect119_host_producer_predecessor(raw))
    identity=lambda value:{"bytes":len(value),"sha256":hashlib.sha256(value).hexdigest()}
    prior={"bytes":40254,"sha256":"097cc022876fe481bb241f7dca60f589278e80e27af8f67c12b06311f05be102"}
    if identity(raw)==prior:return raw
    need(identity(raw)=={"bytes":40260,"sha256":"ceb5da040153dcd461932e56f45773eb26ab8580fbedaeb01ff220b60001d270"},
         "exact whole current post-effect HOST producer before historical104 qualification")
    for relative,size,digest in (
        ("tests/source108-qualification/source104_bridge.py",1851,"b634d4a5051c8482354109903b91a318e114c7a04281be3dc1a22451fc8d06c7"),
        ("tests/source092-qualification/source092.py",10306,"22507b01b1ae9369443f882e227652c54ad7a0b129a827a52595ecfa42d0b1ab"),
        ("tests/source087-qualification/bootstrap_app_sources.py",3186,"92676b0ede6b1bc554ad2ad8dae54e3b17bc67bb89651c3b3094a0736536556c")):
        c.file({"path":str(c.root/relative),"bytes":size,"sha256":digest},"source")
    pairs=[("    path=source/'tests/source104-qualification/source104.py';raw=path.read_bytes()\n    need((len(raw),sha(raw))==(12094,'9038b8027501d63ab870403285d6901017f30c5ba6aeb55c317e1417aea336e3'),\n", "    path=source/'tests/source108-qualification/source104_bridge.py';raw=path.read_bytes()\n    need((len(raw),sha(raw))==(1851,'b634d4a5051c8482354109903b91a318e114c7a04281be3dc1a22451fc8d06c7'),\n"), ("    need(len(raw)==10306 and sha(raw)=='01ee811853684124df519254ee924e67d8c1790f53ae052108ed9a42c18bb96c',\n", "    need(len(raw)==10306 and sha(raw)=='22507b01b1ae9369443f882e227652c54ad7a0b129a827a52595ecfa42d0b1ab',\n"), ("        need(sha(app_qualifier_path.read_bytes())=='fcc41aeb349e39c5d461544326f07fa56d42e5f13fe4af05afb357bae21108ae'\n", "        need(sha(app_qualifier_path.read_bytes())=='92676b0ede6b1bc554ad2ad8dae54e3b17bc67bb89651c3b3094a0736536556c'\n")]
    previous=raw.decode()
    for before,after in reversed(pairs):
        need(previous.count(after)==1,"one exact current HOST qualifier context")
        previous=previous.replace(after,before,1)
    need(identity(previous.encode())==prior,"whole original40254 producer identity")
    forward=previous
    for before,after in pairs:
        need(forward.count(before)==1,"one exact original HOST qualifier context")
        forward=forward.replace(before,after,1)
    need(forward.encode()==raw,"whole post-effect HOST producer forward roundtrip")
    return previous.encode()

def _posteffect104_historical_author_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current104-historical-author-inverse.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(7999, '2976c465bc179c88e89e0076d4f7561fa1f2c059186c51d1895295462eb80774'),
         "exact reviewed complete historical104 producer inverse")
    data=json.loads(proof_raw);identity=lambda b:{"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
    need(data["schema"]=="hepta.current104.historical180.complete-producer-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py"
         and data["production_changed"]is False and data["original_cases_and_assertions_changed"]is False
         and data["historical_projection_only"]is True and identity(raw)==data["current_r7"]
         and len(data["revisions"])==2,"exact current historical-only producer and two reviewed revisions")
    previous=raw.decode()
    for revision in reversed(data["revisions"]):
        current=previous;need(identity(current.encode())==revision["after"],"complete current revision pin")
        for e in reversed(revision["splices"]):
            need(previous.count(e["after"])==1,"unique historical producer reverse splice")
            previous=previous.replace(e["after"],e["before"],1)
        need(identity(previous.encode())==revision["before"],"complete previous revision pin")
        forward=previous
        for e in revision["splices"]:
            need(forward.count(e["before"])==1,"unique historical producer forward splice")
            forward=forward.replace(e["before"],e["after"],1)
        need(forward==current,"complete historical producer revision roundtrip")
    need(identity(previous.encode())==data["original_r5"]=={'bytes':35812,'sha256':'30a69be5205fa2b894d047afa663ddf3f70b34bf045bdced381e20e5647d1960'},
         "whole original current104 r5 producer restored before original metadata inverse")
    return previous.encode()

def _posteffect104_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current104-author-metadata.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(1414, 'b6d452a94859fcde87540770dbec0cca138288f8434b9cb15bda69be912ab4cb'),"exact current104 whole-author metadata proof")
    data=json.loads(proof_raw);identity=lambda b:{"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
    need(data["schema"]=="hepta.current104.ctrip-author-metadata-only-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py" and data["all_logic_ast_unchanged"]is True
         and len(data["only_two_current_helper_sha_literals"])==2 and identity(raw)==data["after"],
         "exact current104 complete producer")
    current=raw.decode();previous=current
    for e in reversed(data["splices"]):
        need(previous.count(e["after"])==1,"unique104 metadata inverse");previous=previous.replace(e["after"],e["before"],1)
    need(identity(previous.encode())==data["before"]=={'bytes': 35812, 'sha256': 'afeb51f9a9ffa1e72dea40da85761eeddad12387d96208bfb806bbf23147b37d'},"complete previous103 author restored")
    forward=previous
    for e in data["splices"]:
        need(forward.count(e["before"])==1,"unique104 metadata forward");forward=forward.replace(e["before"],e["after"],1)
    need(forward==current,"entire actual104 metadata roundtrip")
    return previous.encode()

def _posteffect103_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current103-author-metadata.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(1414, '9c0b57bb4516e3724def04f6ba95fe8fa46d4116a02980e57c6322514314e023'),"exact current103 author metadata proof")
    data=json.loads(proof_raw);identity=lambda b:{"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
    need(data["schema"]=="hepta.current103.ctrip-author-metadata-only-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py" and data["all_logic_ast_unchanged"]is True
         and len(data["only_two_current_helper_sha_literals"])==2 and identity(raw)==data["after"],
         "exact actual current103 whole producer")
    current=raw.decode();previous=current
    for e in reversed(data["splices"]):
        need(previous.count(e["after"])==1,"unique complete102 metadata inverse");previous=previous.replace(e["after"],e["before"],1)
    need(identity(previous.encode())==data["before"]=={'bytes': 35812, 'sha256': '29be1625f48857a78161391790d4dcb8fda83fa48fd86c78a345936d59df98c7'},"complete previously verified101 producer restored")
    forward=previous
    for e in data["splices"]:
        need(forward.count(e["before"])==1,"unique complete102 metadata forward");forward=forward.replace(e["before"],e["after"],1)
    need(forward==current,"whole current103 producer metadata roundtrip")
    return previous.encode()

def _posteffect102_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current102-author-metadata.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(1414, 'c62ca506d210b7ac65c71788f9bd2d6178a2a29e62d07600e9f4cc4f3656387c'),"exact current102 author metadata proof")
    data=json.loads(proof_raw);identity=lambda b:{"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
    need(data["schema"]=="hepta.current102.ctrip-author-metadata-only-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py" and data["all_logic_ast_unchanged"]is True
         and len(data["only_two_current_helper_sha_literals"])==2 and identity(raw)==data["after"],
         "exact actual current102 whole producer")
    current=raw.decode();previous=current
    for e in reversed(data["splices"]):
        need(previous.count(e["after"])==1,"unique complete102 metadata inverse");previous=previous.replace(e["after"],e["before"],1)
    need(identity(previous.encode())==data["before"]=={'bytes': 35812, 'sha256': '90f0f7823c262619504aa0398ec95a69e850509f32b584f8693fdbf32fe0eb40'},"complete previously verified101 producer restored")
    forward=previous
    for e in data["splices"]:
        need(forward.count(e["before"])==1,"unique complete102 metadata forward");forward=forward.replace(e["before"],e["after"],1)
    need(forward==current,"whole current102 producer metadata roundtrip")
    return previous.encode()

def _posteffect101_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current101-author-metadata.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(1414, 'dc3cc2842e79dee45d25c3616e022213c09f1778c8e64c182ac634f779d0d9dd'),
         "exact current101 two-helper-metadata author proof")
    data=json.loads(proof_raw);identity=lambda v:{"bytes":len(v),"sha256":hashlib.sha256(v).hexdigest()}
    need(data["schema"]=="hepta.current101.ctrip-author-metadata-only-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py"
         and data["all_logic_ast_unchanged"]is True and len(data["only_two_current_helper_sha_literals"])==2
         and identity(raw)==data["after"],"actual whole101 author with exact current helper bindings")
    current=raw.decode();previous=current
    for e in reversed(data["splices"]):
        need(previous.count(e["after"])==1,"unique complete101 metadata inverse");previous=previous.replace(e["after"],e["before"],1)
    need(identity(previous.encode())==data["before"]=={"bytes":35812,"sha256":"94a79602d6e1729c1afe66fd9b286c56ea6cea0cebb7215fe25c376a375c8da9"},
         "complete passed100 counterfactual author restored")
    restored=previous
    for e in data["splices"]:
        need(restored.count(e["before"])==1,"unique complete101 metadata forward");restored=restored.replace(e["before"],e["after"],1)
    need(restored==current,"entire101 producer metadata roundtrip")
    return previous.encode()

def _posteffect100_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current100-runner-splices.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(5621, '9b30a627f06ae6870b0f1d71847831d31e317ae958c7950135102574a9e012d0'),
         "exact complete100 historical-counterfactual-only author proof")
    data=json.loads(proof_raw)
    identity=lambda value:{"bytes":len(value),"sha256":hashlib.sha256(value).hexdigest()}
    need(data["schema"]=="hepta.current100.ctrip-counterfactual-author-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py"
         and data["primary_compile_and_original_assertions_unchanged"]is True
         and identity(raw)==data["after"],"actual whole100 counterfactual author")
    current=raw.decode();previous=current
    for edit in reversed(data["splices"]):
        need(previous.count(edit["after"])==1,"unique complete100 author inverse")
        previous=previous.replace(edit["after"],edit["before"],1)
    need(identity(previous.encode())==data["before"]=={"bytes":31337,"sha256":"5e3df7a86003463aed9371fbcaae3fba71cafcca6cd0092ffae4c359fd229150"},
         "entire original097 author remains exact")
    restored=previous
    for edit in data["splices"]:
        need(restored.count(edit["before"])==1,"unique complete100 author forward")
        restored=restored.replace(edit["before"],edit["after"],1)
    need(restored==current,"whole100 author inverse and roundtrip")
    return previous.encode()

def _posteffect097_producer_predecessor(raw):
    need(type(raw)is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==(31337, '5e3df7a86003463aed9371fbcaae3fba71cafcca6cd0092ffae4c359fd229150'), "exact complete097 current author required")
    current=raw
    changes=((b"    need(len(raw)==9606 and sha(raw)=='b5d5391e1992c0813426888a3d33e94d4b5cfb43ebd55653ccf828d347c56190',\n", b"    need(len(raw)==10306 and sha(raw)=='79d4b6995d30932fdf3b52057fe69f41bcefbbf64ae425210e9d9017a0e42404',\n"), (b"        need(sha(app_qualifier_path.read_bytes())=='79ef5bb9323e28447074f33a791feb1acf65e808011d7fd03c87ad5fa03e27c7'\n", b"        need(sha(app_qualifier_path.read_bytes())=='fd0c5ec1099a663376bafdd4ceacafe1ba6396df1d6265207ca337c3975c47f4'\n"))
    for before,after in reversed(changes):
        need(raw.count(after)==1,"unique whole097 metadata inverse")
        raw=raw.replace(after,before,1)
    need((len(raw),hashlib.sha256(raw).hexdigest())==(31336, '70d3e14a778959adafa50f9f5be0f690f3b30f6623697e2a1a372e61e9a89d50'),"complete frozen096 author restored")
    previous=raw
    for before,after in changes:
        need(previous.count(before)==1,"unique whole097 metadata forward")
        previous=previous.replace(before,after,1)
    need(previous==current,"whole097 author roundtrip")
    return raw

def _posteffect_tmp_producer_predecessor(root,raw):
    """Qualification copy only; actual canonical child executes the current author."""
    path=Path(root)/"tests/host-tmp/POSTEFFECT-AUTHOR-INVERSE.json"
    proof_raw=path.read_bytes()
    need((len(proof_raw),hashlib.sha256(proof_raw).hexdigest())==(2080, 'abebb18dba76a16879fcaf52e3aa1484b2bb472e631495d4bf2eb5dbb6448f76'),
         "exact complete temporary-root author proof")
    data=json.loads(proof_raw)
    def identity(value):return {"bytes":len(value),"sha256":hashlib.sha256(value).hexdigest()}
    need(type(raw)is bytes and data["schema"]=="hepta.ctrip096.temporary-root-author-inverse.v1"
         and data["path"]=="tests/native-ctrip-post-effect-read/run_host.py"
         and identity(raw)==data["after"],"complete actual temporary-root author")
    current=raw
    for link in reversed(data["chains"]):
        need(identity(raw)==link["after"],"exact current temporary-root phase")
        for edit in reversed(sorted(link["edits"],key=lambda row:row["offset"])):
            at=edit["after_offset"];value=edit["insert"].encode()
            need(type(at)is int and 0<=at<=len(raw) and raw[at:at+len(value)]==value,
                 "exact temporary-root-only inverse coordinates")
            raw=raw[:at]+raw[at+len(value):]
        need(identity(raw)==link["before"],"complete original temporary-root predecessor")
    need(identity(raw)==data["before"]=={"bytes":31080,"sha256":"36aeaf4c0e25f4c29fd6e647273a60e521797cb37aa4b391f24ca432ecec2019"},
         "entire frozen096 author restored")
    previous=raw
    for link in data["chains"]:
        need(identity(previous)==link["before"],"exact forward temporary-root phase")
        for edit in reversed(sorted(link["edits"],key=lambda row:row["offset"])):
            at=edit["offset"];value=edit["insert"].encode()
            need(type(at)is int and 0<=at<=len(previous),"exact forward temporary-root coordinates")
            previous=previous[:at]+value+previous[at:]
        need(identity(previous)==link["after"],"complete current temporary-root phase")
    need(previous==current,"whole temporary-root author roundtrip")
    return raw

def _posteffect096_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current096-runner-splices.json"
    data_raw=path.read_bytes()
    need((len(data_raw),hashlib.sha256(data_raw).hexdigest())==(69480, '7cb1ae8d0ca1210c229fde23cc4679cc9b3f73033a069182086f67f167a0e670'),
         "exact complete096 author provenance")
    data=json.loads(data_raw)
    need(data["schema"]=="hepta.ctrip096.current-author-to-reviewed095.v1"
         and {"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}==data["after"],
         "complete actual096 runner required")
    current=raw;previous=raw.decode()
    for link in reversed(data["chains"]):
        need({"bytes":len(previous.encode()),"sha256":hashlib.sha256(previous.encode()).hexdigest()}==link["after"],
             "whole current runner phase pin")
        for edit in reversed(link["edits"]):
            need(previous.count(edit["after"])==1,"unique complete096 author inverse")
            previous=previous.replace(edit["after"],edit["before"],1)
        need({"bytes":len(previous.encode()),"sha256":hashlib.sha256(previous.encode()).hexdigest()}==link["before"],
             "whole predecessor runner phase pin")
    old=previous.encode()
    need({"bytes":len(old),"sha256":hashlib.sha256(old).hexdigest()}==data["before"],
         "complete reviewed095 runner restored")
    for link in data["chains"]:
        for edit in link["edits"]:
            need(previous.count(edit["before"])==1,"unique complete096 author forward")
            previous=previous.replace(edit["before"],edit["after"],1)
    need(previous.encode()==current,"entire actual096 runner roundtrip")
    return old

def _posteffect095_producer_predecessor(root,raw):
    path=Path(root)/"tests/native-ctrip-post-effect-read/current095-runner-splices.json"
    proof=path.read_bytes()
    need((len(proof),hashlib.sha256(proof).hexdigest())==(10099, '9b506eb5ad470be16970ab1240371bb7fb21ab2c0badf782b2fcf8c949f1f364'),"exact complete095 runner inverse data")
    data=json.loads(proof)
    need(data["schema"]=="hepta.ctrip095.host-runner-whole-inverse.v1"
         and {"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}==data["after"],
         "complete current095 runner required")
    previous=raw.decode()
    for edit in reversed(data["edits"]):
        need(previous.count(edit["after"])==1,"unique whole095 runner inverse anchor")
        previous=previous.replace(edit["after"],edit["before"],1)
    old=previous.encode()
    need({"bytes":len(old),"sha256":hashlib.sha256(old).hexdigest()}==data["before"]
         and len(old)==23498 and hashlib.sha256(old).hexdigest()=="9d9c45e731cdfdb3f78b9ebe38e740214323b679853af73c17e70b0ac1d57779",
         "entire original094 runner restored")
    for edit in data["edits"]:
        need(previous.count(edit["before"])==1,"unique whole095 runner forward anchor")
        previous=previous.replace(edit["before"],edit["after"],1)
    need(previous.encode()==raw,"entire current095 runner roundtrip")
    return old

def _posteffect094_producer_predecessor(raw):
    need(len(raw)==23498 and hashlib.sha256(raw).hexdigest()=="9d9c45e731cdfdb3f78b9ebe38e740214323b679853af73c17e70b0ac1d57779",
         "exact complete094 counterfactual author")
    changes=json.loads("[{\"old\":\"def counterfactual091_type_predecessor(source,service,text,h,form):\\n\",\"new\":\"def counterfactual094_capture_predecessor(source,service,text,h):\\n    \\\"\\\"\\\"Restore only the complete reviewed capture members for the old counterfactual.\\n    The primary compile and its original/current cases remain actual094.\\n    \\\"\\\"\\\"\\n    path=source/'tests/source094-qualification/source094.py';raw=path.read_bytes()\\n    need(len(raw)==6867 and sha(raw)=='8cca30cd10001a7fd8fe0d43549e67e539ec9ac812b5dc130ce607417484ef2a',\\n         'fixed complete094 qualification for historical capture counterfactual')\\n    q=module(path,'ctrip_counterfactual094_qualification')\\n    previous,proof=q.predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))\\n    need(len(previous)==981138 and sha(previous)=='3c901618d0e7f82263af2ea6896d25b5df1866a8036929b1b9d6781c2bfb748a',\\n         'whole actual093 Service required before original historical counterfactual')\\n    prior=previous.decode();counter=text;operations=[];members=[]\\n    anchors=[\\n        '    public interface ObservationCallback {',\\n        '    private static final class ObservationRequest {',\\n        '    private static final class ObservationProduct {',\\n        '    private String retireFailedObservation(',\\n        '    private void processScreenshot(',\\n        '    private boolean recheckPostEffectPublication(',\\n        '    private void acceptScreenshot(',\\n    ]\\n    added_anchors=[\\n        '    static final class FailedCaptureDiagnostic {',\\n        '    private static boolean failedCaptureEligible(',\\n        '    private static void retainFailedCaptureCensus(',\\n        '    private void offerFailedCaptureDiagnostic(',\\n        '    private void drainFailedCaptureDiagnostic(',\\n        '    private boolean postEffectCompleteContentRecheck(',\\n    ]\\n    for anchor in anchors+added_anchors:\\n        actual=h.body(service,anchor)\\n        if anchor in added_anchors:\\n            need(anchor not in prior,'added capture member absent from complete093: '+anchor)\\n            old=''\\n        else:\\n            old=h.body(prior,anchor)\\n            need(actual!=old,'changed complete capture member required: '+anchor)\\n        need(counter.count(actual)==1,'one complete actual094 counterfactual capture member: '+anchor)\\n        at=counter.index(actual);counter=counter[:at]+old+counter[at+len(actual):]\\n        operations.append((at,actual,old))\\n        members.append({'anchor':anchor,'actual':{'bytes':len(actual.encode()),'sha256':sha(actual.encode())},\\n                        'predecessor':{'bytes':len(old.encode()),'sha256':sha(old.encode())},\\n                        'added_only_in094':anchor in added_anchors})\\n    inverse=counter\\n    for at,actual,old in reversed(operations):\\n        need(inverse[at:at+len(old)]==old,'capture counterfactual inverse coordinates')\\n        inverse=inverse[:at]+actual+inverse[at+len(old):]\\n    need(inverse==text,'full actual094 generated primary text must roundtrip')\\n    return prior,counter,{'schema':'hepta.ctrip-counterfactual093-capture-members.v1',\\n        'qualifier':meta(path),'whole_current_source':proof['current'],'whole_predecessor_source':proof['previous'],\\n        'whole_source_inverse_and_roundtrip_verified':True,'members':members,\\n        'primary094_compile_unchanged':True,'historical_members_used_only_for_counterfactual':True,\\n        'generated_text_roundtrip_equal':True,'phone_operations':0}\\n\\ndef counterfactual091_type_predecessor(source,service,text,h,form):\\n\"},{\"old\":\"        counter,counter092=counterfactual091_type_predecessor(source,service,text,h,form)\\n\",\"new\":\"        counter_source,counter,capture094=counterfactual094_capture_predecessor(source,service,text,h)\\n        report['counterfactual_source094']=capture094\\n        counter,counter092=counterfactual091_type_predecessor(source,counter_source,counter,h,form)\\n\"}]")
    previous=raw.decode()
    for edit in reversed(changes):
        need(previous.count(edit["new"])==1,"unique complete094 author inverse")
        previous=previous.replace(edit["new"],edit["old"],1)
    old=previous.encode()
    need(len(old)==19998 and hashlib.sha256(old).hexdigest()=="0139ecff3e882ba75196010be5c7d7e4906800e98c8b7c5f9a77643eed74ba18",
         "exact complete pre094 counterfactual author preserved")
    restored=previous
    for edit in changes:
        need(restored.count(edit["old"])==1,"unique complete094 author forward")
        restored=restored.replace(edit["old"],edit["new"],1)
    need(restored.encode()==raw,"complete094 counterfactual author roundtrip")
    return old

def ctrip_read(root,out,java_home,json_jar,source_inputs):
    c,O,p,raw,r,J,jar=_observation_start(0,root,out,java_home,json_jar,source_inputs,
                                      "hepta.ctrip-post-effect-read-host.v1")
    need(r.get("source")==str(c.root) and r.get("source_inputs")==r.get("source_after")
         and r.get("tools_before")==r.get("tools_after") and r.get("tools_unchanged")is True
         and r.get("compile_inputs_before")==r.get("compile_inputs_after"),
         "complete current Ctrip source, tools and compilation inputs unchanged")
    for key in ("android_execution","model_executed","business_completion_verified",
                "deadline_extended","action_replayed","counterfactual_whole_service_is_d915"):
        need(r.get(key)is False,"Ctrip host evidence cannot claim "+key)
    need(r.get("counterfactual_scope")=="verified091_Service_members_then_original085_ctrip_component_with_current086_seed_environment",
         "counterfactual is only the Ctrip component with current seed environment")
    c.rows(r["source_inputs"],"source");_same_tools(c,r["tools_before"],J,jar)
    need(len({x["path"]for x in r["source_inputs"]})==len(r["source_inputs"]),
         "complete unique Ctrip source inventory")
    stages=_ordered_stages(c,r["stages"],
        ["compile","original-form","new-read","typed-form-gap","counterfactual-compile","counterfactual"],O,nanoseconds=True)
    prefix=list(map(str,[J/"bin/javac", '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],"--release","8","-encoding","UTF-8","-Xlint:all",
                         "-Werror","-cp",jar,"-d",O/"classes"]))
    _same_java_inputs(c,stages[0]["argv"],r["compile_inputs_before"],prefix)
    cf=O/"counterfactual";cfprefix=prefix[:-1]+[str(cf/"classes")]
    _same_java_inputs(c,stages[4]["argv"],r["counterfactual_inputs"],cfprefix)
    original_host=O/"generated/ObserverPipelineHost.java";cf_host=cf/"ObserverPipelineHost.java"
    typed_caller=O/"generated/FormGap095HostTest.java"
    need(r.get("typed095_caller")==_ref(typed_caller),"exact separate typed case entry")
    c.file(r["typed095_caller"],"output")
    expected_cf=[dict(x,path=str(cf_host)) if x["path"]==str(original_host)else x
                 for x in r["compile_inputs_before"] if x["path"]!=str(typed_caller)]
    need([x["path"]for x in expected_cf]==[x["path"]for x in r["counterfactual_inputs"]],
         "counterfactual replaces only the generated observer")
    known={x["path"]:x for x in r["compile_inputs_before"]}
    for row in r["counterfactual_inputs"]:
        if row["path"]!=str(cf_host):need(known[row["path"]]==row,"counterfactual changed another input")
    prop="-Dhepta.ctrip.form.fixture="+str(c.root/"tests/native-ctrip-form-observation/form-region-nodes.json")
    cp=str(O/"classes")+os.pathsep+str(jar);cfcp=str(cf/"classes")+os.pathsep+str(jar)
    expected={
        1:list(map(str,[J/"bin/java", "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,"-cp",cp,
                       "org.trillionnium.hepta.local.ObserverIntegrationHostTest",O/"ORIGINAL-CASES.json"])),
        2:list(map(str,[J/"bin/java", "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,"-cp",cp,
                       "org.trillionnium.hepta.local.PostEffectFormReadHostTest",O/"READ-CASES.json"])),
        3:list(map(str,[J/"bin/java", "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,"-cp",cp,
                       "org.trillionnium.hepta.local.FormGap095HostTest",O/"FORM-GAP-CASES.json"])),
        5:list(map(str,[J/"bin/java", "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,"-cp",cfcp,
                       "org.trillionnium.hepta.local.PostEffectFormReadHostTest",O/"COUNTERFACTUAL.json","counterfactual"]))}
    for index,argv in expected.items():need(stages[index]["argv"]==argv,"exact current Ctrip execution argv")
    values={}
    for key,filename,count,assertions in (
        ("original_cases","ORIGINAL-CASES.json",68,1323),("cases","READ-CASES.json",36,531),
        ("counterfactual","COUNTERFACTUAL.json",1,10)):
        v=json.loads(c.file(_ref(O/filename),"output"));values[key]=v
        need(v==r[key] and v.get("all_pass")is True and v.get("cases")==count
             and v.get("assertions")==assertions and len(v.get("records",[]))==count
             and v.get("model_executed")is False and v.get("business_completion_verified")is False
             and v.get("synthetic_android_io")is True,"complete actual Ctrip case records: "+key)
        if key!="original_cases":
            need(v.get("schema")=="hepta.ctrip-post-effect-read-cases.v1"
                 and v.get("counterfactual085")is(key=="counterfactual")
                 and v.get("phone_operations")==0 and all(x.get("passed")is True for x in v["records"]),
                 "every actual read/counterfactual case passed")
        else:
            need(v.get("schema")=="hepta.ctrip-form-observation-observer-cases.v1"
                 and v.get("phone_execution")is False and len(v.get("case_names",[]))==68
                 and len(set(v["case_names"]))==68
                 and all(x.get("scenario")==v["case_names"][i] for i,x in enumerate(v["records"])),
                 "all original FORM scenarios retained")
    typed=json.loads(c.file(_ref(O/"FORM-GAP-CASES.json"),"output"))
    need(typed==r.get("typed095_cases") and typed.get("all_pass")is True
         and typed.get("cases")==2 and typed.get("assertions")==52
         and typed.get("synthetic_android_io")is True and typed.get("phone_operations")==0
         and typed.get("business_completion_verified")is False
         and [x.get("name")for x in typed.get("records",[])]==
            ["form_known_content_after_proof_and_before_queued_activation",
             "form_known_content_during_original_worker_return_gap"]
         and all(x.get("passed")is True for x in typed["records"]),
         "both exact typed-content gap positions executed on the current primary")
    fragment=c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/FormSealRetryCases.fragment"),"source")
    fragment=_current_fragment_proof_copy(fragment)
    need(len(fragment)==21963 and hashlib.sha256(fragment).hexdigest()=="0e5f2220a1d6fbba596230b3152712f7ce17a546b6b3487d9757075196d3fdd1",
         "exact original36 with only the two reviewed untyped event inputs")
    claims=c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/CASE-CLAIM-MAP-095.json"),"source")
    need(len(claims)==4924 and hashlib.sha256(claims).hexdigest()=="2d17efb88166c7e06c9e3451bd49c4fc7433d95a415bd10af01b69945e66055d",
         "original case-to-claim source boundary retained")
    need(values["counterfactual"]["records"][0]["name"]=="actual_late_content_gap_is_rejected_by_original085",
         "original late-event refusal reproduced")
    need(values["cases"]["records"][0]["name"]=="actual_late_content_gap_drains_then_new_complete_capture",
         "new read occurs only after actual worker drain")
    ext=json.loads(c.file(r["extraction"],"output"))
    need(r["extraction"]["path"]==str(O/"EXTRACTION.json"),"same actual extraction result")
    proof=ext["posteffect_read086"]
    for key in ("whole_source_inverse_equal","original_fixture_generated_inverse_equal",
                "actual_diagnostic_adapter_compiled","fixture_android_io_synthetic",
                "session_carrier_is_explicit_io_boundary"):
        need(proof.get(key)is True,"actual complete production/port boundary: "+key)
    need(proof.get("historical_inverse_used_for_current_execution")is False,
         "predecessor cannot replace current execution")
    service_ref=_ref(c.root/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java")
    service=c.file(service_ref,"source").decode()
    need(proof["combined_observation_source"]==service_ref,"complete actual compiler Service binding")
    import runpy
    diagnostic=c.root/'tests/observation-diagnostics/run_host.py'
    # This exact current119 helper was compiled/executed by the sealed185 run.
    # Its two qualification-only edits must restore the complete original
    # pinned helper before the unchanged Service/fixture assertions continue.
    diagnostic_raw=c.file({'path':str(diagnostic),'bytes':132645,'sha256':'7d03ff9068a81227a8c9bff0de21530848f9accf2d901a2ec12b0f9b1ab5e46b'},'source')
    diagnostic_inverse=diagnostic_raw.decode('utf-8')
    diagnostic_edits=[("    if (len(raw),sha(raw))!=(94007,'080689804ff216754dcc697e773517236b190b7cb62010f8a8519cbc92cb32c5'):\n", "    if (len(raw),sha(raw))!=(135778,'0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065'):\n"), ('    if repair_candidates.get(relative)==(len(raw),sha(raw)):\n', "    if (repair_candidates.get(relative)==(len(raw),sha(raw))\n            or (relative,len(raw),sha(raw)) in [('AndroidManifest.xml', 2953, 'ace0d91f05b98c909679b3a86f8b125b1dd41f7677e344b13241f98017cf8309'), ('src/org/trillionnium/hepta/local/HeptaAccessibilityService.java', 1041678, '6193703d697a410ab85889a0f63c0ced4f72f1a12408447c6aa775c1d742f200'), ('src/org/trillionnium/hepta/local/LocalTaskController.java', 376936, 'f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609'), ('src/org/trillionnium/hepta/local/NativeActionSnapshotCheck.java', 107612, '2d361018f75a2d9afeaa070ca4861d85026156d11eab65ba07b0fede765fab1f'), ('src/org/trillionnium/hepta/local/NativeAppDomain.java', 28278, '92843fffa1c725e7e62b1dfde28ff12e9c498922e16ee8cf4f91ab78ad8a0f0c'), ('src/org/trillionnium/hepta/local/NativeAppSession.java', 254970, 'b834200c7c5c657195328be3ebec00765c8fc11b21a3d6bb0b790268b5ba1f1a')]):\n")]
    for old_text,new_text in reversed(diagnostic_edits):
        need(diagnostic_inverse.count(new_text)==1,'one exact119 diagnostic qualification inverse')
        diagnostic_inverse=diagnostic_inverse.replace(new_text,old_text,1)
    diagnostic_old=diagnostic_inverse.encode('utf-8')
    need(len(diagnostic_old)==131795 and hashlib.sha256(diagnostic_old).hexdigest()=='a65e17d181db3468e6f04aedb336c82f712447897a01660360b0ef3aa24053d7',
         'complete original diagnostic helper restored; no validator/assertion edits')
    for old_text,new_text in diagnostic_edits:
        need(diagnostic_inverse.count(old_text)==1,'one exact119 diagnostic qualification forward')
        diagnostic_inverse=diagnostic_inverse.replace(old_text,new_text,1)
    need(diagnostic_inverse.encode('utf-8')==diagnostic_raw,'complete current diagnostic helper round trip')
    current_observer=runpy.run_path(str(diagnostic))
    service114,source115_proof=current_observer['source115_predecessor'](service.encode(),
        'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
    need(source115_proof is not None and r.get('source115_service_proof')==source115_proof,
         'complete current115 Service qualification matches actual producer')
    for proof_input in source115_proof['proof_inputs']:c.file(proof_input,'source')
    qualified090,source091_proof=_source091()["maybe_predecessor"](service114,
        "src/org/trillionnium/hepta/local/HeptaAccessibilityService.java")
    need(len(qualified090)==971049 and hashlib.sha256(qualified090).hexdigest()==
         "9f1e94dad4d822ec0d5cea39abb2ed034a53aec88fbd6963ac93f52b2133d854",
         "complete actual090 whole-source proof predecessor")
    for source091_input in _source091()["source_inputs"](c.root):c.file(_ref(source091_input),"source")
    # Preserve the actual compiler source. Only the historical proof copy is inverted.
    import importlib.util
    current_path=c.root/"tests/source089-qualification/source090.py"
    current_ref=_ref(current_path);current_raw=c.file(current_ref,"source")
    need(current_ref["bytes"]==10635 and current_ref["sha256"]==
         "a8982fb171c9796d1d745ec691929688e94e70d666b2f095b8adbcd10e6ff6b5",
         "exact complete final090 proof author")
    spec=importlib.util.spec_from_file_location("_posteffect_final090_inverse",current_path)
    current090=importlib.util.module_from_spec(spec);spec.loader.exec_module(current090)
    legacy_raw,source090_proof=current090.predecessor(qualified090,
        "src/org/trillionnium/hepta/local/HeptaAccessibilityService.java")
    legacy_service=legacy_raw.decode()
    legacy_identity=dict(bytes=len(legacy_raw),sha256=hashlib.sha256(legacy_raw).hexdigest())
    need(legacy_identity==dict(bytes=957465,sha256=
         "2029cc64222d6cc31598d5069a4defa18e0967166105a779cc0acf21e5dcb2b3")
         and source090_proof["whole_source_inverse_verified"]is True
         and source090_proof["whole_round_trip_verified"]is True
         and source090_proof["historical_source_compiled"]is False,
         "complete actual installed089 proof copy with unchanged actual090 execution")
    for path in current090.source_inputs(c.root):c.file(_ref(path),"source")
    app=proof["bootstrap_app_qualification"]
    need(app["current_source"]==service_ref and app.get("whole_inverse_and_roundtrip_equal")is True
         and app.get("historical_source_used_for_execution")is False,"current execution and complete bootstrap-App inverse")
    for key,name,size,digest in (
        ("helper","bootstrap_app_sources.py",3186,'92676b0ede6b1bc554ad2ad8dae54e3b17bc67bb89651c3b3094a0736536556c'),
        ("data","bootstrap-app-splices.json",11172,"2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437")):
        row=app[key]
        need(row==dict(path=str(c.root/"tests/source087-qualification"/name),bytes=size,sha256=digest),
             "fixed complete087 qualification source")
        c.file(row,"source")
    app_data=json.loads(c.file(app["data"],"source"))
    app_rows=[row for row in app_data["files"] if row["path"]=="src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"]
    need(len(app_rows)==1 and app_rows[0]["after"]==legacy_identity,
         "one complete current Service source group")
    app_row=app_rows[0];qualified=legacy_service
    for edit in reversed(app_row["splices"]):
        need(qualified.count(edit["new"])==1,"unique complete bootstrap-App inverse splice")
        qualified=qualified.replace(edit["new"],edit["old"],1)
    previous=dict(bytes=len(qualified.encode()),sha256=hashlib.sha256(qualified.encode()).hexdigest())
    need(previous==app_row["before"]==app["actual086_predecessor"]==dict(bytes=955937,
         sha256="e282efddcbfe891843ef602d1d4525349e9b0fd0af19a223a4033bb7977cdecc"),
         "complete actual086 observation predecessor")
    for edit in app_row["splices"]:
        need(qualified.count(edit["old"])==1,"unique complete bootstrap-App forward splice")
        qualified=qualified.replace(edit["old"],edit["new"],1)
    need(qualified==legacy_service,"complete installed089 proof-copy roundtrip")
    for key,name,digest in (
        ("qualifier","predecessor.py","5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f"),
        ("qualifier_data","source-splices.json","b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60")):
        ref=proof[key];need(ref["path"]==str(c.root/"tests/source086-observation-qualification"/name)
                           and ref["sha256"]==digest,"exact finite complete inverse qualifier")
        c.file(ref,"source")
    changes=json.loads(c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/source-splices.json"),"source"))
    need(len(changes)==11,"only eleven reviewed Ctrip source changes")
    compiled_host=c.file(known[str(original_host)],"output").decode()
    # The primary observer above remains actual092. Recompute the deliberately
    # historical counterfactual from fully verified091 Service members only.
    producer_path=c.root/"tests/native-ctrip-post-effect-read/run_host.py"
    producer_ref=_ref(producer_path)
    producer_raw=c.file(producer_ref,"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current104-historical-author-inverse.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current104-author-metadata.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current103-author-metadata.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current102-author-metadata.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current101-author-metadata.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current100-runner-splices.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current095-runner-splices.json"),"source")
    c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/current096-runner-splices.json"),"source")
    c.file(_ref(c.root/"tests/host-tmp/POSTEFFECT-AUTHOR-INVERSE.json"),"source")
    producer094=_posteffect095_producer_predecessor(c.root,_posteffect096_producer_predecessor(c.root,_posteffect_tmp_producer_predecessor(c.root,_posteffect097_producer_predecessor(_posteffect100_producer_predecessor(c.root,_posteffect101_producer_predecessor(c.root,_posteffect102_producer_predecessor(c.root,_posteffect103_producer_predecessor(c.root,_posteffect104_producer_predecessor(c.root,_posteffect104_historical_author_predecessor(c.root,_posteffect_current_host_producer_predecessor(c,producer_raw)))))))))))
    producer_prior=_posteffect094_producer_predecessor(producer094)
    need(len(producer_prior)==19998 and hashlib.sha256(producer_prior).hexdigest()=="0139ecff3e882ba75196010be5c7d7e4906800e98c8b7c5f9a77643eed74ba18",
         "fixed complete historical counterfactual compiler author preserved")
    pspec=importlib.util.spec_from_file_location("_ctrip092_counterfactual_author",producer_path)
    producer=importlib.util.module_from_spec(pspec);pspec.loader.exec_module(producer)
    hpath=c.root/"tests/observation-diagnostics/run_host.py";c.file(_ref(hpath),"source")
    hspec=importlib.util.spec_from_file_location("_ctrip092_counterfactual_body_parser",hpath)
    observer=importlib.util.module_from_spec(hspec);hspec.loader.exec_module(observer)
    source092=_source091()["_source092"]()
    counter_service,counter_source_proof=source092["predecessor"](service114,
        "src/org/trillionnium/hepta/local/HeptaAccessibilityService.java")
    need(len(counter_service)==971102 and hashlib.sha256(counter_service).hexdigest()==
         "135b283399618fa3422b979026626caa6c44f6c2a2125565645962f54e50d1a5",
         "whole actual091 counterfactual predecessor")
    for source092_input in source092["source_inputs"](c.root):c.file(_ref(source092_input),"source")
    counter_base,typed_meta=producer.typed095_cases_predecessor(c.root,compiled_host,observer)
    need(typed_meta==r.get("typed095_source_extension")
         and typed_meta["original_fixture_roundtrip_equal"]is True
         and typed_meta["only_extra_input_is_known_owned_content_after_enqueue"]is True,
         "whole primary host typed additions exactly reversible")
    c.file(typed_meta["fragment"],"source")
    historical100,counter_base,historical104=producer.counterfactual104_historical_source_projection(c.root,service,counter_base,observer)
    need(historical104==r.get("counterfactual_source104")
         and historical104["whole_source_inverse_and_roundtrip_verified"]is True
         and historical104["primary_current104_compilation_unchanged"]is True
         and historical104["original106_primary_cases_and_assertions_unchanged"]is True
         and historical104["original_counterfactual_cases_and_assertions_unchanged"]is True
         and historical104["historical_fixture_only"]is True
         and historical104["whole_generated_roundtrip_equal"]is True
         and len(historical104["included_exact_reviewed_contexts"])==7
         and len(historical104["excluded_initial_HOME_contexts"])==2,
         "complete actual104 source and generated history-only inverse recomputed exactly")
    removed=historical104["removed_uncalled_current104_helper"]
    need(removed["complete_actual_member"]is True and removed["absent_from_full_historical100"]is True
         and removed["declaration_only_after_inverse"]is True and removed["whole_offset_reinsertion_equal"]is True,
         "only complete uncalled current104 helper removed from historical branch")
    c.file(historical104["qualifier"],"source")
    current095,counter_base,diagnostic_meta=observer.source096_diagnostic_projection(historical100,counter_base,to_previous=True)
    need(diagnostic_meta==r.get("counterfactual_source096")
         and diagnostic_meta["whole_generated_roundtrip_equal"]is True
         and diagnostic_meta["historical_projection_only"]is True
         and diagnostic_meta["production_source_changed"]is False
         and len(diagnostic_meta["actual_members"])==3,
         "complete actual096 diagnostic block reverses only in the counterfactual")
    counter_base,current100_meta=producer.counterfactual100_handoff_member_projection(c.root,historical100,current095,counter_base,observer)
    need(current100_meta==r.get("counterfactual_current100_members")
         and current100_meta["only_historical_counterfactual_changed"]is True
         and current100_meta["primary_current_compilation_unchanged"]is True
         and current100_meta["original_case_assertions_unchanged"]is True
         and current100_meta["whole_generated_roundtrip_equal"]is True
         and len(current100_meta["members"])==4 and current100_meta["unchanged_original095_members"]==14,
         "four whole current100 members revert only in historical counterfactual; primary stays current")
    c.file(current100_meta["member_manifest"],"source")
    current094,counter,content_meta=producer.counterfactual095_handoff_predecessor(c.root,current095,counter_base,observer)
    need(content_meta==r.get("counterfactual_source095")
         and content_meta["primary095_compile_unchanged"]is True
         and content_meta["historical_members_used_only_for_counterfactual"]is True
         and content_meta["whole_source_inverse_and_roundtrip_verified"]is True
         and content_meta["generated_text_roundtrip_equal"]is True
         and len(content_meta["members"])==18
         and sum(x["new_only"]for x in content_meta["members"])==5,
         "full current095 thirteen changed and five added members inverse to094")
    c.file(content_meta["qualifier"],"source");c.file(content_meta["member_manifest"],"source")
    capture_service,counter,capture_meta=producer.counterfactual094_capture_predecessor(c.root,current094,counter,observer)
    need(capture_meta==r.get("counterfactual_source094")
         and capture_meta["primary094_compile_unchanged"]is True
         and capture_meta["historical_members_used_only_for_counterfactual"]is True
         and capture_meta["whole_source_inverse_and_roundtrip_verified"]is True
         and capture_meta["generated_text_roundtrip_equal"]is True
         and len(capture_meta["members"])==13,
         "exact actual094 primary and reviewed093 capture counterfactual proof")
    counter,counter_meta=producer.counterfactual091_type_predecessor(c.root,capture_service,counter,observer,None)
    need(counter_meta==r.get("counterfactual_source092")
         and counter_meta["primary092_compile_unchanged"]is True
         and counter_meta["historical_members_used_only_for_counterfactual"]is True
         and counter_meta["generated_text_roundtrip_equal"]is True,
         "exact current-primary versus historical-counterfactual byte proof")
    counter_service=counter_service.decode()
    for change in reversed(changes):
        need(counter_service.count(change["after"])==1 and counter.count(change["after"])==1,
             "one complete actual current Ctrip source member")
        counter=counter.replace(change["after"],change["before"],1)
    cfref=next(x for x in r["counterfactual_inputs"]if x["path"]==str(cf_host))
    need(counter.encode()==c.file(cfref,"output"),"counterfactual restores verified091 members then exactly eleven Ctrip changes")
    return c.summary(p,raw,new_cases=36,new_assertions=531,typed095_cases=2,typed095_assertions=52,original_cases=68,
                     original_assertions=1323,counterfactual_cases=1,counterfactual_assertions=10,
                     real_commands=6,action_replayed=False,deadline_extended=False)

def xiaomi_seed(root,out,java_home,json_jar,source_inputs):
    c,O,p,raw,r,J,jar=_observation_start(1,root,out,java_home,json_jar,source_inputs,
                                      "hepta.xiaomi086.initial-seed-gate.v1")
    for key in ("native_model_executed","business_verified","event_history_reclassified","existing_deadlines_changed"):
        need(r.get(key)is False,"Xiaomi host evidence cannot claim "+key)
    for key in ("actual_phone_request_remains_failed","full_actual_parent_compilation_preserved",
                "source_successor_executed","source_baseline_reproduced"):
        need(r.get(key)is True,"explicit source execution and historical evidence boundary: "+key)
    need(r.get("case_count")==42 and r.get("original_parent_cases")==66 and r.get("modified_source_members")==2,
         "complete 21 baseline and 21 successor cases")
    c.rows(r["inputs_before"]);_same_tools(c,r["tools"],J,jar)
    parent_path=c.out/"xiaomi-home-initial-sampling/RESULT.json"
    need(r["parent"]["path"]==str(parent_path),"same-canonical original sampling parent")
    parent=json.loads(c.file(r["parent"],"output"))
    need(parent.get("schema")=="hepta.xiaomi-home-initial-sampling.host.v1"
         and parent.get("all_pass")is True and parent.get("inputs_unchanged")is True
         and parent.get("tools_unchanged")is True and parent.get("case_count")==66
         and len(parent.get("stages",[]))==6
         and all(type(x.get("exit_code"))is int and x["exit_code"]==0 for x in parent["stages"]),
         "all six actual original parent stages and 66 cases")
    need(r["tools"]==[{k:x[k]for k in ("path","bytes","sha256")}for x in parent["tools_before"]],
         "same actual parent compiler closure")
    need(r["extraction"]==parent["extraction"],"actual same-parent extraction")
    ext=json.loads(c.file(r["extraction"],"output"))
    actual_ref=_ref(c.root/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java")
    need(r["actual_service"]==actual_ref and all(ext["actual_service"].get(k)==v for k,v in actual_ref.items()),
         "same complete current source with original extraction metadata")
    current=c.file(actual_ref,"source").decode()
    target_ref=ext["compiled_fixture"]
    need(Path(target_ref["path"]).parent==parent_path.parent/"generated","actual parent generated fixture")
    base=c.file(target_ref,"output").decode()
    delta_ref=_ref(c.root/"tests/native-xiaomi-home-initial-seed/source-splices.json")
    need(r["source_splices"]==delta_ref,"current reviewed whole-member source changes")
    delta=json.loads(c.file(delta_ref,"source"))
    need(delta.get("schema")=="hepta.xiaomi086.initial-seed-source-splices.v1"
         and len(delta.get("splices",[]))==2
         and {x["anchor"]for x in delta["splices"]}==
         {"    private CtripFormSampleRead readXiaomiHomeSample(","    private void sampleObservation("},
         "exact two initial HOME production members")
    for row in delta["splices"]:
        need(current.count(row["after"])==1 and base.count(row["after"])==1,
             "same-round parent compiles both complete current production methods")
    test=c.root/"tests/native-xiaomi-home-initial-seed"
    pair_ref=_ref(test/"fixtures/failed-native-census.json")
    need(r["actual_pair"]==pair_ref and pair_ref["bytes"]==159541
         and pair_ref["sha256"]=="93beb2d0f4ca552c04b6a4d2649df0a84cf41d3dcba70529d0a0c9b25316edc0",
         "complete unchanged original ordinary085 device pair")
    c.file(pair_ref,"source");pair=Path(pair_ref["path"])
    fragment=c.file(_ref(test/"InitialSeedCases.fragment"),"source").decode()
    need([x.get("mode")for x in r["results"]]==["baseline","successor"],"two ordered actual modes")
    stages=r["stages"]
    need(len(stages)==6 and [(x.get("mode"),x.get("name"))for x in stages]==
         [(mode,name)for mode in ("baseline","successor")for name in ("compile","actual-pair","seed-cases")],
         "six actual ordered initial-seed stages")
    summaries=[]
    for index,row in enumerate(r["results"]):
        mode=row["mode"];D=O/mode;G=D/"generated/ObserverPipelineHost.java";C=D/"classes"
        subset=_ordered_stages(c,stages[index*3:index*3+3],["compile","actual-pair","seed-cases"],D)
        text=base
        if mode=="baseline":
            for change in reversed(delta["splices"]):
                need(text.count(change["after"])==1,"one whole current member inverse")
                text=text.replace(change["after"],change["before"],1)
        last=text.rfind("}");need(last>=0 and text[last:].strip()=="}","complete parent generated class")
        expected=text[:last]+"\n"+fragment+"\n"+text[last:]
        need(row["generated"]["path"]==str(G) and c.file(row["generated"],"output")==expected.encode(),
             "entire actual generated class differs from whole current parent plus explicit cases")
        compile_paths=[str(G)if x["path"]==target_ref["path"]else x["path"]for x in parent["compiled_sources"]]
        need(compile_paths.count(str(G))==1,"only the complete parent observer is replaced")
        compile_paths += [str(test/"SeedActualReplay.java"),str(test/"InitialSeedHostTest.java")]
        prefix=list(map(str,[J/"bin/javac", '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],"--release","8","-encoding","UTF-8","-proc:none","-Xlint:all",
                             "-Werror","-cp",jar,"-d",C]))
        need(subset[0]["argv"]==prefix+compile_paths,"complete actual current parent compiler inputs")
        c.rows(parent["compiled_sources"])
        for name in ("SeedActualReplay.java","InitialSeedHostTest.java"):c.file(_ref(test/name),"source")
        cp=str(C)+os.pathsep+str(jar)
        need(subset[1]["argv"]==list(map(str,[J/"bin/java", '-Djava.io.tmpdir='+os.environ["TMPDIR"],"-cp",cp,
             "org.trillionnium.hepta.local.SeedActualReplay",pair,D/"ACTUAL-PAIR.json"]))
             and subset[2]["argv"]==list(map(str,[J/"bin/java", '-Djava.io.tmpdir='+os.environ["TMPDIR"],"-Dhepta.seed.actual="+str(pair),"-cp",cp,
             "org.trillionnium.hepta.local.InitialSeedHostTest",D/"SEED-CASES.json",str(mode=="successor").lower()])),
             "complete actual pair and seed execution arguments")
        need(row["cases"]["path"]==str(D/"SEED-CASES.json")
             and row["actual_pair"]["path"]==str(D/"ACTUAL-PAIR.json"),"actual mode output paths")
        cases=json.loads(c.file(row["cases"],"output"));proof=json.loads(c.file(row["actual_pair"],"output"))
        count=203 if mode=="successor"else 204
        need(cases.get("schema")=="hepta.xiaomi086.initial-seed-host.v1" and cases.get("all_pass")is True
             and cases.get("cases")==21 and len(cases.get("results",[]))==21
             and cases.get("assertions")==count and row["assertions"]==count
             and cases.get("source_successor")is(mode=="successor")
             and all(x.get("passed")is True for x in cases["results"])
             and cases.get("phone_operations")==0 and cases.get("business_verified")is False
             and cases.get("actual_device_pair_preserved")is True
             and cases.get("original_phone_request_remains_failed")is True
             and cases.get("surrounding_clocks_events_scope_pixels_and_C_are_host_ports")is True,
             "all actual seed cases and explicit host ports")
        names=[x["case"]for x in cases["results"]]
        need(len(set(names))==21,"unique complete actual seed case list")
        for item in cases["results"]:
            value=item["actual"];name=item["case"]
            admitted=name in ("actual_blank_banner","owned_content") or mode=="successor" and name in (
                "preseed_content","preseed_every_content","preseed_boundary")
            need(value.get("publications")==int(admitted),"actual seed publication outcome")
            for flag in ("all_graphs_closed","all_bitmaps_recycled","all_buffers_closed","workers_drained",
                         "no_action_work","original_deadline_preserved","task_deadline_preserved"):
                need(value.get(flag)is True,"actual seed release/deadline boundary: "+flag)
            need(value.get("business_completion_verified")is False,"host seed is not phone business")
        need(proof.get("schema")=="hepta.xiaomi085.ordinary-complete-pair-replay.v1"
             and proof.get("all_pass")is True and proof.get("cases")==1 and proof.get("assertions")==6
             and proof.get("actual_pair_sha256")==pair_ref["sha256"]
             and proof.get("original_request_remains_failed")is True
             and proof.get("diagnostic_request_coordinate_only")is True and proof.get("phone_operations")==0
             and all(proof.get(flag)is False for flag in ("grants_publication","business_completion_verified",
                 "production_observation_id_available","actual_post_screenshot_census_available")),
             "actual diagnostic pair cannot grant an observation or business authority")
        summaries.append(dict(mode=mode,cases=21,assertions=count,pair_assertions=6))
    return c.summary(p,raw,case_count=42,original_parent_cases=66,real_commands=6,modes=summaries,
                     event_history_reclassified=False,existing_deadlines_changed=False)

def _source091():
    import runpy
    path=Path(__file__).resolve().parents[1]/"tests/source091-qualification/source091.py"
    raw=path.read_bytes()
    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6704,'810d436a272026b038a5f758017fc0f7875de0e5cf193c8e4cde8137a8b2790b'):
        raise RuntimeError("exact reviewed final091 whole-source qualifier required")
    return runpy.run_path(str(path))
