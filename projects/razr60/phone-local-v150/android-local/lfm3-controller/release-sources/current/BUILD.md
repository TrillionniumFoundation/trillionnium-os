# 独立重建 582

公开投影有 743 文件，包含全部 543 份生产 Java；完整生产源有 1,884 文件，生成 2,445 类。直接源码父为未安装的 580 r3，实际升级前驱为 579；已审 peer 581 r2 的有效改动明确合入。公开比较基线为 Git 95be0420e0d6b5c80a1e0dc1d6d3d7c6ca579143，源码仅 18 改、0 增、0 删。

## 输入与命令

按 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 提供 5 个工具、8 个编译依赖和 94 个运行时成员。参照 [CONFIG.example.json](CONFIG.example.json) 填写真实绝对路径；runtime-root 相对成员名、长度和 SHA-256 必须一致，构建器不自动下载或替换。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。JDK 须保留完整目录及运行库，单独复制 java 不够。独立构建只读取当前公开源、固定工具与依赖、独立 runtime 根，不读取历史 carrier APK、旧源树或旧裸 classes/dex。

73 原生成员为原 71 个逐字保留项加 2 个被动维护助手；94 运行时成员还包含其他必要运行资产。本构建不重新编译原生代码、不分发权重或私有凭据。

## 已执行结果

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 八步退出码均为 0；原 javac 331 字节诊断保留。

| 项目 | 实际结果 |
| --- | --- |
| 完整 JAR | 7,237,585 字节 |
| JAR SHA-256 | d8e5486482092701e5f12f960044368fcd5c91d3e8e3ef3a1e19ffcb83fd180a |
| 公开未签 APK | 80,077,895 字节 |
| 公开 APK SHA-256 | 163d6e6bf322c60a98c26969e63dbbb8bba40a9a14973b2140709e0925ce5e40 |
| JAR / 主与依赖 DEX / 资源 / 原生 | 与正式 582 逐字相同 |
| 本次公开构建的模型 / Phone / 签名 / 安装 | 0 / 0 / 0 / 0 |

原报告 4,209 字节 / 8c4de1bf637c140753065970af12e16bb8c3f41f9b31ce0a17914dd96bf3ff0c，见 [PUBLIC-BUILD-RESULT582.json](PUBLIC-BUILD-RESULT582.json)。其中“58 保留、2 替换、11 新增”是早期来源分类；实际升级 579→582 为 71 保留、2 新增、0 替换、0 删除；直接源码父 580 的 73 个成员全部保留。

公开 APK 有独立身份且排除私有资格资产，owner_apk_reproduced=false；完整 JAR 相同不等于整个正式 APK 同散列。正式 582 唯一签名和正常升级已通过，签名 7 个原命令均退出 0、payload 不变、无 INTERNET 权限。公开构建的 signed=false、installed=false 如实保留；独立签装记录另见 STATUS 与 PHONE-INSTALLATION582。

## 资格与历史保留

[HOST-QUALIFICATION582.json](HOST-QUALIFICATION582.json) 引用正式原 Q 散列。实际 582 完整 JAR 执行通讯录 codec 47/59、Group 21/9102、3 个 producer 与 Java/Python 77/77；合并历史诊断 16/184、96 检查、30/271；Xiaomi 44/55。no-child、携程、商品、SingleAX 和 Notes 只有对应完整类族及必要 Python 定义逐字相等才继承；各项原执行域保持，未再次执行，不给全局去重总数。本次实际 582 回放不使用 production overlay；历史候选资格保持原执行域，不据此推断手机业务成功。

旧 Product 36 组的 35 通过及 1 项旧原因断言失败、原 Python 聚合计数失败均保留；后续按真实行为与 metadata 检查分列。Action38 历史缺叶与独立对象值端口回放分列。历史 PUBLIC-BUILD-RESULT.json、PUBLIC-BUILD-RESULT580.json、PUBLIC-BUILD-RESULT581.json、各 HOST-QUALIFICATION 及 tests 不因留在当前树就算本次执行。

公开重建所需目录已独立于旧实验树；HOST 控制器的运行读集与发布时历史 Q 审计读集仍不同。清理前还须保护当前 loader 实际读取的 verifier、模板、SDK/helper 和完整 JDK，不能仅凭公开重建成功就删除所有历史输入。手机日常任务需要 APK、完整本地模型、运行库、权限及工作资料，不依赖历史 HOST 实验链。
