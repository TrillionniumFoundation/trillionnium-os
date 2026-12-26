#!/usr/bin/env python3
"""Replay the published, authored Web lifecycle tests against the complete public JAR."""
import argparse, hashlib, json, os, subprocess, sys
from pathlib import Path
from urllib.parse import urlparse, unquote
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
def need(value, message):
    if not value:
        raise RuntimeError(message)
def pin(path):
    path = Path(path)
    need(path.resolve(strict=True) == path and path.is_file() and not path.is_symlink(), "canonical input")
    raw = path.read_bytes()
    return {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}
def load(path):
    return json.loads(Path(path).read_bytes())
def dump(path, obj):
    with Path(path).open("x", encoding="utf-8") as handle:
        json.dump(obj, handle, ensure_ascii=False, sort_keys=True, indent=2)
        handle.write("\n")
def run(args):
    expected = load(HERE / "INPUTS.json")
    lock = load(ROOT / "EXTERNAL-INPUTS.json")
    config = load(args.config)
    jar = args.jar.resolve(strict=True)
    need(pin(jar) == lock["owner_complete_jar"] == expected["complete_jar"], "complete qualified JAR")
    need(set(config) == {"tools", "compiler_dependencies"}, "closed external config")
    tools = {n: Path(config["tools"][n]).absolute() for n in ("java", "javac")}
    deps = [Path(config["compiler_dependencies"][n]).absolute() for n in lock["compiler_order"]]
    for n, path in tools.items():
        need(pin(path) == lock["tools"][n], "fixed Java tool")
    for n, path in zip(lock["compiler_order"], deps):
        need(pin(path) == lock["compiler_dependencies"][n], "fixed compiler dependency")
    sources = []
    for name, value in expected["harnesses"].items():
        path = HERE / name
        need(pin(path) == value, "original authored harness")
        sources.append(path)
    out = args.out.absolute()
    need(not out.exists() and ROOT not in out.parents and out not in ROOT.parents, "fresh output outside source")
    out.mkdir(parents=True, mode=0o700)
    classes = out / "harness-classes"
    classes.mkdir()
    env = dict(os.environ)
    for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS", "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH", "HEPTA_APK_SIGN_PASSWORD"):
        env.pop(key, None)
    env.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC")
    commands = []
    def invoke(name, argv):
        result = subprocess.run(list(map(str, argv)), input=b"", capture_output=True, env=env, timeout=60)
        for kind, raw in (("stdout", result.stdout), ("stderr", result.stderr)):
            with (out / (name + "." + kind)).open("xb") as handle:
                handle.write(raw)
        commands.append({"name": name, "exit_code": result.returncode})
        need(result.returncode == 0, name + " failed; inspect the local output")
        return result.stdout
    compile_cp = os.pathsep.join(map(str, [jar, *deps]))
    invoke("javac", [tools["javac"], "-J-Xmx512m", "-encoding", "UTF-8", "-source", "8", "-target", "8", "-implicit:none", "-sourcepath", "", "-classpath", compile_cp, "-d", classes, *sources])
    runtime_cp = os.pathsep.join(map(str, [classes, jar, *deps]))
    rows = []
    groups = [
        ("ownership", "org.trillionnium.hepta.background.WebHelperOwnedTaskHost", 35, 118),
        ("custody", "org.trillionnium.hepta.background.WebCustodyFaultHost", 26, 115),
        ("selection", "org.trillionnium.hepta.local.WebJournalSelectionHost", 10, 11),
    ]
    for name, main, cases, checks in groups:
        folder = out / name
        folder.mkdir()
        argument = "candidate" if name == "selection" else str(folder)
        result = json.loads(invoke(name, [tools["java"], "-Xmx512m", "-classpath", runtime_cp, main, argument]))
        need(result["passed"] is True and result["cases"] == cases and result["checks"] == checks, "original case/count contract")
        need(result["phone_operations"] == 0 and result["code_sources"], "HOST-only producer evidence")
        for row in result["code_sources"]:
            url = urlparse(row["code_source"])
            need(url.scheme == "file" and url.netloc in ("", "localhost"), "local production CodeSource")
            need(Path(unquote(url.path)).resolve(strict=True) == jar, "production class came from another JAR")
        rows.append({"group": name, "cases": cases, "checks": checks, "passed": True})
    need(pin(jar) == expected["complete_jar"], "complete JAR changed")
    report = {"schema": "hepta.public605.web-host-replay.v1", "passed": True, "groups": rows,
              "compiled_app": pin(jar), "commands": commands, "harness_only": True,
              "production_overlay": False, "production_recompiled": False,
              "phone_operations": 0, "model_executions": 0,
              "android_physical_migration_measured": False,
              "fixtures": "authored Platform carriers and fault callbacks; no original Phone logs"}
    dump(out / "RESULT.json", report)
    print(json.dumps(report, ensure_ascii=False, sort_keys=True))
if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, required=True)
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    run(parser.parse_args())
