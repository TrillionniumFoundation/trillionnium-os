# App 覆盖矩阵：579 真实结果与 581 待验

本表承接 53 个业务 App 加 8 个辅助包的范围映射。579 已有命名自然笔记完整通过；航班、商品、无 App 名笔记和通讯录按各自原失败记录。581 已构建签名，尚未安装，所有 581 手机业务待验。目录候选≠现场可启动≠业务通过，历史记录不移作本版通过。最新阶段见 [STATUS.json](STATUS.json)。

## 范围与计数

558 PM 原流有 62 个启动组件、61 个包：47 个普通 App、3 个专项、3 个旧暂缓项、8 个辅助包。所属 inventory 汇总当时因 catalogue decode 失败；后来仅在 HOST 用同字节 java 和保留的完整 JDK 重放原输入成功，旧裸 java 缺 libjli。这不是新 Phone catalogue 或 579 admission。[I1、I2、I4]

最后完整的 53 个业务标签目录来自 556；七个 Explicit 目标由 558 原选择确认。后续仍须由当前选择器绑定标签、包、工作资料及安装身份。相机、飞书、微信的旧暂缓不永久继承为新版“不支持”。[I3]

| 口径 | 已收原件结论 |
| --- | --- |
| 原 47 计划 | 47 个范围条目，原计划初值 NOT_RUN |
| 558 普通 App 完整业务 | 2 个 App、3 个 case：计算器一次，NotallyX 的 Qwen/Mini5 各一次 |
| 558 无模型 Explicit | 7 次尝试，6 次首帧/完整 AX/清理通过；其中日历、指南针、时钟停在首次设置 |
| 558 专项 | Moto 原限定合同完成；Flight 和 Product 各失败一次 |
| 历史模型 SingleAX | 556 NotallyX、557 计算器及 Calendar/Clock/Dialer/Messaging 单字段读取；后四项各 2 模型轮/0动作，独立模型/目标/清理成立；欢迎页不算业务 [S557] |
| 579 完整业务 | 明确命名自然笔记 1 个原任务，29 独立原件全链通过 [N579] |
| 579 模型 SingleAX | 0 份已收通过回执，待实际任务 |
| 579 Explicit 首帧 | 0 份已收通过回执，待实际任务 |
| 579 其他范围 | 除下面明确已有 579 原件的场景，其余仍未验；不把未测判为永久不支持 |
| 581 同版手机 | 未安装，完整业务/SingleAX/Explicit 均无本版通过回执 |
| 辅助 8 包 | 不计业务通过 |

不同口径有重叠，不相加成通过总数。业务以原 capture、App 结果和独立回读判断；后续 release 的 cleanup-only 投影不覆盖先前业务。

## 47 个普通 App

下表历史列保留各自原版本；末列只记录 579 原件，581 全部另待实测。单字段模型读取、无模型首帧、首次设置和完整业务分列。

