"""Verify the five actual 085 additions after every original 173 host check.

These are host evidence consumers. They do not qualify Android execution,
accelerator inference, real application effects or an installed phone.
"""
import hashlib, json, re, shutil, sys
from pathlib import Path
import host_gate083, host_gate084
import host_external_inputs as _host_inputs
from host_gate082 import need

NEW_GATE_NAMES = [
    "natural-owner-entry", "native-ctrip-city-probe",
    "native-xiaomi-ordinary-preview", "native-xiaomi-screenshot-refusal",
    "native-calendar-local-ocr",
]
PKG = Path("src/org/trillionnium/hepta/local")
CITY_PARENT = dict(
    path="/home/alex/hepta-razr-natural-owner-entry-20261128-bg-r1/canonical-entry-r1/RESULT.json",
    bytes=27068, sha256="252cb65867f7fed6b36e6f34d06692922db25c246287f748982950ae61e59a7f")
CITY_PROVIDER = dict(
    path="/home/alex/hepta-razr-natural-owner-entry-20261128-bg-r1/canonical-entry-r1/provider/RESULT.json",
    bytes=974334, sha256="f5f8bbd8b9bfaf46e5ecbb18abceaecef5e4d99243c91cd2aab1749211a66b63")
CITY_PLATFORM = Path(CITY_PROVIDER["path"]).parent / "platform-fixture"
REFUSAL_ACTUAL = dict(
    path="/home/alex/hepta-razr-xiaomi-stagea083-actual27d964-20261128-model-r1/capture-r1/files/control-tasks/27d964d0473a431ba315815388b2a34e/failed-native-census.json",
    bytes=160554, sha256="1c978d5c6d92c94a78a5a198f3d900a21468315635ed5f73b17689e26e0c85c1")
NAVIGATION_PLATFORM_PARENT = dict(
    path="/home/alex/hepta-razr-phone082-root31de-20261128-model-r3/canonical-run-r1/checks/native-xiaomi-detail-scroll/RESULT.json",
    bytes=297027, sha256="ef1ea2fb0a9a8429979faeddd09c1b33126fd54d339b71546b1608e987408e74")
NAVIGATION_PLATFORM_ROOT = Path(NAVIGATION_PLATFORM_PARENT["path"]).parent / "fixture/ports"
OCR_ABI = dict(
    path="/home/alex/hepta-razr-paddleocr6-candidate-20261128-sourceaudit-r1/android-runtime-package-r1/java/ppocr6-sync-engine.jar",
    bytes=91781, sha256="f82c267dc995244445b9050cbc3fec37d714d6784baae8041bb1d2d28ad2727c")
CURRENT_GUARD = dict(bytes=4829, sha256="a19670b496d52a5798c2b404efbaa818d02f1e61b6fa89439a338f06e579e4cb")
NATURAL_COUNTS = {
    "original_goal": dict(cases=86, assertions=235),
    "original_spacing": dict(cases=41, assertions=155),
    "date": dict(cases=66, assertions=367),
    "original_notes": dict(cases=402, assertions=3345),
    "note": dict(cases=44, assertions=215),
    "original_auto": dict(cases=68, assertions=1027),
    "selection": dict(cases=11, assertions=40),
    "original_provider": dict(cases=451, assertions=2408),
    "fare": dict(cases=12, assertions=63),
}

def require_check_order(rows):
    need(type(rows) is list and len(rows) == 178,
         "all original173 and exactly five actual085 checks required")
    host_gate084.require_check_order(rows[:173])
    tail = rows[173:]
    need([r.get("name") for r in tail] == NEW_GATE_NAMES
         and len({r.get("name") for r in rows}) == 178
         and all(type(r.get("exit_code")) is int and r["exit_code"] == 0 for r in tail),
         "the five ordered085 checks must each actually return zero")

def _sha(raw):
    return hashlib.sha256(raw).hexdigest()

def _ref(path):
    path = Path(path)
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=_sha(raw))

def _load(path):
    raw = path.read_bytes()
    return raw, json.loads(raw)

class _Scope(host_gate083._Scope):
    """Original source/output/tool scope, plus finitely pinned individual files."""
    def __init__(self, root, out, java_home, json_jar, source_inputs):
        super().__init__(Path(root), Path(out), Path(java_home), Path(json_jar).resolve(strict=True), source_inputs)
        self.extra = {}

    def admit_exact(self, row):
        need(set(row) == {"path", "bytes", "sha256"}, "complete fixed extra file identity")
        self.extra[row["path"]] = dict(row)
        actual=_host_inputs.actual_ref(row)
        if actual["path"] in self.extra:need(self.extra[actual["path"]]==actual,"one full relocated extra identity")
        self.extra[actual["path"]]=actual

    def file(self, row, where="either", historical=False, require_outer=True):
        if isinstance(row, dict) and row.get("path") in self.extra:
            expected = self.extra[row["path"]]
            need(where == "either" and {k: row.get(k) for k in expected} == expected,
                 "fixed historical/ABI reference differs")
            p = _host_inputs.physical(row["path"],expected)
            need(p.is_absolute() and p.resolve() == p and not p.is_symlink() and p.is_file(),
                 "fixed historical file must remain a regular unaliased file")
            raw = p.read_bytes()
            need(len(raw) == expected["bytes"] and _sha(raw) == expected["sha256"],
                 "fixed historical/ABI bytes changed: " + str(p))
            self.checked[str(p)] = expected["sha256"]
            return raw
        return super().file(row, where, historical, require_outer)

def _start(index, root, out, java_home, json_jar, source_inputs):
    root, out = Path(root), Path(out)
    c = _Scope(root, out, java_home, json_jar, source_inputs)
    path = out / NEW_GATE_NAMES[index] / "RESULT.json"
    raw, value = _load(path)
    return c, path, raw, value

def _source(c, relative):
    path = c.root / relative
    row = _ref(path)
    return c.file(row, "source")

def _walk_refs(c, value, historical=False):
    """Check actual file references; semantic maps without file identities are data."""
    if isinstance(value, dict):
        if {"path", "bytes", "sha256"} <= set(value):
            c.file(value, historical=historical)
            return
        for child in value.values():
            _walk_refs(c, child, historical)
    elif isinstance(value, list):
        for child in value:
            _walk_refs(c, child, historical)

def _relative_input_map(c, rows, require_outer):
    """Verify a runner's recorded relative-source map, never infer missing hashes."""
    need(type(rows) is dict and rows, "nonempty original source map required")
    for name, value in rows.items():
        need(type(name) is str and name and Path(name).as_posix() == name
             and not Path(name).is_absolute() and ".." not in Path(name).parts,
             "source-map key must be a canonical relative file")
        path = c.root / name
        if type(value) is str:
            need(re.fullmatch("[0-9a-f]{64}", value), "complete recorded source SHA256 required")
            row = dict(path=str(path), bytes=path.stat().st_size, sha256=value)
        else:
            need(type(value) is dict and {"bytes", "sha256"} <= set(value),
                 "complete original source metadata required")
            need("path" not in value or value["path"] == str(path),
                 "source inventory key and absolute path disagree")
            row = dict(path=str(path), bytes=value["bytes"], sha256=value["sha256"])
        c.file(row, "source", require_outer=require_outer)

def _tool_hash_map(c, rows):
    need(type(rows) is dict and rows, "nonempty original tool hash map required")
    for name, digest in rows.items():
        path = Path(name)
        need(path in c.tools and type(digest) is str and re.fullmatch("[0-9a-f]{64}", digest),
             "tool hash map escaped the exact compiler/interpreter set")
        c.file(dict(path=name, bytes=path.stat().st_size, sha256=digest))

def _commands(c, rows, names, label="name", argv_key="argv"):
    need(type(rows) is list and [r.get(label) for r in rows] == names,
         "complete ordered actual085 stages required")
    for row in rows:
        need(type(row.get("exit_code")) is int and row["exit_code"] == 0,
             "actual085 stage failed or did not execute")
        argv = row.get(argv_key)
        need(type(argv) is list and argv and all(type(x) is str for x in argv),
             "actual complete stage argv required")
        executable = Path(argv[0])
        need(executable.is_absolute() and executable.resolve() in {p.resolve() for p in c.tools},
             "stage executable escaped the original toolchain")
        for stream in ("stdout", "stderr"):
            c.file(row[stream], "output")

