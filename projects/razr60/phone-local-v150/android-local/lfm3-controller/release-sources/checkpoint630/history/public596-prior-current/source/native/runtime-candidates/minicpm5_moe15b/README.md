# MiniCPM5 native source and rebuild inputs

This directory records the isolated MiniCPM5 worker and its ten runtime
dependencies. The APK adds exactly these eleven libraries; the parent's sixty
native libraries remain byte for byte unchanged.

## Contents and provenance

All fifteen worker, control-channel and generation-scope sources retain their
original include layout. The CMake overlay, ELF and symbol checker, and portable
build entry accompany exact input manifests: the 5,407-member build cohort at
`IPADS-SAI/Mobiinfer-Android` commit
`750fcc23fda34a689eb69e36a123370c0b17b5d2`, its two build patches, 745 Kleidiai
v1.24.0 files, and 2,968 required NDK r28c files. External upstream and toolchain
payloads are supplied separately. These manifests use relative paths and full
hashes. The complete repository and whole NDK archive are not claimed as copied
or hashed.

The frozen runtime header contains the ten dependency pins and an opaque hash
of the historical runtime manifest. That historical manifest contains private
build locators and is not published here. Those locators are unnecessary to
compile using the frozen header.

Full LICENSE and THIRD_PARTY_NOTICES, component licenses, Kleidiai notices and
NDK/LLVM notices are retained verbatim. The supplementary notices came from the
same fixed upstream commit; LICENSE-INDEX.json records their origins. The
upstream LICENSE includes additional commercial terms and must be read in full.
THIRD_PARTY_NOTICES identifies components governed by separate licenses. This
package does not claim that a separate commercial authorization was obtained.

Seven runtime libraries and the worker were built from source. The host/DSP
pair is imported from the pinned official v0.5.11 APK, not rebuilt from a
Qualcomm SDK. OpenMP is imported from the pinned NDK file. The imported binary
name transformations are explicit and hash checked.

## Rebuilding

Use Linux x86-64 with Python 3, Bubblewrap, CMake, Ninja and a C++17 host
compiler. Supply the exact upstream checkout, an extracted directory containing
`kleidiai-v1.24.0/`, an NDK r28c root, and the official APK whose size and SHA-256
appear in inputs/REBUILD-INPUTS.json. No download, phone operation, model loading
or target execution is performed.

```sh
python3 -I -B producer/build_hybrid.py \
  --upstream /path/to/exact/upstream-checkout \
  --kleidiai /path/to/extracted-kleidiai \
  --ndk /path/to/android-ndk-r28c \
  --official-apk /path/to/MobiInfer-Android-v0.5.11.apk \
  --out /path/to/new-native-build
```

The output directory must not exist. Add --prepare-only to validate and stage
inputs without compiling. Input preparation is not a native build. The original
producer's finite planner, CMake configuration, ELF and strong-symbol checks,
final dependency rechecks and 4 KiB host-library constraint are retained. The
worker is compiled only after the ten built dependencies match the frozen
header; all eleven final outputs must match APPROVED-NATIVE-OUTPUTS.json.

The original native build passed. This portable relocation and its input
checks are reported separately; they must not be reported as another successful
native rebuild. Different host tools can cause an output-hash refusal, which
must be investigated rather than bypassed.

## Runtime limits

The imported backend requires a 4 KiB page-size device. This artifact is not
qualified for 16 KiB devices, and the worker checks its real page size before
loading a model. Model filenames and hashes are build inputs; weights,
accounts, device identifiers, phone screenshots and task receipts are excluded.
Native compilation does not prove hardware inference or successful UI,
shopping, order-submission or payment execution.
