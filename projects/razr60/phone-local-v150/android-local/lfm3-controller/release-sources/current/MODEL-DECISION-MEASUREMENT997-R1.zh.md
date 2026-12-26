# 端侧模型选择与独立测量方案：997已验基线

**研究截止2026年12月22日。** 复用原44来源及保留实测，不新增模型搜索、下载或手机实验。当前已签装997；后继1000已完成HOST构建、完整资格仍在接续，不计为已部署。Mini5 A02本轮导航后已由Root释放，0输入、0Start，不能评价模型。新Work是约5GB的不同文件系统实例；旧工作区不可见不等于已删除，没有新增清理信用或Library保存成功。

## 1. 决策：LFM3为已验证基线，Mini5按用途保留

优先保存 **LFM3-1.7B QAD / Hexagon NPU / 8192 / 4**。理由是997已完成本轮真实笔记闭环、资产较小，而且普通UI已保存该配置；不是因为它在所有中文GUI任务中已经胜出。源码“没有保存配置时”的默认仍是Qwen NPU；LFM3首次默认候选只有单类40案209检查，尚未安装。[E1—E3]

| 方案 | 实际成功与失败 | 当前结论 |
|---|---|---|
| LFM3 NPU | 997笔记A02：1次真实模型219输入/53输出，5个accepted工具，保存/离开/重开逐字核对。携程20轮失败，京东13轮失败 | 当前日常基线；通用GUI可靠性仍未合格 |
| Mini5 15B-A2.5B NPU | 994笔记1次234输入/40输出的结构化规划＋5工具；994generic计算器8次模型执行后仍失败；997generic复测未Start | 可选较大MoE；不能用LFM3 typed计算替代Mini5 generic 137×24 |
| Qwen3.5 4B GPU | 993普通文本真实输出42；OpenCL/Adreno830、33/33层offload、无自动CPU回退，只有2输出token | 独立质量对照候选，中文工具质量未验 |
| Qwen3.5 4B NPU | 640两种GDN实际导出全词表CPU/HTP，但严格六门未全过 | 保留诊断，不作默认；新OPLOWER0结果仍为空 |

不能从这些非同条件样本计算全场景成功率。模型选择应先比较严格业务完成、错误动作、拒绝后恢复和干净退出，再比较延迟与内存；参数量、发布日期和短段token/s不能替代任务质量。Mini5的15B是总参数，A2.5B是活动参数口径；不能据约六分之一比例推导六倍速度或六分之一内存。[S2、S3]

## 2. Hexagon的能力与实际派发证据

原设备证据为SM8750 / Snapdragon 8 Elite、Hexagon v79、Adreno830；可见RAM 15,913,943,040字节，约14.82GiB。[E4、S1] 高通brief列出scalar/vector/tensor及INT4/8/16/FP16能力，45% faster是其代际比较口径，不是本机实测TOPS或本模型速度。

此前后端资料列出的 **6 HVX、1 HMX、8 MiB VTCM** 应保留为能力/几何信息。本文没有新取得对应逐请求的单元占用原件，不能写每次请求充分使用所有单元，更不能据此反推TOPS。

| 部分 | 可实现的工作及条件 | 尚缺的覆盖证明 |
|---|---|---|
| HMX | 已支持类型、shape、对齐、量化布局的矩阵tile；prefill较易形成大矩阵工作 | 实际算子dispatch、tile数量、利用率、CPU回退和传输占比 |
| HVX | 后端已实现的向量、逐元素、量化辅助kernel | 六单元是否并行、各kernel耗时；“线程4”不是HVX数量 |
| VTCM | 片上分块工作区及数据复用；8MiB不是模型权重仓库 | 实际申请、复用、搬运、溢出和等待 |
| HTP0/HTP1 | Mini5原配置确有两个设备标识、1:1层分配 | 不等于两颗物理NPU，不证明所有算子都在NPU |
| CPU/GPU | CPU调度、IO、缓冲区和部分算子仍存在；Qwen有真实OpenCL路径 | 完整逐算子CPU/HTP/GPU归属与独立计数 |

prefill处理上下文，decode逐token推进。前者可能更受矩阵算力和batch布局影响；后者可能更受权重/专家读取、KV或循环状态、kernel启动、RPC同步和小batch效率影响。这是分析框架，不是当前瓶颈实测。NPU不会直接加速AX采集、App导航或工具验收。[S1、S4]

