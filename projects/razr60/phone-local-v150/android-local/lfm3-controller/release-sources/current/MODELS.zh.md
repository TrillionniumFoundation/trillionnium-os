# Hepta 本地模型：实测、资源与选择

## 当前结论与版本范围

**当前集成默认仍为 Qwen3.5-4B Q4_0 / Hexagon NPU / 8192 上下文 / 4 个 CPU 侧线程。MiniCPM5 15B-A2.5B 保留，等待同版完整比较。** 这个选择有已完成业务和现有工具适配的依据；现有数据尚不能证明 Qwen 在所有任务上最快或质量最好。LFM3 在同一547版本的短笔记样本中有明确速度优势，Gemma在GPU完成过笔记业务，两种较大MiniCPM MoE也都真正执行过本机推理。[本项目证据摘要](MODEL-EVIDENCE.public.json)

选中Qwen文件为Qwen3.5-4B-Q4_0.gguf，完整SHA-256为298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb。threads=4是CPU侧worker配置，不表示模型完全不用CPU。[Qwen官方卡][qwen35]

本页面向586源码及文档版本。586已完成原正常升级，安装回执确认模型就绪与运行时保留；完整HOST资格、签名及安装通过仍不等于本版业务全部验收。**本页尚未纳入已完成的586“32请求ABBA”结果，也不发布其胜者或通过率**。手机安装和本版业务状态以[STATUS.json](STATUS.json)、[VALIDATION.md](VALIDATION.md)的实际收据为准。下表和后文每个本机数字均保留执行版本，历史成功不会被改写为586实机成功。

| 证据层 | 已有内容 | 能回答的问题 |
| --- | --- | --- |
| 历史Phone业务 | 547、558、579以及下述582原任务；有原模型回执、工具过程、目标核对和清理记录 | 这些具体版本、配置和任务是否完成 |
| 历史Phone原生推理 | MiniCPM-V4.7的515请求等；模型完成，但Android业务另有失败 | 模型能否在本机运行，原生耗时多少 |
| HOST源码、原件重放和完整JAR资格 | 586适配、错误处理、输入及恢复合同 | 实现是否满足已测试合同；不等于新模型跑分 |
| 上游作者材料 | 官方模型卡、运行时文档、其他设备的原始报告 | 架构、部署方法及作者设备上的结果；不等于本机实测 |
| 待完成对照 | 最终同版32请求、统一计时和质量评分 | 尚无可公布的完整赢家；未完成项保持未知 |

## 模型身份、资产和真实运行范围

下列GB均为十进制存储大小，GiB采用2³⁰字节。资产大小来自已固定的历史清单，**不是当前剩余空间、模型RAM峰值或已回收空间**。

| 模型 | 固定历史资产 | 已实际运行的后端与配置 | 已证明的范围 |
| --- | ---: | --- | --- |
| Qwen3.5-4B Q4_0 | 1件，2,583,221,408 B，约2.583 GB | GenieX 0.13 / llama.cpp，NPU请求，HTP0回执，8192 / 4 | 多版完整笔记；579计算器；582笔记原件见后文 |
| LFM3-1.7B QAD Q4_0 | 1件，1,049,615,680 B，约1.050 GB | GenieX 0.13，NPU / HTP0，8192 / 4 | 547中文笔记保存、离开、重开核对成功 |
| Gemma4 E2B IT | 1件，2,481,831,936 B，约2.482 GB | LiteRT-LM 0.21.0，SDK报告GPU，4096 / 4 | 521、523、547完整笔记；没有独立GPU计数器证明 |
| MiniCPM5 15B-A2.5B compact | 29件，6,825,993,673 B，约6.826 GB | Mobi 0.5.11，v79 / HTP会话，8192 / 4 | 558完整笔记；582新样本见后文 |
| MiniCPM-V4.7 35B-A3B | 43件，17,769,032,040 B，约17.769 GB | Mobi 0.5.10，v79，8192 / 4；这里为纯文本运行 | 515两次完整原生生成、worker退出0；已索引笔记业务没有保存重开成功证明 |
| Qwen4-35B-A3B compact-v2研究包 | 历史HOST清单43件，27,547,187,520 B | 历史Mobi 0.5.4包与适配研究；未纳入本机生成结果 | HOST文件及集成事实；本机速度、内存峰值、工具质量均未验收 |

