# Hepta razr 当前设备状态

## 当前结论

**手机已实际安装 238 / 0.238.0-geniex013-bg-recovery，但通用 App 操作尚未验收通过。**

升级只调用一次。实际 APK、版本、原签名证书均匹配，六个现有模型文件、设置及任务历史保持一致。升级时主屏、外屏的设备身份与任务投影不变。

238 的计算器任务只完成了本地模型应用选择，随后报“后台 socket 尚不可连接”。现已读取真实 broker 原件，并在 razr Android 运行时精确确认：`ProfileTaskFragments` 第 38 行 `HIDDEN_UID` 正则中的裸右花括号导致 `PatternSyntaxException`，引发静态初始化失败，broker 在监听 socket 前以 70 退出。业务观察、工具模型轮、按键动作均为 0。

最小修复只为该右花括号增加字面转义；原 24 条表达式在 Android 上只有这一条失败，候选 24 条全部编译成功。**239 已完成完整产品构建、12 次实际生产 JAR runtime 资格和同证书签名，修复后的生产类及 48 个解析用例也已在实际 Android 上通过；239 尚未安装。**

随后一次独立只读恢复检查已越过正则初始化，却以 70 退出并报告 `PHYSICAL_OMITTED_PROFILE_PROCESS_MISSING`。这是 `ProcessRecord` 格式匹配失败，不能据此判断对应进程或任务是否存在。原任务记录与受保护状态的字节和 metadata 保持不变，临时 overlay 已删除。当前仍安装 238，业务成功数为 0；资源缺席及正常恢复尚未确认。

**此文件是执行状态记录。** 相邻 SOURCE-PUBLICATION.json 仍描述已发布的 236 源码。旧 238 bundle 尚未发布；239 的完整源码发布脚本已准备，实际 239 bundle 尚未生成。当前主机控制服务返回 MCP Internal error / timeout，连主机列表也无法读取；已核对现有 h 权限，没有提出扩权或重新授权要求。连接恢复后先核对原请求，再进行只读采集与源码发布。本状态文档不代表完整 239 源码发布完成。

## 已完成工作

| 项目 | 实际结果与范围 |
| --- | --- |
| 前一 237 失败任务 | 正常 App checker 完成，活动记录归档，恢复控制器释放 |
| 238 构建与签名 | 完整构建、实际生产 JAR 资格通过，原签名保持 |
| 237 → 238 升级 | 单次安装成功，六个模型、设置与历史记录保留 |
| 238 Calculator | 单次 Start，本地 NPU 选对计算器；业务失败 |
| Notally、Ctrip、shopping | 测试计划已绑定实际 238 安装，本次真机用例未启动 |
| 8B MoE receiver | 238 适配与 HOST 边界资格通过，手机导入及推理未执行 |
| 239 完整构建与签名 | 383 Java 源、1739 classes；仅 ProfileTaskFragments.class 改变；原证书签名完成，未安装 |
| 239 HOST 资格 | 12 次实际 239 runtime 新执行通过；未重跑无关 Phone 业务 |
| 实际 Android 修复验证 | 修复后的生产类初始化通过；48 个完整 case 与 HOST 相同、0 差异；自有临时文件全部移除 |
| 独立只读资源检查 | 原 Main 实际 exit70，新的 ProcessRecord 解析拒绝；不是 absence 或恢复成功 |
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
| 实际 Android fixed class + 48 RESULT | 49071 | `581e45130bbae4b39e0772148ab5a5d1d80ae832757600871af078dc2900c1ec` |
| 239 完整 build RESULT | 63454 | `3182c859b21c8f37422a3cb42c3e45f88eef296b1210b408cb0f38c5571ba999` |
| 239 qualification RESULT | 63542 | `19fc918b294d27859b53f7ebf4d7f784d3b2e2d3a7f6936bc1f4496ded429ba4` |
| 239 signed APK | 48018862 | `deee87a84507e262b3cc4aa09a220128b4aedfa65b7aab7e03059b8664b007ac` |
| 239 sign RESULT | 17765 | `9e74832c24cf2f714d0d902a32e7ff3c8a97958495976ae6f1c791382f924cef` |
| 独立原 Main 只读检查 RESULT | 6640 | `1db03b8ed20c557deee4a4e117031707c5d62459529ae901266e932c49251088` |
| 原 Main ProcessRecord 失败 stdout | 175 | `a42ebced662c37e335c92562c23cb2ab42eb6fd6804bff62e244dc3d6d60148f` |

