# Sico-GUI 4B: pinned profile candidate

This directory qualifies the new profile's exact import, configuration, target-selection and text-template contracts. It is a source candidate based on frozen 166, e5ae98f249373b45b3b4cc28358dc52e50bf72e0. It does not establish Sico inference, Android compatibility, backend performance or an App task result.

## Frozen artifacts

Repository: https://huggingface.co/bartowski/Sico-GUI-4B-GGUF
Revision: 6624cc9393e036c7d9eec0fefb7b960ef28f6ba7.

| Artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| Sico-GUI-4B-Q4_0.gguf | 2634336864 | 5038943f1ac81f928b3a99428bff791c9549200ff920a20d4bd98b93cb67cdc4 |
| mmproj-Sico-GUI-4B-f16.gguf | 672423552 | 94a13556cfb9079d96a6e04787e587a18829cbb6b04f42e4831999e72b9777e3 |

Host files: /home/qq/hepta-razr-20261209-96bb/sico-gui-weights-166. Combined length: 3306760416 bytes. Full-file hashes and complete GGUF metadata/tensor tables were checked, not only HTTP headers or a prefix.

Primary upstream: https://huggingface.co/microsoft/Sico-GUI-4B at revision 957a5a826427f933853282d9ae7a0bfe83120ada. Sico metadata declares MIT; its Qwen3.5-4B base is separately distributed under Apache-2.0. The original coordinate/tool-call protocol and published benchmark are not Hepta's strict node-action protocol or a measurement on this phone.

The language file is GGUF v3, architecture qwen35, tokenizer gpt2 with qwen35 pre-tokenizer, 32 blocks (24 recurrent and 8 full-attention), embedding dimension 2560. Its 378 tensors contain 177 F32, 180 Q4_0, 4 Q4_1, 12 Q8_0 and 5 Q6_K tensors. The Q4_0 filename does not imply uniform tensor quantization or prove per-operation NPU support.

The projector is GGUF v3, clip/qwen3vl_merger, projection dimension 2560, 24 vision blocks, patch 16, spatial merge 2 and no deep-stack layers. It contains 198 F32 and 100 F16 tensors. Matching dimensions and a compiled mtmd path do not prove successful paired vision inference.

The complete 7756-byte embedded chat template SHA-256 is a4aee8afcf2e0711942cf848899be66016f8d14a889ff9ede07bca099c28f715.

## Explicit configuration and UI

Profile ID: sico-gui-4b-q4_0. Private model directory: Context.getFilesDir()/sico-gui-model. The two basenames above are final and pinned by the import catalog, model profile, Java result contract and native worker profile row.

The existing **选择本地模型** dialog gains two explicit experimental choices: Sico observation mode, and Sico image tools for the existing Ctrip read-only query and Xiaomi lookup/order-preview scopes. Saving a configuration verifies idle ownership, model files and available memory; it does not run inference. The default remains LFM3. The 6 GiB available-memory threshold is an admission setting, not a measured Sico peak-memory result.

Serialization uses hepta.local-runtime.v3, model_profile=sico-gui-4b-q4_0, compute=npu, context_tokens=8192, threads=4 and explicit visual_mode=observe or tools. Implicit mode, GPU-only selection and other contexts/thread counts are refused. Generated examples are in the external host-profile-r1/{observe,tools}-runtime-config.json files.

The existing transaction persists files/model/runtime-config.json and journals under files/runtime-settings. Idle reservation, recovery, exact rollback and runtime-generation checks remain in force.

The **自动目标与模型（最多 6 个应用实例，每个选一项）** dialog adds the tools profile for the existing Ctrip target and specifically qualified Xiaomi installed instance. It saves SharedPreferences background-auto-targets-v1, key settings, schema hepta.background-auto-targets.v1. Entry and snapshot digests bind the preferred model to the actual installed instance. Saving a preference is distinct from applying a runtime; the existing automatic Start owns its later model-setting transaction and resulting-generation check.

The controller's precise target admission explicitly includes Sico. The singleton package, user/serial, APK identity, literal owner and native-goal checks remain. Xiaomi retains installed user 10/serial 10 and its exact qualified APK constraint. Observation mode cannot match an automatic tools preference.

Sico is not added to Notes or the generic named-App fallback. The existing fixed Ctrip and AX3000T preview goals are not a general shopping or arbitrary-App agent. Preview does not submit an order or payment.

## Files and authority

The runtime requires the App's canonical private directory and regular single-link files owned by its UID, mode 0600, with exact size/content pins; directory mode is 0700. Import uses the closed asset catalog. Arbitrary destinations and unknown assets remain refused. VlmInferenceAdapter does not require an additional authoritative importer receipt. Pre-staged files must still pass real runtime file checks and native held-file hashes. No importer receipt is synthesized here.