Mini5原件是CPU backend加HTP0/HTP1，27个专家层按HTP几何分bank、动态IO/cache装载。ggml的n_gpu_layers=99不能解读为Adreno GPU；mmap也不能证明专家计算全CPU或权重全驻留。原source关闭GGML_HEXAGON_PROFILE / LLAMA_PROFILE_TARGET，没有逐算子硬件计数。未来profile只能独立诊断并记录构建/开销，不得回填历史数据。[E5]

实际延迟：

- Mini5 994笔记：prompt3258.229ms、decode2642.164ms，40token约15.14token/s；TTFT3265ms、App回调6143ms、worker准备11911ms。仅此结构化请求，不是热稳态或五轮GUI推理。
- Qwen GPU 993：native78.59s、创建73.45s、generation0.415s、App82.95s。只有2token，不能推广成持续16.4token/s。
- LFM3 997已有219/53token真实计数，但没有与Mini5同启动状态的完整分阶段延迟，不能编造快多少。[E2、E5、E6]

## 3. MoE内存、专家cache与闪存

| 资产 | 已知原字节量 | 边界 |
|---|---:|---|
| LFM3 QAD Q4_0 | 1,049,615,680，约0.98GiB | 权重大小不是运行峰值 |
| Mini5 compact29文件 | 6,825,993,673，约6.36GiB | 历史小文件fixture不能冒真模型就绪 |
| LFM2.5 8B-A1B Q4_0 | 4,844,678,368，约4.51GiB | 研究/资产路线，不是本轮业务通过 |
| MiniCPM-V4.7/Mobi35B-A3B43文件 | 17,769,032,040，约16.55GiB | 已超可见RAM，仍需工作区和非全驻留策略 |
| Qwen4 Q3 compactv2 43文件 | 27,547,187,520，约25.66GiB | 能放闪存不等于可稳定交互 |

内存须分项核算：共享/常驻权重、驻留专家banks、KV或循环状态、工作区、CPU宿主/目标App、device共享缓冲区，再排除共享映射重复计数。KV不存在适用于所有混合架构的“每参数固定值”；标准attention部分按实际KV头数、头维度、K/V类型和有效上下文逐层算，循环/GDN状态、量化scale、对齐和allocator开销另列。不能用8192乘一个通用常数冒实测。

Mini5 58样本的child PSS最大277,026,816B、系统MemAvailable最小2,857,353,216B，只是特定子进程采样峰值和系统低点，不等于全模型、所有进程或DMA/HTP内存峰值，且可能漏短时峰值。cache命中率、冷加载字节、flash读速率、完整KV驻留、DSP峰值和热稳态仍未知。[E4、E5]

专家按需装入降低同时驻留需求，也增加miss延迟和带宽压力。须分冷/暖、cache保留和路由变化；单次暖请求不能外推。频繁读主要是IO/延迟问题，没有写入量证据时不宣称相应写入磨损。大MoE只有实际业务质量收益超过这些成本时，才值得选用。

## 4. JD与携程：先修已证链路，再评价prompt或训练

13轮完整prompt/raw model输出没有全部出现在已导出的HOST叶中，不能推断“8次wait因为中文不懂”“原来缺反馈”或“模型必然看不到搜索”。

JD997 A02：13轮=8wait、1accepted click、2accepted scroll、2stale scroll被拒；最后16s完整图窗口第6次attempt的graph_b未返回，总15067ms，触发原deadline−1000ms进入门，仍余work48648ms。末几张完整AX的搜索n66可见可点、在offered集合中，实际0TYPE、0提交。最终采集失败不能解释全部wait。ActionHistory本已有wait/page反馈；D新候选只补已证target-state/subtree拒绝反馈。[E7]

携程997：20轮=1正确search_flights提案、1accepted click、18stale scroll拒绝（8state、10subtree），拒绝动作0输入；表单仍北京→上海/旧日期，没有查询。不是“主屏携程挡住”，也不能靠增轮数、延2500ms或跳过节点身份掩盖。[E8]

最小改进顺序：

