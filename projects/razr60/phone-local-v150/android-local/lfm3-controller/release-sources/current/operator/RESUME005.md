# 恢复 568766005 的控制器与业务验收

文档日期：**2026-12-22，America/New_York**。

## 当前停点

005 已正常安装；最后确认的包 SHA 为 `7c21587edac7bed714d928994d74465c9348591c35b7f48af9673eba9dc86b12`。保存的配置仍为 **Qwen3.5-4B Q4_0 / NPU / 8192 / 4 / 10分钟40轮**。C005 尚未发布，四项 App 验收均未开始。本轮清理仅形成 inventory，未删除文件。

当前阻断是现有 H 连接：`Tunnel-client did not poll after this request was enqueued`，小文件及原作业输出读取连续超时；后续只读检查又返回 `Tunnel-client has not been seen for 300 seconds`。这不说明主机关机。恢复现有连接即可继续这条流程，不需要安装新插件或运行无关 GitHub 工作流。

## 原作业与尚未调用的发布请求

retained-r2 原作业：`1a2b7bfe4b4-d253-3e174`，已观察到 exit 0、output complete、output durable。**283字节 stdout 与完整 RESULT 尚未成功取回；其结果 pin 保持空值。**

- quiet：51 cases / 204 checks，原件已完整读取。
- runtime handoff：60 / 60；history：38 / 61，目前据聚合退出0记录，原件仍待固定 pipeline 核验。
- 发布请求尚未调用，没有待对账的发布写作业。

原 RESULT 的固定位置：

```text
/home/qq/hepta-razr-50d46e4dab9a-final568766005-preparation-r1/controller-preparation-r1/retained-host-r2/RESULT.json
```

发布请求的固定 key：

```text
diagnostic005-current696-controller-prepare-publish-once-r1
```

## 已有入口

| 文件 | 用途与当前状态 |
| --- | --- |
| [CONTROLLER005-PREPARE-PUBLISH-REQUEST.json](CONTROLLER005-PREPARE-PUBLISH-REQUEST.json) | 已审固定 HOST 请求，109630字节；尚未调用。先核原 retained-r2 完整原件，再依次 prepare、publish。 |
| [CONFIGURE005-PREPARER.py](CONFIGURE005-PREPARER.py) | 将实际已发布 C005 delivery 绑定到原普通 UI 配置脚本；准备与执行分开。 |
| [APP-ACCEPTANCE005.json](APP-ACCEPTANCE005.json) | 原 owner、应用顺序、普通 create/review/Start/observe/release 合同；尚未执行。 |
| [RETAIN_ORIGINAL005.py](RETAIN_ORIGINAL005.py) | 保留原入口输出的包装器；Root 已完成静态审阅，尚未进行 HOST 语法检查或执行。 |

这些原件的完整 Git blob、字节数和 SHA256 在 [STATUS.json](../STATUS.json) 的 `operator_resumption.entries` 中。发布请求 SHA256 为 `25e97865d2ed05766b40aff415ab576a96f1985026ffca231a4afc31ab7a8763`。

## 继续顺序

1. **恢复现有 H tunnel，核对原作业。** 取回上述原 job 的终态、完整 stdout/stderr 和它引用的 RESULT；保留实际字节与 hash，不重跑资格套件。随后通过既有 canonical-lock 只读入口确认当前安装仍匹配005及其安装回执。
2. **运行固定 HOST 发布请求。** 原请求本身按顺序完成原件校验、工厂 prepare 和 publish，核验安装 JOIN、实际005 JAR、三组 retained HOST 结果及 loader/supervisor 结果。使用原请求的完整字段与固定 key。若请求结果不确定，只对账该原 job/key，不重放效果。
3. **取得真实发布交付。** 完整读取原 pipeline RESULT 与 FINAL-DELIVERY，确认实际发布及绑定后，再把其真实 path/bytes/SHA 交给配置准备器；不能提前填未来 pin。配置准备器现有参数为 `--actual-delivery`、`--delivery-bytes`、`--delivery-sha256`。
4. **普通 UI 配置。** 使用准备器生成的实际 argv，由 Root 唯一操作：选择本地模型 → LFM3-1.7B QAD Q4_0、Hexagon NPU → 保存 → 5分钟20轮。原 capture、inspection、唯一可见控件、锁与租约检查保留；正常只读回读须确认 `lfm3-1.7b-qad-q4_0 / npu / 8192 / 4` 和 `standard_5m_20r`。配置阶段不 Start 业务。
5. **按原计划验收四个 App。** 顺序是计算器 → 京东 → 携程 → NotallyX。每项使用新的自有会话、完整原 owner 和当前 review 返回的 `start_argv`。保留真实模型、AX、accepted 输入、独立结果与正常 cleanup/外层 release 证据。JD 当前结果页 mapper 尚缺真实 post-submit AX，输入或提交进展不能写成 JD PASS。
6. **按实际结果更新状态。** 控制器发布、配置读回和四项业务各自记录结果；当前清理仍仅 inventory。
7. **验收后清理本轮冗余。** 根据最终实际运行依赖，清理本轮不再引用的构建产物、重复模型 staging 与实验文件，保留最终运行方案、必要源码和结果。先核实际引用与归属，再记录删除范围和磁盘实际变化。

[当前状态](../STATUS.md) · [安装摘要](../ACTUAL-INSTALL-SUMMARY568766005.json) · [资格记录](../QUALIFICATION568766005.json)
