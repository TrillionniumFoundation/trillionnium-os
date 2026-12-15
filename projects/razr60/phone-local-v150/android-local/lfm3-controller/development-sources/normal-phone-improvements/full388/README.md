# normal phone improvements：full388 r2 开发源码

本目录保存当前 r2 的 10 个生产 Java 源文件，采用规范的 src/org/trillionnium/hepta 路径。[DEVELOPMENT-MANIFEST.json](DEVELOPMENT-MANIFEST.json) 固定每项源码的字节数与 SHA256，并将 current_r2 的准备状态和 historical_r1 的既有构建、验证记录分开列出。

**当前 r2 源码已准备完成，完整编译尚未运行。** 当前没有 r2 JAR、编译回执或同一 JAR 的运行测试回执；Android 初始化、GPU/NPU 后端、本地模型工具调用和 App 业务均未取得 r2 验收。当前 238 / 239 相关源码身份仍待对账。

## r2 的唯一源码变化

相对 historical_r1 的这组 10 项源码，只修改 ProfileTaskFragments.java 第 38 行 HIDDEN_UID 的正则字符串，将右花括号显式转义。Java 源码中的末尾片段由 `(?= |})` 改为 `(?= |\\})`，使正则将右花括号作为字面符号处理。修复针对已报告的 Android ICU 初始化兼容问题；源码修正本身不等于 Android 运行通过。

该文件从 44,313 B / `9e6a05e4f4dcc8c7a2ca8790a5ca3df1729b9fe12bd9e9f827980797839e1d58` 变为 44,315 B / `1410ab8ee298966846f14a78e100a9b1c101d26165a4d15d8e7dfe39d2c0e7ec`。本地精确替换与逆替换检查确认只有这一处变化；其余 9 个生产源保留原字节。当前 10 项源码合计 532,247 B。

## 当前源码清单

| 源码 | 范围 |
|---|---|
| [BackgroundDisplayBroker.java](src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java) | 已审的普通请求截止传播、同次观察接入与有限数字性能诊断；r2 字节未变。 |
| [BackgroundTaskOrganizer.java](src/org/trillionnium/hepta/background/BackgroundTaskOrganizer.java) | 组织同次公开任务读取；r2 字节未变。 |
| [ProfileTaskFragments.java](src/org/trillionnium/hepta/background/ProfileTaskFragments.java) | 固定正则与数字时序诊断；r2 仅修正 HIDDEN_UID 的右花括号转义。 |
| [ProfileTaskPlatform.java](src/org/trillionnium/hepta/background/ProfileTaskPlatform.java) | 平台任务观察投影；r2 字节未变。 |
| [PublicProfileReadGate.java](src/org/trillionnium/hepta/background/PublicProfileReadGate.java) | 串行读取及截止收紧；r2 字节未变。 |
| [CalculatorTaskMath.java](src/org/trillionnium/hepta/local/CalculatorTaskMath.java) | 支持范围内任务表达式的精确数学解析；r2 字节未变。 |
| [GeneralAppCalculatorResult.java](src/org/trillionnium/hepta/local/GeneralAppCalculatorResult.java) | 核对计算器按键过程与实际观察结果；r2 字节未变。 |
| [GeneralAppObservation.java](src/org/trillionnium/hepta/local/GeneralAppObservation.java) | 计算器资格检查的普通观察接入；r2 字节未变。 |
| [GeneralAppSession.java](src/org/trillionnium/hepta/local/GeneralAppSession.java) | 计算器资格检查的普通会话接入；r2 字节未变。 |
| [MotorolaCalculatorFacts.java](src/org/trillionnium/hepta/local/MotorolaCalculatorFacts.java) | 已审计算器版本与显示资源角色事实；r2 字节未变。 |

这些是选定改动的完整源文件。预期完整构建仍包含 388 个 Java 源，其他源码和依赖沿用相应来源链；本目录不复制整仓或二进制产物。

