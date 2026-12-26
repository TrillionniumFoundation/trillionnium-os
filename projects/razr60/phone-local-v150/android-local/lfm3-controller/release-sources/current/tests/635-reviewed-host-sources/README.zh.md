# 635 HOST 测试源码子集

这里保留12件经过审阅的原始测试源码，字节与已执行的635资格输入一致；本次打包没有修改或重新执行测试。`PUBLIC-TEST-SOURCES.json` 记录每件 SHA-256、角色和依赖边界。完整635资格摘要在 `../../PUBLIC-QUALIFICATION635.json`。

九件使用作者构造的合成输入，或依赖外部消费者模块的合成回执；另三件仅提供源码，缺少公开支持类、配置模块或私有原始夹具。这不是完整14角色执行包，不能声称仅下载此目录就能复现全部资格。

## 已提供的源码

- Product 阶段记录、Settings 显示状态及业务合同组合：三件测试类需一起编译。
- 同一窗口第二轮根节点短暂为空时的就绪等待：合成窗口及归属值。
- Moto 历史卡及回执兼容：兼容测试需同时编译历史卡测试类。
- 固定模型接收合同及 native search 参数合同：仅 HOST 反射与合成合同检查，不执行 Android Binder、文件接收或模型。
- native receipt 合成边界测试：需要对应历史及候选 Python 消费者模块。
- Moto producer exporter、Moto paired consumer 和 calendar pairing：仅源码。原始私有 AX/OCR、owner、legacy fixture、完整配置和执行器没有包含。

所有 Java 测试仍须使用真正完整的635生产 JAR及固定依赖；必须保留 CodeSource 核验，不能用生产替身或覆盖类冒通过。合成 canary、占位 ID、示例查询均为作者构造测试值，不是手机采集的私人请求。

## 明确未发布的内容

未发布真实手机截图、AX/OCR、owner请求、原 recents/显示标识、私有输入配置、含这些数据的测试类、运行目录、原资格总 ZIP、HOST绝对路径或凭据。原14角色 HOST PASS仍由完整原回执独立保存；Contacts Android生命周期、真正工具输入、模型推理和手机业务成功不由本源码包证明。