“Mini47”指MiniCPM-V的**4.7版本**，并非47B，也不是MiniCPM5。MiniCPM5官方卡列15B总参数、2.5B激活参数；V4.7的本项是35B-A3B。激活参数描述一次前向使用的部分，不表示其他专家可以从完整模型资产中省略。Gemma E2B在官方卡中归为dense：2.3B effective、含embedding约5.1B；本项目测试的是固定LiteRT包，不能擅自把它写成GGUF Q4_0或MoE。[MiniCPM5官方卡][mini15] · [MiniCPM-V4.7官方卡][mini47] · [Gemma官方卡][gemma]

Mini15资产包含主体、27个专家层文件及manifest；Mini4.7包含主体、40个专家层文件和配套元数据。Mini4.7这组资产约16.55GiB，大于历史内核报告的约14.82GiB整机RAM，却确实完成了推理。它说明运行时不必把全部存储资产同时常驻内存；不能反推它在任意缓存、上下文或热状态下都能顺畅运行。

## 最接近横向比较的547笔记样本

三项都在同一APK及笔记App完成等价的中文标题/正文任务：一次模型决定、五个受约束子动作、保存离开后重开并精确核对。每项只有一个样本，分词器、schema、上下文、输出长度和运行顺序不同；温度、文件页缓存没有控制。任务计时从业务资源建立到最终目标AX，不含设置会话与外层释放。[证据：Q547、L547、G547](MODEL-EVIDENCE.public.json)

| 547成功样本 | 资源→最终目标AX | App推理/准备范围 | 生成阶段TTFT | 原回执生成速率 | 输入 / 输出token |
| --- | ---: | --- | ---: | ---: | ---: |
| Qwen4B NPU | 22.402 s | App 12.402 s；hash 2.647、create 6.861、generate 2.280 s | 576.473 ms | decode 16.171 tok/s | 201 / 29 |
| **LFM3 NPU** | **15.803 s** | App 5.745 s；hash 1.007、create 3.263、generate 1.068 s | **196.836 ms** | **decode 42.457 tok/s** | 210 / 37 |
| Gemma E2B GPU | 25.676 s | prepare 9.106 s＋generate请求6.130 s；SDK inference 1.750 s | 未记录 | SDK output 28.009 tok/s | 135 / 45 |

**LFM3这次更快、更小的优势是真实结果，应保留。** 它支持将LFM作为短中文笔记等特定任务的候选，尚不足以证明同等Flight/Product覆盖或普遍质量优势。Gemma的274ms记录属于输入预算/prefill检查，不能填成TTFT；它的SDK output速率与其他引擎的decode字段也没有被证明完全同口径。

Liquid官方把LFM3-1.7B定位为端侧小型混合架构；Qualcomm也提供其模型入口。本项目的42.457tok/s来自上述本机原件，不来自厂商的另一设备表。厂商支持列表、更新后的草稿模型和模型卡成绩不能追溯改变这次固定运行时的结果。[Liquid LFM3][lfm] · [Qualcomm模型条目][lfm-qcom]

## Mini15：已经跑通，准备时间必须单列

558中，Mini15第一条配置/准备会话未Start，不计为业务失败；第二条才是真实成功任务。该任务准确保存中文标题与正文，离开后唯一重开、逐字核对，1个模型提案、5个接受子动作，worker退出0、物理显示输入0。[证据：M15_558](MODEL-EVIDENCE.public.json)

| 558单样本 | 资源→最终AX | 独立准备 | App请求 | 生成TTFT | 输出与decode |
| --- | ---: | ---: | ---: | ---: | --- |
| Qwen4B | 27.946 s | 含在请求路径 | 17.412 s | 576.948 ms | 41 token，16.407 tok/s |
| Mini15 | 30.090 s | **12.439 s** | **5.708 s，不含准备** | 3.122 s | 42 token，派生17.834 tok/s |

