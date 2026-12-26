# Build the release 623 public source

The projection contains 807 text source files and all 561 production Java sources. It preserves complete release 621, including early owner binding, the release 620 diagnostic presentation and the earlier VLM directory repair. Only the Manifest and four Java files change. The independent public build reproduces all 2,517 application classes and the complete production JAR byte for byte.

[Source provenance](SOURCE-PROVENANCE623.json) · [Exact source changes](SOURCE-PROJECTION623.json) · [Build comparison](PUBLIC-BUILD-COMPARISON623.json)

## Fixed local inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) pins the five compiler tools, eight ordered compiler dependencies, tool runtime library, expected classes, DEX, resources and 96 offline runtime members by size and SHA-256. Copy [build/CONFIG623.example.json](build/CONFIG623.example.json) outside the source tree and supply the corresponding local paths. The builder downloads nothing. Model weights and signing credentials are excluded.

Use a fresh output directory outside this source tree:

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/new-public623-build
```

The builder and source verifier retain the reviewed public 621 implementation. The pinned source Manifest supplies 623 and its exact version name. javac, D8, aapt compile/link, zipalign, alignment, badging and permissions are checked, followed by complete source and external-input stability checks. The example config contains paths only; it does not select a Phone model or contain credentials.

## Completed independent build

All eight original commands exited zero. javac retained 329 bytes of compiler warnings; the other seven commands had empty stderr. The outer build job completed with empty stderr. [Original public result](PUBLIC-BUILD-RESULT623.json)

| Artifact or comparison | Result |
| --- | --- |
| Production Java sources / classes | 561 / 2,517 |
| Complete application JAR | 7,492,029 bytes |
| JAR SHA-256 | `8987a0ed1857f3dcea98fef6c09505319f19fe9dc9624fd6e782fd349e8d225d` |
| Public unsigned APK | 80,234,074 bytes |
| Public APK SHA-256 | `817a060ece9c93eb2bf1047fb18973049f0f1aa94de13b4594496a4f54d09853` |
| Native members | 74 equal to complete release 621: 70 arm64 libraries and four LiteRT native assets |
| Common payload members | 101; 99 byte-identical |
| Source and external inputs after build | All unchanged |

The intentional payload differences are the public build identity and the 1,060-byte synthetic benchmark corpus. Three private qualification assets are omitted. The public unsigned APK is a distinct artifact; it was not signed, installed or run on a phone. The separately signed owner package completed the actual 621-to-623 upgrade. [Installation facts](INSTALLATION623-FACTS.json)

The application build consumes the pinned native binaries. Native authoring sources and [the versioned release 618 recipe](NATIVE-REBUILD-SOURCES618.json) remain available. This public Java/DEX/APK build did not rebuild native workers or run inference. Native identity is not a numerical or hardware-performance result.

## Reproduce the affected public checks

[tests/sico-prompt-projection](tests/sico-prompt-projection/README.md) runs the 16-case / 177-check projection contract against the complete public JAR. [tests/permission-pair-read](tests/permission-pair-read/README.md) runs 27 cases / 73 checks against the same complete JAR.

Both use clearly authored fixtures and check production CodeSource. The permission-pair fixture replaces the private original Phone pair with authored task/display identities; it does not distribute or replay a private device record. No production overlay, Phone operation or model execution is involved. [Public qualification](PUBLIC-QUALIFICATION623.json)

The formal owner qualification separately executed 406 cases / 993 checks, including the unchanged original preselection harness against this new JAR because the shared Broker family changed. Public 43/250 and formal 406/993 are separate executions and scopes. Unchanged suites were not rerun or counted as new tests. [Validation detail](VALIDATION.md)

Preparation records retain their original pending fields. Build, signature, installation, controller publication and each Phone business case have separate immutable evidence.
