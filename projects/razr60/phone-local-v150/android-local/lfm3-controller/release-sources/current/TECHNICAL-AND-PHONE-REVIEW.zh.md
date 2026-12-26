# razr 本地大模型与后台 App：技术方案、实测结果和剩余阻塞

本文汇总本轮已核验的安装、生产源码、原始手机结果和公开技术资料。公开技术发布日期以 2026-12-22 为核对基准。版本、模型生成、工具执行、业务完成、资源退出分别记录；下文不是“全量 App 已通过”的声明。

## 0. 最新事实：实际640与637两项真实笔记

完整原正常637→640安装及本组C640/U640均已核验。41336文件、4652目录、7根的三期完整档案相等；原所选LFM3 NPU8192/4、模型与偏好保持。后续其他owner已进行Qwen配置，使用前仍须核当次原流。640较637只改Manifest和GeneralAppObservation、LocalModelEngine、MainActivity；五个固定producer类集合逐字同，原74个native保留并增加两个GDN诊断成员。普通/warm runner没有被诊断runner替换。640 HOST资格288例711项及C/U 22个loader通过，不代替手机业务验收。[实际640安装与控制器](ACTUAL640-INSTALLATION-CONTROLLER-FACTS.json)

637在被替换前已有两项完整Notally成功：Gemma GPU4096/4与LFM3 NPU8192/4各1模型轮、5个自动子动作，新的AX观察精确核定保存退出重开后的标题正文，内外资源正常释放。两项覆盖一个App，保留637版本，不转记为640通过。Gemma MTP明确OFF；Gemma29.8474与LFM3 41.6809 tokens/s来自不同分词、提示、预算与计时口径，不是严格控制的速度排名。[完整同版对照](NOTALLY637-MODEL-COMPARISON.md)

公开生产source本批已是640的完整857文件/568 Java：四个完整变更叶和全部manifest均精确匹配实际640原SHA。原640八步构建证据单独复用；公开builder、EXTERNAL-INPUTS及NATIVE-ADDITIONS均已完整取得并逐字匹配原已执行640文件，parent637必需输入齐全。本次没有新构建或重跑资格。当前入口将实际640及其源码与版本化637业务分别记录。物理主屏直接Start、人工并发、拔线和锁屏仍只有既有源码结论或待测状态。[最新索引](FINAL-EVIDENCE640.md)

640携程a04已真实终止为失败：LFM3的搜索字段、日期选择及表单读回正确，随后17次连续性拒绝均未派发输入，查询未提交；全任务19轮模型、20步骤、3次动作尝试，native退出0且内外清理完成。此前三个创建前拒绝不是业务执行，当前没有640业务PASS。[原终态事实](PHONE-FLIGHT640-LFM3-FACTS.json)

## 0.1 历史637初始公开检查点：安装与C/U，尚未进行下述两项业务

实际633→637的原正常升级已完成，前/预安装/后三份档案在41,220文件、4,644目录、7根上完整一致；当时Qwen NPU/8192/4的140字节原流保持。C637-r2/U637-r2消费该原结果，31源/23直接依赖/9嵌套依赖/34冻结项及22个HOST loader均通过。首次foreign VD拒绝和两个HOST元数据绑定失败保留，不因后来成功删除失败历史，也没有为C/U修复重装APK。[原事件事实](ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json)

当时的公开源码是实际637的857文件/568 Java。复用原8步完整构建，2539类JAR、101 payload与签包逐成员一致，74native/96runtime闭合；signed ZIP另有3个签名元数据成员。本次投影没有重新编译或重跑资格。生产源码父636、实际安装前驱633、公开recipe参考629分列。[源码与复现](BUILD637-REUSE.md)

普通Main从物理display0/1点击Start有完整的手机本机链路，Phone App自行启动broker并创建目标业务VD；不以HOST先建Hepta外层控制VD为产品前提。正常任务允许无关主屏展示变化，但保留原owned display/task/window、用户、权限、deadline与输入门。这是源码结论，尚未做物理主屏直接Start、人工并发、拔线和锁屏验收。[普通入口](ORDINARY-MAIN637-LOCAL-START.md) · [实际生产调用链](GENERAL637-LOCAL-EXECUTION-SOURCE-REVIEW.md)

该初始公开检查点当时没有新增637业务PASS；随后两项真实笔记已在上节另列。历史630/632笔记成功和各失败保持原版本。632四轮数值复核已经完成：同后端逐字重复通过，四组跨后端原工程门与四次生成格式均失败，历史五case总体门未重现。不能由top1/top10一致或一次笔记成功推定全部App准确率。[正式指标](QWEN632-FOUR-CONTEXT-METRICS.json) · [当前索引](FINAL-EVIDENCE637.md)

## 0.2 历史632事实：保留630完整笔记通过

手机已从实际 630 正常升级到 **632 / 0.632.0-local-bg-litert**，LFM3-1.7B QAD Q4_0 / NPU / 8192 / 4 与完整模型、用户资料保留。C632/U632 的 31 源、23 依赖已逐文件核验；普通 Main、General、Notally 的传输、锁、单次动作、期限和释放算法保持。Moto 配对的是严格正文 v3。当前已独立核验三个 peer 原始 632 任务：Qwen Notally 保存退出重开逐字读回 PASS；携程第二次日历读取拒绝；小米在真实搜索后显示数据错误。后两者目标未完成，三个任务都正常清理并释放自有外层。它们不是 Root 新执行的任务，安装、HOME 和 HOST 资格也不能代替业务结果。[实际 632](INSTALLATION632-CONTROLLER-FACTS.json)

630 的一项普通 Main Notally 任务已经真实通过：1 个本机 `write_note` 提案，5 个接受的子动作，保存、退出编辑、按唯一标题重开，标题正文在新 AX 观察中逐字一致。独立 goal/runtime/target/tool/cleanup 均为真，模型与内层、外层分别正常退出。该成功不会因后来升级到 632 而丢失。[630 原事实](PHONE-NOTALLY630-LFM3-FACTS.json)

| 630 原请求指标 | 实际值与范围 |
| --- | --- |
| prompt / generated | 219 / 53 tokens，首次 worker 的一次请求 |
| SDK decode | 42.902821 tokens/s |
| SDK TTFT | 115,690 µs，仅 SDK 生成阶段 |
| App / native | 5,159 / 5,135.468 ms，含各自准备时间 |
| 工具工作流 | 7,799 ms，从工作流 begin 到最终 fresh AX |
| RAM | 总量 15,913,943,040 B；系统 MemAvailable 约 8.49→6.91 GB，不是进程峰值 |
| SDK / 后端 | GenieX v0.13.0，HTP0，无自动 CPU fallback；没有独立硬件 trace |

