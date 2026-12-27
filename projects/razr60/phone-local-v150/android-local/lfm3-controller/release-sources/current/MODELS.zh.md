# 手机本地模型选择 — 1006 候选

**推荐基线为 LFM3-1.7B QAD / NPU / 8192 / 4。** 依据是已有本机工具闭环和较小资产；并非宣称所有中文 GUI 或排行榜最优。沿用的默认只在没有保存配置时生效，升级保留旧值。1006 尚未签装，当前保存模型及业务状态见 [STATUS.json](STATUS.json)。

## 证据如何用于选择

| 路线 | 历史本机证据 | 本版边界 |
| --- | --- | --- |
| LFM3-1.7B QAD | 997 NotallyX：真实模型、5工具、保存/离开/重开逐字核验；同版携程、京东失败。权重记录1,049,615,680B，约0.98GiB | 日常基线；1006 各 App 仍需真实验收 |
| MiniCPM5-15B-A2.5B | 29资产6,825,993,673B，约6.36GiB；994笔记有工具成功，generic计算器有失败 | 较大MoE选项；137×24必须实际Mini5 generic验收 |
| Qwen3.5 4B / NPU | CPU/HTP对照原六门未全过 | 保留诊断，不因输出JSON就承认数值正确 |
| Qwen3.5 / GPU | 993 OpenCL/Adreno830、33层offload；总约82.95秒，含较长初始化，2个输出token | 短文本后端证据，不是持续速度或工具质量 |
| LFM2.5与更大MoE | 有公开资料和归档资产 | 研究路线，不继承当前业务通过 |

历史原件和条件见 [997研究稿](MODEL-DECISION-MEASUREMENT997-R1.zh.md)。1001 LFM3 typed计算器原结果的事后HOST证明，不是新的Phone执行，也不是Mini5 generic通过。不同版本、任务、tokenizer和冷热状态不能合并成成功率或速度排名。

## Snapdragon 8 Elite 与混合执行

高通资料列出Hexagon的标量、向量、张量及INT4/INT8/INT16/FP16能力；“45%提升”是代际比较，不是45TOPS，更不是本项目实测吞吐。[高通产品资料](https://docs.qualcomm.com/doc/87-A0668-1/87-A0668-1_REV_A_Snapdragon_8_Elite__SM8750-3-AB__Product_Brief.pdf)

设备记录为SM8750、Hexagon v79、Adreno830，Android可见RAM约14.82GiB。NPU选项、HTP设备枚举或HVX/HMX几何不能单独证明全图都在NPU。已有Mini5路线为CPU+HTP0/HTP1和专家缓存；两个后端标识不等于两颗NPU，`n_gpu_layers`字段也不等于Adreno层数。

prefill较易形成大矩阵；decode可能受权重、专家IO、KV/循环状态、启动和同步影响。AX采集、应用响应和工具验证另占时间。没有逐算子dispatch、完整内存和持续温度数据时，不补造NPU覆盖率、峰值或热态速度。

LFM3官方卡给出1.73B、24层混合结构，并定位本地agent与工具调用；卡上的最大上下文与本机8192配置不同。[LiquidAI/LFM3-1.7B](https://huggingface.co/LiquidAI/LFM3-1.7B)

## MoE内存边界

MiniCPM5官方卡为15B总参数、2.5B活动参数。活动参数减少当轮计算，不代表只需保存2.5B权重。权重、专家cache、KV/循环状态、工作区、设备缓冲区、Android和目标App都占空间。[MiniCPM5模型卡](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

LFM2.5-8B-A1B官方卡明确是8.3B总参数、1.5B活动参数，不能按名称A1B推精确1.0B。[LFM2.5模型卡](https://huggingface.co/LiquidAI/LFM2.5-8B-A1B)

归档较大资产集合约16.55GiB或25.66GiB，已超过14.82GiB可见RAM；能放闪存不代表能全驻留或稳定交互。按需装专家可能降低驻留需求，也引入miss、预取、IO、同步和温度成本。`mmap`不是全驻留证明；一个进程的PSS也不是全模型或DSP峰值。

历史Mini5笔记40输出token的decode段约15.14token/s，只描述该段。原58次采样子进程PSS最大277,026,816B、MemAvailable最低2,857,353,216B，可能漏短时峰值，不能当完整内存账。更大MoE应先证明业务质量收益，再比较相同任务的冷暖首token、生成、端到端延迟、cache/IO和热控。

## 本地推理与验收

Manifest没有INTERNET权限，模型推理由本机worker执行；航班和商品由目标App使用自身网络。权重、tokenizer、运行库和权限须已准备。断USB、关调试、重启自举和被杀恢复未因这一架构自动完成验收。

沿用研究截止2026-12-22的44项目录/42项纳入；本轮只对上述既有一手入口作小量核查，未重读42项全文。1006限定JD HOST专项不等于历史18矩阵或手机模型业务通过。实际状态与未覆盖项见 [验证说明](VALIDATION.md)。
