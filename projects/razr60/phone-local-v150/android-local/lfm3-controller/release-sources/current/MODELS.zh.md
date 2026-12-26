# 本地模型：实际640与版本化业务证据

当前实际安装640且本组C640/U640已绑定；其安装时保留LFM3 NPU/8192/4，后续其他设置会话已显示Qwen，因此必须读取当次模型卡和原运行配置，不能把安装配置写成永久当前值。公开生产源码本批已精确接合640；原637两笔记仍保持其实际版本。[640安装与控制器](ACTUAL640-INSTALLATION-CONTROLLER-FACTS.json)

637上已完成两项真实Notally业务：Gemma4 E2B IT / LiteRT-LM 0.21 / GPU4096 /4，及LFM3-1.7B QAD Q4_0 / NPU8192 /4。各一次本机模型提案自动驱动5个子动作，保存、退出、重开后在新的AX观察中核定精确标题与正文，内外资源均正常释放。两项覆盖一个App，不转记为640通过，也不代表全部App已验收。[完整对照](NOTALLY637-MODEL-COMPARISON.md) · [Gemma原事实](PHONE-NOTALLY637-GEMMA-FACTS.json) · [LFM3原事实](PHONE-NOTALLY637-LFM3-FACTS.json)

Gemma原请求154 prompt/65 output，SDK输出29.8474 tokens/s、SDK inference2311ms，另有prepare18657ms；LFM3原请求219/53，decode41.6809 tokens/s、SDK TTFT116.642ms、App5021ms。任务到最终重开证据分别35.110s与14.576s。分词、提示渲染、上下文、输出预算与标题后缀不同，这不是严格控制的跨模型benchmark。两路都有精确标题正文约束；Gemma MTP由实际DEX三处配置证明OFF，不能解释为开启了推测解码。

632 CPU1→HTP1→HTP2→CPU2正式复核仍保留真实失败：两组后端自身逐字重复通过，四组跨后端门和四次生成对象格式未通过，历史五case门未重现。一次短笔记成功不能推导数值门通过或一般应用准确率。[模型研究](RAZR-LOCAL-MODEL-SELECTION.md) · [脱敏原指标](QWEN632-FOUR-CONTEXT-METRICS.json)

640携程a04已真实终止为失败：LFM3的搜索字段、日期选择及表单读回正确，随后17次连续性拒绝均未派发输入，查询未提交；全任务19轮模型、20步骤、3次动作尝试，native退出0且内外清理完成。此前三个创建前拒绝不是业务执行，当前没有640业务PASS。[原终态事实](PHONE-FLIGHT640-LFM3-FACTS.json)

## 历史632及更早版本的实际记录

632安装时保留LFM3-1.7B QAD Q4_0 / NPU / 8192 / 4；peer随后开启Qwen设置会话，因此最新运行配置必须读当次原流，不能永远沿用安装配置。630的LFM3 Notally已真实PASS，首次worker请求219 prompt/53 generated，SDK decode42.902821 tokens/s、TTFT115690µs、App5159ms。一个短提案样本不证明整体吞吐、续航或全部App。

629的LFM2.5已实际执行18轮，17click、0type，确认到期goal=false，worker正常退出0；没有逐请求tokens/timing，不报tps。其generic click/type路径与LFM3 typed write_note不同，不能据此公平排名。[630原事实](PHONE-NOTALLY630-LFM3-FACTS.json) · [LFM2.5原汇总](PHONE-NOTALLY629-LFM25-FACTS.json) · [632安装保全](INSTALLATION632-CONTROLLER-FACTS.json)

632 peer 的 Qwen Notally 也已真实完成保存退出重开逐字核验：1 提案/5 自动动作，218 prompt/49 generated，SDK decode 16.8911 tokens/s、TTFT 380.089 ms、App 14.371 s。没有人工作业务确认。同版携程和小米仍失败；不能由笔记成功推断全部 App，也不把两个不同短请求当模型排名。[632 原事实](PHONE-NOTALLY632-QWEN-PEER-FACTS.json)

在该历史632检查点，634当时正在准备把固定 Gemma 接收入口与经独审的 LFM3 航班/商品搜索接到后继版本；当时632代码仍保留Qwen专用搜索门。Gemma 接收路径、文件就绪和真正推理/业务通过是三个不同事实，未安装的候选不写成已运行。

