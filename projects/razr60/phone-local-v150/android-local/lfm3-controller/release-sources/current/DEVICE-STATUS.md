# Hepta razr 当前设备状态

## 当前结论

**手机已实际安装 238 / 0.238.0-geniex013-bg-recovery，但通用 App 操作尚未验收通过。**

升级只调用一次。实际 APK、版本、原签名证书均匹配，六个现有模型文件、设置及任务历史保持一致。升级时主屏、外屏的设备身份与任务投影不变。

238 的计算器任务只完成了本地模型应用选择，随后报“后台 socket 尚不可连接”。现已读取真实 broker 原件，并在 razr Android 运行时精确确认：`ProfileTaskFragments` 第 38 行 `HIDDEN_UID` 正则中的裸右花括号导致 `PatternSyntaxException`，引发静态初始化失败，broker 在监听 socket 前以 70 退出。业务观察、工具模型轮、按键动作均为 0。

最小修复只为该右花括号增加字面转义；原 24 条表达式在 Android 上只有这一条失败，候选 24 条全部编译成功。239 的完整产品构建、签名、升级、恢复和实际业务验收仍在推进。资源清理尚未闭合，不能声明当前空闲或全部 App 可用。

**此文件是执行状态记录。** 相邻 SOURCE-PUBLICATION.json 仍描述已发布的 236 源码。238 源码 bundle 已在构建主机生成，但完整源码尚未推送。本状态文档的发布不代表 238 源码发布完成。

## 已完成工作

| 项目 | 实际结果与范围 |
| --- | --- |
| 前一 237 失败任务 | 正常 App checker 完成，活动记录归档，恢复控制器释放 |
| 238 构建与签名 | 完整构建、实际生产 JAR 资格通过，原签名保持 |
| 237 → 238 升级 | 单次安装成功，六个模型、设置与历史记录保留 |
| 238 Calculator | 单次 Start，本地 NPU 选对计算器；业务失败 |
| Notally、Ctrip、shopping | 测试计划已绑定实际 238 安装，本次真机用例未启动 |
| 8B MoE receiver | 238 适配与 HOST 边界资格通过，手机导入及推理未执行 |
| 全 App 覆盖 | 尚未通过，仍需补齐后台实例与真实业务验收 |

238 修改了同一次新鲜框架响应的任务投影、准备与监控读取的串行化、未完成准备时的严格归属释放路径，并预编译常用解析 Pattern。请求时限、读取有效期、任务租期、用户/UID 和主屏保护保持。上述改动没有消除本轮的新失败。

## 关键原件

只公开原件身份，不公开原始手机私人内容。

| 原件 | Bytes | SHA256 |
| --- | ---: | --- |
| 238 signed APK | 48018862 | `d08192e61ed651fa7d6c5c693b68d19114d38832bd37a22da12818fa45bb270f` |
| 238 actual INSTALL RESULT | 21575 | `e4472be335e0a8e984ce97801b4cac5971d412eac716c39a3b88b61f8e34e5ff` |
| 前一任务正常 recovery release | 1443 | `ad21b6cf56f1a8f29f0a22f6db6e64f4decb07a39888e31d2fc88c322a594815` |
| 238 Calculator batch RESULT | 35077 | `f257fbcf2d1ac4a8fd286a29fd4c231b3fb784fc5a6417618b3642c3a75270c9` |
| 238 Calculator 原业务 RESULT | 3146 | `0fca15c547cc2d647fc15429578774ae98ab65aa3b69dfe1c6994f6e1d9a7e89` |
| 238 Calculator export RESULT | 10609 | `56e48f35210a101ee6f482b211033b170d4daf4e237867a311b9ca5d94983702` |
| 238 broker original output | 4635 | `99e44905dc9c370060223b5ed434c445b7a925d57159dd5ce034c1518167d48b` |
| 实际 Android 原因诊断 RESULT | 23077 | `91e56c41b30bd2c4a26895745284035379120ca2e70c18e8c34a1f1e0302112d` |
| 失败后原只读 capture RESULT | 1819 | `4b89ab0b698fec346c0d4a8e07812745079203c3fe59d2d35c737c6e93128cf9` |

## 本次失败的证据边界

host-check、create、arm、capture、start、poll、export 命令均返回 0，这是各阶段执行结果，不是业务成功。批次因 `app_cleanup_known=false` 停止，退出 2，`business_passed=false`、`original_release_verified=false`。没有派发 release 或第二次 Start。

原记录确认：本地模型选中了预期计算器，未使用外部模型；工具轮、业务观察和实际动作均为 0。模型工作进程退出 0 且其清理凭据有效，但这不能代表业务资源已清理。`display_id=-1` 只是客户端记录，不能证明手机不存在残留。主屏和外屏输入均为 0。

真实 broker / RESOURCE / DRAIN / CLOSE 原件已完整读回。首次异常链为 `ExceptionInInitializerError → PatternSyntaxException`；broker phase 为 NOT_STARTED，原进程退出码 70、输出 EOF 和 drain 结束均有原件确认。这证明了启动错误，不代表所有任务资源已独立核验为空。

对手机上实际 238 APK 执行纯正则类加载诊断，Android ICU 报 `ProfileTaskFragments.<clinit>:38`、pattern index 39。原表达式 `(?:^| )A=([0-9]+):[A-Za-z0-9_.$]+(?= |})` 是 24 条中唯一不兼容的表达式。候选只为右花括号增加字面转义，24 条全部编译成功。诊断未启动业务 App，没有屏幕输入或 App 私有数据修改；临时诊断 jar 已删除。

