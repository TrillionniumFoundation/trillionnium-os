# 独立构建 Hepta 600 公开源码

本配方编译当前800件公开文本中的全部555件生产Java，并核对完整2490类清单、JAR、应用DEX、资源与runtime载荷。完整生产构建、原证书签名及HOST回归已通过；本公开投影的独立八步实际完成，完整JAR与owner600逐字一致，应用与依赖DEX、74件native均相等。[状态](STATUS.json)

## 输入与原命令

取得与EXTERNAL-INPUTS.json逐项匹配的合法离线输入：JDK 17.0.21+9、R8/D8、aapt2、zipalign、八个按固定顺序使用的编译库、HOST zipalign所需libc++及锁定的runtime文件。公开runtime共96项，其中95项与owner相同，另1项为仓库授权synthetic corpus。按APK相对路径放入runtime-root，不能用旧版worker或缺失文件绕过锁。

将CONFIG.example.json复制到源码树外，填写实际工具和依赖路径。输出目录必须不存在，且不在源码目录内。从本current目录执行：

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public600-build

八步依次为javac、D8、aapt compile、aapt link、zipalign、alignment check、badging和permissions。本次沿用原八步builder；源码验证器仅为600的真实versionName `0.600.0` 添加精确分支，其他版本的原命名规则保持。builder前后核对锁定输入，不下载、不签名、不安装、不访问手机，不执行模型或APK内的维护库。模型权重、签名私钥和runtime二进制不在Git中分发。

## 源码完整性与公开投影

全部555件生产Java保持owner600原字节。600以完整598为父，仅改变Manifest版本和PublicProfileRecentHistory；597文件搜索标签策略、598本机模型菜单及此前生产功能均保留。具体公开成员与差异以当前manifest和SOURCE-PROVENANCE为准。

当前集合补齐早期公开投影缺失的native依赖及warm测试源。文本worker的40项、VLM的40项、owned-force的6项锁定输入共85个唯一文件均已覆盖；原native/tests/test_warm_runtime.py保留当前owner内容。已废弃、在当前owner中不存在的native/owned-leader-force.inc不再混入。具体成员及来源见[SOURCE-PROVENANCE.json](SOURCE-PROVENANCE.json)。

800件中791件等于owner，原9项明确公开投影逐项登记，包含授权synthetic corpus、已审阅的历史producer路径参数化，以及可移植native recipe/来源元数据。生产Java没有借公开投影改写。

公开步骤打包锁定的74件native字节（70个lib成员、4个native asset），没有声称在这八步内重新编译全部NDK或vendor SDK。各native recipe的来源标签不代表私有原始日志已公开。公开历史测试源码保留范围说明，本次公开build没有重跑业务HOST测试。[测试说明](tests/README.md) · [历史native producer说明](build/MINI47-PRODUCER.md)

## 与私有产物的精确差异

公开与私有unsigned的整包SHA不同，原因逐成员登记：

- 私有benchmark corpus替换为授权1060字节synthetic文本，SHA256为 `d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8`。它用于公开接口复现，不含私有gold，也不能复现私有语料得分。
- 三件历史LiteRT私有资格assets排除。
- build identity写入本公开投影和synthetic corpus的真实哈希。

600实际unsigned逐成员比较已通过：公开101件payload，对应owner的104件；共同成员中99件逐字相等，2件差异恰为synthetic corpus和public build identity，3件私有资格assets排除，没有额外公开成员。完整2490个类、整份JAR、应用及依赖DEX、资源和74件native均与owner相等；96件公开runtime中95件与owner相等，剩余1件为上述synthetic corpus。597历史比较仍保留，未用旧计数代替本次核验。[实际逐成员比较](PUBLIC-BUILD-COMPARISON600.json)

## 本次实际结果

| 项目 | 已确认结果 |
| --- | --- |
| 完整生产源／Java／应用类 | 1939／555／2490 |
| 生产完整JAR | 7,394,404字节 |
| 生产JAR SHA256 | `c40eff148bedd8ba3b2db62aeed7220859b58183bb110066856dd40a53449192` |
| 独立公开八步 | 八项实际exit0；原RESULT为4,027字节，SHA256 `12096c6bc0f3dd791b8bdbb195f097319a258eb35d4304dce2529bc7b92d2b12` |
| Public unsigned | 80,178,127字节，SHA256 `23e96486cbd0628d5dd4d2ac4042d0dd629c6692c647ecc735c60600ed359a21`；未签、未安装 |
| 逐成员比较 | 101／104 payload，99共同件相等、2项预期差异、3项私有资格assets排除 |
| Native | 74成员与owner600逐字相等；本八步不重编NDK/vendor SDK |
| 本文档的Phone／构建／测试／签名／安装操作 | 均为0 |

owner600已用原证书完成一次签名：80,457,975字节，SHA256为 `84654418ffcaf81a90a608dc8863b606165d6294accdd25b9bb1114bffac5fb5`，versionName为`0.600.0`。它与公开unsigned分别记录。该生产APK已通过原正常更新流程安装，版本、完整APK及模型、配置、偏好、历史和归档保留核验均通过；公开unsigned仍未签名或安装。旧任务已完成原App精确恢复、独立缺席检查及恢复页自有外层释放；原业务失败保留。600同版实机验收尚未完成。安装时的准入检查与该旧任务的限定恢复分别记录，后续任务仍须新的准入。[签名与安装状态](STATUS.json)

600完整生产JAR上的实际HOST组为history 19案／66检查、菜单88场景／12,504检查、Policy 9案／80检查；另有synthetic完整证据补充22案／59检查。均无生产类覆层，不合并为唯一用例数，不作为手机旧task清理成功。补充验证使用原598 producer对合成raw重建完整evidence，严格档案字节和原验证器保持；它不是历史手机Snapshot的替代。私有Phone raw与AX不公开，公开仅保留可分发的测试源码、最小fixture和合成入口。[测试说明](tests/README.md)

Notes593与Calculator592的业务及三份关闭原件已闭合，589的32请求比较继续保留原版本。FileManager搜索修复及商品结果／详情仍须按当前600分别验收。597未安装，原build/sign/public及拒绝安装记录完整保留。
