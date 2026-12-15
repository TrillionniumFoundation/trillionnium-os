# 246：按原始指令解析明确的应用

245 的实际 Calculator 选择请求已正常在手机 HTP0 推理：52 个目录条目压缩为唯一 a047、614 个精确输入 token，模型识别了应用名称，却把打开后检查页面的要求误判为应用不可用。本修改把明确应用名的解析与模型后续操作策略分开。

只有原始用户指令开头按现有有界规则准确命中应用名或包名、且匹配包只有一个目录安装组件，才使用 `deterministic_explicit_target`。没有明确前缀、同名多包、同包多组件仍进入原单次本机模型选择流程。完整目录、原指令、用户 10、full UID、组件、版本及实际安装复核保持。

新分支以真实 `TaskAuthorization.Frame` 核验同一 Gate、task、owner、open 权限和 find_app 前置限制，一次消费后不能改成模型来源或重用。手机在 fresh resolve 后保存独立 `EXPLICIT.json`，schema 为 `hepta.general-app-explicit-selection.v1`。它没有 model_run_id，不创建 MODEL.json；原路由和业务终态中的 routing_model_requests 是 0。App 内的工具决定仍使用当前手机本地模型及原来的逐轮观察绑定。

## 改动边界

- 生产源码：GeneralAppAutoSelection、GeneralAppSession、MainActivity。
- 独立 HOST 消费者：routing228.py、general_monitor246.py，必须一起发布。
- Session 的 DispatchGate / DispatchClaim / Operation，以及从 awaitConfirmation 到文件末尾，保持逐字一致。这覆盖原始观察循环、动作派发、模型工具请求、清理及终态字段。
- 原模型 selector 分支主体保持逐字一致，未增加重试或把拒绝改写为成功。
- UI 显示“按指令选择”，明确解析记录的 model_or_screen_selected_target 为 false。
- HOST 验证器只读新 EXPLICIT.json 的准确任务路径，不扩展为任意私有文件读取；它拒绝双来源、变化的原件、错误身份、伪造路由回执和缺失 App 模型原件。

## 验证与局限

候选 overlay 回归通过：新 Java 17 例 / 53 断言，原 selector 22 例 / 104 断言，消费者 51 例 / 64 断言。输入包括实际 245 Calculator / Notally OFFER，以及 Notally 的真实 selection wire 和 final journal。明确解析记录和转换场景是标注为合成的测试数据；没有执行手机操作或模型推理，没有声称业务成功。

最终产品必须使用完整构建 JAR 再运行 `run_regression.py --jar PATH --sha256 HASH --output NEWDIR`。该模式只编译测试类，不重新编译或遮蔽生产类。

当前固定 HOST 候选为 `/home/qq/hepta-2817368e-explicit246-r1/`；完整 source / consumer 的 bytes 与 SHA 位于 `MANIFEST.json`，候选回归原件为 `regression-r1/RESULT.json`。本地 `REGRESSION-CANDIDATE-RESULT.json` 是该原件的准确副本。

所有 245 原始失败与发布文件保持原样。该修改尚未证明 Calculator、笔记、航班查询或购物端到端成功。
