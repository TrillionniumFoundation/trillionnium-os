# Razr 手机本地模型与后台执行：选型和验收依据

本文件记录截至本轮实际观测已获得的证据。源代码候选、已安装版本、单模型测试、App 业务结果分别标注；不把 HOST 测试或其他设备厂商跑分计入 Razr 的业务通过数。

## 选型结论

当前应优先完成 **LFM3 1.7B / Hexagon NPU** 的业务验收，以 **Gemma 4 E2B / LiteRT-LM GPU** 做独立对照。LFM3 在本机已有一次完整的 Notally 创建、保存、重新打开并逐字读回记录；当前证据不足以宣称它在全部 App 上最佳。默认模型的最终决定应由同版本、同任务、同工具接口的成功率、端到端时间、内存与持续运行情况决定。

Qwen3.5-4B 保留为已验证基线。它有实际备忘录成功记录，但四次独立上下文的完整比较显示：CPU 与默认 HTP 之间的四个配对均未通过预先固定的数值一致性门限。输出文本相同不等于所有数值门限通过，不据此伪造通过或自动更改阈值。

## 已在此设备记录的结果

| 模型 / 后端 | 实际版本与任务 | 可用证据 | 尚未证明 |
| --- | --- | --- | --- |
| LFM3 1.7B / NPU | 630，Notally，task 1ec4c70f96164adaa8f26a2f1bad16e9 | 一次本地 write_note 提案，5 个 App 子动作，保存和重新打开后标题、正文逐字一致；App 推理 5,159 ms，native 5,135.468 ms，219 输入 / 53 输出 tokens，decode 42.902821 tokens/s | 不同版本的携程、购物或全部 App；持续运行功耗；硬件 PMU 计数 |
| Qwen3.5-4B / NPU | 632，Notally，task a36c010306224f7b939e5db30e450f67 | 一次 write_note 提案，5 个子动作及独立读回；App 推理 14,371 ms，native 14,347.903 ms，218 输入 / 49 输出 tokens，decode 16.891065 tokens/s | 与 LFM3 相同版本严格消融；全部 App；从开始到最终清理的总时长 |
| Gemma 4 E2B / GPU | 待本轮最终版本导入验收 | 官方 LiteRT-LM 文件已下载到 AI MAX 并完整校验：2,481,831,936 bytes，SHA256 3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415 | 该文件尚不能计为已在当前手机版本导入或成功执行业务 |
| LFM2.5-8B-A1B / MoE | 629，Notally | 实际测试未完成目标：18 轮、17 次点击、0 次输入文本 | 不能据此单独归因模型质量：它使用的通用 AX 工具接口与 LFM3 的 typed write_note 接口不同 |
| MiniCPM5-15B-A2.5B / MoE | 历史 582，Notally | 历史记录有 1 提案、5 动作成功；模型包约 6.826 GB | 历史包已在 592 清理，未在当前版本重新导入；该历史记录不能证明当前后端、当前速度或当前可用性 |

LFM3 与 Qwen 的上述数字是两次独立真实记录，模型版本、App 版本与 prompt token 数不完全一致，不能作为严格的模型速度倍率结论。工具工作流耗时也应独立于模型 decode tokens/s 记录。

## Snapdragon 8 Elite 应怎样利用

本机观测对应 SM8750、Adreno 830、Hexagon v79，MemTotal 为 15,913,943,040 bytes，约 14.82 GiB。系统、App、运行时、图形缓冲和 KV cache 都需要共享内存，模型文件大小不能直接当作峰值内存。

Qualcomm 官方材料给出的 45% 是相对上一代的 AI 性能提升和每瓦性能提升，不是 45 TOPS。官方页面列出 INT4、INT8、INT16、FP16 与 scalar、tensor、HVX 能力。本轮未获得足以独立确认此机绝对 NPU TOPS 的材料，不能拿其他平台的绝对数值代替。

- 官方硬件资料：https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform
- LFM3 Qualcomm 模型卡：https://aihub.qualcomm.com/mobile/models/lfm3_1_7b
- Google LiteRT-LM：https://developers.google.com/edge/litert-lm/overview

NPU 路线采用与 v79 匹配的实际 HTP 库并记录设备选择、完整 native 文件指纹、每次推理的后端和 fallback 状态。HTP 软件日志证明已选择对应后端，不能直接替代 PMU 对每个算子实际执行位置的验证。GPU 对照采用手机 Adreno 的支持路径，不把为更新 GPU 提供的专用二进制内核性能套用到 830 上。

上游 OpenCL 文档明确支持 Adreno 830，也区分 dense 与 MoE 的量化类型支持。未支持的算子可能回到 CPU；因此模型“可加载”与“整个计算按预期落到 GPU/NPU”必须分开检查。

- OpenCL 支持矩阵：https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/OPENCL.md
- Hexagon 架构说明：https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md

## 本机 Hexagon 原始日志的补充