1. **反馈当前事实。** 下一轮收到已证拒绝reason、旧/新observation ID、有无输入、当前offered动作和未完成目标。不要复用旧node或旧坐标。
2. **去可逆冗余，不截语义。** 同一AX树不要以嵌套children和重复扁平节点多次进prompt；保留全部offered节点、中文text/description、role、visible/enabled、action、user/target/window、风险策略。只能在完整真实输入上证明预算估算顺序问题后再改，不能盲删后排搜索或安全字段。
3. **显示可验证进展。** 京东分清未进入搜索/未接受字面量输入/未提交/结果未核；携程把解析出的目标和当前表单分列。提示等待时指出期待的可观察变化，后续核对变化；不能把提示的期望结果当已完成。
4. **最后才训练工具调用。** 样本应是经核验的“当前完整观察＋owner目标＋上一真实效果→合法JSON动作或typed调用”，覆盖中文同义标签、登录关闭、stale后重新定位、无进展等待、危险动作拒绝。缺raw的13轮不能编造教师答案，模型自述done不能作成功正例。

HOST回归应使用真实生产类/完整JAR，核schema、全部offered节点保留、动作ID绑定当前图、数字/日期逐字正确、未知或过期输入仍拒绝。手机只比较同模型/backend、同任务的一项变化，保持300秒/20轮、2500ms动作门、完整图读取、主/外屏0输入和最终目标证明。不能同时换模型、工具路线和预算，再把改善归给一个prompt补丁。

**与Mini5导航的界限：** 本轮saved scroll结果明确原锁一次即得，最终AX超过1.5s准入门，0输入、0Start。已发布protocol有同窗observe_final批量完整AX路径，但scroll_main仍用多次ADB的p.observe；D独占评估该调用适配。尚未取得每条命令时长，不能把它与JD的16s采集失败视为同一已证根因，更不是Mini5推理失败。[E10]

## 5. 最小独立测量方案——计划，未执行

先补已有结果的可比字段；实际执行由Root在业务验收后决定。本稿不启动Phone、进程、硬件计数或新模型。

| 阶段 | 最小样本与前置 | 原数据/判定 |
|---|---|---|
| 身份配置 | 每例实际APK、model/worker hash、已保存配置、user10目标、owner和空闲门 | 同版引用、量化、模板/输入hash、8192/4；下拉选择不是Save读回 |
| 工具质量 | Mini5同一generic137×24；恢复LFM3后原Notally/Ctrip/JD各一次，只复测具体修复风险 | 每任务单列成功/失败/未运行；accepted/rejected、wait、错误/重复输入、完整最终AX、goal/runtime/target/cleanup和owned release |
| 冷暖延迟 | 仅各模型现有合法入口；先最多3个同条件请求，失败不自动重试 | hash读取/创建、prefill、first token、decode、App回调、AX、工具执行分阶段。只有实际同worker复用才标暖，不能把第二次默认叫暖 |
| NPU覆盖 | 先读原backend日志；无逐算子profile则unknown，另行profile需独立候选 | 算子＋shape的CPU/HTP/GPU dispatch、搬运/同步/计算耗时、profile开销；UI“NPU”和设备枚举不当占用证明 |
| 内存/cache | 同一已授权任务原采样器覆盖准备、prefill、decode、释放；绑定PID/starttime | 采样间隔/丢样、RSS/PSS与共享去重、MemAvailable、已公开device buffer、page faults、cache hit/miss和IO字节；缺字段保持unknown |
| 温升稳定性 | 只随已执行任务记录起止温度、thermal状态、充电/电量，不先加长压力试验 | 同阶段耗时随温度变化、降频/回收/LMK；未到平台期只报该窗口，不称热稳态 |

跨模型固定同一可公开文本和输出要求，再报告各tokenizer实际token数；token/s并不天然代表同样文字吞吐。提前EOS保留真实长度，2token不外推128token。Mini5普通Main文本入口目前不开放，必须走已支持的owned generic/typed请求，不能套Qwen exporter冒名。

native/App/HOST的阶段耗时使用各自原单调时钟；不能直接相减不同设备绝对数。900s scope、120s人工图AX审核、480px scroll、5s flock和原工具门不变。过期结束该样本，不延门补成功；没有权限或接口的热/IO/硬件数据保持unknown。

