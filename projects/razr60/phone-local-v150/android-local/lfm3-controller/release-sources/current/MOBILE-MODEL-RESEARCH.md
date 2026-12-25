# 手机本地模型与后台工具：当前方案、测量和边界

最终采用 **Qwen3.5 4B / Hexagon NPU**。**MiniCPM5 15B-A2.5B / Hexagon NPU** 已完成实机MoE验证，其29份实验权重随后退役，研究和任务原件保留。选择依据是手机上正确完成任务并正常退出的原始记录，再看等待时间和资源占用。模型能加载、能输出JSON、能完成工具任务是三个不同层次。

**592→593普通升级已完成，当前保留Qwen配置。** 593已有一例Qwen笔记完成保存、离开、按唯一标题重开及精确正文核对，模型与内外后台空间正常退出。593商品修复通过实际完整JAR的42个Java案例/127项检查与24个Python案例；手机三次输入被接受，但新结果页布局仍未通过核验，业务未完成，模型与内外清理通过。[当前手机结果](PHONE-RESULTS.md)

下文模型计时与内存比较来自**历史592的Qwen Notes、Mini5 Notes两次独立任务**，不是593新测量。两者都完成保存、离开、重开与精确核对；当时普通UI最后记录为Qwen→Qwen确认保存，不能写成本方执行了Mini→Qwen切换。[保持原版本的592投影](PHONE-MODEL-COMPARISON592-NOTES.json)

历史589的3个案例/2个App和同版32请求ABBA基准继续单列；历史592全部手机业务为4个案例/2个App，其中下文两条Notes仅是模型比较的证据范围，不是覆盖总数。593已核对1个案例/1个App，不能把旧版通过迁入本版计数。安装或某次idle通过也不证明后续时刻空闲。当前状态以[STATUS.json](STATUS.json)、[PHONE-RESULTS.md](PHONE-RESULTS.md)为准；普通路径见[中文使用指南](USER-GUIDE_ZH.md)。

## 1. 硬件与实际后端

