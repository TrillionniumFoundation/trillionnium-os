# 独立构建 Hepta 588 公开源码

本配方使用当前 773 件公开源码、显式配置与 runtime-root，编译全部 550 件生产 Java，并核对完整 2,472 类清单、JAR、应用 DEX、资源和 runtime 载荷。原八步构建器及源码验证器与公开 587 逐字相同；本次已实际运行一次，没有继承旧版构建 PASS。

## 输入与命令

取得与 EXTERNAL-INPUTS.json 完整匹配的合法离线输入：完整 JDK 17.0.21+9、R8/D8、aapt2、zipalign、八个按固定顺序使用的编译库、HOST zipalign 所需 libc++ 以及 94 项既有 runtime 文件。第 95 个 runtime 成员是本仓的授权 synthetic 文本语料；按 APK 相对路径放入 runtime-root。

73 件 native 中，72 件与 owner 的 586 源码父版本相同，文本 worker 是实际 588 重编产物：118,472 字节，SHA256 `1d70128e80f1a40c7a61cdf3f40e32a3bdcf94b837b34b48df22f3f78fe9159f`。不要给当前锁填入旧 worker。

将 CONFIG.example.json 复制到源码树外并填写每项绝对路径。输出目录必须不存在，也不能位于源码目录内。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public588-build

八步为 javac、D8、aapt compile、aapt link、zipalign、alignment check、badging 和 permissions。构建器前后核对全部锁定输入，不下载、不签名、不安装、不访问手机，不执行模型或 APK 内的维护库。

## 公开与私有产物

全部生产 Java 与 owner 逐字一致；预期类清单、应用 DEX 和资源来自本次完整 588 构建。以下公开差异逐项保留：

- 私有 benchmark corpus 换成授权的 1,060 字节 synthetic corpus，SHA256 `d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8`；私有 corpus/gold 不分发。
- 三件历史 LiteRT 私有资格 assets 不进入公开包。
- build identity 使用公开投影源码和 synthetic corpus 的实际哈希。
- 历史 native producer 保留已审阅的路径参数化适配，不分发私人主机路径。

公开 unsigned APK 的整包哈希因此不等于 owner unsigned 或原证书签名 APK。PUBLIC-BUILD-COMPARISON.json 逐成员记录差异。

## 本次实际结果

八步全部 exit 0。完整 JAR 为 7,334,771 字节，SHA256 `81339d74982e20ec456db636ae14375ab6605e483eb3e02bd29b01e937899c90`，与 owner 整文件相同。2,472 类、应用及依赖 DEX、三项资源和 94 项共用 runtime 一致；73 native 成员全部等于实际 588 owner。

公开 unsigned 为 80,128,981 字节，SHA256 `9eb618b001117aa5853f9239bfb8cd2fba2074312224233000ad9990bbd5d357`。私有包 103 项、公开包 100 项，98 项共用成员相同；三项私有资产被排除，两个不同成员仅为 build identity 和 synthetic corpus。javac 保留 349 字节 deprecated/unchecked 提示，其余步骤 stderr 为空。

## Native 输入与测试边界

source/native/local-text-runtime-pins.json 锁定的 40 件输入源码均已包含且与 owner 逐字相同；当前 force 实现是 owned-leader-force.inc。锁内原 native build receipt 的相对路径仅为来源标签，私有原始日志不公开。八步配方打包锁定的 native 字节，没有声称在公开步骤重编全部 NDK/vendor SDK。[历史可选 native producer](build/MINI47-PRODUCER.md)

旧 587 专用 direct-force 测试不适用于 588 的 leader-force 接口，当前投影移除该子目录。其余公开历史 authored 测试源保留版本边界；原 source/native/tests/test_warm_runtime.py 取实际 588 字节。公开构建没有重跑业务 HOST 测试。[测试说明](tests/README.md)

实际安装的是 owner 原证书签名包；本公开 unsigned 未签名、未安装。安装、Notes 业务、完整模型收尾原件、独立取消、基准与性能分别记录。[当前状态](STATUS.json)
