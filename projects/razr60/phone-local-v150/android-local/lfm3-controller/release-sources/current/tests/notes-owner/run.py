#!/usr/bin/env python3
"""Replay the two Notes parser suites on the exact public 609 JAR using authored fixtures."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import urllib.parse

sys.dont_write_bytecode = True

def need(ok, why):
    if not ok:
        raise ValueError(why)

def load(p):
    return json.loads(Path(p).read_bytes())

def pin(p):
    p = Path(p)
    need(p.resolve(strict=True) == p and p.is_file() and not p.is_symlink(), "canonical regular input")
    b = p.read_bytes()
    return {"bytes": len(b), "sha256": hashlib.sha256(b).hexdigest()}

def fixed(p, expected):
    p = Path(p).absolute()
    need(pin(p) == expected, "input pin differs: " + p.name)
    return p

def put(p, value):
    with Path(p).open("x", encoding="utf-8") as f:
        json.dump(value, f, ensure_ascii=False, sort_keys=True, indent=2)
        f.write("\n")

def run(args):
    here = Path(__file__).resolve().parent
    root = here.parents[1]
    lock = load(root / "EXTERNAL-INPUTS.json")
    need(lock["version_code"] == 609 and lock["complete_owner_build_bound"] is True, "exact release 609")
    jar = fixed(args.jar, lock["owner_complete_jar"])
    config = load(args.config)
    java = fixed(config["tools"]["java"], lock["tools"]["java"])
    javac = fixed(config["tools"]["javac"], lock["tools"]["javac"])
    dep = fixed(config["compiler_dependencies"]["json-20240303.jar"], lock["compiler_dependencies"]["json-20240303.jar"])
    manifest = load(here / "INPUTS.json")
    need(manifest["schema"] == "hepta.public609.notes-portable-inputs.v1"
         and manifest["fixture_scope"] == "authored_public_examples"
         and manifest["original_private_owners_distributed"] is False, "public fixture boundary")
    hs = {}
    for name, expected in manifest["harnesses"].items():
        need(name in {"CompleteOwnerSuffixHost.java", "QuotedNoteLfHost.java"}, "two fixed harnesses")
        hs[name] = fixed(here / "src" / name, expected)
    need(len(hs) == 2, "both harnesses")
    fixtures = {}
    for name, expected in manifest["fixtures"].items():
        need(name in {"PUBLIC-SUFFIX.json", "PUBLIC-QUOTED-LF.json"}, "two authored fixtures")
        p = fixed(here / name, expected)
        need(load(p)["fixture_scope"] == "authored_public_examples", "authored fixture identity")
        fixtures[name] = p
    need(len(fixtures) == 2, "both fixtures")
    inputs = [jar, java, javac, dep, here / "INPUTS.json", Path(__file__).resolve(), *hs.values(), *fixtures.values()]
    before = {str(p): pin(p) for p in inputs}
    out = args.out.absolute()
    need(not out.exists() and root not in out.parents and out not in root.parents, "new output outside public source")
    out.mkdir(parents=True, mode=0o700)
    classes = out / "harness-classes"
    empty = out / "empty-sourcepath"
    classes.mkdir()
    empty.mkdir()
    env = dict(os.environ)
    for k in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS", "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH"):
        env.pop(k, None)
    env.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC")
    report = {"schema": "hepta.public609.notes-portable.v1", "passed": False,
              "compiled_app": pin(jar), "groups": [], "commands": [],
              "fixture_scope": "authored_public_examples", "original_private_owners_distributed": False,
              "production_overlay": False, "production_source_compiled": False,
              "phone_operations": 0, "model_executions": 0,
              "cases_are_structural_replays_not_new_device_trials": True}
    def command(label, argv):
        p = subprocess.run(list(map(str, argv)), stdin=subprocess.DEVNULL,
                           env=env, capture_output=True, timeout=120)
        for suffix, raw in (("stdout", p.stdout), ("stderr", p.stderr)):
            with (out / (label + "." + suffix)).open("xb") as f:
                f.write(raw)
        report["commands"].append({"name": label, "exit_code": p.returncode,
                                   "stdout": pin(out / (label + ".stdout")),
                                   "stderr": pin(out / (label + ".stderr"))})
        need(p.returncode == 0, label + " failed; preserve original local logs")
        return p.stdout
    try:
        command("01-javac", [javac, "-encoding", "UTF-8", "-proc:none", "-implicit:none",
                            "-sourcepath", empty, "-cp", os.pathsep.join(map(str, (jar, dep))),
                            "-d", classes, hs["CompleteOwnerSuffixHost.java"], hs["QuotedNoteLfHost.java"]])
        actual_classes = {p.relative_to(classes).as_posix() for p in classes.rglob("*.class")}
        need(actual_classes == {
            "org/trillionnium/hepta/local/CompleteOwnerSuffixHost.class",
            "org/trillionnium/hepta/local/QuotedNoteLfHost.class"}, "harness-only compile; no production overlay")
        classpath = os.pathsep.join(map(str, (classes, jar, dep)))
        expected_origins = {
            "org.trillionnium.hepta.local.NotesOwnerIntent",
            "org.trillionnium.hepta.local.GeneralAppNoteFields",
            "org.trillionnium.hepta.local.TaskAuthorization",
            "org.trillionnium.hepta.background.GeneralAppTaskIntent",
            "org.trillionnium.hepta.background.FixedIntentTools"}
        groups = [
            ("suffix", "CompleteOwnerSuffixHost", "PUBLIC-SUFFIX.json", 35, 118,
             "hepta.notes-complete-owner-suffix-host.v1"),
            ("lf", "QuotedNoteLfHost", "PUBLIC-QUOTED-LF.json", 24, 138,
             "hepta.notes-named-quoted-lf-host.v1")]
        for index, (name, main, fixture, cases, checks, schema) in enumerate(groups, 2):
            raw = command("%02d-%s" % (index, name),
                          [java, "-cp", classpath, "org.trillionnium.hepta.local." + main,
                           fixtures[fixture], "full-jar"])
            result = json.loads(raw)
            need(result["schema"] == schema and result["passed"] is True
                 and result["cases"] == cases and result["checks"] == checks
                 and result["mode"] == "full-jar"
                 and result["candidate_source_overlay"] is False
                 and result["model_inference_claimed"] is False
                 and result.get("phone_operations", 0) == 0
                 and result.get("actual_phone_execution", False) is False, "original suite scope and counts")
            origins = result["origins"]
            need(len(origins) == 5 and {r["class"] for r in origins} == expected_origins, "complete production origin set")
            for row in origins:
                u = urllib.parse.urlsplit(row["code_source"])
                need(u.scheme == "file" and u.netloc == "" and u.query == "" and u.fragment == ""
                     and Path(urllib.parse.unquote(u.path)).resolve(strict=True) == jar,
                     "production loaded from actual complete JAR")
            report["groups"].append({"name": name, "cases": cases, "checks": checks,
                                     "passed": True, "production_code_sources_verified": 5,
                                     "production_jar_sha256": lock["owner_complete_jar"]["sha256"],
                                     "fixture_scope": "authored_public_examples",
                                     "results": result["results"]})
        need(all(pin(Path(p)) == expected for p, expected in before.items()), "inputs changed")
        report.update(passed=True, total_cases=59, total_checks=256,
                      general_intent_crlf_admitted=False,
                      earlier_general_cr_refusal_preserved=True)
    except Exception as exc:
        report["error"] = type(exc).__name__ + ": " + str(exc)
    put(out / "RESULT.json", report)
    print(json.dumps({"passed": report["passed"], "result": str(out / "RESULT.json"),
                      "cases": report.get("total_cases"), "checks": report.get("total_checks"),
                      "error": report.get("error")}, sort_keys=True))
    return 0 if report["passed"] else 1

if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--jar", type=Path, required=True)
    p.add_argument("--config", type=Path, required=True)
    p.add_argument("--out", type=Path, required=True)
    raise SystemExit(run(p.parse_args()))
