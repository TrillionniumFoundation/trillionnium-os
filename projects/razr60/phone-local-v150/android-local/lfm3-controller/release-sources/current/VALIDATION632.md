# 632 validation and evidence boundaries

All 857 source members and 568 compiled Java files match the frozen 632 input. The Manifest, source hash, public identity, complete class inventory and actual output record agree. Eight production source files differ from the preceding Git commit; its already integrated useful changes remain.

## Actual complete production build

[PUBLIC-BUILD-RESULT632.json](PUBLIC-BUILD-RESULT632.json) is the unchanged original 5,776-byte result, SHA-256 `b58fbe354b9d5aed8de916e266b8dd0a2b99bb4f6099fcd779fce5982fd64529`. All eight build commands exited 0. The actual output record and all class-map bytes were read back and checked against the recorded hashes.

The 2,538-class JAR retains 2,503 class files byte-identically from 629, changes 34 and adds `GeneralAppMotoNoteHistory`. Relative to the complete 631-r2 JAR, exactly three classes change and 2,535 remain identical. Those changes are confined to GeneralAppSession, MotoNotesWriteWorkflow and GeneralAppMotoNoteHistory. All 74 native members, the dependency DEX and non-Manifest compiled resources remain unchanged.

The public rebuild entry uses the same production builder and compares its actual output identities against the frozen 632 records. No second Android build is inferred from local metadata or syntax checks.

## Four actual complete-JAR suites: 121 cases

[FULL-JAR-QUALIFICATION632.json](FULL-JAR-QUALIFICATION632.json) preserves original result and CASES hashes, original schemas, argv/stdout/stderr hashes and case counts while omitting private locations. All four suites bind the same complete 632 JAR and actual build result.

| Suite | Cases | Checks and interpretation |
|---|---:|---|
| Moto history | 46 | 884 within cases + 8 CodeSource + 1 schema = 893 |
| Original Main-VD replay | 18 | 88; original recents carriers remain private |
| Business contracts | 41 | 12 product-stage + 20 settings + 9 strict-body cases |
| Moto AX compatibility | 16 | 213 within cases + 4 CodeSource + 1 schema = 218 |

The original 46 fixture now includes the real parent_model_run_id required by the preserved630 producer. Its46 assertions remain intact. The new 16-case suite uses the same fixture and an explicit test-only receipt edit port to exercise two valid ordinary-AX paths, eleven invalid live returns and three altered historical returns. No production source is compiled by these tests.

The business test metadata correction from 631 to 632 was applied before the final 41-case run; its schema and all input pins match 632. Prior631 or630 results are not re-labelled as632 qualifications.

## Public synthetic Main-VD suite

The public harness in `tests/main-vd-recents632/` authors its own recents text and enforces the exact component, UID, lifecycle, flags and task-root classification boundaries. It is an additional reproducible fixture, separate from the original private-carrier replay. No current 632 result for this additional synthetic suite is recorded here, and it is not counted in 121.

## Actual installation event

The normal630-to 632 upgrade completed with `passed=true` and `installed=true`. [INSTALLATION-IDENTITY632.json](INSTALLATION-IDENTITY632.json) preserves the original 54,560,644-byte result hash, exact installed APK hash and a whitelist of preservation outcomes; private device, host, account, boot, UID and installed-path fields are omitted. The source installation summary was read and checked by byte count and SHA-256 before deriving this public receipt.

At installation, the active runtime was LFM3-1.7B QAD with NPU selected, 8192 context tokens and 4 threads. The 1,049,615,680-byte model and runtime configuration were preserved. Model preservation and the configuration's `npu` string do not prove numerical execution or task quality.

The successful installation recorded zero business actions, zero main-screen/cover-screen inputs and equal before/after display listings. It does not constitute App business acceptance, concurrency performance testing or a guarantee of future idle state.

## What these results do not prove

HOST tests do not establish fresh phone idle state, installation acceptance, model numerical accuracy or sustained GPU/NPU execution, Android UI lifecycle, authentication, payment confirmation, saved-note effects, complete shopping/flight results, live cleanup, uninterrupted main-screen use or all-App coverage. Signed and installed identities are recorded separately; neither implies App business acceptance.

The literal-body tests enforce the current exact CR/LF contract. They do not establish whether an Android editor adds a renderer-only final LF; that requires original device observations before introducing any narrowly defined projection. No trim or arbitrary newline removal is permitted by this version.

All 629 and earlier results remain historical. Old unversioned build results are not evidence for this release. No prior phone success is re-labelled as632 acceptance.
