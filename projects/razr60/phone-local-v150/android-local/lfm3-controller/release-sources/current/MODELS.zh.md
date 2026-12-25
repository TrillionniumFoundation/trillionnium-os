# 手机模型与 Snapdragon 8 Elite 方案

## 选择结论

当前推荐的文本默认候选是 **LFM3-1.7B QAD Q4_0，Hexagon NPU，8192 上下文，4 线程**；当前609最近一次身份读取仍为Qwen3.5-4B，后续普通界面配置和同版业务结果以STATUS.json为准。理由是它已在这台 razr 的 605 上完成真实备忘录业务及完整正常关闭，资产较小，且已接入 Hepta 的严格工具协议。这个结论限定于当前可用、可验证的方案，不代表所有手机任务的质量排名。

视觉补充优先评估 **LFM3-VL-2B QAD Q4_0**。它只有约1.43 GB双资产，现有生产适配器可将图像绑定到点击工具。不过，当前已有文本模型业务不能替代 VL 图像推理的实测；输入文字、滚动和受保护窗口也仍有独立限制。

更大 MoE 可以研究，但不作为尚未验收的默认路径。活跃参数决定单 token 运算量的一部分，总权重、量化格式、KV cache、专家缓存、UFS读取和系统内存共同决定手机是否稳定可用。

## 本机硬件与真实边界

实机记录为 XT2551-3、Android 16 / API 36、SM8750、Adreno 830 和 Hexagon v79。可见物理内存15,913,943,040字节，约14.82 GiB。已观测 HTP0/cDSP 路径，33/33层卸载，6个HVX线程、1个HMX上下文和8 MB VTCM。层数卸载或后端名称不能证明每个算子都由NPU执行。

VTCM是DSP局部高速存储，不是手机总RAM。当前SDK中DSP虚拟地址空间、单个映射大小和CPU/GPU共享内存也与RAM不同；约3.5 GB的相关地址空间限制不能通过“手机有16 GB RAM”消除。两个会话也不等于手机上有两个独立NPU。

Qualcomm公开页面给出与上代相比的AI性能和每瓦性能提升，但没有足以将这套实际推理路径归结为一个可核算绝对TOPS的公开数据。因此选型依据当前后端、实际模型、内存、延迟和业务结果，而不编造Hexagon TOPS。

来源：[Snapdragon 8 Elite](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)。

## 候选与资产

| 候选 | 固定资产规模与路径 | 当前证据及用途 |
| --- | --- | --- |
| LFM3-1.7B QAD Q4_0 | 1,049,615,680字节文本权重；HTP/NPU | 605备忘录一次模型决策、五项工具、保存重开与三份独立关闭记录通过 |
| LFM3-VL-2B QAD Q4_0 | 语言1,049,615,648＋视觉投影378,996,032＝1,428,611,680字节 | 语言HTP0、视觉GPU OpenCL；源码接线与契约通过，真实图像推理和App任务待验收 |
| Qwen3.5-4B Q4_0 | 已有NPU方案 | 历史计算器与备忘录完整成功；部分文件搜索和商品任务失败保留，不用旧成功替代新版本 |
| Gemma 4 E2B GGUF视觉 | 3,349,516,256＋986,833,664＝4,336,349,920字节 | 语言HTP0＋视觉GPU；与LiteRT模型格式和接口分开 |
| Gemma 4 E2B LiteRT | 已知候选2,481,831,936字节 | 历史GPU文本Notes成功；当前generate接口没有图像参数，不能宣称这条路径已完成多模态 |
| Sico-GUI-2B | GUI专用候选 | 官方AndroidWorld结果是上游基准，不是本机全App结果；实际当前权重与工具接入另验 |
| MiniCPM5 15B A2.5B | 历史29文件约6.826 GB | 历史16请求及Notes；仍需复核当前APK路径和存储收益 |
| MiniCPM V4.7 35B A3B | 历史43文件约17.769 GB | 两次生成有结果，TTFT约51.891/39.587秒、8.280/8.811 tokens/s；未完成完整业务 |
| Qwen4 35B A3B候选 | HOST历史43文件约27.547 GB | 没有据此宣称手机已完成生成或业务 |

### 文本默认与视觉入口

两份VL资产已在AI MAX完整校验，手机实际导入和图像业务要独立验收。VL当前只能用于有真实当前截图的一般视觉App路径，不能直接替代所有文本任务：`VlmInferenceAdapter.generate()`不接收纯文本调用；`generateObserved()`要求当前图像；类型化Notes与Calculator绑定也不接受视觉profile。视觉模式下自动选App还要求指令唯一指明目标，或手动选定应用。

因此继续保留文本LFM3作为日常默认；视觉模型通过明确选择进入单项视觉任务。只有模型初始化成功，不能作为将VL设为全局默认的依据。

源码：[VlmInferenceAdapter](source/src/org/trillionnium/hepta/local/VlmInferenceAdapter.java)、[RuntimeInferenceAdapter](source/src/org/trillionnium/hepta/local/RuntimeInferenceAdapter.java)。

LFM3-VL语言SHA256为 `621c455376cb96a20891697deb9975c6fb47dd5ea98ed3ad1f3b7e8f24f0b1e6`，视觉投影SHA256为 `1d8e6e58eefc093e09d6332f081516e1ddbd5b35cfca7f35463fb270db230b1e`。它们与文本LFM3权重不同，不能互换。

