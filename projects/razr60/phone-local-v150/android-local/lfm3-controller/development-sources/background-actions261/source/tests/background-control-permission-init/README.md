# Background controller permission initialization

The personal `MainActivity` keeps its existing v1 locator. The separate
`BackgroundControlActivity` can now supply a distinct locator bound to its
current virtual display. The broker verifies the actual authenticated peer,
TaskInfo UID/component/root/token, standard launch mode, independent affinity,
intent flags and live display ID/type/flags/name/unique ID before permission
initialization, and repeats those reads around the complete physical audit.
An integer display ID or serialized locator alone grants no operation.

The test executes production task-reading and physical-audit code with Android
IO fixtures. It checks the complete chain, recycled displays, replaced Binder
tokens, foreign components/users/UIDs, aliases, modes, flags, missing hierarchy,
physical-screen escape and preservation of main-screen observations. It also
runs the existing full physical audit and finishing-recents regression suites.
It does not claim Android device execution, task completion or model quality.

```sh
python3 run_host.py --compiled-app /path/to/compiled-app.jar \
  --java-home /path/to/jdk17 --android-jar /path/to/android.jar \
  --json-jar /path/to/json.jar --out /path/to/new-results-directory
```
