# 手机 GUI 模型选型补充

检索基准日期为用户时区的 2026-12-22。本页把公开模型能力、手机后端适配和本机业务结果分别记录，用于选择最终默认方案。

## 当前配置与选择依据

最终保留方案为Qwen3.5-4B Q4_0 / Hexagon NPU / 8192上下文 / 4个CPU侧线程。597源码、签名与公开重建已完成，手机最后核实安装596。Notes593与Calculator592已有真实业务读回和App/native/generation三份关闭原件，均保留原执行版本；597的文件搜索修复仍待实机验收。[Notes593](evidence/Notes593-verified-close.md) · [Calculator592](evidence/Calculator592-verified-close.md) · [当前状态](STATUS.json)

589四批32请求中，Qwen严格gold为12/16、Mini15为14/16；Qwen首请求／同实例第二请求回调中位数为13.1025／2.810秒，Mini15为19.4915／3.745秒。选择Qwen依据是这组延迟、较小资产和已有工具集成，承认Mini15严格得分更高。它不是全部模型、App或热状态的通用排名。[完整口径](MODELS.zh.md)

## 新近 GUI 专项候选

| 候选 | 作者材料可支持的事实 | 对 Hepta 的接入含义 |
| --- | --- | --- |
| Sico-GUI-4B | 微软于 2026-12-04 发布，基于 Qwen3.5-4B；输入为截图、任务及历史摘要，输出结构化 Android 动作。作者在 AndroidWorld 的三轮均值为 54.3%，同表基础模型为 37.4%。 | 基础架构接近当前默认，值得优先评估视觉工具适配；模型卡的 bf16/vLLM 结果尚未证明本机量化 NPU 质量和速度。 |
| GUI-Owl-1.5-4B-Instruct | 基于 Qwen3-VL，提供 GUI 与工具调用能力；作者表列 AndroidWorld 69.8%。部署说明验证的是服务器 GPU。 | 是另一项专项候选；不同论文的任务协议与执行器不同，69.8 与 Sico 的 54.3 不直接排列为本机优胜。 |
| MobiZen-GUI-4B | 基于 Qwen3-VL，面向中文手机交互；模型卡列出电商、交通等训练领域，部署示例为桌面或笔记本推理。 | 中文 App 适配方向符合目标；需要额外核实手机视觉编码、量化、取消和工具闭环。 |
| Qwen3.5-4B Q4_0 | 当前 Hepta 已有同版手机备忘录和计算器结果。 | 继续作为已验证默认；完整商品、航班和其余 App 验收分别推进。 |

以上公开结果来自各自第一方模型卡：[Sico-GUI-4B](https://huggingface.co/microsoft/Sico-GUI-4B)、[GUI-Owl-1.5-4B-Instruct](https://huggingface.co/mPLUG/GUI-Owl-1.5-4B-Instruct)、[MobiZen-GUI-4B](https://huggingface.co/alibabagroup/MobiZen-GUI-4B)、[Qwen3.5-4B](https://huggingface.co/Qwen/Qwen3.5-4B)。Sico 自身声明评估范围为 AndroidWorld，其分数不覆盖这台 razr 的真实应用。

## 视觉模型接入需要完成的具体工作

当前 Qwen 路径向模型提供文字与结构化界面信息，日历等流程另有本地 OCR。GUI 专项模型的训练输入通常包括截图；仅替换语言权重、继续传入原 AX 提示，不能假设会保留其公开截图基准表现。

接入时需要把虚拟屏截图、图像预处理、视觉编码器、投影和语言模型作为同一请求核验，分别记录 GPU/NPU/CPU 实际执行路径及内存。输出坐标须绑定产生该截图的显示、用户、窗口和当前帧，随后通过现有工具执行器检查。模型给出的动作不改变任务的目标、权限或退出条件。

备忘录、计算器、商品、航班与一般 App 应使用同一组明确目标做比较，记录参数正确性、最终页面结果、真实执行时延、取消行为、资源退出、主屏输入及并行体验。优先比较任务完成率和整轮延迟；较高的单项解码速度不能抵消错误操作或反复重试。

## 更大 MoE 的容量口径

Qwen 官方当前卡把 Qwen4-35B-A3B 列为 35B 主体、3B 激活，另有 20B n-gram 表与 2B MTP。名称中的 A3B 不等于完整文件只存 3B 参数。官方还记录 2026-12-07 更新了 MTP 模块，主体权重保持不变。[Qwen4 官方模型卡](https://huggingface.co/Qwen/Qwen4-35B-A3B)

SM8750 上已有作者公开的专家流式读取与 Hexagon 执行结果，因此更大 MoE 具备研究可行性。落实到本机时，须分别预算全部权重文件、驻留专家缓存、DMA 映射、状态缓存、系统页缓存和目标 App。v79 的单会话映射窗口不等于整机 RAM 上限；闪存流式方案也会增加 I/O 与能耗。不同实现对专家数、缓存偏置和热策略的处理可能改变数值计算，必须与质量一起评估。[Hexagon 后端说明](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/snapdragon/developer.md)

固定作者源码、同芯片样本、不同设备结果及 MTP 取舍已集中在 [MOBILE-MOE-RESEARCH.zh.md](MOBILE-MOE-RESEARCH.zh.md)。当前选型先以稳定完成本机工具任务为目标，更大模型按独立适配器和完整任务验收进入比较。
