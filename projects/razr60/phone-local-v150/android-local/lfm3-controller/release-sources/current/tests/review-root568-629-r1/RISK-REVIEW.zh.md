# 九文件补丁的独立风险审阅

## 结论

已审修改没有新增模型调用、目标 App 输入路径、网络调用、权限或 native 载荷。通用 AX 回执的单行补字段与实际 629 缺字段问题相符；typed Moto 最终原文比较和历史卡保持拒绝缺失、矛盾及非严格证据。九文件整合后的 568 源已完整编译，2,538 类及同一完整 JAR 上的 44/855 历史回归已通过。仍需接续原 Linux APK、Android UI、保存/重开及配对完整 HOST 读器；Mac HOST 结果不能替代这些项目。

## 需要优先处理的边界

### 1. ABI 变化要求整包接续，Mac 编译不能代替 Android 打包

`GeneralAppVerifiedNote.target` 从 `ExplicitProfileTarget` 改为共同的 `ProfileInstallation`。最终已经使用真实八个依赖全编 568 个 Java，所有调用者一起生成 2,538 类，历史测试从同一个完整 JAR 加载真实生产类。发布仍应使用整套新 classes/DEX，不能只替换四个 class。Mac JDK 17.0.7 与实际 Android 34 SDK 的成功不声称逐字复现原 Linux 输入，也未生成签名 APK。最早工具超时记录保留；该原请求现已取得真实 exit 0 完成结果。

相关源：[GeneralAppVerifiedNote](../../source/src/org/trillionnium/hepta/local/GeneralAppVerifiedNote.java)、[GeneralAppNoteResultUi](../../source/src/org/trillionnium/hepta/local/GeneralAppNoteResultUi.java)。

### 2. 严格 v3 必须和实际 HOST 消费者同步

`MotoNotesWriteWorkflow` 与 `GeneralAppNotes` 输出新的 strict-body schema。独立配对消费者已经有实际 55/116 focused 结果，但未运行整个已配置读器，也未绑定新的 controller 发布物。旧消费者可能拒绝新 schema，不能通过默认字段、改旧记录或容差来隐藏这种不兼容。九个 Java 源文件不包含这个 Python 部署接点。

相关源：[Workflow](../../source/src/org/trillionnium/hepta/local/MotoNotesWriteWorkflow.java)、[Notes](../../source/src/org/trillionnium/hepta/local/GeneralAppNotes.java)。

### 3. 回执的 false 不是动作效果证明

`GeneralAppObservation` 的修改在原 AX dispatch 完成结果序列化之前补写 Boolean `replay_allowed=false`，没有把 accepted 或 dispatch_attempted 改为 true，也没有补造目标应用效果。字段表明原合同禁止重放；保存成功仍须依赖真实输入结果、离开编辑器和独立重开读回。以前缺字段的原回执和失败任务保持原样，不能倒填本次新字段。

相关源：[GeneralAppObservation.dispatch](../../source/src/org/trillionnium/hepta/local/GeneralAppObservation.java)。

### 4. 精确正文比对可能继续暴露 Android 编辑器差异

typed workflow 最终使用 Java String 的逐字相等，owner 的尾部 CR/LF、Unicode 和内部换行都保留。原“恰好 40 个额外 LF”只用于草稿识别和一次字面替换，不是最终成功容差。HOST 用例覆盖 +1、+40、CR/LF 等拒例，但尚未证明真实 WebView 在 SET_TEXT 后不会重新生成空段，或保存后按同样字符串读回。出现这种情况应保留失败原件，再定位输入和存储行为，不能把 final 比较改成 trim。

相关源：[Workflow.bodyMatches / originalBodyWithExtraLf](../../source/src/org/trillionnium/hepta/local/MotoNotesWriteWorkflow.java)。

### 5. 不能把严格 typed 路径扩称为全 App 原文保证

`GeneralAppNotes` 的旧 non-workflow Moto 分支仍使用 `lineEnd`，会剥除尾部 CR/LF。它没有被这次补丁修改。因此“完全不归一化”的结论只适用于新的 typed v3 路径。历史 reader 只接纳严格 v3，拒绝旧宽松 v1/v2；已有旧 Moto 任务不会自动获得新历史卡。

相关源：[GeneralAppNotes](../../source/src/org/trillionnium/hepta/local/GeneralAppNotes.java)、[GeneralAppMotoNoteHistory](../../source/src/org/trillionnium/hepta/local/GeneralAppMotoNoteHistory.java)。

