# 手机验收：589 已安装；588 实测按原版本补记

实际 589 已从 588 保数据升级成功，原 Qwen / NPU / 8192 / 4 配置保持；安装前后完整身份、运行时、模型、历史和归档及空闲检查已核对。**589 已有 2 个完整 PASS / 2 个 App**。Qwen Notes 经 1 轮模型和 5 个工具动作完成保存、离开列表、重开后的精确内容读回。Qwen Calculator 经 1 个路由请求、1 个业务模型轮次和 8 个工具动作完成清屏、六键输入与等号，fresh AX 核对 `731*29 = 21,199`；没有直接键入结果。两例均核对模型退出码 0 与有效回执、broker 退出码 0 / EOF、内层 live/recents 消失及自身外层释放，主屏输入为 0，未调用外部模型。[Notes 原件摘要](PHONE-BUSINESS589-NOTES.json) · [Calculator 原件摘要](PHONE-BUSINESS589-CALCULATOR.json)。Calculator 早前两次创建因外部任务占用而在 Start 前拒绝、输入为 0，保留为独立准备记录，不记作 App 计算失败。其它 589 业务没有据此计为通过。安装中的空闲观测不代替下一任务的现场准入。[安装事实](INSTALLATION589-FACTS.json)

[588 历史实测补充](HISTORICAL588-PHONE-CHECKPOINT.md)记录 588 的 **3 个完整案例 / 2 个 App**：Qwen Notes、Mini5 Notes、Qwen Calculator 均有原业务证明、模型与内层清理以及自身外层释放。588 Ctrip 已核对日期、8 项表单字段及实际查询接受，但终态为 `AUTHENTICATION_REQUIRED`，航班结果与票价均未验证。没有执行登录、协议勾选或注册。另有 HOST 四份 GGUF 的实际清理，未删除手机权重。[逐案脱敏原件](PHONE-BUSINESS588-NOTES-AND-FLIGHT.json)

## 以下完整保留此前发布时点的原文

下面原文中的“当前”“待验”和通过数属于当时的 588/586 历史；588 后续结果以上述独立补充为准，不改写旧快照，也不把历史提升为 589。

# 手机验收：588 已安装，新业务待验

## 588 本次已核事实

588 已完成原证书一次签名和从 586 的正常保数据升级；运行时、当前模型、设置、无障碍、历史及完整归档保持，原安装前后无额外虚拟显示，主屏/外屏输入均为 0。实际签名 APK 的 SHA256 为 `bc9a91de75aea546c947ef2a72772b3dc2773b7f2e65b4f9419d7144bec3b305`。[安装原件摘要](INSTALLATION588-FACTS.json)

**588 新业务目前待测，完整 PASS 为 0。** 新日历读图与模型关闭实现已经 HOST 合格，尚不构成真机业务、模型退出或断线成功。安装时的 idle 是当时观测，不用于以后任务直接准入。

以下 586 的携程失败、Notes 五步目标完成而当时退出未闭合，以及 582 的四项完整案例仍按原版本保留。携程原约 8 秒 proof/local deadline 余量与约 2.1 秒 freshness 余量分别记录，不将前者当有效重读预算。公开独立 APK 与私有实际安装包分开，未把公开包记为装机。

## 以下为 586 及更早版本的保留记录

当前安装为 586。控制器及普通 UI 已完成实际发布；当前版本的模型比较、业务和清理分别记账，见 [STATUS.json](STATUS.json)、[INSTALLATION586-FACTS.json](INSTALLATION586-FACTS.json) 和 [HOST-CONTROLLER586.json](HOST-CONTROLLER586.json)。53 个业务 App 与 8 个辅助包是范围，不是通过数。下文完整保留旧版本的事实及失败，不转记为 586 成绩。

## 586 实际携程失败、Notes 业务核验与退出状态

