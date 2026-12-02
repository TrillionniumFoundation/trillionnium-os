# Hepta MobiInfer 0.4.7 private process protocol, candidate v1

This is an isolated candidate after frozen Hepta 70. It is not a claim of Android model execution or qualification. The fixed original bundle is revision `f125f5a71552e70ccc2d5b0061f77f311bee70c5`, original 45-member SHA256SUMS digest `83ccf0b0234649a692371f8d54155350e2b27b13bd8d4bbfa4d98ddb917de454`. Text inference pins exactly 43 members (17,769,032,040 bytes): the resident GGUF, 40 tiled expert layers, manifest and conversion JSON. The draft and vision files are not opened. The complete original manifest remains archived unchanged in `model-pins/`.

## Launch and ownership

Executable: installed APK `nativeLibraryDir/libhepta_mobi047_runner.so`.

The exact 11-element argv is:

```
[worker, --hepta-mobi047-task-v1, filesRoot, generation32, task32,
 parentPid, appUid, displayId, displayLeaseSha64, 8192, taskTimeoutMs]
```

UID must equal the actual ordinary Android App UID and parent must be the live main `org.trillionnium.hepta.local` process, with the original parent start tick and boot ID inherited through the existing six owned-generation environment markers. The exact unchanged VLM `generation-bridge.c` / `owned-generation.inc` supplies parent-death, held-FD identity and generation-absence cleanup. The same executable supports the unchanged `--hepta-owned-generation-cleanup-v1` helper entry.

Task timeout is 1..900000 ms and is not permission to extend the controller's original deadline. Display must be greater than 1: display 0 is the main physical display and 1 is the razr cover. Both are refused. The lease digest is an echo of App-owned evidence, not a native tool capability. Java rechecks live ownership before accepting each model result.

Fixed model directory: `filesRoot/mobi047-model`. Fixed session directory: `filesRoot/runs/generation32`. Requests: `session/requests/requestId32`. Direct directories are 0700, private files 0600, same UID, single link, no symlink. Runtime files come from the installed executable's actual APK native directory and are fully hashed against the generated runtime header. Held model/runtime FDs remain open and metadata is rechecked before committing any result. Model weights are fully hashed once per owned session, including cancellation checks during hashing.

The generation's `worker-generation.identity` is published before model loading. Java holds one `TaskExternalLease` request/child reservation for the whole process, then performs the original direct-exit and `OwnedGenerationScope.finish` proof before retiring/releasing it. A DONE response alone never releases a child or generation.

## Control channel

stdin and original stdout must be App-created anonymous pipes. Native duplicates original stdout for control, then redirects library stdout to stderr. Every control message is a UTF-8 JSON line at most 4096 bytes, with schema `hepta.mobi047.control.v1`. Duplicate, nested, missing or additional fields are refused. A foreign, concurrent, malformed or replayed command terminates the session; it is never retried.

RUN keys, all required:

```
schema, op="run", task_id, worker_generation,
request_id, request_sequence, observation_sha256, grammar_sha256,
display_id, display_lease_sha256, prompt_sha256, system_sha256,
max_tokens, timeout_ms
```

Identity is lowercase hexadecimal (task/generation/request 32, digests 64). Sequence is exactly prior+1, starting at 1, maximum 64, with no request ID reuse. A RUN is admitted only after READY and with no active request. `max_tokens` is 1..2048; `timeout_ms` is 1..600000 ms and is bounded again by the App's remaining original deadline. Inputs in that request directory are exactly `prompt.txt`, `system.txt`, `grammar.gbnf`; their hashes must match the original message. Limits are 256 KiB, 128 KiB and 64 KiB. Full formatting/tokenization must fit context 8192 with generation budget and 256 reserve tokens; truncation is forbidden. Trained top-8 is retained. Cache bank256 / ubatch256 / decode window8, no prefetch, vision, draft or CPU fallback.

CANCEL/CLOSE keys are exactly `schema, op, task_id, worker_generation`. CLOSE during an active request is cancellation. EOF is cancellation. SIGTERM/SIGINT requests owned cancellation. Runtime cancellation stops and joins its server/I/O threads; Java must still observe process exit and generation absence. Protocol failure cannot cause automatic resume or replay.

READY fields are common schema/task/generation plus:

