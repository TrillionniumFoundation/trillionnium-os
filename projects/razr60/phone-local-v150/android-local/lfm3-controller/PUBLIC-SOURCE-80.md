# Hepta v80 public source increment

This increment makes the v80 controller changes reviewable from public base
`b041f447e6cbe46510c49dbdbd4a1e567b8e5b6b`. The source reference is
`d4e40c5445cec84b3d3f8f4b103a6081851719c2`; its immediate v79 source reference is
`78f103072932d7f2d9b06f53104afca59c84605f`.
The manifest declares Android versionCode 80 and
`0.80.0-local-agent-fixes`. This public tree is a curated source increment;
it is not the private build bundle, an installed APK, or a claim that every
application task now succeeds. The exact v79 reference is recorded in the
public change inventory.

## Engineering changes

The production Java, native worker and build-script changes included here are
copied without modifying their implementation. The increment includes the
GenieX 0.12 ABI update, exact prompt accounting and sampler fields, local model
profiles and native worker lifecycle changes, and scoped native background
app workflows developed after the public base.

The immediate v79-to-v80 changes address three concrete areas:

* The Mobi model bundle can enter through the app's offline import path, with
  fixed inventory, hashes, file ownership and atomic publication checks. Its
  small-payload host tests do not import the complete model or run inference.
* Ctrip's ordinary form observation can retain and serialize its complete
  historical census evidence. That evidence remains a form observation and
  cannot become flight results, a calendar action or business completion.
* A model-selected Xiaomi detail disclosure uses a bounded scroll attempt and
  current source, profile, pixel and lifecycle checks. It does not classify a
  SKU sheet, authorize order submission or prove checkout completion.

Task ownership, original deadlines, cancellation and cleanup remain part of
the production control path. Local model output alone does not establish a
successful business operation. Device test results belong to the exact source,
APK, model and task that produced them.

## What is public

`PUBLIC-CHANGE-MANIFEST.json` lists the source increments by relative path,
byte count and SHA-256. `SOURCE-MANIFEST.json` covers the complete resulting
subtree, including unchanged historical public files. `PUBLIC-SOURCE-EXCLUSIONS.json`
describes the categories omitted from this increment.

Included native headers retain their copyright, license and upstream pins.
GenieX headers use their BSD-3-Clause notice, llama headers retain the upstream
MIT license, and the vendored nlohmann headers retain their own MIT notice.
No new SDK binaries, model weights, signing keys or Android artifacts are
included. Model download inventories are identities, not model payloads or a
redistribution of their licenses.

Private phone captures, machine-specific compiler receipts, operational
qualification bundles and machine-bound replay helpers are excluded. Historical
public evidence from the base commit is not relabeled as v80 evidence. Native
packaging pins that refer to a historical compiled worker retain their original
semantics; a boolean in such a file is not qualification of this public tree.

## Reproducible public checks

Run with an existing non-root POSIX environment, Python 3.10+, JDK 17, and the
exact `org.json:json:20240303` JAR. The required JAR is 78,332 bytes with SHA-256
`3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed`.
Download dependencies from their normal upstream distribution; this increment
does not vendor the JAR.

```sh
python3 -B tools/verify_source.py
python3 -B tools/run_public_source_checks.py \
  --out /absolute/new/public-host-checks \
  --java-home /absolute/path/to/jdk-17 \
  --json-jar /absolute/path/to/json-20240303.jar
```

The public runner compiles and executes the existing Ctrip form-history,
offline Mobi bundle-import and Xiaomi detail-scroll host tests. It verifies
the complete public source manifest before and after them. Xiaomi uses an
explicitly synthetic PNG and lifecycle fixture; no private replay is supplied.
The result names these selected checks and keeps full-suite, Android, model,
phone and business qualification false.

The canonical `tools/run_host_checks.py` remains unchanged. It depends on
additional exact historical fixtures and build provenance that this increment
does not distribute. A missing input must remain a failure; substituting empty
files, sanitized success receipts or a selected-suite result does not satisfy
the canonical gate.

## Build and runtime limits

The current native library ABI is GenieX 0.12, fixed by
`native/geniex-runtime-pins.json`. `GENIEX012-RUNTIME.md` describes the original
v70 migration; its historical packaging and Mobi statements are not a current
v80 capability matrix. `native/runtime-candidates/mobi047/INTEGRATION.md`
describes the later explicit Mobi engine path.

`build_mac.py`, `assemble_pocket4.py` and the native verifiers preserve their
original dependency and artifact gates. Full APK assembly additionally needs
the exact separately built worker groups, their original build provenance and
appropriate signing material. Some of those inputs, including the current
machine-bound Mobi packaging pins, are intentionally absent here. This public
increment does not claim a standalone, fully reproducible signed APK build.
See [PUBLIC-BUILD.md](PUBLIC-BUILD.md) for the source/build boundary.

The controller manifest has no INTERNET permission and it uses local model
workers. Target apps can still require their own network connections. The
background broker also has Android privilege and lifecycle requirements;
local inference does not imply that USB, wireless debugging or an unprivileged
app alone provides those privileges. Disconnect/reboot behavior, simultaneous
physical-screen use, acceleration, Stop and completed app tasks require their
own device acceptance. This source publication does not perform those tests.
