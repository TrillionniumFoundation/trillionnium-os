# 629 基线上的九文件审阅候选

这组修改供独立审阅分支使用。没有分配新版本号，没有改 Manifest、native 载荷、权限或模型配置，也没有签名、安装或手机业务通过声明。

## 修改范围

| 文件 | 目的 |
|---|---|
| `GeneralAppObservation.java` | 在通用 AX 动作结果写入原有结果文件前补上 Boolean `replay_allowed=false`。不替换 accepted、dispatch 或目标身份事实。 |
| `MotoNotesWriteWorkflow.java` | typed Moto 最终标题和正文逐字比较，保留 owner 的 CR/LF；严格结果使用 v3 schema。 |
| `GeneralAppNotes.java` | 输出对应的严格 v3 proof，记录实际接受的正文 TYPE。旧 non-workflow 路径保持原样。 |
| `ProductSearchWorkflow.java` | 在已接受普通搜索之后、首次结果观察之前，以及失败清理之前记录有限阶段事实。 |
| `GeneralAppProductSearchTool.java` | 把阶段事实写入原任务的私有目录，保留原行为和期限；Android JSON API 使用既有 keys 校验。 |
| `GeneralAppMotoNoteHistory.java` | 新增只用于历史展示的严格 Moto reader。读取原 owner、terminal、plan、workflow、动作回执和三份 AX；不产生当前输入或清理权限。 |
| `GeneralAppVerifiedNote.java` | 接入 Moto 历史 reader，沿用既有 Notally 验证分支。 |
| `GeneralAppNoteResultStore.java` | 在原有文件名及读取数量边界内接纳 Moto plan/workflow。 |
| `GeneralAppNoteResultUi.java` | 按实际目标显示应用名称，继续把内容标为历史结果。 |

完整九文件补丁为 [SOURCE.patch](SOURCE.patch)。来源是公开 [18f7edc 基线](https://github.com/TrillionniumFoundation/trillionnium-os/tree/18f7edcdbf048087d34fb42cb1f7be23afc8c257/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current)。提交准备时，八个既有文件与本地 `eca8436de2575c857ee89ca1f3c94c5cd107ff8b` 对应 blob 逐件相符；新 reader 和本测试目录在该对象中不存在。既有其他候选文件不在提交映射中。

[SOURCE-MANIFEST.json](SOURCE-MANIFEST.json) 是完整来源树的预期清单：857 个文本文件、568 个生产 Java 文件；其中八个原文件变化、一个文件新增、848 个原文件保持。该完整清单已与实际通过的九文件整合构建绑定，原件摘要见下表。

## 真实验证状态

| 验证 | 实际结果 | 适用边界 |
|---|---|---|
| 原 629 基线与前五文件候选完整 Java 编译 | 两次均返回 0；各 567 Java / 2,537 类 | 真实 8 个依赖，未用新增生产 stub。Mac JDK/Android SDK 与原 Linux 输入不同，不声称复现 Linux APK。 |
| Moto 字面正文及生产器回执合同 | 38 案 / 191 检查通过 | 编译原方法片段及 JSON 表达式；未执行 Android dispatch。旧 stampInputBinding 测试不计入。 |
| 购物阶段记录 | 基线 1 案 / 48 检查；候选 12 案 / 1,204 检查通过 | 真实完整类集，11 个生产类来源已核；未执行 Android 私有文件 writer。 |
| Moto 历史 reader | 44 案 / 855 检查通过 | 四个真实候选类与完整五文件 JAR；真实 Workflow.execute 和 Notes proof 生产器，合成 HOST IO/AX。 |
| 严格 v3 配对 HOST 消费者 | 独立候选 55 案 / 116 检查通过 | 实际函数及最终 proof 段的 focused 回归；完整配置读器、发布绑定和手机运行尚未通过。该 Python 候选不属于此九 Java 文件清单。 |
| 九文件合并后的完整 Java / 历史测试 | **568 Java / 2,538 类编译通过；同一完整 JAR 上 44 案 / 855 检查通过** | 原请求身份恢复后取得真实 exit 0、完整且持久的结果；三个命令均返回 0。只编 7 个测试类，没有生产覆盖层。 |

机器可读证据与原件内容摘要见 [VALIDATION.json](VALIDATION.json)。此前缺 OCR 的完整编译失败、首次方法测试入口失败和所有传输超时均保留在私有原记录中；公开说明没有用后来的成功覆盖它们。最终原构建身份已正常收回，不再标为 launch_unknown。最终类集相对完整 629 基线为 2,514 相同、23 修改、1 新增、0 删除；相对五文件父为 2,533 相同、4 修改、1 新增。购物阶段两族共 23 个类与已测父版本逐字相同，此处没有另计一次购物测试。

## 测试入口

本目录不包含模型、App/native 二进制、设备原始界面、用户指令或私有 HOST 路径。测试数据均为合成值。以下变量必须由执行方绑定实际构建产物。历史测试已经在最终九文件完整 JAR 上执行；字面合同和购物测试保留各自实际执行范围，不倒记成新的一轮。

### 字面正文和原回执合同

`moto-contract/RUN_CONTRACT.py` 是实际运行过的原入口，参数为：

```text
--source-root <candidate/source>
--baseline-source-root <18f7edc/source>
--test-source <this-directory>/moto-contract/MotoStrictContractHost.java
--json <real-json-20240303.jar>
--out <new-output-directory>
--javac <real-javac>
--java <real-java>
```

它用不同于生产类的 review 名称编译真实方法片段，生产器的 Android 时钟表达式仅作为参数传入。该范围与完整 App 编译分开计数。

### 完整类的 Moto 历史测试

只编译 `moto-history/MotoNoteHistoryHost.java`。classpath 应包含待验完整 App JAR 及真实编译依赖，禁止放入另编的生产覆盖层。原 main 的三个参数为：

```text
org.trillionnium.hepta.local.MotoNoteHistoryHost
  <complete-candidate.jar>
  <the-same-complete-candidate.jar>
  <new-CASES.json>
```

它会核对 Workflow、Notes 和四个历史类的真实 CodeSource。两处都传同一个完整 JAR 才能验证整合产物；早先组件 44/855 的原记录明确使用了单独编译的四个候选类；后续整合 44/855 的新原记录使用同一个完整 JAR，两次证据分别保留。

### 完整类的购物阶段测试

只编译 `product-stage/ProductResultsStageHost.java`，使用完整 baseline 或 candidate 的生产 classpath。原 main 为：

```text
org.trillionnium.hepta.local.ProductResultsStageHost --full-application [--baseline]
```

报告里的 `production_code_sources` 必须逐件核到传入的完整产物，且不能存在生产覆盖层。`--full-application` 只是运行模式标记，不能代替 CodeSource 和类内容核验。原 12 案的检查范围保持不变。

## 接续要求

后续由发布负责人在独立分支应用变更、接续原 Linux 打包链、配对 v3 消费者及正常升级，再做真实 Moto 保存与重开、购物和携程验收。Mac 全量 Java 成功不替代这些 Android 与设备结果。具体风险和未覆盖项见 [RISK-REVIEW.zh.md](RISK-REVIEW.zh.md)。
