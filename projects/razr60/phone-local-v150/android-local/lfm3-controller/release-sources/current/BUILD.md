# Build the release 621 public source

This projection contains 807 text source files and all 561 production Java sources. It retains the complete release 618 source, its VLM directory repair and native inputs, then merges the qualified early owner-binding flow and the complete diagnostic presentation from release 620. The independent build reproduces every one of the 2,517 application classes and the complete production JAR byte for byte.

[Source provenance](SOURCE-PROVENANCE621.json) · [Exact source changes](SOURCE-PROJECTION621.json) · [Build comparison](PUBLIC-BUILD-COMPARISON621.json)

## Fixed local inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) pins the five compiler tools, eight ordered compiler dependencies, tool runtime library, expected classes, DEX, resources and 96 offline runtime members by size and SHA-256. Copy [build/CONFIG621.example.json](build/CONFIG621.example.json) outside the source tree and supply the corresponding local paths. The builder downloads nothing. Model weights and signing credentials are excluded.

Use a fresh output directory outside this source tree:

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/new-public621-build
```

The public builder is byte-identical to the reviewed release 618 builder. The source verifier adds only the exact bare version name `0.621.0`, retaining the prior version rules. javac, D8, aapt compile/link, zipalign, alignment, badging and permissions are checked, followed by a complete source and external-input stability check.

## Completed independent build

All eight original build commands exited zero. javac retains 344 bytes of compiler warnings; the other seven commands have empty stderr. The build supervisor completed with empty stderr. [Original public result](PUBLIC-BUILD-RESULT621.json)

| Artifact or comparison | Result |
| --- | --- |
| Production Java sources / classes | 561 / 2,517 |
| Complete application JAR | 7,491,440 bytes |
| JAR SHA-256 | `32f86b107879964bd70c27987de352f5667753a65689409463a862e5380a741f` |
| Public unsigned APK | 80,233,397 bytes |
| Public APK SHA-256 | `0b47a1430d5fb1f28c0fd1a4e34f08f34492b8ba5f2231256372de85b5de5815` |
| All native members | 74 equal to the qualified release 621 and actual release 618 |
| Common payload members | 101; 99 byte-identical |
| Source and external inputs after build | All unchanged |

The two intentional payload differences are the public build identity and the 1,060-byte synthetic benchmark corpus. Three private qualification assets are omitted. The public APK is therefore a distinct unsigned artifact, not a reproduction of the owner APK. It was not signed, installed or run on a phone.

The application builder consumes the 74 pinned native binaries. Native authoring sources and [the versioned release 618 recipe](NATIVE-REBUILD-SOURCES618.json) are retained. The public Java/DEX/APK build does not rebuild Android SDK workers or execute model inference; native identity is not a numerical result.

## Qualification and history

The formal release 621 qualification records 35 automatic-start cases / 97 checks and 25 diagnostic-presentation cases / 96 checks executed against the complete production JAR. Original production test classes and fixtures were reused. No production overlay, baseline rerun or harness recompilation was used.

Other suites retain their original versions only after their complete tested production class families were compared byte for byte. The retained portable directory test remains release 618 evidence and was not rerun for this publication. [Qualification boundaries](VALIDATION.md) · [Machine-readable summary](PUBLIC-QUALIFICATION621.json)

Old preparation records retain their pending fields. Completed build, qualification and signing receipts are separate immutable records; none of them supplies a phone installation or business pass.
