# Retired-display IME observation regression

This directory tests `PublicRetiredForeignWindows`, the WM observation guard
used by background recovery. The fixtures are authored synthetic strings with
example packages and tokens. No device dump, user task, model, credential or
private build path is required.

## Contract under review

The 227 guard allows a candidate's `mImeShowing=true` only for a detached,
nonrendering IME provider: no candidate window or window container, no attached
control or leash, an empty control map, one provider, zero frames, no drawn or
pending position state, no visible client/source and no requester or scheduled
show. The complete window census must still exclude candidate focus, IME routes
and accessibility routes. A route to the candidate is rejected even when its
window reference is `null`.

The affected component is `lfm3-controller/background`; the behavior is a
recovery lifecycle change requiring D3 review under the repository's delivery
model. This parser does not establish the caller's fresh DM absence, ATM/Binder
identity joins or ownership. It has no input, launch, removal or network effect.
Existing observation/request time limits and input bounds remain unchanged.
Additional checks run within the existing 2 MiB dump, 256 display and 2,048
window bounds; this suite is not an on-device latency or memory benchmark.

## Run the portable source test

From `lfm3-controller`, with Python 3.9+ and a JDK 17+ compiler module:

```sh
python3 tests/retired-foreign-ime/run_host.py
```

The runner compiles the exact working-tree guard, the Java harness and a tiny,
explicit **test-only `ProfileTaskPolicy.Refusal` exception port**. It does not
compile or qualify `ProfileTaskPolicy` or the full application. Implicit source
discovery is disabled, and the harness checks class origins. Compilation uses
the current JDK, strict lint and warnings as errors; it is not an Android build
or a cross-version Java API compatibility check. The runner uses temporary
files, a 256 MiB Java heap and a 60-second limit per compile/test process, and
removes its temporary directory when done.

The JSON on stdout records the guard, harness, runner and exception-port hashes,
the actual Java version, individual case names and assertion count. To retain
it, use `--result /absolute/path/to/a-new-result.json`; an existing result is
never overwritten. No download, signing, installation or phone command occurs.

If a complete, independently built application JAR is available, the same
harness can run against its real guard and exception classes:

```sh
python3 tests/retired-foreign-ime/run_host.py \
  --production-jar /absolute/path/to/compiled-app.jar
```

That mode compiles only the harness, excludes the exception port and requires
both production classes to load from the supplied JAR. It records the JAR hash.
It still checks only this parser and does not qualify the whole JAR, bind it to
an APK, validate a signature or exercise Android. Availability of this option
does not imply that this branch has run a production-JAR test.

## Coverage and compatibility

The positive cases cover a detached showing provider, the optional inert
framework pending-control placeholder, the earlier false/windowless shape,
the earlier invisible retained-IME-window shape, deterministic identity, and
physical-screen IME/focus changes without changes to the candidate identity.
The observation's explicit absence of effect authority is also asserted.

Negative cases exercise candidate windows/containers, task identity mismatch,
candidate focus and IME/AX routing, visible/pinned/requested IME state, attached
controls, drawing and frame state, duplicate or missing fields/providers,
malformed/incomplete censuses, permission denial and the dump size bound. Each
mutation starts from a fresh immutable positive fixture. A candidate window can
be refused by an earlier container join before the final defensive windowless
check; the tests assert the reachable first refusal without weakening a guard.

The two frozen false-case identity values were computed from the public 226
guard at commit `b117a4ff715b9e8ae2bd4b45a60f4deef6030e68`, whose source SHA-256
is `9a44b6a8e2dafe2fb17d314dfbc8c168e8225a4c1d752198dfac86123b105b11`.
That old guard also rejects the new detached-true positive case with
`RETIRED_FOREIGN_WM_IME_SHOWING`. These comparisons concern these synthetic
fixtures, not arbitrary recorded receipts.

The 227 guard adds `ime_showing_detached_provider` to each direct observation
evidence row, including `false` rows. The identity representation of existing
false states is unchanged, while true states have a distinct identity. Direct
evidence bytes and key sets are **not** unchanged; strict external consumers
must account for the additional diagnostic field. This isolated suite does not
call `PublicRetiredForeignObservation.Read.recorded()` or replay archived
receipts. That compatibility requires a separate complete-production-JAR test.

## Integration and rollback boundaries

This branch is a source review candidate. Its parent 226 build/provenance pins
remain historical and cannot qualify the changed tree. The Android manifest is
still 226; no new public 227 APK build or device result is produced here.

Reverting the guard restores rejection of the detached-true shape. Do not infer
that an older reader can replay newly accepted true-state receipts. Preserve
existing journals and unresolved recovery markers; a passing observation or
test is not permission to clear them or replay an uncertain operation.

No phone recovery, ACK, shopping, flight query, note creation, all-app support,
main-screen coexistence, audio isolation or release gate is closed by this
suite. Integration still needs the repository's exact-head CI and independent
reviews. Device and business acceptance remain separate.
