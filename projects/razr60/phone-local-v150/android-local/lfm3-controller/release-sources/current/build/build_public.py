#!/usr/bin/env python3
"""Build the public584 Java/DEX and unsigned diagnostic APK using explicit pinned inputs."""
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


def build(args):
    root = Path(__file__).resolve().parents[1]
    scope = verify(root)
    manifest = load(root / "PUBLIC-SOURCE-MANIFEST.json")
    lock = load(root / "EXTERNAL-INPUTS.json")
    need(lock["schema"] == "hepta.public584.external-inputs.v1" and lock["version_code"] == 584, "external manifest version")
    config = load(args.config)
    need(set(config) == {"tools", "compiler_dependencies"} and set(config["tools"]) == set(lock["tools"]) == TOOLS, "closed tool set")
    need(set(config["compiler_dependencies"]) == set(lock["compiler_dependencies"]) == set(ORDER)
         and lock["compiler_order"] == ORDER, "exact compiler dependency order")
    tools = {name: checked(config["tools"][name], row) for name, row in lock["tools"].items()}
    deps = {name: checked(config["compiler_dependencies"][name], row) for name, row in lock["compiler_dependencies"].items()}
    runtime = lock["runtime_members"]
    public_assets = lock["public_asset_members"]
    corpus_name = "assets/local-tool-benchmark/corpus.json"
    corpus_pin = {"bytes": 1060, "sha256": "d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8"}
    need(public_assets == {corpus_name: corpus_pin} and manifest["files"].get(corpus_name) == corpus_pin,
         "one exact public synthetic corpus; no private benchmark originals")
    checked(root / "source" / corpus_name, corpus_pin)
    corpus = load(root / "source" / corpus_name)
    need(set(corpus) == {"schema", "kind", "cases"} and corpus["schema"] == "hepta.local-tool-benchmark.input-corpus.v1"
         and corpus["kind"] == "public_synthetic" and [r["id"] for r in corpus["cases"]] == ["notes579", "flight579", "product579", "readonly557"],
         "fixed synthetic diagnostic corpus schema")
    need(not (set(public_assets) & set(runtime)), "public source/runtime asset collision")
    need(isinstance(runtime, dict) and runtime and "classes2.dex" in runtime, "dependency runtime required")
    for name, row in runtime.items():
        relative(name)
        need(name not in {"classes.dex", "AndroidManifest.xml", "resources.arsc", "assets/hepta-build-identity.json"}
             and not name.startswith(("META-INF/", "res/", "assets/litert021-qualification/"))
             and not {"sessions", "fixtures", "provenance", "screenshots"}.intersection(Path(name).parts), "runtime cannot replace production or import private fixtures")
        checked(args.runtime_root / name, row)
    native = {n: p for n, p in runtime.items() if n.endswith(".so")}
    parent, retained = lock["parent_native_members"], lock["retained_native_members"]
    added, replacements = lock["added_native_members"], lock["replaced_native_members"]
    passive = lock["passive_native_members"]
    exact_passive = {
        "lib/arm64-v8a/libhepta_mini47_lease_probe.so": {"bytes": 33480, "sha256": "147653ad86bc17314d093e9d78a860893867d231f79b77ddc95b500909eb7c34"},
        "lib/arm64-v8a/libhepta_mini47_retire.so": {"bytes": 64656, "sha256": "5d3071d10245e63121242ef8f1c94b5174a848561fcbfe3d18442d53e0233a2b"}}
    need(passive == exact_passive and lock["native_maintenance_execution_admitted"] is False,
         "two passive helpers, no maintenance execution authority")
    need(native == lock["native_members"] and len(native) == 73
         and sum(n.startswith("lib/") for n in native) == 69
         and sum(n.startswith("assets/") for n in native) == 4, "exact73 native cohort")
    compact = lambda x: json.dumps(x, ensure_ascii=False, sort_keys=True, separators=(",", ":")).encode()
    need(len(parent) == 60 and hashlib.sha256(compact(parent)).hexdigest() == "41c096a8625cf27f1b643f272461a99c7205b5f60f4efc8a179e87a92c8afc28", "fixed original60")
    need(len(added) == 11 and hashlib.sha256(compact(added)).hexdigest() == "10084a9876c67ed5f15359f60ba547c4555149c7174c258fd0dd05de0c56c4ef", "fixed isolated Mini5 eleven")
    exact = {
        "lib/arm64-v8a/libm510a-common.so": {"bytes": 3910224, "sha256": "50bd60b649b2ed03c5539460b54870657604904f96a4580c082f08381b503145"},
        "lib/arm64-v8a/libhepta_mobi0510_runner.so": {"bytes": 1520472, "sha256": "7748369fa2879d6e8f7caa5ed531ca23ae686794584a0f1b548e788102d161a1"}}
    need(set(replacements) == set(exact) and all(set(p) == {"before", "after"} and p["before"] == parent[n]
         and p["after"] == exact[n] for n, p in replacements.items()), "only reviewed common/runner replacement")
    need(retained == {n: p for n, p in parent.items() if n not in exact} and len(retained) == 58
         and not (set(parent) & set(added)) and not (set(passive) & (set(parent) | set(added)))
         and dict(retained, **exact, **added, **passive) == native, "exact retained58 rebuilt2 isolated11 plus passive2")
    expected_classes = load(root / "EXPECTED-APPLICATION-CLASSES.json")
    need(expected_classes and all(n.endswith(".class") for n in expected_classes), "class-only expected inventory")
    expected_public = pin(root / "PUBLIC-SOURCE-MANIFEST.json")
    metadata = [root / "PUBLIC-SOURCE-MANIFEST.json", root / "EXTERNAL-INPUTS.json",
                root / "EXPECTED-APPLICATION-CLASSES.json", Path(__file__).resolve(),
                Path(__file__).resolve().parent / "verify_public_source.py"]
    input_refs = {str(p): pin(p) for p in [*metadata, *tools.values(), *deps.values(), *(args.runtime_root / n for n in runtime), *(root / "source" / n for n in public_assets)]}
    out = args.out.absolute()
    need(not out.exists() and root not in out.parents and out not in root.parents, "fresh output outside source required")
    out.mkdir(parents=True, mode=0o700)
    (out / "tmp").mkdir()
    report = {"schema": "hepta.public584.build.v1", "passed": False, "signed": False, "installed": False,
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
        need(zmap(jar) == expected_classes, "actual584 production class members differ")
        dump(out / "APPLICATION-CLASSES.json", zmap(jar))
        dex = out / "dex"
        dex.mkdir()
        argv = [tools["java"], "-Xmx768m", "-cp", tools["d8"], "com.android.tools.r8.D8", "--release", "--min-api", "30", "--lib", deps["android.jar"], "--output", dex]
        for name in ORDER:
            if name not in ("android.jar", "json-20240303.jar"):
                argv += ["--classpath", deps[name]]
        run("d8", argv + [jar])
        need(sorted(p.name for p in dex.iterdir()) == ["classes.dex"] and pin(dex / "classes.dex") == lock["expected_application_dex"], "actual584 application DEX differs")
        run("aapt-compile", [tools["aapt2"], "compile", "--dir", source / "res", "-o", out / "resources.zip"])
        run("aapt-link", [tools["aapt2"], "link", "-I", deps["android.jar"], "--manifest", source / "AndroidManifest.xml", "-o", out / "resources.apk", "--debug-mode", out / "resources.zip"])
        resources = zmap(out / "resources.apk")
        need(resources == lock["expected_resources"], "actual584 manifest/resource bytes differ")
        identity_inputs = {n: row["sha256"] for n, row in manifest["files"].items()}
        for n, row in runtime.items():
            if n.startswith("assets/"):
                need(n not in identity_inputs or identity_inputs[n] == row["sha256"], "source/runtime identity collision")
                identity_inputs[n] = row["sha256"]
        source_inputs = [{"path": n, "sha256": digest} for n, digest in identity_inputs.items()]
        identity = {"schema": "hepta.actual-build-inputs.v1", "version_code": 584,
            "source_inputs": sorted(source_inputs, key=lambda row: row["path"]),
            "build_configuration": {"variant": "diagnostic", "debuggable": True,
                "manifest_source_sha256": manifest["files"]["AndroidManifest.xml"]["sha256"], "aapt2_link_flags": ["--debug-mode"]}}
        identity_raw = (json.dumps(identity, ensure_ascii=True, sort_keys=True, separators=(",", ":")) + "\n").encode()
        unaligned = out / "unaligned.apk"
        need(not (set(resources) & set(runtime)), "resource/runtime collision")
        with zipfile.ZipFile(unaligned, "x") as z, zipfile.ZipFile(out / "resources.apk") as rz:
            for name in sorted(resources):
                put(z, name, rz.read(name))
            for name in sorted(runtime):
                put(z, name, checked(args.runtime_root / name, runtime[name]).read_bytes())
            for name in sorted(public_assets):
                put(z, name, checked(source / name, public_assets[name]).read_bytes())
            put(z, "classes.dex", (dex / "classes.dex").read_bytes())
            put(z, "assets/hepta-build-identity.json", identity_raw)
        apk = out / "hepta-local-0.584.0-local-bg-litert-public-unsigned.apk"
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
        need(set(actual) == set(resources) | set(runtime) | set(public_assets) | {"classes.dex", "assets/hepta-build-identity.json"}, "unsigned public payload membership")
        need(all(actual[n] == row for n, row in runtime.items()) and all(actual[n] == row for n, row in resources.items())
             and all(actual[n] == row for n, row in public_assets.items()), "runtime/resource/public corpus payload differs")
        badging = run("badging", [tools["aapt2"], "dump", "badging", apk]).decode()
        need(re.findall(r"(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [("org.trillionnium.hepta.local", "584", "0.584.0-local-bg-litert")], "APK version")
        permissions = run("permissions", [tools["aapt2"], "dump", "permissions", apk])
        need(b"android.permission.INTERNET" not in permissions, "unexpected INTERNET permission")
        need(verify(root) == scope and pin(root / "PUBLIC-SOURCE-MANIFEST.json") == expected_public, "source changed during build")
        need(all(pin(Path(path)) == row for path, row in input_refs.items()), "external input changed during build")
        report.update(passed=True, production_classes_equal=True, application_dex_equal=True,
                      compiled_app=pin(jar), unsigned_apk=pin(apk), public_identity_sha256=hashlib.sha256(identity_raw).hexdigest(),
                      native_member_count=73, native_lib_member_count=69, native_asset_member_count=4,
                      retained_native_member_count=58, replaced_native_member_count=2, added_native_member_count=11,
                      passive_native_member_count=2, native_maintenance_execution_admitted=False, dependency_dex_equal=True,
                      public_asset_members=public_assets, public_benchmark_corpus_kind=corpus["kind"],
                      private_benchmark_corpus_included=False)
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
