# Hepta 586：手机本地模型与后台应用操作

本目录是 **586 revision 1 的公开源码候选**：752 件源码文本，包含全部 550 件生产 Java；对应完整 owner 构建的 2,471 个应用类。完整 owner 源集为 1,892 件输入，APK 保留 73 个 native 成员。当前源码候选以已记录安装的 582 为生产父本，不能把中间版本或历史成功当作 586 真机结果。

**586 的完整 HOST 资格聚合、原证书一次签名及手机保留数据升级均已通过；本版业务验收正在进行。** 实际升级从已安装的 585 到 586，当前模型与配置、两用户设置、无障碍、历史和完整归档均保留，主屏及外屏输入为零。[本次安装事实](INSTALLATION586-FACTS.json) 七个标准签名命令成功，原载荷不变且无 INTERNET 权限；本版独立公开重建已实际完成一次原八步，完整 JAR、2,471 类、DEX、资源及 94 项共用 runtime 逐字相等；结果见 [STATUS.json](STATUS.json)、[构建结果](PUBLIC-BUILD-RESULT.json)及[成员比较](PUBLIC-BUILD-COMPARISON.json)。公开 unsigned 与私有签名包分别记账，见 [签名事实](SIGNING586-FACTS.json)。这里不发布 APK、模型权重或运行时二进制。

本版新增真机事实：Notally 已由手机本地模型完成一次决策和五次工具输入，保存、离开编辑页、重新打开并精确读回标题与正文；主屏及外屏输入为零。原正常收尾测试因 worker 未退出而失败，该记录保留。**本轮定向恢复现已完成**：绑定原进程身份的 pidfd 操作结束了卡住的 worker；原 App 随后观察到该 Process 退出，独立确认进程组清理，并完成原通用任务注销；恢复用虚拟窗口也已释放。全程只在后台控制页点击一次停止和一次清理，未修改其它任务。恢复结果不替代新版正常完成验收。

已从本机实际运行库确认 Android 的这条 `destroyForcibly()` 路径只调用 SIGTERM。包含正常终态退出和真正定向强制退出的后继版本仍需完成构建、安装与真机验收。详见 [本版 Notes、退出及恢复事实](PHONE586-NOTES-EXIT-FACTS.json)。

## 用户入口与实际能力

用户从手机上的 Hepta 原生入口打开 MainActivity，检查本地模型文件、Root 与无障碍权限、工作资料及所选应用，然后输入自然语言任务。已有路由包含笔记、计算器、商品和机票的 typed 工具流程，以及受既有授权和目标验证约束的通用读取、搜索和部分界面动作。通讯录模型只读和其它 App 后台首页只读有各自的专用按钮。目录中出现某 App、打开首页、读取一个字段和完成任意指令分别验收；53 项目录不是 53 项业务通过。

本地模型在手机 worker 中生成工具请求。App 自己创建业务虚拟显示并启动本地 broker；HOST 自动化使用 BackgroundControlActivity 作为控制页，不代替手机模型执行工具。实现支持 UI 离开后保留已启动会话的生命周期，但拔 USB、关闭 HOST 后的持续运行仍缺本版现场验收，不能据源码直接宣称通过。

当前推荐沿已验证的 Qwen3.5-4B Q4_0 / Hexagon NPU / 8192 上下文 / 4 个 CPU 侧线程配置。模型文件必须完整存在；公开仓库不分发这些权重。Hepta APK 不含 INTERNET 权限，购物与机票 App 的网络由各自应用使用。[使用说明](USER-GUIDE_ZH.md) · [依赖](DEPENDENCIES.zh.md)

## 本版源码变化

相对本分支原公开 581 revision 3，公开 source 中修改 29 件、增加 8 件、无删除。本版包括：

- 通讯录的真实双根拓扑、v1/v2 收据消费及独立清理证明；已经尝试释放且实际缺席时只能做两轮只读缺席确认，不重发效果或改写旧失败。
- 后台首页观测最多两轮完整窗口采集，保留原 4 秒初始窗口和 15 秒总期限；不混合不同窗口的图像与 AX，也不扩大目标权限。
- 商品 App 数据错误识别、明确失败展示和原有观察/查询约束。
- 携程本机号码一键登录页识别，遇到认证边界停止；历史 579 的反复失效动作没有被重写成查票成功。
- 手机本地工具基准及其恢复合同。公开包仅含授权的四条 synthetic 语料；没有私有 benchmark corpus、gold、原始账号、截图或 AX。

全部 550 件生产 Java、七件 native C/H 实现与 owner 逐字相同。历史 native producer 继续使用已审的公共路径参数化版本；新 benchmark asset 使用独立公开 synthetic 内容。两项公共投影差异均在 [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json) 明确列出。

## 已有业务事实与仍未完成的事项

579 的 Qwen Notally 保存/重开读回和 Calculator 结果核验保留原版本事实。后续已记录的 582 Notes Qwen 与 Mini 工作流也按各自原版本保留；它们不是 586 的成功结果。商品曾真实加载后返回 App 数据错误，携程到达认证页面；旧 foreign 虚拟 scope 阻止新建测试入口，也不能解释成主屏同包名阻挡了业务。[逐版本验收](VALIDATION.md)

物理显示输入为零只说明未向主屏/封面屏输入。主屏人工并行操作、焦点/任务保护、卡顿、热、资源竞争和断 USB 运行需分别观察；本稿不声称零 jank、全 App 完成或生产就绪。清理和资源回收也必须使用当时版本的真实独立收据，不能凭目录大小或 HOST 构建推断。

## 重建与历史

按 [BUILD.md](BUILD.md) 使用原八步离线构建器，提供锁定的完整工具链和 runtime 输入。类、JAR、DEX、资源与共用载荷分别比较；公开 APK 因 synthetic 语料、公开 build identity 和三件被排除的历史私有资格资产而与私有 owner APK 分别记账。

原 581 发布说明及构建事实保存在 [history/published581](history/published581/README.md)。已有 [模型说明](MODELS.zh.md)、[MoE 研究](MOBILE-MOE-RESEARCH.zh.md)、[GUI 模型研究](MOBILE-GUI-MODEL-RESEARCH.zh.md)和逐版本历史文件保留，原始私有证据不进入公开树。
