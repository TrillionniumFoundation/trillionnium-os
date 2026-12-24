# 558 本地模型配置与版本化实测

## 状态与使用范围

推荐默认保持 **Qwen3.5-4B Q4_0，NPU / 8192 context / 4 threads**；新任务前仍须核对实际保存配置。558已完成完整构建、已记录HOST资格、原证书签名和正常安装。**本版Note与完整算术任务已成功；商城接受3个typed输入后用尽总计12次fresh capture，航班在日历重观察门停止，核心业务验收仍不完整。** 558 Note资源到独立最终AX27.946s、App请求17.412s、generation TTFT576.948ms、decode16.406760 token/s，均是本版单样本；native-result独立读取与硬件独立验证仍false，系统可用内存差非RSS/峰值。[558 Note事实](NOTE558-QWEN-FACTS.json) · [四项业务原结果](PHONE558-BUSINESS-FACTS.json)。此前557、556与其他模型历史保留原版本，不构成受控本版四模型比较。推荐基于工具覆盖与已记录Note证据，不宣称所有任务最快。[VALIDATION.md](VALIDATION.md)

554的Qwen Note成功、Mini15未核验重开，以及Flight/Product确认到期失败继续保留。558源码纳入了555来源的Mini5 typed-Note及历史整合，相关HOST资格与原557普通Note历史分开；不能用typed HOST通过补充本版手机业务。四模型研究仍按原版本和任务记账；本次投影没有下载模型、改变默认或清理权重。

## 历史实测：557 已闭合 Qwen Note

此记录来自557本次原任务：显式应用匹配没有发起模型路由请求；1次本地typed提案带动5个接受的App子动作，完成新建、编辑、保存离开、重新打开及标题正文逐字读回。原 `model_reported_complete=false` 保留；成功由最终AX和独立consumer证明，模型、资源和外层均已清理。[NOTE557-QWEN-FACTS.json](NOTE557-QWEN-FACTS.json)

| 本次557口径 | 实际值 | 解释 |
| --- | ---: | --- |
| 资源创建 → 独立最终AX | **24.005 s** | 不含后续HOST采集及外层释放 |
| App / 内嵌native请求 | **13.949 s / 13.925095 s** | 新worker第一请求；未控制文件缓存 |
| 模型create / generate | 6.823132 s / 3.248995 s | 单阶段，不能当完整任务延迟 |
| generation TTFT | **570.573 ms** | 不含冷初始化，不是Start到首字 |
| prompt / output | 204 / 46 token | 单次原profiling |
| prefill / decode | 420.280599 / **16.646492 token/s** | 不跨任务拼成受控比较 |
| MemAvailable | 9,335,861,248 → 5,560,066,048 B | 系统变化−3,775,795,200 B，非模型RSS/PSS/峰值 |

原native回执嵌在App原件中，独立native-result文件与硬件执行验证仍为false；未补五固定文件、PMU、主屏FPS、热请求、拔线或重启测试。HOST用于Start及取证，不能写成已验证无主机启动。556和554原值继续保留，不被本次替换。航班在工作资料登录前停止，商城在输入前因2.5s时效拒绝；均不计为当前Qwen三业务全过。

## 历史：556 本次完整 Qwen Note

本次原任务用1轮本地模型和5个 App 工具子动作完成新建、标题、正文、返回列表、重新打开，并由原始 AX 逐字核验标题正文。App 最终观察、独立 HOST consumer、模型/资源及外层清理均通过。模型自身的 `model_reported_complete=false` 不被改成 true；成功来自独立结果。HOST 通过普通 UI 点击一次 Start，业务子动作由手机 App 自行派发，主屏/外屏输入和外部模型使用均为0。[E9]

| 本次556口径 | 实际值 | 解释 |
| --- | ---: | --- |
| 业务资源创建 → 独立最终 AX 完成 | **25.008 s** | 不含稍后的 HOST 采集等待和外层释放 |
| App 准备请求创建 → 同一最终 AX | 29.732 s | 较宽的准备端点，不与25.008相加 |
| App 单次请求 / native 单次请求 | **14.833 s** / 14.809461 s | native 值来自本次 App 内嵌回执 |
| native generate | 3.585321 s | 不含前置 hash/create |
| generation TTFT | **581.027 ms** | 非点击 Start 到首字 |
| prompt / generated | 208 / 51 tokens | 同一原请求 |
| SDK prefill / decode | 427.662352 / **16.458674 token/s** | 单样本，不是持续或热启动成绩 |
| hash / vocab / create / template | 3.225127 / 0.551715 / 7.413545 / 0.024200 s | 四阶段小计11.214587s，已包含于请求 |
| 系统 MemAvailable 前 / 后 | 9,417,023,488 / 5,760,946,176 B | 8.770 / 5.365 GiB；减少约3.405 GiB |

