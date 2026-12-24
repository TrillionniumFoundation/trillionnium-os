"""Consume three actual086 host extensions after the unchanged 178 checks."""
import hashlib,json,os,stat
from pathlib import Path
import host_gate085
from host_gate082 import need

NAME="gemma4-visual"
PARENTS={"contract":"vlm-result-contract","ui":"xiaomi-vl-automatic",
         "settings":"local-model-settings-visual","import":"mobi047-bundle-import"}
DEPS_SHA="040f8603244e8602980983220f1c3660f1a17e80851a27ce5dd4699b5a6a9198"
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
    p=Path(row["path"])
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
         r.get("ui_settings_import_assertions")==394 and r.get("contract_receipt_field_count")==88,
         "all closed Gemma cases and complete receipt contract")
    depfile=root/"tests/gemma4-visual/HOST-DEPENDENCIES.json"
    depref=_ref(depfile);need(depref["sha256"]==DEPS_SHA,"exact reviewed external dependency manifest")
    deps=json.loads(c.file(depref,"source"))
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
            data=Path(key).read_bytes()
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
    def walk(value):
        if isinstance(value,dict):
            if {"path","bytes","sha256"}<=set(value):verify(value);return
            for child in value.values():walk(child)
        elif isinstance(value,list):
            for child in value:walk(child)
    walk(r)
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
            need(value["cases"]["cases"]==31 and value["cases"]["assertions"]==171 and
                 value["bundle_cases"]["cases"]==37 and value["bundle_cases"]["assertions"]==549,"retain original import cases")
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
        real=Path(lib["path"]);name=real.name.split(".so.")[0]+".so"
        for alias in (B/name,B/(name+".0")):
            need(alias.is_symlink() and alias.resolve()==real,"exact runtime link alias")
            expected_aliases.append(dict(path=str(alias),target=str(real)))
    need(native["library_aliases"]==expected_aliases,"complete actual five-library aliases")
    template=root/"tests/gemma4-visual/fixtures/gemma4-official-chat-template.jinja"
    vectors=root/"tests/gemma4-visual/fixtures/native-template-vectors.json"
    cpp=root/"tests/gemma4-visual/Gemma4ActualTemplateHost.cpp"
    expected_compile=list(map(str,[cxx,"-std=c++17","-O2","-Wall","-Wextra","-Werror","-isystem"+str(S),"-isystem"+str(S/"include"),
       "-isystem"+str(S/"ggml/include"),cpp,"-L"+str(B),"-Wl,-rpath,"+str(B),"-lllama-common","-lllama","-lggml","-lggml-base","-o",O/"actual-template"]))
    need(rows[0]["argv"]==expected_compile and rows[1]["argv"]==list(map(str,[O/"actual-template",deps["assets"][0]["path"],vectors,O/"RAW-TEMPLATE.json"])),"exact current native compile/render command")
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
            checks={"ui":212,"settings":110,"import":72}[kind]
            need(cases["assertions"]==checks and sum(x["assertions"]for x in items)==checks,"all actual boundary assertions retained")
        need(group["classes"] and sorted(x["path"]for x in group["classes"])==sorted(str(x)for x in C.rglob("*.class")),"complete new compiled class set")
    need(r["original_10_menu_labels_preserved"]is True and r["baseline_menu_source"]==deps["baseline_ui"] and
         r["prior_labels"]["path"]==str(O/"PRIOR-MENU.json"),"original default/menu source retained")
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
    need(r.get("counterfactual_scope")=="original085_ctrip_component_with_current086_seed_environment",
         "counterfactual is only the Ctrip component with current seed environment")
    c.rows(r["source_inputs"],"source");_same_tools(c,r["tools_before"],J,jar)
    need(len({x["path"]for x in r["source_inputs"]})==len(r["source_inputs"]),
         "complete unique Ctrip source inventory")
    stages=_ordered_stages(c,r["stages"],
        ["compile","original-form","new-read","counterfactual-compile","counterfactual"],O,nanoseconds=True)
    prefix=list(map(str,[J/"bin/javac","--release","8","-encoding","UTF-8","-Xlint:all",
                         "-Werror","-cp",jar,"-d",O/"classes"]))
    _same_java_inputs(c,stages[0]["argv"],r["compile_inputs_before"],prefix)
    cf=O/"counterfactual";cfprefix=prefix[:-1]+[str(cf/"classes")]
    _same_java_inputs(c,stages[3]["argv"],r["counterfactual_inputs"],cfprefix)
    original_host=O/"generated/ObserverPipelineHost.java";cf_host=cf/"ObserverPipelineHost.java"
    expected_cf=[dict(x,path=str(cf_host)) if x["path"]==str(original_host)else x
                 for x in r["compile_inputs_before"]]
    need([x["path"]for x in expected_cf]==[x["path"]for x in r["counterfactual_inputs"]],
         "counterfactual replaces only the generated observer")
    known={x["path"]:x for x in r["compile_inputs_before"]}
    for row in r["counterfactual_inputs"]:
        if row["path"]!=str(cf_host):need(known[row["path"]]==row,"counterfactual changed another input")
    prop="-Dhepta.ctrip.form.fixture="+str(c.root/"tests/native-ctrip-form-observation/form-region-nodes.json")
    cp=str(O/"classes")+os.pathsep+str(jar);cfcp=str(cf/"classes")+os.pathsep+str(jar)
    expected={
        1:list(map(str,[J/"bin/java",prop,"-cp",cp,
                       "org.trillionnium.hepta.local.ObserverIntegrationHostTest",O/"ORIGINAL-CASES.json"])),
        2:list(map(str,[J/"bin/java",prop,"-cp",cp,
                       "org.trillionnium.hepta.local.PostEffectFormReadHostTest",O/"READ-CASES.json"])),
        4:list(map(str,[J/"bin/java",prop,"-cp",cfcp,
                       "org.trillionnium.hepta.local.PostEffectFormReadHostTest",O/"COUNTERFACTUAL.json","counterfactual"]))}
    for index,argv in expected.items():need(stages[index]["argv"]==argv,"exact current Ctrip execution argv")
    values={}
    for key,filename,count,assertions in (
        ("original_cases","ORIGINAL-CASES.json",68,1323),("cases","READ-CASES.json",36,527),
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
    need(proof["combined_observation_source"]==service_ref and service_ref["bytes"]==957465
         and service_ref["sha256"]=="2029cc64222d6cc31598d5069a4defa18e0967166105a779cc0acf21e5dcb2b3",
         "complete current087 production Service")
    app=proof["bootstrap_app_qualification"]
    need(app["current_source"]==service_ref and app.get("whole_inverse_and_roundtrip_equal")is True
         and app.get("historical_source_used_for_execution")is False,"current execution and complete bootstrap-App inverse")
    for key,name,size,digest in (
        ("helper","bootstrap_app_sources.py",1987,"f5797ca7e16c81400c526c56f1238c51ce9bf4a08d646de95bf4b3158be3a269"),
        ("data","bootstrap-app-splices.json",11172,"2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437")):
        row=app[key]
        need(row==dict(path=str(c.root/"tests/source087-qualification"/name),bytes=size,sha256=digest),
             "fixed complete087 qualification source")
        c.file(row,"source")
    app_data=json.loads(c.file(app["data"],"source"))
    app_rows=[row for row in app_data["files"] if row["path"]=="src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"]
    need(len(app_rows)==1 and app_rows[0]["after"]==dict(bytes=service_ref["bytes"],sha256=service_ref["sha256"]),
         "one complete current Service source group")
    app_row=app_rows[0];qualified=service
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
    need(qualified==service,"complete current Service roundtrip")
    for key,name,digest in (
        ("qualifier","predecessor.py","5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f"),
        ("qualifier_data","source-splices.json","b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60")):
        ref=proof[key];need(ref["path"]==str(c.root/"tests/source086-observation-qualification"/name)
                           and ref["sha256"]==digest,"exact finite complete inverse qualifier")
        c.file(ref,"source")
    changes=json.loads(c.file(_ref(c.root/"tests/native-ctrip-post-effect-read/source-splices.json"),"source"))
    need(len(changes)==11,"only eleven reviewed Ctrip source changes")
    compiled_host=c.file(known[str(original_host)],"output").decode();counter=compiled_host
    for change in reversed(changes):
        need(service.count(change["after"])==1 and counter.count(change["after"])==1,
             "one complete actual current Ctrip source member")
        counter=counter.replace(change["after"],change["before"],1)
    cfref=next(x for x in r["counterfactual_inputs"]if x["path"]==str(cf_host))
    need(counter.encode()==c.file(cfref,"output"),"counterfactual reverses exactly eleven Ctrip changes")
    return c.summary(p,raw,new_cases=36,new_assertions=527,original_cases=68,
                     original_assertions=1323,counterfactual_cases=1,counterfactual_assertions=10,
                     real_commands=5,action_replayed=False,deadline_extended=False)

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
        prefix=list(map(str,[J/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all",
                             "-Werror","-cp",jar,"-d",C]))
        need(subset[0]["argv"]==prefix+compile_paths,"complete actual current parent compiler inputs")
        c.rows(parent["compiled_sources"])
        for name in ("SeedActualReplay.java","InitialSeedHostTest.java"):c.file(_ref(test/name),"source")
        cp=str(C)+os.pathsep+str(jar)
        need(subset[1]["argv"]==list(map(str,[J/"bin/java","-cp",cp,
             "org.trillionnium.hepta.local.SeedActualReplay",pair,D/"ACTUAL-PAIR.json"]))
             and subset[2]["argv"]==list(map(str,[J/"bin/java","-Dhepta.seed.actual="+str(pair),"-cp",cp,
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
