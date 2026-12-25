# 手机内执行链与能力边界

本说明对应623完整源码与实际发布。623继承完整621、74个native成员和此前VLM目录身份修复，增加Sico提示四字段投影与携程准备阶段的窄范围权限双读处理。构建、HOST资格、正常安装和手机业务分别记录；已核普通Main虚拟屏LFM3计算器通过，另一次BackgroundControl携程未完成。[版本结果](PHONE-RESULTS.md)

## 正常手机任务如何完成

MainActivity 的可见入口把用户原指令、明确目标或本地目录选择交给 App 内任务层。GeneralAppSession 持有本次 owner、目标安装身份、窗口与 task scope；观察器读取完整当前 AX，RuntimeInferenceAdapter 经 LocalModelEngine 启动受控本地模型进程。模型返回提案，App 的解析、授权与时效门逐项核验后才调用本地工具。结果再被独立读取，最后分别确认模型退出、目标清理和任务收尾。

HOST 控制器在受控验收中负责启动测试外层、操作真实可见入口和收集独立原件。业务中的模型请求、提案判断、工具执行、回执及清理由手机 App 自己运行；普通 MainActivity 开始任务不需要 HOST 为每一步送入动作。物理拔 USB、杀进程后续跑和重启续跑仍未做通过验收，不能由源码自主链直接推成这些体验已通过。

## 原生 receipt 中的 false 字段

production_agent_ready=false、phone_actions_supported_by_engine=false 和 native production_receipt=false 描述原生模型执行层的能力与证据种类。该层负责生成，不直接持有手机工具权限，也不自行出具完整手机业务证明。

App owner/agent 层另行绑定原指令、当前目标、模型收据、子动作、独立读回与清理。因此不能只据原生字段否定整个产品操作能力，也不能只据一次模型 request_completed 宣称业务成功。实际 579 命名笔记由 29 份独立原件同时证明 goal、runtime、target、tool workflow 与 cleanup，完整 consumer 原件散列为 d807465482cf0d0ca034db8f374e1e06c71747353f1a4d5849bdd76349582b58。

## 能力不是安装包目录的简单映射

| 路径 | 代码执行范围 | 完成证据 |
| --- | --- | --- |
| 通用 observe→model→tool | 当前目标可访问节点上的已准入 click、type、wait、导航等动作；仍受指令、权限、提案 grammar、完整观察、时效与归属检查 | 当前任务链及独立结果；能选择 App 不够 |
| typed 笔记 / 计算器 / 航班 / 商品 | 各自具备专用字段、动作计划、once 约束与业务读回 | 专用完成条件；模型自述不够 |
| SingleAX | 读取一个已显示、被绑定的可见字段；没有一般业务写权限 | 模型实际选择与独立复读；不代表整页或任意业务 |
| Contacts 模型域 | 所选 Contacts 与实际 Dialer 窗口的双 UID 身份、完整 AX、一次选择与独立复读、两条清理链 | 专用合同和当前真实原件；旧无模型首页不够 |
| Explicit 后台首页 | 仅受控打开和读取首页，无模型业务循环 | 只记录无模型页面观察 |

GeneralAppSession、GeneralAppTarget、GeneralAppNoteFields、ProductSearchWorkflow、CtripFlightFields、GeneralAppPageReadResult、ContactsModelReadSession 等源文件分别实现这些门。登录页、欢迎页、Canvas、密码节点、安全窗口、缺失 AX、首次设置或无法确定窗口归属，可能阻挡具体路径；一次未测或一次页面阻挡不等于该 App 永久不支持。

业务包和辅助包目录只是候选范围。目录候选、现场可启动、模型只读通过与完整业务通过是不同结论。详细逐包证据见 APP-COVERAGE，避免枚举数量替代验收数量。

## 普通Main与携程权限角色

623普通Main虚拟屏计算器已通过，但原生携程识别出的航班目标先进入权限owner locator。这个虚拟屏分支仍要求BackgroundControlActivity；后续ReadChanged修复不扩展MainActivity角色。物理Main分支不能代替自有Main虚拟屏支持的证明。当前原生携程验收使用正式BackgroundControl入口。

## 用户主屏与后台归属

生产物理门核验设备显示身份、目标与原 owner 的关系，并排除已解析的、非目标非自有个人资料物理任务；没有把全部人类主屏最近任务冻结。HOST fresh_observation.require_main_unchanged 比较 display_id、unique_id、type 并防止逃逸，whole_physical_ui_frozen=false。

并发系统 dump 无法一致关联时会拒绝当前动作，可做新的只读 inspection，不能把旧 baseline 重置成成功。短暂电源操作窗口的 physical_power 比较不是整个业务锁主屏。现有业务记录为 0 主屏/外屏输入，但用户活跃并发操作体验和 FPS 未实测。

## 数据与维护

文本Qwen与LFM3任务使用文本/AX合同，Sico与LFM3-VL使用各自视觉配置和双文件门。菜单、文件、设置和原生生成成立不等于某模型的完整手机业务通过。原生维护助手被动打包，不自动授予退休、删除或清理authority。

业务成功、正常停止、当前资源 absence、失败后恢复和管理员维护是不同结果。不能删 marker、新造 noWorker、重用已过期 grant 或修改旧终态来制造成功。公开仓库不含 Phone 私有原文、凭据或模型权重。

## 独立模型比较与 pending 生命周期

LocalToolBenchmarkSession 只在当前 App 拥有的 BackgroundControlActivity 接收可见按钮事件，绑定不可变 corpus、owner、配置、运行 generation 与逐请求原件。schema-only grammar 只限制输出结构，不预填答案，不产生目标 App 输入。普通 Main 自然指令、GeneralAppSession、typed 工具与 Contacts 的权限边界保留。

停止、超时、begin 失败及进程死亡均保留原阶段。新的恢复 Client/Main/Contract 通过原 worker 身份、原生收据和独立 fresh absence 核验当前退出；恢复成功不补造历史 exit0 或语义正确。第 9 个 live pending marker 阻断未闭合实验与新业务并发，原 8 项历史安装归档的事实不变。详细计量、公开合成 corpus 与私有语料边界见 [BENCHMARK584.md](BENCHMARK584.md)。
