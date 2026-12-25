# 构建 Hepta 616 公开源码

本目录的源码目标是 **0.616.0-local-bg-litert**。完整生产源清单为 1,942 项，公开投影为 803 个文本，其中 558 个 Java 源与完整生产源逐字相同。完整 Java 8 构建使用原 8 个固定依赖，生成 2,502 个应用类。

完整应用 JAR 为 7,444,884 字节，SHA-256 `f4a905875adb564d41f80023785ce446cab35668779a12d5fa0c457b7dc68db5`。原 APK 八条打包命令已完成；未签 APK 为 80,472,960 字节，SHA-256 `98e4d403ceaaa9ef92f5e6edfbd72236c249df5ff61e0f66eff1e5c77a9fa809`。

616 已用原证书完成签名：签包 80,490,743 字节，SHA-256 `a9ad42f01d8a9ce938f4fb48961bdc708c523ff900d01e5b572e861d229b0a87`；签名结果 SHA-256 为 `6734eab05c41a219a3394128aeea9e418e94d0a76d3eaa99ba88df8dcc4f16d5`。包内无 INTERNET 权限。**手机已独立读回为 615（0.615.0），616 待从实际 615 正常升级；签名不等于手机业务、完整关闭或数值验证通过。**

## 固定输入与已完成的公开构建

按 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 准备固定工具、8 个编译依赖与完整运行库，使用 CONFIG.example.json 填写本机路径，输出置于源码树外。原公开 builder 与 verifier 未改；原八步依次为 javac、D8、aapt compile、aapt link、zipalign、alignment check、badging 和 permissions，不下载、签名、安装或访问手机。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public616-build

**公开 616 的独立八步重建已实际通过，八条命令均返回 0。** 803 个公开文本、558 个 Java 源生成的完整 JAR 与生产 JAR 逐字相同；2,502 个应用类、应用与依赖 DEX、Manifest 和资源以及 74 个 native 成员均与生产包匹配。原公开构建结果 SHA-256 为 `98f069fba30fb6fb49d2c0141441d12367c4844bf75587a48d12170f9009f6c7`。

公开未签 APK 为 80,212,779 字节，SHA-256 `8254a117a0279fdd6ec882e9324d53d7a5736093c7f360be40d7b8d700fde0a1`。本次公开构建没有执行签名、安装、手机输入或模型推理；616 的手机业务与五组数值验证仍待完成。

74 个 native 成员中 73 个保留，一个固定诊断 runner 替换。该 runner 为 134,616 字节，SHA-256 `6c8d6698a30f32e7e90301d0973be5c91c45bb75977b21db5df7835983252fa2`；此次公开文本不携带专有二进制，匹配文件需单独提供。公开 C/Python 源不代表已重新编译所有 vendor/NDK 组件，保留的旧 native recipe 仍具有父版本范围。

对两份实际 APK 的逐成员读取比较确认：公开包含 101 个成员，生产包含 104 个成员；99 个共同成员逐字相同，两项预期差异仅为合成 benchmark 语料与公开 build identity，三项私有资格资产被排除。因此不宣称公开 APK 与私有 APK 整包相同。

## 生产差异与实际 HOST 资格

616 以完整合格 615 源为父，保留期间的模型接收、Notes、恢复及界面改动。此次合入自动选择的统一 selection 语义、handoff 后/admission 前的真实失败终态，以及固定 prefill 诊断请求与生命周期边界。公开 609→616 共 15 件生产文本变化，另有 5 件构建元数据更新；九项既有公开适配继续保留。

同一个完整 616 JAR 已执行下列原 HOST 套件，没有生产类覆层：

| 套件 | 实际案例 | 已计检查 |
| --- | ---: | ---: |
| Start / handoff | 33 | 309 |
| Main 自动选择 | 35 | 97 |
| Notes parser | 93 | 826 |
| Notes entry | 71 | 124 |
| Notes suffix | 35 | 118 |
| 终态归属与边界 | 31 | 未单列 |
| 配置 predicate | 10 | 31 |
| 诊断 Request 边界 | 23 | 82 |
| 合计 | 331 | 1,587 |

31 案终态套件没有单独报告 check 数，合计未补造这一计数。首轮失败保留；三处旧 automatic 预期按已审的空 selection 语义修正，manual、身份、owner、阶段和预算等拒绝断言保留。最终综合资格 SHA-256 为 `656b16b9e12adef2960b3d7309c087d6617d3314573c60daed0e1f2e48b0ba76`。

这些结果验证 HOST 代码与契约，没有执行实际模型、Phone 输入或 native 数值推理。五项 CPU/HTP 诊断实际执行仍为 0；GPU 热稳定、MoE、购物结果、携程登录后结果和长期后台表现仍按各自实测验收。

## 保留的公开 609 历史

609 曾完成一次独立公开八步构建：558 个 Java 源、2,501 个应用类，完整 JAR、两份 DEX、资源与 74 个 native 成员均匹配对应生产构建；原结果 SHA-256 为 `974e82d215e25c3c7841cfaf219e24614c5ae33584144d009075f3641b120ec4`。其完整 JAR 为 7,438,024 字节 / `69aa6fa376c0d26c05d86d7ac15bb1f2e88cfd64f53177fd9b27823c8f74b30e`；已核手机 609 签包为 80,482,551 字节 / `ed5bb995005df94e21f1e206268437e5e75baddacf8bb825764adc4da0dcb797`。

原 609 Notes 资格为 35 案/118 检查和 24 案/138 检查，其余 2,499 类继承对应 608 结果。这些构建、资格及业务记录继续属于原版本，不计作 616 新测试。逐项状态见 [STATUS.json](STATUS.json)，源码与构建来源见 [SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json)。
