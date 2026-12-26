# Hepta 588 构建、安装与待验状态

> 历史快照：588 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

## 588 当前资格

完整 owner 源集 1,895 件、550 Java、2,472 类已经构建；原证书一次签名、从 586 保数据安装均已通过。公开 App 构建独立执行原八步，完整 JAR 与 owner 全字节同；公开 unsigned 未签装且与私有 APK 分别记账。

| 资格域 | 原实际结果 | 范围 |
|---|---|---|
| 原日历 | 22 cases / 197 checks | 完整 588 JAR |
| 日历完整重读 | 30 / 370 | 完整 588 JAR，真实 action 实参 |
| 成对 reader | 39 / 75 | 原 reader 与完整 588 Java 配对 |
| force/native → Java | 14 / 37 | 完整 588 JAR，原真实 native 回执输入 |
| 恢复 UI | 7 / 13 | 完整 588 JAR |
| 原 native | 12 / 114 | 已完成结果继承，本次未重跑 |

各组不相加为唯一案例总数。最初 authored 日历 fixture 的错误 action 实参失败保留，之后仅修实参；非 ACTION 拒绝门保持。同伴原 22/239 fixture 属其历史候选，公开只同步两个反射名称，没有把旧结果改标签。

[HOST-QUALIFICATION588.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HOST-QUALIFICATION588.json) · [PUBLIC-BUILD-RESULT588.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT588.json) · [PUBLIC-BUILD-COMPARISON588.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON588.json) · [INSTALLATION588-FACTS.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/INSTALLATION588-FACTS.json)

588 新业务、日历收敛、模型回收、首页及断线体验仍待验，完整业务 PASS 为 0。安装中的 idle 证明仅属于原安装时段。下列历史业务、失败和清理原件保留各自版本。

## 以下为 586 及更早版本的保留记录

本版完整 owner 构建、完整 HOST 资格聚合和原证书一次签名已有真实通过原件。独立公开构建单独执行与记账；原证书签名的 586 已从实际 585 成功保留数据升级，当前模型和配置、用户设置与无障碍、历史和完整归档均保持，主屏及外屏输入为零。[本次安装事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/INSTALLATION586-FACTS.json)。本版 Phone 业务仍在验收。下面历史版本的 PASS 不迁移到 586。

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
| 586 携程已收录业务 | 1 例失败、0 个完整 PASS；两轮模型、一次航班入口点击，日历最终读取拒绝；日期输入 0、查询未提交，内部与自身外层清理完成 |
| 586 Notes 原业务与退出 | 1 次 Qwen 请求、5 个接受的工具输入，保存/列表/唯一重开精确读回和业务目标已核实；内部 App 资源已释放，原模型 worker 在只读诊断时仍活，整体退出未闭合，不计完整 PASS |
| 主屏体验与独立运行 | 没有本版 jank、热、主屏人工并行操作或拔 USB 现场结论；零物理输入不等于零资源影响 |

详细小件见 HOST-VALIDATION.json、SIGNING586-FACTS.json、HISTORICAL-BUSINESS-SUMMARY.json 和 tests/README.md。公开 tests 只含既有测试源；私有 raw fixture、账号/AX/截图、benchmark corpus 和 gold 不分发。本轮没有再次执行业务 HOST 测试，也没有把失败旧记录改写成成功。

该携程结果使用原已发布 C586；后来新增的 Mini73 HOST metadata/容量修订另有发布原件，APK 未变。早一轮 Notes 创建被外部 HOST 锁拒绝，未进入 Phone；随后独立 Notes 已实际 Start 一次；后续补取的原 General/资源终态确认 1 次模型请求、5 个工具输入及完整保存、列表重开精确读回，goal/tool 均为 true。原 active-only 投影不覆盖该业务事实。内部资源已释放，但两次有限 Stop 后仍为 CLEANUP_UNKNOWN，限定只读诊断确认原模型 worker 仍存活，外层尚未正式释放。原 App/native 回执已取得，NPU warm worker 退出链正在诊断和准备修复，当前不计完整 PASS。完整失败阶段、清理边界与引用见 [PHONE-RESULTS.md](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md)。本方 4,924 叶 HOST 清理在 [STATUS.json](STATUS.json) 单列，不加入另一接续的累计清理数。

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

