# Snapdragon 8 Elite 手机本地模型与后台代理方案

研究日期：2026-12-03（America/New_York）。这是模型和运行时选型记录；应用任务的通过情况必须由各自的真机结果确认。

## 当前采用的配置

| 任务 | 手机内模型 | 计算路径 | 当前证据 |
| --- | --- | --- | --- |
| 文字工具任务、Moto 笔记 | LFM3-1.7B，QAD Q4_0 | Hexagon NPU | 已有手机端实现和固定模型身份；新版保存、列表重开仍须单独验收 |
| 携程、小米商城界面理解 | LFM3-VL-2B，QAD Q4_0 | 语言模型 Hexagon NPU；视觉编码 Adreno GPU/OpenCL | 119 版本的 9 次原始推理记录证明实际加速器执行；业务流程当时仍失败 |

运行配置为上下文 8192、线程 4、工具视觉模式。模型在手机内执行；Hepta APK 没有 INTERNET 权限。航班和商城 App 自己仍需要网络读取业务数据。模型权重是手机内独立校验的资产，不是把数 GB 权重塞进 APK，也不是通过 AI MAX 代替手机推理。

这里的“采用”表示当前有实机依据的工程选择，不表示所有公开模型中已经通过同机公平测评的绝对第一。Liquid 的原始模型说明见 [LFM3-1.7B](https://huggingface.co/LiquidAI/LFM3-1.7B) 和 [LFM3-VL-2B](https://huggingface.co/LiquidAI/LFM3-VL-2B)。

## 本机与 Hexagon 的实际边界

本轮识别到的是原始 Snapdragon 8 Elite / SM8750，Adreno 830、Hexagon v79，16 GB 内存型号；不能使用 8 Elite Gen 5 / SM8850 的测评来代替。本机最近一次内存读取的 MemTotal 为 15,540,960 KiB，MemAvailable 为 8,902,932 KiB，后者约 8.49 GiB；这是一次状态读取，不能作为持续可用内存保证。

高通对该代 Hexagon 公布的“提升 45%”是相对上一代的性能描述，不能写成“45 TOPS”。此次没有找到可据以认定本机绝对峰值的官方 TOPS 数值。实际选型应比较相同任务下的首个有效工具结果时间、吞吐、峰值内存、功耗和持续运行，而不以宣传算力推算 tokens/s。参见 [高通产品页](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)。

量化文件位宽、内核计算格式和真正卸载层数是三个不同的概念。GGUF 能打开也不能证明全部算子在 NPU 上运行。Snapdragon 后端的支持条件和调度以 [llama.cpp Snapdragon 文档](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/README.md) 与 [开发文档](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md) 为准。

## 已有手机测量，及其不能证明的内容

119 版本的 3 次携程和 6 次小米模型请求，均记录了语言模型 25/25 层在 HTP0、视觉编码在 Adreno 830 OpenCL；9 次原生 worker 均正常退出且该 worker 的清理可确认。

| 指标 | 原始记录范围 |
| --- | --- |
| 一次完整请求 | 30.496–40.259 秒；中位数 34.191 秒 |
| 提示预填充 | 14.301–16.729 秒；304–358 prompt tokens/s |
| 受约束输出解码 | 9.705–12.268 非 EOG tokens/s |
| 模型身份校验 | 2.56–3.33 秒 |
| 输入长度 | 4347–5981 tokens，其中约 980–1000 个图像 tokens |
| 输出长度 | 88–227 tokens |

这些请求每次重新创建原生进程并装载模型，不是常驻热模型速度。日志没有测出严格 TTFT 或峰值 RSS；ready 到 decode 的间隔不能标成 TTFT。更关键的是，当时携程日期读取和小米商品页流程都失败了。加速器执行成功和业务完成必须分别报告。

证据汇总原件 SHA256：JSON `2d5526faa8d8b32c9ffb6cae2c62e0de3ddf1e1fa128c6fca3f43bb92ad77496`。不公开手机截图、账户资料或原始业务存档。

## 最新运行时调查

官方 GitHub Release API 已核实 GenieX 0.12.1 于 2026-12-04 00:24:50 UTC 发布，即纽约时间 12 月 3 日 19:24:50。搜索引擎的 release 页面缓存仍只显示 0.12.0，因此不能用该缓存否定新版本。

已核实的发布 commit 为 `04825a3613e3e7277bcc7e18036bf63621df0ef1`，llama.cpp pin 为 `ee4671584cbb7da8a281e7ee846c61083fb63f58`。该 pin 含 MINICPM5_MOE 架构。新版包含 HTP 映射失败后的较小 microbatch 重试及新的相关内核配置；这些是兼容性线索，不是本机模型通过证据。

参见 [GenieX 0.12.1](https://github.com/qualcomm/GenieX/releases/tag/v0.12.1)、[Android API](https://github.com/qualcomm/GenieX/blob/main/docs/en/run/android/api-reference.mdx) 和 [基准测试方法](https://github.com/qualcomm/GenieX/blob/main/docs/en/tutorials/benchmarking.mdx)。

121 候选仍保持已经校验的 0.12.0 原生依赖，不把新的 AAR 中个别库混入旧的固定运行时。升级运行时应作为完整依赖组单独构建，并测工具 JSON、中文日期/金额、取消、原生退出和业务清理。

## 新模型候选与较大模型

| 候选 | 原始资料中的关键特征 | 对本机的判断 |
| --- | --- | --- |
| MiniCPM5-15B-A2.5B | 总参数 15B，激活 2.5B；160 路由专家、每 token 选 16 个及共享专家 | 值得优先试验的较大 MoE。Q4_K_M 约 9.12 GB 已接近上述全部可用内存，仍需 KV、运行时和 App 空间；新架构识别不等于 Hexagon 完整支持 |
| Ternary Bonsai 2.5 27B | 面向 agent 的 27B 稠密混合注意力模型；PTQ1_0 为 5.93 GB | 不是 MoE。该最小格式依赖 Prism fork；Q2_0 需要 stock llama.cpp b11556 及之后的 Hadamard 支持。尚无本机 Adreno/Hexagon 完整实测 |
| NVIDIA Nemotron 3.5 Bolt E4B 4GB | Gemma 4 E4B 派生，8B 总量/4B effective，Q4_K_M，文字工具任务 | 可作为下一轮文字工具候选；effective 不表示 MoE 激活量。尚不能替代已验证的本地 NPU 路径 |
| Inkling-2-Mini GSQ-RCO | 约 26B、128 专家、8 个激活的循环 MoE；最小 IQ2_S 文件 8.98 GB，另有视觉投影 | 混合位宽量化值得研究；循环层、算子支持和内存压力均需验证。手机统一内存不能套用桌面“embedding 不占 VRAM”的表述 |
| Ternary Bonsai 2 2B | 约 0.55 GB Q2_0，视觉投影约 0.36 GB Q8 | 小模型备选；同样需匹配 Hadamard 运行时，旧引擎可能加载成功却输出错误 |
| GUI-Owl / UI-Venus 小型号 | 针对 GUI 理解和操作的模型系列 | 保留为 GUI 专项对照，暂无足以判定本机更好的同任务证据 |

来源：[MiniCPM5 模型](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)、[MiniCPM5 GGUF 文件](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-GGUF/tree/main)、[Bonsai 2.5](https://huggingface.co/prism-ml/Ternary-Bonsai-2.5-27B-GGUF)、[Nemotron Bolt](https://huggingface.co/nvidia/NVIDIA-Nemotron-3.5-Bolt-E4B-4GB)、[Inkling GSQ-RCO](https://huggingface.co/ISTA-DASLab/Inkling-2-Mini-GSQ-RCO-GGUF)、[Bonsai 2 2B](https://huggingface.co/prism-ml/Ternary-Bonsai-2-2B-gguf)、[GUI-Owl 1.5](https://huggingface.co/mPLUG/GUI-Owl-1.5-2B-Instruct)、[UI-Venus 1.5](https://huggingface.co/inclusionAI/UI-Venus-1.5-2B)。

新上榜的 CellGemma 是细胞转录组预测专用模型，其名称中的 Cell 并不表示手机模型；不列入手机助手选型。参见 [原始模型卡](https://huggingface.co/google/cellgemma-e4b)。

## 大 MoE 是否已经能在这台手机运行

有一次真实的 MiniCPM-V 4.7 35B-A3B / MobiInfer 0.4.7 历史推理记录：1589 个输入 token，124 个输出 token，预填充 58.593 秒，解码 29.013 秒，约 4.274 tokens/s；另外启动约 31.231 秒。41/41 层及 40/40 专家包被记录，固定模型资产约 17.77 GB。HTP0 和 HTP1 都指向同一个物理设备，不能宣传成两颗 NPU。

这只证明该次较大模型推理确实执行。那次笔记任务仍因工具早回复以及 broker/socket 清理状态不明而受阻；没有 35B 视觉输入、完整笔记成功或持续热运行的证据。原始证据汇总 SHA256：`3e91e0933e2439aa1d95dcb1d9576c6b34f75cc7f3c17846783c3e78fe22209d`。Mobi 版本来源：[官方 0.4.7 Release](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.4.7)。

MoE 的激活参数主要减少单 token 计算量；所有专家权重仍需存储，驻留专家、缓存未命中、闪存读取、KV、视觉、系统及 App 一起决定实际内存和延迟。专家缓存、预取、低位宽和投机解码有潜力，但必须测净收益。其他手机或桌面 GPU 的作者速度不能写成本机速度。当前优先让小模型完成真实任务，再用同一组工具与业务验收比较较大候选。

## 携程历史失败与主屏任务隔离

本轮已核对的真实记录没有证明“携程被已有主屏任务挡住”这一因果关系。115 版本选择的是独立受管用户 10 中的携程实例；该次记录为“后台屏幕释放尚未确认，已停止接受新任务”，后台 lease 尚未释放，blocked=true、cleanup_known=false、steps=0。119 版本同样选择独立受管用户 10；该次执行 3 步后因日期读取返回 unknown 而失败，原始原因是 requested day must be read exactly once from the actual image; unknown is not a day，cleanup_known=true。两份记录均未给出“已有主屏 task 冲突”作为拒绝原因。

上述两份原始观察结果的 SHA256 分别为 `e0d6a246aa2107ebce7b22e278bfaa25eb22adb6a9dc441624990a3eb0d7303f`（115）和 `6f04a4cb89f9bec5d6de65b8b3fd0d4ba7eae9ed2b53df37d1b6c397d4c57f73`（119）。这里仅公开失败分类与原件摘要，不公开手机业务存档、截图或账户信息。

Android 的显示目标不自动创建另一个应用实例。同一用户下，已有任务及应用的 launchMode、taskAffinity 等规则可能导致复用或迁移主屏任务。仅在启动命令中指定 display 并不能保证隔离，参见 [AOSP 多显示器活动启动说明](https://source.android.com/docs/core/display/multi_display/activity-launch)。这是需要防范的一般机制；现有已核实材料尚未将它与上面两次携程失败建立因果关联。

当前携程和小米测试选择独立的受管用户实例，再为选定实例创建拥有明确归属的虚拟显示。个人笔记使用已配置的用户 0 实例，仍须验证其全部任务都在允许的虚拟屏幕；出现物理屏冲突就拒绝输入。每次观察和操作都核对目标用户、包、UID、任务、窗口、显示 ID 和有效期。所有输入禁止落到主屏 0 或外屏 1。

后台任务是否完成，由应用内结果、保存或重开证据、真实模型工具调用及最终清理共同确认。不能把“没有输入主屏”单独当成完整并行使用验收。
