# r2 完整 read/recovery 调用链与独立复现

本目录补上上一轮 59 例私有分类测试没有覆盖的真实生产调用链。使用上一轮已编译且逐文件核验的 46 个 published236 生产源闭包，执行新的完整输入集成 fixture。**baseline 2 例 / 7 断言，candidate 19 例 / 58 断言，均通过。** 原 59 例未重跑；没有改动生产源码，也没有把这些结果记成 actual239 或 Android 资格。

## 这次实际解决的验证缺口

上一轮只证明 `omittedRetiredCandidate` 对缺省 `mRootProcess` 的分类结果，无法证明候选数据能到达真实资源读取器，也无法证明最后的主屏保护仍然生效。本轮直接调用生产入口 `PublicProfileRecentHistory.currentPhysicalAbsence`，再调用 `captureCurrentAbsence` 与 `captureBusinessRecovery` 两个最终消费者。

fixture 通过生产 `PublicRetiredForeignObservation.Source` 接口提供完整、确定性的观察数据；`PublicRetiredForeignObservation.live` 必须亲自解析、联结和验证这些数据。没有反射构造 private proof，没有替换任何生产类，也没有把预制的成功 proof 直接塞给消费者。输入仍然是编写的 IO fixture：它们不是真机 AM / WM / DM / Binder 读回，不提供实际设备的资源缺失、恢复、输入、清理或 App 完成证明。

新的 baseline 对照包含一个有显式进程字段的完整正例，以及一个缺省字段的旧拒绝路径。后者在 Source 被调用前准确拒绝为 `PHYSICAL_OMITTED_PROFILE_PROCESS_MISSING`。r2 的完整正例验证以下三种形态都能完成生产观察检查，并到达两类最终物理消费者：

- 不带 `mRootProcess` 的完全脱离 foreign history。
- 不带 `mRootProcess` 的空 TaskFragment foreign root。
- 与已独立验证资源状态的 detached foreign row 同屏的 secondary HOME companion。

HOME 没有因缺省进程字段获得独立资源证明；它仍须绑定到同一完整读取里已经验证的候选显示资源。所有 recents task ID、完整 UID 和原始行均保留。

## 主屏可以正常使用

两个新正例专门验证用户要求的主屏并行语义：

| 场景 | 严格物理审计 | business recovery 设备身份 | 原始任务 |
|---|---|---|---|
| user-0 携程从 Home 导航到 Details，目标仍为 user-10 携程 | 哈希随呈现变化 | 保持一致，完整新采样可继续 | 保留 |
| 主屏切到另一个 user-0 App，UID 由 10367 变为 10400 | 哈希随焦点和任务变化 | 保持一致，完整新采样可继续 | 原携程与新 App 均保留 |

所验证的业务恢复路径没有把所有主屏任务和焦点必须完全不变当作前提，也没有把同包名的 user-0 携程当作 user-10 目标任务。

另一个相邻测试保留采样一致性边界：同一轮 recents 仍是 Home、AM 已是 Details，且窗口仍指向旧 Activity 时，严格消费者拒绝 `PHYSICAL_FOCUSED_ACTIVITY_NOT_IN_DISPLAY`，业务消费者拒绝 `PHYSICAL_OMITTED_PERSONAL_ACTIVITY_JOIN`。这是不一致采样被丢弃，不能据此宣称主屏 App 已被安全隔离或业务成功。本轮没有放松此身份联结，也没有证据将它归因为当前手机实际失败的原因。

## 证明和保护边界

负例覆盖本轮新链路相关的缺口：

- Source 返回 null 时，provisional shape 在 `PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED` 被拒绝。
- 普通公开 `inspectRecents` 没有获得候选兼容通道，仍保持严格解析。
- 完整序列化回放可作为记录解析，但两个当前物理消费者都拒绝 `RETIRED_RECORDED_SCOPE_FORBIDDEN`。
- 完成后的 Read 不能延长原截止、跨线程、绑定新 recents 原始字节或改变的 profile installation。
- 已认定脱离的 task 重新出现在完整 AM 时，两个消费者都拒绝。
- DM 候选 lookup 仍返回非空时，当前 absence 不能返回。
- user-10 目标出现在物理屏时，在 foreign-resource Source 之前拒绝。
- 目标 UID 混入 detached foreign candidate 时拒绝。
- foreign proof 完成后，物理屏的目标 IME 路由仍被两个消费者拒绝。