| 序 | App / package | 完整业务（原版本） | 模型 SingleAX（原版本） | 无模型首帧（原版本） | 阻挡或未运行范围 | 579 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 计算器 · `com.motorola.cn.calculator` | 558 Qwen：731×29，独立读 21,199；1 模型 / 8 输入 [B1] | 557：单字段通过 [H2] | 558：通过 [E1] | 完整计算与旧单字段读取分开。 | 待验 / 未运行 |
| 2 | NotallyX · `com.philkes.notallyx` | 558 Qwen、Mini5：各 1 模型 / 5 输入，保存→列表→重开核对 [B2、B3] | 556：单字段通过 [H1] | 558：通过 [E2] | 566 的自然 owner 拒绝及另一历史变化失败保持原结论。 | 命名自然笔记完整 PASS [N579]；无 App 名请求模型选中后业务前失败，恢复不算业务 |
| 3 | 通讯录 · `com.android.contacts` | — | — | — | 558 未运行；556 误入 General 域失败 [H3]；新版使用独立 Contacts 模型入口。 | 专用模型域实际启动失败；侧根及清理回执问题，0模型业务；581修复待实测 |
| 4 | 电话 · `com.android.dialer` | — | 557：真实模型单字段通过 [S557] | — | 558 未运行；历史模型读取不含拨号；当前版本未重验。 | 待验 / 未运行 |
| 5 | 信息 · `com.android.messaging` | — | 557：真实模型单字段通过 [S557] | — | 558 未运行；历史只读范围不含发送；当前版本未重验。 | 待验 / 未运行 |
| 6 | 百度地图 · `com.baidu.BaiduMap` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 7 | 百度 · `com.baidu.searchbox` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 8 | 番茄免费小说 · `com.dragon.read` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 9 | 最美天气 · `com.icoolme.android.weather` | — | — | 558：首帧、完整 AX、清理通过 [E3] | 首页语义和业务未验证。 | 待验 / 未运行 |
| 10 | 京东 · `com.jingdong.app.mall` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 11 | 联想 · `com.lenovo.club.app` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 12 | 应用商店 · `com.lenovo.leos.appstore` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 13 | 联想扫描王 · `com.lenovo.lfh.smartscanner` | — | — | — | 558 未运行；采集型入口启动行为未核 | 待验 / 未运行 |
| 14 | 智享家 · `com.lenovo.octopus` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 15 | 想帮帮 · `com.lenovo.xbb` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 16 | Moto 打印 · `com.lenovoimage.MotoZXPrint` | — | — | — | 558 未运行；原只读候选；未见该版 Start/完成原件。 | 待验 / 未运行 |
| 17 | 摩天漫游 · `com.moto.redteamobile.roaming` | — | — | — | 558 未运行；原只读候选；未见该版 Start/完成原件。 | 待验 / 未运行 |
| 18 | AI 翻译 · `com.motorola.aitranslation` | — | — | — | 558 未运行；采集型入口启动行为未核 | 待验 / 未运行 |
| 19 | 录音机 · `com.motorola.audiorecorder` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 20 | AI 通话 · `com.motorola.callassistantui` | — | — | — | 558 未运行；原只读候选；未见该版 Start/完成原件。 | 待验 / 未运行 |
| 21 | 日历 · `com.motorola.cn.calendar` | — | 557：欢迎页文字的模型单字段读取 [S557] | 558：首帧、完整 AX、清理通过 [E4] | “欢迎使用日历”及同意入口；未接受条款、未进入正常日历业务。 | 待验 / 未运行 |
| 22 | 指南针 · `com.motorola.cn.compass` | — | — | 558：首帧、完整 AX、清理通过 [E5] | “欢迎使用指南针”及权限/同意入口；无方向功能验收。 | 待验 / 未运行 |
| 23 | 时钟 · `com.motorola.cn.deskclock` | — | 557：欢迎页文字的模型单字段读取 [S557] | 558：首帧、完整 AX、清理通过 [E6] | “欢迎使用时钟”及同意入口；未建立闹钟或验证时钟业务。 | 待验 / 未运行 |
| 24 | 摇摇乐 · `com.motorola.cn.dicegame` | — | — | — | 558 未运行；游戏/音频演示启动行为未核 | 待验 / 未运行 |
| 25 | 相册 · `com.motorola.cn.gallery` | — | — | — | 558 未运行；原16候选中，后续安全子集排除；启动后媒体行为未证实。 | 待验 / 未运行 |
| 26 | 健康检测 · `com.motorola.cn.lrhealth` | — | — | — | 558 未运行；采集型入口启动行为未核 | 待验 / 未运行 |
| 27 | AI 画师 · `com.motorola.createwithai` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 28 | 手机管家 · `com.motorola.deviceshield` | — | — | 558：失败，无首帧 [E7] | 原 cleanup_unknown 保留。后来升级后旧 scope 已不在当前现场；未执行的旧退役方案不算恢复成功。 | 待验 / 未运行 |
| 29 | 杜比全景声 · `com.motorola.dolby.dolbyui` | — | — | — | 558 未运行；游戏/音频演示启动行为未核 | 待验 / 未运行 |
| 30 | 抓摩豆 · `com.motorola.gamehub` | — | — | — | 558 未运行；游戏/音频演示启动行为未核 | 待验 / 未运行 |
| 31 | 超级互联 · `com.motorola.mobiledesktop` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 32 | 八音盒 · `com.motorola.musicbox` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 33 | AI 收藏 · `com.motorola.myfavorite` | — | — | — | 558 未运行；原只读候选；未见该版 Start/完成原件。 | 待验 / 未运行 |
| 34 | 滚珠迷宫 · `com.motorola.play` | — | — | — | 558 未运行；游戏/音频演示启动行为未核 | 待验 / 未运行 |
| 35 | 美图秀秀 · `com.mt.mtxx.mtxx` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 36 | 网易云音乐 · `com.netease.cloudmusic` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 37 | 爱奇艺 · `com.qiyi.video` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 38 | 微博 · `com.sina.weibo` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 39 | 快手 · `com.smile.gifmaker` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 40 | 今日头条 · `com.ss.android.article.news` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 41 | 抖音 · `com.ss.android.ugc.aweme` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 42 | QQ音乐 · `com.tencent.qqmusic` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 43 | 小红书 · `com.xingin.xhs` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 44 | 优酷视频 · `com.youku.phone` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |
| 45 | 浏览器 · `com.zui.browser` | — | — | — | 558 未运行；原入口审阅待办 | 待验 / 未运行 |
| 46 | 超级文件 · `com.zui.filemanager` | — | — | — | 558 未运行；原只读候选；未见该版 Start/完成原件。 | 待验 / 未运行 |
| 47 | 哔哩哔哩 · `tv.danmaku.bili` | — | — | — | 558 未运行；自动播放/音频采集未排除 | 待验 / 未运行 |

