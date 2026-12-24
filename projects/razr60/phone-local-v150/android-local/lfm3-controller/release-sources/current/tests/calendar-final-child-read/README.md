# Calendar final-child read: fixed HOST regression

The two authored Android carriers remain byte-identical. The Java fixture retains every case and assertion; only two reflected private names are adapted to the actual588 production class: `requireGraphChild` becomes `requireCompleteGraphChild`, and `finalGraphChildMissing` becomes `completeGraphChildUnavailable`. Reversing these two string replacements reproduces the entire original fixture.

## Change and evidence scopes

Only a private typed child miss from complete graph construction may enter the existing one-time calendar final reread. The real `GENERAL_APP_ACTION` guard, target and subtree identity, year proof, 2,500 ms freshness and all read/work/lease deadlines remain. Action-path disappearance still rejects. No partial graph, renewed proof, input replay or new model request is introduced.

The peer's original complete candidate JAR and **22 cases / 239 checks** remain historical in [the original summary](../../CALENDAR-FINAL-CHILD-HOST-SUMMARY.json). Its [six source operations](SOURCE-OPERATIONS.json) and [patch](SOURCE.patch) are preserved. They are not relabelled as588 results.

The actual588 complete JAR is 7,334,771 bytes, SHA256 `81339d74982e20ec456db636ae14375ab6605e483eb3e02bd29b01e937899c90`, with 2,472 classes. The independently rebuilt public JAR is byte-identical. Existing actual588 calendar22/197, fresh-read30/370 and paired-reader39/75 results are recorded separately in [HOST-QUALIFICATION588.json](../../HOST-QUALIFICATION588.json).

This publication has not rerun this peer22/239 fixture. [CALENDAR588-PUBLIC-FIXTURE.json](../../CALENDAR588-PUBLIC-FIXTURE.json) pins the adapted sources and actual588 JAR, preserves the original expected counts, and explicitly records that boundary. The command below is a reproduction recipe, not a claim of an additional test execution.

## Public input boundary

`failure-clock.json` retains only the eight fields that the unchanged fixture reads: `error`, `dispatch_attempted`, `accepted`, and `final_input_read.{complete,graph_reads,started_elapsed_ms,finished_elapsed_ms,read_deadline_elapsed_ms}`. It describes the original refused graph read, not a successful retry. Its three clock values are the minimum numeric failure projection. Task identities, target content, raw graph/AX data, device identifiers, credentials and private Phone logs are omitted.

The Android Rect and AccessibilityNodeInfo classes are explicit HOST-only carriers. The Java test uses authored objects and an injected clock port; it is not an OEM accessibility execution. Never package these fixture classes into the App. The eight-field public projection was not separately executed during publication; the accepted original execution used the same consumed values within the retained private record.

## Reproduce the complete JAR and fixture

Work from the capsule's `current` directory. Fill an external copy of `CONFIG.example.json` with the exact locked full JDK and eight ordered compiler dependencies. Choose an absolute, nonexistent output directory outside this source tree. No model weights or private Phone records are needed for this HOST-only check.

The following command reuses the existing public builder's checked-input and deterministic archive functions. It compiles **all 550 production sources first**, verifies the entire candidate class map and JAR SHA, then compiles only the three fixtures into a different directory. It does not call the APK builder or D8, and it does not include fixture classes in the production JAR. Keep the original stdout/stderr files if a step fails.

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
summary = b.load(root / "CALENDAR588-PUBLIC-FIXTURE.json")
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
assert len(sources) == 550
run("compile-all-production",
    [tool["javac"], "--release", "8", "-proc:none", "-implicit:none",
     "-sourcepath", "", "-encoding", "UTF-8", "-cp", os.pathsep.join(map(str, deps)),
     "-d", classes, *sources], 600)
jar = out / "compiled-app.jar"
with zipfile.ZipFile(jar, "x") as z:
    for p in sorted(classes.rglob("*.class")):
        b.put(z, p.relative_to(classes).as_posix(), p.read_bytes())
assert b.zmap(jar) == expected and len(expected) == 2472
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

The expected complete JAR and class-map comparison are required; a test-only production directory is not an acceptable substitute. The original compilation warnings are retained in the published result summary. Passing this HOST fixture does not establish successful Phone navigation, authentication, calendar selection or cleanup. Private588 has separately been signed and installed; successful588 calendar navigation and shutdown remain pending. The public unsigned APK has not been signed or installed.