## 旧版本记录


## 623检查点的原状态

623已从实际621完成正常升级，安装时保留Qwen3.5 4B Q4_0 / NPU /8192 /4和两个完整Sico文件。随后普通界面保存LFM3 / NPU /8192 /4，并完成一项普通Main虚拟屏Calculator业务。配置随普通界面保存而变化，不把安装时模型写成永久当前模型。[安装事实](INSTALLATION623-FACTS.json) · [623案例](PHONE-CALCULATOR623-LFM3-FACTS.json)

一项计算器通过不等于所有模型或应用已通过。同版LFM3携程因未批准的本地确认超时而未完成；620 LFM3的Calculator/Notally保留620标签，615、618的Sico失败不改判。623保留目录修复，并补齐Sico提示的四个原完成/拒绝字段；HOST完整JAR检查不能证明新视觉业务已经改善。[手机结果](PHONE-RESULTS.md) · [本版资格](VALIDATION.md)

| 模型/路线 | 已有实际证据 | 当前解读 |
| --- | --- | --- |
| Qwen3.5 4B Q4_0，NPU/HTP0 | 605自动路由Notes、明确App Calculator；609无App名自动路由Notes；600取消/新请求 | 623安装时保留，随后普通UI保存LFM3；历史Qwen案例不计本版新通过 |
| LFM3-1.7B QAD Q4_0，NPU/HTP0 | 605明确App Notes；620 Calculator/Notally；623普通Main Calculator | 623一项完整计算器通过；另一次携程未完成，不外推全部App或Main携程 |
| Sico-GUI 4B，配置NPU/tools | 612普通双文件导入；615首轮成功后worker失败；618连续两轮正常close但业务失败 | 623保留双文件，提示字段修复不改权限或PASS标准；新623视觉业务尚待独立原件 |
| LFM3-VL tools | 普通UI配置、原文件及运行合同 | 不借用文本LFM3成功，设置完成不等于视觉App业务通过 |
| Gemma4 E2B IT / LiteRT GPU | 521、523、547笔记业务 | 固定旧版本样本，不宣称当前文件齐备或独立GPU硬件计数 |
| MiniCPM5 15B-A2.5B | 558、582完整Notes；589固定请求比较 | 旧29文件包已退役，不称当前保留可切换 |
| MiniCPM-V4.7 35B-A3B | 515原生生成和正常worker退出，部分Android业务另失败 | 与Mini5区分；原生通过不等于完整App业务 |
| 更大Qwen4/MoE研究包 | 历史HOST资产与作者部署研究 | 没有由这些材料新增本机推理或业务通过 |

菜单只列经过本机可用性检查的选项，高级候选与缺失原因另列；点选和保存会重新校验文件。Sico模型与projector两项均须就绪。历史固定资产大小见[旧版证据清单](MODEL-EVIDENCE.public.json)，它不是当前存量、RAM峰值或已回收空间。

## 620两项LFM3完整业务与623独立案例

620 Calculator和Notally均有独立业务、工具和清理证明。原请求指标如下；两种不同短提案各一个cold样本，不是跨模型排名。

| 实际620请求 | prompt / generated | SDK TTFT | decode | App / native请求 |
| --- | --- | --- | --- | --- |
| Calculator |835 /96|754.270ms|37.0385 tokens/s|7.419s /7.386790s |
| Notally |215 /49|198.828ms|42.2020 tokens/s|5.414s /5.392914s |

两次首次worker的hash/create准备包含在App/native区间。SDK TTFT只描述引擎生成段，不是点击开始后的端到端首响应。HTP0、无自动CPU fallback是软件记录，没有独立逐算子硬件trace；原native通过App receipt嵌入读取，不冒称另外采了末次worker退出文件。[620脱敏指标](PHONE-MODEL620-LFM3-FACTS.json)

623普通Main Calculator另有一项业务通过：1提案、10真实按键，独立proof统计8个表达式键，clear/equals分别证明，当前结果437且未直接输入结果。本页不填尚未完整读回的623请求性能数字。同版LFM3原生携程未完成；本地确认未批准后超时，goal仍false，内外清理正常。Main携程角色限制另行保留。[623业务事实](PHONE-CALCULATOR623-LFM3-FACTS.json) · [携程结果](PHONE-FLIGHT623-LFM3-FACTS.json)

