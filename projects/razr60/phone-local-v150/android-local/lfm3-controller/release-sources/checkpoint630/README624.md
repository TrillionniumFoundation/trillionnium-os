# Hepta local Android source — 624

Version **0.624.0** has a completed production build, full-JAR qualification, one verified signature, and a completed normal upgrade from 623. Its controller and supervisor are bound to that actual installation. **624 phone business acceptance is pending**; installation and HOST fixtures do not establish successful App operations.

The public projection contains **854 text files**, including all **565 production Java files** byte-for-byte. Its independent eight-step build reproduced the complete **2534-class production JAR**, application DEX, manifest and resources. The public unsigned APK uses a synthetic benchmark corpus and public build identity, so it deliberately differs from the private signed APK.

## Use the phone app

Open the ordinary **Hepta 本地助手** launcher. The [Chinese user guide](USER-GUIDE_ZH.md) and [English user guide](USER-GUIDE.md) describe the actual 624 controls, recommended Qwen NPU setup, work-profile accounts and the Ctrip-specific manual login window. [APP-COVERAGE.md](APP-COVERAGE.md) lists all 47 planned App entries, the separate 53+8 inventory, and why prepared or read-only cases are not business passes.

## Changes in 624

- **Moto Notes:** a typed notes-create route uses the App's public, exported text-share Activity with `text/plain`, title and text extras. The owned target, original task authorization, APK identity and returned receipt remain bound. Saving, leaving the editor, returning to the list and reopening must still provide exact title/body evidence. Intent-populated values are recorded with `titleTyped=false` and `bodyTyped=false`. This avoids repeatedly clicking a title widget that the installed Moto App itself disables outside its main display; it does not modify that App or spoof a display.
- **Prompt feedback:** the current page feedback is retained before older action history when the prompt budget is tight, while preserving space for the accessible page.
- **Native history:** the two native parser limits now match the existing 40-round Java limit. Eight retained history items and the 6144-byte history bound stay unchanged. The rebuilt text runner replaces one of 74 native members; the other 73, including the VLM and SDK libraries, are unchanged.
- **Retained 623 changes:** the restricted Ctrip permission-pair sampling and Sico tool projection fixes remain in the final source. Earlier preselection authentication, cancellation, owner isolation and strict completion evidence remain present.

## Evidence and remaining work

[VALIDATION.md](VALIDATION.md) separates the 964 production-JAR cases / 2970 counted assertions from HOST readers, native compilation and phone results. The original 623 calculator success and flight failure remain in the versioned records; neither is relabelled as a 624 result.

The native Ctrip virtual-display fixture uses BackgroundControl. Ordinary Main on a virtual display is not declared to support the native Ctrip permission role. Arbitrary-App business coverage, CPU/HTP numerical equivalence, reboot or USB-disconnection continuation, and real orders remain separate acceptance work.

## Rebuild and source boundaries

Use [BUILD.md](BUILD.md), [PUBLIC-SOURCE-MANIFEST.json](PUBLIC-SOURCE-MANIFEST.json), and [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json). The builder requires the exact externally supplied compiler and 96 runtime inputs. This repository does not distribute APKs, model weights, signing material, raw phone evidence or local device identifiers.

The text runner's 40-file source closure, relocated native recipe and original build program are documented in [NATIVE-REBUILD-SOURCES624.json](NATIVE-REBUILD-SOURCES624.json). The public APK build consumes the fixed native results; it does not execute native inference or claim a fresh native rebuild.

[STATUS.json](STATUS.json) is the current checkpoint. [STATUS623-BASE.json](STATUS623-BASE.json), [README623.md](README623.md), [VALIDATION623.md](VALIDATION623.md) and the existing versioned evidence preserve the preceding publication.
