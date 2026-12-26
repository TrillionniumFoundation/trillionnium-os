# Hepta 581 revision 3 的构建与运行依赖

> 历史摘录：本目录是 581 revision 3 的部分归档，包含原 579 手机记录，并非可独立重建的完整目录。本页的配置、版本和验收结论只描述当时状态；另存的研究及辅助说明已标明归档版本。

本目录保留最终源码、显式依赖锁和独立重建方法。完整生产构建、HOST资格及独立公开重建已通过；签名、安装和业务状态分别以 [STATUS.json](STATUS.json) 为准。

| 用途 | 必要内容 |
| --- | --- |
| 手机普通使用 | 已安装的签名 APK、选定模型的完整文件、现有系统权限及工作资料应用/账号 |
| 公开源码重建 | 744件文本源码，其中543件Java；完整JDK、5个工具入口、8个编译库和94个runtime文件 |
| 可选HOST验收 | 已绑定实际安装身份的控制器、监督器和helper |
| 历史审计 | 脱敏事实、原始资格及安装记录；这些与普通手机每步推理的依赖不同 |

公开配方只读取当前源码、显式config与runtime-root。本次581公开独立重建实际一次通过原八步；完整JAR、2,442类、DEX、资源及94项runtime均与owner逐字相等，详见PUBLIC-BUILD-RESULT.json及PUBLIC-BUILD-COMPARISON.json。它不读取旧生产树、donor APK/JAR、模型、私有资格或签名密钥。[构建结果](PUBLIC-BUILD-RESULT.json)

## 离线输入

现有完整离线构建输入包含350个普通文件、569,299,547字节，以及完整JDK内部的208个相对符号链接。350件是349件初始输入加HOST zipalign所需的1,058,992字节 `lib64/libc++.so`。该HOST库不计入App的73个native成员。

94件runtime合计181,900,531字节，8个编译库合计29,789,914字节；5个锁定工具文件合计24,026,641字节，后者不包含完整JDK的其它文件。逐文件值以 `EXTERNAL-INPUTS.json`（这份 581 revision 3 精确锁文件未随本归档保留，不能由其他版本同名文件替代；现存来源记录见 [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json)） 为准。runtime已经进入APK，重建目录的大小不能再计为手机额外模型内存。

需要完整JDK17.0.21+9、R8/D8 8.7.18、aapt2和zipalign；相同主版本或两个Java启动程序不能替代完整锁定输入。Git不分发这些二进制，重建者须取得合法且匹配锁值的输入。

## 八个有序编译库

1. json-20240303.jar
2. android.jar
3. kotlin-stdlib-2.1.0.jar
4. annotations-23.0.0.jar
5. onnxruntime-android-1.21.1.jar
6. compile-only-window-infos.jar
7. ocr-dex-derived-host-only.jar
8. opencv-dex-derived-host-only.jar

后三件是固定声明或派生的编译输入，大小为1,477、9,651、102,121字节；其名称不表示可直接下载的Maven工件，也不替代APK中的OCR/OpenCV实现。HOST测试涉及Android JSON语义时须使用对应Android实现，不能以桌面JSONObject的null处理推定设备行为。

## Runtime、native与helper

runtime-root使用APK相对路径，包含73个.so、依赖DEX、OCR配置/ONNX、LiteRT模块及许可证数据。构建器只打包锁内成员；runtime目录不能替换主应用DEX、manifest、resources或build identity。

本配方打包固定native字节；从NDK和所有上游源重编每个native库属于另一范围。公开输出是unsigned diagnostic APK，使用公开build identity并排除三件私有资格资产，与签名owner包分别记账。

可选 [acceptance-helper（586 归档辅助说明）](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/acceptance-helper/README.md) 仍需其固定baseline和十个DEX工具库。六件组合源码不等于原helper全部Java。普通手机GUI运行不依赖HOST验收helper。

## 保留与清理

最终运行、独立重建、签名支持和原始验收记录的引用须在清理前分别核对。某文件不被公开配方读取，并不代表现行控制器不再引用它。

当前默认Qwen的完整资产必须保留。候选权重只有在确认未选中、无活动请求或文件映射、且不属于最终保留集合后，才能按精确清单退休。模型权重、APK native、构建输入和小型历史记录属于不同对象。任何清理结果均区分逻辑大小、实际分配块与文件系统净可用空间变化；库存大小本身不计为已释放空间。

## 581的两项额外被动native输入

原350件离线输入保持；增加两件固定native可执行文件，共98,136字节，构成352件显式闭包。旧71项native逐字保留，新2项只作为固定载荷打包；本次没有执行或重新编译它们。7件C/H实现与owner逐字一致，历史producer仅把私有路径/本地作业标记换为显式外部配置，全部原函数及编译参数不变。详见NATIVE-PROVENANCE.json与build/MINI47-PRODUCER.md。
