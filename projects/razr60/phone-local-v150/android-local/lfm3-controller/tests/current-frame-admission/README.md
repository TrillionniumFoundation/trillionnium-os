# Visual frame admission host checks

Run from the application root:

```sh
python3 tests/current-frame-admission/run_host.py
```

To retain a JSON result in a new file:

```sh
python3 tests/current-frame-admission/run_host.py --output /tmp/hepta-current-frame-result.json
```

`--source` may select another application root containing `src/`. The runner compiles that root's complete production `src/org/trillionnium/hepta/local/LocalInference.java`; it does not copy a reference implementation into the test. The declaration-only `LocalRuntimeConfig` and `DecisionGrammar` headers are confined to this test directory and are never instantiated or invoked. The Java runtime supplies the real SHA-256 and UTF-8 implementations.

The 29 cases exercise both `CurrentFrame` constructors, the matching text-observation invariants, physical display 0/1 refusal, synthetic virtual display IDs 2/42, original instruction hash binding, malformed UTF-8, byte bounds, literal Unicode/whitespace preservation, defensive copies, and live ownership callbacks. All task IDs, instruction text, filenames, package names, frame dimensions and display IDs are synthetic. No image is opened and no Android service, model, app or phone is contacted.

The existing `VlmInferenceAdapter.validateFrame` already checks the instruction digest, UTF-8 and task/grammar ownership later in admission. These checks verify that invalid frames are rejected at construction as well; they do not imply that the old adapter accepted an invalid instruction or that a physical-screen action occurred. The live `requireCurrent()` callback remains necessary.

The runner selects `javac` when available and otherwise invokes the JDK compiler module through `java com.sun.tools.javac.Main`. It compiles into a temporary directory that is removed on exit. Python 3 and a Java compiler/runtime supporting Java 8 source syntax are required. Source/bytecode target 8 is used so environments without the release-symbol archive can run the checks. This is a host test of the production data boundary, not a full Android SDK build, full application regression, model benchmark or phone acceptance test.

The JSON result records input SHA-256 values, compiler output, every case and the final result. It also verifies that the source inputs did not change during the run. A nonzero compiler/test exit, missing or duplicate case, changed input, or incomplete summary fails the runner. Existing report files are never overwritten.
