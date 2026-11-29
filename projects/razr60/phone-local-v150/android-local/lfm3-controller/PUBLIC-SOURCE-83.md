# Hepta 083 public source successor

The complete reference source is fixed at
`936a1c585367dc6c35429fc74b4db03744144a5a`. That exact reference tree passed
176 canonical host checks and a separate Android SDK build. The public subset
has its own explicit inventory and missing-input boundary described below.

This successor is prepared from public commit
`09d53ccf62fb398e25b39fadeb27882d2cf1a8ef`. Its production reference is the
reviewed composition `1e9408ffa7399bd0e95f8209fda08030b85abdfd`; the final
qualification tree adds host fixture compatibility work while preserving that
production content. The Android manifest in the production reference declares
version 83. The public source does not change the manifest version or the
reviewed implementation bytes.

The public delivery is a curated source tree. Its inventory identifies each
included path and its original complete SHA-256. Production implementation
bytes are copied without editing their guards. Private device records and
machine-bound qualification inputs are not a substitute for public source and
are not added to this delivery.

## Changes since the public 080 source

### Notes observations and completion

The Notes path checks the full expected semantic node baseline against fresh
observations before the fixed-intent operation. It retains cancellation,
ownership, observation age, task deadlines and input-entry checks. The fresh
baseline is not reduced to a small set of conveniently matching labels.

The implementation also supports a separately configured managed-profile
Notes target. A work-profile copy has its own app data. Selecting that copy does
not move personal notes, authorize access to personal data or establish that a
particular installation has been configured. Physical-screen coexistence still
requires a current, correctly selected target and its ordinary runtime checks.

### Ctrip calendar routing

The calendar code binds visual input and day readings to the current observed
calendar and its original constraints. Duplicate or unordered visible day
readings remain a refusal. An invalid model response cannot authorize a date
tap.

A same-date branch avoids requesting a date change when the requested date
already matches the bound form/calendar state and the original session
conditions permit returning to the form. It preserves the subsequent ordinary
model/action route. This source change is not evidence that a model selected
Back correctly, that flight results were obtained or that a device task
succeeded.

### Xiaomi initial observation and preview navigation

The initial HOME sampling path handles the reviewed carousel variation inside
its scoped census comparison. It retains the other node, target, identity,
event, lifecycle and time conditions. Later effects still require the current
observation and the original action authorization.

The explicit public shopping-preview capability currently binds a Xiaomi
AX3000T preview to one unit, the original stated budget and a separately
selected managed-profile instance (user 10, serial 10). Its immutable owner and
actual target selection remain part of authorization. Current navigation
archival supports partial or failure outcomes. SKU semantic verification,
quantity confirmation, checkout-total verification and the confirmation-page
provider remain incomplete. This capability does not authorize submission,
payment or an unrequested purchase, and opening a preview is not a completed
order.

The failure diagnostics retain their separate purpose. The original refusal
latch can remain set while an already bound public capability is inspected for
logging. The diagnostic path does not clear the latch, restore Gate readiness,
recover a frame or grant an action. This changes admission for existing
`graphStale` and `sampleCensus` writer calls. It does not add the missing complete
census capture on the earlier post-screenshot HOME refusal path. That path can
close a completed after graph after retaining only its digest summary; this
change does not recover the full graph or its exact refusal reason. This
remains a diagnostic coverage limit, with no phone success claimed for that
path.

### Mobi deadline and admission diagnostics

The Mobi adapter bounds its request timeout by the actual remaining task
deadline. Admission failures retain the original failure and cancellation
behavior while recording the observed stage and timing when a diagnostic can
be written. Diagnostic I/O does not replace the original error or change the
generic UI message. The expert-streamed runtime is still a separately pinned
candidate; its total resident memory, latency and application success need
their own measurements.

## Publication and verification scope

`SOURCE-MANIFEST.json` covers the complete resulting public subtree except
itself. `PUBLIC-CHANGE-MANIFEST.json` distinguishes exact source copies from
public documentation. `PUBLIC-SOURCE-EXCLUSIONS.json` records omitted categories
without publishing the private records themselves.

The exact reference tree contains 3,201 source members and 572 production
inputs. Its canonical host run completed all 176 checks with exit code 0; the
separate same-commit SDK build compiled 238 production Java sources plus two
compile-only headers. `PUBLIC-VALIDATION-83.json` records the complete original
result hashes. These results belong to the complete reference tree, separately
from this curated public tree. They do not mean that all 176 canonical checks
can be run using only the public subset, that omitted receipts have been
supplied, or that an APK built from this public tree has been installed and
accepted.

The old 080 public runner and its historical 115-case result remain historical.
They are not relabeled as 083 results. Public test source may be included for
review, but a test's presence does not establish that its complete input
closure is public or that it has run in this successor. No canonical assertion
or source check is removed to conceal an omitted dependency.

## Exclusions and dependencies

New delivery inputs exclude private phone screenshots and captures, request and
owner records, device identifiers, machine-bound compiler and execution
receipts, operational authority files, model weights, restricted binary
payloads, signing material and credentials. Historical public files inherited
from the base keep their original scope and are not requalified.

Native source, public upstream identifiers and retained third-party headers
keep their original license notices. A model inventory or SHA-256 is not a
model payload or permission to redistribute it. Runtime binaries and other
build dependencies must come from their appropriate distributions and retain
their original verification requirements.

The native packaging scripts still require exact independently built worker
groups and their qualifying inputs. A curated source publication is not a
standalone signed-APK recipe. A missing original must stay missing; fabricated
receipts, altered pins or a selected test result cannot replace it.

## Device acceptance remains separate

Source review and host compilation do not prove App-UID NPU/GPU execution,
memory headroom, sustained speed, physical-screen coexistence, Stop, cleanup,
reboot recovery or completion of a shopping, flight or Notes task. Each device
result belongs to its actual APK, runtime, model, target and task.

This publication describes the 083 source. Its reference-tree results do not
qualify an installed 084 build or a separately developed 085 source tree.
Those versions require their own exact source, APK and device acceptance.
This publication does not perform or authorize an automatic downgrade.

The controller uses local model workers and has no INTERNET permission. Target
apps can still use their own networks. The background broker has separate
Android privilege and lifecycle requirements; enabling USB or wireless
debugging alone is not a complete phone-side operating configuration.
