# Hepta 592 用户操作说明

本说明对应592公开源码和已核实的592安装事件。每次运行前仍须核对实际安装与当前页面；旧控制器不能操作后续安装。592已验证一项Qwen Notes保存、列表重开与精确读回，内外层退出原件齐备，三件最终模型关闭原件仍待补。592独立Stop、计算器、携程、小米购物和其余App完整验收尚待实测。[状态](STATUS.json)

最终保留选择为Qwen3.5-4B Q4_0、NPU、8192上下文、4线程。589正常32请求比较属于历史：Qwen严格得分12/16、Mini15为14/16；项目根据Qwen较低的这组延迟、较小资产和业务覆盖作出选型，不把它称为所有任务的准确率赢家。

## 打开正确的入口

打开包名org.trillionnium.hepta.local对应的Hepta原生launcher，进入MainActivity。旧实验Hepta图标可能仍在；OwnerOpen等辅助组件不是当前产品入口。普通手机操作使用MainActivity，自动验收使用独立BackgroundControlActivity，两者不能混写成同一次用户体验测试。

先查看当前模型、开关、任务和诊断状态。592普通“开始任务”要求启用通用任务，或选择后台空间及目标应用；不满足时会显示“请启用通用任务，或选择后台空间和应用。”如果当前开关已经正确，无需重复切换。

若页面显示任务正在运行、清理未完成或等待确认，使用该任务所属域的现有停止／恢复入口。不要重复按开始、重置期限、改写偏好或删除journal，也不要操作另一owner的后台作用域。

## 模型、权限与工作资料

选定模型需要完整且匹配的文件，缺失时不能靠修改配置绕过检查。Git不分发权重。NPU配置表示请求该运行路径，不证明每个算子均在Hexagon上执行。[模型资料](MODELS.zh.md)

核对页面报告的Root、无障碍、工作资料及目标App条件。目标App应在被选择的工作资料中可用。商品与机票数据由目标App自己联网；Hepta无INTERNET权限不表示目标业务离线可得。读取权限或账号提示页本身不会使整个App永久不可测；本轮只读验收不代为确认权限、登录、条款、消息或订单。

## 输入任务并核对真实结果

现有任务框、应用选择和“自动选工作资料App”入口接受自然语言任务，仍受目录、目标用户、UID、任务、显示、观察时效与工具权限检查。每次只开始一项，待它的原结果和资源收尾明确后再继续。

| 任务 | 指令示例 | 应检查的结果 |
| --- | --- | --- |
| 笔记 | 新建一条笔记，标题为Hepta-592-验收，正文为仅用于本地后台验收。保存后返回列表并重新打开。 | 标题与正文逐字相同，包含保存、列表和重开读回；此示例会写入一条本地笔记 |
| 计算器 | 在计算器计算123+456，只查看结果。 | 表达式正确，真实结果579 |
| 文件搜索 | 在超级文件中搜索“hepta-background-check”，只查看搜索结果，不分享、不下载。 | query、搜索页和只读结果；打开首页不等于完成搜索 |
| 商品 | 搜索指定商品，只查看真实名称和价格，不下单、不付款。 | 真实商品字段；加载或数据错误不能作为零商品或成功 |
| 机票 | 在携程查询2027年1月20日北京到上海的单程机票，1名成人，经济舱，查看真实航班、起降时间和票价。不提交订单，不支付。 | 日期、路线、人数、舱位及真实航班卡；登录页和日期弹窗都不是查询结果 |

这些是可核验的示例，不是每行已通过。四个typed业务、通用页面读取／搜索及其它受限界面工具分别验证，不能据此承诺任意App的任意业务都已实现。

携程已接入查询后的窄登录返回路径：必须保留原已接受查询的证据，最多一次当前原AX返回，再以同目标的fresh完整航班结果验证。它不登录、不同意条款、不重复提交查询；返回后若仍为表单、登录或未知页，不能宣布查票成功。该能力的HOST资格与592真实游客路线通过是两回事。

## 专用后台只读入口

- DeviceShield／手机管家：通过现有“选择其他工作资料应用”选中当前“手机管家 · 工作资料10”，核对包名com.motorola.deviceshield，再用“查看所选应用后台首页”。这是专用只读观测，不启动General模型业务。
- 通讯录：使用“用本机模型只读通讯录”专用入口。General单字段或Dialer首页不能替代其专用读取与清理证明。
- 其它App：从当前登记目录和可见页面选择。只读首页、单字段AX与模型操作分别记录。飞书和微信已有保留旧inactive recents、创建自有新后台task的原路径；不得借用或删除旧task，也不因旧recent无owner就永久排除该App。

页面提示与实际任务域不一致时，应依据原任务归属使用对应恢复入口。“查看下一步”只定位页面上的真实控件，不表示清理已完成。

### 媒体与相机：具体入口待证清单

下表来自保存的589工作资料launcher库存，标签沿历史目录；没有把它当作592新鲜库存。限定HOST审阅尚未找到以下18包已保存且能证明无播放／无采集的静态首页。每一项都是pending，不是整类禁用，也不是已经观察到自动播放。

