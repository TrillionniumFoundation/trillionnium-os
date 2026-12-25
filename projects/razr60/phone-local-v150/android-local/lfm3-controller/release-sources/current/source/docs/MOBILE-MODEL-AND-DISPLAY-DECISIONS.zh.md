# razr 本地模型与后台 App：架构决策

## 目标、版本与证据

模型计算、工具选择、执行及结果核验应在手机完成。AI MAX 用于构建、安装和收集证据；联网目标 App 仍使用自身服务。验收同时要求参数正确、目标实际完成、虚拟屏归属正确、主屏无自动输入和资源收尾。合法 JSON 不等于业务成功。

最新已核验的安装检查点为 **596**，APK SHA256 `28209657d5e04aa22bbbf7cff8ff6bd203d46cbf32dcf2e94326ffe59a329267`。Android在595预备入口的前三条只读检查发现新路径和SHA后即拒绝继续，0新helper/输入/模型；Source随后将该SHA与596完整原安装记录核对，installed/passed/runtime_preserved均为true，原C/U596已完成HOST绑定。这个检查点不证明后续持续未变或当前空闲。595的Sico/通讯录准备包只算HOST成果，执行须绑定实际当前版本。下列各层不跨版本合算“通过”。[E10]

| 证据层 | 已确认事实 | 不能据此宣称 |
| --- | --- | --- |
| 589 冻结比较 | 32 条真实请求按原语料、顺序、scorer及退出/释放证据全部接纳 | 32 次实际 App 业务完成，或595重新取得同样分数 |
| 592 普通业务 | Qwen自动Note/Calc及Mini5明确目标Note完整通过；Flight/Product失败保留 | 61包全部通过，或两个失败已经在手机修复 |
| 594 候选 | 完整构建与限定HOST资格保留，安装尝试单列 | HOST断言数量或签名等于手机业务通过 |
| 595 历史安装/源码 | 安装、对应源码/JAR/native和普通入口已核；原C/U595 HOST绑定保留 | 当前手机仍是595，或绑定已经执行手机业务 |
| 596 安装/源码 | 完整原安装记录、新APK SHA和C/U绑定闭合；相对595只有Manifest和三Java变化，原选择性HOST资格已审 | DeviceShield已恢复、所有历史笔记已读、新版业务或离线重启自治已通过 |

**Qwen3.5-4B Q4_0为拟定最终默认，仍待末次实机保存与回读复核。** 595安装窗口的140 B原配置确为Qwen / npu /8192/4，SHA256 `bae7cd8d7460ddf5ef5ac6e4088ec40b77c5c28eb75741640fa162a730ca74b7`。它证明该窗口的持久状态，不证明后续一直未变。[E5]

## Hexagon与内存

