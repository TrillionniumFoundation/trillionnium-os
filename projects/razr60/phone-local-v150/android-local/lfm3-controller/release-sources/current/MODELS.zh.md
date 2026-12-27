# Razr 8 Elite 本地模型选择与实测边界

**本机当前优先方案是 LFM3-1.7B QAD Q4_0，NPU / 8192 上下文 / 4 线程；MiniCPM5 15B-A2.5B 保留为较大模型备用。** 这个选择依据已有的本地工具闭环、请求延迟和资源余量，适用于已接通且能独立核验结果的任务。它不表示 LFM3 在所有推理、视觉或 App 上领先，也不把更大的模型自动当成更可靠的执行器。

上游资料的时间边界为用户日期 **2026-12-22（America/New_York）**。本机证据按实际 APK、模型、运行配置和原任务分别记录；HOST 的文件时间、后续 release 或主分支更新不作为“截至当天已发布”的依据。尤其不能把后来 v81/v85 的 Mini5 100+ token/s 报告套给本机 v79。

**当前交付状态：本目录 568766005 已完成构建、完整回归、签名与正常安装；最后确认的手机版本是 568766005。** 当前 H 隧道连接中断，匹配的 C005 控制器尚未发布。手机最后保存的配置仍是 Qwen3.5-4B / NPU / 8192 / 4 / 10分钟40轮；LFM3 尚未通过普通界面保存，四项新 App 验收均未开始。下面的1002、994、637等历史结果保持原版本。实际安装、配置和任务状态以[STATUS](STATUS.md)、[接续入口](operator/RESUME005.md)与原回执为准。

## 1. 为什么先用 LFM3

| 选择 | 目前足以支持的结论 | 使用条件与不足 |
| --- | --- | --- |
| **LFM3-1.7B QAD Q4_0** | 单文件 1,049,615,680 B；多个历史版本有本机 Notes/Calculator 完整通过。1002 再次完成 Notes 保存、离开、重开精确核对，以及 Calculator 的实际按键与结果读回。 | 首选 `lfm3-1.7b-qad-q4_0 / npu / 8192 / 4`。必须有当前目标 App 的工具适配、有效观察和独立完成证明；携程/JD 的失败不能被笔记成功抵消。 |
| **MiniCPM5 15B-A2.5B compact** | 29 文件约 6.826 GB，已在 994 正常导入并全量核验，随后有真实 Notes PASS。分页专家可以在本机运行。 | 较大模型备用；准备和专家 I/O 成本更高。994 Calculator 失败，后来的 JD 还出现 1 轮模型直接报完成、0 业务动作而目标未达成。参数更多不保证规划更好。 |
| **Gemma4 E2B / LiteRT-LM GPU** | 637 与 LFM3 同 APK 的 Notes 各一次独立通过；提供另一条实际 GPU 工具路线。 | 历史 `gemma4-e2b-litert021-gpu-text / gpu / 4096 / 4`，MTP 明确关闭。保留为已证备选，使用前仍须核当次文件与配置。 |
| **Qwen3.5 4B Q4_0** | 历史 NPU Notes/Calculator 曾通过；GPU 路线也确实执行过模型和目标输入。 | 本机固定 CPU–HTP 数值门未通过；GPU Notes 另有 deadline/goal=false。不能因历史短任务成功恢复为无条件默认。 |
| **MiniCPM5-2B** | 固定 profile 声明了 1,561,318,368 B 的 Q4_K_M 文件和精确 revision/hash。 | 本页已有原件不足以证明本机完整导入、对应 NPU 工具合同及同任务优势。profile 或模型卡不是替换 LFM3 的充分依据。 |
| **Sico、GUI-Owl、LFM3-VL** | 有专门的截图/投影/工具接线，部分有真实推理或资产就绪证据。 | 仍须逐模型核文件、当前截图、后端与独立业务结果。其实际进度见第 6 节，不借用文本 LFM3 的通过记录。 |