def _compiled(c, argv, rows, required, historical=False):
    known = {r["path"]: r for r in rows}
    sources = [x for x in argv if x.endswith(".java")]
    need(sources and all(str(c.root / p) in sources for p in required),
         "required complete current production/test classes were not compiled")
    for path in sources:
        need(path in known, "compiler Java input missing from complete recorded inputs: " + path)
        c.file(known[path], historical=historical)
        # Historical platform ports are separately and exactly admitted for city.
        p = Path(path)
        need(c.root in p.parents or c.out in p.parents or path in c.extra,
             "historical production cannot replace a current Java compiler input")

def _classes(c, rows, directory):
    need(type(rows) is list and rows, "actual class inventory required")
    actual = sorted(str(p) for p in directory.rglob("*.class"))
    need(sorted(r["path"] for r in rows) == actual and len(set(actual)) == len(rows),
         "complete actual compiled class inventory differs")
    c.rows(rows, "output")

def _child(c, row, expected, flag):
    need(Path(row["path"]) == expected, "child result is not from this exact canonical dependency")
    value = json.loads(c.file(row, "output"))
    need(value.get(flag) is True, "actual child result did not pass")
    return value

def _natural_child_stages(c, d, goal, notes, auto, provider):
    providers = ["compile", "provider-cases", "observation-domain-cases", "resource-home-cases",
        "image-modal-shape-cases", "xiaomi-modal-session-cases", "ctrip-calendar-cases",
        "ctrip-login-loading-cases", "ctrip-login-exit-cases", "ctrip-sms-login-cases",
        "ctrip-date-reservation-cases", "xiaomi-hint-width-cases",
        "xiaomi-frame-layout-toolbar-cases", "xiaomi-filled-toolbar-cases",
        "xiaomi-query-reservation-cases"]
    for name, rows, names in (
        ("goal", goal["steps"], ["javac", "java", "spacing"]),
        ("notes", notes["stages"], ["compile", "notes-owner-intent"]),
        ("auto", auto["stages"], ["compile", "cases"]),
        ("provider", provider["stages"], providers)):
        need([r.get("name") for r in rows] == names, "complete original child stage order differs")
        for stage in rows:
            need(type(stage.get("exit_code")) is int and stage["exit_code"] == 0,
                 "original child stage did not actually return zero")
            argv = stage.get("argv")
            need(type(argv) is list and argv and all(type(x) is str for x in argv),
                 "complete original child argv required")
            if name == "notes" and stage["name"] == "notes-owner-intent" and argv[0] == "java":
                # The unchanged Notes runner records this literal PATH command.
                # Keep its argv intact and require this process's fixed JDK PATH.
                resolved = shutil.which("java")
                need(resolved is not None and Path(resolved).resolve() in
                     {p.resolve() for p in c.tools if p.name == "java"},
                     "original Notes java PATH does not resolve to the fixed JDK")
            else:
                need(Path(argv[0]).is_absolute()
                     and Path(argv[0]).resolve() in {p.resolve() for p in c.tools},
                     "original child executable escaped the exact toolchain")
            if name in ("goal", "auto"):
                for stream in ("stdout", "stderr"):
                    c.file(stage[stream], "output")
            elif name == "provider":
                for stream in ("stdout", "stderr"):
                    digest = stage.get(stream + "_sha256")
                    need(type(digest) is str and re.fullmatch("[0-9a-f]{64}", digest),
                         "recorded original provider log hash required")
                    p = d / "provider" / (stage["name"] + "." + stream)
                    c.file(dict(path=str(p), bytes=p.stat().st_size, sha256=digest), "output")
            # Notes records argv/status only. Its enclosing original-notes
            # stdout/stderr are verified; no absent child log hash is invented.
    boundary = notes.get("calendar_type_only_boundary", {})
    ports = boundary.get("generated_inputs", {})
    expected = {str(d/"notes/calendar-type-only"/(n+".java"))
                for n in ("NativeAppSession", "NativeCalendarDateIntent", "MobiMindContract")}
    need(type(ports) is dict and set(ports) == expected
         and notes.get("calendar_type_only_inputs_unchanged") is True
         and boundary.get("calendar_executed") is False
         and boundary.get("old_notes_and_authorization_cases_unchanged") is True
         and boundary.get("actual_schema_action_source") == str(c.root/PKG/"NativeCalendarDateIntent.java"),
         "original Notes calendar type-only boundary differs")
    for name, digest in ports.items():
        need(type(digest) is str and re.fullmatch("[0-9a-f]{64}", digest)
             and name in notes["stages"][0]["argv"], "recorded Notes type port was not compiled")
        p = Path(name)
        c.file(dict(path=name, bytes=p.stat().st_size, sha256=digest), "output")
    _source(c, PKG/"NativeCalendarDateIntent.java")

def _natural(c, path, raw, v):
    need(v.get("schema") == "hepta.natural-owner-entry-host.v1" and v.get("passed") is True
         and v.get("error") is None and v.get("phone_operations") == 0
         and v.get("source_unchanged") is True and v.get("source_before") == v.get("source_after")
         and v.get("counts") == NATURAL_COUNTS
         and v.get("phone_business_verified") is False
         and all(v.get(k) is True for k in (
             "synthetic_date_fixtures", "clock_producer_executed_on_host_only",
             "synthetic_identity_model_effect_cleanup_ports", "original_saved_result_xml_unchanged",
             "synthetic_price_mutations_labelled", "provider_route_scope_not_expanded",
             "city_picker_not_implemented_by_this_gate")),
         "actual natural OWNER gate or its host-only limits differ")
    c.rows(v["source_before"])
    stages = ["original-goal", "date-compile", "date-cases", "original-notes",
              "note-compile", "note-cases", "original-auto", "selection-compile", "selection-cases",
              "original-provider-with-current-manual-type", "fare-compile", "fare-cases"]
    _commands(c, v["stages"], stages)
    d = path.parent
    results = v["results"]
    expected_keys = {"goal", "notes", "auto", "provider_with_declared_compile_dependency",
                     "provider_dependency_entry", "fare"}
    need(set(results) == expected_keys, "natural gate complete child membership differs")
    goal = _child(c, results["goal"], d/"goal/RESULT.json", "all_pass")
    notes = _child(c, results["notes"], d/"notes/RESULT.json", "passed")
    auto = _child(c, results["auto"], d/"auto/RESULT.json", "all_pass")
    provider = _child(c, results["provider_with_declared_compile_dependency"],
                      d/"provider/RESULT.json", "all_pass")
    fare = _child(c, results["fare"], d/"fare-cases/RESULT.json", "passed")
    need(goal.get("inputs_unchanged") is True and goal.get("input_before") == goal.get("input_after")
         and goal["cases"]["cases"] == 86 and goal["cases"]["assertions"] == 235
         and goal["spacing_cases"]["cases"] == 41 and goal["spacing_cases"]["assertions"] == 155,
         "original goal/spacing cases differ")
    need(notes.get("source_unchanged") is True and notes.get("cases") == 402
         and notes.get("assertions") == 3345 and notes.get("native_inference") is False
         and notes.get("android_runtime") is False, "original402 Notes cases differ")
    need(auto.get("source_unchanged") is True and auto.get("compile_inputs_before") == auto.get("compile_inputs_after")
         and auto["cases"]["cases"] == 68 and auto["cases"]["assertions"] == 1027
         and auto.get("model_inference") is False and auto.get("business_verified") is False,
         "all 68 current automatic selection cases differ")
    need(provider.get("inputs_unchanged") is True and provider.get("tools_unchanged") is True
         and provider.get("tools_before") == provider.get("tools_after")
         and provider["cases"]["cases"] == 451 and provider["cases"]["assertions"] == 2408
         and provider.get("model_executed") is False and provider.get("business_verified") is False,
         "original451 current provider cases differ")
    need(fare.get("cases") == 12 and fare.get("assertions") == 63 and len(fare.get("case_names", [])) == 12
         and fare.get("phone_operations") == 0 and fare.get("query_executed_on_phone") is False
         and fare.get("phone_business_verified") is False and fare.get("saved_xml_source_original") is True
         and fare.get("synthetic_price_mutations_explicit") is True,
         "actual displayed-price fixture cases differ")
    for value in (goal["input_before"], auto["compile_inputs_before"], provider["compile_inputs"]):
        _walk_refs(c, value)
    _relative_input_map(c, notes["source_inputs"], require_outer=True)
    _tool_hash_map(c, provider["tools_before"])
    # The two original runners also inventory the entire worktree, including the
    # .git pointer, unused docs and tooling. Verify every recorded byte inside
    # this source root, without calling that inventory executed compiler inputs.
    # Actual complete compiler closures above still require the outer input map.
    for inventory in (auto["inputs_before"], provider["inputs_before"]):
        _relative_input_map(c, inventory, require_outer=False)
    _natural_child_stages(c, d, goal, notes, auto, provider)
    entry = c.file(results["provider_dependency_entry"], "output").decode()
    need(Path(results["provider_dependency_entry"]["path"]) == d/"provider-entry.py"
         and "m.EXTRA_SOURCES=m.EXTRA_SOURCES+['NativeOrderPreviewManual']" in entry,
         "only the declared current manual type is added to the provider compiler")
    for label, stem, prefix, cases, assertions in (
        ("date", "NaturalFlightDateHostTest", "NATURAL_FLIGHT", 66, 367),
        ("note", "NotesNaturalShortHostTest", "NOTES_NATURAL_SHORT", 44, 215),
        ("selection", "NaturalEntrySelectionHostTest", "NATURAL_SELECTION", 11, 40)):
        compile_row = next(x for x in v["stages"] if x["name"] == label+"-compile")
        need(str(c.root/"tests/natural-owner-entry"/(stem+".java")) in compile_row["argv"],
             "current natural case source not actually compiled")
        row = next(x for x in v["stages"] if x["name"] == label+"-cases")
        text = c.file(row["stdout"], "output").decode()
        need(text.startswith(prefix+"_CASES="+str(cases)+"\n"+prefix+"_ASSERTIONS="+str(assertions)+"\n")
             and "phone_tested=false" in text, "actual natural executable stdout differs")
    return c.summary(path, raw, new_cases=133, new_assertions=685,
                     original_goal_cases=86, original_spacing_cases=41, original_notes_cases=402,
                     original_auto_cases=68, original_provider_cases=451,
                     device_clock_executed=False, phone_business_verified=False)

