# 独立构建 Hepta 596 公开源码

公开来源共800件文本，其中全部554件生产Java与正式596来源相同。实际独立重建得到相同的2,489个类和7,392,030字节完整JAR。[来源与范围](SOURCE-PROVENANCE596.json)

## 输入与命令

[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 固定JDK工具、八个有序编译依赖、编译器运行库、预期类/DEX/资源及96项runtime输入。将 [CONFIG.example.json](CONFIG.example.json) 复制到源码树外，填写能够满足每个bytes/SHA-256的本地工具和依赖绝对路径。JDK、SDK、NDK、vendor库与模型权重均不由此构建器下载。

runtime根须提供EXTERNAL-INPUTS指定的96件材料，其中95件沿正式构建字节，另1件是本仓的合成corpus。74个native成员包括70个lib和4个资产；本次只装配固定字节。输出目录须尚不存在且位于源码树外。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public596-build
```

实际使用的构建器与先前已验证版本全字节相同，步骤依次为javac、D8、aapt compile、aapt link、zipalign、alignment、badging、permissions。它检查全部生产类与完整JAR、应用DEX、资源、runtime成员、无INTERNET声明及构建前后的输入身份，不签名、不安装、不启动模型。

## 实际完成的重建

八步均退出0。javac保留弃用API与unchecked提示，其余七步stderr为空。[原始结果的公开投影](PUBLIC-BUILD-RESULT596.json)

| 项目 | 实际值 |
| --- | --- |
| Java / 生产类 | 554 / 2,489 |
| 完整JAR字节数 | 7,392,030 |
| 完整JAR SHA-256 | `6ebeabdc035b4709206ff7ebbc05c2a02b2ccf7099a24f98b27be17edaa35ba5` |
| 应用DEX SHA-256 | `40476f99d164cd709eabe9a427059a1c360b8ea13e72fa7a8eec60b867881bec` |
| 公开unsigned APK字节数 | 80,176,430 |
| 公开unsigned APK SHA-256 | `92e644fce8c76f1063f804bfcd98fe264f116c89ee5258f77538454417336c5c` |
| native成员 | 74件全部同字节，0新增、0替换 |
| 共同APK成员 | 101件；99件同字节 |

公开构建身份与corpus是两件预期差异，三个私有LiteRT资格资产没有进入公开包。整个公开APK与正式私有APK不相等；完整应用JAR、全部生产类、两个DEX、Manifest/资源以及全部native成员相等。[逐成员比较](PUBLIC-BUILD-COMPARISON596.json)

## Native与测试的保留

[保留的native来源记录](NATIVE-PROVENANCE.json) 和 [两worker配方](build/NATIVE-WORKERS592.md) 保留此前演进来源。596相对595的74件native全字节不变，本轮没有重跑NDK编译。text与VLM的参数化源码配方仍在source/native/runtime-candidates目录。

原tests、外部runtime来源、source/tests中的取消/日历等回归材料全部保留。此次只完成公开源码重建和产物比较，没有重跑历史资格，也不把旧版本测试改写成596新执行。596原受影响范围的既有HOST资格与覆盖限制另列于 [PUBLIC-VERIFICATION596.json](PUBLIC-VERIFICATION596.json)。

## 安装与手机验收

原正式596已经正常安装；本公开unsigned未签装。本轮596业务、取消和清理闭环仍待实际原件收口。USB断连、主屏Launcher、锁屏、重启与任意应用操作没有由此构建证明。

原先无版本后缀的构建和来源材料已保存到history/public596-prior-current；各版本化文件继续保留。
