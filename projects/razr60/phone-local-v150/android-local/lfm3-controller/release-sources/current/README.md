# Hepta 640：源码、HOST 资格与隔离 GDN 诊断

当前源码版本是 **0.640.0-local-bg-litert**：857 份源码文本、568 份 Java、实际完整 JAR 中 2547 个类。640 在完整 637 源码上合入 Main 启动与诊断展示、最终 AX 输入检查和四个隔离 GDN 诊断入口，保留 637 的只读观察与日历修复。相对本分支先前的 635 源码，更新七份文件，其余 850 份逐字相同。[源码差分](SOURCE-PROJECTION640.json) · [完整清单](PUBLIC-SOURCE-MANIFEST.json)

实际原八步构建已通过；四组完整 JAR HOST 资格共 **288 案、711 检查**，原证书签名已完成。**640 普通升级已实际成功**：原安装结果报告 `passed`、`installed`、`model_ready`、`runtime_preserved` 均为 `true`。控制器首次发布尝试因产品消费者残留 633 版本常量而失败，原失败记录保留，正在准备后继适配；该 HOST 尝试没有发送手机命令，四次数值比较和本版应用验收尚未执行。[状态](STATUS.json)

普通生成与 warm worker 继续使用原 `libhepta_local_runner.so`。原 74 个 native 成员全部保留，另加两个独立名称的诊断 worker，合计 76 个。四个新增按钮只用于固定 Qwen3.5-4B prefill 对照：GDN2 CPU、GDN2 HTP、GDN1 CPU、GDN1 HTP。旧五个入口仍保留，业务默认 GDN 配置没有改变。

HOST 测试验证请求、worker、环境和结果字段的绑定及拒绝分支，没有运行模型。`operator_triage` 的环境回读不等同于硬件算子执行证据。原 CPU/HTP 数值门保持，编译或签名成功不能证明数值等价。

- [构建说明](BUILD.md)与[实际构建摘要](PUBLIC-BUILD-RESULT640.json)
- [资格范围](VALIDATION.md)与[实际资格摘要](PUBLIC-QUALIFICATION640.json)
- [签名摘要](PUBLIC-SIGNING640.json)
- [诊断原生源码与 recipe](native-diagnostics/gdn640/README.md)
- [公开资产边界](PUBLIC-SOURCE-BOUNDARY.json)

版本化的 632 及更早业务、模型、关闭证明保留为历史记录，不转记为 640 实测。公开内容不含签名凭据、模型权重、native 二进制、设备身份、私人提示词或原始手机捕获。外部构建依赖必须按清单提供并核验。
