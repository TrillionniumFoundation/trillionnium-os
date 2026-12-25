# 应用覆盖：605当前状态与原版本证据

605原安装与控制器发布已核；本页固定该版本检查点，不推断即时设备版本。本版已有3个完整案例、2个应用（LFM3明确目标笔记、Qwen自动路由笔记、Qwen明确目标计算器），整体覆盖尚未完成。下表将实际完成的600记录、旧版结果与605待验域分开。源码中存在通用本地模型动作循环；这不等于所有App已验收。[手机结果](PHONE-RESULTS.md)

| 范围 | 已有实际证据 | 605结论 |
| --- | --- | --- |
| NotallyX / LFM3 | 605一次模型决策、5个工具动作，保存/离开/重开exact及内外清理 | 1例完整通过；owner明确命名App |
| NotallyX / Qwen | 605无App名指令触发真实本机模型选应用，再保存、离开、重开精确核对并清理 | 1例自动路由完整通过；不以错误的reason应用标签作为证明 |
| 非warm取消与新请求 | 600一次运行中取消退出143，随后独立新请求退出0，清理均成功 | 605保留74native与未变取消类；未重跑，不将历史升格或另设升级门 |
| Calculator / Qwen | 605明确指定应用；1次模型提议、10个真实按钮输入，两份完整AX核对结果437，内外清理通过 | 1例完整通过；不是自动路由 |
| 小米商城 | 605查询接受3次输入后仍显示App数据错误；原因未被网络/账号证据确定 | 业务失败；没有商品/详情通过 |
| 携程原生App | 历史日期与查询已核；登录返回仍无当前游客结果 | 未有完整机票业务通过 |
| 独立Web helper | 605完整JAR的归属、窗口、退出与consumer HOST资格 | 真实网站结果待验 |
| 19个General单字段候选 | 有严格单字段生产合同 | 逐项本机模型验收待做 |
| Contacts | 使用现有专用读取实现，核实际用户和目标 | 不用General结果替代 |
| 手机管家（DeviceShield）HOME | 605只读到欢迎/隐私前置页；未点协议；内外清理和按钮恢复通过 | 1个初始页观察通过，home_semantics_verified=false，不是普通功能首页 |
| FileManager HOME | 605后续独立只读观察到文件分类首页，云盘登录是可选卡；内外清理和按钮恢复通过 | 第2个初页观察通过；consumer仍为home_semantics_verified=false，未执行文件操作 |
| 20个非媒体HOME目标 | 2个初页观察完成，剩余18项；原入场前拒绝保留 | 未完成20项，不计为模型业务 |
| 17个媒体候选及10个条件候选 | 仅库存范围 | 不计功能通过 |

## 固定20项候选

以下包名沿已核历史候选计划保留。说明名不是新的605现场标签，也不是fresh605库存证明。实际执行必须使用当次合法库存/应用目录与当前安装身份；未知项继续待验，不能把旧593或600库存改标605。

| 应用说明 | 包名 | 候选范围（605待验） |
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

HOME使用独立“选择其他工作资料应用”选择器。原计划先两项，再依结果继续剩余18项。它只观察初始页并核后台退出；欢迎、隐私、权限或登录前置页仍按实际页记录，不自动接受协议，也不等于完整功能。

## 四种结果不能混用

1. **HOME初页：** 不调用模型、不输入目标页面；证明当前页面观察及资源收尾。
2. **单字段：** 本机模型选择一个已经显示的非密码text/description字段，两个新图再核同窗口、节点、全文；成功范围只到这个字段。
3. **完整业务：** 笔记需保存、离开、重开精确核对；计算器需实际按键及新结果；商品需真实结果卡，详情需重新读取所选卡；航班需当前航班卡和路线、完整日期、时间、价格。月历提示价不替代机票价格。
4. **取消：** Stop必须实际送达运行中的本次请求，再核进程和资源退出。自然结束或失败后的清理不等于取消通过。

通用循环可执行受约束的click/type/scroll/back/wait/done。缺少独立结果合同的任务可以报告模型结论，但不自动获得完整业务通过。工作资料账号与个人空间分离，网络、首次隐私、登录等前置条件需要实际核对。

旧版本完整案例、基准和失败保留在[历史覆盖快照](https://github.com/TrillionniumFoundation/trillionnium-os/blob/56349e09b059837b72674ced158ca852cdc158bf/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/APP-COVERAGE.md)。手机物理断线、锁屏、主屏人工并行、持续功耗、GPU匹配对比及全部应用完整操作仍未验收。
