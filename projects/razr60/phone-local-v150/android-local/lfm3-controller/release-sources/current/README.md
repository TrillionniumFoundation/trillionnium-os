# Hepta 本地助手 — 553 源码快照

553 的完整 App 构建、HOST 资格检查、公开源码重建和正式签名均已完成。本快照尚未记录 553 的手机安装或业务验收。549 的实际手机结果单列于 [PHONE-ACCEPTANCE549.md](PHONE-ACCEPTANCE549.md)，不计入 553 的成绩。

## 版本与源码边界

| 项目 | 本快照事实 |
|---|---|
| App 版本 | 0.553.0-local-bg-litert |
| 生产源码与安装准备前驱 | 549 |
| 公开 Git 基线 | 551；提交 b5b3aa64927babd0385ee1eafcccd48482e66371 |
| 完整生产源码 | 1,862 个文件、529 个 Java 源文件 |
| 公开源码投影 | 722 个文件，包含全部 529 个生产 Java 源文件 |
| 完整生产 JAR | 2,380 个类；6,980,528 字节 |
| JAR SHA-256 | c04182abff7297db5e3256be9359083bd8003f862aad46737f98bacf480d100c |
| 当前原生库变化 | 71 个成员全部继承；替换 0、新增 0 |
| 完整运行时输入 | 92 个固定成员 |
| 本次公开构建 | 8 个原步骤退出码均为 0；完整类、主 DEX 和依赖 DEX 与生产记录一致 |

相对公开 551，生产源码投影为 8 项修改、1 项新增、0 项删除。新增 ProductHomeControlContinuity；商品输入继续要求原 owner、目标、已接受输入及完整动作来源。航班结果页只在已接受查询且 route/date 一致的封闭空结果壳上进入原有有界只读等待，完整航班卡片和人工确认判据继续独立执行。GeneralAppProductSearchTool 与 GeneralAppFlightResult 恢复为已审的实际 549 权限实现，未将并行候选的额外变化作为既成事实。

实际生产源码相对 549 为 20 项修改、2 项新增。上述两个差分的比较基线不同。包含的 selected/unassigned、returned 及 Mini5 origin 资格见 [HOST-QUALIFICATION553.json](HOST-QUALIFICATION553.json)。Mini5 新的独立 typed-note 研究候选没有纳入本版本；不得据此承诺 Mini5 已完成笔记业务。

## 构建与资格

[BUILD.md](BUILD.md) 给出显式工具链和运行时输入的重建方式。公开重建得到的完整 JAR 与生产 JAR 逐字一致；APK 刻意不含私有设备资格资产，因此其完整文件散列与生产 APK 不同。公开流程不携带签名密钥，不执行手机操作。

[PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) 保留真实原报告。[HOST-QUALIFICATION553.json](HOST-QUALIFICATION553.json) 是正式资格原件的脱敏摘要，区分本次实际执行、原记录继承和 authored HOST fixtures。旧测试文件及 35 个历史测试/报告按原字节保留，未改标为本次重跑。原报告的 58 / 2 / 11 原生库数字描述历史来源；本次 549→553 为 71 / 0 / 0。

正式签名包 SHA-256：
a01d7a600be65eefbbbdf97db7fc5c7d9e5ccd8573350d6a51abf19dd21590a1。
签名保留全部未签名 payload，仅添加实际三个签名成员；原证书一致。签名成功不代表手机安装或业务完成。

## 手机能力与证据范围

模型推理与经授权的动作在手机端执行，HOST 工具用于构建、证据核验及受控验收。运行需要已经授予的本机 root、可访问性权限、目标工作资料及固定模型资产；这份源码发布不替代这些前提。AX 文本和专用的受限像素工具不能保证任意自绘、被遮挡或安全窗口均可操作。

549 的 Qwen、Gemma、LFM 已有实际 Notally 保存后重开核对；Mini4.7 由原手机业务记录加终态只读补证完成独立 HOST 验证，原控制器拒绝记录仍保留。Mini5 与 Moto 笔记的未完成情况也完整列出。它们均不等于“所有 App 已验收”，也不等于 553 业务已经通过。

保留的 [MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md) 为公开 551 的研究原件。它与既有模型能力、当前安装资产、实测成绩分别记录；本次没有下载或发布模型权重。

## 发布与隐私

此目录只包含源代码、显式输入清单及可公开的报告；不包含模型、APK/DEX/JAR/原生二进制、设备身份、任务 ID、私有手机记录或凭据。原证据通过字节数与 SHA-256 引用。Git 中包含本文件的提交标识公开发布；导出器不推送 Git，不授予安装或动作权限。最新阶段以 [STATUS.json](STATUS.json) 为准。
