# 重建 566 的公开源码

对应 0.566.0-local-bg-litert。完整生产清单为 1,875 文件、542 Java、2,432 应用类；公开投影含 735 文件及全部 542 生产 Java。完整源码父与实际升级前驱均为 558；公开 Git 父为 561，固定提交 ac209b9c67072b580b035ba3a5f352e52d732516。

## 显式输入与命令

提供 EXTERNAL-INPUTS.json 固定的 5 个工具、8 个编译依赖和 92 个运行时成员。参照 CONFIG.example.json，将 tools 和 compiler_dependencies 指向已有文件的绝对路径，运行时相对成员名与清单一致。构建器核验完整长度与 SHA-256，不自动下载或代换。

在本目录运行：

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。构建从当前源码、资源及显式依赖生成 JAR、DEX、资源和未签名诊断 APK，不执行签名或手机安装。

公开构建器不读取旧 carrier APK、旧源码树或历史 classes。仍须提供固定的 JDK、工具、编译依赖与完整运行时；已有原生来源和 recipe 保留。本次复用完整 71 个固定原生库，没有重新交叉编译。

## 实际公开重建

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 共 8 步全部退出 0。javac 原 328 字节说明保留，外层 stderr=0 不等于内部没有输出。

| 项目 | 实际结果 |
|---|---|
| 完整应用 JAR | 7,171,626 字节，2,432 类 |
| JAR SHA-256 | 9cc30e56e025e841e49f1e731e959762785c6474d8b51e577af0add668f0355f |
| 公开未签名 APK | 79,997,748 字节 |
| 公开 APK SHA-256 | f1fa37e24904cf508a86e70b01435b38cbfd058431d3c66ec4d0cb8a002fd795 |
| 完整 JAR / 应用类 / 主 DEX / 依赖 DEX / 资源 | 与正式生产构建逐字一致 |
| 原生库 / 完整运行时 | 71 项（67 lib、4 assets）/ 92 项 |
| 558→566 当前原生差分 | 71 保留、0 替换、0 新增、0 删除 |
| 本构建流程模型执行 / Phone / 原生复编 | 0 / 0 / 0 |

公开 APK 排除私有设备资格资产并生成公开身份，owner_apk_reproduced=false 是明确边界。完整 JAR 相同不意味着公开 APK 与正式签名包同散列。[PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) 固定原报告散列、完整步骤与实际范围。

历史原生来源 58 保留、2 替换、11 新增是早期构建来源，不是本次 558→566 的差分。当前 71 项全部逐字相同，两个范围分列。

## 资格、签名和手机阶段

[HOST-QUALIFICATION566.json](HOST-QUALIFICATION566.json) 分列实际 566 JAR 的 Contacts、Product、Xiaomi、共享 Resource 边界，以及通过完整类域桥接继承的 DeviceShield 和 Flight 结果。已有 tests/、配方和历史报告按各自版本解释，不因保留在当前树就计作本轮重跑。

正式包已独立完成一次标准签名，七条签名命令全部退出 0，证书和产品 payload 保持。公开构建器没有密钥，不读取手机。本快照已绑定原普通升级成功结果与实际控制器发布；本版业务验收仍待完成，最新状态见 [STATUS.json](STATUS.json)。

资格快照产生时的 signed=false、installed=false 是当时事实，不回写原报告。后续签名和安装通过独立原件绑定。历史 544 归档缺件仍如实保留，当前事件证明不冒充完整祖先重放。
