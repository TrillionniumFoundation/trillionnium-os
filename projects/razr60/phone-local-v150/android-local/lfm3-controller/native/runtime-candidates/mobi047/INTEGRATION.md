# MobiInfer 0.4.7 App UID candidate

This candidate adds a separately installed native executable to Hepta 0.71.
The default remains LFM3-1.7B with GenieX 0.12.0. Selecting the explicit
`minicpm47-35b-a3b-mobi047` background profile uses the new Mobi adapter and
requires the complete, private model bundle. There is no external model endpoint
and the application still has no INTERNET permission.

## Actual build identity

The runtime is pinned to MobiInfer tag `v0.4.7`, source commit
`61b9a2c37a702eec985703434e7e4a440a413b41`. The actual compiler receipt is
`provenance/ANDROID-BUILD-R3.json`: 161 llama translation units, eight controller
translation units, 184 successful compile/link/ELF commands, and 260 consumed
source/header inputs. It includes the actual C generation bridge dependencies.

`native/local-mobi047-runtime-pins.json` is the current packaging authority.
The older `pins.json` preserves the initial source/patch proposal used by the
compiler; its initial build/asset-location booleans are historical and are not
used as current runtime qualification.

The installed `libhepta_mobi047_runner.so` runs from Android's nativeLibraryDir.
Its ten dependencies have independent `libm047*`, `libm04o`, `libm04t`, and
`libm47` names. The original GenieX/MNN/VLM libraries retain their own bytes.
All consumers within the Mobi child use the same Mobi release ABI. The DSP
member is specifically Hexagon v79. This does not establish that Android has
loaded it successfully; actual process maps and NPU execution require the phone.

The reviewed TLS scratch fix is compiled into the rebuilt `libm047a.so`.
Its buffer owner frees the allocation on thread exit, preserves the original
allocation if growth fails, and rejects size overflow. The Linux host test
observes 272 allocations, 272 frees and 136 thread exits.

## Model and memory

The text adapter requires exactly 43 files under `files/mobi047-model`, totaling
17,769,032,040 bytes. They are the resident GGUF plus all expert layers and both
expert metadata files from the original 45-member manifest at revision
`f125f5a71552e70ccc2d5b0061f77f311bee70c5`. The original complete inventory and
SHA256SUMS remain in `model-pins/`. Draft and vision members are not loaded.

The model directories must be owned by the App UID with mode 0700; every model
file must be a direct, single-link regular file owned by that UID with mode
0600. Existing shell-owned files under `/data/local/tmp` are not sufficient.
The native process hashes all 43 model files and holds their descriptors for
the task. Its model files cannot be supplied by model-generated text.

The first conservative profile uses context 8192, the trained top eight experts,
bank 256, decode window eight, batch 256, ubatch 256 and four CPU threads.
It requires at least 5 GiB system MemAvailable before launch and samples the
1.5 GiB runtime reserve every 500 ms. These checks are not OS allocation caps,
proof of peak RAM, or complete DSP allocation attribution. The App records
parent/child PSS and available mapping evidence separately.

## Controller and cleanup

`IPC-V1.md` defines the strict private pipe protocol. One actual child process
is reserved for one controller task; requests are sequential and never replayed.
Each request binds the original task, App UID, worker generation, virtual
display lease, original observation, prompt, system instruction and grammar.
Both physical displays 0 and 1 are refused. The native process returns text;
Hepta's original decision parser and tool executor retain dispatch authority.

Cancellation, EOF, original request deadlines and original task deadlines do not
create an automatic retry or resume. The existing owned-generation cleanup
helper must prove that the original generation is absent before the shared
model slot is released. A native successful reply alone is insufficient.

The actual App aggregate is `runs/<worker-generation>/mobi047-task-terminal.json`;
request records are under `requests/<request-id>/`. These use independent
`hepta.mobi047.*` schemas. Legacy GenieX warm receipts must not be used to qualify
them. Full 5k-prompt, App UID/NPU, cancellation, multi-request, tool-result and
background-display qualification remain phone tests until original evidence
from this APK and model package establishes them.