632 版 HTP1 诊断的原 stderr 为 40,287 bytes，SHA256 32869a3bbde95bcdab6b415363a627c5ba486846c1f46d3e85bdf7709793b95c；对应原 native-result 为 4,822 bytes，SHA256 2d2147f2879638634cfa7ad38210c7fede4f2a966b1735997a2a303852361e4e。这些是该次实际软件读回和内存分配日志，不是厂商峰值跑分或 PMU 测量。

| 日志项目 | 原始读回 |
| --- | --- |
| 架构 | Hexagon v79；DMA64 disabled |
| hwinfo | threads 8，HVX 6，HMX 1，VTCM 8 MB |
| 注册设备 | HTP0 与 HTP1 的 phys 均为 0，virt 分别为 0、1 |
| 本次选择 | 仅 1 个 device：HTP0 |
| session vmem | 3,347,095,552 bytes |
| 层卸载 | 33 / 33；日志通用的 GPU 字样对应这里已选中的 HTP0 |
| HTP0 model buffer | 2,501.25 MiB |
| HTP0 KV / recurrent state | 256.00 / 50.25 MiB |
| HTP0 compute buffer | 138.00 MiB |
| HTP0-HOST model / compute buffer | 497.31 / 36.05 MiB |
| 功耗模式 | sustained_high_performance |
| 自动 CPU fallback 字段 | false |

两个虚拟 HTP 设备不意味着两颗物理 NPU。上述 buffer 分配也不能直接相加后冒充峰值 RSS。对更大 MoE，必须再验证专家映射和实际工作集，不能只看可注册的设备数量。

本次固定诊断的 SDK 记录 TTFT 为 170,194 μs，124 个 prompt tokens 的 prefill 为 735.883208 tokens/s，7 个生成 tokens 的 decode 为 16.278426 tokens/s。完整 native 阶段另记模型 hash 3,732.564 ms、create 6,161.908 ms、generate 810.784 ms。它包含诊断行为，不能套作普通业务端到端时间；但明确提示不能用短输出的 decode 速度忽略每次模型加载与校验成本。

## 更大 MoE 的可行边界

MoE 每 token 的激活参数较少，但所有专家权重、共享层、路由器和运行状态仍然需要存储。应分别记录：

1. 磁盘上完整模型及运行时文件的总大小。
2. 冷启动和持续推理的峰值 RSS、可用内存以及映射开销。
3. 专家缓存命中、闪存读取和路由切换导致的延迟。
4. 固定上下文长度下的 KV cache 和图形/业务 App 内存竞争。
5. 实际工具调用正确率和完成任务耗时。

### MiniCPM5 15B-A2.5B

官方说明为 15B 总参数、2.5B 激活参数，并提供 GGUF、MLX、GPTQ、LiteRT 等部署方式和专家预取路线。官方公开的约 3 GB 工作内存与预取速度示例针对 iPhone，不代表完整权重只占 3 GB，也不代表 Snapdragon 8 Elite 有相同速度。可作为手机较大 MoE 的下一阶段候选；应先恢复受支持的完整包并在 Razr 上重新确认后端、内存和业务结果。

- 官方模型页：https://openbmb.cn/docs/en/models/minicpm-text/minicpm5-15b-a2.5b
- 官方部署指南：https://openbmb.cn/docs/en/models/minicpm-text/minicpm5-15b-a2.5b/deploy

### LFM2.5 8B-A1B

较小激活参数和较大的总专家容量使它在内存允许时具备试验价值。现有本机失败记录需要先统一工具接口再比较，不能用反复点击的失败轨迹替代受控能力测评。当前本轮优先完成 LFM3 与 Gemma 对照，不重复下载一组未经业务证明的模型。

### Qwen4 35B-A3B

ggml-org 的官方 GGUF 页面说明模型包含额外约 20B 的 PLE n-gram 表，总 GGUF 参数规模约 56B，Q4_K_M 文件约 32.9 GB，不能仅用“35B × 4 bit”估计磁盘占用。页面的 PLE lazy loading 减少常驻压力，但不会消除全部权重存储、按需读取和缓存成本。在本机有限的共享 RAM 上，它应作为后续专家/PLE 分页研究，尚不能列为已配置可用的默认模型。

- 官方 GGUF：https://huggingface.co/ggml-org/Qwen4-35B-A3B-GGUF
- Qualcomm 实现说明：https://github.com/qualcomm/ai-hub-models/blob/v0.70.0/src/qai_hub_models/models/qwen4_35b_a3b/README.md

Hexagon 上游提到的约 3.5 GB 是单个会话的映射窗口，不是全机可用内存，也不是不可突破的模型总大小上限。上游有按需映射、解除非活动权重映射和多会话切分方案。是否已被本机安装的 74 个 native 库实现，必须按实际源代码和构建指纹核对，不能因最新文档写了就宣称当前 App 已支持。

## CPU / HTP 数值检查

协议顺序为 CPU1 → HTP1 → HTP2 → CPU2；使用相同 Qwen 文件、system、prompt、格式化 prompt 及 124 个输入 token IDs。每次是独立上下文。CPU 仅作为受控对照，未自动取代用户选择的 NPU 默认配置。

