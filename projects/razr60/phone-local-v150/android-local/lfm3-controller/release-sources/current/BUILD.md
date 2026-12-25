# 构建 Hepta 620 公开源码

源码目标为 **0.620.0-local-bg-litert**，完整源父本为 618。生产清单有 **1,942 项、558 个 Java 源**；公开投影包含 **804 个源码文本**，558 个 Java 与生产源逐字相同。Java 8 构建使用原 8 个固定依赖，生成 **2,502 个应用类**。源码、固定输入和实际构建结果分别见 [PUBLIC-SOURCE-MANIFEST.json](PUBLIC-SOURCE-MANIFEST.json)、[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 和 [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json)。

## 已完成的生产与公开构建

| 产物 | 字节 | SHA-256 |
| --- | ---: | --- |
| 完整生产 / 公开相同 JAR | 7,446,677 | `3dd35ff2f95efcb58e7d4adee47fcdbb25e4b87f2175af306f98eb9e6094bb9f` |
| 生产未签 APK | 80,472,960 | `51c898432c2ffaef3c944ad666dbc2ba2329c6a53d1d14665376321c1318b19b` |
| 同证书签名 APK | 80,490,743 | `77764c585c65ec4ba0c6a60ea22fc89897079dcbc4c2a034e58f096d1c9974b1` |
| 公开未签 APK | 80,214,025 | `7de3a4e02f3e8ed36cc5e5e4266b5ccf3e9402f5f3bc73b6b8ed8f240121012e` |

620 已从实际 618 完成正常安装，模型、运行配置、历史与存档的原保留核对通过，配套控制器已发布。上述公开未签 APK 没有用于签名或安装；手机上的安装包是表中的同证书生产签包。包内无 INTERNET 权限，这不替代目标购物、航班 App 自身的联网条件。[安装与业务状态](STATUS.json)

## 复现入口

按照 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 准备固定工具、8 个编译依赖及匹配的完整运行库。以 [build/CONFIG620.example.json](build/CONFIG620.example.json) 填写本机路径，输出使用源码树外的新目录。公开包不包含模型、签名私钥或专有运行库二进制。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public620-build

**原公开八步已实际完成且全部返回 0：** javac、D8、aapt compile、aapt link、zipalign、alignment check、badging、permissions。没有新编译框架；公开 builder 按既有固定入口运行。本轮公开重建不执行签名、安装、手机输入或模型推理。[原构建结果](PUBLIC-BUILD-RESULT620.json)

实际产物比较确认：完整 JAR、2,502 个类、应用与依赖 DEX、Manifest、资源及 **74 个 native 成员**与 620 生产包一致。公开 APK 有 101 个成员，生产 APK 有 104 个；99 个共同成员逐字相同，两项预期差异为公开 build identity 和合成 benchmark 语料，三项私有资格资产不进入公开包。因此不宣称两份 APK 整包相同。[逐成员比较](PUBLIC-BUILD-COMPARISON620.json)

## 与 618 和公开 616 的关系

620 对完整 618 生产源只修改 **MainActivity 诊断状态界面和 Manifest 版本**。2,493 个类逐字保留，9 个 Main 类变化，无新增或删除类；所有 74 个 native 成员保留 618 原件。618 的视觉运行库私有目录修复完整保留，不回退到旧 616 的视觉 runner。

生产 APK 相对 618 有 104 个成员，101 个相同，三项变化为 Manifest、应用 DEX 和 build identity；没有再次替换 native 成员。继承的固定文本诊断 runner 仍为 134,616 字节 / `6c8d6698a30f32e7e90301d0973be5c91c45bb75977b21db5df7835983252fa2`。native 源和具体复现边界见 [NATIVE-REBUILD-SOURCES620.json](NATIVE-REBUILD-SOURCES620.json)；公开 C/Python 源不表示此次重新编译了全部 vendor/NDK 二进制。

相对已发布 616，公开源码为 10 项修改、1 项新增、0 删除；包含必要的 `native/owned-leader-force.inc`。32 项发布文本还含固定输入、清单、构建结果与测试资料。五份根文档在该源码增量之外，未纳入生产源码哈希清单；文档状态更新不改变已经验证的应用 JAR。

## 资格按实际执行版本分列

| 范围 | 实际案例 | 已计检查 | 本轮处理 |
| --- | ---: | ---: | --- |
| 620 诊断状态 UI 逻辑，完整 JAR | 25 | 96 | 实际执行；无生产类覆层 |
| 616 原综合 HOST 资格 | 331 | 1,587 | 保留原结果，未冒称重新执行 |
| 618 native 目录身份定向资格 | 24 | 66 | 保留原结果，未冒称重新执行 |

620 的 25/96 验证完成/失败状态、展开证据和忙碌按钮等边界，不是 Android 实屏或模型测试。原 616 的 331 案包含 Start/handoff、Main 自动选择、Notes、终态、配置和诊断请求边界；其中 31 案终态套件没有单列 check 数，1,587 不补造这一计数。原首轮失败与修正依据保留。[公开资格](PUBLIC-QUALIFICATION620.json)；[620 UI 原结果](tests/prefill-diagnostic-presentation/RESULT.json)；[618 原定向资格](tests/native-directory-identity/RESULT.json)

历史 616 五次实际 prefill 已另行完成原件采集与数值比较，**不是这些 HOST 构建测试的执行内容**。数据完整，但数值等价为 false；其生产者版本为 616，原件读取版本为 616/618，不能计作 620 数值测试。620 业务、GPU 热稳定、MoE 与长期后台性能仍分别验收。[数值说明](MODELS.zh.md)

## 保留的历史公开构建

609 的原公开八步构建包含 558 个 Java、2,501 类，完整 JAR、DEX、资源和 74 个 native 成员与对应生产构建匹配；结果 SHA-256 为 `974e82d215e25c3c7841cfaf219e24614c5ae33584144d009075f3641b120ec4`。其 Notes 资格为 35/118 和 24/138，其余 2,499 类按原 608 范围继承。

616 也完成了公开八步重建，558 个 Java、2,502 类，结果 SHA-256 为 `98f069fba30fb6fb49d2c0141441d12367c4844bf75587a48d12170f9009f6c7`。其完整 JAR 为 7,444,884 字节 / `f4a905875adb564d41f80023785ce446cab35668779a12d5fa0c457b7dc68db5`。原来源记录保存在 [SOURCE-PROVENANCE616.json](SOURCE-PROVENANCE616.json)，版本对应业务记录继续保留在 [STATUS.json](STATUS.json)。

## 生成中间文件清理

620 的正常安装和构建留存后，按完整 SHA-256 清单删除 14,541 个旧编译中间文件（184,191,532 字节）。本批 124 个保留项复核无变化，源码和当前 APK 保留。清理结果与业务测试结果分别记录于 [STATUS.json](STATUS.json)。
