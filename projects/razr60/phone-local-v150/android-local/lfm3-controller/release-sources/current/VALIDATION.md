# Hepta 588 历史验收状态

本节固定公开源码 588 及已实际发生的同版结果，不宣称设备当前仍为 588。完整 owner 构建、限定 HOST 资格、原证书签名、保留数据升级与一次独立公开重建都有原件；本次只补已有手机记录的文档，不重新构建、签名或运行测试。后续安装及业务应另按真实版本记录。

| 范围 | 实际证据与边界 |
| --- | --- |
| 完整生产构建 | 1,895 输入 / 550 Java / 2,472 类；完整 JAR 7,334,771 B |
| Native | 73 件：72 件保留，文本 worker 重编为 1d70128e…；原源码锁 40 输入全公开 |
| 原完整 JAR force / UI | 14 案 37 检查 / 7 案 13 检查；HOST 证据，不冒手机 force |
| Calendar | 原 22 案 197 检查、新 fresh-read 30 案 370 检查、reader 39 案 75 检查 |
| 非动作拒绝 | 1 案 7 检查；原动作权限未由错误状态扩展 |
| Native 原资格 | 原 12 案 114 检查按准确来源继承；本次没有重跑 |
| 资格历史失败 | 原 calendar 首容器失败保留；其中原 22 案完成，不把整个失败容器写成 PASS |
| 完整 class 继承 | 2,397 件同字节、74 修改、1 新增；仅同字节部分保留原资格 |
| 公开重建 | 原八步全部 exit 0；完整 JAR/类/DEX/资源、94 共用 runtime 与 owner 相同 |
| 原证书签名 | 七标准命令成功、一次签名；公开 unsigned 未签未装 |
| 实际 588 安装 | 从真实 586 保留数据升级 588；原配置/模型/历史/三阶段完整归档保持 |
| Qwen Notes | 一次模型决策、五个 typed 子动作；保存、列表重开与精确读回，物理输入 0 |
| Qwen 模型正常退出 | 后补的 App/native/generation 三原件已完整联结；App Process exit 0、SDK destroy/deinit 0、三次完整空读，TERM/KILL 均 0 |
| Mini15 Notes | 一次模型决策、五个 typed 子动作；保存与重开读回、Process exit 0、三次 generation 空读及内外层退出通过 |
| 计算器 | 两次同 worker 模型请求、八个按键动作、588 原任务的可见结果 21,199；业务通过，App 清理摘要有效；原外层 release 与连续两次显示、任务和 helper 缺席已独立核验；完整模型 close/generation 仍单列待补 |
| 携程 | 表单及 2027-01-20 日期读回、查询接受后遇 AUTH；没有航班票价成功，最终“返回”未尝试；内外层退出有原件 |
| 32 请求 ABBA | 尚未启动模型请求；HOST 绑定及 Start 前拒绝不计得分，没有赢家 |
| 独立取消与主屏性能 | 未宣称初始化/生成中取消、热/jank、拔 USB 或主屏人工并发通过 |
| HOST 清理 | 旧 public587 五组实际删除 2,572 件、293,657,291 逻辑字节；同期可用空间减少 211,468,288 字节，不声称净腾出空间；手机模型未删 |

[HOST 原资格](HOST-VALIDATION.json) · [签名](SIGNING588-FACTS.json) · [安装](INSTALLATION588-FACTS.json) · [Qwen 独立原件](PHONE588-NOTES-FACTS.json) · [同版手机汇总](PHONE588-ACCEPTANCE-FACTS.json) · [清理](HOST-GENERATED-CLEANUP-FACTS.json) · [公开重建](PUBLIC-BUILD-COMPARISON.json)

Qwen 的 native session terminal 写在进程退出之前，其自身未观察到退出的字段没有被改写；App 的原 held Process 随后提供独立 exit 0。generation 的空读证明限于已绑定的 SDK generation，不扩大为所有逃逸 session 或当前整机空闲。正常退出样本不证明 force/取消已经执行。

原安装中的 135 条返回 40 是原 optional-private 缺席合同，stdout/stderr 均空；不能说所有 Phone 命令都 exit 0。九条关键身份/安装命令成功与完整安装通过单独成立。各 HOST 组沿原作用域记账，不相加为去重总数。

以下旧版本原发布文字完整保留，其中“当前/本版”只指相应历史版本。587 实际未安装，不能把 588 的安装或业务移给 587；586 Notes 正常退出失败与恢复成功的原事实文件逐字保留。

---

