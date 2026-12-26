# Hepta local Android source — 633-r2

This checkpoint contains the exact **633-r2 production source: 857 text files and 568 compiled Java sources**. The complete Android build and **208 HOST cases** passed against the same new JAR. The actual original-certificate signed artifact is recorded separately. **633 phone business acceptance remains pending.** [Status](STATUS.json) · [Build](BUILD.md) · [Validation](VALIDATION.md)

The complete JAR has 2,539 classes, 7,577,091 bytes, SHA-256 `f19e9b5f1cf9be2af927b17eb428dec970d27b93f4dc667bf678b5c1b0f1898d`. The unsigned APK is 80,273,618 bytes, SHA-256 `2e3429f0fe45c8f2a9b518702c98c0a1bb61119d0242f87e7f65ec6b6c3b16b8`. All 74 native members and the dependency DEX remain unchanged. The App declares no INTERNET permission. [Build result](PUBLIC-BUILD-RESULT633.json) · [Complete outputs](EXPECTED-BUILD-OUTPUTS633.json) · [Signed identity](SIGNED-IDENTITY633.json)

## Four production changes from 632

The Manifest advances to 633. Three existing Java files change; the other 853 source members match the complete 632 manifest. No source file is added or removed. The build lineage remains the original 629 toolchain/runtime; the direct source and installed predecessor is 632. [Manifest](PUBLIC-SOURCE-MANIFEST.json) · [632 delta](DIRECT632-SOURCE-DELTA633.json) · [629 delta](SOURCE-DELTA633.json) · [Integration](SOURCE-INTEGRATION633.json)

- **CalendarGeometry:** the date-only V2 reader recognizes a lower price-label box overlapping the bottom of the date box only when it stays outside the common date-text band and original target centre. It retains the seven actual day readings, original boxes, cell and point, and records their exact geometric proof. It does not verify a price or grant input authority. The old V1 and price readers remain strict.
- **ActionPolicy and Observation:** the same readonly login guard applies at action offering and fresh dispatch. It derives authentication roles from stable hint/resource fields and the complete owned AX tree. Search text cannot be typed into a phone/login field. Separate login/register links leave an otherwise normal search page usable, and typed query text cannot define a field's role. An authentication page preserves only an observed dismiss control already allowed by the original policy. No authentication, consent or new permission is granted; note-writing scope is preserved.

The only added class is `GeneralAppActionPolicy$ReadOnlyLogin`. Relative to the actual 632 JAR: 36 classes change, 2,502 remain identical, one is added and none are removed. [Class delta](CLASS-DELTA632-TO633.json)

The calendar change needs its **paired controller consumer**: the old controller rejects the new proof even when Java accepts the geometry. [Calendar regression sources and exact consumer patch](tests/calendar-overlap633/README.md) document that dependency. This source checkpoint does not publish a live controller binding or authorize a task.

## Actual complete-JAR qualification

| Suite | Actual result |
|---|---:|
| Moto workflow and history | 46 cases /893 checks |
| Original Main-VD carrier replay | 18 /88 |
| Product, settings and literal body | 41 cases |
| Ordinary-AX receipt boundaries | 16 /218 |
| Calendar geometry | 23 /421 |
| Readonly login guard | 28 /85 |
| Paired calendar consumer | 36 cases;75 consumer +193 producer checks |

The total is **172 Java +36 paired Python-consumer cases =208**. The separate original 632 JD baseline reproduces the wrong-field allowance in 3 cases/14 checks and is not counted as a 633 success. Every new suite binds the same complete 633-r2 JAR without production overlays or stubs. [Original result identities and accounting](FULL-JAR-QUALIFICATION633.json)

The public synthetic Main-VD suite is separate from the private-carrier18. The new public 633 runner binds the exact current manifest; its execution and the privacy-derived calendar harnesses' execution remain unrecorded. Private raw device carriers are not distributed. [Test boundaries](tests/README.md)

## Actual phone outcomes remain versioned as 632

| App | Observed632 outcome | 633 status |
|---|---|---|
| Notally | Saved, left the editor, reopened and matched exact title/body in two fresh reads; inner and outer cleanup verified | Fresh633 test pending |
| Ctrip | Failed at calendar auxiliary-overlap validation; no completed flight search/date readback | Java and paired-consumer fix passed HOST tests; phone retest pending |
| JD | Search text was accepted into a phone-number field; later confirmation expired; goal unverified | Offer/fresh-dispatch guard passed HOST tests; phone retest pending |
| Xiaomi | App-reported data error; goal unverified | No App-data availability fix or successful phone result claimed |

[Sanitized632 phone checkpoint](PHONE-BUSINESS632-SUMMARY.json) retains original audit hashes. Capture success and known cleanup are separate from goal success. Notally's physical-screen projections were unchanged and main/cover input counts were zero, but those screens were off; the event does not prove continuous concurrent human use or frame timing.

The prior installation is recorded in [INSTALLATION-IDENTITY632.json](INSTALLATION-IDENTITY632.json). The signed633 artifact is a separate event. No completed633 installation or phone business acceptance is recorded here.

## Build and historical boundaries

The source and builder inputs match the actual production build. An independent rebuild from this Git location has not run. Supply the exact offline tools, eight compiler dependencies and runtime members from [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json); no binaries are fetched or distributed here.

HOST tests and a signed APK do not establish model quality, hardware NPU residency, sustained performance, authentication, shopping orders, payments, all-App coverage or uninterrupted main-screen use. No model, native runtime, permission or phone data is reset by these source changes.

[README632.md](README632.md), [BUILD632.md](BUILD632.md), [VALIDATION632.md](VALIDATION632.md) and [STATUS632-BASE.json](STATUS632-BASE.json) preserve the prior checkpoint. Earlier and legacy unversioned build/host reports retain their actual historical versions. `parent629/` is the build lineage; `baseline632/` records direct-predecessor inventory identities; exact files remain in the 632 Git parent. Prebuild flags in source deltas and external-input records are preparation-time facts; completed outputs are separate.

This integration adds no APK, weights, signing credentials, raw phone capture, phone serial, boot identity, account or private host location.