Mini15从准备开始到callback为18.528s；两段相加18.147s，另有381ms间隔。用5.708s直接除Qwen的17.412s会遗漏Mini的准备阶段。两任务也没有构成受控冷/热请求对照。[558 Qwen事实](NOTE558-QWEN-FACTS.json)

较早失败仍按原版本保留：

- **547 Mini15：** 两次原生请求完成，创建点击被接受，随后编辑被旧来源合同拒绝；当时该来源分支只接受旧Mini4.7 profile。这是集成问题的证据，不能写成OOM或模型不会输出中文。
- **554 Mini15：** 六次普通动作请求完成，部分创建和编辑接受，后续选择了不正确的搜索/UI路径，没有完整保存重开证明。这是真实业务失败；多轮普通动作流程与558的一次typed提案不能直接按总时长排名。
- **515/521 Mini4.7：** 原生生成和部分创建动作真实发生，Android来源检查阻止后续完整笔记。原生PASS保留，业务PASS不补写。

Mini4.7在515的两个请求分别为2446/116与2057/123输入/输出token：prefill 51.879 / 39.575s，生成TTFT 51.891 / 39.587s，decode 8.280 / 8.811tok/s；另有约31.976s准备。长提示预填充是该样本的明显成本。它们没有复用prompt cache，与几十token短JSON提案的任务长度相差很大。[证据：M47_515、M47_521](MODEL-EVIDENCE.public.json)

## 较新业务证据及其限制

579的命名笔记和计算器均有完整真实结果。笔记为1模型/5子动作，资源至最终AX 29.711s、App请求18.764s、生成TTFT 504.358ms、decode 16.354tok/s；计算器为1模型/9个接受按键，任务27.661s、生成TTFT 1,109.057ms、decode 14.635tok/s。二者均有worker、内部任务及外层释放证据；最终成功依据是工具和目标核对，原model_reported_complete=false不改写。[579笔记事实](NOTE579-QWEN-FACTS.json) · [579计算器事实](CALCULATOR579-QWEN-FACTS.json)

### 582：Qwen与Mini15都完成了同类笔记业务

两组582原任务均有完整模型回执、目标核对和释放原件：1个模型决定、5个工具子动作，保存、离开、重开后准确读回标题和正文；物理显示与外部模型输入均为0。它们是真实手机业务成功，仍各自只有一个样本，不能代替待完成的32请求比较。[证据：Q582_NOTE、M15_582_NOTE](MODEL-EVIDENCE.public.json)

| 582原样本 | 准备或App计时 | 生成TTFT | decode时长 | 输入 / 输出token | decode速率 |
| --- | --- | ---: | ---: | ---: | ---: |
| Qwen4B | App 16.470 s，包含hash/create；原生13.623 s | 339.027 ms | 1.635744 s | 188 / 26 | 原生15.8949 tok/s |
| Mini15 | 独立准备11.960 s；本表不填未统一口径的App总时 | 3.118 s | 1.744445 s | 203 / 26 | 由26/decode秒数派生14.9045 tok/s |

Qwen这条请求的hash为3.258s、create为7.855s、generate为1.886s。Mini15的准备在另一阶段记录，不能用11.960s直接与16.470s相除后宣称更快。两者提示token数不同，温度和缓存未受控；后续另有Qwen暖请求，也没有混入这里的首请求样本。Mini15在该原生记录中明确未复用prompt cache。

这组结果支持“Mini15已具备本机大MoE笔记业务能力，值得继续比较”，也支持“Qwen在这个短提案的生成TTFT更低”。它不支持所有中文任务质量、完整任务耗时或长期稳定性的总排名；两项独立硬件验证字段仍为false。


## Hexagon v79、GPU与CPU：证据分别到哪一层

