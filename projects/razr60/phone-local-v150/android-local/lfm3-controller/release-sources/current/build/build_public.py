#!/usr/bin/env python3
"""Build the public Java/DEX and unsigned APK only after complete owner outputs are bound."""
import argparse
import importlib.util
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import struct
import sys
import time
import zipfile

sys.dont_write_bytecode = True
_helper_path = Path(__file__).resolve().with_name("verify_public_source.py")
_helper_spec = importlib.util.spec_from_file_location("hepta_public_source_check", _helper_path)
if _helper_spec is None or _helper_spec.loader is None:
    raise RuntimeError("public source verifier is unavailable")
_helper = importlib.util.module_from_spec(_helper_spec)
_helper_spec.loader.exec_module(_helper)
load, need, pin, relative, verify = (_helper.load, _helper.need, _helper.pin,
                                   _helper.relative, _helper.verify)

TOOLS = {"java", "javac", "d8", "aapt2", "zipalign"}
ORDER = ["json-20240303.jar", "android.jar", "kotlin-stdlib-2.1.0.jar", "annotations-23.0.0.jar", "onnxruntime-android-1.21.1.jar", "compile-only-window-infos.jar", "ocr-dex-derived-host-only.jar", "opencv-dex-derived-host-only.jar"]
FIXED_TIME = (1980, 1, 1, 0, 0, 0)


def dump(path, value):
    with path.open("x", encoding="utf-8") as f:
        json.dump(value, f, ensure_ascii=False, sort_keys=True, indent=2)
        f.write("\n")


def checked(path, expected):
    path = Path(path).absolute()
    need(pin(path) == expected, "external input pin differs: " + path.name)
    return path


def zmap(path):
    with zipfile.ZipFile(path) as z:
        need(len(z.namelist()) == len(set(z.namelist())), "duplicate archive member")
        out = {}
        for item in z.infolist():
            if item.is_dir():
                continue
            relative(item.filename)
            raw = z.read(item)
            out[item.filename] = {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}
        return out


def put(z, name, raw):
    relative(name)
    item = zipfile.ZipInfo(name, FIXED_TIME)
    item.external_attr = 0o100644 << 16
    z.writestr(item, raw, compress_type=(zipfile.ZIP_STORED if name == "resources.arsc" else zipfile.ZIP_DEFLATED), compresslevel=9)


ADDITIONS991 = {'lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so': {'bytes': 137848, 'sha256': '8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651'}}


