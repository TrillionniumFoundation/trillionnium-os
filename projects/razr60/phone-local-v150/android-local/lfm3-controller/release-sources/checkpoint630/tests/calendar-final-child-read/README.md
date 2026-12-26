# Calendar final-child read: fixed HOST regression for 589

The three original authored fixtures are restored byte-for-byte to the accepted calendar candidate. `requireGraphChild` and `finalGraphChildMissing` are the current production private names. The 588-only two-name reflection adaptation remains in CALENDAR588-PUBLIC-FIXTURE.json and its historical Git tree; it is not the current test input.

Only a private typed child miss from complete graph construction may enter the existing one-time calendar final reread. The real GENERAL_APP_ACTION guard, target/subtree identity, year proof, 2,500 ms freshness and all read/work/lease deadlines remain. Action-path disappearance still rejects. No partial graph, renewed proof, input replay or model request is introduced.

The original complete candidate JAR and **22 cases / 239 checks** remain in [the original summary](../../CALENDAR-FINAL-CHILD-HOST-SUMMARY.json). The relevant production class family is byte-identical in current 589. The [six source operations](SOURCE-OPERATIONS.json) and [patch](SOURCE.patch) remain original; this publication did not rerun them. The actual589 JAR is 7,337,661 bytes, SHA256 `033047a6f73ce1505187616492b95067d1acec022e2d7e7970fd022ba910938c`, with 2,473 classes; the independent public JAR is identical.

## Public input boundary

failure-clock.json retains only eight consumed fields: error, dispatch_attempted, accepted and final_input_read.{complete,graph_reads,started_elapsed_ms,finished_elapsed_ms,read_deadline_elapsed_ms}. It describes the original refused read. Raw graphs, task content, device identity and private logs are excluded. The public minimal projection was not rerun during publication; the accepted original fixture consumed the same eight values in the retained original record.

Rect and AccessibilityNodeInfo are explicit HOST-only carriers. They must never be included in production. These tests are not OEM accessibility executions.

## Reproduction recipe

From current/, provide the exact locked JDK/dependencies through an external CONFIG.example.json copy and choose a new absolute output outside the source tree. This retained recipe compiles all **551 production sources**, checks the full class map and JAR, then compiles the three fixtures separately. It does not call D8 or sign/install an APK. This is a recipe, not an additional claimed execution.

```sh
python3 -I -B - /absolute/calendar-build-config.json /absolute/new-calendar-host-run <<'PY'
import importlib.util, json, os, pathlib, subprocess, sys, zipfile
root = pathlib.Path.cwd().resolve()
config_path, out = map(pathlib.Path, sys.argv[1:])
assert config_path.is_absolute() and out.is_absolute()
assert not out.exists() and root not in out.parents and out not in root.parents
spec = importlib.util.spec_from_file_location("public_builder", root / "build/build_public.py")
b = importlib.util.module_from_spec(spec)
spec.loader.exec_module(b)
b.verify(root)
manifest = b.load(root / "PUBLIC-SOURCE-MANIFEST.json")
lock = b.load(root / "EXTERNAL-INPUTS.json")
cfg = b.load(config_path)
assert set(cfg) == {"tools", "compiler_dependencies"}
assert set(cfg["compiler_dependencies"]) == set(lock["compiler_dependencies"]) == set(b.ORDER)
assert lock["compiler_order"] == b.ORDER
tool = {n: b.checked(cfg["tools"][n], lock["tools"][n]) for n in ("java", "javac")}
deps = [b.checked(cfg["compiler_dependencies"][n], lock["compiler_dependencies"][n]) for n in b.ORDER]
expected = b.load(root / "EXPECTED-APPLICATION-CLASSES.json")
summary = b.load(root / "CALENDAR589-PUBLIC-FIXTURE.json")
out.mkdir(mode=0o700)
(out / "tmp").mkdir()
env = dict(os.environ)
for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS",
            "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH", "HEPTA_APK_SIGN_PASSWORD"):
    env.pop(key, None)
env.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC",
           TMPDIR=str(out / "tmp"), SOURCE_DATE_EPOCH="315532800")

def run(label, argv, timeout):
    p = subprocess.run(list(map(str, argv)), stdin=subprocess.DEVNULL,
                       stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                       env=env, cwd=out, timeout=timeout)
    (out / (label + ".stdout")).write_bytes(p.stdout)
    (out / (label + ".stderr")).write_bytes(p.stderr)
    assert p.returncode == 0, (label, p.returncode)
    return p.stdout

classes = out / "production-classes"
classes.mkdir()
sources = [root / "source" / n for n in sorted(manifest["files"])
           if n.startswith("src/") and n.endswith(".java")]
assert len(sources) == 551
run("compile-all-production",
    [tool["javac"], "--release", "8", "-proc:none", "-implicit:none",
     "-sourcepath", "", "-encoding", "UTF-8", "-cp", os.pathsep.join(map(str, deps)),
     "-d", classes, *sources], 600)
jar = out / "compiled-app.jar"
with zipfile.ZipFile(jar, "x") as z:
    for p in sorted(classes.rglob("*.class")):
        b.put(z, p.relative_to(classes).as_posix(), p.read_bytes())
assert b.zmap(jar) == expected and len(expected) == 2473
assert b.pin(jar) == summary["complete_production_jar"]

fixture_sources = [b.checked(root / r["path"], {"bytes": r["bytes"], "sha256": r["sha256"]})
                   for r in summary["fixture_sources"]]
assert len(fixture_sources) == 3
fixture_classes = out / "fixture-classes"
fixture_classes.mkdir()
cp = os.pathsep.join(map(str, [jar, *deps]))
run("compile-fixtures",
    [tool["javac"], "-J-Xmx384m", "-encoding", "UTF-8", "-source", "8", "-target", "8",
     "-proc:none", "-implicit:none", "-sourcepath", "", "-cp", cp,
     "-d", fixture_classes, *fixture_sources], 75)
raw = run("calendar-host",
    [tool["java"], "-Xmx256m", "-cp", os.pathsep.join(map(str, [fixture_classes, jar, *deps])),
     "org.trillionnium.hepta.local.CalendarFinalChildReadHost", "true",
     root / "tests/calendar-final-child-read/failure-clock.json", jar], 75)
result = json.loads(raw)
assert result["passed"] and result["candidate_mode"]
assert (result["cases"], result["checks"]) == (22, 239)
print(json.dumps({"passed": True, "cases": 22, "checks": 239,
                  "complete_production_jar": b.pin(jar), "phone_operations": 0}))
PY
```


The complete JAR and CodeSource checks are required. No current 589 calendar navigation, authentication, business completion or cleanup is implied. [Current qualification](../../HOST-QUALIFICATION589.json).
