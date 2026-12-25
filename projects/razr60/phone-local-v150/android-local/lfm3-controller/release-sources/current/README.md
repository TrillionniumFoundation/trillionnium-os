# Hepta 592：手机本地模型与后台应用操作

本目录对应 **592 revision 1**。完整公开投影包含796件源码文本、全部551件生产Java和2474个应用类；owner完整构建有1935件输入和74个native成员。592完整构建、限定HOST资格、原证书签名、保留数据升级及本集合的一次独立公开重建均有原件。公开unsigned未签名、未安装。[源码来源](SOURCE-PROVENANCE.json) · [构建比较](PUBLIC-BUILD-COMPARISON592.json) · [592安装](INSTALLATION592-FACTS.json)

**最终保留模型已确定为Qwen3.5-4B Q4_0，NPU、8192上下文、4线程。模型清理尚未执行。** 592已核实Qwen Notes目标通过，三件独立最终模型关闭原件仍待补。独立Stop、计算器、携程、小米购物及其它App的592完整实机验收尚未完成，不宣称全部核心业务或所有App通过。[分项状态](STATUS.json)

## 592手机证据

| 项目 | 已核事实 | 仍待完成 |
| --- | --- | --- |
| Qwen Notes | 一次手机本地模型决策、五个接受的typed子动作；保存、列表重开和标题正文精确读回通过；runtime与目标验证通过，主屏输入为零；内外层显示、任务和helper有连续两轮缺席证据 | App摘要报告原Process exit 0；最终App session-close、native session result、generation cleanup三件独立原件仍待核验，单请求收据不能代替最终close |
| 独立Stop | 第一轮在已建控制页的capture锁竞争处停止，未Start、未Stop，原自有外层已释放；第二、第三轮在原create取得锁前拒绝，没有Phone调用、VD或STATE | 尚未验证592初始化中或生成中取消；短任务完成后的Stop也不证明这些阶段 |
| 计算器、携程、小米购物 | 原入口及各自结果要求保留，592前置拒绝不计业务通过 | 同版业务、模型关闭与资源清理仍待实测；登录页、数据错误和未Start均不算成功 |
| 专用首页、通讯录及其它App | 当前控制器与只读首页计划可按原准入使用 | 启动、单次AX读取、模型业务与清理分别记账，不以清单代替结果 |

这次携程创建拒绝的保存原件命中了一个当时运行的Notes后台控制页，其owner后来已自行释放。它不能解释成“携程被主屏同名App挡住”。后续仍有外方机票作用域活动的报告，新任务必须通过当前身份和完整准入；一次释放不证明整机空闲。

benchmark helper新增的同一互斥锁取得前5秒等待只有两项HOST真实锁用例通过。它不改变driver的create锁，不是全入口排队修复，也不是手机Stop通过。

## 591到592的变化

592只改变Manifest版本值、MainActivity和TaskStartReadiness。普通“开始任务”要求已启用通用任务，或已选择后台空间和应用；条件不足时显示“请启用通用任务，或选择后台空间和应用。”勾选状态以当前页面为准，不因旧默认值反复切换。

2474类中2467类逐字相同、7类改变；74native全部保留。当前HOST新增组为18案32检查，继承的591组及590登录返回Java/reader组分别列明，没有重计为新执行。历史budget36仍保留35通过、1失败。[HOST资格与原失败](HOST-QUALIFICATION592.json)

## 589的32请求比较：仅作历史结果

正常ABBA四批各8请求，顺序为Qwen正序、Mini15正序、Mini15反序、Qwen反序。32请求的原normal关闭证据齐备，四个外层作用域已释放。这些是实际589记录，没有转记成592样本。

| 模型 | 严格gold得分 | 非Flight得分 | 首请求回调耗时中位数 | 同worker第二请求中位数 |
| --- | ---: | ---: | ---: | ---: |
| Qwen3.5-4B Q4_0 | 12/16 | 12/12 | 13.1025秒 | 2.810秒 |
| MiniCPM5 15B compact | 14/16 | 12/12 | 19.4915秒 | 3.745秒 |

Mini15严格得分更高。最终选择Qwen依据这次延迟、较小的2,583,221,408字节资产及当前业务覆盖，没有普适模型优胜结论。首请求不等于清缓存或低温冷机，回调耗时也不是RAM峰值、DSP分配或逐算子NPU测量。私有输入语料与gold不公开。[历史模型资料](MODELS.zh.md) · [证据范围](STATUS.json)

## 用户入口与覆盖

用户从包名 org.trillionnium.hepta.local 对应的原生launcher进入MainActivity。手机模型worker生成工具调用，App负责业务broker和自有虚拟显示；自动验收的BackgroundControlActivity是独立测试控制页。旧实验Hepta图标或OwnerOpen辅助入口不能代替当前产品入口。[操作说明](USER-GUIDE_ZH.md)

四个typed业务、通用页面读取/搜索、专用只读首页与通讯录分别有验证条件。保存的589工作资料库存有61个launcher包、62个组件；历史53目标矩阵和原47项首页runner是不同子集，均不能称为592新鲜全量通过。飞书和微信已有保留旧detached recents、创建自有新后台task的原路径，仍是待测项。

17个媒体条件项及相机都有保存的launcher登记；限定HOST审阅尚未找到它们已证实无播放／无采集的静态落地页。每项保留pending，不按“媒体类”永久排除。文字目录、菜单或关于页需有具体入口证据；静音不能规避播放问题。包名和组件见用户说明的静态入口表。

零主屏输入不等于零资源影响。主屏人工同时操作、jank、热、拔USB独立连续运行和重启恢复仍没有本版完整实测。

## 完整公开重建

本796集合已实际执行一次原八步离线builder。全部2474类、完整JAR、应用与依赖DEX、资源、74native均与owner一致。JAR为7,345,930字节，SHA256为 `2677eee37c88672ac2e270ccb13abd3e70145f15092bcee4c9cd142d9ea03b1d`。

公开unsigned为80,151,923字节，SHA256为 `2a3303beb4985aa796027fdd79f6c06eb1cb087cc83c9003ac58bb3c008fb5e3`。私有包104项、公开包101项；99共用成员相同，两个差异仅为公开build identity和授权synthetic corpus，三件私有资格assets排除。95项共用runtime及全部74native一致。Git不含二进制、权重、密钥、私有gold、原始AX、截图、账号或私人主机路径。[八步与输入](BUILD.md) · [实际结果](PUBLIC-BUILD-RESULT592.json)

## 历史与清理

586 Notes业务通过、正常退出失败及随后定向恢复成功继续保留，原失败未改写。[586原事实](PHONE586-NOTES-EXIT-FACTS.json) 588的Notes、计算器和携程记录保持原版本归属，不替代592验收。[588业务事实](PHONE588-ACCEPTANCE-FACTS.json) · [588 Notes补证](PHONE588-NOTES-FACTS.json) · [逐版本记录](VALIDATION.md)

历史HOST删除量和共享文件系统同期净空闲变化仍分别报告。[原清理事实](HOST-GENERATED-CLEANUP-FACTS.json) Qwen4旧43路径复核有42项已缺席，仅剩310,816字节manifest，不能继续按旧完整权重大小列待删，也不把此前缺席归功于本轮。

最终模型清理按原45项及Mini15的29项计划准备，执行仍须通过新鲜库存、FD/maps占用和idle核验。全App通过或独立Stop成功不是新增清理前提。本草稿没有新增Phone删除或腾空间声明。
