> 586 源码候选状态：下文保持原逐版本模型研究与实测事实，不能把历史“当前”理解为本次手机身份。586 完整 HOST 资格和原证书签名已通过，安装、32 请求 ABBA 和 Phone 验收仍 pending；当前配置应在实际原生页面核对。公开构建只使用授权 synthetic corpus，不公布私有 benchmark 输入或 gold，也不据历史平均值宣称本版资源影响或全任务可用。

# Hepta 579 本地模型配置

## 默认方案

当前选定方案为 **Qwen3.5-4B Q4_0，Hexagon NPU，8192上下文，4个手机CPU侧线程**。579正常升级已核实保留这一配置及完整选中模型。threads=4指手机本地worker的CPU侧线程配置；CPU仍负责调度、token化等工作。每次新任务仍需复核实际保存值与完整模型身份。[安装事实](INSTALLATION579-FACTS.json)和[当前状态](STATUS.json)分别记录安装与业务；历史版本的结果不转记为579业务成功。

| 字段 | 配置 |
| --- | --- |
| Profile | `qwen3.5-4b-q4_0` |
| 模型文件 | `Qwen3.5-4B-Q4_0.gguf` |
| 完整大小 | 2,583,221,408字节，约2.406 GiB |
| SHA-256 | `298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb` |
| Compute / context / threads | `npu / 8192 / 4` |
| 模型推理位置 | 手机本地worker |
| 应用外部推理权限 | Hepta APK没有INTERNET权限 |

