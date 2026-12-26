# Hepta 589：手机本地模型与后台工具任务

> 历史快照：589 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

当前正式安装版为 **589**。同版本已有 **3 个完整业务 PASS，覆盖 2 个 App**：Qwen Notes、Qwen Calculator、Mini5 Notes。每项均核对原业务目标、模型退出、后台目标资源清理和自身测试控制页释放。小米商城本轮在三次搜索输入后返回 App 自己的数据错误，目标未完成，内外层已释放；根因仍在只读诊断中。

默认使用 **Qwen3.5-4B Q4_0 / NPU / 8192 上下文 / 4 线程**；Mini5 是已有 Notes 完整实测的选项。两模型的单次笔记请求不构成公平性能排名。独立 Qwen forward 基准的 8 条 native 请求与 4 次正常关闭已核对：格式 8/8、精确参数 6/8；完整 32 请求双模型比较尚未完成。

[中文使用说明](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/USER-GUIDE_ZH.md) · [User guide](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/USER-GUIDE.md) · [当前手机结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md) · [逐项能力边界](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/APP-COVERAGE.md) · [机器可读状态](STATUS.json)

## 当前已验证的业务

| App / 模型 | 原任务完成标准 | 589 结论 |
| --- | --- | --- |
| Notes / Qwen | 创建、填标题正文、保存、返回列表、重新打开并逐字核对 | 完整 PASS |
| Calculator / Qwen | 清空、输入六个按键形成 `731*29`、按等号，从新 AX 读出 `21,199` | 完整 PASS |
| Notes / Mini5 | 一次模型决策、五个工具动作，保存后离开和重开，精确核对内容 | 完整 PASS |
| 小米商城 / Qwen | 搜索后读取商品，并在需要时进入详情独立核对 | 本轮 `APP_REPORTED_DATA_ERROR`，未完成；清理通过 |
| 携程、其它 App 与后台 HOME | 按各自原业务或只读合同核验 | 沿当前记录逐项列示；不把启动或旧版本结果算作通过 |

证据：[Qwen Notes](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-BUSINESS589-NOTES.json) · [Qwen Calculator](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-BUSINESS589-CALCULATOR.json) · [Mini5 Notes](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-BUSINESS589-MINI5-NOTES.json) · [Product 失败](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-BUSINESS589-PRODUCT.json)。

588 的三项完整业务和携程认证前置停止保留在 [588 历史实测补充](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HISTORICAL588-PHONE-CHECKPOINT.md)，不迁移为 589 成绩。历史文件、失败原件和已发布 Git 历史保留；当前指南只描述 589。

## 本机执行与使用边界

用户从手机中的 **Hepta 本地助手**普通主界面确认勾选“通用任务 · 本机模型操作所选工作资料应用”，通过“本次应用…（更改）”选择工作资料 App、输入指令并按一次“开始任务”。模型通过“选择本地模型”选择并“保存”，在主卡核对当前模型和文件；日常使用不需要 HOST create / release。只读首页和通讯录的目标使用独立的“选择其他工作资料应用”选择器。任务由手机 APK、本地模型、固定运行库、root 后台 broker 与无障碍通道执行；HOST 用于安装、受控验收和证据导出，不逐轮代替本机模型选择工具。

目标 App 使用工作资料副本，账号和数据与个人资料分开。首次隐私、登录、验证码、协议、注册、购物车、订单和付款均保留各自授权边界。Hepta 没有 INTERNET 权限，不代表商城或旅行 App 不需要联网。

现有测试的物理主屏、外屏输入为零。源码检查不会仅因人工切换主屏 App 或滚动就要求画面冻结；但人工并行使用体验、拔 USB / HOST 退出、锁屏、重启续跑、功耗、温度、帧率及独立 GPU/NPU PMU 仍未完成实测。零主屏输入不等于零资源影响。

## 其它已核对事实

两项后台 HOME 观测到欢迎或隐私初页，属于初始画面与只读清理证据，不是正常首页语义或完整业务。剩余 18 项首次批次在第 1 项创建前被另一活跃基准标记拒绝，目标 App 启动为 0；不新增业务失败或覆盖数。

六个指定旧原型包已实际卸载，个人与工作资料均确认缺席，当前 589 及其它包、角色、输入法和无障碍设置保持。此项不等于手机模型权重已删除。独立基准的原 HOST 路径拒绝和旧记录保留；64 份固定原件补采与评分没有新推理。[范围与原件摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/VALIDATION.md)

## 源码、安装与公开构建

| 项目 | 固定交付 |
| --- | --- |
| 完整 owner 源 / Java / 类 | 1,911 件 / 551 件 / 2,473 类 |
| 公开文本源码 | 765 件，551 件生产 Java 与 owner 全部相同 |
| 完整 JAR | 7,337,661 B；`033047a6f73ce1505187616492b95067d1acec022e2d7e7970fd022ba910938c` |
| 实际签名 APK | 80,421,111 B；`52117ff132ba84494c049f81e63ba241c3a880960cc1457dcb50a7df9bb613c0` |
| 公开 unsigned APK | 80,139,325 B；`84cfa3c3f1b4d5b7dc971a393b0d33bb2274bb6ffb6089cc729e5a90a9abb04b`，未签装 |
| Native 相对实际 588 | 74 件：72 保留、1 runner 替换、1 独立 force helper 新增 |
| 独立公开构建 | 八步退出 0，完整 JAR、DEX、资源及锁定 native 成员已比较 |

直接源码父为 586，保留同伴 588 恢复 UI；实际安装前驱为 588，这两种关系分列。公开构建使用 1,060 B synthetic corpus，owner 使用私有 6,894 B corpus；私有资格资产和签名材料不进入公开树。公开 unsigned 不能称为实际私有签名 APK 的整包复现。

589 包含有界日历完整图重读、首次 close 提交时钟、原 generation 绑定 force helper、检查 SDK 收尾和文件关闭后退出的 native 终态路径，以及恢复 UI 锁顺序改进。普通成功任务的退出证据不等于所有强制退出分支已在手机验证。源码、原 HOST 资格和故障保留范围见 [VALIDATION.md](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/VALIDATION.md)。

[构建配方](BUILD.md) · [公开构建结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT589.json) · [成员比较](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON589.json) · [安装事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/INSTALLATION589-FACTS.json) · [HOST 资格](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HOST-QUALIFICATION589.json) · [Native 来源](NATIVE-PROVENANCE.json)

记录日期：2026-12-22（America/New_York）。每次新任务仍须按当时实际身份、完整空闲和原任务边界准入；本文不提供未来空闲证明。
