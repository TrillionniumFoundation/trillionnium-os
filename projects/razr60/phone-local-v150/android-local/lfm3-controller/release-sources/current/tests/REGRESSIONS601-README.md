# 601 HOST regression sources

These tests exercise production classes from the complete 601 JAR. They are separate from the 555 application Java sources and are not packaged into the App. The 17 historical public test files are preserved byte for byte.

| Group | Production path exercised | Recorded complete-601-JAR result | Limit |
|---|---|---:|---|
| Routing response retirement | Private `selectAutomaticApp`, its original `Round`, and `WarmProcessSession` with a controlled HOST worker | 4 cases / 74 checks | Does not execute the whole task, an NPU SDK, or Android generation cleanup. |
| Grounded click menu | The real `GeneralAppObservation` constructor with authored AX-like nodes and the existing action policy | 5 cases / 41 checks | No phone input or model inference; dispatch and confirmation checks remain independent. |

The exact public sources are listed in [REGRESSIONS601-SOURCE-MANIFEST.json](REGRESSIONS601-SOURCE-MANIFEST.json). All nodes, catalogues and providers in these two groups are synthetic; the separate empty-layout fixture is also authored HOST data. Actual task captures, private deployment inputs, raw phone process output and recorded qualification result files are not included.

The complete 601 qualification also passed the FileManager empty-layout Java and paired-reader groups with its original private input. A separate [public authored-layout package](filemanager-empty-result/README.md) is included here and was checked against the same complete 601 JAR: 41 Java cases / 108 checks and 32 paired Python cases / 64 checks. Its 44 nodes are constructed HOST data, not a saved phone AX tree. The actual private capture remains excluded, and its historical false result is not changed into a phone success by either HOST run.

## Reproduce with complete JARs

Use a Linux HOST with Python 3 and the pinned Java tools and dependencies from the public build configuration. First build the public 600 source at commit `67e510e8fb4b45feed98b9c9ff64eb33f1509ffa` and this 601 source with the unchanged eight-step public builder. Their complete JAR pins are:

- 600: 7,394,404 bytes, SHA-256 `c40eff148bedd8ba3b2db62aeed7220859b58183bb110066856dd40a53449192`.
- 601: 7,396,303 bytes, SHA-256 `06db4e51313c31138395bbd317d2ae0b165f0bc14b5a1d57a4c571ef8adbe5d1`.

Create caller-local input files. The following uses the same tool configuration as the public build and verifies its tool/dependency pins before recording paths. Supply absolute paths to the current source capsule, build configuration, two JARs and a new input directory.

```sh
python3 - /path/to/current /path/to/build-config.json \
  /path/to/public600/compiled-app.jar /path/to/public601/compiled-app.jar \
  /path/to/new-test-inputs <<'PY'
import hashlib, json, pathlib, sys
root, config_path, old_jar, new_jar, out = [pathlib.Path(x).resolve() for x in sys.argv[1:]]
def pin(path):
    path = path.resolve()
    raw = path.read_bytes()
    return {"path": str(path), "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}
def short(row):
    return {k: row[k] for k in ("bytes", "sha256")}
def save(path, obj):
    with path.open("x", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, sort_keys=True, indent=2)
        f.write("\n")
lock = json.loads((root / "EXTERNAL-INPUTS.json").read_text())
config = json.loads(config_path.read_text())
test_manifest = json.loads((root / "tests/REGRESSIONS601-SOURCE-MANIFEST.json").read_text())
for name, expected in test_manifest["files"].items():
    assert short(pin(root / name)) == expected, name
tools = {name: pin(pathlib.Path(config["tools"][name])) for name in ("java", "javac")}
dependencies = {name: pin(pathlib.Path(config["compiler_dependencies"][name])) for name in lock["compiler_order"]}
for name, row in tools.items():
    assert short(row) == lock["tools"][name], name
for name, row in dependencies.items():
    assert short(row) == lock["compiler_dependencies"][name], name
old_ref, new_ref = pin(old_jar), pin(new_jar)
assert short(old_ref) == {"bytes": 7394404, "sha256": "c40eff148bedd8ba3b2db62aeed7220859b58183bb110066856dd40a53449192"}
assert short(new_ref) == lock["owner_complete_jar"]
out.mkdir()
compiler = {"tools": tools, "dependencies": dependencies,
            "javac_dependency_order": [dependencies[name]["path"] for name in lock["compiler_order"]]}
save(out / "COMPILER-INPUTS.json", compiler)
ci = pin(out / "COMPILER-INPUTS.json")
r = root / "tests/routing-response-retirement"
save(out / "ROUTING.json", {
    "schema": "hepta.routing-completed-response.inputs.v1",
    "compiled_app": new_ref, "baseline_jar": old_ref, "compiler_inputs": ci,
    "harness": pin(r / "RoutingResponseRetirementHost.java"),
    "worker": pin(r / "host_warm_worker.py"),
    "ports": [pin(p) for p in sorted((r / "ports").rglob("*.java"))]})
m = root / "tests/grounded-click-menu"
save(out / "CLICK-MENU.json", {
    "parent_jar": old_ref, "compiler_inputs": ci,
    "candidate_source": pin(root / "source/src/org/trillionnium/hepta/local/GeneralAppObservation.java"),
    "harness": pin(m / "GroundedClickMenuHost.java"),
    "ports": [pin(p) for p in sorted((m / "ports").rglob("*.java"))]})
PY
```

Run the preserved entry points with fresh output directories:

```sh
python3 tests/routing-response-retirement/RUN_HOST.py \
  --inputs /path/to/new-test-inputs/ROUTING.json --out /path/to/new-routing-result
python3 tests/grounded-click-menu/RUN_HOST.py \
  --inputs /path/to/new-test-inputs/CLICK-MENU.json \
  --compiled-app /path/to/public601/compiled-app.jar --out /path/to/new-click-menu-result
```

The routing command includes the original one-case 600 reproduction (exit 143) before the four candidate cases. The recorded 601 qualification reused its already recorded 600 reproduction; that historical run is not counted as another 601 case. The click-menu command uses the full-JAR mode. Do not supply a routing `candidate_source` or omit the click-menu `--compiled-app` argument when checking the complete release: those other modes compile a HOST-only production candidate.

Both entry points compile only their test harness and Android HOST ports in the commands shown above. Harness assertions check production CodeSources. A successful HOST result does not establish phone business success, model accuracy, NPU numerical correctness, a current selected model, or cancellation/cleanup on Android.
