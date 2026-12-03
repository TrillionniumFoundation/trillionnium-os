"""Verify actual 083 host gate products and the complete ordered 168+4 run.
These receipts never establish Android execution, NPU speed or phone business success.
"""
import hashlib,json,sys
from pathlib import Path
from host_gate082 import need
import host_external_inputs as _host_inputs

BASE=Path("/home/alex/hepta-razr-phone082-root31de-20261128-model-r3")
BASE_SOURCE=BASE/"repo"
BASE_CHECKS=BASE/"canonical-run-r1/checks"
BASE_HEAD="53dec89d937022fd69daccdba6186807a47fd2d4"
ACTUAL_XIAOMI=Path("/home/alex/hepta-razr-ordinary078-20261128-model-r1/ordinary78-base-r1/live-sessions-reuse-r1/xiaomi-price-r1/collection-1795854673996819868/task/e7bdd58323f2406a8fe936bda1e5bf4d-native-ax.json")
ACTUAL_XIAOMI_SHA="c93acaaecf09c8b5e2c6dacdaff6db5b7ba0f4249699acafe5bb0f4c905177ce"
BASE_NOTES_SHA={
 "LocalTaskController.java":"93fb4a876910a52f0afbd64142a07020b51500f9bf5bf1c1220be64dacc73705",
 "VisualPromptProjection.java":"60a8f5c94205d3b1d60d95981f3f45ad5785e274c28994d72125c49426d4e115"}
PARENT_GATE_NAMES=["mobi047-native-packaging","mobi047-control-lifecycle","vlm-opencl-lifecycle","vlm-stage-clock","mobi047-linked-backends","mobi047-startup-terminal","mobi047-wide-prefill","mobi047-control-pipe","notes-physical-concurrency","xiaomi-vl-automatic","native-calendar-compact","private-write-timing","managed-profile-notes","managed-notes-owner","profile-cleanup-sampling","java-compile","ActionFreshnessHostTest","AppCatalogueHostTest","BudgetHostTest","CompactEvidenceHostTest","CompactSequenceHostTest","CompactTaskHistoryHostTest","DiagnosticStartupGateHostTest","DispatchedActionSequenceHostTest","Gemma4ProfileHostTest","GenieX012ProfileHostTest","ImeObservationHostTest","LastModelDecisionProjectionHostTest","Lfm25MoeProfileHostTest","Lfm3ExactTokenHostTest","LocalPolicyHostTest","MemoryAvailabilityHostTest","Mobi047ContractHostTest","MobiMindContractHostTest","MobiMindSessionContractHostTest","MobileAgentProfilesHostTest","ModelProfileHostTest","Nanbeige42ProfileHostTest","ObservationStabilityHostTest","ObservedAppLabelsHostTest","ObservedChildTextHostTest","ObservedScrollActionsHostTest","ObservedTargetLabelsHostTest","ObservedTextProjectionHostTest","ObservedTransitionProjectionHostTest","ObservedWindowMetadataHostTest","PersistentActionPolicyHostTest","PromptActionDomainHostTest","PromptCapabilityProjectionHostTest","Qwen35ProfileHostTest","ReadableActionHistoryHostTest","RecentActionProjectionHostTest","RecoveryAcknowledgementHostTest","RecoveryDispatchHostTest","RecoverySlotHandoffHostTest","RepeatActionGuardHostTest","RepeatClickProjectionHostTest","SameStateNoEffectGuardHostTest","ScrollGrammarHostTest","SessionRecoveryHostTest","TaskAuthorizationDomainHostTest","UiVenusContractHostTest","UiVenusInputContractHostTest","UiVenusProcessContractHostTest","UiVenusRequestContractHostTest","UiVenusSessionContractHostTest","WarmProcessSessionHostTest","ActionDecisionHostTest","DecisionGrammarHostTest","grammar-recognition","app-label-grammar-recognition","scroll-grammar-recognition","completion-protocol","same-state-no-effect-grammar","background-client","background-launch-isolation","qualification-scope","observation-pipeline","owner-authorization","owner-grammar","ime-submit","fixed-intent-tools","fixed-intent-integration","background-permission","background-permission-session","runtime-config-ui","local-model-settings","local-model-settings-visual","background-broker","public-screen-lease","main-ui-permission","python-tools","mobimind-private-staging","ui-venus-q4_0-provenance","lfm25_profile_contract-compile","lfm25_profile_contract","mobile_agent_profiles_contract-compile","mobile_agent_profiles_contract","model_profile_contract-compile","model_profile_contract","nanbeige42_profile_contract-compile","nanbeige42_profile_contract","parent_death_contract-compile","parent_death_contract","phase_timing_contract-compile","phase_timing_contract","prompt_budget_contract-compile","prompt_budget_contract","publish_contract-compile","publish_contract","qwen35_profile_contract-compile","qwen35_profile_contract","sha256_probe-compile","sha256_probe","sha256-hashlib-differential","native-adapter-syntax","private-prompt-evidence","task-worker-native-lifecycle","sdk-generate-exception-boundary","profile-sampler","notes-completion-evidence","task-completion","calculator-completion-pure","observation-collection","notes-owner-intent","notes-task-info-reader","personal-notes-absence","native-auto-target","ui-memory-feedback","native-xiaomi-budget-preview","native-search-login-handoff","native-search-producer","native-search-post-d-getter","profile-recovery-census","foreground-concurrency","ctrip-form-observation","native-search-final-target-census","ctrip-home-observation","xiaomi-home-observation","native-form-history-actions","ctrip-startup-promotion","ctrip-login-return-calendar-minimum","native-calendar-projection","ctrip-sibling-calendar","public-profile-terminal-bridge","owned-worker-cancellation","background-owned-task-policy","sdk-exception-failure-audit","owned-generation-cleanup","profile-permission-transient","profile-permission-initialization","profile-permission-ui","visual-prompt-projection","vlm-result-contract","vlm-template-render","vlm-runtime-pin-hardlinks","vlm-adapter-lifecycle","mobi047-adapter-lifecycle","mobi047-installed-assets","native-ctrip-form-history-evidence","mobi047-bundle-import","native-xiaomi-detail-scroll","native-calendar-source-admission","xiaomi-home-ordinary-read","mobi047-task-deadline","notes-fixed-intent-fresh","native-calendar-crop-candidates","native-xiaomi-initial-census-diagnostics"]
NEW_GATE_NAMES=["native-xiaomi-preview-navigation","native-calendar-final-input","xiaomi-home-initial-sampling","mobi-notes-prompt"]

