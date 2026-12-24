# 重建 580 r3 的公开源码

完整生产清单为 1,884 文件、543 Java、2,438 应用类，公开投影有 743 文件并包含全部生产 Java。生产源码父 570、实际安装前驱 579、Git 候选父 579 分别记录；历史公开投影比较父为 566。

## 输入与命令

按 EXTERNAL-INPUTS.json 提供 5 个工具、8 个编译依赖和 94 个运行时成员。参照 CONFIG.example.json 填写已有工具与依赖路径；runtime-root 的相对成员名须完全匹配。构建器校验长度与 SHA-256，不自动下载或代换。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。本流程从当前源码与固定输入生成 JAR、DEX、资源和未签名诊断 APK，不签名或安装。JDK 要保留完整目录及运行库，单独复制 java 不够。

公开构建器不读取旧 carrier APK、旧源码树或历史 class。它仍需真实的工具链和全部固定依赖。原 71 个原生成员逐字保留；新增 libhepta_mini47_retire.so 与 libhepta_mini47_lease_probe.so 是固定 API 30 PIE 可执行输入。源码与 recipe 保留，本公开构建不重新编译原生代码。

## 实际独立构建

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 八步均退出 0；javac 原 331 字节诊断保留。

| 项目 | 实际 r3 结果 |
| --- | --- |
| 完整 JAR | 7,202,642 字节，2,438 类 |
| JAR SHA-256 | 04704b702dfc76168fa663e9e15126b5223c290427adb602cb2866b61b0b5e67 |
| 公开未签名 APK | 80,058,380 字节 |
| 公开 APK SHA-256 | 99ec78167b73c962c8c08385f56078ece82aa7a77af49cbba6cf6c292e10fe43 |
| JAR / 主 DEX / 依赖 DEX / 资源 | 与生产 r3 逐字相同 |
| 原生 / 运行时 | 73（69 lib、4 assets）/ 94 |
| 当前原生差分 | 71 保留、0 替换、2 新增、0 删除 |
| 模型 / Phone / 原生复编 | 0 / 0 / 0 |

公开 APK 的共同成员仅公开身份不同，另排除三份私有资格资产。owner_apk_reproduced=false 是明确边界；JAR 相同不代表与正式签名包同散列。580 的原始独立构建报告见 [PUBLIC-BUILD-RESULT580.json](PUBLIC-BUILD-RESULT580.json)，其散列与产物信息见 [STATUS.json](STATUS.json)。

历史“58 保留、2 替换、11 新增”仅描述早期来源；当前 579→580 是 71 保留加 2 助手。构建的原生字节父 570 和历史包装 carrier 535 也分别记录。

## 资格与保留依赖

正式 580 HOST 资格汇总已经通过。原报告为 190,221 字节，SHA-256 为 b059f9c409ffa05643f17e4a6cf557ac257a0399634000fbe28435a6a6dc97bc；实际验证器为 43,205 字节，SHA-256 为 05d3af73080dbff9c6a730776b73bdb9ab62cad62d6e5360c19e06c4b069cd63。它汇总实际 r3 的证据与明确的字节继承关系，不把历史组改标为新执行，也不准入手机安装或业务成功。

停止协议、Run 生命周期和六个后台组在完整 580 r2 JAR 上执行；r3 仅改变三个 Notes class，其余 2,435 类完整逐字相同，旧组按该桥继承。实际 r3 Notes Java/Python 配对独立记录。原 receipt 不改标，也不把 HOST 通过计作手机业务。

580 当前未签名、未安装、控制器未按新安装激活；实际安装前驱为 579。历史 579 的签装成功仍只属于 579。后续签装和实测须独立追加，不回写构建当时的 signed=false、installed=false。

PUBLIC-BUILD-RESULT580.json 保留本轮原始报告。通用名称 PUBLIC-BUILD-RESULT.json 仍是历史 579 报告；HOST-QUALIFICATION579.json、HOST-QUALIFICATION566.json、既有 tests/、原生 recipe、覆盖和模型文档保留各自版本；仍在当前树不代表本轮重跑。原始叶缺失及失败不重建为成功。

手机日常使用需要 APK、本地权重、固定运行库、权限和工作资料。HOST 验收可能读取固定 verifier、模板、SDK/helper；清理旧目录须核对实际递归读取集合。公开源码可重建不证明所有 HOST 历史文件已无引用。