此前锁前拒绝的创建记录保持。后继任务通过创建并由普通 UI 一次 Start 进入本机执行，两轮 Qwen 后实际点击航班入口一次。结构化查询为北京→上海、2027-01-20、1 位成人、单程经济舱，字段与原任务一致。打开日历时，`final_input_read` 返回 `GENERAL_APP_CHILD_UNAVAILABLE`；该次最终读取约 400 ms；原 proof/local deadline 尚余约 8,072 ms，但从原 began 起计算的 2,500 ms freshness 窗口仅余约 2,100 ms。两种期限分别记录：前者不是可用于重新读取的有效预算，不能据此延长原新鲜度窗口或推断重读已获准入。日期点击 `dispatch_attempted=false`、日历 `input_attempts=0`，查询未提交，业务目标未完成。主屏与外屏输入均为 0。

原任务及资源终态报告模型清理已知、退出码 0、broker 退出码 0，并核定内部 live task 与 recents 已不存在；自身外层的独立 release 成功，`other_tasks_modified=false`。这些清理结果不把失败业务改记 PASS，也不据此归因底层 AX 失败。当前 capture 只保存了第一轮完整 App/native 回执；第二轮与整段 worker 退出的完整 native 回执没有进入这份采集索引，退出事实在此引用原任务/资源的清理报告，不宣称已逐轮独立重读全部 native 原件。

脱敏原件引用：任务终态 38,888 B / f83b0547ab1c42444506c29b78f1b50dca93f19d8d791bc8eadbf8abb2d3bc4b；资源终态 5,916 B / 606d8229186c289d96c5d0cacb5f5f9414aa2f119e69871abaff27a6d98cfc67；日历终态 2,989 B / 46e8be43fcbe579c1cfb10c3d67c078d246c20a22ffcce695d732929d6a078b5；最终输入读取 24,434 B / dfbfac6129cf0e81139f094b32a947a790652a5b4c60d4e6c6f181c49eb09be9；自身外层释放 5,318 B / 0d566e76cfe698d8c93b151749194cee7a2b44d002e7eb8ef1aa9ed6b1f7e0db。公开材料不含原始 AX、任务标识或设备身份。

之后早一轮 Notes 创建在另一任务占用的 HOST 锁前被拒绝，Phone 创建 0、Start 0，未产生业务结果；该准备拒绝保留为独立历史。

再后的一轮 Notes 使用已发布的同版 Mini73 HOST 修订，实际创建外层并由普通 UI 执行一次 Start。后续只读补取的原 General 终态及资源记录均确认业务目标已完成：`goal_verified=true`、`tool_workflow_complete=true`，1 次 Qwen 请求、5 个接受的工具输入，创建、填写标题、填写正文、离开到列表、按唯一标题重开全部成立；fresh AX 对标题和正文的逐字读回也成立。内部 display/profile 已释放，broker 退出码 0、EOF 已见且没有输出溢出。业务流程已核实，不能再用早期 active-only 投影的 goal=false 将它记作业务失败。

整体退出仍未闭合，**本例不计完整 PASS**。两次有限 Stop 后活动日志仍为同一份原字节；之后的限定只读诊断确认原模型 worker 仍存活，4 个线程、状态 S，观察到 futex 等待。native 原收尾回执记录 1 个请求完成、CLOSE 已处理、SDK destroy/deinit 返回 0；这些字段不等于操作系统进程已退出，也不足以解释具体阻塞根因。原 10 分钟任务期限及 900 秒外层期限均已届满，未达到空闲门，外层尚未正式 release。NPU warm worker 的退出链正在 HOST 诊断和准备修复，尚未作为新生产修复安装或验收。

早期 capture 明确延后读取完整任务详情，后来已通过独立只读诊断取得原件。原活动日志 13,477 B / f9ae95e8aac69bb60cbdb0a26cff2fbbb222000d102161af3a40b2f2bd69352c 只描述清理未确认；不能把 deferred 采集写成原回执缺失。原 General 业务终态为 216,623 B / fb7d01cd44a8b981b5dbd61a989e1177a1f74a85977d6c23e83d7b5ec099f872，资源终态为 5,410 B / 4ae4dac2f9e2c303fd6cc44b941ea8256aece454332bdf152441c69a3670df92。native 收尾回执为 854 B / 92aa2da3beec1290a6e51ed169e666ab631024e70028001141a06ec5a085a1fa，App session 回执为 2,776 B / 91a4c413402cf2a81ac01dad8f1f4fe23c91620ccfadda582d9aceae7021e294；后者保留真实 Process 退出未确认。最后一轮有限 Stop 的完整 stdout 为 117,707 B / a4261eafb9218374b033f257fba17b3fb976d7648689c63b19fe7e82cfb2ac2b，随后 capture 为 117,510 B / fdd7bb0a6602c1665b147e393890b5d9d3a3215ec843064fdcde2dd9c7893e64；命令退出码 0 不等于模型进程退出或完整验收通过。

