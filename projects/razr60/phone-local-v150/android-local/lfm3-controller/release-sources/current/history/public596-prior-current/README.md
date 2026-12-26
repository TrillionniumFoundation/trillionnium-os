# Hepta 593：手机本地模型与后台工具

> 历史快照：593 版本。本页的“当前”等表述只描述该历史版本；外部文件引用固定到原文所在提交，配置和验收结论保持原版本范围。

当前已安装 **0.593.0-local-bg-litert**，保留 **Qwen3.5 4B Q4_0 / Hexagon NPU / 8192 上下文 / 4 线程**。593已有一例Qwen笔记任务完成保存、离开、重新打开和精确核对，模型与内外后台空间均正常退出。历史592的4个完整案例、2个应用另行保留，不并作593成绩。

[中文指南](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/USER-GUIDE_ZH.md) · [User guide](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/USER-GUIDE.md) · [手机结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md) · [应用覆盖](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/APP-COVERAGE.md) · [当前状态](STATUS.json)

## 从手机普通界面使用

打开 Hepta 本地助手，按“后台运行准备”完成权限与无障碍准备。选择本地Qwen模型并保存，勾选“通用任务 · 本机模型操作所选工作资料应用”，选择本次工作资料应用或“按指令选择”，输入一个具体目标，点击一次“开始任务”。查看任务卡的结果，等本次模型和后台空间退出后再开始下一项。[逐步操作与示例](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/USER-GUIDE_ZH.md)

推理、工具循环和后台代理运行在手机上，不调用外部模型。工作资料有独立的应用数据与账号；商城、旅行等目标应用仍可能需要网络和登录。通用循环可以点击、输入、滚动和观察，但模型说“完成”不能替代实际页面上的结果核对。[普通任务源码](source/src/org/trillionnium/hepta/local/GeneralAppSession.java)

## 当前验证进度

<!-- ROOT-UPDATE: README593-RESULTS -->
| 范围 | 已有结论 |
| --- | --- |
| 593构建与安装 | 完整整包构建、同证书签名、普通保数据升级完成 |
| 593手机业务 | Qwen笔记1例、1个应用完整成功，含模型及内外后台空间退出 |
| 593商品查询 | 42 Java/127检查＋24 Python通过；手机3次工具输入接受，但新结果页布局未被核验，业务未完成，内外清理通过 |
| 593初始页 | 设备管理截图后的AX根节点缺失；文件管理在开始前遇到共享锁占用。两处控制窗口均已释放，0项读取通过 |
| 593单字段、取消 | 单字段待验收；取消一次Start后观察被共享锁拒绝、未送达Stop，随后自然结束并完成清理 |
| 历史592完整业务 | Qwen笔记、Mini5笔记、Qwen计算器、Qwen自动选应用笔记，共4例、2个应用 |
| 历史592未完成业务 | 小米商城在搜索前停止；携程返回登录页后没有当前游客航班结果 |
<!-- /ROOT-UPDATE: README593-RESULTS -->

593普通UI另出现“历史已保存的笔记”暂时无法读取、查看按钮不可用的问题；它不覆盖Notally内保存重开的成功，原因仍在定位。593笔记原件与历史592四例分别记录在[手机结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md)和[状态摘要](STATUS.json)。这些成功案例的物理屏输入与外部模型调用均为0。历史自动选应用笔记保留App路由记录及独立业务请求，未单独采集的路由native回执仍标明缺项。[592业务摘要](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-BUSINESS592-SUMMARY.json)

## 模型与空间整理

最终保留Qwen。MiniCPM5 15B-A2.5B已在592完成真实笔记任务，其29份实验权重随后退役；菜单中的可选模型名称不代表文件仍在。选择和保存时都会检查模型文件，缺失时保留原配置。[模型与Hexagon研究](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/MOBILE-MODEL-RESEARCH.md) · [模型设置源码](source/src/org/trillionnium/hepta/local/LocalModelSettings.java)

手机已核对删除 **82个旧模型文件、36,318,814,449逻辑字节**；本方主机旧产物累计删除 **6,086,404,779逻辑字节**。这些是文件大小合计，不是文件系统净增可用空间。另有69组主机候选尚未执行，不计入已删除量。[维护状态](STATUS.json)

593只读库存为892条包与用户组合记录、111条启动器包记录，均为跨资料行数。固定20项初始页、17项媒体库存及10项条件类范围分别记录；库存存在不代表业务完成。[覆盖表](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/APP-COVERAGE.md)

## 可复现构建与边界

593以完整592来源为父，只改版本信息与商品查询生产叶，74个native成员逐字保留。完整构建有1935个来源文件、551个生产Java文件、2474个类。已安装签名APK为80,433,399字节，SHA-256：

`edd5c9eea9589e4731d6b1322ab6d9d5212b4e4cd3598ed4b67844ac86b62f62`

公开来源已在[源码提交](https://github.com/TrillionniumFoundation/trillionnium-os/commit/ccef1cfe0b65b56e212f02553f7c3a938a3b1a39)发布。公开完整重建得到相同的全部生产类、完整JAR、两个DEX、资源和74个native成员；本轮native复用已固定字节，没有声称重新编译native。公开包使用合成基准素材并排除私人资格数据，因此整个公开APK与安装包不相同。

[593构建步骤](build/README593.md) · [公开构建结果](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-RESULT593.json) · [成员比较](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PUBLIC-BUILD-COMPARISON593.json) · [公开范围](PUBLIC-SOURCE-BOUNDARY.json) · [验证记录](https://github.com/TrillionniumFoundation/trillionnium-os/blob/cd6e69d7219c11d231389d5b2d2dc55615c56f04/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/VALIDATION.md)

人工同时使用主屏、持续功耗/温度、USB物理断开、锁屏与重启续跑尚无专项验收。历史589的32请求基准和592手机案例继续按其实际版本单列。记录日期：2026-12-22（America/New_York）。
