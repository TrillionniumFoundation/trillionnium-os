# Hepta 516 source

This directory contains the current Android source for Hepta 516,
0.516.0-local-bg-litert. PUBLIC-SOURCE-MANIFEST.json records every published
production source member and its hash. The default local model remains Qwen3.5
4B on the NPU, context 8192 and four threads. Existing runtime choices are
preserved.

The General agent observes its owned background work-profile window and asks
the selected local model to propose accessibility actions. Typed workflows
verify calculator, note, flight and product-query results independently of the
model's completion message.

## Included changes

The source combines the verified note result card and start guidance,
selected-App read-only instruction parsing, grounded click checks, bounded
Xiaomi home loading and exact launcher-alias handling. Natural NotallyX
instructions with explicit title and body retain their original values and
are checked against the actual selected installation. Initial typed product
search can wait for an empty home page within its original budget.

Ctrip navigation uses its existing typed query scope. Shopping preparation,
confirmation and result checks retain their narrow policy; source publication
does not establish that arbitrary shopping navigation or order submission has
completed. No order or payment is performed by the public build.

MobiInfer 0.5.10 integration is specific to the MiniCPM-V4.7 35B-A3B text
profile and its pinned runtime. Qwen3.5 4B retains its existing engine,
the compact Qwen profile retains Mobi054, and the vision route remains
separate. The new runtime does not imply that every model uses SDK 0.5.10.
The manifest also retains the exact local runtime-carrier package query.

## Build and acceptance

See BUILD.md, STATUS.json and PUBLIC-BUILD-RESULT.json. The explicit-input
build recompiles all 501 published Java files and compares the complete
2,253-class application JAR, primary DEX and resources with the actual owner
build. Its unsigned diagnostic APK has a separate public source identity and
omits private qualification assets.

Native runtimes, compiler dependencies and model weights are separately pinned
inputs. NATIVE-SOURCES.md describes the additional native source, patch and
license closure. The public build does not sign, install, execute a model or
operate a phone. Ordinary phone task completion and device lifecycle behavior
require their own live acceptance evidence.

Private task records, captures, credentials and device identifiers are excluded.
Historical source checkpoints remain in Git history rather than alternate
current source roots.

The first application-selector entry now describes the existing named-App
requirement for bound-text runtimes. This changes its label only; the click
handler, task admission and local-model routing are unchanged.
