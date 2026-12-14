#!/usr/bin/env python3
"""Build public Hepta 232 with explicit, pinned external inputs. No signing or device I/O."""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path, PurePosixPath
import shutil
import stat
import subprocess
import sys
import time
import traceback
import zipfile

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
VERSION = "0.232.0-geniex013-mm2"
FULL_SOURCE_SHA = "0c36e928e5bf39483aeb7a6a0d88039953873991bc540bee3fc9fbf04d136c4a"
FULL_JAR_MAP_SHA = "51ef2b3768c988c428f03ba59501cf0f0d05a8b9b284f5b7be31494108ba58b2"
FULL_APK_MAP_SHA = "2fe19c50d7429ba396033690ec7b6c52b2f60ff9065c74e2709201342093f104"
PRIVATE = {
    "native/vlm-worker/tests/runtime-pins/d125-installed-runtime-metadata.json",
    "native/vlm-worker/provenance/RUNTIME-PINS-HOST-R1.json",
    "tests/native-ctrip-city-probe/fixture/PROVENANCE.json",
    "tests/native-ctrip-city-probe/run_host.py",
}
MOBI = "native/runtime-candidates/mobi048/lib/arm64-v8a/"
TOOLS = {"java", "javac", "d8", "aapt2", "zipalign"}


def need(value, message):
    if not value:
        raise ValueError(message)


def sha(path):
    h = hashlib.sha256()
    with Path(path).open("rb") as stream:
        for data in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(data)
    return h.hexdigest()


def relative(name):
    p = PurePosixPath(name)
    need(isinstance(name, str) and p.as_posix() == name and not p.is_absolute()
         and all(part not in ("", ".", "..") for part in p.parts), "unsafe member path")
    return p


def regular(path):
    path = Path(path)
    need(path.is_absolute() and path.resolve(strict=True) == path
         and stat.S_ISREG(path.lstat().st_mode), "canonical regular file required: " + str(path))
    return path


def checked(path, row):
    path = regular(path)
    need(path.stat().st_size == row["bytes"] and sha(path) == row["sha256"],
         "input does not match its declared pin: " + path.name)
    return path


def ref(path):
    path = regular(path)
    return {"bytes": path.stat().st_size, "sha256": sha(path)}


def load(path):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            need(key not in result, "duplicate JSON key")
            result[key] = value
        return result
    return json.loads(regular(path).read_bytes(), object_pairs_hook=unique)


def dump(path, value):
    with Path(path).open("x", encoding="utf-8") as stream:
        json.dump(value, stream, ensure_ascii=False, sort_keys=True, indent=2)
        stream.write("\n")


def zmap(path):
    with zipfile.ZipFile(path) as archive:
        names = archive.namelist()
        need(len(names) == len(set(names)), "duplicate ZIP entry")
        return {name: {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}
                for name in names for raw in [archive.read(name)] if not name.endswith("/")}


def source_inputs():
    manifest_path = ROOT / "rebuild-inputs/ACTUAL232-SOURCE-MANIFEST.json"
    need(sha(manifest_path) == FULL_SOURCE_SHA, "qualified source manifest changed")
    full = load(manifest_path)
    excluded = set(PRIVATE) | {name for name in full if name.startswith(MOBI) and name.endswith(".so")}
    need(len(full) == 1514 and len(excluded) == 15, "complete source boundary differs")
    published = {name: digest for name, digest in full.items() if name not in excluded}
    for name, digest in published.items():
        p = regular(ROOT / str(relative(name)))
        need(sha(p) == digest, "published source changed: " + name)
    actual_java = {p.relative_to(ROOT).as_posix() for p in (ROOT / "src").rglob("*.java")}
    java = {n for n in published if n.startswith("src/") and n.endswith(".java")}
    need(len(java) == 380 and actual_java == java, "production Java source set differs")
    need(all(not (ROOT / n).exists() for n in PRIVATE), "private fixtures must remain outside public tree")
    return published


