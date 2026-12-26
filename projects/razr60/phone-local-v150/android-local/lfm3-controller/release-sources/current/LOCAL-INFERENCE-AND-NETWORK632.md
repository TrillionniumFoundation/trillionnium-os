# 本机推理、目标应用网络与 HOST 的边界

本报告审阅已经发布的 **632** 源码，以及已签名、等待实际安装事件的 **634** 候选。普通 LFM3/Qwen 任务的模型调用走手机 App 内的原生 worker，LiteRT 走手机内的私有 Binder 服务。没有在所审 Java 调用链中发现远端 LLM 推理端点。这个结论来自明确的调用路径、固定模型与运行时绑定和 Manifest；任务回执中的 `external_model_used=false` 只是补充证据。

**这不是整机断网验收。** 旅游、购物和浏览器应用仍可使用它们自己的联网权限、账号与服务端接口。当前 HOST 仍承担安装、模型传输、自动验收 UI 和证据导出。

## 实际调用路径

| 层 | 已核源码行为 | 证据 |
|---|---|---|
| 模型选择 | `RuntimeInferenceAdapter.factory` 按固定 profile 选择本地 adapter；普通 LFM3/Qwen 文本配置进入 `EngineInferenceAdapter`。模型和 task 绑定在保留期间不得迁移。 | [RuntimeInferenceAdapter.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/RuntimeInferenceAdapter.java) |
| 文本生成 | `EngineInferenceAdapter.generate` 调用 `LocalModelEngine.startWarmRequest`，必须有已保留的 task 和本次观测的 grammar。 | [EngineInferenceAdapter.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/EngineInferenceAdapter.java) |
| 原生 worker | `LocalModelEngine` 从 App 私有目录选取固定 GGUF，从已安装 APK 的 `nativeLibraryDir` 启动 `libhepta_local_runner.so`。模型、prompt、grammar、结果与文本输出都以本地文件路径传入。expected parent PID 是手机 App PID。 | [LocalModelEngine.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/LocalModelEngine.java) |
| 模型文件验证 | 校验固定文件名、字节数、规范路径和完整 SHA-256；同一 App 进程内对未变化的 profile/path/size/mtime 组合复用已完成验证。不能写成每个 token 都重新读取全模型。 | [ModelFileVerifier.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/ModelFileVerifier.java) |
| 持续会话 | `WarmProcessSession` 持有真实子进程，使用其 stdin/stdout 交换 READY/RUN/DONE/CLOSE；精确匹配 task、generation、request 和序号。 | [WarmProcessSession.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/WarmProcessSession.java) |
| LiteRT | 显式绑定非导出的 `LiteRt021Service` 私有进程；请求和回调核对同 App UID、task、worker generation、request、PID 与期限。 | [LiteRtInferenceAdapter.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/LiteRtInferenceAdapter.java)、[LiteRt021Service.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/LiteRt021Service.java) |
| 模型接收 | `LocalModelReceiveProvider` 是受权限限制的 Android ContentProvider。它接受固定资产和 token 的 `content://` 路由，以本机可靠管道接收一次字节流；不接受调用者指定的 URL、路径或模型摘要。 | [LocalModelReceiveProvider.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/LocalModelReceiveProvider.java) |

632 与 634 的 RuntimeInferenceAdapter、EngineInferenceAdapter、LocalModelEngine、WarmProcessSession、LiteRT 两叶、ModelFileVerifier 和 LocalRuntimeConfig 均以完整文件摘要核对。634 的模型接收表增加固定 Gemma 路由；这不等于配置远端模型服务，也不等于 Gemma 已完成真机业务。

普通文本运行时常量为 `llama_cpp`、SDK `0.13.0`、SDK 源码 commit `4049bea75d67e4e4c5b376baba7da3c4f5990c53`。普通 compute 必须显式选择 `npu` 或 `gpu`，没有自动 CPU fallback。独立 CPU 数值诊断与普通模型路由分别记录。见 [LocalRuntimeConfig.java](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src/org/trillionnium/hepta/local/LocalRuntimeConfig.java)。

## Manifest 与权限

