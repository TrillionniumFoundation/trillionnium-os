# 独立构建 Hepta 592 公开源码

本配方使用当前796件公开源码、显式配置及runtime-root，编译全部551件生产Java，并核对完整2474类清单、JAR、应用DEX、资源与runtime载荷。这个完整集合已实际运行一次原八步builder；旧780集合、另一投影及591结果保持各自归属，没有继承其PASS代替本次构建。[本次原结果](PUBLIC-BUILD-RESULT592.json)

## 输入与原命令

取得与EXTERNAL-INPUTS.json逐项匹配的合法离线输入：JDK 17.0.21+9、R8/D8、aapt2、zipalign、八个按固定顺序使用的编译库、HOST zipalign所需libc++及锁定的runtime文件。公开runtime共96项，其中95项与owner相同，另1项为仓库授权synthetic corpus。按APK相对路径放入runtime-root，不能用旧版worker或缺失文件绕过锁。

将CONFIG.example.json复制到源码树外，填写实际工具和依赖路径。输出目录必须不存在，且不在源码目录内。从本current目录执行：

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public592-build

八步依次为javac、D8、aapt compile、aapt link、zipalign、alignment check、badging和permissions。builder前后核对锁定输入，不下载、不签名、不安装、不访问手机，不执行模型或APK内的维护库。模型权重、签名私钥和runtime二进制不在Git中分发。

## 源码完整性与公开投影

全部551件生产Java与actual592 owner逐字相同。相对本项目完整591投影，仅Manifest、MainActivity、TaskStartReadiness三件变化，其余793件保持。

当前集合补齐早期公开投影缺失的native依赖及warm测试源。文本worker的40项、VLM的40项、owned-force的6项锁定输入共85个唯一文件均已覆盖；原native/tests/test_warm_runtime.py保留当前owner内容。已废弃、在当前owner中不存在的native/owned-leader-force.inc不再混入。具体成员及来源见[SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json)。

796件中787件等于owner，9项明确公开投影逐项登记，包含授权synthetic corpus、已审阅的历史producer路径参数化，以及可移植native recipe/来源元数据。生产Java没有借公开投影改写。

公开步骤打包锁定的74件native字节（70个lib成员、4个native asset），没有声称在这八步内重新编译全部NDK或vendor SDK。各native recipe的来源标签不代表私有原始日志已公开。公开历史测试源码保留范围说明，本次公开build没有重跑业务HOST测试。[测试说明](tests/README.md) · [历史native producer说明](build/MINI47-PRODUCER.md)

## 与私有产物的精确差异

公开与私有unsigned的整包SHA不同，原因逐成员登记：

- 私有benchmark corpus替换为授权1060字节synthetic文本，SHA256为 `d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8`。它用于公开接口复现，不含私有gold，也不能复现私有语料得分。
- 三件历史LiteRT私有资格assets排除。
- build identity写入本公开投影和synthetic corpus的真实哈希。

私有包104项、公开包101项，99个共用成员完全一致；仅build identity与corpus两个共用成员不同，没有额外公开成员。95项共用runtime、全部74native、应用与依赖DEX及资源相同。[逐成员比较](PUBLIC-BUILD-COMPARISON592.json)

## 本次实际结果

| 项目 | 结果 |
| --- | --- |
| 原八步 | 全部exit 0 |
| 源码／Java／应用类 | 796／551／2474 |
| 完整JAR | 7,345,930字节；与owner整文件相同 |
| JAR SHA256 | `2677eee37c88672ac2e270ccb13abd3e70145f15092bcee4c9cd142d9ea03b1d` |
| Public unsigned | 80,151,923字节 |
| Public unsigned SHA256 | `2a3303beb4985aa796027fdd79f6c06eb1cb087cc83c9003ac58bb3c008fb5e3` |
| Native | 74成员全部与actual592 owner相同 |
| 编译提示 | javac保留368字节提示；其它步骤stderr为空 |
| 本公开构建的Phone／模型／签名／安装操作 | 均为0 |

实际安装事件使用owner的原证书签名包：80,433,399字节，SHA256为 `d51e3bc9bbef08479a5b6cc7da2838f97f73dee21593123fb4537e96821a2b3f`。它与本公开unsigned是不同产物。[签名原事实](SIGNING592-FACTS.json) · [安装原事实](INSTALLATION592-FACTS.json)

构建通过不等于手机业务或停止通过。592 Notes业务目标已核实，但三件最终模型关闭原件仍待独立核验；589的32请求比较是历史数据，592的Stop、计算器、携程与购物实测另记。[当前文档状态](STATUS.json)
