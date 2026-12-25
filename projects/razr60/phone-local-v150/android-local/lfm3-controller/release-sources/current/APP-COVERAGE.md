# 应用覆盖：618实际安装检查点

618 已从实际616完成正常升级，普通控制器、监督入口和独立Web入口均已绑定本次安装。HOST已将47项固定候选接到新的库存与完整安装身份；这一步没有运行应用测试。本检查点已收一项618 Sico计算器业务失败：两轮调用，实际仅清除，缺少按键/等号证据；模型和内外资源正常退出。本版已核2/47项HOME初始观察与资源退出，余45项未运行；原批次失败及随后同请求的新观察分开保留。Notes和携程待本版结果。[安装事实](INSTALLATION618-FACTS.json) · [手机结果](PHONE-RESULTS.md)

库存中的应用、启动项、读到初页、读到单个字段和完整业务必须分别计数。既有通用循环可使用click/type/scroll/back/wait/done，但一般模型done只提供模型报告；没有对应的独立目标证据，不自动把goal_verified设为true。

## 已有证据与当前边界

| 应用或范围 | 已核的实际记录 | 618检查点 |
| --- | --- | --- |
| NotallyX / Qwen | 605、609均有无App名的真实模型路由和保存/离开/唯一列表重开/原文核对；609完整等义后缀通过 | 原业务版本保留；本版新增业务结果待原件 |
| NotallyX / LFM3 | 605明确App、一次写入提议和五步完整业务；609另有多行App成功但旧HOST reader拒绝的原记录 | CR/LF配对reader继承；HOST重读不把旧完整验收失败改判，也不算本版新案例 |
| Calculator / Qwen | 605真实按键计算437，两份完整AX及内外清理 | 不能用历史例填本版矩阵 |
| Calculator / Sico | 615第二请求前worker退出78，业务失败；618两轮调用连续完成 | 618仅执行清除，随后返回文本；按键数0、表达式及等号未核验，业务FAIL。模型/内外资源正常退出，未把算术答案当工具完成 |
| 商品查询 | 605、609三次接受输入后显示App数据错误；609短时网络策略观察没有发现策略阻断 | 无商品结果/详情通过；网络或服务端根因未知 |
| 原生携程 | 历史日期、查询和登录页返回 | 无完整游客航班卡通过，不把月历提示价当结果 |
| 独立Web helper | 归属、窗口、收尾与consumer合同；HOST目录分页50项检查 | 已发布16次有界目录滚动；真实跨页选择和网站业务待验 |
| 文件搜索空结果 | 当前查询对应的完整页面和配对reader合同 | 空白、缺失AX或读取失败不能算确认无结果 |
| DeviceShield HOME | 618实际读到欢迎/隐私前置，未接受协议；内外清理和按钮恢复通过 | 本版初始页1项，非功能首页或业务通过；605/615另属历史 |
| FileManager HOME | 618同一次只读请求读到文件分类页，可选云盘卡；新观察核内层清理/缺席，随后正常释放与按钮恢复通过 | 本版初始页1项；原批次标记读取拒绝保留，无请求重放，无文件业务或模型 |
| 20个HOME候选 | 618前2项初始页已核；余18项未运行 | 两项初页不代表整个20项矩阵通过 |
| 17媒体＋10条件候选 | 现有固定库存和身份接合 | 仍是候选范围，不是功能通过 |
| 19项General单字段候选 | 本机模型选择已显示的字段，再用新观察核对 | 独立字段读取与完整业务分别验收 |
| Contacts | 专用Contacts读取路径，核实际用户和目标 | 不以General结果替代专用合同 |
| 非warm取消与新请求 | 600运行中取消SIGTERM/143，另一次新请求退出0，均清理 | 保留原版本证据，不把继承代码计成618新实测 |

615 Sico失败的原native stderr明确是“resident private directory changed”，没有记录具体目录或变化字段。618保留目录inode、权限、owner及文件完整性门，仅停止把合法变化的目录时间戳等元数据当成目录身份。HOST修复不删除旧失败，也不证明模型已经完成业务。[615脱敏失败指标](PHONE-MODEL-CALCULATOR615-SICO-FAILED.json)

## 固定20项候选

应用名和包名来自固定计划，不表示本版已经启动或完成任务。实际运行仍须核对当次合法应用目录与安装身份。

| 应用说明 | 包名 | 候选范围；不等于618已验收 |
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

HOME用独立“选择其他工作资料应用”入口，只读初始页并核资源退出，不自动接受欢迎协议、权限或登录。新版连续OFD接线从create到后续观察保持同一个操作锁；该HOST接线证明不代替实际初始页结果。本版两项pilot原件已独立闭合；后续18项与额外27项仍未运行。[两项脱敏事实](PHONE-HOME618-FACTS.json)

## 如何判断一次任务完成

1. **HOME初页：** 零模型、零目标输入，只证明当次初始观察和资源收尾。欢迎、隐私或登录前置仍按原页面记录。
2. **单字段：** 从实际可见的非密码text/description字段取值，再以两份新观察核同窗口、节点和全文；不证明其他内容。
3. **完整业务：** 笔记保存、离开、重开exact；计算器实际按键和新结果；商品当前结果卡与独立详情；航班当前航线、完整日期、时间和价格。
4. **取消与恢复：** 运行中Stop的送达和进程退出必须有本次证据。自然结束后的清理、失败后的恢复或cleanup-only观察不会改写业务结论。

推理和控制器在手机运行，目标应用仍可能需要网络。工作资料账号与个人空间分开；原权限、身份、一次输入和时限门都保留。零主屏输入不等于任意人工并行、锁屏续跑、重启续跑或物理拔USB已经验收。

历史完整范围保存在[605快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/450df1f08ea4408716b4da7cb878b1eee081c8b0/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/APP-COVERAGE.md)及各版结果。待执行候选不累计成通过率。
