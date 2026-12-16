# Hepta 258：已安装源码快照与事实状态

**版本 `0.258.0-back-budget-bg-actions`（258）已完成两次完整构建、资格检查、原证书签名及保留数据安装。安装交接时，258 的业务任务尚未运行；本快照不声明 Notes、Calculator、全部 App 或用户目标已经成功。**

实际已安装 APK 为 **49,194,414 B**，SHA-256：

```text
67836658a2deec14ae73a81c92700d916d1845d6ff31108588f567d54f81bcb2
```

本次 Git 同步没有执行 ADB、手机输入、模型推理、签名或产品修改，也没有下载模型或大型原生库。公开记录没有包含原始手机 AX、私有笔记内容、设备序列号、启动标识、安装随机路径或签名密钥位置。

## 源码身份与公开范围

完整产品保留了 **1,574** 份源码成员。[SOURCE-MANIFEST.json](SOURCE-MANIFEST.json) 是其原始清单，232,091 B，SHA-256 `98b334872de9d13589f0e0c0ac771e5176125c5efa3c058a51d49eb93ec8f709`。

本目录继承固定的 257 提交 `4d730bc76dff3eb61eb497bb5b16e1399c000cc0`，原 source tree 为 `1f58d4bf1a67533d811b71634a755fe99671f8e7`。与 257 的完整清单相比，只有 **6 份文本改变、1,568 份成员不变，没有新增或删除成员，原生库没有变化**。新增 Git 目录的可见源码共 1,548 份；逐项身份见 [DELTA-MANIFEST.json](DELTA-MANIFEST.json) 和 [PUBLICATION-COVERAGE.json](PUBLICATION-COVERAGE.json)。

| 项目 | 成员数 |
| --- | ---: |
| 继承且保持原样的公开源码 | 1,542 |
| 本次按实际产品原样更新的文本 | 6 |
| `source/` 中直接存在的源码 | **1,548** |
| 需要从精确 APK 还原的生成原生库 | 22 |
| 因设备隐私而保留在私有证据中的证明文件 | 4 |
| 完整实际产品清单 | **1,574** |

**新 checkout 不是完整闭合的产品源码树；只还原 22 份原生库也仍不完整。** [WITHHELD-PROVENANCE.json](WITHHELD-PROVENANCE.json) 记录四份原始私有证明的路径、大小及哈希，没有用改写内容冒充其原始字节。完整闭合还需要授权维护者提供这四份准确原件。APK、模型权重、编译 JAR、编译器及新转存的 `.so` 均未上传。

## 258 实际修改

| 文件 | 已安装行为 |
| --- | --- |
| `ProfileOwnedTask.java` | 新增限定 General App lease 的 `windowForGeneralObservation`。执行完整新观察并保留真实观察开始时间，证明到期为原租约与“观察开始 + 10 秒”的较早值；原 read RPC 仍必须及时完成。旧 `window()` 保持原契约。 |
| `BackgroundDisplayBroker.java` | 仅在生命周期 `window` 请求且 `generalAppLease` 为真时选择新入口。旧调用域和 Back 内部两次实际窗口读取保留原入口。 |
| `GeneralAppResource.java` | wire 解码后、返回证明前，检查返回时刻严格早于原 read deadline，再验证证明当前性。 |
| `GeneralAppObservation.java` | 每次全新 Back 尝试在 capture 前分配最多 26 秒；普通 AX 动作仍为 16 秒。capture 的 16/25 秒、任务/租约截止及 90 秒模型帧限制保持。 |
| `AndroidManifest.xml` | 版本号与名称更新到 258。 |
| `tests/launch256-current-history/qualify_complete.py` | 资格检查 schema 与实际版本锁定为 258。 |

四份 Java 的精确差异见 [production-source.diff](host/back-budget258/production-source.diff)。没有纳入此前未验证的可选运行期重采样修改。

新证明来自本次完整读取，不延长旧证明、不移动真实观察开始、不重发已过期 RPC。Back 准备和发送仍受原请求、当前 owner/task token、工作时限、租约、证明年龄、9.5 秒单次请求、至少 1.5 秒剩余预算以及既有隔离检查约束。26 秒是新尝试的上限，不能保证最终 Back 获得完整 9.5 秒，也不是实机业务成功证据。

## 完整构建、签名与安装记录

两次独立完整构建均编译 **400 份 Java**，生成 **1,813 个 class**；两次完整 JAR、未签名 APK 和全部 **68 份 APK payload** 字节一致，未复用前一构建的编译对象。258 复用与 257 相同的原生内容，没有重新构建模型或原生运行库。

实际完整 JAR 为 **5,341,229 B**，SHA-256 `9d2d91522cf4cd75f97872d965796382b6a597aeec66d8d6ce5c67cd2b748871`。轻量事实与原始报告身份见：

- [BUILD-SUMMARY.json](provenance/BUILD-SUMMARY.json)：两次完整构建事实与逐份原始报告哈希。
- [SIGNING-SUMMARY.json](provenance/SIGNING-SUMMARY.json)：原证书签名、APK/JAR/源码身份及资格检查引用；未公开签名命令和密钥位置。
- [INSTALL-SUMMARY.json](provenance/INSTALL-SUMMARY.json)：原始安装结果的安全字段与身份；不包含设备标识或原始手机记录。
- [STATUS.json](provenance/STATUS.json)：明确记录本次安装交接的业务验证边界。

