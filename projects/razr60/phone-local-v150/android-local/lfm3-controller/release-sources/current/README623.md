# Hepta 623：手机本地模型与后台应用执行

623 已从实际安装的 621 完成正常保留数据升级，普通控制器、监督入口与独立 Web 入口均已绑定这次安装。公开源码完整继承 621 的提前授权与 620 的诊断界面，新增 Sico 提示字段保留和原生携程准备阶段的窄范围权限双读修复。正式签包、公开重建、HOST 资格和手机业务分别记账。[当前状态](STATUS.json) · [安装事实](INSTALLATION623-FACTS.json)

本次已核一项 **623 普通 Main 虚拟屏 LFM3 计算器业务通过**：一个模型提案、十次真实按键、实际显示 437、独立目标与工具核验、内层清理和正常外层释放。安装先保留 Qwen3.5 4B / NPU /8192 /4；后来通过普通界面保存 LFM3 / NPU /8192 /4，再运行该任务。设置成功和库存读取不计业务案例。[版本化手机结果](PHONE-RESULTS.md) · [该案例事实](PHONE-CALCULATOR623-LFM3-FACTS.json)

## 本版改变了什么

### 保留 Sico 已有的任务完成约束

GeneralSicoToolProtocol 将原提示中的 allowed_done_statuses、done_semantics、completion_rule 和 tool_rejection 按原结构、原值交给 Sico；原字段不存在时仍保持原约定。计算器、笔记、航班等既有进度字段保留。

这项修复没有新增动作、改写模型输出、自动补做工具，或把 answer 改成成功。answer 的终止语义与独立业务 PASS 条件保持。618 的 Sico 计算器失败仍是原版本失败，HOST 投影资格不能证明新手机任务已经改善。[源码](source/src/org/trillionnium/hepta/local/GeneralSicoToolProtocol.java) · [公开可移植回放](tests/sico-prompt-projection/README.md)

### 在原期限内处理携程权限页消退时的双读变化

原生携程准备时，权限页消退回应用页可能使同一已绑定任务的两次读取不一致。623 只为已经认证的 runtime-handoff、prepare_state、APP_READY 且尚无业务效果的对应分支，接入既有的 typed ReadChanged 收敛。仍须完整重读并通过用户、UID、Binder、cookie、父子任务、display、窗口、物理状态、原绝对截止时间与一次预算检查；第二次变化和其他异常继续拒绝。

这是准备阶段的只读处理，不是重发 Start、放宽目标归属或修改业务结果。620 原失败及未记录的 sticky 状态保留。普通 Main 虚拟屏的原生携程 role 限制仍存在；当前携程验收使用正式 BackgroundControl 入口，不能由 Main 计算器通过推出 Main 携程通过。[变更范围](SOURCE-PROJECTION623.json) · [资格边界](VALIDATION.md)

## 完整来源与可复现构建

公开投影包含 807 个文本源文件和全部 561 个生产 Java 文件。相对完整 621，只改变 Manifest 和四个 Java 文件，没有新增或删除生产源。完整 JAR 有 2,517 个类，其中 2,490 个与 621 逐字相同，27 个改变；全部 74 个 native 成员保持一致，包含 618 的 VLM 目录身份修复。

独立公开构建重现正式版完整 JAR、DEX、资源及 native 载荷。公开 APK 使用合成语料与公开身份，排除三份私有资格资产，保持未签名、未安装；它与手机上的正式签包是两个不同制品。[构建方法](BUILD.md) · [精确比较](PUBLIC-BUILD-COMPARISON623.json)

正式完整 JAR 新执行 Sico 16/177、权限双读 27/73、原提前授权三组 363/743，共 **406 个用例、993 项检查**。公开可移植回放为明确合成 fixture 的 43/250。共享 Broker 的 Web 路径另作严格源码及解析指令比较，没有把常量池编号变化冒称原始字节相同，也没有重跑无关业务组。[完整验证](VALIDATION.md)

## 普通手机入口与结果

打开 Hepta，检查实际模型和本地文件，完成原有无障碍、本机 root 与工作资料准备；选择应用或支持的按指令选择模式，输入具体目标，点击“开始任务”一次。推理、工具循环和特权代理在手机运行。普通使用不需要 HOST 验收命令。[中文指南](USER-GUIDE_ZH.md) · [English guide](USER-GUIDE.md)

分别阅读模型报告、独立业务结果和资源清理。模型 done、正确算术文本、欢迎页、登录页、初始页或正常退出，都不能补足缺失的业务证据。本版另一项LFM3原生携程因本地确认未批准后超时而未完成，goal仍false、内外清理正常；Notes、Sico视觉、Web与HOME矩阵须按各自新任务原件判断；历史 620 LFM3 Calculator/Notally、609 自动笔记、618 两项初始页及旧失败保持原版本标签。[覆盖范围](APP-COVERAGE.md) · [模型证据](MODELS.zh.md)

任意应用全覆盖、物理断开 USB、锁屏或重启续跑、任意人工并行、真实订单、持续功耗和数值对照没有由构建或一次通过推定。原设备身份、私人指令和正文、原始日志、签名凭据、权重和 HOST 绝对路径不进入公开增量。[公开边界](PUBLIC-SOURCE-BOUNDARY.json)
