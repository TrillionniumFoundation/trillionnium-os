# Hepta 266: bounded local VLM preparation

Version `0.266.0-local-bg-inference` is built, signed and installed. It fixes two concrete failures found on the previous device run. Full phone business acceptance remains **0 of 54 catalogue Apps**; installation and HOST checks are reported separately.

## Changes

- Explicit leading App labels/package names, optionally followed by APP/app/应用 and a colon, use the complete installed catalogue and require a unique exact match. Instruction body text and ambiguous duplicate labels do not select an App.
- The VLM native-library hashing loop checks immutable request/task/lease/cancellation/deadline identity without repeating the complete window RPC for each library. Full checks remain before/after the batch and before launch. Every file hash and the original 45-second request deadline remain intact.
- Existing 265 monitoring, scoped physical presentation and accepted-action-history fixes are preserved.

The full build contains 409 Java sources and 1,838 classes. All 45 native payload members are unchanged; the APK has no INTERNET permission. Networking by a shopping or travel App is separate from model inference.

## Actual validation and installation

The final JAR passed the retained monitor/prompt/physical suites plus the new 35-case/85-assertion explicit-App suite. Sixteen VLM adapter class members match the actual final JAR byte for byte; 20 HOST scenarios/43 assertions exercise the relevant exact production methods and original deadline. The HOST VLM checks did not execute an Android adapter instance or measure phone inference.

The first App-source-origin verifier compared equivalent file URI spellings incorrectly. The unchanged source fixture is preserved in `source/tests/app-clause266/run_final.py`; the successful qualification used a separately versioned verifier with parsed exact file-URI paths. Its original-result SHA is retained in `qualification/SUMMARY.json`. This source checkpoint does not silently rewrite the source used by the installed build.

Signed APK: 49,837,574 bytes, SHA-256 `edff650ab901fe7b23e71e3171e9631584a5c3ff53aa1a0509a22101fbd76575`. The actual installation was read back. Existing application UID, model-file metadata, preferences and runtime bytes were preserved. Model metadata comparison is not represented as full weight rehashing.

## Latest phone result

The previous 265 run opened Calculator on an owned background display, but repeated preflight window calls consumed about 44.384 seconds of its 45-second request before native model loading.

The new 266 Calculator run received its single Start command. Its native create monitor then exhausted the original policy-census deadline before a model request; no business actions or successful computation occurred. Native resources were released and two fresh independent censuses observed the control and business displays/tasks/helper absent. The App's unresolved journal is being recovered through its ordinary recovery path; it is not manually rewritten to success.

The HOST Start ACK timed out although a fresh General task proved that Start executed. The command was not repeated. A separate controller fix distinguishes sending the one original command within its admission budget from waiting for its ACK; it is not a device-side dispatch-deadline guarantee.

## Reproducible source

`source/` contains 1,584 exact published files. `SOURCE-MANIFEST.json` pins all 1,612 retained source members, including 24 unchanged generated native dependencies and four private provenance files withheld under the established publication policy. The seven new/changed members relative to 265 match the installed build.

`verify_source.py` checks the public source; `materialize_native.py --apk <signed266.apk> --check-only` checks the omitted native inputs against the exact signed APK. Omitting `--check-only` restores those native inputs. Private provenance is never synthesized.

`build.py` preserves the actual 264 dependency/toolchain closure used by the full build and needs that retained environment. It is not a standalone SDK bootstrap. The retained device is a 4-KiB-page target; portable 16-KiB qualification remains open.

## Pending acceptance

The active work is removing repeated full census reads inside one current monitor observation while preserving current identity and original deadlines. Calculator, saved-and-reopened notes, flight results and shopping previews still require successful local-model tool traces and independent result checks.

Visual point actions, Sico GUI 2B/4B, new-personal-task concurrency and MobiInfer 0.5.6 are separate candidates, not part of this installed version. Public qualification summaries contain original hashes and explicit scope; private screenshots, identifiers and phone records stay outside Git.
