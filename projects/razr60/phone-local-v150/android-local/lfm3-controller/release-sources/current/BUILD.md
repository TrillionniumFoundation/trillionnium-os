# Reconstruct the public Hepta 535 application

The public source manifest covers 637 text files, including all 510 production
Java sources. Verify it without a phone, model, Android SDK or network:

```sh
python3 -I -B build/verify_public_source.py --root .
```

For the complete unsigned reconstruction, provide the five tools and eight
compiler dependencies described by `EXTERNAL-INPUTS.json`, plus the 81 exact
runtime files listed there. Supply their local locations through a private
configuration file; this capsule does not distribute or download them. The
runtime inventory includes 60 native libraries and is reused without rebuilding
or modifying those binaries. See `build/build_public.py --help` for arguments.

```sh
python3 -I -B build/build_public.py \
  --config /absolute/path/to/private-build-config.json \
  --runtime-root /absolute/path/to/authorized-runtime \
  --out /absolute/path/to/new-public-build
```

The output directory must be new. The recipe compiles the complete source,
checks all 2,305 application classes against `EXPECTED-APPLICATION-CLASSES.json`,
generates the application DEX and resources, and verifies them against the fixed
expected bytes. It retains the original deterministic epoch and dependency DEX
recipe. The complete JAR is compared with the actual 535 owner build separately.

`PUBLIC-BUILD-RESULT.json` describes the actual public rebuild. The public APK
is unsigned and does not claim byte identity with a separately signed owner APK.
`STATUS.json` distinguishes source verification, reconstruction and HOST
qualification from signing, installation and phone business acceptance.

The direct source parent is 533. Its original reports are historical; they are
not relabelled as new 535 executions. The exact current HOST test scope is in
`HOST-QUALIFICATION535.json` after final qualification is bound.

The build entry does not invoke ADB, access a phone, request signing credentials,
run a model, download an artifact or perform a business operation.
