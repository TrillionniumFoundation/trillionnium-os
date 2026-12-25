# 手机模型、Hexagon 与大 MoE 方案

## 选型结论与证据范围

**本次源码目标为 616：完整构建、331 案/1,587 项已计 HOST 检查和签名已完成；手机已独立读回为 615（0.615.0），616 待正常升级，公开 616 独立八步重建已通过。** 推荐复杂工具使用 **Qwen3.5-4B Q4_0 / NPU / 8192 / 4**，LFM3-1.7B QAD Q4_0 / NPU / 8192 / 4 作为轻量文本备用。安装器按六种已识别运行配置保留当前设置，不因本文件建议而切换默认模型。下文 609、611 及更早版本的业务和性能记录保持原归属，不外推为 616 已通过。

以 **609 已完成验收的功能**选择：Qwen3.5-4B Q4_0、NPU、8192 上下文、4 线程，是当前综合工具路径的基线；它有同版自动选择应用、保存并重开备忘录、App / native / generation 三份独立关闭原件。LFM3-1.7B QAD Q4_0 是低占用、低延迟的文本任务候选，609 的多行备忘录已经通过正文与格式核验，App / native / generation 三份独立关闭原件也已全部核验通过。商品与航班的现有类型化执行入口仍要求 Qwen，不能仅更换默认名称就宣布 LFM 覆盖了这些任务。

本文件记录源码包与固定实测版本。其他控制流程安装更新版本时，手机当前配置、安装版本与任务证据必须重新联结，不能用本文件替代实时身份读取。完整状态见 [STATUS.json](STATUS.json)，普通入口见 [USER-GUIDE_ZH.md](USER-GUIDE_ZH.md)。

视觉补充候选为 **LFM3-VL-2B QAD Q4_0**，双资产合计约 1.43 GB，语言走 HTP、视觉走 GPU OpenCL。真实图像推理与视觉 App 操作尚无本轮完整验收结果。更大 MoE 保留为独立试验路线；模型规模不能替代对保存、查询、任务退出和主屏隔离的验证。

## 本机硬件与 Hexagon 的实际使用

本机取证为 XT2551-3、Android 16 / API 36、SM8750、Adreno 830、Hexagon v79。可见物理内存 15,913,943,040 字节，约 14.82 GiB。已有 HTP0 / cDSP 实际加载记录，包含 33/33 层卸载、6 个 HVX 线程、1 个 HMX 上下文、8 MB VTCM。层卸载计数不是每个算子都在 NPU 上执行的证明。

VTCM 是 DSP 局部高速存储；手机 RAM、DSP 虚拟地址空间、映射限制、GPU / CPU 共享内存分别约束运行。约 3.5 GB 的相关 DSP 地址空间边界不能由“手机有 16 GB RAM”消除。两个推理会话也不会生成两个独立 NPU。选型应记录权重、KV、计算缓存、App PSS、去重 DMA 与系统余量，避免把同一共享分配重复计入。

Qualcomm 的公开资料提供相对上一代的 AI 性能提升；本轮没有获得足以核算当前 SDK 路径的官方绝对 TOPS 数字。不能将不同精度、稀疏条件或系统峰值指标当作这台手机的持续推理吞吐。

来源：[Snapdragon 8 Elite 官方资料](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)。本机观测以固定版本的运行原件和 STATUS 中证据为准。

## 模型与后端选择