另一个同版 C586 的 Mini 当前 73 成员 metadata 与精确读取容量修订已实际发布，APK 未变；它与已收录的原控制器发布并列保留。该新修订没有执行下述携程任务，也不增加业务 PASS。其发布回执为 1,545 B / ed4fc79776d1358c852c890d4f47da082fed60ac0e828e60168d6d4e01716062，BINDING 为 879,201 B / 88b65ff9601b98dba3966a5f5b1e21a9b920f2fdf7daaeafd5f5b29021a73831。

585 revision 2 的控制器曾真实发布，原回执为 1,546 B / 1cb2e41c2e82f45b4915afe3d62698ca2d4737f515caa70eb4b51a9eb3e3f3b7；其新创建随后在外部正常升级 586 持有的 HOST 锁前拒绝，Phone 创建 0、Start 0。该结果与下文 revision 1 的容量拒绝分别保留，不因后继升级改写为 585 业务通过。

## 独立 585 构建杂物清理

本方独立的 585 构建杂物清理已完成：3 个旧未对齐 APK 与两棵 loose classes 内的 4,921 个类文件，共 **4,924 个普通文件**删除，0 保留、0 再出现，当前依赖末检通过。目录、源码、正式 JAR/aligned APK、模型、当前运行库与工具链保留。逻辑大小 273,576,925 B、原分配量 285,614,080 B；同期文件系统可用量净增 163,418,112 B，受并行写入影响，不等同删除量。此批单列，不加入 [HOST-CLEANUP586.json](HOST-CLEANUP586.json) 的另一接续累计口径，Phone 操作为 0。执行原件 1,380 B / 60422e98e4caa8acfbd9f051bd27882f52d4b9cde58642f8c69c47c898a5e3a6；ledger 1,947,312 B / 823913e5c0a61882dd56f028e8f11dba0f1bcac24c15d486c99fe373dea273dc。手机 43 叶模型退役不在此批。

## 585 阶段原记录


日期：2026-12-22（America/New_York）。585 已完成完整构建、标准签名及从实际 584 的正常升级，原模型与运行时保全。585 的业务结果按本版原件另行验收；下述 582 的 **4 个完整 PASS / 2 个 App** 保留原执行版本，不迁移为 585 成绩。 安装摘要见 [PHONE-INSTALLATION585.json](PHONE-INSTALLATION585.json)。只公开脱敏结论与散列。

## 585 当前安装与待验范围

正常升级完整原件 45,255,057 B / 0a1e6c80bb44f99bfc503ac9725e5adda53533b332ef35216408dce1f51e8eca 已由原执行终态及安装身份核验。正式签包 80,359,588 B / 8d093c322a248c41fcb40dac196b1c4c1a1bd5d7c3422437d2ff28059907bd64，唯一签名原件 4,905 B / 2a38afc655e15e45393a3be73fea49603c2a09b7fd6007320551938eddb42ff1。模型就绪与运行时保全通过；安装不计业务成功。

本版包含首页有限被动重采与商品错误主卡提示，保留实际 584 完整源码、benchmark、9 marker 和 native73。新业务、首页实际收敛和匹配模型比较须分别以真实原件记账；当前文档不从 HOST 资格推断手机通过。

## 584 历史阶段边界

584 正常安装原件 45,083,912 B / 2f3870ed91844105034e3ce1f61a80fe86058ff3c763802c42e2af8b734483b9 已完整核验，实际 C584 控制器也已发布。此前一次安装于检测到已有虚拟显示时在写入前拒绝；原失败保留。

