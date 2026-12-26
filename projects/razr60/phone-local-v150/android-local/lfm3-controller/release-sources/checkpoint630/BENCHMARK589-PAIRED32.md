# 589版手机本地模型：32请求ABBA对照

本报告记录589版本上四类固定输入的实际手机推理。每个模型有16条请求、8个原始worker；后续版本安装与App业务验收另按其实际版本记录。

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

默认Qwen的部署建议依据独立App业务范围、本批更短的冷暖App等待中位数，以及回调后更多的系统可用内存；Mini5作为已能运行的大MoE选项保留。12/16与14/16的原GOLD字面匹配计数不作为语义能力优劣或默认模型选择的依据。这里没有完成全模型公平排名、未见任务的胜率估计或跨设备性能比较。

### 航班基准与生产协议不同

原航班基准采用嵌套的 `tool + arguments` 对象，字段包括 `from_city`、`to_city`、`departure_date`、`adults`、`trip_type`、`cabin`。共享SYSTEM仅将后两个字段声明为字符串，grammar没有限定 `one_way`、`economy`；这两个规范值是原GOLD的字面要求，不是已向模型声明的枚举约束。生产typed航班提案使用七个平铺字段：`tool`、`from`、`to`、`departure_date`、`adults`、`trip`、`cabin`，并固定 `adults=1`、`trip="one_way"`、`cabin="economy"`及原指令的城市和日期。两者不是同一JSON接口。[基准合同](source/src/org/trillionnium/hepta/local/LocalToolBenchmarkContract.java) · [生产解析器](source/src/org/trillionnium/hepta/local/GeneralAppSearchProposal.java)

例如基准原件中的 `single` 与原GOLD的 `one_way` 字面不一致；既有Qwen正序原例中的“单程”“经济舱”也未匹配原GOLD的英文字符串。这些未声明规范值的差异不证明概念理解错误，应与生产解析器对明确协议的拒绝分开解释。生产解析器会拒绝错误枚举、错误结构或不等于原指令的参数；Qwen NPU生产请求还以原grammar限定这些字面值。拒绝后当前实现保留失败并进入关闭路径，**不会把合法enum反馈给同一任务再生成一次**，也不会自动把 `single` 改写为 `one_way`。所以不能把本次基准失败描述成“生产已经自动纠正”。[生产提交与回调](source/src/org/trillionnium/hepta/local/GeneralAppNativeSearchProposal.java)

实际589与候选592的该生产合同和提交代码相同。Qwen3.5 4B/NPU/8192/4有此native typed航班路径；另一专用入口是LiteRT适配器，**当前Mini5没有这条生产typed `search_flights` 接线**。Mini5能在结构化基准输出航班JSON，或已完成Notes，都不构成其typed航班业务通过。[航班适配范围](source/src/org/trillionnium/hepta/local/GeneralAppCalendarDateTool.java)

后续若需要生产纠错，最小扩展应在任何业务输入前返回明确字段/合法枚举，只允许原owner与目标绑定、原预算内的一次新生成，保留首个失败回执及请求计数；不能放宽解析器或改评分答案。本稿只记录建议，未修改源码、592产物或既有结果。

