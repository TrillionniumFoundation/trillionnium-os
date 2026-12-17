# Hepta269：实际安装源码与 HOST 资格材料

版本 `0.269.0-local-bg-resident`，versionCode `269`。

**完整构建、一次签名、一次保留数据安装已实际通过。本目录不声明本地模型已经完成真实 App 业务，也不声明54个 App或所有blocker已通过。** 后续手机任务及恢复结果需要独立对账；HOST测试、安装身份和端到端业务是不同证据。

## 本版改变什么

267的原生resident进程在完整核对9个runtime与2个model/projector文件后，因consumer要求12项而在模型装载前退出。269把`ResidentSession::bind_pins`的数量和模型下标从真实runtime数组长度导出，并新增顺序、路径、大小和完整SHA的对应检查。实际集合为9+2=11；没有删除旧held-FD、inode、父目录、热调用身份、IPC或截止时间检查。

本版同时保留已资格的268内容：Sico2B/4B的General工具协议与固定模型配置、视觉观察/输入契约和AX风险下限，以及267的监控与主屏自然切换修复。269的固定接收入口只补两个已固定SHA/大小的Sico2B资产路由，保留原nonce、单次stream、截止、取消和完整哈希核对。资产接收的HOST测试不代表手机已完成传输或模型推理。

相对267完整构建清单有72项变化；本公开source增量有32项修改与32项新增，复用1553个未改变的Git blob。所有生产Java、native C++、配置和可复跑测试都使用实际冻结字节。8项重复生成的测试输出不再复制进Git，原始身份见`WITHHELD-GENERATED-TEST-OUTPUTS.json`。

## 真实构建和安装身份

- Java：417个source、1874个class；最终JAR为5,528,056B，SHA-256 `5fddce7a171b2b68ee147530538cf1c2172d5e1fe0d8b986c3ee55fec411a90a`。
- signed APK：49,882,630B，SHA-256 `962a3fb22a48a1f5d62fe0d7ad3102388f8ffee5dfac8e64c4031893fb95dab6`。不把APK或模型权重上传本目录。
- APK保留69个非签名成员、45个native成员；44个native不变，仅VLM worker替换为250,920B、SHA-256 `5ba4d736fa6c1fb88c463e7fe57a8473319323e41070119ac7480e5443bf6150`。未增加INTERNET权限。
- 实际安装报告确认同证书、同UID及保留数据；49项模型元数据、4份偏好、runtime原始字节保持，安装前后独立检查原owned资源和三个active journal均缺席。安装没有手机输入，也未把旧未确认历史改成成功。

`ARTIFACTS.json`给出实际build、signed、install与完整JAR资格报告的大小/SHA及经过筛选的结果字段。原手机状态、命令日志、会话记录、签名密钥和凭据不在此归档中。

## 实际 HOST 验证

完整269 JAR执行25步、15组资格；详见`qualification/SUMMARY.json`与`source/tests/integration269/qualify_final.py`。这些组覆盖Sico2B/4B工具与视觉协议、AX风险下限、视觉票据/窗口约束、current monitor、主屏新任务/已知presentation、app clause、prompt、preflight、cadence与固定接收路由。所有生产类来源均绑定实际最终JAR；平台端口明确使用fixture。

原生pinset另有实际production函数HOST编译：baseline复现4个断言，candidate14cases/32assertions通过，包含漏项、额外项、重复、顺序、大小/完整SHA以及热路径inode/FD/path变化拒绝。它没有执行手机GPU/NPU或加载模型。

## 清单边界与复现

`SOURCE-MANIFEST.json`是实际完整1653成员清单原字节：242,483B、SHA-256 `00034df5acbb0dbbb98d4ae9a923da94d49d155a3029c813317d02eb62766603`。Git公开source有1617个blob。36项未上传：原24个native生成库、4份包含原设备资料的provenance，以及8个可重复生成的测试输出。所有遗漏均显式列SHA，不声称这是包含全部外部构建输入的备份。

`python3 verify_source.py`验证公开source是否完整且与冻结清单相符；`--require-complete`还要求全部36项原件在场。`materialize_native.py --apk /path/to/the-exact-signed269.apk --check-only`只检查其中24个native源码依赖；去掉`--check-only`才恢复它们，不处理权重或私有provenance。

`build.py`保留实际构建脚本原字节。它依赖原HOST上的264工具链/编译依赖、267/268基准JAR与完整source、`SOURCE-ADMISSION.json`列出的真实原件、当前单独native worker与全部source输入；没有为了公开目录而取消这些身份核对。因此公开目录单独下载不等于可立即完整构建。已保留的绝对路径和旧candidate标签是原构建来历，不是当前版本或新设备资格的替代证据。

最终JAR测试的原命令形态：

```sh
python3 source/tests/integration269/qualify_final.py \
  --product-root /home/qq/hepta-bff73-final269-r2 \
  --jar-sha256 5fddce7a171b2b68ee147530538cf1c2172d5e1fe0d8b986c3ee55fec411a90a \
  --out /path/to/a-new-qualification-directory
```

## Git 范围与结论限制

归档基于branch `codex/hepta-227-ime-guard`的实际读取head `5c508bc9f9ad3b7140b28c935ca358beea6e25b0`，复用267 source tree `89bcd84dafb915465622cd523546df580754abc9`。预计算的新source tree为`e483eae0eec2edda297936683f4b1fb8ca2a36ba`；写入时必须与真实Git创建回执一致，分支更新必须以原head作lease并再次核对。这里只新增`background-actions269`，不修改267或其他并发目录。

这是`projects/...`内的开发源码材料，不是G1主干、Android镜像或公开产品发布的资格晋升。当前Repo head的CI、审核和手机端到端验收不能由这些HOST结果替代。