| 应用／包名 | 已登记Activity | 可验证范围与当前缺口 |
| --- | --- | --- |
| 百度 · com.baidu.searchbox | com.baidu.searchbox.SplashActivity | 文字搜索／目录／菜单可能可读；无已存静态落地页证明 |
| 番茄小说 · com.dragon.read | com.dragon.read.pages.splash.SplashActivity | 书名或文字目录候选；未证实启动无听书／广告播放 |
| 摇摇乐 · com.motorola.cn.dicegame | com.motorola.cn.dicegame.AndroidLauncher | 静态菜单候选；没有已存无音效／无互动首页证据 |
| 抓摩豆 · com.motorola.gamehub | com.motorola.gamehub.LauncherActivity | 游戏目录候选；没有已存无自动媒体首页证据 |
| 八音盒 · com.motorola.musicbox | com.motorola.musicbox.activity.MainActivity | 仅静态音乐元数据候选；播放／恢复状态未知 |
| 滚珠迷宫 · com.motorola.play | com.motorola.maze.MazeLauncher | 静态菜单候选；不启动游戏或传感器互动 |
| 网易云音乐 · com.netease.cloudmusic | com.netease.cloudmusic.activity.IconChangeDefaultAlias | 元数据候选；尚无启动不恢复播放的证明 |
| 爱奇艺 · com.qiyi.video | com.qiyi.video.WelcomeActivity | 元数据／关于页候选；尚无已证实静态入口 |
| 微博 · com.sina.weibo | com.sina.weibo.SplashActivity | 文字菜单／关于页候选；未证实实际落地页 |
| 快手 · com.smile.gifmaker | com.yxcorp.gifshow.HomeActivity | 仅登记默认Home；未找到已验证无播放的独立入口 |
| 今日头条 · com.ss.android.article.news | com.ss.android.article.news.activity.MainActivity | 文字目录／菜单候选；未证实实际落地页 |
| 抖音 · com.ss.android.ugc.aweme | com.ss.android.ugc.aweme.splash.SplashActivity | 仅登记默认Splash；未找到已验证无播放的独立入口 |
| QQ音乐 · com.tencent.qqmusic | com.tencent.qqmusic.activity.AppStarterActivity | 元数据候选；尚无启动不恢复播放的证明 |
| 小红书 · com.xingin.xhs | com.xingin.xhs.index.v2.IndexActivityV2 | 文字元数据／菜单候选；未证实实际落地页 |
| 优酷 · com.youku.phone | com.youku.phone.ActivityWelcome | 元数据／关于页候选；尚无已证实静态入口 |
| 浏览器 · com.zui.browser | com.lenovo.browser.BrowserActivity | 静态菜单／关于页候选；不打开未知媒体网页 |
| B站 · tv.danmaku.bili | tv.danmaku.bili.MainActivityV2 | 元数据／关于页候选；尚无已证实静态入口 |
| 相机 · com.motorola.camera5 | com.motorola.camera.Camera；com.motorola.camera.MirrorCameraActivity | 只有两个launcher登记，未找到不打开预览／不采集的静态入口 |

17个媒体候选在原47项首页runner中；相机只在库存中，不在原47项。Activity名称和包版本不能证明落地页安全。获得具体无播放静态页证据后可按原只读流程继续，不构造未注册组件或改权限补齐结果。不播放外部受保护音乐，静音也不播放；不录音、拍摄、发送消息或提交订单。

## 完成、停止与恢复

业务结果、模型退出、App内层资源清理与外层控制页释放是独立事实。结果显示完成后仍应检查原清理状态。若清理UNKNOWN，保留原失败和一次性记录，用已有恢复路径取得独立证明；不要重复旧动作、刷新期限、删除claim或借用别人的虚拟显示。

自动化必须基于本次新截图和AX核对选项，再按一次对应按钮，保持原900秒外层期限、General预算和专用域限额。benchmark按钮不是普通General Start，独立取消也不计入32请求ABBA分数。HOST输入准备、创建被锁忙拒绝或导航未Start，都不是模型请求。

停止阶段须由原request／callback／cleanup收据定位。合作退出时如未调用force，应如实记录；API返回或信号发送成功不能代替原Process退出和generation清理。592本草稿没有初始化中、生成中或实际force取消通过的结论。

遇到锁忙或其它后台owner活动时，保留拒绝记录，等对方自行收尾后再通过新鲜准入。benchmark helper的短时锁等待只覆盖该helper，原driver创建仍可能直接拒绝，不能假定所有入口已有排队功能。

## 主屏、USB与历史结果

目标业务走工作资料和自有后台虚拟显示；displayId本身不保证task隔离，仍依靠用户、任务、窗口和输入归属检查。外方虚拟scope阻止新控制页创建与主屏同名App是不同情况。

源码中App可自行启动模型worker及业务broker，不依赖HOST逐轮决定业务动作。当前公开事实尚没有本版拔USB连续运行、重启恢复、主屏人工并发、jank或热测试。零主屏输入不能解释成零CPU/NPU资源影响。

最终模型选型已经确定，模型删除仍待原新鲜库存、FD/maps和idle核验；不另要求全App通过或Stop成功作为清理前提。历史589比较、588业务及586退出失败／恢复均保持原版本归属。[STATUS.json](STATUS.json) · [逐版本记录](VALIDATION.md) · [586原事实](PHONE586-NOTES-EXIT-FACTS.json)
