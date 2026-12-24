# 重建 553 的公开源码

本说明对应 0.553.0-local-bg-litert。公开树有 722 个源码投影文件，包含全部 529 个生产 Java 源文件；完整生产源码有 1,862 个文件。源父版本与安装准备前驱均为 549，公开基线为 551。

## 显式输入

准备 EXTERNAL-INPUTS.json 逐项固定的工具链、8 个编译依赖以及 92 个运行时成员。build-config.json 使用原构建器要求的 tools 与 compiler_dependencies 两个映射，值为本机已有文件的绝对路径。运行时根中的相对成员名须与清单一致。构建器验证每项的完整长度和 SHA-256；不自动下载、代换版本或寻找未声明路径。

公开目录中的 NATIVE-SOURCE-INPUTS.json、native 复现来源、fail-closed external recipes 与 MOBILE-MODEL-RESEARCH.md 沿发布 551 原字节保留。原生二进制和模型权重另由操作者提供，本次公开构建复用固定运行时，不再次交叉编译原生库。

在此目录运行：

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须是新的独立目录。构建器以固定源码、资源和显式依赖生成完整 JAR、DEX、资源和公开未签名 APK；它没有签名或安装步骤。

## 已完成的真实公开重建

本次原公开作业依次完成 javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions，8 步退出码全部为 0。没有因文档生成重跑这些步骤。原 javac 的 328 字节警告保留在原报告摘要中。

| 产物或核验 | 结果 |
|---|---|
| 完整 JAR | 6,980,528 字节；2,380 个类 |
| 完整 JAR SHA-256 | c04182abff7297db5e3256be9359083bd8003f862aad46737f98bacf480d100c |
| 原公开未签名 APK | 79,908,390 字节 |
| 原公开 APK SHA-256 | 225d1f2cbb4183abb75d03cfaf940b34a79443209a95b9a51eac86f2de961802 |
| 类成员、主 DEX、依赖 DEX | 与生产构建一致 |
| 原生库 | 完整 71 项，含 67 项 lib 成员与 4 项 assets 成员 |
| 当前 549→553 原生差分 | 保留 71、替换 0、新增 0 |
| 手机执行 / 模型推理 | 0 / 0 |

公开 APK 不含私有设备资格资产，所以 owner_apk_reproduced=false 是预期结果；不能将公开 APK 的完整散列与生产签名包混用。PUBLIC-BUILD-RESULT.json 是原始公开结果，未改写其历史原生来源字段 retained=58、replaced=2、added=11；该字段不表示本次变更。

## 资格与签名属于不同阶段

HOST-QUALIFICATION553.json 绑定实际生产 JAR，保留此次 Flight、Shop、selected/unassigned、returned、Mini5 origin、读者配对与必要 producer 回放的精确结果。它标出继承而未重跑的旧资格，HOST fixtures 也不作为 Android Binder 或实机业务结果。

生产签名在独立的正式一次签名入口完成：7 条原命令成功、证书不变、payload 不变、没有 INTERNET 权限。公开构建器不携带密钥，也不生成该签名。STATUS.json 分列正式签名、手机安装与业务验收；本快照安装及业务结果仍 pending。

35 个历史测试/报告和所有公开 551 额外文件保持不变。运行旧 tests/ 下的脚本时，应按各自 README 的版本与依赖解释；它们没有因为出现在 553 源码树中而被重新计数。