## 专项和历史暂缓项

本节六项在 579 均待验 / 未运行；下面只保留原 558 结果。


| 范围 | App / package | actual558结论 | 精确范围 | 原件 |
|---|---|---|---|---|
| S1 专项 | 携程 · `ctrip.android.view` | 模型业务失败 | 558两模型/两动作，日历日期复读被拒；query未accepted。与557登录页阻挡分开。579已选择/独立读回2027-01-20且query曾accepted，后登录页及陈旧帧拒绝，未获航班业务PASS。 | F1 |
| S2 专项 | 小米商城 · `com.xiaomi.shop` | 模型业务失败 | 558一模型/三搜索输入已接受；FRESH_CAPTURE_LIMIT，结果/详情未验证；579三个搜索输入接受后仍loading，完整详情未通过；581加载语义修复仅HOST已验。 | F2 |
| S3 专项 | Moto笔记 · `com.motorola.stylus` | 原限定业务合同完成 | 558 LFM完成正文→列表→同一条目重开；范围见B4，不等同Notally完整新建合同。 | B4 |
| H1 旧计划暂缓 | 相机 · `com.motorola.camera5` | 本次558未运行 | 两个launcher；旧543暂缓不是当前拒绝证明。需确认确切入口且不启动拍摄/录制。 | I1、I2 |
| H2 旧计划暂缓 | 飞书 · `com.ss.android.lark` | 本次558未运行 | 旧543 existing/unknown task理由不永久继承；按未来当前合同重判。 | I1、I2 |
| H3 旧计划暂缓 | 微信 · `com.tencent.mm` | 本次558未运行 | 旧543 existing/unknown task理由不永久继承；按未来当前合同重判。 | I1、I2 |

**Flight558**：原owner已识别，终态错误 `GENERAL_CALENDAR_TOOL_ONE_DATE_REOBSERVATION_WITHIN_ORIGINAL_OVERALL`；result proof为 `OBSERVED_CALENDAR_YEAR_REQUIRED`，停在calendar，`actual_query_accepted=false`。模型进程正常退出、cleanup已知，业务目标仍失败。557曾到登录页并早停是另一版本的历史事实；本558记录不支持“已到登录页”的说法。[F1]

