# Build the release 615 public source

The public projection contains 804 text files, including all 558 production Java files. The independent build produced all 2,501 classes and the exact qualified production JAR. Its complete source parent and previous public projection are 611; the build-time installed predecessor is 612. Four Java files and the Manifest changed, without source additions or removals. [Source delta](SOURCE-PROJECTION615.json)

## Fixed inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) fixes the toolchain, eight ordered compiler dependencies, all expected classes/DEX/resources and 96 runtime inputs. Copy [build/CONFIG615.example.json](build/CONFIG615.example.json) outside this source tree and supply local paths. The builder does not download tools, vendor libraries, credentials or weights.

The runtime contains the published 1,060-byte synthetic corpus and 74 native members: 70 libraries and four assets. This application build packages fixed native inputs. It does not rebuild them; separately versioned native-source recipes remain in the repository.

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public615-build
```

The original builder is unchanged. It runs javac, D8, aapt compile, aapt link, zipalign, alignment, badging and permission inspection. Complete classes, JAR, DEX, resources, runtime bytes, version and input stability are checked. The source verifier adds one exact bare `0.615.0` clause while retaining the existing `0.611.0` and other version rules.

## Actual independent build

All eight commands exited 0. javac retained 344 bytes of warnings; the other seven stderr streams were empty. No test harness or production overlay entered the classpath. [Original build result](PUBLIC-BUILD-RESULT615.json)

| Artifact | Result |
| --- | --- |
| Production Java files / classes | 558 / 2,501 |
| Complete application JAR | 7,438,619 bytes |
| JAR SHA-256 | `0b6aa6c0772b069252302a95878edc485271a1ecb39ef6b35b47791febaa1c71` |
| Public unsigned APK | 80,205,595 bytes |
| Public APK SHA-256 | `9c00627186858065a018e11d0cd826e974a0401d432c4fffd89e0af06bc9ec30` |
| Common APK payloads | 101; 99 byte-identical |
| Native members | All 74 byte-identical |

The public identity and synthetic corpus are the two intentional common-payload differences. Three private qualification assets are omitted. The public APK differs from the owner APK, while the complete JAR, every production class, both DEX domains, Manifest/resources and native bytes match. [Complete comparison](PUBLIC-BUILD-COMPARISON615.json)

Nested `source_scope.apk_built=false` records the preceding source-only check. The top-level unsigned APK and eight commands record the subsequent build. Neither stage signs or installs the public APK.

## Qualification and historical fixtures

The original 615 JAR executed the automatic Start regression once: 35 cases and 95 assertions. All nine checked production CodeSources resolve to that complete JAR. The real Attempt/current and permission bindRun predicates execute, with HOST framework ports; live Android owner-button capture is not tested.

Sico receiver results remain the original 612 execution: 41 cases / 117 assertions. Its entire nine-family, 29-member producer closure is identical in 615. Notes, terminal bounds and other qualifications retain original versions only across unchanged closures; they are not new runs. [Qualification summary](PUBLIC-QUALIFICATION615.json)

Existing `tests/notes-owner` is the historical 609 portable fixture. Its original CR-refusal expectations remain unchanged. It is not the current qualification runner; reproduce that exact contract at its historical Git checkpoint. Private regression instructions and raw device fixtures are not distributed.

Signed owner APK, public unsigned APK, HOST qualification and phone acceptance are separate artifacts. [Validation](VALIDATION.md) · [Device history](PHONE-RESULTS.md)
