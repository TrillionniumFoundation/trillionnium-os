# Current visual frame admission

This increment tightens the production `LocalInference.CurrentFrame`
constructor boundary on public base
`09d53ccf62fb398e25b39fadeb27882d2cf1a8ef`. It makes the visual-frame value obey
the same reserved-display and original-instruction bindings already required
elsewhere in the local inference path.

## Constructor contract

Both constructor overloads now require a display ID greater than 1. IDs 0 and
1 are reserved physical-display IDs in this application policy. Passing this
numeric check does not itself prove that a display is virtual, currently owned
or authorized; the existing live ownership callback and downstream adapter
checks remain necessary.

The constructor clones the supplied original instruction bytes before checking
their SHA-256 against `ownerSha256`. It retains that checked private copy and
returns a fresh copy from `taskOwnerEvidence()`. The bytes must decode as strict
UTF-8, with malformed and unmappable input rejected. Unicode, whitespace and
the exact instruction bytes are preserved; no trimming, normalization or task
rewriting is performed.

Existing bounds and identity checks continue to apply: valid task and digest
formats, nonempty bounded observation/generation/package names, positive
bounded image dimensions, at most 24 million pixels, a valid window/rotation,
a positive capture timestamp and 1 through 1600 original-instruction bytes.
The constructor does not open or decode an image. An image digest's format is
not proof that the file currently contains those bytes.

The overload without a live callback remains available as a value constructor,
but `requireCurrent()` rejects its use as live owned evidence. The callback
overload invokes the caller's real ownership check when asked; retaining the
frame or constructing it successfully does not keep a lease alive indefinitely.

## Relationship to existing checks

`VlmInferenceAdapter.validateFrame` already checks instruction digest/UTF-8 and
task/grammar ownership later in admission. Rejecting invalid data earlier does
not establish that the previous adapter dispatched an invalid instruction or
that a physical-screen action occurred. This change preserves those adapter,
task, observation, deadline and display-lease guards.

This increment changes no model weights, runtime profile, sampler, tool
authority, app-launch policy or completion rule. It does not claim to fix model
date interpretation, a Ctrip task that belongs to the main display, a shopping
checkout or any real application outcome.

## Reproducible host checks

Run from the application root:

```sh
python3 -B tests/current-frame-admission/run_host.py
```

The runner compiles and executes the complete production `LocalInference.java`
with declaration-only headers for its two unrelated type dependencies. The
Java runtime supplies the real UTF-8 decoder and SHA-256 implementation.
All **29 cases** pass for the candidate; the original public-compatible source
fails eight of these new targeted cases. That baseline result describes this
test boundary, not an observed failure of a phone task.

The cases cover both constructor overloads, matching text-observation
invariants, reserved displays 0/1, synthetic virtual IDs 2/42, exact instruction
hash binding, strict UTF-8, bounds, Unicode/whitespace preservation, defensive
copies and live ownership callbacks. All values are synthetic; no image is
opened and no Android service, model or phone is contacted. See the
[test README](tests/current-frame-admission/README.md) for compiler selection,
input fingerprints and optional JSON output.

The existing `tests/local-model-settings-visual/VisualSettingsHostTest.java`
fixture also now hashes its actual synthetic UTF-8 `{}` bytes instead of
supplying an unrelated repeated-character digest. This changes only fixture
construction; all test assertions and authority checks remain intact.

The 29-case result is a targeted host result. It does not establish a full
application regression pass, an SDK build of this combined public increment,
Android runtime behavior, GPU/NPU performance or phone acceptance. The source
manifest keeps full host, Android and phone qualification false until those
separate gates have evidence for their exact source and artifact.
