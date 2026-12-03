# Hepta 118：后台业务 VLM 验收与故障定位

更新：2026-12-03。用途是 root/mobile_models 执行原有 ownedVD 业务时定位产物；本文件没有执行手机操作，没有创建新的推理入口，也不授予工具动作。

## 已闭合的基线与尚待实测的部分

文本 NPU probe4 已真实通过：普通 `untrusted_app` 域、原 native32、生产 loader 环境、原 LFM3-1.7B 模型。没有私有 driver 副本、没有 Hexagon 架构 override、没有 CPU 自动回退。真实 HTP0 生成 88 tokens，prompt 2137 tokens；prefill 933.9047 token/s、decode 24.7636 token/s；native 9.748874 s。held Process 自然退出 0；末尾 `/proc` ENOENT 竞态确实发生并由窄 errno + 同一 Process 自然退出证明处理，`monitor_reason=normal`、`error=null`、未调用 destroy。原 Hepta 117 状态未变化。

原始本地证据：`inference-smoke-review/results/e57dd0181fd148af989ac4b9af318104/HOST-RESULT.json`，33652 B，SHA-256 `957330dba7c0a0c7c74fcd4ac18f6a910a31e23595251e73b90bc0c5fe2343e2`；root job `1a23c027077-e37d-4f13`。因此不需要 LocalModelEngine loader 补丁，也不需要再重复 isolated_v79 对照。

该结果是文本推理基线。没有由此证明 VLM 图像编码、后台工具、购物/机票/笔记完成或用户同时操作主屏。VLM 要在当前 Hepta 的真实 ownedVD 业务中另行验收。

## 生产输入与后端

当前视觉配置是 `hepta.local-runtime.v3`，`model_profile=lfm3-vl-2b-qad-q4_0`、`compute=npu`、`context_tokens=8192`、`threads=4`、`visual_mode=tools`。其实际后端为**语言 HTP0 + 视觉 GPUOpenCL**，并非所有算子都在 NPU 上。

| 项目 | 精确源码 pin |
|---|---|
| 语言文件 | `files/lfm3-vl-model/LFM3-VL-2B-QAD-Q4_0.gguf`；1049615648 B；`621c455376cb96a20891697deb9975c6fb47dd5ea98ed3ad1f3b7e8f24f0b1e6` |
| 图像 projector | `files/lfm3-vl-model/mmproj-LFM3-VL-2B-F16.gguf`；378996032 B；`1d8e6e58eefc093e09d6332f081516e1ddbd5b35cfca7f35463fb270db230b1e` |
| 专用 VLM worker | `libhepta_local_vlm_runner.so`；153952 B；`1a162e0ee3d9e9d4765bb90659c7961f19609e38e6a8b1a0c09a85cdaea987e0` |
| 嵌入模板 | `f45005c50cd2a97329722bf3a2dee9f16c04cdf825a589b280fb7e99e6827818`；architecture `lfm3`，tokenizer pre `lfm2` |

这是源码要求的 pin，不替代本次手机 native 全文件 SHA 验证。VLM 语言文件与文本 LFM3-1.7B 文件不同。文本 probe 的 81896 B worker 也不是上述 VLM worker。工程内存准入是 available >= 4 GiB，不能解释为实际峰值内存测量。

`RuntimeInferenceAdapter` 为视觉 profile 创建 `VlmInferenceAdapter`。Adapter 硬绑定 `org.trillionnium.hepta.local`、真实应用 UID 和 APK 无 INTERNET 权限。通用 `generate(...File image...)` 明确拒绝；只能用 `generateObserved(...CurrentFrame, DecisionGrammar...)`。CurrentFrame 必须来自当前 controller、原任务 owner、当前观察/背景 generation/窗口/display、原截图哈希和 live lease。不能把旧 PNG/owner JSON 搬进诊断包冒充此路径。

Java 子进程 loader 沿生产路径：nativeDir + `/vendor/lib64`，标准 ADSP 路径，GENIEX_PLUGIN_PATH=nativeDir，并使用自己的 `cache/hepta-vlm-opencl-kernels`。不设架构 override。native 内部随后将 ADSP_LIBRARY_PATH 设为 nativeDir、显式单个 HTP 设备；只选择 HTP0 和 GPUOpenCL。不要从文本 probe 外推视觉载入已通过。

## 三个业务的当前范围

