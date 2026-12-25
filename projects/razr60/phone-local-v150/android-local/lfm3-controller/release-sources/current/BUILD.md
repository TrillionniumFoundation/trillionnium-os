# Build the release 618 public source

This projection contains 804 text source files, including all 558 production Java files. Its independent public build reproduces all 2,502 application classes and the complete release 618 application JAR byte for byte. The production source parent is release 616; the retained public source baseline is release 615. The reviewed change for release 618 is the VLM worker directory identity comparison and its bound Java pins. The uninstalled release 614 Start contract is not substituted.

[Source provenance](SOURCE-PROVENANCE618.json) · [Source delta](SOURCE-PROJECTION618.json) · [Build comparison](PUBLIC-BUILD-COMPARISON618.json)

## Fixed local inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) pins the compiler tools, ordered compiler dependencies, tool runtime files, expected application classes, DEX, resources and 96 offline runtime members by size and SHA-256. Copy [build/CONFIG618.example.json](build/CONFIG618.example.json) outside the source tree and supply the corresponding local paths. The builder downloads nothing. Model weights and signing credentials are not included.

Use a fresh output directory outside this source tree:

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/new-public618-build
```

The builder performs javac, D8, aapt compile/link, zipalign, alignment, badging and permission inspection. It verifies the complete application JAR, both DEX files, resources, all runtime members and the stability of its pinned inputs.

## Completed public build

All eight commands exited zero. javac retained 329 bytes of compiler warning output; the other seven commands had empty stderr. The build process itself completed with empty stderr. [Original public result](PUBLIC-BUILD-RESULT618.json)

| Artifact or comparison | Result |
| --- | --- |
| Production Java files / classes | 558 / 2,502 |
| Complete application JAR | 7,444,885 bytes |
| JAR SHA-256 | `adb2e57cc8da4266b465b5e27cda8a6d6680afa0c840248c5b9b80b1fd5bd9d6` |
| Public unsigned APK | 80,212,782 bytes |
| Public APK SHA-256 | `c3cdad55ed500311520bc4695193ec9c20abab556811ec41681859a452673f2d` |
| Native APK members | All 74 equal to the qualified release 618 payload |
| Shared APK members | 101; 99 byte-identical |

The two intentional payload differences are the public build identity and the 1,060-byte synthetic benchmark corpus. Three private qualification assets are omitted. The public APK is therefore not the owner APK. This public build was not signed, installed or run on a phone.

The APK build consumes the 74 pinned native binaries; it does not rebuild the Android SDK workers. [Native source and recipe boundaries](NATIVE-REBUILD-SOURCES618.json) identify the production VLM source and parameterized recipe. The retained legacy text-worker recipe is historical and is explicitly not proof for rebuilding the current diagnostic text-worker binary.

## Portable directory regression

```sh
python3 -I -B tests/native-directory-identity/RUN_PUBLIC.py --out /absolute/new-directory-test-output
```

The public production directory helper passed 24 cases and 66 checks. This run compiled the actual production helper with the documented HOST fixture; it did not rebuild the Android worker or run model inference. Three scheduled, real filesystem interleavings are accepted, while inode, mode, owner, symlink and regular-file rejection controls remain enforced. [Fixture scope and limits](tests/native-directory-identity/README.md) · [Original portable result](tests/native-directory-identity/RESULT.json)

Prior Notes, Web, History and model qualifications were not rerun by this public task. The qualification record keeps inherited release 616 evidence separate from the new directory checks and from actual Android business results. Preparation-stage metadata retains its original pending fields; the completed build, comparison and portable result above are the final evidence.
