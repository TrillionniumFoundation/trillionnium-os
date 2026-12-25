# Build the release 609 public source

The public projection contains 804 text files, including all 558 production Java files from the complete release 609 source. Its independent build produced all 2,501 production classes and the exact qualified application JAR. [Source provenance](SOURCE-PROVENANCE609.json) and [precise source delta](SOURCE-PROJECTION609.json) identify the complete production source parent 608 and the previous public projection 605. The public source delta contains 11 modified files, no additions and no removals.

## Fixed local inputs

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) fixes the Java tools, eight ordered compiler dependencies, compiler runtime files, expected classes/DEX/resources, and 96 runtime inputs by size and SHA-256. Copy [build/CONFIG609.example.json](build/CONFIG609.example.json) outside this source tree and supply your local paths. The builder does not download a JDK, SDK, NDK, vendor library, signing credential or model weight.

Provide the exact runtime tree described by EXTERNAL-INPUTS. It includes the retained runtime bytes and the published 1,060-byte synthetic corpus. The 74 native members comprise 70 libraries and four assets. This build packages their fixed bytes; it does not recompile them. Use a new output directory outside this source tree.

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public609-build
```

The unchanged builder executes javac, D8, aapt compile, aapt link, zipalign, alignment, badging and permission inspection. It verifies every production class, the complete JAR, both DEX domains, resources, all runtime members, version identity and input stability.

## Actual independent build

All eight commands exited zero. javac retained the existing 329-byte compiler warning output; the other seven commands had empty stderr. Raw local logs are not distributed. [Build result](PUBLIC-BUILD-RESULT609.json)

| Artifact or comparison | Result |
| --- | --- |
| Java files / production classes | 558 / 2,501 |
| Complete JAR | 7,438,024 bytes |
| JAR SHA-256 | `69aa6fa376c0d26c05d86d7ac15bb1f2e88cfd64f53177fd9b27823c8f74b30e` |
| Public unsigned APK | 80,204,764 bytes |
| Public APK SHA-256 | `8e73a10f9b2bc10db43b5392290cc4911f73bb7ec39b72d04498667bfbd1c871` |
| Native members | All 74 byte-identical to the qualified release |
| Common APK payloads | 101; 99 byte-identical |

The public identity and synthetic corpus are the two intentional payload differences. Three private qualification assets are excluded. The whole public APK therefore differs from the signed owner APK, while the complete application JAR, all production classes, both DEX files, manifest/resources and all native members match. [Complete comparison](PUBLIC-BUILD-COMPARISON609.json) · [Privacy boundary](PUBLIC-SOURCE-BOUNDARY.json)

The nested `source_scope.apk_built=false` in the build result describes the earlier source-only verification stage. The top-level unsigned APK and eight completed commands record the subsequent actual build.

## Reproduce the affected Notes checks

```sh
python3 -I -B tests/notes-owner/run.py --jar /absolute/new-public609-build/compiled-app.jar --config /absolute/build-config.json --out /absolute/new-notes-check
```

The runner compiles only two published harnesses and loads production classes from the complete JAR, without a production overlay. The complete-owner suffix group passed 35 cases / 118 checks; the quoted-line-feed group passed 24 / 138. All five production CodeSources in each group resolved to the exact application JAR.

The public fixtures are newly authored examples with different titles, numbers and bodies. They preserve the original regression structure and expectations; they are not the original device instructions and do not add 59 device trials or 256 new qualification claims. Only diagnostic labels changed in the harness source. [Test source and scope](tests/notes-owner/README.md) · [Actual portable result](tests/notes-owner/RESULT.json)

The checks preserve exact quoted fields, UTF-16 spans, size bounds and negative authority cases. A parser-level CRLF match still encounters the existing GeneralAppTaskIntent CR refusal; this package does not claim CRLF is admitted by the complete task path. Notes parsing does not select an App or grant extra tools.

[PUBLIC-QUALIFICATION609.json](PUBLIC-QUALIFICATION609.json) records the original complete-release qualification separately. Unchanged Web, history and native groups were not rerun for this public projection. The historical history-wrapper URI mismatch, budget fixture failure and four earlier replay-expectation failures remain recorded; the public replay does not rewrite them.

The public builder and tests do not sign, install, operate the Phone or execute a model. The separately signed release and its device acceptance are tracked only in [PHONE-RESULTS.md](PHONE-RESULTS.md). Existing native recipes and versioned evidence remain available in the repository; they are not rerun or relabelled by this publication.