def natural(root, out, java_home, json_jar, source_inputs):
    return _natural(*_start(0, root, out, java_home, json_jar, source_inputs))

def _city_current114_port_proof(c, path, value, ports, actual):
    """Keep the original31 inventory after proving the exact repeated IO ref.

    The original current result and its source_before/source_after arrays remain
    untouched. Only this local proof view removes the second identical port row.
    """
    producer=_source(c,Path("tests/native-ctrip-city-probe/run_host.py"))
    if (len(producer),_sha(producer))!=(8238,'aeb6e0c38b94940f813d98167b223f09c659b1f15916bec12ce7740a17941cc6'):
        return actual
    migration=value.get("current111_client_compiler_migration")
    need(type(migration)is dict and set(migration)=={
        "schema","actual_sdk_111","captured_old_client","actual_current_client","compiled_current_client",
        "refusing_process_port","whole_current_client_inverse_equal","exact_factory_projection",
        "old_captured_files_unchanged","commands","boundary","phone_operations","bootstrap_helper"}
        and migration["schema"]=="hepta.current111.captured-client-compiler-migration.v1"
        and migration["whole_current_client_inverse_equal"] is True
        and migration["old_captured_files_unchanged"] is True
        and type(migration["phone_operations"])is int and migration["phone_operations"]==0,
        "complete actual client compiler migration required")
    author=_source(c,Path("tools/current111_captured_client.py"))
    need((len(author),_sha(author))==(4834,'35bf709ff3a3c03d92c1d9e6d2c4b380841da80acbfe4a444a82e170fd6200b5'),
         "exact whole captured-client adapter source")
    process=next((r for r in ports if r["path"]==str(CITY_PLATFORM/"org/trillionnium/hepta/local/HostRecoveryProcessBoundary.java")),None)
    old_client=next((r for r in ports if r["path"]==str(CITY_PLATFORM/"org/trillionnium/hepta/local/PublicProfileBusinessRecoveryClient.java")),None)
    need(process is not None and old_client is not None
         and (process["bytes"],process["sha256"])==(331,'d782f07d995ec85c740194eeb262f4160de2bdfe32a0b0cc403de8ca50e2a1a9')
         and (old_client["bytes"],old_client["sha256"])==(41259,'94f91993d5f6515d25191d83014f816ac232f1a80456921b0a0dbeb6341fe247')
         and _host_inputs.logical_ref(migration["refusing_process_port"])==process
         and _host_inputs.logical_ref(migration["captured_old_client"])==old_client,
         "original exact old client and always-refusing process port")
    duplicates=[i for i,row in enumerate(actual) if row==process]
    need(len(actual)==32 and len(duplicates)==2
         and len({row["path"] for row in actual})==31,
         "exactly the observed second identical process-port reference, no other duplicates")
    current_ref=dict(path=str(c.root/PKG/"PublicProfileBusinessRecoveryClient.java"),
                     bytes=49866,sha256='91f03885c0e1af9200221bab56db52b58f792c61da49505f50390ff83dd6423c')
    compiled_ref=dict(path=str(path.parent/"fixture/current111-client/PublicProfileBusinessRecoveryClient.java"),
                      bytes=49837,sha256='c92273cb7a1b97b97f6dc077a22ab7e0b046f98ff43ef4d42addae95ce2a9b55')
    need(migration["actual_current_client"]==current_ref and migration["compiled_current_client"]==compiled_ref,
         "complete current client and actual generated compiler source")
    current=c.file(current_ref,"source");compiled=c.file(compiled_ref,"output")
    old=c.file(old_client);c.file(process)
    factory=b'new ProcessBuilder("su","-c",command).redirectErrorStream(true).start()'
    refusal=b'HostRecoveryProcessBoundary.start(command)'
    need(current.count(factory)==1 and refusal not in current
         and old.count(refusal)==1 and factory not in old
         and compiled==current.replace(factory,refusal,1)
         and compiled.count(refusal)==1 and compiled.replace(refusal,factory,1)==current
         and migration["exact_factory_projection"]=={"before":factory.decode(),"after":refusal.decode()},
         "whole current client roundtrip changes only the pre-existing refusing host IO endpoint")
    stages=value["commands"]
    need([row.get("label") for row in stages]==["javac","city"]
         and migration["commands"]==[row["argv"] for row in stages],
         "migration records the two complete actual compiler/executable commands")
    argv=stages[0]["argv"]
    logical_java=[str(_host_inputs.logical(x)) for x in argv if x.endswith(".java")]
    historic=[x for x in logical_java if CITY_PLATFORM in Path(x).parents]
    need(len(historic)==len(set(historic))==30
         and set(historic)=={row["path"] for row in ports if row!=old_client}
         and argv.count(compiled_ref["path"])==1 and current_ref["path"] not in argv,
         "actual compiler uses each original30 ports once and the exact full current refusing client once")
    bootstrap=migration["bootstrap_helper"]
    expected_bootstrap={"actual":dict(path=str(c.root/"tests/background-session/prepare_fixture.py"),
        bytes=33944,sha256='c37b2aea32010865d1687acdeb3dee1f42ce4073c3d03261c5ef9575425a5122'),
        "whole_original_inverse":dict(bytes=33757,sha256='d6f10f18e787711fe178108ee3a2d07b1384990aaebb6e8e25059069c153a0b3'),
        "whole_inverse_equal":True,"actual_current_helper_executed":True}
    need(bootstrap==expected_bootstrap,"complete original bootstrap dependency migration")
    c.file(bootstrap["actual"],"source")
    module=_actual114_ui_sdk_module(c)
    proof=module.verify_sdk114(c.root,migration["actual_sdk_111"],stages)
    need(proof["actual_java_command_count"]==2,"both actual city commands bound to SDK114")
    for row in proof["inputs"].values():
        if c.root not in Path(row["path"]).parents:c.admit_exact(row)
        c.file(row)
    view=list(actual);view.pop(duplicates[1])
    return view


