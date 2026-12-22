# Hepta 511 source

This directory contains the current Android source for Hepta 511,
`0.511.0-local-bg-litert`. `PUBLIC-SOURCE-MANIFEST.json` records every published
production source member and its hash. The application defaults to the local
Qwen3.5 4B model on the NPU, context 8192 and 4 threads; existing runtime choices
are preserved.

The General agent uses its selected local model to observe an owned background
work-profile window and propose accessibility actions. Calculator, notes, flights
and product search have typed workflows with explicit result checks. A model's
completion message alone does not verify an application's business result.

## Changes in 511

An empty task field now explains the start requirements. A successful verified
note can present its checked title, body and destination in a result card.
Blank semantic confirmation targets are rejected before an action is claimed,
and the model receives fresh observation feedback. The known Xiaomi home loading
skeleton receives a bounded wait within the original workflow time budget.

The physical-screen fence handles an exact package-manager-resolved launcher
alias when Android reports the alias for a root task and the actual activity for
the owned leaf. Existing task, UID, generation and display checks remain active.

## Build and acceptance

See [BUILD.md](BUILD.md), [STATUS.json](STATUS.json) and the recorded public build
result. The explicit-input build recompiles all published production Java,
compares the complete application classes and DEX with the 511 owner build,
and validates stored, aligned Android resources. The public APK has its own
source identity and omits private qualification assets.

Background operation requires the installed application's device privileges,
accessibility service, isolated work-profile target, model assets and available
memory. Phone task completion, USB-disconnected operation and OEM lifecycle
behavior each need live acceptance evidence. This source publication records
the build scope only.

Compiler dependencies, native runtimes, model weights and signing material are
separate pinned external inputs. Private device records, task data and captures
are excluded. Historical source checkpoints remain in Git history rather than
as alternate current build roots.