项目设备已核为SM8750 / Snapdragon 8 Elite、Android16、16GB级内存；内核可管理内存约14.82GiB。它与SM8850、Snapdragon X及更新平台不同。Qualcomm的8 Elite产品资料给出的45%是相对前代的AI性能与每瓦性能提升，不能解读成45TOPS或本应用加速比例。[官方产品资料](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

| 方案 | 本项目的具体路径 | 当前用途 |
| --- | --- | --- |
| Qwen3.5 4B | 固定GGUF Q4_0、GenieX0.13.0、HTP0；8192上下文、4线程 | 最终保留的中文工具模型；593笔记通过，592 Notes/Calculator及自动选应用笔记另列历史 |
| MiniCPM5 15B-A2.5B | 固定Q3K compact专家文件、MobiInfer-Android v0.5.11隔离worker；8192上下文、4线程 | 已验证的较大MoE；592 Notes通过，实验权重已退役 |
| LFM3 1.7B | 已有NPU轻量路线 | 历史候选，未补记为589新业务通过 |
| Gemma 4 E2B | 已有LiteRT-LM GPU对照路线 | 保留研究方向；当前没有与前两者匹配的589 GPU业务测量 |

模型卡与运行时源：[Qwen](https://huggingface.co/Qwen/Qwen3.5-4B)、[Mini5](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)、[LFM3](https://huggingface.co/LiquidAI/LFM3-1.7B)、[Gemma](https://huggingface.co/google/gemma-4-E2B-it)、[MobiInfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android)。这些上游资料说明模型和后端能力，不证明当前APK已启用其全部特性；本项目固定版本与当前上游版本分开。

### Hexagon配置的含义

Qwen原回执报告HTP0、无自动CPU fallback。当前固定配置为MM_SELECT=2、FA_SELECT=2、MM_FWHT=0；上游说明前两项分别选择FP16 HMX矩阵与注意力计算路径。**Q4_0仍是权重存储格式**，不能把它称为FP16全权重模型。矩阵、注意力、KV存储及解码路径应分别判断。[GenieX llama_cpp文档](https://github.com/qualcomm/GenieX/blob/main/sdk/plugins/llama_cpp/README.md)

Mini5的原ready/manifest/回执记录两个HTP会话与arch79，映射也包含CPU和RPC库。两个逻辑会话不代表两块物理NPU；日志中的NPU选择也不等于已证明每个算子都在NPU。两条路线都没有独立PMU或逐算子利用率测量。

[GenieX0.14.0发布记录](https://github.com/qualcomm/GenieX/releases/tag/v0.14.0)是后续评估依据，当前已核运行库不会自动升级。其中四NSP默认值明确针对SA8797P，不能套到本机。Qualcomm2026年9月的Element Accelerator、扩大共享内存和新精度范围属于其[下一代平台说明](https://www.qualcomm.com/news/onq/2026/09/hexagon-npu-agentic-ai-architecture)，不能回填成SM8750已有配置。

## 2. 已有测量能支持什么

### 历史592的两次Notes任务

两次均使用NPU、8192上下文、4线程，分别在所选工作资料NotallyX内执行一轮本机模型决策和5个被接受的工具子动作。原任务终态的目标、工具流程与清理均通过，物理屏输入和外部模型调用均为0。模型输出没有充当成功证明：最终依据是保存后离开编辑器、精确唯一标题重开以及新AX中的标题/正文核对。Qwen原capture索引29个文件、Mini5为57个，均按原字节摘要核对；两份outer release均确认自身资源消失、其他任务未修改。[完整字段及原件摘要](PHONE-MODEL-COMPARISON592-NOTES.json)

| 原始指标 | Qwen592 Notes | Mini5592 Notes |
| --- | --- | --- |
| 本次模型请求 / 接受的工具子动作 | 1 / 5 | 1 / 5 |
| prompt / generated tokens | 191 / 29 | 209 / 29 |
| native TTFT | 336047µs，即0.336047秒 | 3166ms，即3.166秒 |
| native prompt处理 | 249382µs，即0.249382秒 | 3159.675ms，即3.159675秒 |
| native decode区间 | 1798041µs，即1.798041秒 | 2002.920ms，即2.002920秒 |
| native decode吞吐 | 16.128664tokens/s | 29÷2.002920＝14.478861tokens/s |
| 原App请求计时 | 15774ms，含该首次请求的启动路径 | 请求提交至接受5299.489790ms；准备阶段另计 |
| 独立App准备计时 | 原回执未单列，不补算成同一指标 | 12728.008068ms |
| 请求后App采样的系统MemAvailable | 5319925760B，约5.31993GB | 3058720768B，约3.05872GB |
| 任务终态、后台资源与外层UI | 全部通过；model exit0、broker exit0 | 全部通过；model exit0、broker exit0 |

**时间边界保留原样。** Qwen的App 15.774秒、native整体12.637285秒与native各阶段计时是不同边界。其native阶段依次记录hash 3251.197ms、vocab 559.236ms、create 6745.467ms、template/tokenize 25.770ms、generate 2047.684ms；前三段合计10555.900ms只表示这三个原native阶段之和，不是新造的App准备时间。请求回执产生时worker仍被保留，所以其中destroy/deinit尚未计时，也不能把该请求回执当作退出证明。

Mini5的准备与请求两个活动区间之和为18027.497858ms；准备完成到请求提交另有462.186458ms间隔，故准备开始至请求接受为18489.684316ms。native prompt加decode为5162.595ms，TTFT不含模型准备。上述区间均不包括后续5个工具动作、任务清理和外层UI释放，不能称为完整Notes端到端时间。两次标题/指令和tokenizer不同，也未控制温度或清空系统页缓存；不以15.774秒与18.027/18.490秒作同口径性能排名。[原计时域与公式](PHONE-MODEL-COMPARISON592-NOTES.json)

**内存只报告实际采样。** Qwen原请求前后系统MemAvailable分别为8989741056B、5319925760B；没有与Mini5等频的连续采样或完整worker/DSP峰值。Mini5的App四个阶段为：启动前8481505280B、ready时3120640000B、请求前3078459392B、请求后3058720768B；另有约29.004秒内57个native样本，其系统MemAvailable最小2836791296B（2.83679GB / 2.64197GiB）、worker PSS最大90206208B。连续采样最小值和App阶段值分开，不把它们合成同一“峰值”。整机可用内存、worker PSS均不等于模型或DSP全部占用，也不把两模型可用内存之差解释为独占权重差。

**正常退出与请求完成分开核对。** Qwen原任务终态和resource原件报告模型退出0、清理已知，broker退出0且输出到EOF，本次live/recents均消失；本次capture没有另收独立app-session退出叶，不能声称对未收叶做了独立回放。Mini5则同时收有App/原native终态、直接进程退出0、control读取结束，以及整代3次空读回、remaining/unknown均0、TERM/KILL次数均0的原件；整代证明仍限于原process group和generation标记，未扩大为所有escaped session均已证明消失。两次普通outer release只确认清理，不重新评价业务，因此release里的cleanup-only目标false不覆盖先前保存的业务PASS。

后端证据保持其实际范围：Qwen回执解析到HTP0且无自动CPU fallback；Mini5 ready记录arch79和两个HTP会话，原maps绑定本次worker及vendor RPC库。未测量逐算子设备利用率、完整DSP分配、功耗或FPS。当前默认继续Qwen，Mini5保留为已实际完成此任务的大MoE研究记录；这个部署选择还参考独立589业务范围及下述历史ABBA等待/资源结果，不依据12/16与14/16字面评分差异推断语义排名。

任务后普通设置记录为 `confirm-qwen`：前置与目标均为Qwen/NPU/8192/4，模型已选中故跳过选择tap，执行一次Save、取得fresh idle观察并释放本scope，0 Start、0私有配置写入。该记录证明这次设置确认与释放，不代替之后任何清理前的fresh guard。[普通确认原件投影](PHONE-MODEL-COMPARISON592-NOTES.json)

### 历史589版本的两条Notes短样本

| 原始指标 | Qwen Notes | Mini5 Notes |
| --- | --- | --- |
| prompt / generated tokens | 191 /29 | 209 /29 |
| native TTFT | 当前摘要未补值，不移用其他版本 | 3000ms |
| native decode | 约16.36796tokens/s | 1811.272ms，约16.01085tokens/s |
| App模型准备 | 本表不补造历史值 | 12400.306610ms |
| App请求提交至接受 | 本表不补造历史值 | 4923.552811ms |
| 工具与资源结果 | 保存、离开、重开逐字核对；原模型与本次空间退出 | 同类完整业务和退出证明均通过 |

Mini5从准备开始至请求接受为17777.105827ms，含453.246406ms段间间隔；两个活动段相加为17323.859421ms。这不是完整笔记业务端到端时间。标题、正文长度、tokenizer及准备条件不同，两条短样本不能支持显著优劣排名。[Qwen原摘要](PHONE-BUSINESS589-NOTES.json) · [Mini5原摘要](PHONE-BUSINESS589-MINI5-NOTES.json)

Mini5的56个原native采样中，系统MemAvailable最小2608390144B、worker PSS最大275403776B。前者是整机可用内存，后者只是worker采样；都不是完整DSP、模型或整机峰值。没有功耗、温度、FPS或GPU/NPU匹配对照的实测结论。

### 完整32请求ABBA结构化基准

本次固定在实际589版本，顺序为 **Qwen正序 → Mini5正序 → Mini5反序 → Qwen反序**。四个归档案例（Notes、航班、商品、只读）分别做冷、暖两次请求，每个模型重复两批，共 **4案例 × 2冷暖条件 × 2模型 × 2重复 = 32请求**。归档案例名称中的旧版本号仅表示素材来源；本次请求均来自589。这里有4个固定案例，不能称为32个独立业务案例，也没有把模型输出派发到对应业务App。[本次汇总与原评分来源](BENCHMARK589-PAIRED32-SUMMARY.json)

冷请求指新原始worker中的首次模型实例加载；暖请求是同一实例上的第二次相同输入。每个模型有8个原始worker、16条请求，两条请求共用一次worker关闭。因此两模型各16/16条请求都关联到正常关闭证明，合计是16个worker的关闭记录，不能重复计成32次独立关闭。手机没有为此重启，没有清空OS页缓存，也没有强停共享App；“冷”不表示闪存与系统缓存完全冷态。[原测量路径](source/src/org/trillionnium/hepta/local/LocalToolBenchmarkSession.java)

| 批次 | 请求数 | 格式符合 | 原GOLD全字段字面一致 | 关联正常关闭的请求 |
| --- | --- | --- | --- | --- |
| Qwen正序 | 8 | 8/8 | 6/8 | 8/8 |
| Mini5正序 | 8 | 8/8 | 7/8 | 8/8 |
| Mini5反序 | 8 | 8/8 | 7/8 | 8/8 |
| Qwen反序 | 8 | 8/8 | 6/8 | 8/8 |
| **Qwen合计** | **16** | **16/16** | **12/16** | **16/16** |
| **Mini5合计** | **16** | **16/16** | **14/16** | **16/16** |

按原GOLD全字段字面比对，Notes、商品和只读三类，每模型各4/4一致；航班为Qwen0/4、Mini5 2/4。六条未通过的原评分全部保留，不能用格式通过、模型正常退出或其他App的业务通过来覆盖。Mini5的两条航班字面不一致都发生在暖请求；这一小组重复样本不能证明暖实例普遍降低概念理解或任务正确性。评分程序、GOLD、原输出与原失败均未修改，没有新增推理。[原评分结果的脱敏投影](BENCHMARK589-PAIRED32-SUMMARY.json)

**分数解释修正：12/16与14/16仅表示原GOLD全字段字面一致率。** 共享基准SYSTEM只把 `trip_type`、`cabin` 声明为 `string`，没有给出 `one_way`、`economy` 的合法枚举或规范化映射。对本批Qwen反序原件的核查也确认，prompt、system、grammar三份实际输入均不含这两个规范字面值。原GOLD要求的英文规范字符串没有在这些输入中声明；`single` 或“单程”与 `one_way` 不同、“经济舱”与 `economy` 不同，不能据此证明模型不理解相应概念。因此这些原分数不能作为两模型语义理解能力的排名，也不能当作生产App完成率。机器可读汇总保留 `semantic_correct`、`semantic` 等原字段名，只将它们解释为原评分程序的字面匹配计数。[原合同](source/src/org/trillionnium/hepta/local/LocalToolBenchmarkContract.java) · [原输入域审计](BENCHMARK589-CONTRACT-INTERPRETATION.json)

下表每列均为8条原请求的中位数；括号只列App提交至回调时间的最小—最大值。所有时间使用原回执对应计时域，未把native TTFT、准备时间和App回调时长混成一个指标。

| 指标 | Qwen冷 | Qwen暖 | Mini5冷 | Mini5暖 |
| --- | --- | --- | --- | --- |
| App提交至回调，秒 | **13.1025**（10.513—15.049） | **2.810**（1.216—3.878） | **19.4915**（17.719—27.940） | **3.745**（2.399—11.441） |
| native TTFT，秒 | 0.4270165 | 0.428 | 3.857 | 1.9995 |
| native decode，tokens/s | 16.5551 | 16.7904 | 15.0591 | 22.3255 |
| 回调后系统MemAvailable，十进制GB | 5.3016 | 5.2975 | 2.9328 | 2.9301 |

App回调时长是生产测量代码记录的提交到回调间隔，包含该请求路径内的等待与准备开销；它不包含完整工具业务、人工操作或整个worker退出时间。native TTFT从后端自身的请求计时边界开始，不替代冷加载或App总等待。完整min/median/max、字节数和计数保留在[机器可读汇总](BENCHMARK589-PAIRED32-SUMMARY.json)。

MemAvailable约5.3GB与2.93GB是回调后整机可用内存，**不是模型或DSP峰值，也不能直接相减当作两模型的独占内存差**。本批Qwen没有同口径worker PSS记录；Mini5记录的子进程PSS也不覆盖完整DSP占用。两模型tokenizer不同，Mini5暖请求较高的tokens/s不能换算为通用业务胜率。ABBA顺序减少了单一先后顺序的影响，但未控温、未证明各批热状态相同，也没有PMU、功耗或持续帧率测量。

默认Qwen的部署建议依据独立App业务范围、本批更短的冷暖App等待中位数，以及回调后更多的系统可用内存；Mini5的成功与测量保留为大MoE研究记录，实验权重已经退役。12/16与14/16的原GOLD字面匹配计数不作为语义能力优劣或默认模型选择的依据。这里没有完成全模型公平排名、未见任务的胜率估计或跨设备性能比较。

### 航班基准与生产协议不同

原航班基准采用嵌套的 `tool + arguments` 对象，字段包括 `from_city`、`to_city`、`departure_date`、`adults`、`trip_type`、`cabin`。共享SYSTEM仅将后两个字段声明为字符串，grammar没有限定 `one_way`、`economy`；这两个规范值是原GOLD的字面要求，不是已向模型声明的枚举约束。生产typed航班提案使用七个平铺字段：`tool`、`from`、`to`、`departure_date`、`adults`、`trip`、`cabin`，并固定 `adults=1`、`trip="one_way"`、`cabin="economy"`及原指令的城市和日期。两者不是同一JSON接口。[基准合同](source/src/org/trillionnium/hepta/local/LocalToolBenchmarkContract.java) · [生产解析器](source/src/org/trillionnium/hepta/local/GeneralAppSearchProposal.java)

例如基准原件中的 `single` 与原GOLD的 `one_way` 字面不一致；既有Qwen正序原例中的“单程”“经济舱”也未匹配原GOLD的英文字符串。这些未声明规范值的差异不证明概念理解错误，应与生产解析器对明确协议的拒绝分开解释。生产解析器会拒绝错误枚举、错误结构或不等于原指令的参数；Qwen NPU生产请求还以原grammar限定这些字面值。拒绝后当前实现保留失败并进入关闭路径，**不会把合法enum反馈给同一任务再生成一次**，也不会自动把 `single` 改写为 `one_way`。所以不能把本次基准失败描述成“生产已经自动纠正”。[生产提交与回调](source/src/org/trillionnium/hepta/local/GeneralAppNativeSearchProposal.java)

实际589、592与当前593的该生产合同和提交代码相同；593生产变化仅为Manifest版本与Product查询叶。Qwen3.5 4B/NPU/8192/4有此native typed航班路径；另一专用入口是LiteRT适配器，**当前Mini5没有这条生产typed `search_flights` 接线**。Mini5能在结构化基准输出航班JSON，或已完成Notes，都不构成其typed航班业务通过。[航班适配范围](source/src/org/trillionnium/hepta/local/GeneralAppCalendarDateTool.java)

后续若需要生产纠错，最小扩展应在任何业务输入前返回明确字段/合法枚举，只允许原owner与目标绑定、原预算内的一次新生成，保留首个失败回执及请求计数；不能放宽解析器或改评分答案。本稿只记录建议，未为此修改当前源码、产物或既有结果。

## 3. 大MoE的收益与代价

Mini5官方模型为15B总参数、约2.5B激活参数；28层中第一层为dense，后27层各有160个路由专家，每token选择16个并使用共享专家。激活参数减少计算量，**不会消除完整权重的持久存储、专家缓存、KV和Android/目标App的内存需要**。[官方架构](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

本项目固定compact包29个文件共6,825,993,673B，约6.36GiB。实际峰值和存储访问成本仍须实测，不能仅按“2.5B激活”推算手机占用。35B及更大模型还会受到闪存带宽、专家缓存失配、冷启动和持续热状态影响；上游其他设备上的流式专家或推测解码结果，不能替代这台手机的完整工具任务。

官方Mini5 LiteRT包是另一条桌面/服务器CPU/GPU部署路线，其格式、量化和平台性能不能直接当作本项目Q3K compact Android worker的结果。[官方部署范围](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-LiteRT)

### 上游研究候选应怎样比较

下面保留此前研究已收录的作者资料与链接，本次593更新没有新增这些模型的部署或推理，也不把旧稿当成新一轮上游版本审查。它们说明值得后续验证的方向，不代替本机任务与关闭证据。

| 候选 | 作者报告的具体条件 | 与本机方案的边界 |
| --- | --- | --- |
| [LiquidAI/LFM3-1.7B-DFlash2](https://huggingface.co/LiquidAI/LFM3-1.7B-DFlash2) | 338.8M draft模型一次提出15个token，由1.7B目标模型验证。作者在Galaxy S26 Ultra / Snapdragon 8 Elite Gen5 NPU上报告五组均值：贪心214.3、模型卡采样177.9 tokens/s，**仅decode、不含prefill**。 | 新一代硬件与推测解码路径，不能外推SM8750。模型卡一处仍称公开推理引擎尚无支持，同时已链接Apple用的[lfm3-metal](https://github.com/Liquid4All/lfm3-metal)；不能据此笼统称无公开引擎，也未证实本机Android NPU已有可复用实现。 |
| [microsoft/Sico-GUI-4B](https://huggingface.co/microsoft/Sico-GUI-4B) | 作者AndroidWorld 116任务、三次运行均值为54.3%，基座Qwen3.5-4B为37.4%；报告使用GPU bf16 / vLLM。 | 有价值的视觉GUI专门训练结果，但不是本机NPU、工作资料后台隔离或当前工具协议的验收；不能把其基准成功率直接套到本项目。 |
| [hexqwen / Qwen4-35B-A3B](https://github.com/MrOplus/hexqwen/blob/main/docs/STATUS.md) | 作者采用13.4GB权重加21.8GB n-gram表、CPU+NPU+GPU协作；S24 Ultra/S26 Ultra所列持续或短程生成约7.4–9.6 tokens/s。 | 大量专家和n-gram依赖闪存，专家缓存、散热与长prefill均有成本；作者1050-token prompt约96秒。STATUS同页一处称已用QSA，另一处仍标未实现并列为后续工作，本稿不据此宣称长上下文或部署已就绪。 |

Mini5官方另报告iPhone 18 Pro Max在不限制内存时52 tokens/s、约3GB内存方案30 tokens/s；这是作者的另一平台与部署条件，**不是本机Q3K compact/NPU的测量**。本项目使用上述592任务原件及单列的589历史回执中的延迟、系统可用内存和正常退出记录，不用iPhone宣传值替换它们。[Mini5官方模型卡](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

因此最终保留Qwen默认模型；Mini5、LFM、Gemma、更大MoE和视觉模型的依据留在研究记录中。候选模型的上游发布不等于本机已经完成相同部署与任务验证。

## 4. 手机本地工具循环与虚拟显示

普通路径是启用通用任务、选择工作资料App或明确应用名称、输入指令、点击开始。模型和App执行器都在手机上。源码中存在“当前AX观察→本机模型动作→归属与语义复核→输入→新观察”的循环，工具包括当前节点click/type/scroll、有限wait、已提供的back和done；typed Notes/Calculator/Flight/Product是其中的专门适配器。[执行循环](source/src/org/trillionnium/hepta/local/GeneralAppSession.java) · [动作与结果](source/src/org/trillionnium/hepta/local/GeneralAppObservation.java)

该通用循环不等于已验证任意App任务。已知任务有独立结果校验；未知任务可以结束为模型报告，仍保留`goal_verified=false`并要求用户核对实际结果。付款、提交、发送、删除、登录、协议和含义不明的动作有原确认边界，密码等字段不作为普通编辑目标。每次只绑定一个所选工作资料安装；Mini5等观察绑定模型还需要手选App或在指令开头明确唯一应用。

Android启动可能复用已有task，单独指定launchDisplayId不足以证明隔离。因此当前实现检查真实用户、UID、安装、task、window、display及节点归属，把动作限定在本次拥有的后台资源，结束再核退出。工作资料账号与个人资料分开；本地推理不意味着商城、航班数据可离线取得。[AOSP活动启动规则](https://source.android.com/docs/core/display/multi_display/activity-launch)

当前手机路径需要root后台权限、Hepta无障碍服务及启用/解锁的工作资料。HOST外层虚拟屏用于复核普通UI，普通用户无需执行HOST create/release。源码入口可独立在手机发起，不等于已完成AI MAX退出、USB物理断开或重启后的实测。

控制器物理基线主要检查显示身份及本方资源是否逃逸，没有冻结全部主屏像素的要求。普通人工切App/滚动可能使非原子采样暂不一致而拒绝当前动作；**人工主屏并行、锁屏、断线、重启与FPS仍未完成专门实测**，不据架构作保证。

## 5. 当前593与历史实机结果

<!-- ROOT-UPDATE: RESEARCH593-CURRENT -->
593已安装，目前核对1个Qwen笔记案例、1个应用，包含1轮本机模型决策、5个接受动作、保存后离开与重开精确核对，以及模型、目标后台空间和控制窗口退出；物理屏输入与外部模型调用为0。593商品实际未完成结果核验；初始页首两项的设备管理AX根节点缺失、文件管理开始前锁占用均保留为失败，0项读取通过，相关后台窗口已释放。单字段及实际取消继续按本版原件验收。Hepta历史笔记卡另有读取错误与查看按钮不可用，原因仍在定位，Notally内的保存与重开验证不受此计数影响。

历史592有4个完整案例、2个应用：Qwen笔记、Mini5笔记、Qwen计算器和自动选择目标的Qwen笔记。计算器的1次路由请求加1次业务请求是2次本机模型请求，8个接受动作得到21,199；自动选目标笔记保留App路由记录，独立路由native回执未单独收取。上述历史成功不迁移为593成绩。[手机结果](PHONE-RESULTS.md)
<!-- /ROOT-UPDATE: RESEARCH593-CURRENT -->

592的小米商城任务在输入前遇到工具栏结构变化。原页面的5个工具栏控件保持相同，下方出现搜索建议区，触发了过宽的根子节点数量比较。针对该变化的Java与配对结果读取修复已经进入已安装593，并在实际完整JAR通过42个Java案例/127项检查及24个Python案例；本版手机任务已接受三次输入，但新的结果页布局尚未被结果核验器接受，完整业务没有通过，内外资源清理通过。589的数据错误保留为历史记录，不能充当592这次失败的原因。

592的携程任务已完成日期回读、查询提交和一次登录页返回。返回后仍为查询表单，终态为 `FLIGHT_LOGIN_RETURN_NO_CURRENT_GUEST_RESULTS`，尚未得到真实航班卡片。模型及内外后台空间已经清理。后续依赖工作资料中的账号准备或应用可用的游客结果路径。

历史589的32请求ABBA比较已完整归档。它提供固定输入上的响应时间、输出格式和原GOLD字面匹配统计；更广任务、匹配的GPU后端、独立硬件计数器、持续功耗与温度仍需相应测量。主屏零输入记录不替代人工同时使用手机时的体验测试。

三批手机清理已经核对实际删除与缺席原件：45＋29＋8共82个文件、36,318,814,449逻辑字节。覆盖旧M47全部43份、LFM3/Gemma两份、Mini5全部29份及最后8份旧模型文件；最后一批对此前已删除的两份只记跳过，不重复计数。Qwen继续保留，原失败与一次性记录不改写。主机旧产物累计已删6,086,404,779逻辑字节，另69组候选尚未执行。逻辑量不等于文件系统实测净可用空间变化。[当前维护状态](STATUS.json)

退役模型的菜单项仍可显示，但打开菜单会报告文件状态；点选和保存各检查文件可用性，保存还核完整摘要，缺失时保留原选择。Sico等源码中的设置与工具路径也不能证明当前文件齐备或业务已经通过。[模型菜单](source/src/org/trillionnium/hepta/local/LocalModelMenuAvailability.java) · [模型保存](source/src/org/trillionnium/hepta/local/LocalModelSettings.java)

原592冷启动取消案例未实际送达Stop，cancel_requested=false，失败后的清理通过不计取消成功。独立593只读传输候选已经完成主机检查；实际序列接受一次Start后，紧接的观察在取得共享操作锁前被拒绝，Stop未送达，原请求随后自然结束且模型与本次外层窗口正常清理，不能计取消成功；它不是本次593 APK的新增生产变化。

## 历史与证据

当前结论与普通指南保持精简；以前的失败、修复、模型候选、旧版本测量和清理记录保留在Git历史及原件：

- [完整研究与历史测量快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MODEL-RESEARCH.md)
- [589验证检查点](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/VALIDATION.md)
- [588真实业务历史补充](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HISTORICAL588-PHONE-CHECKPOINT.md)
- [当前应用覆盖](APP-COVERAGE.md)、[当前手机结果](PHONE-RESULTS.md)、[当前状态](STATUS.json)

正式后继安装或业务结果只更新对应版本事实；保留模型输出、工具结果、资源退出和硬件测量四个层次。
