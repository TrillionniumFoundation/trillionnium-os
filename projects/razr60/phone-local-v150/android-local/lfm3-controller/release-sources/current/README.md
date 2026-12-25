# Hepta 588：手机本地模型与后台应用操作

本目录的 **公开源码版本为 588 revision 1**。这里记录已实际发生的 588 安装与手机验收，不宣称设备当前仍停留在 588，也不把后续版本的结果移给本版。公开投影包含 773 件源码文本、全部 550 件生产 Java，以及文本 native runtime 锁要求的 40 件输入源码。完整 owner 构建有 1,895 件输入和 2,472 个应用类；生产 Java 与 owner 逐字相同。

**588 的完整 owner 构建、限定 HOST 资格、原证书签名、保留数据升级和一次独立公开重建均有真实原件。** Qwen 与 Mini15 分别完成了本版 Notally 的保存、离开、重开和精确读回，模型正常退出以及内、外层资源收尾也各有证据。计算器业务与外层释放已验证，完整模型关闭原件仍待独立核验；携程接受查询后进入认证页，未取得航班与票价结果。32 请求 ABBA 尚未启动，不据这几个样本评选模型赢家。[历史验收状态](STATUS.json) · [588 安装事实](INSTALLATION588-FACTS.json) · [588 手机结果](PHONE588-ACCEPTANCE-FACTS.json)

## 588 源码与限定修复

588 从实际 586 源码形成，不把已构建、已签名但未安装的 587 当作已安装父版本。73 个 native 成员中，72 件保留，文本 worker 重新编译。

- 文本 warm worker 在 SDK/model 关闭和终态发布完成后保留退出码，以 `_exit` 结束；App 仍须观察原 Process 退出并独立验证 generation 清理。
- App 使用原 held Process 注册的 leader-force 绑定，经当前身份与 pidfd 检查执行有界定向 force。588 使用可选 `leader_force` 收据；不能套用 587 的 `direct_worker_force` 结构。信号发送成功不表示进程已退出，也不等于 generation 清理完成。
- 携程最终页面读取、fresh read、非动作拒绝与配套消费者使用 588 自身的完整 JAR 资格。原目标归属、整图、动作 claim 和时效门仍有效；旧失败、登录页或未完成查询不会成为航班结果。
- 587 独有的 `OwnedWorkerDirectForce.java`、`owned-direct-force.inc` 和对应测试子目录从当前投影移除，原件仍可由旧提交追溯。当前实现包括实际 588 的 `owned-leader-force.inc`。

HOST 结果与手机结果分开记账。旧版资格、受控 HOST 子进程、签名和公开重建不构成 Android 初始化中停止、生成中取消、实际 force 或全部业务通过。[HOST 资格边界](HOST-VALIDATION.json)

## 588 的实际手机结果

| 任务 | 已验证的结果 | 仍需区分的边界 |
| --- | --- | --- |
| Qwen Notes | 一次本地模型决策、五个接受的 typed 子动作，保存、列表重开与标题正文精确读回；模型 Process exit 0，内层和外层释放均有独立原件 | 正常退出没有调用 leader force，不是初始化或生成中取消验收 |
| Mini15 Notes | 一次本地模型决策、五个 typed 子动作，同样完成保存与重开读回；原 Process exit 0、generation 三次完整空读、内外层释放通过 | 单次业务请求，不是受控 ABBA，也未测完整 RAM 峰值或独立 DSP 分配 |
| 计算器 | 同一 worker 的两次模型请求、八个按键动作，588 原任务的可见结果为 21,199；业务、运行时与目标验证通过，物理输入为零；外层显示、任务和 helper 经连续两次缺席核验已释放 | App 摘要报告模型 exit 0；完整模型 close/generation 原件仍未独立核验，外层释放不替代该证明 |
| 携程 | 2027 年 1 月 20 日北京到上海的单程表单读回、查询实际接受，随后到达认证页；内外层资源已退出 | 未验证航班和票价；最终页“返回”尚未尝试，不能断言所有游客路径都不可行 |

