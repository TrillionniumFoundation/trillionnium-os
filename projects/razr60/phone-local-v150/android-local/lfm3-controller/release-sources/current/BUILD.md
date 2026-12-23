# Rebuilding the public 538 application

The public build uses explicit pinned inputs and makes no network or phone calls. It creates an **unsigned diagnostic APK**. It does not load a signing credential, install an application, run a model, or execute the private HOST test fixtures.

## Verify the sources

From this directory, run:

```sh
python3 -I -B build/verify_public_source.py --root .
```

`PUBLIC-SOURCE-MANIFEST.json` covers 715 files, including every one of the 526 Java sources and the 61 new native-source and license files. It rejects missing, additional, modified, binary and private source members.

## Supply the build inputs

`EXTERNAL-INPUTS.json` pins the Java tools, Android build tools, eight compiler dependencies, dependency DEX, runtime assets and native members. Supply a local configuration with exactly the `tools` and `compiler_dependencies` path mappings expected by `build/build_public.py`. Each supplied file must match its recorded size and SHA-256.

The runtime directory must provide the **92 recorded runtime files**. This is the existing 81-file runtime plus the approved 11 new native files. The builder checks the exact native maps: 60 unchanged members plus 11 additions, totaling 67 library members and four asset members. Additional libraries cannot substitute for the approved set.

The compiler dependency order is fixed. The Android and compile-only interface inputs support compilation; OCR/OpenCV runtime code remains in the pinned dependency DEX and runtime files. External binaries and model weights are not included in Git.

## Build and compare

Use fresh output outside the source directory:

```sh
python3 -I -B build/build_public.py \
  --config /absolute/path/public-build-config.json \
  --runtime-root /absolute/path/runtime538 \
  --out /absolute/path/public-build538
```

The build compiles all application Java sources, creates a deterministic JAR, runs D8, compiles and links Android resources, assembles the explicit runtime files, and verifies alignment, version identity and the absence of the INTERNET permission. Every application class must match `EXPECTED-APPLICATION-CLASSES.json`; the complete expected production JAR has SHA-256 `95ccad808af87d0d08d73716a072636f947b9841950270063c882f8ae58b8306`.

The primary application DEX, dependency DEX and resource maps must also match their recorded values. The public build uses a public source identity and excludes private qualification assets, so its unsigned APK as a whole is not asserted equal to the private production APK. `PUBLIC-BUILD-RESULT.json` records the independent public reconstruction and retains the original command results.

## Native worker rebuild inputs

The MiniCPM5 15B-A2.5B worker source capsule is under `source/native/runtime-candidates/minicpm5_moe15b/`. Its README, input manifests, patches, producer, planner and complete license texts describe the reviewed upstream revision and toolchain cohort. The portable preparation phase has been checked; the public application rebuild consumes the already-qualified exact native outputs. It does not itself rerun the native cross-compiler or hardware inference.

Signed production deployment and phone acceptance are separate operations. A successful public build does not establish either one.