```
op="ready", pid, app_uid, display_id, display_lease_sha256,
context_tokens=8192, source_commit="61b9a2c37a702eec985703434e7e4a440a413b41",
model_manifest_sha256, runtime_manifest_sha256,
trained_top_k=8, bank=256, ubatch=256, cache_slots=8,
minimum_available_bytes=1610612736, scope_entered=true
```

Runtime manifest digest is emitted by the actual Android build, not a placeholder. It binds the exact renamed Mobi dependencies; the worker SHA is pinned separately by Java.

## Committed request

Before DONE the worker durably creates `raw.txt`, `formatted-prompt.txt`, `input-ids.json` (JSON integer array plus newline), and `receipt.json`. It will not replace existing output paths. `receipt.json` contains all RUN fields except `op`, with schema replaced by `hepta.mobi047.request.v1`, plus exactly these additional fields:

```
source_commit, model_manifest_sha256, runtime_manifest_sha256,
app_uid, worker_pid, context_tokens,
formatted_prompt_sha256, input_ids_sha256, total_prompt_tokens,
prompt_tokens_evaluated, generated_tokens, raw_sha256,
ttft_ms, prompt_ms, decode_ms,
inference_complete=true, request_committed=true,
native_action_authorized=false, all_input_fds_unchanged=true,
model_fds_unchanged=true, runtime_fds_unchanged=true,
prompt_truncated=false, prompt_cache_reused=false
```

DONE is common schema/task/generation plus:

```
op="done", request_id, request_sequence, status="completed",
receipt_sha256, raw_sha256, prompt_tokens, generated_tokens
```

Java must validate original input and binding fields, exact model/runtime identity, raw bytes, formatted prompt/input-ID hashes, complete input-ID count, full budget and outcome flags. With cache disabled, prompt_tokens_evaluated must equal total_prompt_tokens; the native core independently enforces that exact equality from the actual upstream server timings. It forwards only that owned raw model response into the existing strict Hepta decision parser and original tool executor. No native code dispatches tools.

## Terminal receipt and memory

`session/mobi047-terminal.json` keys are exactly:

```
schema="hepta.mobi047.task-terminal.v1", task_id, worker_generation,
status, error, app_uid, worker_pid, display_id, display_lease_sha256,
source_commit, model_manifest_sha256, runtime_manifest_sha256,
last_request_sequence, request_in_flight=false, external_model_used=false,
requests_completed,
runtime_joined=true, exit_code,
minimum_system_available_bytes, maximum_child_pss_bytes,
child_pss_readable, memory_samples, dsp_attributed_bytes_measured=false,
memory_threshold_is_not_peak_memory_proof=true,
automatic_retry=false, automatic_resume=false, native_action_authorized=false
```

A successful close is status `closed`, exit0. Explicit/EOF/signal cancellation is `cancelled`, exit143. Failures have status `failed` and nonzero exit; missing or undelivered terminal evidence must not be relabeled successful. Certain startup refusals occur before a terminal receipt can be published and exit65, with stderr evidence. The App must still perform generation cleanup if identity creation occurred.

The stdout terminal message is exactly common schema/task/generation plus `op="terminal", status, error, receipt_sha256`. Final inference/I/O thread destruction occurs before that receipt. Direct child exit and this receipt do not substitute for owned-generation cleanup.

Admission requires at least 5 GiB actual kernel MemAvailable. During the session kernel MemAvailable and readable child PSS are sampled every 500 ms into private `memory.ndjson`; going below 1.5 GiB reserve fails/cancels the task. The journal records monotonic_ns, mem_available_bytes, mem_total_bytes, child_pid, child_pss_readable, child_pss_bytes and dsp_attributed_bytes_measured=false. The App adds parent memory evidence and root collects attributable DSP/system evidence when accessible. Neither child PSS nor this threshold is represented as total NPU memory or an OS-enforced allocator limit.

## Host checks

`test-worker-protocol.cpp` currently covers 62 positive/negative strict IPC cases, including duplicate keys, replay, foreign ownership, physical displays, integer overflow, bounds and cancellation identity. `test-controller-contract.cpp` additionally checks full 5000-token prompt admission at8192 and rejection at2048. These are host guards. Real AppUID model/cancel/repeat/exit and full controller tool-chain tests remain separate device gates.
