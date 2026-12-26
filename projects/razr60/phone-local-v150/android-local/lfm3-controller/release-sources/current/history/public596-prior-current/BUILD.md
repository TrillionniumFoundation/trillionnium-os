# 独立构建 Hepta 591 公开源码

> 历史快照：591 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

本目录包含 780 件公开文本源码和全部 551 件生产 Java；Java 与完整 591 owner 源逐字相同。独立重建产生完全相同的 7,345,799 B JAR 与 2,474 个类。[来源](SOURCE-PROVENANCE.json)

## 固定输入与八步构建

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 固定 JDK 工具、八个有序编译依赖、完整类清单、实际 DEX/资源及 96 项 runtime 输入。复制 [CONFIG.example.json](https://github.com/TrillionniumFoundation/trillionnium-os/blob/1bd40a3c7ef250997faeea7ca8109a3bb881320f/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/CONFIG.example.json) 到源码树外，填写匹配 bytes/SHA 的 JDK 17.0.21+9、R8/D8、aapt2、zipalign 和编译依赖。HOST zipalign 的 libc++ 也必须符合锁定来源。

runtime-root 的 96 项中，95 项沿实际 owner 原字节，1 项是本仓 1,060 B synthetic corpus。74 个 native 成员由 70 个 lib 和 4 个资产组成；没有模型权重。输出目录必须尚不存在并位于源码树外。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public591-build
```

八步仍为 javac、D8、aapt compile、aapt link、zipalign、alignment、badging、permissions。此次 builder 在原逐类相等门后增加完整 JAR bytes/SHA 相等断言，纠正 EXTERNAL-INPUTS 旧描述性 owner 引用；不改变编译参数、成员检查或签名权限。原 589 报告保留。本构建器不下载、不签名、不安装、不调用模型。

## 实际完成的结果

八步全部退出 0。完整 JAR 为 7,345,799 B，SHA256 `a89d654f572ff914ebb8363605b0345041723cbe615175824e9e8d4f2e508cd1`，与正式 591 整文件相同；应用 DEX、依赖 DEX、Manifest、资源和全部 native 成员相同。javac 344 B 提示保留，其他七步 stderr 为空。[完整结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/1bd40a3c7ef250997faeea7ca8109a3bb881320f/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT591.json)

公开 unsigned 为 80,151,183 B，SHA256 `9fb71e4ab3412a694e2f8043d015edfc533934dd1a1a601bd4ea18fa20b00473`，未签装。owner 与公开包的两个预期不同成员为 build identity 和 corpus，三个历史私有 LiteRT qualification assets 排除；精确计数见 [成员比较](https://github.com/TrillionniumFoundation/trillionnium-os/blob/1bd40a3c7ef250997faeea7ca8109a3bb881320f/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON591.json)。公开 APK 不冒充私有签名 APK。

## Native 来源与可重复配方

App 公开构建只打包锁定二进制，没有重复运行 NDK。591 相对 589 保留 72 件 native，替换 text 与 VLM 两 worker，无新增、无 SDK/vendor 升级。独立 force helper 沿 589 原字节。

text 的实际编译入口位于 [nonwarm-owned-cancel](source/native/runtime-candidates/nonwarm-owned-cancel/BUILD_ANDROID.py)，VLM 的入口位于 [vlm-terminal-exit](source/native/runtime-candidates/vlm-terminal-exit/BUILD_ANDROID.py)。配套 REBUILD-RECIPE.json 保留原 argv、工具和输入 pins，并参数化 HOST 本机审计路径；不把后写的配方冒充原执行记录。VLM 公共 SOURCE.json 固定实际编译所需的 40 个 native/vendor 源文件；完整 owner 的原来源清单摘要另外保留，不将两个范围误称相同。SDK、NDK、vendor 二进制仍为显式外部材料，必须满足锁定身份。

[当前 Native 来源](https://github.com/TrillionniumFoundation/trillionnium-os/blob/1bd40a3c7ef250997faeea7ca8109a3bb881320f/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/NATIVE-PROVENANCE.json) 分开当前 589→591 的两次替换和旧 586/588→589 历史。历史维护源码和被动 helper 保留，不构成执行维护或删除授权。

## 取消回归的公开入口

三份原 authored HOST fixture 与 [RUN_FULL_JAR.py](source/tests/nonwarm-owned-cancel/RUN_FULL_JAR.py) 已公开，未修改任何原断言。入口接 `--inputs <JSON> --inputs-sha <SHA256>`；输入 schema 为 `hepta.nonwarm591.full-jar-qualification-inputs.v1`，固定完整 JAR、完整构建结果、编译输入、源码清单和三份 harness。完整输入与输出必须分开，输出只允许三个 fixture family，不生成 production overlay。

也可针对本次已复现的完整 JAR，用同一锁定 JDK 和八个依赖直接运行三个 harness。先将 `JAR`、`DEPS`（按 EXTERNAL-INPUTS.compiler_order）、`JAVAC`、`JAVA` 与空的 `TEST_OUT` 设置为实际绝对路径：

```sh
mkdir -p "$TEST_OUT/classes" "$TEST_OUT/empty-source"
"$JAVAC" -source 8 -target 8 -proc:none -implicit:none -sourcepath "$TEST_OUT/empty-source" -encoding UTF-8 -cp "$JAR:$DEPS" -d "$TEST_OUT/classes" source/tests/nonwarm-owned-cancel/org/trillionnium/hepta/local/*.java
"$JAVA" -cp "$TEST_OUT/classes:$JAR:$DEPS" org.trillionnium.hepta.local.NonwarmOwnedCancellationHost "$JAR" "$JAR" /usr/bin/python3
"$JAVA" -cp "$TEST_OUT/classes:$JAR:$DEPS" org.trillionnium.hepta.local.OwnedWorkerForceHost
"$JAVA" -cp "$TEST_OUT/classes:$JAR:$DEPS" org.trillionnium.hepta.local.NonwarmLateHelperHost "$JAR" /usr/bin/python3
```

正式 591 原资格中的三组分别为 21/82、9/56、1/16，共 31 cases / 154 checks。它们含受控 HOST 子进程，不调用 Android native force，不构成手机 Stop 验收。本公开重建没有再跑这些测试。

## 当前安装边界

591 已唯一签名，尚未完成手机安装；手机原 589 的真实业务和失败保留。32 请求比较、591 改动路径的手机回归、Sico 两资产与视觉推理、断 USB / 锁屏均不由本公开构建证明。旧无后缀、588、589 的构建报告不改写；本次结果只在 591 文件中。