这是新 worker 的 request1，hash/create/init各一次；没有清空文件缓存，也没有第二次 warm 请求。协议名称中的 warm_task 不能用作热启动证据。系统可用内存只采两点，差值不等于模型 RSS/PSS、DSP 分配、运行峰值或全程最低可用内存。

本次核对29件完整原始 JSON。native 文件域实际独立采集了 App receipt，其内含完整 native receipt；未独立读取另一套五固定 native 文件或 worker stderr，原 `native_result_file_independently_read=false` 保留。HTP0 与 automatic_cpu_fallback=false 也不等于零 CPU：App、AX、工具及 ARMv8 模型哈希仍有 CPU 工作；原 `hardware_execution_independently_verified=false` 保留。未测 CPU 占用率、逐算子 PMU/cycles、主屏 FPS、拔线或重启继续运行。[E9]

此前两次准备没有进入模型或业务 Start，不纳入模型成功率分母。一次因调用预算与 App 保存预算不一致而在输入前拒绝，后正常释放；旧失败原件仍保留。本次556成功不覆盖这些记录，也不与下面554/547的数据拼成一轮受控比较。

以下 543/547/549/554 测量保留原版本和原口径。新增已闭合 549 结果见下表，来自对已保存终态的 HOST 提取；不是本方控制条件一致的四模型 A/B，也没有重新调用模型。Gemma/LFM3/Mini15 的设备运行来源与业务结果分开，缺少计时字段不补推速度。四模型权重在最终保留方案执行前保持不动，本文件不授权下载、切换、导入或清理。

| 549 已闭合笔记任务 | 模型轮数 / 动作尝试 | 目标与工具链 | 清理、输入与外部模型 |
|---|---:|---|---|
| Qwen typed Note | 按原完整链核验 | 保存、离开、重开和逐字读回通过；20 件原 native 文件的补充证明通过 | 保留原终态，不改写旧采集失败 |
| Gemma LiteRT GPU | 1 / 5 | goal/workflow/runtime/target 均通过 | cleanup_known=true；physical_input=0；external_model=false |
| LFM3 NPU | 1 / 5 | goal/workflow/runtime/target 均通过 | cleanup_known=true；physical_input=0；external_model=false |
| Mini15 NPU | 1 / 0 | goal/workflow=false；runtime/target=true；本地笔记写入未接受/未核验 | cleanup_known=true；physical_input=0；external_model=false |

后三项来源为已封存 549 结果摘要（7,495 B，SHA-256 `e23dbfab386b741bbdbe1055b8ac2073168fd8c39bc400184b64991791e8d951`）；公开文本省略任务、会话、设备和笔记内容。Mini15 此次失败与早期 547 origin 阻断不同，不能把已闭合失败仍写成 pending。552 的普通 Note 来源/历史链修复已保留在 554，当前 HOST 配对通过；下列 554 Mini15 实机已通过来源门并执行动作，但保存重开目标仍失败。

## 554 已闭合的两次本机 Note

本节读取两次已关闭会话的原件，固定了164个已有捕获文件，没有为汇总重跑任务。[E8]

| 模型 / 路径 | 实际业务 | 创建任务到独立最终 AX | 本地请求与生成 |
|---|---|---:|---|
| Qwen 3.5 4B，NPU8192/4，typed Note | 1次模型决策、5个已接受子动作；保存、离开、重开、逐字读回成功 | 25.239 s | App请求14.827 s；generation TTFT568.833 ms；SDK decode16.597870 t/s |
| Mini15，NPU8192/4，普通逐步循环 | 6次native请求均完成、5个动作；输入标题正文后误入编辑页搜索，未核验离开和重开 | 134.379 s，失败后的 final AX | 准备12.352 s；六次App请求21.243 /18.655 /18.311 /16.778 /16.621 /22.990 s |

