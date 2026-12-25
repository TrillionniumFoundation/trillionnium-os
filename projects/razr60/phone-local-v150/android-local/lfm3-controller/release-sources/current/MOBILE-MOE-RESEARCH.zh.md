# Qwen4 闪存流式 MoE 引擎：作者原件核查

## 结论与本机定位

afsozer 的实现值得列为本机 SM8750/v79 的后续候选：作者明确在同芯片的 Honor Magic7 Pro 上报告过运行，公开代码也包含 Android App、JNI、Hexagon HVX 和本机工具调用接口。MrOplus 的实现展示了另一条 CPU、HVX 与 Vulkan 同时工作的路线，但公开实测设备是 8 Gen 3 和 8 Elite Gen 5。两者都不能直接替换当前 Hepta 的 Qwen3.5-4B profile；本轮没有下载权重、构建引擎、运行手机或取得本机 Qwen4 业务成功证据。[A_README](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/README.md) [H_README](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/README.md)

本项目默认仍为Qwen3.5-4B Q4_0、NPU / 8192 / 4；本次公开源码597已完整构建、签名和独立重建，手机最后核实安装596，597实机验收待完成。589正常32请求的严格评分与首请求／同实例第二请求延迟见[MODELS.zh.md](MODELS.zh.md)；Notes593与Calculator592已有业务及三份关闭原件闭合。[当前状态](STATUS.json) · [Notes593](evidence/Notes593-verified-close.md) · [Calculator592](evidence/Calculator592-verified-close.md)。下文原研究、固定Git快照与历史样本不重跑、不改记版本；Qwen4仍无本机生成或业务验收。作者短跑速度不等于Hepta工具任务成功率，afsozer快照中改变专家路由的性能／热策略仍须与质量一同评估。

本报告保留先前三个 Git 快照的研究，并在第6节追加本轮独立读取的三个固定源码版本；每个新增来源链接都固定到可解析的完整 commit。只保存研究结论和来源链接，模型与第三方实现按各自原项目取得。

## 当前上游复核与默认方案

研究日期按用户时区记为2026-12-22。更大MoE在SM8750上已有可行性证据，当前默认选择仍以本项目工具覆盖、完整任务时延和实际结果为依据。NPU的会话映射窗口、整机RAM、DMA缓冲、UFS专家文件和系统page cache分别记账；激活参数量小不表示全部权重只占相同内存。[llama.cpp Snapdragon说明](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md)

