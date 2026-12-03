# Hepta 118：主屏任务与后台并行的真实边界

日期：2026-12-03。此为只读源码审查；没有操作手机，没有修改 guard，没有证明用户一边操作主屏一边运行三 App 已实测通过。

## 结论

当前 `OWN_DISPLAY_GROUP` 路线没有把“主屏必须为空或整段任务保持静止”作为连续准入条件。它允许无关的主屏用户活动，保护的是选定后台实例、真实 owned display、原任务身份及其位置。原 `APP_ALREADY_ON_MAIN_DISPLAY` 来自同包级旧启动路线，不能解释为任何已有主屏任务都阻塞后台。

完整读数在短时间内仍须自洽；恰逢翻折、旋转、亮灭或跨 dump 页面切换，取样可能拒绝。仅在静止或灭屏条件下测试通过，不能替代真实主屏并行使用验收。

## 当前准入含义

| 情形 | 源码结论 |
|---|---|
| 个人空间 user0 主屏存在无关 App 任务 | public owned group 不要求清空这些任务；不得将它们移进本次 VD。 |
| 个人 user0 携程在主屏；明确选择的 user10 携程在后台 | 两个不同 user/UID 的实例，原则上可共存；仍须实际精确 ProfileTarget、APK、任务 census 与 ownedVD guards 通过。没有用本条源码结论冒充实机成功。 |
| 同一选中的 user10 携程仍在物理屏0/1 | 应拒绝。不能为启动后台而移动、清空、force-stop 或关闭该用户任务。 |
| user10 内另一 App 在主屏 | 只有其完整 live TaskInfo 与 Recents 的 user/UID/component/task/parent/display 交叉一致、证明不是所选目标时，selected-target v2 才接受为 foreign physical。不是按名称任意放行。 |
| 启动前已存在的 task ID 被带入新 VD | `PUBLIC_PREEXISTING_TASK_MOVED_TO_OWNED_DISPLAY`，拒绝。 |
| 已在本次 VD 观察到的 task ID 出现在别的 display | `PUBLIC_OBSERVED_OWNED_TASK_ESCAPED`，拒绝。 |
| 用户在无关主屏切换 App、焦点、最近任务列表 | 不因整个物理快照变了就自动拒绝；其变化不是后台工具成功证据，也不能给予背景任务输入主屏的权限。 |
| 用户切换 Android 当前 user、改变凭据安全前提或替换设备/VD身份 | 当前 public scope 的相应身份/凭据约束仍会拒绝，不是任意状态下保证继续。 |

## 连续范围与取样范围的区别

`PublicOwnGroupPolicy.Readback.sameLifetimeIdentity`（181–184）比较 scope SHA、owned display 的生命周期身份、物理设备身份及 current/target user。它不把物理 power/rotation/geometry/focus 的可变观察当长期身份。`PublicOwnGroupFramework.physicalIdentities/freeze`（96–125）将两者分开：稳定部分由 display id、uniqueId、type 构成；状态、旋转等单独记为观察。该事实不等于任务/最近记录不存在。

`PublicOwnGroupFramework` 请求 `OWN_DISPLAY_GROUP`、`OWN_FOCUS`、`STEAL_TOP_FOCUS_DISABLED`、`ALWAYS_UNLOCKED` 等原 flags，并要求背景显示与物理0/1分组不同、IME policy 为 HIDE。没有新增全局 keyguard、物理 power/focus 或用户 task 的修改接口。

`PublicOwnGroupTaskFence`（108–115）只按本次初始 task IDs、实际 observed-owned task IDs、target user 和已核实 foreign-physical 例外判断位置。其证据明确写 `physical_user_activity_frozen=false`、`recents_unchanged_claimed=false`、`task_mutation_authority=false`。

public permission 初始化仍完整读取 activity hierarchy、focus/IME、Recents 并做逃逸/未知结构拒绝。但 `BackgroundDisplayBroker.requirePermissionPhysicalUnchanged` 的 public 分支比较 `PermissionWindowObservation.PublicInitialization` 的 scope/owned-display/设备投影；完整物理 snapshot hash 只是 audit。Broker response 明确 `whole_physical_snapshot_equal`、`physical_user_activity_frozen=false`、`controls_admission=false`。旧的非 public permission 路线才仍对完整物理 hash 作相等要求，不能把两条路线混为一谈。