def build(args, report):
    published = source_inputs()
    lock_path = ROOT / "rebuild-inputs/BUILD232-DEPENDENCIES.json"
    lock = load(lock_path)
    need(lock["schema"] == "hepta.public232.dependencies.v1", "dependency schema")
    need(lock["version_code"] == 232 and lock["version_name"] == VERSION
         and lock["build_variant"] == "diagnostic" and lock["compile_sdk"] == 36
         and lock["target_sdk"] == 35, "dependency version/configuration differs")
    config = load(args.config)
    need(set(config) == {"tools", "compiler_dependencies"}, "configuration fields")
    need(set(config["tools"]) == TOOLS and set(lock["tools"]) == TOOLS, "exact tool set required")
    tools = {name: checked(Path(config["tools"][name]), lock["tools"][name]) for name in TOOLS}
    need(set(config["compiler_dependencies"]) == set(lock["compiler_dependencies"]), "compiler JAR set")
    deps = {name: checked(Path(config["compiler_dependencies"][name]), pin)
            for name, pin in lock["compiler_dependencies"].items()}
    need(len(deps) == 8, "eight declared compiler dependencies required")
    need(set(lock["compiler_order"]) == set(deps) and len(lock["compiler_order"]) == 8
         and lock["compiler_order"][0] == "json-20240303.jar", "compiler order differs")
    ordered = [deps[n] for n in lock["compiler_order"]]
    android = deps["android.jar"]
    expected_jar_path = ROOT / "rebuild-inputs/ACTUAL232-JAR-MEMBERS.json"
    need(sha(expected_jar_path) == FULL_JAR_MAP_SHA, "qualified class map changed")
    expected_jar = load(expected_jar_path)
    need(len(expected_jar) == 1716, "qualified class count")

    runtime = lock["runtime_members"]
    need(len(runtime) == 55 and sum(n.startswith("lib/") for n in runtime) == 44
         and "classes2.dex" in runtime, "runtime membership differs")
    runtime_origin = None
    archive = None
    if args.runtime_apk:
        runtime_origin = ref(args.runtime_apk)
        archive = zipfile.ZipFile(regular(args.runtime_apk))
        need(len(archive.namelist()) == len(set(archive.namelist())), "duplicate runtime archive member")
    else:
        need(args.runtime_root.resolve(strict=True) == args.runtime_root, "canonical runtime root required")

    def runtime_bytes(name):
        pin = runtime[name]
        relative(name)
        if archive is not None:
            info = archive.getinfo(name)
            need(info.file_size == pin["bytes"] and not info.flag_bits & 1, "runtime archive member size/type")
            with archive.open(info) as stream:
                data = stream.read(pin["bytes"] + 1)
        else:
            data = checked(args.runtime_root / name, pin).read_bytes()
        need(len(data) == pin["bytes"] and hashlib.sha256(data).hexdigest() == pin["sha256"],
             "runtime member mismatch: " + name)
        return data

    try:
        # Validate every external payload before any compiler process starts.
        for name in sorted(runtime):
            runtime_bytes(name)
        source = args.out / "source"
        source.mkdir()
        for name, digest in published.items():
            target = source / name
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / name, target)
            need(sha(target) == digest, "source snapshot changed")
        additions = ["tools/build_public232.py", "rebuild-inputs/BUILD232-DEPENDENCIES.json"]
        for name in additions:
            target = source / name
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / name, target)
        source_map = {name: sha(source / name) for name in sorted([*published, *additions])}
        dump(args.out / "SOURCE-INPUTS.json", source_map)
        environment = dict(os.environ)
        for name in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS",
                     "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH", "HEPTA_APK_SIGN_PASSWORD"):
            environment.pop(name, None)
        environment.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8",
                           TMPDIR=str(args.out / "tmp"))

        def run(label, argv):
            start = time.monotonic()
            result = subprocess.run(list(map(str, argv)), env=environment, capture_output=True, timeout=300)
            (args.out / (label + ".stdout")).write_bytes(result.stdout)
            (args.out / (label + ".stderr")).write_bytes(result.stderr)
            report["steps"].append({"label": label, "returncode": result.returncode,
                "seconds": time.monotonic() - start,
                "stdout": ref(args.out / (label + ".stdout")),
                "stderr": ref(args.out / (label + ".stderr"))})
            need(result.returncode == 0, label + " failed; inspect its retained stderr")
            return result.stdout

        run("jdk-version", [tools["java"], "-version"])
        classes = args.out / "classes"
        classes.mkdir()
        java_sources = [source / n for n in sorted(published) if n.startswith("src/") and n.endswith(".java")]
        run("full-javac", [tools["javac"], "--release", "8", "-proc:none", "-implicit:none",
            "-sourcepath", "", "-encoding", "UTF-8", "-cp", os.pathsep.join(map(str, ordered)),
            "-d", classes, *java_sources])
        jar = args.out / "compiled-app.jar"
        with zipfile.ZipFile(jar, "x") as output:
            for path in sorted(classes.rglob("*.class")):
                info = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (1980, 1, 1, 0, 0, 0))
                info.external_attr = 0o100644 << 16
                output.writestr(info, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
        actual_classes = zmap(jar)
        need(actual_classes == expected_jar, "compiled class members differ from recorded 232")
        dump(args.out / "JAR-MEMBERS.json", actual_classes)
        dex = args.out / "app-dex"
        dex.mkdir()
        argv = [tools["java"], "-Xmx768m", "-cp", tools["d8"], "com.android.tools.r8.D8",
                "--release", "--min-api", "30", "--lib", android, "--output", dex]
        for name in lock["compiler_order"]:
            if name not in ("android.jar", "json-20240303.jar"):
                argv += ["--classpath", deps[name]]
        run("d8", argv + [jar])
        need([p.name for p in dex.iterdir()] == ["classes.dex"], "one application DEX required")
        need(sha(dex / "classes.dex") == lock["qualified_application_dex"]["sha256"]
             and (dex / "classes.dex").stat().st_size == lock["qualified_application_dex"]["bytes"],
             "application DEX differs from recorded 232")
        run("aapt-compile", [tools["aapt2"], "compile", "--dir", source / "res", "-o", args.out / "resources.zip"])
        run("aapt-link", [tools["aapt2"], "link", "-I", android, "--manifest", source / "AndroidManifest.xml",
            "-o", args.out / "resource-base.apk", "--debug-mode", args.out / "resources.zip"])

        spec = importlib.util.spec_from_file_location("public232_identity", source / "tools/build_identity.py")
        identity = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(identity)
        configuration = identity.build_configuration(source, "diagnostic")
        inputs = identity.source_inputs(source)
        seen = {row["path"] for row in inputs}
        inputs += [{"path": n, "sha256": source_map[n]} for n in additions if n not in seen]
        inputs.sort(key=lambda row: row["path"])
        asset = (json.dumps({"schema": "hepta.actual-build-inputs.v1", "version_code": 232,
            "source_inputs": inputs, "build_configuration": configuration},
            ensure_ascii=False, sort_keys=True, indent=2) + "\n").encode()
        (args.out / "hepta-build-identity.json").write_bytes(asset)
        resources = args.out / "resource-base.apk"
        names = set(zmap(resources))
        need(names == {"AndroidManifest.xml", "resources.arsc", "res/xml/hepta_accessibility_service.xml"},
             "resource member set differs")
        notice_names = lock["notice_source_members"]
        need(len(notice_names) == 8 and not names & set(runtime), "resource/runtime collision")
        unaligned = args.out / ("hepta-local-" + VERSION + "-public-unaligned.apk")
        with zipfile.ZipFile(unaligned, "x") as output:
            def put(name, data):
                info = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
                info.external_attr = 0o100644 << 16
                output.writestr(info, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
            with zipfile.ZipFile(resources) as resource_archive:
                for name in sorted(names):
                    put(name, resource_archive.read(name))
            put("classes.dex", (dex / "classes.dex").read_bytes())
            put("assets/hepta-build-identity.json", asset)
            for name in sorted(notice_names):
                put(name, checked(source / name, notice_names[name]).read_bytes())
            for name in sorted(runtime):
                put(name, runtime_bytes(name))
        apk = args.out / ("hepta-local-" + VERSION + "-public-unsigned.apk")
        run("zipalign", [tools["zipalign"], "-p", "-f", "4", unaligned, apk])
        run("verify-alignment", [tools["zipalign"], "-c", "-p", "4", apk])
        payload = zmap(apk)
        need(payload == zmap(unaligned) and len(payload) == 68, "aligned payload differs")
        need(all(payload[name] == pin for name, pin in runtime.items()), "runtime changed during assembly")
        actual_map_path = ROOT / "rebuild-inputs/ACTUAL232-APK-MEMBERS.json"
        need(sha(actual_map_path) == FULL_APK_MAP_SHA, "recorded APK map changed")
        actual_payload = load(actual_map_path)
        need(set(payload) == set(actual_payload), "APK member names differ from actual 232")
        payload_differences = sorted(n for n in payload if payload[n] != actual_payload[n])
        need(payload_differences == ["assets/hepta-build-identity.json"],
             "public payload differs outside its truthful build identity")
        badging = run("aapt-badging", [tools["aapt2"], "dump", "badging", apk]).decode()
        need("versionCode='232'" in badging and "versionName='" + VERSION + "'" in badging,
             "compiled version differs")
        need("targetSdkVersion:'35'" in badging, "target SDK differs")
        permissions = run("aapt-permissions", [tools["aapt2"], "dump", "permissions", apk]).decode()
        need("android.permission.INTERNET" not in permissions, "unexpected INTERNET permission")
        xml = run("aapt-xmltree", [tools["aapt2"], "dump", "xmltree", "--file", "AndroidManifest.xml", apk]).decode()
        need(identity.compiled_debuggable(xml) is True, "diagnostic build configuration differs")
        need(source_inputs() == published, "published source changed during build")
        need({n: sha(source / n) for n in source_map} == source_map, "source snapshot changed during build")
        if archive is not None:
            need(ref(args.runtime_apk) == runtime_origin, "runtime archive changed during build")
        for name in sorted(runtime):
            runtime_bytes(name)
        dump(args.out / "APK-MEMBERS.json", payload)
        report.update(passed=True, java_sources=380, java_classes=1716,
            class_members_equal_actual232=True, application_dex_equal_actual232=True,
            runtime_members=55, native_members=44, dependency_dex_preserved=True,
            public_projection_source_members=1499, snapshot_source_members=len(source_map),
            configuration=configuration, compile_sdk=36, target_sdk=35,
            source_inputs=ref(args.out / "SOURCE-INPUTS.json"),
            compiled_app=ref(jar), application_dex=ref(dex / "classes.dex"),
            build_identity=ref(args.out / "hepta-build-identity.json"),
            unsigned_apk=ref(apk), apk_members=ref(args.out / "APK-MEMBERS.json"),
            payload_differences_from_actual232=payload_differences,
            full_private_fixture_qualification=False,
            actual_external_inputs={"tools": lock["tools"], "compiler_dependencies": lock["compiler_dependencies"],
                                    "runtime_members": runtime})
    finally:
        if archive is not None:
            archive.close()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, required=True)
    runtime = parser.add_mutually_exclusive_group(required=True)
    runtime.add_argument("--runtime-root", type=Path)
    runtime.add_argument("--runtime-apk", type=Path)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    args.config = args.config.expanduser().resolve(strict=True)
    if args.runtime_apk:
        args.runtime_apk = args.runtime_apk.expanduser().absolute()
    if args.runtime_root:
        args.runtime_root = args.runtime_root.expanduser().absolute()
    args.out = args.out.expanduser().absolute()
    need(not args.out.exists() and args.out.parent.resolve(strict=True) == args.out.parent,
         "fresh output directory in an existing canonical parent required")
    need(ROOT not in args.out.parents and args.out != ROOT, "build output must be outside public source tree")
    args.out.mkdir(mode=0o700)
    (args.out / "tmp").mkdir()
    report = {"schema": "hepta.public232.host-build.v1", "passed": False, "steps": [],
              "signed": False, "installed": False, "phone_operations": 0,
              "model_runs": 0, "native_rebuilt": False, "android_runtime_verified": False}
    start = time.monotonic()
    try:
        build(args, report)
    except Exception as error:
        report.update(error=type(error).__name__ + ": " + str(error), traceback=traceback.format_exc())
    report["duration_seconds"] = time.monotonic() - start
    dump(args.out / "RESULT.json", report)
    print(json.dumps({"passed": report["passed"], "result": str(args.out / "RESULT.json"),
                      "unsigned_apk": report.get("unsigned_apk"), "error": report.get("error")}))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