安装回执观察到 **49 份模型成员**、运行配置、私有偏好和前台/任务/最近记录保持；手机输入、主屏/副屏输入和任务移除或移动命令均为 0。这是安装时的观测快照，不表示之后持续冻结前台，也不替代后来模型切换与业务测试的独立证据。发布过程只读取保留的报告，没有重新安装或验证手机。

## 完整生产 JAR 的主机回归

[RESULT.json](host/back-budget258/results/RESULT.json) 保存最终原始结果：**27,667 B**，SHA-256 `abd3d604548751f954ae67281e30fe6b18e4e59115fdda659fcaeea7aca8acd1`。

| 实际加载产品 | 用例 | 断言 | 结果 |
| --- | ---: | ---: | --- |
| 完整 257 基线 JAR | 17 | 71 | 全部通过，覆盖旧契约限制 |
| 完整 258 候选 JAR | **34** | **177** | **全部通过** |

原始细分结果保存于 [BASELINE-0.json](host/back-budget258/results/BASELINE-0.json)、[BASELINE-1.json](host/back-budget258/results/BASELINE-1.json)、[CANDIDATE-0.json](host/back-budget258/results/CANDIDATE-0.json)、[CANDIDATE-1.json](host/back-budget258/results/CANDIDATE-1.json)。[run_host.py](host/back-budget258/run_host.py)、[窗口夹具](host/back-budget258/tests/GeneralWindowLifetime258HostTest.java)、[Back 预算夹具](host/back-budget258/tests/BackAttemptBudget258HostTest.java) 和精确输入均保留。

窗口组执行真实完整 `ProfileOwnedTask` 方法、实际 wire/Back 证明比较，以及错误 scope、target、generation、UID、task token、history、租约、旧证明不续期、读超时、时钟反转/溢出与单次 attempt 拒绝。预算组执行真实生产预算和返回边界方法，覆盖新 26 秒 Back、原 16 秒 AX、工作/租约/90 秒帧裁剪、1.5 秒最小预算、9.5 秒请求，以及仅扩外层仍受原证明期限限制。

Platform、history IO、时钟和已存在 owner 状态使用合成夹具；没有复制生产算法，也没有执行 Android Binder、真实 socket、Accessibility、模型或手机输入。`GeneralAppResource.window()` 运输本身没有在主机执行；其新增返回时限方法直接执行，完整 JAR 的正常返回控制流验证了 wire 解码之后的时限检查支配证明返回，以及 Back 总预算分配支配 capture。该控制流检查不覆盖异常边，也不是 Android 实机资格证明。

原始结果中的 `independent_overlay` / `candidate-app.jar` 是独立 class 对比产物；最终 `candidate` 与 `final_candidate_is_full_product=true` 绑定上面的完整 258 JAR。此发布没有修改原测试结果，也没有把 overlay 改称完整产品。

已执行的隔离主机命令如下；重跑需要保留的完整产品、工具链和依赖，不是无依赖的 checkout 构建命令：

```sh
/usr/bin/python3 -I -B /home/qq/hepta-71b9-back-budget258-host-r2/run_host.py --output /home/qq/hepta-71b9-back-budget258-host-r2/new-run --full-product /home/qq/hepta-71b9-production258-r1/build-r1/compiled-app.jar
```

`new-run` 必须尚不存在。runner 使用只读产品挂载、网络隔离与独立输出目录。本次 Git 同步未重跑这一产品回归。

## 实机业务边界

本次 258 安装交接快照没有新增业务成功证据。257 的 [Notes0011 记录](../background-actions257/provenance/DEVICE-FACTS.json) 证实 LFM3 在 HTP0 实际执行三轮，decode 为 25.646–31.865 token/s，create/body 输入被接受；标题未完成，模型选择 Back 后出现 RPC 截止失败。它是 257 的局部进展与失败记录，不能转写成 258 成功或全部 App 通过。

后续普通 UI 模型切换、Qwen 比较、Notes/Calculator/其他业务运行必须保留各自的实际记录；配置里的 `npu` 标签本身不构成实际 HTP 执行证明。

## 原生依赖还原与完整性检查

[NATIVE-ARTIFACTS.json](NATIVE-ARTIFACTS.json) 沿用可审计的精确 APK 机制，记录与 257 字节相同的 11 份 Mobi048 和 11 份 Mobi054 原生文件，但将整包身份绑定到本次 **258 已签 APK**。从本目录运行：

```sh
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.258.0-back-budget-bg-actions.apk --check-only
python3 materialize_native.py --apk /absolute/path/to/hepta-local-0.258.0-back-budget-bg-actions.apk
python3 verify_source.py
```

helper 检查整包大小/哈希、成员唯一性、各成员大小/SHA-256/Git blob 身份、目标路径和读取期间 APK 身份；拒绝冲突文件且不下载内容。实际签名 258 APK 的还原命令**未由本次发布执行**。[12 项 helper 用例](provenance/HELPER-AUTHORED-TEST.json) 仅使用自编的小型非 ELF 内容，测试身份、重复/冲突文件、路径/符号链接拒绝和完整性声明；它们不是原生或 Android 测试。

还原后仍缺四份私有证明。获得其准确原件后才可要求完整闭合：

```sh
python3 verify_source.py --require-complete
```

该 verifier 只读，缺少任何预期成员时不能报告完整。已保留的原生平台证据只支持观察到的 **4,096 B 页大小目标**，没有证明 16 KiB 页设备兼容。
