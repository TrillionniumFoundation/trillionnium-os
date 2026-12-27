# Original build recipe — 568766002

The exact candidate contains **869 source files / 580 Java sources**. Its actual current-source parent is **568759343**. The original recipe compares against **1002** and retains compile lineage **629**; these roles are recorded separately in the input metadata.

## Required layout and inputs

The original candidate root is:

```text
/home/qq/hepta-razr-50d46e4dab9a-final568766002-r1/candidate568766002-r1
```

The namespace reservation, complete source manifests, current-parent preservation, source and recipe changes, class-source proof and external-input pins belong to this exact build. [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) binds the original toolchain, eight compiler dependencies and runtime closure. Binary payloads and model weights remain external inputs. The runtime root is `/home/qq/hepta-razr-568758292343-final640-r1/runtime640`.

## Original invocation

[ROOT-BUILD-ARGV568766002.json](ROOT-BUILD-ARGV568766002.json) records:

```sh
/usr/bin/python3 -I -B \
  /home/qq/hepta-razr-50d46e4dab9a-final568766002-r1/candidate568766002-r1/build/build_successor.py \
  --config /home/qq/hepta-razr-50d46e4dab9a-final568766002-r1/candidate568766002-r1/BUILD-CONFIG.json \
  --parent-build-root /home/qq/hepta-razr-50d46e4dab9a-final1002-r1/build-r1 \
  --runtime-root /home/qq/hepta-razr-568758292343-final640-r1/runtime640 \
  --out /home/qq/hepta-razr-50d46e4dab9a-final568766002-r1/build-r1
```

That output already exists. This is the actual historical invocation, not an instruction to overwrite it. Arbitrary-path portability has not been established.

## Actual results

Original build job `1a2b6a8f0c9-d253-3c0de` completed successfully with all eight steps returning zero. javac emitted 348 bytes of warnings. Relative to comparison parent1002, the complete JAR has **2,483 identical, 97 changed, 15 added and zero removed classes**. The separate direct343 class contract accounts for 11 additions and zero removals. The original source/class proof attributes these differences to the actual source.

| Output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,753,478 | `8c72297a5a69e587ae91e781d6a23d72729bdc9f7706d2ba8e4f405c66ab2404` |
| Unsigned APK | 80,533,243 | `b6173ae0d89e337a26090b7580b3229f550c7aebed46888b5d1a77fa10471a47` |
| Separately signed APK | 80,552,152 | `35af3365165dc4c85bf11e25f2657e598a721a305ab7a1ac5d787643d789407f` |

All 77 native members and 99 runtime members remain accounted for. The standard signer ran once in original job `1a2b6c34fa1-d253-3c476`; its seven steps passed, the existing certificate matched and every unsigned product member remained unchanged.

[Validation](VALIDATION.md) describes the actual full-JAR regression. [Status](STATUS.md) distinguishes this built/signed source from the phone's current installation and App outcomes. Frozen prebuild flags remain unchanged in their original records.
