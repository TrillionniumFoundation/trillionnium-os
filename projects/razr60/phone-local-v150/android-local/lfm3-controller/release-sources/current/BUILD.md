# Rebuilding public source 624

The public build was executed once with the exact inputs in `EXTERNAL-INPUTS.json`. All eight commands passed. The resulting complete application JAR equals the qualified production JAR:

```text
bytes: 7538596
sha256: b1c319a2f5cc59c4947c3f3f24606a5ce64abaaeff8d1d81e2f23bb6aa2dee5d
```

All 2534 application classes, application and dependency DEX, Android manifest, resources and the 74 packaged native inputs were checked. [PUBLIC-BUILD-COMPARISON624.json](PUBLIC-BUILD-COMPARISON624.json) records the comparison; [PUBLIC-BUILD-RESULT624.json](PUBLIC-BUILD-RESULT624.json) preserves the public builder's result.

## Exact inputs

The manifest contains 854 public text files and all 565 production Java files. The tools are the pinned Java/Javac, D8, AAPT2 and zipalign executables. Eight compiler dependencies, the zipalign runtime library and 96 runtime members must be supplied by the caller. Native membership is 70 library entries plus four LiteRT asset libraries. No compiler, native library, model or APK binary is fetched by this builder.

Use `CONFIG.example.json` as the path template, substituting the caller's actual local paths. Each supplied file must match its complete size and SHA-256 in `EXTERNAL-INPUTS.json`. The Java installation must include its runtime files, not just the launcher.

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-output
```

The output must be fresh and outside this source tree. The builder verifies all source membership and exact dependency pins before compiling. It runs Javac, D8, AAPT2 compile/link, zipalign, alignment, badging and permission checks, then checks that its inputs did not change.

## Public APK boundary

The output is unsigned and was not installed. It uses the public synthetic benchmark corpus and a public build identity. Private qualification assets are excluded. Its entire APK hash therefore differs from the signed owner APK even though the complete production JAR, DEX, manifest, resources and fixed native members match.

This build does not invoke a model, contact a phone, use signing credentials or exercise App business behavior. A 344-byte compiler warning stream is retained in the original result.

## Native history40 source

`NATIVE-REBUILD-SOURCES624.json` binds the exact 40-file text source tree and the rebuilt worker. `source/native/runtime-candidates/nonwarm-owned-cancel/REBUILD-RECIPE.json` preserves the original commands with explicit path variables and the exact NDK r28c / API 31 tool and vendor-library pins. It also records the generator step and the byte-copy operation before payload processing.

`build/native_history40_original.py` is the original unchanged derivation program. Its input contract requires the previous build receipts and exact preimage; it is supplied as source provenance, not as a claim that private original receipts are distributed. The relocated recipe is a public projection of the actual successful native build and was not independently executed here. The public Java/APK builder consumes the exact native payload.

Only the text runner changes from 623, to `d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3`. The other 73 native entries are unchanged. No numerical equivalence follows from that byte comparison.
