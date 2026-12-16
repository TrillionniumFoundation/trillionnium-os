# Hepta 259: local-model background actions

This checkpoint fixes the ordering of the final accessibility read before an action, persists failures during automatic preparation, adds bounded launch diagnostics, and wires the Qwen4 Compact model profile into the fixed Mobi054 local tool path.

The complete product was compiled twice. Both builds produced the same 403-source / 1,822-class Java JAR and the same unsigned APK payload. The three HOST reports in `host/` exercised the complete final JAR; their Android, clock and private-filesystem fixtures do not substitute for phone execution. The existing signing identity was reused and the signed APK was installed while preserving data. The installation readback retained 49 model files, runtime configuration, preferences, physical focus and observed task/recent records. It issued no main-screen or cover-screen input.

## Changes and intended behavior

- The final full accessibility graph is read after the durable action intent. The graph and window set still have to match, input uses the newly read node, and freshness is measured from the start of that read. Original action, model and display deadlines remain in force.
- A preparation request exists before catalogue work. A failure before the routing offer records an actual zero-work terminal instead of leaving the UI and monitor without a durable outcome. Existing catalogue budgets and no-retry behavior remain.
- Launch diagnostics retain a bounded category and stack location from the actual thrown exception. They do not modify ownership or display admission.
- Qwen4 has a dedicated worker, model pins, settings profile, runtime routing and native tool dialogue. MiniCPM and previous profiles retain their original contracts. The Qwen4 available-memory requirement remains 8,421,225,472 bytes; at this checkpoint its model files have not been imported to the phone and it has not executed there.

The source still includes the known retained-history Snapshot row issue being addressed separately as candidate 260. That fix is not included in 259.

## Validation scope

`provenance/INSTALL-SUMMARY.json` describes the actual 259 installation snapshot. It does not claim that background Notes, Calculator, Ctrip or shopping tasks have passed. Those business tests and the 54-app background compatibility sweep are pending at this publication snapshot. Existing 258 failures remain failures, including the MiniCPM task whose native model completed but dispatched no business action.

Installed package: version259 / `0.259.0-local-qwen4-bg-actions`.

Signed APK SHA-256: `6a42de8cb09b34bcc0249d5cfeb90019338b82097fa23a926d8ff88217ee2eac`.

Complete compiled JAR SHA-256: `5e020d19b6657c31779265a2be8ec58c5d6c63c68703cbfff3a556ac6982516c`.

## Source coverage

The actual product manifest contains 1,595 files. The Git source tree contains 1,568 exact files: the unchanged public 258 tree plus 40 exact changed/added text files. Twenty-three generated native artifacts are described in `NATIVE-ARTIFACTS.json`; four existing private provenance files remain hash-only in `WITHHELD-PROVENANCE.json`. The full original source closure is therefore not claimed to be public.

`materialize_native.py --apk <exact-signed259.apk>` can restore the 23 pinned native members from the exact APK; it does not download models or restore the four private provenance files. `verify_source.py` reports the resulting coverage against the full original source manifest. The original 22 native artifacts are unchanged, and the added Qwen4 worker was compared byte-for-byte with its actual signed APK member. The materializer checked all 23 members against the actual signed APK in check-only mode; it created no native files.

The native payload targets the measured 4 KiB device page size. Portability to 16 KiB devices and complete DSP-from-source reproduction have not been established.
