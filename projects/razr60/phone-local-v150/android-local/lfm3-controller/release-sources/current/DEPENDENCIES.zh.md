# 554 独立构建与运行依赖

本目录是554应用源码及独立构建配方。普通手机使用、公开源码重建和 HOST 验收是三种不同环境。

| 用途 | 必要内容 |
| --- | --- |
| 普通手机使用 | 已签名安装的 APK、所选完整模型、原系统权限及工作资料应用/账号 |
| 独立公开应用构建 | 本目录717个文本源码、构建脚本及锁；完整JDK和5个工具入口；8个有序编译库；92个runtime文件 |
| 可选 HOST 验收 | 独立控制器/监督器、当前helper和准确运行绑定；不属于普通手机每步推理依赖 |
| 历史构建审计 | 原canonical输入、资格、签名与安装证明；不要求公开重建者取得整套旧实验树 |

公开 `build/build_public.py` 仅读取当前源码、显式 config 与 runtime-root。它不读取旧535 donor APK、旧生产JAR、旧Q或私有设备记录。当前554公开配方已用同一350件离线输入实际独立重建通过。全部2,380类与完整JAR、主应用与依赖DEX、资源、92件runtime及公开build identity均符合锁；原件见 [PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json)。原始548和552重建保持历史标签。公开构建不读取旧生产树、JAR或资格记录。

## 输入规模与完整性

- 公共源码717件，其中530件生产Java；实际应用class 2,380件。
- 92件runtime共181,802,395 B，含71个native成员（67个lib成员、4个LiteRT asset库）。
- 8个编译库共29,789,914 B。
- 5个被锁定的工具文件共24,026,641 B；该数不包含完整JDK其余文件、操作系统依赖或模型。

所有逐文件大小与SHA以[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json)为准。runtime已经进入APK；runtime-root是重建输入，不能再次算作手机额外模型内存。权重大小、磁盘分配块、系统内存差与进程峰值也是不同口径。

## 已整理的离线输入

本次547交付已另行整理一套独立离线构建输入：92件runtime、8个编译库、完整JDK和3个独立工具，共349个普通文件、568,240,555 B；JDK内还保留208个指向目录内部的相对符号链接。固定输入均按原锁匹配，新配置只指向这套目录，旧版本树中的路径仅作为私有来源记录。

上述349件是原547输入整理记录。548实际构建发现并精确补齐HOST zipalign依赖的 `lib64/libc++.so`，新增1,058,992 B；当前独立执行闭包为350个普通文件、569,299,547 B。补件与原受控输入逐字一致，原349件清单仍作为历史记录保留。这是HOST动态库，不计入App的71个native成员或8个编译库。

整理过程没有下载、模型权重、签名凭据或手机操作。使用补齐后的同一套输入，548和552公开配方都已实际独立构建通过；本版554也已沿原配方实际独立构建通过。它解决应用重建对旧实验目录的依赖，但不是任意操作系统环境的可运行保证。公开Git目录不分发这些二进制，使用者仍需依法取得准确输入，不能把“已有一套离线输入”理解成任意新环境自动具备依赖。

## JDK和编译工具

需要完整 `jdk-17.0.21+9` 及R8 8.7.18、aapt2和zipalign。java/javac两个启动文件不能代替其模块、VM和配套文件。配置文件明确映射各工具路径；构建器逐个核锁。五个工具SHA不是整个操作系统或完整JDK发行包的证明。

使用依法提供且精确匹配锁值的离线输入，或自行取得相同内容。不能用“相同主版本”或最新工具替换后仍声称当前逐字复现。此目录没有自动网络下载，也没有伪造上游下载地址。

## 八个有序编译库

编译顺序固定为：

1. json-20240303.jar
2. android.jar
3. kotlin-stdlib-2.1.0.jar
4. annotations-23.0.0.jar
5. onnxruntime-android-1.21.1.jar
6. compile-only-window-infos.jar
7. ocr-dex-derived-host-only.jar
8. opencv-dex-derived-host-only.jar

后三件是固定声明/派生输入，大小分别1,477、9,651、102,121 B。目前证明的是保留输入的同字节来源，不能假装其名称对应可直接下载的Maven工件。它们只供HOST编译，不替代APK中的OCR/OpenCV实现。缺少准确输入时应报告构建前提不满足。

## Runtime与native源码

runtime-root使用APK相对路径。除了71个.so，还包含依赖DEX、OCR ONNX/配置、LiteRT module/manifest及内置数据/许可证。构建器逐件核对并只打包锁内成员；主应用DEX、manifest、resources及build identity不能由runtime目录替换。

native源码和许可证随源码投影保留，但此APK配方沿用固定native字节，不重编每个上游依赖。NDK及所有native上游源的全源码复现，与当前Java/DEX/资源和APK重建是不同范围。模型权重和私有签名密钥均不是公开编译输入。

输出是unsigned diagnostic APK，aapt显式使用`--debug-mode`。它包含公开build identity并排除私有资格资产；即使类/DEX/资源相同，也不能称为同证书签包的字节复制。

## 可选helper的独立前提

[acceptance-helper](acceptance-helper/README.md)提供6件实际donor方法、链接声明和DEX组合源码，未重建原helper全部Java。其外部输入还包括10个DEX工具库及准确baseline：

- baseline：109,736 B / `310da171a5904e82aa8647f28936e38bef647f70edb647b70060073bc72dc576`。
- 规定输出：111,940 B / `c418464c4b9ed7ac55c9d444ca6428c0e7a3cc22bb05a238d6ea447cc377a489`。

缺少baseline时不能仅凭六源宣称可重建。普通手机GUI不需要此HOST helper；它也不能成为应用构建的隐藏旧目录依赖。

## 最终整理边界

应用源码、离线构建输入、模型与私有验收证据应分别保存。正式运行控制器的固定引用和canonical历史审计读取链必须在删除前独立核对。某文件不被public recipe读取，不等于它不再被现有控制器或证据核验器引用。

本源码包不授权清理任何旧目录，不把准备好的依赖锁写成新业务或硬件通过。实际安装、业务和模型比较的范围见[VALIDATION.md](VALIDATION.md)；模型研究集中在[MODELS.zh.md](MODELS.zh.md)。