## 本次失败的证据边界

host-check、create、arm、capture、start、poll、export 命令均返回 0，这是各阶段执行结果，不是业务成功。批次因 `app_cleanup_known=false` 停止，退出 2，`business_passed=false`、`original_release_verified=false`。没有派发 release 或第二次 Start。

原记录确认：本地模型选中了预期计算器，未使用外部模型；工具轮、业务观察和实际动作均为 0。模型工作进程退出 0 且其清理凭据有效，但这不能代表业务资源已清理。`display_id=-1` 只是客户端记录，不能证明手机不存在残留。主屏和外屏输入均为 0。

真实 broker / RESOURCE / DRAIN / CLOSE 原件已完整读回。首次异常链为 `ExceptionInInitializerError → PatternSyntaxException`；broker phase 为 NOT_STARTED，原进程退出码 70、输出 EOF 和 drain 结束均有原件确认。这证明了启动错误，不代表所有任务资源已独立核验为空。

对手机上实际 238 APK 执行纯正则类加载诊断，Android ICU 报 `ProfileTaskFragments.<clinit>:38`、pattern index 39。原表达式 `(?:^| )A=([0-9]+):[A-Za-z0-9_.$]+(?= |})` 是 24 条中唯一不兼容的表达式。候选只为右花括号增加字面转义，24 条全部编译成功。诊断未启动业务 App，没有屏幕输入或 App 私有数据修改；临时诊断 jar 已删除。

失败后的原只读 capture 已对账：原进程退出 1，因自有显示不再包含一个有效 controller task 而拒绝，0 屏幕输入、0 私有数据修改。旧 527 不再用于输入；该拒绝也不能代替完整资源缺席证明。

主机 Java 接受原表达式，解释了为什么既有 HOST 资格未暴露 Android ICU 的差异。修复后的实际 Android 类加载和原 48 个解析 case 现已通过。这只闭合了该正则兼容问题，不能计入新的端到端业务成功。

独立检查使用经过验证的 12 类 parser overlay 和手机上真实 238 APK 的未改动 Main，保留原 12 秒限制、原记录 SHA 及前后状态核对。原 Main 的已知退出、完整 stdout 和清理凭据已读回；没有第二次 Start、安装、进程信号或屏幕输入。不能以格式错误、`display_id=-1` 或旧 controller 拒绝作为“资源不存在”的替代证据。

新的原始采集器将一次读取两轮完整 AM/WM/Recents/DM/process 信息，固定 12 秒区间、单 dump 2 MiB、原非零退出和截断拒绝。脚本的本地语法与 framing 检查已通过；远端发布请求尚未确认，实际 Phone 采集尚未执行。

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

238 receiver 保留单次 begin、64 位单管道、原始时限、7 GiB 可用内存及两卷空间检查。HOST 资格通过不代表已导入；READY 只代表 staging，之后仍需正常 App 导入、配置和本地推理验证。本轮手机步骤未执行。Android48 同轮观察到 MemTotal 15,540,960 KiB、MemAvailable 6,587,672 KiB（约 6.28 GiB），低于现有 7 GiB 门槛；这是当时观测，不是持续可用内存承诺。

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

1. 恢复主机控制连接，核对采集器原 create-only 请求；先完成实际只读原始采集，确定是哪一条任务或进程记录导致格式拒绝。
2. 完整 239 源码发布与设备工作独立推进；执行唯一 producer、审阅字节及隐私排除，再按最新 Git HEAD 更新。239 已有构建、资格和签名产物不重复生成。
3. 基于真实观测解决资源检查；只有新鲜完整的资源静止证明通过，才执行保留模型、设置和失败记录的升级。随后由 App 自身正常 checker 完成恢复。
4. 新任务验收 Calculator、Notally、Ctrip、shopping，记录实际观察、模型工具轮与业务结果；旧失败任务不重新 Start，旧 527 不再输入。
5. 真正空闲且资源门通过后导入 8B，在同样业务判据下比较 NPU/GPU，并继续补齐全 App 覆盖。
6. 业务和恢复闭合后清理不再使用的过程产物，只保留最终方案和必要记录。

**全部 blocker 尚未闭合。**