文件身份来自 [ModelProfile](source/src/org/trillionnium/hepta/local/ModelProfile.java)、[Mini5 固定资产](source/src/org/trillionnium/hepta/local/Mini5MoePins.java)；历史实际业务与测量见 [版本化手机记录](PHONE-RESULTS.md)、[637 同版 Notes 对照](NOTALLY637-MODEL-COMPARISON.md)。LFM3 的官方手机部署资料见 [Qualcomm AI Hub](https://aihub.qualcomm.com/mobile/models/lfm3_1_7b)。官方部署支持与本项目的 GenieX、量化文件、工具 grammar、Android 执行器仍是需要分别绑定的层。

LFM3 成为首选有三个具体理由：其约 1.05 GB 权重占用较小；现有短工具提案有约 37–43 token/s 的历史 decode 样本；重要的 Notes/Calculator 成功由真实工具回执和新 AX 读回证明，而不是仅凭模型说“完成”。这三点支持当前工程取舍，尚不足以建立全 App、长任务或所有中文能力的排名。

## 2. 这台手机实际提供了什么

| 项目 | 已核事实 | 正确解释 |
| --- | --- | --- |
| 平台 | Snapdragon 8 Elite / SM8750，Adreno 830，Hexagon v79 | 不能挪用 SM8850 或 v81/v85 的内核与速度。 |
| 系统内存 | `MemTotal=15,913,943,040 B`，约 14.82 GiB | 这是系统报告总量，模型不能独占；也不是某次可用内存或峰值。 |
| v79 原日志 | threads 8、HVX 6、HMX 1、VTCM 8 MB；DMA64 disabled | 是该运行时的硬件枚举/配置，不是本文另测的并行吞吐或 TOPS。 |
| HTP 设备 | HTP0/HTP1 均 `phys=0`，`virt=0/1`；原 Qwen 请求实际选 1 个 HTP0 | 两个逻辑设备或 Mini5 两个会话不表示两颗物理 NPU。 |
| 原会话映射 | `session vmem=3,347,095,552 B` | 单会话映射量不等于整机 RAM 上限，也不是完整模型峰值。 |
| CPU 侧线程 | 默认配置中的 threads=4 | 不是四颗 NPU，不证明 CPU 不参与调度、分词、哈希或算子。 |

这些来自本机原 native 记录；详细来源保留在 [硬件与数值复核](RAZR-LOCAL-MODEL-SELECTION.md) 和 [历史资产/后端证据](MODEL-EVIDENCE.public.json)。Qualcomm 的官方产品资料给出代际 AI 性能提升 **45%** 及 INT4/INT8/INT16/FP16 等能力，未提供足以据此确定本机绝对 NPU TOPS 的数值。**45% 不是 45 TOPS**，也不能换算为一个模型的 token/s。[官方产品资料](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

实际 HTP 库、会话初始化、`device_resolved=HTP0`、offload 与无自动 CPU fallback 的原回执，比“设置选了 NPU”更强；它们仍不是独立 PMU 或逐算子硬件 trace。原日志的通用“offloaded 33/33 layers to GPU”在该次上下文指已选 HTP0，不能当成 Adreno 实测。Q4_0 是权重存储格式，也不表示所有计算均为原生 INT4。

## 3. 性能：分清准备、生成和完整业务

下表只保留已完整读取的原指标。**跨版本、不同 tokenizer、prompt、输出约束、上下文、冷暖与热状态，均未形成受控比较。** 尤其不要把一个引擎不含加载的请求时间，与另一个包含 hash/create 的时间直接相除。

| 原手机样本 | 输入 / 生成 token | 准备与请求区间 | 原生成指标 | 独立业务 |
| --- | ---: | --- | --- | --- |
| 637 LFM3 Notes，NPU | 219 / 53 | App 5.021 s；native 4.997617 s，包含该请求 hash/create 等准备 | SDK TTFT 116.642 ms；decode 41.68085520 token/s | 1 提案、5 accepted children；任务创建至重开 AX 14.576 s；PASS |
| 637 Gemma E2B Notes，GPU | 154 / 65 | 独立 prepare 18.657 s；请求 operation 6.940 s；SDK inference 2.311 s | SDK output 29.84736589 token/s；TTFT 未导出；MTP OFF | 1 提案、5 accepted children；任务创建至重开 AX 35.110 s；PASS |
| 994 Mini5 15B Notes，NPU | 234 / 40 | 独立 prepare 11.911 s；prefill 3.258229 s；decode 2.642164 s | 原 TTFT 3.265 s；按阶段计数计算约 71.82 prefill / 15.14 decode token/s | 1 提案、5 accepted children；原 workflow 10.297 s；保存离开重开精确核对 PASS |
| 620 LFM3 Calculator，NPU | 835 / 96 | App 7.419 s；native 7.386790 s，含首次准备 | SDK TTFT 754.270 ms；decode 37.0385 token/s | 完整表达式/结果及清理通过 |

637 的两个任务即使同 APK、同一类目标，也有不同分词、上下文与 exact-output grammar；其速率字段亦不同。994 Mini5 的 workflow 字段不包含上述独立准备的同一端点定义，不能当作“从点击开始到所有资源释放”的总耗时。表中 Mini5 两个 token/s 是 token 数除以原阶段时长的计算值，其他速率为原 SDK 字段。[637 原对照](NOTALLY637-MODEL-COMPARISON.md) · [620 原指标](PHONE-MODEL620-LFM3-FACTS.json) · [994 原件定位](#本次新增事实的原件定位)

1002 的较新证据补强的是工具闭环：Notes 为 1 模型/5 个 accepted children，精确保存、离开、重开；Calculator 为 1 模型/8 个 accepted children，真正执行 `137 * 24`，当前 AX 读回 `3,288`。两项 goal/cleanup 均通过，物理主屏与封面屏业务输入为零。这里不补造没有列入本页原指标的 1002 TTFT 或吞吐，也不把它们转记为 568766 的结果。

已有 589 ABBA 的 32 个真实请求属于固定输入的引擎比较，不是 32 项 App 业务；GOLD 字面匹配也不是完整语义准确率。更长历史原表继续保留在 [原文快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/4fb1c52bd7e0ef3b51126567f809e85d11d9e7ed/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MODELS.zh.md)，不在本页重复铺开。

## 4. Mini5 的 6.826 GB 安装与 3.65 GB 专家池

本机独立 profile 是 `minicpm5-moe15b-q3k-compact-r1`，使用固定 MobiInfer worker 与匹配的 v79 HTP 运行时，不能与 LFM3 的 GenieX 路线换名混用。模型为 15B 总量、约 2.5B 激活；它不同于 dense MiniCPM5-2B，也不同于 MiniCPM-V4.7 35B-A3B。固定 compact 资产包含 28 个 attention 层、27 个 routed 层，每层 160 个专家、训练 top-16。官方架构与部署背景见 [OpenBMB 模型卡](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B) 和 [部署说明](https://openbmb.cn/docs/en/models/minicpm-text/minicpm5-15b-a2.5b/deploy)。

| 数量 | 字节与含义 |
| --- | --- |
| 完整安装包 | **29 文件、6,825,993,673 B**，约 6.826 GB / 6.357 GiB |
| 专家落盘文件 | 27 × 216,268,800 B = **5,839,257,600 B** |
| 基础 GGUF | 986,587,680 B |
| 专家 manifest | 148,393 B |
| 已记录的运行窗口 | `cache_slots=92`，`prefetch_slots=8`，合计 100 个槽 |
| 对应专家池 | 100 × `slot_bytes=36,495,360` = **3,649,536,000 B**，约 3.65 GB / 3.399 GiB |

**3.65 GB 是这一运行窗口的专家池，不是全部专家落盘大小，也不是整个模型、进程或整机峰值。** 92 是缓存槽数量，不是 92%、92 MB 或每 token 的激活专家数；8 是预取槽数量。固定 planner 根据当次内存、预留量和 HTP 几何求窗口，不保证每次都取 92/8。它仍须容纳完整训练 top-16，不能为了省 I/O 用“只算已缓存专家”替代模型原选择。[固定文件](source/src/org/trillionnium/hepta/local/Mini5MoePins.java) · [模型描述](source/src/org/trillionnium/hepta/local/Mini5MoeModelDescriptor.java) · [运行计划与公式](source/src/org/trillionnium/hepta/local/Mini5MoeRuntimePlan.java)

另需预算 dense/shared 权重、F16 KV、prefill 工作区、DMA/CPU 中转、系统页缓存、Hepta 与目标 App。planner 的 `estimated_bytes` 明确不是 peak-memory proof。历史 558 对 Mini5 采到的 worker PSS 最大约 209 MB，不能写成“15B 只需 200 MB”；当时最低系统 MemAvailable 约 2.739 GB，同样不是独立完整 DSP/模型峰值。[历史内存原指标](MODEL-EVIDENCE.public.json)

994 正常 UI 导入后，独立只读验证 29/29 文件的大小与全 SHA，共 6,825,993,673 B；这推翻了更早文档“旧包退役，所以当前无可用 Mini5”的永久化说法。995 的正常 UI 随后删除 29 个外部传入重复 payload，保留导入的私有模型与小收据。导入、私有完整性、模型请求和目标业务分别验证；历史通过不代替每次运行前的当前文件与配置检查。删除逻辑字节不等于 `df` 净增空间。

Mini5 的实际不足也保留：994 Calculator 多次 Clear 后未形成要求的完整算式；1003 手选 JD 的一次请求在仍为登录页时直接返回 done，实际 0 个动作、goal=false。较大容量没有消除执行中的空报完成，不能用模型回答内容替代按钮回执或结果页。

## 5. 为什么 Qwen 与小模型候选还不能取代这条默认路线

Qwen3.5 4B 的本机固定数值复核顺序为 CPU1 → HTP1 → HTP2 → CPU2，使用相同权重、system、prompt 与 124 个输入 token。两次 CPU 互相逐字一致，两次 HTP 互相逐字一致；四组跨后端比较均未通过。代表性指标为 cosine 0.9794264701（门限至少 0.999）、relative RMSE 0.2018893892（门限至多 0.02）、JSD 0.00855315762（门限至多 0.001）。top-1 相同和一个短任务成功不能覆盖这些失败；这也尚未定位为某个确定 kernel 的根因。[原完整指标](QWEN632-FOUR-CONTEXT-METRICS.json)

Qwen GPU 的普通 Notes 后来确实执行过编辑输入，但在任务 deadline 时 goal=false、cleanup=true。它不是“GPU 从未运行”，也不是业务通过。因此目前不把 GPU 当作已完成的替换默认方案。Sico4B 以 Qwen3.5 为基座，也不能只因语言文件和 projector 齐备就宣布其 HTP 数值门合格。

MiniCPM5-2B 的文件 profile、模型卡或作者分数只能支持候选筛选。要替换 LFM3，至少需要同一目标合同下的实际量化/运行时绑定、完整任务结果、首次与 warm 请求计时，以及正常取消与清理。现有已核原件没有给出足以完成该替换的 Razr 对照；本文不把“2B 比 1.7B 大”当成质量依据，也不替未验证的 NPU/GPU 后端补写支持声明。

官方 2026-12-21 的 [LFM3 DFlash2 文章](https://huggingface.co/blog/LiquidAI/lfm3-dflash2)是另一种情况：额外 338.8M drafter、对应目标模型、Liquid 运行时和 Galaxy S26 Ultra / SM8850 的约 178（文字）/195（视觉）token/s 暖机 decode，不能转为本机 SM8750 成绩。其当时的[模型卡](https://huggingface.co/LiquidAI/LFM3-1.7B-DFlash2)仍注明公共推理引擎支持未提供；现有 GenieX 或通用 draft 支持不自动证明这个 checkpoint 可直接接入本机。

## 6. 视觉路线：权重、请求、完整业务分开记录

| 路线 | 固定文件合同与已完成观察 | 当前实际进度 |
| --- | --- | --- |
| Sico-GUI 4B | 语言 2,634,336,864 B＋F16 projector 672,423,552 B；历史正常双文件导入及保留已证。 | 615 首轮截图推理和一次点击真实完成，第二请求 worker 失败；618 两轮正常退出但 Calculator goal=false。后来 838 scope 因 `visual request has no valid current input` 停在前请求输入链，没有新增成功业务或性能成绩。 |
| Sico-GUI 2B | 固定语言 1,286,904,448 B＋projector 668,227,200 B；旧公开审阅记有双叶完整 SHA。 | 保留通用视觉候选；本次没有新的当前文件盘点和完整业务 PASS，不能把 4B 记录改名给 2B。 |
| GUI-Owl 1.5 2B Q8 projector | 固定语言 1,056,784,160 B＋projector 445,053,216 B；profile 为 `gui-owl-1.5-2b-instruct-i1-q4_0-q8-projector`。 | 最近 568763 原任务配置为 NPU / 4096 / 4 / visual tools，但在 `PUBLIC_HISTORY_PROTECTED_CHANGED` 停止、模型未启动。这不是 GUI 能力或速度实验；profile 存在不替代权重就绪原件。 |
| LFM3-VL 2B | 语言 1,049,615,648 B＋F16 projector 378,996,032 B，共 1,428,611,680 B；历史普通设置有两叶就绪观察。 | 已有语言 NPU＋图像 GPU 的 tools 路线；没有本页可引用的完整视觉业务 PASS。不能借用文本 LFM3 的 Notes/Calculator 成功。 |

文件合同见 [VlmResultContract](source/src/org/trillionnium/hepta/local/VlmResultContract.java)；早期 Sico 和 LFM3-VL 事实见 [技术审阅](TECHNICAL-AND-PHONE-REVIEW.zh.md) 与 [已有视觉资产说明](MOBILE-MODEL-RESEARCH.md)。这些旧文中的“当前默认”仍是其原检查点，本文的选择与状态以本页开头为准。

615 Sico 首轮是有价值但有限的实测：1224×2992 截图，2999 prompt tokens（含 1000 image tokens）、75 generated，App 47.030671 s、native 46.477992 s；multimodal prefill 17.747926 s、constrained decode 11.776827 s，**未导出 TTFT**。原软件回执是语言 HTP0、视觉 GPUOpenCL/Adreno830；12 个采样点的最大进程 RSS 903,438,336 B、HWM 928,362,496 B，不包含可证明的全部 GPU/DSP 峰值。最终任务仍失败。[615 原指标](PHONE-MODEL-CALCULATOR615-SICO-FAILED.json)

[微软 Sico](https://huggingface.co/microsoft/Sico-GUI-4B) 的 AndroidWorld 54.3% 与 [GUI-Owl](https://huggingface.co/mPLUG/GUI-Owl-1.5-4B-Instruct) 的作者表 69.8% 来自不同评测和执行器，不是本机胜率，也不能拿 4B 的分数给 2B。模型卡可说明值得研究的输入/动作能力；实际截图须与 user/display/task/window/frame 绑定，坐标仍经过现有执行器。没有合法当前 AX/截图时，不能把视觉模型当作跳过所有权或新鲜性检查的入口。

## 7. 35B MoE 能否在约 16 GB 手机上运行

**有原生运行可行性证据，但尚无理由将它作为当前日常 agent 默认。** 本项目历史 MiniCPM-V4.7 35B-A3B 的 43 文件共 17,769,032,040 B，曾完成原生生成与正常 worker 退出；其 text-only 配置关闭 mmproj/draft。这证明通过专家分页可以让落盘总量超过物理 RAM 的模型工作，不证明完整 Android 业务、所有上下文或长期热稳定性通过。[原资产与 515 记录](MODEL-EVIDENCE.public.json)

另一个 Qwen4 compact-v2 历史包为 43 文件、27,547,187,520 B；它还有 PLE/ngram 等额外存储，不能与 Mini4.7 或 Mini5 按“35B/A3B”名称混算。[官方模型说明](https://huggingface.co/Qwen/Qwen4-35B-A3B) 中的总量、激活量、可选 MTP 和本项目打包版本需要分别说明。第三方 repo 在其他手机上的 token/s，不构成本机业务测量；发布日期晚于本页资料截止日的更新不参与“当时可选方案”结论。

实际约束有四项：

1. **闪存容量与吞吐。** 所有权重仍要完整落盘；重复 staging 可以在独立导入核验后清理，但专家 miss 仍须读 UFS。粗略吞吐上界受“有效读带宽 ÷ 每 token 未命中的专家字节”限制，本机没有可用于填入此公式的受控持续带宽实测。
2. **同时驻留工作集。** dense/shared 权重、专家池、KV、prefill 工作区、DMA 与目标 App 共同竞争内存。单进程 PSS、系统 page cache 和设备分配不能直接相加而不检查重叠。
3. **长上下文和首请求。** 较小激活参数不消除 prefill、KV 和冷缺页；短 prompt 的 decode 速度不能说明长文或多轮截图的等待时间。
4. **数值与工具质量。** 预取和缓存可改变调度；减少专家数、给缓存专家增加路由偏置或跳过未命中专家会改变计算，必须另作质量说明。草稿/MTP 也需目标验证，不能假定必然加速。

因此更合理的分工是：LFM3 承担已验证的快速工具任务，Mini5 按明确需要作为较大备用，35B MoE 留在有完整权重、内存余量与特定质量收益证据的独立实验路径。不要由“能生成文字”直接跳到“能稳定完成手机代理任务”。

## 8. 接下来怎样判断模型是否真的更好

当前最有价值的比较是相同 owner 目标、同 App 版本、同量化身份与输出合同下，记录冷/暖准备、首个有效动作、全部工具回执、最终真实页面和清理。对 Notes 看保存后离开重开；对 Calculator 看真正按键与当前结果；对 JD 搜索看 **literal type → accepted submit → 新鲜结果页**，只在建议/历史页看到原词不能算成功。携程必须读回正确路线、日期与真实航班/价格，不能用首页点击或模型描述替代。

1002 的 Notes/Calculator PASS 与 Ctrip/JD FAIL 已说明：失败可能在模型规划、页面观察、工具适配或生命周期，不能只按模型参数量归因。较新的 568761 LFM3 Notes 在 CREATE 已接受后，TITLE 因新鲜性检查拒绝；JD 短搜索实际 9 轮、6 个输入（关闭登录和横向滚动），没有 literal query edit。这些仍是失败，不能由过去的成功覆盖。568766005 已在实际整包 JAR 上通过30个回归命令、854次候选调用和4,931项已报告检查，且已签名并正常安装；匹配控制器发布、LFM3 配置和新真机业务验收仍待 H 连接恢复。这些 HOST 检查不计作模型或手机业务成绩。全 App 覆盖、长期功耗、热稳态、人与后台并行、拔线与锁屏均不由本页现有样本推断。

### 本次新增事实的原件定位

这里只列公开复核需要的版本、原作业和摘要身份，不复制私人指令正文、截图或完整业务日志。

| 事实 | 原作业 / 完整原文件身份 |
| --- | --- |
| 994 Mini5 私有 29/29 完整性 | `1a2b3319c02-d253-314dc`；RESULT 65,726 B；SHA-256 `0261e44ff57fa9d768c61f19636d67c2c1c7944be32ceb74b40db96db09fab4b` |
| 994 Mini5 Notes、5 children、计时与重开 | capture `316f0`；RESULT 2,314,373 B；SHA-256 `c2ea05803d47be27ccb6e49c61b92f22751c24f2a287f57ebe03fed2c0f0774a` |
| 1002 LFM3 Notes 独立完成 | Start `1a2b4d4158a-d253-36966`；完整 stdout 3,425,074 B；SHA-256 `f26b469967b4095ede888f88cb389579e6f0e18c8091fa3b99bf8d906f2072ea`；只取匹配当前 task 的 business/general |
| 1002 LFM3 Calculator 独立完成 | Start `1a2b4d8f97b-d253-36a76`；完整 stdout 4,687,696 B；SHA-256 `5160020a66919637e2dde5ff484db4fae48020e67836f4ada82dbfd6d9b22680`；不读取其中历史 control 对象作为本次结果 |

原资料按各自模型和运行时许可证取得；本文没有新增模型下载、手机实验或基准。它更新默认选择与证据解释，不替运行时自动修改用户当前配置。
