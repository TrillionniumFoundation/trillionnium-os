# razr 本地模型与后台 App：架构决策

## 目标与证据

模型计算、工具选择、执行及结果核验应在手机完成。AI MAX 用于构建、安装和收集证据；需要联网的目标 App 仍使用自己的网络。验收同时要求工具参数正确、目标 App 实际完成、虚拟屏归属正确、主屏无自动输入和资源正常收尾。合法 JSON 不等于业务成功，具体版本和动态结果以发行记录为准。

## Hexagon 与内存

本机识别为 SM8750 / Hexagon v79 / Adreno 830，Android 16 / SDK 36；内核总 RAM 15,913,943,040 字节，约 14.82 GiB。模型、目标 App、KV 和系统共享内存。Qualcomm 宣传的 NPU 性能提升 45% 是代际比例，不是 45 TOPS，也不能推导本机 token/s。[Qualcomm](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)

已查阅的测量论文在另一台 v79 设备上记录 HVX/HMX/VTCM 和带宽行为，不能替代这台 razr 的独立硬件计数。本轮没有 razr 的独立 NPU PMU 证据。[测量论文](https://borowiecki.dev/pdf/2610.40039)

当前 Qwen 基线为 NPU / HTP0 / 8192 上下文 / 4 主机线程，回读 MM_SELECT=2、FA_SELECT=2、MM_FWHT=0。四线程不是四颗 NPU；Q4 存储不意味着所有算子采用原生 W4A8。GenieX 将 GGUF 的 HTP/OpenCL/CPU 路径与 QAIRT 预编译 bundle 分开；hybrid 需显式声明，不能悄悄计为 NPU-only。[官方后端说明](https://github.com/qualcomm/GenieX/blob/main/docs/en/get-started/platforms.mdx)

Qualcomm 2026 年的新架构文章还介绍 Element Accelerator、更大的共享内存和 INT4 prefill 提升；文章明确讨论下一代平台。这些新特性与比例不能套到本机第一代 8 Elite/v79。[Qualcomm 下一代架构说明](https://www.qualcomm.com/news/onq/2026/09/hexagon-npu-agentic-ai-architecture)

## 候选与选择

| 候选 | 本轮决策 |
| --- | --- |
| Qwen3.5-4B Q4_0 | 已有真实后台备忘录、计算器完成记录，作为运行基线；同题冷暖对比结束后再定最终默认 |
| MiniCPM5-15B-A2.5B | 实际端侧适配器和约 6.36 GiB 模型文件已具备；比较工具正确率和完整请求延迟，并核对普通任务的实际集成范围 |
| Sico-GUI-2B | 源码已有语言 HTP + 图像 OpenCL 与所属虚拟屏截图路径；必须补实际权重及截图动作闭环 |
| GUI-Owl 小模型 | 官方 GUI 结果用于筛选；有限 AX 路径不能当作任意像素操控已经通过 |
| UI-Venus 9B / 30B-A3B | 原模型结构、权重许可、手机算子与 RAM 仍需核验；服务器结果不能算本机部署 |
| 既有 LFM3、Gemma 小模型 | 历史低延迟/GPU 结果保留，但不混入当前同条件对比 |

MiniCPM5 官方规格为 15B 总参数、2.5B 激活参数，160 个路由专家中选 16 个并带共享专家；工具支持与服务器示例不代表手机使用 vLLM/SGLang。[MiniCPM5](https://huggingface.co/openbmb/MiniCPM5-15B-A2.5B)

生产功能覆盖也是默认模型的选择条件。当前实际源码中，MiniCPM5 使用绑定真实观察的独立适配器；它可接受手选应用，或从指令开头明确的唯一应用名解析目标。没有明确目标时，目录模型路由会在打开应用前拒绝。Qwen 的文本适配器已经接通“根据需求自动选择应用”，并有对应的原生搜索、计算器专用路径。MiniCPM5 的参数基准成绩即使更高，也不能据此宣称拥有相同的自动路由和业务覆盖；这属于当前实现范围，不是模型本身能力上限。

Sico-GUI-2B 官方提供 Qwen3.5-2B 基础、MIT 许可和 0–1000 坐标约定；其服务器 AndroidWorld 成绩不能当作本机量化成绩。[Sico](https://huggingface.co/microsoft/Sico-GUI-2B) · [GUI-Owl](https://github.com/X-PLUG/MobileAgent/blob/main/Mobile-Agent-v3.5/README.md) · [UI-Venus](https://huggingface.co/inclusionAI/UI-Venus-2-9B)

本轮已查 GenieX v0.14.0 的 DFlash、VLM 顺序、较大模型嵌入与 HTP 内存修复。多 HTP session 不等于四颗物理 NPU。同题测试途中保持后端版本不变，后续升级须验证受影响路径。[GenieX v0.14.0](https://github.com/qualcomm/GenieX/releases/tag/v0.14.0)

MobiInfer 主线公开专家卸载、预取、投机解码与内存压力调节；其表格区分 v79、v81、v85。Gen 5/6 上的 76.7 或 100+ token/s 不属于这台第一代 8 Elite。[MobiInfer](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/main/README_EN.md)

## 更大 MoE

每个 token 激活约 3B 不意味着 35B 模型只需保存 3B 权重。闪存容量按总权重、量化、视觉投影等计算；运行内存还包括共享层、专家缓存、KV、工作区、目标 App 和系统余量：

    共享层 + 专家缓存 + KV + 工作区 + 目标 App + 系统余量 <= 当前可用 RAM

完整权重可留在闪存，按需流入 HTP。HTP 单次映射限制、总 RAM、闪存容量是不同约束；增加分片不能消除带宽瓶颈。预取可隐藏部分 I/O，剩余延迟仍受缓存未命中、计算、同步、KV 和调度制约。投机解码还取决于草稿接受率并增加缓存与权重。

本机历史上 MiniCPM-V 4.7 35B-A3B 确实生成过文本，但准备及首 token 较慢，对应业务保存重开未通过完整核验。它证明大 MoE 能跑，不能证明适合日常默认。Qwen4 35B 的 HOST 分片准备也不等于本机生成。日常控制优先比较点击到有效工具和整项任务耗时，而非总参数量。

更大容量还有新的公开路线。BigMoeOnEdge 通过 llama.cpp 的实际专家路由回调，用有界缓存从闪存读取选中专家，项目 README 报告在一台 12 GB Android 手机上运行 125B（80 GB 文件，2–4 token/s）与 284B（91 GB 文件，约 1 token/s）。这些是项目作者公布的结果，尚未在本机复现。其详细 NPU prefill 测量使用的是 v81，并把 decode 留在 CPU；不能将该结果称为 razr/v79 全程 NPU 性能。它说明更大的本地 MoE 路线值得研究，但当前延迟、储存成本和未完成的 Hepta 工具接入不适合作为日常手机操作的默认方案，本轮未下载这两份巨型权重。[项目与测量](https://github.com/Helldez/BigMoeOnEdge) · [实际接入机制](https://github.com/Helldez/BigMoeOnEdge/blob/main/docs/seam.md) · [NPU prefill 条件](https://github.com/Helldez/BigMoeOnEdge/blob/main/docs/npu-prefill.md)

流式调度应保留原 router 选择：预取未命中的必要专家仍需加载并计算。限制可选专家、跳过专家或将其替换为缓存中的专家属于改变模型行为，不能只报提速而视为原模型同质量。OpenBMB 的 LES 文档明确区分了这两种做法。[LES 技术说明](https://github.com/OpenBMB/MiniCPM-o/blob/main/docs/minicpm_v4dot7_en.md)

## 虚拟屏、主屏任务与登录

仅指定 launchDisplayId 无法保证独立实例。Android 的已有 task、singleTask 启动方式、用户和显示策略仍可能匹配主屏任务。[AOSP 启动策略](https://source.android.com/docs/core/display/multi_display/activity-launch)

当前方案结合独立工作资料、明确 display/user/task 归属、独立焦点、禁止窃取主焦点、独立 display group 与隐藏输入法。每次观察和动作均绑定实际虚拟屏。截图动作还绑定原始图片和窗口，并在执行前再次核验。

工作资料与个人资料的数据和登录态独立。后台携程不会继承主屏账号；实际查询进入登录页应记录登录阻塞，不能写成主屏抢占，也不复制个人凭据。后台备忘录也应说明保存在工作资料实例。

主屏输入为零及任务正确释放是直接证据，不是帧率、温度、耗电和内存竞争为零的证明。安全凭据锁屏、熄屏、USB 断开各需真实测试，不能仅据源码推断全部支持。当前特权 broker 是已配置设备的本地执行能力，不能宣传为任意 Android 手机免配置可用。

## 普通入口、停止与视觉

用户使用 Hepta 指令输入和“开始任务”；HOST 验收外壳不是每次推理的依赖。Qwen 与 MiniCPM5 在 Hepta 自身 APK/UID 内运行，权重在手机私有目录，不把所有权重直接装进 APK。

普通 MainActivity 与后台控制入口共用开始按钮和 GeneralAppSession。源码中，普通入口不要求 HOST 控制身份，界面 onStop 只移除界面监听，不取消已捕获的通用任务；前台服务通知也不含拉起主屏 Activity 的 content/full-screen Intent。这些是源码核对结论，桌面入口、离开界面与断开 USB 的现场验收仍须分别记录。

停止必须确认实际原生进程退出。Android 上 destroyForcibly 返回不等于 SIGKILL 生效、进程退出或 SDK 收尾。实现绑定真实请求/任务与原 Process，并实际等待；未能确认时保留未知。正常业务、取消分支和进程资源分别验收。

购物先完成只读搜索与核对。真实下单需要具体商品、规格、数量、价格上限和明确一次确认，再核验真实新订单及状态；不用任意商品或付款补足测试数量。

拿到截图、模型给出坐标、动作落到当前窗口、目标真实改变是四个不同环节。AX 不足时不制造节点，不对过期截图执行动作。专门视觉模型需要独立闭环测试。

## 测试与最终保留

同题冷暖测试固定题目、参数、上下文、输出上限和运行版本，逐条保留原始失败。冷会话不是清空 OS 页缓存。完整 App 延迟、SDK TTFT、prefill、decode 分列；system MemAvailable 不是模型 PSS。

应用矩阵区分通过、失败、需登录、未执行和无已知安全入口。打开 App 或读到一个字段不能算全部业务通过。61 个包的清单不是 61 个通过结果。

最终保留正式源码、可重建依赖、正式 APK、选中模型的一份权重及最小必要验证记录。旧缓存、旧 APK 和重复模型在依赖与活跃文件检查后删除；失败记录可并入最终验证包，不能删除失败再称全过。工作资料 owner、有效工具服务和用户数据不按实验垃圾处理。
