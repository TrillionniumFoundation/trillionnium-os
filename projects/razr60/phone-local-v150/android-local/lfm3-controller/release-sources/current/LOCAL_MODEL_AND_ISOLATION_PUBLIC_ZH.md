# Razr 本地模型与后台隔离：990 合并前决策记录

日期口径：2026-12-22（America/New_York）。本文件记录研究和当前工程选择，不代表 990 已安装或业务验收已通过。

## 目标与当前状态

目标是在 Razr 自身运行模型，由手机上的工具执行应用操作；主屏和外屏不接收测试输入。航班查询、商品浏览和笔记写入必须以应用实际页面结果验收，模型声称完成不算完成。

最近一次完整安装身份核对仍是 989：
- version：989 / 0.989.0-local-bg-litert；
- APK SHA-256：60a438e21807354e02cd43a93042ef49b90bd853e2a186f9eec85f65e6934582；
- 本轮独立只读占用记录已保留在私有工作区，公开记录不包含设备序列号或主机绝对路径；
- 17,565 字节，SHA-256：4f68060ea364971263cf55989126070e08b2206ed8cb2fc9f8a7c6147a409ead。
该次记录只见物理屏 0、1 和 launcher 任务，没有 Hepta 虚拟屏；它不是未来安装或启动时的实时放行依据。

990 以实际 989 源码为父版本，正在合入计算器工具提案、航班查询接续、商品规格读取和 Mini5 正常导入。旧版本的成功或失败不会改标为 990 结果。

## 手机硬件与算力口径

本机读取到 SM8750 / Adreno 830，Hexagon HTP v79；运行库报告 8 个处理线程、6 个 HVX 单元、1 个 HMX 单元及 8 MiB VTCM。HTP0/HTP1 标识不能直接解读为两颗独立 NPU；报告的单次映射限制也不能当作整个模型的总容量上限。实际吞吐需区分 prefill、decode、首次准备和工具任务总耗时，并记录热状态与峰值内存。

## 模型选择

| 方案 | 当前用途 | 必须继续验证 |
| --- | --- | --- |
| LFM3-1.7B QAD Q4，Hexagon NPU，8192 context / 4 threads | 现有快速本地工具路径的默认候选 | 当前版本的完整应用任务成功率 |
| Gemma4 E2B，LiteRT 0.21 GPU，4096 context / 4 threads | GPU 对照与计算器工具修复 | 修复后的实机工具链、真实结果和退出 |
| MiniCPM5 15B-A2.5B Q3K compact | 更大 MoE 的专家按需读取候选 | 正常导入、数值/任务效果、峰值内存、读盘代价和持续运行 |
| LFM3-VL-2B MobileAgent LiteRT | 后续视觉代理研究候选 | Razr 上的图像链、折叠屏比例、应用任务表现 |

手机读取的 MemTotal 为 15,913,943,040 字节，约 14.82 GiB。Mini5 已保留的完整 HOST 模型包为 29 个文件、6,825,993,673 字节。模型包大小、激活参数量、推理常驻内存和峰值内存是四个不同指标；A2.5B 不代表全部权重只需 2.5B 的存储，也不能推导低于某个内存峰值。

更大的 MoE 可以依靠外存专家读取与缓存运行，不能仅凭“完整权重大于 RAM”断言无法运行。实际收益取决于专家命中、UFS 读取、DDR 带宽、预取和调度。当前没有将 35B 模型宣称为 Razr 的已验证日常方案。

历史 637 的 Notally 固定文本任务曾记录 LFM3 NPU decode 41.6808552 token/s；Gemma GPU 的 SDK 记录约 29.8474 token/s。两次 tokenization、输入和准备状态不同，不能作为公平排名，也不是 989/990 的测试成绩。640 的携程、Gemma 计算器和小米任务均未完成各自业务目标，原失败保留。

## 最新上游研究的可用结论