## historical_r1：已有构建和普通 HOST 验证

下列事实只属于修改右花括号转义之前的 r1 源码和原 r1 JAR，保留用于来源追溯。它们不构成当前 r2 源码或未来 r2 JAR 的通过结果。

r1 的实际完整 Java 构建包含 388 个源、1,757 个类及 1,522 个源码成员。原 r1 JAR 为 5,181,682 B，SHA256 为：

`77951083a7973b0b4377a2a1af58ead3a8f87607079cba8a1eb077fcacc93236`

原 r1 同一 JAR 上的普通 HOST 验证状态为 PARTIAL_QUALIFICATION：

| r1 项目 | 用例 | 断言 | 原结果 |
|---|---:|---:|---|
| Calculator | 37 | 306 | 通过 |
| Profile read gate | 9 | 77 | 通过 |
| 已执行合计 | 46 | 383 | 通过 |
| same-fresh Android HOST fixture | — | — | NOT_PREPARED |

该原始回执为 35,874 B / `39769adb3c978766cdc91e747ec1f2f52af44aa7892420f2d8e7af387ee70d4d`。当时 Calculator 的 13 个生产类与原资格样本逐字节相同，实际生产类来源为上述 r1 JAR。complete_host_qualification 为 false，历史 63 / 836 未并入统计。

上述 r1 构建和验证记录的身份保留在本目录 [DEVELOPMENT-MANIFEST.json](DEVELOPMENT-MANIFEST.json) 的 historical_r1 中；仓库其他来源记录可从 [provenance](../../../provenance/) 查看。历史身份记录与当前 r2 的编译、运行回执分别保存，**本目录尚无 r2 编译或运行验收回执**。

## current_r2：后续证据范围

r2 的完整编译入口和固定 inputs 已作为构建准备源码纳入本次发布：

| 构建文件 | 字节数 | SHA256 |
|---|---:|---|
| [compile_normal_improvements_r2.py](build/compile_normal_improvements_r2.py) | 28,805 | `940b4e3b90c195496fa843fc9970a53eab2d504e6e8210a7a974ec5f065e6942` |
| [NORMAL-IMPROVEMENTS-INPUTS-r2.json](build/NORMAL-IMPROVEMENTS-INPUTS-r2.json) | 10,935 | `1ced2244242c3ff9d609defde955dc387cd825d1981e6d41e6a2aa54be064e7d` |

这两个文件保留原有固定路径和 SHA，依赖既有 AI MAX 工作区内的完整源码来源、r1 对照材料、JDK 工具链及 8 项编译依赖。使用时需要对应的原工作区布局与固定输入原件；本目录只包含选定源码与构建准备文件，没有打包这些依赖。

**本次未执行 compiler 或 javac，也未生成 r2 二进制或运行回执。** manifest 中的 compiler / inputs 身份只证明所发布准备文件的字节身份。

实际编译后需记录新 JAR 的真实身份、新旧类差异及 Calculator 13 类身份核对；如继续运行普通资格验证，应绑定实际新 JAR，并取得新的类加载来源证据。旧 JAR 上的 46 / 383 不直接沿用，普通 JDK 编译也不能替代 Android ICU 初始化验证。

本开发目录与 [release-sources/current](../../../release-sources/current/) 分开保存，本次清单不修改该 release 快照；当前设备相关记录可查看 [DEVICE-STATUS.md](../../../release-sources/current/DEVICE-STATUS.md)。当前 238 / 239 源码对账、Android 及后端运行、App 后台业务验收仍未完成。本目录不声明新的最终发行版本。

## 发布范围

本次 payload 包含以上 10 个生产 Java 源、build/ 下的 2 个构建准备文件、README.md 和 DEVELOPMENT-MANIFEST.json，共 14 文件。私有恢复或 BINDING 文件、密钥、Phone 数据、模型、签名材料及二进制产物均不属于发布内容。