# Hepta 587 验收状态

587 完整 owner 构建、当前受影响 HOST 资格和一次独立公开八步重建已通过。原证书一次签名已实际通过；手机安装及本版业务与取消验收仍待真实回执。每组保留自己的计数，不相加为去重总数；公开收尾没有再次执行业务测试。

| 范围 | 当前实际证据与边界 |
| --- | --- |
| 完整生产构建 | 1,895 输入 / 551 Java / 2,474 类；完整 JAR 7,338,728 B |
| Native | 73 件中 72 件保留，文本 runner 重编；未改其它 worker/SDK |
| direct force native | 原 12 案 / 87 检查，最终 source 上受控 HOST 子进程，不等于 Android |
| READY/Stop/receipt Java | 原 41 案 / 94 检查，真实完整 587 JAR，无 production overlay |
| 正常终态 `_exit` | 原 12 场景，fake SDK/model，不是 vendor 故障现场复现 |
| Calendar child-final | Java 37 案 / 329 检查、paired consumer 64 案，原失败保留 |
| 可选 direct-force receipt | Java 3 案 / 6 检查、Python consumer 7 案；原退出与 generation 清理仍必需 |
| HOST 聚合 | qualification-r3 真 PASS；r1/r2 元数据/读取失败保留，不算新测试 |
| 公开重建 | 八步 exit 0；完整 JAR/类/DEX/资源、94 共用 runtime 与 owner 相同 |
| 公开准备历史失败 | 第一轮投影在输出前因遗漏 native 输入停止；成功投影补齐，旧记录保留 |
| 587 原证书签名 | 一次签名、七个标准命令成功，原 payload 保持；public unsigned 未签名 |
| 587 安装、Phone | pending，不以 HOST、签名或公开构建代替 |
| 主屏体验 | 没有本版人工并发/jank/热/断 USB 现场结论 |

详情见 [HOST-VALIDATION.json](HOST-VALIDATION.json)、[构建比较](PUBLIC-BUILD-COMPARISON.json)、[测试说明](tests/README.md)。586 Notes 业务完成、正常退出失败与后续定向恢复成功继续以 [PHONE586-NOTES-EXIT-FACTS.json](PHONE586-NOTES-EXIT-FACTS.json) 原文件为准，该文件逐字保留。

以下原发布记录保持全文；其中“本版/当前”均指相应历史版本。

---

# Hepta 586 验收状态

本版完整 owner 构建、完整 HOST 资格聚合和原证书一次签名已有真实通过原件。独立公开构建单独执行与记账；原证书签名的 586 已从实际 585 成功保留数据升级，当前模型和配置、用户设置与无障碍、历史和完整归档均保持，主屏及外屏输入为零。[本次安装事实](INSTALLATION586-FACTS.json)。本版 Phone 业务仍在验收。下面历史版本的 PASS 不迁移到 586。

| 范围 | 已有原件 / 本轮边界 |
| --- | --- |
| 完整 586 owner 构建 | 550 件生产 Java，2,471 类，73 native；完整构建通过 |
| 完整 HOST 资格 | qualification-r5 真实聚合通过；按实际叶分组记账，旧失败保留，不汇造去重总数 |
| Contacts Group / retained absence | 原 21 案 / 9,102 检查及新增 20 案 / 275 检查在完整 586 JAR 上通过；另有 1,635 authored fixture 检查，不重复算独立案 |
| Contacts App cleanup consumer | 原 9 案，3 正 / 6 负；生产类来自同一完整 JAR，无 overlay |
| DeviceShield 窗口收敛 | 原核心 12 案 / 38 检查、paired reader 3 案通过；没有 Android 截图或真实窗口切换执行 |
| 原证书签名 | 一次 signer、七个标准命令成功；payload 未变、无 INTERNET；私有签名 APK 与公开 unsigned 分开 |
| 公开重建 | 本次原八步全部 exit 0；完整 JAR、2,471 类、DEX、资源及 94 项共用载荷相等；第95项是授权 synthetic 语料，整包差异已逐项核对 |
| 历史手机业务 | 579 Note / Calculator 及后续 582 Notes Qwen / Mini 分版本保留；Product 数据错误、Ctrip 认证停止及 DeviceShield 观测拒绝保持失败 |
| 586 实际安装 | 原证书签名包从实际 585 升级通过；安装后完整 APK 身份、模型/配置与用户数据保留均核实 |
| 本版 Phone 业务 / 32 请求基准 | 正在验收，未把安装或 HOST 资格计为业务通过 |
| 主屏体验与独立运行 | 没有本版 jank、热、主屏人工并行操作或拔 USB 现场结论；零物理输入不等于零资源影响 |