Qwen OPLOWER0在业务之后才考虑：当前CPU与当前GDN1_OPLOWER0_HTP同输入成对采样、完整12叶、原六数值门。历史640 GDN2是2/6通过，GDN1是3/6通过，两CPU逐字相同；argmax一致不够。新数值结果无论过不过，不能替代LFM3/Mini5 App质量验收。[E9]

## 6. 来源与复查入口

沿用44项来源目录；原第36、38项越过2026-12-22截止日，不用于截止日结论。公开资料支持设计说明，手机成败只由实测原件支持，没有新搜索或基准。

- S1 [Qualcomm SM8750产品简报](https://docs.qualcomm.com/doc/87-A0668-1/87-A0668-1_REV_A_Snapdragon_8_Elite__SM8750-3-AB__Product_Brief.pdf)：精度及scalar/vector/tensor能力，不提供本任务TOPS实测。
- S2 [LFM3-1.7B](https://huggingface.co/LiquidAI/LFM3-1.7B)、[LFM2.5-8B-A1B](https://huggingface.co/LiquidAI/LFM2.5-8B-A1B)、[Liquid许可](https://www.liquid.ai/lfm-license)。
- S3 [MiniCPM5-15B-A2.5B](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)。
- S4 [固定56354d Hexagon源码](https://github.com/ggml-org/llama.cpp/blob/56354d960f6da37d0de1d52f3cc5254b24298423/ggml/src/ggml-hexagon/ggml-hexagon.cpp)。
- S5 [归档移动MoE研究](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8fff8a61ddba99e92ae127fb41131a931f4d1a48/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MOE-RESEARCH.zh.md)。

缩写仅用于阅读：R=/home/qq/hepta-razr-568758292343；F997=/home/qq/hepta-razr-568758292343-final997-r1；C997=R/controller997-r1/controller；W=/workspace/scratch/568758292343。旧W定位不代表新Work已恢复该文件。完整pins见配套EVIDENCE.json及R/FINAL997-CONCISE-DRAFT-R4-EVIDENCE.json（23710字节，SHA 2ca4e344883ea7bc0ad9e03e40d7e96566bee4b4320235de7be7a33831e1592c）。

| 标记 | 最小原件入口 |
|---|---|
| E1 | F997/qualification-r1/QUALIFICATION997.json；15角色1460次case/6151检查，0Phone/model |
| E2 | R/manual997-phone-acceptance-r1/REVIEW-lfm3-config-saved-r2.json；同目录a02-watch-r1/RESULT.json |
| E3 | W/lfm3-default-after997-class-qualification-r1/DELIVERY.json；单类候选，997未改 |
| E4 | W/final997-report-preparation-r1/m-model-summary-r1/FACTS.json |
| E5 | W/mini5-994-original-notally-review-r1/REVIEW.json；W/mini5-calculator994-failure-review-r1/REVIEW.zh.md |
| E6 | W/final993-gpu-text-evidence-r1/REVIEW.json |
| E7 | R/jd997-a02-complete-graph-review-r1/RESULT.json，22986字节/07424ef3e05a55f6805d33d28c5edc9c5ae1a2ef3ab87f500a426d27544c434b；同根REVIEW.zh.md |
| E8 | R/manual997-phone-acceptance-r1/capture-lfm3-ctrip-terminal-observe-r1.json |
| E9 | W/final640-gdn-comparison-r1/four-original-main-r1/RESULT.json；R/OPLOWER0-FROZEN-HANDOFF997-R1.zh.md |
| E10 | C997/source/sessions/root568997_mini5_calc_main_a02_r1/entry-1798322925678252530-scroll-main/RESULT.json；2531字节/98e478582c3553cb1b92c6cbeea04b84be57df3c523d84abc3c66023b8fab0ac |

新增只读源码：C997/source/ordinary_task_driver.py359019字节/bd1d0a1efa55825e6b38391fcce1d6ca093140116ed6774dab5f3cef65998e04，scroll_main L4436–4439；同source/protocol/fresh_observation.py27846字节/3631fe73c96a11a68b2b47d6a58c132150d0a26706acc91663a7fa4795cba18c，observe L277、observe_final L403。

本节没有新Phone/ADB、模型进程、硬件profile、安装或删除。目录仍0/49，Mini5新业务仍待验，后继处于资格/发行准备。本节为可合并草稿，不是全部目标完成的验收证书。
