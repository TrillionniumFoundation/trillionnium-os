# Hepta 581：手机本地模型与后台应用操作

> 历史摘录：本目录是 581 revision 3 的部分归档，包含原 579 手机记录，并非可独立重建的完整目录。本页的配置、版本和验收结论只描述当时状态；另存的研究及辅助说明已标明归档版本。

本目录保存 **581 revision 3** 的完整公开源码和构建锁：744 件源码与审计文本、543 件生产 Java、2,442 个应用类。完整 owner 构建采用 1,884 件输入，包含 73 个 native 成员。原证书签名、受影响完整 JAR 验证和一次独立公开重建均已完成。

**本次源码发布时，手机最后核实的安装版本仍为 579；581 尚未安装或完成真机业务验收。** 当前先恢复旧通讯录任务留下的后台状态，再按普通保留数据升级流程安装已签名的 581。签名产物为 80,326,735 字节，SHA256 为 `989851141864c3ba6adc928515395c4a75878ed87b1086999c1f58c5be050ca8`。[签名事实](../../SIGNING581-FACTS.json) · [当前状态](STATUS.json)

## 当前方案

默认使用 **Qwen3.5-4B Q4_0、Hexagon NPU、8192 上下文、4 个手机 CPU 侧线程**。唯一选中权重为 2,583,221,408 字节。模型在手机本地 worker 中推理，Hepta APK 不含 INTERNET 权限；购物和机票 App 使用各自网络取得业务数据。

用户指令经本地模型产生工具请求，工具在工作资料的独立应用实例和后台虚拟显示中执行。会话同时检查用户、UID、任务、显示、观察时效和资源归属。主屏与外屏输入必须为零；界面流畅度、温度及持续后台运行需要另外实测。

## 581 改动

相对已安装的 579，修改 26 件源码、增加 9 件，未删除源码。更新涵盖：

- 通讯录根任务识别、原收据核对、保留任务的清理和恢复；新 OEM 现场仍待本版真机回归。
- 商品查询沿原查询时钟等待结果，避免反复读取同一加载页提前耗尽结果观察；输入和页面时效检查保持。
- 携程本机号码一键登录页识别，遇认证要求明确停在账号边界。
- 备忘录字段、后台任务历史核对和已结束资源恢复的既有修复。
- 两个明确锁定的 passive native 成员；打包和构建不调用其维护入口。

公开源码中的全部 Java 和七件新增 C/H 实现与 owner 原字节相同。唯一的公开适配将历史 native producer 的私有路径改为显式配置，保留其十个原函数和编译命令。[源码来源](SOURCE-PROVENANCE.json) · [native 来源](NATIVE-PROVENANCE.json)

## 已验证的手机业务

原 579 已完成两个完整本地 Qwen NPU 工作流：Notally 新建、保存、返回列表、重开逐字读回，以及计算器 123+456 的真实结果核对。两者均核对模型退出、App 后台资源清理和外层释放，物理显示输入为零。这些历史成功按 579 保留，581 升级后重新验证。[备忘录事实](../../NOTE579-QWEN-FACTS.json) · [计算器事实](../../CALCULATOR579-QWEN-FACTS.json)

579 商品查询停在加载结果，携程查询到达本机号码登录页，通讯录原任务未完成；它们不能计为成功。53 项 App 回归清单已准备，目录出现、单字段读取、完整业务和实际下单分开验收。

## 携程与主屏

当前携程后台路径使用用户 10 的独立实例；源码不会仅因用户 0 的主屏存在同包名 App 而拒绝。579 原任务已选择日期并提交查询，随后遇到未被旧识别器覆盖的一键登录页；返回后的页面变化导致旧动作失效，最终耗尽任务预算。该原件支持登录页识别与观察时效这条失败链，未证明由主屏已有任务造成。

Android 的 display 参数本身不足以隔离任务；还须保持独立用户实例、UID、任务归属和输入路由。登录页写明未注册号码会自动注册，账号操作按用户实际授权处理。[AOSP 启动策略](https://source.android.com/docs/core/display/multi_display/activity-launch) · [工作资料](https://developer.android.com/work/managed-profiles)

## 构建、研究与清理

独立公开构建完成原八个步骤，其完整 JAR、2,442 个 class、DEX、资源和 94 个 runtime 成员与 owner 一致。公开 APK 使用公共身份并排除三件旧私有资格资产，属于未签名构建产物；实际升级使用原证书签名包。[构建](BUILD.md) · [依赖](DEPENDENCIES.zh.md) · [构建结果](PUBLIC-BUILD-RESULT.json) · [成员比较](PUBLIC-BUILD-COMPARISON.json)

- [使用说明](USER-GUIDE_ZH.md)与[逐版本验收](VALIDATION.md)。
- [模型选择与 Hexagon（586 归档研究资料）](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MODELS.zh.md)、[较大 MoE（586 归档研究资料）](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MOE-RESEARCH.zh.md)和[GUI 模型研究（586 归档研究资料）](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-GUI-MODEL-RESEARCH.zh.md)。

已实际删除的两批 HOST 冗余合计 14,499 个文件、3,103,943,376 字节逻辑内容。手机 74 件未选中模型候选共 28,126,473,329 字节，仍待新鲜完整占用检查及精确删除；保留选中 Qwen。候选大小与实际回收分别记录，尚未声明最终清理完成。[清理事实](../../CLEANUP579-PROGRESS-FACTS.json)
