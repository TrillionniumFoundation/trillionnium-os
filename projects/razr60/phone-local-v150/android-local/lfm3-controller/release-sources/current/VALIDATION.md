# 632验证状态

构建、HOST合同、手机业务与资源关闭分别记录。当前完整应用JAR为 `c7c899d3d2e4c5dae60134f4571fc2cb34ab839622e1e4baab58aec2e50f998c`，7,571,116字节；以下HOST组均绑定该真实JAR，不使用生产类overlay。[原构建](PUBLIC-BUILD-RESULT632.json) · [机器资格汇总](PUBLIC-QUALIFICATION632.json)

## HOST已完成

| 组 | 案例／检查 | 执行范围 |
| --- | --- | --- |
| Main VD／recents | 18／88 | 实际632既有结果，本次未重跑 |
| Moto历史卡 | 46／893 | 实际632既有结果，本次未重跑 |
| 业务合同与设置 | 41／1255个已计检查 | Moto9／51、Product12／1204、设置20；设置检查数未单列 |
| Moto回执兼容 | 16／218 | 实际632既有结果，本次未重跑 |
| 严格正文完整JAR回归 | 97／586 | 本次实际重跑632生产类 |
| 完整已配置消费者 | 71次调用 | 31legacy＋31strict＋9边界，实际C632消费者 |

原有四组为121案、2454个已计检查，不代表所有检查均已计数。本次97与71重复验证部分旧行为，不能相加成独立行为总数，也不虚构消费者检查数。

原97夹具首轮缺少生产回执已有的子步骤stamp，被实际632拒绝：exit1、未完成案例。原失败和stderr均保留。修正仅在原负向mutation之前补五个真实字段：tool_workflow、actor_kind、model_issued、parent_model_run_id、model_receipt_sha256；没有修改97输入或断言，也没有修改生产代码。七条命令中六条成功、一条为保留的预期夹具拒绝，不写成七条全零。

完整消费者绑定实际C632的60791字节 `ordinary_moto_notes.py`（SHA-256 `5dd26a4d1cd42913710a32ead2b1d8771e999f493c160a64fc568c98122d5986`）与原配置／driver。真实Java producer生成证明供完整消费者读取；不是只对函数切片重新命名版本。所有补测Phone、模型、native执行均为零。

## 手机事实

Notally632已通过真实保存、离开编辑页、重开和内容核验：一轮模型决定、五个工具子步骤，Qwen/NPU/8192/4，物理屏输入为零，所属外层释放通过，主屏未观察到变化。业务证明为 `hepta.notally-controller-completion.v1`。

该任务native收尾尚未独立读取，当前只有App收据内嵌证明。不能把业务通过写成App/native/generation全部原件独立通过，或声称全部算子100%在NPU。[当前事实和原件摘要](STATUS.json)

本轮计算器创建被已有恢复占用拒绝，未创建、未开始、零输入。Moto、商城与携程的新业务结果尚未闭合。旧版携程登录墙、商城数据错误和Moto读回失败仍按原版本保留，不由源码修复自动改判。[历史业务](PHONE-RESULTS.md)

## 未覆盖项

本次HOST资格不验证Android真实输入、模型数值、账号登录、App网络、目标内容或资源关闭。实际101成员包缺三个旧私有fixture，benchmark corpus为公开合成版本，依赖旧资产的资格不能继承。断USB、重启后无主机自举、热稳定性、任意主屏并行和全App覆盖仍需独立实测。
