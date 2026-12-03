"""Strict read-only qualification of actual116 HOST artifacts and unchanged native112 evidence.

Only the three byte-pinned whole-source lineage inputs are removed from a
detached historical membership view. Every removed byte remains checked against
the full original outer inventory. Original receipts and source files are never
rewritten. Native112 LES evidence remains distinct from historical107 evidence.
"""
from pathlib import Path
import hashlib
import importlib.util
import json
import sys

LINEAGE = {
    "tools/current114_provenance.py": (135778, '0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065'),
    "tests/current114-provenance/SOURCE114-TO111.json": (263360, "ab8a32e2187410fc6f7098cebf07a8550fab06d1852a0d49b06aa81e10beaa42"),
    "tests/current114-provenance/HOST114-TO111.json": (32851, "92f245e3edce3a8a203485c45306c49902d86d445224833946f2a2597ce0c7be"),
}
EVENTS = []


def need(ok, why):
    if not ok:
        raise ValueError("actual114 read-only provenance: " + why)


def pin(raw):
    return dict(bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest())


def read(path, wanted=None):
    path = Path(path)
    need(path.is_absolute() and path.resolve(strict=True) == path and path.is_file()
         and not path.is_symlink() and path.stat().st_nlink == 1,
         "canonical single-link regular input: " + str(path))
    before = path.stat()
    raw = path.read_bytes()
    after = path.stat()
    stamp = lambda s: (s.st_dev, s.st_ino, s.st_size, s.st_mtime_ns, s.st_ctime_ns)
    need(stamp(before) == stamp(after) and len(raw) == before.st_size,
         "input changed during complete read: " + str(path))
    if wanted is not None:
        need(pin(raw) == {k: wanted[k] for k in ("bytes", "sha256")},
             "complete input identity: " + str(path))
    return raw


def ref(path):
    return dict(path=str(path), **pin(read(path)))


def outer_map(outer):
    if isinstance(outer, dict):
        return {k: (v["sha256"] if isinstance(v, dict) else v) for k, v in outer.items()}
    need(type(outer) is list and len({r["path"] for r in outer}) == len(outer),
         "unique complete outer input inventory")
    return {r["path"]: r["sha256"] for r in outer}


def historical_source_view(root, rows, outer, label):
    root = Path(root)
    need(type(rows) is list and len({r["path"] for r in rows}) == len(rows),
         "unique original input rows for " + label)
    bound = outer_map(outer)
    by_path = {r["path"]: r for r in rows}
    additional = []
    for relative, (size, digest) in LINEAGE.items():
        path = str(root / relative)
        wanted = dict(path=path, bytes=size, sha256=digest)
        need(by_path.get(path) == wanted and bound.get(relative) == digest,
             "exact additional source and identical outer input: " + relative)
        read(path, wanted)
        additional.append(wanted)
    names = {r["path"] for r in additional}
    view = [r for r in rows if r["path"] not in names]
    need(len(view) + 3 == len(rows), "only the three pinned proof members may be projected")
    EVENTS.append(dict(kind="three_member_historical_comparison_view", label=label,
                       actual_input_count=len(rows), historical_view_count=len(view),
                       extra_current116_inputs=additional, original_receipt_modified=False,
                       every_additional_input_bound_to_outer_map=True))
    return view


def historical_source_paths(root, paths):
    names = {str(Path(root) / p) for p in LINEAGE}
    need(type(paths) is set and names <= paths, "complete three-member expected path addition")
    return paths - names


def module(path, wanted, name):
    path = Path(path)
    read(path, wanted)
    spec = importlib.util.spec_from_file_location(name, path)
    value = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(value)
    need(Path(value.__file__).resolve(strict=True) == path,
         "module's real origin must remain its actual source file")
    return value


def _pure_public_component(component, runtime):
    """Use the real public verifier in an isolated import set, without processes."""
    names = {Path(p).stem for p in component.PINS if p.endswith(".py")}
    need("verify_mobi047_les_runtime" in names, "pinned public verifier membership")
    previous = {name: sys.modules.get(name) for name in names}
    old_path = list(sys.path)
    try:
        for name in names:
            sys.modules.pop(name, None)
        sys.path.insert(0, str(component.PUBLIC / "tools"))
        source = component.PUBLIC / "tools/verify_mobi047_les_runtime.py"
        verifier = module(source, component.PINS["tools/verify_mobi047_les_runtime.py"],
                          "verify_mobi047_les_runtime")
        sys.modules["verify_mobi047_les_runtime"] = verifier
        result = verifier.qualify_component(component.PUBLIC, runtime)
        imported = []
        for name in sorted(names):
            value = sys.modules.get(name)
            if value is None:
                continue
            path = component.PUBLIC / "tools" / (name + ".py")
            need(Path(value.__file__).resolve(strict=True) == path,
                 "public verifier import must have its real public source origin")
            imported.append(dict(path=str(path), **component.PINS["tools/" + name + ".py"]))
            read(path, imported[-1])
        return json.loads(json.dumps(result, default=str)), imported
    finally:
        sys.path[:] = old_path
        for name, value in previous.items():
            sys.modules.pop(name, None)
            if value is not None:
                sys.modules[name] = value