The adapter refuses the ordinary generate(..., File image, ...) path. Agent inference uses the controller's live CurrentFrame, same request grammar, task slot and currentness checks through generateObserved. A historical PNG alone is not an authorized current observation. Any cached-image experiment must be a separate read-only diagnostic and must not gain tool authority by relabeling history as current.

APK/no-INTERNET checking, no external-model route, strict tool JSON, node IDs, task/lease/owner/currentness checks, input limits, no fallback policy and cleanup requirements are unchanged. Raw Sico coordinate/XML tool-call output remains rejected. No coordinate-to-input adapter is introduced.

## Exact template boundary

The pinned template trims message boundaries. Actual archived Ctrip 166 system input equals the compiled VisualPromptProjection.SYSTEM: 5214 UTF-8 bytes, SHA-256 ae2808bed142ba0769775415acd791abdef23a146926a4ce13a5c787dc591915, ending in one generated LF.

Only for Sico, the controller requires that source constant and a single terminal LF preceded by a non-whitespace character, then omits that generated LF before request serialization, hashing and sealing. The new system is 5213 bytes, SHA-256 3739ff52e9a9d8d3d1e158f0b40e06032468b6a4244ae53a20a94fa45719f568.

The actual 10200-byte prompt stays unchanged: SHA-256 1e64a1e7378e1231081d74da377e6e4678b839dddcc01e3f499f7e274be02288. It includes complete OWNER, tool and observation data. Other model systems and already sealed requests are unchanged. Variable prompt text, user input and tool payload are never generally trimmed. A variable payload that conflicts with the rendered-byte contract remains refused.

Native search and calendar systems have no trailing whitespace. The v7 observed-page-fact system has a generated LF, but its producer requires !config.profile.visual(). It is unreachable for Sico, including observation mode. This candidate does not broaden that path.

The Python qualification renders the complete embedded template with thinking disabled, verifies required formatted bytes and demonstrates the original one-LF conflict. It is not native Minja execution or tokenization.

## Host qualification

run_host.py compiles all production Java unless supplied an explicit complete candidate JAR. It uses real archived Xiaomi/Ctrip owners and saved-target settings and the actual Ctrip native request. New Sico preferences and runtime generations are clearly host-authored, not phone receipts.

First result: /home/qq/hepta-razr-20261209-96bb/sico-profile-166/host-profile-r1/RESULT.json. Passed: 7 cases, 48 assertions and 5 full-template checks. All 306 production Java sources compiled. No production-class overrides, Android shadow ports, phone actions or inference. Both complete weights were rehashed again.

Coverage: closed import catalog and pins; explicit observe/tools serialization; original default; installed-target preference and digest binding; controller scope with negatives; Notes/generic route rejection; unchanged strict node JSON and coordinate rejection; exact pre-seal system bytes. This is not an Android activity/lifecycle test.

Use exact paths in external FINAL-JAR-GATE-ARGS.json and a fresh output directory. For the integrated build, retain this fixed qualification source and supply its complete JAR with --compiled-app. Independently bind final integration HEAD and JAR hash. Source-sensitive checks refer to this reviewed profile branch.

## Required final integration

This source commit deliberately supplies no new runtime pins, SOURCE/provenance replacements, APK, worker binary or pack. Old profile-only c6b build metadata is preserved in superseded-profile-only-build-metadata-r1 and must not be deployed.

The final worker must contain this profile row and approved HashFence behavior from 14b067de09e398ef35ce1e3c1d2ec3a6ca9d853b (already integrated into 167), with its two host test files. Freeze/rebuild combined source and regenerate SOURCE/provenance, VlmPins and native/local-vlm-runtime-pins.json from the new binary. Do not overwrite HashFence with an older worker.

Keep GenieX SDK 0.12.1 and current ABI. Actual SDK source commit: 04825a3613e3e7277bcc7e18036bf63621df0ef1. Separately pinned llama commit: ee4671584cbb7da8a281e7ee846c61083fb63f58. Newer runtime versions are a separate change.

After integration, run this qualification against the complete final JAR, native/HashFence gates and runtime-pin checks. Then obtain real phone receipts for exact weights/template, rendered input IDs, language HTP0 and vision GPUOpenCL devices, context admission, generation/cleanup and source identity. Requested device names and host compilation do not prove GPU/NPU execution.

Only real receipts and controlled fresh background observations establish compatibility. Compare App quality using unchanged owner tasks, installed targets and completion criteria. Do not select Sico as default solely from model-card scores.
