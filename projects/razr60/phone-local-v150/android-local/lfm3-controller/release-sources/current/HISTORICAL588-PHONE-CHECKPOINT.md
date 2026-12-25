# 588 手机实测补充：3 个完整案例，2 个 App

这份记录补入此前 588 发布之后取得的原件。**当前安装已经是 589；下列业务和测量均保留在实际 588，不迁移到 589。** 589 安装通过，另有 1 个 Qwen Notes 完整业务 PASS，分别见 [安装事实](INSTALLATION589-FACTS.json) 与 [本版业务原件摘要](PHONE-BUSINESS589-NOTES.json)。[588 原发布快照](history/published588/README.md) 保持不变；其中早期“业务待验 / 0 PASS”描述的是原发布时间点。

实际 588 签名 APK SHA256 为 `bc9a91de75aea546c947ef2a72772b3dc2773b7f2e65b4f9419d7144bec3b305`。完整业务计数要求原目标证明、模型退出与有效回执、App 内层资源清理和自身外层释放全部闭合。只清理成功、模型声称完成或页面打开不计通过。

## 原业务结果

| 588 原案例 | 业务事实 | 收尾与计数 |
| --- | --- | --- |
| Qwen Notes | 1 次模型决策、5 个工具动作；保存后离开编辑页、返回列表、唯一条目重开，标题与正文逐字读回 | 原模型退出码 0、有效回执，内部资源及自身外层释放完成；1 个完整 PASS |
| Mini5 Notes | 1 次模型决策、5 个工具动作；保存、列表、重开与完整内容读回均核实 | native closed/exit 0，generation 三次空读回，TERM/KILL 0，内部及自身外层释放完成；1 个完整 PASS |
| Qwen Calculator | 1 次模型决策、8 个工具动作：清空、6 次表达式按键、等号；新鲜 AX 核对 `731*29 = 21,199`，未把结果直接输入 | 原模型退出码 0、有效回执，broker 退出码 0 与 EOF、内部 live/recents 消失、自身外层释放；1 个完整 PASS |
| Qwen Ctrip | 4 轮模型、4 次 action；选择 2027-01-20 后回到表单验证年/月/日，8 项查询字段核对且实际查询已接受 | 终态 `AUTHENTICATION_REQUIRED`，无已验证航班或票价；模型、内层及自身外层清理完成；0 个完整 PASS |

通过数为 **3 个案例 / 2 个 App**：两项 Notes 使用同一个 App，另加 Calculator。Ctrip 的日历障碍在这一个原案例中已越过，不表示所有日历布局均已通过。实际显示本机号码一键登录及未注册号码自动注册提示，未执行登录、协议勾选或注册；不能据此推断所有匿名查询都必须登录，也没有把日历辅助价格当成机票票价。

四个原案例均未向物理主屏/外屏注入业务输入，未调用外部模型。自身外层 release 的 goal 字段仅投影清理，不覆盖原完整 capture 的业务判断。旧锁前拒绝未调用 Phone 或 Start，不算 App 业务失败。原件的脱敏 bytes/SHA 与逐案事实见 [PHONE-BUSINESS588-NOTES-AND-FLIGHT.json](PHONE-BUSINESS588-NOTES-AND-FLIGHT.json)。

## 两条 Notes 请求的计时范围

| 指标 | Qwen Notes | Mini5 Notes |
| --- | --- | --- |
| Prompt / generated tokens | 188 / 26 | 205 / 27 |
| TTFT | 335.833 ms | 3,111 ms |
| 短请求 decode | 16.2525 tokens/s | 1,854.654 ms；约 14.5580 tokens/s |
| 单独准备阶段 | 本记录无独立数值 | 12,291 ms，未包含在 decode 中 |
| 其他请求计时 | native 12,565.213 ms；App 15,285 ms | 本记录不填 App 或端到端总时长 |

两个标题、token 序列、准备阶段和 warm 条件不同，不能据两条短样本给模型排名；请求耗时也不是完整业务端到端时间。Qwen 原回执报告 HTP0、GenieX 0.13 和无自动 CPU fallback，但没有独立硬件计数。Mini5 的 ready/runtime map/原回执互相匹配，映射 Hexagon、RPC 以及 CPU 库；没有 PMU 或全部算子的执行归属证明。56 次采样中的最小系统 MemAvailable 为 3,126,857,728 B，不是模型 RAM 或 DSP 峰值。[完整测量边界](MODEL-NOTES588-MEASUREMENTS.json)

Mini5 完成后，原普通设置流程已经恢复 Qwen / NPU / 8192 / 4 并释放自身设置会话；后续 589 安装另行核对该配置保留。native 的业务完成声明刻意保持 false，业务成功由独立 General 完整读回证明，两个证据层不相互覆盖。

## HOST 四文件实际清理

独立原批次已删除 4 个精确批准的 GGUF 文件，4 份逐叶 lease 均闭合，SIGIO 为 0，原名字全部不存在，当前源码及运行时依赖保留。逻辑字节为 **3,456,969,024 B**，准入时 allocated 为 **3,457,036,288 B**，期间 df 可用空间净增 **3,451,838,464 B**。三者口径不同，不等同，也不与其它批次合加。

这批 **没有删除手机模型权重**，没有删除其它文件或目录；待办的大模型清理候选不计为已清。原结果 1,422 B / `9377a5975b3051ed310bc1a6c75aa4292fc2677dba5357b8e9bb945a328b3a63`，原 ledger 2,847 B / `d7c4348ffb6e1113aca2ee3018a1d141fb40bfa60670d83ae65c0db72419acba`。[脱敏清理事实](HOST-MODEL-RETIREMENT588-FOUR.json)

## 尚未验证的事项

本补充没有新增 Xiaomi 商品或 HOME 验收。588 商品新建在另一版本安装锁前被挡住，Phone/输入为 0，不计 App 失败。当前 589 必须取得自己的完整业务原件，不能直接继承上述成功。

GPU 对照、PMU/算子利用率、32 请求匹配基准、功耗、温度、FPS、USB/HOST 断开持续执行、人工主屏并行操作及锁屏执行均未据这些案例宣称通过。公开材料只包含脱敏事实和 bytes/SHA，不包含原始 AX、账号、任务内容或设备身份。

状态日期：2026-12-22（America/New_York）。这是一份已结束原件的历史补充，不是当前空闲证明或下一次动作授权。
