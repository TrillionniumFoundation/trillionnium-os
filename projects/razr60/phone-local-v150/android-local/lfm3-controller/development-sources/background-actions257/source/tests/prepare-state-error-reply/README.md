# prepare_state failure reply and strict retained recovery

This change preserves an authenticated, no-effect public-profile prepare_state
failure response while an already-running policy monitor retires the session.
The error-reply gate binds the exact parsed request and peer objects. Its bound
is the intersection of the original request deadline, failure start plus the
existing 1500 ms cleanup budget, and the actual cleanup watchdog deadline. It
adds no grace period, effect, second request, or first-failure replacement.

The recovery reader recognizes two separate, closed historical origins:

* Actual original 153 task 941ab3b905144b15b6752b0fec34ae4b: the successful
  APP_READY prepare reply, original EOF, permission-only retained leaf, complete
  permission-to-target pair, exact physical-fence failure and late monitor
  retirement remain immutable. The public missing-reply fields remain
  failure_reply_received=false and failed_reply_sha256=null.
* A future complete failed prepare_state reply: this path binds the actual
  failed response to its original terminal diagnostics and request identity.
  It does not reconstruct or require an earlier successful prepare response:
  the actual client replaces lastResponse before throwing. The host contract
  uses the actual production response(false) serializer, then the complete
  recovery Request consumer with that real persistence shape.

Both origins leave all existing manifest, owner, original installation,
journal, history, current-controller, full current absence and custody checks
in force. Serialized history never authorizes removal, input, model resumption
or a successful business result. Historical producer APK identity is not
incorrectly required to equal the new recovery installation.

## Evidence and boundaries

qualification-r2/RESULT.json records full compilation of all 300 production
Java sources and the narrow contracts. Candidate recovery: 45 cases / 80
assertions; formal 153 baseline: 2 / 16, reproducing the original missing-reply
and complete-reply refusals; request/peer/deadline/concurrency gate: 26 / 32.
The production response fixture invokes the original private serializer and
actual pure evidence methods with explicitly synthetic copied state. Its one
Platform port only returns copied mismatch diagnostics; every other Platform
call throws. This is not Android IPC, a phone response, or live absence proof.

The historical 941 fixture consists of exact saved original bytes. Host
manifest inode, recovery clock and current-controller metadata are explicit
synthetic unit inputs. The actual captured post-TERM dormant Recent remains a
negative case: process/display death alone is not full absence.

## Run against a final integrated jar

No production source or phone is modified by this runner:

    /usr/bin/python3 -B /home/qq/hepta-razr-20261207-6a4173/ctrip153-error-reply-fix-r1/source/tests/prepare-state-error-reply/run_final_jar.py \
      --app-jar /home/qq/hepta-razr-20261207-6a4173/integration154/build154-r1/compiled-app.jar \
      --out /home/qq/hepta-razr-20261207-6a4173/integration154/error-reply-final-jar-r1

Optional --fixture, --baseline, --recent, --jdk, --android, --donor and
--json-jar arguments can point to an equivalent preserved environment.
The runner compiles these tests against the exact supplied jar, executes the
production serializer, baseline, full candidate Request and deadline gate,
and hashes the supplied jar and all original fixture bytes before and after.
