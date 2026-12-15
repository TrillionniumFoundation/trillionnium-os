# PR122 worker/runtime successor

One real HOST build produced the isolated new Mobi047 worker and private DSP/runtime bundle. The twelve recorded commands all returned zero: eight translation-unit compilations, one link, one strip, one compiler-version query and one ELF inspection. Elapsed build time was 13.522304 seconds.

The unchanged source closure consists of twelve owner native files and forty-two upstream files. All fifty-five actual compiler dependencies equal those fifty-four files plus the new generated runtime header. Eight objects were recorded before linking and rechecked afterward. The producer also checked the original APK, source map, source bytes, component receipts, compiler tools and generated inputs after the build.

## Candidate and provenance

| Artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| Worker | 1243288 | 54496beb11fa73ae45182421d6fec6daa68a8a2786460c7e273bc9811be612e4 |
| Private DSP | 1011016 | 0388a550748b9afce397ccefaa3edd9deac202dcaca2c022de95362c4f51111c |
| Runtime manifest | 1464 | 9a7173da9007d81e5e0ce1c83da470b87f506e71088514d7648cd1ec7853a813 |
| Generated runtime header | 1165 | bc24bd29e769899a318089250258e6fe364928cbe89a7add35719ae7de81ea1c |
| Proposed Mobi047Pins.java | 8884 | 425a8ba3f3944e49085c91cc11a8062b8ce9fc592df0199664f2833e8b0cb045 |

The full RESULT is 69679 bytes, SHA-256 ae06ad75a36730948a5d0cab3f6382585fcb2fb38ec733399d311678c110d03d. The final marker is 3936 bytes, SHA-256 8727d565313fd897e80676c7f1d19e062becaf84238185d9b390cb7d1c972f23. The marker binds the complete result, all eleven native members, runtime manifest/header, successor input contract and Java proposal. The worker and DSP whole-file hashes were separately read again after completion.

The new worker is an ELF64 AArch64 PIE using the existing process protocol, the Android linker and `$ORIGIN`. Nine ARM libraries are reused byte-for-byte from the exact version-239 APK. The DSP namespace conversion preserves executable sections and the inspected eighty-eight-entry export surface.

The proposed Java file changes exactly five pin values: worker size/SHA-256, runtime-manifest SHA-256, and DSP size/SHA-256. Reversing those substitutions recovers the exact baseline Java bytes. The model rows and worker protocol are unchanged. This proposal has not been applied to the installed app.

## Fixed build entry

`build_pr122_worker_bundle.py` is the exact actual producer: 33541 bytes, SHA-256 99f8aab341111bf6f0906db073a01d244ef5a5b73c9378d8b86bad1d42f65259. It requires the fixed native bundle and paths declared in its source. Place the exact original 24,879-byte worker contract beside it as `WORKER-INPUTS.json`; the producer emits a separate successor contract binding the actual version-239 sources and completed PR122 component qualifications.

Prerequisites are the exact successful native build, object audit, scoped simulator result and ABI/source inspection with their bound markers; the reviewed native/base/inspection helpers; the fixed source files and version-239 APK; and the pinned NDK r28c revision 28.2.13676358.

```sh
python3 -I -B build_pr122_worker_bundle.py --ndk-root /home/qq/hepta-ede0-mobi047-r28c-restore-r4/android-ndk-r28c --output /home/qq/hepta-6dcd-cache85-pr122-v79-r2/worker-bundle-new
```

The output must be a previously absent direct child of the fixed bundle root. Preserve the actual completed `worker-bundle-r1`; this builder does not overwrite or resume it. Compilation uses at most two concurrent translation units. The actual HOST request additionally limited CPU to 200%, memory to 4 GiB and wall time to 1,800 seconds.

## Scope and next integration

`ACTUAL-WORKER-BUNDLE-SUMMARY.json` is a summary with identities of complete original evidence. It is not a substitute for the full RESULT, marker, command recipe or raw logs.

This step executed no Android worker, full DSP library or model. The previously passed twenty-four extracted-helper simulator cases were not rerun. `runtime_activation_allowed`, `physical_DSP_qualified`, `full_model_qualified` and `phone_execution_qualified` remain false. No APK was built, signed or installed, and the default GenieX provider was unchanged.

The next isolated full-app candidate must preserve the completed version-240 UI and background-operation repairs while applying the two native replacements and exactly five Java pin values against its complete input inventory. Physical-device loading, whole-model output, resource behavior and fallback still require the sole Phone executor. Static ABI equality and HOST compilation do not establish those outcomes.

SDKs, binaries and full build evidence remain on the build host; this development directory contains source and compact evidence.
