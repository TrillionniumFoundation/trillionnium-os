# Home readiness regression

The homepage and the Start button now use one captured `TaskStartReadiness`
result. This only explains the existing UI admission conditions; it does not
grant tool, task, permission, process cleanup or diagnostic recovery authority.

The host runner executes the actual gate class from a complete compiled
production application JAR. It tests all 4,096 combinations of the old Start
conditions (including foreground/automatic combinations and four diagnostic
blockers), checks that old successful task text cannot replace current
readiness, and exercises transitions from empty to valid targets and the
separation between recovery-button availability and confirmed cleanup.
No application class is replaced by a test double.

Run after compiling the full application with the existing builder's javac
classpath, stopping before D8 or APK assembly:

```sh
python3 tests/home-readiness/run_host.py \
  --compiled-app /absolute/path/compiled-app.jar \
  --java-home /absolute/path/jdk \
  --out /absolute/path/fresh-output
```

Host success does not verify Android layout or scrolling. The homepage
navigation button only expands or scrolls to existing controls; it never
clicks a recovery button, opens a permission page, or starts phone work.
The default background preference and task/diagnostic cleanup protocols
remain unchanged.
