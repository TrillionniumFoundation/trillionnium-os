# Build the release 605 public source

The public projection contains 804 text files, including all 558 production Java files from the complete release 605 source. Its independent build produced all 2,500 production classes and the exact qualified application JAR. [Source provenance](SOURCE-PROVENANCE605.json) and [precise source delta](SOURCE-PROJECTION605.json) identify the complete production parent 600 and the previous public source 596.

## Fixed local inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) fixes the Java tools, eight ordered compiler dependencies, compiler runtime files, expected classes/DEX/resources, and 96 runtime inputs by size and SHA-256. Copy [build/CONFIG605.example.json](build/CONFIG605.example.json) outside this source tree and supply your local paths. The builder does not download a JDK, SDK, NDK, vendor library, signing credential or model weight.

Provide the exact runtime tree described by EXTERNAL-INPUTS. It includes the retained runtime bytes and the published 1,060-byte synthetic corpus. The 74 native members comprise 70 libraries and four assets. This build packages their fixed bytes; it does not recompile them. Use a new output directory outside this source tree.

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public605-build
```

The unchanged builder executes javac, D8, aapt compile, aapt link, zipalign, alignment, badging and permission inspection. It verifies every production class, the complete JAR, both DEX domains, resources, all runtime members, version identity and input stability. The controller APK does not add an INTERNET permission; the separate target application or Web helper has its own network behavior.

## Actual independent build

All eight commands exited zero. javac retained the existing 329-byte compiler warning output; the other seven commands had empty stderr. Raw local logs are not distributed. [Build result](PUBLIC-BUILD-RESULT605.json)

| Artifact or comparison | Result |
| --- | --- |
| Java files / production classes | 558 / 2,500 |
| Complete JAR | 7,429,294 bytes |
| JAR SHA-256 | `7b799c9907ab42aad097db500fdb110ce9cb82a2242d7926303a6ae8583a372e` |
| Public unsigned APK | 80,199,030 bytes |
| Public APK SHA-256 | `2a6bf981773c70374ccb3cf33433c22c68b04f92eada1e1719601893293f902d` |
| Native members | All 74 byte-identical to the qualified release |
| Common APK payloads | 101; 99 byte-identical |

The public identity and synthetic corpus are the two intentional payload differences. Three private qualification assets are excluded. The whole public APK therefore differs from the installed private APK, while the complete application JAR, all production classes, both DEX files, manifest/resources and all native members match. [Complete comparison](PUBLIC-BUILD-COMPARISON605.json) · [Privacy boundary](PUBLIC-SOURCE-BOUNDARY.json)

## Reproduce the affected Web checks

```sh
python3 -I -B tests/web-owned-lifecycle/run.py --jar /absolute/new-public605-build/compiled-app.jar --config /absolute/build-config.json --out /absolute/new-web-host-check
```

This compiles only the three published authored harnesses and loads production classes from the complete JAR: ownership 35 cases / 118 checks, custody 26 / 115, and Selection serialization 10 / 11. The same groups already passed against the original complete release; the portable package replay does not add cases to the qualification total. [Test source and scope](tests/web-owned-lifecycle/README.md) · [Actual portable result](tests/web-owned-lifecycle/RESULT.json)

[PUBLIC-QUALIFICATION605.json](PUBLIC-QUALIFICATION605.json) separately records the complete release's Web consumer 47 checks, history 19 / 66, exact unchanged-family bridges, and preserved historical failures. The history Java run passed; a wrapper URI-text mismatch was later adjudicated from the original logs without executing Java again. The older budget fixture's one failing assertion remains recorded.

The public builder and tests do not sign, install, operate the Phone or execute a model. The separate signed release 605 was installed through the normal preserved-data upgrade. Its current device acceptance is tracked only in [PHONE-RESULTS.md](PHONE-RESULTS.md). Existing native recipes and versioned evidence remain available in the repository; they are not rerun or relabelled by this publication.
