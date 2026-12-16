# Native census refusal diagnostics

This host suite calls the actual compiled HeptaAccessibilityService census and completeness methods and the actual ObservationDiagnostics tracker. It checks that the original complete census still succeeds, incomplete graphs still produce the original refusal, and rejection metadata cannot become a complete census pair, a prompt, action authority or a publication.

The diagnostic tests also execute the real begin/collect/finish catch blocks in bounded cases that fail before framework I/O: missing authorization, the existing raw-node cap, and incomplete finalization. Other fixed codes are tested as explicit synthetic exception messages. None of these synthetic cases identifies the reason for a historical phone failure whose original record omitted these flags.

Android object carriers are constructed without running a Service or Binder lifecycle. The only replacement framework class is a declared deterministic android.os.SystemClock host port; no production class is replaced. The tests perform no ADB operation, model inference, window read or phone operation.

The runner requires a fully compiled current production jar and the real Android/API, JSON, header and Java runtime dependencies. Pass each original runtime jar with --runtime-jar. A baseline jar is optional; when supplied, the same original 22-case census gate matrix runs against both complete jars and their results, including the successful census digest, must match exactly.

~~~sh
python3 tests/native-census-refusal/run_host.py \
  --java-home /path/to/jdk17 \
  --app-jar /path/to/current/compiled-app.jar \
  --baseline-jar /path/to/baseline/compiled-app.jar \
  --android-jar /path/to/android.jar \
  --json-jar /path/to/json.jar \
  --header-jar /path/to/compile-only-window-infos.jar \
  --runtime-jar /path/to/required-runtime.jar \
  --out /path/to/new-output-directory
~~~

Reports record source and jar hashes and the exact commands actually run. An all_pass result covers this declared host suite, not Android lifecycle execution or all application tasks. Real phone qualification remains separate. The production patch adds no retry and changes no observation deadline, completion rule, permission rule, sampling gate or input boundary.
