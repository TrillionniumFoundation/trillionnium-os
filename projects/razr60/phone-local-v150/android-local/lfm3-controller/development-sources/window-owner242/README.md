# WM show-user / owner UID 修复与实际 242 回归

## 结果

最小补丁已合入并直接验证整包 integrated242。实际 240 基线与 integrated242 各运行 15 个案例；基线 19 个断言、242 34 个断言全部达到各自预期。基线在合成跨用户窗口上应拒绝，242 应正确解析；这里的 baseline PASS 不是说旧版已支持该场景。

最终被测产品 JAR：

- 路径：/home/qq/hepta-2817368e-integrated242-r1/build-r1/compiled-app.jar
- 大小：5,156,078 B
- SHA-256：294cbdaf3f38886eeab81e5738ed816894998fd0531bb4c22d2177ab6532b7b2
- 完整产品类数：1743
- 最终报告：product242-regression-r1/RESULT.json
- 报告 SHA-256：ef130a2f86727e510e3d21c5e6566d6067fad6db5751ae03ab6f6d048eb2a891

测试仅编译 WindowUserRegression 同包 harness。生产类未被替换或遮蔽。实际 JVM class-load 日志验证 PublicRetiredForeignWindows、其 WindowRow 以及 ProfileTaskPolicy.Refusal 均来自上述产品 JAR。实际 240 基线来自其原完整 JAR，SHA-256 1b4b787539fe20e2cb31c21d552615ea4eda5142ca25b3305082ec06977bbe0a。

没有手机操作；没有在此报告中宣称 Android 启动、模型、业务或旧资源清理已经通过。

## 根因与证据边界

240 PublicRetiredForeignWindows.windows() 原代码全局要求 mOwnerUid / 100000 == Window 标题中的 uN。

AOSP WindowState 明确将标题 uN 输出为 mShowUserId；它是窗口请求的显示用户。mOwnerUid 是创建窗口的进程完整 UID。WMS 对 requestUserId 另行校验并允许创建者为另一用户添加窗口，因此两个字段不具有全局相等不变量。

此次失败日志的清理拒绝为 RETIRED_FOREIGN_WM_WINDOW_UID_USER；启动路径也通过 PublicDormantRecentRead.finish / live.readRetained 使用同一个完整 WM parser。这与该字段混淆一致。原来失败时的短暂 starting/splash 窗口没有留下可恢复的完整原始 WM 快照，不能指认某个未捕获窗口为已直接观测的触发对象。

新的真实只读快照共有 27 个窗口，目前这些窗口的 show-user 与 owner-user 恰好相等。回归使用该完整快照，然后明确构造并标记三个合成场景；没有把合成数据当成当时失败的原件。

## 最小代码变更

源文件：src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java

- 原源 SHA-256：96634417e4b650b7410343149f0f563b35071b2c572d8e6dfeadbd1d2cd4035f
- 候选/242 源 SHA-256：b95e3828c93b682c4fbaf286300ae0ade123848d04dd758d76cded2a27ae5d72
- 将含糊的 WindowRow.user 改为 showUser。
- 独立派生 ownerUser = 完整 owner UID / 100000。
- 删除错误的两个不同字段必须相等的断言，保留非负、有界整数与 package 格式解析。
- identity() 继续原样输出 user_id=showUser 与完整 owner_uid，字段顺序不变。
- 只在观测 evidence() 中增加 show_user_id_observed、owner_user_id_observed。
- 未增加 Session 字符串格式要求、包名特例或按窗口类型跳过普查。

## 用户/UID 相关使用点审查

| 使用点 | 字段语义 | 修复后的约束 |
|---|---|---|
| WINDOW / HIDING_WINDOW / WINDOW_REF 的 uN | 显示用户 showUser | 所有引用与重复 summary 仍与主窗口 token、title、showUser 精确关联 |
| mOwnerUid | 创建进程完整 UID | 数值、范围、字段唯一性继续检查；原值保留 |
| expected Task 的 U= 和 A=UID | ATM Task 归属用户和完整 UID | target profile、UID/user 一致性要求原样保留 |
| appUids.contains(w.uid) | 完整进程 UID | 即使 showUser 不同，候选 UID 仍被捕获 |
| appUserPackages.contains(showUser + package) | 显示用户与应用包的额外关联 | 保持原有保守匹配 |
| requireRetainedIme | 被保留窗口类型、状态与身份 | 仍要求 IME、无 task、不可交互、无 surface，并排除目标与控制者身份 |
| PublicRetiredForeignObservation.physicalWindows | WM 与 ATM/Binder 关联 | 原有 show-user、完整 UID、task、display、root 与 ATM identity 检查完全未改 |
| ownerUser | UID 派生的进程用户 | 明确记录为观测，不授予窗口、输入或任务权限 |

android_displays 进行了独立源码审查。physicalWindows 的原有严格关联属于本次源码审查范围，没有冒称新增了其完整调用链动态测试。

## 最终回归覆盖

1. 真实完整 27-window 快照可解析。
2. 真实窗口的 user_id 与完整 owner_uid 输出语义不变。
3. 合成 starting 窗口：show-user 10、SystemUI owner UID 10320、保留实际 task/display 关联。
4. 合成非目标系统窗口：owner-user 0、show-user 10。
5. 合成窗口：owner UID 1010383、show-user 0，完整 owner 身份仍保留。
6. 负数 owner UID 拒绝。
7. 超出整数范围的 owner UID 拒绝。
8. 重复 owner UID 字段拒绝。
9. 未知 display 拒绝。
10. 窗口引用 show-user 不一致拒绝。
11. Hiding System Alert Windows 重复记录 show-user 不一致拒绝。
12. 候选 task 上仍有窗口时拒绝。
13. 同候选完整 UID 的其他虚拟 task 窗口仍拒绝。
14. 候选 Task UID 与其用户不一致仍拒绝。
15. 即使窗口 show-user 改变，候选完整 owner UID 仍被识别并拒绝不合法归属。

原基线在三个合成跨用户场景上稳定返回 RETIRED_FOREIGN_WM_WINDOW_UID_USER。242 正确区分两个用户字段，仍保持上述负例拒绝。

## 原始快照来源

由 phone_execution 独立只读采集，未为本测试增加手机任务：

- /home/qq/hepta-2817368e-phone-census-v1/wm-windows.txt
  - 92,627 B
  - SHA-256：a7b6bcf5eed26c533d51ee87db565fc8cb2135ed387b4bd4701d40bb30d366ff
- /home/qq/hepta-2817368e-phone-census-v1/wm-displays.txt
  - 39,201 B
  - SHA-256：749e5ca45b02b8c5f4285e741cd42a1c41b860fcb39fadfddd81b46ec53a9ddc

测试对输入、产品 JAR、源文件和 harness 做前后 SHA-256 核对。合成完整 dump 的 SHA-256 与选中窗口的纯元数据记录在 run-baseline.stdout / run-candidate.stdout，便于复现且与真实原件区分。

## 可复核的一手依据

- WindowState 字段注释、dump 和 toString：
  https://android.googlesource.com/platform/frameworks/base/+/1c2e8eafffd0942c3289216a714dc043e5ddf89c/services/core/java/com/android/server/wm/WindowState.java
- 当前 WMS addWindow 对 requestUserId 的独立验证、以及 getWindowOwnerUserId 返回 show-user 的语义：
  https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/wm/WindowManagerService.java

## 后续

此交付关闭了已证明的 parser 字段语义错误及对应 host 回归。原 display531 / task 的原生退出确认、242 手机 launch、工具循环与业务测试由主任务继续执行。