推理层的production_agent_ready、phone_actions_supported_by_engine和native_action_authorized为false，描述该层不直接授予手机工具权限。完整业务由General层独立绑定owner、模型收据、工具、目标读回与清理；既不修改这些false，也不拿它们代替业务授权或验收。

## 已完成的605、609请求样本

这些是单个模型请求的测量，完整业务另外核工具、保存重开或计算结果以及清理。

| 实际版本/请求 | prompt / generated | SDK TTFT | decode | App / native请求 |
| --- | --- | --- | --- | --- |
| 605 LFM3明确App Notes |213 /47|116.509ms|41.1056 tokens/s|6.237s /5.337218s |
| 605 Qwen自动路由后的Notes写入 |203 /42|336.317ms|16.9355 tokens/s|2.787s /2.778168s |
| 605 Qwen明确App Calculator |961 /54|1.145298s|14.7536 tokens/s|14.735s /14.706523s |
| 609 Qwen自动路由后的Notes写入 |205 /42|340.335ms|16.7467 tokens/s|2.819s /2.807603s |

605的三例覆盖两个App；609是一例、一个App。Qwen自动Notes写入为warm序号2，不重复worker hash/create；此前路由请求的独立App/native原件未采，不能填补路由时延。LFM3新worker hash1.244521s、create2.444560s，以及605 Calculator hash3.083259s、create6.231706s均为准备，不能计入SDK生成TTFT。

原task/resource记录报告正常模型退出和有效回执，但这些采集缺少独立末次App-session/native-exit文件。请求embedded回执不等于另有一份独立末次退出原件。输入、输出、冷暖条件与版本不同，不构成公平模型排名。

原指标：[605 LFM3](PHONE-MODEL-NOTES605-LFM3.json) · [605 Qwen Notes](PHONE-MODEL-NOTES605-QWEN-AUTO.json) · [605 Qwen Calculator](PHONE-MODEL-CALCULATOR605-QWEN.json) · [609 Qwen Notes](PHONE-MODEL-NOTES609-QWEN-AUTO.json)。

## 618 Sico历史连续调用的边界

本次有两轮实际模型回复，但第一轮只清除，第二轮便返回文本结束，独立核验仍显示按键数0、完整算式未观察到、等号未接受。原任务与资源报告模型退出0、有效退出回执，目标和外层均正常清理；这与615旧worker退出78是不同结果。暂不填入未采集的618 TTFT、token/s、内存或独立native timing。[618案例事实](PHONE-CALCULATOR618-SICO-FACTS.json)

## 615 Sico失败中实际完成的第一轮

615 Sico使用普通逐轮视觉动作路径，已成功完成一轮截图推理并接受一次点击；第二请求准备后、native执行前失败。真实stderr为“resident private directory changed”，worker退出78；Java随后拒绝失去原owned child的驻留请求。它不是零推理样本，也不是完整Calculator通过。[脱敏原件指标](PHONE-MODEL-CALCULATOR615-SICO-FAILED.json)

首轮App回调区间47.030671024s，native46.477992274s；multimodal prefill17.747925566s、constrained decode11.776827236s。prompt2999含1000个image token，prompt positions2049，generated75含EOG。原截图1224×2992、上下文8192、threads4、max output256。没有TTFT原值，不用prefill或App总时冒充TTFT。

语言后端HTP0、视觉后端GPUOpenCL/Adreno830是原native软件记录，没有自动后端fallback；它不证明零CPU工作或独立PMU利用率。12次采样中进程RSS最大903,438,336B，进程生命周期HWM928,362,496B，系统MemAvailable最低3,157,024,768B；这不是整个模型、GPU、DSP或整机峰值。

首轮视觉请求与Qwen/LFM3的一次typed写入提议具有不同输入和动作流程，不能只用token/s或首轮时长得出公平业务排名。原worker正常CLOSE无效，但所属generation和内外资源已无强杀收尾；清理不改变业务失败。

618只让目录比较忽略合法变化的nlink、大小与时间戳，仍核目录类型、设备/inode、完整mode、UID/GID、0700及无符号链接。文件哈希、输出父目录和Java活worker门没有放宽。原Android日志没有给出具体目录或字段；HOST真实文件系统复现与修复通过24例66检查。[生产修复](source/native/vlm-worker/native/private-io.inc)

