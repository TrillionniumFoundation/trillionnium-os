# 重建 579 的公开源码

对应 0.579.0-local-bg-litert。完整生产清单为 1,875 文件、542 Java、2,434 应用类；公开投影含 735 文件及全部 542 生产 Java。完整源码父为 570，构建时手机记录为 566，后续签名核验已使用真实安装成功的 570。公开 Git 父为 566。这些来源阶段分别保存。

## 显式输入与命令

提供 EXTERNAL-INPUTS.json 固定的 5 个工具、8 个编译依赖和 92 个运行时成员。参照 CONFIG.example.json，把 tools 和 compiler_dependencies 指向已有文件的绝对路径，runtime-root 中的相对成员名与清单一致。构建器核验完整长度与 SHA-256，不自动下载或代换。

在本目录运行：

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。构建从当前源码、资源和显式依赖生成 JAR、DEX、资源与未签名诊断 APK，不执行签名或手机安装。JDK 必须保留完整目录结构及运行库；单独复制 java 可执行文件不是可用 JDK。

公开构建器不读取旧 carrier APK、旧源码树或历史 classes。工具链、8 个编译依赖和完整运行时仍必须真实存在且符合清单。已有原生来源及 recipe 保留，本次复用 71 个固定原生库，没有重新交叉编译。

## 本次完整公开重建

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 八步全部退出 0。javac 原 344 字节 warning 保留，外层 stderr=0 不代表内部没有警告。

| 项目 | 实际结果 |
| --- | --- |
| 完整应用 JAR | 7,184,001 字节，2,434 类 |
| JAR SHA-256 | cbff4116128e15a132198e784c53778d1af924887aceea6a2cf41ea13b41a1c4 |
| 公开未签名 APK | 80,004,265 字节 |
| 公开 APK SHA-256 | b9bd68a4e2fac1ff09700380f0f76d92f54a6f2f19c394288856fdaa4fdd9c7b |
| JAR / 应用类 / 主 DEX / 依赖 DEX / 资源 | 与正式生产构建逐字一致 |
| 原生库 / 运行时 | 71 项（67 lib、4 assets）/ 92 项 |
| 当前原生差分 | 71 保留，0 替换、新增或删除 |
| 本流程模型 / Phone / 原生复编 | 0 / 0 / 0 |

公开 APK 排除私有设备资格资产并生成公开身份，owner_apk_reproduced=false 是明确边界。完整 JAR 相同不等于公开 APK 与正式签名包同散列。[PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) 保存原报告散列与八步结果。

历史原生来源“58 保留、2 替换、11 新增”是早期来源分类，不是本次升级差分。当前 71 项全部逐字相同，两个口径分列。

## 资格、手机与保留依赖

[HOST-QUALIFICATION579.json](HOST-QUALIFICATION579.json) 分列在实际 579 JAR 上执行的四组、有限类域继承、Main 的源码/编译核对，以及保留的原失败。Action 38 的新对象值端口有独立来源证明，不把缺失原叶文件写成已恢复。原商品 36 组的 35/1 预期变化仍保持原结果。

正式签名独立一次完成。公开构建器没有密钥，不读取手机。579 普通升级已有独立成功原件；控制器也已发布，实际业务仍等待本次结果，见 [STATUS.json](STATUS.json)。资格文件生成时的 signed=false、installed=false 不回写为后来事实。

已有 tests/、原生来源、配方及历史报告按各自版本保留，不因仍在当前树就计作本轮重跑。历史 544 原流缺失仍按事实记录；直接核验当前安装事件不宣称重放全部祖先。

手机日常使用需要 APK、本地权重、固定运行库、权限和工作资料。HOST 运行控制器还可能读取 verifier、模板、SDK/helper 等明确固定的依赖；删除旧实验目录前，应核对实际运行入口的递归读取集合。仅公开源码能够独立重建，不能证明所有 HOST 验收文件都已没有引用。
