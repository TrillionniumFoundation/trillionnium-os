# Validation of the actual 568766 complete JAR

The original build generated a **7,749,447-byte** complete application JAR with SHA-256 `b38718e9bdf48367e7037cf0e24d90084bc672f2e46ceb1e2a92e7731ff0a9be`. Qualification executed against that JAR, without replacing production classes with an overlay.

| Domain | Cases | Semantic checks |
| --- | ---: | ---: |
| Inherited App, Notes, routing, stale-frame and preselection suites | 847 | 3,407 |
| Current Ctrip destination-city stage | 19 | 156 |
| JD literal-query completion evidence | 23 | 87 |
| JD HOME search-entry stage | 18 | 126 |
| **Total** | **907** | **3,776** |

The inherited suite also contains **36 transport comparisons**. Source, class-origin and preparation checks are recorded separately. City-stage and JD-HOME shared checks are counted once. All 8 original build steps returned zero; javac's 342 bytes of warnings remain in the evidence.

## Evidence and scope

| Original job | Result bytes | Result SHA-256 |
| --- | ---: | --- |
| Inherited: `1a2b603b362-d253-3a4bf` | 9,307 | `01e7e387ba335a6d472983279a76af7c642ced830463775d8fe127d29b77b7fb` |
| Ctrip city: `1a2b6036d88-d253-3a4ab` | 12,651 | `805983e00aacb0db791824c83d0ee14f63e0240240b43fd6c2dd23952dff1493` |
| JD completion: `1a2b6077180-d253-3a583` | 11,719 | `a0a37bb7ab43a0566861a2c88044c34317b1a1e281701376f4ac95af943e7e0a` |
| JD HOME: `1a2b60dde9b-d253-3a6c7` | 9,583 | `c8005d7e52c7b7a4f9d277b13b5bd3acb268a520a6fcc374a8a06c59941364ff` |

Original build job: `1a2b600bb93-d253-3a426`; [complete result](ORIGINAL-BUILD-RESULT568766.json).

City and JD-HOME suites include original complete observed UI graphs. JD completion uses authored complete UI/receipt fixtures; it does not prove that a real JD editor or results page was reached, and does not exercise the production selection parser. No HOST suite executed a phone input or a model.

Earlier JD-HOME harness-only failures and the first signing-preparation count mismatch were retained. Their corrected reruns did not change production source. They are not phone results.

The standard signer executed once, verified the existing certificate and compared every unsigned payload member after signing. The resulting APK is 80,548,056 bytes / SHA-256 `4f43920521f558cb2fedc125035e776e64c30e612f093018ebcef7b54bf29899`. APK permissions contain no INTERNET permission. The build remains debuggable.

Actual installation and App acceptance remain incomplete; see [STATUS.md](STATUS.md).

## Subsequent integrated 568766001 qualification failure

The complete new 869-source / 580-Java build passed, producing 7,752,711 bytes / SHA-256 `773fef45ff7901daff634f11f42ae02024ead97e4fd4d234956c5e8eea67c01a` and 2,594 application classes. Its separate full-JAR regression failed at the original SICO unknown-cause identity assertion. This is an actual failed run, not a new qualification PASS or a replacement for the historical 568766 results above. The original SICO 16-case test remains unchanged. The bounded-diagnostic tests additionally prohibit private cause text in printed stack traces, so the repair must satisfy both contracts.

The complete failed original run is recorded in [INTEGRATION568766001.json](INTEGRATION568766001.json). No 001 signing, installation or Phone App acceptance has occurred.
