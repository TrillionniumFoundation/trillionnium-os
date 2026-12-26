# 构建 640 源码

实际完整构建已完成：857 份源码、568 份 Java、2547 个生产类；原八条命令全部退出 0。[实际摘要](PUBLIC-BUILD-RESULT640.json) · [输出哈希](EXPECTED-BUILD-OUTPUTS640.json)

| 产物 | 字节数 | SHA-256 |
| --- | ---: | --- |
| 完整 JAR | 7594591 | `ebc3c939e6118e51c0990b2baf024ae06dbada87375f05046a777f32ca9cf5eb` |
| 应用 DEX | 8153940 | `369bacf6e5a527b9cfe8cbb4b7bbe6b6e7b06ab48979683dbd85950848d0bd82` |
| 未签 APK | 80397061 | `4f1d6b8c46adcd80a19ca792b4911161fabf736dc390bb514cec1463845ad43c` |
| 签名 APK | 80412790 | `69c8576175a26daf700fb6af15ad108a462afaf6d764c3bd123b27df48d5ebed` |

直接源码父版本为 637，历史编译输入沿用 629，分别记录。相对 637 只改 Manifest、MainActivity、GeneralAppObservation、LocalModelEngine；相对本分支 635，还保留 637 的三个只读观察／日历源文件变化。

按 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json)提供原五个编译工具、八个真实依赖和 98 个 runtime 文件，在新输出目录运行原入口：

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/fresh-public640-output
```

源码、完整类清单、DEX、资源、build identity 的比较门保持。公开 builder 仅更新 native 闭包门：严格要求[原 74 成员](NATIVE-RUNTIME637.json)逐一相同，只新增[两件指定 worker](NATIVE-ADDITIONS640.json)，仍保留原两个被动 Mini helper 的固定哈希检查。其余函数及原八条构建命令不变。

目标为 103 个 APK payload 成员、76 个 native；普通／warm runner 未替换，私有资格 fixture 未加入，corpus 仍为公开合成内容，不能继承旧私有资格。

本次从实际完成的构建提取源码和输出约束，**没有另跑公开入口并宣称新的重建通过**。公开脚本只有静态差分核对。APK 保持原 diagnostic/debuggable 属性；签名、安装和业务验收分别记录。640 普通升级已实际成功，原安装结果及终态依据见 [STATUS.json](STATUS.json)。`EXPECTED-BUILD-OUTPUTS640.json` 保留构建完成时的 `signed=false`、`installed=false` 原快照字段；它们不代表当前签名或安装状态。