def _city(c, path, raw, v):
    need(v.get("schema") == "hepta.native-ctrip-city-probe-gate.v1" and v.get("passed") is True
         and v.get("phone_operations") == 0 and v.get("case_count") == 38 and v.get("assertions") == 3832
         and v.get("source_before") == v.get("source_after")
         and v.get("synthetic_pixel_capture") is True and v.get("synthetic_lifecycle_authority") is True
         and v.get("actual_phone_city_page") is False and v.get("caller_android_sdk_compiled") is False
         and v.get("actual_unconditional_entry_to_original_selection_method") is True
         and v.get("original_full_form_nodes") == 271 and v.get("original_retained_nodes") == 108,
         "actual city diagnostic host gate differs")
    need(v.get("parent") == CITY_PARENT and v.get("parent_provider") == CITY_PROVIDER,
         "city host fixture parents must be the exact independently recorded source")
    for row in (CITY_PARENT, CITY_PROVIDER):c.admit_exact(row)
    parent = json.loads(c.file(CITY_PARENT))
    need(parent.get("passed") is True and parent["results"]["provider_with_declared_compile_dependency"] == CITY_PROVIDER,
         "original parent/provider edge differs")
    provider = json.loads(c.file(CITY_PROVIDER))
    need(provider.get("all_pass") is True, "original fixture provider failed")
    ports = [r for r in provider["compile_inputs"]
             if CITY_PLATFORM in Path(r["path"]).parents and Path(r["path"]).suffix == ".java"]
    need(len(ports) == 31 and len({r["path"] for r in ports}) == 31,
         "only the exact31 historical platform Java ports may be reused")
    for row in ports:c.admit_exact({k:row[k] for k in ("path","bytes","sha256")})
    actual_ports = [_host_inputs.logical_ref(r) for r in v["source_before"] if CITY_PLATFORM in _host_inputs.logical(r["path"]).parents]
    actual_ports = _city_current114_port_proof(c,path,v,ports,actual_ports)
    need({r["path"]:(r["bytes"],r["sha256"]) for r in actual_ports} ==
         {r["path"]:(r["bytes"],r["sha256"]) for r in ports} and len(actual_ports) == 31,
         "city historical fixture set differs")
    c.rows(v["source_before"]);c.rows(v["fixtures"], "output");c.rows(v["original_records"], "source")
    _commands(c, v["commands"], ["javac","city"], label="label")
    _compiled(c, v["commands"][0]["argv"], v["source_before"],
              [PKG/(n+".java") for n in ("NativeCtripCityProbe","NativeAppGoal","NativeAppSession",
                                         "NativeAppDomain","NativeActionSnapshotCheck","NativeOwnerDateClock")])
    controller = c.file(v["controller_selection_source"], "source").decode()
    need(Path(v["controller_selection_source"]["path"]) == c.root/PKG/"LocalTaskController.java",
         "actual complete current controller required")
    start = controller.index("    static void requireLfm3VlToolsSelection(")
    end = controller.index("    private static final String NATIVE_CALENDAR_SYSTEM", start)
    body = controller[start:end]
    need(_sha(body.encode()) == v["controller_selection_method_sha256"],
         "current complete controller admission member differs")
    compiled = c.file(v["controller_admission_port"], "output").decode()
    need(compiled == "package org.trillionnium.hepta.local;\nfinal class CityControllerAdmissionPort {\n"+body+"}\n",
         "city compiler must use the complete current admission body")
    call = "            requireLfm3VlToolsSelection(config,instruction,authorization.authorization,backgroundSelection,completion.nativeGoal());"
    need(controller.count(call) == 1 and
         '            if(config.profile==ModelProfile.LFM3_VL_2B&&!config.visualObservationOnly)\n'+call not in controller,
         "original unconditional model/profile admission was narrowed")
    cases = _child(c, v["actual_result"], path.parent/"cases/RESULT.json", "passed")
    need(cases.get("case_count") == 38 and cases.get("assertions") == 3832,
         "actual city executable case counts differ")
    c.file(v["synthetic_chain"], "output")
    _classes(c, v["classes"], path.parent/"classes")
    provenance = json.loads(_source(c, Path("tests/native-ctrip-city-probe/fixture/PROVENANCE.json")))
    need(provenance == v["recorded_fixture_provenance"]
         and provenance.get("actual_city_page_present") is False
         and provenance.get("new_png_synthetic") is True
         and provenance.get("new_lifecycle_authority_synthetic") is True,
         "actual historical layout and synthetic new city capture must remain distinct")
    return c.summary(path, raw, cases=38, assertions=3832, exact_historical_platform_ports=31,
                     actual_phone_city_page=False, city_selection_or_search_verified=False)

def city(root, out, java_home, json_jar, source_inputs):
    return _city(*_start(1, root, out, java_home, json_jar, source_inputs))


def _ordinary119_host_producer_predecessor(raw):
    identity=lambda value:{'bytes':len(value),'sha256':hashlib.sha256(value).hexdigest()}
    need(identity(raw)=={'bytes': 16124, 'sha256': '75b4b1261744f6ae2f77d7798b10fc2cf13a4bedb769ff89d87ce6666fe82003'},'complete actual119 HOST producer before detached inverse')
    text=raw.decode();original=text
    pairs=[("nc.append(str(W/'tests/native-xiaomi-ordinary-preview/OrdinaryPreviewHostTest.java'))\n", 'nc.append(str(W/\'tests/native-xiaomi-ordinary-preview/OrdinaryPreviewHostTest.java\'))\n# The real119 Controller binds the existing task deadline and owned lease\n# exactly once before any frame. This old HOST H constructed Session directly.\n# Its new explicit120s task fixture is bounded by that same existing lease;\n# it never extends a lease, resets a clock, dispatches or changes a test case.\nlifetime_source=W/\'tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java\'\nlifetime_raw=lifetime_source.read_bytes()\nassert dict(bytes=len(lifetime_raw),sha256=hashlib.sha256(lifetime_raw).hexdigest())=={\'bytes\': 34705, \'sha256\': \'a3b394ffffd0b06a0ef0181dcbb9c588c22f49e745e846d8c9b44b46b6392e1d\'},\'complete unchanged original H fixture\'\nlifetime_controller=W/PKG/\'LocalTaskController.java\'\nlifetime_controller_raw=lifetime_controller.read_bytes()\nassert dict(bytes=len(lifetime_controller_raw),sha256=hashlib.sha256(lifetime_controller_raw).hexdigest())==dict(bytes=376936,sha256=\'f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609\'),\'complete actual119 Controller lifetime producer\'\nlifetime_call=\'                nativeTask.bindOrderPreviewLifetime(background,deadline,SystemClock.elapsedRealtime());\\n\'\nassert lifetime_controller_raw.decode().count(lifetime_call)==1,\'one actual Controller lifetime binding\'\nlifetime_before=\'                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\\n\'\nlifetime_after=\'                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\\n            long fixtureTaskDeadline=Math.min(env.session.expiresElapsed,Math.addExact(SystemClock.elapsedRealtime(),120000L));\\n            task.bindOrderPreviewLifetime(env.session,fixtureTaskDeadline,SystemClock.elapsedRealtime());\\n\'\nlifetime_text=once(lifetime_raw.decode(),lifetime_before,lifetime_after)\nassert once(lifetime_text,lifetime_after,lifetime_before).encode()==lifetime_raw,\'complete original H inverse\'\nlifetime_generated=D/\'DetailScrollHostTest.java\';lifetime_generated.write_text(lifetime_text)\nassert nc.count(str(lifetime_source))==1 and str(lifetime_generated) not in nc,\'one original navigation H compiler input\'\nnc[nc.index(str(lifetime_source))]=str(lifetime_generated)\nlifetime_proof=dict(schema=\'hepta.current119.ordinary-host-lifetime.v1\',original_fixture=ref(lifetime_source),generated_fixture=ref(lifetime_generated),controller=ref(lifetime_controller),controller_call=lifetime_call,fixture_task_budget_ms=120000,clamped_to_existing_lease=True,whole_fixture_inverse_equal=True,original_test_cases_changed=False,production_lifetime_guard_replaced=False,phone_operations=0)\n'), ("[W/PKG/'HeptaAccessibilityService.java',gpath,sampling_path,task_path,nav_path,oldg,oldsh,Path(__file__)]", "[W/PKG/'HeptaAccessibilityService.java',gpath,sampling_path,task_path,nav_path,oldg,oldsh,lifetime_source,Path(__file__)]"), (' parent_ui=ref(gpath),parent_sampling=ref(sampling_path),parent_full_controller=ref(task_path),parent_classes=class_refs,', ' current119_lifetime_fixture=lifetime_proof,\n parent_ui=ref(gpath),parent_sampling=ref(sampling_path),parent_full_controller=ref(task_path),parent_classes=class_refs,')]
    for before,after in reversed(pairs):
        need(text.count(after)==1,'one full119 HOST inverse context')
        text=text.replace(after,before,1)
    need(identity(text.encode())=={'bytes': 13345, 'sha256': '81b0e97fa850d7d001a05b43634fade35ef4efc8526dfebea363f3939fdbc5ec'},'complete unchanged original HOST producer')
    previous=text
    for before,after in pairs:
        need(text.count(before)==1,'one complete original HOST forward context')
        text=text.replace(before,after,1)
    need(text==original,'whole actual119 HOST producer roundtrip')
    return previous.encode()

