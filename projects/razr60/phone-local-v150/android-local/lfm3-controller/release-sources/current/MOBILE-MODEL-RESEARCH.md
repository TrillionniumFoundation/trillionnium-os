# 手机本地模型、后台工具与实际测量

本页记录605源码与实际安装、任务的版本检查点，不推断手机的即时版本。推荐以 **Qwen3.5 4B / Hexagon NPU** 开始中文工具任务，依据是已有笔记、计算器、取消及新请求的实际结果；这些结果按各自版本记录。**605安装时保留LFM3-1.7B / NPU /8192/4，随后已通过普通界面切换并保存Qwen3.5 4B / NPU /8192/4；本版自动路由＋笔记即使用此Qwen配置。** 安装保留与后续设置变更分别记录。MiniCPM5曾完成真实MoE笔记任务，其实验权重后来退役，不据历史成功称当前可切换。[使用指南](USER-GUIDE_ZH.md) · [当前结果](PHONE-RESULTS.md)

## 硬件与后端

项目硬件已核为SM8750 / Snapdragon8 Elite、Android16、16GB级内存；历史内核可管理内存约14.82GiB。其他Snapdragon、桌面或新一代设备的指标不能外推为本机结果。[Qualcomm产品资料](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

| 路线 | 已固定的部署路径 | 证据边界 |
| --- | --- | --- |
| Qwen3.5 4B | GGUF Q4_0、GenieX0.13.0、HTP0、8192上下文、4线程 | 605自动路由笔记与明确目标计算器均通过；600取消和新请求保持原版本标签。 |
| MiniCPM5 15B-A2.5B | Q3K compact专家包、MobiInfer-Android隔离worker、8192/4 | 历史Notes通过；完整29文件包已经退役，需重新核当前可用性。 |
| LFM3-1.7B | 已有本机NPU文本路线 |605安装保留了此配置和权重；本版Notes实际结果单列。 |
| Gemma/LiteRT与其他视觉模型 | 独立模型、投影文件及后端合同 | 菜单或源码入口不证明文件齐备、GPU匹配对比或应用任务通过。 |

上游一手资料：[Qwen](https://huggingface.co/Qwen/Qwen3.5-4B)、[Mini5](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)、[LFM3](https://huggingface.co/LiquidAI/LFM3-1.7B)、[Gemma](https://huggingface.co/google/gemma-4-E2B-it)、[MobiInfer-Android](https://github.com/IPADS-SAI/Mobiinfer-Android)。这些链接保留模型与运行时来源，不表示本次更新重新审核了所有上游版本或采用其新特性。

Qwen回执中的HTP0、NPU选择和无自动CPU fallback是软件证据。固定配置MM_SELECT=2、FA_SELECT=2、MM_FWHT=0对应所选矩阵/注意力路径；Q4_0仍是权重存储格式，不是FP16全权重。Mini5历史回执的两个HTP会话也不表示两块物理NPU。两条路线都没有独立PMU或逐算子利用率测量。[GenieX后端说明](https://github.com/qualcomm/GenieX/blob/main/sdk/plugins/llama_cpp/README.md)

## 605实际LFM3笔记请求

本版LFM3已完成1个明确指定应用的Notes案例：1次模型决策、5个工具动作，保存、离开、唯一标题重开后两次新AX核对原文，目标业务和清理通过。这没有验证自动选择应用。

213个prompt token、47个生成token；SDK生成段TTFT为116.509ms，decode为41.1056tokens/s。原native请求区间5.337218秒、App区间6.237秒；hash1.244521秒、模型create2.444560秒等准备另列。TTFT不含全部准备，以上请求时间也不是整个保存、重开和清理的任务总耗时。系统MemAvailable前8,447,463,424、后6,846,947,328字节，是两个快照，不是峰值或模型独占量。[脱敏原指标](PHONE-MODEL-NOTES605-LFM3.json)

原App回执内嵌native请求回执；任务和资源报告worker正常退出0、broker0/EOF、owned live/recents缺席，outer释放也已核。此次采集没有独立末次App-session与native-exit原文件，因此不把请求回执当独立最终退出回执。这一个短案例与Qwen600、历史589基准的输入和版本不同，不用于模型排名。

## 605实际Qwen计算器请求

本版另有1个明确指定Calculator的完整案例：1次模型提议、10次真实按钮输入，两份完整AX核对结果437；业务与内外清理通过，未直接键入答案，也不是自动路由。请求961prompt/54generated，SDK TTFT1.145298秒、decode14.7536tokens/s、App14.735秒/native14.706523秒。首次worker的hash3.083259秒和create6.231706秒另列，不纳入SDK TTFT。67份采集原件未含独立末次worker App-session/native-exit文件，最终退出0取自原terminal/resource及有效回执SHA；没有PMU或完整峰值测量。[脱敏指标](PHONE-MODEL-CALCULATOR605-QWEN.json)

## 历史32请求：能比较什么

589的ABBA记录是4个固定案例×冷/暖×2个模型×2次重复，共32个真实请求、每模型16个请求和8个worker。它是模型结构化输出基准，不是32个App业务。原数据和评分解释见[完整比较](BENCHMARK589-PAIRED32.md)、[原摘要](BENCHMARK589-PAIRED32-SUMMARY.json)与[合同解释](BENCHMARK589-CONTRACT-INTERPRETATION.json)。

| 原589指标 | Qwen | Mini5 |
| --- | --- | --- |
| 格式合规 |16/16|16/16|
| 原GOLD字面匹配 |12/16|14/16|
| 冷请求App回调中位数 |13.1025秒|19.4915秒|
| 暖请求App回调中位数 |2.810秒|3.745秒|
| 系统可用内存量级 |约5.3GB|约2.93GB|

GOLD中的英文enum并未在那份基准输入里声明。模型输出的同义字面值未匹配GOLD，不足以证明概念理解错误；12/16和14/16不构成语义能力排名。系统MemAvailable不是模型或DSP独占内存，更不是完整峰值。样本少、任务固定，也没有匹配的GPU、持续温度或功耗测量。

生产航班接口另有明确的七个平铺字段和固定枚举；基准的嵌套对象不是相同合同。生产拒绝错误结构/参数后，不会自动反馈规范enum再生成，也不把同义值悄悄改写成正确值。Mini5的基准航班输出和Notes成功不等于它已经接入同一生产typed航班路径。[生产提案](source/src/org/trillionnium/hepta/local/GeneralAppSearchProposal.java) · [模型提交](source/src/org/trillionnium/hepta/local/GeneralAppNativeSearchProposal.java)

## 历史592两次Notes：短请求指标

两次任务都完成保存、离开、重开和精确核对，均为1次模型决策、5个接受的工具子动作，但标题、输入长度和tokenizer不同。[完整原计时口径](PHONE-MODEL-COMPARISON592-NOTES.json)

| 原指标 | Qwen592 | Mini5592 |
| --- | --- | --- |
| prompt / generated tokens |191/29|209/29|
| native TTFT |0.336047秒|3.166秒|
| native decode吞吐 |16.128664tokens/s|14.478861tokens/s|
| App原请求区间 |15.774秒|提交至接受5.299490秒，准备另计12.728008秒|

TTFT不含全部准备，decode不含工具操作，App请求也不包含保存、重开和清理的完整端到端耗时。不能把上述不同区间直接排成两模型的全任务快慢。请求完成和worker退出分别取证，保留原receipt/terminal的范围，不把某一采样点当整机或DSP峰值。更早589的短样本继续留在原记录中，不重复累加或移作605实测。

605另有一次Qwen无App名Notes任务：真实本机路由请求选择Notally候选，再由写入决策完成5个工具动作与保存/重开核对。routing reason的应用标签错误原样保留；目标正确以候选、包和实际任务为证，不以该自由文本为证。该写入请求为warm序号2：203prompt/42generated，SDK TTFT336.317ms、decode16.9355tokens/s、App2.787s/native2.778168s、调用到回调2.791s；不含本次hash/create。routing的App/native请求原件未收，不能补造路由时延。MemAvailable两个快照4,728,934,400→4,693,975,040字节，不是峰值。末次worker独立App/native退出叶未收；任务/资源报告正常退出与清理。[脱敏指标](PHONE-MODEL-NOTES605-QWEN-AUTO.json)

它与上面的LFM3明确App、新worker请求在指令和冷暖状态上不同，不作为公平模型性能排名。

## 较大MoE与后续候选

Mini5是15B总参数、约2.5B激活参数的MoE。较小激活量减少部分计算，并不免除完整权重的存储、专家缓存、KV和Android/目标App开销。本项目历史compact29文件共6,825,993,673字节，约6.36GiB。35B级或更大方案还受闪存带宽、专家缺页、冷启动和散热影响，不能仅按激活参数估计占用或速度。

保留的研究方向包括[Mini5官方LiteRT部署](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B-LiteRT)、[LFM3-DFlash2](https://huggingface.co/LiquidAI/LFM3-1.7B-DFlash2)、[Sico-GUI](https://huggingface.co/microsoft/Sico-GUI-4B)、[hexqwen状态](https://github.com/MrOplus/hexqwen/blob/main/docs/STATUS.md)。上游不同平台的吞吐、推测解码或GUI基准不能作为本机NPU、工作资料隔离和完整工具任务的验收。本版没有因此更新SDK或替换native74。

## 手机内动作循环与虚拟显示

普通流程为：用户选工作资料App并给指令→当前AX观察→本机模型动作→身份与语义检查→click/type/scroll/back/wait→新观察。Notes、Calculator、Flight、Product有专门结果核验，未知任务的模型done仍不自动得到完整业务通过。[任务循环](source/src/org/trillionnium/hepta/local/GeneralAppSession.java) · [观察和动作](source/src/org/trillionnium/hepta/local/GeneralAppObservation.java)

Android可能复用已有task，仅设置launchDisplayId不足以证明隔离。实际输入绑定用户、UID、安装、task、window、display及节点，结束再核自有资源退出。后台代理需要本机root、无障碍服务和可用工作资料。账号与个人空间分离；商城、航班和Web内容仍可能依赖网络。[AOSP多显示启动规则](https://source.android.com/docs/core/display/multi_display/activity-launch)

605加入独立Web任务归属与退出保留机制，600历史r8规则原样保留。HOST35/118、custody26/115、Selection10/11及consumer47已完成；保留资源时报告cleanup未知，只有原scope的新鲜absence证据才能闭合。它不证明真实网站查询或物理屏迁移已经实测。[605资格](PUBLIC-QUALIFICATION605.json)

守卫没有冻结所有主屏像素；人工切App可能使非原子观察暂不一致而拒绝当次动作。手机本地推理、主屏零输入、普通启动链存在，与USB物理断线、人工并行、锁屏、重启、FPS和功耗实测是不同结论。后一组仍未验收。

## 当前维护与历史保留

605安装保全已通过，C/U与Web入口已发布；本版已有两例Notes及一例Qwen计算器完整结果，共3例/2应用；两项HOME初页读取不加入业务数，600Notes、非warm取消和独立新请求保持600标签。596Product失败后来完成精确资源恢复，业务仍失败。历史手机清理的45＋29＋8共82文件、36,318,814,449逻辑字节只计一次；后来的LFM3导入及605保存配置单列，不能据旧清理宣称当前只剩Qwen。

旧69组HOST产物的原退休已完成：33,557叶、4,545,312,639逻辑字节，文件系统净增加1,407,430,656字节；后来的重复目录尝试在执行前拒绝，新增删除和新增回收均为0。逻辑量、分配量与净可用空间分别报告。随后本轮授权的9组本方旧构建中间件也已清理：7,469叶、314,690,603逻辑字节、332,967,936分配字节。文件系统可用空间实测增加193,835,008字节；同期其他HOST写入未排除，不能把它等同独占回收量。当前C605的29源/23依赖及保留的完整JAR/APK前后复核通过；此批与69组分别只计一次。原源码、签名、资格、失败记录和当前依赖继续保留。

完整历史测量与旧讨论保存在[升级前研究快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/56349e09b059837b72674ced158ca852cdc158bf/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MODEL-RESEARCH.md)。当前[状态](STATUS.json)、[指南](USER-GUIDE_ZH.md)和[覆盖](APP-COVERAGE.md)只随真实同版本证据更新。