[632 AndroidManifest.xml](https://github.com/TrillionniumFoundation/trillionnium-os/blob/64d416813519d21368251afe9d6bd50ff9832d31/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/AndroidManifest.xml) 没有声明 `android.permission.INTERNET`，并设置 `usesCleartextTraffic=false`。634 的对应 Manifest 除版本号/版本名外保持相同内容。

| 精确源码 | 字节数 | SHA-256 |
|---|---:|---|
| 632 AndroidManifest.xml | 4,884 | `e5fac59758ed5b52f1e5aac41ee292368de0d79ab42dee1b69572c8d456fbad5` |
| 634 AndroidManifest.xml | 4,884 | `e331596bc3430b64b95cd22d8ce70fec139f1ec06b8620e8386d212a5fff9d86` |
| RuntimeInferenceAdapter.java | 22,539 | `bc2a7993274d35cd252395d90e9b70a669d71ea667788b3ae6bc21e4ccbd1ae0` |
| LocalModelEngine.java | 144,938 | `24fae847024851a40389ca02d6527a339577e31dfe5f678bc86e384f344b82c9` |
| WarmProcessSession.java | 9,201 | `658f17e77fc363482e78cc5ebf8086c62b0543a747ae2c091786ceab7d2a7657` |

LiteRT 服务 `exported=false`，运行在 `:litert021` 私有进程。模型接收 ContentProvider 虽然导出，但要求 DUMP 权限；其代码只接受同 App UID，或具有 DUMP 的 shell UID 2000。接收表、一次 stream、原 token 和 idle/期限门仍生效。普通模型导入及保存配置还走 App 的既有 UI。

这些权限约束适用于相应 App UID 与组件。它们不是对 root broker、其它 App UID、厂商库或全部不透明 native 二进制的统一网络隔离证明。尤其不能只凭 `usesCleartextTraffic=false` 推断没有 HTTPS，也不能只凭 Hepta 未声明 INTERNET 推断整台手机没有网络活动。

## 源码搜索的范围与结果

对 632 和 634 的完整生产 Java 源分别进行了只读检索，保留原始命令及全部命中。查询包含 HTTP/HTTPS、WebSocket、`java.net`、`javax.net`、OkHttp、URLConnection、HttpClient、Socket、endpoint、API key 和 INTERNET 等关键字。

命中属于下列用途：

- 航司、商城和 Web 证据的固定站点与 origin 校验。
- URI 解析与本机 socket 超时异常。
- 模型来源元数据和 JSON Schema 标识。
- 明确拒绝 INTERNET 权限的本机模型检查。

在这些已读 Java 路径中，没有发现 HTTP/WebSocket LLM client、云模型 API key 配置或将 prompt 发往远端推理服务的实现。搜索不能替代对每个 native SDK 的完整行为审计，也不是网络抓包。

该原检索 stdout 为 **31,827 B / `d0b85090b431c8869d04edf3501d48fceab6bf8f251518894225a031aa2fc8ee`**。检索没有读取个人网络 dump，没有修改防火墙、网络设置或手机应用数据。

## 目标应用联网与本地模型是不同环节

携程需要实际页面、账号状态和航班服务；商城需要实际商品接口。这些由目标 App 或单独的 Web helper 执行。Hepta 的本地模型可以提出搜索、选择页面或读取结果，但无法把登录页或应用返回的数据错误变成已取得的航班/商品事实。

因此，当前携程日历读取拒绝、登录阻挡，以及小米“数据错误，请检查网络是否正常”等结果，都按各自原证据保留。仅凭页面提示，不能把原因确定为 DNS、TLS、特定服务端或手机 UID 被禁网。它们也不构成远端 LLM 被使用的证据。

## 手机本地执行与 HOST 管理

普通任务开始后，Phone App 自己运行 capture → model → parse → dispatch 循环。后台 broker 由 Phone App 从已安装 APK 启动，以抽象本机 socket 与 App 通信并校验 peer 身份。普通 AX 动作直接在 Phone 调用；typed Note 的五个子动作不需要 HOST 为每一步选择业务输入。

现有 C/U 验收工具仍需要 HOST ADB 来建立和复核测试 UI、发一次 Start、观察原确认界面、导出记录和正常释放。需要具体确认的动作仍须由授权人通过原 UI 确认；没有看到或没有点击确认，不是自动授权。

外层 helper 使用 `setsid` 和脱离标准输入的启动方式，不能仅因它最初由 ADB 启动就断言断线必然结束 helper。反过来，本次也没有拔线、HOST 断电、手机重启或进程死亡后的持续运行验收。源码范围内未实现无线 ADB 自动发现、配对或重连；Android 已开启无线调试，不等于本 App 已具备这些功能。

## 本报告不作的业务结论

本报告不增加任何业务 PASS、不把 HOME 覆盖视为业务完成，也不把旧版或其它模型的成功外推到新模型。模型文件 ready、模型可生成 JSON、几何 HOST 资格、实际自动输入、业务目标完成和正常清理分别记录。当前实际结果见同目录 PHONE-RESULTS 与业务事实文件。
