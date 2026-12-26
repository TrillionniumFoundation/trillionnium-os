# Rebuild inputs for the two native workers

The 592 production source inherits all 74 native members byte for byte from source parent 591. Compared with installed predecessor 589, 72 members are unchanged and the text and VLM workers are replaced. `libhepta_owned_force.so` is unchanged. The ordinary public APK builder verifies all 74 fixed external inputs; it does not compile them.

| Runtime member | Expected bytes | Expected SHA-256 |
| --- | ---: | --- |
| `lib/arm64-v8a/libhepta_local_runner.so` | 127616 | `4d120dd03f53efe204dd62abd49c4923c00763d4faaedb51eaefab6871fbeafe` |
| `lib/arm64-v8a/libhepta_local_vlm_runner.so` | 263720 | `4deffb94e79ea1c460965c29975d71195880c4fa77473cf4736d54a4c858f9ef` |

Both recipes use Android NDK r28c (`28.2.13676358`) and the original SDK/vendor ABI. No SDK or vendor library upgrade is part of this change. Native sources are covered by the public source manifest. Required runtime libraries must be supplied at the exact hashes in `EXTERNAL-INPUTS.json` and the native metadata.

## Text worker

Read `source/native/runtime-candidates/nonwarm-owned-cancel/REBUILD-RECIPE.json`. Its `source_files` are the exact 40 inputs now present in this public tree. `parameterized_recorded_commands` preserves the actual argument ordering and flags. Substitute only caller-supplied canonical `NDK_ROOT`, `SOURCE_ROOT` and `OUTPUT_ROOT` paths; `SOURCE_ROOT` is this public `source` directory.

Before the recorded compiler commands, run the existing `source/native/generate_adapter.py` module's `generate(SOURCE_ROOT, OUTPUT_ROOT/generated)` with the native directory on the Python import path. The generated `worker-appuid.c` must have SHA-256 `d2d853712a6181bd4c63668fcd803147fb62803d7696bd6b45f9cfef2a2e8d35`. Preserve its original generator and adapters; do not substitute hand-written generated code.

Populate `OUTPUT_ROOT/link-dependencies` with the exact existing SDK/vendor libraries. The link vector uses `libgeniex.so`, `libllama.so` and `libggml-base.so`, with the remaining recorded runtime dependencies available for resolution. Compile the exception boundary and text wrapper for API 31, then use the recorded link vector. Copy the linked ELF to the `payload` directory before the final recorded inspection step.

The original step labelled `strip` resolved to `llvm-objcopy` without a stripping option. That recorded vector is preserved. Invoking `llvm-strip` instead is a different build operation and must not be described as byte reproduction. The included `BUILD_ANDROID.py` is the historical qualification-input builder and still requires its original pinned input documents; the portable parameterized vectors are the public rebuild recipe.

Verify the output against the expected text-worker hash above. A different hash is a failed reproduction, even if the ELF links successfully.

## VLM worker

Use `source/native/runtime-candidates/vlm-terminal-exit/BUILD_ANDROID.py` with the complete public `source/native/vlm-worker/SOURCE.json` compile closure:

```sh
python3 -I -B source/native/runtime-candidates/vlm-terminal-exit/BUILD_ANDROID.py \
  --source /absolute/path/to/current/source/native/vlm-worker \
  --ndk /absolute/path/to/android-ndk-r28c \
  --libs /absolute/path/to/pinned-sdk-libraries \
  --out /absolute/path/to/new-vlm-output \
  --sysroot_override /absolute/path/to/matching-sysroot \
  --objdump /absolute/path/to/llvm-objdump
```

The builder checks source pins, the NDK/compiler family, the exact runtime library set, required symbols, DT_NEEDED closure, `$ORIGIN` runpath and the existing backend ABI. It compiles for API 30, preserves the terminal-exit change, and strips the result using the original operation. The receipt's local audit pathname is omitted in the public script; compilation and checking code is otherwise unchanged.

`REBUILD-RECIPE.json` retains the historical source list and original build hashes. Its historical `SOURCE.json` entry refers to the private audit-rich metadata; the public `SOURCE.json` contains the exact compile closure without local audit paths. Use the public source manifest and `NATIVE-REBUILD-SOURCES592.json` to validate that projected metadata. Do not demand unavailable private test fixtures or treat a historical audit hash as the public metadata hash.

Verify the output against the expected VLM-worker hash above. A successful native build is not Android model inference, SDK device validation or a new business test. The current public preparation records source closure and fixed ELF consumption; it does not claim these two native builds were re-executed.
