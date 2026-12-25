# 应用覆盖：623实际安装检查点

623 已从实际621完成保留数据升级，并完成30源/23依赖的控制器与监督入口发布。本次已独立核一项普通 Main 虚拟屏的 LFM3 计算器业务：一项模型提案、十次真实按键、当前结果437、完整目标/工具核验与内外清理。安装先保留Qwen配置，后来普通界面保存LFM3，再执行该任务。设置与库存读取不计业务。[安装事实](INSTALLATION623-FACTS.json) · [手机结果](PHONE-RESULTS.md)

库存中的应用、启动项、初始页、单个字段和完整业务分别计数。既有通用循环可使用准入的click/type/scroll/back/wait/done；模型done提供模型报告，没有对应的独立结果证据时不会自动使goal_verified成立。本检查点未把历史HOME或其他版本的成功填入623矩阵。

## 已有证据与当前边界

| 应用或范围 | 已核的实际记录 | 623检查点 |
| --- | --- | --- |
| Calculator / LFM3 | 620有完整按键业务；623普通Main虚拟屏一项完整业务通过 | 1提案/10真实键，独立proof含8个表达式键及clear/equals，当前437且未直接输入结果；内外正常收尾 |
| NotallyX / LFM3 | 605完整命名笔记；620保存、离开、唯一列表重开及原文核对通过 | 623新业务尚待本版原件；609多行App成功但旧reader拒绝的历史不改判 |
| NotallyX / Qwen | 605、609无App名的真实模型路由及完整保存重开；609完整等义后缀通过 | 历史成功保留原版本，不填入本版 |
| Calculator / Qwen | 605真实按键计算437、独立新观察与内外清理 | 历史案例，不是623新通过 |
| Calculator / Sico | 615次请求前worker退出78；618两轮连续调用正常结束但只清除，另一明确按键案例也提前结束 | 两个618业务失败保持。623提示字段修复与16/177 HOST检查不代表新手机业务改善 |
| 商品查询 | 605、609真实输入后显示App数据错误；609短时网络策略观察未发现策略阻断 | 无商品完整结果/详情通过；根因不由该观察确定 |
| 原生携程 | 620准备阶段权限页消退时ReadChanged拒绝；623有窄范围只读收敛修复和27/73 HOST资格 | 623 BackgroundControl本地确认未批准后超时，goal=false；独立owner合同未识别，未取得完整航班卡通过。Main虚拟屏role仍不支持此权限入口，不能由Main计算器通过外推 |
| 独立Web helper | 已有所有权、窗口、收尾及consumer合同；HOST有界目录分页50项检查 | 623保留原分页和相关Web路径；共享Broker按实际语义比较，真实网站业务待验 |
| 文件搜索空结果 | 需当前查询对应的完整页面与配对reader | 空白、缺失AX或读取失败不算确认无结果 |
| DeviceShield HOME | 618欢迎/隐私前置，未接受协议；内外清理和按钮恢复通过 | 历史初始页，不是623新结果或功能首页通过 |
| FileManager HOME | 618文件分类页；同一次请求新观察及正常释放通过，原批次拒绝保留 | 历史初始页，不是文件业务或623新模型案例 |
| 20个HOME候选 | 618前2项初始页已核；当时余18项未执行 | 623库存和晚绑定只是准备，不能记20项通过 |
| 17媒体＋10条件候选 | 固定库存与身份接合 | 仍为候选范围，不是功能通过 |
| 19项General单字段候选 | 本机模型选择已显示字段，再用新观察核对 | 字段读取与完整业务分别验收 |
| Contacts | 专用路径核实际用户和目标 | 不以General结果代替专用合同 |
| 非warm取消与新请求 | 600运行中取消SIGTERM/143及独立新请求退出0，均清理 | 保留600原版本，不把代码继承计作623实测 |

615的“resident private directory changed”原错误未记录具体目录/字段。618目录身份修复已保留到623；inode、权限、owner、文件完整性和Java活worker门不变。修复不删除旧失败，也不把模型正常退出改判业务完成。[615失败指标](PHONE-MODEL-CALCULATOR615-SICO-FAILED.json) · [本版验证](VALIDATION.md)

## 固定20项候选

应用名和包名来自固定计划，不表示本版已经启动或完成任务。实际运行仍须核对当次合法应用目录与安装身份。

| 应用说明 | 包名 | 候选范围；不等于623已验收 |
| --- | --- | --- |
| 设备管理 | com.motorola.deviceshield | 初始页、可见字段读取 |
| 文件管理 | com.zui.filemanager | 初始页、可见字段读取 |
| 计算器 | com.motorola.cn.calculator | 初始页、可见字段；业务另以实际表达式核对 |
| NotallyX | com.philkes.notallyx | 初始页、可见字段；笔记业务另核保存与重开 |
| 天气 | com.icoolme.android.weather | 初始页、可见字段读取 |
| 日历 | com.motorola.cn.calendar | 初始页、可见字段读取 |
| 指南针 | com.motorola.cn.compass | 初始页、可见字段读取 |
| 时钟 | com.motorola.cn.deskclock | 初始页、可见字段读取 |
| 联系人 | com.android.contacts | 初始页；模型读取使用专用路径 |
| 电话 | com.android.dialer | 初始页、可见字段读取 |
| 短信 | com.android.messaging | 初始页、可见字段读取 |
| 百度地图 | com.baidu.BaiduMap | 初始页、可见字段读取 |
| Moto漫游 | com.moto.redteamobile.roaming | 初始页、可见字段读取 |
| 移动桌面 | com.motorola.mobiledesktop | 初始页、可见字段读取 |
| Moto打印 | com.lenovoimage.MotoZXPrint | 初始页、可见字段读取 |
| AI翻译 | com.motorola.aitranslation | 初始页、可见字段读取 |
| 录音机 | com.motorola.audiorecorder | 静态初始页、可见字段读取 |
| 通话助手 | com.motorola.callassistantui | 初始页、可见字段读取 |
| AI创作 | com.motorola.createwithai | 初始页、可见字段读取 |
| 收藏 | com.motorola.myfavorite | 初始页、可见字段读取 |

HOME用独立“选择其他工作资料应用”入口，只读初始页并核资源退出，不自动接受欢迎协议、权限或登录。新版连续OFD接线从create到后续观察保持同一个操作锁；该HOST接线证明不代替实际初始页结果。历史618两项pilot原件已独立闭合；当时后续18项与额外27项未运行。623库存接合不计新初始页或业务通过。[两项脱敏事实](PHONE-HOME618-FACTS.json)

## 如何判断一次任务完成

1. **HOME初页：** 零模型、零目标输入，只证明当次初始观察和资源收尾。欢迎、隐私或登录前置仍按原页面记录。
2. **单字段：** 从实际可见的非密码text/description字段取值，再以两份新观察核同窗口、节点和全文；不证明其他内容。
3. **完整业务：** 笔记保存、离开、重开exact；计算器实际按键和新结果；商品当前结果卡与独立详情；航班当前航线、完整日期、时间和价格。
4. **取消与恢复：** 运行中Stop的送达和进程退出必须有本次证据。自然结束后的清理、失败后的恢复或cleanup-only观察不会改写业务结论。

推理和控制器在手机运行，目标应用仍可能需要网络。工作资料账号与个人空间分开；原权限、身份、一次输入和时限门都保留。零主屏输入不等于任意人工并行、锁屏续跑、重启续跑或物理拔USB已经验收。

历史完整范围保存在[605快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/450df1f08ea4408716b4da7cb878b1eee081c8b0/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/APP-COVERAGE.md)及各版结果。待执行候选不累计成通过率。
