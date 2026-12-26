# Build Hepta 581 revision 3 from explicit inputs

> Historical excerpt: this is a partial archive of 581 revision 3, not a standalone build tree. The results below retain their original version scope; linked auxiliary material identifies the archived revision that is available.

The public recipe compiles all 543 production Java sources and checks all 2,442 application classes, the complete JAR, application DEX, resources and 94 runtime members against the qualified owner output. The original eight build steps and compiler/dependency order are retained. The native cohort is now exactly 73 members: the original 71 plus two fixed, passive executables; the builder checks both added names, sizes and SHA256 values.

The original 350-file offline tool/dependency/runtime set and complete JDK remain the baseline. Two additional passive native files are explicit inputs, producing a 352-file extended build input closure. Five tool entries, eight compiler libraries and the HOST zipalign libc++ pin are unchanged. No SDK, model or credential download is performed.

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public-build

The output must be new and outside the source directory. Runtime paths are APK-relative and must be real regular files with matching pins. The independent build does not read the private owner tree, prior APK/JAR, HOST qualification, original device records, models or signing keys.

Three private historical qualification assets are excluded. The public build identity identifies this public source projection, including the parameterized native producer. Therefore the public APK is not byte-identical to the private owner unsigned or signed APK, even when all application classes, DEX, resources and runtime payloads match. The exact member comparison is recorded after the build.

The optional native source producer and its explicit provenance input contract are documented in [MINI47-PRODUCER.md](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/build/MINI47-PRODUCER.md). It is not invoked by this App recipe. Neither packaging nor HOST compilation authorizes native maintenance or model retirement.

## Actual independent result

The single public rebuild passed all eight steps. The complete 7,219,388-byte JAR equals the owner JAR. The unsigned public APK is 80,070,131 bytes; its only changed common member is the public build identity, and it omits the three private qualification assets. All other 98 common payload members match. Full source, tool and runtime pins were checked again after the build. This is not a device installation or business result.