历史硬件与运行时原件识别该测试手机为SM8750、Adreno830、Hexagon v79。官方8 Elite页面描述CPU/GPU/NPU组件及相对前代提升；这些营销比值没有被换算成本文的本机tokens/s、绝对TOPS或每瓦实测。[Qualcomm 8 Elite][soc]

本项目最强的一组独立原生文件证据来自**558 Qwen已关闭任务**：后来单独读回固定7件原文件，原生JSON与先前embedded内容语义一致；stderr有v79库、cdsp域、HTP0选择，以及“offloaded 33/33 layers to GPU”日志。该运行时的这句“GPU”是通用offload标签；同一记录解析的是HTP0/Hexagon，不能把它反读成Adreno GPU测试。[证据：Q558_NATIVE_FILES](MODEL-EVIDENCE.public.json)

同一日志报告HTP0 model buffer 2501.25MiB、HTP0-HOST model 497.31MiB、KV 256MiB、RS 50.25MiB、HTP0 compute 138MiB和HOST compute 36.05MiB。这些是不同buffer的记录，**不是可直接相加的整机内存峰值**。模型完整SHA计算明确走CPU armv8-sha2；token化、控制、调度及Android工具也需要CPU。

| 观察 | 可以成立的结论 | 不能据此成立的结论 |
| --- | --- | --- |
| Qwen/LFM回执选中HTP0，未自动CPU fallback | 此请求的软件后端选择和回执符合NPU路径 | 所有算子都在Hexagon、没有CPU辅助 |
| 558独立stderr的v79、33/33层offload及buffer记录 | 比菜单配置更强的执行日志证据 | PMU测量、逐算子放置、零GPU/CPU工作 |
| Gemma LiteRT回执报告GPU，业务完成 | 固定GPU配置下的实际业务与SDK回执 | 已取得独立GPU硬件计数器或完整显存峰值 |
| Mini15/4.7原生记录出现v79、HTP会话和相关库 | 确实有该运行时的本机推理证据 | 两会话就是两个物理NPU，或全模型内存仅等于worker PSS |

558的独立文件读取资格只属于558。579、582其他样本的hardware_execution_independently_verified=false照录；不能把558的补读强度搬到后来的版本。本文没有PMU、逐算子轨迹、完整功耗、长时间热稳定性或拔USB独立运行的新增证明。

586源码仍在推理回执中写入production_agent_ready=false、phone_actions_supported_by_engine=false。这些字段描述**推理worker本身的动作权限**：模型输出只提出建议，Android调度层另行核验任务、目标、窗口、来源、期限和一次性输入。它们与已完成的独立App工具流程可以同时成立，不能为宣传“自动化”而改成true。[本版源码](source/src/org/trillionnium/hepta/local/LocalModelEngine.java) · [调度适配](source/src/org/trillionnium/hepta/local/RuntimeInferenceAdapter.java)

## VTCM、约3.5GB会话窗口和整机RAM不是同一个量

llama.cpp官方Hexagon开发文档明确区分共享DDR与VTCM，也说明单个Hexagon会话约3.5GB的32位虚拟地址映射窗口。动态映射/取消映射权重buffer，或拆成多个虚拟会话，允许较大的模型分段执行。**约3.5GB是该会话的地址窗口，不是VTCM容量，也不是手机RAM或模型磁盘上限。** 这是运行时机制说明，不代表所有旧版引擎均已实现同一种映射策略。[llama.cpp开发文档][hexagon]

| 资源 | 主要用途 | 本文的测量边界 |
| --- | --- | --- |
| UFS/模型资产 | 主体、专家、embedding及可选草稿的持久文件 | 有固定字节数和完整文件SHA；不等于常驻内存 |
| 共享DDR/RAM | CPU、GPU、NPU可访问的buffer，以及系统、目标App、页缓存等 | 历史MemTotal约14.82GiB；可用量随系统活动改变 |
| 单会话DSP虚拟地址窗口 | 当前映射进该会话的地址范围 | 约3.5GB文档口径；具体引擎/驱动还可能有其他映射约束 |
| VTCM | Hexagon片上紧耦合工作内存，供中间值和DMA分块使用 | 本文不猜测本机精确可用容量 |
| 进程RSS/PSS/VmHWM | 被采样进程的页或高水位 | 不完整覆盖驱动、加速器、其他进程及系统缓存 |