| 业务 | 当前合法选择与边界 |
|---|---|
| Managed Moto Notes | 独立资料内精确已选实例；**LFM3 文本 NPU 或 GPU**，8192/4。当前 VLM 配置不能冒充 Notes 的准入配置。新建、保存、列表重新打开和正文核对沿原 Notes 证据链；不覆盖旧笔记。 |
| 携程 | LFM3-VL tools 的完整已绑定只读机票任务；城市诊断及日期图片读取保留 visual 门禁，精确 APK、唯一包、独立 profile display；不允许 submit。 |
| 小米商城 | LFM3-VL 仅当前完整一件预算订单预览，或原 `preview_open_sku` 采集 owner；精确 profile10/serial10、UID/APK、唯一目标、独立 profile display。该门禁不给 SKU/数量/checkout/付款提交额外授权。 |

`tests/lfm3-vl-profile/runtime-observe.json` 是 HOST fixture，值为 `visual_mode=observe`。不要将它当生产 tools 配置导入。Gemma4 E4B 文本 benchmark 也不能替代 VLM 验收。

## 本次原始产物路径

任务 reservation：`files/runs/<task_generation>/vlm-task-pending.json`，最终 `vlm-task-terminal.json`。

每一个串行 native 请求使用新的 worker generation：

`files/runs/<worker_generation>/vlm/<request_id>/`

读取该轮 `app-receipt.json`、`app-delivery.json`（如有 `app-delivery-rejection.json` 也必须读）、`native-result.json`、`raw.txt`、`chunks.json`、`gguf-chat-template.jinja`、`formatted-prompt.txt`、`stdout.log`、`stderr.log`。交叉绑定的原输入是 `request.json`、`owner.json`、`prompt.txt`、`system.txt`、`screen.png`、`decision.gbnf`、`task-owner.txt`、`app-request-pending.json`；generation identity 在 `files/runs/<worker_generation>/worker-generation.identity`。

不要把 task generation 与每轮 worker generation 混用。日历专用 Offer 必须沿原受绑定 source/modelImage 生成链，不能用任意裁剪图替换。普通视觉轮次必须是真实当前后台截图，不能退成纯 AX。

## 分层验收

### 1. native 真的处理图像并完成语言推理

`native-result.json` 的 schema 是 `hepta.vlm.result.v1`，不是文本 probe 的 `sdk_rc` 协议。要求：

- `lm_device=HTP0`、`vision_device=GPUOpenCL`；设备 description 非空、`vision_max_allocation_bytes > 0`。
- `model_files_full_sha_verified`、`runtime_files_full_sha_verified`、`generation_completed`、`eog_observed`、`full_multimodal_admission_passed`、`same_chunks_counted_and_evaluated`、`parent_verified_after`、`scope_unchanged_after` 全为 true。
- `native_return_code=0`、`prefill_return_code=0`、`error="none"`、`cancel_signal=0`；`automatic_device_fallback=false`、`context_shift_used=false`。
- 原 owner/image/grammar/prompt/system/model/projector/worker generation 的身份和哈希全部对应本次独立输入；真实父子 UID/PID/start/boot/scope 一致。
- `chunks.json` 同时有 type0 文本和 type1 图片；每张图片 chunk 的 SHA 等于原 image SHA；`image_tokens > 0 && <= 1024`。完整 token/position 总和与 receipt 一致，并都满足 `8192 - max_output_tokens - 16`。不能只看到 HTP0 resolve 就判通过。

`zero_cpu_operations_proven=false` 是原协议的诚实边界，不是失败。native 中 `process_exit_observed=false`、`cleanup_known=false`、`actions_dispatched=false`、`action_authorized=false`、`business_completion_verified=false` 都是刻意不自证；这些不能被改成 true，也不能据此单独判失败。

### 2. App 独立接纳同一轮

- `app-receipt.json`：`process_started=true`、`process_exit_observed=true`、`actual_exit_code=0`、`cleanup_known=true`、`native_contract_valid=true`、`validation_errors=[]`，无 timeout/log-limit/cancellation；原 scope generation cleanup 已知。
- `app-delivery.json`：`success_admitted=true`，引用同一 app receipt SHA；不能有随后发生的 delivery rejection。这里 `model_output_dispatched=false` 正常，动作权仍留在 controller。
- `vlm-task-terminal.json`：所有请求的原 receipt SHA 能回读；`all_started_process_exits_observed=true`、`cleanup_known=true`、`all_request_bindings_valid=true`、`aggregate_exit_code=0`。逐轮 `success_callback_returned=true` 且 actual exit 0。
- 当前 owner/frame 在解码前、接纳前和 callback 前均仍有效；日志若出现 `current_frame_ownership`、`current_frame_changed_before_delivery`、`current_frame_changed_at_callback` 或 `calendar_model_receipt_not_current`，必须保留拒绝，不能以 native0 覆盖。