def _ordinary119_lifetime_fixture(c,v):
    original_ref=dict(path=str(c.root/'tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java'),**{'bytes': 34705, 'sha256': 'a3b394ffffd0b06a0ef0181dcbb9c588c22f49e745e846d8c9b44b46b6392e1d'})
    generated_ref=dict(path=str(c.out/'native-xiaomi-ordinary-preview/generated/DetailScrollHostTest.java'),**{'bytes': 34939, 'sha256': '36e4689c6f4e4f334ddca7cc27516e81f44d33210619e26c0bbd25e12881adc8'})
    controller_ref=dict(path=str(c.root/PKG/'LocalTaskController.java'),bytes=376936,sha256='f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609')
    before='                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\n';after='                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\n            long fixtureTaskDeadline=Math.min(env.session.expiresElapsed,Math.addExact(SystemClock.elapsedRealtime(),120000L));\n            task.bindOrderPreviewLifetime(env.session,fixtureTaskDeadline,SystemClock.elapsedRealtime());\n'
    original=c.file(original_ref,'source');generated=c.file(generated_ref,'output');controller=c.file(controller_ref,'source')
    need(original.count(before.encode())==1 and generated.count(after.encode())==1
         and original.replace(before.encode(),after.encode(),1)==generated
         and generated.replace(after.encode(),before.encode(),1)==original,'entire HOST H inverse changes only one bounded original lifetime bind')
    call='                nativeTask.bindOrderPreviewLifetime(background,deadline,SystemClock.elapsedRealtime());\n'
    need(controller.count(call.encode())==1,'actual119 Controller performs the same one-time owned lifetime bind')
    expected=dict(schema='hepta.current119.ordinary-host-lifetime.v1',original_fixture=original_ref,generated_fixture=generated_ref,controller=controller_ref,controller_call=call,fixture_task_budget_ms=120000,clamped_to_existing_lease=True,whole_fixture_inverse_equal=True,original_test_cases_changed=False,production_lifetime_guard_replaced=False,phone_operations=0)
    need(v.get('current119_lifetime_fixture')==expected,'complete source-bound bounded HOST lifetime adaptation')
    for inventory in (v['inputs_before'],v['inputs_after']):
        need([r for r in inventory if r['path']==original_ref['path']]==[original_ref]
             and [r for r in inventory if r['path']==generated_ref['path']]==[generated_ref],
             'one complete original and generated H in unchanged input inventories')
    command=next(r for r in v['commands']if r['name']=='compile-complete-current-navigation')
    need(command['argv'].count(generated_ref['path'])==1 and original_ref['path'] not in command['argv'],
         'actual javac compiles precisely the bound H adaptation')

