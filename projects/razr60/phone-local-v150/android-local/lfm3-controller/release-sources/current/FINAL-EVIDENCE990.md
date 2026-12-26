# 990 安装、控制器发表与待验收边界

**990 已完成从实际 989 的普通保留数据升级，C990/U990 也已按本次原安装结果完成绑定和发表。** 这份记录截止于原安装 `2f10d`、原件证明 `2f2ed` 和控制器发表 `2f384`；尚未计入任何 990 真机业务成功。完整的脱敏字段和原件大小、SHA-256 见 [990 安装与控制器事实](ACTUAL990-INSTALLATION-CONTROLLER-FACTS.json)。

> 后续状态：另一工作流随后完成实际 990 → 991 普通升级，本组已独立核对原件并发表 C991/U991。本文保持原 990 历史范围；当前目录已另行公开精确 991 六叶增量，[原 990 完整快照](https://github.com/TrillionniumFoundation/trillionnium-os/tree/73dbf62b04738c5f551fccf06863622ea0503d2c/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current)仍可查看，原 990 结果没有改记为 991。当前接续与未完成项见 [991 安装与接续事实](ACTUAL991-CONTINUATION-FACTS.json)。

## 已完成与尚未完成

| 范围 | 本次证据 | 结论边界 |
| --- | --- | --- |
| 生产源码与完整构建 | 实际 989 父源，860 件源码、571 件生产 Java、2,559 个 class | 20 件修改、3 件新增；原 989 能力保留 |
| 受影响 HOST 资格 | 实际完整 990 JAR，共 872 案、2,145 检查；无生产 overlay | 证明相应源码合同，不是手机业务通过 |
| 签名与普通安装 | 原签名及原安装均为 0/full/durable；原安装无 stderr | 990 已安装，未清数据或导入新模型 |
| 保留证明 | 42,496 个文件、4,733 个目录、7 个归档根保持；76 个 native 成员、8 份运行时合同闭合 | 安装时的历史保留事实，不授予后续空闲状态 |
| 控制器与监督器 | 31 件源码、23 项顶层依赖、9 项嵌套依赖、34 项冻结记录；22 个实际 loader 和监督器纯验证通过 | HOST 发表已完成，发表过程 Phone 操作和模型执行均为 0 |
| Mini5 15B 导入 | 已保留并核验 HOST 上的 29 文件输入，普通 Receiver 和 UI 导入路径已准备 | 此记录尚无完整 29 件手机 staging、普通 UI 导入或私有 29 文件验收结果 |
| 990 真机业务 | 此记录尚未收录新的完整业务终态 | 不计 Notally、Calculator、Ctrip、Xiaomi 或其余 App 的本版 PASS |
| 仓库源码发布 | 本提交公开完整 990 的 860 份源文件及原构建脚本；全部生产源码与实际构建输入逐字相同 | 复用原构建与资格；本次投影没有重新编译、签名或执行手机任务 |

## 公开源码与重建输入

完整公开源码含 571 份生产 Java，与实际 989 父源相比保留 837 份、修改 20 份、新增 3 份，无删除。相对此前公开 640 树，830 份源文件逐字不变，27 份修改、3 份新增。原 27,161 B 构建脚本完整保留；版本预约的七个私有路径及 owner 仅从公开元数据副本中移除，对应外部输入清单只更新该文件的内容 pin。原无私有路径的外部输入清单另逐字存档，所有生产、工具、native、父版本和 APK payload 校验保持。

本次公开投影核对完整原 JAR、未签包和签包的 SHA-256 及逐成员对应关系：2,559 个 class、98 个 runtime 成员、76 个 native 成员；签包保留全部 103 个未签 payload 成员并增加 3 个签名元数据成员。它没有执行第二次构建。重建需要清单指定的工具、8 份编译依赖、98 个 runtime 输入和实际 989 的固定 JAR/未签 APK；这些外部二进制与模型权重不随源码分发。[原 990 重建说明](https://github.com/TrillionniumFoundation/trillionnium-os/blob/73dbf62b04738c5f551fccf06863622ea0503d2c/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/BUILD.md) · [精确源码来源](SOURCE-PROVENANCE990.json) · [原配方投影差异](PUBLIC-RECIPE-COMPARISON990.json) · [原构建复用](PUBLIC-BUILD-REUSE990.json)

## 原安装与保留

实际签名包为 **80,441,462 B**，SHA-256：

`ab7ea4f2f037cc39354df0461f84d7898a7714fe7467742384ab308f29eece01`

完整原安装 `RESULT.json` 为 **57,029,840 B**，SHA-256：

`ebae0b7364a2ddac8ee2a4e0d99f52d1b70795a88127cd4e5046f3a826ef6fac`

原终态的 `passed`、`installed`、`model_ready`、`runtime_preserved` 全部为 true，error 为 null。安装前后全七项安装身份和保留流已核对；本次安装的主屏、外屏 UI 输入均为 0。此处的 UI 输入计数与“安装没有操作手机”含义不同：安装本身已真实执行。

纯 HOST 原件证明核对了 3,264 条原始命令，其中 3,129 条返回 0，135 条返回 40，后者全部属于原协议允许的缺件分支。证明没有再次运行安装器、历史业务或资格套件。早先 MCP 只读回传连续超时，随后恢复读取**同一原证明作业**，得到 0/full/durable；没有用新作业替代未知结果。

## 保存的 Qwen 配置与数值失败

安装保持了原 `qwen3.5-4b-q4_0 / NPU / 8192 / 4` 配置和选中模型。这只是保留行为，不是新的选模建议、速度结果或数值资格。

原 632 四次 CPU1→HTP1→HTP2→CPU2 实验仍是：CPU 自身与 HTP 自身分别逐字重复，但四组跨后端工程门全部失败，四个生成对象的严格格式检查也全部失败；历史五例总门未重现。top1/top10 一致不能覆盖这些失败。此安装没有重新推理，也没有改变该结论。[原四轮指标](QWEN632-FOUR-CONTEXT-METRICS.json)

LFM3 和 Gemma 在 **637** 的两次 Notally 成功保留为原版本历史；它们不自动成为 990 的成功或严格同条件性能排名。[两例原记录与比较边界](NOTALLY637-MODEL-COMPARISON.md)

## 控制器闭包与普通手机入口

C990/U990 使用本次真实 990 APK、完整 JAR、原安装结果及已通过的原件 JOIN。顶层 23 项依赖中，22 项在最终本域，另保留一份完整共享 JDK；9 项嵌套依赖也在最终本域。没有复制旧会话目录，发表没有创建新的手机会话。来源父版本和实际安装前驱均为 989；历史 HOST 模板 640 单独记账，不声称曾发表过未经证明的 C989。

新增 Qwen 专用 note target-set 的完整 HOST acceptance 另有 **48 案、165 检查**，不并入 872 案总数，也不扩大到 Mini5、LFM3 或 Gemma 的路由。后续实际操作仍需普通入口重新核对安装身份、归属、时效与空闲条件。

源码层面，普通主界面可以发起由 Phone App、native worker 和本地 broker 执行的任务。MainActivity 的 onStop/onDestroy 只清理预览及 UI listeners；GeneralAppSession 由 Application 持有，运行时 currentness 不要求 Main 保持焦点。specialUse 前台服务使用低重要性无声通知，没有 full-screen/content intent。初始权限和 owner 预选择仍需要可见页面完成交接。这支持“交接后可离开控制页继续”的设计结论，**本记录没有主屏人工并行、拔线或无线重连的 990 实测**。四个当前源叶的完整 pins 保存在配套事实文件中。

## 下一步验收顺序

1. 保持安装所保留的运行时，先沿普通 Receiver 对 29 个 Mini5 固定成员完成 staging，并保存每件原 READY。
2. 在普通“导入已传入模型”页面完成导入，再只读核对私有 29 文件的完整内容和归属。
3. 通过普通 UI 选择模型，再执行一条有明确目标的业务指令；按原模型、工具、读回、清理和外层释放记录判定结果。
4. 分别验收计算器、机票查询、商品名称/价格/真实规格及其余 App。HOME 或模型能够输出 JSON 均不算完整业务成功。

这份记录不执行这些后续步骤，也不将源码资格、安装或控制器发表换算为业务覆盖率。此前 640 的原证据与未完成项完整保存在 [640 历史状态](STATUS640-PRE990-HISTORICAL.json) 和 [640 版本事实](FINAL-EVIDENCE640.md)。
