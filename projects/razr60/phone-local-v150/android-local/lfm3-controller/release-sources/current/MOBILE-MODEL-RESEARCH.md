# 手机本地模型、后台执行与测量边界

本页对应623实际安装检查点。完整621提前绑定、620诊断界面、616文本runner和618VLM目录身份修复均保留；623增加Sico原提示四字段投影与携程准备阶段typed ReadChanged收敛。完整公开构建和正常升级完成；当前623 Main LFM3 Calculator通过，同版携程未完成，620 Calculator/Notally、618 Sico失败与HOME历史分别记账。[当前状态](STATUS.json) · [详细模型表](MODELS.zh.md)

## 本机运行与外部验收的边界

普通任务由手机上的Android任务循环调用本机模型worker。模型只提出受约束动作；Android层在实际用户、安装、任务、窗口、节点与时限检查后执行，并重新获取目标画面。特权后台代理由手机本机启动并通过本机socket通信，HOST负责部署、验收与原件采集，不是inner broker或模型推理服务。

本机设计仍依赖实际root授权、无障碍与工作资料状态。商城、携程或Web目标可需要网络和登录。源码级“本机执行”、原任务外部模型0、主屏输入0，与物理拔USB/断网、锁屏或重启后持续执行是不同结论，后一组没有由源码或HOST资格代替实测。[任务循环](source/src/org/trillionnium/hepta/local/GeneralAppSession.java)

启动到最终结果必须持续绑定同一目标与资源。只有launchDisplayId不能证明Android没有复用旧task；输入前须核实际task/window/display，收尾再核live、recents、VD与worker。用户主屏的任意像素变化不必然停止任务，但非原子采样不一致或其他Hepta后台会话会令原守卫拒绝。零物理输入不等于已证明任意人工并行。

## 623当前证据与620历史性能

623从实际621保留七项运行配置合同和74个native成员，安装时保留Qwen，后由普通UI保存LFM3再完成计算器1提案/10真实键/437及内外清理。另一次BackgroundControl携程在本地确认未获批准后超时，goal仍false；普通Main携程角色限制另行保留。Sico四字段投影不新增动作或改变answer终止与独立PASS标准，本版视觉业务仍需原件。

620 LFM3 Calculator/Notally各有完整业务证明，App请求为7.419s与5.414s，SDK生成TTFT为754.270ms与198.828ms，decode约37.0385与42.2020tokens/s。两项是不同cold工作负载各一例，含hash/create准备；软件HTP0/no-fallback不等于独立硬件trace。[620指标](PHONE-MODEL620-LFM3-FACTS.json) · [623业务](PHONE-CALCULATOR623-LFM3-FACTS.json)

## 618连续调用与业务失败分别记录

一次普通Sico计算器任务已完成两轮模型调用。实际只有第一轮清除点击，第二轮返回算术文本便结束；独立证明为按键数0、完整表达式未观察到、等号未接受，所以业务仍为FAIL。原任务和资源记录报告模型退出0且回执有效，broker和内外资源正常收尾。此处尚未包含独立native两轮计时或raw输出采集，未据此填TTFT、token/s或内存指标。[本版案例事实](PHONE-CALCULATOR618-SICO-FACTS.json)

实际源码确认calculator_progress完整进入Sico提示，包含实际屏幕按键、原算式和禁止心算替代的要求。answer在未开放success时保持partial并结束任务；本轮不改成功定义、不把模型答案当业务证据。当前Notes、Ctrip业务仍待本版原件；HOME两项初始观察与清理已独立核验，零模型、零目标输入，余45项未运行，不能计入模型业务成功率。[HOME事实](PHONE-HOME618-FACTS.json)

## 615失败与618目录修复

615的一次普通Sico Calculator已完成截图推理并接受一次点击，之后第二请求在native执行前失败。独立stderr为“resident private directory changed”，实际worker退出78；Java的下一次活worker/请求归属门因此拒绝。初次内存准入和model/native完整校验曾通过，不把这个失败归为模型从未启动或NPU不可用。[原脱敏指标](PHONE-MODEL-CALCULATOR615-SICO-FAILED.json)

旧helper比较持有目录FD与重新打开的规范目录时，同时要求nlink、size、mtime、ctime相等。正常创建下一轮目录、同值chmod或文件创建恰好位于两次stat之间，会触发这种比较。618仅将目录比较改为真正的身份字段：两个对象都为目录，dev/inode/完整mode/UID/GID相等。0700、owner、canonical无符号链接、关闭错误拒绝和resident初始目录身份门不变。

文件same_stat、输入hash/readback、输出父目录检查及Java原worker存活/归属门保持原字节。目录的动态元数据不再冒充目录身份，但inode或权限变化仍拒绝。原Android错误没有记录具体目录/字段；测试复现和代码修复不提供该缺失的现场细节。

真实生产C函数在HOST文件系统中完成24例66检查，覆盖三个合法interleave和替换inode、模式、owner、符号链接、文件变更反例。公开portable只复跑候选同一范围；不是Android连续模型调用。[可移植结果](tests/native-directory-identity/RESULT.json) · [生产源码](source/native/vlm-worker/native/private-io.inc)

## 测量如何比较

