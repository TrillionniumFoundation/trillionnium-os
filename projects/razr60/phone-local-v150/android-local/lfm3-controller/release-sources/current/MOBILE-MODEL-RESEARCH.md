# razr 手机端模型与后台执行：技术选择

研究日期：2026-12-22（America/New_York）。本文记录模型和运行时选择的依据。实际安装版本、任务结果及默认配置以同次真机验收记录为准；HOST 回归与手机业务测试分别记录。

## 1. 硬件边界

目标设备实测为 SM8750 / Snapdragon 8 Elite，Android 16，16 GB 级内存；内核报告约 14.82 GiB 可管理物理内存。SM8750 与 Snapdragon 8 Elite Gen 5 的 SM8850 是不同芯片，不能套用后一代或 Snapdragon X 系列的性能指标。

Qualcomm 的 8 Elite 官方资料提供相对上一代 NPU 性能提升 45%、每瓦性能提升 45%，以及 INT4、INT8、INT16、FP16 支持。这不是“45 TOPS”的说明。应用中的真实速度还取决于模型算子、内存带宽、上下文、量化方式、热状态及初始化开销。

- 官方产品页：https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform
- 官方 GenieX 芯片支持：https://geniex.aihub.qualcomm.com/en/get-started/platforms

## 2. 保留的比较路线

| 路线 | 实际候选 | 用途和评判标准 |
| --- | --- | --- |
| Hexagon NPU | Qwen3.5-4B Q4_0 / GenieX 0.13.0 / HTP0 | 中文指令与短结构化工具调用基线；看正确完成、冷启动总时间、内存以及任务结束后释放。 |
| Hexagon NPU 轻量路线 | LFM3-1.7B QAD Q4_0 / GenieX 0.13.0 / HTP0 | 简短明确的工具任务；本机已完成备忘录创建和重新打开，复杂多步能力需独立验证。 |
| Adreno GPU | Gemma 4 E2B / LiteRT-LM 0.21.0 / 4K | 同类任务的 GPU 对照；模型准备时间必须计入冷启动，不能只比较生成阶段。 |
| 更大稀疏模型 | MiniCPM5 15B-A2.5B / Q3K compact / MobiInfer 0.5.11 隔离 worker | 15B 总参数、约 2.5B 激活参数；检验手机上的实际载入、工具选择、多轮状态、内存与完整任务。 |

模型“能加载”“生成了 JSON”“业务完成”是不同验收项。默认模型应优先通过真实本地任务与后台隔离，再比较延迟和资源。多轮通用工具任务与单次模型提出 typed tool、由手机执行器完成动作的任务，协议不同；速度结果必须附任务轮数。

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

更大的 35B 稀疏模型可以采用专家流式读取，但文件超过可管理物理内存时，存储延迟、缓存抖动和多轮首次访问会成为风险。本轮已有旧 35B 包约 16.55 GiB，因此不能因为激活参数少就认定它比 4B 模型更适合日常手机操作。

OpenBMB 的官方 MiniCPM5 15B LiteRT 包是另一条路线：官方文档明确面向桌面/服务器，而非手机。这些包的 INT4、mixed、INT8 大小分别约 7.58、8.28、15.08 GB；报告中的 Apple M5 GPU 速度不能转述为本机 Adreno 速度。LiteRT INT4 的官方质量结果也只适用于该量化转换，不能直接当作本轮 GGUF Q3K 的质量测量。

- 模型卡：https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-LiteRT
- 官方桌面部署边界：https://github.com/OpenBMB/MiniCPM/blob/main/docs/deployment/minicpm5-15b-a2.5b/litert.md
- Android 运行时源：https://github.com/IPADS-SAI/Mobiinfer-Android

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

以下记录来自实际安装的 547 版，保留其原版本与测量范围。551 随后已安装、发布控制器并保存过模型设置，但没有业务 Start；554、557、558 的任务分别记录。本次公开源码为 561，已完成正式签名，手机阶段见 PHONE-RESULTS.md。下表速度、准备时间、任务轮数和输入长度不同，不能据此构造统一性能排名。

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

因此需要分别实现状态保存/回滚、draft 配置与一致性验证，并核对实际 HTP/GGML 内核。不能直接给 C API worker 填入 llama-server 命令行参数，也不能把预编译库字符串中找不到某个选项当作缺少全部优化的证明。当前 561 保留实际 558 的全部 71 个 native 库，尚无 Tandem 收益证明。

当前 Qwen 集成是文本/AX profile，没有准入视觉 projector。作者的截图任务收益不能直接套到此模式。

- 作者论文及实现：https://github.com/flyingdoog/tandem

### 截图 GUI 模型

Microsoft Sico-GUI-4B 基于 Qwen3.5-4B，官方报告 AndroidWorld 的 116 任务、三次评测平均 54.3%，对应基线 37.4%。这是官方基准范围，不是这台 razr 或中国原生 App 的实测。它需要模型规定的视觉输入、projector、提示和 0–1000 坐标映射；不能通过替换文本权重文件获得完整视觉操作能力。