失败后的原只读 capture 已对账：原进程退出 1，因自有显示不再包含一个有效 controller task 而拒绝，0 屏幕输入、0 私有数据修改。旧 527 不再用于输入；该拒绝也不能代替完整资源缺席证明。

主机 Java 接受原表达式，解释了为什么既有 HOST 资格未暴露 Android ICU 的差异。修复验证需要实际 Android 运行时和随后新的端到端业务结果；不能以 HOST 编译通过代替。

## 本地模型与实测

当前配置为 **LFM3-1.7B QAD Q4_0、GenieX 0.13.0、NPU、8192 上下文、4 线程**。运行记录的设备为 HTP0；它不是独立的 NPU 利用率测量。

| 本次应用选择指标 | 实测 |
| --- | ---: |
| 输入 / 输出 token | 2437 / 85 |
| 首 token | 2.074570 s |
| prefill | 1175.200898 token/s |
| decode | 33.267646 token/s |
| native 总耗时 | 8.991348 s |
| App 总耗时 | 10.679 s |

这些数据只衡量应用选择，不能计入计算器工具轮或端到端成功率。

[LFM3 官方 GGUF 模型卡](https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF)解释了 QAD Q4_0 对量化精度的恢复。它是当前轻量基线，尚无本机完整对照结果证明它对所有任务最优。后续应在同一工具和业务判据下比较 Qwen3.5-4B 与 8B MoE 的正确率、总耗时、内存、温度及主屏影响。

## Snapdragon 8 Elite 与 MoE

本机为 Snapdragon 8 Elite / SM8750 / Hexagon v79 / Adreno 830，应与 8 Elite Gen5 / v81 区分。[高通官方资料](https://www.qualcomm.com/smartphones/products/8-series/snapdragon-8-elite-mobile-platform)公布相对上一代 NPU 性能和每瓦性能均提升 45%；本轮没有取得可靠官方绝对 TOPS，不引用其他芯片数字代替。

[LFM2.5-8B-A1B 官方模型卡](https://huggingface.co/LiquidAI/LFM2.5-8B-A1B)给出 8.3B 总参数、1.5B 激活参数。完整 Q4_0 GGUF 已在主机取得：4,844,678,368 bytes，SHA256 `48ed1465d761311b2fd57b7fb46cf969a20b3a8281945b04e10f52bd1609e715`。激活参数少不等于只需保存激活部分权重；运行时、KV、Android 和主屏 App 也占内存。

238 receiver 保留单次 begin、64 位单管道、原始时限、7 GiB 可用内存及两卷空间检查。HOST 资格通过不代表已导入；READY 只代表 staging，之后仍需正常 App 导入、配置和本地推理验证。本轮手机步骤未执行。

[MobiInfer 0.4.11 官方发布](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.4.11)包含随设备 RAM 调整 MoE 缓存、预留 Android 内存和 HMX prefill 优化。专家按需加载是更大 MoE 的可研究路线，但仍受内存、闪存带宽、温控、算子与延迟约束。Hepta 的 35B 路径未通过本机通用 App 工具验收，不能用其他设备成绩代替。

## 主屏与后台隔离

[AOSP 多显示启动规则](https://source.android.com/docs/core/display/multi_display/activity-launch)允许复用或移动已有任务。虚拟显示本身不建立独立用户、UID、应用数据或任务域。

当前方案使用经验证的工作资料身份和自有虚拟显示。同用户、同目标 UID 已有主屏任务时拒绝新启动，不搬走或关闭它。其他 App 的任务仍需完整归属关联。

同一 App 的独立前后台副本需要 ROM 支持的另一个资料身份及产品级身份绑定，不能只修改 display 或 PLAN 的 user 值。主屏持续操作、折叠、旋转和灭屏时的完整业务仍需实测。本轮计算器失败不能归因为已证实的携程主屏冲突。

## 验收与清理

- Calculator：实际按键计算 137 × 29 并读到 3973；本轮失败。
- Notally：新建多行中文笔记，保存后离开、重开并逐字读回；238 未运行。
- Ctrip：指定城市、日期、人数的真实航班查询；238 未运行。
- Shopping：目前仅计划验证小米商城 AX3000T 展示价；没有下单、支付成功声明。
- 全部 App：旧清单不代替当前安装、登录、后台实例和业务验收。

本阶段删除两个已核对的旧 NDK 下载归档，回收分配空间 1,485,914,112 bytes，约 1.38 GiB。最终清理未完成；保留当前模型、签名产物和未闭合任务所需记录，最新剩余空间未重新测量。

## 接续顺序

1. 对最小 239 执行原有完整产品资格与签名，保持 native、receiver 和其余产品源码不变。
2. 在 Android 上验证修复后的生产类及原 48 条解析样例，保留原拒绝语义。
3. 核实已安装 238 的正常恢复是否也受同一静态初始化影响。若必须先升级，则需新鲜完整的资源静止证明、原模型与设置及失败记录保留；升级后由 App 自身正常 checker 完成恢复。
4. 新任务验收 Calculator、Notally、Ctrip、shopping，记录实际观察、模型工具轮与业务结果。
5. 真正空闲后导入 8B，进行相同业务条件下的 NPU/GPU 比较，继续补齐全 App 覆盖。
6. 发布最终版本的完整源码及更新后的状态文档，重新审查分支 HEAD 后更新。
7. 业务和恢复闭合后清理不再使用的过程产物，只保留最终方案和必要记录。

**全部 blocker 尚未闭合。**