本轮没有发现需要修改 r2 生产保护条件的误放行。也没有用分类命中替代资源缺失。结果只说明这些具体完整 fixture 在当前真实源码闭包上的行为。

## 调用链审计

已审的 `PublicOwnGroupPhysicalReader.public236.java` 中，`readCurrentProfileAbsence` 走 `readCurrentAbsence(..., fullAudit=true)`，`readGeneralAppAbsence` 走 business recovery 投影。前后物理显示设备事实、原截止和最终新鲜度检查保留。

`currentPhysicalAbsence` 先解析候选 recents，再从完整当前 AM 建立当前 task ID 集合。`currentActivityTaskIds` 只做当前 hierarchy 解析，不提前要求尚未取得的 retired proof，因此没有必须先有 proof 才能调用 Source 的循环。随后 `ProfileTaskFragments.resolveCurrent` 建立与 target、原始 recents SHA、原截止绑定的当前载体，再进入 retired Source。

`PublicRetiredForeignObservation.live` 验证完整 typed task 表、前后 DM 表和逐候选 lookup、前后 recents、完整 AM / WM carrier、完整 UID / package、task / fragment / token、目标与控制器冲突以及原采样时限。不存在由 `mRootProcess` 缺省推断进程退出的路径。

最终 `physicalCensus` 检查 target 与完整 recents 绑定、foreign 资格以及 Read 的原线程和原时间。`resolvePhysicalCensus` 在重新解析 AM 前要求当前 Read 接受该 Activity carrier，再联回同一 Read；它没有凭候选字段重新生成权限。最终 `requireOmittedPersonalJoin` 仍要求 retired 完成和完整主屏身份联结。

`PublicDormantRecentRead.finish` 的正常读取链也经审计：先取得完整当前 fragment carrier，再检查 history detached membership、请求独立 retired read、绑定 owned-resource exclusion，最后 `requireRetiredResolved`。本轮运行边界是 absence 与两类最终 capture；没有将静态审计的其他路径算成新增执行用例。Android 的 Binder / framework 读取适配器本轮未执行。

## 结果来源与可复核性

[READ-INTEGRATION.json](READ-INTEGRATION.json) 提供执行摘要及完整原件身份。完整 RESULT 与日志在续接证据中保留编译命令、原始 stdout / stderr、全部输入和 class 的 SHA、JVM class-load 来源以及前后不变性检查。

| 对象 | 已验证身份 |
|---|---|
| 首次保留工作区执行的 RESULT | 289,972 B / `9c3b11c2e2f4ace586cb2af0adfd751986c240ae17b3397012ae203a8223550c` |
| fixture | 26,058 B / `2388d5682f20519db77fd4787904945b3c9e1177e01db4757ba5db6ce9bcc0b0` |
| 首次保留工作区执行的 runner | 9,449 B / `11199c59af4acf86e81fe247b60cf919d0482a9eb423e756a9ea8e87472a59f5` |
| 已编译生产闭包 | baseline 197 类，candidate 197 类；仅 Fence.class 不同 |
| 实际加载生产类 | baseline 50；candidate 53；全部来源与 SHA 已核验 |
| JSON 依赖 | 原 official JSON-java 20240303 源闭包的 30 个 class |
| Android 链接头 | 仅 always-throw SystemClock；两个执行计数均为 0 |

运行器复用上一轮固定 compiler manifest `ad567e30a9369161530abda751349528cfcfe2d3c28cc9738e7ae5a986da065c` 和成功 continuation RESULT `e647ee9ca8286bc1acf1c5674acf4efb1227fdfcff4fd0ff9389fe013e7db583`。前者当时的失败只发生在编译和 baseline 运行后的 file URI 比较，后者已经完整验证并修复该后处理问题；本轮再次逐 SHA 验证了两套编译 class 和全部输入。

