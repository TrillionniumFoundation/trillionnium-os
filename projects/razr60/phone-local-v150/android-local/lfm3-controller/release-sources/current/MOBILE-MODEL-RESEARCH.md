# 手机本地模型、后台工具与测量边界

609已完成正常安装和控制器发布，安装事件保留 **Qwen3.5 4B / Hexagon NPU /8192上下文 /4线程**；当前使用仍应查看主卡与文件校验。609已有1项Qwen无App名自动路由笔记完成完整保存/离开/列表重开/逐字核对及内外清理。已有的605两项Notes、一项Calculator和600取消/重启结果可支持使用选择，但保持各自版本标签。[指南](USER-GUIDE_ZH.md) · [实际结果](PHONE-RESULTS.md)

## 硬件与运行路线

项目已核硬件为SM8750 / Snapdragon8 Elite、Android16、16GB级内存；历史内核可管理内存约14.82GiB。不同芯片或桌面的吞吐不能外推为本机结果。[Qualcomm产品资料](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

| 路线 | 项目内配置 | 已有证据与当前限制 |
| --- | --- | --- |
| Qwen3.5 4B | GGUF Q4_0、GenieX0.13.0、HTP0、8192/4 |609自动路由笔记通过；605另有自动笔记和明确App计算器通过，600取消/重启通过。各版本结果分别记录。 |
| LFM3-1.7B | 本机NPU文本路线、8192/4 |605明确App的Notes通过；605后来经普通界面切回并保存Qwen。菜单可用性须重新检查。 |
| MiniCPM5 15B-A2.5B | 历史Q3K compact专家包、MobiInfer-Android隔离worker |历史Notes通过，完整29文件包已退役；不能据旧结果称当前可切换。 |
| Gemma/LiteRT及其他视觉候选 | 独立模型、投影文件与后端合同 |菜单、HOST下载或源码入口不证明当前已导入、已运行或App验收通过。 |

原始来源：[Qwen](https://huggingface.co/Qwen/Qwen3.5-4B)、[LFM3](https://huggingface.co/LiquidAI/LFM3-1.7B)、[Mini5](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)、[Gemma](https://huggingface.co/google/gemma-4-E2B-it)、[MobiInfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android)。这些链接是模型/运行时来源，不表示此次更新采用了上游最新特性。

Qwen的HTP0、NPU选择与无自动CPU fallback是软件证据。固定MM_SELECT=2、FA_SELECT=2、MM_FWHT=0描述所选矩阵/注意力路径；Q4_0是权重存储格式，不是FP16全权重。Mini5历史的两个HTP会话也不代表两块物理NPU。没有独立PMU、逐算子利用率或公平GPU对照测量。[GenieX后端说明](https://github.com/qualcomm/GenieX/blob/main/sdk/plugins/llama_cpp/README.md)

模型菜单先列当前配置及文件齐备选项，高级候选另列；点选和保存均核文件，保存还执行原完整校验。MiniCPM5与MiniCPM-V4.7不能混称。其他GUI模型的下载、CPU/GPU示例或宣传分数不等于本机NPU工具合同通过。[菜单](source/src/org/trillionnium/hepta/local/LocalModelMenuProjection.java) · [可用性](source/src/org/trillionnium/hepta/local/LocalModelMenuAvailability.java)

## 实际609的自动路由笔记

本次指令不含App名称，真实本机路由选择NotallyX，再由独立写入提议驱动5个工具动作。完整的保存、离开编辑页、从列表重开、逐字核对后缀已实际执行；唯一标题列表与两份新完整AX证明原文字段相等，内外清理通过。[脱敏609原指标](PHONE-MODEL-NOTES609-QWEN-AUTO.json)

写入请求为warm序号2：205prompt/42generated，SDK TTFT340.335ms，decode16.7467tokens/s，App2.819s/native2.807603s，原调用至回调2.823s；本请求没有重复hash/create。路由请求的独立App/native原件不在29叶采集中，路由时延不推算。终态/resource/journal报告worker0和有效receipt，独立最终App-session/native-exit文件未采。MemAvailable前后5,202,477,056/5,247,733,760字节是快照，HTP0是软件证据，均不是峰值或PMU测量。一例不用于模型排名或泛化成功率。

## 历史605的三个请求样本

| 实际任务 | prompt / generated | SDK TTFT | native decode | App / native请求区间 |
| --- | --- | --- | --- | --- |
| LFM3明确App笔记 |213/47|116.509ms|41.1056tokens/s|6.237s /5.337218s |
| Qwen自动路由后的笔记写入 |203/42|336.317ms|16.9355tokens/s|2.787s /2.778168s |
| Qwen明确App计算器 |961/54|1.145298s|14.7536tokens/s|14.735s /14.706523s |

两项笔记都完成保存、离开、唯一列表重开和两份fresh AX原文核对；计算器经过10次真实按钮输入、两份完整AX结果核对。各任务的内外清理均有原记录。这三例覆盖两个App，不能推成所有App操作通过。

LFM3使用新worker，hash1.244521s、create2.444560s等准备另列。Qwen笔记写入是warm序号2，不含本次hash/create；此前真实路由请求的App/native原件没有收录，路由时延未知。计算器的新worker hash3.083259s、create6.231706s也不计入SDK TTFT。请求区间不包含完整工具、保存重开及清理的端到端时间，三例的指令和冷暖条件不同，不用于公平模型排名。

自动Notes的路由reason错误命名了另一个笔记App；候选wire、目标包及实际执行仍指向NotallyX。公开结果不把该自由文本当语义证据。App内嵌请求回执与任务/resource报告表明正常退出；这三次采集缺少独立末次App-session/native-exit文件，不据此声称另有最终原件。MemAvailable前后快照不是模型/DSP峰值。原指标：[LFM3](PHONE-MODEL-NOTES605-LFM3.json)、[Qwen自动Notes](PHONE-MODEL-NOTES605-QWEN-AUTO.json)、[Qwen计算器](PHONE-MODEL-CALCULATOR605-QWEN.json)。

## 历史32请求：固定任务比较

589的ABBA记录为4个固定案例×冷/暖×2模型×2次重复，共32个真实请求，每模型16请求和8个worker；它不是32个App业务。[完整比较](BENCHMARK589-PAIRED32.md) · [合同解释](BENCHMARK589-CONTRACT-INTERPRETATION.json)

| 原589指标 | Qwen | Mini5 |
| --- | --- | --- |
| 格式合规 |16/16|16/16|
| 原GOLD字面匹配 |12/16|14/16|
| 冷请求App回调中位数 |13.1025s|19.4915s|
| 暖请求App回调中位数 |2.810s|3.745s|
| 系统可用内存量级 |约5.3GB|约2.93GB|

基准输入未声明GOLD中的英文enum；同义字面值不匹配不足以证明概念理解错误，12/16与14/16不是语义排名。生产航班接口另有七个平铺字段和固定枚举，与基准嵌套对象不同；拒绝后没有自动反馈enum再生成。Mini5基准输出和Notes成功不等于它已接同一生产typed航班合同。[生产提案](source/src/org/trillionnium/hepta/local/GeneralAppSearchProposal.java)

更早短样本的完整计时、范围与失败保留在[605研究快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/450df1f08ea4408716b4da7cb878b1eee081c8b0/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MODEL-RESEARCH.md)及[592计时原口径](PHONE-MODEL-COMPARISON592-NOTES.json)，不重复累加或改标609。

## 大MoE和候选部署

Mini5约15B总参数、2.5B激活参数；较小激活量减少部分计算，并不免除全部权重、专家缓存、KV、Android和目标App开销。项目历史compact29文件为6,825,993,673字节，约6.36GiB。更大MoE还受闪存带宽、专家缺页、冷启动和散热影响，不能只按激活参数估计占用或速度。

后续研究来源包括[Mini5 LiteRT](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-LiteRT)、[LFM3-DFlash2](https://huggingface.co/LiquidAI/LFM3-1.7B-DFlash2)、[Sico-GUI](https://huggingface.co/microsoft/Sico-GUI-4B)和[hexqwen](https://github.com/MrOplus/hexqwen/blob/main/docs/STATUS.md)。候选下载或其他平台指标不证明本机推理、工作资料隔离及完整工具任务；609没有因此替换74个native成员。Sico4B两份固定GGUF仅在HOST下载校验完成，尚无609导入或推理通过；普通SAF源码入口不等于当前后台自动导入可用。现C609的严格单activity/Hepta焦点协议不能直接驱动DocumentsUI，现固定receive表也未包含4B。

## 手机内动作与显示隔离

普通流程是当前AX→本机模型动作→身份与语义检查→click/type/scroll/back/wait→新观察。Notes、Calculator、Flight、Product另有结果核验；未知任务的模型done不自动成为完整业务通过。[任务循环](source/src/org/trillionnium/hepta/local/GeneralAppSession.java) · [观察](source/src/org/trillionnium/hepta/local/GeneralAppObservation.java)

Android可能复用已有task，仅给launchDisplayId不足以证明隔离。实际输入绑定用户、UID、安装、task、window、display和节点，收尾再核资源缺席。root代理、无障碍服务和工作资料属于现有依赖，账号与个人空间分离；商城、航班、Web仍可能需要网络。609商城实测仍为App数据错误；当前任务活跃期间2.650622秒样本显示目标UID为TOP、页面RESUMED/visible、effective blocked=NONE和Wi-Fi VALIDATED。这只能排除该短样本中的Android策略阻断，不能证明HTTP端点、账号或服务端正常。[AOSP多显示启动规则](https://source.android.com/docs/core/display/multi_display/activity-launch)

609保留已核的Web归属和退出保留机制及600较窄的history-r8规则。cleanup未知时不能报告成功；同scope独立fresh证据用于收尾。HOST资格不替代真实网站查询或物理迁移测量。[验证](VALIDATION.md)

守卫不要求主屏每个像素不变，但人工切换App可能令非原子观察暂不一致而拒绝当前动作。手机本地推理、零物理屏输入，与USB拔线、锁屏、重启、任意人工并行、FPS和功耗测量是不同结论；后一组尚未验收。

## 清理与历史

历史手机退役45＋29＋8共82文件、36,318,814,449逻辑字节只计一次；后来的LFM导入和实际模型设置另列，不能据旧退役宣布当前只剩Qwen。HOST旧69组已删33,557叶、4,545,312,639逻辑字节；重复目录尝试新增删除为0。随后授权9组旧构建中间件已删7,469叶、314,690,603逻辑字节、332,967,936分配字节，实测文件系统可用空间增加193,835,008字节；同期写入未排除，净差不是独占回收量。

原源码、资格、签名、失败记录与当前构建/控制器依赖保留；新的清理候选不等于已删除。[状态及原证据摘要](STATUS.json) · [605历史快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/450df1f08ea4408716b4da7cb878b1eee081c8b0/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/STATUS.json)
