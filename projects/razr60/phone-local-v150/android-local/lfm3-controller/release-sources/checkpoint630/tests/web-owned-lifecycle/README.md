# Web ownership and cleanup HOST checks

These are the unchanged authored Java harnesses used with the complete release 605 JAR. They cover retained task ownership and strict window evidence (35 cases / 118 checks), cleanup failure and retained-display custody (26 / 115), and the actual Selection-to-journal wire format (10 / 11).

The test IDs, UUIDs, dumpsys-shaped strings, and task lists are synthetic fixtures. No original Phone log, actual session identity, website content, note text, credential, or model prompt is included. The lifecycle and decoder methods are loaded from the complete compiled application. Only these three harnesses are compiled; no production class is overlaid.

After following ../../BUILD.md:

```sh
python3 -I -B tests/web-owned-lifecycle/run.py --jar /absolute/public-build/compiled-app.jar --config /absolute/config.json --out /absolute/new-web-host-check
```

Use the same pinned Java tools and eight compiler dependencies as the public build configuration. The output directory must be new and outside this source directory. The runner checks the complete JAR hash and each loaded production class location, and records original counts without adding cases.

These checks demonstrate the stated HOST callbacks, failure handling, and serialization contracts. Android remove mode, migration to physical displays, live website results, and actual Phone cleanup require their own device evidence. No model or Phone command runs here.
