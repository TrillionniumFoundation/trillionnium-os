# Hepta 588：手机本地模型与后台应用操作

本目录对应 **实际安装的 588 revision 1**。公开投影包含 773 件源码文本、全部 550 件生产 Java，以及文本 native runtime 锁要求的 40 件输入源码。完整 owner 构建有 1,895 件输入和 2,472 个应用类；生产 Java 与 owner 逐字相同。

**完整 owner 构建、限定 HOST 资格、原证书签名、保留数据升级和一次独立公开重建均有真实原件。** 本版一项 Notally 笔记业务已由本地 Qwen 完成保存、离开、重开和精确读回，内层资源及外层控制页也有原释放证明。模型完整 session-close 原件的独立核验仍单列，不由请求收据或 App 摘要代替。[当前状态](STATUS.json) · [588 安装事实](INSTALLATION588-FACTS.json) · [588 Notes 事实](PHONE588-NOTES-FACTS.json)

## 588 源码与限定修复

588 从实际 586 源码形成，不把已构建、已签名但未安装的 587 当作已安装父版本。73 个 native 成员中，72 件保留，文本 worker 重新编译。

- 文本 warm worker 在 SDK/model 关闭和终态发布完成后保留退出码，以 `_exit` 结束；App 仍须观察原 Process 退出并独立验证 generation 清理。
- App 使用原 held Process 注册的 leader-force 绑定，经当前身份与 pidfd 检查执行有界定向 force。588 使用可选 `leader_force` 收据；不能套用 587 的 `direct_worker_force` 结构。信号发送成功不表示进程已退出，也不等于 generation 清理完成。
- 携程最终页面读取、fresh read、非动作拒绝与配套消费者使用 588 自身的完整 JAR 资格。原目标归属、整图、动作 claim 和时效门仍有效；旧失败、登录页或未完成查询不会成为航班结果。
- 587 独有的 `OwnedWorkerDirectForce.java`、`owned-direct-force.inc` 和对应测试子目录从当前投影移除，原件仍可由旧提交追溯。当前实现包括实际 588 的 `owned-leader-force.inc`。

HOST 结果与手机结果分开记账。旧版资格、受控 HOST 子进程、签名和公开重建不构成 Android 初始化中停止、生成中取消、实际 force 或全部业务通过。[HOST 资格边界](HOST-VALIDATION.json)

## 已有 588 Notes 结果

同一原任务由 Qwen3.5-4B Q4_0、本机 NPU 请求、8192 上下文完成一次模型决策和五个接受的 typed 工具子动作。保存后返回列表、重新打开，并由两次完整当前 AX 精确核验标题与正文。公开事实不含笔记文字、AX、截图、账号或设备身份。

原 App 模型清理摘要报告同一 Process 已退出、exit 0、cleanup receipt 有效；保存的请求导出未包含该完整 session-close/generation-cleanup 原件，当前公开记录没有把 native destroy/deinit、force 使用情况或 generation 原件独立验真写成事实。内层目标 live/recents 缺席、broker 退出及外层两次连续缺席证明另有原件。外层 release 的 cleanup-only 结果不是再次评估业务。[限定原事实](PHONE588-NOTES-FACTS.json)

这是一个本版成功样本。32 请求 ABBA、独立取消、其他 App 业务、主屏人工并发、jank、热、拔 USB 持续运行和逐算子硬件测量仍未由它证明。

## 保留的 586 真实记录

586 Notes 完成笔记业务后，正常退出因 worker 未退出而失败。随后原 worker 的定向恢复、原 App held Process 退出观察、generation 清理及 General 独立恢复实际完成；原失败未改写。[586 Notes、退出与恢复事实](PHONE586-NOTES-EXIT-FACTS.json)

实际 OEM 运行库的旧 Java `destroyForcibly()` 路径调用 SIGTERM。该历史发现与恢复原件保留，不自动成为 588 force 已在手机执行的证明。579 Calculator/Notes、582 Qwen/Mini Notes及其他失败也按原版本保留。[逐版本记录](VALIDATION.md)

## 用户入口与能力

从 org.trillionnium.hepta.local 的原生 launcher 打开 MainActivity，核对模型文件、Root、无障碍、工作资料与目标 App，再输入自然语言任务。模型在手机 worker 内产生工具调用，App 自己创建业务虚拟显示与 broker；HOST 控制页不代替手机模型逐轮操作业务 App。

笔记、计算器、商品、机票 typed 流程、通用读取/搜索及专用后台只读分别验收。53 项目录覆盖、启动成功、读取首页与真实业务完成不是同一结果。购物与航班数据由目标 App 自己联网；Hepta APK 不含 INTERNET 权限。[用户说明](USER-GUIDE_ZH.md) · [模型历史](MODELS.zh.md)

## 公开范围与独立重建

原八步离线 builder 和源码 verifier 保持逐字不变。本次公开 JAR 为 7,334,771 字节，SHA256 `81339d74982e20ec456db636ae14375ab6605e483eb3e02bd29b01e937899c90`，与 owner 整文件相等。2,472 类、应用 DEX、资源、94 项共用 runtime 及全部 73 native 成员一致。

公开 unsigned 为 80,128,981 字节，SHA256 `9eb618b001117aa5853f9239bfb8cd2fba2074312224233000ad9990bbd5d357`，未签名、未安装。私有 benchmark corpus 换成授权 synthetic 文本，三件私有资格资产排除，build identity 使用公开投影。Git 不包含二进制、权重、密钥、私有 gold、原始 Phone 记录或主机绝对路径。[构建步骤](BUILD.md) · [逐成员比较](PUBLIC-BUILD-COMPARISON.json) · [源码来源](SOURCE-PROVENANCE.json) · [native 来源](NATIVE-PROVENANCE.json)
