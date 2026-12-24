# Hepta 587：手机本地模型与后台应用操作

本目录是 **587 revision 1 的公开源码候选**：774 件源码文本，包含全部 551 件生产 Java，完整 owner 构建产生 2,474 个应用类。owner 完整输入为 1,895 件，本版在 586 源码上修复模型退出与携程日期观测；73 个 native 成员中，72 件保留，文本 worker 重新编译。

**完整 owner 构建、受影响 HOST 资格与独立公开重建已有真实通过原件。587 的原证书一次签名已实际通过；手机安装与本版业务验收仍待实际回执。** 本次公开包执行原八步离线构建，完整 JAR、类、DEX、资源和 94 项共用 runtime 与 owner 相同。公开 unsigned 不签名、不安装。[当前状态](STATUS.json) · [构建结果](PUBLIC-BUILD-RESULT.json) · [完整成员比较](PUBLIC-BUILD-COMPARISON.json)

## 本版修复

- 文本 worker 在早期进程身份记录成功后、显式 vendor bootstrap 和首个 RUN 之前发出原四字段 READY。它证明管道及 worker 身份，不表示模型已经就绪。
- 正常终态在 SDK/model 清理和终态发布完成后保留退出码，用 `_exit` 退出。App 仍须观察原 Process 退出并独立核验 generation 清理。
- 取消时，真正 force 绑定原 held Process、原管道 READY、早期身份与原期限，通过真实 pidfd 最多发一次 SIGKILL。它不接受猜测 PID、别的任务或延长后的预算。信号成功不能代替 Process 退出和 generation cleanup。
- 携程最终完整图读取只在具有私有 typed child-unavailable 标记时，允许原同次读取中的一次重新观察。原窗口/目标归属、动作 claim、整图、时效和总期限继续有效；未知页面与旧失败不会成为航班结果。

这些变更已经在真实完整 587 JAR 或最终 native 源上完成限定 HOST 检查。真实 Android 正常退出、初始化/生成中停止、强制退出和业务结果仍需本版现场验收。合作 Stop 如果正常退出，应记录 force 未调用，不能计为实际 SIGKILL 覆盖。[HOST 资格边界](HOST-VALIDATION.json)

## 保留的 586 真实结果

586 Notally 已由手机本地模型完成一次决策和五次工具输入，保存、离开编辑页、重新打开并精确读回标题与正文；主屏及外屏输入为零。原正常收尾因为 worker 未退出而失败，这个结果保留。

随后定向恢复已实际完成：绑定原进程身份的 pidfd 操作结束卡住的 worker；原 App 观察到同一 Process 退出，独立确认进程组清理并完成原 General 任务注销，恢复控制窗口也已释放。原 failure 未改写。恢复不构成 587 正常完成或取消的实机证明。[586 Notes、退出与恢复原事实](PHONE586-NOTES-EXIT-FACTS.json)

实际 OEM 运行库中的这条 Java `destroyForcibly()` 路径调用 SIGTERM。587 的新原语处理这个具体边界；本稿不推断旧 vendor 卡住的位置，也不把 HOST 受控子进程信号测试当作手机验证。

## 用户入口与实际能力

用户从手机 Hepta 原生 launcher 打开 MainActivity，检查本地模型文件、Root、无障碍、工作资料和目标 App，再输入自然语言任务。现有能力包括笔记、计算器、商品和机票的 typed 流程，以及受授权与目标验证约束的通用读取、搜索和部分界面动作。通讯录模型只读与其它 App 后台首页只读使用各自专用按钮。

模型在手机 worker 中产生工具调用，App 自己创建业务虚拟显示并启动本地 broker。HOST 自动验收使用 BackgroundControlActivity 控制页，不代替手机模型逐轮操作 App。53 项目录、启动首页、读取字段、搜索成功和任意业务完成分别验收；目录覆盖不等于全 App 通过。

历史已验证配置为 Qwen3.5-4B Q4_0 / Hexagon NPU / 8192 上下文 / 4 个 CPU 侧线程；本版与 Mini15 的最终选择须等真实同条件基准和业务结果。模型文件必须完整存在。Hepta APK 无 INTERNET 权限，购物或航班数据由目标 App 自己联网。[用户说明](USER-GUIDE_ZH.md) · [模型历史](MODELS.zh.md)

## 公开范围与重建

全部 551 件生产 Java，以及文本 runtime lock 指定的 40 件 native 输入源码，都与 owner 逐字相同。本次补齐前次胶囊未包含的 21 件 native 输入源码。生产公开投影仍只有两项区别：历史 native producer 的路径参数化版本，以及授权的 1,060 字节 synthetic benchmark corpus。私有 corpus 和 gold 不公开。

公开 unsigned 为 80,129,390 字节；完整 JAR 为 7,338,728 字节，与 owner 整文件相等。公开与私有 APK 的不同成员恰为 build identity、synthetic corpus，以及公开包排除的三件历史私有资格资产。Git 不分发二进制、权重、原始 AX/截图、账号或设备身份材料。[源码来源](SOURCE-PROVENANCE.json) · [native 来源](NATIVE-PROVENANCE.json) · [构建步骤](BUILD.md)

## 验收限制

579 Calculator/Notally、582 Notes Qwen/Mini 与 586 Notes/恢复分别保留原版本。商品真实加载后数据错误、携程认证页、DeviceShield 窗口变化拒绝与 foreign 虚拟 scope 挡住新测试入口均保留原结论，不能合成 587 通过，也不能笼统解释成主屏同名 App 阻挡。[逐版本记录](VALIDATION.md)

主屏/封面屏输入为零不等于没有 CPU/NPU 资源影响。目前没有本版主屏人工并行体验、jank、热、拔 USB 持续运行或重启自动恢复实测。媒体只允许已经确认不会播放的静态入口；不自动登录、拨号、录音、下单或付款。原证书签名已完成，整体仍待正常升级与实机验收。[签名事实](SIGNING587-FACTS.json)
