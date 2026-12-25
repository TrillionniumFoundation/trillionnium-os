# Hepta 621：手机本地模型与后台应用执行

621 以已经安装的 618 完整源码为父本，保留其 VLM 驻留目录修复，合入自动路由前的真实按钮／Run 认证，以及完整 prefill 诊断结果展示。正式 APK 已完成全量构建、资格验证和一次签名；本次源码发布尚未收录 621 安装和手机业务验收回执。发布准备期间已核实另一任务完成的 620 安装与控制器发布，621 完整保留其 Main 诊断界面。621 仍以 618 为构建父本，正常升级会按真实部署前代 620 单独校验。历史安装和业务案例继续保留原版本标签。[当前状态](STATUS.json) · [版本化手机结果](PHONE-RESULTS.md)

公开投影包含 807 个文本源文件和全部 561 个生产 Java 文件。独立公开构建重现 2,517 个类、完整应用 JAR、应用及依赖 DEX、资源和全部 74 个 native 成员。公开 APK 使用合成语料与公开构建身份，排除三份私有资格资产，未签名或安装。[构建方法](BUILD.md) · [精确比较](PUBLIC-BUILD-COMPARISON621.json)

## 自动选择应用时先固定真实授权

无应用名的请求需要先读取应用目录并调用本机模型选择目标。原路径把这段准备工作放在按钮来源核验之前，冷启动可能耗尽原 15 秒 locator 有效期。621 在目录和模型路由前验证真实按钮、调用方、所属 Task、窗口及同一个 Run，进入明确的“目标尚未绑定”阶段；该阶段不创建业务虚拟屏、不启动目标 App、不发出业务输入。

目标确定后，只允许该 Run 承接一次最终目标，并继续执行原 Config、权限、peer、Task、display、owner 及 RuntimeIdentity 检查。原准备预算的绝对截止时间贯穿路由与交接，没有刷新按钮时间、延长 TTL 或重开一段准备预算。Stop、EOF、取消、异常与过期都会关闭该阶段，取消后不能再提交目标。[App 侧绑定](source/src/org/trillionnium/hepta/local/GeneralAppOwnerPreselection.java) · [后台交换协议](source/src/org/trillionnium/hepta/background/GeneralAppOwnerPreselectionProtocol.java)

旧的权限 reader 和新的提前绑定 reader 分别按各自完整合同读取。HOST 新 reader 用于验证和收集原件，不能凭 JSON 文件授予 Binder 权限或把缺失原件补成成功。[资格范围](VALIDATION.md)

## 保留已有功能并呈现诊断结果

618 的 VLM 私有目录身份修复、616 的文本 prefill runner、Notes 多行原值、菜单与明确的 Start 失败记录全部保留。74 个 native 成员与实际 618 完全相同，621 没有重新编译或执行 native 推理来推定数值正确性。[native 闭包](NATIVE-RUNTIME621.json)

621 的 Main 页面保留 620 已验证的诊断呈现：明确显示固定输入 CPU 对照及 HTP ubatch 16、31、32、default 的诊断状态和结果。展示资格不等于实际数值等价、加速器利用率或模型业务成功；普通 GUI 任务没有加入每轮 CPU 对照或自动后端回退。[Main 源码](source/src/org/trillionnium/hepta/local/MainActivity.java)

## 普通手机入口与验收边界

打开 Hepta，检查当前模型和本地文件状态，完成原有无障碍、本机 root 和工作资料准备。启用“通用任务 · 本机模型操作所选工作资料应用”，选择应用或支持的按指令选择模式，输入具体目标，点击“开始任务”一次。推理、工具循环和特权后台代理都在手机运行，普通使用不需要 HOST 验收命令。[中文指南](USER-GUIDE_ZH.md) · [English guide](USER-GUIDE.md)

通用任务可以正常结束并显示模型报告。没有独立业务证据时，goal_verified 仍为 false；笔记、计算器、航班、商品和指定读取仍要求各自完整结果。已知原生携程的普通 Main 虚拟屏 role 尚未支持，当前原生航班测试使用受支持的 BackgroundControl 虚拟屏入口，不能据此宣称普通 Main 虚拟屏整链通过。

本版新的 HOST 执行为自动启动 35 个用例／97 项检查和诊断展示 25 个用例／96 项检查。提前绑定、Web、Notes、恢复边界等原资格仅在完整生产类族逐字一致时继承，并保留原执行版本和失败记录。[完整资格摘要](PUBLIC-QUALIFICATION621.json)

618 的 Sico 计算器案例完成两轮模型调用和正常清理，但只执行了清除按钮，缺少实际算式输入和等号证据，业务仍失败。另有 618 的 DeviceShield 与 FileManager 两项初始页观察及内外清理已核验，为 2/47 项只读观察、零模型业务通过；原批次中断与随后同一次请求的新观察分别保留，余 45 项未运行。[两项原版本事实](PHONE-HOME618-FACTS.json)。旧失败、应用数据错误、登录限制以及未完成的应用矩阵不会因本次构建改判。USB 断开、锁屏／重启续跑、任意人工并行、真实订单、功耗及数值对照仍需各自实测。[覆盖矩阵](APP-COVERAGE.md)

原设备身份、私人指令和笔记正文、原始日志、签名凭据、模型权重及 HOST 绝对路径均不进入公开增量。[公开边界](PUBLIC-SOURCE-BOUNDARY.json) · [固定构建输入](EXTERNAL-INPUTS.json)

记录日期：2026-12-22（America/New_York）。