### 3. 业务与后台隔离独立成立

原 controller 的 ActionDecision + 当前 DecisionGrammar + dispatch authorization 继续验证 raw JSON。模型输出、成功 callback、click dispatched 均不等于业务完成。机票要真实结果/日期来源；购物预览要原目标 SKU/价格/数量/预算证据；笔记要保存后的重新打开核对。所有动作必须对应本次 ownedVD，不能落物理 display0/1，也不能迁移用户已有任务。

只做主屏静止下的后台测试，不能据此声称用户同时切换/操作主屏已实测合格。

## stderr 阶段与退出码

native 的 stage-clock 标签顺序（读取原日志，不虚构阶段耗时）：

`runtime_hash → model_hash → backend_init → language_model_load → language_metadata → language_context_init → vision_backend_init → vision_model_load → original_image_decode → chat_template → tokenize_and_admit → multimodal_prefill → constrained_decode → resource_teardown`

| 最后阶段/错误 | 优先核对 |
|---|---|
| runtime_hash / model_hash | 本次原 APK native pin、模型/投影全 SHA、0600 单链接私有文件及 held descriptor |
| backend_init / `HTP0 model load failed` / `HTP0 context load failed` | 实际普通 App 域、当前 loader/设备日志；不以 run-as 0x72 结果直接判手机 NPU 不支持 |
| vision_backend_init / `explicit GPUOpenCL backend initialization failed; fallback forbidden` | 实际 OpenCL 设备与 native dependencies、该 backend 的创建；不默默换 CPU |
| vision_model_load / `GPUOpenCL vision load failed; fallback forbidden` | 精确 F16 projector、GPU 内存/算子及日志 |
| original_image_decode | 当前真实图像 SHA/尺寸/格式；Adapter 的全黑或全透明 frame 拒绝不能通过替图绕过 |
| chat_template / tokenize_and_admit | 嵌入模板 pin、完整多模态 tokens/positions、原 grammar、8192 ctx；不截指令/图片 |
| multimodal_prefill / `same-chunk prefill failed or positions differ` | 同一 retained chunks、实际 image tokens、prefill rc/positions |
| constrained_decode / `token_limit` | 原 256 token 上限和 EOG；exit65 不算完整结果，不自动重试 |
| resource_teardown / 缺 app 终态 | native/Java held Process、原 scope cleanup、任务 slot 是否仍保留；不以有 raw JSON 宣称完成 |

`HEPTA_VLM_EXIT`/`HEPTA_VLM_REFUSED` 是 cpp 的明确结束/拒绝日志。退出码：0 EOG 完成；65 输出额度；74 推理/发布失败；78 边界拒绝；124 deadline；130 取消。强制终止和未知退出仍分别记录。

## 源码依据与使用限制

基线为 `/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/source/`。已独立读取 118 Adapter SHA 并与冻结116原字节一致；五类业务修补没有改变此 VLM 核心。

- `src/org/trillionnium/hepta/local/VlmInferenceAdapter.java`：64809 B，`32f9299adb49c5b9b9bdc8fdd7bcfa23631868fcc9cbfb00687d9e2836332a48`；输入、parent/scope、真实退出、app receipt、delivery、task aggregate。
- `src/org/trillionnium/hepta/local/VlmResultContract.java`：`f61fef970c753202e14657e8cddb434c390bf084e756cc3f96aea894a73cc4ef`；完整图像 chunks 与三层非越权字段。
- `src/org/trillionnium/hepta/local/ModelProfile.java`：`f80b0fd414456f416720600d0a3dabd46065ed0afcf7040e0c9570caafd6dc05`；`VlmPins.java`：`0f41e5fc1a002a545d08b6003797074a69eb72fe97448f93d581adc0eed27262`。
- `native/vlm-worker/native/vlm-worker.cpp`：32534 B，`8f1b5c23450619d78517e7f4c3b5eaead17e1d13069e374865f5e8786c0d47c3`（读取冻结源；实际安装 worker 仍须本次原生/Java验证）。
- `LocalTaskController.java` 当前118 SHA `480acf064b50b738f24821527495e90aead65b3e1d7c03bd28ef8e7283176381`：`requireLfm3VlToolsSelection` 和真实 CurrentFrame 生成/复核。

`native/vlm-worker/PROTOCOL.md` 开头仍描述历史 r5 worker 和旧 profile 列表；不要用其旧 size/SHA 覆盖当前 Java/cpp/安装库 pins。`tests/vlm-contract`、`tests/vlm-adapter`、`tests/lfm3-vl-profile` 是已有 HOST 合约/生命周期回归，不能代替本次手机 VLM 业务结果。
