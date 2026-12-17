# Explicit Ctrip Qwen3.5 4B NPU preference

This runner compiles the original Java contract against complete production application bytecode and executes it against a supplied prior baseline and candidate. Synthetic profile/install identities are used; no recorded phone preference, private prompt, or Android UI is included.

Run `python3 run_host.py --compiled-app CANDIDATE_JAR --baseline-app ORIGINAL_145_JAR --java-home JDK17 --android-jar API36_JAR --json-jar JSON_JAR --out NEW_DIRECTORY`.

The baseline must execute 12 checks and reject the missing combination; the candidate must execute 37 checks. Serialized existing preferences and visible labels must remain exactly equal. The test calls the actual Entry, decode/encode and runtime methods, preserves selected installation identity, and rejects other Ctrip model/compute combinations. It does not save a preference or test the live Android chooser.