本机为SM8750 / Hexagon v79 / Adreno830，Android16 / SDK36；已记录总RAM 15,913,943,040 B，约14.82 GiB。模型、App、KV和系统共享内存。Qualcomm的NPU“性能提升45%”是代际比例，不是45 TOPS，也不能推导本机token/s。[Qualcomm](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

**请求配置与实际后端证据分开。** 589原Qwen回执记录NPU/8192/4、GenieX v0.13.0的llama_cpp路径、device_resolved=HTP0、无device warning、automatic_cpu_fallback=false；MM_SELECT=2、FA_SELECT=2、MM_FWHT=0是原引擎配置回读。已审select=2为FP16 HMX路径，Q4_0是权重存储格式，不表示全部算子原生INT4。[E6]

原stderr还包含Hexagon Arch v79、实际HTP0 session与libggml-htp-v79.so、Using 1 device(s): HTP0、using device HTP0 (Hexagon)。随后的原通用日志写“offloaded 33/33 layers to GPU”，紧邻缓冲区明确是HTP0 model 2501.25 MiB、HTP0-HOST model 497.31 MiB、HTP0 KV 256 MiB、HTP0 compute 138 MiB。因此这里有实际初始化/会话/offload证据，而不只设置标签；此前枚举到Adreno830/OpenCL不能当本请求使用Adreno的证明。[E6]

这些日志**不是NPU利用率、每算子放置、零CPU辅助工作或功耗测量**。四个主机线程不是四颗NPU；HTP0/HTP1在原日志均为phys=0的逻辑会话。Mini5既有实际路径为MobiInfer v0.5.11的compact Q3_K expert bank、HTP逻辑会话与CPU辅助库，不是“GenieX0.5.11”，也没有据此证明无CPU工作。[E2、E7]

GenieX的GGUF HTP/OpenCL/CPU路径和QAIRT预编译bundle不同；hybrid需显式区分。[官方后端说明](https://github.com/qualcomm/GenieX/blob/main/docs/en/get-started/platforms.mdx) 已查测量论文中的另一台v79设备不能代替本机PMU数据；本轮无独立NPU PMU、FPS、温度或功耗测量。[测量论文](https://borowiecki.dev/pdf/2610.40039) Qualcomm下一代Element Accelerator/共享内存/INT4 prefill比例也不能套到本机第一代8 Elite。[下一代说明](https://www.qualcomm.com/news/onq/2026/09/hexagon-npu-agentic-ai-architecture)

## 候选与选择

| 候选 | 本轮决策 |
| --- | --- |
| Qwen3.5-4B Q4_0 | 589参数12/16，592自动Note/Calc通过；完整冷暖延迟较短、权重2,583,221,408 B，拟定默认待末次保存回读 |
| MiniCPM5-15B-A2.5B | 589参数14/16，592明确目标Note通过；29叶共6,825,993,673 B，自动路由和业务接入范围与Qwen不同 |
| Sico-GUI-2B | 592手机模型与projector已完整hash核验；语言HTP+图像OpenCL为源码路径，真实截图→模型→动作→回读仍待验 |
| GUI-Owl 小模型 | 官方 GUI 结果用于筛选；有限 AX 路径不能当作任意像素操控已经通过 |
| UI-Venus 9B / 30B-A3B | 原模型结构、权重许可、手机算子与 RAM 仍需核验；服务器结果不能算本机部署 |
| 既有 LFM3、Gemma 小模型 | 历史低延迟/GPU 结果保留，但不混入当前同条件对比 |

### 589冻结的32条比较已经完成

顺序固定为Qwen正8→Mini5正8→Mini5逆8→Qwen逆8。四类输入检查备忘录参数、航班参数、商品查询参数和只读grounded字段。原输入、seed/采样、输出预算、NPU8192/4、语料/grammar/scorer均未改。两模型格式与工具名各16/16，严格参数为**Qwen12/16、Mini5 14/16**。32条是模型输出/工具参数测试，没有执行真实记事、订票或商品业务。[E2]

| 模型 | 条件 | 原样本 | 参数正确 | 完整App回调中位秒 | TTFT中位秒 | decode中位秒 |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Qwen | 冷 | 8 | 6/8 | 12.3495 | 0.427773 | 1.687061 |
| Qwen | 暖 | 8 | 6/8 | 2.8235 | 0.428106 | 1.734593 |
| Mini5 | 冷 | 8 | 8/8 | 19.4915 | 3.857000 | 1.726605 |
| Mini5 | 暖 | 8 | 6/8 | 3.7450 | 1.999500 | 1.205678 |

每格中位数直接来自该模型/条件的八个实际请求，不平均两个批次中位数。“冷”指新worker/模型实例首次加载，没有清OS页缓存、重启或等温控制。TTFT属于生成阶段，Qwen约0.428秒不能称完整冷启动；Qwen冷样本另有hash中位3.2282245秒、create中位5.760063秒。Mini5独立hash/create缺测保持null。全部32条退出与原owner释放已核，0 Start失败和额外重复Qwen正8未计入。[E2]

六条参数错误的范围明确：Qwen四条航班输出将cabin/trip_type写为“经济舱”/“单程”，合同要求economy/one_way；Mini5两条航班暖请求将trip_type写为single。路线、日期、人数等其余字段正确。生产search_flights已用grammar/schema/parser固定economy/one_way，不为冻结分数翻译输出或放宽生产。实际携程查询后的登录阻塞另列。[E2]

请求后system MemAvailable中位：Qwen 5,345,882,112 B；Mini5 2,930,096,128 B。这是全机可用内存，不是模型PSS，也不能差值相减当模型专属占用。Qwen该传输无PSS/RSS；Mini5原native子进程PSS最大229,707,776 B不覆盖整个模型/DSP峰值。[E2]

拟定Qwen默认依据是生产自动选App/专用工具集成、完整冷暖延迟和较小权重；**不把Qwen写成参数质量最高**，也不把Mini5的14/16外推为任意App、视觉或通用规划排名。

MiniCPM5 官方规格为 15B 总参数、2.5B 激活参数，160 个路由专家中选 16 个并带共享专家；工具支持与服务器示例不代表手机使用 vLLM/SGLang。[MiniCPM5](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

生产功能覆盖也是默认模型的选择条件。当前实际源码中，MiniCPM5 使用绑定真实观察的独立适配器；它可接受手选应用，或从指令开头明确的唯一应用名解析目标。没有明确目标时，目录模型路由会在打开应用前拒绝。Qwen 的文本适配器已经接通“根据需求自动选择应用”，并有对应的原生搜索、计算器专用路径。MiniCPM5的冻结参数分实际更高，但不能据此宣称拥有相同自动路由和业务覆盖；595仍保留这一集成范围，不是模型能力上限。[E7]

Sico两叶在592时完成全量hash与前后路径/持有FD/UID/大小核验：files/sico-gui-2b-model/Sico-GUI-2B.Q4_K_M.gguf为1,286,904,448 B，SHA256 17c2f3b6e21f91e6ed774569f4fafff2da89bd42ac83e405afb3d276b04cd5cc；Sico-GUI-2B.mmproj-f16.gguf为668,227,200 B，6bc03bb44991d30fb20021092429b05c2043974b4effd5c4071d7f9d5cb224f0。该次0导入、0推理、0输入，不证明视觉业务已通过；旧HOST副本缺失不构成重下这两份手机资产的理由。[E4]

Sico-GUI-2B 官方提供 Qwen3.5-2B 基础、MIT 许可和 0–1000 坐标约定；其服务器 AndroidWorld 成绩不能当作本机量化成绩。[Sico](https://huggingface.co/microsoft/Sico-GUI-2B) · [GUI-Owl](https://github.com/X-PLUG/MobileAgent/blob/main/Mobile-Agent-v3.5/README.md) · [UI-Venus](https://huggingface.co/inclusionAI/UI-Venus-2-9B)

本轮已查 GenieX v0.14.0 的 DFlash、VLM 顺序、较大模型嵌入与 HTP 内存修复。多 HTP session 不等于四颗物理 NPU。同题测试途中保持后端版本不变，后续升级须验证受影响路径。[GenieX v0.14.0](https://github.com/qualcomm/GenieX/releases/tag/v0.14.0)

MobiInfer 主线公开专家卸载、预取、投机解码与内存压力调节；其表格区分 v79、v81、v85。Gen 5/6 上的 76.7 或 100+ token/s 不属于这台第一代 8 Elite。[MobiInfer](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/main/README_EN.md)


## 更大 MoE

每个 token 激活约 3B 不意味着 35B 模型只需保存 3B 权重。闪存容量按总权重、量化、视觉投影等计算；运行内存还包括共享层、专家缓存、KV、工作区、目标 App 和系统余量：

    共享层 + 专家缓存 + KV + 工作区 + 目标 App + 系统余量 <= 当前可用 RAM

完整权重可留在闪存，按需流入 HTP。HTP 单次映射限制、总 RAM、闪存容量是不同约束；增加分片不能消除带宽瓶颈。预取可隐藏部分 I/O，剩余延迟仍受缓存未命中、计算、同步、KV 和调度制约。投机解码还取决于草稿接受率并增加缓存与权重。

本机历史上 MiniCPM-V 4.7 35B-A3B 确实生成过文本，但准备及首 token 较慢，对应业务保存重开未通过完整核验。它证明大 MoE 能跑，不能证明适合日常默认。Qwen4 35B 的 HOST 分片准备也不等于本机生成。日常控制优先比较点击到有效工具和整项任务耗时，而非总参数量。

更大容量还有新的公开路线。BigMoeOnEdge 通过 llama.cpp 的实际专家路由回调，用有界缓存从闪存读取选中专家，项目 README 报告在一台 12 GB Android 手机上运行 125B（80 GB 文件，2–4 token/s）与 284B（91 GB 文件，约 1 token/s）。这些是项目作者公布的结果，尚未在本机复现。其详细 NPU prefill 测量使用的是 v81，并把 decode 留在 CPU；不能将该结果称为 razr/v79 全程 NPU 性能。它说明更大的本地 MoE 路线值得研究，但当前延迟、储存成本和未完成的 Hepta 工具接入不适合作为日常手机操作的默认方案，本轮未下载这两份巨型权重。[项目与测量](https://github.com/Helldez/BigMoeOnEdge) · [实际接入机制](https://github.com/Helldez/BigMoeOnEdge/blob/main/docs/seam.md) · [NPU prefill 条件](https://github.com/Helldez/BigMoeOnEdge/blob/main/docs/npu-prefill.md)

流式调度应保留原 router 选择：预取未命中的必要专家仍需加载并计算。限制可选专家、跳过专家或将其替换为缓存中的专家属于改变模型行为，不能只报提速而视为原模型同质量。OpenBMB 的 LES 文档明确区分了这两种做法。[LES 技术说明](https://github.com/OpenBMB/MiniCPM-o/blob/main/docs/minicpm_v4dot7_en.md)


## 虚拟屏、主屏任务与登录

仅指定launchDisplayId不能保证独立实例；已有task、singleTask、用户和显示策略都影响启动。[AOSP启动策略](https://source.android.com/docs/core/display/multi_display/activity-launch)

595的BackgroundDisplayBroker实际用PublicOwnGroupFramework.requestedFlags创建业务VD，含OWN_FOCUS、STEAL_TOP_FOCUS_DISABLED、OWN_DISPLAY_GROUP、TRUSTED、DESTROY_CONTENT_ON_REMOVAL和此受限路径的ALWAYS_UNLOCKED。请求常量总值必须为89417；读取的Display flags必须为7040，group与物理0/1不同、IME为HIDE，并持续核对display/user/task/window/目标UID。[E8]

物理baseline的范围有限：它固定display0/1的id、uniqueId、type；power、rotation、geometry等另存为可变观察。源码明确不以这些字段证明focus-window/task/recents absence。已有592原记录的0主/外屏输入与owned cleanup有效，**不能证明没有焦点影响、前台卡顿、GPU/内存争用或耗电**。每次截图动作仍绑定原始图片、当前窗口与新鲜动作前核验。[E3、E8]

这条broker路径需要手机上的su、root UID及ADD_TRUSTED_DISPLAY、ADD_ALWAYS_UNLOCKED_DISPLAY、INTERNAL_SYSTEM_WINDOW权限。595的PublicOwnGroupPolicy.UserState明确要求user0和目标用户在credential device0上的keyguardSecure/deviceSecure/deviceLocked全false；不满足则拒绝。它不是安全凭据锁屏下已验证可用，也不应为让测试通过而改用户锁屏设置。[E8]

工作资料与个人资料的登录、数据、权限独立。user10携程不继承主屏账号；实际查询进入登录页应记录登录阻塞，不能称主屏抢占，也不复制个人凭据。备忘录需说明保存在工作资料实例。当前是已配置设备上的本地能力，不是任意Android手机仅装APK即免配置可用。

## 普通入口、持久化与离开界面

595 Manifest保留exported MainActivity的MAIN/LAUNCHER桌面入口，用户可在主屏界面输入指令并点击开始。BackgroundControlActivity继承同一个Main，使用独立standard Activity/affinity及严格外层VD/intent身份；它是本轮后台测试入口，不是把普通Main移到VD。两者共用beginGeneralTask→GeneralAppSession.startAutomatic/start。[E7]

| 环节 | 手机内实现 | 已验与未验边界 |
| --- | --- | --- |
| 输入/开始 | 同一指令框与按钮捕获owner、模式、预算、runtime generation | 实测通过owned BackgroundControl VD进行；未触主屏补做launcher端到端测试 |
| 推理/工具 | App UID内adapter/worker、私有权重、观察/工具协议和真实回读 | HOST不逐token推理或代选工具；联网App仍依赖自身服务 |
| 业务VD/lease | GeneralAppResource在手机以su -c启动当前APK的BackgroundDisplayBroker，自行生成task/generation/nonce/boot/deadline并create/launch | 普通Main业务代码不要求HOST预造外层VD；特权、辅助功能、工作资料和目标安装身份必须就绪 |
| 离开页面 | Main.onStop移除General UI监听；已捕获任务由App session/FGS保持 | 源码能力不等于已做断USB、切后台或熄屏专项实测 |
| 进程/重启 | 配置可持久保存；FGS只接当前已捕获任务并返回START_NOT_STICKY | 无BOOT_COMPLETED恢复入口，不自动重放旧任务；强杀、重启/USB detach自治未验 |

普通Start在缺模型、辅助功能未连、配置错误、工作资料/安装身份不符、其他任务/worker/权限操作未清或qualification scope未退出时拒绝。UI提供具体阻断/清理提示；关闭“通用任务”进入旧设置路径，不能与General自动选App混淆。Contacts仍是独立只读域；当前是已接通的有界工具/业务协议，不保证任意命令、任意App。[E7]

PersonalMain例外仍限user0、固定App UID、特定Main task及display0或1。当前安装身份与该门匹配；这是重装换UID/其他设备的可移植性限制，不能据此判本机已失效，也不能为后台测试改生产入口门。[E7]

LocalRuntimeConfig.defaults()仅在files/model/runtime-config.json不存在时选Qwen/NPU8192/4；已有v1/v2/v3配置按原值解码。坏配置或未完成设置事务会阻断，不能把构造器默认对象当静默成功回退。普通选择模型先核完整文件、内存和空闲，再事务写入/验证/commit；提交回执明确inference_executed=false、backend_qualified=false。自动/手选目标与预算另有持久选项，删模型前须一并核对。[E5、E7]

### 最后一次恢复与回读

最终恢复不能只看模型字幕。以下六处关键源码已核595→596逐字节相同：Main、GeneralAppPreferences、GeneralAppBudget、LocalRuntimeConfig、LocalModelSettings和ShoppingTransaction。最后应通过当前实际版本的原设置控件保存并回读。[E12]

| 原持久记录 | 必须核实的最终状态 |
| --- | --- |
| files/model/runtime-config.json | model_profile=qwen3.5-4b-q4_0、compute=npu、context_tokens=8192、threads=4 |
| shared_prefs/general-app-ui-v1.xml | enabled=true、automatic_target=true；budget_id必须是明确有效枚举 |
| files/general-app-choice.v1.json | 可留历史手选目标；有效自动模式由automatic_target控制，不删除文件假装恢复 |

预算缺键时源码默认standard_5m_20r（5分钟/20轮）；既有普通UI配置助手明确选择extended_10m_40r（10分钟/40轮），应记录实际选择，不能混写或解释为无限续期。[E12]

收尾先核原空闲/worker/独立域门，再通过当前唯一“通用任务 · 本机模型操作所选工作资料应用”控件恢复General；选择并保存Qwen；在“选择工作资料应用的方式”里选“由本机模型根据指令自动选择”；核“本次后台任务时限”的真实选择。保存完成后回读配置和完整UI。现成RUN_CURRENT_UI.prepare只有profile/app/budget/review阶段，**不会自动打开被nonwarm诊断关闭的General**。不能把仍停在旧诊断、手选Sico或保存未完成的界面交作最终默认。[E12]

任何任务、worker或cleanup未知仍按原门拒绝；不直接写偏好/模型配置或清marker。恢复使用当前版本的新合法设置scope，不把Sico期望的旧scope借给Qwen；fresh帧/焦点、原lease以及原release/absence都保留。此处仅源合同，尚未宣称末次恢复成功。[E12]

模型与broker IPC在手机内。APK没有INTERNET权限，已审本地worker路径不调用云模型fallback；这不能单独证明特权worker的网络隔离。FGS通知无拉起主屏的content/full-screen Intent；服务丢失触发收尾，不构成重启自动恢复保证。权限、root服务、工作资料解锁及模型在断USB/重启后是否仍就绪尚无本轮实测。[E7]

595新增“打开携程后台手动登录”是独立人机入口，绑定user10/Ctrip/owned VD，未接模型自动登录。它不等于离线Agent自动查票已通过。当前会话没有登录、可能注册或同意条款的许可，本轮不操作这些控件，入口本身也不构成授权。[E9]

停止需要原进程真实退出；SDK close、signal已发送或destroyForcibly返回均不能替代waitFor/absence。未知保持未知。Qwen/Mini5冻结比较都是文本路径；AX或OCR不是图像VLM。Sico截图、模型坐标、同一新鲜窗口的动作与目标真实变化是不同环节，无AX画布仍须独立视觉闭环验证。

## 真实业务、未测项与最终保留

### 最近完整消费的592业务

| 模型/目标 | 实际业务结果 | runtime / target / cleanup | 限定结论 |
| --- | --- | --- | --- |
| Qwen，无App名Note | 从目录选NotallyX，创建、保存、返回列表、重开核对通过 | 全通过，worker exit0和外层释放已核 | 592普通业务，不计589的32条、不转标595通过 |
| Mini5，明确Notally目标 | 创建、保存重开通过 | 全通过，正常退出未强制 | 明确目标/确定性路由，不是无目标目录模型路由 |
| Qwen，自动Calc | 清空后731×29，原屏回读21,199 | 全通过，同worker路由/业务与原释放已核 | 真实屏幕结果，不以模型自报数字作证 |
| Qwen，Ctrip guest | 查询进入登录流程，原一次返回后无当前guest results；goal/tool=false | runtime/target/cleanup=true | FLIGHT_LOGIN_RETURN_NO_CURRENT_GUEST_RESULTS保留，额外日历连续性拒绝未放宽 |
| Qwen，小米商城 | 原搜索页变化导致StaleFrame；goal/tool=false | runtime/target/cleanup=true | 查询输入后缺成功搜索提交回执，不是旧数据错误或已证网络故障 |

五例完整consumer、App原件和owner release有固定索引。[E3] 后续Product/视觉源码与HOST回归不改写旧失败；595/596安装或HOST结果不补成新版真实业务通过。

596新增的辅助只读处理只允许首次before_capture同display/task/window缺根节点时完整重取一轮；第二轮root仍缺失就拒，未加入本方594候选的同tuple等待。原4秒初始/15秒总时限/最多两轮未扩。历史笔记扫描增加到8192条并在entry边界检查2秒协作时限，64任务/8结果/16MiB上限不变，UI明确只显示部分历史；不保证全库最新或硬2秒完成。原history HOST端口拒绝所有正文proof，既有12例/254检查不等于真实正文已验证。原593失败保留。[E11]

旧Budget36的唯一失败是错误码/时序断言不兼容：原case的deadline=1350、clock=1201，仅剩149ms；旧断言期望下一次读取耗尽并返回WORKFLOW_DEADLINE，当前await要求读取前余量>1000ms，因此提前返回PRODUCT_SEARCH_WORKFLOW_TRANSITION_DEADLINE，editor capture为0、没有追加输入。这不是仍未修复的超预算执行；原35/36与失败原件不改，不计作新PASS。它与582真实商品数据错误、592 StaleFrame业务失败分开保留。[E13]

61包库存是53业务加8辅助。safe8/prior4/Contacts等未取得当前完整实测的仍待执行；早期47项PLAN是历史排程，当时全为NOT_RUN，不能称47通过。首页生命周期/读取与完整业务分列；辅助只读按钮失败不直接当普通General失败。需账号、硬件权限或发送/下单/支付效果的保留明确条件，测试仍限所属后台VD。

购物预览、商品读取和真实下单分开。**现有GeneralAppShoppingTransaction已经实现一次性真实交易协议**：明确订单意图、逐项校对具体条款、原用户确认、持久claim、新鲜完整checkout、一次提交，以及进入UNKNOWN后不自动重试。当前缺的是已实际观察的商家/SKU/数量/收货/金额等完整checkout字段、通向该确认阶段的准备衔接、具体订单授权与提交后实机核验；不能猜字段或另造确认系统。旧预览仍禁止提交，支付宝支付不能解释为未付款提交；两次匹配的新订单/未付款证据等原结果门保留，HOST提示或资格不等于已经下单。[E12]

当前保留Qwen4B、已真通过Mini5和待验Sico2B，不让所有实验模型自动成为永久keeper。最终按已验路线保留正式源码、可复建依赖、安装对应APK、采用模型各一份及必要原验收/失败记录。退役模型前核当前持久配置、任务选项、原lease、完整占用FD/maps与默认回读，由唯一Phone actor沿原合同执行。

旧缓存、重复源码/构建和历史APK仅在当前读集/活跃映射检查后清理；receipt提到路径不要求永久保留整树。工作资料owner、工具服务和用户数据不是实验垃圾。已删除allocated、原已缺失释放0、待删除分别记账。本次文档更新0删除、0导入、0新推理。


## 公开证据索引

这是固定596源码快照的公开投影。完整手机原始记录、私有测试语料、设备标识、任务正文和签名材料不随源码分发。原始证据经过字节绑定核对；公开构建只复建应用Java/DEX、资源和明确列出的本地运行库，不重跑手机业务。

| 标记 | 证据范围 | 公开交付位置 |
| --- | --- | --- |
| E1、E5、E10 | 595历史安装与596原安装/源码/控制器检查点；当前状态不推定长期不变 | 当前目录的 STATUS.md 与 PUBLIC-VERIFICATION596.json |
| E2 | 固定589的32条输出比较；不转标596手机验收 | STATUS.md 的分版本结果表；私有语料不公开 |
| E3、E4 | 592五项普通业务结果及Sico两资产完整性核验 | STATUS.md 的历史结果与视觉边界 |
| E6 | 原Qwen后端初始化/层放置日志；不是PMU/功耗证据 | 本文的Hexagon与内存说明；私有运行日志不公开 |
| E7、E8、E9、E12 | 普通Main/后台入口、任务/显示归属、手动登录、配置/预算与交易合同 | source/src 与源码清单 PUBLIC-SOURCE-MANIFEST.json |
| E11 | 596三Java变化与原选择性HOST资格 | 本文的版本限定、STATUS.md；公开回归入口仅使用作者构造输入 |
| E13 | 旧Budget35/36历史错误码/时序断言不兼容，保持原失败 | STATUS.md 的历史失败边界；不改标新PASS |

当前手机验收与代码复建是两条记录。596源码的实际公开编译结果由 PUBLIC-BUILD-RESULT596.json 记录；未完成的596停止、视觉、购物、只读或离线自治验收继续标为待验。模型最终默认仍以最后一次实际设置保存和回读为准。