Qwen 为新 worker 的 request1，原 native hash / vocab / create / generate 分别为3.658736 /0.569972 /7.114737 /3.438318 s；206 prompt tokens、49 generated tokens，SDK prefill424.000049 t/s。未测 warm 请求，也未证明文件缓存冷态。HTP0 与禁止自动 CPU fallback 有原回执；`hardware_execution_independently_verified=false` 保留。系统 MemAvailable 前后9,447,116,800 /5,713,121,280 B，仅为两个全系统采样点。

Mini15 第4次动作点击了编辑页搜索、第5次点击搜索输入框，第6次模型输出 done/partial。其失败发生在操作规划和结果核验，六次 native 都已完成并退出0。252个原内存采样中 child PSS 最大114,933,760 B，系统可用内存最小2,500,685,824 B；这些不是整个 MoE 或 DSP 分配的峰值。

两次任务及外层释放均核验完成，physical inputs=0、external model=false，未修改其它任务。它们的标题长度、prompt 和执行路径不同，不作为统一受控 A/B；25.239 s 是目标 AX 读回端点，不是外层释放总时间。

## 1. 本机硬件、内存与计算后端

本机原始只读记录标识为 Motorola XT2551-3、SM8750，即 Snapdragon 8 Elite / Hexagon v79。**它不是 Snapdragon 8 Elite Gen 5，也不是下一代 Gen 6。** Qualcomm 官方 8 Elite 页面给出相对上一代的 45% AI 性能与能效提升；该相对指标不构成这台手机的绝对 TOPS 实测。后续平台的新 Hexagon Element Accelerator、INT2/FP8 或更大地址空间能力不能追记到 SM8750。来源：[Qualcomm Snapdragon 8 Elite](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)，本机原件见 [E1]。

543 这次请求报告的 kernel MemTotal 是 15,913,943,040 B（14.821 GiB）。CPU、GPU、NPU 使用共享系统 DDR，不能把它们当三份可相加的独立显存。Hexagon 另有 VTCM 供中间数据和搬运缓冲；其存在也不等于可以把完整模型常驻在片上。来源：[llama.cpp Hexagon 开发文档](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md) 与 [E2]。

官方 llama.cpp 文档所述约 3.5 GB 是**单个 Hexagon session 的 32 位虚拟地址映射窗口**，不是手机总 RAM 上限。动态 map/unmap 形成滑动窗口，或者拆分多个 session，可以处理更大模型；真实 DDR 占用、KV、专家缓存及临时张量仍必须满足内存预算。最新文档的实现能力也不能自动视为当前已安装二进制已经覆盖全部路径。

当前 543 原收据读回 `mm_select=2, mm_fwht=0, fa_select=2`，并明确 `device_execution_proven_by_readback=false`。该配置与当前 GenieX .13 路线一致，不能把最新框架默认 W8A8/mm3 结果移植给本次 mm2 配置，也不能由内核名字推断所有算子执行在 NPU。小批量 decode 与大矩阵 prefill 使用不同计算路径，不能用一个峰值算力数字替代任务测量。

## 2. 实际 543 Qwen 请求：精确计时与证明边界

以下全部来自同一份已保存原件 [E2]，不是新 benchmark。它是携程业务中的首次 worker 请求：`request_sequence=1`、`worker_started_this_request=true`、`grammar_schema=hepta.native-flight-search-proposal.v1`。该记录只证明一次模型请求完成，**不证明整趟携程查询目标通过**；原业务整体未通过，不能把模型生成完成记为业务成功。

| 字段 | 原始值 / 含义 |
|---|---|
| 模型 | `qwen3.5-4b-q4_0`；GGUF 2,583,221,408 B；SHA256 `298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb` |
| 运行时 | GenieX `v0.13.0`，commit `4049bea75d67e4e4c5b376baba7da3c4f5990c53`；`llama_cpp` |
| 请求配置 | NPU；context 8192；threads 4；`n_gpu_layers_create=-1` 是创建请求参数，不是已独立测得的 offloaded 层数 |
| 设备与 fallback | `device_resolved=HTP0`，`runtime_device_selection_valid=true`，`device_warning=null`，`automatic_cpu_fallback=false` |
| 功耗模式 | `power_mode_create=6` / `sustained_high_performance`，不是 burst |
| 精确 token 数 | prompt 227；generated 75；callback 75；最大生成预算 256 |
| generation TTFT | 642.548 ms（原字段 `ttft_us=642548`） |
| prefill | 413.515207 tokens/s；prompt 时间 548.952 ms |
| decode | 16.504515 tokens/s；decode 时间 4,544.211 ms |
| 模型 SHA 检查 | 3,304.278 ms，本 task generation 只 hash 一次 |
| vocab / create | 570.371 ms / 7,547.694 ms |
| template/tokenize / generate | 20.547 ms / 5,094.016 ms |
| native 请求总耗时 | 16,554.856 ms |
| App 请求总耗时 | 19,662 ms；不是整个 flight 流程时长，也不是 generation TTFT |
| 当前请求的 worker | retained=true；当时 `process_exit_observed=false`，不能由此单件声称任务终态清理 |
| 独立硬件验证 | `hardware_execution_independently_verified=false` |

