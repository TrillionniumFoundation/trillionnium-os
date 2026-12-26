# 637：普通手机主屏 Start 与本机目标虚拟屏

## 已核源码结论

用户在手机物理主屏打开 Hepta、输入指令并点击普通 Start，有完整的手机内生产调用链来启动本地推理、创建目标 App 的后台虚拟屏并执行工具。产品源码不要求 HOST 先为 Hepta 创建一个外层控制虚拟屏。本轮验收把 Hepta UI 放在外层 VD，是为了避免测试输入占用用户主屏；这与产品从普通 display 0 进入的路径是两个层次。

这一结论来自实际 637 的完整生产源码，**尚未做物理主屏直接 Start 的手机验收**。它也不等于已经证明拔线存活、锁屏运行、音频隔离、自动重连或全部 App 业务完成。安装、C/U 发布和代码支持分别记录。[实际安装和控制器事实](ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json)

## 从普通 Main 到目标后台屏

| 生产入口 | 原有检查和动作 | 对 HOST 外层 VD 的依赖 |
| --- | --- | --- |
| MainActivity 的默认入口与普通 Start | 默认 controllerEntryCurrent 有效；仍核页面、保存的运行配置、模型文件、user_button 来源与原任务预算 | 普通 Main 可以来自物理 display 0/1 |
| MainActivity 的控制 UI 定位 | 虚拟普通 Main 与 BackgroundControl 使用各自原身份；物理 Main 核实际类、未销毁、有焦点、decor 可见、完整 component、UID、真实 taskId/displayId | 不把测试的外层 VD 当作普通 Main 的必要条件 |
| PublicPermissionControllerUi | 非虚拟页面明确允许 display 0/1，并建立真实 Main 按钮来源 | 支持物理 Main 来源；不伪造 owner 或预设任务权限 |
| GeneralAppSession.start / startAutomatic | 手机 App 接纳原请求，创建资源和本机 worker，并捕获固定运行时配置 | 工作从手机 App 发起 |
| GeneralAppResource.start | 手机读取当前安装 APK，以 CLASSPATH 和原 scope/owner/generation/deadline 启动 root BackgroundDisplayBroker，再由手机 socket/RPC 请求 create、launch、window | 目标业务 VD 由手机链路创建；已有合法 preselection 可转移同一原 broker |
| RuntimeInferenceAdapter / LocalInference | 使用 ApplicationContext、当前本地 engine 和 CurrentTask 的完整绑定；推理所要求的 display >1 是 owned target business display | 这个 display 条件约束目标业务资源，不要求 Hepta 自身 Main 也在外层 VD |

MainActivity 的关键分支位于 1031–1061、1150–1169 和1174–1206；物理入口使用真实 getTaskId()/getDisplay()。GeneralAppResource 在110–151行构造当前 APK 的 app_process 命令，并在手机通过 ProcessBuilder("su", "-c", command)启动 BackgroundDisplayBroker。资源的 create/launch 是手机本地 RPC。GeneralAppSession 在2145–2185行把 owned.display、目标 package 和原 generation 传入模型任务；这里的 owned.display 是业务屏。

## 业务工具执行位置和确认

模型生成与 GeneralApp 工具循环在手机执行；目标 App 的 AX click、ACTION_SET_TEXT 及 typed 子动作由生产资源、观察和 broker 路径执行。HOST 的普通 UI 驱动负责本轮验收中 Hepta 页面创建、图审、Start/确认及证据读取，并不替代目标 App 工具实现。Typed 笔记的自动五子动作与需要人工确认的具体操作必须分别统计。

若原策略要求权限选择或“确认本次具体操作”，用户仍需回到同一 owner 页面处理。不能把 HOST 操作者点击确认计作本地模型自治，也不能因源码有正常入口就跳过 root、无障碍、目标 work profile、模型文件、安装身份、deadline、task/window/node 或输入隔离检查。

## 主屏并发的限定

正常 public-own-group 生命周期比较稳定物理设备身份和自有业务 VD/目标安装/会话归属，同时单独记录可变主屏展示事实；不以整份主屏焦点、任务或 recents 始终相等为持续门。但同一 profile 中既有目标任务、初始化采样一致性、锁屏和设备身份变化仍可能使任务拒绝。源码支持与真实并发验收不能混写。[完整正常业务调用链审查](GENERAL637-LOCAL-EXECUTION-SOURCE-REVIEW.md)

## 证据

[ORDINARY-MAIN637-LOCAL-START-SOURCE-PINS.json](ORDINARY-MAIN637-LOCAL-START-SOURCE-PINS.json)列出8个完整生产叶的相对路径、字节数、SHA-256和审阅范围。所有叶都属于本次公开的857文件 /568 Java 637源清单；原完整 JAR 为7,579,522字节、SHA-256 `d6ebc59e153c273da2d7f6272f6ea7aed6fb474bc190dbb9a0f59d768e1cc74a`。本次审阅没有 Phone 操作，也没有修改生产源码或控制器门。