历史 629 LFM2.5 任务则完成 18 轮、17 次 click、0 次 type，具体操作确认到期，goal=false。App 确认 worker 正常退出0。汇总收据没有逐请求 token/time，不能给出吞吐数；该路线没有接入 LFM3 的 typed `write_note`，所以不能作为公平模型排名。[LFM2.5 原汇总](PHONE-NOTALLY629-LFM25-FACTS.json)

该历史检查点的公开 current 为完整 632：857 源、568 Java、2,538 类，复用其真实完成的八步原构建，并核全部 101 个 unsigned/signed payload 成员相同。不是又运行一次构建。完整 630 历史仍保存在 [checkpoint630](../checkpoint630/README.md)。公开 parser CI 使用真实固定 Android API 后通过，与私有 full-JAR 资格分开。[最终索引](FINAL-EVIDENCE630-632.md)

### 历史632的自动完成与失败边界

632 Qwen Notally 的 1 个本地提案自动驱动 5 个子动作，没有 HOST 替模型选择业务输入或代确认；原请求 218/49 tokens，decode 16.8911 tokens/s，SDK TTFT 380,089 µs，App 14,371 ms。这与上面的 630 LFM3 是不同短请求，不是公平排名。[632 原收据](PHONE-NOTALLY632-QWEN-PEER-FACTS.json)

632 携程的读取序列只保存 read0；第二读在记录前拒绝。read0 的日期与价格框不能重构成不存在的 read1 重叠证据。632 小米的 3 次搜索动作均接受，约 13.386 秒后显示数据错误，没有网络层原因原件，不能据页面文案指定 DNS/TLS/服务器故障。[携程](PHONE-FLIGHT632-QWEN-PEER-FACTS.json) · [小米](PHONE-PRODUCT632-QWEN-PEER-FACTS.json)

一般导航、搜索与 typed 笔记可以在一次 Start 后自动进行；未知或有后果的点击按普通界面要求具体确认。人工确认不计模型自主性。现有购物交易代码能受约束地提交一次明确订单，但地址不是 owner 合同中的结构化绑定字段，支付也未取得成功验收；不能宣称已经完成“按指定商品、价格、地址自主购物付款”。[完整范围与生产源码](AUTONOMY-AND-SHOPPING632.md)

## 1. 629 检查点的结论与交付状态（历史）

**日常默认选择为 Qwen3.5-4B Q4_0，经手机 Hexagon NPU 执行，8192 上下文、4 个主机线程。最后实际核验的安装是 629 / 0.629.0-local-bg-litert。完整无外部模型后台操作的目标尚未闭合。**

629 正常升级已完成，原 Qwen NPU 配置和用户数据得到保留。安装 APK 的 SHA-256 为 `60f0bee520bd9352bd95602ad806132dce9b2bd2f4a3e112265eda3656bd92fc`。实际安装、源码父版本与资格范围见 [安装事实](INSTALLATION629-FACTS.json)、[完整 JAR 资格](FULL-JAR-QUALIFICATION629.json) 和 [验证说明](VALIDATION.md)。

| 项目 | 本轮已确认状态 | 还缺什么 |
| --- | --- | --- |
| 手机本地 NPU 推理 | 原任务有真实 HTP0/Hexagon v79 后端日志；不是只保存菜单配置 | 数值差异归因、持续温度/功耗与前台体验测量 |
| 629 安装 | 正常保留数据升级成功；安装时 Qwen/NPU/8192/4 原配置前后相同 | 最终日常选项的末次完整回读 |
| 后台虚拟屏 | 原生携程、Moto、小米等已在自有业务虚拟屏进入真实流程 | 全应用、所有生命周期条件的完整业务验收 |
| Moto 备忘录 | 629 真实失败定位到动作回执缺字段；最小候选通过编译和 16 例 / 161 检查 | 完整后继构建、签名、安装和保存重开实测 |
| 原生携程 | 实际日期/航线/人数表单回读并提交；随后要求登录 | 工作资料实例的正常账号登录与真实航班/票价 |
| 小米商城 | 实际搜索已提交，App 返回数据错误 | 查询时网络/服务原因定位和真实商品详情 |
| 京东 629 | 2轮模型、0动作；获取验证码确认自然到期，业务失败，原释放已核 | 新任务中的真实商品查询；本次未发送验证码 |
| Calculator / Notally 新回归 | 原计算器准备历史保留；Notally629 在业务启动前失败，已通过原任务恢复页面收尾 | 原 socket 错误与 goal=false 保留；正常恢复及新外层释放已证明，不计业务 PASS |
| 空间清理 | 有已完成 HOST 删除原账 | 当前手机模型存量、占用、最终保留与实际删除 |

AI MAX 曾发生 SSH 握手中断，现已恢复。main 的既有 USB4 与两条 Wi-Fi 端点均完成 TCP 连接，但未收到 SSH banner；desktop、rog 的原路由也失败，其他6台已配置 HOST 正常认证。这不能定位具体主机或 sshd 原因。Mac 当时的 ADB 查询为零设备，只是中断期间的观察。恢复后独立 SSH 健康检查为54.032 ms；协调者另确认 HOST boot 已变化，并恢复原本机 ADB，手机 boot 与629 APK身份保持。原 JD 终态及4,962字节 release 正文已完整读回，确认业务失败与正常 owned release；没有重派原任务。Notally629 在中断检查点尚未创建；后续原 Start 在业务启动前报 socket 不可连接，现已通过既有 App 的“仅恢复此原任务”按钮完成正常资源恢复，并独立释放新外层，原目标仍为 false。[连接与恢复事实](HOST-CONNECTION629-FACTS.json) · [JD原终态](PHONE-JD629-QWEN-FACTS.json)

源码检查点与最小修复已经单独发布。修复记录 [MOTO-RECEIPT-REPAIR.md](MOTO-RECEIPT-REPAIR.md) 和 [补丁](MOTO-RECEIPT-REPAIR.patch) 明确标为候选，不把 HOST 测试或安装成功记成手机业务成功。


## 2. 骁龙 8 Elite / Hexagon 的实际使用

