# Hepta 586：已安装基线与日历源码修复

> 历史快照：586 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

**本次提交加入一个尚未装机的日历最终图读取修复。手机仍运行原已安装的 586；没有新 APK、签名或安装。** 当前源码只在 `GeneralAppObservation.java` 上增加六处已审改动，Manifest、其余 549 件 Java、native 和模型素材均不变。

## 本次修复与验证范围

实际 586 的日历动作曾在最终完整图遍历中遇到 `GENERAL_APP_CHILD_UNAVAILABLE`，该次输入没有派发。新实现仅把**完整图构造中的 child 缺失**标为私有类型，并接入原有的最多一次完整重读。动作路径 child 消失仍拒绝；不能靠相同错误文字获得重读。原有目标与子树一致性、年份证明、2,500 ms 新鲜度及读取、工作、租期截止均保留，不复用半张图、不续证明、不重放输入或模型请求。

已经完成的 HOST 验证使用全部 550 件生产 Java 构建完整 JAR：2,471 类中恰 10 个 `GeneralAppObservation` 同族类变化，其余 2,461 类逐字相同。三份原合成 fixture 从这个完整 JAR 读取生产类，实际 **22 cases / 239 checks 通过**，没有 production overlay。此次 Git 发布没有重跑这些测试。

- [六跨度补丁与三份固定 fixture、可运行命令](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/tests/calendar-final-child-read/README.md)
- [完整 JAR 和原验证结果的精确摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/CALENDAR-FINAL-CHILD-HOST-SUMMARY.json)
- [当前状态及安装基线的明确分层](STATUS.json)
- [当前构建边界](BUILD.md)

公开故障输入只有错误码、未派发状态、图读取计数和三个数字时钟等八个叶字段。原 Phone 日志、AX、任务内容、设备标识和签名材料留在本机。原 fixture 原样保留；这份最小输入投影在此次发布中没有另行执行。

## 当前实际状态

原 586 已安装 APK 的 SHA256 仍为 `2d9d31f71af496cb0c340d2cf5607a478dfd23e9779137d78597e143803e8081`。新日历源码尚未产生 DEX 或 APK；旧八步公开 APK 构建结果继续按原基线保存。源码清单、候选类清单与公开 build identity 已同步；原 APK 构建器代码不改，`EXTERNAL-INPUTS.json` 明确令完整 APK 绑定为 pending，防止将旧 DEX pin 用作新源码的成功证明。当前 JAR 与 fixture 的复现入口见上面的测试说明。

实际 586 的一条独立 Note 任务已有保存、重开读回及五个 accepted inputs 的目标证据，但模型进程退出和清理仍未知，因此不能算整任务通过。固定 32 请求 ABBA 比较仍是 **0 个已验请求**；这条 Note、导航和 HOST 资格均不计入比较。当前不声称全局空闲或新日历真机成功。

## 原已安装 586 说明