def require_check_order(rows):
    expected=PARENT_GATE_NAMES+NEW_GATE_NAMES
    need(len(rows)==172 and [r.get("name") for r in rows]==expected
         and len(set(expected))==172
         and all(type(r.get("exit_code")) is int and r["exit_code"]==0 for r in rows),
         "the original ordered168 and all four current083 gates must actually return0")

def _digest(data):return hashlib.sha256(data).hexdigest()
def _load(path):
    raw=path.read_bytes();return raw,json.loads(raw)

class _Scope:
    def __init__(self,root,out,java_home,json_jar,source_inputs):
        self.root=root;self.out=out
        self.outer={r["path"]:r["sha256"] for r in source_inputs}
        need(len(self.outer)==len(source_inputs),"duplicate canonical source input")
        # The grid compiler records the actual interpreter alongside Java/JSON.
        # Admit only this process interpreter; each recorded full hash is checked below.
        self.tools={java_home/"bin/java",java_home/"bin/javac",java_home/"lib/modules",java_home/"lib/ct.sym",json_jar,
                    Path(sys.executable).resolve()}
        self.checked={}
    def file(self,row,where="either",historical=False,require_outer=True):
        need(isinstance(row,dict) and isinstance(row.get("path"),str),"typed file reference required")
        logical_row=_host_inputs.logical_ref(row);p=Path(logical_row["path"])
        physical=_host_inputs.physical(p,logical_row)
        need(physical.is_absolute() and physical.resolve()==physical and not physical.is_symlink(),"unaliased gate file required")
        source=self.root in p.parents;output=self.out in p.parents
        old=historical and (BASE_SOURCE in p.parents or BASE_CHECKS in p.parents)
        actual=historical and p==ACTUAL_XIAOMI and row.get("sha256")==ACTUAL_XIAOMI_SHA
        # This exact registration is already consumed by logical_ref's
        # closed fourteen-file relocation loader above. It is a single extra
        # metadata file, never permission to read its parent directory.
        e42_registration = logical_row == {
            "path": "/home/qq/hepta-razr-root1876-20261129/parallel-0c4985-historical-e42-coherent14-r1/REGISTRATION.json",
            "bytes": 11182,
            "sha256": "f7d70bb0248c2eaba94fe2ee8830b052e80492396aaf101425ef4bc026a4c746",
        }
        allowed=source if where=="source" else output if where=="output" else source or output or p in self.tools or old or actual or e42_registration
        need(allowed,"gate reference escaped its explicit source/output/history: "+str(p))
        data=physical.read_bytes()
        need(type(row.get("bytes")) is int and len(data)==row["bytes"] and _digest(data)==row.get("sha256"),
             "gate bytes changed: "+str(p))
        if source and require_outer:
            need(self.outer.get(str(p.relative_to(self.root)))==row["sha256"],
                 "executed gate source absent from canonical input map: "+str(p))
        self.checked[str(p)]=row["sha256"]
        return data
    def rows(self,rows,where="either",historical=False,require_outer=True):
        need(isinstance(rows,list) and rows,"nonempty complete input list required")
        for row in rows:self.file(row,where,historical,require_outer)
    def stages(self,rows,names,key="exit_code"):
        need([r.get("name") for r in rows]==names and all(type(r.get(key)) is int and r[key]==0 for r in rows),
             "actual ordered compiler/execution stages differ")
        for row in rows:
            for stream in ("stdout","stderr"):self.file(row[stream],"output")
    def summary(self,path,raw,**counts):
        return dict(path=str(path.relative_to(self.out)),bytes=len(raw),sha256=_digest(raw),
                    verified_file_count=len(self.checked),phone_operations=0,business_verified=False,**counts)