公开 unsigned APK 的 99 个成员中，98 个共同 payload 与 owner 一致；构建身份有意不同，三件旧私有资格资产排除。ZIP 容器元数据也不同。原 javac 子日志保留 349 字节 deprecated/unchecked 提示；它与外层 stderr 0 分开报告。[完整比较](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON.json)

下一阶段依次完成原通讯录恢复、精确模型清理、保留数据升级、同版后台 App 回归和主屏性能测试。53 项清单已经形成，尚未计为 53 项通过。

---

# 579 历史构建与验收记录

## 当前检查点

579完整生产构建、HOST资格、独立公开重建和原证书签名均已通过。**原owner已完成从实际570到579的正常升级，安装后身份为0.579.0-local-bg-litert**。本版 Notally 的一项本地模型创建、保存、列表重开及精确读回，以及计算器 123+456 的本地模型调用、真实 App 结果核验及退出均已通过；其余手机业务继续逐项核验。[签名事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/SIGNING579-FACTS.json) · [安装事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/INSTALLATION579-FACTS.json)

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

公开投影含 735 件文本、全部 542 件生产 Java。原八步独立构建通过，完整 JAR 与生产 JAR 逐字相同；DEX、资源、92 个 runtime 成员及 71 个 native 成员匹配。公开未签 APK 为 80,004,265 B / b9bd68a4e2fac1ff09700380f0f76d92f54a6f2f19c394288856fdaa4fdd9c7b。它排除三份私有资格资产并使用公共身份，不等于原签名 APK。[原构建结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT.json)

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

旧 HOST 读取仅接受特定引号形式，曾拒绝这条已被实际 App 支持的自然语言原指令。补充读取完整消费原指令并比较精确字面值，复用原 task 的 29 件完整输入及元数据；未重新执行模型、手机动作或重建丢失内容，旧失败结果保留。随后模型 worker exit 0、owned App live/recents 缺席及外层释放分别通过。原测试标题中的历史版本字样不参与 APK 身份判断。[原件摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/NOTE579-QWEN-FACTS.json)

该单样本资源建立至最终核对为 29.711 秒；App 模型请求 18.764 秒，模型 create 9.029075 秒、generate 2.010905 秒。生成阶段首 token 为 504.358 毫秒，SDK decode 为 16.3543407 token/s；这些指标定义不同。未采集独立逐算子 PMU、拔 USB 或主屏 frame/jank 实验，不能由物理输入为 0 推出主屏性能零影响。

## 579 Calculator 当前版实机结果

同一实际 579 APK 使用 Qwen3.5-4B Q4_0 / HTP0 NPU / 8192 / 手机 CPU 侧 4 线程完成 123+456。目标应用由明确指令确定，路由模型请求为 0；业务模型请求为 1。9 个接受的工具子动作依次清空、输入 123+456 并按等号。答案未被直接写入结果框。完整当前 AX 同时包含表达式 123+456 和结果 579，并经独立算术核对。模型没有声称最终完成，业务通过来自工具工作流及当前 App 读回。[原件摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/CALCULATOR579-QWEN-FACTS.json)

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

历史四任务见 [PHONE558-BUSINESS-FACTS.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE558-BUSINESS-FACTS.json)，单次 Note 计时见 [NOTE558-QWEN-FACTS.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/NOTE558-QWEN-FACTS.json)。这些结果不转记为 579 成功。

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

最终删除模型前核对同一实际安装、当前所选模型、完整 hash/stat 及活动 FD/maps；源码与构建依赖先形成最终保留集。当前一批 HOST 中间产物已实际删除 14,498 件、622,111,440 字节逻辑内容；另一批已删除唯一旧 Gemma 权重一件、2,481,831,936 字节。两批合计 14,499 件、3,103,943,376 字节逻辑内容，未把此前已不存在的候选计入，也未声称文件系统净增量。最终 HOST 清理仍未完成。手机完整模型库存为 75 件、30,709,694,737 字节，保留 Qwen 一件；74 件未选中候选为 28,126,473,329 字节。原占用检查有一次不完整 FD stat 读取，不能据此执行删除。手机最终模型删除未执行，候选大小不算已回收空间。[清理事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/CLEANUP579-PROGRESS-FACTS.json)
