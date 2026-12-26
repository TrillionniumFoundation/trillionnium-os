# 631-r2：完整源码、私有包装与HOST验证

本次源码对应实际编译的完整631-r2 JAR：**568份生产Java、2538个类**，7570067字节，SHA-256 `bc117cf9c488158a1586e8004335c6eeaad61ed5327c837ee3fa41b4f2f370a2`。公开源码857件；私有包装源码1996件。完整Java、DEX和74个native在私有资产恢复时没有重新编译或替换。

本目录记录源码和HOST验证，不声明手机业务已通过。构建、配对读取、签名、正常升级、控制器发布及手机实际任务分别需要对应原件。完整机器摘要见[VALIDATION.json](VALIDATION.json)，源码对应关系见[源投影](../../SOURCE-PROJECTION631.json)。

## 与九文件审阅版本的关系

原[九文件审阅材料](../review-root568-629-r1/README.zh.md)和原结果保留。当前857件公开源码与该审阅分支逐件比较，851件不变，仅补齐5个Java和Manifest；相对629则是11个Java修改、1个Java新增及Manifest版本变化。

| 生产文件 | 当前行为 |
|---|---|
| GeneralAppObservation | 通用动作生产器明确记录Boolean replay_allowed=false；不改变真实accepted或动作身份。 |
| MotoNotesWriteWorkflow、GeneralAppNotes | typed Moto使用v3严格正文；保留原始CR/LF，有限恢复后必须再次精确读回并完成原保存、列表唯一匹配与重开验证。 |
| GeneralAppMotoNoteHistory、GeneralAppVerifiedNote、GeneralAppNoteResultStore | 由原任务、workflow、回执和AX证据建立历史卡；加入原Qwen/NPU身份核对，不授当前输入或清理权限。 |
| GeneralAppNoteResultUi | 区分后台控制页与主屏当前任务忙的禁用原因，保留原按钮启用门。 |
| GeneralAppStartPresentation、MainActivity | 把已有配置恢复需求显示为可理解的下一步，并定位原恢复按钮；不绕过按钮状态或恢复权限。 |
| ProductSearchWorkflow、GeneralAppProductSearchTool | 记录已接受搜索后的真实等待/采样/失败阶段，不改变网络、账号、工具权限、期限或模型生命周期。 |
| PublicOwnGroupPhysicalFence | 补足Visible section省略时的精确普通Main虚拟屏recents形态；保留单controller上限、完整成员关联和物理屏/focus/IME门。 |

最后一项是只读census解析补足，不是任意虚拟屏准入。错误UID、user、组件、root/task、display、flags或生命周期仍拒绝；不能据此夺取另一个活动controller、移动主屏任务或跳过清理。

## 实际验证，分别计数

| 组 | 实际结果 | 证据边界 |
|---|---|---|
| 原631-r2完整构建 | 568 Java / 2538 classes；原8命令全部0 | 完整JAR，无生产覆盖层。 |
| Moto正文工作流 | 97案 / 586检查 | 在该完整JAR上运行真实工作流，HOST fixture IO；不执行Android dispatch。 |
| 完整配对消费者 | 71次案例调用 | 31 legacy、31 strict及9边界；不是71种独立行为，也不是手机controller发布验证。 |
| Moto历史读取 | 46案 / 893检查 | 取代此前44案组，增加compute为GPU及缺失的拒例；真实producer/proof和同一完整JAR。 |
| 商品阶段与配置展示等 | 41案：9 Moto、12商品、20配置 | 商品12案含1204检查；不另造41案总检查数。该组原件复用，不重复计成补资格新执行。 |
| Main VD recents | 候选18案 / 88检查；旧基线2案 / 13检查 | 原完整JAR回放与负例。真实capture及身份绑定harness不在公开包中。 |
| 原源码合同 | 原38案 / 191检查保留 | 方法片段范围，不倒记成这次完整JAR或Android执行。 |
| 私有104成员包装 | 新5条包装/读回命令全部0 | 继承原JAR/DEX/native；独立于原8步编译和JAR资格。 |

补资格首次编译失败的原结果和stderr摘要仍在机器记录中，后续成功没有覆盖原失败。没有新模型运行、native数值测试或手机业务通过声明。

## 公开测试入口

新增公开测试是纯合成历史卡和配置展示数据，不携带设备captures、用户任务正文或私有corpus。既有[购物阶段测试](../review-root568-629-r1/product-stage/ProductResultsStageHost.java)和[38案合同入口](../review-root568-629-r1/moto-contract/RUN_CONTRACT.py)保持原件。

历史测试只编译`moto-history/MotoNoteHistoryHost.java`，生产类必须来自传入的完整JAR；测试入口的两个参数为：

```text
org.trillionnium.hepta.local.MotoNoteHistoryHost
  <complete-631-r2.jar>
  <fresh-CASES.json>
```

八个指定生产类的CodeSource必须指向同一份完整JAR。classpath使用[EXTERNAL-INPUTS.json](../../EXTERNAL-INPUTS.json)中的真实依赖；JSON实现置于Android API stub之前。禁止生产overlay。配置展示测试`settings/GeneralAppSettingsBlockedHost.java`的main没有参数；它须在同一完整生产JAR和真实依赖上运行。公开源码不是对新一轮运行的预先通过声明。

原97案和71次配对调用使用保留的既有HOST端口及受控读取器。这里提供原结果摘要，而不把未分发的端口、真实recents或私有读取绑定替换成伪造fixture。

## 剩余风险与实际验收

- HOST accepted和合成保存结果不能证明Moto真实WebView执行SET_TEXT后已经保存或重开；必须在实际目标App取得独立原件。最终正文比较不得trim。
- 严格v3只覆盖typed Moto workflow和对应历史卡。旧non-workflow Moto仍保留原lineEnd路径，不能称整个App所有正文路径均严格。
- 历史卡只表示过去的可验证结果；它不授权当前目标选择、账户、窗口输入或清理。
- 配置恢复提示不是配置恢复操作本身；错误/未完成事务和原权限门仍需要实际手机验证。
- 商品阶段记录改善定位，不等于已修复小米商城接口、工作资料网络或登录状态；携程账号隔离和认证要求保持。
- 74 native字节相同不代表CPU/HTP数值等价、热控或性能合格。USB断开、重启恢复及所有App覆盖均没有由本次HOST结果证明。

私有原629三份LiteRT fixture及6894字节corpus已在独立包装中恢复；公开包仍使用1060字节合成corpus并排除三fixture。两种APK身份应分别核对，不把公开101成员APK当成待签私有104成员包。