初次比较在 attach 的历史 REQUEST 目录扫描阶段超时，0 Start / 0 模型请求，原外层已正常释放。准备脚本只将逐项 basename 子进程改为 shell 内置路径处理，保留全部校验和时限；后续导航包装问题同样在模型启动前停止并正常释放。上述准备故障不计模型质量请求，也不改 APK、模型或32请求范围。

584 正式已签 APK 为 80,375,972 B / 7a91674c679a23e31a61896ac37c26276d67836da290037ae03cadb6bc428fbd；唯一签名原件 4,939 B / b89704b492f1a5af4d5e47c87d0e43641781be26e02047d6d52984c954e61bfa。新增比较合同 123/184 与共享范围 98/437 是完整 JAR 的 HOST 结果，marker9 的 74 例也是 HOST 检查；这些是构建时 HOST 结果，不是模型比较或业务成绩。

计划中的 32 个 Qwen/Mini5 匹配请求保持待验，定义见 [BENCHMARK584.md](BENCHMARK584.md)。582 及历史任务的通过、失败与恢复原件按原版本保留，不能转记为 584 的结果。

## 582 安装与已验业务原记录

582 已完成完整构建、HOST 资格、独立公开重建、唯一标准签名及正常升级。正式包为 80,318,543 B / 2cbf23b936c54da3b29044b8f74b4d5f172eb381eb618d5fe82227f21c1d7678；唯一签名原件 4,908 B / 4cb31cca8343feb993e6bd0afd9eb75066a5597c289d12e5b3e0781f71fbcf4a。

正常升级完整原件 44,476,250 B / 284c1218412c2c8c450bac83576f303c4f20f7f94fa4a2194bf75c8e7064e736。实际安装身份与 582 签包一致，模型、运行时、偏好、无障碍、历史及完整归档保全通过，主屏、外屏、业务输入均为 0。该次安装后的 idle 只是原检查时刻的事实，不授予后续新任务。去标识结果见 [PHONE-INSTALLATION582.json](PHONE-INSTALLATION582.json)。

582 控制器已绑定真实安装并发布；28 个源、18 个 loader 与独立 Mini73 绑定已核验。发布不能替代新业务原件。下列当前业务已经按各自原始结果核验：

| 582 场景 | 业务结论 | 模型与收尾范围 |
| --- | --- | --- |
| Qwen 明确命名的 NotallyX 笔记 | 完整 PASS：保存、返回列表、重新打开并逐字核对 | 1 次业务请求、5 个接受的工具动作；内层清理与自身外层释放通过，主屏/外屏输入为 0 |
| Qwen 未指定 App 名的 NotallyX 笔记 | 独立完整 PASS，原业务及完整 capture 已核验 | 单独案例；内层清理及自身释放已核，不混入下面两项任务的三请求性能样本。标题中的旧版本数字不影响实际 582 身份 |
| Qwen 自动选择计算器 | 完整 PASS：731 × 29，从实际页面独立读到 21,199 | 1 次路由请求、1 次业务请求、8 个接受的工具动作；同一个 warm worker 完成两请求；清理与自身释放通过，主屏/外屏输入为 0 |
| Mini5 命名 NotallyX 笔记 | 完整 PASS：保存、列表、重开逐字核对 | 1 决策、5 逻辑工具动作；模型退出 0、清理和自身释放通过；标题与 Qwen 不同 |
| Mini5 计算器同句自动路由 | 推理前拒绝，0 请求 | 不记模型计算 PASS/FAIL；HOST reader 补表和零请求收尾已独立核验 |
| 小米商城 | goal=false，末页明确显示“数据错误，请检查网络是否正常” | 完整详情未通过；自身外层释放成功。仅确认页面提示，不推断底层网络原因 |
| 携程 | 尚未执行本版航班业务 | 4 次创建在前置检查拒绝，不计业务尝试成功或业务终态失败 |
| DeviceShield 普通只读首页 | 首帧失败：EXPLICIT_OBSERVATION_WINDOW_CHANGED | 内层与自身外层释放已核；不计首页 PASS |
| 其余普通只读首页矩阵 | 待实际验收 | 旧版本和 HOST loader/协议结果不转记为新版 Phone 执行 |
| 手机模型文件退役 | 待办 | Mini47 两个助手仅已打包，实际手机租约和删除资格尚未完成 |

