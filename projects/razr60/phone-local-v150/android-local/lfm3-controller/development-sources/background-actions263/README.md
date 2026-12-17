# Hepta 263: compact Qwen tools and explicit visual routing

Version `0.263.0-local-bg-compact-vl` has been built independently twice, tested by thirteen HOST groups against the complete final application JAR, and signed once with the existing application certificate. This checkpoint records the signed candidate. It does not record an installation or a successful Android business task.

The previous 262 checkpoint and all unrelated repository files remain intact. The new source tree is assembled from the exact public 262 tree and sixteen exact text-file additions or replacements. The complete build also adds one generated native worker, which is distributed through the signed APK rather than as a Git binary.

## What changed

### Qwen3.5 compact-v2 tool protocol

The Qwen3.5 dialect has its own v2 schema. The model emits the variable decision fields, including the action, node identifier and applicable payload. Fields already fixed by the same immutable policy, such as the observation identity, target package and offered label, are recovered from that policy before the existing action-decision and exchange checks run. Unknown, duplicate, legacy and mixed-version fields are rejected. The exact compact wire bytes and normalized decision bytes remain separately identified in evidence. Assistant history retains the compact arguments expected by the v2 schema; accepted-effect provenance remains intact.

The Java serializer and native C producer were qualified together, including Unicode escaping and strict grammar cases. The old Qwen v1 native dialect remains available. LFM and Qwen4 contracts retain their existing behavior. The separately qualified typed-v2 HOST consumers are included under `host/compact-consumer/`; they preserve old v1 and visual evidence paths. A business publisher must bind those consumers to its actual installed APK and ordinary driver before collecting new device evidence. This checkpoint creates no phone sessions or business plans.

Only `libhepta_local_runner.so` changes among the 45 native APK members. All 44 other native members, including SDK and HTP libraries, are byte-identical to 262. The exact cross-compilation receipt is included at `source/provenance/qwen35-compact263/NATIVE-BUILD.json`. The complete Java/APK builder consumes that already-qualified worker; its `native_rebuilt=false` field refers to APK assembly, not to the earlier worker cross-compilation. This is not a vendor SDK upgrade.

### Visual application entry and recovery behavior

The General route admits the existing visual-tools profile for an explicit, unambiguous application name. It retains the catalogue, owner, installed-application and current observed-node checks. This does not add coordinate actions on empty accessibility trees, Canvas or WebView content.

The permission-chain reader reuses the existing complete TaskFragment proof when preserving unrelated tasks. It neither acquires authority to change those tasks nor relaxes the owned-target permission state. The recovery button uses the original native lease-expiry predicate before becoming available and schedules only a cancellable UI refresh. It never invokes cleanup automatically.

Bounded startup diagnostics copy facts from existing screen-lease, accessibility and broker observations. They add no new device query, retry, timeout extension or action authority. These records are intended to distinguish the next real startup failure; they do not establish the cause of the earlier missing accessibility window.

## Qualification and exact artifacts

| Artifact | Exact identity |
| --- | --- |
| Complete application JAR | 5,396,503 bytes; SHA-256 `6ed756ad6578faa69593a82fe69b4c705ce1beb2ed4f01518b6ee590c778110f` |
| Signed APK | 49,812,998 bytes; SHA-256 `3a4fd9f3e9acfe804a6968392b54f2d62f76be5f36cb102756e3160fbf0d6a7d` |
| Signing certificate | SHA-256 `202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5` |
| Full source manifest | 1,599 files; SHA-256 `3d0da8f02bd0f4fa41cd1c377071d35344a0f184a950994097cdf3c00584f568` |
| Original first build result | SHA-256 `20eef769179e3582f5ec300ec496ac2b6e72c2bfd79ddd8dbfc816d6411c5e75` |
| Original independent second build result | SHA-256 `99278ca854c1609f0ecef80dc44bacc5a4253d94f2d64cbb888d21ebea69fadc` |
| Original signing result | SHA-256 `cfe613d0a0e8db923f5e064a375336fe2c402e477703dd9afe80cf4d5f320050` |

Each complete build compiles all 405 Java sources into 1,828 classes. The two JARs, unsigned APKs and all 69 APK payload members are byte-identical. The application retains `classes2.dex` and has no INTERNET permission. Public verification passed without loading signing credentials. Actual signing invoked the signer exactly once and verified the signed payload against the qualified unsigned APK.

The thirteen final-JAR HOST groups cover combined legacy/profile/routing contracts, compact Java/C receipts, broker diagnostics, generic prompt/history behavior, observation projections, final-read ordering, permission fragments, recovery UI eligibility, current-history snapshot rebinding, observation timing, startup trace, explicit visual routing and window-read boundaries. All execute the same final complete JAR with explicit HOST fixtures at Android boundaries. The compact group includes 54 Java cases with 106 assertions and six C-to-Java receipt cases with 15 assertions. The separate typed consumer qualification has 13 cases and 364 assertions, including original historical v1 evidence and clearly labelled synthetic v2 owner envelopes.

The original compact-wrapper setup failure remains recorded in `provenance/HOST-SUMMARY.json`: it incorrectly selected a unique APK in a directory that intentionally retains both aligned and unaligned outputs. The corrected wrapper binds the exact qualified APK path and digest; no product bytes changed. Previously successful old-version fixtures were not repeatedly executed to inflate final-version coverage.

See `provenance/HOST-SUMMARY.json`, the thirteen original `host/*-HOST-RESULT.json` files, `provenance/BUILD-SUMMARY.json`, `provenance/PUBLIC-VERIFY-SUMMARY.json` and `provenance/SIGNING-SUMMARY.json` for their original report identities and execution boundaries.

## Source coverage and reconstruction

The public source tree contains 1,571 exact files: 1,555 reused unchanged from the public 262 tree and sixteen exact text-file changes. The full product manifest contains 1,599 files. Twenty-four generated native dependencies are deliberately omitted from Git; `NATIVE-ARTIFACTS.json` maps every one to an exact member of the signed APK. Four unchanged private provenance files remain hash-only in `WITHHELD-PROVENANCE.json`. The new native HOST build receipt contains no private phone record and is published in full.

With the exact signed APK available locally, inspect its 24 mapped dependencies without changing files:

```bash
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.263.0-local-bg-compact-vl.apk --check-only
```

Remove `--check-only` to create missing native dependencies under this checkpoint's existing `source/` directory. Existing files must already match exactly. `verify_source.py` checks every expected member and reports the four withheld provenance omissions explicitly. A fresh public checkout, including one with native files materialized, is therefore not claimed to be a complete reproduction of the private build closure. APKs, models, keys and original private phone records are not published here.

## Remaining device qualification

No Android latency, NPU speedup, shopping, flight, note or all-app completion is established by these HOST results. The target page size retained by this build is 4,096 bytes; the APK is not claimed portable to all 16 KiB-page devices. Qwen4 has not gained phone import or execution qualification through this change. General permission deny-only initialization and bounded pixel actions for empty accessibility trees remain independent work. Subsequent installation and device outcomes must be recorded from their own original receipts without rewriting this signed-candidate snapshot.
