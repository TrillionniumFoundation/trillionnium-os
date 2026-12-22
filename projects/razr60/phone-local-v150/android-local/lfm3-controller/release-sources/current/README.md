# Hepta 512 source

This directory contains the current Android source for Hepta 512,
`0.512.0-local-bg-litert`. `PUBLIC-SOURCE-MANIFEST.json` records every published
production source member and its hash. The application defaults to the local
Qwen3.5 4B model on the NPU, context 8192 and 4 threads; existing runtime choices
are preserved.

The General agent uses its selected local model to observe an owned background
work-profile window and propose accessibility actions. Calculator, notes, flights
and product search have typed workflows with explicit result checks. A model's
completion message alone does not verify an application's business result.

## Changes in 512

Read-only tasks can retain an App name in the original instruction after the
actual selected work-profile installation has been resolved. The additional
syntax accepts the selected catalogue label or package, a bounded search or
browse request, and optional read-only search restrictions. It retains the full
original instruction hash and the existing action policy and result checks.
The explicit-agent parser and task time budgets are unchanged.

The release also includes the 511 start guidance, verified note result card,
blank-confirmation rejection, bounded Xiaomi home loading wait, and exact
package-manager-resolved launcher alias handling. Existing task, UID, generation
and display checks remain active.

## Build and acceptance

See [BUILD.md](BUILD.md), [STATUS.json](STATUS.json) and the recorded public build
result. The explicit-input build recompiles all published production Java,
compares the complete application classes and DEX with the 512 owner build,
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
