# Hepta 262 — local background window reads

This checkpoint binds exact **262 / `0.262.0-local-bg-window-read`** source to two independent complete builds, eight HOST gates against the final product JAR, one signature using the existing certificate, and actual installation preserving app data. It records an installation/publication snapshot. It does not claim successful Notes, Calculator, Ctrip, shopping, all-app qualification, or measured Android speedup.

## Four source changes from frozen 261

The 1,595-member source manifest changes `BackgroundDisplayBroker.java`, `GeneralAppObservation.java`, `AndroidManifest.xml` and the current-history build qualifier. There are no added or removed members; the other 1,591 source hashes are identical.

The Broker removes redundant outer full guards immediately before existing window reads. Each read keeps its original internal guard and post-read checks. Before and after the read, a local binding checks request identity, operation, task, target, package, generation, scope, active ownership, lease state and the original deadline. Missing, replaced, expired, closing, retired, wrong-operation and cross-scope requests fail. No result is cached across requests or phases.

Back retains both complete window reads, namespace/geometry checks, the final guard before listener registration, callbacks/tokens and the original 1,500 ms PreparedBack validity. Its local deadline and the helper use the same `min(request.deadline, lease.expires)`. No request is replayed, proof renewed or deadline extended. Failure precedence and diagnostic phase can differ after removal of a redundant guard; exception ordering is not claimed byte-identical.

HOST call-shape counts decrease from five to four direct full guards for the ordinary window path, and eight to six for Back preparation. Monitor activity and resampling are excluded. Framework and Binder boundaries are synthetic in these tests; these counts are not phone timings.

The Observation change excludes offered confirmation actions lacking required original confirmation text, and exposes bounds already associated with offered visual nodes. Final live-node, ownership, original-text, input and freshness checks remain. It does not fabricate visual targets or grant arbitrary-coordinate authority. Inherited Graph D ordering, progress prompt, timing audit, Snapshot cleanup repair and diagnostics remain.

## Artifact identity

| Artifact | SHA-256 |
|---|---|
| Complete JAR | `e2d27dd62fc9877206ead34eb2c3c2bb430313acd169d78ee293b645f1d6fcaf` |
| Unsigned APK, both builds | `cc6b9bef0c63a370d75fd717782badf5988016a3c9b39d7a8ffdb0e4507eb208` |
| Signed and installed APK | `4bd3ce39292efdfeb97ed33754c43ecc771ca15893e112e07d11f38cdc7cf1f4` |
| Source manifest | `a130b49c021bb04a88b1b990fcae8866a9929ba91415c2a052bff2755babf72d` |
| Build/source closure | `3c17a7b6ef90c63527d3c126a9255d9b43f3daf348693d2d181f81f0d097454f` |
| Actual signing report | `ac25c7190aa45fcbd26965a4e5890b8170cd1686f25525d91e297a73b3ff8f04` |
| Actual installation report | `f59bcd858bc4aea0a670dfa04f47f153c20655bed545e0078d6973501dadf17a` |

Both builds compiled all **403 Java sources** into **1,823 classes**, reusing zero compiler objects. The entire JAR, unsigned APK and all **69 payload members** are byte-identical between builds. All **45 native payload members** remain identical to 261; none was rebuilt. No INTERNET permission was added.

Signing occurred once with the existing certificate; signed payload equals qualified unsigned payload. Installation preserved all **49 model files**, runtime and preferences. The installer issued zero main/cover inputs, task movements or removals. Independent before/after snapshots found specified retired resources absent and physical task rows/focus unchanged. These bounded observations do not assert continuous foreground state or subsequent business success.

## Eight final-JAR HOST gates

Every gate executes the exact complete final JAR above. Original reports under `host/` are hash-bound by the signing qualification and `provenance/HOST-SUMMARY.json`.

| Gate | Final result |
|---|---|
| Model/tools/routing/preparation cohort | Qwen4 UI 22, contract 8, tools 40; routing 12; preparation 32; MiniCPM 78; old profile/tool/catalogue digests unchanged |
| Current-history Snapshot | 23 cases / 567 assertions, plus retained raw/physical/history fixtures |
| Broker diagnostics | Boot 21 / 316; typed gate 31 / 234; retained diagnostics 20 / 210 |
| Observation timing | 13 / 128 |
| Final Graph D ordering | 26 / 87 |
| Generic progress prompt | 25 / 344 |
| Window request binding | 22 / 134; baseline 5 / 34 |
| Confirmation/visual-node projection | 27 / 139; baseline 7 / 41 |

HOST tests prove tested production methods under explicit fixtures. They do not establish model accuracy, Android performance or background business completion. The automatic General-app entry retains its model admission rules; this version does not add automatic visual routing. Separate version-bound text consumers and manual-VL plans are published independently.

Qwen4 weights are not imported or executed by this phone checkpoint. There are no model downloads or inventory changes in this publication, and no newer native runtime performance claim. Existing 4 KiB native page-size qualification remains; 16 KiB portability is not asserted.

## Source coverage and reproduction

Git `source/` contains **1,568 exact public files**, inheriting the verified 261 tree and replacing four manifest-bound files. `SOURCE-MANIFEST.json` identifies all **1,595** product members. `DELTA-MANIFEST.json` binds old/new hashes and Git blob identities.

The same **23 generated native dependencies** and **four private provenance files** remain outside Git. Their hashes are in `NATIVE-ARTIFACTS.json` and `WITHHELD-PROVENANCE.json`. Models, APKs, JARs, native binaries, signing keys, device identifiers and original private phone records are not uploaded. Public summaries preserve original report hashes.

Given the exact signed APK, verify or restore the 23 native dependencies:

```sh
python3 materialize_native.py --apk /absolute/path/hepta-local-0.262.0-local-bg-window-read.apk --check-only
python3 materialize_native.py --apk /absolute/path/hepta-local-0.262.0-local-bg-window-read.apk
python3 verify_source.py
```

`verify_source.py` checks exact bytes and permits only disclosed missing members; `--require-complete` rejects any missing member. Native materialization does not reconstruct the four withheld provenance files. A public checkout therefore is not a complete standalone build closure, even after native restoration. Scripts under `build/` retain pinned dependencies and do not acquire toolchains, credentials or private evidence automatically.

The complete qualified source, original evidence, signed APK and rollback remain in the controlled HOST workspace. Later phone attempts must retain their own failures, original deadlines, cleanup observations and independent business oracles.
