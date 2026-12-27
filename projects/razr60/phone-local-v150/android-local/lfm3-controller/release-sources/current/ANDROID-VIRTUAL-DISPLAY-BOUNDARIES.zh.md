# Android 后台虚拟屏：为何要拒绝可能复用的已有任务

**结论：虚拟显示器是窗口放置目标，不是新的 App 身份、进程或任务隔离容器。** 同一 Android 用户中已有同目标任务时，启动请求可能复用、前移或迁移它。为了不影响主屏，项目在无法证明新任务归属或已有任务可安全复用时停止；这不等于所有 App 都无法后台运行，也不等于所有携程失败都是主屏冲突。

## 六个官方入口及其边界

| 一手来源 | 与本问题直接相关的规则 |
|---|---|
| [1 AOSP：Activity launch policy](https://source.android.com/docs/core/display/multi_display/activity-launch) | placement 同时取决于 Manifest、Intent flags 和 ActivityOptions。`setLaunchDisplayId` 指定目标显示，不保证新实例；已有实例可能继续在原屏出现或被移动。私有/虚拟显示启动另受权限及归属限制。 |
| [2 Android：Tasks and back stack](https://developer.android.com/guide/components/activities/tasks-and-back-stack) | `singleTask` 可定位已有实例并交付 `onNewIntent`；其上方 Activity 可能被清除。`NEW_TASK` 也可能使用同 affinity 的已有任务，并非必定新建。支持多实例需要目标 App 自身的相应契约，不能靠一个通用 flag 承诺。 |
| [3 Android：Background activity starts](https://developer.android.com/guide/components/activities/background-starts)（现重定向 Activity security） | Android 10 起限制后台启动。是否允许后台启动，与是否能放到某显示器是两道检查；建立 VD 不自动免除 BAL 限制，不能靠放宽原权限绕过。 |
| [4 AOSP：Input routing](https://source.android.com/docs/core/display/multi_display/input-routing) | 多屏触摸需要输入设备到显示 viewport 的明确路由。该页主要描述设备/端口机制，不证明本项目注入路径已安全；项目仍须核实际 display 和接收窗口。 |
| [5 Android：AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService) | `getRootInActiveWindow()` 的 active window 可来自任意逻辑显示；`getWindows()` 是默认屏，API30 的 `getWindowsOnAllDisplays()` 按 display ID 返回可交互窗口。需原内容读取能力/窗口 flag；弹窗、嵌入层级和实时变化都可能限制可见性。 |
| [6 AOSP：Employ work profiles](https://source.android.com/docs/devices/admin/managed-profiles) | 工作资料作为次级用户隔离 App 数据与账号；UID 包含 userId。IME、无障碍等系统服务仍有共享部分。工作资料不是另一台 Android，也不是另一份 Hepta 全局运行时。 |

## “主屏携程挡住”应怎样解释

**平台风险推导：** 若启动目标所在用户中已有携程任务，系统可能把 Intent 交给旧实例，前移原任务，甚至改变旧 back stack。仅指定 VD 不足以证明新任务独立。未经核实就使用清栈、强停、搬任务或强制多实例，会破坏“不影响用户现有页面”的目标。[1][2]

**必须区分用户和屏幕：** display0 上可以有 user10 工作资料 App；“在主屏看到携程”不能确定它是 user0 还是 user10。同包名跨用户有独立数据/身份，不能仅凭包名推断发生同一任务复用；须结合实际 user/full UID、task、component、display 和原启动结果。[6]

**项目既有证据：** 本方以前确有为防已有任务复用而拒绝启动的准入路径；另一个 actual1001 携程已成功进入 **VD807**，随后20轮未完成：先有正确查询参数提案和一次接受点击，后18次 scroll 因节点陈旧被拒（6次subtree、12次state），末表单仍北京→上海、1月20日。其原App结果200911B/SHA256 `169bf445af816e137b83fe44c1f615c7003488b842d68e8625a1eab82ad7a332`。这次属于启动成功后的表单/策略/模型决策问题，不能归因于主屏任务挡住。1002的城市专项也不等于取消已有任务隔离门或承诺所有App兼容。

## 保持主屏不受影响的实现边界

1. 沿原入口显式绑定目标用户和显示；检查既有task归属，冲突或未知就等待/拒绝，不抢占、清除或迁移其它会话的任务。
2. 启动返回后核实际task/component/user/UID/display，确认没有落回默认屏或复用未授权旧task；随后每次输入继续核窗口所有权、完整观察和原时效。
3. 读取AX时按所属display/window筛选，不把全局active root、最近焦点或相同label当目标证明。触摸接收窗、输入焦点和无障碍焦点分别核对；不能仅看VD存在或画面截图。[4][5]
4. 只释放本方证明归属的任务/显示；跨App兼容性逐项实测。多实例支持、登录页、权限页、不可完整读取的图及厂商行为仍可能导致安全拒绝。

以上第1–4项是结合官方规则得到的工程边界，不是本轮新实现或新验收。当前研究仅公开网页和既存项目证据，**HOST/Phone/ADB/锁/测试/源码修改均为0**。没有读取目标携程最新Manifest，故不声称其当前入口一定声明singleTask；具体复用原因仍以该次原启动记录为准。
