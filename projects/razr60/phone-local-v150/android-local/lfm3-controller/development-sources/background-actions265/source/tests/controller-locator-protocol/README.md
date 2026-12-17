# Controller locator through the broker protocol

The background controller serializer includes the actual control display's unique ID and name. Its canonical wire contract already permits up to 1,700 characters. The ordinary flat JSON scalar limit was 256 characters, so a valid background controller locator could be rejected before the broker constructed a Request. The resulting failure response had no correlated request ID, and the App correctly rejected it.

The production change applies the existing locator limit only to the value of the exact `controller_ui_locator` key. JSON keys and every other scalar retain the 256-character bound. The original key closure, prepare-only v4 contract, canonical locator decoder, target and scope authentication, deadlines, peer identity, actual task token and physical-screen guards remain in force. This change does not accept an uncorrelated response.

`run_host.py` compiles the two changed production classes against a complete baseline app JAR and creates a complete candidate JAR with only those classes replaced. The same real serializer/parser fixture must fail on the old JAR with FIELD_SIZE and pass on the candidate. Negative cases exercise ordinary scalar and key bounds, the locator limit, operation/version/field closure, malformed encoding, duplicate keys, caller and scope binding, deadlines, actual task token, and physical display exclusion.

The default fixture is synthetic and requires no private evidence. `--actual-fixture` can add a locally retained fixture reconstructed from a captured task and controller identity. Such a fixture must explicitly distinguish known identity values from an uncaptured request ID or Start timestamp. A passing host regression does not prove that a native business App completed a task; the installed App still needs its own ordinary UI regression.

Usage:

```sh
python3 tests/controller-locator-protocol/run_host.py \
  --baseline-app /path/to/baseline-compiled-app.jar \
  --java-home /path/to/jdk \
  --android-jar /path/to/android.jar \
  --json-jar /path/to/json.jar \
  --out /path/to/new-result-directory
```
