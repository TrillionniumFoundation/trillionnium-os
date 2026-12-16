# Released create recovery

This production regression suite reproduces the actual Ctrip 150 task
`fc44227b15a4427882db79f5d28c402c`: create was received, the App recorded no
bootstrap reply, permission preparation remained NOT_STARTED, and the owned
broker completed close with RELEASED, no owned tasks, EOF and exit code 0.
The App had rejected its cleanup receipt and retained CLEANUP_UNKNOWN.

The failure was a missing historical-origin branch. The error
COMPLETED_PREPARATION_ORIGINAL_PHASE was not evidence that an old task's
completed recovery transaction had been reused.

The complete historical Request uses the actual eight task originals, current
lease marker and current control record. Tests supply explicit host-only current
installation/file metadata and process/display sampling ports. The recents parser
uses an independently exported complete device read. No test executes Android
effects, sends a socket request, changes an App file, or accepts a historical
terminal as fresh current absence.

The parser requires create/ACTIVE and close/RELEASED/NOT_STARTED, no recorded
leaf/root identity, no operation or cleanup failure, the exact old process
receipt, its complete terminal stream, every original owner/scope/task binding,
and a separate full current-absence proof. Current proof validation still checks
both physical display identities, firmware, complete process inventory,
including disabled displays, complete live and recent tasks, original hashes,
boot and deadlines. Old cleanup_unknown records remain byte-for-byte inputs.

The App bootstrap_dispatched flag is assigned only after a reply, so false alone
is never accepted as proof that a request was not sent. Shared production
ReleasedUndispatchedProfileOrigin.requireClosedResponse validates the strict
broker projection. No retained socket request is sent for this origin, and null
recorded task identities do not imply task-removal authority.

Run against a complete compiled production JAR, an explicit fixture directory,
JDK 17, Android 36 and org.json. The runner never shadows a production class:

```
python3 run_host.py --compiled-app /path/compiled-app.jar \
  --fixture /path/fixture-current --out /path/new-output \
  --java-home /path/jdk17 --android-jar /path/android.jar \
  --json-jar /path/json.jar
```

The fixture's MANIFEST.json records the raw original hashes. These are test
inputs only; no device record is rewritten to build or run the fixture.
