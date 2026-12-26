# Moto 动作回执修复：候选状态

此记录用于持续更新同一处回执缺字段缺陷。**最后已核实安装和发布的版本仍是 629；本修复尚未完成后继整版构建、签名、安装或手机业务验收。** 当前可复建发行源码及其 Manifest 保持 629 原件。

## 原故障与最小改动

629 的首次 Moto 任务在公开文本分享后尝试恢复原始正文，处理动作返回值时抛出 `No value for replay_allowed`。原任务仍为失败，保存、退出列表及重开逐字读回均未证明。[原手机事实](PHONE-MOTO629-QWEN-FACTS.json)

完整已归档原件能独立证明 `notes.create` 被接受；原收集器未导出第二个 `type` 动作的 claim/result。因此不能从 workflow 的 attempted=true / accepted=false 推断该次实际输入毫无副作用，也不能补造一份成功的 type 回执。

源码已定位：`GeneralAppObservation.dispatch(ActionDecision,String)` 的通用动作完成记录没有写 `replay_allowed`，而 Moto 工作流严格读取该字段。专用创建等路径已有显式 false。候选只在通用完成记录写入原结果文件之前追加：

```java
receipt.put("finished_elapsed_ms",SystemClock.elapsedRealtime()).put("replay_allowed",false);
```

[最小补丁](MOTO-RECEIPT-REPAIR.patch) 只改一行。接收端继续拒绝缺字段、错误类型及不匹配的动作身份；不把缺字段默认为 false，不改变 accepted、原权限、输入门或一次性使用约束。629 的原始正文恢复、保存后重开合同和全部四项 Moto 源改动保留。

## 已完成的候选资格

| 项目 | 实际结果 | 证据范围 |
| --- | --- | --- |
| 单跨度源码正向与逆向 | 全文件一致 | 只改 GeneralAppObservation |
| 编译后的记录位置 | 显式 JSON boolean false 位于原持久化结果写入之前 | 候选生产类反汇编；未执行 Android dispatch |
| 生产 Moto 工作流 HOST 回归 | 16 用例 / 161 检查通过 | 候选 Observation 类加完整 629 JAR，使用已编译 HOST IO |
| 原 consumer 缺字段门 | 保持拒绝 | 缺失、true、null、字符串 false、数字0等反例 |
| 目标、owner、正文及输入一致性 | 错误绑定仍拒绝 | 包含错误 task/owner/text SHA/字节数/continuity |
| 手机保存成功 | 未验证 | 原 629 失败不改写 |

候选执行使用了生产类覆盖层（production overlay）。这不是完整后继 JAR 的通过记录。候选单类编译参数与正式整包参数不同，不能把它产生的30个类文件字节差异解释为30项生产语义修改。正式后继必须沿原完整构建链计算实际差分，并用同一完整 JAR 回放适用资格。

最初 HOST 测试的失败只来自 Android 与 HOST org.json 对“缺字段”的异常文本差异；后续仅将新测试断言改为严格的 JSONException 类型及字段名检查。原失败保留，生产候选未再次修改。

## 证据指纹

| 原件 | 字节数 | SHA-256 |
| --- | ---: | --- |
| 629 原生产源码 | 255440 | `c18f50bf3737f2a117804beef9fef385306bbf533e548f1eee5f36d355c3b018` |
| 单跨度候选源码 | 255468 | `e819e3ce759ab064b38cbe3f50dce7b46a426d642d9424d335361e74e1583a5d` |
| 候选交接 | 2058 | `89be62a2c50a4ed23f61cd68754caa965aa640fe04c71b959d44ab4c03a31b6a` |
| 候选完整 HOST 结果 | 9538 | `6a59a1aa63b60e34ab2ee1b758ab9772e96276c4f60fa0295c178cfb11da5b93` |
| 工作流原结果 | 5940 | `b777a4c3ec1f22f2fd2d6fd717d913a6cef00d45e255b96eb74b234c9ceddfa4` |
| 原生产编译位置证明 | 2061 | `503bf6b1a1125de86991b31867844ccf8eb59cbe1e995ccb61387c388c022a86` |

本次 Git 核对基于 `18f7edcdbf048087d34fb42cb1f7be23afc8c257`，公开 Observation 全文与上述 629 原源码相等，尚未包含此单行修复。补丁仅用于审阅，未应用到本目录的可复建发行源码。

## 尚待完成

1. HOST 恢复后先对账原未确认作业，并核对其他并行工作是否已完成同一修复；下一版本号当前未确认。
2. 以完整 629 为父，仅合入此生产字段与必要版本号，保持 native、资源、模型配置、权限和原安全门。
3. 完成完整 JAR、DEX、APK、适用原 HOST 资格、正常签名及保留数据的升级合同。
4. 由唯一手机执行者在原任务自然收尾且 fresh 门通过后升级，再执行原 Moto 保存与重开验收。

HOST 连接中断期间没有重派构建、签名或手机操作。候选 HOST 通过不会增加 629 的手机业务通过数，也不会改变仍失败的历史 CPU624/HTP626 数值门。