MNN官方另外区分QNN构图后端与直接Hexagon算子路线，列出8 Elite / v79；它也说明不支持的算子或缺失库可能走备用后端。MNN的支持说明不等于本项目GenieX/Mobi已执行MNN，更不能由“支持NPU”推定全算子都在NPU。[MNN官方文档][mnn]

### 已有内存数字应怎样阅读

| 原样本 | 原件实际记录 | 未取得的量 |
| --- | --- | --- |
| Qwen547 | 系统MemAvailable：9,531,502,592→5,786,927,104 B | 完整模型峰值RSS/PSS、NPU归属峰值 |
| LFM547 | 系统MemAvailable：9,438,953,472→7,917,547,520 B | worker峰值及完整NPU分配 |
| Gemma547 | worker VmHWM 991,692KiB；关闭后RSS 443,208KiB | 完整GPU/系统峰值 |
| Mini15_558 | 57次worker PSS采样，最大209,458,176 B；系统可用最低2,739,036,160 B | 完整MoE/DSP/驱动内存峰值 |
| Mini4.7_515 | 294次worker PSS，跨度154.888s，最大167,733,248 B；系统可用最低2,886,660,096 B | 按请求归属的全模型和DSP峰值 |

PSS表不能被简写成“15B仅占200MB”或“35B仅占160MB”。运行时planner对Mini15/4.7的约6.718/6.858GB估计也属于计划值。系统MemAvailable差值同时受目标App、缓存与其他进程影响，不是模型独占分配。[证据摘要：memory](MODEL-EVIDENCE.public.json)

## 更大的Qwen4与端侧MoE研究

Qwen4官方卡区分35B主模型、3B激活规模、额外20B n-gram embedding及2B MTP；模型名称里的A3B不能代表整个下载量。官方卡还记录2026-12-07更新MTP模块、主权重不变。不同量化、草稿、tokenizer及运行时必须分别固定，不能只按同名模型比较。[Qwen4官方卡][qwen4]

本项目已索引的compact-v2历史HOST包约27.547GB：主体13.408GB、外置专家13.841GB、另有草稿和manifest；主体内含约11.520GB PLE。这是**历史HOST文件/集成事实**，当前没有纳入本机Qwen4生成成功、失败、峰值内存或Android业务结果。该包草稿是DFlash2，不能换称官方2B MTP；也不因后续路径缺文件就宣称模型推理失败。

已有更大MoE研究保存在[MOBILE-MOE-RESEARCH.zh.md](MOBILE-MOE-RESEARCH.zh.md)，其中固定提交与作者测试条件应一起阅读：

- afsozer公开Hexagon v79引擎和Android App，作者报告过同SM8750的其他手机运行；属于很有价值的后续适配依据，尚不是本机Hepta结果。旧固定快照还存在会改变专家路由的可选/热策略，不能仅凭MTP被称为无损，就把整套服务所有配置称为质量等价。[作者项目][qwen4-afsozer]
- Robinheqd公开了SM8750上的cDSP与UFS专家流式路线。原研究记录的2.86GiB DMA-BUF是映射/buffer范围，不是全系统内存峰值。默认样本和MTP样本的完整耗时不同，增加草稿并不自动带来端到端收益。[作者项目][qwen4-robin]
- MrOplus与Qwen4-Android-Stream展示了CPU、Hexagon或Vulkan混合执行和专家流式方案；其设备、量化、上下文和草稿条件不同，原作者速度不填入本机表。[MrOplus][qwen4-mroplus] · [Android-Stream][qwen4-stream]

流式专家、缓存、预取和分块让“文件大于RAM”仍可能运行，但会增加闪存I/O和调度成本。压缩专家数、改变路由、KV量化和推测解码是不同取舍；评估时须分别固定。这里没有下载权重、构建或运行这些新引擎，也没有新的质量或热测试。新近GUI专项模型的公开资料另见[MOBILE-GUI-MODEL-RESEARCH.zh.md](MOBILE-GUI-MODEL-RESEARCH.zh.md)；模型卡的截图/动作能力尚不等于本机后端与工具权限已适配。