“选中 HTP0、选择有效、未启用自动 CPU fallback”是 SDK/应用合同与回执事实。它不证明每个算子都执行在 NPU，也不排除 CPU 的控制、tokenize、数据搬运或实现中本来就存在的辅助工作；不能据此写“全算子纯 NPU 实锤”。

该请求的系统 MemAvailable 从 9,051,545,600 B（8.430 GiB）变为 5,443,371,008 B（5.070 GiB），差 3,608,174,592 B（3.360 GiB）。这是两点**全系统**采样差值，既不是该模型的进程 PSS/RSS，也不是推理峰值。模型权重 2.406 GiB 也不等于完整运行 RAM。缺少原字段就标未测，不补造 GPU/NPU 独立显存或峰值。

历史 537 Notally 的 570.680 ms / 16.312929 tokens/s，以及更早其它版本或模型的速度，都不直接参加 547 同任务排名。版本、冷启动、prompt、工具链、tokenizer 与上下文必须分别记录。

### 另一次547运行的实际NPU后端日志

该次Qwen原worker日志加载FastRPC `libcdsprpc.so`，识别Hexagon v79，建立CDSP/HTP0会话，并报告33/33层卸载。HTP0模型缓冲2501.25 MiB、HTP0-HOST模型缓冲497.31 MiB、KV256 MiB、recurrent state50.25 MiB、compute138 MiB。这比菜单选择提供了更多运行证据；缓冲含映射和共享，不能相加当作RAM峰值。[E7]

原日志没有逐算子DSP cycles、PMU或逐请求RPC完成计数，`hardware_execution_independently_verified=false`保留；仍存在CPU控制、tokenize和线程池，不能称零CPU算子。这是一次最终未完成的携程业务日志，不借给Notally或其它模型作独立硬件证明，也不将生成完成改写为航班业务成功。

## 3. 四个核心候选

| 候选 / 普通配置 | 固定资产与后端 | 已有证据 | 本轮状态 |
|---|---|---|---|
| Qwen 3.5 4B；NPU / 8192 / 4 | Q4_0 GGUF 2,583,221,408 B（2.406 GiB）；GenieX .13 / EngineInferenceAdapter | 547 Notally：1模型请求、5接受动作、保存离开重开逐字读回PASS；三项业务不据此全过 | 556及557各有独立Note成功；557航班登录前停止、商城输入时效拒绝；554失败记录保留 |
| Gemma 4 E2B；GPU / 4096 / 4 | gemma4-e2b-litert021-gpu-text；2,481,831,936 B（2.311 GiB）；LiteRT-LM .21 | 547同任务Notally：1轮5接受动作、保存重开逐字读回PASS | KEEP；独立冷准备与生成分开计时，2K配置未混记 |
| MiniCPM5 15B-A2.5B；NPU / 8192 / 4 | minicpm5-moe15b-q3k-compact-r1；29件6,825,993,673 B（6.357 GiB）；libm511 / Mobi .5.11 | 547已实际完成App私有29文件全哈希与目录发布；549闭合任务1轮/0动作、目标失败 | 554普通循环6轮/5动作，未核验保存重开；555 typed来源已纳558 HOST资格，未证明558手机成功 |
| LFM3 1.7B；NPU / 8192 / 4 | lfm3-1.7b-qad-q4_0；1,049,615,680 B（0.978 GiB）；GenieX .13 | 547同任务Notally：1轮5接受动作、保存重开逐字读回PASS；typed Flight提案入口未启用 | KEEP；Note单次较快不能替代三业务同规格结论 |