选择依据是现有中文任务、工具协议及可达的笔记、算术、商品和航班链的综合覆盖。小模型某次Note解码更快、厂商通用排行榜更高，均不能直接决定本项目完整App任务的优胜者。[Qwen官方模型卡](https://huggingface.co/Qwen/Qwen3.5-4B)

## 本机可比较的事实

当前 579 的一项 Notally 完整任务与计算器 123+456 任务均已通过，原件见 [NOTE579-QWEN-FACTS.json](NOTE579-QWEN-FACTS.json) 和 [CALCULATOR579-QWEN-FACTS.json](CALCULATOR579-QWEN-FACTS.json)。本机已验证默认配置为 Qwen3.5-4B Q4_0 / HTP0 NPU / 8192；它是按本项目已核证据作出的选择，并未完成所有候选在所有 App 上的统一对比。

| 当前 579 Notally 单样本 | 原值及含义 |
| --- | --- |
| 资源建立至独立最终 AX | 29.711 秒 |
| App 模型请求 / native 请求 | 18.764 / 15.281923 秒 |
| 模型完整 hash / create / generate | 3.660767 / 9.029075 / 2.010905 秒 |
| 生成阶段首 token | 504.358 毫秒，不包含 hash 和 create |
| 输入 / 输出 token | 188 / 26 |
| SDK 报告 decode | 16.3543407 token/s |
| 模型决策 / 接受工具子动作 | 1 / 5 |
| 业务 / 模型与 App 退出 | 保存、离开、唯一重开及精确读回通过；worker exit 0，资源退出核实 |

计算器的当前版单样本如下；两个不同任务不构成受控冷/热请求对照。

| 当前 579 Calculator 单样本 | 原值及含义 |
| --- | --- |
| 资源建立至独立最终 AX | 27.661 秒 |
| App 模型请求 / native 请求 | 15.948 / 15.918957 秒 |
| 模型完整 hash / create / generate | 3.619504 / 6.976643 / 4.728919 秒 |
| 生成阶段首 token | 1,109.057 毫秒，不包含 hash 和 create |
| 输入 / 输出 token | 955 / 53 |
| SDK 报告 decode | 14.6352845665 token/s |
| 业务模型决策 / 接受工具子动作 | 1 / 9 |
| 业务 / 退出 | 当前 AX 表达式 123+456、结果 579；worker exit 0、App 清理与外层释放通过 |

以下继续保留独立的历史 558 样本。

历史558的Qwen Note由一次本地typed决策和5个接受的子动作完成保存、离开、唯一重开及精确标题/正文AX核对；外层和模型资源均已释放。原字段见 [NOTE558-QWEN-FACTS.json](NOTE558-QWEN-FACTS.json)。

| 历史558单样本 | 原值及含义 |
| --- | --- |
| 业务资源建立至独立最终AX | 27.946秒 |
| App模型请求 | 17.412秒 |
| Native请求 | 14.262秒 |
| 模型完整hash / create / generate | 3.261 / 7.431 / 2.989秒 |
| 生成阶段首token | 576.948毫秒；不包含hash和模型create |
| 输入 / 输出token | 214 / 41 |
| SDK报告decode | 16.406760 token/s |
| 后端 | 原收据报告HTP0，无自动CPU fallback |
| 物理显示输入 / 外部模型 | 0 / 无 |

这些计时不是纯手机自然入口、拔USB、热请求或受控冷缓存测试。历史558后续原件补读按原版本单独记录；当前579尚未完成独立native结果文件读取，也未采集PMU/逐算子硬件验证。CPU仍承担hash、token化、调度和Android操作；NPU运行不表示CPU零工作。两次MemAvailable差也不是模型RSS、PSS或峰值。

历史558算术目标731×29得到当前AX中的21,199并通过独立核验；Product接受3个typed输入后用尽当时的12次总观察，Flight在日历重观察门停止。579保留570的Product观察预算和日历分阶段读取修复，当前 579 的 Note 和算术已通过；Product 及 Flight 的完整业务验收仍分别推进。[历史四任务事实](PHONE558-BUSINESS-FACTS.json)

## 已集成候选及选择取舍

下表列出已集成候选及研究方案。当前完整库存核实 75 件模型文件共 30,709,694,737 字节，SHA 全部匹配；Qwen 保留一件，其余 74 件为待删除候选。仍需完整无占用证明，尚未执行手机模型删除。

| 候选 | 历史本地资产 | 对当前目标的含义 |
| --- | --- | --- |
| Qwen3.5-4B Q4_0 | 2.583 GB，GenieX NPU路径 | 默认；具有本项目较完整的typed工具链和历史完整任务证据 |
| LFM3 1.7B Q4_0 | 1.050 GB，GenieX NPU路径 | 小型候选；历史Note成功且较快，但不能由一项Note推定同等航班参数链覆盖 |
| Gemma4 E2B LiteRT GPU | 2.482 GB，LiteRT-LM GPU路径 | 历史Note成功；GPU与主屏图形共享资源，需实际并行体验评估 |
| MiniCPM5 15B-A2.5B compact Q3K | 29件、6,825,993,673字节 | 真正更大MoE：主体加27个专家文件及manifest；磁盘总量不能按2.5B激活量估算 |
| Qwen4-35B-A3B | 未在本机导入或验收 | 最新35B级候选；同8 Elite已有专家流式执行研究，当前不能替代本机业务合格默认 |

Mini15的不同版本任务曾出现不同结果，旧549和554失败不能作为“模型始终无法运行”的结论；也不能仅凭资产导入、HOST协议测试或后来单项成功声称全业务优胜。官方模型卡给出15B总量、2.5B激活量及端侧工具用途；其iPhone结果不能换算为这台razr速度。[MiniCPM5官方卡](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

LFM3及其Qualcomm提供路径应按真实机型和SDK支持复核，厂商演示设备的性能不填入本机表。[Liquid LFM3](https://www.liquid.ai/blog/lfm3) · [Qualcomm LFM3条目](https://aihub.qualcomm.com/mobile/models/lfm3_1_7b)

## Hexagon与内存

本机原硬件识别为SM8750、Adreno830、Hexagon v79，Linux报告MemTotal为15,913,943,040字节，约14.82 GiB；它是总量，不能全部分配给模型。系统、主屏图形、目标App、模型权重、KV/状态、worker和DMA都共享内存。

Qualcomm的8 Elite公开页给出相对前代的AI性能及每瓦性能提升；未据此推导一个没有明确官方口径的绝对TOPS数。v79通过向量、矩阵及共享内存调度工作，实际速度取决于模型算子、量化、内存访问和调度。[Qualcomm 8 Elite](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

llama.cpp的Snapdragon文档说明会话映射窗口、VTCM与动态映射；约3.5GB地址窗口是特定DSP会话映射限制，不能理解为整机RAM或模型磁盘上限。MNN另提供直接Hexagon与QNN路径，并明确不支持算子和缺失stub可能fallback；是否调用NPU要从真实执行记录判断。[llama.cpp Snapdragon](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md) · [MNN NPU](https://github.com/alibaba/MNN/blob/master/docs/inference/npu.md)

更大MoE的流式专家、量化、预取及MTP取舍见 [MOBILE-MOE-RESEARCH.zh.md](MOBILE-MOE-RESEARCH.zh.md)。本次不会把另一个设备或研究仓库的tokens/s写成本机数据。

## 新近 GUI 专项模型

Sico-GUI-4B、GUI-Owl-1.5-4B-Instruct 与 MobiZen-GUI-4B 的官方材料已补充核对。它们面向截图与手机动作的训练值得评估，手机量化 NPU 适配及本机业务结果仍需独立取得。详细比较、视觉接入要求和 Qwen4 完整参数口径见 [MOBILE-GUI-MODEL-RESEARCH.zh.md](MOBILE-GUI-MODEL-RESEARCH.zh.md)。

## 最终保留规则

最终候选清理只依据同一实际安装的成功库存、选定profile、文件完整SHA/stat及无活动FD/maps证据。当前方案保留一份完整Qwen模型。已核未选中候选为 74 件、28,126,473,329 字节；原占用检查有不完整 FD stat 读取，后续须取得完整证据。旧模型的存在、候选大小与真正完成删除分别记录；删除结果以前不把任何候选字节算作已回收空间。[清理事实](CLEANUP579-PROGRESS-FACTS.json)源码中的候选后端不等于用户必须保留它们的权重。

HOST 上唯一仍存的旧 Gemma4 E2B 实验权重已按完整身份删除一件，逻辑大小为 2,481,831,936 字节。删除前两轮完整进程引用检查均无命中或未知项；当前控制器及 581 构建依赖检查无引用。源码、模型清单与手机上的选定 Qwen 保留。本项与手机待删除的 74 件候选分别记录；这里的逻辑字节数不是文件系统净空闲增量。
