# Hepta 586 的构建与运行依赖

公开源码共 752 件文本，其中 550 件生产 Java；完整 owner 源集为 1,892 件。独立公开构建使用原八步配方，当前实际结果以 PUBLIC-BUILD-RESULT.json 为准。手机签名、安装和业务验收分别记账。

| 用途 | 必要内容 |
| --- | --- |
| 手机原生使用 | 签名 APK、所选模型完整文件、已有 Root/无障碍能力、工作资料中的应用与所需账号 |
| 公开离线重建 | 完整锁定 JDK、5 个工具入口、8 个编译库、HOST libc++、95 个 runtime 成员 |
| HOST 自动验收 | 针对实际安装身份发布的 controller/supervisor/helper；这是测试控制页依赖 |
| 历史审计 | 分版本脱敏事实与原始私有证据；不能用历史配置或旧收据替代当前准入 |

## 离线闭包

原 350 件显式工具/编译/runtime 普通文件加上两项被动 native，形成 352 件既有外部输入闭包。完整 JDK 包含其原相对符号链接，不能只复制两个启动程序。第 95 个 runtime 成员是本仓的 1,060 字节 synthetic corpus；它是公开文本，而非第 353 件下载的二进制输入。

runtime 合计 181,901,591 字节，包括 73 个 native 成员、依赖 DEX、OCR/ONNX、LiteRT 模块、许可证和 synthetic corpus。原 94 个成员合计 181,900,531 字节保持逐字一致；不把构建目录再计为手机额外模型内存。逐成员值见 EXTERNAL-INPUTS.json。

八个编译库依次为 json-20240303.jar、android.jar、kotlin-stdlib-2.1.0.jar、annotations-23.0.0.jar、onnxruntime-android-1.21.1.jar、compile-only-window-infos.jar、ocr-dex-derived-host-only.jar、opencv-dex-derived-host-only.jar。后三件是固定声明或派生编译输入，不应按名字猜作通用 Maven 下载件；Android JSON 行为也不能以桌面实现推定。

## 本地模型与服务

当前推荐配置沿已验证的 Qwen3.5-4B Q4_0、Hexagon NPU、8192 上下文及 4 个 CPU 侧线程。文件缺失时 UI 和运行前检查会拒绝，不应通过改标签绕过。模型权重不在 Git 或公开 runtime 包中；其它模型与当前选中模型的保留/退休必须用最新完整库存、占用与配置证明。

App 的业务线程、Root 启动的本地 broker 和模型 worker 属于手机运行路径。HOST outer helper 只提供自动验收控制页，不能替代 App 业务虚拟显示的生命周期。实现不等于拔 USB、后台长期存活、重启后自动恢复或无资源影响已经真机通过。

## native 与可选工具

73 个 native 成员中含两项固定的被动维护执行文件；本次只核字节和打包，不运行维护。其七件 C/H 源码与 owner 相同，公共 producer 保留十个原函数，HOST 路径通过显式配置传入。详见 NATIVE-PROVENANCE.json 及 build/MINI47-PRODUCER.md。

acceptance-helper/ 保留原有兼容来源和依赖要求，不代表已发布适用于 586 的 Phone controller。新的 controller、实际安装身份、签名与业务结果必须单独绑定；源码构建不产生这些权限。

## 保留与清理

源码、编译依赖、native SDK、模型、历史证据和实际运行文件属于不同对象。某项不被公开配方读取，不代表当前控制器不再引用。公开历史清理事实保持原版本；当前候选与逻辑大小不得当作已经释放的空间。
