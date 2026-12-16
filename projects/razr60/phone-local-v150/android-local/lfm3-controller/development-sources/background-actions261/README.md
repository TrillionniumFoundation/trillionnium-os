# Hepta 261: background observation and current-history cleanup

This checkpoint includes the current-history Snapshot row correction, fixed boot and profile-gate diagnostics, seven bounded observation timing stages, and a general task-progress prompt. It contains the exact six-file source delta from the published 259 checkpoint.

The complete product was compiled twice from all 403 Java sources. Both builds produced the same 1,823-class JAR, unsigned APK and 69 payload members. Six HOST gates executed that complete final JAR. The existing certificate then signed the APK once, and the package was installed while preserving data. The installation readback retained all 49 model files, runtime configuration, preferences, observed task/recent records and physical focus. Installation issued no main-screen or cover-screen input and no task movement or removal.

## Changes and retained controls

- The Snapshot correction rebinds each retained row to the current observation's fact and proof. It requires the same raw-history SHA, member set and complete row identity. Existing fragment, ownership and cleanup authorization checks remain.
- Broker diagnostics retain only fixed boot error literals, a strictly typed profile-policy refusal code, and bounded frames from the actual methods. The original catch paths, outward codes, read budgets and no-retry behavior remain.
- Observation timing records seven fixed stages in the existing bounded readiness audit: idle gate, Graph A, first window RPC, Graph B, second window RPC, Graph C and publication. It adds no process, file, fsync or field to the model's observation packet. Graph D input ordering and all proof, lease and freshness limits remain unchanged.
- The general prompt asks the model to reconcile requirements with the current page and accepted action history before choosing the next action. This is a 621-byte prompt-only change. It adds no business-specific action script and changes no action grammar, parser or permission.

The Snapshot correction was previously qualified as candidate 260; 260 was not signed or installed. The exact correction is included in 261. The 259 preparation terminal, final-input ordering, existing model profiles and fixed Mobi054 routes remain in place. All 45 native payload members are byte-identical to frozen 259 and 260; this release makes no native runtime upgrade.

## Validation evidence

The `host/` reports bind their final execution to the complete 261 JAR:

| Gate | Result |
|---|---|
| Boot diagnostics | 21 cases / 316 assertions |
| Typed profile-gate diagnostics | 31 cases / 234 assertions |
| Previously qualified retained-reader diagnostics | 20 cases / 210 assertions |
| Seven-stage timing recorder | 13 cases / 128 assertions |
| Original 14-fixture model, tool, routing and preparation cohort | Passed; original MiniCPM 78 checks and profile/tools/catalogue compatibility digests retained |
| Snapshot row rebind | Candidate 23 cases / 567 assertions; baseline 23 / 505, with existing physical/history checks |
| Durable intent, final Graph D and single dispatch ordering | 26 cases / 87 assertions |
| Generic prompt and original protocol observations | 25 cases / 344 assertions |

The HOST fixtures use explicit Android clock, accessibility and filesystem boundaries. They do not replace production classes, perform phone input, execute a model or prove that a business task succeeds on Android. The signer boundary suite has a separate synthetic-metadata scope; the public verify-only result verifies the actual sealed inputs. `provenance/BUILD-SUMMARY.json`, `HOST-SUMMARY.json`, `SIGNING-SUMMARY.json` and `INSTALL-SUMMARY.json` preserve these distinctions.

Installed package: version 261 / `0.261.0-local-bg-observation`.

Signed APK SHA-256: `a1a7935660022c69a7a1fef87f7065e00e53f895e9a5f30b8a3d34a292bcaeaa`.

Complete compiled JAR SHA-256: `3b0db0212b55b8d14489ba14977dc90f65cfe710030f09c102eb5b5ba65be384`.

## Device and model limitations

This is the source and installation snapshot. Subsequent Notes, Calculator, Ctrip, shopping and all-app results are recorded independently; none is claimed successful here. Earlier failures and consumed cleanup claims remain unchanged.

The new diagnostics do not establish the cause of the original Notes boot-count IOException or identify which existing monitor deadline caused the original Ctrip refusal. The timing recorder does not claim a speed improvement. The generic prompt has protocol regression coverage; its effect on actual model task quality still requires device evidence.

Qwen4 retains its existing Java/UI/worker wiring and fixed native cohort. Its phone files have not been imported or executed at this checkpoint, and its minimum available-memory requirement remains 8,421,225,472 bytes. HOST qualification does not prove phone architecture, tokenizer, PLE kernel, NPU performance or memory suitability.

## Source coverage and rebuilding

The actual product source manifest contains 1,595 files. The Git source tree contains 1,568 exact public files: 1,562 unchanged files inherited from the 259 source tree and six exact replacements. Twenty-three generated native dependencies remain described in `NATIVE-ARTIFACTS.json`; four unchanged private provenance files remain hash-only in `WITHHELD-PROVENANCE.json`. Complete public source closure is therefore not claimed.

`materialize_native.py --apk <exact-signed261.apk> --check-only` checks the 23 pinned generated native members without creating files. Omitting `--check-only` restores those members to the source tree. It does not download model weights or restore the four private provenance files. `verify_source.py` checks source coverage against the full original manifest.

The publication ran this helper in check-only mode against the actual signed 261 APK. All 23 members matched; no native files were created. The original result is retained in `provenance/MATERIALIZER-CHECK.json`.

The exact complete-product builder and preparer are retained under `build/` as provenance. They require their sealed closure, retained toolchain and exact original inputs; the public checkpoint alone is not a complete build environment. Native payloads retain the measured 4 KiB target. Portability to 16 KiB devices and complete DSP-from-source reproduction have not been established.
