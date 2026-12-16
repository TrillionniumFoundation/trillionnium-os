# Hepta 257 source checkpoint and measured status

## Status

Version **0.257.0-window-proof-bg-actions** (code **257**) was built twice, signed with the existing certificate, and installed. The installed APK is **49,194,414 bytes**, SHA-256 `d74a8d5075b06cc76e94a51621c16caa6306449ea399dec4ac59fd96b247b681`.

**The Notes business task did not pass. The overall user goal and all-App qualification remain open.** This checkpoint records the installed source and the measured progress; it is not a production-readiness or general task-success claim.

The publication process performed no phone operation, inference, model download, signing, or production edit. Raw phone AX, private note text, device identifiers, and signing-key locations are not included in the new publication records.

## Source coverage and explicit omissions

The unchanged source is inherited from the fixed 255 checkpoint at commit `dd1d4bbaa41ebeec4a0597d54328c95dbf97842b`, source tree `d36f03a601dc982eb8eed4f465969a7802b8c99d`. The original [SOURCE-MANIFEST.json](SOURCE-MANIFEST.json) identifies all **1,574** actual product-source members; its exact bytes have SHA-256 `c2533f59624d91e20b6798bd4922eb35873bf5d4fc4c90671a7f4a16188aeddf`. [DELTA-MANIFEST.json](DELTA-MANIFEST.json) records the exact delta against that Git tree.

| Coverage | Members |
| --- | ---: |
| Unchanged source inherited from the fixed Git tree | 1,512 |
| Changed text published byte for byte | 36 |
| Directly represented in this checkpoint's `source/` | **1,548** |
| Generated native dependencies requiring APK materialization | 22 |
| Private provenance records intentionally withheld | 4 |
| Complete retained product-source manifest | **1,574** |

**A fresh checkout is not a closed, complete product source tree. Native materialization alone also does not close it.** [PUBLICATION-COVERAGE.json](PUBLICATION-COVERAGE.json) states these limits mechanically. All 40 changed text inputs were checked against their sizes, SHA-256 and Git blob IDs before publication; four contain device identifiers or original device commands and are represented only by their original identities in [WITHHELD-PROVENANCE.json](WITHHELD-PROVENANCE.json). They were not rewritten under the original hashes. Authorized maintainers need the exact retained originals to reproduce a fully closed 1,574-member tree.

No APK, model weights, compiled JAR, newly transferred `.so`, private key, or compiler installation is included. Existing unchanged Git objects are reused.

## Installed changes

The snapshot includes the 256 current-history change and the actual MobiInfer 0.5.4 integration. The MiniCPM profile keeps its existing `minicpm47-35b-a3b-mobi047` identity and 43-member text-model layout, while the runtime dispatcher uses `Mobi054InferenceAdapter`. No Qwen4 model profile is exposed by this installed source.

The 257 change is concentrated in `GeneralAppObservation`: both window-proof requests now use the bounded 9,500 ms helper, clipped by the original capture deadline. Ordinary capture also reads Graph C after its last window proof, checks Graph B/C equality, and revalidates window ownership freshness before constructing the observation. The outer 16/25-second capture budgets, task/work/lease deadlines and cleanup reserve remain unchanged. The change does not resend an expired RPC or renew old observation authority. An experimental runtime-resampling-budget implementation was not included.

The two complete builds compiled **400 Java source files** and matched all **68 APK payload members**. Their complete JAR is **5,340,777 bytes**, SHA-256 `d389c9a220de73c98ca7d0d6b9edb6fb27bbb601ec425fad35b3731dff263bfc`. The retained build/qualification report identities and the safe signing facts are in [SIGNING-SUMMARY.json](provenance/SIGNING-SUMMARY.json). This publication did not repeat those builds or signing.

## Window-budget regression evidence

The [HOST result](host/window-budget257/results/RESULT.json), [baseline](host/window-budget257/results/BASELINE.json), [candidate](host/window-budget257/results/CANDIDATE.json), [fixture](host/window-budget257/WindowReadBudget257HostTest.java), [actual runner](host/window-budget257/run_host_full257.py), and [patch](host/window-budget257/window-read-budget.patch) preserve the completed independent regression.

The baseline and candidate each passed **16 cases / 81 assertions**, with the baseline cases reproducing the old 4,000 ms limitation. Tests exercise actual compiled production budget/settle/ownership methods, including deadline clipping and invalid/stale inputs. The final candidate tests load the complete 257 product JAR above. They do not substitute a copied budget algorithm.

The test did **not** execute Android `captureOnce`, Accessibility, Binder, model inference, or phone input. Graph C coverage includes source inspection and the compiled normal-return control-flow path: Graph C, graph equality, and the fresh ownership check dominate candidate observation construction. Exception edges were not analyzed.

The original report is preserved unchanged. Its `candidate-app.jar` entry is an auxiliary independently compiled overlay, not the final tested product. `production_source_count_compiled=1` and `surrounding_production_classes_retained_from_baseline=true` describe that auxiliary class comparison; they do not describe the complete 400-source product build. `candidate_product` and `final_candidate_is_full257_build` identify the actual candidate binding. The runner is saved here as `run_host_full257.py` to avoid confusion with an older unexecuted overlay runner.

## Phone evidence: progress and remaining failure

[DEVICE-FACTS.json](provenance/DEVICE-FACTS.json) is a non-content summary from the active deployment task. Original native receipts and phone observations remain private; no invented receipt hash is supplied.

Notes0011 performed **three actual LFM3 HTP0 model rounds**. Decode speeds were **31.865, 27.387, and 25.646 token/s**; prefill speeds were **1169.675, 812.166, and 1098.073 token/s**. App round times were **12.075, 10.004, and 15.770 seconds**. Create and body typing were accepted, without an external model or physical-screen input.

The title remained empty and `title_type_accepted` was false when the third proposal selected Back. This is a task-tracking issue to compare with a stronger model. The subsequent Back RPC failed at its deadline; that platform-call failure is recorded separately from inference performance. Save/reopen/title/body business verification did not pass.

At the publication handoff, the first Calculator Start had not been dispatched: two HOST persistence syncs after the final AX sample consumed the remaining input budget. That pre-input failure was not a model or target-App failure. Later attempts need their own evidence and do not change this snapshot retroactively.

## Native artifact materialization

[NATIVE-ARTIFACTS.json](NATIVE-ARTIFACTS.json) extends the 255 exact-APK mechanism to the **11 retained Mobi048** and **11 Mobi054** native members. [materialize_native.py](materialize_native.py) checks the exact whole signed APK identity, unique member mapping, each size/SHA-256/Git blob identity, destination containment and unchanged APK identity. It refuses conflicting existing bytes and performs no download.

From this checkpoint directory, with an authorized local copy of the exact signed APK:

```sh
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.257.0-window-proof-bg-actions.apk --check-only
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.257.0-window-proof-bg-actions.apk
python3 verify_source.py
```

The new helper's real signed-257 invocation is **not performed by this publication**. The [12-case helper test](provenance/HELPER-AUTHORED-TEST.json) uses only authored tiny non-ELF payloads; it checks member identity, conflicting files, path/symlink rejection, and refusal to claim complete closure while private provenance is missing. It is not an APK/native qualification. After native hydration, the four withheld private provenance members still remain absent. Once their exact original bytes are provided by an authorized maintainer, require full closure with:

```sh
python3 verify_source.py --require-complete
```

The verifier is read-only, reports missing and mismatched members, and cannot report complete closure while any expected member is absent. The native platform provenance supports a separately observed **4,096-byte page target**; it does not establish compatibility with 16 KiB-page phones.