## 早期同版样本与32请求比较

547同版中文笔记三例均保存、离开并重开核对；每项只有一个样本，缓存、温度、tokenizer和输出并未控制。

| 547完整Notes | 资源→最终目标AX | App区间 | 生成TTFT | 原生成速率 |
| --- | ---: | ---: | ---: | ---: |
| Qwen4B NPU |22.402s|12.402s|576.473ms|16.171 tokens/s |
| LFM3 NPU |15.803s|5.745s|196.836ms|42.457 tokens/s |
| Gemma E2B GPU |25.676s|prepare9.106s＋generate请求6.130s|未记录|SDK output28.009 tokens/s |

LFM3在该样本更快、更小的事实保留，尚不能外推普遍质量和覆盖优势。Gemma的prefill检查时长不能填成TTFT，它的SDK output速率也未证明与其他引擎decode完全同口径。[历史模型证据](MODEL-EVIDENCE.public.json)

558的Mini5完整Notes用独立准备12.439s、App请求5.708s；从准备开始到callback18.528s。不能用5.708s直接与Qwen含hash/create的17.412s相除。547、554中Mini5的原生执行、来源门拒绝或错误UI路径仍保留各自失败；不改写为OOM，也不改判业务成功。

589固定ABBA比较为4个案例×冷/暖×2模型×2次重复，共32个真实请求，每模型16请求。两者格式合规均16/16；原GOLD字面匹配Qwen12/16、Mini5 14/16。输入未声明GOLD英文enum，字面不匹配不充分证明概念错误，所以这不是语义准确率排名，也不是32个App业务。冷请求App回调中位数Qwen13.1025s/Mini5 19.4915s，暖请求2.810s/3.745s；不把准备和生成阶段混用。[原比较](BENCHMARK589-PAIRED32.md) · [合同解释](BENCHMARK589-CONTRACT-INTERPRETATION.json)

## 内存、后端与更大模型

模型存储大小、进程RSS/PSS、系统MemAvailable、DSP映射与片上工作内存是不同量。历史Mini5资产6,825,993,673B、Mini4.7资产17,769,032,040B说明存储开销；它们的进程PSS采样不能被写成“15B只需200MB”或“35B只需160MB”。专家、KV、驱动、GPU/DSP分配、缓存和目标App都可能不完整计入一个进程的PSS。

558的独立Qwen日志曾记录v79/cDSP/HTP0和33/33层offload。该运行时日志中的通用“GPU”offload字样不能反读成Adreno测试。HTP0选择和无fallback证明软件执行路线，不是所有算子都在NPU或没有CPU辅助。[历史后端证据](MODEL-EVIDENCE.public.json)

更大MoE可以通过专家流式加载、映射、缓存或分块降低同时驻留量，也会增加闪存I/O与调度成本。激活参数不能代替完整下载和内存需求。作者其他设备的速度、草稿方案和GUI模型卡不填入本机表；既有来源与固定快照见[MoE研究](MOBILE-MOE-RESEARCH.zh.md)和[GUI模型研究](MOBILE-GUI-MODEL-RESEARCH.zh.md)。

618保留616显式prefill诊断按钮，普通GUI请求不会因此每轮运行CPU参考或自动切后端。原23例82项诊断请求HOST资格是接口证据，原计划的实际CPU/HTP数值对照仍独立，不由继承推成完成。

## 使用与证据边界

对当前任务，先看普通菜单的实际模型与文件，再看目标业务是否有独立核验。文本typed提案、普通视觉多轮动作、原生搜索和Web helper有各自合同，不把某个模型的一次Notes成功扩展成全部Flight/Product资格。

结果应分别记录准备、首请求、warm请求、TTFT、decode、完整工具任务和清理。不同tokenizer的token/s不代表正确率；App数据错误、登录页、模型动作错误与引擎生命周期缺陷也必须区分，均不凭原因替业务改判。

原设备身份、私人指令、正文和原始日志不公开。旧详细表保存在[此前文档快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2c442bfd3b304cd9db04b33833cf976a88b72312/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MODELS.zh.md)，其中“当前保留”和“待32请求”等当时状态已由本页更新。模型文件与第三方运行时仍按各自上游项目和许可证取得。[指南](USER-GUIDE_ZH.md) · [状态](STATUS.json)
