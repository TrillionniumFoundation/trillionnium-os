# Hepta 265: local background task progress

Version `0.265.0-local-bg-progress` is compiled, signed, and installed with the existing model files and configuration preserved. This checkpoint records the exact source and the validation completed at installation. Android business task completion remains under test.

## Changes

- General task monitoring coalesces a redundant periodic policy read when a complete request read just finished. Request and action ownership checks still run on every operation.
- A scoped initialization path permits presentation changes inside an already identified unrelated physical-screen task. Task, token, user, UID, root, package and owned-display identities remain checked. The prior strict entry point remains available.
- Model prompts prioritize accepted action history and current text values. Recent history is retained within the prompt budget, long editable values are no longer replaced by a short label, and optional visual bounds use the remaining space. Full private audit rows remain intact.

The complete build compiled 409 Java sources into 1,838 classes. The 45 native payload members are byte-identical to 264. The APK has no INTERNET permission. Existing application network access is separate from model inference.

## Verification

Three targeted HOST suites ran against the actual final product JAR: seven monitor scenarios, seven prompt scenarios, and nine physical-concurrency scenarios with 54 assertions. No production classes were recompiled or shadowed by those fixtures. The previous prompt-history omission was reproduced before the candidate passed.

The signed APK is 49,837,574 bytes with SHA-256 `ffd6dc7fe3a9f85d915e17fd1f2895322bd0f106291a19c8d29017338698f235`. The phone installation was read back and verified. The same UID, 49 model-file metadata entries, four preference records and runtime bytes were preserved. Installation used no phone input; the observed physical-screen focus and task/recent rows were unchanged.

`qualification/SUMMARY.json` is a labelled public projection with exact original-record hashes. Private device records, screenshots, identifiers and credentials are kept outside this publication.

## Source and build inputs

`source/` contains 1,580 exact published members. `SOURCE-MANIFEST.json` pins all 1,608 retained source members, including the 24 generated native dependencies and four private provenance files omitted under the existing publication policy. The 12 changed or added source members match the actual final build hashes.

Run `verify_source.py` to validate publication content. Run `materialize_native.py --apk <signed265.apk> --check-only` to validate the 24 omitted native members against the signed APK; omit `--check-only` to restore them. Private provenance is not synthesized.

`build.py` preserves the actual retained 264 dependency and toolchain pins and requires that retained build environment. It is not a standalone SDK bootstrap. The target uses 4-KiB pages; portable 16-KiB-page qualification is pending.

## Remaining device acceptance

The next tests exercise actual local-model launch, tool actions, result observation and cleanup using GeneralApp task records. The HOST controller is being updated to use those records instead of legacy automatic-task state. Calculator, notes, flight search and shopping preview require fresh device evidence. The current generic action path requires AX nodes; image-only controls and full installed-app coverage remain open. MobiInfer 0.5.6 and larger MoE candidates are separate qualifications.
