# Build and signing record — 568766005

The exact candidate has **872 source files / 583 Java sources** and produces **2,608 application classes**.

## Lineage and inputs

| Role | Version |
| --- | ---: |
| Direct current source parent | 568759696 |
| Source comparison / baseline | 1002 |
| Compiler lineage | 629 |
| Native lineage | 640 |

These roles remain distinct in the original contracts. In particular, the build result's `source_parent_version=1002` is the established comparison lineage; it does not replace the direct source parent recorded in [CURRENT-SOURCE-PARENT.json](CURRENT-SOURCE-PARENT.json).

The original candidate is `/home/qq/hepta-razr-50d46e4dab9a-final568766005-r1/candidate568766005-r1`. [BUILD-CONFIG.json](BUILD-CONFIG.json), [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json), and the 36-entry recipe index in [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json) identify its source, compiler, parent and external dependencies. Model files, binary dependencies and private qualification fixtures are not bundled with the published source.

[ROOT-BUILD-ARGV568766005.json](ROOT-BUILD-ARGV568766005.json) preserves the actual invocation. Its output already exists; this is a reproducibility record, not an instruction to overwrite the original run.

## Actual outputs

| Artifact | Bytes | SHA256 |
| --- | ---: | --- |
| Complete application JAR | 7,796,140 | `ca45868c177bd620dd38913318c75e415311ac792e7e266058f7dc514fe6f53e` |
| Unsigned APK | 80,554,966 | `91641bcf0bf79c56fb8dc89f02813b99c39251c9ca9520a067ddc218bbf76bd4` |
| Signed APK | 80,572,632 | `7c21587edac7bed714d928994d74465c9348591c35b7f48af9673eba9dc86b12` |

The original eight steps—javac, d8, aapt compile/link, zipalign, alignment, badging and permissions—each returned zero. javac retained 348 bytes of warnings. Relative to 1002, the JAR contains 2,435 equal, 145 changed, 28 added and zero removed classes. Relative to the direct 696 parent, 48 classes changed, 10 were added and none were removed; unchanged-source classes remained byte-identical.

The native closure retains 73 library members and 4 asset members, for 77 native members total, plus all 99 runtime members. The standard signer ran once; all seven steps passed and the product payload remained unchanged. [Normal installation](ACTUAL-INSTALL-SUMMARY568766005.json) subsequently succeeded; its original result is recorded separately from the build and signing records.

## Original records

- [Source delivery](SOURCE-DELIVERY568766005.json) and [public source manifest](PUBLIC-SOURCE-MANIFEST.json)
- [Actual build inputs](ACTUAL-BUILD-INPUTS568766005.json) and [original build result](ORIGINAL-BUILD-RESULT568766005.json)
- [Output pins](ACTUAL-BUILD-OUTPUT-PINS568766005.json), [class-source proof](CLASS-SOURCE-PROOF568766005.json), and [native/runtime closure](NATIVE-RUNTIME-CLOSURE568766005.json)
- [Required qualification](QUALIFICATION568766005.json), [release check](HOST-RELEASE-CHECK568766005.json), and [signing result](ACTUAL-SIGN-RESULT568766005.json)

The source-delivery, build and release-check documents retain their original stage flags. The later successful signing result does not rewrite those earlier records. [STATUS.json](STATUS.json) gives the combined current state.
