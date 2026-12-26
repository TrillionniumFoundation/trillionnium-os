#!/usr/bin/env python3
"""Build a new successor from frozen inputs and record its actual output identities.

This is an initial candidate build, not a reproduction of parent qualification.
It performs no signing, installation, model generation, or phone operation.
"""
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


def class_source(raw):
    """Read existing class-file SourceFile and this_class; no code execution."""
    at = 0
    def take(count):
        nonlocal at
        need(count >= 0 and at + count <= len(raw), "bounded class-file")
        value = raw[at:at+count]
        at += count
        return value
    def u2(): return int.from_bytes(take(2), "big")
    def u4(): return int.from_bytes(take(4), "big")
    need(take(4) == b"\xca\xfe\xba\xbe", "class magic")
    take(4)
    count = u2()
    pool = [None] * count
    index = 1
    while index < count:
        tag = take(1)[0]
        if tag == 1:
            pool[index] = take(u2())
        elif tag in (7, 8, 16, 19, 20):
            pool[index] = u2()
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            take(4)
        elif tag in (5, 6):
            take(8)
            index += 1
        elif tag == 15:
            take(3)
        else:
            raise ValueError("unknown class constant tag")
        index += 1
    def utf(index):
        need(0 < index < count and isinstance(pool[index], bytes), "class UTF8 index")
        return pool[index].decode("utf-8", "strict")
    take(2)
    this_class = u2()
    need(0 < this_class < count and type(pool[this_class]) is int, "class index")
    binary = utf(pool[this_class])
    take(2)
    take(u2() * 2)
    for group in range(2):
        for item in range(u2()):
            take(6)
            for attribute in range(u2()):
                take(2)
                take(u4())
    sources = []
    for attribute in range(u2()):
        name = utf(u2())
        size = u4()
        value = take(size)
        if name == "SourceFile":
            need(size == 2, "SourceFile size")
            sources.append(utf(int.from_bytes(value, "big")))
    need(at == len(raw) and len(sources) == 1 and re.fullmatch(r"[A-Za-z0-9_$]+\.java", sources[0]), "closed class source")
    return binary, sources[0]


