"""Compile exact production prompt/admission/input-limit decisions with explicit IO fixtures."""
import ast
import hashlib
import importlib.util
import json
from pathlib import Path
import re


def section(text, start, end):
    if text.count(start) != 1 or text.count(end) != 1:
        raise RuntimeError("production admission anchors are not unique")
    first = text.index(start)
    return text[first:text.index(end, first)]



def search_helper_predecessor_085(raw):
    """Full fixed helper inverse only; the actual current helper is imported below."""
    if type(raw) is not bytes or (len(raw),hashlib.sha256(raw).hexdigest())!=(6483, 'd99197edb94b9ba5a55a241583ba6092df3801a9f603a0d70bfc51820239b3a5'):
        raise RuntimeError("Exact current 085 compiler helper required")
    splices=((b"    qualification=complete\n    helper=source/'tests/source083-qualification/predecessor.py'\n", b"    qualification=complete\n    helper085=source/'tests/source085-qualification/predecessor.py'\n    data085=source/'tests/source085-qualification/source-splices.json'\n    if hashlib.sha256(helper085.read_bytes()).hexdigest()!='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b' or hashlib.sha256(data085.read_bytes()).hexdigest()!='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277':\n        raise RuntimeError('Exact reviewed 085 complete Session qualification inputs required')\n    spec085=importlib.util.spec_from_file_location('_source085_session_qualification',helper085)\n    module085=importlib.util.module_from_spec(spec085);spec085.loader.exec_module(module085)\n    qualification,_=module085.predecessor(complete,'NativeAppSession')\n    helper=source/'tests/source083-qualification/predecessor.py'\n"), (b"    qualification,_=module.predecessor(complete,'NativeAppSession')\n", b"    qualification,_=module.predecessor(qualification,'NativeAppSession')\n"))
    previous=raw
    for old,new in reversed(splices):
        if previous.count(new)!=1:raise RuntimeError("Unique complete 085 compiler helper seam required")
        previous=previous.replace(new,old,1)
    if (len(previous),hashlib.sha256(previous).hexdigest())!=(5735,'398f308b80cb5c382fc10e42f691265107c9bedb148337e2215ed3eb89344677'):
        raise RuntimeError("Complete original 083 compiler helper inverse required")
    restored=previous
    for old,new in splices:
        if restored.count(old)!=1:raise RuntimeError("Unique complete 085 compiler helper round trip required")
        restored=restored.replace(old,new,1)
    if restored!=raw:raise RuntimeError("Complete current helper round trip differs")
    return previous

def search_helper_predecessor_083(raw):
    """Qualification copy only; the caller still imports the complete current helper."""
    if type(raw) is not bytes or (len(raw),hashlib.sha256(raw).hexdigest())!=(5735,'398f308b80cb5c382fc10e42f691265107c9bedb148337e2215ed3eb89344677'):
        raise RuntimeError("Exact current 083 compiler helper required")
    splices=((b'import hashlib,json\n', b'import hashlib,json,importlib.util\n'), (b"    qualification=complete\n    if (len(complete),hashlib.sha256(complete).hexdigest())==(203926,'93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6'):\n", b"    qualification=complete\n    helper=source/'tests/source083-qualification/predecessor.py'\n    data=source/'tests/source083-qualification/source-splices.json'\n    if hashlib.sha256(helper.read_bytes()).hexdigest()!='28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d' or hashlib.sha256(data.read_bytes()).hexdigest()!='10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61':\n        raise RuntimeError('Exact reviewed 083 whole Session qualification inputs required')\n    spec=importlib.util.spec_from_file_location('_source083_session_qualification',helper)\n    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)\n    qualification,_=module.predecessor(complete,'NativeAppSession')\n    if (len(qualification),hashlib.sha256(qualification).hexdigest())==(203926,'93416a0689a0087a8c5f172e84e0751c7fe6ed991d040fe4c75c00d0a3478ae6'):\n"))
    previous=raw
    for old,new in reversed(splices):
        if previous.count(new)!=1:raise RuntimeError("Unique complete 083 helper qualification seam required")
        previous=previous.replace(new,old,1)
    if (len(previous),hashlib.sha256(previous).hexdigest())!=(5003,'26869ad8ed557fc9174254c6efe35801572e525a2779c11a8ec47b7a74d7f226'):
        raise RuntimeError("Complete original 082 compiler helper inverse required")
    restored=previous
    for old,new in splices:
        if restored.count(old)!=1:raise RuntimeError("Unique complete 083 helper round-trip seam required")
        restored=restored.replace(old,new,1)
    if restored!=raw:raise RuntimeError("Complete 083 compiler helper round trip differs")
    return previous