def native_external_inputs(root, out, proof, outer):
    """Reconsume both real LES verifications and the closed original input set."""
    root, out = Path(root), Path(out)
    directory = out / "mobi047-native-packaging"
    need(proof.get("schema") == "hepta.mobi047.native-host.v2", "actual v2 producer required")
    producer = root / "tools/test_mobi047_native_packaging.py"
    read(producer, dict(bytes=11144, sha256="79021991ef6a56e83ae9ef04ad645955782e21f2659fe4a73e9fdbc2b138dbc8"))
    component = module(root / "tools/current114_mobi_component.py",
                       dict(bytes=8863, sha256="06565771ffd01ee54f5d20747ff819afa59470c1debd06d1495c988615781efc"),
                       "readonly_actual114_component")
    host_inputs = module(root / "tools/host_external_inputs.py",
                         dict(bytes=17366, sha256="7b3efef0c7adb31e08ce780b416c81f0df73d2f5e18329e4fa1705c1832d7394"),
                         "readonly_actual114_host_inputs")
    qualification_inputs = component.source_inputs()
    binding = component.application(root)
    runtime = component.R / "host185-current114-mobi112-runtime-369b-r1"
    actual, imported = _pure_public_component(component, runtime)
    need(actual["schema"] == "hepta.mobi047.les-w8p4h2.current-component.v1"
         and actual["passed"] is True and actual["phone_operations"] == 0
         and actual["actual_compiler_inputs"] == 55 and actual["historical_provenance_inputs"] == 3
         and actual["original_compile_commands"] == 24 and actual["original_failed_status_preserved"] is True
         and actual["model_files_unchanged"] == 43 and actual["runtime_dependencies_unchanged"] == 10
         and len(actual["runtime_members"]) == 11, "complete actual112 current component")
    joins = {}
    for row in actual["current_native_source_inventory"]:
        relative = row["relative"]
        need(read(root / relative, row["current"]) == read(component.PUBLIC / relative, row["current"]),
             "actual current native source equals original compiled source")
        joins[relative] = dict(relative=relative, actual_current_application=ref(root / relative),
                               actual_native_compiler_source=row["current"], whole_bytes_equal=True)
    need(len(joins) == 12, "complete twelve native compiler inputs")
    for row in actual["current_component_sources"]:
        relative = row["relative"]
        need(read(root / relative, row["current"]) == read(component.PUBLIC / relative),
             "exact current five-member LES application join")
    need(len(actual["current_component_sources"]) == 5, "closed LES source lineage set")
    qualified = dict(actual, current116_application_binding=binding,
                     current116_native_source_joins=[joins[k] for k in sorted(joins)],
                     qualification_input_refs=qualification_inputs,
                     old107_component_reinterpreted=False, phone_correctness_qualified=False,
                     android_execution_qualified=False, current_application_sdk_still_required=True)
    component_ref = proof["current112_les_component"]
    need(component_ref["path"] == str(directory / "CURRENT112-LES-COMPONENT.json"),
         "exact original component artifact path")
    need(json.loads(read(component_ref["path"], component_ref)) == qualified,
         "complete original actual component equals fresh pure verification")
    records = proof.get("current_component_verifications")
    need(type(records) is list and len(records) == 2, "both original component verifications")
    for row, label in zip(records, ("component-before", "component-after")):
        need(row["path"] == str(directory / (label + ".json")), "original two verification paths")
        value = json.loads(read(row["path"], row))
        need(set(value) == {"argv", "returncode", "stdout", "stderr", "verification_is_read_only", "phone_operations"}
             and value["argv"] == ["/usr/bin/python3", "-I", "-B", "-c", component.CODE,
                                   str(component.PUBLIC), str(runtime)]
             and type(value["returncode"]) is int and value["returncode"] == 0
             and value["verification_is_read_only"] is True and value["phone_operations"] == 0,
             "exact original isolated qualification command and status")
        for stream in ("stdout", "stderr"):
            need(value[stream]["path"] == str(directory / (label + "." + stream)),
                 "original isolated verification stream path")
        need(read(value["stderr"]["path"], value["stderr"]) == b""
             and json.loads(read(value["stdout"]["path"], value["stdout"])) == actual,
             "both original complete stdout results equal the current pure verifier")
    package_ref = actual["native_package_ready"]
    package = json.loads(read(package_ref["path"], package_ref))
    fixed_members = lambda rows: {r["name"]: {k: r[k] for k in ("name", "bytes", "sha256", "needed")} for r in rows}
    need(fixed_members(package["members"]) == fixed_members(actual["runtime_members"].values())
         and proof["native_completion_receipt_sha256"] == actual["actual_native_completion"]["sha256"]
         and proof["native_package_ready_sha256"] == package_ref["sha256"]
         and proof["original_failed_build_preserved"] is True,
         "complete READY, completion and unchanged failed-prefix join")
    expected_cases = ["real_source_java_model_runtime_and_compiler_pins",
                      "host_headers_and_tls_test_are_exact_patched_upstream_bytes",
                      "62_real_protocol_cases_including_replay_owner_display_and_cancel",
                      "real_controller_full_5000_token_budget_and_terminal_refusal",
                      "actual_tls_272_allocations_272_frees_reuse_growth_failure_overflow"]
    for name in sorted(actual["runtime_members"]):
        expected_cases += ["private_dynamic_contract_" + name, "foreign_abi_dependency_" + name,
                           "external_search_path_" + name]
    expected_cases += ["duplicate_json_members", "nonfinite_json", "actual_pinned_file", "symlink_payload",
                       "hardlinked_payload", "changed_payload", "oversized_payload", "duplicate_java_runtime_member"]
    need(proof.get("cases") == [dict(name=name, passed=True) for name in expected_cases]
         and len(expected_cases) == 46, "all original forty-six native host cases")
    commands = proof["commands"]
    need([r["name"] for r in commands] == ["compile-protocol", "execute-protocol", "compile-controller",
                                          "execute-controller", "compile-tls", "execute-tls"],
         "all six actual native command identities")
    for row in commands:
        need(type(row["returncode"]) is int and row["returncode"] == 0, "actual native command exit0")
        for stream in ("stdout", "stderr"):
            need(row[stream]["path"] == str(directory / (row["name"] + "." + stream)),
                 "actual native stream path")
            read(row[stream]["path"], row[stream])
    need(read(commands[1]["stdout"]["path"]).startswith(b"PASS 62 strict private IPC cases;")
         and read(commands[3]["stdout"]["path"]).startswith(b"PASS controller gate:")
         and b"allocations=272 frees=272 live=0; 136 thread exits" in read(commands[5]["stdout"]["path"]),
         "full executable native case stdout")
    tracked = {root / relative for relative in (
        "native/local-mobi047-runtime-pins.json", "src/org/trillionnium/hepta/local/Mobi047Pins.java",
        "native/owned-generation.inc", "tools/test_mobi047_native_packaging.py",
        "tools/verify_mobi047_runtime.py", "tools/verify_mobi047_prefill512_runtime.py",
        "tools/mobi047_prefill512_source.py", "native/local-mobi047-prefill512-runtime-pins.json",
        "src/org/trillionnium/hepta/local/Mobi047Contract.java", "tools/mobi047_checkpoint0_source.py",
        "tools/mobi047_checkpoint0_source.json", "tools/verify_mobi047_checkpoint0_runtime.py",
        "tools/verify_mobi047_ubatch128_runtime.py")}
    candidate = root / "native/runtime-candidates/mobi047"
    tracked.update(p for p in candidate.rglob("*") if p.is_file()
                   and "__pycache__" not in p.parts and p.suffix != ".pyc")
    fixed_external = {}
    for row in host_inputs.source_refs() + qualification_inputs:
        path = Path(row["path"])
        tracked.add(path)
        if root not in path.parents:
            need(path not in fixed_external or fixed_external[path] == row, "one exact external content identity")
            fixed_external[path] = row
    tracked.update((root / "tools/host_external_proofs").glob("*.py"))
    before = outer_map(outer)
    expected = []
    for path in sorted(tracked):
        row = ref(path)
        if root in path.parents:
            row["path"] = str(path.relative_to(root))
            need(before.get(row["path"]) == row["sha256"], "complete native input also in the original outer map")
        else:
            need(row == fixed_external.get(path), "only the finite exact external refs are admitted")
        expected.append(row)
    need(len(expected) == 507 and len(fixed_external) == 101
         and proof["source_inputs"] == expected, "complete original 406 current and 101 external input set")
    need(component.source_inputs() == qualification_inputs and component.application(root) == binding,
         "native source and complete897 application join unchanged after verification")
    EVENTS.append(dict(kind="actual112_les_component_read_only_requalification",
                       actual185_gate_result=ref(directory / "RESULT.json"), component=component_ref,
                       current_application_production_inputs=897, current_native_inputs=12,
                       current_component_sources=5, original_compiler_inputs=55,
                       original_compile_commands=24, runtime_members=11,
                       current_source_inputs=406, fixed_external_inputs=101,
                       public_verifier_imports=imported, new_native_commands_executed=0,
                       original_failed_build_rewritten=False, historical107_reinterpreted=False))
    return {str(path): row for path, row in fixed_external.items()}