1. [Qualcomm LFM3-VL-2B](https://huggingface.co/qualcomm/LFM3-VL-2B) 给出不同设备/后端/上下文的性能结果。8 Elite For Galaxy 的数据不等于本机 Razr 的测量，更不等于 GUI 操作成功率。
2. [LFM3-VL-2B-MobileAgent-LiteRT](https://huggingface.co/experimentalmachines/LFM3-VL-2B-MobileAgent-LiteRT) 的作者模型卡报告固定 1280×576 图像输入、4096 context、LiteRT 0.19.1 测试和 3/11 个端到端手机任务成功。测试设备是 SM8975 参考机，不能直接宣称在本机更好。固定图像形状还需核对 Razr 的屏幕比例。
3. [MobiAgent](https://github.com/IPADS-SAI/MobiAgent) 与 [Mobiinfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android) 提供手机推理和代理实现。当前读取的上游 README 介绍跨层专家缓存/预取、外存读取和推测解码等技术；这些值得按同一任务比较。
4. Mobiinfer-Android README 的部分新版本条目日期晚于本记录的客户端日期。不得把这些条目写成截至 2026-12-22 已发布、已安装或已在 Razr 验证的版本。
5. 本轮研究没有下载替代模型，也没有据此更换 native runtime。先完成现有可运行后端的业务修复，之后以同样任务和资源条件比较候选。

Qualcomm 的相对性能提升百分比不能改写成绝对 TOPS。厂商 token/s、离线动作预测准确率和手机应用任务成功率必须分别报告。

## 后台显示与音频

普通 VirtualDisplay、独立显示焦点和音频焦点隔离是不同能力。当前普通业务测试只能依据真实的 display/task/user/UID 和输入记录验收；“主屏输入为 0”本身不能证明用户同时操作主屏时完全不受影响。

官方 [Companion app streaming](https://source.android.com/docs/core/permissions/app-streaming)（页面标注更新于 2026-12-16）明确把 COMPANION_DEVICE_APP_STREAMING 角色限定于预装 priv-app。Android 16 的 [平台 manifest](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-qpr2-release/core/res/AndroidManifest.xml) 将 REQUEST_COMPANION_PROFILE_APP_STREAMING 声明为 signature|privileged；[角色定义](https://android.googlesource.com/platform/packages/modules/Permission/+/6a84225de0/PermissionController/res/xml/roles.xml) 有 systemOnly 要求。

Android 16 的 [AudioManager 实现](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-16.0.0_r1/media/java/android/media/AudioManager.java) 会记录创建 Context 的 deviceId；只有带自定义音频策略的 VirtualDevice Context 进入独立音频焦点处理路径。普通 VirtualDisplay 的 displayId 不等价于这样的 deviceId。

因此，普通安装的 Hepta 不能仅凭增加 manifest 项和一次 consent，就获得系统级 VirtualDevice 音频隔离。测试框架的资格绕过不是本机正式方案。媒体应用的后台启动/播放仍须独立解决焦点与路由，未完成前不宣称全部应用均不影响主屏音频。

已读实际 989 的连续调用链和当前 HOST 验收控制器：PublicOwnGroupFramework 只把 display_id、unique_id、type 用作物理设备的持续身份；BackgroundDisplayBroker 通过 PublicOwnGroupTaskFence 检查选定目标与本会话任务的位置。普通主屏 App 切换不是全屏指纹改变即终止。HOST fresh_observation.require_main_unchanged 同样只比较三项硬件身份，并另查本会话任务是否跑到物理屏。完整顺序读取无法关联当前焦点时仍会拒绝当前动作，要求新鲜观察；这与已经证明后台任务越界不同。上述源码结论不是用户持续操作主屏时的实机体验验收，后者仍未完成。

## 验收顺序

先验证 990 的实际安装身份、实际 C/U 绑定与原数据保留。保持安装时原 runtime 配置，先完成 Mini5 的正常 Receiver 传入全部 29 文件及正常 UI 导入；逐文件保留原 READY 记录，私有导入文件全量校验成功前不删除传入文件。随后才在普通 UI 切换并保存模型，执行：
1. GPU 计算器：模型提出算式，工具实际输入，独立读回显示值。
2. 本地模型笔记：保存、重开、比对标题正文。
3. NPU 携程：原航班参数、日期、一次查询、真实航班与票价读回；登录条件单独记录。
4. NPU 小米商城：实际搜索、同商品详情名称/展示价/可见规格字段；不购买。
5. Mini5：按相同业务任务评估本机生成、工具操作、峰值内存与退出。
6. 普通应用后台首页/操作覆盖与主屏并发行为；媒体应用待音频隔离完成后单独放行。

新模型测试完成后，按依赖关系删除本任务的多余构建输出和重复传入文件。最终模型、源码、可重建配置及必要结果保留；不删除其他并行任务的控制器和资产。
