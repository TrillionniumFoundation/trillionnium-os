# Validation of the actual 568766002 application JAR

The complete source was built from the verified 568759343 parent with the reviewed JD, visible-destination and visual-input changes. The resulting JAR contains **2,595 application classes**, is **7,753,478 bytes**, and has SHA-256 `8c72297a5a69e587ae91e781d6a23d72729bdc9f7706d2ba8e4f405c66ab2404`. All eight original build steps passed. All 77 native members and 99 inherited runtime members remain accounted for.

## Actual required regression

Original job `1a2b6b301e7-d253-3c1c6` completed with exit 0, complete durable output and confirmed terminal publication. Its 85,623-byte RESULT has SHA-256 `2b1883bb93ac08a9b55d9dd157686a3e0a9b32d6bcfc0f9246df70cb0b1d6aa2`. All 22 commands ran once against this actual complete JAR. Production classes were not replaced or recompiled by qualification.

| Inherited domain | Candidate case invocations | Reported checks |
| --- | ---: | ---: |
| Legacy application and routing | 135 | 921 |
| Original SICO current-frame contract | 16 | 128 |
| Notes editor readiness | 32 | 52 semantic + 18 provenance |
| City confirmation | 29 | Not reported by the original runner |
| Notes failure diagnostics | 18 | 579 |
| City-picker progress and budget | 59 | 269, including provenance |
| Process-recovery boundaries | 34 | 130, including provenance |

These inherited suites contain 323 candidate case invocations and 2,097 reported checks excluding the unreported city checks. There are also 36 transport comparisons. Original negative controls, baseline runs, source AST checks and origin checks are recorded separately. The test-invocation counts are not counts of independent capabilities.

| Added or restored domain | Candidate case invocations | Reported checks |
| --- | ---: | ---: |
| Current visible destination-city selection | 19 | 156 |
| JD HOME search entry | 18 | 126 |
| JD literal query and submission evidence | 23 | 87 |
| Visual-input legacy diagnostics | 128 | 918 |
| Typed visual-input boundaries | 28 | 249 |

The typed suite retains the original 27 cases and adds one case covering all three direct stack-rendering entry points. The city-stage suite also ran three actual-constructor baseline cases.

## Scope

HOST qualification loads actual production classes from the complete JAR; each helper suite remains a helper-level check. No regression command operated the phone, ran a model, booked a flight, placed an order or proved App business completion. The JD literal-query tests deliberately keep result-page and business-success claims false until fresh actual results are verified.

The original SICO 16-case harness is unchanged. The current-frame diagnostic now preserves the exact original cause identity while all three direct `printStackTrace` entry points print only the bounded wrapper message and its own stack. Recovery still requires the original typed direct cause and private initial-refresh condition. An outer Throwable can traverse the cause through its own renderer; whole Throwable-chain sanitization is not claimed.

## Preserved 568766001 failure

The preceding 568766001 full build passed but its required regression failed at `unknown original cause identity must remain`. Its complete original failed result is retained in [INTEGRATION568766001.json](INTEGRATION568766001.json). It was never signed or installed. The new PASS belongs only to the separately built 568766002 JAR; it does not rewrite the old result.

Signing, installation, saved runtime and actual background App outcomes are reported in [STATUS.md](STATUS.md) and [STATUS.json](STATUS.json).