四者使用各自已经固定的合法 profile 配置，不为了速度临时改时限、线程、上下文或 fallback。不同 tokenizer 的 tokens/s 不宜单独跨模型排名。第一判断是同一用户目标是否真正完成、是否正确保存/重开、是否有未知效果或清理问题；再比较冷启动到任务终态的时间、首 token、模型调用次数、accepted actions，以及有原件支持的内存。

同任务比较复用相同流程、等长且唯一的标题与正文，避免第二轮命中旧笔记。冷/热状态以原回执的 `worker_started_this_request`、hash/create 次数及 worker generation 解释；任务内重用模型与任务间新建不能混为一组。一次 Notally 胜出只支持该任务的选择，不能宣称所有 App 的全局最佳。携程、小米查询等另以同版实际语义结果补充；不把单字段 SingleAX 成功当完整业务成功。

### 547 同任务 Notally：已实际取得的三次结果

每个模型各一次，目标应用、91字指令和等长唯一标题/正文一致，仅唯一标签不同。三次均为1轮模型、5个接受动作，保存、离开、重开和逐字AX读回成功；任务及外层各自完成清理，物理主屏/盖屏输入均为0。[E6]

| 模型 | 任务建立到最终fresh读回 | 模型请求/准备 | generation TTFT | SDK输出速度 |
| --- | ---: | --- | ---: | ---: |
| Qwen | 22.402 s | App请求12.402 s | 576.473 ms | decode16.171349 tokens/s |
| Gemma | 25.676 s | 独立prepare9.106 s＋生成请求6.130 s | 原件未记录 | SDK output28.008972 tokens/s |
| LFM3 | 15.803 s | App请求5.745 s | 196.836 ms | decode42.456998 tokens/s |
| Mini15（原547测量表） | 当时未取得终态；新增549已闭合失败见开头 | 29件资产导入不等于业务通过，不据此填推理时间 | 未测 | 未测 |

端到端时间不包含配置页面操作和外层释放。Gemma两段之和15.236 s不是完整业务时长，也不能只取6.130 s与其它模型完整App请求比较。每项仅一次，热状态、执行顺序和温度未受控，tokenizer/输出schema及context设置不同；没有第二次warm请求，也没有独立硬件计数确认。当前LFM3只支持其实际通过的Note结论，不能凭较快Note推断其未开放typed Flight的任务能力。

Qwen和Gemma具有当前专用航班参数/日期链的已审入口；LFM3与Mini15可用普通受约束工具，但没有同等typed Flight提案入口。全部候选仍需以各自真正可达的工具链说明能力，不能用四模型笔记结果自动宣称三业务同规格或速度优胜；推荐 Qwen 来自更广工具覆盖；后续实际已保存 Qwen 的证据与这条推荐理由分开记录。

## 4. Mini15 的真实集成与 MoE 内存

当前547的 Mini15 生产声明为架构 `minicpm5_moe`，28 层（1 dense + 27 MoE），每 MoE 层 160 个 routed experts、训练 top-k 16，另有 shared expert。它不是 MiniCPM4.7 的别名，也不是 dense MiniCPM5-2B。模型主体 986,587,680 B、27 个各 216,268,800 B 的专家文件、148,393 B manifest，合计 6,825,993,673 B；生产 descriptor 的固定模型修订为 `002278bc16840280ee9771cb790879dc72adbcff`。[S5–S7]

15B 是总参数，约 2.5B activated 是每 token 参与计算的参数量。不能用 2.5B 直接推导整个模型只占 1–2 GB。存储必须保留全部固定权重；RAM 还包含 dense 部分、当前专家窗口/预取池、KV cache、计算缓冲与运行时。专家流式加载减少驻留，不减少模型文件总量；缓存大小改变会影响搬运和延迟，不能当作免费内存。

生产 worker 固定 Mobi v0.5.11 commit `750fcc23fda34a689eb69e36a123370c0b17b5d2`，worker 为 `libhepta_minicpm5_moe15b_runner.so`，1,543,824 B / `dc115da6112a1bed57e092ddd741d819cde95deb29686e4e22a970eea289f1b9`，旁带 10 个固定 runtime 库；最终 native 闭包为71成员。先前独立诊断用的 `libm510` ELF 不能替这条 `libm511` 生产路径出具结果。

