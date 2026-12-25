# Build the release611 public source

The public projection contains804 text files, including all 558 production Java files. The independent611 build produced2,501 classes and the exact qualified production application JAR. The complete source parent and previous public projection are609. Six Java files plus the Manifest changed; no source file was added or removed. [Precise source delta](SOURCE-PROJECTION611.json)

## Fixed local inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) records exact toolchain bytes, eight ordered compiler dependencies, the expected classes/DEX/resources and96 runtime inputs. Copy [build/CONFIG611.example.json](build/CONFIG611.example.json) outside this tree and supply your local paths. The builder does not download a JDK, SDK, NDK, vendor library, signing credential or model weight.

The runtime tree includes the published1,060-byte synthetic corpus. All 74 native members—70 libraries and4 assets—are packaged from the fixed inputs. Native compilation is not performed by this application build. Existing native-source recipes remain separately versioned.

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public611-build
```

The original builder runs javac, D8, aapt compile, aapt link, zipalign, alignment, badging and permission inspection. It verifies the complete class set, JAR, DEX domains, resources, runtime bytes, version identity and input stability. The source verifier has one exact version-name adjustment for bare0.611.0; the other version rules remain.

## Actual complete build

All 8 commands exited0. javac retained344 bytes of ordinary warning output; the other7 commands had empty stderr. No test harness or production overlay was added to the classpath. [Actual build](PUBLIC-BUILD-RESULT611.json)

| Artifact | Actual result |
| --- | --- |
| Production Java files / classes | 558 /2,501 |
| Complete application JAR | 7,438,416 bytes |
| JAR SHA-256 | `54a9f5b80c8f0a9c4749831056d664268fc73a91944fc051b229cdcd26fc809d` |
| Public unsigned APK | 80,205,300 bytes |
| Public APK SHA-256 | `f7624a83553af499cfef35d2a04add573c15d60335cbd6b612d13c888c7dad1c` |
| Common APK payloads | 101, of which99 match byte for byte |
| Native members | All 74 match byte for byte |

The two intentional payload differences are the public build identity and synthetic corpus. Three private qualification assets are omitted. The complete public APK is therefore different from the private owner APK, while its complete JAR, all production classes, both DEX domains, Manifest/resources and native bytes match. [Complete payload comparison](PUBLIC-BUILD-COMPARISON611.json)

The nested source_scope.apk_built=false describes the preceding source-only check. The top-level unsigned APK and8 completed commands describe the subsequent actual build. Neither stage signs or installs the public APK.

## Qualification and historical test fixtures

The original complete 611 JAR passed31 terminal-size cases,93 note-parser cases with826 checks,71 actual General-entry cases with124 checks and35 inherited-suffix cases with118 checks. All production CodeSources in those actual runs resolved to the complete 611 JAR. Their exact original result digests and inheritance boundaries are in [PUBLIC-QUALIFICATION611.json](PUBLIC-QUALIFICATION611.json). This public rebuild did not rerun those tests or count them a second time.

The existing `tests/notes-owner` directory is the **609 historical portable fixture**. Its original result and CR-refusal expectations remain unchanged. It is not a611 qualification runner and is not expected to accept611's deliberately changed General CR contract. Use the609 Git checkpoint to reproduce that exact historical test. The full611 application build above is the current reproducible build.

Private regression instructions and raw device fixtures are not distributed. Source inspection, public compilation, inherited HOST results and actual Phone acceptance remain separate. [Validation](VALIDATION.md) · [Device results](PHONE-RESULTS.md)
