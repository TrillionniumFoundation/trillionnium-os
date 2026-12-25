# Rebuilding public source 627

The public projection includes **856 text sources**, including all **567 production Java files**. The independent public build has actually run the existing eight-command pipeline and reproduced the entire qualified production JAR:

```text
bytes: 7554367
sha256: eaddae0398e425fed19b1c0f2c2af1e32c7e0e8c7f6d11af17a22e7f43ff53e9
classes: 2537
```

[PUBLIC-BUILD-RESULT627.json](PUBLIC-BUILD-RESULT627.json) records that execution; [PUBLIC-BUILD-COMPARISON627.json](PUBLIC-BUILD-COMPARISON627.json) records the payload comparison. The full private production source has 1,995 files. Public Java files are whole-byte copies of production. Four nonproduction native metadata files retain their earlier sanitized public projection. Relative to the actual public 626 tree, only the two Moto Java files and Manifest differ within `source/`.

## Exact offline inputs

Use `CONFIG.example.json` as a path template. Supply the exact Java/Javac, D8, AAPT2, zipalign, compiler dependencies, zipalign runtime library and **96 runtime members** listed in `EXTERNAL-INPUTS.json`. All full sizes and SHA-256 values must match. The Java installation must include its runtime files. The builder does not fetch compilers, models, native libraries or APKs.

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-output
```

Use a fresh output directory outside the source tree. The original pipeline validates fixed inputs, runs Javac, D8, AAPT2 compile/link, zipalign, alignment, badging and permission checks, then rechecks inputs. This public run had eight successful commands. Javac's existing warning text is retained in its result.

## Native and APK boundaries

All **74 native members** are unchanged from actual 626: 70 library entries and four LiteRT asset libraries. The text runner remains `d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3`; the VLM runner remains `da8dc1855b94d82f9bff9be39331f1cd9b35dbfaca5dd0f54d3fb7f9403d6d1a`. No new native compilation, model execution or numerical-equivalence claim is made by this Java/APK rebuild.

The history40 derivation and recipe remain in [NATIVE-REBUILD-SOURCES624.json](NATIVE-REBUILD-SOURCES624.json). The public build consumes pinned binaries; preserving that recipe does not claim a new native rebuild.

The public unsigned APK differs from the signed owner APK through its synthetic corpus, public identity and exclusion of three private qualification assets. JAR, DEX, Manifest, resources and native contents are compared separately. The public APK is unsigned and uninstalled.

## Signature and device state

[Signing facts](SIGNING627-FACTS.json) record the unique successful production signature. Source parent, recorded build-time installed predecessor and actual normal-upgrade predecessor are all 626. The sole original installation completed successfully, and the controller/supervisor are bound to its exact identity. The public unsigned APK was not used for that upgrade. [Installation facts](INSTALLATION627-FACTS.json) · [Controller publication](CONTROLLER627-FACTS.json)

The install event retained Qwen3.5 4B / NPU / 8192 / 4 and all seven runtime-preservation contracts. This does not establish continuous future settings, global device idleness, a model numerical pass or any new 627 business result.

Full-JAR fixtures, public rebuilding, signing, installation and business acceptance are separate gates. See [VALIDATION.md](VALIDATION.md), [STATUS.json](STATUS.json) and [PHONE-RESULTS.md](PHONE-RESULTS.md). [BUILD626.md](BUILD626.md) preserves the prior instructions and installation facts verbatim.
