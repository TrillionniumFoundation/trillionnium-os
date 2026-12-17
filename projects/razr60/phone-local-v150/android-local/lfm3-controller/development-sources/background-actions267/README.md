# Hepta 267：监控读取与主屏任务并发候选

版本 `0.267.0-local-bg-census`，versionCode `267`。

**源码准备时状态：完整构建和六组 HOST 验证通过；尚未安装 267，端到端业务验收仍为 0/54。** 签名已完成并核验，实际 signed APK SHA-256 为 `1ef9c3a5a2fb9b2e536e41235ebc902b8ff7491ddaf8b421d3c00984a72f07eb`，大小 49,841,670 B。这里不宣称真机延迟改善、模型工具循环成功或全部 blocker 闭合。

## 变更目的与范围

266 真机任务在创建后台虚拟显示后、进入模型和业务 App 前，因 `TASK_LOCATION_CENSUS` 超过原监控截止时间而释放。267 压缩同一次读取中的重复读取和纯解析工作，保留真正的前后系统采样与原截止时间。

相对已发布 266，仅改变 **9 个 Java 源文件和 AndroidManifest.xml**，其中新增 `PublicRetiredReadSchedule.java`。Manifest 只改变版本号。

- 监控链：`BackgroundDisplayBroker`、`BackgroundTaskOrganizer`、`ProfileTaskPlatform`、`PublicDormantRecentRead`、`PublicRetiredForeignObservation`、`PublicRetiredForeignReader`、`PublicRetiredReadSchedule`。只复用同一 `PublicTaskRead` 内、同线程、单次领取的内容；该重型路径中 task 与 recents 读取分别由 3 次降至 2 次。WM 仍有前后 activities 采样，最终 recents/task、display 和 owner/PM 检查仍实际执行。原 deadline、lease、读门和释放规则保持。
- 主屏任务链：`PublicOwnGroupPhysicalFence`、`ProfileOwnedTask`。若用户自然打开的新 user 0 物理屏任务恰好跨越 A/R 采样，必须先证明 recents/global 身份一致、owned/user 10 边界未变，才允许在原 deadline 内最多一次整批重读；失配本身不获得放行权限。不接受新的 foreign user 10 任务、不允许本 owned 任务漂移、不重放输入；strict/history 入口保持。

基准 commit：`686948616318c73c34df8a3e2a7c0783089f7501`。基准 source tree：`ebb3bd41deb7bd2b76265afd75727d0662080171`。预计算的 267 source tree：`89bcd84dafb915465622cd523546df580754abc9`；该值须与实际 Git tree 创建回执一致。

## 已有实际证据

完整构建：**410 个 Java 源文件、1848 个 class**。unsigned APK 保持 **69 个 payload 成员、45 个 native 成员**；native、secondary DEX 和其余原负载保持，未添加 INTERNET 权限。

| 对本次完整 267 JAR 的验证 | 实际结果 |
|---|---|
| 原 cadence/concurrency/retirement fixture | 7 scenarios PASS |
| 原 prompt budget fixture | 7 checks PASS；保留 baseline 缺陷复现 |
| Current monitor / 实际 PublicTaskRead Prefix | 14 cases / 58 assertions PASS |
| Physical new-task + known-presentation | 25 cases / 173 assertions PASS |
| App clause | 35 cases / 85 assertions PASS |
| VLM preflight hotpath | 20 cases / 43 assertions PASS |

实际完整 JAR：5,447,508 B，SHA-256 `8cbc8935c67f0f3d3d99dcaa085059e084042592c7e639ba6cf1f95fbbe3fc28`。

`PUBLICATION-MANIFEST.json` 绑定实际 build、unsigned APK 和六份原始 HOST RESULT 的路径、字节数、SHA。签名步骤已读取并核验实际 steps、stdout/stderr 和 JAR 来源，使用原证书完成一次签名，随后验证了签名前后负载一致。

## 精确发布材料

- `SOURCE-MANIFEST.json`：完整构建清单 **1613 文件 / 237,504 B**，SHA-256 `e7ac127a6bf74b4f99262fc25851af534c1107204388f715fc9332da8617d5e8`，与实际构建逐字一致。
- `SOURCE-DELTA.json`：实际构建沿用的 264 基准差异，**5,141 B**，SHA-256 `1d23dcd4dce8b124247c9491d12f2bcbce0cc6a4145d9fbcefd293fac1046442`。相对已发布 266 的最小十文件差异另见 `DELTA-FROM266.json`。
- `SOURCE-GIT-BLOBS.json`：10 个精确 UTF-8 源码 blob 的完整内容、字节数、SHA-256、Git blob SHA-1 和基准身份。
- `SOURCE-TREE-OVERLAY.json`：以 266 source tree 为基准的最小 Git tree 输入。修改前的九个既有文件已逐一核对 Git blob 与完整构建清单；另新增一个 Java 文件。

**构建清单与 Git 发布文件数不同。** 266 Git source tree 含 1584 个 blob，未发布 28 项既有构建输入：24 个 native `.so` 和 4 个 producer/provenance JSON。267 延续此边界，Git source tree 为 **1585 个 blob**，复用 1575 个未修改的已发布文件；完整构建清单仍包含 1613 项。`UNPUBLISHED-RETAINED-INPUTS.json` 列出这 28 项及 SHA。没有把源码发布表述为包含全部构建输入的完整备份。

新 monitor/physical fixture 与 runner 保留在独立资格材料中；没有在构建后把它们补进已冻结的产品 source manifest。本版不合入仍待独立资格的 Sico、通用 image_click 或视觉策略候选。本材料准备过程只有本地文件写入和 GitHub 只读获取，没有 Git 写入或手机操作。

## 尚未证明的行为

HOST 测试没有执行手机 Binder、本地大模型或真实 App 业务，不能证明所有 App 均可后台操作，也不能证明购物、机票、备忘录已经完成。后续仍须核对 267 的实际安装结果，并在 owned 虚拟显示中取得可核对的本地模型—工具—App 业务结果，同时确认主屏正常使用与失败后释放。
