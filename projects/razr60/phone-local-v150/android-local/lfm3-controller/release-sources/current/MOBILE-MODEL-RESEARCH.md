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


## 7. 本轮实际手机记录与选择依据

以下记录来自实际安装的 547 版。551 已完成完整构建、源码重建和原证书签名；551 的真机安装及业务结果单独记录。表中的生成速度、准备时间、任务轮数和输入长度不同，不能据此构造统一性能排名。

| 模型和路径 | 已观测业务结果 | 原生生成记录 | 范围 |
| --- | --- | --- | --- |
| Qwen3.5-4B / HTP0 | 备忘录保存后离开，再重新打开核对标题和正文通过 | 30 输出 token；16.3881 token/s；首 token 0.570011 秒 | 手机任务中模型部分约 12.933 秒，包含初始化；模型请求到重新打开读取约 20.682 秒 |
| Gemma 4 E2B / GPU | 同类备忘录完整流程通过 | 45 输出 token；28.009 token/s；原生推理 1.750 秒 | 模型准备约 9.106 秒另计；没有独立 GPU 硬件计数器证明 |
| LFM3-1.7B QAD / HTP0 | 同类备忘录完整流程通过 | 37 输出 token；42.457 token/s；首 token 0.196836 秒 | 该模型调用总计约 5.745 秒，包含加载等开销；没有统一冷启动对照试验 |
| MiniCPM5 15B-A2.5B compact / MobiInfer | 实际完成两轮本地模型请求；原547的备忘录状态链拒绝了第二轮工具输入，业务未完成 | 第1轮2088输入/95输出，decode阶段约12.654 token/s，首token15.056秒；第2轮1870输入/124输出，约15.916 token/s，首token10.138秒 | 新增Mini5的运行配置此前没有进入Notally新建状态记录；551修复该入口，不能把HOST回归记成真机成功 |

Mini5 的 29 个文件已完成手机私有目录校验。实际 worker 完成两个请求并退出0，任务结束后拥有的虚拟显示和worker已释放。冷启动从 before_launch 到 ready 为12.431秒；这不是完整业务时延。两轮均未复用 prompt cache。

Mini5 运行时报告 Hexagon v79、两个HTP会话、120个专家缓存槽和12个预取槽；其内存规划估算为6,717,949,824字节。App取样的最低内核可用内存约2.808 GB，native独立取样最低可用约2.812 GB。子进程PSS不包含全部DSP内存，映射记录也不等于分配量，所以这些值不是完整RAM峰值测量。这里确认的是本地执行与记录到的运行配置，未把配置选择等同于独立硬件计数器验证。

选择默认模型应先看完整任务通过率。当前证据支持保留Qwen路线作为中文工具任务的基线、LFM作为轻量任务候选，Mini5作为已实际运行的更大MoE路线；最终默认值以551的业务复测为准。不会因为模型总参数更大，就自动取代已经完成任务的较小模型。

### 更新到本次检索的模型卡

- Qwen3.5-4B 官方模型卡列出工具调用与Agent接入方式：https://huggingface.co/Qwen/Qwen3.5-4B
- LFM3-1.7B 官方定位为本地Agent、工具调用和结构化输出；同时明确不建议把这个小模型用于复杂多步推理：https://huggingface.co/LiquidAI/LFM3-1.7B
- Gemma 4 E2B 属于面向手机的密集架构，E2B是有效规模名称，不能将它描述成2B总权重或MoE：https://huggingface.co/google/gemma-4-E2B-it
- MiniCPM5 的15B总参数、2.5B激活参数、160专家/选16及共享专家来自官方模型卡：https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B
- Qwen4-35B-A3B 的llama.cpp官方转换包含额外PLE表，Q4_K_M约32.9 GB；约1.09 GB的MTP文件只是草稿侧文件，不是完整语言模型。PLE懒加载能减少驻留，但不消除主模型、专家和存储需求；本机尚未验证这条路线：https://huggingface.co/ggml-org/Qwen4-35B-A3B-GGUF
