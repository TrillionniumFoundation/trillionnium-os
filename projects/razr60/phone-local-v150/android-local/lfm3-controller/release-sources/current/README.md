# Hepta 手机本地助手 — 1006 候选

本目录准备发布的源码版本为 **0.1006.0-local-bg-litert**，直接继承 actual1002，保留其 Notes、MainActivity、Observation 和已有城市导航逻辑，仅接入受限 JD description 提示及必要版本标识。[源码清单](PUBLIC-SOURCE-MANIFEST.json) · [源码映射](SOURCE-MAP.json) · [范围说明](PUBLIC-SOURCE-SCOPE1006.json) · [状态](STATUS.json)

**1006 已完成限定 HOST 资格和 unsigned APK 打包，尚未签名、安装或手机业务验收。** 最近一次已核手机为 1002，APK SHA256 为 `69cf297ab2b31340da23f6b03bda1a5bf39be73aa10c9cd5a5cb76aa8e7e5a07`。后续签装必须重新核当前前置身份；版本号较大不证明已包含另一会话的新改动。

## 源码和构建范围

| 项目 | 1006 已核范围 |
| --- | --- |
| 完整源码文本 | 862 份；其中 `src/**/*.java` 为 573 份生产 Java |
| 其余 Java | 5 份编译辅助/测试文件；全部 `.java` 共 578，不混作生产数 |
| 实际完整 JAR | 2,581 个应用类；直接对照 1002 为 2,579 相同、1 改变、1 新增、0 移除 |
| 本次 JD 专项 | 36 案、79 断言；另有 7 项 transport 比较和 7 个真实生产 CodeSource 绑定，无生产 overlay |
| DEX/资源/unsigned 打包 | 7 个实际命令全部成功，复用已资格的完整 JAR，没有重跑旧矩阵 |
| 保留闭包 | 77 个 native 成员、99 个 runtime 成员和原 8 个编译依赖 |

相对本目录以前公开的 1000，源码为 **852 份相同、8 份修改、2 份新增、0 移除**。[SOURCE.patch](SOURCE.patch) 使用公开 1000→1006 基线；[BUILD-DELTA-FROM-ACTUAL1002.patch](BUILD-DELTA-FROM-ACTUAL1002.patch) 单独保留直接构建父 1002→1006 差异，两者不能混用。

## 这次改变和保留

- JD 增加 `GeneralAppReadOnlyDismissHint`，由通用 LFM 协议接入。它帮助区分当前真实观察中的 description/关闭语义，不新增未 offered 控件、不自动确认或登录，不改变原输入授权。
- actual1002 的笔记、普通首页、城市入口和 Observation 整件保留，避免以早期候选覆盖已存在的修复。
- 沿用“缺少保存配置时默认 LFM3 / NPU / 8192 / 4”；升级仍保留已保存值，不代表手机当前模型已经切换。

JD1002 的另一次真实任务最终因本人确认过期停止；该未知最后提案尚未完整关联，不能宣称本次提示已解决该失败。

## 资格和业务分开记录

1000 曾完成自己的 18 角色 HOST 资格和签名，但安装在 APK 写入前因前置版本变化停止。1001、1002 另有真实源码与专项结果。它们均保留原版本含义，不能自动变成 1006 的完整矩阵或手机通过。[验证说明](VALIDATION.md)

997 LFM3 的 NotallyX 保存、离开、重开逐字核验属于历史 PASS；该版携程、京东没有完成目标。1001 typed 计算器的事后 HOST 证明与 Mini5 generic 137×24 是不同路线。1006 的 Mini5、JD、携程、笔记及 49 App 验收都要记录本版新结果。

应用 Manifest 不含 INTERNET 权限，模型由手机本地 worker 执行；目标 App 获取航班或商品仍使用自身正常网络。虚拟屏不等于独立进程/用户，已有任务和控制会话仍须遵守原隔离与占用门，物理主屏和外屏不接收测试输入。

## 使用与证据

- [手机使用指南](USER-GUIDE_ZH.md)
- [模型与内存边界](MODELS.zh.md)
- [手机本地模型研究章节](MOBILE-MODEL-RESEARCH-CHAPTER.zh.md)
- [Android 后台虚拟屏边界](ANDROID-VIRTUAL-DISPLAY-BOUNDARIES.zh.md)
- [验证范围](VALIDATION.md)
- [997 历史模型实测](MODEL-DECISION-MEASUREMENT997-R1.zh.md)

公开 manifest 的计数已单独纠正为 862/573，文件 map 不变；它原先错误继承的 861/572 是元数据标量，不是缺源或新 APK 行为。此次更正未重建 APK，详见范围说明。旧 SOURCE-DELIVERY 和 PUBLIC-QUALIFICATION1000 等历史文件保持原阶段、原版本，不用于推断 1006 已签装。公开交付不含模型权重、私密抓取、个人数据或签名凭据。
