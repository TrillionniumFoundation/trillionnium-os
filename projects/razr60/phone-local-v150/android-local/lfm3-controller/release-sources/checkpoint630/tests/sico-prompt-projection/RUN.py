#!/usr/bin/env python3
"""Run the authored projection tests against a complete production JAR; no overlay or Phone I/O."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import zipfile

ORDER = ("json-20240303.jar", "android.jar", "kotlin-stdlib-2.1.0.jar",
         "annotations-23.0.0.jar", "onnxruntime-android-1.21.1.jar",
         "compile-only-window-infos.jar", "ocr-dex-derived-host-only.jar",
         "opencv-dex-derived-host-only.jar")

def digest(path):
    p = Path(path)
    data = p.read_bytes()
    return {"bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}

def require(condition, why):
    if not condition:
        raise RuntimeError(why)

def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--jar", type=Path, required=True)
    ap.add_argument("--jar-sha256", required=True)
    ap.add_argument("--compiler-config", type=Path, required=True,
                    help="JSON with tools.java/tools.javac and compiler_dependencies in the standard build-config shape")
    ap.add_argument("--output", type=Path, required=True)
    a = ap.parse_args()
    jar = a.jar.resolve(strict=True)
    config = json.loads(a.compiler_config.read_text(encoding="utf-8"))
    tools = {k: Path(config["tools"][k]).resolve(strict=True) for k in ("java", "javac")}
    dependencies = [Path(config["compiler_dependencies"][k]).resolve(strict=True) for k in ORDER]
    require(digest(jar)["sha256"] == a.jar_sha256, "complete JAR SHA mismatch")
    with zipfile.ZipFile(jar) as z:
        production = [n for n in z.namelist() if n.endswith(".class")]
        require(len(production) == len(set(production)) == 2517, "complete 2517-class JAR required")
    root = Path(__file__).resolve().parent
    sources = [root / "harness/org/trillionnium/hepta/local/ProjectionFixture.java",
               root / "harness/org/trillionnium/hepta/local/SicoPromptProjectionHost.java"]
    a.output.mkdir(parents=False, exist_ok=False)
    out = a.output.resolve(strict=True)
    host = out / "host-classes"
    host.mkdir()
    cp = os.pathsep.join(map(str, [jar, *dependencies]))
    env = dict(os.environ)
    for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS",
                "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH"):
        env.pop(key, None)
    env.update(LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC")
    steps = []
    def run(name, argv):
        result = subprocess.run(list(map(str, argv)), stdin=subprocess.DEVNULL,
                                stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                                timeout=120, env=env)
        (out / (name + ".stdout")).write_bytes(result.stdout)
        (out / (name + ".stderr")).write_bytes(result.stderr)
        steps.append({"name": name, "returncode": result.returncode,
                      "stdout": digest(out / (name + ".stdout")),
                      "stderr": digest(out / (name + ".stderr"))})
        require(result.returncode == 0, name + " failed; local original logs retained")
    run("compile-harness", [tools["javac"], "-J-Xmx256m", "-proc:none", "-implicit:none",
                           "-sourcepath", "", "-encoding", "UTF-8", "-cp", cp, "-d", host, *sources])
    for path in host.rglob("*.class"):
        require(path.name.startswith(("ProjectionFixture", "SicoPromptProjectionHost")),
                "production class compiled in harness output")
    raw = out / "ORIGINAL-HARNESS-RESULT.json"
    run("full-jar", [tools["java"], "-Xmx256m", "-cp", str(host) + os.pathsep + cp,
                    "org.trillionnium.hepta.local.SicoPromptProjectionHost",
                    "full-jar", jar, jar, raw])
    result = json.loads(raw.read_text(encoding="utf-8"))
    require(result["passed"] is True and (result["cases"], result["checks"]) == (16, 177),
            "original full-JAR case/check matrix")
    require(result["candidate_source_overlay"] is False, "production overlay forbidden")
    origins = result["production_code_sources"]
    require(len(origins) == 8 and all(Path(v).resolve(strict=True) == jar for v in origins.values()),
            "every production CodeSource must be the supplied complete JAR")
    public = {
        "schema": "hepta.sico-prompt-projection.portable-fulljar.v1",
        "passed": True, "mode": "full-jar", "cases": result["cases"], "checks": result["checks"],
        "case_names": result["case_names"], "complete_jar": digest(jar), "production_class_count": 2517,
        "production_code_sources_match_complete_jar": {k: True for k in origins},
        "production_overlay": False, "harness_only": True, "source_helpers": {
            p.name: digest(p) for p in sources},
        "compiler_dependencies": {k: digest(p) for k, p in zip(ORDER, dependencies)},
        "tools": {k: digest(p) for k, p in tools.items()}, "steps": steps,
        "fixture_origin": "synthetic HOST fixture; no original device request or raw model output",
        "actual_failed_task_replayed": False, "model_executions": 0, "phone_operations": 0,
        "apk_built_by_this_runner": False, "signed": False, "installed": False,
        "new_business_pass_claimed": False, "answer_termination_changed": False,
        "independent_goal_verifier_changed": False,
    }
    require(digest(jar)["sha256"] == a.jar_sha256, "production JAR changed during test")
    (out / "RESULT.json").write_text(json.dumps(public, ensure_ascii=False, sort_keys=True, indent=2) + "\n",
                                    encoding="utf-8")
    print(json.dumps({"passed": True, "cases": 16, "checks": 177,
                      "complete_jar": digest(jar), "production_overlay": False}, sort_keys=True))
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