详细小件见 HOST-VALIDATION.json、SIGNING586-FACTS.json、HISTORICAL-BUSINESS-SUMMARY.json 和 tests/README.md。公开 tests 只含既有测试源；私有 raw fixture、账号/AX/截图、benchmark corpus 和 gold 不分发。本轮没有再次执行业务 HOST 测试，也没有把失败旧记录改写成成功。

## 保留的原发布记录（历史版本，不代表 586）

# Hepta 581 revision 3 构建与验收

## 当前状态

最终 581 owner 完整构建、当前受影响 JAR 检查、原证书单次签名和独立公开重建均通过。手机最后核实版本为 579；本次发布没有安装 581，也没有将旧版本的业务结果转计为 581。

| 项目 | 当前 581 结果 |
| --- | --- |
| 完整输入 / 生产 Java / 应用类 | 1,884 / 543 / 2,442 |
| 公开源码 | 744 件；743 件逐字 owner，另 1 件为显式路径适配的 native producer |
| 完整 JAR | 7,219,388 B；c5177947c56fb7f7d003e90a5941de64113b106fedc7c60380eec565a4cac593 |
| owner 签名 APK | 80,326,735 B；989851141864c3ba6adc928515395c4a75878ed87b1086999c1f58c5be050ca8 |
| 公开未签名 APK | 80,070,131 B；05701a59af09224674aab7d2e2b8434cccccbd9838d9a216eb63dd2deca92bf7 |
| native / runtime | 73 / 94；原 71 个 native 保持，加 2 个 passive 成员 |
| 独立构建 | 原八步仅执行一次，所有步骤 exit 0，完整 JAR 与 owner 逐字相等 |
| Phone 581 安装与业务 | 尚未执行 |

实际当前 JAR 的通讯录检查为 66 个 Java 用例、913 项检查；配套 Python 为 18 例、36 检查。历史诊断组实际执行 root 16/184、peer 96 项及 combined 30/271，各组并列记录，不跨组去重或相加为唯一用例数。六个未变化组按实际 class 字节继承；原注册组 29/221 单列。旧预算 36 例中 35 例通过、1 例失败的原记录保留，没有改写为历史全部通过。[HOST 事实](HOST-VALIDATION.json)

相对已安装 579 为 26 修改、9 新增、0 删除；本次直接构建母本为尚未安装的 581 revision 2，其上新增九件通讯录生产修复。当前源、历史部署版本和直接源码母本分别记录。[源码来源](SOURCE-PROVENANCE.json)

公开 unsigned APK 的 99 个成员中，98 个共同 payload 与 owner 一致；构建身份有意不同，三件旧私有资格资产排除。ZIP 容器元数据也不同。原 javac 子日志保留 349 字节 deprecated/unchecked 提示；它与外层 stderr 0 分开报告。[完整比较](PUBLIC-BUILD-COMPARISON.json)

下一阶段依次完成原通讯录恢复、精确模型清理、保留数据升级、同版后台 App 回归和主屏性能测试。53 项清单已经形成，尚未计为 53 项通过。

---

# 579 历史构建与验收记录

## 当前检查点

579完整生产构建、HOST资格、独立公开重建和原证书签名均已通过。**原owner已完成从实际570到579的正常升级，安装后身份为0.579.0-local-bg-litert**。本版 Notally 的一项本地模型创建、保存、列表重开及精确读回，以及计算器 123+456 的本地模型调用、真实 App 结果核验及退出均已通过；其余手机业务继续逐项核验。[签名事实](SIGNING579-FACTS.json) · [安装事实](INSTALLATION579-FACTS.json)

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

## 579 Calculator 当前版实机结果

同一实际 579 APK 使用 Qwen3.5-4B Q4_0 / HTP0 NPU / 8192 / 手机 CPU 侧 4 线程完成 123+456。目标应用由明确指令确定，路由模型请求为 0；业务模型请求为 1。9 个接受的工具子动作依次清空、输入 123+456 并按等号。答案未被直接写入结果框。完整当前 AX 同时包含表达式 123+456 和结果 579，并经独立算术核对。模型没有声称最终完成，业务通过来自工具工作流及当前 App 读回。[原件摘要](CALCULATOR579-QWEN-FACTS.json)