以下保留原提交 [`406bb5ce05ea2bb91fe62f06ecf730066077841b`](https://github.com/TrillionniumFoundation/trillionnium-os/tree/406bb5ce05ea2bb91fe62f06ecf730066077841b/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current) 的说明。其完整 APK 重建、签名、安装及 controller 快照属于该已安装基线；不能转记为上面这份新日历候选的 APK 或业务结果。原状态和来源原件另存于 [history/published586-pre-calendar](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/history/published586-pre-calendar/README.md)。

本目录提供 **586 revision 1 的公开源码与验收状态**：752 件源码文本，包含全部 550 件生产 Java；对应完整 owner 构建的 2,471 个应用类。完整 owner 源集为 1,892 件输入，APK 保留 73 个 native 成员。当前源码候选以已记录安装的 582 为生产父本，不能把中间版本或历史成功当作 586 真机结果。

**586 的完整 HOST 资格聚合、原证书一次签名及手机保留数据升级均已通过；本版业务验收正在进行。** 实际升级从已安装的 585 到 586，当前模型与配置、两用户设置、无障碍、历史和完整归档均保留，主屏及外屏输入为零。[本次安装事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/INSTALLATION586-FACTS.json) 七个标准签名命令成功，原载荷不变且无 INTERNET 权限；本版独立公开重建已实际完成一次原八步，完整 JAR、2,471 类、DEX、资源及 94 项共用 runtime 逐字相等；结果见 [STATUS.json](STATUS.json)、[构建结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT.json)及[成员比较](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON.json)。公开 unsigned 与私有签名包分别记账，见 [签名事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/SIGNING586-FACTS.json)。这里不发布 APK、模型权重或运行时二进制。

## 本分支最新实测补充

当前已收录 **586 携程 1 例业务失败、0 个完整业务 PASS**：两轮 Qwen 后实际点击航班入口一次，结构化查询字段正确；日历前的最终读取因 `GENERAL_APP_CHILD_UNAVAILABLE` 停止，日期点击未派发、查询未提交，内部清理与自身外层释放已完成。早一轮 Notes 创建在外部 HOST 锁前拒绝，Phone 创建 0、Start 0；后续独立 Notes 的原业务终态已确认：1 次 Qwen 请求、5 个接受的工具输入，完成创建、标题与正文填写、返回列表和唯一条目重开后的精确读回。内部 App 资源已释放，但只读诊断时原模型 worker 仍存活，模型槽与外层释放未闭合；NPU warm worker 退出链正在诊断和准备修复，完整 PASS 仍为 0。其他业务、首页收敛和 32 请求匹配比较仍分别待验；582 的四个完整案例仍为 **3 项笔记 + 1 项计算器、2 个 App**，不迁移版本。

同版 Mini73 HOST 控制器补充也已发布，详情及原件散列见 [PHONE-RESULTS.md](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md) 和 [STATUS.json](STATUS.json)。本方另完成 4,924 叶 HOST 构建杂物清理，原分配量 285,614,080 B；该独立批次不并入下文另一接续的累计清理数。

## 用户入口与实际能力

用户从手机上的 Hepta 原生入口打开 MainActivity，检查本地模型文件、Root 与无障碍权限、工作资料及所选应用，然后输入自然语言任务。已有路由包含笔记、计算器、商品和机票的 typed 工具流程，以及受既有授权和目标验证约束的通用读取、搜索和部分界面动作。通讯录模型只读和其它 App 后台首页只读有各自的专用按钮。目录中出现某 App、打开首页、读取一个字段和完成任意指令分别验收；53 项目录不是 53 项业务通过。

本地模型在手机 worker 中生成工具请求。App 自己创建业务虚拟显示并启动本地 broker；HOST 自动化使用 BackgroundControlActivity 作为控制页，不代替手机模型执行工具。实现支持 UI 离开后保留已启动会话的生命周期，但拔 USB、关闭 HOST 后的持续运行仍缺本版现场验收，不能据源码直接宣称通过。

当前推荐沿已验证的 Qwen3.5-4B Q4_0 / Hexagon NPU / 8192 上下文 / 4 个 CPU 侧线程配置。模型文件必须完整存在；公开仓库不分发这些权重。Hepta APK 不含 INTERNET 权限，购物与机票 App 的网络由各自应用使用。[使用说明](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/USER-GUIDE_ZH.md) · [依赖](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/DEPENDENCIES.zh.md)

## 本版源码变化

相对来源分支原公开 581 revision 3，公开 source 中修改 29 件、增加 8 件、无删除。本版包括：

- 通讯录的真实双根拓扑、v1/v2 收据消费及独立清理证明；已经尝试释放且实际缺席时只能做两轮只读缺席确认，不重发效果或改写旧失败。
- 后台首页观测最多两轮完整窗口采集，保留原 4 秒初始窗口和 15 秒总期限；不混合不同窗口的图像与 AX，也不扩大目标权限。
- 商品 App 数据错误识别、明确失败展示和原有观察/查询约束。
- 携程本机号码一键登录页识别，遇到认证边界停止；历史 579 的反复失效动作没有被重写成查票成功。
- 手机本地工具基准及其恢复合同。公开包仅含授权的四条 synthetic 语料；没有私有 benchmark corpus、gold、原始账号、截图或 AX。

全部 550 件生产 Java、七件 native C/H 实现与 owner 逐字相同。历史 native producer 继续使用已审的公共路径参数化版本；新 benchmark asset 使用独立公开 synthetic 内容。两项公共投影差异均在 [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json) 明确列出。

## 已有业务事实与仍未完成的事项

579 的 Qwen Notally 保存/重开读回和 Calculator 结果核验保留原版本事实。后续已记录的 582 Notes Qwen 与 Mini 工作流也按各自原版本保留；它们不是 586 的成功结果。商品曾真实加载后返回 App 数据错误，携程到达认证页面；旧 foreign 虚拟 scope 阻止新建测试入口，也不能解释成主屏同包名阻挡了业务。[逐版本验收](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/VALIDATION.md)

物理显示输入为零只说明未向主屏/封面屏输入。主屏人工并行操作、焦点/任务保护、卡顿、热、资源竞争和断 USB 运行需分别观察；本稿不声称零 jank、全 App 完成或生产就绪。清理和资源回收也必须使用当时版本的真实独立收据，不能凭目录大小或 HOST 构建推断。

## 重建与历史

按 [BUILD.md](BUILD.md) 使用原八步离线构建器，提供锁定的完整工具链和 runtime 输入。类、JAR、DEX、资源与共用载荷分别比较；公开 APK 因 synthetic 语料、公开 build identity 和三件被排除的历史私有资格资产而与私有 owner APK 分别记账。

原 581 发布说明及构建事实保存在 [history/published581](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/history/published581/README.md)。已有 [模型说明](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MODELS.zh.md)、[MoE 研究](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MOE-RESEARCH.zh.md)、[GUI 模型研究](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-GUI-MODEL-RESEARCH.zh.md)和逐版本历史文件保留，原始私有证据不进入公开树。

## 本分支接续与当前执行

本分支复用来源提交 `73624dedb43ef2284bd9ab3c9967536306b5bb81` 的完整公开投影和真实独立构建，未重新签名或安装公开包。相对本分支原 584，生产差异为 Manifest 与 10 件 Java；已保留并行提交的完整 585，再相对 585 纳入 Manifest 与 8 件 Java，另补入已经审阅的参数化 native producer；保留本分支的 external-sources、runtime-ocr 及已有回归源码。

当前 live 准入检查覆盖十类独立任务，包括 ExplicitAgent。历史 585 的九项、旧归档的八项仍按原执行范围保留。HOST 还修复了大 AX 数据的单参数长度错误、固定 BINDING 读取上限不足，以及切换模型脚本错误绑定旧 helper 的问题。586 控制器与普通 UI 接入已实际发布，28 件源、22 个运行依赖、原 18 个 loader 和 Mini 身份路径、原 supervisor 校验均通过，见 [HOST-CONTROLLER586.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HOST-CONTROLLER586.json)。每个新任务仍需通过实时身份与空闲检查。

固定比较为 Qwen 正序 8 → Mini5 正序 8 → Mini5 反序 8 → Qwen 反序 8。四类输入为笔记、航班、商品和只读字段，使用相同输入、schema-only 约束、256 token 上限和 8192 / 4 配置。当前已验请求数为 0；开始导航、HOST 验证和历史业务均不填入这 32 个请求。逐项执行进度将更新 [STATUS.json](STATUS.json)。

本接续的 HOST 清理累计移除原分配量 **10,272,636,928 B** 的旧构建文件及目录；不与其它会话的重叠清理相加，也不等同于同一时刻的文件系统空闲空间增量。[HOST-CLEANUP586.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HOST-CLEANUP586.json) 保留累计口径和最新九组原件。旧 35B 的 43 件手机文件仍待实际退役，未计为已释放；Mini5 唯一手机权重保留至比较及最终恢复完成。

本分支既有 582 三项 Qwen 完整案例继续保留在 [PHONE-RESULTS.md](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md)，对应两个 App；新版模型材料补充的同版 Mini5 笔记另有原件。旧失败、未测范围和历史源码审查继续保留其执行版本，不转记为 586 的通过结果。

并行提交的 585 完整状态原件另存 [STATUS585-BASE.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/STATUS585-BASE.json)，其新增安装、构建、582 Mini5 测量与历史结果保留。586 首次新建在操作锁占用时于 Phone 前拒绝，0 VD / 0 模型请求；旧失败保存，不复用其任务。
