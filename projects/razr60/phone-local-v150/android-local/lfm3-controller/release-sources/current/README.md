# Hepta Android — actual 1003 source

This directory describes the exact source and original build recipe for **installed version 1003**. The source/build parent is **997**, the source baseline is **998**, and the actual normal upgrade was **1002 → 1003**. These are different provenance facts.

The matching C/U1003 controller was published through a HOST-only operation. **The archived 1003 Notally task passed exact save/reopen readback; Ctrip and JD remained incomplete.** An additional Root Ctrip attempt was refused before its own virtual display or input because another controller owned VD828. [Current status](STATUS.md) · [Validation](VALIDATION.md) · [中文指南](USER-GUIDE_ZH.md)

## Exact source and artifacts

| Item | Verified scope |
| --- | --- |
| Source | 862 files / 573 Java sources |
| Compared with published 997 | 849 identical blobs, 11 replacements, 2 additions, no deletions |
| Application classes | 2,581; original parent comparison: 2,497 equal, 80 changed, 4 added, none removed |
| Native/runtime | 77 native / 99 runtime members retained |
| Installed signed APK | SHA-256 `af0a0be752d80727bc6a80a32d1b427f0d52dc6996dbd86f24a235701c8cb8e7` |

[Source manifest](PUBLIC-SOURCE-MANIFEST.json), [source delta](SOURCE-DELTA.json), [provenance](SOURCE-PROVENANCE.json) and [original recipe](BUILD.md) define this snapshot. Publishing source does not rerun a build, qualification, signature, installation or model.

## Model choice and demonstrated work

The default for the current acceptance work is **LFM3 1.7B Q4_0, NPU, context 8192, four threads**. On **1002**, its local Notally and Calculator tasks passed. A separate **1003** Notally task also passed exact title/body readback after saving and reopening. Recorded decode throughput was **43.630 tokens/s for Notes** and **37.050 tokens/s for Calculator**. These are task-specific historical measurements, not end-to-end task latency or results for 1003. “HTP0” is a runtime-reported label; it was not independently measured with hardware counters.

**Mini5 15B MoE** is a backup with a historical Note pass and a Calculator failure. Its larger size does not establish general App reliability. The preserved 1003 snapshot contains full-size, full-SHA-matching Sico-GUI4B and LFM3-VL2B language/projection assets. Sico-GUI2B and GUI-Owl2B-Q8 have only empty directories. None of these four visual routes has a newly verified end-to-end business pass in this acceptance work; asset readiness is separate from inference and App success. [Practical use](USER-GUIDE.md)

## Background operation

The workflow uses a separate virtual display in managed user **10**. Inference and tool execution run locally through the Phone App, worker and broker. Target Apps can still use their own network access.

The accepted scope does **not** establish simultaneous human main-screen use, operation after disconnecting USB, all-App coverage, or audio/focus isolation. Notes/Calculator history does not imply Ctrip or JD success: both remained unsuccessful on 1002 and in the reviewed 1003 flight/search tasks. The 1003 Notes pass has its own original evidence.

## Retained candidate and cleanup

The separate **1005** candidate was built, passed its focused HOST qualification and was signed, but **was not installed**. Its normal installer refused the changed installed identity before attempting installation. It must not be presented as the current product.

The completed HOST cleanup removed nine explicitly listed duplicate intermediate groups: **317,689,840 logical bytes**, with an observed available-space increase of **292,954,112 bytes**. Logical deletion size and observed net free-space change are separate measurements. Source, required JAR/APK artifacts, model assets and evidence were retained.

## Publication boundary

The original 1003 recipe uses fixed HOST locations and pinned external inputs. It is **not an arbitrary-checkout build recipe**; see [BUILD.md](BUILD.md). Native libraries, weights, signing credentials, production binaries and private Phone records are outside this source publication.

Current instructions are kept concise. Earlier checkpoints remain available in Git history; current facts are maintained in [STATUS.md](STATUS.md), not inferred from old versioned records.
