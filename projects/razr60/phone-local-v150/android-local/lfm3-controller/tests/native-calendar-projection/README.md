# Calendar projection and private model binding

This gate compiles the actual calendar envelope, projection, parser and one-use
protocol. It also invokes the actual VLM adapter gate, including its private
accepted-request producer and the actual `NativeAppSession` registration path.
Android IO, native worker return and clocks are explicit host fixtures. These
results do not establish Android runtime success, a model prediction, a date
selection or a completed flight query.

## Production behavior

The controller retains the complete original screenshot and creates one lossless,
unscaled PNG covering the observed target month title and month region. Geometry
comes from the complete original accessibility observation. The model receives
that PNG and reports a rectangle in its coordinate system. The parser requires
the rectangle to lie in one observed week row and one of its seven columns. The
translation to full-screen coordinates uses checked integer addition. It does
not infer which day belongs in a column or replace the model's date recognition.

The protocol schema is `hepta.native-calendar-select-date.v2`. The existing
eleven raw response keys remain unchanged. `screen_sha256` continues to identify
the retained original full screenshot; the private VLM input and accepted request
identify the projected PNG. Both identities, the exact translation, observed row
geometry, original/model filenames and byte lengths are journaled. A new complete
capture must retain the original owner, installation, window, full tree, state
and geometry. Every protected month-title/month pixel must be identical. Pixels
outside the protected rectangle do not confer action authority. The original
two-second freshness, eight-second action deadline and single-use slots remain.

The final input effect and later observed form date still require their existing
live service, profile, window and business verification. Passing a projection or
model registration test does not satisfy those checks.

## Host checks

Run `run_host.py` with `--source`, a new external `--output`, the existing
`--java-home`, and the fixed `--json-jar`. The canonical host runner includes this
gate. It covers 20 projection/parser/protocol cases, the original 14 private VLM
producer cases, and five projected-image adapter/registration cases. The latter
verify the actual input files, instruction bytes, crop dimensions and hashes,
opaque accepted-request identity, persisted registration, and rejection of
changed full/cropped images or a false native image dimension.

An optional `--actual-input-manifest` adds a strictly offline historical replay.
The manifest and device evidence stay outside the repository. The replay checks
the original full frame/provider/profile, all raw nodes, exact PNG references,
the actual protected pixel comparison and rejection of the old whole-month
proposal. It explicitly does not manufacture a missing fresh completion-frame
hash, current live ownership or dispatch permission.

`production_predecessor.py` and `CALENDAR-PRODUCTION-DELTA.json` are exact,
whole-file reversible copies for old source-provenance assertions. They verify
the complete current and predecessor digests and reject unrelated drift. They
never write production files, replace current compiler inputs, change assertions
or grant runtime authority. The compact grammar fixture uses that proof only to
restore its old historical comparison; its executable formatter still comes from
the actual current production method.

## Collection contract

The original task directory retains both the UUID full-frame PNG and
`native-calendar-model-<observation>.png`. The existing read-only VLM collector
enumerates all bounded leaf files in that exact task directory and also collects
the actual private request's `screen.png`. A protocol-v2 replay must validate
the full screenshot and crop filename/length/SHA, re-decode and compare every
protected ARGB pixel, verify the projection fingerprint, and replay the model
rectangle-to-screen rectangle mapping. Rebinding an old protocol-v1 consumer to
a new APK identity is insufficient.