来源：[LFM3-1.7B模型卡](https://huggingface.co/LiquidAI/LFM3-1.7B)、[Sico-GUI-2B模型卡](https://huggingface.co/microsoft/Sico-GUI-2B)。具体本机版本、原任务和关闭结果见 [STATUS.json](STATUS.json)。

## 为什么工具质量比单独生成速度更重要

Hepta的LFM工具协议将当前任务、owner、观察、generation和prompt绑定到严格动作格式及封闭语法。模型的输出必须经过工具与当前窗口检查，再由后台服务执行。图像点击还要绑定图片哈希、原像素坐标和触摸接收者。不能将模型生成了JSON或看似合理的坐标视为动作正确。

605的备忘录成功包含一次模型决策和五项类型化动作，不是五轮独立规划，也不等于任意应用探索能力。当前文本路径会拒绝缺乏grounding的空节点点击。608起修复了视觉模型误走文本节点过滤的问题，但仍保留视觉观察与输入归属检查。

工具修复还解决已完成的推理输出在解析异常后被误判为未完成并取消worker的问题。完成返回应进入正常会话收尾；动作解析失败仍是原业务失败，不能改成成功。

## 已有速度与质量数据怎样解释

589版32请求ABBA比较中，Qwen严格12/16、Mini15严格14/16；非航班子集各12/12，格式及正常关闭各16/16。Qwen第一回调约13.1025秒、warm约2.810秒，Mini约19.4915秒、3.745秒。它是四类样例重复测试，温度、cache与RAM状态没有充分控制，不是32个独立App，更不是对所有应用的总体准确率。

历史单项Notes：LFM3约42.457 tokens/s和15.803秒业务，Qwen约16.171 tokens/s和22.402秒；LiteRT GPU文本Notes约28.009 SDK tokens/s和25.676秒业务。不同版本、样例、计时范围和缓存状态下的数字不能直接拼成统一性能榜。

最终选择应比较任务成功率、正确工具率、TTFT、完整任务时间、PSS/DMA占用、温升、后台持续性和退出可靠性。当前优先选择已有完整业务与关闭证据的轻量模型，再增加视觉覆盖。

## Hexagon后端与数值正确性

当前固定GenieX为v0.13.0提交 `4049bea75d67e4e4c5b376baba7da3c4f5990c53`；相关llama固定提交 `56354d960f6da37d0de1d52f3cc5254b24298423`。ABI未显式设置batch时，上游初始化路径存在2048/1024默认值及NPU预热回退512/256/128。成功初始化和回退不是数值正确性证明。

上游issue24201曾报告Snapdragon 8 Elite v79、旧版本Qwen4/9B在部分batch设置下的问题。该issue关闭或相关会话发现修复合入，均不能单独证明当前所有batch数值正确。需要固定同一权重，在CPU参考与HTP上比较超过32 token的prefill、有限值、输出或logits、工具决策，以及实际采用的batch。单token的all_positions比较不足以覆盖该风险。

来源：[GenieX固定params.cpp](https://github.com/qualcomm/GenieX/blob/4049bea75d67e4e4c5b376baba7da3c4f5990c53/sdk/plugins/llama_cpp/src/params.cpp)、[llama.cpp issue24201](https://github.com/ggml-org/llama.cpp/issues/24201)、[PR27785](https://github.com/ggml-org/llama.cpp/pull/27785)。

## 更大MoE：可行方向与当前限制

Mobiinfer-Android v0.4.9采用专家缓存、分层装载、CPU/Hexagon协作和可选推测解码等路线，值得作为独立候选评估。固定提交为 `e5ecac58707e3ba709070632a5fe7495dff0f381`。

其Qwen4 Q2＋DFlash2的34.1 tokens/s数据来自 **Snapdragon 8 Elite Gen 5 v81**，不能写成这台第一代8 Elite v79的速度。作者列出的v79 Mini4.7/Qwen3VL数据也仍是上游设备测量。

| 候选包 | 上游完整大小 |
| --- | ---: |
| Qwen4 Q2 | 24,791,840,811字节 |
| Qwen4 Q3 Compact | 28,318,754,061字节 |
| Mini4.7 Q2文本 | 12,085,731,803字节 |
| Mini4.7 Q3视觉 | 19,315,173,512字节 |
| Qwen3.5 MoE Q2 | 15,056,594,884字节 |

较低bit降低存储和带宽，但也可能损害路由与工具质量。卸载专家能降低常驻内存，但miss会增加UFS读取和尾延迟，且OS、目标App、KV、图像编码及DMA内存同时占用资源。配置文件中的6.6/7.5/9.7 GiB估算不能当作本机PSS/DMA实测。

当前候选还需处理native加载超时后的实际工作线程退出、与Hepta严格工具协议的兼容、正常CLOSE、崩溃恢复和后台主屏资源争用。Mobiinfer Android相关许可证要求商业使用另行书面授权；不能只看仓库某一个宽松许可文件，就将整套Android实现当作可直接商业集成。现阶段不将其未经验证地替换手机默认方案。

来源：[v0.4.9](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.4.9)、[固定README](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/e5ecac58707e3ba709070632a5fe7495dff0f381/README_EN.md)、[Android许可](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/e5ecac58707e3ba709070632a5fe7495dff0f381/Android-App/LICENSE)、[Hexagon说明](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/e5ecac58707e3ba709070632a5fe7495dff0f381/Android-App/HEXAGON_RUNTIME.md)。

## 背景操作限制属于系统和应用问题

模型变大不能解决Android任务复用、工作资料未登录、受保护窗口、动态观察过期或共享任务协调器冲突。模型推理可完全在机内，App联网和支付授权仍由应用业务决定。

来源：[Android多显示Activity启动](https://source.android.com/docs/core/display/multi_display/activity-launch)、[Managed profiles](https://source.android.com/docs/devices/admin/managed-profiles)。
