# 手机验收与当前状态

日期：2026-12-22。当前采用 557，已经真实正常安装；业务结果按版本单列。原件仅公开长度和 SHA-256，不公开账号、设备身份、联系人/短信原文或截图。

## 557

正式包 80,199,584 字节 / 56484a31f38e3a8387ae1bd2ad23602c73d70eb145d21c143b602f1a3926089b。

安装完整回执 42,082,834 字节 / ae265572a9b583c6b590588fc87029776dac413b3bccd18adbbd1b110ea520b2：passed、installed、model_ready_for_qualification、runtime_preserved 均 true。它证明安装及保全，**不证明 557 笔记、航班、商品详情或全部 App 通过**。

新详情、登录页停止、计算器只读分流已有 HOST 资格，业务待本版本回执。Action 38 缺原输入未复跑，不计成功。

## 历史任务

| 版本 / 路线 | 真实结果 | 范围 |
|---|---|---|
| 554 Qwen / Notally | 完整通过 | 1 模型回合、5 typed 子动作；保存、离开、重开，标题正文逐字核对；运行时、目标、工作流、清理均通过 |
| 554 Mini5 / Notally | 未完成 | 6 回合、5 generic 输入；创建/标题/正文进度 true，离开/重开 false；两次搜索和“已保存”自述不作保存证明；清理通过 |
| 554 Qwen / 自然航班请求 | 未完成 | 原报告短语没进入 typed 查询，通用点击等待确认到期；556 修解析并实际进入查询 |
| 554 Qwen / 搜索并读详情 | 未完成 | 原请求无完整 typed 详情链；557 新合同尚待实机 |
| 556 Qwen / 原航班请求 | 未完成，需登录 | 日期与查询真实执行，工作资料携程出现验证码页，最终到期；不靠放宽权限或加预算解决 |
| 556 Qwen / 计算器只读 | 模型前拒绝 | 误入需要 click 的 typed 资源门；557 已修分流，手机重测待结果 |
| 556 Contacts 普通模型读取 | 模型未启动 | 双 UID 不属于普通 General 域，broker 拒绝；之后 App 恢复与两个外层资源释放通过，不记业务成功 |
| 551 | 无业务 Start | 实际安装及普通 UI 模型设置通过，随后采用其他版本 |

554 Qwen native 为 206 入 / 49 出，约 14.803858 秒、decode 16.59787 token/s；App 约 14.827 秒。HTP0/no CPU fallback 声明保留，hardware_execution_independently_verified=false，不当作独立硬件计数器证据。

| 原件 | 字节数 | SHA-256 |
|---|---:|---|
| 554 Qwen 笔记完整结果 | 1,954,874 | 3d995412a1a6641e9a3a7fbd247d1eb525bad2cf5d1520660c064abcd50aa9d1 |
| Qwen release | 5,297 | 30ef81b43efc510939f99e065308896a6bcb61f4cea5d87eff487446000c4d21 |
| 554 Mini5 App 终态 | 94,385 | 2790aabea58360131b9774bd3a280c9b638330b738859226d95a1fff845c9584 |
| Mini5 完整 capture | 2,666,442 | 917323b69700f4d30307266ed9fdb29f15312d13e60daa9954395e618b25bdf3 |
| Mini5 release | 6,739 | 335e9b79369bef7a971826eb6f99e54f2dab19a4b6ac1f986d2da29778711a7b |
| 556 航班登录页观察 | 45,885 | b9f1c31a0b00a851bcef5ba6beaf830695d9ae5a7061e0d4e1438f9a2bdfe46c |

549 原记录见 [PHONE-ACCEPTANCE549.md](PHONE-ACCEPTANCE549.md)；547/549 对照见 [MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md)。不跨版本拼成一次成功，不以一项成功代替全 App 覆盖。

## 隔离与未测

所列任务使用已拥有虚拟显示，没有物理主屏/外屏输入。归属检查保留其他用户任务，不冻结整张主屏 UI。主屏流畅度、拔线续跑、重启恢复没有专项验收；不靠启动媒体播放或采集充当只读通过。工作资料登录与个人资料独立，失败和恢复记录均保留。
