# Hepta Razr Android 254 source checkpoint

## Actual status

This is the source checkpoint for the **installed 0.254.0-geniex013-bg-actions APK**, not a completed phone-business release. The phone has completed **zero** end-to-end business tasks in this qualification series.

The signed APK is 48,068,014 bytes with SHA-256 `f1f75408c000f1d61175e4438d8ef6ec3ce07d7a76866deab2927146057a3bcc`. Same-certificate installation preserved UID 10481, the 49 installed model files, preferences, the original pending recovery journal, and physical-screen tasks. The application manifest has no INTERNET permission.

The actual 254 native recovery request `e019e3d4-2a4b-472c-8f25-b3954d04f7f2` returned exit 70 / `RECOVERY_PROC_CMDLINE_UNKNOWN`. The preceding window-format check was traversed. The old Qwen251 task journal remains pending; its SHA-256 is `a091fdf638bbe839e1bb92d9ea560f2cddbdca7e443fa11429024c5e2a0f603f`. No recovery credential was consumed and no manual journal mutation is accepted as recovery.

The 576 prelaunch failure occurred before the Hepta activity was launched. Its expired helper and empty display were subsequently reconciled with read-only identity and absence checks. The separate 577 session reached the actual recovery control and was normally released afterward, with two absence observations. Neither session supplied input to physical displays 0 or 1. Notes0009, Calculator, Ctrip, shopping and the 54-app smoke run remain unexecuted on 254.

## What changed in 254

- Accept the exact Android 16 RemoteInsetsControlTarget form only in the applicable IME-control-target field while retaining display and window ownership checks.
- Give Qwen3.5 its own tool protocol, model template, result fields and native worker marker. Preserve the LFM protocol.
- Use the established longer final window read for ordinary non-Back actions and validate the complete third AX graph before claiming an action. Preserve the original observation, planning, work and display-lease deadlines.
- Retain the earlier accepted-effect canonical-path repair and Motorola calculator-key classification fix.

The package changes exactly four APK payload members: manifest, classes.dex, build identity and one local model worker. The other 43 native members and classes2.dex remain byte-identical to the qualified predecessor.

## Contents and native materialization

`source/` contains 1,517 files from the exact 1,528-file source manifest. Eleven retained Mobi048 ELF dependencies are recovered from the exact already-signed APK rather than duplicated in Git. This is content-addressed recovery from an APK that the operator already possesses; it does not download anything.

Run from this checkpoint directory:

```sh
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.254.0-geniex013-bg-actions.apk --check-only
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.254.0-geniex013-bg-actions.apk
```

The helper verifies the whole APK hash, all eleven member sizes and hashes, destination paths, and unchanged file identity. It refuses different existing destination bytes. The complete source SHA-256 inventory is `SOURCE-MANIFEST.json`; its exact file hash is `07e4868920f6701b704bc225e9472a9a30e9e2695979cbed90819fd10b73382f`. A real check-only invocation on the signed 254 APK verified all eleven members without writing files.

The compiler dependency installation, signed APK, model weights and signing key are not included in this Git snapshot. The retained AI MAX current build closure is `/home/qq/hepta-2817368e-production254-r1`, with 1,528 source files and eight compiler dependencies. Its offline rebuild reproduced the entire compiled JAR and unsigned APK byte for byte with historical build roots hidden. That rebuild preserved 44 pinned native members; it did not recompile those members.

## Actual validation and limits

| Check | Actual result | Limit |
| --- | --- | --- |
| Full Java build | 390 sources, 1,768 classes | Compile result, not phone business success |
| Window/IME regression on the full product JAR | 21 cases, 60 assertions | No full Android recovery checker execution in this host gate |
| Qwen tool protocol on the same JAR | 15 Java cases, 711 assertions, 30 C fixtures | SDK generation is mocked in this host gate |
| Action timing on the same JAR | 10 candidate cases, 41 assertions | No actual Android AX read in the host gate |
| Independent current-source rebuild | Whole JAR and unsigned APK byte-identical | Retained native dependencies, not a fresh native build |
| Host LFM/Qwen evidence consumers | 10 groups, 202 assertions | Authored fixtures; no actual model inference |
| Actual native recovery on the phone | Failed with RECOVERY_PROC_CMDLINE_UNKNOWN | Journal remains pending |
| End-to-end phone business tasks | 0 | No production-ready claim |

The compiled JAR SHA-256 is `15146b234d456c9b25e52f2ec2d0b0af6521f71a81cb87a0129b429063eb5d5f`; the unsigned APK SHA-256 is `d3f2fbe8c3e2153b6c54ae07571ac4dd3fb30b5b2e9e3568af41f024a4f7e9d0`.

All phone test actions remain restricted to independently owned background displays. Existing physical-screen tasks are not moved or stopped to make a test pass. Tests involving purchases stop before an unspecified transaction or payment. Source changes and host fixtures are not substitutes for local-model tool execution, app-state readback, or actual cleanup proof.
