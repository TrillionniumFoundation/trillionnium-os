# 637 普通 GeneralApp：主屏并发与手机本地执行源码核查

## 结论和适用范围

普通 GeneralApp 的 public-own-group 生产调用链没有把整份主屏画面、焦点、任务或 recents 快照始终相等作为持续运行条件。它持续比较物理屏设备身份、自有虚拟屏身份、原目标安装与会话归属，并将可变的物理展示状态单独记录。因此源码允许无关主屏展示在任务期间演化。

这是对实际 637 完整生产源码的静态结论。原审阅封件早于安装；其后实际633→637升级及C637-r2/U637-r2发布已另行核实，但这不会把静态审查变成真机并发、业务或拔线验收。本核查没有操作手机、执行模型、重跑资格或修改生产。[实际安装/发布](ACTUAL637-INSTALLATION-CONTROLLER-FACTS.json)

## 普通物理 Main 也有完整本机入口

实际637源码明确允许普通Main从物理display0/1点击Start。手机GeneralAppResource自行启动root BackgroundDisplayBroker并创建目标业务VD；LocalInference所要求的display>1绑定目标业务资源，不要求Hepta自身位于HOST外层控制VD。本轮HOST外层仅是验收Hepta UI的方式。物理主屏直接Start尚未实测，原权限、模型、用户/profile、安装和输入门保持。[完整8叶源码证明](ORDINARY-MAIN637-LOCAL-START.md)

## 普通任务在手机执行的入口

1. MainActivity.beginGeneralTask（1174–1206）核普通 user_button 来源、页面和保存配置，再调用 generalApp.startAutomatic 或 start。入口预填指令和实际普通 Start 是两个步骤。
2. GeneralAppSession（209–275）接纳后在手机请求 GeneralAppForegroundService，并启动 hepta-general-app worker；Run 进入本机 inference 并创建 GeneralAppResource（1140–1180）。
3. GeneralAppResource.start（110–151）读取手机当前安装 APK，设置 CLASSPATH，构造 /system/bin/app_process / org.trillionnium.hepta.background.BackgroundDisplayBroker；手机 App 的 ProcessBuilder("su","-c",command) 在125行启动它。命令绑定原 socket、owner UID、generation、目标 profile、public scope、lease 与 deadline。已有 owner preselection 时转移同一原 broker；前置进程也由手机 GeneralAppOwnerPreselection.begin（46–65）启动。
4. Resource 使用手机本地 socket/RPC 请求 create、launch、window。Broker 的 launchProfile（1108–1131）指定自有 display 的 ActivityOptions 并核原目标安装和 task 身份。HOST 不代替这条业务链对目标 App 执行工具。
5. Session 在手机将模型回复送入 typed search/notes 或 view.dispatch（1208–1323，Moto1781，Notally1860等）。普通 AX 输入经过 fresh 目标核验后，在 GeneralAppObservation 1745调用目标 AccessibilityNodeInfo.performAction；文本使用 ACTION_SET_TEXT。Notally的 focus/setText 也在手机1869/1888执行。scope、窗口、节点、模型请求和 deadline 仍提供原输入约束。

## 正常生命周期中的真实比较谓词

| 调用位置 | 比较或要求 | 主屏展示状态的处理 |
| --- | --- | --- |
| Broker.guard 940–957 | 原请求、生命周期、关闭状态、凭据条件、目标安装、活动会话、自有 VD | 没有整份物理画面相等条件 |
| Framework.physicalIdentities 98–115 | 物理0/1的 id、uniqueId、type进入稳定身份哈希 | group/state/rotation/width/height/density另写observed facts，controls_runtime_admission=false |
| Framework.freeze/read 117–143 | 前后稳定身份、current user、sameLifetimeIdentity | 可变展示事实不进入稳定身份比较 |
| Policy.DisplayState.same 110–113 | owned VD的id/name/uniqueId/owner/flags/group/remove/IME | 严格绑定自有VD，没有比较无关主屏任务/焦点 |
| Policy.sameLifetimeIdentity 181–184 | scope、owned VD、稳定物理身份、current user、target user | 不比较physicalObservedFacts、物理任务或recents整图哈希 |
| Broker公共权限初始化1098–1106 | public模式比较ownership projection；旧其它模式保留自身整图比较 | 旧分支不能用于推断普通public模式冻结主屏 |
| PermissionWindowObservation 192–200 | public初始化比较原scope、target、owned VD和设备身份 | 每次完整audit仍绑定单次wire，无关user-0 UI可变化 |

Broker.verifyDisplay（2248–2267）的普通public分支读取真实framework几何和owned VD身份，进入 Framework.read 并核 screen lease；上述结论来自正常业务路径，而非recovery类。

Session1166–1172还在原 runtime handoff 成功后提示可切换主屏应用，权限选择或操作确认需返回Hepta处理。这只适用于相应handoff已成功的分支，不能跳过初始化或确认。权限专用PhysicalDisplayFence的完整哈希与HOST验收driver的physical_change_latched不是这条正常持续准入谓词。

## 必须保留的边界

- 物理设备、用户/profile、目标安装、自有VD、目标task/window/node、权限和输入通道仍须满足原门。这不是任意display输入授权。
- profilePreflight（969–991）仍要求应隔离域中的所选目标未被占用，并为无关物理任务做独立完整UID/recents连接。主屏可使用其它App，不等于可以抢占同一profile的既有目标任务。
- 初始化完整读取仍有时限与内部一致性要求；采样期间变化可能使该次读取拒绝。“没有全程主屏冻结门”不保证任意变化时刻都能接纳。
- 手机凭据、用户和原lifetime条件没有放宽。锁屏或设备/用户身份变化仍可能拒绝。
- 敏感动作需要本机普通owner确认。HOST操作者点确认须单记人工参与，不能计作模型自治。
- 本报告不证明音频隔离、无线ADB重连、拔线后实测存活或全部App业务成功。HOST仍负责当前部署、验收、Hepta普通UI编排与证据采集；业务工具本体在手机执行。

## 可复核证据

[GENERAL637-LOCAL-EXECUTION-SOURCE-PINS.json](GENERAL637-LOCAL-EXECUTION-SOURCE-PINS.json)列出10个完整637生产叶的相对路径、字节数、SHA-256和相关行号。它们现在对应本次公开的实际637生产树。封件重新读取完整叶核同SHA，仅保存静态结果。普通入口原HOST读取1a2b116c8d3-d253-2d12f已0/full/durable/stderr0；其它normal guard/projection/resource原分段读取均已完整读回。

原私有审阅报告5955字节，SHA-256 7e82526c4ef1083406bbf1ec71635eb321289a6e2f6f01ad4acc269351743e80；本公开版仅调整索引文件名及路径说明。

目标JAR：7579522字节，SHA-256 d6ebc59e153c273da2d7f6272f6ea7aed6fb474bc190dbb9a0f59d768e1cc74a。
目标签包：80293828字节，SHA-256 f856ccfcff71ae9bf355fd8e52d60c2967959e3a238f4750ce55fe5f9ea8c4d3。

构建/签名与静态源码事实不转换为当前idle、业务或人工并发实测结论；实际安装已有独立原事件证明。