实际 558 与本次 561 源码的 ModelProfile 和协议已有 Sico-GUI 4B/2B、GUI-Owl 4B/2B 接入；尚无本机完整业务验收，不能说已经通过，也不能说完全未集成。AX 读取不代表任意 Canvas、图片或未暴露可访问性节点的界面已可操作。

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

## 10. 当前源码 561 与本次选择

561 已完成完整构建、公开重建和正式签名；手机安装及新业务结果见 [PHONE-RESULTS.md](PHONE-RESULTS.md)。最近完整核实的已安装版本为 558，其 Qwen 和 Mini5 笔记均通过，数值在下一节列出。实际 554 Qwen 的历史记录继续保留：1 模型回合、5 typed 子动作、206 入 / 49 出，native 约 14.803858 秒、decode 16.59787 token/s，App 约 14.827 秒。HTP0/no-fallback 声明与独立硬件证明仍分开。Qwen 是本机有完整任务依据的建议基线，不是全球模型排名。

556 航班已执行日期和查询，当前原生路径停在验证码登录页，任务未完成；游客入口待实测，不能由这一帧推出所有携程搜索强制登录。557 增加识别后的 AUTHENTICATION_REQUIRED 停止，真实任务停止与清理已记录，不提高预算或代填认证。558 的计算器已经完成 731 × 29 并从 App 独立读得 21,199；商品搜索已完成三次输入，但后续读取额度耗尽，561 的分阶段预算修复仍待本版手机验收。新通讯录模型读取也不以 HOST 合同通过替代手机业务。

### 后端与较大模型最新边界

实际 GenieX 仍是 0.13 与显式 MM2。0.14.0 的 DFlash 草稿载入、PLE 移出 HTP host buffer、大模型 IQ8 跨四 HTP sessions、SA8797P 默认四 NSP 是上游新能力，不代表本机已升级。Q4_0 存储、MM2 FP16 HMX 计算和最新默认 MM3/W8A8 是不同维度。

Qwen 官方目录列出 Qwen4-35B-A3B，含 PLE 总规模约 57B，不能由此推出同系列小 4B 新版。MobiInfer 当前上游的较大 MoE 包随量化显著变化，例如 Qwen3.5-35B 的 Q2_K、Q3_K_M、Q4_K_M 约 14.9、20.2、24.9 GB。上游支持不代表当前固定运行库和本机业务资格已采用。

LFM2.5-8B-A1B 官方卡标注 8.3B 总参数、1.5B 激活、128K，是 text-only reasoning 模型。型号 A1B 不是精确 1.0B 激活量。未来接入须保留 reasoning→tool 分段，不能直接套用 Qwen no-thinking JSON 流；作者 DSpark328M 约 2.5 倍是其 SGLang 结果，非本机 NPU。该模型尚无本机完整验收。

- Qwen 官方目录：https://huggingface.co/Qwen/models
- Liquid 模型卡：https://huggingface.co/LiquidAI/LFM2.5-8B-A1B
- Liquid 发布：https://www.liquid.ai/blog/lfm2-5-8b-a1b
- MobiInfer 上游：https://github.com/IPADS-SAI/Mobiinfer-Android
- GenieX 发布：https://github.com/qualcomm/GenieX/releases/tag/v0.14.0

此次文档核对没有下载模型、编译后端或新增手机试验。继续比较时应先看同一真实任务的正确完成与完整收尾，再报告延迟、内存和前台影响。


## 11. 实际 558：Qwen 与 Mini5 的同类笔记结果

原件来自同一已安装 558 APK。两个独立任务均为 **1 次真实模型决策、5 次 accepted 工具输入**，完成保存、离开列表、重新打开及标题/正文精确核对；没有使用外部模型或物理屏输入，两个模型进程退出均有原记录。笔记正文相同，标题不同。每个模型只取一次，提示、tokenizer 和生成上限并不相同，不能算受控性能排名。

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

### 已完成的 HOST 清理

已按固定依赖和活跃进程检查删除 74,334 个旧 classes/cache 文件及 404 个空目录：核验 inode 分配量 672,563,200 B，文件系统 available 实增 609,918,976 B，二者口径分别报告。

不用的 HOST Mini5 权重共 56 个 alias、28 个物理 inode 已精确删除；核验 inode 分配量 6,825,967,616 B，文件系统 available 实增 6,825,910,272 B。模型 manifest、源码、原生库及结果保留。这两次是 HOST 清理，不代表手机模型已删除，也不将更早已缺失的文件计作本轮释放。

缓存清理原回执 1,134 字节 / edee5f04bdea839887034865b8f9f71e556b6d9ff5ecc811af231d12a5de18bd；HOST 权重清理原回执 1,258 字节 / d140ccb11b26f9b88bfab0e9f19d8b190414170effdad491b69057857e30596b。未以这些空间数值替代排他 extent 或手机内存测量。