def _shopping085_case_source(root,c):
    # The reviewed ordinary-owner case changes one outcome while preserving all
    # other current test bytes; predecessor bytes establish provenance only.
    path=root/"tests/native-xiaomi-preview-navigation/PreviewNavigationHostTest.java"
    raw=path.read_bytes()
    row={"path":str(path),"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}
    c.file(row,"source")
    need((len(raw),row["sha256"])==(23346,"56bf7140d8b0135c159c2a471186fd7d855ed377cf66e4c09c3bd746b6aa53d3"),
         "exact current085 navigation case source required")
    before="        one(\"ordinary_owner_cannot_get_new_fixture_route\",()->{\n            try(H h=new H(\"在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。\")){\n                h.route();Pixels p=new Pixels(h);visible(p);refuses(()->h.observe(p));ok(h.task.domain().preview==null,\"exact fixture literal remains required\");\n            }\n        });\n".encode()
    after="        one(\"ordinary_owner_navigation_does_not_gain_manual_or_checkout_authority\",()->{\n            try(H h=new H(\"在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。\")){\n                afterOriginal(h,2850);\n                ok(h.task.domain().preview!=null&&h.task.domain().preview.scroll(),\"complete ordinary owner receives the same observed continuation\");\n                ok(!h.task.manualFixtureDetailReady(h.frame.observationId)&&NativeOrderPreviewManual.recognize(h.task.goal)==null,\"ordinary owner never becomes a manual Request\");\n                ok(!h.task.domain().resultReady,\"navigation is not checkout or business success\");\n                refuses(()->h.task.domain().requireCurrent(h.decision(\"done\",null,null,\"success\")));\n            }\n        });\n".encode()
    need(raw.count(after)==1 and raw.count(before)==0,"ordinary navigation exact case splice differs")
    prior=raw.replace(after,before,1)
    need((len(prior),hashlib.sha256(prior).hexdigest())==(22913,"712a12cb7bcf12a7e7788fe3d24d937409ef0f135f852291a25467f97f73dd67")
         and prior.count(before)==1 and prior.replace(before,after,1)==raw,
         "complete actual084 navigation case predecessor and roundtrip required")
    return {"current_test":row,"predecessor":{"bytes":len(prior),"sha256":hashlib.sha256(prior).hexdigest()},
            "whole_inverse":True,"roundtrip":True,"predecessor_executed":False,
            "original_case_count":25,"original_assertions":115,"current_case_count":25,"current_assertions":117}


def shopping(root,out,java_home,json_jar,source_inputs):
    path=out/"native-xiaomi-preview-navigation/RESULT.json";raw,v=_load(path)
    c=_Scope(root,out,java_home,json_jar,source_inputs)
    source085_case=_shopping085_case_source(root,c)
    need(v.get("schema")=="hepta.xiaomi-preview-model-navigation.host.v1" and v.get("all_pass") is True
         and v.get("phone_operations")==0 and v.get("model_inference") is False and v.get("business_verified") is False
         and v.get("source_unchanged") is True and v.get("inputs_before")==v.get("inputs_after")
         and v.get("case_count")==25 and v.get("assertions")==117
         and v.get("controller_and_service_android_compiled") is False,"current model selector host gate differs")
    c.stages(v["commands"],["compile","cases","original-fixture-compile","original-cases"])
    c.rows(v["inputs_before"],historical=True);c.rows(v["classes"],"output");c.rows(v["original_fixture_classes"],"output")
    need(Path(v["actual_base_gate"]["path"])==BASE_CHECKS/"native-xiaomi-detail-scroll/RESULT.json"
         and v["actual_base_gate"]["sha256"]=="ef1ea2fb0a9a8429979faeddd09c1b33126fd54d339b71546b1608e987408e74",
         "actual frozen082 detail gate required")
    old=json.loads(c.file(v["actual_base_gate"],historical=True))
    need(old.get("all_pass") is True,"frozen baseline failed")
    needed=["NativeAppSession","NativeAppDomain","NativeActionSnapshotCheck","NativeXiaomiPreviewNavigation","NativeOrderPreviewManualFiles"]
    need(v.get("actual_full_pure_production_compiled")==needed,"full current pure selector producers missing")
    argv=v["commands"][0]["argv"]
    for name in needed:need(str(root/"src/org/trillionnium/hepta/local"/(name+".java")) in argv,"current whole producer not compiled")
    case=json.loads(c.file(v["case_result"],"output"))
    need(case.get("all_pass") is True and case.get("case_count")==25 and case.get("assertions")==117
         and case.get("cases")==v.get("cases") and len(v["cases"])==25
         and all(r.get("passed") is True for r in v["cases"]),"actual selector case closure differs")
    original=v["original_regression"];prior=json.loads(c.file(original["result"],"output"))
    need(original.get("cases")==34 and original.get("assertions")==2227
         and all(original.get(k) is True for k in ("same_case_names","same_assertions","original_profile_fixture_unchanged","current_production_executed"))
         and prior.get("all_pass") is True and prior.get("cases")==34 and prior.get("assertions")==2227,
         "original detail cases against current producers differ")
    fixture=v["independent_selection_fixture"];c.file(fixture["parent"],"source");c.file(fixture["generated"],"output")
    need(fixture.get("whole_inverse") is True and fixture.get("android_broker_transport_synthetic") is True
         and fixture.get("public_framework_execution") is False,"explicit host profile fixture boundary")
    return c.summary(path,raw,new_cases=25,new_assertions=117,original_cases=34,original_assertions=2227,
                     source085_case_qualification=source085_case)

def calendar(root,out,java_home,json_jar,source_inputs):
    path=out/"native-calendar-final-input/RESULT.json";raw,v=_load(path)
    c=_Scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.calendar083.final-input-canonical.v1" and v.get("all_pass") is True
         and v.get("phone_operations")==0 and v.get("model_executions")==0
         and v.get("synthetic_lifecycle_authority") is True and v.get("synthetic_model_transcription") is True
         and v.get("device_date_selection_verified") is False
         and v.get("case_count")==58 and v.get("grid_cases")==39 and v.get("action_cases")==18 and v.get("counterfactual_cases")==1
         and v.get("source_inputs_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("source_inputs_before")==v.get("source_inputs_after") and v.get("tools_before")==v.get("tools_after"),
         "current calendar combined host gate differs")
    c.rows(v["source_inputs_before"],"source");c.rows(v["tools_before"]);c.stages(v["commands"],["visible-grid","final-action"],"returncode")
    children=[]
    for stage,directory in zip(v["commands"],["visible-grid","final-action"]):
        need(Path(stage["result"]["path"])==path.parent/directory/"RESULT.json","exact current child result membership")
        children.append(json.loads(c.file(stage["result"],"output")))
    grid,action=children
    need(grid.get("schema")=="hepta.calendar083.visible-grid-gate.v1" and grid.get("all_pass") is True
         and grid.get("case_count")==39 and len(grid.get("cases",[]))==39
         and all(r.get("passed") is True for r in grid["cases"]) and grid.get("phone_operations")==0
         and grid.get("model_executions")==0 and grid.get("date_selection_verified") is False
         and grid.get("business_verified") is False and grid.get("actual_pixel_capture") is True
         and grid.get("synthetic_model_transcription") is True and grid.get("synthetic_lifecycle_authority") is True
         and grid.get("inputs_unchanged") is True and grid.get("tools_unchanged") is True
         and grid.get("inputs_before")==grid.get("inputs_after") and grid.get("tools_before")==grid.get("tools_after"),
         "actual current grid cases differ")
    c.stages(grid["stages"],["compile","production"]);c.rows(grid["inputs_before"],historical=True)
    c.rows(grid["tools_before"]);c.rows(grid["class_files"],"output")
    c.file(grid["base_gate"],historical=True);c.file(grid["producer"],"output")
    need(action.get("schema")=="hepta.calendar083.final-input-production-gate.v1" and action.get("all_pass") is True
         and action.get("phone_operations")==0 and action.get("model_executions")==0
         and action.get("synthetic_pixel_capture") is True and action.get("synthetic_lifecycle_authority") is True
         and action.get("synthetic_clock_costs_not_device_performance") is True
         and action.get("source_inputs_unchanged") is True and action.get("tools_unchanged") is True
         and action.get("source_inputs_before")==action.get("source_inputs_after") and action.get("tools_before")==action.get("tools_after"),
         "actual current private final-input cases differ")
    c.stages(action["stages"],["compile","current","baseline-compile","baseline"])
    c.rows(action["source_inputs_before"],historical=True);c.rows(action["tools_before"])
    current=action["current_cases"];prior=action["baseline_cases"]
    for cases,count,assertions in ((current,18,219),(prior,1,12)):
        need(cases.get("all_pass") is True and cases.get("cases")==count and cases.get("assertions")==assertions
             and cases.get("phone_operations")==0 and cases.get("model_executions")==0
             and cases.get("actual_phone_calendar_success") is False
             and cases.get("actual_private_session_action_slot_final_send_methods") is True,
             "final-input current/counterfactual exact cases differ")
    return c.summary(path,raw,grid_cases=39,action_cases=18,action_assertions=219,counterfactual_cases=1,
                     fresh_capture_ms=2000,original_action_ms=8000,device_date_selection_verified=False)

def initial_home(root,out,java_home,json_jar,source_inputs):
    path=out/"xiaomi-home-initial-sampling/RESULT.json";raw,v=_load(path)
    c=_Scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.xiaomi-home-initial-sampling.host.v1" and v.get("all_pass") is True
         and v.get("case_count")==66 and v.get("assertions")==870 and v.get("phone_operations")==0
         and v.get("android_execution") is False and v.get("model_executed") is False
         and v.get("business_completion_verified") is False and v.get("actual_phone_request_remains_failed") is True
         and v.get("actual_C_available") is False and v.get("inputs_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("input_before")==v.get("input_after") and v.get("tools_before")==v.get("tools_after"),
         "current initial HOME sampling host gate differs")
    # The child additionally hashes unused historical files in src/tests. Every
    # executed compiler/helper/current-production input is also in the outer map.
    c.rows(v["input_before"],"source",require_outer=False)
    c.rows(v["compiled_sources"]);c.rows(v["tools_before"])
    c.stages(v["stages"],["compile","actual-pair","sampling-cases","baseline-compile","baseline-original-refusal","original-initial-cases"])
    cases=[]
    for key,count in (("actual_pair",1),("sampling_cases",38),("baseline_cases",1),("initial_cases",26)):
        item=json.loads(c.file(v[key],"output"));cases.append(item)
        need(item.get("all_pass") is True and item.get("cases")==count,"actual initial sampling case accounting")
    need(sum(x["assertions"] for x in cases)==870,"initial sampling actual assertion accounting")
    e=json.loads(c.file(v["extraction"],"output"))
    actual=e["actual_service"];c.file(actual,"source")
    need(Path(actual["path"])==root/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
         and e.get("actual_service_sha256")==actual["sha256"] and e.get("complete_sampling_inverse") is True
         and e.get("compiled_pure_sources_from_current_source") is True
         and e.get("post_persistence_C_is_explicit_host_input") is True
         and isinstance(e.get("sampling_current_complete_members"),list) and len(e["sampling_current_complete_members"])>=20,
         "complete current initial HOME producer extraction required")
    c.file(e["sampling_splices"],"source");c.file(e["compiled_fixture"],"output")
    return c.summary(path,raw,cases=66,assertions=870,actual_phone_request_remains_failed=True)

def notes_prompt(root,out,java_home,json_jar,source_inputs):
    path=out/"mobi-notes-prompt/RESULT.json";raw,v=_load(path)
    c=_Scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.mobi-notes-prompt-projection-host.v1" and v.get("passed") is True
         and v.get("phone_operations")==0 and v.get("model_inference") is False and v.get("android_runtime") is False
         and v.get("latency_measured") is False and v.get("exact_token_count_measured") is False
         and v.get("inputs_unchanged") is True,"current Mobi Notes prompt gate differs")
    historical_tree=v.get("historical_tree")
    if historical_tree is None:
        c.stages(v["steps"],["baseline-head","export-compile","baseline-compile","candidate-exports","baseline-exports"])
    else:
        # The archived producer verifies every original082 source byte and
        # explicitly does not claim a live Git checkout or a baseline-head process.
        actual_tree=_host_inputs.verify_historical_tree(BASE_SOURCE,BASE_HEAD)
        need(type(historical_tree) is dict and historical_tree==actual_tree
             and actual_tree["source_head"]==BASE_HEAD
             and actual_tree["all_full_bytes_equal"] is True
             and actual_tree["live_git_checkout_claimed"] is False
             and actual_tree["historical_only"] is True,
             "exact complete archived082 tree independently reverified")
        c.stages(v["steps"],["export-compile","baseline-compile","candidate-exports","baseline-exports"])
    need(isinstance(v["inputs"],dict) and len(v["inputs"])>=4,"current Notes source inputs")
    c.rows(list(v["inputs"].values()),"source")
    need(len(v["baseline"])==2,"exact original controller/projection baseline")
    for row in v["baseline"]:
        p=Path(_host_inputs.logical_ref(row)["path"]);need(p==BASE_SOURCE/"src/org/trillionnium/hepta/local"/p.name
             and row["sha256"]==BASE_NOTES_SHA.get(p.name),"original complete082 controller/projection hash")
        c.file(row,historical=True)
    if historical_tree is None:
        head=v["steps"][0]
        need(c.file(head["stdout"],"output").decode().strip()==BASE_HEAD,"actual fixed baseline HEAD")
    fixture=v["compiled_fixture"]
    need(fixture.get("source_root")==str(root) and fixture.get("classes")==str(out/"task-completion/classes")
         and Path(fixture["receipt"]["path"])==out/"task-completion/RESULT.json"
         and all(fixture.get(k) is True for k in ("all_recorded_sources_rehashed","non_overridden_current_production_exact",
                    "reused_host_io_only","current_controller_and_projection_recompiled_whole","classes_unchanged")),
         "Notes gate must reuse this current canonical completion compile, never an old class tree")
    completion=json.loads(c.file(fixture["receipt"],"output"))
    need(completion.get("schema")=="hepta.task-completion-host.v1" and completion.get("passed") is True
         and all(row.get("exit_code")==0 for row in completion.get("stages",[])),"actual current completion fixture failed")
    class_root=out/"task-completion/classes";class_rows={}
    for p in sorted(class_root.rglob("*.class")):
        need(p.resolve()==p and not p.is_symlink(),"unaliased completion class")
        class_rows[str(p.relative_to(class_root))]=_digest(p.read_bytes())
    need(len(class_rows)==fixture["class_count"] and len(class_rows)>100
         and _digest(json.dumps(class_rows,sort_keys=True).encode())==fixture["class_inventory_sha256"],
         "complete reused current fixture class inventory changed")
    argv=v["steps"][1 if historical_tree is None else 0]["argv"]
    for name in ("LocalTaskController.java","VisualPromptProjection.java"):
        need(str(root/"src/org/trillionnium/hepta/local"/name) in argv,"actual full current Notes producer not compiled")
    c.file(v["recorded_fixture"],"source")
    need([row.get("mode") for row in v["mobi_notes"]]==["mobi-notes-1","mobi-notes-9","mobi-notes-20"],
         "complete distinct Notes phases")
    for row in v["mobi_notes"]:
        need(all(row.get(k) is True for k in ("complete_original_data_retained","exact_allowed_path_deletions_only","full_screen_history_owner_preserved")),
             "Mobi Notes full observations/authority changed")
        for key in ("before","after","system","grammar"):c.file(row[key],"output")
        need(row["byte_savings"]==row["before"]["bytes"]-row["after"]["bytes"] and row["byte_savings"]>0,"actual metadata byte reduction")
    need([row.get("mode") for row in v["unchanged"]]==["lfm-notes","mobi-ordinary","lfm-ordinary","visual-ordinary"],
         "unaffected Notes/ordinary/visual modes absent")
    for row,count in zip(v["unchanged"],[5,5,5,7]):
        need(len(row["files"])==count,"unchanged full artifact set")
        c.rows(row["files"],"output")
    return c.summary(path,raw,notes_phases=3,unchanged_modes=4,unchanged_files=22,
                     exact_token_count_measured=False,latency_measured=False,
                     baseline_source_verification="live_git" if historical_tree is None else "complete_archived_tree",
                     archived_baseline_tree=historical_tree)


