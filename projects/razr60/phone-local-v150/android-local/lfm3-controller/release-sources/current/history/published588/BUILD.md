# 独立构建 Hepta 588 公开源码

> 历史快照：588 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

本目录以实际 586 为 owner 源码父本，并保留 Git `2e5d8c6e4ef697497117434eb6eefdf2c34a5174` 的日历修复。当前 755 件公开源码包含全部 550 件生产 Java，对应完整 588 owner 构建的 2,472 类。所有生产 Java 和完整 JAR 已逐字比较，不以少量 overlay 类代替完整包。

## 固定输入与命令

[EXTERNAL-INPUTS.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/EXTERNAL-INPUTS.json) 已绑定实际 588 应用 DEX、资源、完整类清单和 native 字节，`complete_owner_build_bound=true`。原公开构建器与源码验证器保持原字节。准备与清单完全匹配的完整 JDK 17.0.21+9、R8/D8、aapt2、zipalign、八个有序编译库及 HOST zipalign 依赖；相同版本名称不能替代 bytes/SHA 一致性。

runtime-root 包含 95 件输入：94 件与当前 owner 相同，另 1 件为本仓 1,060 B synthetic corpus。73 个 native 成员包含 69 个 lib 与 4 个资产；相对实际 586 保留 72 件，只替换 runner。Mini47 两 helper 保留，其来源和维护准入另列，不能记成本轮新增或已执行。

将 [CONFIG.example.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/CONFIG.example.json) 复制到树外并填写合法离线输入路径。输出必须是尚不存在且位于源码树外的目录。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public588-build

八步保持 javac、D8、aapt compile、aapt link、zipalign、alignment check、badging、permissions。前后核对完整源码及输入；构建不下载、不签名、不安装、不运行手机模型或被动维护库。源码验证子结果的 `apk_built=false` 只描述该第一阶段；顶层独立构建结果已包含实际 unsigned APK。

## 实际结果

本版原八步已独立运行一次，全部退出 0。完整 JAR 为 7,334,771 B，SHA256 `81339d74982e20ec456db636ae14375ab6605e483eb3e02bd29b01e937899c90`，与 owner 整文件相同。应用与依赖 DEX、Manifest 和两项资源、94 件共用 runtime 全部相同。javac 的 360 B 原提示保留，不能把各层都写成 stderr 为零。

公开 unsigned 为 80,128,185 B，SHA256 `d56f1bc70118833c655b967c0e0d056c24253b11facc965cd1b8b5df0f2a444e`；它未签名、未安装。[原小结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT588.json) · [完整成员比较摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON588.json)

## 公开与私有产物

私有 owner 包 103 项，公开包 100 项；98 项共同成员全同。两个变化恰为 build identity 与授权 synthetic corpus，三件历史私有 LiteRT qualification assets 排除。私有 corpus、gold、设备身份、任务日志、密钥和内部 HOST 路径不进入公开树。公开 APK 整包不等于 owner unsigned 或实际签名包。

当前 runner 的第一方 C/include 与 runtime pins 对应实际 588；原 native Android 编译结果按散列保留。此 App 配方直接消费锁定的 73 件二进制，不重新执行 NDK 或重建第三方 SDK。Mini47 的可选 producer 仍是原已审路径参数化版本，其十个原函数不变；外部 NDK/恢复回执要求见 [原说明](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/build/MINI47-PRODUCER.md)。

runtime pins 中的相对 provenance 引用指向原 owner 构建记录。原大记录和 native 二进制不在本仓；[NATIVE-PROVENANCE.json](NATIVE-PROVENANCE.json) 提供对应 bytes/SHA 与边界，不宣称完全无外部材料的 native 自足构建。

## 测试与版本界线

[HOST-QUALIFICATION588.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/HOST-QUALIFICATION588.json) 列真实完整 588 JAR 的已完成受影响资格；本次公开构建没有重跑业务套件。公开日历 fixture 只改两个反射私有名，原断言和案例不变；其 [复现入口](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/tests/calendar-final-child-read/README.md) 使用完整 588 JAR，但同伴原 22/239 结果仍属于历史候选，未改标签。

实际私有 588 已签名、保数据安装成功，见 [安装事实](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/INSTALLATION588-FACTS.json)。公开构建、owner 签装和新版本业务分别验收；当前 588 业务、手机关闭路径、日历收敛及断线体验仍待实测。

## 保留的历史结果

原 `PUBLIC-BUILD-RESULT.json` 与 `PUBLIC-BUILD-COMPARISON.json` 继续对应未修补 586。原日历候选的 `CALENDAR-FINAL-CHILD-HOST-SUMMARY.json`、六跨度 source patch 和 operations 也保留。其完整文字保存在 [历史快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8e454ab50b0f0c03f111da7be0f54d2a46128c13/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/history/published586-calendar-candidate/README-history.md)；复现旧结果应使用对应固定 Git 提交的完整树，不能混用当前源码和旧 DEX pin。