62 件原始文件身份全部核实，模型 worker exit 0、App 后台显示清理及外层释放分别通过；物理主屏和外屏输入均为 0。清理阶段只检查资源，其 business.goal_verified=false 表示该阶段未重复评估业务；独立业务成功记录完整保留。

这个单样本资源建立至最终 AX 为 27.661 秒；App 模型请求 15.948 秒、native 请求 15.918957 秒。完整模型 hash 为 3.619504 秒，create 为 6.976643 秒，generate 为 4.728919 秒。生成阶段首 token 为 1,109.057 毫秒，输入/输出为 955/53 token，SDK decode 为 14.6352845665 token/s。以上不是受控冷/热缓存对比，也没有证明拔 USB、主屏无卡顿或全部 App 已通过。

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
| 579 Calculator | 一次本地 Qwen 决策、9 个工具子动作；123+456 的当前 AX 结果为 579；模型、App 和外层退出通过 |
| 579 商品 | 接受 3 个输入；12 次结果观察均为同一加载页，未取得名称、价格和详情证明；任务资源退出 |
| 579 携程 | 日期选择与查询后遇本机号码登录页，原识别未覆盖；后续页面变化拒绝旧动作并最终耗尽预算；App 和外层资源退出 |

历史四任务见 [PHONE558-BUSINESS-FACTS.json](PHONE558-BUSINESS-FACTS.json)，单次 Note 计时见 [NOTE558-QWEN-FACTS.json](NOTE558-QWEN-FACTS.json)。这些结果不转记为 579 成功。

## 携程与主屏任务

Android 依据 launchMode、intent flags、task affinity 和 display options 选择任务；指定显示也可能迁移已有任务。[AOSP 启动策略](https://source.android.com/docs/core/display/multi_display/activity-launch) · [任务栈](https://developer.android.com/guide/components/activities/tasks-and-back-stack)

当前 known 携程在 General 路径仍为 ProfileTarget，使用 --profile-target 和 currentTargetHistory；不是 additional ExplicitProfileTarget。requireForeign 仅在目标用户相同的行中检查目标 UID/包名。完整、无关的 user0/UID<100000/display0或1 物理行按原规则处理，不因同包名自动拒绝。

真实 557/558 携程失败分别为认证、日期重观察。566 Note 的 PUBLIC_HISTORY_PROTECTED_CHANGED 属于另一任务，缺失 task558 的原身份未确认，不能写成携程或 InCall。

579 的完整原件显示，本机号码登录页包含未注册号码将自动注册的说明。登录或注册需要相应账号授权；识别到认证要求本身不授权点击。返回后的 22 组观察与输入前重观察保持目标身份，但推荐内容及节点编号改变，完整页面指纹因此不相同。原表单相同不能用于给旧动作重新授予输入权限。

新航班验收须核对路线、完整日期、单程、人数、舱等、真实航班卡、票价，以及主屏边界和清理。工作资料登录及服务端条件按实际页面报告。

## App 范围、性能与清理

当前保存的成功完整目录读取包含 434 个安装包和 62 个启动入口，53 项目标清单已逐包与该目录对应。目录出现证明安装和入口存在，业务成功仍需逐项验证。目录原件为 116,756 字节，SHA-256 为 3b39e0028af6567cc248365e38196a5194767d0f316c4938eb18a24faf7aabab。

完整业务、单字段读取、只读首页与目录出现分开计数。媒体入口限已确认的目录或非播放元数据范围。

每个真实任务分别记录物理显示输入、目标用户/UID/任务/显示、业务读回、模型退出、内层清理及外层释放。物理输入为零不足以证明 FPS、温度或响应时间无变化。主屏 FPS、逐算子 PMU、受控冷/热缓存、拔 USB 和重启续作需各自实测。

最终删除模型前核对同一实际安装、当前所选模型、完整 hash/stat 及活动 FD/maps；源码与构建依赖先形成最终保留集。当前一批 HOST 中间产物已实际删除 14,498 件、622,111,440 字节逻辑内容；另一批已删除唯一旧 Gemma 权重一件、2,481,831,936 字节。两批合计 14,499 件、3,103,943,376 字节逻辑内容，未把此前已不存在的候选计入，也未声称文件系统净增量。最终 HOST 清理仍未完成。手机完整模型库存为 75 件、30,709,694,737 字节，保留 Qwen 一件；74 件未选中候选为 28,126,473,329 字节。原占用检查有一次不完整 FD stat 读取，不能据此执行删除。手机最终模型删除未执行，候选大小不算已回收空间。[清理事实](CLEANUP579-PROGRESS-FACTS.json)
