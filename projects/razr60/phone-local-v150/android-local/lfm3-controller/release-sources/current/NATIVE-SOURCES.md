# MobiInfer 0.5.10 native inputs

The original MobiInfer integration added eleven native files. Public541 now
imports the exact complete 71-member native map from EXTERNAL-INPUTS.json:
58 original members are retained, two Mini4.7 members are replaced, and the
separate MiniCPM5 eleven-member addition is retained. The public application
builder neither compiles nor executes these native binaries.

NATIVE-SOURCE-INPUTS.json records the 13 custom worker files, two upstream
patches and upstream notices in external-sources/mobi0510. The worker files,
patches and LICENSE are exact text copies from the native build inputs,
separate from the application Java source projection. THIRD_PARTY_NOTICES.md
retains all upstream attribution and license text; only links outside this
projection point to the pinned upstream commit. Its local LICENSE link is
unchanged. The runtime descriptor under source/native records the pinned
upstream commit, official SDK archive, NDK archive and library outputs.

## Original native build

The upstream commit is b43cab0818e76515766c2df6ecce8fad8624301a. Its original
source manifest covers 7,376 files; the retained NDK r28c manifest covers 8,449
files and the KleidiAI v1.24.0 input covers 745 files. The original build used
a separate writable build root, read-only NDK, disconnected fetches and an
isolated network namespace. Native source reproduction requires these complete
authorized inputs, not only the small custom-source directory.

The seven host libraries and custom worker were built for Android arm64-v8a,
API 30, with C++ static runtime, Release/O2, OpenMP and KleidiAI CPU support.
The CPU target was armv8.6-a+dotprod+i8mm+fp16+bf16. Runtime backend discovery,
Vulkan, OpenCL, CUDA and native Hexagon compilation were disabled.

The official SDK's matching Hexagon host and v79 DSP binaries were imported
together and renamed in a separate namespace. The NDK OpenMP library received
the same namespace separation. These three inputs were not reconstructed from
the custom worker source. The two published patches add the isolated build
targets and preserve the backend API-version check.

The build links the worker against the pinned host-library closure and generates
runtime-pins.h from the final dependency hashes. It strips the final host
libraries, checks their ELF dependency and symbol closure, and requires the
dependency pins embedded in the worker to match the final packaged bytes.
The recorded native producer SHA-256 is in NATIVE-SOURCE-INPUTS.json; the
device-specific original build receipts are not distributed here.

## Scope and licenses

This runtime is pinned for a 4 KiB page-size target with Hexagon v79. It is not
qualified for 16 KiB page-size devices. The integrated model descriptor is the
43-file MiniCPM-V4.7 35B-A3B text package; vision/projector and draft paths are
disabled. The public rebuild supplies neither model weights nor phone
performance evidence.

Retain the upstream LICENSE and THIRD_PARTY_NOTICES.md with the sources.
SDK, NDK, model and third-party binaries remain subject to their own terms;
their pins do not grant redistribution rights. No binary, signing key or
private phone record is included in this public source directory.

## 541 mandatory grammar patch

The new 692-byte patch is external-sources/mobi0510/patches/common_sampling.cpp.patch.
Apply it to common/sampling.cpp at upstream commit
b43cab0818e76515766c2df6ecce8fad8624301a after the existing two build patches.
For this patch's before/sampling.cpp and candidate/sampling.cpp headers,
run git apply -p1 --directory=common /absolute/path/common_sampling.cpp.patch
from the upstream root. The exact before/after lengths and SHA-256 hashes are
recorded in NATIVE-SOURCE-INPUTS.json. The patch makes a nonempty grammar
initialization failure an error before token generation, using the existing
server error path. It does not strip output fences or accept unconstrained output.

The common library and worker were rebuilt together; runtime-pins.h was generated
from the final dependency hashes before compiling the worker. The source, NDK,
link-input and ABI closures were checked. All 72 compiler/archive/link/strip
commands succeeded. The first report still records its subsequent link.d reader
failure; a corrected read-only postcheck passed without recompilation. Both
original report pins remain in the public index. This is HOST build evidence,
not a device or model acceptance claim.

The original producer/build-result fields above describe the historical native
cohort. targeted_rebuild541 and mandatory_grammar_patch separately identify
the current two replacements. Existing worker source and license bytes remain
unchanged. The application public build consumes their fixed output pins and
does not independently reproduce the native cross-compile.

## 545 complete source and retained recipe

The exact modified sampling.cpp, generated runtime-pins.h and original source/build notes are now in source/native/runtime-candidates/mobi0510/failclosed-source/. The corresponding public recipe is external-sources/mobi0510/failclosed/REBUILD_ARM_R3.py. Its five location assignments are explicit arguments; every original function body and native check is retained. PUBLIC-SOURCE-BOUNDARY.json records the private-location original and separate derivative hashes. The retained SOURCE.json builder reference describes that historical original, not the derivative.

This export has not repeated the native cross-compile or established arbitrary-path portability of the complete historical compilation database. The exact external source, compiler, build metadata and link-input cohorts remain prerequisites. The original 72 successful native commands and later failed summary are retained alongside the separate successful read-only postcheck. All 71 packaged native bytes equal public544 and qualified541.

## 546 retained native closure

All 71 native payload members and all 92 runtime members are unchanged from the published 545 export and actual 544 source baseline. The fixed 58-retained, 2-rebuilt, 11-added decomposition is historical origin evidence, not a current 544-to-546 binary delta. The four exact failclosed source/provenance leaves and five-location external recipe introduced by public545 remain byte-for-byte unchanged. No native cross-compile or model download was performed by this export.

## 549 retained native closure

All 71 native payload members and all 92 runtime members remain byte-identical to published546 and the actual547 source parent. Five native source/provenance leaves absent from the 547 source tree were restored without rebuilding binaries. The exact public source capsule and parameterized recipe remain unchanged. The 58/2/11 decomposition is historical origin, not a current native delta. This export performs no model download or native cross-compile.