源码准入要求至少 6.5 GiB MemAvailable；runtime floor 1.5 GiB、startup reserve 2.5 GiB 均是工程门，不是实测峰值。运行计划要求 v79、2 sessions、8192 context、F16 paged KV（256-token page、初始2 pages），依据真实可用内存求完整 top16 专家窗口；精确公式、budget 与缓存槽见 [S7]。`estimate_is_peak_memory_proof=false`，`ON_DEVICE_QUALIFIED=false` 仍保留；计划中的“要求真实Phone探测”不能被当作已经完成。

App 使用自身 UID 的独立 worker，并通过任务/观察/grammar 绑定接收输出、取消与退出证明。当前 Mini15 不可借用旧 Mini4.7 typed-note 的资格。官方 v0.5.11 修复了 MiniCPM5 XML 工具调用（#373），但框架 XML 修复不自动证明 Hepta 的受约束 JSON 与普通 Android 工具循环已通过；这仍需实际生产任务的原输出和 consumer 验证。[M2]

生产导入已实际完成29件固定内容的手机全哈希与App私有目录发布，合计6,825,993,673 B；共享源的不同路径不应重复计算实体占用。导入未加载模型、未改变运行配置；模型业务比较完成前保留候选，不根据目录逻辑大小推断RAM峰值，也不据此授权删除资产。[E4]

### LiteRT 15B 路线为何不直接替代

官方 Mini15 LiteRT 已提供 GPU / CPU 稀疏 MoE 包，要求 LiteRT-LM 0.20.0 或更新版本；int4 / mixed / int8 约 7.58 / 8.28 / 15.08 GB，默认上下文 4096。包保留 27 个 `moe` custom ops，官方列出 XNNPACK（CPU）及 WebGPU（Metal / Vulkan）执行路径。[M4]

这不是针对 Hexagon 编译并已在本机通过的包。官方 WebGPU 路线与当前 Gemma Android adapter 的 OpenCL / OpenGL 运行库不同，达到最低版本不能替代算子图、量化、tokenizer、内存和设备验证。本版保留 compact GGUF / Mobi 生产路线，没有新增 LiteRT 权重下载、导入、profile 或实机测试。

## 5. 其它已登记候选：保留研究，不扩大本轮实验

当前源码已经超出早期“visual 仅 flight”的范围。`GeneralAppSession.generalToolsConfiguration` 接受 tools 模式 visual；`generalExplicitVisualToolsConfiguration` 包括 LFM3-VL、Sico2B/4B 与 GUI-Owl2B，可从原指令开头唯一 App 名选择目标。它们不能把无图应用目录冒充当前截图。General 的这条源码路径仍不证明资产已导入或业务已通过。[S1–S4]

| 候选 | 547中的具体入口与限制 | 资产/内存口径 | 当前结论 |
|---|---|---|---|
| Sico-GUI2B / 4B | `GeneralSicoToolProtocol`；NPU8192/4；明确tools模式、当前图像、唯一App名或手选目标 | 语言1.199 / 2.453 GiB，另外需要各自projector；工程准入4.5 / 6 GiB | 本轮已审原件中没有完整Phone language+projector导入/哈希/业务回执；pending，不新增下载。若以后取得2B完整现存资产，可作为一个视觉备选 |
| GUI-Owl1.5 2B Q8投影 | General NPU4096/4；图像辅助选保留AX，普通路由明确拒绝pixel action；不能直接执行官方0–1000坐标输出 | 语言0.984 GiB＋Q8 projector；准入4.5 GiB | 有源码和专用协议，不等于手机通过；pending |
| GUI-Owl1.5 4B | NPU8192/4；有视觉/专用日历；手选目标的General前置可接受，但未列入automatic explicit-visual集合 | 语言2.213 GiB＋projector；准入6 GiB | 不据官方榜单替换当前基准；当前业务证明不足，pending |
| LFM3-VL2B | NPU8192/4；explicit-visual通用入口＋专用日历；必须单独视觉资产 | 语言0.978 GiB＋F16 projector；准入4 GiB | 与文字LFM3不是相同权重，不能借文字文件或结果；pending |
| MiniCPM5 dense2B | pinned `llama` GGUF / 菜单存在，但不在普通 `generalAppTextToolsConfiguration` 或 bound-text名单 | 语言1.454 GiB；准入3 GiB | 不能直接加入当前Notally AB。官方XML工具格式仍须准确接入；未测不记失败 |
| Qwen3.5 fraQtl v2 | 独立量化profile/菜单；不在当前通用text门内 | 语言2.406 GiB；准入5 GiB | 不是已测Qwen35原profile；不能仅换文件或借Gen5成绩成为现成AB |