Qwen官方Qwen4-35B-A3B模型卡记录2026-12-07更新MTP模块而主权重不变。模型格式支持和手机运行时可用性须分别验证。[官方卡](https://huggingface.co/Qwen/Qwen4-35B-A3B)

Robinheqd当前作者表在Galaxy S25 Ultra / SM8750、42输入及128输出token上，持久doorbell为2.57 token/s、TTFT18.60秒、总68.42秒；MTP K=2为1.19 token/s、总125.75秒。该样本说明额外专家读取与验证可抵消推测收益，2.86GiB DMA-BUF也不是整机内存峰值。[作者原表](https://github.com/Robinheqd/qwen4-hvx-cdsp-engine)

Jimesarrice当前master README显示另一组SM8850/v81实验：专家主要在CPU流式读取，NPU仅加速部分投影；短任务NPU decode4.20、CPU3.70 token/s，但总请求分别16.87和16.12秒。下文固定提交的26.40/21.08数字有不同构建与草稿条件，不能把两者混写为当前master、SM8750或本机成绩。[当前README](https://github.com/Jimesarrice/Qwen4-Android-Stream)

MiniCPM5-15B-A2.5B官方说明其15B总量、2.5B激活量和端侧工具能力；iPhone18 Pro Max速度不能移植到本机表。本项目compact模型历史完整资产为6,825,993,673字节，完整任务与资产导入分别核验。[MiniCPM5官方卡](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

本机历史Qwen Note的17.412秒App请求、27.946秒资源至最终读回，与0.577秒生成阶段首字是不同计时边界；选择大MoE必须比较完整任务，而不仅看decode。当前实测和最终清理策略见[MODELS.zh.md](MODELS.zh.md)。以下保留固定源码快照及其明确条件。

## 1. 硬件、速度和存储口径

| 路线 | 作者测量对象 | 可引用的作者结果 | 不可混用的边界 |
|---|---|---|---|
| afsozer/hexagon-qwen4 | Honor Magic7 Pro，SM8750，12GB RAM，UFS 4.0 | README 的动态 MTP 140-token chat 为冷却状态11.60、降频10.06 token/s；另一个 v1.3 CLI/采样配置报告10.97及11.28–12.61 token/s | 这些是不同模式、提示和热状态。不是 Razr 实测，也不是本项目任务总耗时 |
| MrOplus/hexqwen | Galaxy S24 Ultra：8 Gen 3；Galaxy S26 Ultra：8 Elite Gen 5 | 原 S24 3GB expert cache 一轮128 token/14.28s，日志8.90 token/s；S26原三轮8.66/9.64/10.33，256-token两轮9.86/7.76 | 不能把 S26 Gen5 当 SM8750；原日志的吞吐字段与总 token/墙钟简单相除略异，保留原字段 |
| yuichi31 的 S25 分支 | 脚本自述Galaxy S25+；结果未嵌入完整设备身份链 | valid sweep 四组48 token，服务端字段4.49/5.70/5.95/5.43 token/s；HTTP墙钟12.549/10.651/10.250/11.020s | 分支 README 与 upstream README Git blob 完全相同，其9–12 token/s表仍是 Honor；分支另有真实形状的运行JSON，应单列，不能抹掉也不能升级为独立硬件认证 |

表中来源分别为 [A_README](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/README.md)、[H_S24](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/metrics/s24_cache.txt)、[H_S26](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/metrics/s26_first.txt)、[Y_SWEEP](https://github.com/yuichi31/hexagon-qwen4-s25/blob/1343248b4d34fa6f859b9bf1e6acea25e38d9918/results/baseline_sweep_valid.json)。S25脚本有 warmup，随后发48-token测量请求；`tok_s`取 SSE完成事件，`wall_s`包住HTTP请求与读取。两者不是同一个计时端点。原结果有进程RSS/HWM及系统MemAvailable，未给DSP完整归属峰值。[Y_SCRIPT](https://github.com/yuichi31/hexagon-qwen4-s25/blob/1343248b4d34fa6f859b9bf1e6acea25e38d9918/scripts/baseline_sweep.py)

### 权重、激活参数和内存不能相互替代

afsozer 的作者口径为35B MoE加20B Engram，共约55B存储参数；“A3B”描述每token激活规模，不表示只有3B权重需要落盘。打包器明确针对名为 `Qwen4-35B-A3B-OBLITERATED-oQ4e-mtp` 的发行，主文件约为dense2.35GB、experts18.12GB、Engram12.80GB、embedding0.54GB；MTP、视觉或可选BF16表是额外配置。打包器搬运已量化张量，不能据此证明它与官方原始检查点的逐tensor等值。[A_PACK](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/scripts/pack_qwen4.py)

MrOplus README使用另一个命名发行 `Qwen4-35B-A3B-GSQ-RCO-IQ2_S`，约13.4GB模型文件加21.8GB n-gram表。作者列的RAM组成是CPU dense约0.6GB、NPU tiles1.34GB、expert cache3GB；这不是完整的峰值PSS或DSP测量。[H_README](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/README.md)

流式读取降低的是同时驻留量，仍消耗闪存带宽、缓存和电量。原S24 3GB-cache日志在128-token一轮读了13.29GB expert数据；6GB-cache实验反而出现0.13/0.11 token/s和明显热/调度恶化。不能由“本机总RAM较多”推导扩大缓存一定更快，也不能把一次请求结束后的MemAvailable当峰值。[H_S24](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/metrics/s24_cache.txt)

## 2. 数值与“完整模型质量”的实际边界

### afsozer：区分正常验证、可选近似和自动热策略

- 主模型输出验证与MTP草稿不同。代码及README说明65,536 shortlist用于草稿加速，主验证对248,320词表做CPU/HVX分片。greedy MTP实际调用主模型逐位置比较；不能把草稿词表缩小误写成最终输出只允许65K。有限token一致性是实现检查，不是全任务质量评估。[A_MTP](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_mtp.h) [A_README](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/README.md)
- 默认全8专家、router bias 0、nucleus 1。CLI同时存在减少专家数、加缓存偏置或剪低权重冷专家的可选开关；它们改变前向计算，不是单纯调度。[A_ENGINE](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_engine.c)
- **当前服务的明确例外**：`srv_q4_apply_profile_tunables_locked` 在cool模式，或balanced且thermal status≥2时，将nucleus设为0.90、冷专家最小权重0.035；cool模式另把缓存路由偏置抬到至少0.16。实际batch代码会保留至少4专家和RAM命中，剪去部分低权重冷缺页专家，再按条件重归一化。因此“当前App在所有热状态下都按原top8执行”不成立。只读审阅没有证明这些模式维持任务质量。[A_SERVE](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_serve.h) [A_BATCH](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_batch.h)
- 可选recurrent sidecar会重复核心层并混合hidden state；即便主权重文件不修改，前向函数已经改变。Off、Auto和3x结果应分别评估。[A_LOOP](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_loop.h)

QSA也要分层理解：模型本身包含稀疏索引结构，不能把一切稀疏都叫偷工减料；本实现还有INT8索引、量化KV、block选择及不同数值kernel。作者的短样本“bit exact”只证明其注明的局部对照，不自动覆盖原始BF16模型、所有上下文或工具质量。[A_ENGINE](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_engine.c)

### MrOplus：同名架构也有数值模式差别

生产代码默认启用模型的QSA选择，超过相关阈值才使用稀疏cell；`HQ_QSA=0`为另一个dense模式。额外的HC重数量化是显式选项，源码注明会改变数值。[H_MODEL](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/src/model.c)

作者PROGRESS记录过FP32输入与旧Q8输入的logit差异；也记录过HC Q4的KL增大、top token排序变化，因而没有把该选项作为默认。其layer0/小kernel误差和短greedy MTP一致性，均不能替代完整长文本、中文指令、工具参数和保存重开业务评估。不同GSQ/RCO/IQ2发行与afsozer的oQ4e发行更不能只按token/s直接比较质量。[H_PROGRESS](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/docs/PROGRESS.md)

## 3. 工具调用与本机接入的真实差距

afsozer有实际的本机OpenAI兼容handler。代码把tools定义加入提示，接受JSON或XML工具调用形式并转为tool_calls；它还提供取消标志和忙状态拒绝。**已读Qwen handler没有本项目那套节点白名单、受约束动作grammar、task/owner/generation身份和once证明**；OpenAI形状不等于可直接把输出交给Android执行。当前handler也未提供本项目请求级native receipt/清理证明格式。[A_OAI](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_openai.h)

其服务只绑定localhost；停止请求设atomic abort，空闲watchdog在300s后卸载。这证明它有手机本地服务设计，不能代替本项目任务结束后原严格退出、RPC drain、原owned PID双absence和期限条件。[A_SERVE](https://github.com/afsozer/hexagon-qwen4/blob/50acdcf613409167d4202fc639383e9aa3467894/src/qwen4_serve.h)

MrOplus已读入口是CLI和交互式文本。当前参数处理没有JSON schema/grammar或OpenAI服务入口；MTP在交互模式或非零温度下会被禁用。不能把“有chat模板”写成“现成Hepta工具适配器”。[H_MAIN](https://github.com/MrOplus/hexqwen/blob/6f9a7b0b193f22aab7a6b72b3fc3a144c18b6d84/src/main.c)

若后续要验证，两条路线都应作为独立且固定模型身份的新适配器：先锁定文件与构建、明确不改变专家/热策略的对照配置、只生成短工具计划，再验证取消/真实native请求/内存和最终业务。该段是**后续设计建议**，本轮没有执行，也没有授权模型输出新增Android权限。现有GenieX0.13或Mini15 v0.5.11库不会因架构名字相似而自动具备这些自有packed/gguf、KV、专家缓存、FastRPC接口。

## 4. 与本机版本化结果的关系

本机已有Qwen3.5-4B Note成功原件：1模型请求、5接受动作、独立重开精确读回，任务创建至最终goal AX为25.239s；App native receipt为14.827s，generation TTFT568.833ms，decode16.597870 token/s。新进程首请求是process-cold，文件页缓存冷度未知。原hardware_execution_independently_verified=false保留。上述数值来自本机已封存的业务原件，**与作者Qwen4不同模型、提示、token数、热状态和计时端点，不作性能排行榜**。

新增557原件另记录24.005s资源至最终AX、13.949s App请求、570.573ms generation TTFT和16.646492 token/s decode，详见[NOTE557-QWEN-FACTS.json](NOTE557-QWEN-FACTS.json)。它不是外部作者Qwen4跑分，也不是跨模型受控对比；硬件与native-file独立验证仍false。

历史556 Qwen Note另有独立单样本：1轮模型、5个接受子动作，保存离开重开和清理通过；业务资源至独立最终AX为25.008s，App请求14.833s，generation TTFT581.027ms，decode16.458674 token/s。系统MemAvailable下降约3.405GiB并非RSS或峰值；硬件独立验证与native-result文件独立读取标志仍false。完整口径见[NOTE556-QWEN-FACTS.json](NOTE556-QWEN-FACTS.json)。该样本既不替代上面的554原值，也不是557结果。

历史554的Mini15普通Note封存记录为：6个native请求均完成并接受，但模型后续点到搜索栏、没有可靠离开重开，最终goal=false。该记录不能概括后续版本的Mini15表现。较大模型可推理与工具闭环成功是两件分别核验的事实；它不构成本轮Qwen4实现质量结论。

本机结果的公开范围、实际配置及验证记录见 [VALIDATION.md](VALIDATION.md) 和 [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json)。原始私人设备记录继续保存在设备工作区，公开文档仅提供摘要与固定摘要值。

## 5. 证据等级与未完成项

本轮完成：作者仓库固定快照、原始文本指标、关键前向/工具接口静态阅读，以及与本机已存在事实的口径区分。未完成：Razr上的Qwen4加载、DSP兼容、峰值内存、持续温度/电耗、完整模型质量与三业务工具成功率。这些保持unknown，不能由作者同芯片运行推定PASS。

优先级判断：**afsozer为同芯片且已有App/工具API的研究候选；MrOplus为异芯片实测的混合执行候选；当前4B仍有本机实际成功证据。** 是否更换默认应由同一业务的真实正确性和总耗时决定，而不是模型参数量或局部吞吐。

## 6. 新增三项固定源码核查

本节仅核对公开第一方材料，没有下载权重、构建第三方引擎或新增手机执行。作者测量、框架能力和本机业务证据分别列示；这些结果不改变默认 Qwen3.5-4B 配置。

| 来源 | 原件可支持的事实 | 本机适用边界 |
| --- | --- | --- |
| Robinheqd/qwen4-hvx-cdsp-engine | 作者 Galaxy S25 Ultra / SM8750 / v79；42-token prompt、128-token输出，默认 persistent-doorbell 的2.57 token/s、TTFT18.60s；MTP K=2为1.19 token/s、17.81s | 同芯片作者样本，非Razr运行；2.86GiB为默认DMA-BUF映射量，不是总RAM或峰值RSS |
| alibaba/MNN 官方文档 | MNN_HEXAGON为独立后端，用HVX/HMX算子和FastRPC直接运行cDSP；明确列出SM8750/v79 | 框架支持说明，没有本机Hepta模型或业务成绩；不支持算子或缺失stub可回退CPU |
| Jimesarrice/Qwen4-Android-Stream | 作者REDMI K90 Pro Max / SM8850 / 16GB / Android16；两个短提示平均decode26.40与21.08 token/s；完整32K输入平均decode7.40 token/s、prefill1,141.29s | SM8850不是本机SM8750；短提示与32K长输入的构建、草稿设置、token数和计时均不同 |

### Robinheqd：2.86 GiB 映射量与 MoE I/O

[固定README](https://github.com/Robinheqd/qwen4-hvx-cdsp-engine/blob/634ba28c814e94dde919fc1bc4f67d55e1533e9c/README.md)记录默认128-token样本墙钟68.42s；MTP K=2样本为125.75s，其DMA映射量为2.89GiB。不能只因MTP首字略早就认定整轮更快。默认2.86GiB涵盖固定映射和工作窗口，另外还有Linux页缓存、ARM主机及系统资源，不是整个模型进程的峰值内存。作者报告的零CPU scalar fallback也不等于手机总CPU使用为零。短样本的内核对照不代替中文工具计划、取消和保存重开业务验证。[R1]

### MNN：direct Hexagon 不意味着所有算子都在DSP

[固定官方npu.md](https://github.com/alibaba/MNN/blob/24563667d4c923a6f67591a0132141a84b1e2ebb/docs/inference/npu.md)区分QNN构图与MNN自带的Hexagon算子库，并列出v79专用skel。它要求对应硬件与构建，不能跨架构借用产物。文档明确说明不支持的算子会走backup backend，stub缺席时也可能整体回退CPU。因此菜单选择、App能生成文本都不能证明全算子DSP执行。当前Hepta的GenieX原回执不能被换名成MNN实测；这只是另一条已文档化的后端路线。[R2]

### Qwen4-Android-Stream：短提示与32K分别计量

[固定README](https://github.com/Jimesarrice/Qwen4-Android-Stream/blob/e5eb87ced23fcab6655c6543424ccee54768da61/README.md)的两个短任务为84/77输入token、各128输出token，使用DFlash2草稿，各四轮等权均值。32K组为32,768输入、32输出token、三轮不同构建，使用Q8 KV且关闭草稿；输入是合成文本。首个输出token计入prefill，decode按剩余token计，prefill不含模型加载和部署。因此1,141.29s不能省略，也不能把26.40/21.08当整个任务每秒完成量。未据该作者的SM8850短跑结果推断Razr持续温控、峰值内存或工具正确性。[R3]

### 固定来源

- R1 — Robinheqd，完整commit `634ba28c814e94dde919fc1bc4f67d55e1533e9c`：[README](https://github.com/Robinheqd/qwen4-hvx-cdsp-engine/blob/634ba28c814e94dde919fc1bc4f67d55e1533e9c/README.md)。
- R2 — Alibaba MNN，完整commit `24563667d4c923a6f67591a0132141a84b1e2ebb`：[官方NPU/Hexagon文档](https://github.com/alibaba/MNN/blob/24563667d4c923a6f67591a0132141a84b1e2ebb/docs/inference/npu.md)。
- R3 — Jimesarrice，完整commit `e5eb87ced23fcab6655c6543424ccee54768da61`：[README](https://github.com/Jimesarrice/Qwen4-Android-Stream/blob/e5eb87ced23fcab6655c6543424ccee54768da61/README.md)。

本轮核对的是固定版本文档及其作者声明，没有独立重做作者跑分、硬件审计或模型质量测量。不同检查点、量化、草稿、热状态和prompt会影响结果，不能直接把这张表排成默认模型优劣榜。当前默认仍以本机已核闭环为依据。