## 选择、32请求对照和模型保留

现阶段的选择可以分成三个用途：

| 用途 | 目前最有依据的选择 | 尚待补足 |
| --- | --- | --- |
| 现有多业务集成默认 | Qwen4B：单文件较小，原生提案和已核笔记/算术流程较完整 | 同版完整业务回归、32请求完整评分 |
| 短中文笔记的速度/空间候选 | LFM3：547单样本15.803s任务、42.457tok/s，约1.050GB | 同版重复比较、所需业务覆盖 |
| 本机更大MoE候选 | Mini15：6.826GB资产，558与582已有笔记成功证据 | 同版受控质量、准备/请求/全任务计时与清理 |
| 更大35B级或新引擎研究 | Mini4.7有真实原生执行；Qwen4当前仅HOST研究 | 完整业务、当前适配、资源与持续运行验证 |

586源码中的原生搜索提案入口仍将Qwen NPU / 8192 / 4单独绑定；Mini15有自己的Note绑定。入口存在和HOST合同通过，均不等于任意模型已获得Flight/Product全流程资格。商品App错误、登录页、过期截图、来源绑定和模型输出失误应按原证据区分，不能全部归为“模型不聪明”，也不能因原因在集成或外部App就把业务失败算成功。[原生搜索入口](source/src/org/trillionnium/hepta/local/GeneralAppNativeSearchProposal.java)

后续32请求比较需要完整原输出、实际模型/配置身份、既有消费者评分和失败保留。表中至少分别报告准备、首请求、后续请求、生成TTFT、decode与完整任务耗时；不同tokenizer的token/s不能替代正确率。ABBA顺序本身也不能证明温度、缓存、功耗已受控。HOST协议/恢复测试的案例数不能当作已完成的手机模型请求数。

**Mini15目前保留待比较，74项未选模型删除继续HOLD。** 历史库存、候选大小和完成删除是不同事实；本页不授权删除，不把待删字节算成已释放空间，也不把已完成的HOST副本清理写成手机清理。以后改变默认或退休权重，仍以实际业务结果、当时完整文件身份和无占用证明为准。

本公开摘要不包含设备序列号、boot身份、绝对主机/手机路径、私人AX或提示原文，也不发布benchmark题目与gold。原始证据继续私有保留；公开只提供模型身份、匿名统计、验证范围和来源。

## 来源

[qwen35]: https://huggingface.co/Qwen/Qwen3.5-4B
[mini15]: https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B
[mini47]: https://huggingface.co/openbmb/MiniCPM-V-4.7-35B-A3B
[gemma]: https://huggingface.co/google/gemma-4-E2B-it
[lfm]: https://www.liquid.ai/blog/lfm3
[lfm-qcom]: https://aihub.qualcomm.com/mobile/models/lfm3_1_7b
[soc]: https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform
[hexagon]: https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md
[mnn]: https://github.com/alibaba/MNN/blob/master/docs/inference/npu.md
[qwen4]: https://huggingface.co/Qwen/Qwen4-35B-A3B
[qwen4-afsozer]: https://github.com/afsozer/hexagon-qwen4
[qwen4-robin]: https://github.com/Robinheqd/qwen4-hvx-cdsp-engine
[qwen4-mroplus]: https://github.com/MrOplus/hexqwen
[qwen4-stream]: https://github.com/Jimesarrice/Qwen4-Android-Stream

本次重新打开的主要官方/作者页面、日期和逐条可支持的结论见[sources.json](sources.json)。以上官方页面用于架构和能力说明；固定作者快照及其测试条件见独立MoE研究。模型文件SHA、逐版本统计与证据边界见[MODEL-EVIDENCE.public.json](MODEL-EVIDENCE.public.json)。权重和第三方运行时按各自许可证及原项目取得。
