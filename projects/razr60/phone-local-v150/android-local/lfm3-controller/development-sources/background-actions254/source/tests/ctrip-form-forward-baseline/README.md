# Ctrip complete FORM: forward event identity qualification

This test invokes the actual compiled `HeptaAccessibilityService` and `NativeAppSession` from a complete App jar. It does not substitute a production class or copy a production method into the test.

The fixture supplies a detached Service, an explicitly synthetic prior durable OPEN outcome, a real closed Session read-permit producer, and a complete hand-written native FORM. `Unsafe` is limited to detached Android/data carriers and the declared prior outcome; it does not replace method implementations. The only Android class supplied by the test is the explicit `SystemClock` port. No private phone capture, task record, image, profile wire or device instruction is included.

## Behavior covered

The actual full FORM producer, original Session permit checks and Service owner predicate run before the forward baseline can be created. The test compares the previous implementation with the candidate, then exercises:

- Preservation of prior 75→91 event and boundary counts. Only a later matching content event can gain the new classification.
- Known content types, unknown/focus/window events, foreign identity, unrelated displays, and the original untyped event path.
- Complete source, current task/controller/authorization/Session/permit, profile/window ownership, epoch, read ordinal, cancellation and original request/settle/transition clocks.
- A rejected old main candidate remaining rejected, followed by two separate new complete FORM reads and the original full comparison.
- Lack of accepted sample, AX pair, screenshot, publication, input or business authority from the independent baseline alone.
- The spent geometry-retry state remaining spent while the original current request can still earn its own fresh complete evidence.
- Delayed callbacks, a changed endpoint or epoch before binding, and request replacement.
- An epoch change during the final actual event-owner check.
- Two real Java threads competing for the actual Service monitor between the tentative owner check and final event commit. The fixture calibrates the rendezvous from the real owner predicate; `ThreadMXBean` confirms monitor contention, and both threads must finish without deadlock.

The original 15-second settle deadline, 20-second request deadline, subsequent complete A/B, seal and publication checks are not changed by this source patch. The test does not run an Android Service lifecycle, Handler queue, accessibility traversal, physical display, native model or business transaction. A passing host result is not a claim that a real Ctrip query succeeded.

## Run

Use JDK 17 or later and real complete App, Android API, host JSON, and fixed framework-header/runtime jars:

```sh
python3 run_host.py \
  --java-home /absolute/jdk \
  --app-jar /absolute/current/compiled-app.jar \
  --baseline-jar /absolute/previous/compiled-app.jar \
  --android-jar /absolute/android.jar \
  --json-jar /absolute/json.jar \
  --header-jar /absolute/compile-only-window-infos.jar \
  --runtime-jar /absolute/runtime.jar \
  --out /absolute/new-output-directory
```

Repeat `--runtime-jar` for each real runtime dependency. The output directory must be new. `RESULT.json` retains exact arguments, input hashes, baseline and candidate reports, and stdout/stderr. The runner rejects any overlap between test class names and production class names.
