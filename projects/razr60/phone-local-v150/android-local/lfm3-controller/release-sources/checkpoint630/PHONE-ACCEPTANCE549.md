# 549 手机业务验收与模型指标

本页只汇总实际 549 的原手机业务证据。553 的源码、HOST 资格和签名另见 STATUS.json；本页不构成 553 的安装或业务通过声明。输入、输出长度与加载方式不同，以下为各次实际请求，不能作为统一稳态跑分或模型质量排名。

## Notally 保存与重开

| 模型 / 配置 | 实际结果 | 模型与动作 |
|---|---|---|
| Qwen3.5-4B Q4_0，NPU，8192 / 4 | 正式业务验证通过；标题、正文、列表与重开后的 AX 读回一致 | 1 次 typed write_note 提案，5 个接受的子动作 |
| Gemma4 E2B，LiteRT 0.21.0 GPU，4096 / 4 | 正式业务验证通过；保存、离开、按标题重开并核对 | 1 次提案，5 个接受的子动作 |
| LFM3 1.7B Q4_0，NPU，8192 / 4 | 正式业务验证通过；保存重开后的标题与正文一致 | 1 次提案，5 个接受的子动作 |
| MiniCPM4.7 35B-A3B，NPU，8192 / 4 | 原手机业务记录完成；后来只读补证后独立 HOST 证明通过 | 严格 JSON 提案，1 次模型请求、5 个接受的子动作 |

五个子动作分别为新建、填标题、填正文、离开编辑器、按唯一标题重开。它们由原 owner 授权和各次新鲜观察驱动；一次模型提案不计成五次模型调用。终态 AX 证明所见内容一致，不声称读到了应用数据库字节。原记录中的 model_reported_complete=false 与独立工具完成证明分别保留。

Mini4.7 的原 C3 控制器因 installed identity 表示范围不匹配而拒绝，原错误 NOTALLY_PROOF_MINI_CURRENT_INSTALLED_IDENTITY 和 goal=false 没有被改写。任务正常结束、释放后，独立只读采集取得同一次请求的 35 个原 native 叶；完整安装身份在采集前后相同。修复后的严格读者把这些原叶与旧 capture 联结后得到独立证明，没有再次执行模型或笔记动作。

## 原请求性能

所有时间为毫秒，速率为输出 token/s。破折号表示该项没有被该原请求独立记录。

| 模型 | 输入 / 输出 token | TTFT | 生产 prefill | decode / SDK plain steps | 输出速率 | 请求总时延 |
|---|---:|---:|---:|---:|---:|---:|
| Qwen3.5 | 200 / 54 | 580.369 | 485.574 | 3,234.172 | 16.697 | native 16,688.964；App 回调 16,726 |
| Mini4.7 | 224 / 36 | 6,519 | 6,515.690 | 4,107.848 | 8.764，按原 token/time 计算 | native 提交至接受 10,756.063；App 回调 10,898 |
| Gemma4 E2B | 135 / 52 | — | — | SDK plain steps 1,840.910 | SDK 28.168 | SDK generate 6,555；模型准备后至回调 7,020 |
| LFM3 | 203 / 44 | 194.469 | 193.587 | 1,085.454 | 40.536 | native 5,055.641；App 请求 5,096 |

Qwen 的首请求总时延包含模型 hash 3,582.737 与 create 8,723.273；实际 generate 为 3,720.037。LFM 的总时延包含 hash 828.413、create 2,684.540，generate 为 1,279.156。它们不能当作已驻留模型的稳态单轮延迟。

Mini4.7 另有 31,560 的模型准备阶段，原请求没有重用 prompt cache。Gemma 另有 9,806 的模型准备阶段，从准备提交到生成回调共 16,826；SDK inference 为 1,989。Gemma 的 489 prefill 记录来自输入预算预检，不能用作生产 prefill 或 TTFT。其 worker VmHWM 961,556 KiB 也不是总 GPU 或全手机内存峰值。

Qwen 与 LFM 原软件回执解析为 HTP0，warning=null、automatic_cpu_fallback=false。Mini4.7 原 ready/mapping 记录固定 HTP v79 与两个虚拟 session；这不证明两颗物理 NPU，也没有独立的 CPU fallback 字段。Gemma 原 SDK 记录 GPU。所有四组都没有独立硬件计数器证明，不能据配置或软件回执宣称所有算子都运行在 NPU/GPU。四组业务均记录 external_model=false、相关物理输入计数为 0，并有模型与显示资源的后续清理证据；这不是全机独立输入计数测量。

## 未完成案例同样保留

**Mini5 15B：未完成笔记。** 原 549 请求只有一次普通 done 未完成响应，action_attempts=0，没有 write_note 或实际写入派发。worker/native 请求与清理通过，不等于业务通过；模型自述“写入未被接受”不能当作曾经派发后遭拒的事实。原完整 owner 与模型输出不一致，且当时未接专用 typed-note 路径。后续独立 typed-note 候选仍在下一次集成范围，553 没有包含它。

**Moto 笔记 / LFM：草稿启动被接受，随后失败。** 原固定 notes.create 有一次派发且 launch_accepted，requested_outcome=draft_opened；接着 awaitNotesEditorReadiness 报 Notes create or installed observation identity is unproved。completion_verified 与 goal 均为 false，没有保存后重开证明。应用可能已经自动保存草稿，因此不能宣称“没有写入”。原背景清理为 RELEASED、cleanup_known=true，自有目标 live/recents 均消失，非自有受保护历史保留。

这些结果支持继续针对具体缺口修复，不能把模型请求完成、正常清理或已接受草稿当作完整业务成功；也不支持“所有 App 已测试通过”。

## 原件引用

以下仅公布原件字节数和 SHA-256，不公布任务 ID、手机路径、原用户文本或截图。PHONE-ACCEPTANCE549.json 给出同一组脱敏字段。

| 原件 | 字节数 | SHA-256 |
|---|---:|---|
| Qwen549 r2 原指标摘要 | 11,930 | b59fb828a6140dbd137e04611a537e5234be1b48d600541fa553b724b441a6fc |
| Gemma549 原指标摘要 | 7,242 | 458334c8ff3ff36c91f6c20bd3fd9156f111fada7dd23a2ac38f08bfb36c592c |
| LFM549 原指标摘要 | 6,886 | d8e1611dc1d24eba93f49747801797b326f7d96066a60a009c22a1a612e967bc |
| Mini4.7 独立消费摘要 | 10,604 | 29aae917c6ee0ecb65757cc475925d1af3d060f3260db131ad44c961dc6a6dca |
| Mini4.7 独立完整证明 | 53,141 | 84e99f6942c948c7481608faf3eeed9bb7b274925af009f226cd38e3d6d3398e |
| Mini5 原诊断证据 | 94,124 | d0729f87ebd8b8aa3eba5c1b381a7ea5658b153946979c33164db0d1516dd7ad |
| Moto 原终态结果 | 66,938 | c8f2ccced3110c2673efaaf17095c5cd1e5e1db0e07129667f60e71c29d0c8dc |