四次原始运行均已完成并取得全量导出；每次覆盖 248,320 个 float32 logits。CPU1 与 CPU2 的完整 logits 字节相同，HTP1 与 HTP2 的完整 logits 字节也相同。下面四项跨后端偏差在 CPU1/CPU2 对 HTP1/HTP2 的四个配对中完全一致：

| 指标 | 实测 | 固定门限 | 结果 |
| --- | ---: | ---: | --- |
| cosine | 0.9794264701 | ≥ 0.999 | 未通过 |
| max absolute difference | 1.8758840561 | ≤ 0.5 | 未通过 |
| relative RMSE | 0.2018893892 | ≤ 0.02 | 未通过 |
| Jensen–Shannon divergence | 0.00855315762 | ≤ 0.001 | 未通过 |
| top-1 | 两者均为 token 4754 | 相同 | 通过 |
| top-10 overlap | 10 / 10 | 单独记录 | 相同 |

四次均生成同样的严格 JSON，但输出字段是 total；原 prompt 要求 value。因此四次格式遵循均失败，不将字段改写后宣称模型正确。重复性通过不能替代跨后端数值门槛或指令遵循通过。

CPU2 的原进程已完成并在原 UI 中观察到 exit 0。最后一份历史文件已由独立只读导出完整取回：12 叶两次完整读取的字节和 stat 一致，原 UI、app/native receipt 与 prompt 均匹配；导出时前后实际安装为 633，实验本身仍标为 632。CPU2 logits 与 CPU1 的完整 SHA256 相同。正式比较的六个配对已全部计算，输入核验通过、无计算错误，四上下文联合门为失败。比较进程退出码 1 表示这一真实门槛失败，不代表分析未完成；未更改算法、阈值或拼接其他历史测试。

正式结果 RESULT.json 为 33,632 bytes，SHA256 209569999fcbe8df2600c4865553211c26670cfa0936b59cba0d8bdacd243d86；公开指标 PUBLIC-METRICS.json 为 16,308 bytes，SHA256 7f4f941ec0ff9a0c2ddcc8fb67260470faac104bd9b801cc3a8eba11d729e12c。原比较任务为 1a2b0ea8336-d253-2cbff。四次只是固定 124-token 输入的数值与格式检查，不能外推为全部任务准确率；历史五配置实验也没有在本轮重现。

同后端重复结果一致使跨后端偏差具有可重复性，但尚不能从这四次运行确定具体算子或根因。当前保留完整失败证据，继续优先验收 LFM3 / NPU 和 Gemma / GPU。

上游曾有 v79 / Qwen3.5 / 大 ubatch 数值异常的用户报告，但该 issue 标为 stale / closed as not planned。它是定位线索，不是本机根因结论，也不是已修复的证据：

https://github.com/ggml-org/llama.cpp/issues/24201

## 后台虚拟显示和 App 验收

Android 的 setLaunchDisplayId 并不单独保证 App 与主屏任务隔离。既有 task、launchMode、用户/资料、显示访问权限和窗口所有权都需要一起校验。实际执行采用明确归属的非物理显示，并绑定 App、user、task、窗口和显示代次；每次输入前重新检查，不把当前前台窗口当成默认目标。

- AOSP activity launch：https://source.android.com/docs/core/display/multi_display/activity-launch
- ActivityOptions：https://developer.android.com/reference/android/app/ActivityOptions

本轮已观察到的 632 携程失败发生在日期识别/价格文字边界，不是这次测试被主屏任务遮挡。它已到达指定日期页，但日期框与价格框 1 px 交叠触发保护，未点击日期，也未取得可验收的航班结果。新版正在合并日历几何修复和对应消费者验证，随后需真机重测。

632 小米商城查询返回 App 自身“数据错误，请检查网络是否正常”。没有 HTTP/TLS/DNS 证据时不能把这句话当成网络根因结论。

47 个通用 App 的后台首页验收与 3 个已有专用业务 App 分开记录。后台初始画面与完整 AX 获取成功，只能证明首页可观察；不能等同完成登录、查询、购物或其他业务。历史 Shield 首页失败，文件管理器首页通过；修复后要在最终实际版本重测，再继续剩余矩阵。

模型可以完全在手机执行；携程或购物 App 自己访问其业务网络不等于调用外部大模型。App Manifest 没有 INTERNET 权限、源码未发现远端模型调用是当前架构证据，不能扩写成对 root/native/全手机网络行为的全面证明。

当前记录也没有完成 USB 断开、手机重启和无线调试自动恢复的全链路验收。开启无线调试本身不会证明授权和后台服务在这些场景下自动恢复。

## 完成条件

最终发布应同时包含实际安装 APK/证书/版本、完整源代码与 native 对应关系、选定模型的唯一完整副本、同版本业务与隔离测试结果、明确的尚未支持项。所有 HOST 构建通过和历史成功都保留原版本标签。清理只删除本组已失去依赖的中间产物，不删除其他并行任务、当前模型或用户业务数据。