**Product558**：三个搜索输入已接受，但全流程共享capture预算耗尽，终态 `FRESH_CAPTURE_LIMIT`，结果卡/详情未验证。579 保留分阶段预算与原时限内采样，HOST 结果不计手机通过。[F2]

**Moto558**：真实LFM任务退出0、receipt有效，原 `notes_save_list_reopen` 合同的completion_verified和goal_independently_verified为true。原证据包含模型发起笔记、观察到正文、返回已观察列表、由模型点击同一正文条目重开。typed create-workflow首个子动作因stale未验证而停止，notes_create_workflow_verified=false；随后模型独立动作形成上述完成证据。正文匹配为原允许的 `body_plus_observed_40_lf`，不是raw_exact。新数据库记录身份、持久化原始字节、列表视觉裁切均未核验。因此单列“原限定业务合同完成”，不等同Notally精确新建标题/正文全链，也不抹掉真实模型完成结果。[B4]

## 辅助包（不计业务通过）

| 包 | 分类 |
|---|---|
| `org.hepta.directarm64` | 辅助不业务；当前UI标签未补造 |
| `org.hepta.directarm64.current` | 辅助不业务；当前UI标签未补造 |
| `org.hepta.directarm64.currentvisible` | 辅助不业务；当前UI标签未补造 |
| `org.hepta.directarm64.lan` | 辅助不业务；当前UI标签未补造 |
| `org.hepta.directarm64.nativeworkspace` | 辅助不业务；当前UI标签未补造 |
| `org.hepta.directarm64.v9` | 辅助不业务；当前UI标签未补造 |
| `org.trillionnium.hepta.local` | 辅助不业务；当前UI标签未补造 |
| `org.trillionnium.owneropen` | 辅助不业务；当前UI标签未补造 |


## 新任务的晚绑定

历史业务保留原版本，需要新版验收的项目再取当前原件。每次绑定真实已安装版本、已发布 controller、固定输入、当前目录及安全选择范围；历史 label 和 package 不授予当前权限。

普通只读指令沿当前 UI 的实际标签写：“在〔所选 App 名称〕里读取当前页面一段已经显示的文字。”Contacts 走独立模型域。电话、信息不因在表中就获得拨号或发送许可。媒体、相机、录音、健康测量与音频演示缺少安全启动证据时保持待入口审阅。

既有筛选的 16 个候选不是 16 个已执行，后续还排除了相册与 Contacts。549 全 47 runner 只有 0 个完成 case，不能当成功矩阵。本次文稿没有新 Phone、模型、测试或执行器。

## 去标识证据索引

仅给原报告名、长度与 SHA-256，不公开手机 AX、私有路径和任务标识。完整历史索引原稿为 30,368 B / 02d53f897eccefb8b218016e4f20baa17d7e70256e5809b40f2834968eab6d0c。