def build(args):
    root = Path(__file__).resolve().parents[1]
    scope = verify(root)
    manifest = load(root / "PUBLIC-SOURCE-MANIFEST.json")
    lock = load(root / "EXTERNAL-INPUTS.json")
    need(lock.get("complete_owner_build_bound") is True, "successor owner build pins are pending; do not build this draft")
    version_code, version_name = manifest["version_code"], manifest["version_name"]
    need(version_code == 994 and version_name == "0.994.0-local-bg-litert", "exact public 994 release")
    need(lock["schema"] == "hepta.public-successor.external-inputs.v1"
         and lock["version_code"] == version_code and lock["version_name"] == version_name, "external manifest version")
    config = load(args.config)
    need(set(config) == {"tools", "compiler_dependencies"} and set(config["tools"]) == set(lock["tools"]) == TOOLS, "closed tool set")
    need(set(config["compiler_dependencies"]) == set(lock["compiler_dependencies"]) == set(ORDER)
         and lock["compiler_order"] == ORDER, "exact compiler dependency order")
    tools = {name: checked(config["tools"][name], row) for name, row in lock["tools"].items()}
    deps = {name: checked(config["compiler_dependencies"][name], row) for name, row in lock["compiler_dependencies"].items()}
    need(set(lock["tool_runtime_libraries"]) == {"lib64/libc++.so"}, "exact HOST zipalign runtime")
    tool_runtime = {name: checked(tools["zipalign"].parent / relative(name), row)
                    for name, row in lock["tool_runtime_libraries"].items()}
    runtime = lock["runtime_members"]
    need(isinstance(runtime, dict) and runtime and "classes2.dex" in runtime, "dependency runtime required")
    for name, row in runtime.items():
        relative(name)
        need(name not in {"classes.dex", "AndroidManifest.xml", "resources.arsc", "assets/hepta-build-identity.json"}
             and not name.startswith(("META-INF/", "res/", "assets/litert021-qualification/"))
             and not {"sessions", "fixtures", "provenance", "screenshots"}.intersection(Path(name).parts), "runtime cannot replace production or import private fixtures")
        checked(args.runtime_root / name, row)
    native = {n: row for n, row in runtime.items() if n.endswith(".so")}
    additions = lock["native_addition_members"]
    need(additions == {}, "994 has no added native member")
    need(lock["native_parent_manifest"] == "NATIVE-RUNTIME-CLOSURE993.json"
         and lock["native_parent_manifest_pin"] == {'bytes': 25190, 'sha256': '774b44f50faef9613d609e9a28333c86a13693a82e3f8aab434c069b563b64ac'},
         "fixed published993 complete native parent pin")
    parent_manifest = checked(root / "NATIVE-RUNTIME-CLOSURE993.json", lock["native_parent_manifest_pin"])
    parent_native = load(parent_manifest)
    need(parent_native["schema"] == "hepta.public993.native77-inheritance.v1"
         and type(parent_native["version_code"]) is int and parent_native["version_code"] == 993
         and parent_native["passed"] is True and parent_native["native_member_count"] == 77
         and parent_native["runtime_member_count"] == 99
         and parent_native["added"] == parent_native["changed"] == parent_native["removed"] == {}
         and len(parent_native["native_members"]) == 77 and native == parent_native["native_members"],
         "direct993 complete77 native bytes retained")
    need(lock["native_closure_manifest"] == "NATIVE-RUNTIME-CLOSURE994.json", "exact current native closure")
    closure_manifest = checked(root / "NATIVE-RUNTIME-CLOSURE994.json", lock["native_closure_manifest_pin"])
    closure = load(closure_manifest)
    need(closure["schema"] == "hepta.public994.native77-inheritance.v1" and closure["passed"] is True
         and type(closure["version_code"]) is int and closure["version_code"] == 994
         and type(closure["source_parent_version"]) is int and closure["source_parent_version"] == 993
         and closure["native_member_count"] == 77 and closure["runtime_member_count"] == 99
         and closure["added"] == closure["changed"] == closure["removed"] == {}
         and closure["native_members"] == closure["parent_native_members"] == native
         and closure["parent_source_manifest"] == parent_native["source_manifest"]
         and closure["parent_compiled_app"] == parent_native["compiled_app"]
         and closure["parent_unsigned_apk"] == parent_native["unsigned_apk"]
         and closure["source_manifest"] == pin(root / "PUBLIC-SOURCE-MANIFEST.json")
         and closure["compiled_app"] == lock["owner_complete_jar"]
         and closure["unsigned_apk"] == lock["owner_complete_unsigned_apk"],
         "current994 complete native closure and parent/artifact binding")
    need({n: native.get(n) for n in ADDITIONS991} == ADDITIONS991,
         "historical isolated GDN1 OPLOWER0 diagnostic worker unchanged")
    need(lock["current_native_parent_version"] == 993 and lock["current_native_retained"] == 77
         and lock["current_native_added"] == 0 and lock["current_native_replaced"] == 0,
         "994 direct native inheritance metadata")
    need(len(native) == 77 and sum(n.startswith("lib/") for n in native) == 73
         and set(n for n in native if n.startswith("assets/")) == {
             "assets/litert021/native/libLiteRt.so", "assets/litert021/native/libLiteRtClGlAccelerator.so",
             "assets/litert021/native/liblitert_jni.so", "assets/litert021/native/liblitertlm_jni.so"}, "complete73 lib plus4 LiteRT native cohort")
    need({n: native.get(n) for n in (
             "lib/arm64-v8a/libhepta_mini47_lease_probe.so", "lib/arm64-v8a/libhepta_mini47_retire.so")} == {
             "lib/arm64-v8a/libhepta_mini47_lease_probe.so": {"bytes": 33480, "sha256": "147653ad86bc17314d093e9d78a860893867d231f79b77ddc95b500909eb7c34"},
             "lib/arm64-v8a/libhepta_mini47_retire.so": {"bytes": 64656, "sha256": "5d3071d10245e63121242ef8f1c94b5174a848561fcbfe3d18442d53e0233a2b"}},
         "fixed two passive native additions")
    expected_classes = load(root / "EXPECTED-APPLICATION-CLASSES.json")
    need(expected_classes and all(n.endswith(".class") for n in expected_classes), "class-only expected inventory")
    expected_identity = checked(root / "EXPECTED-PUBLIC-BUILD-IDENTITY.json", lock["expected_public_identity"]).read_bytes()
    expected_public = pin(root / "PUBLIC-SOURCE-MANIFEST.json")
    metadata = [root / "PUBLIC-SOURCE-MANIFEST.json", root / "EXTERNAL-INPUTS.json",
                root / "EXPECTED-APPLICATION-CLASSES.json", root / "EXPECTED-PUBLIC-BUILD-IDENTITY.json", Path(__file__).resolve(),
                Path(__file__).resolve().parent / "verify_public_source.py", parent_manifest, closure_manifest]
    input_refs = {str(p): pin(p) for p in [*metadata, *tools.values(), *tool_runtime.values(), *deps.values(), *(args.runtime_root / n for n in runtime)]}
    out = args.out.absolute()
    need(not out.exists() and root not in out.parents and out not in root.parents, "fresh output outside source required")
    out.mkdir(parents=True, mode=0o700)
    (out / "tmp").mkdir()
    report = {"schema": "hepta.public-explicit-input.build.v1", "passed": False, "signed": False, "installed": False,
              "model_executions": 0, "phone_operations": 0, "source_scope": scope, "steps": [],
              "private_qualification_assets_included": False, "owner_apk_reproduced": False}
    env = dict(os.environ)
    for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS", "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH", "HEPTA_APK_SIGN_PASSWORD"):
        env.pop(key, None)
    env.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC", TMPDIR=str(out / "tmp"), SOURCE_DATE_EPOCH="315532800")

    def run(label, argv):
        began = time.monotonic()
        proc = subprocess.run(list(map(str, argv)), stdin=subprocess.DEVNULL, env=env, capture_output=True, timeout=600)
        for suffix, raw in (("stdout", proc.stdout), ("stderr", proc.stderr)):
            with (out / (label + "." + suffix)).open("xb") as f:
                f.write(raw)
        report["steps"].append({"name": label, "exit_code": proc.returncode, "seconds": time.monotonic()-began,
            "stdout": pin(out / (label + ".stdout")), "stderr": pin(out / (label + ".stderr"))})
        need(proc.returncode == 0, label + " failed; read original local stderr")
        return proc.stdout

    try:
        source = root / "source"
        classes = out / "classes"
        classes.mkdir()
        java = [source / n for n in sorted(manifest["files"]) if n.startswith("src/") and n.endswith(".java")]
        run("javac", [tools["javac"], "--release", "8", "-proc:none", "-implicit:none", "-sourcepath", "", "-encoding", "UTF-8",
                      "-cp", os.pathsep.join(str(deps[n]) for n in ORDER), "-d", classes, *java])
        jar = out / "compiled-app.jar"
        with zipfile.ZipFile(jar, "x") as z:
            for path in sorted(classes.rglob("*.class")):
                put(z, path.relative_to(classes).as_posix(), path.read_bytes())
        need(zmap(jar) == expected_classes, "qualified owner production class members differ")
        need(pin(jar) == lock["owner_complete_jar"], "complete qualified owner JAR bytes differ")
        dump(out / "APPLICATION-CLASSES.json", zmap(jar))
        dex = out / "dex"
        dex.mkdir()
        argv = [tools["java"], "-Xmx768m", "-cp", tools["d8"], "com.android.tools.r8.D8", "--release", "--min-api", "30", "--lib", deps["android.jar"], "--output", dex]
        for name in ORDER:
            if name not in ("android.jar", "json-20240303.jar"):
                argv += ["--classpath", deps[name]]
        run("d8", argv + [jar])
        need(sorted(p.name for p in dex.iterdir()) == ["classes.dex"] and pin(dex / "classes.dex") == lock["expected_application_dex"], "qualified owner application DEX differs")
        run("aapt-compile", [tools["aapt2"], "compile", "--dir", source / "res", "-o", out / "resources.zip"])
        run("aapt-link", [tools["aapt2"], "link", "-I", deps["android.jar"], "--manifest", source / "AndroidManifest.xml", "-o", out / "resources.apk", "--debug-mode", out / "resources.zip"])
        resources = zmap(out / "resources.apk")
        need(resources == lock["expected_resources"], "qualified owner manifest/resource bytes differ")
        identity_inputs = {n: row["sha256"] for n, row in manifest["files"].items()}
        for n, row in runtime.items():
            if n.startswith("assets/"):
                need(n not in identity_inputs or identity_inputs[n] == row["sha256"], "source/runtime identity collision")
                identity_inputs[n] = row["sha256"]
        source_inputs = [{"path": n, "sha256": digest} for n, digest in identity_inputs.items()]
        identity = {"schema": "hepta.actual-build-inputs.v1", "version_code": version_code,
            "source_inputs": sorted(source_inputs, key=lambda row: row["path"]),
            "build_configuration": {"variant": "diagnostic", "debuggable": True,
                "manifest_source_sha256": manifest["files"]["AndroidManifest.xml"]["sha256"], "aapt2_link_flags": ["--debug-mode"]}}
        identity_raw = (json.dumps(identity, ensure_ascii=True, sort_keys=True, separators=(",", ":")) + "\n").encode()
        need(identity_raw == expected_identity, "fixed public build identity differs")
        unaligned = out / "unaligned.apk"
        need(not (set(resources) & set(runtime)), "resource/runtime collision")
        with zipfile.ZipFile(unaligned, "x") as z, zipfile.ZipFile(out / "resources.apk") as rz:
            for name in sorted(resources):
                put(z, name, rz.read(name))
            for name in sorted(runtime):
                put(z, name, checked(args.runtime_root / name, runtime[name]).read_bytes())
            put(z, "classes.dex", (dex / "classes.dex").read_bytes())
            put(z, "assets/hepta-build-identity.json", identity_raw)
        apk = out / ("hepta-local-" + version_name + "-public-unsigned.apk")
        run("zipalign", [tools["zipalign"], "-p", "4", unaligned, apk])
        run("alignment", [tools["zipalign"], "-c", "-p", "4", apk])
        with zipfile.ZipFile(apk) as packed, apk.open("rb") as stream:
            resource = packed.getinfo("resources.arsc")
            stream.seek(resource.header_offset)
            header = stream.read(30)
            need(len(header) == 30 and header[:4] == b"PK\x03\x04", "resource local ZIP header")
            name_size, extra_size = struct.unpack_from("<HH", header, 26)
            data_offset = resource.header_offset + 30 + name_size + extra_size
            need(resource.compress_type == zipfile.ZIP_STORED and struct.unpack_from("<H", header, 8)[0] == 0
                 and data_offset % 4 == 0, "R+ resource must be stored and 4-byte aligned")
        actual = zmap(apk)
        need(set(actual) == set(resources) | set(runtime) | {"classes.dex", "assets/hepta-build-identity.json"}, "unsigned public payload membership")
        need(all(actual[n] == row for n, row in runtime.items()) and all(actual[n] == row for n, row in resources.items()), "runtime/resource payload differs")
        badging = run("badging", [tools["aapt2"], "dump", "badging", apk]).decode()
        need(re.findall(r"(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [("org.trillionnium.hepta.local", str(version_code), version_name)], "APK version")
        permissions = run("permissions", [tools["aapt2"], "dump", "permissions", apk])
        need(b"android.permission.INTERNET" not in permissions, "unexpected INTERNET permission")
        need(verify(root) == scope and pin(root / "PUBLIC-SOURCE-MANIFEST.json") == expected_public, "source changed during build")
        need(all(pin(Path(path)) == row for path, row in input_refs.items()), "external input changed during build")
        report.update(passed=True, production_classes_equal=True, application_dex_equal=True,
                      compiled_app=pin(jar), unsigned_apk=pin(apk), public_identity_sha256=hashlib.sha256(identity_raw).hexdigest(),
                      native_member_count=77, native_lib_member_count=73, native_asset_member_count=4, dependency_dex_equal=True)
    except Exception as exc:
        report["error"] = type(exc).__name__ + ": " + str(exc)
    dump(out / "RESULT.json", report)
    print(json.dumps({"passed": report["passed"], "result": str(out / "RESULT.json"), "error": report.get("error")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--runtime-root", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    raise SystemExit(build(args))