# The same38 crop cases now execute the actual083 transcription contract.
# The historical082 validator remains unchanged in host_gate082.py.
def _current114_crop_cases(root,checked,value,producer):
    """Exact current full-cell pixel contract; no report or proposal rewriting."""
    need(producer.get("all_historical_projection_fields_verified") is True
         and producer.get("current_uniform_cells_independently_verified") is True,
         "actual independently scanned whole-cell policy and original projection preserved")
    projection=producer.get("projection",{})
    need(projection.get("uniform_empty_cell_policy")=="all_ARGB_pixels_full_row_height_outward_rounded_column_cover"
         and projection.get("uniform_empty_cells_identify_dates") is False
         and type(projection.get("uniform_empty_cells"))is list,
         "complete current pixel policy never identifies dates")
    rows=producer.get("candidate_proposals")
    need(type(rows)is list and len(rows)==14
         and [row.get("index") for row in rows]==list(range(14)),
         "all fourteen original proposals remain in observed order")
    empty=projection["uniform_empty_cells"]
    need(all(type(row)is dict and type(row.get("slot_index"))is int for row in empty)
         and len({row["slot_index"] for row in empty})==len(empty)
         and {row["slot_index"] for row in empty}<=set(range(14)),
         "exact unique full-cell pixel evidence for the original fourteen slots")
    blank={row["slot_index"] for row in empty}
    names=["actual_complete_29_nodes_28_retained_and_original_png_crop_replayed",
        "actual081_admission_1802ms_preserved","actual_old_rectangle_refused_by_current_transcription_contract",
        "model_prompt_hides_screen_coordinates","private_source_transform_retained",
        "actual_controller_system_reads_all_observed_slots_without_target_hint",
        "original081_grammar_accepts_actual_bad_rectangle","new_grammar_refuses_actual_bad_rectangle",
        "all_observed_rows_have_all_seven_columns","complete_historical_projection_and_current_full_pixel_policy"]
    for row in rows:
        index=row["index"];is_blank=index in blank
        need(type(row.get("uniform_empty_cell"))is bool and row["uniform_empty_cell"]is is_blank
             and row.get("legacy_rejected")is True and row.get("parser_accepted")is (not is_blank),
             "each actual proposal joins independent full-cell evidence and parser outcome")
        if is_blank:
            need(row.get("intent")is None
                 and row.get("parser_refusal")=="uniform whole-cell pixels require empty transcription",
                 "proved blank nonzero proposal yields no intent")
        else:
            need(type(row.get("intent"))is dict and row.get("parser_refusal")is None,
                 "nonblank actual transcription retains its original intent")
        kind="proved_blank_nonzero_refused" if is_blank else "nonblank_transcription_accepted"
        names += ["synthetic_slot_%02d_%s_old_rectangle_rejected"%(index,kind),
                  "synthetic_slot_%02d_parser_respects_independent_full_cell_pixels"%index]
    names += ["reject_"+name for name in ("whole_crop","whole_week","cross_column","cross_week",
        "source_offset","empty_rectangle","negative_coordinate","out_of_crop","not_a_whole_candidate",
        "wrong_date","wrong_observation","wrong_goal","wrong_png","numeric_string")]
    names += ["no_automatic_failed_proposal_reuse"]
    need(len(names)==53 and len(set(names))==53
         and [row.get("name") for row in value["cases"]]==names,
         "complete ordered current53 cases including all original proposals and negative shapes")


