# Hepta 本地助手 — 557 源码与当前状态

557 已完成完整构建、HOST 回归、公开源码重建、正式签名和手机正常升级。原安装回执的 installed、model_ready_for_qualification、runtime_preserved 均为 true。**557 的业务验收仍待本版本任务回执，不据安装或 HOST 测试宣称通过。**

普通入口见 [USER-GUIDE.md](USER-GUIDE.md)，实际成绩和已知阻挡见 [PHONE-RESULTS.md](PHONE-RESULTS.md)。[STATUS.json](STATUS.json) 分列构建、签名、安装和业务阶段；历史任务不计入新版本成绩。

## 本次变化

相对实际 556，557 新增只读商品详情闭环：保留搜索校验，再由真实模型从当前候选选择商品，以新的目标、观察和动作来源读取详情并最终复读。不授予加入购物车、提交订单或付款权限。完整 JAR 与 HOST consumer 配对通过，手机详情任务尚待验收。

携程遇到已识别的验证码登录页时，以 AUTHENTICATION_REQUIRED 停止继续查询；不增加任务预算、不填写手机号或验证码。556 已支持完整自然查询指令，但实际任务因工作资料内未登录而未完成。

计算器只读页面请求不再进入需要 click 权限的 typed 计算分支。原点击、资源和授权校验保持；新分流已完成真实 556/557 类的有限 A/B 回归。

## 版本与边界

| 项目 | 本快照事实 |
|---|---|
| App | 0.557.0-local-bg-litert |
| 生产源码父版本 / 实际升级前驱 | 556 / 556 |
| 公开 Git 父快照 | 553，36acaa9b7d4b437ac2f575bd24c489e851679969 |
| 完整生产源码 | 1,865 文件、532 Java |
| 公开投影 | 725 文件，含全部 532 生产 Java |
| 完整 JAR | 2,388 类、7,035,085 字节 |
| JAR SHA-256 | 0b8d21bf72dfca725468f67affe993ac5002643d4c387dbdc0c73439c554eb57 |
| 556→557 生产差分 | 9 改、2 增、0 删 |
| 553→557 公开差分 | 14 改、4 增、1 项退出当前编译 |
| 当前原生差分 / 完整运行时 | 71 保留、0 替换、0 新增 / 92 固定成员 |

公开 553 的 ProductHomeControlContinuity 已由实际当前实现替代，仅退出当前编译投影；Git 历史、已有测试、历史报告和其他非生产文件保留。生产父与公开父不同，差分不能混用。

## 构建与资格

[BUILD.md](BUILD.md) 给出显式依赖和命令。真实公开重建 8 步全退出 0，完整 JAR 与生产逐字相同，类、主 DEX、依赖 DEX、资源一致。公开 APK 排除私有设备资格资产且未签名，不能以它的完整散列冒充正式包。

[HOST-QUALIFICATION557.json](HOST-QUALIFICATION557.json) 记录 9 组实际完整 JAR 结果：1,113 Java 用例、6,520 检查及 581 Python 用例；44 个 Java owner 用例没有独立 check 计数。Action 38 因原输入缺失未复跑，不计通过。继承类域、历史资格和 HOST authored 的 SDK/OS/Binder 载体另列，不当作手机执行。

正式包：80,199,584 字节，SHA-256 56484a31f38e3a8387ae1bd2ad23602c73d70eb145d21c143b602f1a3926089b。标准签名一次，证书和产品 payload 保持，无 INTERNET 权限。安装原回执：42,082,834 字节 / ae265572a9b583c6b590588fc87029776dac413b3bccd18adbbd1b110ea520b2；这里只公开散列引用。

## 使用范围

手机执行本地推理和获准动作。普通界面可选择工作资料应用并开始任务；HOST 的构建与验收脚手架不等于日常任务必须依赖几十代旧实验文件。直接后台路径需要手机 root 后台权限、无障碍、已建立且解锁的工作资料以及完整本地模型资产。

当前 Qwen 使用文本/AX，没有准入视觉 projector。Sico-GUI 与 GUI-Owl 4B/2B profile 和协议已有接入，但无本机业务验收。AX 不能保证任意 Canvas、遮挡或安全窗口可操作。

554 Qwen 笔记已实际完成保存、离开、重开核对；554 Mini5 未完成，556 航班被登录要求阻挡。Contacts 普通 General 模型路由仍不支持双 UID 转发，无模型首页读取不计模型成功。全部 App、拔线续跑、重启恢复均未证明。选型依据见 [MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md)，当前 Qwen 是本机有成功证据的基线，不是全球最佳结论。

## 隐私与历史

发布代码、显式输入清单、去标识汇总和原件散列。不上传模型、APK/DEX/JAR/原生二进制、账号、联系人或短信 AX 原文、截图、私有归档和凭据。[HOST-QUALIFICATION553.json](HOST-QUALIFICATION553.json)、[PHONE-ACCEPTANCE549.md](PHONE-ACCEPTANCE549.md) 及已有测试保持历史版本含义。
