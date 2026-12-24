# Hepta 579 构建与验收记录

## 当前检查点

579完整生产构建、HOST资格、独立公开重建和原证书签名均已通过。**原owner已完成从实际570到579的正常升级，安装后身份为0.579.0-local-bg-litert**。本版 Notally 的一项本地模型创建、保存、列表重开及精确读回已通过；其余手机业务继续逐项核验。[签名事实](SIGNING579-FACTS.json) · [安装事实](INSTALLATION579-FACTS.json)

历史 570 控制器已发布，其原记录明确 business_tested=false、actual_global_idle_proved=false。另一次保存的 570 后台控制页会话在 Start 前释放，没有执行航班业务。发布、安装、任务成功和资源退出分别核对。[机器状态](STATUS.json)

## 579实际正常升级

安装的是原owner签名APK：80,261,024 B / `6062b6018548c32d69f8aedd2d2a508c782a6c48bd58a2ea6c0b51e561a89128`。本目录独立重建的公开unsigned APK未签名、未安装；两种产物分别记录。

原正常升级作业退出码为0，输出完整持久化。锁内准入、一次安装claim、包管理器成功与安装后完整APK身份均通过。Qwen NPU配置保持8192上下文和手机CPU侧4线程；选中模型完整SHA/stat、用户设置、两用户无障碍状态、历史记录和已消费claim均保持。三阶段完整归档均为31,877文件、3,839目录且内容相等，物理主屏及外屏输入均为0。安装过程未执行模型推理或手机业务测试。

原安装事件每用户检查八个marker，未另采集explicit-agent marker或Contacts完整服务census。此历史事件不追写为九域，也不证明下一任务开始时仍空闲。后续控制器的新鲜准入补充独立核验；安装通过不替代同版业务、资源清理或性能验收。

## 完整构建

| 项目 | 579 原件 |
| --- | --- |
| 完整源输入 / 生产 Java / 应用类 | 1,875 / 542 / 2,434 |
| Source manifest | 347,969 B；2edb262d85e5a768c8fc4195cf8ff434dbb3332cc898c565911e2432604927ba |
| 生产 JAR | 7,184,001 B；cbff4116128e15a132198e784c53778d1af924887aceea6a2cf41ea13b41a1c4 |
| 未签名生产 APK | 80,245,354 B；64fe0585873aca00a69d4c9f21e993d5512e04acc1f08ad90ab2426c04cc388b |
| native | 71 件，与 570、566 逐字相同 |
| INTERNET 权限 | Manifest 不含 |
| 编译 | 完整源码，无生产类覆盖 |

相对 570，仅版本清单及 PublicDormantRecentRead、GeneralAppNoteFields、NotesOwnerIntent 三件 Java 变化，产生五个变化类；其余 2,429 类逐字相同。570 的 Fence、Calendar、MainActivity、Contacts 和 Product 改动保留。

公开投影含 735 件文本、全部 542 件生产 Java。原八步独立构建通过，完整 JAR 与生产 JAR 逐字相同；DEX、资源、92 个 runtime 成员及 71 个 native 成员匹配。公开未签 APK 为 80,004,265 B / b9bd68a4e2fac1ff09700380f0f76d92f54a6f2f19c394288856fdaa4fdd9c7b。它排除三份私有资格资产并使用公共身份，不等于原签名 APK。[原构建结果](PUBLIC-BUILD-RESULT.json)

## 本版实际 HOST 执行

正式资格原件为 153,242 B / 37dece12c1f7c7243714ad04bfe024d5792ad3e6d0721eaf714d3fd49b763b18。枚举 **812 次 Java 用例执行、6,035 项组内检查**，未做跨组去重；retained-physical 另列，不计入该次数。继承资格不当作本版新执行。