def calendar_crop_current(root,out,java_home,json_jar,source_inputs):
    gate=out/"native-calendar-crop-candidates";path=gate/"RESULT.json";raw=path.read_bytes();v=json.loads(raw)
    checked=_Scope(root,out,java_home,json_jar,source_inputs).file
    fixture=root/"tests/native-calendar-crop-candidates/CalendarCropCandidatesHost.java"
    fixture_raw=checked({"path":str(fixture),"bytes":fixture.stat().st_size,
                         "sha256":_digest(fixture.read_bytes())},"source")
    current114=(len(fixture_raw),_digest(fixture_raw))==(32908,"6352605008f95306b3307a8ec40b605ed4764588f6d51714fe06afea4c091940")
    expected_cases,expected_checks=(53,1929) if current114 else (38,1866)
    if current114:
        # The exact115 lossless projection removed one duplicate source read.
        # Original Java assertions are unchanged; a separately executed label
        # trace proves only one repeated CurrentFrame callback disappeared.
        pair={
            'NativeCalendarDateEnvelope.java':((18385,'58c07f6880c9f76b04b58c7a3eeab0d4dbac2419064db7eb2b3e8e1f1df2f7a3'),(18116,'bec5a42bf27c2e17ce713052154dab67ebdfe20f2dd38a6092458cafa58da866')),
            'NativeCalendarDateProjection.java':((25053,'bb76f26cb33142dd480227d3edb9dd078e529bead47f24cb9b147b39dd3f420a'),(24700,'c6b1e9ebe073aac08ce62c3a14633136e2c41bc8227fbb346d69c4cf07aee3ed'))}
        actual={}
        for name in pair:
            path=root/'src/org/trillionnium/hepta/local'/name
            raw_source=path.read_bytes();checked({'path':str(path),'bytes':len(raw_source),'sha256':_digest(raw_source)},'source')
            actual[name]=(len(raw_source),_digest(raw_source))
        if all(actual[name]==pair[name][0] for name in pair):
            import runpy
            helper=root/'tools/current114_provenance.py'
            checked({'path':str(helper),'bytes':135778,'sha256':'0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065'},'source')
            qualifier=runpy.run_path(str(helper))
            for name in pair:
                relative='src/org/trillionnium/hepta/local/'+name
                previous,proof=qualifier['current115_predecessor']((root/relative).read_bytes(),relative)
                need((len(previous),_digest(previous))==pair[name][1] and proof['whole_inverse_verified'] is True
                     and proof['whole_roundtrip_verified'] is True,'exact whole115 lossless projection inverse')
                for row in proof['proof_inputs']:checked(row,'source')
            expected_checks=1928
        else:
            need(all(actual[name]==pair[name][1] for name in pair),'only the complete114 or exact lossless115 production pair')
    if current114:
        runner=root/"tests/native-calendar-crop-candidates/run_host.py"
        runner_ref={"path":str(runner),"bytes":11775,"sha256":"c35ce305d2f0e27ee59f75d4c5eeae383719370a351632e77df484d84922ab06"}
        checked(runner_ref,"source")
    need(v.get("schema")=="hepta.calendar-crop-candidates.focus.v2" and v.get("all_pass") is True
         and v.get("phone_operations")==0 and v.get("model_executions")==0
         and v.get("date_selection_verified") is False and v.get("business_verified") is False
         and v.get("actual_android_platform_tested") is False and v.get("synthetic_pixel_capture") is False
         and v.get("synthetic_model_proposals") is True and v.get("synthetic_lifecycle_authority") is True
         and v.get("source_root")==str(root) and v.get("base_source")==str(root)
         and v.get("source_inputs_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("source_inputs_before")==v.get("source_inputs_after") and v.get("tools_before")==v.get("tools_after")
         and v.get("case_count")==expected_cases and v.get("checks")==expected_checks and len(v.get("cases",[]))==expected_cases
         and all(r.get("passed") is True for r in v["cases"])
         and [s.get("stage") for s in v.get("stages",[])]==["compile_current_production","actual_full_census_pixel_producer"]
         and all(s.get("exit_code")==0 for s in v["stages"]),"current calendar crop candidate gate differs")
    need(Path(v["base_gate"]["path"])==out/"native-calendar-projection/RESULT.json","same canonical projection gate required")
    base=json.loads(checked(v["base_gate"],"output"))
    need(base.get("all_pass") is True and base.get("source_inputs_unchanged") is True and base.get("tools_unchanged") is True,"actual same-source base projection gate differs")
    need(v.get("source_closure") and v.get("base_class_files") and v.get("class_files"),"calendar source/class closure missing")
    for pair in v["source_closure"]:
        checked(pair["base"],"source");checked(pair["current"],"source")
        need(pair["base"]==pair["current"],"canonical calendar base must be this same source")
    for row in v["source_inputs_before"]:checked(row,"source")
    for row in v["tools_before"]:checked(row)
    for row in v["base_class_files"]+v["class_files"]:checked(row,"output")
    producer=json.loads(checked(v["producer"],"output"))
    need(producer.get("schema")=="hepta.calendar-crop-candidates.host-production.v2"
         and producer.get("checks")==expected_checks and producer.get("actual_source_and_crop_pngs_used") is True
         and producer.get("legacy_all_coordinate_proposals_rejected") is True
         and producer.get("synthetic_visible_day_transcription") is True
         and producer.get("actual_native_model_reexecuted") is False
         and producer.get("grants_dispatch_authority") is False
         and producer.get("actual_source_admission_age_ms")==1802
         and producer.get("original_raw_refusal")=="exact calendar visible-day transcription fields required"
         and producer.get("date_selection_verified") is False and producer.get("synthetic_lifecycle_authority") is True,
         "calendar actual census/crop producer evidence differs")
    if current114:
        need(v["stages"][0]["argv"].count(str(fixture))==1,
             "the complete independently checked pixel fixture was actually compiled exactly once")
        _current114_crop_cases(root,checked,v,producer)
    for stage in v["stages"]:
        for key in ("stdout","stderr"):checked(stage[key],"output")
    return dict(path="native-calendar-crop-candidates/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=expected_cases,assertions=expected_checks,phone_operations=0,model_executed=False,date_selection_verified=False,business_verified=False)
