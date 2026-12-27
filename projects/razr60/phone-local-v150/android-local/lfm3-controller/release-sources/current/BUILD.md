# Original build recipe — 568766

The exact candidate contains **868 source files / 579 Java sources**. Source integration uses **568765**; the actual source parent and baseline are **1002**, and retained compile lineage is **629**. This source candidate was not installed. A separate normal workflow later upgraded the phone from 568763 to 568759343. This build recipe and its original outputs still describe 568766 only; the source integration is tracked in STATUS.json.

## Required layout and inputs

The original recipe is bound to:

```text
/home/qq/hepta-razr-50d46e4dab9a-final568766-r1/candidate568766-r1
```

Its release-root version reservation and the exact locations in [NAMESPACE-BINDING.json](NAMESPACE-BINDING.json) are part of input verification. This snapshot preserves all **31 original recipe/metadata files**, including both source patches, both recipe patches, the complete manifests, source-preservation record, `producer1002/build_successor.py`, `baseline1002`, `parent1002` and `parent629`.

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) pins the original toolchain, **eight compiler dependencies**, parent build outputs and all **99 runtime members**, including **77 native members**. Binary payloads and model weights are external inputs. The original runtime root is `/home/qq/hepta-razr-568758292343-final640-r1/runtime640`.

## Original invocation

[ROOT-BUILD-ARGV568766.json](ROOT-BUILD-ARGV568766.json) retains the exact historical argv:

```sh
/usr/bin/python3 -I -B \
  /home/qq/hepta-razr-50d46e4dab9a-final568766-r1/candidate568766-r1/build/build_successor.py \
  --config /home/qq/hepta-razr-50d46e4dab9a-final568766-r1/candidate568766-r1/BUILD-CONFIG.json \
  --parent-build-root /home/qq/hepta-razr-50d46e4dab9a-final1002-r1/build-r1 \
  --runtime-root /home/qq/hepta-razr-568758292343-final640-r1/runtime640 \
  --out /home/qq/hepta-razr-50d46e4dab9a-final568766-r1/build-r1
```

The output above already exists. This records the original build; it is not a command to overwrite it. An independent reproduction needs the pinned input layout and a distinct output plan. Arbitrary-path portability has not been established.

## Results

All eight original commands passed. javac emitted 342 bytes of warnings. Relative to parent1002, the complete JAR contains **2,480 identical, 100 changed, 15 added and zero removed classes**. The source/class proof attributes these changes to the selected source. All native/runtime payloads were retained.

| Output | Bytes | SHA-256 |
| --- | ---: | --- |
| Complete application JAR | 7,749,447 | `b38718e9bdf48367e7037cf0e24d90084bc672f2e46ceb1e2a92e7731ff0a9be` |
| Unsigned APK | 80,531,250 | `55c831c654135769a8447aa785fc467d44f2644802abc421ae541a7632abeb24` |
| Separately signed APK | 80,548,056 | `4f43920521f558cb2fedc125035e776e64c30e612f093018ebcef7b54bf29899` |

Frozen prebuild flags remain unchanged in the original metadata. Later signing and installation facts belong in [STATUS.json](STATUS.json), not in rewritten historical locks.
