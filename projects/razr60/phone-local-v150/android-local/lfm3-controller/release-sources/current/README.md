# Hepta local Android source — 992

This directory contains the exact **992 production source: 860 files and 571 compiled Java sources**. Its complete Android build passed, and an independent build from this public snapshot reproduced the complete JAR and unsigned APK byte for byte. The full JAR contains 2,560 classes. [Build instructions](BUILD.md) · [Current status](STATUS.json) · [Validation](VALIDATION.md)

Version 992 fixes a concrete Moto Notes failure: the explicit instruction “在 Moto 笔记里新建并保存…” was not accepted by the note-owner parser. The parser now recognizes that ordinary app prefix while retaining the complete save, title, body, list and reopen grammar, exact literal spans, length bounds, negative cases and action scope. The original failing instruction and additional positive/negative cases passed against the complete 992 JAR. Device save-and-reopen acceptance is tracked separately.

## Integrated source and runtime

The direct source parent is 991; the most recent separately observed installed version is 990. Compared with 991, only `AndroidManifest.xml` and `NotesOwnerIntent.java` change; the other 858 source members retain their bytes. Compared with the previous public 989 source, 833 files remain identical, 24 change and three are added. [Direct source delta](SOURCE-DELTA.json) · [Public integration](SOURCE-INTEGRATION992.json) · [Exact source manifest](PUBLIC-SOURCE-MANIFEST.json)

This snapshot includes the intervening model-import, product-specification, calculator, typed flight-query and observation/query-guidance changes. The complete source-parent runtime contains 99 payload members, including 77 native members. All retain their 991 bytes. Compared with installed 990, 76 native members are preserved and the one fixed diagnostic worker inherited from 991 is added. The Engine changes inherited from 991 are recorded separately; they are not described as byte-identical to installed 990.

The Manifest has no INTERNET permission. Model weights and private runtime inputs are supplied through their pinned local inputs. Local model inference, tool dispatch, App network requests and actual business results are separate operations with separate acceptance evidence.

## Exact public build

| Artifact | Bytes | SHA256 |
|---|---:|---|
| Complete application JAR | 7,650,915 | `264fdcae359bd0daf1f5245ddd1529e1da6d77d75030f2e08e3aef6a68ff0f18` |
| Unsigned APK | 80,484,444 | `f0c5477ad094e4e97d81fc7ff2a244ba41349342c875a20aba36016349116d48` |

The public reservation is a minimal source-only projection. Its metadata pin and the corresponding builder reservation check are the only public build adaptations; production sources, runtime payload, embedded identity and expected outputs remain unchanged. [Projection](PUBLIC-INPUT-PROJECTION992.json) · [Original build](PUBLIC-BUILD-RESULT992.json) · [Expected outputs](EXPECTED-BUILD-OUTPUTS992.json) · [Actual independent reproduction](PUBLIC-REBUILD-COMPARISON992.json)

## Release and device acceptance

The full HOST regression processes have completed successfully: 2,135 successful case executions and 8,019 counted check executions. After the two proved overlap domains are subtracted, 1,899 coverage labels remain; this is not a claim of globally unique semantic cases. Final evidence aggregation is being sealed. [Execution accounting and original Moto test](tests/regression992/REGRESSION992.zh.md) Signing, normal upgrade from the currently installed version and fresh App acceptance are recorded in [STATUS.json](STATUS.json). HOST tests and a reproducible APK do not establish a saved phone note, live flight/product result, order, unplugged operation or measured physical-screen smoothness.

The operational controller uses owned virtual-display tasks with complete layout and fresh-target checks. Main/cover-display input and reuse of personal App tasks are outside this test workflow. Authentication and paid checkout require their actual user-authorized workflow. Historical reports retain their original versions and outcomes.
