# 重建 561 的公开源码

对应 0.561.0-local-bg-litert。公开投影 734 文件，含全部 541 生产 Java；完整源码清单为 1,874 文件。源码父为仅 HOST 构建的 560，实际安装前驱为 558；公开 Git 父为 557。

## 显式输入与命令

提供 EXTERNAL-INPUTS.json 固定的 5 个工具、8 个编译依赖和 92 个运行时成员。参照 CONFIG.example.json，将 tools 和 compiler_dependencies 指向已有文件的绝对路径；运行时相对成员名与清单一致。构建器核验完整长度与 SHA-256，不自动下载或代换。

在本目录运行：

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。流程从当前源码、资源及显式依赖生成 JAR、DEX、资源和未签名诊断 APK，不执行签名或手机安装。

公开重建不读取旧 535 carrier APK、旧源码树或历史 classes。它需要保留明确固定的 JDK、工具、编译依赖与完整运行时；已有 NATIVE-SOURCE-INPUTS.json、原生来源和 recipe 保留。本次复用固定原生库，没有重新交叉编译。

## 实际重建结果

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 共 8 步全部退出 0。javac 原 344 字节警告保留，外层 stderr=0 不等于内部无警告。

| 项目 | 结果 |
|---|---|
| 完整应用 JAR | 7,164,390 字节、2,431 类 |
| JAR SHA-256 | 5ce91281b059fe2de050c2f31dc668ce86c399970ca525d12d79213d1b51267b |
| 公开未签名 APK | 79,991,903 字节 |
| 公开 APK SHA-256 | df19759aa2498caa1ee2c5f7ea5f91f0838f41f75994e55fe369b030450dbfe1 |
| 完整 JAR / 类 / 主 DEX / 依赖 DEX / 资源 | 与正式生产构建逐字一致 |
| 原生库 / 完整运行时 | 71 项（67 lib、4 assets）/ 92 项 |
| 558→561 原生差分 | 71 保留 / 0 替换 / 0 新增 |
| 本流程模型调用 / Phone / 原生复编 | 0 / 0 / 0 |

公开 APK 排除私有设备资格资产并明确重建公开身份，owner_apk_reproduced=false 是预期边界。完整 JAR 相同不代表公开 APK 与正式签名包同散列。[PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) 保留真实重建步骤与原回执散列。

## 资格与运行阶段

[HOST-QUALIFICATION561.json](HOST-QUALIFICATION561.json) 分列完整 561 JAR 实际执行和通过类域逐字一致继承的 560 结果；560 未安装。资格快照中的签名或安装字段不改写为后来状态，最新实际阶段见 STATUS.json。

标准正式签名已独立一次完成。手机安装和业务验收仍需其原回执；公开构建器无密钥，不读取手机。历史 544 缺失归档仍按原事实记账，当前原件核验不冒充完整祖先审计。

已有 tests/、来源和历史报告按原字节保留，按各自版本解释，不因仍在当前树就计作新执行。缺原输入的 Action 38 未复跑，不计通过。