Qwen 原业务记录引用的完整 App session receipt、native session terminal 和 generation cleanup 已通过后补只读导出逐一核验。三份独立原件与同一原任务绑定：App 观察到 Process exit 0，SDK destroy/deinit 返回 0，generation 三次完整读取均为空，TERM 与 KILL 次数均为零。native terminal 自己的“未观察到退出”字段保留，因为该文件在退出前写入，真正退出由 App 持有的 Process 另行观察。后补证据不重写旧导出，也不重新运行业务。[Qwen 完整事实](PHONE588-NOTES-FACTS.json)

Mini15 原请求报告 TTFT 3,111 ms、prompt 3,104.914 ms、decode 1,854.654 ms、生成 27 token。这些是一次业务请求的不同计时指标，与 Qwen 的请求总时口径不能直接相减或据此宣布优胜。两模型的缓存、温度和批次顺序没有因此获得受控比较。[同版业务及边界](PHONE588-ACCEPTANCE-FACTS.json)

公开事实不含原笔记文字、AX、截图、账号、设备标识或私有评分 gold。尚未完成的 32 请求 ABBA、独立取消、其他 App 业务、主屏人工并发、jank、热、拔 USB 和逐算子硬件测量，不由正常业务样本替代。

## 已完成的 HOST 中间产物清理

旧 public587 的五组固定构建中间产物已实际删除 2,572 件，逻辑内容为 293,657,291 字节；原清单、失败记录和一次性执行收据保留，最终源码及已确认运行依赖保持。该共享文件系统同期可用空间反而减少 211,468,288 字节，因此这里只报告删除量，不宣称净腾出约 300 MB。此操作没有删除手机模型；45 项模型候选仍未执行。[实际清理事实](HOST-GENERATED-CLEANUP-FACTS.json)

## 保留的 586 真实记录

586 Notes 完成笔记业务后，正常退出因 worker 未退出而失败。随后原 worker 的定向恢复、原 App held Process 退出观察、generation 清理及 General 独立恢复实际完成；原失败未改写。[586 Notes、退出与恢复事实](PHONE586-NOTES-EXIT-FACTS.json)

实际 OEM 运行库的旧 Java `destroyForcibly()` 路径调用 SIGTERM。该历史发现与恢复原件保留，不自动成为 588 force 已在手机执行的证明。579 Calculator/Notes、582 Qwen/Mini Notes及其他失败也按原版本保留。[逐版本记录](VALIDATION.md)

## 用户入口与能力

从 org.trillionnium.hepta.local 的原生 launcher 打开 MainActivity，核对模型文件、Root、无障碍、工作资料与目标 App，再输入自然语言任务。模型在手机 worker 内产生工具调用，App 自己创建业务虚拟显示与 broker；HOST 控制页不代替手机模型逐轮操作业务 App。

笔记、计算器、商品、机票 typed 流程、通用读取/搜索及专用后台只读分别验收。53 项目录覆盖、启动成功、读取首页与真实业务完成不是同一结果。购物与航班数据由目标 App 自己联网；Hepta APK 不含 INTERNET 权限。[用户说明](USER-GUIDE_ZH.md) · [模型历史](MODELS.zh.md)

## 公开范围与独立重建

原八步离线 builder 和源码 verifier 保持逐字不变。本次公开 JAR 为 7,334,771 字节，SHA256 `81339d74982e20ec456db636ae14375ab6605e483eb3e02bd29b01e937899c90`，与 owner 整文件相等。2,472 类、应用 DEX、资源、94 项共用 runtime 及全部 73 native 成员一致。

公开 unsigned 为 80,128,981 字节，SHA256 `9eb618b001117aa5853f9239bfb8cd2fba2074312224233000ad9990bbd5d357`，未签名、未安装。私有 benchmark corpus 换成授权 synthetic 文本，三件私有资格资产排除，build identity 使用公开投影。Git 不包含二进制、权重、密钥、私有 gold、原始 Phone 记录或主机绝对路径。[构建步骤](BUILD.md) · [逐成员比较](PUBLIC-BUILD-COMPARISON.json) · [源码来源](SOURCE-PROVENANCE.json) · [native 来源](NATIVE-PROVENANCE.json)
