# 独立构建 Hepta 589 公开源码

> 历史快照：589 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

本目录包含 765 件公开文本源码和全部 551 件生产 Java；生产 Java 与完整 589 owner 源逐字相同。完整 JAR 的 2,473 个类通过全域字节比较。[来源](SOURCE-PROVENANCE.json)

## 固定输入与原八步

[EXTERNAL-INPUTS.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/EXTERNAL-INPUTS.json) 绑定当前完整类清单、实际 DEX/资源、JDK 工具、八个有序编译依赖和 native 输入。复制 [CONFIG.example.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/CONFIG.example.json) 到源码树外，填入与锁定 bytes/SHA 一致的完整 JDK 17.0.21+9、R8/D8、aapt2、zipalign 及其 HOST 依赖。仅名称或版本相同不够。

runtime-root 包含 96 件输入：95 件与 owner 相同，另 1 件为本仓的 1,060 B synthetic corpus。74 个 native 成员含 70 个 lib 和 4 个资产。输出须是尚不存在、位于源码树外的绝对目录。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public589-build
```

原八步为 javac、D8、aapt compile、aapt link、zipalign、alignment check、badging、permissions。此次 builder 只把固定 native 数量门由 73/69 改为 74/70，源码验证器不变；其它编译、完整输入、成员和拒绝门保持。构建器不下载、不签名、不安装或运行模型。

## 已经执行的独立结果

本次原八步唯一执行，全部退出 0。完整 JAR 为 7,337,661 B，SHA256 `033047a6f73ce1505187616492b95067d1acec022e2d7e7970fd022ba910938c`，与正式 589 整文件相同。应用及依赖 DEX、Manifest/资源和所有锁定 native 成员相同。javac 的 344 B 提示保留；外层 stderr 0 不能替代各子步骤的原日志。

公开 unsigned 为 80,139,325 B，SHA256 `84cfa3c3f1b4d5b7dc971a393b0d33bb2274bb6ffb6089cc729e5a90a9abb04b`，未签名、未安装。[原结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT589.json) · [逐成员摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON589.json)

私有 owner 包有 104 项，公开包有 101 项；99 个共同成员完全相同。两项变化是 build identity 与授权 synthetic corpus，三件历史私有 LiteRT qualification assets 排除。ZIP 容器及这些明确成员差异意味着公开 APK 不是 owner APK 的整包复制。

## Native 配方与外部材料

本次 App 构建消费已锁定的 74 件 native 二进制，没有运行 NDK。当前 72 件保留、runner 一件替换、独立 force 一件新增；完整 pins 见 [NATIVE-PROVENANCE.json](NATIVE-PROVENANCE.json)。

两份新 native REBUILD-RECIPE.json 是从已经完成的原编译/strip argv 与输入推导的可审阅配方。公开版本去掉本机审计路径，并用显式 RUNTIME_ROOT 参数表示三个原 vendor 库目录；不宣称后来落盘的配方脚本就是原已执行命令。SDK、NDK、vendor 二进制仍是显式外部材料，版本及字节必须匹配。历史 Mini47 可选 producer 的路径参数化及十个原函数保持，见 [原说明](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/build/MINI47-PRODUCER.md)；被动打包不能视为维护删除准入。

历史 `native/owned-leader-force.inc` 作为同伴 588 的公开来源保留，当前 589 的两个 native 产物不消费它。不要将它与新的 owned-force 配方混编。

## 回归和历史

[tests/worker-shutdown](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/tests/worker-shutdown/README.md) 公开三份原 authored HOST fixture，可在单独测试输出中针对完整 JAR 运行；[日历入口](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b23a584da20c7b920765f4ca5919ec273c12d37e/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/tests/calendar-final-child-read/README.md) 恢复与当前生产类相配的原 fixture 私有名。不要把测试 carrier 打包到 App，不使用 production overlay。

本次公开构建没有再跑这些业务测试。历史 `PUBLIC-BUILD-RESULT.json` / `PUBLIC-BUILD-COMPARISON.json` 继续对应原 586；带 588 后缀的报告也原样保留。当前结果只在带 589 后缀的文件中。手机最新观察为 588，已签名 589 的保数据升级、业务回归、warm 退出和 32 请求比较仍待执行。