def _navigation_current114_comparison_view(c, v, ports, actual, recorded):
    """Prove one actual current client, then compare the unchanged old33 set.

    The detached comparison view maps that single complete current compiler
    input back to the original captured client. It does not claim that the old
    client was compiled. All original receipts, argv and input arrays stay exact.
    """
    producer=_ordinary119_host_producer_predecessor(_source(c,Path("tests/native-xiaomi-ordinary-preview/run_host.py")))
    need((len(producer),_sha(producer))==(13345,'81b0e97fa850d7d001a05b43634fade35ef4efc8526dfebea363f3939fdbc5ec'),
         "exact actual114 ordinary compiler producer")
    # This is a same-run compiler parent. Its bytes include the actual output
    # root and timing records, so a hash from a previous run is not its identity.
    # Bind it to the unchanged ordinary producer's complete before/after input
    # inventories. Keep the full parent/source/compiler/case checks below.
    parent_path=str(c.out/"native-xiaomi-preview-navigation/RESULT.json")
    parents=[r for r in v["inputs_before"] if r.get("path")==parent_path]
    after_parents=[r for r in v["inputs_after"] if r.get("path")==parent_path]
    need(len(parents)==len(after_parents)==1 and parents==after_parents
         and set(parents[0])=={"path","bytes","sha256"}
         and v["current_receipt_sources"]["navigation"]==str(c.root),
         "one complete unchanged same-run navigation compiler parent")
    parent_ref=dict(parents[0])
    parent=json.loads(c.file(parent_ref,"output"))
    need(parent.get("schema")=="hepta.xiaomi-preview-model-navigation.host.v1"
         and parent.get("all_pass") is True and parent.get("source_unchanged") is True
         and parent.get("inputs_before")==parent.get("inputs_after")
         and parent.get("case_count")==25 and parent.get("assertions")==117
         and parent.get("phone_operations")==0 and parent.get("model_inference") is False
         and parent.get("business_verified") is False,
         "complete actual same-run navigation producer")
    migration=parent.get("current111_client_compiler_migration")
    need(type(migration)is dict and set(migration)=={
        "schema","actual_sdk_111","captured_old_client","actual_current_client","compiled_current_client",
        "refusing_process_port","whole_current_client_inverse_equal","exact_factory_projection",
        "old_captured_files_unchanged","commands","boundary","phone_operations","bootstrap_helper"}
        and migration["schema"]=="hepta.current111.captured-client-compiler-migration.v1"
        and migration["whole_current_client_inverse_equal"] is True
        and migration["old_captured_files_unchanged"] is True
        and type(migration["phone_operations"])is int and migration["phone_operations"]==0,
        "complete actual navigation client migration required")
    author=_source(c,Path("tools/current111_captured_client.py"))
    need((len(author),_sha(author))==(4834,'35bf709ff3a3c03d92c1d9e6d2c4b380841da80acbfe4a444a82e170fd6200b5'),
         "exact complete captured-client adapter")
    process=next((r for r in ports if r["path"]==str(NAVIGATION_PLATFORM_ROOT/"org/trillionnium/hepta/local/HostRecoveryProcessBoundary.java")),None)
    old_client=next((r for r in ports if r["path"]==str(NAVIGATION_PLATFORM_ROOT/"org/trillionnium/hepta/local/PublicProfileBusinessRecoveryClient.java")),None)
    need(process is not None and old_client is not None
         and (process["bytes"],process["sha256"])==(331,'d782f07d995ec85c740194eeb262f4160de2bdfe32a0b0cc403de8ca50e2a1a9')
         and (old_client["bytes"],old_client["sha256"])==(41259,'94f91993d5f6515d25191d83014f816ac232f1a80456921b0a0dbeb6341fe247')
         and _host_inputs.logical_ref(migration["refusing_process_port"])==process
         and _host_inputs.logical_ref(migration["captured_old_client"])==old_client,
         "exact original old client and refusing process port")
    expected={r["path"] for r in ports if r!=old_client}
    need(len(actual)==len(set(actual))==32 and set(actual)==expected
         and set(recorded)==expected and old_client["path"] not in recorded,
         "only the single captured client is replaced, every other32 historical compiler input remains")
    for row in ports:
        c.admit_exact(row);c.file(row)
    current_ref=dict(path=str(c.root/PKG/"PublicProfileBusinessRecoveryClient.java"),
                     bytes=49866,sha256='91f03885c0e1af9200221bab56db52b58f792c61da49505f50390ff83dd6423c')
    compiled_ref=dict(path=str(c.out/"native-xiaomi-preview-navigation/fixture/current111-client/PublicProfileBusinessRecoveryClient.java"),
                      bytes=49837,sha256='c92273cb7a1b97b97f6dc077a22ab7e0b046f98ff43ef4d42addae95ce2a9b55')
    need(migration["actual_current_client"]==current_ref and migration["compiled_current_client"]==compiled_ref,
         "the complete current client and exact generated compiler input")
    current=c.file(current_ref,"source");compiled=c.file(compiled_ref,"output");old=c.file(old_client)
    factory=b'new ProcessBuilder("su","-c",command).redirectErrorStream(true).start()'
    refusal=b'HostRecoveryProcessBoundary.start(command)'
    need(current.count(factory)==1 and refusal not in current
         and old.count(refusal)==1 and factory not in old
         and compiled==current.replace(factory,refusal,1)
         and compiled.count(refusal)==1 and compiled.replace(refusal,factory,1)==current
         and migration["exact_factory_projection"]=={"before":factory.decode(),"after":refusal.decode()},
         "whole current client inverse changes only the pre-existing refusing host IO factory")
    rows=[r for r in v["inputs_before"] if r["path"]==compiled_ref["path"]]
    need(rows==[compiled_ref],"ordinary source inventory binds the same complete generated current client once")
    stages=parent["commands"]
    _commands(c,stages,["compile","cases","original-fixture-compile","original-cases"])
    need(migration["commands"]==[row["argv"] for row in stages],
         "migration includes all four complete actual navigation commands")
    ordinary=next(r for r in v["commands"] if r.get("name")=="compile-complete-current-navigation")
    for argv in (stages[0]["argv"],ordinary["argv"]):
        historic=[str(_host_inputs.logical(x)) for x in argv if x.endswith(".java")
                  and NAVIGATION_PLATFORM_ROOT in _host_inputs.logical(x).parents]
        need(len(historic)==len(set(historic))==32 and set(historic)==expected
             and argv.count(compiled_ref["path"])==1 and current_ref["path"] not in argv,
             "both actual javac commands use the same32 old ports and exactly one current refusing client")
    bootstrap=migration["bootstrap_helper"]
    expected_bootstrap={"actual":dict(path=str(c.root/"tests/background-session/prepare_fixture.py"),
        bytes=33944,sha256='c37b2aea32010865d1687acdeb3dee1f42ce4073c3d03261c5ef9575425a5122'),
        "whole_original_inverse":dict(bytes=33757,sha256='d6f10f18e787711fe178108ee3a2d07b1384990aaebb6e8e25059069c153a0b3'),
        "whole_inverse_equal":True,"actual_current_helper_executed":True}
    need(bootstrap==expected_bootstrap,"complete original bootstrap helper migration")
    c.file(bootstrap["actual"],"source")
    sdk=_actual114_ui_sdk_module(c).verify_sdk114(c.root,migration["actual_sdk_111"],stages)
    need(sdk["actual_java_command_count"]==4,"all four original navigation commands bound to actual114 SDK")
    for row in sdk["inputs"].values():
        if c.root not in Path(row["path"]).parents:c.admit_exact(row)
        c.file(row)
    c.current114_navigation_compiler_proof={"schema":"hepta.current114.navigation-client-comparison.v1",
        "actual_navigation_parent":parent_ref,"original_port_inventory_count":33,
        "actually_compiled_historical_ports":32,"actually_compiled_current_client":compiled_ref,
        "actual_current_client":current_ref,"whole_current_client_factory_inverse":True,
        "historical_client_compiled_as_current":False,"original_receipts_changed":False,
        "legacy33_comparison_view_only":True,"phone_operations":0}
    view=list(actual)+[old_client["path"]]
    old_view=dict(recorded);old_view[old_client["path"]]=dict(old_client)
    return view,old_view


def _navigation_platform_ports(c, v):
    """Admit only the original33 recorded Android/host ports for navigation javac."""
    c.admit_exact(NAVIGATION_PLATFORM_PARENT)
    parent = json.loads(c.file(NAVIGATION_PLATFORM_PARENT))
    need(parent.get("all_pass") is True and parent.get("inputs_unchanged") is True
         and parent.get("inputs_before") == parent.get("inputs_after"),
         "fixed original navigation platform producer differs")
    ports = [r for r in parent["inputs_before"]
             if NAVIGATION_PLATFORM_ROOT in Path(r["path"]).parents
             and Path(r["path"]).suffix == ".java"]
    expected = {r["path"]: {k: r[k] for k in ("path", "bytes", "sha256")} for r in ports}
    need(len(ports) == len(expected) == 33, "exact original33 navigation platform ports required")
    commands = [r for r in v["commands"] if r.get("name") == "compile-complete-current-navigation"]
    need(len(commands) == 1, "one actual current navigation compiler required")
    actual = [str(_host_inputs.logical(p)) for p in commands[0]["argv"] if p.endswith(".java")
              and NAVIGATION_PLATFORM_ROOT in _host_inputs.logical(p).parents]
    compiled_historical_count=len(actual)
    normalized=[_host_inputs.logical_ref(r) for r in v["inputs_before"]]
    recorded = {r["path"]: r for r in normalized if r["path"] in expected}
    if compiled_historical_count==32:
        actual,recorded=_navigation_current114_comparison_view(c,v,ports,actual,recorded)
    need(len(actual) == len(set(actual)) == 33 and set(actual) == set(expected),
         "actual navigation historical Java inputs differ from the fixed33 ports")
    need(len(recorded) == 33 and all(
         {k: recorded[p].get(k) for k in ("path", "bytes", "sha256")} == row
         for p, row in expected.items()), "recorded navigation port identities differ")
    for row in expected.values():
        c.admit_exact(row)
        c.file(row)
    return compiled_historical_count


def _actual114_ui_sdk_module(c):
    """Use one byte-pinned read-only SDK/argv verifier across aggregate scopes."""
    import importlib.util
    path=c.root/"tests/source089-qualification/ui_current090.py"
    raw=c.file(_ref(path))
    need((len(raw),_sha(raw))==(20842, '2b9995500fa67a49666b5e73767228a0c190911790ea3ab255d4b06e62afc1df'),
         "exact current114 complete UI/SDK verifier source")
    spec=importlib.util.spec_from_file_location("outer_current114_ui_sdk",path)
    module=importlib.util.module_from_spec(spec)
    exec(compile(raw,str(path),"exec"),module.__dict__)
    return module