def build(args):
    root = Path(__file__).resolve().parents[1]
    scope = verify(root)
    manifest = load(root / "PUBLIC-SOURCE-MANIFEST.json")
    lock = load(root / "EXTERNAL-INPUTS.json")
    need(lock.get("complete_owner_build_bound") is False and lock.get("output_pins_pending_build") is True
         and lock.get("output_pins") is None, "initial successor inputs required")
    version_code, version_name = manifest["version_code"], manifest["version_name"]
    need(lock["schema"] == "hepta.successor-prebuild-inputs.v1"
         and lock["version_code"] == version_code and lock["version_name"] == version_name, "external manifest version")
    need(lock["source_parent_version"] == 995 and lock["compile_lineage_parent_version"] == 629 and version_code == 996, "successor actual995 and historical629 compiler")
    need(pin(root / "PUBLIC-SOURCE-MANIFEST.json") == lock["source_manifest"]
         and scope["source_count"] == lock["expected_source_count"]
         and scope["java_source_count"] == lock["expected_java_source_count"], "frozen successor source inputs")
    parent = root / "parent629"
    checked(parent / "PUBLIC-SOURCE-MANIFEST.json", lock["parent_source_manifest"])
    checked(parent / "EXTERNAL-INPUTS.json", lock["parent_external_inputs"])
    checked(parent / "EXPECTED-APPLICATION-CLASSES.json", lock["parent_application_classes"])
    parent_inputs = load(parent / "EXTERNAL-INPUTS.json")
    need(all(lock[key] == parent_inputs[key] for key in
             ("tools", "tool_runtime_libraries", "compiler_dependencies", "compiler_order")),
         "inherited tool/runtime inputs changed")
    checked(root / "parent995/PUBLIC-SOURCE-MANIFEST.json", lock["direct_parent_source_manifest"])
    direct_build = load(checked(root / "parent995/BUILD-RESULT.json", lock["direct_parent_build_result"]))
    direct_inputs = load(checked(root / "parent995/EXTERNAL-INPUTS.json", lock["direct_parent_external_inputs"]))
    direct_outputs = load(checked(root / "parent995/BUILD-OUTPUT-PINS.json", lock["direct_parent_output_pins"]))
    need(direct_build["passed"] is True and direct_build["version_code"] == 995
         and direct_build["application_class_count"] == 2572
         and direct_build["output_pins"] == lock["direct_parent_output_pins"]
         and direct_outputs["version_code"] == 995
         and direct_outputs["source_manifest"] == lock["direct_parent_source_manifest"]
         and direct_build["compiled_app"] == direct_outputs["compiled_app"]
         and direct_build["unsigned_apk"] == direct_outputs["unsigned_apk"], "actual995 build closure")
    direct_jar = checked(args.parent_build_root / "compiled-app.jar", direct_outputs["compiled_app"])
    direct_apk = checked(args.parent_build_root / direct_build["unsigned_apk_name"], direct_outputs["unsigned_apk"])
    need(zmap(direct_apk) == direct_outputs["unsigned_apk_payload"], "actual995 complete APK payload")
    retained991_diagnostic = {"lib/arm64-v8a/libhepta_diag_prefill_gdn1_oplower0.so":
        {"bytes": 137848, "sha256": "8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651"}}
    need(lock["runtime_members"] == direct_inputs["runtime_members"]
         and len(direct_inputs["runtime_members"]) == 99 and len(lock["runtime_members"]) == 99
         and all(direct_outputs["unsigned_apk_payload"].get(n) == row for n, row in direct_inputs["runtime_members"].items())
         and lock["native_members_inherited"] == 77 and lock["native_members_total"] == 77
         and lock["native_members_added"] == 0 and lock["native_additions"] == {}
         and lock["inherited991_diagnostic"] == retained991_diagnostic,
         "all actual995 runtime and native bytes retained; no new diagnostic worker")
    need(all(lock[key] == direct_inputs[key] for key in
             ("tools", "tool_runtime_libraries", "compiler_dependencies", "compiler_order")),
         "direct parent compiler tool closure changed")
    addition_sources = lock["retained_native_source_overrides"]
    need(addition_sources == direct_inputs["retained_native_source_overrides"]
         and direct_inputs["native_additions"] == {} and direct_inputs["native_members_added"] == 0
         and direct_inputs["native_members_inherited"] == direct_inputs["native_members_total"] == 77
         and direct_inputs["inherited991_diagnostic"] == retained991_diagnostic
         and set(addition_sources) == set(retained991_diagnostic), "exact actual995 inherited991 diagnostic source binding")
    for name, expected in retained991_diagnostic.items():
        ref = addition_sources[name]
        need(set(ref) == {"path", "bytes", "sha256"}
             and {key: ref[key] for key in ("bytes", "sha256")} == expected
             and Path(ref["path"]).name == Path(name).name, "diagnostic source identity")
        checked(ref["path"], expected)
    def runtime_path(name):
        return Path(addition_sources[name]["path"]) if name in addition_sources else args.runtime_root / relative(name)
    reservation = load(checked(root / "VERSION-RESERVATION.json", lock["version_reservation"]))
    binding = load(checked(root / "SOURCE-PARENT-BINDING.json", lock["source_parent_binding"]))
    need(reservation["schema"] == "hepta.exclusive-successor-version-reservation.v1"
         and reservation["version_code"] == version_code and reservation["source_parent_version"] == 995
         and reservation["owner"] == "50d46e4dab9a" and reservation["reservation_usable"] is True
         and binding["schema"] == "hepta.reserved996.actual995-source-parent.v1"
         and binding["version_reservation"] == lock["version_reservation"]
         and {k:reservation["source_parent_manifest"][k] for k in ("bytes","sha256")} == lock["direct_parent_source_manifest"]
         and binding["source_parent_version"] == 995 and binding["version_code"] == 996
         and binding["source_parent_manifest"] == lock["direct_parent_source_manifest"]
         and binding["current_live_identity_claimed"] is False,
         "exclusive996 reservation and exact actual995 source parent; no live Phone inference")
    additions=load(checked(root / "NATIVE-ADDITIONS.json",lock["native_additions_manifest"]))
    need(additions == {'lib/arm64-v8a/libhepta_diag_prefill_gdn1.so': {'bytes': 136776, 'sha256': '3a1350b27e992c6ee32a997e9a7099d788540cffc328fceda80a54ed483a49b3'}, 'lib/arm64-v8a/libhepta_diag_prefill_gdn2.so': {'bytes': 136776, 'sha256': 'a57fcc44ed1cb80186551a3ad7328a92af6b1c4ba48fe85c7f6ca4a2d462912b'}} and lock["historical640_native_additions"] == additions, "fixed historical640 diagnostic additions")
    need(not set(additions).intersection(parent_inputs["runtime_members"]), "no native replacement")
    need(direct_inputs["runtime_members"] == lock["runtime_members"]
         == {**parent_inputs["runtime_members"], **additions, **retained991_diagnostic},
         "historical74 and all three inherited diagnostics remain byte-identical")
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
        checked(runtime_path(name), row)
    all_native = {n: row for n, row in runtime.items() if n.endswith(".so")}
    need(len(all_native)==77 and {n:all_native.get(n) for n in additions}==additions
         and {n:all_native.get(n) for n in retained991_diagnostic}==retained991_diagnostic,
         "exact77 with all three diagnostics inherited; none added")
    native = {n:row for n,row in all_native.items() if n not in additions and n not in retained991_diagnostic}
    need(native == {n:row for n,row in parent_inputs["runtime_members"].items() if n.endswith(".so")}, "entire inherited74 unchanged")
    need(len(native) == 74 and sum(n.startswith("lib/") for n in native) == 70
         and set(n for n in native if n.startswith("assets/")) == {
             "assets/litert021/native/libLiteRt.so", "assets/litert021/native/libLiteRtClGlAccelerator.so",
             "assets/litert021/native/liblitert_jni.so", "assets/litert021/native/liblitertlm_jni.so"}, "complete70 lib plus4 LiteRT native cohort")
    need({n: native.get(n) for n in (
             "lib/arm64-v8a/libhepta_mini47_lease_probe.so", "lib/arm64-v8a/libhepta_mini47_retire.so")} == {
             "lib/arm64-v8a/libhepta_mini47_lease_probe.so": {"bytes": 33480, "sha256": "147653ad86bc17314d093e9d78a860893867d231f79b77ddc95b500909eb7c34"},
             "lib/arm64-v8a/libhepta_mini47_retire.so": {"bytes": 64656, "sha256": "5d3071d10245e63121242ef8f1c94b5174a848561fcbfe3d18442d53e0233a2b"}},
         "fixed two passive native additions")
    parent_classes = load(checked(root / "parent995/APPLICATION-CLASSES.json", direct_outputs["application_classes"]))
    need(len(parent_classes) == 2572 and all(n.endswith(".class") for n in parent_classes)
         and zmap(direct_jar) == parent_classes, "actual995 complete class-only inventory")
    approved_delta = load(checked(root / "SOURCE-DELTA.json", lock["approved_source_delta"]))
    before_manifest = load(root / "parent995/PUBLIC-SOURCE-MANIFEST.json")
    before_files, after_files = before_manifest["files"], manifest["files"]
    expected_changed = sorted(n for n in before_files if n in after_files and before_files[n] != after_files[n])
    expected_added = sorted(set(after_files) - set(before_files))
    need(set(before_files).issubset(after_files)
         and approved_delta["schema"] == "hepta.actual995-to996.approved-source-delta.v1"
         and approved_delta["source_parent_version"] == 995 and approved_delta["version_code"] == 996
         and approved_delta["parent_source_manifest"] == lock["direct_parent_source_manifest"]
         and approved_delta["source_manifest"] == lock["source_manifest"]
         and approved_delta["changed_sources"] == expected_changed
         and approved_delta["added_sources"] == expected_added
         and approved_delta["removed_sources"] == []
         and expected_added == []
         and expected_changed == ["AndroidManifest.xml",
             "src/org/trillionnium/hepta/local/GeneralAppCalculatorWorkflow.java",
             "src/org/trillionnium/hepta/local/GeneralAppFlightResult.java",
             "src/org/trillionnium/hepta/local/GeneralAppObservation.java",
             "src/org/trillionnium/hepta/local/GeneralAppSession.java"]
         and len(before_files) == len(after_files) == 860 and scope["java_source_count"] == 571,
         "exact approved version metadata, Calculator and Flight leaves plus Xiaomi Observation and Session")
    allowed_java = {n for n in expected_changed + expected_added if n.startswith("src/") and n.endswith(".java")}
    need(allowed_java and len(after_files) == scope["source_count"], "reviewed production source families")
    expected_identity = checked(root / "EXPECTED-PUBLIC-BUILD-IDENTITY.json", lock["expected_public_identity"]).read_bytes()
    expected_public = pin(root / "PUBLIC-SOURCE-MANIFEST.json")
    metadata = [args.config.resolve(strict=True), root / "PUBLIC-SOURCE-MANIFEST.json", root / "EXTERNAL-INPUTS.json",
                parent / "PUBLIC-SOURCE-MANIFEST.json", parent / "EXTERNAL-INPUTS.json",
                parent / "EXPECTED-APPLICATION-CLASSES.json", root / "EXPECTED-PUBLIC-BUILD-IDENTITY.json", Path(__file__).resolve(),
                Path(__file__).resolve().parent / "verify_public_source.py", root / "parent995/PUBLIC-SOURCE-MANIFEST.json",
                root / "parent995/BUILD-RESULT.json", root / "parent995/EXTERNAL-INPUTS.json",
                root / "parent995/BUILD-OUTPUT-PINS.json", root / "parent995/APPLICATION-CLASSES.json",
                root / "VERSION-RESERVATION.json", root / "SOURCE-PARENT-BINDING.json", root / "NATIVE-ADDITIONS.json", root / "SOURCE-DELTA.json", direct_jar, direct_apk]
    input_refs = {str(p): pin(p) for p in [*metadata, *tools.values(), *tool_runtime.values(), *deps.values(), *(runtime_path(n) for n in runtime)]}
    out = args.out.absolute()
    need(not out.exists() and root not in out.parents and out not in root.parents, "fresh output outside source required")
    out.mkdir(parents=True, mode=0o700)
    (out / "tmp").mkdir()
    dump(out / "BUILD-INPUTS.json", input_refs)
    report = {"schema": "hepta.successor-initial-build.v1", "passed": False, "signed": False, "installed": False,
              "version_code": version_code, "version_name": version_name, "source_parent_version": 995, "compile_lineage_parent_version": 629,
              "prior_qualification_reused_as_new": False, "business_qualified": False,
              "model_executions": 0, "phone_operations": 0, "source_scope": scope, "steps": [],
              "private_qualification_assets_included": False, "owner_apk_reproduced": False}
    env = dict(os.environ)
    for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS", "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH", "HEPTA_APK_SIGN_PASSWORD"):
        env.pop(key, None)
    env.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC", TMPDIR=str(out / "tmp"), SOURCE_DATE_EPOCH="315532800")

    def run(label, argv):
        argv = list(map(str, argv))
        dump(out / (label + ".ARGV.json"), argv)
        began = time.monotonic()
        proc = subprocess.run(argv, stdin=subprocess.DEVNULL, env=env, capture_output=True, timeout=600)
        for suffix, raw in (("stdout", proc.stdout), ("stderr", proc.stderr)):
            with (out / (label + "." + suffix)).open("xb") as f:
                f.write(raw)
        report["steps"].append({"name": label, "exit_code": proc.returncode, "seconds": time.monotonic()-began,
            "argv": pin(out / (label + ".ARGV.json")),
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
        actual_classes = zmap(jar)
        need(actual_classes and all(name.endswith(".class") for name in actual_classes), "nonempty production classes")
        need("org/trillionnium/hepta/local/GeneralAppMotoNoteHistory.class" in actual_classes,
             "successor Moto historical reader missing")
        dump(out / "APPLICATION-CLASSES.json", actual_classes)
        class_delta = {
            "source_parent_version": 995, "version_code": version_code,
            "same": sorted(name for name in actual_classes if actual_classes[name] == parent_classes.get(name)),
            "changed": sorted(name for name in actual_classes if name in parent_classes and actual_classes[name] != parent_classes[name]),
            "added": sorted(set(actual_classes) - set(parent_classes)),
            "removed": sorted(set(parent_classes) - set(actual_classes))}
        approved_inner_renames = {
            "org/trillionnium/hepta/local/GeneralAppObservation$4$1.class": {
                "replacement": "org/trillionnium/hepta/local/GeneralAppObservation$5$1.class",
                "source": "src/org/trillionnium/hepta/local/GeneralAppObservation.java",
                "before": {"bytes": 917, "sha256": "30bef49d31b3c0b48afe0040566abfe83addbdee2a5e2337dfa1b2088b70c158"},
                "after": {"bytes": 917, "sha256": "e2c7e5dff4880f6369a9251205eabb1d68e827fadaee6b4d606b895c49fc1c37"}}}
        need(class_delta["removed"] == sorted(approved_inner_renames) and len(parent_classes) == 2572
             and len(actual_classes) == len(parent_classes) + len(class_delta["added"]) - len(class_delta["removed"])
             and class_delta["changed"],
             "only the exact reviewed compiler inner-class rename may leave the actual995 class set")
        with zipfile.ZipFile(direct_jar) as old_archive, zipfile.ZipFile(jar) as new_archive:
            for old_name, item in approved_inner_renames.items():
                new_name = item["replacement"]
                need(parent_classes[old_name] == item["before"] and actual_classes[new_name] == item["after"]
                     and new_name in class_delta["added"] and item["source"] in allowed_java,
                     "exact old/new compiler inner-class member pins")
                old_raw, new_raw = old_archive.read(old_name), new_archive.read(new_name)
                for member_name, raw in ((old_name, old_raw), (new_name, new_raw)):
                    binary_name, source_name = class_source(raw)
                    need(binary_name + ".class" == member_name
                         and "src/" + binary_name.rsplit("/", 1)[0] + "/" + source_name == item["source"],
                         "old and replacement SourceFile attribution")
                need(old_raw.count(b"GeneralAppObservation$4") == 4, "exact anonymous-name occurrences")
                normalized = bytearray(old_raw.replace(b"GeneralAppObservation$4", b"GeneralAppObservation$5"))
                # Exact LineNumberTable entries: constructor, now(), pause(long); bytecode is unchanged.
                for offset, before_line, after_line in ((768, 1945, 2043), (810, 1946, 2044), (853, 1947, 2045)):
                    need(struct.unpack_from(">H", old_raw, offset)[0] == before_line
                         and struct.unpack_from(">H", new_raw, offset)[0] == after_line,
                         "exact reviewed LineNumberTable relocation")
                    struct.pack_into(">H", normalized, offset, after_line)
                need(bytes(normalized) == new_raw,
                     "complete inner-class bytes differ only by the anonymous name and three source-line entries")
        attributed = {}
        with zipfile.ZipFile(jar) as archive:
            for name in class_delta["changed"] + class_delta["added"]:
                binary_name, source_name = class_source(archive.read(name))
                need(binary_name + ".class" == name, "class binary name differs")
                family = "src/" + binary_name.rsplit("/", 1)[0] + "/" + source_name
                need(family in allowed_java, "class changed outside approved source: " + name)
                attributed[name] = family
        dump(out / "CLASS-SOURCE-ATTRIBUTION.json", attributed)
        dump(out / "CLASS-DELTA.json", class_delta)
        dex = out / "dex"
        dex.mkdir()
        argv = [tools["java"], "-Xmx768m", "-cp", tools["d8"], "com.android.tools.r8.D8", "--release", "--min-api", "30", "--lib", deps["android.jar"], "--output", dex]
        for name in ORDER:
            if name not in ("android.jar", "json-20240303.jar"):
                argv += ["--classpath", deps[name]]
        run("d8", argv + [jar])
        need(sorted(p.name for p in dex.iterdir()) == ["classes.dex"], "single successor application DEX required")
        dump(out / "APPLICATION-DEX.json", pin(dex / "classes.dex"))
        run("aapt-compile", [tools["aapt2"], "compile", "--dir", source / "res", "-o", out / "resources.zip"])
        run("aapt-link", [tools["aapt2"], "link", "-I", deps["android.jar"], "--manifest", source / "AndroidManifest.xml", "-o", out / "resources.apk", "--debug-mode", out / "resources.zip"])
        resources = zmap(out / "resources.apk")
        need(set(resources) == set(lock["parent_resources"]), "original resource membership required")
        need(all(resources[name] == row for name, row in lock["parent_resources"].items()
                 if name != "AndroidManifest.xml"), "unmodified compiled resources changed")
        dump(out / "APPLICATION-RESOURCES.json", resources)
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
                put(z, name, checked(runtime_path(name), runtime[name]).read_bytes())
            put(z, "classes.dex", (dex / "classes.dex").read_bytes())
            put(z, "assets/hepta-build-identity.json", identity_raw)
        apk = out / ("hepta-local-" + version_name + "-candidate-unsigned.apk")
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
        parent_payload = direct_outputs["unsigned_apk_payload"]
        payload_added = {n: actual[n] for n in sorted(set(actual) - set(parent_payload))}
        payload_removed = sorted(set(parent_payload) - set(actual))
        payload_changed = {n: {"before": parent_payload[n], "after": actual[n]}
                           for n in sorted(set(actual).intersection(parent_payload)) if actual[n] != parent_payload[n]}
        need(payload_added == {} and payload_removed == []
             and set(payload_changed) == {"AndroidManifest.xml", "classes.dex", "assets/hepta-build-identity.json"},
             "only manifest, application DEX and truthful build identity may change; no native additions")
        badging = run("badging", [tools["aapt2"], "dump", "badging", apk]).decode()
        need(re.findall(r"(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging) == [("org.trillionnium.hepta.local", str(version_code), version_name)], "APK version")
        permissions = run("permissions", [tools["aapt2"], "dump", "permissions", apk])
        need(b"android.permission.INTERNET" not in permissions, "unexpected INTERNET permission")
        need(verify(root) == scope and pin(root / "PUBLIC-SOURCE-MANIFEST.json") == expected_public, "source changed during build")
        need(all(pin(Path(path)) == row for path, row in input_refs.items()), "external input changed during build")
        outputs = {"schema": "hepta.successor-actual-build-outputs.v1", "version_code": version_code,
            "version_name": version_name, "source_manifest": expected_public,
            "compiled_app": pin(jar), "application_classes": pin(out / "APPLICATION-CLASSES.json"),
            "application_dex": pin(dex / "classes.dex"), "compiled_resources": resources,
            "unsigned_apk": pin(apk), "unsigned_apk_payload": actual,
            "build_identity": {"bytes": len(identity_raw), "sha256": hashlib.sha256(identity_raw).hexdigest()},
            "signed": False, "installed": False, "business_qualified": False}
        dump(out / "BUILD-OUTPUT-PINS.json", outputs)
        parent_native = {n: row for n, row in direct_outputs["unsigned_apk_payload"].items() if n.endswith(".so")}
        actual_native = {n: row for n, row in actual.items() if n.endswith(".so")}
        need(len(parent_native) == 77 and len(actual_native) == 77
             and actual_native == parent_native == all_native
             and all(actual_native[n] == row for n, row in parent_native.items()),
             "actual995 all77 native payload equality; no added, changed or removed native")
        closure = {"schema": "hepta.actual995-to" + str(version_code) + ".native-closure.v1",
                   "passed": True, "source_parent_version": 995, "version_code": version_code,
                   "source_manifest": expected_public, "parent_source_manifest": lock["direct_parent_source_manifest"],
                   "parent_unsigned_apk": {"path": str(direct_apk), **pin(direct_apk)},
                   "unsigned_apk": {"path": str(apk), **pin(apk)},
                   "parent_compiled_app": {"path": str(direct_jar), **pin(direct_jar)},
                   "compiled_app": {"path": str(jar), **pin(jar)},
                   "parent_native_members": parent_native, "native_members": actual_native,
                   "native_member_count": 77, "runtime_member_count": 99,
                   "added": {}, "changed": {}, "removed": {}, "native_executed": False,
                   "model_executions": 0, "phone_operations": 0}
        closure_path = out / ("NATIVE-RUNTIME-CLOSURE" + str(version_code) + ".json")
        dump(closure_path, closure)
        report.update(passed=True, production_classes_built=True, application_dex_built=True,
                      compiled_app=pin(jar), unsigned_apk=pin(apk), unsigned_apk_name=apk.name,
                      application_class_count=len(actual_classes),
                      class_delta_counts={key: len(class_delta[key]) for key in ("same", "changed", "added", "removed")},
                      output_pins=pin(out / "BUILD-OUTPUT-PINS.json"), build_inputs=pin(out / "BUILD-INPUTS.json"),
                      public_identity_sha256=hashlib.sha256(identity_raw).hexdigest(),
                      native_member_count=77, native_lib_member_count=73, native_asset_member_count=4,
                      inherited_native_members_unchanged=77, added_native_members={},
                      payload_changes=payload_changed, payload_added=payload_added, payload_removed=payload_removed,
                      historical640_native_additions=additions, native_closure=pin(closure_path),
                      native_closure_name=closure_path.name,
                      inherited_runtime_members_equal=True, dependency_dex_equal=True)
    except Exception as exc:
        report["error"] = type(exc).__name__ + ": " + str(exc)
    dump(out / "RESULT.json", report)
    print(json.dumps({"passed": report["passed"], "result": str(out / "RESULT.json"), "error": report.get("error")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--parent-build-root", type=Path, required=True)
    parser.add_argument("--runtime-root", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    raise SystemExit(build(args))