| 标签 | 原件 | SHA-256 |
| --- | --- | --- |
| I1 | PLAN.json，61679 B（范围见对应表项） | 2caa6c06819f465bdf5aa5afd433578a96e45b25255eb767afb752d2810f1817 |
| I2 | pm-before-launchers-u10.stdout，9110 B（范围见对应表项） | 504c2a46cfffab910dbf4a8832a96b36f38135cb8d502123dd167a638a5a015d |
| I3 | CATALOGUE.json，68211 B（范围见对应表项） | ef83748b45c155931a21a6a35c2b024618a148f3850efbd3ec2361cb09ab0a33 |
| E1 | RESULT.json，3173 B（范围见对应表项） | b90af6a0f4d71069a49c406287a7d034bb707951a0bd4817073b16792c674965 |
| E2 | RESULT.json，3173 B（范围见对应表项） | c0c1d93556ec9a13afd8f0732a3e3f31f2c7d3be02eb53763bc3349d256ef791 |
| E3 | RESULT.json，3173 B（范围见对应表项） | 45cd1c043e8fa1b58c88ee9ab11cf2c39a87a318608e91911fc6e0c84ac38f95 |
| E4 | RESULT.json，3173 B（范围见对应表项） | 3a58817781be55f2cce5853999d7c39327b76ffb379270582d2e7f6dd369ceaa |
| E5 | RESULT.json，3173 B（范围见对应表项） | 8df15eda8889afd8f499261eb6ff3d7b1794f52458f7c91c29cad8a0a709328e |
| E6 | RESULT.json，3173 B（范围见对应表项） | 531299aede17c3300bf175d9dd8180c1b9b159c7d8a97779dc25a3930a5d94f2 |
| E7 | RESULT.json，737 B（范围见对应表项） | 7eb5536b2deb21ee8ab9b9446dec975a08100f91f3caab1bfe4cc4cad56f642d |
| B1 | after-capture-general-04.json，70101 B（范围见对应表项） | 898e61dc880171459909e86f44c04db0263d84b681b49aec184b1fadf8fbcf89 |
| F1 | after-capture-general-04.json，43404 B（范围见对应表项） | 4bc1bd113eccd2d13581f575d27e4ab6bedb7893526fe1802d09e056c01f593d |
| B3 | after-capture-general-04.json，211963 B（范围见对应表项） | a22be68d946d1fa0bc6cea1062c1e675018182fa3ef3006bb94253d701a54362 |
| B2 | after-capture-general-04.json，217266 B（范围见对应表项） | e5dd23bd622b59d639f3ab29066197296e664382bdded364b7a30555a7fcbb01 |
| F2 | after-capture-general-04.json，157912 B（范围见对应表项） | 6e521ac4d7810041a93529f6f6a49e9f31d50a402701f6135d4a755ff2916ef7 |
| B4 | after-capture-task-result.json，77285 B（范围见对应表项） | 4c8b073e738766da9713eea71c43182bffab7f7a4269cdbbeb72ee2914010bac |
| H1 | RESULT.json，35488 B（范围见对应表项） | 8a41c35c675efdba0cc83dbeb840fdf925b1763b2ecf8835a32670d91d97e40e |
| H2 | RESULT.json，35792 B（范围见对应表项） | 78bc7eaf310442aca3a80a4c1aa0a29e8d04b8e1ee0f8a8dc687cf1047fb00f7 |
| H3 | RESULT.json，76854 B（范围见对应表项） | a7c8e7b892e6c07c1c45f793e96bd9b502cd7f51cc1045ec5da1e736a5526f6c |
| P1 | RESULT.json，1260 B（范围见对应表项） | 52f45789af22f78f75747fa702afe549408d23a025243eb925e73ac9b0e93a16 |
| S1 | LAUNCH-SELECTION.json，6789 B（范围见对应表项） | b73dd0f254e5bf5cc21b115b0452a78a6b4d3a84bbc547a0afdeb1d69a40b997 |
| L1 | ROOT-ARGV.json，790 B（范围见对应表项） | 62fa07c472fc34ddd7593e7d3791373f9a071be78aa920032c4d9b42af2953eb |
| I4 | 原 catalogue/JDK 的纯 HOST 重放 RESULT.json，4170 B | 90377386afde04d2df170984274364b0df905b29805cf9ecddd0fa556e631811 |


## 本次补充证据

- [N579] 同一原命名笔记任务完整消费 RESULT：36,786 B，SHA-256 d807465482cf0d0ca034db8f374e1e06c71747353f1a4d5849bdd76349582b58。29 独立原件、1模型/5子动作；旧 collector 失败与旧 STATE 未修改，无新业务执行。
- [S557] 四项历史模型读取的原件 join：SCOPE.json 15,743 B，SHA-256 0ccdf9cc81cd81fc1dcf0e226884d18fb2092fb4120158e05aa93c14e3a40013。真实 capture 的模型 proof 与 release cleanup-only 分开；它们不是 579 或 581 新执行。
