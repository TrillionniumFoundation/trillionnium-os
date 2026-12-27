# 1006 候选的验证范围

1006直接继承actual1002，已完成真实Java编译后的限定JD专项，以及复用同一完整JAR的DEX/资源/unsigned打包。**签名尚未执行成功，安装与手机业务均未完成。** 不能用1000的18角色成绩、1001/1002的专项或旧手机成功替换本版缺口。[状态](STATUS.json) · [公开范围说明](PUBLIC-SOURCE-SCOPE1006.json)

## 本次实际HOST范围

| 项目 | 已核结果 |
| --- | --- |
| 完整源码map | 862份；生产`src/**/*.java`为573份；全部Java578份 |
| 额外5份Java | 2份window-infos编译辅助、3份nonwarm-owned-cancel测试，不计生产数 |
| 公共1000→1006差量 | 852同、8修改、2新增、0移除 |
| 直接构建父 | actual1002，保留其NotesOwnerIntent、MainActivity、Observation等原件 |
| 完整应用JAR | 2,581类；相对1002为2,579同、1个Protocol类改变、1个DismissHint类新增、0移除 |
| JD专项 | 36案/79断言，另7项transport比较；7生产CodeSource指向实际完整JAR，无生产overlay |
| 打包 | 7个实际DEX/资源/unsigned命令成功；资格JAR逐字复用，没有再跑旧矩阵 |
| native/runtime | 77个native、99个runtime、原8编译依赖保留 |
| 网络权限 | Manifest不含INTERNET权限 |
| 签名与安装 | 准备文件已封；check-only启动状态unknown；没有1006签名或安装成功回执 |

计数之间不能相加成虚构的“完整43案”或“18角色全通过”。代码出处绑定、transport比较、语义断言、打包命令是不同检查种类。全部属于HOST；没有执行手机模型或目标App。

完整JAR SHA256：`fe1a637c9d0f646514b2d1e4d7f604341063114d0537a786434d21cc8a900b45`，7,696,394B。Unsigned APK SHA256：`f08b69359446581532e6f7c4e3821bd5884dfb795659d9586c556f54605f2084`，80,507,147B。

## manifest计数纠正与构建身份

原manifest的files map已包含862份，但source_count/java_source_count误继承861/572。已逐源核对并在独立后继元数据中纠正为862/573；map、每个源字节和嵌入APK的构建身份均不变，未因这个元数据更正重建APK。生产Java仅按`src/**/*.java`统计，不能把另外5份编译辅助/测试算进去。

公开manifest SHA256为`1fa83ed73afc901989a1bcfd62d4989dbcbdaaa3a6965eaaa1b07f546d81b9fb`。原构建所读manifest SHA及纠正字段保留在[PUBLIC-SOURCE-SCOPE1006.json](PUBLIC-SOURCE-SCOPE1006.json)，不覆盖历史回执。

[SOURCE.patch](SOURCE.patch)是公开1000→1006差量；[BUILD-DELTA-FROM-ACTUAL1002.patch](BUILD-DELTA-FROM-ACTUAL1002.patch)是直接父1002→1006差量。SOURCE-DIFF中的原manifest SHA保留其生成时含义，以scope说明关联纠正件。本次文档不修改BUILD-CONFIG工具schema。

## 继承覆盖仍需明确

1000有自己的18角色完整JAR资格。1001的反馈/节点恢复及其它源码不同；1002又有Notes和城市相关专项；1006新增JD helper与协议接线。因此仅凭版本继承、五个producer-family map相同或Python消费者通过，不能声称全部Java生产类已在1006运行。

当前逐类lineage与具体缺口审查仍在进行。已指出ProductRequest需要区分Python消费者测试和真实Java生产执行；必要补验应绑定exact1006 JAR、原断言和真实CodeSource，并单独记账。既有1006窄资格保持原件，不把尚未完成的差集或测试写成通过。

## 手机历史与本版验收

最近一次只读手机身份为1002，SHA256 `69cf297ab2b31340da23f6b03bda1a5bf39be73aa10c9cd5a5cb76aa8e7e5a07`。这是最后已核时点，不保证以后没有并行升级；1006签装前仍须fresh核对。

- 997：LFM3 NotallyX保存/离开/重开逐字PASS并释放；携程和京东未完成。Mini5的一次后续尝试在首次输入前停止，不能评价模型。
- 1000：HOST18角色及签名完成；实际安装在APK写入前因前置版本变化停止，没有降级。
- 1001：LFM3 Notes真实成功；typed计算器原记录的HOST事后复验与新Phone执行不同，也不替代Mini5 generic。携程原20轮耗尽仍为失败。
- 1002：JD A02原14次模型/13步骤，最终确认过期；最后待确认提案尚未完整关联。1006提示不得提前被记为修复了该任务。
- 1006：所有Phone业务尚无新结果。Mini5 generic 137×24、LFM3笔记、携程、京东与49App应分别验证。

cleanup-only的未评估字段不能覆盖之前的业务原件；cleanup=true也不等于goal=true。原失败、启动unknown和未开始均保留，不靠重试或更换版本改写历史。

最终验收要从普通Main保存并读回模型配置；AUTO案例还须确认automatic_target=true，分别记录精确前缀选择与本地模型目录选择。所有输入仅所属虚拟屏，核物理主/外屏、其它会话、业务新结果及自有释放。

USB断开、无线调试关闭、锁屏、折叠、重启自举、被杀恢复、热控和跨App任务仍需独立实测。原300秒/20轮、AX2500ms、900/120、480px和5秒锁门不变；不因文档更新扩大验收范围。