def calendar_legacy_types(source, output, files):
    """Private, rejecting compiler shapes for this original non-calendar gate."""
    old=source/"tests/native-app/legacy-boundary/NativeAppSession.java"
    raw=old.read_bytes()
    helper_path=source/"tests/native-app/legacy-boundary/prepare_search_pure.py"
    helper_raw=helper_path.read_bytes()
    spec=importlib.util.spec_from_file_location("actual_detail_scroll_legacy_clock",helper_path)
    helper=importlib.util.module_from_spec(spec);spec.loader.exec_module(helper)
    qualified=helper.detail_scroll_session_predecessor(source,raw)
    if helper_path.read_bytes()!=helper_raw:
        raise RuntimeError("Actual detail-scroll compiler helper changed")
    if files.count(old)!=1 or hashlib.sha256(qualified).hexdigest()!="3fff6e7e892adca8a9e895a852447f55237124e6545c1fb3aa2c9b047a0e3ddd":
        raise RuntimeError("Exact original refusing Session compiler input required")
    inserted=b"""
    static final class CalendarOffer {
        final NativeCalendarDateEnvelope source=null;
        final CalendarGrammar protocol=null;
        private CalendarOffer(){throw unavailable();}
        void claimGrammar(TaskAuthorization.Frame owner)throws Exception{throw unavailable();}
        void close(){throw unavailable();}
    }
    static final class CalendarGrammar {
        final String grammar=null,grammarSha256=null;
        private CalendarGrammar(){throw unavailable();}
    }
"""
    end=raw.rfind(b"\n}")
    if end<0 or raw[end:].strip()!=b"}" or b"class CalendarOffer" in raw:
        raise RuntimeError("Exact original Session class boundary required")
    compiled=raw[:end]+inserted+raw[end:]
    if compiled.replace(inserted,b"",1)!=raw:raise RuntimeError("Session compiler copy is not reversible")
    constant_source=source/"src/org/trillionnium/hepta/local/NativeCalendarDateIntent.java"
    constant_raw=constant_source.read_bytes()
    constants=b'    static final String SCHEMA="hepta.native-calendar-select-date.v3",ACTION="calendar.select_date";'
    if constant_raw.splitlines().count(constants)!=1:raise RuntimeError("Actual calendar schema/action constants changed")
    ports=output/"calendar-legacy-types";ports.mkdir()
    values=[
      ("NativeAppSession.java",compiled),
      ("NativeCalendarDateEnvelope.java",b"""package org.trillionnium.hepta.local;
final class NativeCalendarDateEnvelope {
    final NativeAppEvidence.Frame facts=null;
    private NativeCalendarDateEnvelope(){throw new UnsupportedOperationException("No calendar envelope in original prompt gate");}
}
"""),
      ("NativeCalendarDateIntent.java",b"""package org.trillionnium.hepta.local;
final class NativeCalendarDateIntent {
"""+constants+b"""
    private NativeCalendarDateIntent(){throw new UnsupportedOperationException("No calendar intent in original prompt gate");}
}
""")]
    generated=[]
    for name,value in values:
        p=ports/name
        with p.open("xb") as stream:stream.write(value)
        generated.append(p)
    if any(Path(p).name in ("NativeCalendarDateEnvelope.java","NativeCalendarDateIntent.java") for p in files):
        raise RuntimeError("Calendar compiler shape would duplicate an existing source")
    files=[generated[0] if p==old else p for p in files]+generated[1:]
    def meta(p):
        value=p.read_bytes()
        return {"path":str(p),"bytes":len(value),"sha256":hashlib.sha256(value).hexdigest()}
    return files,{"original_session":meta(old),"constant_source":meta(constant_source),
      "generated":[meta(p) for p in generated],"original_session_inverse_equal":True,
      "private_constructors_and_all_calendar_methods_throw":True,
      "calendar_authority_created":False,"calendar_behavior_executed":False}