`PublicOwnGroupPhysicalReader`（84、147、166、183、215）在各自**单次**完整 dump 前后比较 `DisplayFacts.data()`；其中有 state、rotation、width、height。状态恰好在此窗口变化会报 `PUBLIC_AUDIT_PHYSICAL_STATE_CHANGED_DURING_READ`。activity、window、Recents 需要完整正确的跨来源 join；页面正在切换造成相互不一致时也会拒绝。此机制要求一份读数可信，不是要求整个业务期间主屏不动。

business recovery 的 physical projection 与正常连续准入也不同。`captureBusinessRecovery`（847–873）不比较不相关 activity/focus/IME/recents 的展示，只保留 typed display facts，并继续做目标/owned任务逃逸与完整输入检查。不要把某个 recovery interval 的一致性证明推广成所有阶段的无限并发保证。

## 为什么旧携程测试会报主屏任务阻塞

`BackgroundDisplayBroker.TaskSnapshot.requireNoOtherDisplay`（1590–1592）的旧逻辑是：同一个 package 只要已有 task 位于其它 display，就报 `APP_ALREADY_ON_MAIN_DISPLAY` 或 `APP_ALREADY_ON_OTHER_DISPLAY`。旧 launch/back 路径反复使用此检查，因为复用个人实例会有重用/迁移现有任务的风险。

明确 `profileTarget` 的路线独立进入 `launchProfile`、精确 user/UID/APK 与 selected-target guards。解决方向是使用用户已明确选择并重新核验的独立资料实例，而不是删除旧 package 级保护，或迁移/清理主屏原任务。原主屏仍有其它 App，本身并不构成“主屏不空”的统一 blocker。

## 后续真实并发验收应记录什么

1. 记录实际选中 profile、full UID、APK、owned display/group、root/leaf task 与本次 generation。背景创建和工具动作全在该 VD，物理0/1没有注入。
2. 将“主屏观察发生变化”与“背景代码对主屏施加效果”分开。只有完整来源能证明的用户自然操作才能记为主屏并行样本，不能因为前后不同就归罪后台，也不能因为静止就声称并行已测。
3. 在同一时间窗口内，原 native model/tool/任务步骤继续推进，owned task 不迁出、旧物理 task 不迁入，当前 scope 和业务终态独立有效，才是一次并行成功证据。
4. 单次读数因真实状态变动拒绝时保留原错误及实际时间，不放松 guard、不伪造稳定快照、不为重试刷新旧 owner/nonce/deadline。主屏全测试要求不受干扰，因此不要让自动测试为造样本而去给主屏发输入。
5. 在没有上述实机样本前，将结果写为“代码允许该范围，主屏静止条件的后台隔离已测/待测”，并把“用户同时操作主屏”的验证单独留待实际执行。不能让 host harness 对整段 main census 作额外相等断言后，又宣称产品支持任意主屏并行。

## 源码依据

当前118独立源码基线：`hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/source`，编译树引用 `354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e`。

已直接读取118文件 pin 并与审查的冻结源一致：

- `PublicOwnGroupPolicy.java`：`f959004a176c61752c694d7d77927ee5b2fff908ee2d1b1780297bdaef1dd7a0`。
- `PublicOwnGroupFramework.java`：`ac2ad6cfe0b9229bcc4c8b4f3281855d099187569f72d0bb83660353a1ccb4b3`。
- `PublicOwnGroupPhysicalReader.java`：`b730ac29d10fb701eabb59a20bfc3a4f5f17ef99a2db64789c9109a2035accde`。
- `PublicOwnGroupPhysicalFence.java`：`ff6927c42de29338611b9940d25153a3efbac45804f08b2d63a0605b3ff26b73`。

完整读取的 `PublicOwnGroupTaskFence.java` SHA `c75f78f0b5ee73617b8e1f79e7ce5092681806bc659b673c250fce3ced6ddac8`，`ProfileTargetForeground.java` SHA `959e29a6b2f89344645d29da7d088af51c0654af7cc800034eafb2403c8eca01` 来自冻结116源；它们不在已审的 public114→frozen118 十四个生产变化文件中。对这两个118路径补做独立 file_info 时 H 请求超时，未把超时写成已重新取得118哈希。

Broker 的 public/legacy 分支和 response 字段来自冻结116审查，118修改涉及 permission prepare_done 与 cleanup 绑定；本报告没有修改其 guard。原完整流程的设备支持范围、root broker 权限、凭据和精确包身份要求均保留。
