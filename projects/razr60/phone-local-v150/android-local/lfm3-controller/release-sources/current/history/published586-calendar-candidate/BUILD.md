# 构建范围：日历源码候选与已安装 586

> 历史快照：586 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

当前源码比已安装 586 多出 `GeneralAppObservation` 的六跨度修复。其完整 550 Java / 2,471 类 JAR 已在原 HOST 构建中产生并通过 22 cases / 239 checks；当前没有新的 DEX、APK、签名或安装。此次公开提交没有执行新构建或新测试。

`PUBLIC-SOURCE-MANIFEST.json`、`EXPECTED-APPLICATION-CLASSES.json`、`EXPECTED-PUBLIC-BUILD-IDENTITY.json` 对应当前源码候选。全类清单来自已验证的完整候选 JAR；不是从旧 JAR 加入少数覆盖类。`EXTERNAL-INPUTS.json` 的工具、八库顺序、runtime 和资源不变，`complete_owner_build_bound=false` 会让原完整 APK 构建器在构建之前拒绝。保留的旧 DEX pin 只作安装基线记录，不能证明候选 DEX。

要复现当前完整 Java JAR 及三份固定 HOST fixture，使用 [tests/calendar-final-child-read/README.md](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/tests/calendar-final-child-read/README.md) 中的命令。该命令只编译全部生产 Java、建立完整 JAR，再单独编译 fixture；不调用 D8、签名器、Phone 或安装程序。外部输入仍按原锁定 bytes/SHA 校验，生产类来源和完整类清单必须匹配。

## 原完整 APK 配方的历史范围

下面原八步配方和结果对应提交 [`406bb5ce05ea2bb91fe62f06ecf730066077841b`](https://github.com/TrillionniumFoundation/trillionnium-os/tree/406bb5ce05ea2bb91fe62f06ecf730066077841b/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current) 的未修补 586。需要重现这份已完成的 APK 构建时，应使用该固定提交的整个 `current` 树，不能把新源码与旧 DEX 预期混搭。原 `PUBLIC-BUILD-RESULT.json`、`PUBLIC-BUILD-COMPARISON.json` 未改写。

# 独立构建 Hepta 586 公开源码

本配方读取当前 752 件公开源码、显式配置和 runtime-root，编译全部 550 件生产 Java，并检查完整 2,471 类清单、JAR、应用 DEX、资源和 runtime 载荷。原八步构建器及源码验证器与已公开 581 版本逐字相同；本次必须产生独立 586 结果，不能继承 581 的构建 PASS。

## 输入与命令

先取得合法且与 EXTERNAL-INPUTS.json 完整匹配的离线输入：完整 JDK 17.0.21+9、R8/D8、aapt2、zipalign、八个有序编译库、HOST zipalign 所需 libc++，以及 94 个既有 runtime 文件。73 个 native 成员不变。第 95 个 runtime 成员是本仓已授权的 synthetic 文本语料，由 source/assets/local-tool-benchmark/corpus.json 提供；将其按相同 APK 相对路径放入 runtime-root。它不是新增的二进制或外部下载。

将 CONFIG.example.json 复制到源码树外，填写每项绝对路径。输出目录必须不存在，且不能在源码目录内。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public586-build

原八步为 javac、D8、aapt compile、aapt link、zipalign、alignment check、badging 和 permissions。构建器在前后核对全部源码与输入哈希，不下载、不签名、不安装、不访问手机，也不执行 APK 内的被动维护库。8 个编译库的顺序及其 SHA 固定；相同工具主版本不能替代匹配的完整输入。

## 公开与私有产物的边界

生产 Java 编译内容完全相同；预期类清单、应用 DEX 和资源来自本次完整 586 owner 构建。公共 runtime 的 94 个既有成员与 owner 相同，第 95 个 benchmark asset 使用独立公开内容。以下差异必须逐项存在：

- 私有 benchmark corpus 替换为 1,060 字节的授权 synthetic corpus，SHA256 为 d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8。
- 三件历史私有 LiteRT qualification assets 不进入公开包。
- build identity 对应本公开源码投影，包含公共 producer 和 synthetic corpus 的实际哈希。

因此公开 APK 的整包哈希不等于私有 unsigned APK 或签名 APK。PUBLIC-BUILD-COMPARISON.json 记录逐成员差异及所有共用载荷；PUBLIC-BUILD-RESULT.json 保留小型构建事实，原始大日志留在 HOST。

public source 中的 native producer 是已审的配置参数化版本，十个原函数和编译命令不变。App 配方只打包外部锁定的 native 字节；没有声称从 NDK 重建全部 native SDK。[可选 native producer](https://github.com/TrillionniumFoundation/trillionnium-os/blob/2e5d8c6e4ef697497117434eb6eefdf2c34a5174/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/build/MINI47-PRODUCER.md)

## HOST 测试与真机

tests/ 提供本轮相关的原有 HOST 测试源码和调用说明。可公开的 authored 平台对象与私有现场 fixture 分开；现场活动 dump、设备身份、截图、AX 和 gold 不发布。测试类独立编译，生产类必须来自完整 586 JAR；本轮公开构建不重跑已完成的业务 HOST 测试。

构建成功不等于签名、安装、业务、清理或并发体验通过。当前状态与历史记录分别见 STATUS.json 和 VALIDATION.md。

## 本次实际构建出口

本版原八步已实际独立运行一次且全部 exit 0。完整 JAR 为 7,328,757 字节，SHA256 5d87b50e495050421480e5935766b0facdbe6d1e935cd5a497b8ce8e4d0471d0，与 owner 整文件相同。2,471 类、应用 DEX、三项资源与 94 项共用 runtime 全部逐字相等。public unsigned 为 80,119,710 字节，SHA256 5d77e3bb36cfc05cb980c350cba3655c42a9e89086cca579a3be0529fc171bb5。

私有包 103 项、公开包 100 项；98 项共用成员相等，三件私有 qualification asset 被排除，两个变化成员恰为 build identity 与授权 synthetic corpus。javac 保留 349 字节的原 deprecated/unchecked 提示，全部命令退出码为 0。没有重跑业务 HOST 测试或调用 Phone；此结果不是安装或 32 请求基准成功。
