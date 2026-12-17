# Xiaomi HOME image carousel comparison

This suite executes the actual `NativeActionSnapshotCheck` and `NativeXiaomiSearchInputObservation` classes from complete application jars. The two Java test sources are the frozen r3 sources. No production class or Android framework class is substituted.

The recorded input is deliberately **not included**. Supply the retained complete failed native census and its matching task result as external files, with their expected SHA-256 digests. The test requires the specific 77-node HOME layout with its four one-child image cards and three changed search-hint nodes. A missing or different fixture is a failed or unavailable qualification, never a passing test. Do not embed real node dumps in this directory or relabel them as synthetic.

```text
python3 run_host.py \
  --java-home /absolute/jdk17 \
  --app-jar /absolute/complete-candidate-app.jar \
  --baseline-jar /absolute/complete-before-fix-app.jar \
  --android-jar /absolute/api36/android.jar \
  --json-jar /absolute/json.jar \
  --header-jar /absolute/compile-only-window-infos.jar \
  --runtime-jar /absolute/runtime-dependency.jar \
  --census-json /private/external/failed-native-census.json \
  --census-sha256 EXPECTED_64_HEX_DIGEST \
  --task-result-json /private/external/result.json \
  --task-result-sha256 EXPECTED_64_HEX_DIGEST \
  --out /absolute/new-output-directory
```

Repeat `--runtime-jar` for every required runtime dependency. Use the same declared Android36, window header and five OCR Java dependencies as the full application build. The output directory must be new. Python 3.9 or newer and JDK17 are required. The runner records full argv, input hashes, stdout, stderr and per-stage exit codes.

The candidate executes 59 cases and 219 assertions. The baseline reproduces the historical HOME refusal while retaining self-pair and hint-only acceptance. Positive coverage includes the complete actual eleven-node variation and explicit hint-only and image-row-only combinations. Negative mutations cover card and image capabilities, text and price meaning, input metadata, descriptions, reference hashes, row topology, vertical and enclosing geometry, query entry, search icon, navigation, full census, identity, profile, ordering and original time limits. The recursive fixture copy must preserve every key, including null, and both copied complete snapshot digests must match their originals.

The observation ID and `Intent` in the test are explicitly synthetic comparator fixtures. The original retained node values are real and remain unchanged. The suite checks that HOME history grants no input authority and that the existing `SEARCH` action comparison produces identical output before and after this patch. It does **not** change or qualify an expanded `SEARCH_ICON` fresh-action policy, dispatch any input, execute Android service lifecycle or prove live shopping completion. A new model action still requires the original fresh-node, window, ownership and one-effect checks.

Only these two Java sources, this runner and this README belong in the public source bundle. Keep private input files and generated test reports outside the public repository.
