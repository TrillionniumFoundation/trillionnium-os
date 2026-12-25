# Hepta 589 — 完整源码、公开重建与待验状态

当前源码对应已完成构建、原证书单次签名和从实际 588 保数据升级的 **589**。生产源码以已审 586 为父本，并保留同伴 588 的两项恢复 UI 改进；本次安装原件已独立核对。**589 已有 2 个完整业务 PASS / 2 个 App**：Qwen Notes 与 Qwen Calculator 均已核对原业务目标、模型与内层资源退出及自身外层释放。其它业务与 32 次 ABBA 比较仍待验。[Notes 原件摘要](PHONE-BUSINESS589-NOTES.json) · [Calculator 原件摘要](PHONE-BUSINESS589-CALCULATOR.json)。构建、安装、业务目标和完整清理分别记账。

此前实际 588 已完成 3 个完整案例、覆盖 2 个 App：Qwen 与 Mini5 各一项 Notes、Qwen 一项 Calculator；Ctrip 的日期与查询提交已核对，但止于认证页，不计完整通过。详见 [588 历史实测补充](HISTORICAL588-PHONE-CHECKPOINT.md)，不迁移为 589 成绩。

## 本次交付

| 项目 | 已完成事实 |
| --- | --- |
| 完整 owner 源 / Java / 类 | 1,911 件 / 551 件 / 2,473 类 |
| 公开文本源码 | 765 件；全部 551 件生产 Java 与 owner 逐字相同 |
| 完整 JAR | 7,337,661 B；`033047a6f73ce1505187616492b95067d1acec022e2d7e7970fd022ba910938c` |
| 原证书签名 APK | 80,421,111 B；`52117ff132ba84494c049f81e63ba241c3a880960cc1457dcb50a7df9bb613c0` |
| 公开 unsigned APK | 80,139,325 B；`84cfa3c3f1b4d5b7dc971a393b0d33bb2274bb6ffb6089cc729e5a90a9abb04b`；未签装 |
| Native | 74 件：72 件保留、1 件 runner 替换、1 件独立 force helper 新增 |
| 独立公开构建 | 原八步全部退出 0；完整 JAR、DEX、资源和锁定 native 成员通过比较 |
| 实际手机 / 589 验收 | 589 保数据安装通过；Qwen Notes 与 Calculator 共 2 个完整 PASS / 2 个 App，其它业务待验 |
| 32 请求 ABBA | 已验证请求 0；不发布胜负或性能排名 |

[构建配方](BUILD.md) · [完整类清单](EXPECTED-APPLICATION-CLASSES.json) · [公开构建原结果](PUBLIC-BUILD-RESULT589.json) · [成员比较](PUBLIC-BUILD-COMPARISON589.json) · [签名事实](SIGNING589-FACTS.json) · [实际安装](INSTALLATION589-FACTS.json) · [当前状态](STATUS.json)

## 修复内容与范围

**日历最终完整图读取。** 只有完整 graph 构造中的私有、带类型的 child miss 才能进入原有的一次重读。保留目标、任务、年份证明、2,500 ms freshness、read/work/lease 时限以及真实 action 的原拒绝门。失败的局部图不会被交付；没有重放输入或模型请求。[源码和固定回归](tests/calendar-final-child-read/README.md)

**模型关闭提交时钟。** `LocalModelEngine.close()` 与正常 endTask 共享已审的首次提交 helper，使 submitted 标志、44 秒期限和 Future 的发布顺序一致。重复提交、executor 拒绝、异步竞争和中断均有固定 HOST 检查。它修复独立的 close 提交缺陷，不冒称是原已完成请求仍卡住的原因。[固定回归](tests/worker-shutdown/README.md)

**确实发送的有界 force。** Android 的 `Process.destroyForcibly()` 在已观察的 UNIXProcess 上继承了 TERM 行为；本版改用独立 helper 的严格 task/generation、进程身份和原 deadline 绑定。六个适配器在 Process attach 前绑定。返回有效信号回执仍不等于观察到进程退出；正常成功继续要求原真实退出、后代进程和资源收尾证明。它不按包清理或放宽未知进程门。

**native 最终退出。** 原 warm worker 已发表会话收据后，实际用户态栈卡在退出析构中的 vendor join。本版保留 SDK destroy/deinit 和收据发布，只在终态完整且必要文件关闭、输出 flush 成功之后使用 `_exit(status)`，避免再进入这条进程退出析构链；失败路径仍拒绝。父进程仍独立确认退出，收据本身不冒充退出证明。GenieX、vendor 库、模型和 SDK 版本未升级。[Native 来源](NATIVE-PROVENANCE.json)

**恢复 UI。** 保留 588 的 completed-task 恢复状态展示和锁顺序改进；不把显示信息当作 cleanup，也不自动发起 Start 或恢复动作。相关 7 案 / 13 检查在完整 589 JAR 上真实通过。

## 验证如何计数

当前完整 589 JAR 上新执行的是恢复 UI 7/13 和 benchmark slot 24/57。日历 22/239、close 11/181、force 40/45、cancellation 9/56 按已核完整类字节域继承；此前实际执行结果保留原 JAR 身份，不改标为本轮重跑。Native 终态退出 12 项、独立 helper 27 项另列。Mini 生产域是 50 类全同、1 类仅 environment/cancellation 绑定改变，不写成 51 类全等。旧预算组 35 通过 / 1 失败原件保留，错误码与提前拒绝语义在验证说明中解释。

[当前 HOST 证据](HOST-QUALIFICATION589.json) · [详细边界](VALIDATION.md) · [公开测试入口](tests/README.md)

## 使用与能力边界

普通 Main 页面在手机内建立后台虚拟显示、观察页面、调用本机模型和工具，并处理任务结果；HOST 控制器提供检查、测试编排和证据导出。发现包、现场可启动、只读 AX、typed 业务完成是不同层级。53 个业务包是已发现库存，不是 53 个完整业务 PASS。[使用说明](USER-GUIDE_ZH.md) · [逐 App 记录](APP-COVERAGE.md)

历史 Notes、Calculator、Ctrip、Product 和 Contacts 记录继续按原版本保存。586 Note 的保存和重开目标曾通过，但原任务退出未知；后来资源恢复不改写那份失败/未知记录，也不算 ABBA 样本。旧 586 Ctrip 最终 child 读取失败、后续 588 的认证前置停止都不能改称查询成功。没有购买、付款、短信或注册动作的新增授权。

## 公开与私有输入

公开构建使用 1,060 B 的合成语料。私有 6,894 B 语料、GOLD、真实 AX/窗口/进程原文、任务内容、设备身份、权重和签名材料不进入本树。公开 unsigned 与 owner 签名 APK 有明确成员差异，不能声称整包重现。第三方 native 输入采用外部锁定 bytes/SHA；本次 App 公开构建未重新编译 SDK 或运行 native helper。

同伴源码、原外部 runtime、OCR 来源、原 tests 和历史文档均保留。588 的公开报告、签装事实及 [发布时文档快照](history/published588/README.md) 保留；本版没有删除手机模型文件。

最后状态日期：2026-12-22（America/New_York）。任何新 Phone 操作仍须重新读取当时实际版本、完整空闲状态和任务边界。