| 模型 | 固定资产或路线 | 本轮与历史证据 | 适用决定 |
| --- | --- | --- | --- |
| Qwen3.5-4B Q4_0 | 2,583,221,408 字节；HTP / NPU | 609 自动选应用并完成备忘录保存、离开、重开；三份独立关闭原件通过。商品搜索收到 App 错误，不能记成功 | 当前综合工具基线；8192 / 4 |
| LFM3-1.7B QAD Q4_0 | 1,049,615,680 字节；HTP / NPU | 609 多行笔记一次提案、五项动作，换行、空格、39.90、0007 保留；App/native/generation 三份独立关闭原件通过 | 轻量文本 Notes 路径；不能替代 Qwen 专属入口 |
| LFM3-VL-2B QAD Q4_0 | 语言 1,049,615,648 + 投影 378,996,032 = 1,428,611,680 字节 | 适配器与资产候选已核；本轮没有完整图像业务实测 | 视觉后续候选 |
| Gemma 4 E2B GGUF 视觉 | 语言 3,349,516,256 + 投影 986,833,664 = 4,336,349,920 字节；语言 HTP、视觉 GPU | 视觉路线需要独立的模型、接口和任务验证 | 不与 LiteRT 文件混用 |
| Gemma 4 E2B LiteRT | 已知文本候选 2,481,831,936 字节；GPU | 历史 GPU 文本 Notes 成功；当前调用接口没有图像参数 | 已有文本替代路径，不据此宣称视觉完成 |
| Sico-GUI-2B | GUI 专用候选 | 官方 AndroidWorld 分数是上游基准，不是本机已安装应用覆盖率 | 待资产、后端与动作协议适配 |
| MiniCPM5 15B A2.5B | 历史 29 文件约 6.826 GB | 有历史 16 请求及 Notes 结果；不是本轮 609 全应用结果 | 大模型对照，非默认 |
| MiniCPM-V 4.7 35B A3B | 历史完整包约 17.769 GB | 本机历史两次生成，解码约 8.28 / 8.81 tokens/s；没有同范围 App 业务通过 | MoE 研究参考 |
| Qwen4-35B-A3B | 专家流式卸载、缓存与推测解码候选 | 新上游 v79 数据见下文；本机未完成该组合 | 独立候选，不能写成本机上线配置 |

LFM3-VL 语言 SHA-256 为 `621c455376cb96a20891697deb9975c6fb47dd5ea98ed3ad1f3b7e8f24f0b1e6`，投影为 `1d8e6e58eefc093e09d6332f081516e1ddbd5b35cfca7f35463fb270db230b1e`；它不是文本 LFM3 权重的别名。GGUF 视觉与 LiteRT 是不同格式和接口。参见 [VlmInferenceAdapter](source/src/org/trillionnium/hepta/local/VlmInferenceAdapter.java)、[RuntimeInferenceAdapter](source/src/org/trillionnium/hepta/local/RuntimeInferenceAdapter.java)。

