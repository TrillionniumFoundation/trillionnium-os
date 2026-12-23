# Rebuilding the public 551 application

The public builder takes explicit pinned inputs and makes no network or phone calls. Its result is an unsigned diagnostic APK.

## Verify the exact source projection

```sh
python3 -I -B build/verify_public_source.py --root .
```

`PUBLIC-SOURCE-MANIFEST.json` covers 721 exact source files, including every one of the 528 production Java files. They are copied from the frozen source without rewriting. The one removed public546 class is documented in `PUBLIC-SOURCE-BOUNDARY.json`; its actual547 replacement and all current source families are included.

The native source/provenance capsule and parameterized external recipe remain. The private-location original recipe remains excluded, with the original and public derivative hashes and five-location adaptation recorded separately.

## Supply fixed external inputs

`EXTERNAL-INPUTS.json` pins the Java/Android tools, eight compiler dependencies and all 92 runtime files. Supply local paths through the exact `tools` and `compiler_dependencies` mappings in `CONFIG.example.json`.

The 71 native members comprise 67 libraries and four LiteRT asset libraries. Historical provenance is 58 unchanged members, two reviewed Mini4.7 common/worker replacements and eleven independent MiniCPM5 additions. The current actual547-to-551 native delta is 71 retained, zero replaced and zero added. This is also the exact runtime already represented by public546.

Binary SDK/toolchain inputs, model weights and credentials are supplied separately under their own licenses. This public Java/APK reconstruction does not repeat native cross-compilation.

## Build with explicit inputs

Use a fresh output directory outside the public source directory:

```sh
python3 -I -B build/build_public.py \
  --config /absolute/path/public-build-config.json \
  --runtime-root /absolute/path/runtime \
  --out /absolute/path/public-build551
```

The builder compiles all production Java files, packages a deterministic JAR, runs D8, compiles and links Android resources, assembles the exact runtime set, and checks alignment, version identity and absence of the INTERNET permission.

All 2377 class members must match `EXPECTED-APPLICATION-CLASSES.json`. The complete production JAR SHA-256 is `a2c17757059d4fa99f704d6864245a4a05a415acf6bb1f8727f32659992f0494`. The primary DEX, dependency DEX and resources are checked separately. `PUBLIC-BUILD-RESULT.json` records the actual public reconstruction.

The public identity describes only exported source/runtime inputs. Private qualification assets are omitted. Whole public-APK equality with the production package, production signing and phone installation are not implied.

## Historical authored tests

The existing `tests/contract-regressions/` sources, fixture files, runners and numbered reports are preserved. This includes the original `run_owner_parsers549.py` and its 549 report; they are not relabeled as current 551 executions. Reproduce a historical result with its original recorded version and JAR. Public546's three authored parser harnesses and six-owner fixture keep their published546 scope; the earlier six Java source tests retain their own recorded scopes.

Current production qualification is summarized in `HOST-QUALIFICATION551.json`. It distinguishes actual current-JAR executions, exact class/source inheritance, and HOST-authored carriers. Private original phone fixtures are intentionally not included. A HOST parser pass is not a model decision, live input authorization, successful business task or cleanup proof.

## Retained native recipe and licenses

The exact modified sampling source and generated dependency header remain under `source/native/runtime-candidates/mobi0510/failclosed-source/`. The public recipe is `external-sources/mobi0510/failclosed/REBUILD_ARM_R3.py`. Its source, location example and README are unchanged from published545. Every original function body is retained; only the documented location assignments were parameterized. The old native commands and independent postcheck keep their original meanings. This export does not establish an independent native rebuild or arbitrary-location portability.

The MiniCPM5 15B-A2.5B source/license capsule remains under `source/native/runtime-candidates/minicpm5_moe15b/`. Preserve the complete upstream licenses and notices. Hash verification does not grant redistribution rights. External vendor binaries and model weights are not part of this Git source export.