视觉模型语言文件大小未包含 projector；所有“准入 GiB”是源码工程阈值，不是运行峰值。公开 Sico AndroidWorld 4B 54.3% / 2B 41.1%、GUI-Owl 官方任务分数，以及 fraQtl 在8 Elite Gen5上的结果，只能帮助安排候选顺序；它们不是本机 SM8750、当前量化和本App的成功率。[M8–M10] OpenBMB dense Mini5-2B 的标准 Llama 架构可以说明框架可加载的基础，但官方推荐的 XML parser 也不等于本项目已经放开该模型的通用任务门。[M7]

## 6. 公开速度表的正确使用

Mobiinfer 官方 README 中同为 8 Elite 的行是 MiniCPM-V4.7 Q3 tiled / LES+DSpark，41-token prompt、decode17.98 tokens/s，以及 Qwen3-VL4B 的18.13 tokens/s。其它 Qwen4 76.7、100+ 等高性能行多属 Gen5/Gen6、不同量化/投机/缓存条件；不移植为本机成绩。README 的设置也不能自动代表本App当前 worker 设置。[M1]

官方 Mini15 所述 iPhone18 Pro Max 52 tokens/s、约3 GB内存时30 tokens/s是跨设备厂商数据；没有本机原始请求就不填入本机AB列。Mobi .5.11的最高5.9×/29.3×是具体内核优化，不能写成整体模型相同倍数加速。[M2–M3]

## 7. 证据范围与源码入口

以下索引区分历史实机测量、当前HOST测试和当前生产源码。原始运行记录留在私有验收资料中，本目录只公开脱敏汇总，不分发设备、任务、会话、账户或nonce标识。历史543/547/549/554/556/557数据均不自动成为558业务结果。

| 编号 | 公开阅读入口 / 范围 |
| --- | --- |
| E1 | 已保存的目标机硬件基线；第1节只披露机型和平台能力，不披露设备唯一标识 |
| E2 | 已保存的543 Qwen原请求；第2节列精确测量与未验证范围，该携程业务整体未通过 |
| E3 | 历史模型库存；只能支持当时文件存在和大小，不代替当前导入与完整哈希 |
| E4 | 547实际Mini15导入：29件6,825,993,673 B完整手机哈希/私有发布；这是资产证明。549及554已闭合结果分别保留，不升级为557成功 |
| E5 | [VALIDATION.md](VALIDATION.md)中的554实际完整JAR三组、552兼容继承、550背景历史资格、549历史业务与547历史矩阵，分别计数 |
| E6 | 547同任务Notally事实摘要：Qwen SHA256 b8e45bfff54fbfcd7fa782f471abeb65df3d7ffbc56d132cb1997d8c5fbb4199；Gemma 617187588e6c8c63cee3ebea271525cee8cd50fc3af20a2d76a5ad802c1d4a03；LFM3 98da33aceb32bbb3021cdab3581842790b42f49522c212043bf9cc382d33224e。只公开脱敏测量 |
| E7 | 547独立NPU日志结论摘要SHA256 15f8f1e54f1858a9f0aec914f55d54ff704751672e879742b6bb0fa04ea175a6；非逐算子独立测量 |
| S0 | [PUBLIC-SOURCE-MANIFEST.json](PUBLIC-SOURCE-MANIFEST.json)，当前公开源码精确清单 |
| S1 | [ModelProfile.java](source/src/org/trillionnium/hepta/local/ModelProfile.java) |
| S2 | [LocalRuntimeConfig.java](source/src/org/trillionnium/hepta/local/LocalRuntimeConfig.java) |
| S3 | [RuntimeInferenceAdapter.java](source/src/org/trillionnium/hepta/local/RuntimeInferenceAdapter.java) |
| S4 | [GeneralAppSession.java](source/src/org/trillionnium/hepta/local/GeneralAppSession.java) |
| S5 | [Mini5MoeModelDescriptor.java](source/src/org/trillionnium/hepta/local/Mini5MoeModelDescriptor.java) |
| S6 | [Mini5MoePins.java](source/src/org/trillionnium/hepta/local/Mini5MoePins.java) |
| S7 | [Mini5MoeRuntimePlan.java](source/src/org/trillionnium/hepta/local/Mini5MoeRuntimePlan.java) |