| 组 | 实际枚举 |
| --- | --- |
| 备忘录字段 | 201 例、3,946 检查：137 原例＋64 新例 |
| Typed 工具 | 200 例 |
| 后台五个已枚举组 | 373 例、1,026 检查；六组均通过，retained-physical 未计数 |
| Action | 38 例 |
| 备忘录原现场输入 | 13 检查另列，不造用例数 |
| 后台选定任务子组 | 50 例、222 检查，已包含于后台总数：41 边界＋4 现场入口＋5 foreign |

原 570 完整 JAR 的最小重放真实复现 PHYSICAL_OMITTED_VISIBLE_TYPE：四入口 harness 在首项中止，其余三项未执行；五项 foreign 原失败也保留。579 对应四入口实际 4/72 通过、foreign 实际 5/29 通过，CodeSource 均为完整生产 JAR。

新增备忘录解析完整消费原指令，保留精确标题/正文范围和标点。页面或模型输出不补出权限；原全局 Notes parser、目标选择、会话、输入时效和清理规则保留。

历史预算 35/36 拒例与新分阶段读取的差异保留原失败，不计为通过。旧聚合计数错误也未改写；实际叶结果与正式资格分别保存。

## 控制器准入补充

实际 C570 缺少无条件 explicit-agent 活动 marker 读取。其历史安装准入只有八个 marker，未含 Contacts 完整 service census；原历史记录保持原貌。

570 原源上的 19 行补丁仅修改 app_observation，使用原 private-script/parse-private 读取，让原 require_idle 拒绝任何存在的 explicit-agent marker。其它函数和另外 27 件源逐字保持。原 8 例、7 拒绝实际通过，包括空文件、非 JSON、错误 UID、硬链接、未知缺席及读取错误。

完整九域准入已在独立候选中接在原 canonical 锁内、原 helper 首次创建前，直接复用固定共享解析器。实际 HOST 接点资格为 7 例通过：1 项完整空闲到达原创建边界，6 项拒绝覆盖丢 marker 但 Contacts 服务仍运行、用户 10 explicit-agent 活跃、服务输出残缺、RecoveryMain 残留、helper 已存在及原期限过期。夹具拦截所有 helper 效应；没有访问手机。原 33＋20 项共享解析器资格保持原计数，未重跑或计入这 7 项。

全闲置检查不用于已有自有 helper 的观察/Start。原 main/Phone/Start/release/once/lease 和其余 27 件源保持。579 控制器及监督器已完成原 factory 的绑定、校验和发布；发布作业退出码为 0，输出完整持久化，手机动作数为 0。发布结果与两份 DELIVERY 的完整摘要固定在 [STATUS.json](STATUS.json)。最新 r3 保留九域准入，补充正常服务字段的 timeout 分词修复及已资格核验的 Note 字面值读取；原 8 项加载检查和原 UI loader 通过。发布自身只证明 HOST 装配，手机 Note 的成功由下面的原任务证据独立证明。原八域安装事实保持不变。

## 579 Notally 当前版实机结果

原安装 APK SHA 为 `6062b6018548c32d69f8aedd2d2a508c782a6c48bd58a2ea6c0b51e561a89128`。同一原任务使用 Qwen3.5-4B Q4_0 / NPU / 8192 / 手机 CPU 侧 4 线程，收据解析设备为 HTP0，未启用自动 CPU 回退，也未使用外部模型。模型一次提出备忘录工具调用，5 个子动作完成创建、两字段输入、离开编辑器和重开；两次完整 AX 观察精确核对标题、正文和标点。独立业务证明通过时模型没有声称最终完成，结果并非采用模型口述。

旧 HOST 读取仅接受特定引号形式，曾拒绝这条已被实际 App 支持的自然语言原指令。补充读取完整消费原指令并比较精确字面值，复用原 task 的 29 件完整输入及元数据；未重新执行模型、手机动作或重建丢失内容，旧失败结果保留。随后模型 worker exit 0、owned App live/recents 缺席及外层释放分别通过。原测试标题中的历史版本字样不参与 APK 身份判断。[原件摘要](NOTE579-QWEN-FACTS.json)

