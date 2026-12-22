# Hepta 519 source

This directory contains the current Android source for Hepta 519,
0.519.0-local-bg-litert. PUBLIC-SOURCE-MANIFEST.json records every published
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
2,263-class application JAR, primary DEX and resources with the actual owner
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

Version 517 permits one complete date re-observation when the original full screenshot changes before any date input is claimed. The replacement uses new AX, window identity, screenshot, OCR and date grounding within the original deadline; a second change stops the task.

LiteRT note responses are now retained after response identity validation and before strict title/body validation. A retained response is diagnostic evidence and does not authorize an edit or mark the note complete. Model and native runtime files are unchanged.

Version 518 integrates the complete pending-home read into the original product-search readiness budget. A pending frame remains read-only and cannot authorize an input. Calendar re-observation and validated LiteRT response diagnostics remain in the same complete build.

Version 519 adds one bounded complete calendar re-observation for the precisely identified price-update toast, without relaxing date-row or input checks. Product startup can collect actual read-only AX and screenshot diagnostics within a 30-second home-readiness budget; pending content cannot authorize an action. Owned recent-task checks accept only the already validated launcher alias and held real activity under the original profile and full-UID gates.

The complete public rebuild is recorded separately below. Final 519 HOST qualification and phone acceptance are not asserted by this export; STATUS.json keeps those evidence fields unbound until an explicit reviewed update. No order, payment, message send or consent action is performed by the build.