**4 PASS 是四个独立案例（3 笔记、1 计算器），覆盖 2 个 App。** 原本方同版证明仅包含命名笔记和计算器 2 案例、2 App、3 模型请求；第三项无 App 名笔记及第四项 Mini5 笔记使用各自真实原件，不改原证明计数。业务结果与后续 release 的 cleanup-only 观察分开读取。

本方两任务的脱敏性能表见 [MOBILE-MODEL-RESEARCH.md#12-实际-582qwen-两项任务与三次请求](MOBILE-MODEL-RESEARCH.md#12-实际-582qwen-两项任务与三次请求)。App 请求耗时不是完整业务耗时，MemAvailable 是系统快照，不是模型内存峰值。没有功耗、温度或 FPS 测量。Mini5 同版笔记已单独完成，但标题与系统提示不同：独立准备 11,959.521141 ms、请求 5,000.021248 ms，不能把这 5 秒直接与包含初始化的 Qwen 请求比较。Mini5 Notes 脱敏原件为 3,468 B / 0d68a0b137a4394610423f93ed51df1fb20a3a6a128a3cabdcc89f04b864b00e；单项测量不构成跨模型排名。

当前证据索引：本方两案例证明 6,167 B / 55a986801bd9ee9d23b8d578adf2ead0ab6c8b242f150ac45d26e2350d8cef0c；三请求脱敏 JSON 10,817 B / 2232a2696ff8d8a7f2e904209701fc5a501e6301eec6120b4a756eada97b077b，配套 MD 2,610 B / c233310450cfa6095a3c3b412e3c2dd2cdd11abca0c1439855e8bb68e8071aec。独立案例的去标识原件如下；不发布原私有内容：

| 原件范围 | 字节数 | SHA-256 |
| --- | ---: | --- |
| 582 无 App 名笔记完整 capture | 1,956,896 | f7c3e4aeafc17a1cccd0dede37171e6be768e16c1e9b715cc38eb9b06ddcfb3b |
| 同一笔记 App 业务终态 | 216,710 | 3ac3bd8784fa905a877b1e63bdfdc9bcce5af5395d4ce03a3e6d9cffe5a2cc2c |
| 同一笔记自身释放 | 5,303 | f8a312493aeb0c36bb06267c206ce48ad85f007103d150f8ae3e5516f33ccfa1 |
| 582 商品 App 业务终态 | 251,863 | 7f2f846e720529214767f5ee08da7519137cccca64f896a90849970049ef5e52 |
| 商品末次页面观察 | 12,796 | 91a8924dc62fc9e98bc9c22401b1aaef792853030ccb706f17e27dfc9e8f00fd |
| 商品自身释放 | 5,277 | 41408b514241e36226ac79948c8a9de83879f8e0e7e5c98754217ab666c6ba48 |
| DeviceShield 只读首页 App 终态 | 3,208 | 9ef45fd111eb48305ddcba18e53d1ce066d64983833a005d1c54d754c294c9b8 |

无名笔记的原业务 capture 中 goal/runtime/target/cleanup 为 true。后续 release 中 goal/runtime/target 为 false 是 cleanup-only 投影，不覆盖原业务成功；商品失败也不因 release 成功改记 PASS。

## 579 历史业务与恢复

签名、安装、业务与恢复分别记账，历史 557/558/579 不转记为新版通过。

| 579 场景 | 实际结果 |
| --- | --- |
| 明确命名的自然笔记 | 完整通过：同一任务 29 独立原件，1 模型请求、5 子动作，保存、列表、重开逐字核对；0 物理输入 |
| 无 App 名笔记 | 本地模型从目录选中 NotallyX；业务动作前历史保护拒绝，恢复不改变失败 |
| 携程 | 2027-01-20 已实读/选择，query 输入曾接受，后进入登录页；未取得真实航班结果 |
| 小米商城 | 三个搜索输入接受，后仍 loading；完整结果/详情未通过 |
| 通讯录模型域 | 实际侧根及未启动模型清理回执问题；模型业务失败。之后独立资源维护、原 App marker 退休及自身外层释放已闭合；不改写原业务 |

命名笔记的旧 collector 因未加引号 owner 解析拒绝，原失败及原 STATE 保留。补充 reader 后收齐 29 份同任务原始字节，经原 general_reconcile 和完整 runtime/工具/读回/清理验证通过；没有重跑业务、模型或改写终态。最终原件 36,786 B / d807465482cf0d0ca034db8f374e1e06c71747353f1a4d5849bdd76349582b58，goal/runtime/target/tool/cleanup 全 true。

579 正式包 80,261,024 B / 6062b6018548c32d69f8aedd2d2a508c782a6c48bd58a2ea6c0b51e561a89128；普通升级原件 43,622,856 B / acc7acee3ef736d25d64c57a89005ec9cf4814068b7ef2b1b16bde275273cbb4。已发布的 Note 补充控制器绑定为 704,265 B / c690ce28703a3f74a7b4438572699fd31e44267e0b83076ce9404f6f9f97189f，未覆盖旧控制器或 sessions。

历史 581 r2 已签包 80,322,639 B / 6a71c1ed156690d36c8394ef1a5131085ee5a7e9d7fe7ac11135d5141e0643eb；唯一签名原件 4,938 B / ae6309335804c22ec0b8007811855f87d03d4a4c85c408379b27c43ee79c42b0。7 标准命令全 0、payload 不变、无 INTERNET 权限；当时记录为未安装，不将这份签名或 HOST 结果改标为 582 业务验收。

579 Contacts 的原 App 恢复结果为 5,307 B / 2f80331f29aef1c69c86d1398f34f56b8863dd0322cc8b71f4aa45edb9ac71cf：active=false、cleanup_known/current_absence=true，由 App 退休原 journal；原 prior claim 保持，旧清理 RPC 未重放。自身外层释放原件 8,169 B / f842eb8b4d60ca0feba3251d31d52d9bd777cc9a54f77c5d83dab17e95d2e329，owned_release_verified=true。两者不公开 private journal、request 标识或手机原文。

## 566：保留的前驱失败

566 的 NotallyX（com.philkes.notallyx）自然请求曾被字段解析器判为未声明完整本地写入；模型正确选择新建，但确认超时。579 两源修复已用原 owner/原 AX 做完整 JAR 回放；之后明确命名自然笔记的手机全链通过见上节，旧 566 失败不改写。

另一条 566 笔记因最近任务历史变化停止，原资源恢复与外层释放后来完成；原业务仍失败。baseline 只有摘要，不能确定某个具体任务的变化原因，也不把 Dormant 只读发现修复说成已解决该次变化。

## 561 历史：签名完成，原升级未准入

正式包 80,252,832 字节 / 623c70a2083a96583cfe7f7a8acbe438108b44e577c3833ea7e02a00aa834e28。原签名结果 4,952 字节 / 2b5b740683c9a8cda2c2ebeb63422ae088a034379a051daa7f28657f6d06270f；实际签名一次、7 命令全 0，产品 payload 不变。

正常升级首次准入发现已有 Explicit 只读任务资源未确认退出，17 条只读检查后停止；没有执行安装、没有安装 WAL，也没有对目标业务或物理屏输入。原任务恢复和资源身份按既有合同核验。原先因版本漂移而未执行的旧方案仍不计成功；后续独立的精确资源维护及 App-owned 收尾已经闭合，两者分别保留。原 HOME 失败不变，不能改写为首页通过。

该历史版本新增通讯录模型只读入口，并修复商品搜索的阶段读取预算。HOST 资格与签名都不能代替本版手机业务通过；也不将旧版本任务计作新版本验收。完整源码父 560 未安装。

## 558：已完成与未完成的任务

原安装完整回执 42,466,726 字节 / d940d1c1b093d8cefe73a0d07ccf028f974cf33feb75249299ee946ce40a31eb；APK SHA-256 185f0a0b71a28a9d353723280a93201cd12f87cb1657edc8c99d68cf0a1f27c5。该历史记录把安装、模型准备和运行配置保全与业务结果分开。

| 任务 / 模型 | 真实结果 | 范围 |
|---|---|---|
| NotallyX（com.philkes.notallyx）/ Qwen3.5-4B | 完整通过 | 1 模型回合、5 accepted 工具输入，保存、离开列表、重开后标题与正文逐字核对；模型退出和清理有原件 |
| NotallyX（com.philkes.notallyx）/ Mini5 15B-A2.5B | 完整通过 | 独立任务同样为 1 模型回合、5 accepted 输入及完整保存/重开核对；不是把早期模型“已保存”自述改成成功 |
| 计算器 / Qwen | 完整计算业务通过 | 731 × 29，8 个真实子动作，独立读取当前 AX 的 21,199；未将模型答案作为计算结果证据 |
| 携程 / Qwen | 未完成 | 558 两模型 / 两动作后日期复读被拒，query 未 accepted；不是 557 的登录页任务 |
| 小米商城 / Qwen | 未完成 | 打开搜索、输入关键词、提交三步 accepted；提交后的两次读取后到达 FRESH_CAPTURE_LIMIT，未证明最终详情 |
| 通讯录普通模型路由 | 不计通过 | 旧 General 入口不适用双 UID；561 增加独立模型只读域，须新版本真实任务验收 |

两项笔记使用相同测试正文和不同标题，但提示、tokenizer 与生成上限不同，各只有一次，不能当作公平性能排名。[PHONE-MODEL-COMPARISON558.json](PHONE-MODEL-COMPARISON558.json) 公开去标识指标；完整边界见 [MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md)。

| 原件 | 字节数 | SHA-256 |
|---|---:|---|
| 558 Qwen 完整 capture | 1,940,326 | 71d775d8d7e240ca04d582bbbec04eb279550deae2ea206482444cd211d4392c |
| Qwen App 结果 | 217,266 | e5dd23bd622b59d639f3ab29066197296e664382bdded364b7a30555a7fcbb01 |
| Qwen native receipt 容器 | 14,201 | 5875b67588009c35a6ae17e51ccc8cb3164a8b48b73af412f64803a79bcfa556 |
| 558 Mini5 完整 capture | 2,183,990 | a4ce77645f98ffa442fbe27975fe68aa52534184a559b30da74aab64df861412 |
| Mini5 App 结果 | 211,963 | a22be68d946d1fa0bc6cea1062c1e675018182fa3ef3006bb94253d701a54362 |
| Mini5 native receipt | 1,791 | d103c907df8395921d620b1cd46c5cf467d621dab00df5c5a603ec7549f686d8 |
| 558 计算器 App 结果 | 70,101 | 898e61dc880171459909e86f44c04db0263d84b681b49aec184b1fadf8fbcf89 |

## 557 的保留记录

557 原安装回执 42,082,834 字节 / ae265572a9b583c6b590588fc87029776dac413b3bccd18adbbd1b110ea520b2，安装与保全通过。计算器的 SingleAX 只读任务实际通过，不等于整页或计算业务通过：该 case 回执 35,792 字节 / 78bc7eaf310442aca3a80a4c1aa0a29e8d04b8e1ee0f8a8dc687cf1047fb00f7。已有航班任务核对路线、日期、人数及舱位后执行查询，当前原生路径停在登录页；游客入口待实测。识别后停止与资源释放不算查得航班，也不证明所有携程搜索强制登录。

557 商品首页曾因动作最终校验过期失败。558 已在实际手机上通过这三步搜索输入，后续读取预算问题另列，不能把两个版本的失败混成同一个原因。

## 历史任务

| 版本 / 路线 | 真实结果 | 范围 |
|---|---|---|
| 554 Qwen / Notally | 完整通过 | 1 模型回合、5 typed 子动作；保存、离开、重开，标题正文逐字核对；运行时、目标、工作流、清理均通过 |
| 554 Mini5 / Notally | 未完成 | 6 回合、5 generic 输入；创建/标题/正文进度 true，离开/重开 false；两次搜索和“已保存”自述不作保存证明；清理通过 |
| 554 Qwen / 自然航班请求 | 未完成 | 原报告短语没进入 typed 查询，通用点击等待确认到期；556 修解析并实际进入查询 |
| 554 Qwen / 搜索并读详情 | 未完成 | 原请求无完整 typed 详情链；后续版本的独立结果在上表列出 |
| 556 Qwen / 原航班请求 | 未完成，停在登录页 | 日期与查询真实执行，工作资料携程出现验证码页，最终到期；不靠放宽权限或加预算解决 |
| 556 Qwen / 计算器只读 | 模型前拒绝 | 误入需要 click 的 typed 资源门；557 已修分流并通过只读复测；558 的完整计算业务另列 |
| 556 Contacts 普通模型读取 | 模型未启动 | 双 UID 不属于普通 General 域，broker 拒绝；之后 App 恢复与两个外层资源释放通过，不记业务成功 |
| 551 | 无业务 Start | 实际安装及普通 UI 模型设置通过，随后采用其他版本 |

554 Qwen native 为 206 入 / 49 出，约 14.803858 秒、decode 16.59787 token/s；App 约 14.827 秒。HTP0/no CPU fallback 声明保留，hardware_execution_independently_verified=false，不当作独立硬件计数器证据。

| 原件 | 字节数 | SHA-256 |
|---|---:|---|
| 554 Qwen 笔记完整结果 | 1,954,874 | 3d995412a1a6641e9a3a7fbd247d1eb525bad2cf5d1520660c064abcd50aa9d1 |
| Qwen release | 5,297 | 30ef81b43efc510939f99e065308896a6bcb61f4cea5d87eff487446000c4d21 |
| 554 Mini5 App 终态 | 94,385 | 2790aabea58360131b9774bd3a280c9b638330b738859226d95a1fff845c9584 |
| Mini5 完整 capture | 2,666,442 | 917323b69700f4d30307266ed9fdb29f15312d13e60daa9954395e618b25bdf3 |
| Mini5 release | 6,739 | 335e9b79369bef7a971826eb6f99e54f2dab19a4b6ac1f986d2da29778711a7b |
| 556 航班登录页观察 | 45,885 | b9f1c31a0b00a851bcef5ba6beaf830695d9ae5a7061e0d4e1438f9a2bdfe46c |

549 原记录见 [PHONE-ACCEPTANCE549.md](PHONE-ACCEPTANCE549.md)；547/549 对照见 [MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md)。不跨版本拼成一次成功，不以一项成功代替全 App 覆盖。

## 隔离与未测

所列任务使用已拥有虚拟显示，没有物理主屏/外屏输入。归属检查保留其他用户任务，不冻结整张主屏 UI。主屏流畅度、拔线续跑、重启恢复没有专项验收；不靠启动媒体播放或采集充当只读通过。工作资料登录与个人资料独立，失败和恢复记录均保留。

## 本次 HOST 精确清理

另一个独立维护回执确认：7 个旧未对齐 APK 和两棵 loose classes 内的 4,876 个类文件，共 4,883 个普通文件已删除；0 保留、0 再出现，逐叶租约全部成功，当前 582/C/U 依赖保全。目录本身、正式 JAR、aligned APK、源码、当前运行库与工具链保留。

逻辑大小为 593,071,193 B，原分配量为 605,048,832 B；同期 `df` 可用量净增加 555,970,560 B。可用量受并行写入影响，不等同删除文件的大小，也不与其他维护记录合加。此项没有删除手机模型或计入手机业务 PASS。

执行原件 1,378 B / df79be7593fc0873f04502a1b9adf36bc9e419e3f66acc4c6a7fe897ee5a4d5b；逐叶 ledger 1,931,125 B / 5cb579a9e67696d22ec6a18df8606a9f462cb2e14623317e389b6701c111ad1f。原终态已核验，本次文档更新没有重执行清理。

## 585 首次 HOST 创建准备拒绝

C585 revision 1 的第一次携程创建在 HOST 准入时停止：CREATE_AND_REVIEW 读取 1,261,443 字节的 BINDING，超过该入口遗留的 1 MiB 上限。错误发生在调用 driver 前，Phone 创建为 0、Start 为 0，未进入携程业务；这不是手机 APK 的执行失败。原监督结果 2,120 字节 / e0de13f9a32e709eee6b4978ab48fad8da5316f535d6badc9db3e504d90b4d33 保留。revision 2 正按实际固定输入长度作定点修复，尚不据此声明重试成功。新 585 业务验收仍待实际原件。