E5的实际547消费者回放包含182 grounding、7 shared-loader、11 caller组。显式synthetic协议和历史身份端口不是设备原生生成；它验证当前消费者与完整JAR的receipt parser，不证明Mini15手机业务通过。旧HOST helper内联常量造成的夹具失败已单独保留，最终配对使用实际547重新编译的同源helper。

## 8. 官方来源

- M1 — Mobiinfer 官方实现与按芯片区分的速度表：https://github.com/IPADS-SAI/Mobiinfer-Android
- M2 — Mobiinfer v0.5.11 发布说明、XML工具修复与内核优化：https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.5.11
- M3 — OpenBMB MiniCPM5-15B-A2.5B 原模型卡：https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B
- M4 — Mini15 LiteRT 文件、量化与转换说明：https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-LiteRT
- M5 — Mini15 LiteRT 官方部署与平台说明：https://github.com/OpenBMB/MiniCPM/blob/main/docs/deployment/minicpm5-15b-a2.5b/litert.md
- M6 — LiquidAI LFM3 官方介绍：https://huggingface.co/blog/liquidai/lfm3 ；Qualcomm GenieX平台与npu/hybrid区别：https://geniex.aihub.qualcomm.com/en/get-started/platforms ；当前SDK发布：https://github.com/qualcomm/GenieX/releases/tag/v0.13.0
- M7 — OpenBMB MiniCPM5-2B 标准Llama架构与XML工具调用：https://huggingface.co/openbmb/MiniCPM5-2B
- M8 — Microsoft Sico-GUI4B 官方模型卡：https://huggingface.co/microsoft/Sico-GUI-4B
- M9 — MobileAgent / GUI-Owl 官方项目：https://github.com/X-PLUG/MobileAgent
- M10 — 当前fraQtl模型发布者页面（其Gen5成绩不属本机）：https://huggingface.co/fraQtl/Qwen3.5-4B-NPU-GGUF
- M11 — Qualcomm SM8750 / 8 Elite产品页：https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform
- M12 — llama.cpp Hexagon地址窗口、共享DDR与分块实现：https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md

## 后续结果填写

后续仅将实际558的固定配置、原始 terminal/native/model receipt、目标核验、动作、冷/热状态和清理结果作为新的版本化记录补入本文件。推荐或实际选用 Qwen 不等于速度冠军；缺失字段保持未知，未执行业务保持pending。最终验收与保留方案生效前，不执行候选权重清理。

[E8] 554已有Note事实摘要：72,675 B，SHA-256 `0223983ebc3b329deeeed6523fadffe2712c4b969a935ddfd0da71be4b0cee9f`；原捕获索引75,903 B，SHA-256 `b11ba24832bb85f531d7dab1544f3bfc3e3cb5ebe4f3d5fcace8cb6754e9869e`。Qwen业务时点controller proof为28,584 B / `d5c74afccd8ff44fa5616d66dc34d02a1a545afc1cba291e5df1e57711c560fb`。公开摘要不分发设备、任务、笔记内容或会话标识。


## 较大 MoE：当前新增的固定源码研究

同为 SM8750 的作者设备已有 Qwen4 闪存流式 MoE 运行记录。先前三条实现的芯片、权重驻留、原始速度、MTP 验证和温控专家裁剪保留原研究结论；本轮另独立读取 Robinheqd 的 SM8750 HVX 引擎、MNN 官方 direct-Hexagon 后端文档，以及 Jimesarrice 的 SM8850 流式引擎固定版本，详见 [MOBILE-MOE-RESEARCH.zh.md](MOBILE-MOE-RESEARCH.zh.md)。该研究没有在 Razr 上新增模型执行；当前默认仍是本机已有554、556及557各自完整笔记闭环证据的 Qwen3.5-4B NPU 配置。后续替换依据是同任务正确性、持续资源占用和总完成时间。

[E9] 本次556独立事实：15,399 B / SHA-256 `61f1cd3e4b7e1c9faabe296f8bd9ff0c62e7d61a4fec07b5c0a5c47267959f1d`；脱敏字段见 [NOTE556-QWEN-FACTS.json](NOTE556-QWEN-FACTS.json)。原值保留，公开副本不含设备、任务、会话、笔记内容或私有文件路径。