外部来源：[LFM3-1.7B 模型卡](https://huggingface.co/LiquidAI/LFM3-1.7B)、[Sico-GUI-2B 模型卡](https://huggingface.co/microsoft/Sico-GUI-2B)。本机资产与业务数字来自本轮或明确标记的历史原件，不是上游排行榜。

## 工具能力与完整任务指标

Hepta 的文本动作协议包含任务、当前观察、owner 和 generation 的绑定以及严格动作格式。图像点击还需绑定图片哈希、原始像素与实际输入接收者。生成一个 JSON 或一个坐标，只覆盖模型输出，不能证明工具执行与目标 App 状态正确。

609 Qwen Notes 的自动选择包含本机模型目录选择，随后一次业务提案和五项动作，读取保存重开后的精确标题、正文。609 LFM 多行 Notes 的自动入口对明确应用名称采用确定性解析，路由模型请求为零；不能把它写成第二次模型路由成功。这两个测试也不能代表任意应用自主探索。609 LFM3的最终关闭补读在611安装身份下完成，只补齐原609任务证据，没有重跑或改记业务版本。

独立的611 LFM3/NPU计算器任务已完成 `199*2+39 = 437`：一次模型请求、十项类型化动作，明确应用名称的确定性选择，路由模型请求为0；App正常退出0、native destroy/deinit 返回0、generation连续三次为空，外层释放通过且主屏输入为0。它只证明这条611计算器任务，不补算609计算器、模型自动选App或通用视觉GUI成功。

历史 589 的 32 请求 ABBA 比较：Qwen 严格 12/16、Mini15 严格 14/16；非航班子集各 12/12，格式与正常关闭各 16/16。它重复了四类样例，温度、cache、RAM 未充分控制，不是 32 个独立 App。历史 Notes 的 LFM3 约 42.457 tokens/s、15.803 秒业务；Qwen 约 16.171 tokens/s、22.402 秒业务；LiteRT GPU 文本 Notes 约 28.009 SDK tokens/s、25.676 秒业务。版本、样例和计时不同，不能直接组成统一性能排名。

最终比较需要同版同任务的成功率、正确工具率、TTFT、完整任务时间、内存与 DMA 峰值、温升、后台持续性和正常退出。性能先满足业务正确性与主屏隔离，再评估加速收益。

## Hexagon batch 数值验证

生产 SDK 固定为 GenieX 提交 `4049bea75d67e4e4c5b376baba7da3c4f5990c53`，相关 llama 为 `56354d960f6da37d0de1d52f3cc5254b24298423`。未显式配置 batch 时，初始化路径存在 2048 / 1024 默认值，以及 NPU 预热回退 512 / 256 / 128。初始化成功或日志写了 NPU，并不证明每个 batch 的输出正确。

本轮完成了独立诊断候选的 Android native 编译、App 构建及五组原件比较器：

- 固定同一 Qwen 权重与超过 32 token 的同一输入；组别为 CPU、HTP16、HTP31、HTP32、HTP 默认值。
- 请求值与 SDK 成功创建时实际 n_batch / n_ubatch 分开记录；31 被裁剪成 32 会被拒绝作为“31 已测试”的证据。
- 导出完整 248,320 项 float32 词表，共 993,280 字节；检查准确长度、哈希、有限值、实际 input IDs、模板和上下文。
- 比较原始与中心化 RMSE、最大差、均值偏移、余弦及 top-k；top1 相同不能替代完整向量比较。
- CPU 仅是明确请求的诊断对照，不是默认配置的隐式回退。
- 保留原 App 持有的进程启动、取消、等待、正常关闭链；比较器不启动 Phone 或模型。

10 项小型 HOST 夹具已通过，覆盖截断、错模型、不同 input IDs、非有限值、退出缺失和实际参数不符。夹具使用 8 维人工数据；生产 CLI 固定完整词表。**这不是五组实际模型通过。原 611 隔离诊断候选的构建与签名属于历史记录；固定诊断现已合入完整 616 候选，616 已完成构建、HOST 资格和签名；手机已独立读回为 615，616 待正常升级，实际五组数值运行仍为 0。** 比较器也没有凭空设定数值容差或宣称普遍等价。

来源：[固定 params.cpp](https://github.com/qualcomm/GenieX/blob/4049bea75d67e4e4c5b376baba7da3c4f5990c53/sdk/plugins/llama_cpp/src/params.cpp)、[llama.cpp issue 24201](https://github.com/ggml-org/llama.cpp/issues/24201)、[PR 27785](https://github.com/ggml-org/llama.cpp/pull/27785)。上游问题关闭不能单独替代本机固定构建验证。

## 更大 MoE 的新证据

历史资料核对记录读取的 MobiInfer-Android release 为 **v0.5.12**，tag 对应提交 `dbe6fe2d96554e0a1761637850922ebbd143dfc1`。原记录的远端发布时间为 **2026-12-24 17:29:26 UTC**，所采用的客户端日期为 2026-12-22。这些是该次历史资料记录，不作为本次当前日期或本机安装事实；也不补记为当时已经完成本机 MoE 验证。

Release 正文报告了与本机同代的 SM8750 / Hexagon v79：

| 上游配置 | 上游报告的结果 | 证据范围 |
| --- | --- | --- |
| Qwen4-35B-A3B Q3_K_COMPACT，W=64，batch / ubatch 1024 / 1024 | EN / ZH 解码均值 19.14 / 20.59 tokens/s，长输入 prefill 217.0 / 275.5 tokens/s | EN / ZH 40 题 + VLM 3 题，作者报告 43/43 与 0 SSR；不是这台 razr 的测量 |
| 同组 VLM | 17.59 tokens/s | 作者的三项 VLM 回归 |
| SM8850 / v81，Q2_K，W=128 | EN / ZH 解码均值 34.27 / 32.63 tokens/s | 更后代芯片；不能套用到 v79 |

固定 README 的总包估算为 Qwen4 Q2 / Q3 Compact / Q4 约 25.0 / 28.4 / 32.8 GB，Qwen3.5 MoE 约 14.9 / 20.2 / 24.9 GB。文件存储总量与常驻内存不同，必须同时预算下载空间、专家缓存、KV、视觉编码、运行中 App 和系统余量。不能把“3B 活跃参数”当作只需要保存或加载 3B 总权重。

可研究的技术包括：分层 tiled experts、有限常驻专家池、lookahead 预取、DFlash2 / DSpark 推测解码、弹性缓存和 DMA 节流。上游约 10 ms 回收 GB 级缓存的说法是其测试结果，尚不是本机 UI 不掉帧的保证。贪心 / 推测输出的一致性、专家 miss 的尾延迟和后台压力需要在同版本验证。

来源：[v0.5.12 release](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.5.12)、[固定 README](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/dbe6fe2d96554e0a1761637850922ebbd143dfc1/README_EN.md)。

### 集成时必须采用真实执行参数

该版本的 [runtime contract](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/dbe6fe2d96554e0a1761637850922ebbd143dfc1/docs/mobiinfer-runtime-contract.md) 对实验 API 给出了具体语义：

- lookahead 深度 0 关闭，最大 16，仍受槽位约束；配置的深度不一定是实际执行深度。
- park / prewarm 只在没有在途解码时进行；窗口宽度 0 可退回共享池。
- resize 成功返回 0、失败返回 −1；应核失败后的可用状态。
- pressure_step 返回正数表示释放字节、负数表示新增；0 可能是忙、未启用或参数无效，不能自动算作成功回收。
- window、pool、mapped 与实际 resident bytes 分开记录；去重 DMA，miss 与 unique 使用同一采样区间。
- n_expert_used 的 0 使用模型元数据，不能任意减少专家后仍宣称同模型质量。
- 同时验证手机 JNI 的取消、正常 CLOSE、后台 IPC 与进程退出；一次聊天生成不能替代这些测试。

具体默认开关应以固定提交的 Java / JNI / native 三层实际值和 readback 为准，不能只复述 README 的最优默认描述。

根许可证为 Apache-2.0 加额外商业条款；商业部署前需逐组件核对授权。llama.cpp 等第三方组件保留其自身许可证，不应把整个项目许可一概归为 MIT 或一概覆盖第三方代码。来源：[固定 LICENSE](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/dbe6fe2d96554e0a1761637850922ebbd143dfc1/LICENSE)、[THIRD_PARTY_NOTICES.md](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/dbe6fe2d96554e0a1761637850922ebbd143dfc1/THIRD_PARTY_NOTICES.md)。

## 后台执行的独立条件

当前 General 先走工作资料 user10 的目标启动路径，隔离个人资料 user0 上的同包任务。已有 user10 live task、另一控制流程、受保护窗口、工作资料未登录、观察过期与恢复未完成仍分别构成真实前提。现行执行器是单 active 任务，没有自动业务队列；不能通过删除归属检查解决并发冲突。

模型推理可以不依赖外部模型 API，商品和航班 App 仍需它们自己的网络、登录和业务服务。无外部模型与完全离线购物不是同一项验收。USB 拔线、进程重启、手机重启和持续热稳定也需要实际测试，源代码中没有主机依赖不能代替这些测试。

来源：[Android 多显示启动](https://source.android.com/docs/core/display/multi_display/activity-launch)、[任务与返回栈](https://developer.android.com/guide/components/activities/tasks-and-back-stack)、[工作资料](https://source.android.com/docs/devices/admin/managed-profiles)。
