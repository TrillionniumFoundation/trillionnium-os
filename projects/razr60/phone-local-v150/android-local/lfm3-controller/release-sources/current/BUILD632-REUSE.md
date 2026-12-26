# Complete public632 build

The frozen 857-source / 568-Java tree was already compiled by the included build_successor.py into the full 2538-class JAR. All eight original javac/D8/resource/package/check steps returned zero. This publication reuses that completed event and does not label a source projection as a new rebuild. PUBLIC-BUILD-RESULT632.json preserves original build-time fields. PUBLIC-BUILD-REUSE632.json separately records full JAR/payload verification.

Run the included source verifier against this root. To reproduce, provide the exact compiler dependencies/tools and 96 runtime members described by EXTERNAL-INPUTS.json, and use python3 -I -B build/build_successor.py --config PATH_TO_PINNED_CONFIG --runtime-root PATH_TO_PINNED_RUNTIME --out NEW_OUTPUT_DIRECTORY. The parent629 metadata are fixed build inputs. No model, private fixture, signing credential or Phone access is required for compilation.

The original prebuild EXTERNAL-INPUTS flags remain historical. Actual installation and owner/peer business results are recorded separately. Existing portable tests and previous version documents in the repository must be preserved. No new business suite replay is claimed here.
