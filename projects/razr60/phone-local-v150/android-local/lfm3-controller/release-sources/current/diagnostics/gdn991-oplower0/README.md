# 991 GDN1 / OPLOWER0 diagnostic source

These 42 source files are the exact original native build inputs. Forty are unchanged from [the 640 diagnostic source](../gdn640/source); `native/probe-worker.c` changes and `native/prefill-oplower0-triage.h` is added. [Manifest](NATIVE-SOURCE-MANIFEST.json) · [Provenance](BUILD-PROVENANCE.json) · [Original compile arguments](ORIGINAL-COMPILE-RECIPE.json)

The original six native build steps returned zero and produced the pinned **137,848-byte** `libhepta_diag_prefill_gdn1_oplower0.so`, SHA-256 `8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651`. The compile controls select GDN1 and OPLOWER0 while retaining the other recorded SDK controls. This is not evidence that every HMX path is disabled or all arithmetic is float32, and numerical equivalence has not been proven.

The ordinary worker and all 76 original native members remain unchanged. The new member is a separate explicit diagnostic choice; publication does not execute or authorize it automatically. These source and command records are provenance. The APK build still requires the exact external prebuilt binary, NDK/vendor inputs are not bundled, and this publication has not independently rebuilt the native executable.