def _actual114_controller_prefix(c, raw):
    """Qualify current114 full bytes before the unchanged original086 inverse."""
    if (len(raw), _sha(raw)) not in ((376765, '618838126c72cdf26e17def175344d90dee567f4941adca0c26e8313b1161253'),
            (376832, '480acf064b50b738f24821527495e90aead65b3e1d7c03bd28ef8e7283176381'),
            (376936, 'f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609')):
        return raw, None
    import importlib.util
    relative = Path("tools/current114_provenance.py")
    code = _source(c, relative)
    need((len(code), _sha(code)) == (135778, '0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065'),
         "exact current114 complete-source qualification author")
    spec = importlib.util.spec_from_file_location("outer_actual114_controller_lineage", c.root / relative)
    proof114 = importlib.util.module_from_spec(spec)
    exec(compile(code, str(c.root / relative), "exec"), proof114.__dict__)
    for dependency in proof114.sources():
        c.file(_ref(dependency), "source")
    current111, lineage114 = proof114.production(raw, str(PKG / "LocalTaskController.java"))
    relative111 = Path("tools/current111_controller_qualification.py")
    code111 = _source(c, relative111)
    need((len(code111), _sha(code111)) == (19340, 'f3e98565355e7159bb35e6d2d682b3525ba356c0d2491a73d1c8b703608975e1'),
         "exact current111 complete-controller qualification author")
    spec111 = importlib.util.spec_from_file_location("outer_actual111_controller_lineage", c.root / relative111)
    proof111 = importlib.util.module_from_spec(spec111)
    exec(compile(code111, str(c.root / relative111), "exec"), proof111.__dict__)
    qualified108, lineage111 = proof111.predecessor(current111)
    need(lineage114["proof_copy_only"] is True and lineage114["whole_inverse_verified"] is True
         and lineage114["whole_roundtrip_verified"] is True and lineage114["historical_source_compiled"] is False
         and lineage111["proof_copy_only"] is True and lineage111["whole_source_inverse_verified"] is True
         and lineage111["whole_source_roundtrip_verified"] is True
         and lineage111["historical_controller_compiled"] is False
         and lineage111["historical_controller_executed"] is False,
         "complete current114/111 proof-copy chain, no historical execution")
    return qualified108, {"actual114": lineage114, "actual111": lineage111}


def _current086_ordinary_guard(c):
    # Keep the installed085 guard pin as a whole-source qualification only.
    import importlib.util
    hp=Path("tests/source086-qualification/predecessor.py")
    dp=Path("tests/source086-qualification/source-splices.json")
    helper=_source(c,hp);data=_source(c,dp)
    need((len(helper),_sha(helper))==(2450,'bbc31e226dd8dc385596744149305bed5f204686112bd8f17f5aa244696f7b6f')
         and (len(data),_sha(data))==(54537,"4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b"),
         "exact reviewed086 guard qualification source required")
    spec=importlib.util.spec_from_file_location("ordinary086_source_proof",c.root/hp)
    proof=importlib.util.module_from_spec(spec);exec(compile(helper,str(c.root/hp),"exec"),proof.__dict__)
    current=_source(c,PKG/"LocalTaskController.java")
    qualified,actual114_lineage=_actual114_controller_prefix(c,current)
    previous,qualification=proof.predecessor(qualified,"LocalTaskController")
    need(qualification["proof_copy_only"]and qualification["whole_round_trip_verified"],
         "whole086 guard proof roundtrip")
    extractor=Path("tests/observation-diagnostics/run_host.py")
    code=_source(c,extractor)
    spec=importlib.util.spec_from_file_location("ordinary086_complete_member_reader",c.root/extractor)
    reader=importlib.util.module_from_spec(spec);exec(compile(code,str(c.root/extractor),"exec"),reader.__dict__)
    anchor="    static void requireLfm3VlToolsSelection("
    prior=reader.body(previous.decode("utf-8"),anchor).encode("utf-8")
    need(dict(bytes=len(prior),sha256=_sha(prior))==CURRENT_GUARD,
         "complete installed085 guard must still match the original pin")
    actual=reader.body(current.decode("utf-8"),anchor).encode("utf-8")
    return dict(bytes=len(actual),sha256=_sha(actual))


def _ordinary(c, path, raw, v):
    need(v.get("schema") == "hepta.xiaomi-ordinary-preview.full-host.v1" and v.get("all_pass") is True
         and v.get("phone_operations") == 0 and v.get("model_inference") is False
         and v.get("business_verified") is False and v.get("inputs_before") == v.get("inputs_after")
         and v.get("parent_classes") == v.get("parent_classes_after")
         and v.get("original083_classes_reused") is False and v.get("current_source_equivalence_required") is True
         and v.get("current_complete_guard") == _current086_ordinary_guard(c)
         and all(v.get(k) is True for k in ("ui_test_inverse_verified","host_model_assets_and_android_IO",
             "actual_full_Controller_and_Goal_compiled","exact_runtime_profile_ui_transactions_executed",
             "current_Service_owner_executed"))
         and (v.get("navigation_case_count"),v.get("navigation_assertions")) == (25,117)
         and (v.get("ordinary_case_count"),v.get("ordinary_assertions")) == (9,69)
         and (v.get("ui_case_count"),v.get("ui_assertions")) == (14,197)
         and (v.get("home_case_count"),v.get("home_assertions")) == (38,372),
         "actual ordinary preview production/IO boundary or exact cases differ")
    need(set(v["current_receipt_sources"]) == {"ui","sampling","task","navigation"}
         and all(x == str(c.root) for x in v["current_receipt_sources"].values()),
         "ordinary gate dependencies must compile this canonical source")
    c.admit_exact(OCR_ABI)
    _ordinary119_lifetime_fixture(c,v)
    compiled_historical_ports=_navigation_platform_ports(c, v)
    # Original navigation cases include precisely the historical layout already
    # admitted by the unchanged 083 scope; never use it as current production.
    c.rows(v["inputs_before"], historical=True)
    _commands(c, v["commands"], [
        "compile-complete-current-navigation","original-navigation-cases","ordinary-navigation-cases",
        "compile-full-current-controller","compile-ui-current-guard","normal-ui-transactions",
        "compile-home-current-owner","normal-home-scope-cases"])
    ui = _child(c, v["parent_ui"], c.out/"xiaomi-vl-automatic/RESULT.json", "all_pass")
    sampling = _child(c, v["parent_sampling"], c.out/"xiaomi-home-initial-sampling/RESULT.json", "all_pass")
    completion = _child(c, v["parent_full_controller"], c.out/"task-completion/RESULT.json", "passed")
    need(ui.get("source085_current_guard",{}).get("actual_current_guard_compiled") is True
         and sampling.get("case_count") == 66 and sampling.get("assertions") == 870
         and completion.get("schema") == "hepta.task-completion-host.v1"
         and all(type(s.get("exit_code")) is int and s["exit_code"] == 0 for s in completion["stages"]),
         "ordinary preview requires the actual current UI/sampling/full-controller gates")
    _classes(c, v["parent_classes"], c.out/"task-completion/classes")
    for name, required in (
        ("compile-full-current-controller", ["NativeAppGoal","NativeXiaomiDetailScroll","LocalTaskController"]),
        ("compile-complete-current-navigation", ["NativeAppSession","NativeXiaomiPreviewNavigation","NativeAppGoal"])):
        command = next(x for x in v["commands"] if x["name"] == name)
        _compiled(c, command["argv"], v["inputs_before"], [PKG/(n+".java") for n in required])
    for key, name, count, assertions in (
        ("navigation_result","navigation-cases/CASES.json",25,117),
        ("ordinary_result","normal-cases/RESULT.json",9,69),
        ("ui_result","ui-cases/RESULT.json",14,197),
        ("home_result","HOME-CASES.json",38,372)):
        value = _child(c, v[key], path.parent/name, "all_pass")
        cases = value["cases"]
        need((len(cases) if type(cases) is list else cases) == count
             and value.get("assertions") == assertions,
             "ordinary actual case/result accounting differs: "+key)
        if type(cases) is list:
            need(all(row.get("passed") is True for row in cases), "ordinary case was not passed")
    _source(c, PKG/"HeptaAccessibilityService.java")
    _source(c, Path("tests/native-xiaomi-ordinary-preview/XiaomiOrdinaryVisualAutoHostTest.java"))
    return c.summary(path, raw, navigation_cases=25, navigation_assertions=117, exact_historical_platform_ports=compiled_historical_ports,
                     current114_client_compiler_proof=getattr(c,"current114_navigation_compiler_proof",None),
                     ordinary_cases=9, ordinary_assertions=69, ui_cases=14, ui_assertions=197,
                     home_cases=38, home_assertions=372, orders_submitted=False, phone_business_verified=False)

def ordinary(root, out, java_home, json_jar, source_inputs):
    return _ordinary(*_start(2, root, out, java_home, json_jar, source_inputs))