该单样本资源建立至最终核对为 29.711 秒；App 模型请求 18.764 秒，模型 create 9.029075 秒、generate 2.010905 秒。生成阶段首 token 为 504.358 毫秒，SDK decode 为 16.3543407 token/s；这些指标定义不同。未采集独立逐算子 PMU、拔 USB 或主屏 frame/jank 实验，不能由物理输入为 0 推出主屏性能零影响。

## 手机结果按版本保留

| 原件 | 真实结果 |
| --- | --- |
| 558 Qwen Note | 保存、离开、列表唯一重开、标题正文逐字读回成功；资源与外层释放 |
| 558 Calculator | 当前结果框 731×29＝21,199，独立核验成功 |
| 558 商品 | 三个 typed 输入在时效内接受，随后 12 次总观察用尽；详情未完成 |
| 558 携程 | 到达后台 VD357，日期重观察限制处停止，查询未接受 |
| 557 携程 | 到达后台 VD339，接受查询后遇认证要求 |
| 566 Note | 原任务失败；后续恢复清理单独核实 |
| 570 控制页 | Start 前释放，无航班业务 |
| 579 正常升级 | 原owner签名APK从570升级通过；配置、选中模型、用户数据与完整归档保持；公开unsigned包未安装 |
| 579 Notally | 一次本地 Qwen 决策、5 个工具子动作；保存、离开、唯一重开、标题正文逐字核对及模型/App/外层退出通过 |
| 579 携程 | 已进入日期页面；最终预算不足，未取得完整航班查询证明；App 和外层资源清理通过 |

历史四任务见 [PHONE558-BUSINESS-FACTS.json](PHONE558-BUSINESS-FACTS.json)，单次 Note 计时见 [NOTE558-QWEN-FACTS.json](NOTE558-QWEN-FACTS.json)。这些结果不转记为 579 成功。

## 携程与主屏任务

Android 依据 launchMode、intent flags、task affinity 和 display options 选择任务；指定显示也可能迁移已有任务。[AOSP 启动策略](https://source.android.com/docs/core/display/multi_display/activity-launch) · [任务栈](https://developer.android.com/guide/components/activities/tasks-and-back-stack)

当前 known 携程在 General 路径仍为 ProfileTarget，使用 --profile-target 和 currentTargetHistory；不是 additional ExplicitProfileTarget。requireForeign 仅在目标用户相同的行中检查目标 UID/包名。完整、无关的 user0/UID<100000/display0或1 物理行按原规则处理，不因同包名自动拒绝。

真实 557/558 携程失败分别为认证、日期重观察。566 Note 的 PUBLIC_HISTORY_PROTECTED_CHANGED 属于另一任务，缺失 task558 的原身份未确认，不能写成携程或 InCall。

新航班验收须核对路线、完整日期、单程、人数、舱等、真实航班卡、票价，以及主屏边界和清理。工作资料登录及服务端条件按实际页面报告。

## App 范围、性能与清理

历史 UI 目录有 53 个目标。后续已保存 PM 读取覆盖 53 个包、54 个 launcher 组件；相机有两个。它来自整体失败库存作业的已完成部分，不是当前完整库存或空闲证明。

完整业务、单字段读取、只读首页与目录出现分开计数。媒体入口限已确认的目录或非播放元数据范围。

每个真实任务分别记录物理显示输入、目标用户/UID/任务/显示、业务读回、模型退出、内层清理及外层释放。物理输入为零不足以证明 FPS、温度或响应时间无变化。主屏 FPS、逐算子 PMU、受控冷/热缓存、拔 USB 和重启续作需各自实测。

最终删除模型前核对同一实际安装、当前所选模型、完整 hash/stat 及活动 FD/maps；源码与构建依赖先形成最终保留集。候选大小不算已回收空间，此检查点未声称最终模型清理已执行。