## 从 Git 源码独立复现

新增 `ci/run_read_integration.py` 从父目录固定 manifest 所列的 46 个生产源与 25 个 JSON-java 20240303 源重新编译，核验源码 Git blob / SHA256、唯一 Fence 差异和实际类加载来源。它不依赖旧工作区或 compiler RESULT。需要 Python 3.9+ 与完整 JDK 21；`--java` 使用绝对可执行路径。

```sh
hepta_r2=projects/razr60/phone-local-v150/android-local/lfm3-controller/development-sources/retired-root-field-r2
python "$hepta_r2/ci/prepare_source_closure.py" --destination /tmp/hepta-retired-read-sources
python "$hepta_r2/read-chain-integration/ci/run_read_integration.py" --sources /tmp/hepta-retired-read-sources --candidate "$hepta_r2" --output /tmp/hepta-retired-read-result
```

输出必须是新目录。只有源码准备命令使用 GitHub API，运行器本身没有网络、Phone、ADB、模型或 native 调用。

该独立入口已实际完成八个阶段：重编译后 baseline 2 例 / 7 断言、candidate 19 例 / 58 断言均通过。425 个生产、依赖和链接头 class 与原保留编译逐字节一致。完整 RESULT 为 318,688 B，SHA256 `cfc7655cacd9e3f560ec5a6bafe2f2274f84b8bb0715eead3ec36630884b2277`。

这是为解决原 runner 绝对路径依赖而执行的一次独立入口验收；21 个集成用例的重复执行不增加不同用例数，原 59 例仍未重跑。source/target 8 不构成 Android API 或真机资格。完整原始日志与两个 RESULT 保留在续接证据中，Git 仅保存可复用源码、入口和紧凑结果。

## actual239 依赖仍未取回

本轮只读核对的发布分支为 `ef144880c155b81f5d868a7529d4c0e5f9a7656f`。发布目录的 full388 名称不代表它包含完整 388 源闭包：

- [full388 README](https://github.com/TrillionniumFoundation/trillionnium-os/blob/ef144880c155b81f5d868a7529d4c0e5f9a7656f/projects/razr60/phone-local-v150/android-local/lfm3-controller/development-sources/normal-phone-improvements/full388/README.md)（Git blob `08020f7d2a9969346ac09502c33b1bd442ead8cf`）明确只有 10 个选定完整 Java 源、2 个准备脚本及 README / manifest。
- [DEVELOPMENT-MANIFEST.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/ef144880c155b81f5d868a7529d4c0e5f9a7656f/projects/razr60/phone-local-v150/android-local/lfm3-controller/development-sources/normal-phone-improvements/full388/DEVELOPMENT-MANIFEST.json)（Git blob `ed41e3a4bc9a47bb58cd7fc6eb40cd024bf93704`）标记当前 r2 `SOURCE_PREPARED_COMPILE_NOT_RUN`、`self_contained_build=false`、`current238_239_source_reconciliation=PENDING`。
- historical full388 r1 JAR 的 `77951083a7973b0b4377a2a1af58ead3a8f87607079cba8a1eb077fcacc93236` 不能替代 actual239 JAR 的 `917303a2536fc6c1667bc3df4e8baf2116552427432d3dbd0a21cc85b2969ce5`（5,145,202 B）。

本地没有取到 actual239 JAR / 对应精确源和依赖原件。一个相关 Library 标题搜索未返回它，但这不代表 Library 的穷尽不存在证明。ROOT 独立检查其他归档的结果由 ROOT 另行记录；本目录不重复下载或扩大该检查的结论。

**actual239 r2 资格、Android 真机资源恢复、应用后台业务、GPU / NPU 推理均未因此关闭。** 本轮 H / Phone 调用、主屏输入、清理 task、模型调用和 native 执行均为 0。Git 推送与主报告由 ROOT 统一审查处理。

## 回退

本目录只增加测试和支持文件，删除目录即可回退。生产 guard、active release、APK、手机数据、journal、模型和推理后端都未改变。实际安装与业务验收继续受当前真机状态和相应资格约束。
