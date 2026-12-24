# 重建 557 的公开源码

对应 0.557.0-local-bg-litert。公开投影 725 文件，包含全部 532 生产 Java；完整生产树 1,865 文件。生产父和实际升级前驱为 556，公开 Git 父快照为 553。

## 显式输入与命令

提供 EXTERNAL-INPUTS.json 固定的 5 个工具、8 个编译依赖和 92 个运行时成员。参照 CONFIG.example.json，tools 与 compiler_dependencies 填本机已有文件绝对路径；运行时相对成员名与清单一致。构建器核验完整长度和 SHA-256，不自动下载或代换。

在本目录运行：

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。流程从当前源码、资源和显式依赖生成 JAR、DEX、资源及未签名 APK，没有签名和手机安装步骤。

当前公开重建不读取旧 535 carrier APK、旧源码树或历史 classes。它仍需保留 JDK、工具、编译依赖及完整运行时，不能称无外部依赖。既有 NATIVE-SOURCE-INPUTS.json、原生来源和 recipe 保留；本次复用固定原生库，没有重新交叉编译。

## 实际重建结果

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 共 8 步退出码全为 0。javac 原 344 字节警告保留，外层 stderr=0 不等于内部无警告。

| 项目 | 结果 |
|---|---|
| 完整应用 JAR | 7,035,085 字节、2,388 类 |
| JAR SHA-256 | 0b8d21bf72dfca725468f67affe993ac5002643d4c387dbdc0c73439c554eb57 |
| 公开未签名 APK | 79,939,704 字节 |
| 公开 APK SHA-256 | 1f1945ed7c58e484ac6a29e16cf331728440b25c3ea68beb346a24172543b0d7 |
| 完整 JAR / 类 / 主 DEX / 依赖 DEX / 资源 | 与生产一致 |
| 原生库 | 71 项：67 lib、4 assets |
| 556→557 原生差分 | 71 保留 / 0 替换 / 0 新增 |
| 模型调用 / Phone / 原生复编 | 0 / 0 / 0 |

公开 APK 排除私有设备资格资产，owner_apk_reproduced=false 是预期边界。完整 JAR 相同不代表公开 APK 与正式签名包同散列。[PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) 是原重建回执的去标识摘要，保留原件字节数和 SHA-256。

## 资格与运行阶段

HOST-QUALIFICATION557.json 绑定实际 557 完整 JAR。其 signed/installed=false 是原签名前快照，最新阶段看 STATUS.json，不改写旧资格冒充后来安装。

实际签名已在独立标准入口一次完成，正常升级也真实通过。安装及保全不是业务通过；公开构建器没有密钥，不读取手机。

已有 tests/ 和历史报告按原字节保留，按各自版本解释，不因仍在当前树而计为新执行。HOST authored SDK/OS/Binder 载体和缺原输入未复跑的 Action 38 均明确单列。
