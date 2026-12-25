# 本地模型研究：589 当前结果与历史依据

当前安装版为589，默认基线为Qwen / NPU / 8192 / 4，Mini5为可选模型。**本版完整业务为3个案例 /2个App**：Qwen Notes、Qwen Calculator、Mini5 Notes。业务目标、原模型退出、目标资源清理和自身外层释放各自核对，不由模型声明完成替代。[Qwen Notes](PHONE-BUSINESS589-NOTES.json) · [Calculator](PHONE-BUSINESS589-CALCULATOR.json) · [Mini5 Notes](PHONE-BUSINESS589-MINI5-NOTES.json)

## 589短样本应如何比较

| 原Notes请求 | Qwen | Mini5 |
| --- | --- | --- |
| prompt / generated tokens | 191 /29 | 209 /29 |
| native TTFT | 本次摘要未补值，不用588数值替代 | 3000 ms |
| native decode | 约16.36796 tokens/s | 1811.272 ms，约16.01085 tokens/s |
| App模型准备 | 不从历史样本推定 | 12400.306610 ms |
| App请求提交至接受 | 不从历史样本推定 | 4923.552811 ms |

Mini5从准备开始至请求接受为17777.105827 ms，含453.246406 ms段间间隔；准备与请求两个活动段之和17323.859421 ms。它们不是完整笔记工具业务的端到端时长。两项任务文本、token长度、tokenizer和准备条件不同，不能从单次decode或表内空缺做优劣排名。

Qwen原回执报告HTP0和无自动CPU fallback。Mini5的ready含两个HTP sessions、目标arch79，runtime/manifest与原native回执相符；映射中同时有Hexagon、CPU和RPC库。没有独立PMU或逐算子利用率证明，不宣称全部计算只在NPU。

Mini5有56个原native采样，最小系统MemAvailable为2608390144 B，最大采样worker PSS为275403776 B。它们分别是系统余量和worker采样值，不是完整DSP、模型或整机峰值。GPU对照、功耗、温度、FPS、人工主屏并行、锁屏、USB/HOST断开仍未完成实测。

## 独立基准的当前证据层级

一批589 Qwen forward原App记录的8请求与4次正常模型关闭，已通过64份固定原件的实际文件别名/held-FD核验，沿原consumer/scorer评分：**格式8/8、精确参数6/8**。Notes、Product与只读类各自冷/热两次通过；航班冷/热两次城市和日期正确，但trip_type为“单程”、cabin为“经济舱”，不满足`one_way`/`economy`精确枚举合同。输出未派发给业务App，不据此改写真实商品数据错误或携程认证结果。

旧HOST observe来源路径拒绝、原STATE和过期scope保持；补采和评分未发新推理。这里只是一个模型、一个forward批次、四类原输入，完整32请求ABBA和跨模型排名尚未完成。HTP0来自软件回执，不是独立PMU证据。模型选择仍保Qwen默认、Mini5选项。原评分与完整验证口径见[VALIDATION.md](VALIDATION.md)。

588的两条Notes短测量属于历史，与589结果分开：[MODEL-NOTES588-MEASUREMENTS.json](MODEL-NOTES588-MEASUREMENTS.json)、[588实测补充](HISTORICAL588-PHONE-CHECKPOINT.md)。下文保留各原发布时点的研究和测量，不用旧“当前”叙述替代本节。[当前手机结果](PHONE-RESULTS.md) · [当前状态](STATUS.json)

## 以下完整保留此前发布时点的原文

以下 588/586 源码与旧诊断描述保留其历史时点；后续 588 完整案例见上方补充，不能用旧待验描述覆盖新增原件。

# razr 手机端模型与后台执行：技术选择

## 588 关闭链与研究边界

当前私有安装版为 **588**，保留原 Qwen NPU 配置。新增共享 force 路径以原 generation 身份和 pidfd 操作为基础，真实退出仍是清理条件；native warm 正常收尾在既定 SDK 清理与持久回执后明确退出。General UI 分开呈现已完成的业务目标和仍未闭合的模型退出，有限恢复不续原任务授权。

这些源码与实际完整 JAR 的 force14/37、UI7/13 已通过 HOST 资格；原 native12/114 只作已完成输入，未在公开构建重复。**本版手机关闭效果、新业务和新的匹配性能比较仍待测。** 不把 API 返回、native CLOSE/SDK 返回 0、JAR 全同或已安装等同于每次 worker 都已退出。

原 586 Notes 的 1 次 Qwen 请求、5 个工具输入和精确保存/列表/重开读回保留业务目标事实，当时原进程仍活及退出未知也继续保留。它不是模型质量失败证据，也不是整任务 PASS。582 的 Qwen 三请求与 Mini5 笔记仍有不同输入、prepare 和请求计时边界，不据单次 TPS 或不同 warm 状态排名。

[本版资格](HOST-QUALIFICATION588.json) · [native 来源](NATIVE-PROVENANCE.json) · [逐版本手机事实](PHONE-RESULTS.md)

## 以下为 586 及更早版本的保留记录

当前实际安装为 **586**；已记录一例携程端到端失败，结构化字段正确，但日历前最终读取拒绝，不能直接归因为模型或 NPU 失败。后续同版 Notes 的原业务终态已核实 1 次 Qwen 请求、5 个接受的工具输入，以及保存、列表、唯一重开后的标题与正文精确读回；业务目标与工具工作流均为 true。内部资源已释放，但限定只读诊断时原模型 worker 仍存活，整体仍为 CLEANUP_UNKNOWN，完整 PASS 为 0。native 已写 CLOSE 与 SDK 收尾返回 0 的原回执，不能替代进程退出证明或据此定位底层根因；NPU warm worker 退出链正在诊断和准备修复，不作模型质量或性能结论。当前没有新的匹配性能比较结论。582 的成绩为四个完整案例、两个 App；原 Qwen 三请求与 Mini5 笔记测量保留各自输入和计时边界。以下开篇 584 摘要及第 14 节 585 状态均为历史记录，未改写其原件。

研究日期：2026-12-22（America/New_York）。584 已正常安装，后台控制器已绑定实际安装身份并发布。Qwen3.5-4B Q4_0 / NPU / 8192 / 4 的配置与完整权重，以及偏好、无障碍、历史和归档保全通过；安装时主屏、外屏及业务输入均为 0。**本次归档尚未收录 584 完整业务或匹配比较成绩；582 的 3 个完整业务案例继续保留原执行版本。** 既有582的三请求测量见第12节，历史不同输入的TPS不合并排名。

正常安装与实际控制器发布已完成，摘要见 [PHONE-INSTALLATION584.json](PHONE-INSTALLATION584.json)。本次归档尚未收录匹配比较成绩；四类输入共32请求的合同见 [BENCHMARK584.md](BENCHMARK584.md)。

## 1. 硬件边界