| 测量 | 包含什么 | 不能替代什么 |
| --- | --- | --- |
| hash/create/prepare | 完整文件验证、加载和worker准备 | 生成TTFT |
| App call→callback | 此次模型调用的App侧区间 | 完整工具任务、业务核验和清理 |
| SDK TTFT | 对应SDK定义的生成段首token时间 | 未采集的路由请求或端到端首响应 |
| prefill、constrained decode | 原引擎报告的具体阶段 | 跨tokenizer、不同输出约束的公平胜率 |
| RSS/PSS/VmHWM | 被采样进程的页或高水位 | 整个GPU/DSP、驱动、系统缓存和整机峰值 |
| HTP0/GPUOpenCL日志 | 软件后端与原执行记录 | 独立PMU、逐算子归属或功耗 |

615 Sico首轮App47.030671024s、native46.477992274s；语言HTP0，视觉GPUOpenCL/Adreno830，prompt2999含image1000，generated75。它没有TTFT原值，并且最终业务失败。605、609的短Notes提案有不同prompt、输出及冷暖状态；不能将其token/s直接作为视觉多轮业务的质量或速度排名。[模型计时表](MODELS.zh.md)

605三例覆盖两个App，609有一项真正无App名的Qwen路由笔记。其独立路由App/native请求与最终worker退出叶的采集限制各自保留。不得以task/resource的embedded数据冒称另有独立原文件。

589的32请求ABBA是四固定案例、冷暖、两模型与两次重复，不是32个完整App业务。原GOLD英文enum未在请求中声明，字面匹配与语义质量不同；准备、冷/暖和完整任务耗时应分别记录。[原比较](BENCHMARK589-PAIRED32.md) · [解释](BENCHMARK589-CONTRACT-INTERPRETATION.json)

## 完整来源、native与继承

623完整编译561个Java源和2,517类。相对621仅Manifest与四个Java叶变化，2,490类原字节同、27类变，74native全同。正式完整JAR新执行406例993检查；公开合成fixture另为43/250，不叠加成业务数。共享Broker的Web方法做常量池解析后的路径比较，原raw字节不同如实记录。[本版比较](PUBLIC-BUILD-COMPARISON623.json) · [资格](VALIDATION.md)

以下618数据保留原版本范围。

618完整Java编译保留558源和2,502类。相对616，2,500类逐字相同；变化的两个类只对应新VLM固定身份与引用。native73项相同、VLM runner一项替换，616文本runner更新原样保留。相对更早615则是72项相同和两项替换。安装前驱与历史artifact比较域分别记账。[公开完整比较](PUBLIC-BUILD-COMPARISON618.json)

616的331例1,587项资格由精确class桥继承，不写成618新增执行；显式prefill诊断的原23例82项仅证明HOST请求合同，不证明CPU/HTP数值等价或五组实际样本已经完成。普通GUI请求prefillCase为空，没有加入每轮CPU参考或自动fallback。

公开构建使用固定的74个native成员；它证明APK装配与正式来源一致，不冒称通过旧text recipe重新生成了616当前text二进制。VLM新ELF另有本次真实Android编译与SDK闭包原件。公开排除模型权重、私有资格资产、owner原文、设备身份、签名凭据和HOST绝对路径。[构建说明](BUILD.md) · [公开边界](PUBLIC-SOURCE-BOUNDARY.json)

## 更大模型与实际可用性

Mini5的历史完整Notes和Mini4.7的原生生成必须保留，但旧Mini5 29文件包已经退役，不再称当前可切换。文件大于RAM仍可能通过映射、专家流式和缓存运行；激活参数不代表下载量、常驻内存或完整任务速度。

Qwen4等作者项目的不同设备、后端、草稿与专家路由条件保留在[MoE研究](MOBILE-MOE-RESEARCH.zh.md)。新的GUI模型卡、HOST完整下载和菜单候选不自动证明本机NPU工具合同、工作资料隔离或业务成功。本版Sico双文件已有普通导入与安装保留证据，两轮连续调用也已记录；完整业务成功仍需新的实际工具和目标证据。

## 清理与历史事实

历史手机退役45＋29＋8共82文件、36,318,814,449逻辑字节只计一次，后来的模型导入另列。该历史不能推成“当前手机只剩Qwen”。

HOST旧69组清理已删除33,557叶、4,545,312,639逻辑字节。后续九组旧构建中间件删除7,469叶、314,690,603逻辑字节、332,967,936分配字节；该次df净增193,835,008字节。再后六组605中间件删除5,004叶、209,857,866逻辑字节、222,101,504分配字节，df净增214,245,376字节。每批是独立已完成原账，重复尝试不再计数。

另一次已完成的19组旧609/612/614构建中间件清理删除17,519个文件、646,448,948逻辑字节，0冲突，df净增211,955,712字节。13个完整JAR/APK、3个unsigned APK及所有源码、native、工具链和原资格证据均保留；这些是新增批次，不重计历史组。[该批事实](HOST-CLEANUP-19GROUPS-FACTS.json)

df净差受同期写入影响，不等于文件独占释放量。源码、完整JAR/APK、唯一native、签名与模型最终版、资格和失败原件继续保留；新候选清单不算已经删除。当前业务清理、模型staging与HOST构建垃圾也分别处理。[版本化手机结果](PHONE-RESULTS.md)