def prepare(source, output):
    source, output = Path(source), Path(output)
    output.mkdir(parents=True, exist_ok=True)
    package = source / "src/org/trillionnium/hepta/local"
    controller = (package / "LocalTaskController.java").read_text(encoding="utf-8")
    engine = (package / "LocalModelEngine.java").read_text(encoding="utf-8")
    service = (package / "HeptaAccessibilityService.java").read_text(encoding="utf-8")
    await_start="    private ModelAnswer awaitModel("
    if controller.count(await_start)!=1:raise RuntimeError("one actual model admission method required")
    # Earlier calendar code has its own remaining budget; retain this exact method.
    await_block = section(controller[controller.index(await_start):], await_start, "        long remaining=taskDeadline-SystemClock.elapsedRealtime();")
    await_guard = await_block[await_block.index("{") + 1:]
    # This original fixture accepts only prompt/config, never a typed Offer or
    # grammar. Project only the explicit search branches and keep the ordinary,
    # visual, and form-history guard bytes, including runtime configuration.
    full_await_guard=await_guard
    search_start='        final boolean searchProtocol=grammar!=null&&NativeSearchDecision.SCHEMA.equals(grammar.schema);'
    system_selection='        final String system=searchProtocol?NATIVE_SEARCH_SYSTEM:systemPrompt(runtime,nativeApp,grammar);'
    native_search_selection="            if(searchProtocol){\n                NativeSearchSession search=activeNativeSearch;\n                if(search==null||search.nativeTask!=nativeTask||search.background!=background||taskDeadline!=search.chainDeadlineElapsed)\n                    throw new IllegalStateException(\"搜索模型必须使用同一实际 Session 和首次固定的链期限\");\n                search.requireModelPlanning(grammar,SystemClock.elapsedRealtime());\n            }else nativeTask.requireModelPlanning();\n"
    legacy_native_selection='            nativeTask.requireModelPlanning();\n'
    search_only=section(await_guard,'\n        if(searchProtocol){\n','\n'+system_selection)[1:]+'\n'
    legacy_system_selection='        final String system=systemPrompt(runtime,nativeApp);'
    projections=((search_start+'\n',''),(native_search_selection,legacy_native_selection),
                 (search_only,''),(system_selection,legacy_system_selection))
    for actual,legacy in projections:
        if await_guard.count(actual)!=1:
            raise RuntimeError("one complete actual search-only admission region required")
        await_guard=await_guard.replace(actual,legacy,1)
    restored=await_guard.replace(legacy_system_selection,search_only+system_selection,1)
    restored=restored.replace(legacy_native_selection,native_search_selection,1)
    restored=restored.replace('        if(nativeApp){',search_start+'\n        if(nativeApp){',1)
    if restored!=full_await_guard:
        raise RuntimeError("ordinary admission projection changed bytes outside the search branches")
    limited = section(service, "    static String limited(", "    static String message(")
    parts = {
        "system": section(controller, "    private static final String SYSTEM=", "    public LocalTaskController("),
        "prompt_builder": section(controller, "    private static final class PromptFrame {",
                                  "    private static JSONObject catalogueJson("),
        "completion_observation_bridge": section(controller, "    private static NotesCompletionEvidence.Frame completionFrame(", "    private static NotesCreateWorkflow.Observation workflowObservation("),
        "await_guard": await_guard,
        "text_limit": section(engine, "    private static void validateText(", "    private static void privateDirectory("),
        "label_limit": limited,
    }
    postparse = section(controller, "                        action=ActionDecision.parse(answer.text,frame.grammar.schema);",
                        '                        if("submit".equals(action.action)')
    before_dispatch = section(controller, "                if(repeatGuard.rejects(action,before.state)",
                              '                emit("正在执行第 "+steps+')
    if postparse.count("frame.requireTextOnlyClick(action);") != 1 or before_dispatch.count("frame.requireTextOnlyClick(action);") != 1:
        raise RuntimeError("actual postparse and pre-dispatch click guards must both use the frozen frame domain")
    parts["postparse_click_guard"] = postparse
    parts["predispatch_click_guard"] = before_dispatch
    text_limit = re.findall(r"private static final int TEXT_LIMIT\s*=\s*(\d+);", engine)
    if len(text_limit) != 1:
        raise RuntimeError("one production text byte limit required")
    fixture = """package org.trillionnium.hepta.local;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
public final class PromptAdmissionFixture {
""" + parts["system"] + parts["completion_observation_bridge"] + parts["prompt_builder"] + """
    public static final class Result {
        public final String text;
        public final DecisionGrammar grammar;
        public final ConservativeTokenBudget budget;
        public final java.util.Set<String> ids;
        public final java.util.Set<String> clickIds;
        private final PromptFrame frame;
        public final int nodes,required,visibleText,history;
        public final RecentActionProjection.ReadableEvents events;
        public final JSONObject budgetReceipt,visualPromptEvidence;
        Result(PromptFrame frame)throws Exception{
            if(frame.pageFacts!=null)throw new AssertionError("Original prompt gate has no page-facts Offer");
            this.frame=frame;clickIds=frame.clickNodeIds;
            text=frame.text;grammar=frame.grammar;budget=frame.budget;ids=frame.nodeIds;
            nodes=frame.nodesShown;required=frame.requiredNodes;
            visibleText=frame.visibleTextShown;history=frame.historyShown;
            events=frame.eventHistory;budgetReceipt=frame.budgetJson();
            visualPromptEvidence=frame.visualPromptOriginal==null?null:frame.visualPromptEvidence();
        }
        public void requireTextOnlyClick(ActionDecision action)throws ActionDecision.InvalidActionException{
            frame.requireTextOnlyClick(action);
        }
    }
    public static Result build(String owner,AppCatalogueRanker.Page apps,PhoneObservation observation,
            JSONArray history,LocalRuntimeConfig config)throws Exception{
        return buildWithDecision(owner,apps,observation,history,config,null);
    }
    public static Result buildWithDecision(String owner,AppCatalogueRanker.Page apps,PhoneObservation observation,
            JSONArray history,LocalRuntimeConfig config,LastModelDecisionProjection prior)throws Exception{
        return new Result(prompt(owner,apps,observation,history,null,prior,null,config,
                new RepeatActionGuard(),new SameStateNoEffectGuard(),TaskAuthorization.parse(owner).bind("cccccccccccccccccccccccccccccccc").frame(),null));
    }
    private interface InferenceConfig { LocalRuntimeConfig configuration(); boolean acceptsObservedImage(); }
    public static void awaitAdmission(String prompt,final LocalRuntimeConfig config)throws Exception{
        final NativeAppSession activeNativeTask=null; // Type-only native boundary; every operation throws.
        final boolean nativeApp=false; // This original fixture exercises ordinary/visual admission.
        final PhoneObservation before=null; // No historical native observation can enter this original fixture.
        InferenceConfig inference=new InferenceConfig(){
            public LocalRuntimeConfig configuration(){return config;}
            public boolean acceptsObservedImage(){throw new AssertionError("native form-history image admission is outside this ordinary fixture");}
        };
""" + parts["await_guard"] + """
    }
    public static void inputText(String text,boolean required)throws IOException {validateText(text,required);}
    public static String system(){return SYSTEM;}
    private static final int TEXT_LIMIT=""" + text_limit[0] + ";\n" + parts["text_limit"] + "\n}\n"
    helper = "package org.trillionnium.hepta.local;\nfinal class HeptaAccessibilityService {\n" + limited + "}\n"
    files = []
    for name, value in (("PromptAdmissionFixture.java", fixture), ("HeptaAccessibilityService.java", helper)):
        path = output / name
        path.write_text(value, encoding="utf-8")
        files.append(path)
    tree = ast.parse((source / "tools/run_host_checks.py").read_text(encoding="utf-8"))
    values = [ast.literal_eval(item.value) for item in tree.body if isinstance(item, ast.Assign)
              and any(isinstance(target, ast.Name) and target.id == "PURE_CLASSES" for target in item.targets)]
    if len(values) != 1:
        raise RuntimeError("one production pure-class list required")
    files += [package / (name + ".java") for name in values[0]] + [package / "PhoneObservation.java", package / "VisualPromptProjection.java"]
    files += [source / "tests/native-app/legacy-boundary/NativeAppSession.java"]
    # This original prompt-only fixture supplies neither a page-facts capability
    # nor a typed Offer. Compile the complete actual prompt builder with a private,
    # always-rejecting shape; full observed-facts behavior belongs to its own gate.
    fact_boundary = output / "ObservedPageFacts.java"
    fact_boundary.write_text("""package org.trillionnium.hepta.local;
final class ObservedPageFacts {
    private static UnsupportedOperationException unavailable(){
        return new UnsupportedOperationException("No page-facts authority in the original prompt gate");
    }
    private ObservedPageFacts(){throw unavailable();}
    Offer offer(PhoneObservation observation,java.util.Set<String> ids,TaskAuthorization.Frame owner){throw unavailable();}
    static final class Offer {
        private Offer(){throw unavailable();}
        java.util.Map<String,java.util.Map<String,String>> tuples(){throw unavailable();}
        java.util.Map<String,Object> projection(){throw unavailable();}
    }
}
""")
    if any(Path(p).name=="ObservedPageFacts.java" for p in files):
        raise RuntimeError("Original prompt gate cannot replace or duplicate a page-facts class")
    files.append(fact_boundary)
    files += [source / "tests/native-app/legacy-boundary/NativeSearchSession.java",
              source / "tests/native-app/legacy-boundary/NativeSearchPlanning.java"]
    web_fixture_source=source/"tests/web-flight/legacy-boundary/WebFlightDomain.java"
    web_fixture_raw=web_fixture_source.read_bytes()
    web_fixture_compile=output/"WebTaskDomain.java"
    web_fixture_compile.write_bytes(web_fixture_raw)
    if web_fixture_compile.read_bytes()!=web_fixture_raw or web_fixture_source.read_bytes()!=web_fixture_raw:
        raise RuntimeError("Exact Web type-boundary compiler copy required")
    files += [package / "web/WebFlightGoal.java",package / "web/WebShoppingGoal.java",web_fixture_compile,
              source/"tests/web-flight/legacy-boundary/WebShoppingQuote.java"]
    files += [source/"src/org/trillionnium/hepta/background"/(name+".java") for name in ("FixedIntentTools","FixedIntentTarget","BrokerProtocol","PublicPermissionControllerUi","PublicOwnGroupPolicy","ProfileIdentity","ProfileTarget", 'ProfileNotesTarget',"WindowOwnership")]
    # PURE_CLASSES is only the actual pure Java list. Reuse the exact old-domain
    # boundary which canonical adds separately; no automatic selection exists here.
    auto_helper=source/"tests/native-app/legacy-boundary/prepare_search_pure.py"
    auto_raw=auto_helper.read_bytes()
    auto_historical=search_helper_predecessor_085(auto_raw)
    if (len(auto_historical),hashlib.sha256(auto_historical).hexdigest())==(5735,'398f308b80cb5c382fc10e42f691265107c9bedb148337e2215ed3eb89344677'):
        auto_historical=search_helper_predecessor_083(auto_historical)
    if (len(auto_historical),hashlib.sha256(auto_historical).hexdigest())==(5003,'26869ad8ed557fc9174254c6efe35801572e525a2779c11a8ec47b7a74d7f226'):
        inverse_path=source/"tests/native-calendar-source-admission/LEGACY-SEARCH-HELPER-INVERSE.json"
        inverse_raw=inverse_path.read_bytes()
        if (len(inverse_raw),hashlib.sha256(inverse_raw).hexdigest())!=(2539,'b449f9dc78d4e9a0c41bb370d7c056a1ec8593ba5732b11483ad04cb3a64ebc8'):
            raise RuntimeError("Exact complete helper qualification inverse required")
        inverse=json.loads(inverse_raw)
        if (inverse.get("schema")!="hepta.phone081.legacy-search-helper-inverse.v1"
                or inverse.get("path")!="tests/native-app/legacy-boundary/prepare_search_pure.py"
                or len(inverse.get("splices",[]))!=2):
            raise RuntimeError("Original complete helper inverse membership required")
        for splice in reversed(inverse["splices"]):
            old=splice["before"].encode("utf-8");new=splice["after"].encode("utf-8")
            if auto_historical.count(new)!=1:
                raise RuntimeError("Unique complete helper qualification seam required")
            auto_historical=auto_historical.replace(new,old,1)
        if inverse_path.read_bytes()!=inverse_raw or auto_helper.read_bytes()!=auto_raw:
            raise RuntimeError("Current helper qualification sources changed")
    if (len(auto_historical),hashlib.sha256(auto_historical).hexdigest())!=(3525, 'af2cc4a9f385165e4b5924a06d239cd32c395b97c7d15f57492e321ecf59dae4'):
        raise RuntimeError("Exact single-clock compiler helper successor required")
    auto_qualified=auto_historical[:2067]
    if hashlib.sha256(auto_qualified).hexdigest()!="3e0cb88cca90701a89b09d68d37ee6655993add75f94cb3ed68ac15bd87ce13d":
        raise RuntimeError("Exact reviewed old-domain automatic compiler helper required")
    spec=importlib.util.spec_from_file_location("exact_admission_auto_boundary",auto_helper)
    auto_boundary=importlib.util.module_from_spec(spec);spec.loader.exec_module(auto_boundary)
    files=auto_boundary.add_auto_boundary(source,files)
    auto_port=source/"tests/native-app/legacy-boundary/BackgroundAutoTargetResolver.java"
    files,calendar_copy=calendar_legacy_types(source,output,files)
    digest = lambda value: hashlib.sha256(value).hexdigest()
    record = {
        "calendar_fixture_compiler_copy": calendar_copy,
        "observed_facts_type_only_boundary": {
            "source": {"path": str(package/"ObservedPageFacts.java"),
                       "sha256": digest((package/"ObservedPageFacts.java").read_bytes())},
            "compiler": {"path": str(fact_boundary), "bytes": fact_boundary.stat().st_size,
                         "sha256": digest(fact_boundary.read_bytes())},
            "private_constructors_and_all_operations_throw": True,
            "original_prompt_offer_required_null": True,
            "page_facts_authority_created": False,
            "page_facts_behavior_tested_here": False,
            "complete_current_prompt_builder_compiled": True},
        "automatic_fixture_compiler_boundary": {
            "helper":{"path":str(auto_helper),"bytes":len(auto_raw),"sha256":digest(auto_raw)},
            "source":{"path":str(auto_port),"bytes":auto_port.stat().st_size,"sha256":digest(auto_port.read_bytes())},
            "complete_actual_background_target_retained":True,
            "private_constructors_and_all_operations_throw":True,
            "actual_automatic_resolver_compiled":False,"automatic_authority_created":False},
        "scope": "Exact production full prompt builder, original ordinary/visual pre-native guard projection and LocalModelEngine UTF-8 input limit; Android Rect and JSON serialization are explicit IO fixtures",
        "controller_sha256": digest(controller.encode()),
        "engine_sha256": digest(engine.encode()),
        "budget_sha256": digest((package / "ConservativeTokenBudget.java").read_bytes()),
        "extracted_parts": {name: {"bytes": len(value.encode()), "sha256": digest(value.encode())}
                            for name, value in parts.items()},
        "text_byte_limit": int(text_limit[0]),
        "native_search_admission_excluded_from_original_fixture": {
            "full_current_await_guard_sha256": digest(full_await_guard.encode()),
            "excluded_search_branch_bytes": len(search_only.encode()),
            "excluded_search_branch_sha256": digest(search_only.encode()),
            "excluded_search_protocol_declaration_sha256": digest((search_start+"\n").encode()),
            "excluded_native_search_selection_sha256": digest(native_search_selection.encode()),
            "ordinary_runtime_configuration_retained_verbatim": True,
            "actual_system_selection_sha256": digest(system_selection.encode()),
            "ordinary_system_prompt_expression": "systemPrompt(runtime,nativeApp)",
            "actual_system_prompt_expression": "systemPrompt(runtime,nativeApp,grammar)",
            "typed_page_facts_admission_excluded_from_original_fixture": True,
            "projection_reverse_bytes_equal": True,
            "new_search_admission_tested_here": False,
            "new_search_types_unconstructible_and_all_operations_refuse": True},
        "form_history_legacy_boundary": {
            "actual_current_history_guard_retained_verbatim": True,
            "before_observation_is_final_null": True,
            "image_admission_endpoint_always_throws": True,
            "native_app_false_and_active_native_task_null": True,
            "new_form_history_admission_tested_here": False},
        "web_fixture_boundary": "Type-only WebTaskDomain; every Web capability method throws",
        "native_app_fixture_boundary": "Real DTO/domain compile; all NativeAppSession operations/constructors throw in this original non-native prompt gate",
        "web_fixture_compiler_copy": {"source_path":str(web_fixture_source.relative_to(source)),
            "compiler_path":str(web_fixture_compile),"bytes":len(web_fixture_raw),
            "sha256":hashlib.sha256(web_fixture_raw).hexdigest(),"byte_identical":True},
        "not_android_runtime": True,
        "not_model_inference": True,
        "not_phone_test": True,
        "observation_scope": "explicit host boundary observations and hash-pinned saved phone failure observations; no live phone run",
    }
    (output / "EXTRACTION.json").write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")
    return files, record
