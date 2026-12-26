# 637 public source and original complete build

The public source is the exact 857-file / 568-Java input of the original complete 637 build. That build produced the full 2539-class JAR; all eight original compiler, D8, resource, packaging and verification steps returned zero. The unsigned and signed APKs contain the same 101 payload members. All 96 runtime members, including 74 native libraries, are pinned. This publication projects those already completed results; it does not claim a second public rebuild, a new regression run or a business pass.

Use `python3 -I -B build/verify_public_source.py --root .` to verify the full published source. To build it, provide the exact tools, eight compiler dependencies and 96 runtime members in `EXTERNAL-INPUTS.json`, then run:

```sh
python3 -I -B build/build_successor.py --config PATH_TO_PINNED_CONFIG --runtime-root PATH_TO_PINNED_RUNTIME --out NEW_OUTPUT_DIRECTORY
```

The public recipe and verifier are retained byte for byte, including the earlier 627 compatibility branch. Its `parent629` files are the fixed public recipe reference, not the immediate production source parent. The actual production source parent is frozen 636; the actual installed predecessor was 633. `PUBLIC-RECIPE-COMPARISON637.json` records that the complete javac/JAR and D8/resource/identity/APK algorithms, compiler/tool pins, runtime members and package identity match the original 637 build. The original private build added lineage and tool relocation checks; those private evidence paths are not distributed.

`EXTERNAL-INPUTS.json` is the input to a future recipe invocation, so its unsigned/not-installed/pending-output fields remain recipe input fields. They do not describe the later real installation. Compare a new result against `ACTUAL-BUILD-OUTPUT-PINS637.json` and `EXPECTED-APPLICATION-CLASSES.json`; the original JAR is 7,579,522 bytes, SHA-256 `d6ebc59e153c273da2d7f6272f6ea7aed6fb474bc190dbb9a0f59d768e1cc74a`.

No private fixture, model weight, device record, signing credential or binary runtime is included here. Compilation does not require a model or Phone access. Installation, controller publication and each business result have separate records. Existing version histories, guides and portable tests remain in the repository.