本机为SM8750 / Hexagon v79 / Adreno830，Android16 / SDK36；已记录总RAM 15,913,943,040 B，约14.82 GiB。模型、App、KV和系统共享内存。Qualcomm的NPU“性能提升45%”是代际比例，不是45 TOPS，也不能推导本机token/s。[Qualcomm](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

**请求配置与实际后端证据分开。** 589原Qwen回执记录NPU/8192/4、GenieX v0.13.0的llama_cpp路径、device_resolved=HTP0、无device warning、automatic_cpu_fallback=false；MM_SELECT=2、FA_SELECT=2、MM_FWHT=0是原引擎配置回读。已审select=2为FP16 HMX路径，Q4_0是权重存储格式，不表示全部算子原生INT4。[后端证据与资产](MODEL-EVIDENCE.public.json)

原stderr还包含Hexagon Arch v79、实际HTP0 session与libggml-htp-v79.so、Using 1 device(s): HTP0、using device HTP0 (Hexagon)。随后的原通用日志写“offloaded 33/33 layers to GPU”，紧邻缓冲区明确是HTP0 model 2501.25 MiB、HTP0-HOST model 497.31 MiB、HTP0 KV 256 MiB、HTP0 compute 138 MiB。因此这里有实际初始化/会话/offload证据，而不只设置标签；此前枚举到Adreno830/OpenCL不能当本请求使用Adreno的证明。[后端证据与资产](MODEL-EVIDENCE.public.json)

这些日志**不是NPU利用率、每算子放置、零CPU辅助工作或功耗测量**。四个主机线程不是四颗NPU；HTP0/HTP1在原日志均为phys=0的逻辑会话。Mini5既有实际路径为MobiInfer v0.5.11的compact Q3_K expert bank、HTP逻辑会话与CPU辅助库，不是“GenieX0.5.11”，也没有据此证明无CPU工作。[模型测量](BENCHMARK589-PAIRED32.md) · [实现范围](MOBILE-MODEL-RESEARCH.md)

GenieX的GGUF HTP/OpenCL/CPU路径和QAIRT预编译bundle不同；hybrid需显式区分。[官方后端说明](https://github.com/qualcomm/GenieX/blob/main/docs/en/get-started/platforms.mdx) 已查测量论文中的另一台v79设备不能代替本机PMU数据；本轮无独立NPU PMU、FPS、温度或功耗测量。[测量论文](https://borowiecki.dev/pdf/2610.40039) Qualcomm下一代Element Accelerator/共享内存/INT4 prefill比例也不能套到本机第一代8 Elite。[下一代说明](https://www.qualcomm.com/news/onq/2026/09/hexagon-npu-agentic-ai-architecture)



## 3. 模型选择：以本机任务完成条件决定默认

“最好的手机模型”需要同时满足中文指令、工具参数、实际 App 适配、首个有效动作延迟和内存余量。当前选择 Qwen 是部署取舍，不宣称它在所有任务、视觉推理或参数测试上领先。

| 候选 | 已有本机或公开证据 | 当前决策 |
| --- | --- | --- |
| Qwen3.5-4B Q4_0 | 单文件 2,583,221,408 B；真实 NPU 后端；历史自动选 Notally 和计算器通过；原生航班/商品/Moto 工具接线齐全 | 日常默认；629 安装时实际配置已保留 |
| LFM3-1.7B | 单文件约 1.05 GB；620 Notes/计算器、623 计算器有真实通过，部分历史请求约 37–42 token/s | 保留现有已验证路径；不同负载的速度不能代替统一工具覆盖 |
| MiniCPM5-15B-A2.5B | 历史 29 文件共 6,825,993,673 B，160 个路由专家选 16 个并有共享专家；有真实生成与明确目标笔记完成 | 大 MoE 技术参照；旧 29 文件包已有退役记录，不能写成当前可直接切换 |
| LFM3-VL 2B | 已有语言与图像投影两叶准备记录；代码支持语言 NPU、视觉 GPU | 可复用已有资产做受控视觉任务对照；尚无本轮完整业务 PASS |
| Sico-GUI-2B / 4B | 2B 的两叶历史完整哈希已核；4B 在 623 计算器实际 13 轮到期，业务失败 | 保留失败与适配研究；不作为当前默认 |
| Gemma4 E2B / LiteRT-LM | 历史 GPU 路线已有记录，属于另一引擎与合同 | 不由菜单可选推断当前资产或本轮业务通过 |
| Qwen4-35B-A3B | 约 35B 主体加 20.5B PLE，约 56B 总量、3.8B 激活；官方已有 GGUF 与工具支持 | 当前手机无完整 NPU 业务通过，暂不更换默认 |
| GUI-Owl / UI-Venus | 官方 GUI 模型与服务器评测提供筛选依据 | 仍需具体量化、算子、手机截图、动作和业务回读接线 |

原模型规格：[MiniCPM5](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)、[Sico](https://huggingface.co/microsoft/Sico-GUI-2B)、[GUI-Owl](https://github.com/X-PLUG/MobileAgent/blob/main/Mobile-Agent-v3.5/README.md)、[UI-Venus](https://huggingface.co/inclusionAI/UI-Venus-2-9B)。本机结果按 [版本化手机记录](PHONE-RESULTS.md)、[模型表](MODELS.zh.md) 和 [研究边界](MOBILE-MODEL-RESEARCH.md) 核对。

### 3.1 已发布 32 请求比较

固定四类输入为 Notes、航班、商品、只读；每类冷暖两次、两模型、两次重复。顺序为 Qwen 正序 → Mini5 正序 → Mini5 反序 → Qwen 反序。**这是 32 次模型请求、4 个固定案例，不是 32 项 App 业务。**

本表使用已发布的 `PAIRED-COMPARISON.json`（58,459 B，SHA-256 `4be07524b83279c9958db513698946871c82bdac28ac54c4c58dce34f7ce1789`）对应数据。完整定义、原分数和统计见 [32 请求报告](BENCHMARK589-PAIRED32.md) 及 [机器可读汇总](BENCHMARK589-PAIRED32-SUMMARY.json)。

| 指标 | Qwen 冷 | Qwen 暖 | Mini5 冷 | Mini5 暖 |
| --- | ---: | ---: | ---: | ---: |
| 每格请求数 | 8 | 8 | 8 | 8 |
| App 提交至回调中位秒 | 13.1025 | 2.810 | 19.4915 | 3.745 |
| 后端生成 TTFT 中位秒 | 0.4270165 | 0.428 | 3.857 | 1.9995 |
| 后端 decode 中位 token/s | 16.5551 | 16.7904 | 15.0591 | 22.3255 |
| 回调后全机 MemAvailable，约十进制 GB | 5.3016 | 5.2975 | 2.9328 | 2.9301 |

“冷”是新 worker 首次模型实例加载，没有清 OS 页缓存、重启或等温控制。TTFT 不包含完整冷加载，约 0.428 秒不能宣传为点击开始到响应时间。MemAvailable 是全机可用内存，不能当模型 PSS，也不能把两值相减当作模型独占内存差。两模型 tokenizer 不同，token/s 不直接给出相同文本或完整业务吞吐。

两模型格式与工具名均为 16/16；按原 GOLD 全字段逐字比对为 **Qwen 12/16、Mini5 14/16**。原 benchmark 只把 cabin/trip_type 声明成字符串，未给出 economy/one_way 合法枚举。因此“经济舱”“单程”或 single 与 GOLD 不同，不能据此证明模型不理解概念。原分数和六条失败保留；它们不是语义理解排名或生产成功率。[原输入合同审计](BENCHMARK589-CONTRACT-INTERPRETATION.json)

生产航班使用独立的显式 schema/grammar/parser，固定 economy/one_way，并校对原指令城市与日期；没有将旧输出改名后补记成功。Mini5 的历史结构化基准和 Notes 成功也不表示已经接通同一生产 typed 航班工具或无明确 App 名的目录路由。

### 3.2 另一份原比较的统计差异仍待对账

本轮另读到 `COMPARISON.json`（58,446 B，SHA-256 `17fb37aeaafe41dd66f6c6bd9dfbbc771581a3e9cc89eda948a04c91649c8292`），其中 Qwen 冷/暖 App 中位数为 12.3495/2.8235 秒，Mini5 为 19.4915/3.745 秒。它与上述已发布原件的哈希和 Qwen 统计不同，连接中断前尚未完成两份逐 worker 的选择集合对账。

本页固定采用上表的已发布原件，另一份保留独立身份；不混用指标、不平均摘要、不相加请求数，也不将差异猜成已经查明的原因。两份数据中 Qwen 相对 Mini5 的完整请求延迟方向相同，但这不消除数据对账工作。


## 4. 最新端侧技术与更大 MoE

### 4.1 本轮核对的新技术

**GenieX v0.14.0（12 月 21 日）**加入或修复 DFlash-family draft 加载、VLM 内容顺序、大模型 PLE 内存位置、HTP 映射诊断和多 HTP session 分层等路径。多 session 是调度/映射机制，不代表多颗物理 NPU。当前已测 Qwen 仍是固定 v0.13.0；单凭新版发布不能把旧测量改成新版性能，也不能跳过本机量化、工具 grammar 和任务回归。[官方变更](https://github.com/qualcomm/GenieX/releases/tag/v0.14.0)

**Liquid LFM3-DFlash2（12 月 21 日）**提供 338.8M 参数 drafter，与对应目标模型一起运行，一次提出 15 个 token，再由目标验证。官方 Galaxy S26 Ultra 的约 178 token/s 文字、195 token/s 视觉数据来自 Snapdragon 8 Elite Gen 5 与 Liquid 运行时，属于 decode，不含 prefill。模型卡仍说明公共推理引擎支持尚未提供。这些数字不能套用到本机 SM8750，也不能把 GenieX 的通用 DFlash-family 加载修复解释成已支持这些特定 DFlash2 checkpoint。[官方文章](https://huggingface.co/blog/LiquidAI/lfm3-dflash2) · [模型卡](https://huggingface.co/LiquidAI/LFM3-1.7B-DFlash2)

**Qwen4（12 月 4 日）**的约 20.5B PLE 表每 token 只读取少量行，适合研究按需读取，但完整表仍占存储。AI Hub 中出现模型页面不等于已经为本机 SM8750 提供可直接验收的同格式 bundle。本机未取得 Qwen4 完整后台业务结果。[官方联合发布](https://huggingface.co/blog/qwen4) · [AI Hub](https://aihub.qualcomm.com/models/qwen4_35b_a3b)

LFM2.5 MoE 官方文件元数据还提供另一条中等规模路线：8B-A1B Q4_0 约 4.84 GB；24B-A2B Q4_0 约 13.6 GB、Q2_K_L 约 9.54 GB。这里是下载体积，不是运行峰值；较小 Q2 文件也不能证明当前 HTP 算子和量化张量可用。本轮没有因模型列表增加而下载这批权重。[详细来源与边界](MOBILE-MODEL-RESEARCH.md)

### 4.2 大于内存的 MoE 确实有可行路线

每个 token 激活约 3B 不意味着 35B 模型只需保存 3B 权重。闪存容量按总权重、量化、视觉投影等计算；运行内存还包括共享层、专家缓存、KV、工作区、目标 App 和系统余量：

    共享层 + 专家缓存 + KV + 工作区 + 目标 App + 系统余量 <= 当前可用 RAM

完整权重可留在闪存，按需流入 HTP。HTP 单次映射限制、总 RAM、闪存容量是不同约束；增加分片不能消除带宽瓶颈。预取可隐藏部分 I/O，剩余延迟仍受缓存未命中、计算、同步、KV 和调度制约。投机解码还取决于草稿接受率并增加缓存与权重。

本机历史上 MiniCPM-V 4.7 35B-A3B 确实完成过两次原生生成：首 token 约51.891秒和39.587秒，解码约8.280和8.811 token/s，分别输出116和123 token。该43叶模型约17,769,032,040字节，对应业务保存重开未通过完整核验。它证明大MoE可以运行；对每轮都要观察、推理、调用工具的手机Agent，这样的首token等待还不适合作为日常默认。Qwen4 35B 的 HOST 分片准备也不等于本机生成。日常控制优先比较点击到有效工具和整项任务耗时，而非总参数量。

更大容量还有新的公开路线。BigMoeOnEdge 通过 llama.cpp 的实际专家路由回调，用有界缓存从闪存读取选中专家，项目 README 报告在一台 12 GB Android 手机上运行 125B（80 GB 文件，2–4 token/s）与 284B（91 GB 文件，约 1 token/s）。这些是项目作者公布的结果，尚未在本机复现。其详细 NPU prefill 测量使用的是 v81，并把 decode 留在 CPU；不能将该结果称为 razr/v79 全程 NPU 性能。它说明更大的本地 MoE 路线值得研究，但当前延迟、储存成本和未完成的 Hepta 工具接入不适合作为日常手机操作的默认方案，本轮未下载这两份巨型权重。[项目与测量](https://github.com/Helldez/BigMoeOnEdge) · [实际接入机制](https://github.com/Helldez/BigMoeOnEdge/blob/main/docs/seam.md) · [NPU prefill 条件](https://github.com/Helldez/BigMoeOnEdge/blob/main/docs/npu-prefill.md)

流式调度应保留原 router 选择：预取未命中的必要专家仍需加载并计算。限制可选专家、跳过专家或将其替换为缓存中的专家属于改变模型行为，不能只报提速而视为原模型同质量。OpenBMB 的 LES 文档明确区分了这两种做法。[LES 技术说明](https://github.com/OpenBMB/MiniCPM-o/blob/main/docs/minicpm_v4dot7_en.md)

当前手机存量必须在重连后核对。历史模型包和历史原生生成记录用于判断可行性，不意味着仍在设备上可切换，也不能自动形成新的下载或永久保留项。


## 5. 为什么主屏任务曾阻挡测试，后台架构如何运行

当前已实现的路径采用手机内的模型进程、工具适配器与特权显示 broker。Hepta 捕获指令后在手机上创建业务任务、生成任务标识、选择目标、观察页面、推理和执行工具。AI MAX 承担构建、安装、测试入口和结果收集。购物和旅行 App 仍使用自身网络服务；本地模型不需要外部模型接口。

只传 Android 的 launchDisplayId 不能建立完整隔离。已有 singleTask、Activity affinity、用户、task 和焦点策略都可能改变真正的启动位置。因此后台测试通过独立的 BackgroundControlActivity 入口以及工作资料中的业务实例启动，持续核对实际 display/user/UID/task/window，保留主屏正在使用的实例。[AOSP 启动策略](https://source.android.com/docs/core/display/multi_display/activity-launch)

626 同时加入了经过约束的普通 Main 虚拟屏入口。它要求真实的 Activity、任务与显示身份匹配；有已有 Main 冲突时不搬走该任务。独立 BackgroundControl 仍是本轮测试队列的入口。并行开发、编译、研究可以进行；手机上共用原生模型和任务域的操作按原归属顺序执行，已有后台任务正常释放后再开始下一项。

业务屏具有独立显示组、独立焦点、禁止抢全局焦点的策略及隐藏的 IME。626 携程原件记录内层 display 657、group 2，物理屏 0/1 分属 group 0/1。归属检查允许物理屏可变状态正常变化，运行回执明确 physical_user_activity_frozen=false；开始时要求可见的指令确认，之后 runtime_visibility_required=false。[携程原事实](PHONE-FLIGHT626-QWEN-FACTS.json)

这次携程已进入真实原生流程：本地模型选择航班查询，原生日期工具观察“2027年1月”和日期20，返回表单后重新读回北京、上海、1月20日、单程、经济舱、1成人，并实际提交查询。查询后出现 CtripLoginActivity，“手机验证码登录”“请输入手机号”“获取验证码”等真实节点。原记录 actual_query_accepted=true、AUTHENTICATION_REQUIRED，未取得航班和票价。该例的阻塞在工作资料登录，不在主屏任务；查询没有创建订单。[携程原事实](PHONE-FLIGHT626-QWEN-FACTS.json)

工作资料与个人资料的账号、数据和授权独立。个人资料内已登录携程不意味着后台工作资料实例已登录。备忘录也保存在所选择的工作资料实例中。当前需要的是用户指定这个实例的现有账号并完成登录，不能以复制账号数据库、重建票价或改写失败结果代替。

这条显示路径依赖当前手机已有的 root、辅助功能和工作资料配置。普通主屏入口与后台入口共用任务核心；后台业务屏由手机自身启动，无需 AI MAX 为每个模型回合代选工具。源码中的前台服务负责已捕获任务的生命周期。实际记录支持当前配置下的后台执行；断 USB、重启恢复及安全凭据锁屏专项仍须分别测试，不能从一次虚拟屏成功推出这些能力。

物理屏零自动输入与显示归属正确，不等同于零耗电、零发热或零内存争用。模型和前台 App 共享这台手机的 RAM、带宽和散热预算。

这与先前629计算器入口受阻是两个不同问题：当时归属检查发现另一条京东后台 helper 仍在执行，计算器尚未启动自己的模型。该次原拒绝保留；其后 JD 的原终态为确认自然到期，原释放已独立核验。不能把当时的活动观察写成现在仍被 JD 占用，也不能将其归因于普通主屏 App，或通过终止另一条任务取得测试窗口。

```mermaid
flowchart TD
    A["手机 Hepta 捕获指令与任务"] --> B["本机模型 · Hexagon NPU"]
    B --> C["工具参数、目标与新鲜界面核验"]
    C --> D["工作资料 App · 独立虚拟屏"]
    D --> E["实际页面回读与业务结果"]
    E --> B
    C --> F["归属或状态不符时拒绝输入并收尾"]
```

AI MAX 提供构建、部署、验收入口和日志读取；图内推理、工具决定与业务显示的创建由手机执行。测试控制页也放在自有虚拟屏，普通 Main 的受约束虚拟屏入口与独立 BackgroundControl 入口分别保留。对主屏零自动输入已经有具体原件；任意人工切屏、持续帧率和热负载仍须单独测量。



## 6. 已定位的 Moto 故障与最小修复

626原件显示，public SEND打开草稿后，正文末尾多出40个换行，保存与重开未完成。627曾采用限定的渲染语义核对，但本轮三个新验收会话均在模型启动前因余时或并发安装锁被拒，不能算手机业务通过。

629采用literal-body修复：只有同一任务、原始模型proposal、工作资料App、显示与叶任务内，草稿标题完全相同且正文恰好等于模型原文加40个换行时，才允许一次实际正文type。值严格取自经原指令核对的本地Qwen write_note计划；校正后仍需实际回读、返回列表、按唯一标题重开、两次新观察和独立最终核验。日志记录是否实际输入正文。

首个实际629单行数字用例报错“No value for replay_allowed”，goal=false，内外层释放分别核验。新输入子动作走通用dispatch，该回执未输出工作流严格要求的字段；需在真正的producer处修复，不能给缺字段默认false后改判通过。我们的多行新用例尚未执行。所有原失败保留。

故障出在生产 `GeneralAppObservation.dispatch(ActionDecision,String)`：通用动作完成记录在持久写入前没有包含 `replay_allowed`，而新工作流严格要求这个字段。候选在原 producer 处显式写 JSON boolean false：

```java
receipt.put("finished_elapsed_ms", SystemClock.elapsedRealtime())
       .put("replay_allowed", false);
```

原 consumer 继续拒绝缺字段、true、null、字符串 "false"、数字 0、错误 owner/task/text 等反例。已编译候选生产类并检查记录写入位置；生产 Moto 工作流的 HOST 16 例 / 161 检查通过。该次使用候选类覆盖层，尚非完整后继 JAR/APK，也没有执行 Android dispatch 或新的手机回归。[修复事实与指纹](MOTO-RECEIPT-REPAIR.md)

原导出能证明 notes.create 接纳，但未导出第二个 type 动作的独立 claim/result。因此 attempted=true、accepted=false 不能证明该次输入绝无副作用。原失败、原退出和归属记录保留；不能补造 type 回执、给缺字段默认值或重放原动作来把旧任务改判成功。

上面的单行 producer 候选保持独立。另有[两叶工作流/配对读取器候选](../candidates/moto629-receipt-protocol-r1/README.md)：严格核完整普通 AX 子回执后区分缺失顶层字段与错误字段，不给任意缺字段默认 false。其 HOST 接口验证为 Java186例/1,118检查与配对58例，使用候选生产覆盖层；完整后继 JAR 回放、签名、安装和新手机业务仍待完成。两份候选没有混入 current629，也没有合并为一份已发布修复。AI MAX 连接已恢复；后继仍需保留完整629基线及全部原生库，沿正式构建和签名链，并实际完成保存、离开、重开与逐字验证。


## 7. CPU／Hexagon 数值对照：采集完成，精度门未通过

同一条固定中文指令、同一模型权重、124 个完全相同的输入 token ID、相同上下文与采样参数，已获得 CPU 和四种 Hexagon microbatch 的完整末位置 logits：每件 1 × 248,320 个有限 float32。CPU 原始请求属于 624，四个 HTP 请求属于 626；两产品的 74 个原生库、Engine 路径、SDK、权重、tokenizer 与输入桥已逐项比对，所以这是一组跨产品的同内核诊断，不能写成五件均来自同一 APK。CPU 未重跑，旧导出到期失败也保留，之后只补读已完成的原始文件。[数值原事实](NUMERICAL624-626-FACTS.json)

| 后端 | 请求 microbatch → 实际值 | 后续 generate 的 prompt_time 秒 | 同次 generate 的 TTFT 秒 | 解码 token/s |
| --- | --- | ---: | ---: | ---: |
| CPU | 默认 → 1024 | 3.789229 | 3.790847 | 8.400 |
| HTP16 | 16 → 16 | 1.115963 | 1.117519 | 16.922 |
| HTP31 | 31 → 31 | 0.616033 | 0.618147 | 16.039 |
| HTP32 | 32 → 32 | 0.618434 | 0.620055 | 15.975 |
| HTP 默认 | 默认 → 1024 | 0.280212 | 0.281715 | 16.734 |

这些 profile 值来自导出 logits 之后的 generate 调用，不是之前首次 forward 的独立计时，不能称冷预填充吞吐。它们是固定输入、每配置一次的阶段记录，不能外推通用性能。较小 microbatch 在这些后续生成记录中的 prompt_time 更长，也未改善冻结精度检查；没有据此把 16／31／32 配置保存成日常默认。[数值原事实](NUMERICAL624-626-FACTS.json)

| 对 CPU 的差异 | HTP16 | HTP31 | HTP32 | HTP 默认 |
| --- | ---: | ---: | ---: | ---: |
| 最大绝对误差 | 2.0183 | 2.1382 | 1.9759 | 1.8759 |
| 相对 RMSE | 0.20224 | 0.20188 | 0.20827 | 0.20189 |
| 余弦相似度 | 0.97936 | 0.97943 | 0.97809 | 0.97943 |
| JS 散度 | 0.01210 | 0.01338 | 0.01000 | 0.00855 |
| top-1／top-10 集合 | 同／10 of 10 | 同／10 of 10 | 同／10 of 10 | 同／10 of 10 |

完整采集和比较程序执行成功；四种 NPU 配置的最大误差、相对 RMSE、余弦、JS 均未通过预置门限。这些门限本来就是未经广泛校准的单输入筛查门，既不因结果失败而改宽，也不把一次失败外推为所有业务失效。四者 top-1 和 top-10 集合相同仍不能证明数值等价。进一步分析表明，常数偏移只解释约 24%–31% 的原始 MSE；差异仍涉及高概率词元。HTP31 与 HTP32 的 JS 约 0.000324，在这条输入上没有观察到 32 边界处的突变。[数值原事实](NUMERICAL624-626-FACTS.json)

CPU 参考也使用同一份 Q4_0 模型，不是未量化 FP32 数学真值。原筛查门为最大绝对误差≤0.5、相对 RMSE≤0.02、余弦≥0.999、JS≤0.001，并要求 top-1 相同、top-10 重合率≥0.8；阈值只用于这一条固定输入。

同权重词表已确认 token 4754 对应 `{"`、90 对应 `{`、71093 对应三个反引号。离线分布按温度 1 的 softmax 作描述时，71093 的 CPU 概率约 0.61%、HTP 约 4.28%–5.86%。这不是原运行的采样概率：五次实际均为 temperature=0、top_k=1，首词元均为 4754。首个生成位置的分布不能解释后续为什么使用 total 字段，也不覆盖后续所有位置。[原数值与采样合同](NUMERICAL624-626-FACTS.json)

五件原始生成均为 `{"total": 42}`。原指令明确要求 `value` 字段，所以整数答案正确、JSON 可解析，字段合同仍失败。该现象同时出现在 CPU 与 HTP，需要在原生成输入、格式约束和模型行为中定位，不能归咎于 NPU，也不能把 `total` 自动改名后计作模型成功。生产工具的封闭 schema 校验与实际 App 行为另行验收。[数值原事实](NUMERICAL624-626-FACTS.json)

本轮还检查了安装627的精确 `libggml-hexagon.so` 与固定的 llama.cpp `56354d9…` 源码，确认存在 `GGML_HEXAGON_OPLOWER` 控制，源码默认开启内部 F32→F16 lowering，取值0可以关闭。原五次请求没有记录其实际值，故仍不能据此判断数值偏差来源；本轮也没有改该参数或新增推理。它是下一次受控精度 A/B 的可行配置入口，不是已经验证的修复。

626 原 HTP 日志还报告 6 个 HVX 单元、1 个 HMX 单元、8 MiB VTCM。固定 SDK 中矩阵批次 M≤4 走 HVX，较大 prompt 矩阵可走 HMX。权重带宽、KV、调度和实际上下文决定端到端耗时，峰值矩阵能力不能直接换算 Agent 速度。实际 626 携程第 3 轮有 4295 个 prompt token，后端 TTFT 约 9.144 秒、App 回调约 12.557 秒；短诊断的 0.28 秒不代表真实长页面每轮耗时。[实际请求计时](PHONE-FLIGHT626-QWEN-METRICS.json)

OPLOWER 静态核查只证明控制存在：精确库 `libggml-hexagon.so` 的 SHA-256 为 `fecd2378fe3cfb27c72fb0a87befe2233d3fb338623ec87d2fb664e76aba9c25`；对应固定 llama.cpp 为 `56354d960f6da37d0de1d52f3cc5254b24298423`。原采集没有记录五次实际 OPLOWER 值，因此仍须在同一实际完整运行时做受控比较，不能从源默认值反推现场或把静态核查当数值修复。


## 8. 真实业务覆盖与尚未完成的全量验收

| 实际版本与目标 | 原始结果 | 可得结论 |
| --- | --- | --- |
| 592 Qwen / 自动选 Notally | 创建、保存、离开、重开核对通过 | 历史手机本地自动选 App 和笔记闭环成立 |
| 592 Mini5 / 明确 Notally | 保存重开通过 | 明确目标路径成立；不是目录自动路由或当前资产证明 |
| 592 Qwen / 自动计算器 | 实际按键及 731×29=21199 回读通过 | 历史本机路由、工具和结果闭环成立 |
| 620 LFM3 / Notes 与 Calculator | 独立实际业务通过 | 另一模型已工作；不是同负载全模型排名 |
| 623 LFM3 / Calculator | 实际按键、199×2+39=437 回读通过 | 受约束普通 Main 虚拟屏路径可执行 |
| 623 Sico / Calculator | 13 轮后表达式不完整、期限结束 | 不能把生成了动作或心算答案当完成 |
| 626 Ctrip | 日期、表单、提交查询成立；AUTHENTICATION_REQUIRED | 原生工作资料登录阻塞，无航班票价 |
| 626 Moto | notes.create 接纳；正文多 40 个换行，未保存重开 | 业务失败；其后源码修复不改写本案 |
| 626 Xiaomi | 打开搜索、输入、提交已接纳；App 数据错误 | 无真实商品名称/价格/详情通过 |
| 629 Moto | 缺 replay_allowed 异常，goal=false；模型及资源退出已核 | 新故障已定位，仍需后继实机修复验收 |
| 629 JD | 2轮模型、0动作；获取验证码确认自然到期；模型与 owned release 已核 | 业务FAIL；未批准、未拒绝、未发送验证码 |
| 629 本轮 Calculator / Notally 新例 | 原计算器准备未执行；Notally 一次实际 Start 在业务启动前失败 | 原任务已正常恢复，新外层已释放；goal=false，不增加通过数 |

来源：[版本化业务](PHONE-RESULTS.md)、[592 Notes](PHONE-MODEL-COMPARISON592-NOTES.json)、[623 计算器](PHONE-CALCULATOR623-LFM3-FACTS.json)、[Sico 原失败](PHONE-CALCULATOR623-SICO-FACTS.json)、[629 Moto](PHONE-MOTO629-QWEN-FACTS.json)。

库存中“61 包、53 个业务 App、8 个辅助包”来自历史 624 清单，不是最新设备盘点。47 项旧计划、18 个准备入口和 12 项只读候选也不是通过数。当前普通 App 全量测试尚未完成。[完整范围](APP-COVERAGE.md)

完整成功应按目标独立核验：计算器要实际按键与屏幕结果；笔记要保存、离开并唯一重开逐字回读；商品要真实结果卡和详情名称/价格；航班要当前查询对应日期、航线、时间和票价。读取欢迎页的一条文字只计只读观察。模型 done、App 正常退出、构建成功与资源清理都不能替代这些结果。

购物查询、订单确认和付款分开。现有代码有具体订单校对与一次性提交协议，但本轮没有用户选定的真实商品、数量、价格和地址，也没有真实订单提交验收。商品查询通过不能算下单通过。原生携程与官方航空网站的查询也分别计结果，网页不能改写原生登录阻塞。

小米已有释放后的只读网络观察，Wi-Fi 已验证等结果只说明采样时状态，不能倒推查询时网络或服务端根因。准备中的当前版本网络、完整 APK/split 静态读取尚未执行，不能将其写成已经定位问题。

物理断 USB、强杀、重启、凭据安全锁屏、持续用户主屏操作与热稳定性均仍有独立验收缺口。源代码中的手机自身执行不能代替这些条件下的实测。


## 9. 手机自身执行、入口与最后设置

已核对的 627、629 同字节桌面 `MainActivity` 保留普通启动入口。用户点开始后，手机内的 `beginGeneralTask` 捕获指令、模型、自动选应用方式和任务时限，交给同进程的 `GeneralAppSession`。手机上的 `GeneralAppResource` 自己生成任务 generation、nonce 和到期时间，用已授权的 `su` 启动当前 APK 中的 `BackgroundDisplayBroker`，通过手机本地 socket 创建业务显示并打开目标 App。主机没有替手机逐 token 推理或逐回合选工具。[任务架构](ARCHITECTURE.md) · [当前实现](MOBILE-MODEL-RESEARCH.md)

`MainActivity` 的普通物理屏分支与独立后台控制分支都接同一任务核心。本轮自动验收使用后台分支以保留主屏；这不能冒充已经替用户点过主屏桌面入口。已审 629 Manifest 未新增 INTERNET 权限，原 Qwen 模型在手机私有目录中加载。目标购物、旅行 App 仍会访问自己的网络服务，本地推理与目标 App 是否联网是两个问题。[任务架构](ARCHITECTURE.md) · [当前实现](MOBILE-MODEL-RESEARCH.md)

`GeneralAppForegroundService` 保持已经捕获的当前任务；通知无声音、振动、主屏跳转或全屏 Intent。离开控制 Activity 时解除的是 UI 监听，已捕获任务继续由应用会话和服务管理。服务返回 START_NOT_STICKY，Manifest 没有 BOOT_COMPLETED 恢复入口：任务不会在重启后自动重放。本轮尚未把断 USB、进程被系统杀死、整机重启和安全凭据锁屏条件逐一做实机验收。[任务架构](ARCHITECTURE.md) · [当前实现](MOBILE-MODEL-RESEARCH.md)

这些能力依赖本机现有 root、辅助功能、工作资料及目标应用安装状态。USB／无线调试本身并不赋予普通 APK 创建可信显示或向其他 App 注入输入的权限；本机已配置的特权服务承担这一部分。缺模型、配置尚未提交、其他任务尚未退出或显示归属未知时，入口应显示实际阻断原因，不能静默当作执行成功。

最后的交付设置应通过应用当前设置控件保存，再从持久配置和完整 UI 独立回读：Qwen3.5-4B Q4_0、Hexagon NPU、8192 上下文、4 个主机线程、启用通用任务、按指令自动选工作资料应用、10 分钟／40 轮。不同诊断和业务路径会使用不同设置，因此“安装成功”本身不足以证明最终日常配置已经保存。629 计算器准备会话实际保存了自动选应用并正常退出，但断连前尚未完成最终交付设置的全部独立回读。本节是源码与验收要求，最终状态以末次真实回读为准。


### 日常使用入口

打开手机桌面的Hepta，确认当前本机模型为Qwen3.5 4B、计算设备为NPU。启用“通用任务 · 本机模型操作所选工作资料应用”；在本次应用选择中使用“按指令选择”，主页面应显示“本次应用：按指令选择（更改）”。任务时限使用10分钟／40轮。输入完整指令后开始任务，目标工作资料App在自己的后台虚拟屏内运行。

“根据任务自动选择已保存的目标与模型”属于另一条已有目标配置路径，与通用模式的应用目录选择不同；日常默认以通用模式和“本次应用”的已保存状态为准。旧版后台应用范围不是通用任务的应用目录。

若界面显示旧任务还在运行、退出待确认或配置未保存，应按页面明确的原因处理；重复点击开始不会替代原任务收尾。工作资料中的账号与数据独立，所写笔记也在选定的工作资料App内。原生携程等联网业务需要该实例自己的正常登录。

以上为当前Main源码可核对的使用流程。最终已保存状态、手机业务成功与安装版本分别记录；本轮自动验收始终使用后台入口。


## 10. 清理：已删除、历史退役与当前待核分别记账

本轮及接续已核 HOST 删除原账累计 **8,707,383,296 个分配字节，约 8.71 GB（8.11 GiB）**。这是被删文件的 allocated 统计，不是同期磁盘 df 净增，也不包括尚未执行的手机候选删除。

| 已核 HOST 原账组成 | 分配字节 |
| --- | ---: |
| 前段已完成清理累计 | 5,405,818,880 |
| 后续 40 个旧 APK | 3,214,704,640 |
| 后续 33 个旧 DEX / resources | 86,859,776 |
| 合计 | 8,707,383,296 |

这几项来自实际完成的 HOST 删除回执。累计交接原件为 4,671 B，SHA-256 `0fac88d58e7398e860442442bf17ec263fab32664ffed69ddc8ea3af0a5a9be4`；末批实际执行原结果为 2,014 B，SHA-256 `e9bbe25e8ff475e8a23dfdaa60b2407ab4ea29693172623a91683af32dd15421`。项目公开旧清理记录有不同统计口径和先后批次，不能全部再次相加，也不能用旧记录替代上述累计原账。[已发布清理历史](MOBILE-MODEL-RESEARCH.md#清理与历史事实)

手机侧公开历史记录为 45＋29＋8 共 82 文件、36,318,814,449 逻辑字节退役，其中包括旧 Mini5 29 文件包。历史退役之后有其他模型导入，不能推出当前只剩 Qwen，不能把历史 manifest 当作当前在场证明。

本轮清理候选中，历史 35B 包 43 叶约 17,769,032,040 B，加历史 Gemma 叶 2,481,831,936 B，合计 **20,250,863,976 逻辑字节**。这只是旧 manifest 的候选规模，未完成当前存在、已删除去重、持有 FD/maps、活动任务与分配块核查；不是保证还能释放的空间，也没有记作本轮已删除。

最终保留方案应收敛为：当前可复建源树、实际安装对应的正式 APK、当前采用模型每种一份、必要 native/工具链和精简的版本化验收事实。旧回执中的路径引用不当然要求保留整棵旧实验树，但当前公开复建仍依赖的 runtime 闭包不能误删。模型配置、任务选项和运行进程实际引用都解除后才删除退役资产。用户 App 数据、账号和既有笔记不作为实验垃圾。

AI MAX 连接与本机 ADB 已恢复，京东原任务已核终态并正常释放；手机清理与最终保留项核对仍需各自的新鲜记录，不能从连接恢复或旧路径推定文件存在、缺失或可删。本页没有新增模型下载、手机删除或重复归档整份权重。


另一个已独立闭合的九组 HOST 构建过程物清理批次删除 **7,617 个文件、316,072,924 逻辑字节**，准入时分配量 **334,688,256 B**，同次 `df` 可用空间净增 **213,241,856 B**。实际删除原结果为1,446 B，SHA-256 `b653ed2d82134391a68b1dc2397234a88a815e2fe818f580055bb91b351b2b0f`。原读集与路径/inode排除核验无冲突；629当前3组过程物、14个完整产物、源码及运行依赖均保留。此批单独列账，不将不同历史口径重复相加，也不声称最终 HOST/手机冗余已全部清完。[九组清理原事实](HOST-CLEANUP629-NINE-GROUPS-FACTS.json)

## 11. 恢复后的执行顺序与完成出口

连接恢复后已按原身份读回同一个京东任务的失败终态与原释放，没有重放。原未知 HOST 作业保持各自事件；Moto 的原未知准备已封止，后续在独立输出域取得 HOST 接口结果。协调者恢复原本机 ADB并确认629完整身份后，Notally 一次普通 Main Start 在业务启动前失败。随后只使用新自有外层中的既有 App 恢复页面，一次点击“仅恢复此原任务”，原 App 恢复回执与当前缺席证明验证资源恢复；新外层又独立正常释放。旧业务期限未延长，原 socket 错误和 goal=false 保留，不计业务通过。[Notally 原任务恢复事实](PHONE-NOTALLY629-RECOVERY-FACTS.json)各队列仍须使用当次实际版本和新鲜观察。

| 项目 | 完成出口 |
| --- | --- |
| Moto 后继 | 完整 629 源为父，仅必要生产字段/版本变化；全量 JAR/DEX/APK、原资格、签名和保留数据升级；新单行数字与多行正文保存重开 |
| Calculator / Notally | 使用新后台会话；本地模型真实启动；实际结果/保存重开；模型和内外资源正常退出 |
| 京东与小米 | 原JD确认到期失败及释放已核；后续独立商品详情与价格仍待验证，小米按原网络与代码身份证据定位 |
| Ctrip | 在实际工作资料实例正常登录后完成原生查询；真实航班、日期、航线、时间和票价 |
| 其余应用 | 当前清单与同版本入口；只读观察和完整业务分层；每项独立结果和释放 |
| 数值差异 | 保留固定五运行失败；独立四上下文复核工具已通过33项合成测试，实际 CPU/HTP 四轮仍待同运行时实验，不能把工具测试算作数值通过 |
| 最终手机自治 | 保存并回读日常配置；独立测试断 USB、后台持续、重启/强杀与锁屏条件 |
| 最终清理 | 当前 keeper、模型文件和占用去重；完成后记实际 deleted/allocated 与 df，保留唯一正式方案 |

这是一份可接续的具体完成表，尚未完成的项目没有填为 PASS，也没有安排定时重复任务来代替工作。AI MAX 与原本机 ADB 已恢复；原生携程仍需要后台实例的正常账号登录。已授权工作继续，实际候选资格、后继安装和手机业务结果分别记录。

## 12. 可复核证据入口

- **安装与版本**：[INSTALLATION629-FACTS.json](INSTALLATION629-FACTS.json)、[CONTROLLER629-FACTS.json](CONTROLLER629-FACTS.json)、[SOURCE-PROJECTION629.json](SOURCE-PROJECTION629.json)、[NATIVE-RUNTIME629.json](NATIVE-RUNTIME629.json)。
- **修复与边界**：[MOTO-RECEIPT-REPAIR.md](MOTO-RECEIPT-REPAIR.md)、[MOTO-RECEIPT-REPAIR.patch](MOTO-RECEIPT-REPAIR.patch)、[PHONE-MOTO629-QWEN-FACTS.json](PHONE-MOTO629-QWEN-FACTS.json)。
- **模型与数值**：[BENCHMARK589-PAIRED32.md](BENCHMARK589-PAIRED32.md)、[BENCHMARK589-CONTRACT-INTERPRETATION.json](BENCHMARK589-CONTRACT-INTERPRETATION.json)、[NUMERICAL624-626-FACTS.json](NUMERICAL624-626-FACTS.json)、[MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md)。
- **业务与范围**：[PHONE-RESULTS.md](PHONE-RESULTS.md)、[APP-COVERAGE.md](APP-COVERAGE.md)、[USER-GUIDE_ZH.md](USER-GUIDE_ZH.md)。

本页没有分发设备序列号、网络地址、账号、签名凭据、权重或原始个人数据。源修复候选与版本化事实保留可核验指纹；完整原件在原工作目录中按既有访问方式保留。
