# 独立重建 581 r2

公开投影有 743 文件，包含全部 543 份生产 Java；完整生产源有 1,884 文件，生成 2,438 类。直接源码父为未安装的 581 r1，实际手机前驱为 579，已审 580 改动作为合并内容保留。

## 输入与命令

按 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 提供 5 个工具、8 个编译依赖和 94 个运行时成员。参照 [CONFIG.example.json](CONFIG.example.json) 填写真实绝对路径；runtime-root 相对成员名、长度和 SHA-256 必须一致，构建器不自动下载或替换。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。JDK 须保留完整目录及运行库，单独复制 java 不够。独立构建只读取当前公开源、固定工具与依赖、独立 runtime 根，不读取历史 carrier APK、旧源树或旧裸 classes/dex。

73 原生成员为原 71 个逐字保留项加 2 个被动维护助手；94 运行时成员还包含其他必要运行资产。本构建不重新编译原生代码、不分发权重或私有凭据。

## 已执行结果

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 八步退出码均为 0；原 javac 344 字节诊断保留。

| 项目 | 实际结果 |
| --- | --- |
| 完整 JAR | 7,208,218 字节 |
| JAR SHA-256 | 4ea7e50950fbdca2cdcae0b33a2b5a9b2e327474a130a1e8f198b36b4aa0fc57 |
| 公开未签 APK | 80,065,003 字节 |
| 公开 APK SHA-256 | a51aac7e63ca94ff0c45b533622cd9a1cb3a4d5767d866acd29ea8da3f195ba8 |
| JAR / 主与依赖 DEX / 资源 / 原生 | 与正式 r2 逐字相同 |
| 本次模型 / Phone / 签名 / 安装 | 0 / 0 / 0 / 0 |

原报告 4,210 字节 / bb4d5da4bb293643888c9328fb653d206ff1fc3b54ab4fdbcdf6a434f4a6f74b，见 [PUBLIC-BUILD-RESULT581.json](PUBLIC-BUILD-RESULT581.json)。其中“58 保留、2 替换、11 新增”是早期来源分类；当前 579→581 差分为 71 保留、2 新增、0 替换、0 删除。

公开 APK 有独立身份且排除私有资格资产，owner_apk_reproduced=false；完整 JAR 相同不等于整个正式 APK 同散列。正式 r2 唯一签名已通过，7 个原命令均退出 0、payload 不变、无 INTERNET 权限。原公开构建的 signed=false、installed=false 保留，签名现状另见 STATUS。

## 资格与历史保留

[HOST-QUALIFICATION581.json](HOST-QUALIFICATION581.json) 引用正式原 Q 散列。r2 实际执行通讯录 53 / 604；r1 七个范围只有相关完整 class 字节相同才继承。r1→r2 为 4 类变化、2,434 类相同。没有 production overlay 或手机业务成功推断。

旧 Product 36 组的 35 通过及 1 项旧原因断言失败、原 Python 聚合计数失败均保留；后续按真实行为与 metadata 检查分列。Action38 历史缺叶与独立对象值端口回放分列。历史 PUBLIC-BUILD-RESULT.json、PUBLIC-BUILD-RESULT580.json、各 HOST-QUALIFICATION 及 tests 不因留在当前树就算本次执行。

公开重建所需目录已独立于旧实验树；HOST 控制器的运行读集与发布时历史 Q 审计读集仍不同。清理前还须保护当前 loader 实际读取的 verifier、模板、SDK/helper 和完整 JDK，不能仅凭公开重建成功就删除所有历史输入。手机日常任务需要 APK、完整本地模型、运行库、权限及工作资料，不依赖历史 HOST 实验链。
