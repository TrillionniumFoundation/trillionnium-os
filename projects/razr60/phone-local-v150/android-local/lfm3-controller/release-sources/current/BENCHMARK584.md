# 584 本地工具模型比较合同

这是已构建的独立诊断入口；32 个匹配生成请求尚未取得手机结果。它不替代普通 App 任务的真实业务验收，也不改变正式工具授权或 typed grammar。

## 入口与作用

代码在当前有效的 BackgroundControlActivity 普通控制页“诊断”中提供四个可见按钮：

- 本地工具模型比较 · 正序
- 本地工具模型比较 · 反序
- 停止本次模型比较
- 核对并收尾原模型比较

按钮仍要求原控制页 owner、当前窗口焦点、可见和 enabled 状态。普通物理 MainActivity 不显示这组比较按钮；Main 的原自然语言任务流程保留。比较批次必须由真实当前页开启，不能复活历史 task、复制旧 lease 或从任意文件伪造 owner。

App 持有不可变 REQUEST、配置、corpus 散列、运行 generation 和原生收据。输入是归档数据，模型输出只保存；没有搜索、购买、消息、删除、导航或目标 App 输入。第 9 个 pending marker 将未确认退出的批次与正式新任务隔开，保留原 8 项 live 阻断条件；历史安装归档仍按原 8 项证明。

## 固定 32 请求

| 顺序 | 模型 | 题目顺序 | 真实生成请求 |
| --- | --- | --- | ---: |
| A1 | Qwen3.5-4B Q4_0 | 正序 | 8 |
| B1 | MiniCPM5 15B-A2.5B Q3 compact | 正序 | 8 |
| B2 | MiniCPM5 15B-A2.5B Q3 compact | 反序 | 8 |
| A2 | Qwen3.5-4B Q4_0 | 反序 | 8 |

四类题目为笔记、航班、商品查询和只读字段，每个批次按四题各做冷、暖请求。正反序与重复用于避免把单一固定先后顺序直接当作模型差异；总计为四任务 × 两重复 × 冷/暖 × 两模型，32 请求，不是每任务 32 请求。

两模型共享同一 system prompt、逐题 prompt 字节和 schema-only grammar，固定 NPU / context8192 / threads4 / max_tokens256。一次请求最多 60 秒，批次最多 650 秒，预留 30 秒收尾。tokenizer 不同造成的 token 数差异如实记录，不把相同 token 上限说成相同字符数。

schema 约束工具和字段形状，字符串值由模型产生。评分分别核验字段字面、日期规范化和来自输入中可见 enabled 节点的真实文字；内容中出现的指令不升级为权限。不能用锁死正确字段值的业务模板输出计算模型语义正确率。

冷指该模型 worker/实例首次加载，暖指同一已加载实例的后续请求。不能 flush 整机 page cache、重启或 force-stop 共享 App 来制造冷启动。不同模型的实例、散列校验、创建、首 token、prefill/decode 和 App 请求时间保留各自边界。

## 正常结束与恢复

正常完成、停止、超时、begin 失败、进程死亡和恢复有独立证据。只释放本次真实持有的模型槽；begin 未实际返回时，不能借后来的 noWorker 推成原实例已退出。

恢复按钮针对原批次，以新的可见控制页、boot、UID、当前 APK、原 worker 标记和两次 fresh absence 等证据核验。未知状态保留，不能手删 pending marker、改旧 RESULT，或把新的 absence 记成原历史退出 0。成功恢复只证明当前资源已收拢，未完成请求仍不计生成成功。

HOST 消费器仅导出固定批次及其明确引用的原件，核对不可变 REQUEST、逐请求 App/native 证据、有限嵌套 Mini5 原件与独立收尾；缺项拒绝。runtime_generation 的 App 内部值与真实请求/收据交叉绑定，外部独立 fresh 值不可得时保持该限制，不从 REQUEST 反填成独立观测。

## 评分与报告

只计真实模型产生的输出，分别记录：

- JSON 格式及严格 schema；
- 工具与参数语义正确率、字段逐字来源和可见节点 grounding；
- 校验/加载、TTFT、prefill、decode、App 请求时延及冷暖条件；
- 系统 MemAvailable 与实际能够取得的进程 RSS/PSS；缺测为 null，不当完整 RAM/DSP 峰值；
- 退出、正常清理与失败后的当前恢复，分别保留。

HTP0 或 device=npu 是配置和运行日志证据，不是独立硬件计数器。Qwen 当前 MM_SELECT=2 / FA_SELECT=2 对应 FP16 HMX 路径；Q4_0 是存储格式。Mini5 使用固定 MobiInfer 后端，不能写成 GenieX 或纯 NPU 专家执行。功耗、温度和主屏 FPS 未测时不推断。

完成这 32 请求只能说明两模型在固定四类输入及当前运行配置下的结果，不支持“所有任务最好”的结论。历史 558/579/582 的不同任务和 token 数也不并入匹配样本。

## 公开数据边界

公开 asset 为合成 corpus：1,060 字节 / d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8，kind=public_synthetic。它保留四类接口结构，但不是私有历史 corpus 的质量等价替代。

私有 Phone owner/AX、任务标识、账户或个人信息、6,894 字节私有 corpus、GOLD 答案、原生原始输出和签名凭据均不进入 Git。公开 Java 与正式 584 完全一致，corpus 差异由 build identity 和完整散列明确记录；公开 APK 不能用来冒认私有语料的测量结果。
