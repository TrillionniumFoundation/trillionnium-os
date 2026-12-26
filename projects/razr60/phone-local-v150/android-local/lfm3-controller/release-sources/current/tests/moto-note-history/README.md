# Complete-JAR Moto history contracts

`MotoNoteHistoryHost.java` and `RUN_FULL_JAR.py` are byte-identical to the actual 632-r2 suite. It passed 46 cases and 893 checks against the complete production JAR: 884 checks in case rows, eight global CodeSource checks and one schema check.

The suite uses authored synthetic workflow and history records. It verifies strict v3 literal bodies, exact profile/NPU attribution including the owner compute field, original raw observations, target/owner joins, and rejection of incomplete or conflicting evidence. Historical rows do not grant current-task authority. It compiles no production overlay or stub and makes no Android, model or phone call.

```sh
python3 -I -B tests/moto-note-history/RUN_FULL_JAR.py --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build632/RESULT.json --out /absolute/path/fresh-moto632
```

See the source root's `FULL-JAR-QUALIFICATION632.json` for the exact original result and CASES hashes. This HOST suite is not saved-note business acceptance on a phone.

The frozen632 fixture adds parent_model_run_id from the same original model run, matching the preserved630 returned-child producer. Its46 test assertions remain. The separate16-case compatibility suite exercises the strict ordinary-AX omission route and forged return boundaries. See HARNESS-DERIVATION.json.