目标设备实测为 SM8750 / Snapdragon 8 Elite，Android 16，16 GB 级内存；内核报告约 14.82 GiB 可管理物理内存。SM8750 与 Snapdragon 8 Elite Gen 5 的 SM8850 是不同芯片，不能套用后一代或 Snapdragon X 系列的性能指标。

Qualcomm 的 8 Elite 官方资料提供相对上一代 NPU 性能提升 45%、每瓦性能提升 45%，以及 INT4、INT8、INT16、FP16 支持。这不是“45 TOPS”的说明。应用中的真实速度还取决于模型算子、内存带宽、上下文、量化方式、热状态及初始化开销。

同 SoC 的公开测量论文在 OnePlus 13T 上列出 6 个 HVX 单元、1 个 HMX 单元与 8 MiB VTCM；它们是他机研究依据，不是本 razr 的独立硬件计数。论文中旧 GenieX 0.7 的 softmax/HMX 时间也不能当当前 0.13 的本机 benchmark。参见 [移动 NPU 测量论文](https://borowiecki.dev/pdf/2610.40039)。

- 官方产品页：https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform
- 官方 GenieX 芯片支持：https://geniex.aihub.qualcomm.com/en/get-started/platforms

## 2. 保留的比较路线

| 路线 | 实际候选 | 用途和评判标准 |
| --- | --- | --- |
| Hexagon NPU | Qwen3.5-4B Q4_0 / GenieX 0.13.0 / HTP0 | 中文指令与短结构化工具调用基线；看正确完成、冷启动总时间、内存以及任务结束后释放。 |
| Hexagon NPU 轻量路线 | LFM3-1.7B QAD Q4_0 / GenieX 0.13.0 / HTP0 | 简短明确的工具任务；本机已完成备忘录创建和重新打开，复杂多步能力需独立验证。 |
| Adreno GPU | Gemma 4 E2B / LiteRT-LM 0.21.0 / 4K | 同类任务的 GPU 对照；模型准备时间必须计入冷启动，不能只比较生成阶段。 |
| 更大稀疏模型 | MiniCPM5 15B-A2.5B / Q3K compact / 本次固定的 MobiInfer 隔离 worker | 15B 总参数、约 2.5B 激活参数；检验手机上的实际载入、工具选择、多轮状态、内存与完整任务。 |

模型“能加载”“生成了 JSON”“业务完成”是不同验收项。默认模型应优先通过真实本地任务与后台隔离，再比较延迟和资源。多轮通用工具任务与单次模型提出 typed tool、由手机执行器完成动作的任务，协议不同；速度结果必须附任务轮数。

当前建议配置为 Qwen3.5-4B Q4_0、NPU/HTP0、8192 context、4 threads，temperature 0、top_p 1、top_k 1、seed 42，关闭额外思考输出。固定权重为 2,583,221,408 B，SHA-256 298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb。该配置在正常升级中保全；579 的历史本地请求与完整笔记结果在第 10 节，582 的真实三请求测量在第 12 节分列。

单 token 解码速度不等于用户等待时间。应记录模型文件校验、引擎创建、首 token、prefill、decode、模型总时间、工具执行和最终结果重新读取时间。MemAvailable 的前后值不是内存峰值，也不是 NPU 专属占用。

## 3. 如何使用 Hexagon

GenieX 的 llama_cpp 后端支持 Hexagon HTP、Adreno OpenCL 和 CPU。显式选择 HTP0 后仍应保留原生初始化与层分配日志，不能把 UI 中的 NPU 选项当作独立硬件测量。

本轮已配置的 Qwen 路线使用 MM_SELECT=2、MM_FWHT=0、FA_SELECT=2，在插件注册前设置并读取结果。它选择 FP16 HMX 矩阵和注意力计算路径；模型权重仍然是原始 GGUF Q4_0，不能称为“FP16 全权重模型”。

上游默认 W8A8 HMX（MM_SELECT=3），FWHT 与 attention 还有独立开关。M<=4 的矩阵批次使用 HVX，因此 HMX 参数主要影响 prompt evaluation。不能根据开关名称推断逐 token 解码必然更快。若继续比较 FP16 与 W8A8，应固定模型、上下文、attention 配置、输入、温度及完整工具成功标准。

2026-12-21 发布的 GenieX 0.14.0 修复了 DFlash 草稿模型载入、部分 HTP 大模型内存路径、KV prefix shift 和 Adreno Q6_K 路径等问题。“默认四 NSP”属于 SA8797P 配置，不等于这台 SM8750 手机获得四个可用 NPU 会话。新版发布记录构成评估依据，不能代替本机兼容性测试；当前已验证运行库不因版本号更新而自动替换。

- 运行时说明：https://github.com/qualcomm/GenieX/blob/main/sdk/plugins/llama_cpp/README.md
- 配置 API：https://github.com/qualcomm/GenieX/blob/main/sdk/include/geniex.h
- 0.14.0 发布记录：https://github.com/qualcomm/GenieX/releases/tag/v0.14.0

## 4. 更大的 MoE 为什么可尝试，又为什么不是免费扩容

MiniCPM5 的稀疏路由降低每 token 计算量，但没有消除全部专家权重的存储需求。这个模型有 28 层，第一层 dense，后面 27 层各含 160 个路由专家，每 token 选择 16 个并使用共享专家。

本轮 compact 方案包含 29 个文件，总计 6,825,993,673 字节，约 6.36 GiB。完整模型仍需持久保存；运行时通过专家缓存和调度控制工作集。dense 权重、KV cache、模型运行库、Android、目标 App、虚拟屏以及临时 buffer 都需另计，不能只拿“2.5B 激活参数”计算内存。8K FP16 KV 的静态预算约 224 MiB；实际峰值与专家缓存命中应由手机测试给出。

更大的 35B 稀疏模型可以采用专家流式读取，但文件超过可管理物理内存时，存储延迟、缓存抖动和多轮首次访问会成为风险。历史曾有旧 35B 包约 16.55 GiB，因此不能因为激活参数少就认定它比 4B 模型更适合日常手机操作。

OpenBMB 的官方 MiniCPM5 15B LiteRT 包是另一条路线：官方文档明确面向桌面/服务器，而非手机。这些包的 INT4、mixed、INT8 大小分别约 7.58、8.28、15.08 GB；报告中的 Apple M5 GPU 速度不能转述为本机 Adreno 速度。LiteRT INT4 的官方质量结果也只适用于该量化转换，不能直接当作本轮 GGUF Q3K 的质量测量。

- 模型卡：https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-LiteRT
- 官方桌面部署边界：https://github.com/OpenBMB/MiniCPM/blob/main/docs/deployment/minicpm5-15b-a2.5b/litert.md
- Android 运行时源：https://github.com/IPADS-SAI/Mobiinfer-Android

### 有实测报告的闪存专家路线

[hexqwen 状态页](https://github.com/MrOplus/hexqwen/blob/main/docs/STATUS.md) 标为 2026-12-10：Qwen4-35B-A3B IQ2_S 为 13.4 GB 权重加 21.8 GB n-gram 表，以 LRU、O_DIRECT 和跨层预取安排工作集。作者的 S24 Ultra 冷却后 128-token 生成约 9 token/s，256-token 持续约 7.4；S26 Ultra / Elite Gen 5 约 9.6/8.8。CPU、NPU、GPU 分工及散热条件不可省略；这是作者设备的结果，不是 razr。其 MTP 在手机反而较慢（约 6–7.6），说明推测解码并非必然收益。架构见 [作者 README](https://github.com/MrOplus/hexqwen/blob/main/README.md)。

[BigMoeOnEdge](https://github.com/Helldez/BigMoeOnEdge) 作者报告 12 GB Android 设备上 35B 约 5–6、125B 约 2–4、284B 约 1 token/s，后两者磁盘约 80/91 GB。该页手机架构图明确是设计预览，不可用图证明实际 NPU 执行。本轮没有下载或复现这些模型。

Qwen4 官方模型卡的核心约 35B，另有约 20B PLE/n-gram 和约 2B MTP，总量约 57B，不能只按 3B 活跃量计算持久存储。参见 [官方模型卡](https://huggingface.co/Qwen/Qwen4-35B-A3B)。

## 5. 后台隔离和携程任务复用

指定 launchDisplayId 只指定启动显示，不能单独证明 Android 没有复用已有任务。组件的 launchMode、task affinity、Intent flags、用户资料和已有 task 都参与启动决策。只要启动复用了用户主屏任务，后续输入、截图或返回操作就可能影响用户正在使用的页面。

当前架构按明确选择的工作资料实例启动，在归属明确的独立虚拟显示执行；校验实际用户、UID、组件、task、window、display 及活跃目标。捕获和输入绑定同一轮当前页面，结束时只清理本次拥有的任务和显示。个人资料中的同名 App 不应被自动迁移、关闭或清数据。

工作资料与个人资料数据隔离：后台购物、航班等依赖相应资料实例中的账号和网络状态。手机本地模型无需外部推理服务，不意味着航空公司与商城数据可以离线获取。

新 Android ComputerControl/VirtualDeviceManager 接口有 OEM 配置、预装组件、agent 与目标 App allowlist、目标同意以及 Assistant 角色等条件。Android 16 版本号本身不足以证明这些条件满足，不能用该接口存在作为任意 App 可后台运行的保证。

- VirtualDeviceManager 官方条件：https://developer.android.com/reference/android/companion/virtual/VirtualDeviceManager
- Android 多显示活动启动：https://source.android.com/docs/core/display/multi_display/activity-launch

## 6. 产品运行和验收

普通手机界面提供本地模型设置、工作资料目标选择和开始任务入口。HOST 创建的外层虚拟屏用于在不操作物理屏的条件下测试该界面；它不能单独证明产品每次任务都依赖电脑。

当前直接后台路径需要手机上的 root 后台权限、可用的无障碍读取与启用/解锁的工作资料。初次配置、模型导入、拔线后继续运行、重启后的恢复是不同条件，应分别报告。一次 HOST 静默时段不等于完成物理拔线或重启测试。

最终验收至少区分：

1. 本地推理后提出正确工具及参数。
2. 手机执行器在拥有的虚拟显示中执行。
3. 从当前 App 页面重新读取真实结果，笔记需离开后重新打开核对。
4. 任务和模型资源结束、没有遗留本次拥有的活动。
5. 主屏及外屏没有被测试操作，其他用户任务未被修改。

真实订单、支付、验证码、登录和系统权限请求有各自的当前状态及用户授权边界，不能靠跳过确认把测试写成成功。清理应在最终方案和依赖清单明确后执行：保留最终源码、必要运行库/工具链及所选模型的一份物理副本；删除经核验无活跃依赖的派生构建和失败实验。


## 7. 547 历史手机记录与选择依据

以下记录来自实际安装的 547 版，保留其原版本与测量范围。551 随后已安装、发布控制器并保存过模型设置，但没有业务 Start；554、557、558 的任务分别记录。当前公开源码和已核安装为 584，既有完整业务仍按 582 及更早版本保留；579 与 581 r2 保留其原发布阶段记录，582 新业务见第 12 节，完整阶段见 STATUS.json。下表速度、准备时间、任务轮数和输入长度不同，不能据此构造统一性能排名。

| 模型和路径 | 已观测业务结果 | 原生生成记录 | 范围 |
| --- | --- | --- | --- |
| Qwen3.5-4B / HTP0 | 备忘录保存后离开，再重新打开核对标题和正文通过 | 30 输出 token；16.3881 token/s；首 token 0.570011 秒 | 手机任务中模型部分约 12.933 秒，包含初始化；模型请求到重新打开读取约 20.682 秒 |
| Gemma 4 E2B / GPU | 同类备忘录完整流程通过 | 45 输出 token；28.009 token/s；原生推理 1.750 秒 | 模型准备约 9.106 秒另计；没有独立 GPU 硬件计数器证明 |
| LFM3-1.7B QAD / HTP0 | 同类备忘录完整流程通过 | 37 输出 token；42.457 token/s；首 token 0.196836 秒 | 该模型调用总计约 5.745 秒，包含加载等开销；没有统一冷启动对照试验 |
| MiniCPM5 15B-A2.5B compact / MobiInfer | 实际完成两轮本地模型请求；原547的备忘录状态链拒绝了第二轮工具输入，业务未完成 | 第1轮2088输入/95输出，decode阶段约12.654 token/s，首token15.056秒；第2轮1870输入/124输出，约15.916 token/s，首token10.138秒 | 新增Mini5的运行配置此前没有进入Notally新建状态记录；551修复该入口，不能把HOST回归记成真机成功 |

Mini5 的 29 个文件已完成手机私有目录校验。实际 worker 完成两个请求并退出0，任务结束后拥有的虚拟显示和worker已释放。冷启动从 before_launch 到 ready 为12.431秒；这不是完整业务时延。两轮均未复用 prompt cache。

Mini5 运行时报告 Hexagon v79、两个HTP会话、120个专家缓存槽和12个预取槽；其内存规划估算为6,717,949,824字节。App取样的最低内核可用内存约2.808 GB，native独立取样最低可用约2.812 GB。子进程PSS不包含全部DSP内存，映射记录也不等于分配量，所以这些值不是完整RAM峰值测量。这里确认的是本地执行与记录到的运行配置，未把配置选择等同于独立硬件计数器验证。

选择默认模型应先看完整任务通过率。当前证据支持保留Qwen路线作为中文工具任务的基线、LFM作为轻量任务候选，Mini5作为已实际运行的更大MoE路线；最终默认值以实际最终安装版本的业务复测为准。不会因为模型总参数更大，就自动取代已经完成任务的较小模型。

### 更新到本次检索的模型卡

- Qwen3.5-4B 官方模型卡列出工具调用与Agent接入方式：https://huggingface.co/Qwen/Qwen3.5-4B
- LFM3-1.7B 官方定位为本地Agent、工具调用和结构化输出；同时明确不建议把这个小模型用于复杂多步推理：https://huggingface.co/LiquidAI/LFM3-1.7B
- Gemma 4 E2B 属于面向手机的密集架构，E2B是有效规模名称，不能将它描述成2B总权重或MoE：https://huggingface.co/google/gemma-4-E2B-it
- MiniCPM5 的15B总参数、2.5B激活参数、160专家/选16及共享专家来自官方模型卡：https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B
- Qwen4-35B-A3B 的llama.cpp官方转换包含额外PLE表，Q4_K_M约32.9 GB；约1.09 GB的MTP文件只是草稿侧文件，不是完整语言模型。PLE懒加载能减少驻留，但不消除主模型、专家和存储需求；本机尚未验证这条路线：https://huggingface.co/ggml-org/Qwen4-35B-A3B-GGUF

## 8. 549 的独立历史对照

这组记录不是上述 547 的续接，也不替代后续版本的独立验收。每行使用各自原 task、owner、模型事件和独立读回；提示长度、运行时和缓存状态不同，不能当作统一性能排名。

| 模型 / 路径 | 原任务结果 | 原计时范围 |
| --- | --- | --- |
| Qwen3.5-4B Q4_0 / NPU，R2 | 1 次模型回合、5 动作；App、工作流及 HOST 最终读回通过 | native 16.689 s，其中创建 8.723 s、核对 3.583 s、生成 3.720 s；200 入 / 54 出；TTFT 0.580 s；decode 16.697 token/s；任务到最终读回 26.784 s |
| LFM3-1.7B / NPU | 1 回合、5 动作；App 与 HOST 通过 | native 5.056 s，创建 2.685 s、核对 0.828 s、生成 1.279 s；203 / 44 token；TTFT 0.194 s；decode 40.536 token/s |
| Gemma 4 E2B / LiteRT GPU，4096 / 4 | App 与 HOST 通过；退出依据真实 Binder 生命周期，exit_code 为 null | 准备 9.806 s；模块 total 6.555 s；推理 1.989 s；实际 native 135 / 52 token；28.168 output token/s |
| MiniCPM-V 4.7 35B-A3B / LES | App 原终态有 5 动作和目标成功；HOST 因当时安装身份不匹配拒绝，因此不算完整业务验收 | 准备 31.560 s、推理回调 10.898 s，合计 42.859 s；1.66 GB base GGUF 不是完整模型包 |
| MiniCPM5 15B-A2.5B / NPU MoE | 推理完成；1 回合、0 动作、partial，目标未完成；模型误读权限/进度字段 | 准备 12.304 s；2121 / 134 token；TTFT 15.279 s；prompt 15.256 s、decode 8.019 s |

Qwen R1 的 App 目标成功但 HOST owner 校验拒绝，不能与 R2 拼成一次成功记录。Qwen、LFM 的 runtime 声明 HTP0 / automatic_cpu_fallback=false，不等于独立硬件计数器已经证明全算子 NPU 执行。Gemma 的 RSS 不是 GPU 独占显存或完整峰值。MiniCPM-V 4.7 未取得完整 native 原始正文的字段仍保持未知，不用其它模型的数值补齐。

554 新增 Mini15 Note 历史、保存及回读核对；其第一轮笔记 prompt 与 551 相同。实际 554 Mini5 后续为 6 轮、5 个 generic 输入：创建、标题、正文进度为真，离开和重开为假，业务未完成。模型自述“已保存”不是保存证据；cleanup 已通过。

默认选择仍先看当前版本的业务成功。Qwen 的中文结构化工具任务、LFM 的较短等待和 Gemma 的现有 GPU 路径各有依据。Mini5 后来在实际 558 完成了独立笔记任务，见第 11 节；这不改写上述 547、549、554 的失败，也不以 native inference_complete 代替业务证据。

## 9. 最新技术：可研究的收益与尚未集成的部分

### Tandem 的 v79 优化

Tandem 作者在 OnePlus 13T / SM8750 / v79 上使用其微调 Qwen3.5-4B Q4_K_M 和指定 agent 轨迹，报告文本延迟降低约 30%、图像约 16%、能耗约 33%。这些是作者设备、模型与轨迹的结果，尚不是本机测量。其路径包括可回滚的 recurrent state、agent 轨迹 checkpoint、推测验证、裁剪 MTP、DMA/内核及功耗管理。

当前已核的本机 GenieX 0.13 worker 在每回合调用 geniex_llm_reset。保存的 first-token checkpoint 用于测量，不是跨回合推理状态复用。C ABI 已有 speculative 及 KV 接口，但实际 worker 的配置没有启用该路径。模型/词表可在同一个拥有者任务内复用；完整权重核对按拥有者 generation 进行，不能把优化误描述成“删掉每轮完整 hash”。

因此需要分别实现状态保存/回滚、draft 配置与一致性验证，并核对实际 HTP/GGML 内核。不能直接给 C API worker 填入 llama-server 命令行参数，也不能把预编译库字符串中找不到某个选项当作缺少全部优化的证明。历史 579 保留与实际 566/570 相同的全部 71 个 native 库；582 继续保留这 71 个库，仅额外被动打包两个 Mini47 维护助手，未改变模型后端。尚无本机 Tandem 收益证明。

当前 Qwen 集成是文本/AX profile，没有准入视觉 projector。作者的截图任务收益不能直接套到此模式。

- 作者论文及实现：https://github.com/flyingdoog/tandem

### 截图 GUI 模型

Microsoft Sico-GUI-4B 基于 Qwen3.5-4B，官方报告 AndroidWorld 的 116 任务、三次评测平均 54.3%，对应基线 37.4%。这是官方基准范围，不是这台 razr 或中国原生 App 的实测。它需要模型规定的视觉输入、projector、提示和 0–1000 坐标映射；不能通过替换文本权重文件获得完整视觉操作能力。

实际 558 与历史 579 源码的 ModelProfile 和协议已有 Sico-GUI 4B/2B、GUI-Owl 4B/2B 接入；尚无本机完整业务验收，不能说已经通过，也不能说完全未集成。AX 读取不代表任意 Canvas、图片或未暴露可访问性节点的界面已可操作。

- Sico-GUI-4B：https://huggingface.co/microsoft/Sico-GUI-4B
- GUI-Owl-1.5-4B：https://huggingface.co/mPLUG/GUI-Owl-1.5-4B-Instruct

### API 优先的端侧 agent

Qualcomm Device API Agent / FireAnt 使用 Qwen3-4B LoRA 与 GenieX NPU 展示 API 优先工具路线，可减少一些 GUI 往返。公开实验硬件是 SM8850 / 8 Elite Gen 5，不能作为 SM8750 的性能数字。其 Portable Action Layer 面向明确可用的 Android/官方 API，不授予第三方应用任意内部接口。

对本机可采用的原则是：已存在且有明确调用权限的系统或应用接口优先；其它动作继续依靠真实 UI、精确目标和结果回读。不能把官方 API 示例当作所有第三方 App 都能直接调用的证明。

- 官方项目：https://qualcomm-ai-research.github.io/device-api-agent/

### 其它较大 MoE

GPT-OSS-20B 约 21B 总参数、3.6B 活跃，官方 MXFP4 的通用 16 GB 部署说明不等于本机当时约 9.5 GB 可用内存已经够用，还涉及 Harmony、后端和 KV 工作区。GLM-4.7-Flash 为 30B-A3B，活跃参数同样不会消除完整权重、专家读取和后端成本。两条路线尚无本机完整任务验收，不用于替换当前候选。

- GPT-OSS 官方说明：https://openai.com/index/introducing-gpt-oss/
- GPT-OSS-20B 模型卡：https://huggingface.co/openai/gpt-oss-20b
- GLM-4.7-Flash 模型卡：https://huggingface.co/zai-org/GLM-4.7-Flash/blob/main/README.md

本机已有更直接的 15B 和 35B MoE 运行记录。下一步判断应比较当前真实业务完成率、端到端延迟、前台响应、存储读取、热状态和资源回收；小模型一次正确完成工具任务可能优于更大模型多次试错。

## 10. 579 历史测量与 581 r2 发布快照

本节保留原发布时点的事实：581 r2 当时已完成完整构建、HOST 资格、公开重建及唯一签名，尚未安装，手机记录为 579。随后已正常升级并发布 582；该版新业务和测量在第 12 节。581 r2 的原 HOST 修复不转记为新版手机通过；582 吸收其中的商品加载、礼貌只读、UI 排布与历史诊断，启动根仍保留 [1]，另采用完整通讯录两根协议与更严格未启动模型合同，没有合入孤立 [0,1] 放宽。业务见 [PHONE-RESULTS.md](PHONE-RESULTS.md)，逐包范围见 [APP-COVERAGE.md](APP-COVERAGE.md)。

579 明确命名的自然笔记已由同一任务 29 独立原件全链验证：1 次模型请求、5 子动作，保存→列表→重开逐字核对，0 物理输入。原 collector 的引号语法失败与旧 STATE 保留；补充 reader 和只读原件补取没有重做业务。完整验收原件为 36,786 B / d807465482cf0d0ca034db8f374e1e06c71747353f1a4d5849bdd76349582b58。

| 历史实际 579 Qwen 请求 | 原指标与边界 |
| --- | --- |
| 模型 / 配置 | Qwen3.5-4B Q4_0，GenieX 0.13，HTP0，8192 context，4 threads |
| prompt / output | 188 / 26 tokens |
| TTFT | 504,358 微秒 |
| prefill / decode | 447.6958 / 16.35434 token/s |
| hash / create / generate | 3,660.767 / 9,029.075 / 2,010.905 ms，分别保留 |
| App 请求耗时 | 18,764 ms，仅模型请求；调用至 callback 18,770 ms |
| UI 观察区间 | workflow 至重开 editor 8,116 ms；journal 创建至独立末图 29,711 ms，均不是另造整任务墙钟 |
| 系统 MemAvailable | 9,245,286,400→5,568,290,816 B，两样本，不是进程峰值 |
| 退出 / fallback | 后续同 generation 真实退出 0、cleanup known；automatic CPU fallback=false |
| 未测量项 | 完整 peak RSS/PSS、DSP 独立硬件计数、全流量抓包 |

指标原汇总 8,051 B / 4c3759ffec0abbafd526d927501a6e8b220b31d1eb72ad1bbc65f5493f75c13b。HTP0 是选择与 SDK 回读，hardware independently verified 仍为 false；request_completed 收据当时 warm worker 尚在，之后的真实退出另有原件，不混为同一时点。

原生字段 production_agent_ready=false、phone_actions_supported_by_engine=false、production_receipt=false 描述底层生成器不持有手机工具权限、不单独出具业务证明；App owner 层另行验证模型、子动作、独立读回与清理。不能据这些字段否定已完整闭合的 579 笔记，也不能凭模型自述认业务成功。完整手机链见 [ARCHITECTURE.md](ARCHITECTURE.md)。

579 无 App 名请求确由模型选中 NotallyX，但业务动作前历史保护拒绝；携程日期与 query 曾实际执行，后停登录页；小米搜索三输入接受后仍 loading；通讯录专用域有实际启动与清理失败。这些不计业务 PASS。游客入口待实测，不能从单次登录页推断所有携程搜索强制登录。

Qwen 是本机当前有完整任务依据的基线，不是全球最好。558 的 Qwen/Mini5 各一次成功仍为独立历史样本；提示、输出和准备时间不同，不能组成公平全模型排名。Sico/GUI-Owl profile 已有源码与协议但没有完整业务资格。本轮没有增加模型下载或新 benchmark。

### 后端与较大模型最新边界

实际 GenieX 仍是 0.13 与显式 MM2。0.14.0 的 DFlash 草稿载入、PLE 移出 HTP host buffer、大模型 IQ8 跨四 HTP sessions、SA8797P 默认四 NSP 是上游新能力，不代表本机已升级。Q4_0 存储、MM2 FP16 HMX 计算和最新默认 MM3/W8A8 是不同维度。

Qwen 官方目录列出 Qwen4-35B-A3B，含 PLE 总规模约 57B，不能由此推出同系列小 4B 新版。MobiInfer 当前上游的较大 MoE 包随量化显著变化，例如 Qwen3.5-35B 的 Q2_K、Q3_K_M、Q4_K_M 约 14.9、20.2、24.9 GB。上游支持不代表当前固定运行库和本机业务资格已采用。

LFM2.5-8B-A1B 官方卡标注 8.3B 总参数、1.5B 激活、128K，是 text-only reasoning 模型。型号 A1B 不是精确 1.0B 激活量。未来接入须保留 reasoning→tool 分段，不能直接套用 Qwen no-thinking JSON 流；作者 DSpark328M 约 2.5 倍是其 SGLang 结果，非本机 NPU。该模型尚无本机完整验收。

- Qwen 官方目录：https://huggingface.co/Qwen/models
- Liquid 模型卡：https://huggingface.co/LiquidAI/LFM2.5-8B-A1B
- Liquid 发布：https://www.liquid.ai/blog/lfm2-5-8b-a1b
- MobiInfer 上游：https://github.com/IPADS-SAI/Mobiinfer-Android
- GenieX 发布：https://github.com/qualcomm/GenieX/releases/tag/v0.14.0

上游出现晚于用户日期 2026-12-22 的发布条目时，不用它解释当前安装或触发换库；MobiInfer 路线按已固定的实际 worker/原生清单记账。

此次文档核对没有下载模型、编译后端或新增手机试验。继续比较时应先看同一真实任务的正确完成与完整收尾，再报告延迟、内存和前台影响。


## 11. 实际 558：Qwen 与 Mini5 的同类笔记结果

原件来自同一已安装 558 APK，目标笔记包实际为 **com.philkes.notallyx（NotallyX）**。两个独立任务均为 **1 次真实模型决策、5 次 accepted 工具输入**，完成保存、离开列表、重新打开及标题/正文精确核对；没有使用外部模型或物理屏输入，两个模型进程退出均有原记录。笔记正文相同，标题不同。每个模型只取一次，提示、tokenizer 和生成上限并不相同，不能算受控性能排名。

| 指标 | Qwen3.5-4B Q4_0 / HTP0 | Mini5 15B-A2.5B compact / NPU MoE |
|---|---:|---:|
| 业务结果 | 完整通过 | 完整通过 |
| 输入 / 输出 token | 214 / 41 | 240 / 42 |
| 首 token | 576.948 ms | 3,122 ms |
| decode | 原记录 16.40676 token/s | 42 token / 2.354999 s，计算约 17.83440 token/s |
| 其它计时 | App 请求 17,412 ms | 准备 12,439 ms；prompt 3,115.952 ms，均单独记录 |
| 运行前系统 MemAvailable | 9,385,807,872 B | 9,461,923,840 B |
| 模型 ready 后系统 MemAvailable | 本组没有同名采样，不补造 | 3,076,874,240 B |
| 运行后系统 MemAvailable | 5,680,496,640 B | 2,995,027,968 B |
| 完整 RAM 峰值 / DSP 归因 | 未测 | 未测 |

Mini5 的 57 个系统采样中最低 MemAvailable 为 2,739,036,160 B。子进程 PSS 最大 209,458,176 B 只覆盖该统计口径，不是完整模型、DSP 或总 RAM 占用。系统可用内存下降也不能精确归因给单一模型。Qwen 的 HTP0 配置不替代独立硬件计数器验证。

本机建议基线仍为 Qwen：已有较广工具覆盖，存储与本次观察到的系统内存压力更小、首 token 更短。Mini5 现在已有可复现的完整笔记成功记录，应保留其代码和证据，但一次 decode 较快不能证明整体任务更快或所有工具更准确。早期 554 的“已保存”自述及 leave/reopen=false 保持失败，未因 558 成功而改写。

去标识原件映射见 [PHONE-MODEL-COMPARISON558.json](PHONE-MODEL-COMPARISON558.json)，其来源报告为 4,575 字节 / dbe4898c6e167d3eab306f6b64d38972efba53fcef23eb02992ba3154d200d68。这里只发布数值、范围和 SHA，不发布手机私有路径、任务 ID 或笔记原文。

### 本地执行证据与尚未测量的边界

554 的原 App 收据记录直接启动本地 runner，使用上述固定 GGUF、HTP0 和本地 stdin/stdout RUN/CLOSE 协议；RuntimeInferenceAdapter→EngineInferenceAdapter→LocalModelEngine 调用链没有云 provider 切换。原请求完成、自动 CPU fallback=false，模型和资源生命周期有自己的收据。这是该历史任务的本地执行证据，不是新的 579 模型测试。

原 native 内容嵌入 App 收据，本次没有把它冒充独立读取的另一原件；hardware_execution_independently_verified=false 仍保留。没有全流量抓包或覆盖全部 root worker 的网络隔离证明，APK 无 INTERNET 权限只作附加证据，不推出整台手机绝无外发。购物、航班目标 App 自身仍需正常联网。

去标识证据汇总为 18,144 B / 17ea916cb809161092e91789bca35b2a8862f85d887338fe66fda6f28c31e9cd；554 原 App 收据为 14,204 B / 84dfb776fe2c36b4139786f206488e1c729530be846b3d2557a63cd302b25e67。只公开统计和散列，不公开随机安装路径、原 task/request 或进程标识。

### 后续修复所依据的真实失败

558 的航班任务停在日期输入前：Toast 与圆角区域变化先后使用了共享复读位，query 未接受；不能说这次已经到登录页，也不能据此要求关闭用户主屏携程。后续阶段复读与固定圆角域保留完整 AX/OCR、年份、日期、价格和按钮检查；输入次数与原总时限不增加。

566 的未加引号笔记请求中，模型正确选择新建，但共享解析器未识别完整标题/正文写入。579 的两源修复已用原 owner、原 AX 与完整生产 JAR 回放，后续命名自然笔记手机全链通过见第 10 节；旧失败保留。另一条 566 笔记任务的历史变化失败不能据缺少完整 baseline 的摘要归因到某一任务；其资源恢复与业务失败分开保存。

### 此前已完成的 HOST 清理

| 原实际范围 | 原件报告的分配量 | 原件范围 |
| --- | ---: | --- |
| 36 组旧 classes/cache | 672,563,200 B | 74,334 文件、404 空目录 |
| 不采用的 HOST Mini5 权重 | 6,825,967,616 B | 56 个 alias、28 个物理 inode；manifest/源码/原生库保留 |
| 559/560 四组派生构建 | 204,271,616 B | 4,850 文件、24 空目录；JAR、aligned APK 与源保留 |
| 556/557/567/569 八组裸 classes/dex | 117,559,296 B | 9,639 文件、52 空目录；canonical JAR/APK、源和 fixture 保留 |
| NDK 冗余压缩包及失败提取 | 854,720,512 B | 4 文件、6 空目录；实际最小工具链与六项保留件核验 |
| 六组旧公开构建生成物 | 文件 1,155,411,968 B，目录 1,101,824 B | 12,040 文件、66 空目录；原源码与结果/log保留，当前 579/581 未删 |

以下累计仅属于本节此前原回执，不与后续 582 独立清理合加。按各原回执口径累计 9,831,596,032 B；不同时间的文件系统 available 增量合计 9,725,612,032 B。两者分列，均不是排他物理 extent 测量，available 还可包含并行写入影响。此前已缺失的旧 35B 权重不计作本轮释放。

完整 r4 索引为 17,681 B / 49e3974fe4d78f1245d187e52ea125f1fdc1ac46118d2ae166c18df7424fda02；各次执行的文件分配量与目录分配量按原口径分列。手机其他模型删除仍是计划、未执行；不能把 HOST 释放量写成手机释放量。

最后还须按实际 controller 运行读取集合收敛依赖。保留最终源码、独立构建入口、必要工具/运行库、采用中的模型与小型原回执；在证明入口不再读取之前，不以“旧目录”之名删除必要 verifier、helper 或资格输入。真实失败记录也不因清理改成通过。

## 12. 实际 582：Qwen 两项任务与三次请求

582 已签名、正常安装并发布当前控制器。已核验的完整业务为 **4 个案例、2 个 App**：Qwen 明确命名与无 App 名 NotallyX 笔记、Mini5 命名 NotallyX 笔记，以及 Qwen 自动选择计算器完成 731 × 29。三项笔记各有保存、列表、重开和独立读回证据；计算器从实际页面读到 21,199。原文标题中包含旧版本数字，不改变实际 APK 的 582 身份。

下表只测量其中**本方命名笔记和计算器两项任务**，共 3 次真实 Qwen 请求，没有将第三项独立无名笔记加入同一性能样本。Qwen3.5-4B Q4_0，NPU / HTP0，8192 context，4 threads。命名笔记为 1 次业务模型请求、5 个接受的工具动作；计算器为 1 次路由请求、1 次业务请求、8 个接受的工具动作。两项任务的内层清理与自身外层释放均通过，主屏和外屏输入为 0。

| 582 请求 | 输入 / 输出 token | 首 token ms | prompt ms | decode ms | decode token/s | native 请求 ms | App 请求 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 命名笔记业务 | 188 / 26 | 339.027 | 249.505 | 1,635.744 | 15.89490776 | 13,622.927 | 16,470 |
| 计算器路由，新建 worker | 1,873 / 106 | 2,199.537 | 2,197.949 | 6,299.289 | 16.82729591 | 19,891.159 | 19,948 |
| 计算器业务，同 worker 第二次请求 | 960 / 52 | 1,106.709 | 1,102.232 | 3,548.112 | 14.65568167 | 4,673.326 | 4,696 |

计算器两次 App 模型请求之和为 24,644 ms，**不是端到端 UI 任务时长**。第二次请求复用同一个 warm worker，没有重复模型 hash/create；不能把它当另一次冷启动。首 token、prompt/decode、native 请求和 App 请求使用不同计时边界，各自保留。独立 `model_prepare` 测量缺失，保持 null，不从总时长倒推。

| 系统快照 | 请求前 MemAvailable B | 请求后 MemAvailable B |
| --- | ---: | ---: |
| 命名笔记 | 8,506,101,760 | 4,739,158,016 |
| 计算器路由 | 8,593,645,568 | 4,909,969,408 |
| 计算器业务 | 4,598,902,784 | 4,624,498,688 |

MemAvailable 是共享整机内存快照，不是模型分配量、进程峰值或 DSP 峰值。实际收据记录 HTP0、无自动 CPU fallback 和运行时选择验证，但没有独立硬件计数器证明。请求的 `sustained_high_performance` 模式不是功耗测量。本组未测功耗、温度或物理 UI FPS；Mini5 同版笔记样本单列于下节；提示和计时边界不同，仍没有跨模型、跨 tokenizer 的单次 TPS 排名。

### 实际 582：Mini5 笔记单项测量

Mini5 在 NPU / 8192 context / 4 threads 下，1 次模型决策、5 个逻辑工具动作完成保存、列表与重开核对；模型退出码 0，业务清理和自身外层释放通过。标题与 Qwen 不同，系统提示和 tokenizer 也不同，不是逐字相同 prompt 的匹配比较。

| 指标 | 实际值 |
| --- | ---: |
| 输入 / 输出 token | 203 / 26 |
| TTFT | 3,118 ms |
| Prompt / Decode | 3,110.814 / 1,744.445 ms |
| 生成速度（26 ÷ 1.744445 推导） | 14.904454 token/s |
| 独立模型预准备 | 11,959.521141 ms |
| 请求提交至 App 接纳 | 5,000.021248 ms |
| 准备提交至模型回调 | 17,459 ms |
| 系统 MemAvailable 首 / 末 | 8,800,260,096 / 4,309,348,352 B |
| 系统 MemAvailable 样本最小值 | 2,699,796,480 B |
| 子进程 PSS 样本最大值 | 118,734,848 B |

约 5 秒的请求不含约 11.960 秒的准备，不能直接与包含初始化的 Qwen 请求时长排名；17,459 ms 也不含后续 App 工具动作。54 次系统采样和子进程 PSS 都不是完整模型或 DSP 内存峰值；没有温度、功耗、物理 UI FPS 或独立硬件执行归因。Mini5 Notes 脱敏原件为 3,468 B / 0d68a0b137a4394610423f93ed51df1fb20a3a6a128a3cabdcc89f04b864b00e；单项测量不构成跨模型排名。

随后 Mini5 使用同一句计算器自动选择请求时，在模型推理前因路由条件拒绝，零推理。原 HOST reader 的缺表项和零请求收尾已独立修复；没有改变 App 的路由要求，也没有产生一次模型计算 PASS/FAIL。这不同于上述已完成的笔记。

### 当前未通过与待验范围

小米商城的本版末页显示“数据错误，请检查网络是否正常”，goal=false，自身释放成功。它只证明页面呈现该错误，不证明网络、服务端或其他具体根因。携程四次创建在前置检查拒绝，尚未实际开始本版业务，不能记为四次航班业务失败。DeviceShield 的本版只读首帧因 EXPLICIT_OBSERVATION_WINDOW_CHANGED 失败，内层与自身外层释放已核，不计首页通过。其余只读首页矩阵、模型文件退役与更广 App 业务仍须各自实际原件；Mini5 笔记单列本版结果，历史 558 成功仍保留旧版本。

两案例同版证明为 6,167 B / 55a986801bd9ee9d23b8d578adf2ead0ab6c8b242f150ac45d26e2350d8cef0c，仍只记 2 案例、2 App、3 请求。脱敏测量 JSON 为 10,817 B / 2232a2696ff8d8a7f2e904209701fc5a501e6301eec6120b4a756eada97b077b，配套 MD 为 2,610 B / c233310450cfa6095a3c3b412e3c2dd2cdd11abca0c1439855e8bb68e8071aec。第三项无名笔记与商品结果使用各自原件，见 [PHONE-RESULTS.md](PHONE-RESULTS.md)。本节只公开统计、结论与散列，不发布 private evidence、设备身份、任务标识或页面原文。

### 582 这次独立 HOST 清理

已实际删除 7 个旧未对齐 APK 和两棵 loose classes 中的 4,876 个类文件，共 4,883 个普通文件。逐叶租约全部成功，0 保留、0 再出现，当前 582/C/U 依赖保全。逻辑大小 593,071,193 B、原分配量 605,048,832 B；同期 `df` 可用量增加 555,970,560 B。可用量还受并行活动影响，不能等同文件删除量，也不与上节或其它 peer 清理合加。

该 HOST 结果没有删除手机 Mini47 权重；本轮 Mini5 笔记已另行验收并通过普通 UI 恢复 Qwen；手机文件租约及最终模型退役不能从这份 HOST 清理报告推出。执行原件为 1,378 B / df79be7593fc0873f04502a1b9adf36bc9e419e3f66acc4c6a7fe897ee5a4d5b，逐叶 ledger 为 1,931,125 B / 5cb579a9e67696d22ec6a18df8606a9f462cb2e14623317e389b6701c111ad1f。源码、正式 JAR/aligned APK、当前运行库和工具链保留；本次文档更新没有重新执行删除。

## 13. 584 的匹配比较准备与后端身份

本次只准备既定两模型、四类输入的 32 个真实生成请求：Qwen 正序 8 → Mini5 正序 8 → Mini5 反序 8 → Qwen 反序 8。相同 schema-only grammar 不固定答案字段；格式、正确动作和参数来源分别评分。冷为新 worker/实例首次加载，暖为同实例的后续请求，不操作全机缓存或重启共享 App。尚无本批实测结果，因此不改变当前 Qwen 基线，也不把 Mini5 以前一次 decode 较快转为总体领先。

584 的 73 个 native 成员与实际 582 完全相同，没有升级模型后端。Qwen 的实际选择 MM_SELECT=2、FA_SELECT=2、MM_FWHT=0 是 FP16 HMX 路径；Q4_0 描述权重存储。上游 MM_SELECT=3/W8A8 的一般默认与本机已固定参数是不同事实，当前没有新的 2 对 3 对照试验。HTP0 不是独立硬件计数器证明。

MiniCPM5 的固定 worker 基于 MobiInfer-Android v0.5.11 的 host/DSP 对；其源码输入固定在 commit 750fcc23fda34a689eb69e36a123370c0b17b5d2。公开 native [README](source/native/runtime-candidates/minicpm5_moe15b/README.md) 与 [REBUILD-INPUTS](source/native/runtime-candidates/minicpm5_moe15b/inputs/REBUILD-INPUTS.json) 明确区分原源码构建、导入的 Hexagon v79 pair 和 NDK OpenMP。它不是 GenieX 0.5.11。MoE 的 CPU 专家与 HTP 工作各有记录，不把 UI 的 npu 文本等同所有算子在 NPU；也没有本批 GPU/NPU 独立硬件计数。

### 35B 旧路线的确切身份

待清理清单中曾简称 Mini47 的 43 份文件对应 **MiniCPM-V4.7 35B-A3B**，profile 为 minicpm47-35b-a3b-mobi047；后端版本另为 **MobiInfer-Android v0.4.7**。模型名称中的 V4.7 与后端的 0.4.7 分别记账，不把它们合成一个模糊的“MiniCPM4.7 后端”。

固定模型来源为 fengerhu1/MiniCPM-V-4.7-35B-A3B-gguf-hexagon，revision f125f5a71552e70ccc2d5b0061f77f311bee70c5；固定后端 commit 61b9a2c37a702eec985703434e7e4a440a413b41。Java 与被动 C helper 的 43 叶清单逐项相等，总逻辑大小 17,769,032,040 B：1,662,732,800 B 基础 GGUF、40 个各 402,653,184 B 的专家文件，以及 88,525 B 与 83,355 B 的两个描述文件。没有在本次读取模型正文或量化头，不能据文件名补称某个 Q4/Q3/W4 计算格式。

原运行配置要求 qwen35moe、40 层、256 专家中选 8、HTP0/1 与 CPU registry/threads4；两个逻辑 HTP 会话不证明两块物理 NPU。本次只核固定源、描述符与原任务证据，不执行该模型、不删除这些文件。

历史记录有真实模型请求和一次接受的动作，也保留业务失败及清理结果；不补造缺失的独立 native TTFT、TPS 或硬件归因。准确身份复核原件 15,582 B / 3ff663ffbd63a3cc3ccbfca396bfe3c099cd82decce4d21fb562ea03d5842191。43 叶只是精确退役候选，仍须实际 lease、完整 FD/maps 与当前依赖证明，不能因已打包助手或 HOST 解析通过就执行删除。

本批继续只比较 Qwen4B 和 Mini5 15B；LFM、Gemma、35B 与视觉模型的既有历史事实保留，不新增下载或扩充矩阵。公开 corpus 为合成样例，私有 Phone 输入与 GOLD 留在本机。完整范围见 [BENCHMARK584.md](BENCHMARK584.md)。

## 14. 585 发布范围

585 已完成正常安装，模型与 native73 沿实际 584 保留；本轮没有更换后端、下载模型或新增模型 benchmark 成绩。首页有限重采、商品错误说明和 HOST consumer 接线都不能记作新的模型推理质量成绩。584 的 32 请求匹配比较合同和私有 corpus 保留，公开包继续只带合成样例。新 585 业务以本版原件另列，不继承 582 的四个 PASS。

## 15. 586 携程失败的模型证据边界与维护

本次任务记录两轮 Qwen 和一次实际航班入口点击；日期点击未派发、查询未提交，`GENERAL_APP_CHILD_UNAVAILABLE` 出现在日历最终读取。原任务/资源收尾报告模型退出码 0、broker 退出码 0，内部与自身外层清理完成。当前 capture 只有第一轮完整 App/native 回执，没有第二轮与整段 worker 退出的完整 native 原件，因此不把“两轮”写成两份独立性能测量，也不新增跨模型速度结论。详情见 [PHONE-RESULTS.md](PHONE-RESULTS.md)。

本方独立的 585 构建杂物清理已完成：3 个旧未对齐 APK 与两棵 loose classes 内的 4,921 个类文件，共 **4,924 个普通文件**删除，0 保留、0 再出现，当前依赖末检通过。目录、源码、正式 JAR/aligned APK、模型、当前运行库与工具链保留。逻辑大小 273,576,925 B、原分配量 285,614,080 B；同期文件系统可用量净增 163,418,112 B，受并行写入影响，不等同删除量。此批单列，不加入 [HOST-CLEANUP586.json](HOST-CLEANUP586.json) 的另一接续累计口径，Phone 操作为 0。执行原件 1,380 B / 60422e98e4caa8acfbd9f051bd27882f52d4b9cde58642f8c69c47c898a5e3a6；ledger 1,947,312 B / 823913e5c0a61882dd56f028e8f11dba0f1bcac24c15d486c99fe373dea273dc。手机 43 叶模型退役不在此批。

Qualcomm 2026-09-10 的[下一代 Hexagon NPU 架构说明](https://www.qualcomm.com/news/onq/2026/09/hexagon-npu-agentic-ai-architecture)讨论 Element Accelerator、更大的共享内存、INT2/FP8 与从 flash 读取大 MoE 权重的路线；这些下一代能力不能写成本机 SM8750 已有能力。[GenieX v0.14.0 发布记录](https://github.com/qualcomm/GenieX/releases/tag/v0.14.0)与当前实际使用的 0.13 分开；发布说明中的 SA8797P 四 NSP 目标也不等同 SM8750。本轮没有据这些资料更换后端。