### 6. 历史卡的准入范围窄，原件不足时会不显示

新 reader 要求一个受支持的 Moto 目标安装、Qwen NPU 的单次模型决定、完整 3 或 4 个动作回执，以及三份不同且内容稳定的 AX 原件。它保留原最多 11 次记录读取边界，不会仅凭 terminal.goal_verified 显示成功。文件缺失、原回执不一致、设备上实际 AX 结构与合成 fixture 不同，都可能使合法历史结果暂不显示；这属于需要实测的可用性风险，不是扩大授权的理由。

reader 的目标/模型限制不能扩称为 LFM3、其他模型、其他 Moto 版本或所有笔记 App 的历史支持。44/855 覆盖真实 Java 生产器和 reader，但 IO 与 AX 是合成数据；没有运行 Android 历史卡布局或真实私有文件 reader。

相关源：[GeneralAppMotoNoteHistory.read / verifyRead](../../source/src/org/trillionnium/hepta/local/GeneralAppMotoNoteHistory.java)、[Store](../../source/src/org/trillionnium/hepta/local/GeneralAppNoteResultStore.java)。

### 7. 历史展示不替代独立关闭验收

历史 reader 检查原 task/plan/workflow、动作和 AX，沿用既有模型清理摘要合同。native 分支的旧清理 helper 检查 exit_code 为整数 0，而不是在历史卡中重新独立读 App/native/generation 三层原件。它也不会检查当前 PID 或授予当前任务/清理权限。因此历史卡可显示当时的已验证文本，不构成新一次设备独立关闭、当前空闲或新任务准入证明。

相关源：[GeneralAppMotoNoteHistory](../../source/src/org/trillionnium/hepta/local/GeneralAppMotoNoteHistory.java) 及原 `GeneralAppNoteModelCleanup.verify`。

### 8. Notally 的保留与 UI 变化要分开表述

原 Notally 核心验证体保持；新增分流、共同 target 类型、应用标签和 Store 文件名白名单是本次改变。现有 44 案包含 Notally value factory/标签及 filename 边界检查，没有重演完整 Notally Android 历史界面。用户主动点击“打开应用”仍走旧 UI 授权路径；补丁没有增加后台自动打开操作。

相关源：[VerifiedNote](../../source/src/org/trillionnium/hepta/local/GeneralAppVerifiedNote.java)、[Store](../../source/src/org/trillionnium/hepta/local/GeneralAppNoteResultStore.java)、[Ui](../../source/src/org/trillionnium/hepta/local/GeneralAppNoteResultUi.java)。

### 9. 购物阶段记录改善定位，不解决原生网络错误

新增 callback 在普通搜索真实 accepted 之后、首次结果采样之前记录事实，并在失败清理前补一条有限事件。payload 不包含搜索词、账号、任务/窗口/设备身份，`network_observed=false`。写入失败只记 UNAVAILABLE，保留原业务结果。没有新增网络检查、搜索重放或 deadline 延长。

同步私有文件 I/O 会消耗原剩余时间；12 案已覆盖发布延迟消耗原预算和写入异常不替换原错误，但没有在 Android 执行真正的私有 writer。缺失阶段文件不能反推搜索没有发生，阶段存在也不能判定网络或账号状态正常。

相关源：[ProductSearchWorkflow.awaitResults / publishResultsStage](../../source/src/org/trillionnium/hepta/local/ProductSearchWorkflow.java)、[GeneralAppProductSearchTool.RuntimeIO.publishResultsStage](../../source/src/org/trillionnium/hepta/local/GeneralAppProductSearchTool.java)。

## 未纳入与提交边界

- 未纳入尚无真实回放资格的 Main 虚拟屏候选，未改 display/user/task ownership 或 foreign session 门。
- 未修改 Manifest、版本、native、模型参数、重启流程或权限；本补丁不关闭购物网络、携程账号、数值等价、USB 独立运行或热控问题。
- 本次可提交映射只替换八个已核对的源 blob、新增一个 reader，并新增专用测试目录；原有其他候选和根文档保持。
- 如果提交前 HEAD 或这八个源 blob 改变，应基于具体差异合并；本清单不是覆盖后来工作的许可。
- 本文件是源级审阅；封装时没有新增测试。全部通过数引用原组件结果或已完成的最终完整 JAR 回归，均不计为手机业务通过。
