# 589 手机实测记录

当前正式安装为 **589 / 0.589.0-local-bg-litert**，原签名 APK SHA-256 为 `52117ff132ba84494c049f81e63ba241c3a880960cc1457dcb50a7df9bb613c0`。安装原件独立核对版本、完整包、运行时与配置、历史、偏好和归档保留；安装通过不是业务通过，也不是下一次任务的空闲证明。[安装事实](INSTALLATION589-FACTS.json)

## 完整业务：3 个案例，2 个 App

| 原任务 | 模型与实际动作 | 目标证据 | 完整清理 |
| --- | --- | --- | --- |
| Notes | Qwen，一轮业务决策、五个接受的工具动作 | 保存、返回列表、重新打开，标题和正文精确相等 | 原模型 exit 0、有效回执、broker exit 0 + EOF、自有 live/recents 缺席，外层释放通过 |
| Calculator | Qwen，一次路由请求和一轮业务决策，八个工具动作 | 清空 + 六按键 + 等号；新 AX 表达式 `731*29`、结果 `21,199` | 同上，未直接填写心算结果 |
| Notes | Mini5，一轮业务决策、五个工具动作 | 保存、返回列表和重新打开后的精确内容读回 | 原 native closed、Process exit 0、整代三次空读回、无 TERM/KILL，内外层释放通过 |

[Qwen Notes](PHONE-BUSINESS589-NOTES.json) · [Qwen Calculator](PHONE-BUSINESS589-CALCULATOR.json) · [Mini5 Notes](PHONE-BUSINESS589-MINI5-NOTES.json)

三项都使用本机模型，物理主屏和外屏工具输入为零。证据来自原任务工具与页面，不以模型自报、测试器退出0或release的清理字段替代业务证明。两项Notes属于同一个App，所以三个案例仍只覆盖两个App。

## 小米商城：App数据错误，已清理

当前589独立商品任务使用Qwen，一轮业务决策、三个搜索输入后停止，原错误为 `APP_REPORTED_DATA_ERROR`。终态目标为false，商品详情工作流未完成；模型退出和内层资源清理通过，自身外层已释放，未修改其它任务。[原件摘要](PHONE-BUSINESS589-PRODUCT.json)

页面提示不能定位网络或服务端根因。实际后置只读样本确认 INTERNET 权限、工作资料中启用且非暂停、Data Saver 关闭、默认 Wi-Fi 已验证，always-on/lockdown VPN 设置为空。当时目标已结束业务，处于 CEM，effective blocked 为 APP_BACKGROUND、standby bucket 为 40；不能据此认定运行时同样受限。APK 来源和失败根因仍未知；新任务运行期采样仅已准备，没有改网络、VPN、权限或账号。

## 携程与其它业务

589尚未收录完整航班PASS。此前588完成日期选择、返回表单、八字段核对及查询提交，随后真实出现一键登录页，以 `AUTHENTICATION_REQUIRED` 终止，内外层已清理。该结果只属 [588历史记录](HISTORICAL588-PHONE-CHECKPOINT.md)，不迁移为589成绩。

商品、航班、通讯录、其它表达式/笔记语法及其它App按各自原件单列。后台HOME的“能启动、图像有效、AX完整、清理完成”与typed业务目标是不同层级；发现库存、无模型读取或一个正常入口不能证明全功能。

## 后台 HOME 与旧原型包维护

本版两项只读 HOME 观测到欢迎或隐私初页；准确读取初始页面不等于正常首页语义、登录完成或业务全功能。剩余 18 项首批在第 1 项创建前因另一活跃基准标记被拒绝，完成 0 项、目标 App 启动 0、外层创建 0、输入 0。该 owner 后来已有原释放记录，这仍不是下一次 fresh idle 证明。

六个明确指定的旧原型包已经各自收到 Package Manager 成功回执，个人与工作资料均缺席。当前 589 安装身份、其它包、角色、IME 和无障碍设置保持，界面输入和模型调用为零。它们是旧 APK 清理，不是手机模型权重删除；旧采集 unknown、一次性账本与原失败均保留。

## 性能与比较边界

Qwen Notes短样本为191 prompt /29 generated tokens，native报告HTP0、无自动CPU fallback，decode约16.36796 tokens/s。

Mini5 Notes短样本为209 prompt /29 generated tokens，TTFT3000 ms，decode1811.272 ms，派生约16.01085 tokens/s。App模型准备12400.306610 ms，请求提交至接受4923.552811 ms；准备起点至请求接受17777.105827 ms，包含453.246406 ms段间间隔，两个活动区间之和为17323.859421 ms。这些不是完整笔记业务的端到端时长。

Mini5的56个原采样中，最小系统MemAvailable为2608390144 B，最大采样worker PSS为275403776 B；前者是整机余量，后者不含未归属DSP等资源，都不是完整模型或整机峰值。两个模型的任务文本、长度和tokenizer不同，不能据短样本宣布胜负。NPU配置、runtime映射和原生回执不等于独立PMU测得所有算子都在NPU执行。

独立 Qwen forward 基准已核对 8 条原 native 请求、4 次正常关闭与 64 份固定原件，原 consumer/scorer 得到格式 8/8、精确参数 6/8。航班冷/热两次日期和城市正确，但 trip_type 为“单程”而非 `one_way`、cabin 为“经济舱”而非 `economy`。原路径拒绝保留，补采/评分无新推理，输出未派发给业务 App。**这不是 8 个业务 PASS，也不是完整 32 请求 ABBA 比较。**

## 准备拒绝与未测项

HOST canonical锁、已有外方测试空间、SSH读取延迟和原控制页剩余租期不足等记录保留。没有派发Start/业务输入的准备拒绝不记作模型或App业务失败。成功重建有新的原scope、身份和时限，未重放旧Start。

人工主屏并行、USB/HOST断开、锁屏、重启续跑、帧率、温度、功耗和独立GPU/NPU利用率尚未验。普通成功任务中的进程退出不等于force或所有恢复分支已在本机验证。

## 历史与原件

公开原件摘要不含设备身份、任务ID、AX原文、截图、账号、私有语料或签名凭据。当前实测不改写旧失败。

[588实测补充](HISTORICAL588-PHONE-CHECKPOINT.md) · [先前手机结果全文](https://github.com/TrillionniumFoundation/trillionnium-os/blob/b3b6ef850a7013c63987cf2301bc32d7fa54a672/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/PHONE-RESULTS.md) · [历史业务汇总](HISTORICAL-BUSINESS-SUMMARY.json) · [验证口径](VALIDATION.md)