def _refusal(c, path, raw, v):
    need(v.get("schema") == "hepta.xiaomi085.screenshot-refusal-focused.v1" and v.get("all_pass") is True
         and v.get("phone_operations") == 0 and v.get("model_executed") is False
         and v.get("business_verified") is False and v.get("actual27_request_still_failed") is True
         and v.get("actual27_post_screenshot_census_available") is False
         and v.get("production_acceptance_or_deadline_changed") is False
         and v.get("source_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("input_before") == v.get("input_after") and v.get("tools_before") == v.get("tools_after")
         and v.get("case_count") == 48 and v.get("assertions") == 465
         and v.get("new_cases") == 10 and v.get("original_cases_count") == 38
         and v.get("host_io_fixture_extended") is True and v.get("complete_real_census_carrier_executed") is True
         and v.get("complete_current_sampling_source_required") is True
         and v.get("duplicate_refusal_helpers_inserted") is False
         and v.get("current_diagnostic_carrier_replaced_value_port") is True,
         "actual refusal diagnostics boundary or complete48 cases differ")
    c.admit_exact(REFUSAL_ACTUAL)
    matches = [_host_inputs.logical_ref(r) for r in v["input_before"] if _host_inputs.logical_ref(r)["path"] == REFUSAL_ACTUAL["path"]]
    need(matches == [REFUSAL_ACTUAL], "exact original083 failure census required, never a new capture claim")
    c.rows(v["input_before"]);c.rows(v["tools_before"])
    _commands(c, v["commands"], ["compile","refusal-cases","original-38-sampling-cases"])
    parent = _child(c, v["parent_gate"], c.out/"xiaomi-home-initial-sampling/RESULT.json", "all_pass")
    need(parent.get("case_count") == 66 and parent.get("assertions") == 870,
         "same canonical current sampling producer required")
    new = _child(c, v["refusal_cases"], path.parent/"REFUSAL-CASES.json", "all_pass")
    old = _child(c, v["original_cases"], path.parent/"ORIGINAL-SAMPLING-CASES.json", "all_pass")
    need(new.get("case_count") == 10 and new.get("assertions") == 93
         and len(new.get("cases", [])) == 10 and all(r.get("passed") is True for r in new["cases"])
         and old.get("cases") == 38 and old.get("assertions") == 372
         and len(old.get("results", [])) == 38 and all(r.get("passed") is True for r in old["results"]),
         "new10 and original38 executable assertions differ")
    anchors = [
        "    private static final class ObservationProduct",
        "    private Map<String,Object> nativeXiaomiHomePair(",
        "    private void processScreenshot(",
        "    private static Map<String,Object> rejectXiaomiHomePair(",
        "    private void recordXiaomiHomeScreenshotRefusal(",
        "    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(",
    ]
    need([r.get("anchor") for r in v["current_complete_service_members"]] == anchors
         and all(type(r.get("bytes")) is int and r["bytes"] > 0 and
                 re.fullmatch("[0-9a-f]{64}", r.get("sha256","")) for r in v["current_complete_service_members"]),
         "complete actual Service producer/refusal/census members required")
    _source(c, PKG/"HeptaAccessibilityService.java")
    _source(c, PKG/"ObservationDiagnostics.java")
    return c.summary(path, raw, new_cases=10, original_cases=38, assertions=465,
                     actual083_request_remains_failed=True, actual_post_screenshot_census_available=False,
                     phone_business_verified=False)

def refusal(root, out, java_home, json_jar, source_inputs):
    return _refusal(*_start(3, root, out, java_home, json_jar, source_inputs))

def _ocr(c, path, raw, v):
    need(v.get("schema") == "hepta.calendar-ocr85.host-binding-gate.v1" and v.get("all_pass") is True
         and v.get("phone_operations") == 0 and v.get("android_execution") is False
         and v.get("model_execution") is False and v.get("actual_phone_image") is True
         and v.get("actual_host_ocr_source") is True and v.get("synthetic_lifecycle_clocks") is True
         and v.get("source_inputs_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("controller_source_check_only") == dict(full_inverse_verified=True,
             original_offer_before_ocr=True, real_model_after_ocr=True, full_controller_compiled_here=False),
         "actual OCR binding/cancellation gate or qualification scope differs")
    c.rows(v["source_inputs"], "source");c.rows(v["tools"])
    _commands(c, v["stages"], ["compile","replay"], label="label", argv_key="command")
    _compiled(c, v["stages"][0]["command"], v["source_inputs"],
              [PKG/"NativeCalendarOcrEvidence.java",PKG/"NativeCalendarOcrCancellation.java",
               Path("tests/native-calendar-local-ocr/NativeCalendarOcrEvidenceHostTest.java")])
    _classes(c, v["classes"], path.parent/"classes")
    replay = json.loads(c.file(v["stages"][1]["stdout"], "output"))
    need(replay == v["replay"] and replay.get("passed") is True
         and replay.get("case_count") == 29 and replay.get("assertions") == 128
         and len(replay.get("cases", [])) == 29 and len(set(replay["cases"])) == 29
         and replay.get("actual_host_readings") == 14 and replay.get("phone_operations") == 0
         and replay.get("model_execution") is False and replay.get("android_execution") is False
         and replay.get("synthetic_lifecycle_clocks") is True,
         "complete actual OCR executable stdout differs")
    observation = replay["actual_bound_observation"]
    need(observation.get("schema") == "hepta.native-calendar-local-ocr.v1"
         and observation.get("image_sha256") == "b4477e6c0f1b27da509d767f20738fd2f3c631d8fca9d45f8f1f24970fa9eaf1"
         and (observation.get("image_width"),observation.get("image_height")) == (1224,465)
         and len(observation.get("text_boxes", [])) == 14
         and observation.get("untrusted_observation_data") is True
         and observation.get("local_only") is True
         and all(observation.get(k) is False for k in (
             "external_model_used","requested_day_disclosed","score_is_correctness_proof",
             "date_arithmetic_performed","grid_answer_synthesized","model_response_synthesized",
             "grants_dispatch_authority")),
         "OCR remains untrusted exact-image evidence, never a grid answer or action")
    proof = v.get("source085_qualification", {})
    controller = _source(c, PKG/"LocalTaskController.java")
    # The current086 Controller is qualified through the exact reviewed Gemma
    # inverse before the original085 OCR-component proof. Both copies are only
    # provenance checks; this gate compiles the two current OCR classes above.
    import importlib.util
    hp=Path("tests/source086-qualification/predecessor.py")
    dp=Path("tests/source086-qualification/source-splices.json")
    helper=_source(c,hp);data=_source(c,dp)
    need((len(helper),_sha(helper))==(2450,'bbc31e226dd8dc385596744149305bed5f204686112bd8f17f5aa244696f7b6f')
         and (len(data),_sha(data))==(54537,"4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b"),
         "exact reviewed086 OCR qualification source required")
    spec=importlib.util.spec_from_file_location("ocr086_complete_source_proof",c.root/hp)
    qualifier=importlib.util.module_from_spec(spec)
    exec(compile(helper,str(c.root/hp),"exec"),qualifier.__dict__)
    controller,actual114_lineage=_actual114_controller_prefix(c,controller)
    if actual114_lineage is not None:
        need(v.get("actual114_controller_qualification")==actual114_lineage["actual114"]
             and v.get("actual111_controller_qualification")==actual114_lineage["actual111"],
             "independent full current114/111 OCR producer proof differs")
    controller,current086_proof=qualifier.predecessor(controller,"LocalTaskController")
    need(v.get("source086_qualification")==current086_proof,
         "complete current086 OCR source proof differs")
    need(proof.get("source_path") == str(PKG/"LocalTaskController.java")
         and proof.get("current") == dict(bytes=len(controller),sha256=_sha(controller))
         and proof.get("target") == "ocr_component"
         and all(proof.get(k) is True for k in ("whole_source_inverse_verified","whole_round_trip_verified",
                    "proof_copy_only","current_source_execution_required")),
         "complete current085 OCR component source qualification missing")
    return c.summary(path, raw, cases=29, assertions=128, actual_saved_host_readings=14,
                     android_ocr_executed=False, calendar_date_selection_verified=False)

def ocr(root, out, java_home, json_jar, source_inputs):
    return _ocr(*_start(4, root, out, java_home, json_jar, source_inputs))
