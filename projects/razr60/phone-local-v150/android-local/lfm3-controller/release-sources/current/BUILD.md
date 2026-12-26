# Reproduce the exact public637 source

The last verified Phone installation is now640. This file still describes the complete637 public source snapshot; a separate640 projection is pending. Do not use this637 recipe or source manifest as a declaration that its output is the installed640 binary. [640 installation facts](ACTUAL640-INSTALLATION-CONTROLLER-FACTS.json)

The current tree contains857 source files and568 Java files. It is the exact input of the original complete637 build, which produced2,539 classes. All eight original steps returned0: javac, D8, resource compilation, resource linking, alignment, alignment verification, package badging and permissions. This publication projects and verifies those completed artifacts; it runs no second build or business suite.

| Artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,579,522 | `d6ebc59e153c273da2d7f6272f6ea7aed6fb474bc190dbb9a0f59d768e1cc74a` |
| Original unsigned APK | 80,275,870 | `34458b015c1f79fc4c7df9fb43fc8a0a854abfbe444280eec9440411ca4fe538` |
| Actual signed APK | 80,293,828 | `f856ccfcff71ae9bf355fd8e52d60c2967959e3a238f4750ce55fe5f9ea8c4d3` |

All101 non-signature payload members match between unsigned and signed packages. The signed ZIP has104 entries, including exactly three META-INF signature metadata members. All96 fixed runtime members, including74 native libraries, retain their original bytes. The application and dependency DEX hashes and every complete class hash are published in the output maps.

## Verify source membership

```sh
python3 -I -B build/verify_public_source.py --root .
```

The verifier checks complete membership, full file hashes, version/package, text-only source boundaries and the absence of an Android INTERNET permission. The existing verifier, including its627 compatibility branch, is unchanged. This is source verification, not a new APK build or Phone run.

## Build with the pinned inputs

Provide the exact five tools, eight ordered compiler dependencies and96 runtime members described by [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). The config maps tool and dependency names to your actual local paths. Compiler/runtime binaries, weights, credentials and private fixtures are not distributed with this source.

```sh
python3 -I -B build/build_successor.py \
  --config PATH_TO_PINNED_CONFIG \
  --runtime-root PATH_TO_PINNED_RUNTIME \
  --out NEW_OUTPUT_DIRECTORY
```

The public recipe retains its fixed parent629 reference. The actual production source parent is636, while the actual installed predecessor was633. The reference is a reproducible-build baseline, not a claim that629 was installed before637. The public recipe's complete javac/JAR and D8/resource/identity/APK blocks, helper functions and tool/runtime pins were compared with the actual637 builder. The private builder also enforced original lineage and exact tool relocation checks. [Recipe comparison](PUBLIC-RECIPE-COMPARISON637.json) · [Build reuse details](BUILD637-REUSE.md)

The unsigned/pending fields in EXTERNAL-INPUTS describe a future recipe invocation. Completed original results are in [PUBLIC-BUILD-SUMMARY637.json](PUBLIC-BUILD-SUMMARY637.json), [ACTUAL-BUILD-OUTPUT-PINS637.json](ACTUAL-BUILD-OUTPUT-PINS637.json) and [EXPECTED-APPLICATION-CLASSES.json](EXPECTED-APPLICATION-CLASSES.json). Do not treat the input flags as the later installation state. Signing credentials and signature generation are outside this public recipe.

## Installation and historical evidence

Actual637 installation and C637-r2/U637-r2 publication are separately verified in [ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json](ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json). They do not turn HOST tests into business passes. The prior632 build instructions are preserved byte for byte in [BUILD632-HISTORICAL.md](BUILD632-HISTORICAL.md), and older source snapshots remain in Git history.
