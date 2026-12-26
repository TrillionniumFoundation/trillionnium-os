#!/usr/bin/env python3
'Compare a complete local rebuild with the actual frozen public 992-r1 outputs.'
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import sys
import zipfile

sys.dont_write_bytecode = True
_helper_path = Path(__file__).resolve().with_name("verify_public_source.py")
_helper_spec = importlib.util.spec_from_file_location('hepta992_public_source', _helper_path)
if _helper_spec is None or _helper_spec.loader is None:
    raise RuntimeError("source verifier unavailable")
_helper = importlib.util.module_from_spec(_helper_spec)
_helper_spec.loader.exec_module(_helper)
load, need, pin, relative, verify = (_helper.load, _helper.need, _helper.pin,
                                   _helper.relative, _helper.verify)


def members(path):
    result = {}
    with zipfile.ZipFile(path) as archive:
        names = archive.namelist()
        need(len(names) == len(set(names)), "duplicate archive member")
        for member in archive.infolist():
            if member.is_dir():
                continue
            relative(member.filename)
            raw = archive.read(member)
            result[member.filename] = {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}
    return result


def compare(root, result_path):
    root, result_path = root.resolve(strict=True), result_path.resolve(strict=True)
    scope = verify(root)
    need(scope["version_code"] == 992 and scope["source_count"] == 860
         and scope["java_source_count"] == 571, 'final992 source required')
    expected_path = root / 'EXPECTED-BUILD-OUTPUTS992.json'
    expected = load(expected_path)
    original = load(root / 'PUBLIC-BUILD-RESULT992.json')
    need(original["passed"] is True and original["version_code"] == 992
         and pin(expected_path) == original["output_pins"], "original actual output record differs")
    need(expected["source_manifest"] == pin(root / "PUBLIC-SOURCE-MANIFEST.json")
         and expected["build_identity"] == pin(root / "EXPECTED-PUBLIC-BUILD-IDENTITY.json")
         and expected["application_classes"] == pin(root / "EXPECTED-APPLICATION-CLASSES.json"),
         "expected outputs must bind current source, identity and class inventory")
    result = load(result_path)
    built = result_path.parent
    outputs_path, inputs_path = built / "BUILD-OUTPUT-PINS.json", built / "BUILD-INPUTS.json"
    need(result["schema"] == "hepta.successor-initial-build.v1" and result["passed"] is True
         and result["version_code"] == 992 and result["source_scope"] == scope
         and result["source_parent_version"] == 991 and result["compile_lineage_parent_version"] == 629,
         "complete fresh successor build required")
    names = ["javac", "d8", "aapt-compile", "aapt-link", "zipalign", "alignment", "badging", "permissions"]
    need([step["name"] for step in result["steps"]] == names
         and all(step["exit_code"] == 0 for step in result["steps"]), "eight actual build steps required")
    need(pin(outputs_path) == result["output_pins"] and pin(inputs_path) == result["build_inputs"],
         "actual build records changed")
    inputs = load(inputs_path)
    for name in ("PUBLIC-SOURCE-MANIFEST.json", "EXTERNAL-INPUTS.json", "EXPECTED-PUBLIC-BUILD-IDENTITY.json",
                 "parent629/PUBLIC-SOURCE-MANIFEST.json", "parent629/EXTERNAL-INPUTS.json",
                 "parent629/EXPECTED-APPLICATION-CLASSES.json", "build/build_successor.py",
                 "build/verify_public_source.py", "VERSION-RESERVATION.json", "NATIVE-ADDITIONS.json", "SOURCE-DELTA.json",
                 "parent991/PUBLIC-SOURCE-MANIFEST.json", "parent991/EXTERNAL-INPUTS.json",
                 "parent991/BUILD-RESULT.json", "parent991/BUILD-OUTPUT-PINS.json",
                 "parent991/APPLICATION-CLASSES.json"):
        path = root / name
        need(inputs.get(str(path)) == pin(path), "rebuild did not bind current input: " + name)
    actual = load(outputs_path)
    need(actual == expected and pin(outputs_path) == pin(expected_path), "rebuilt output identities differ")
    jar = built / "compiled-app.jar"
    class_inventory = built / "APPLICATION-CLASSES.json"
    dex = built / "dex/classes.dex"
    apk = built / result["unsigned_apk_name"]
    need(pin(jar) == expected["compiled_app"] == result["compiled_app"]
         and pin(class_inventory) == expected["application_classes"]
         and pin(dex) == expected["application_dex"]
         and pin(apk) == expected["unsigned_apk"] == result["unsigned_apk"], "actual output files differ")
    classes = load(root / "EXPECTED-APPLICATION-CLASSES.json")
    need(members(jar) == classes == load(class_inventory) and len(classes) == 2560,
         "complete application class inventory differs")
    need(members(built / "resources.apk") == expected["compiled_resources"], "compiled resources differ")
    payload = members(apk)
    need(payload == expected["unsigned_apk_payload"] and len(payload) == 104,
         "complete public unsigned payload differs")
    runtime = load(root / "EXTERNAL-INPUTS.json")["runtime_members"]
    need(len(runtime) == 99, "complete actual991 runtime cohort required")
    need(all(payload.get(name) == value for name, value in runtime.items()), "inherited runtime changed")
    native = {name: value for name, value in payload.items() if name.endswith(".so")}
    need(len(native) == 77 and all(runtime.get(name) == value for name, value in native.items()),
         "native cohort changed")
    return {"schema": 'hepta992.public-rebuild-comparison.v1', "passed": True,
            "version_code": 992, "source_manifest": pin(root / "PUBLIC-SOURCE-MANIFEST.json"),
            "expected_outputs": pin(expected_path), "actual_outputs": pin(outputs_path),
            "original_build_result": pin(root / 'PUBLIC-BUILD-RESULT992.json'),
            "rebuild_result": pin(result_path), "compiled_app": pin(jar), "unsigned_apk": pin(apk),
            "source_count": 860, "java_source_count": 571, "class_count": len(classes),
            "payload_members": len(payload), "native_members_unchanged": len(native),
            "complete_output_identity_equal": True, "phone_operations": 0, "model_executions": 0,
            "signed_by_this_comparison": False, "installed_by_this_comparison": False,
            "business_qualified": False, "historical_qualification_relabelled": False}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument("--build-result", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    need(not args.out.exists(), "new comparison report required")
    report = compare(args.root, args.build_result)
    with args.out.open("x", encoding="utf-8") as stream:
        json.dump(report, stream, ensure_ascii=False, sort_keys=True, indent=2)
        stream.write("\n")
    print(json.dumps(report, ensure_ascii=False, sort_keys=True))


if __name__ == "__main__":
    main()
