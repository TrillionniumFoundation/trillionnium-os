# Hepta local Android source — 631-r2

当前源码已对齐实际完整631-r2构建：**857个公开文本文件、568份生产Java、2538个类**。原8步构建通过；同一完整JAR上的Moto97案/586检查、完整配对71次案例调用、历史卡46案/893检查及Main VD18案/88检查均有独立HOST原件。私有104成员包装也已完成，继承相同JAR、DEX及74个native。

**这些是源码、构建和HOST结果，不是手机端到端通过声明。** 本页保留下面629历史检查点；631签名、安装、控制器发布及真实业务应以另外的当前回执判断，不从代码版本推断。[631-r2说明与风险](tests/review-root568-631-r2/README.zh.md) · [机器状态](STATUS.json) · [源码映射](SOURCE-PROJECTION631.json) · [构建](BUILD.md)

新增补足包括严格Moto历史NPU身份、配置恢复提示、Main虚拟屏省略Visible section时的精确识别。既有Moto通用回执replay字段、严格正文、历史卡和购物阶段修复均保留；没有增加输入、网络、账号或foreign任务清理权限。

---

## 保留的629历史检查点

# Hepta local Android source — 629

本轮中文总览：[本机模型、后台虚拟屏、真实测试与剩余阻塞](TECHNICAL-AND-PHONE-REVIEW.zh.md)。该报告区分实际安装 629、尚未部署的 Moto 回执候选、历史模型数据和连接中断与恢复，不新增手机业务通过声明。

**629 is installed, and its controller and supervisor are bound and published.** The original normal **627→629** upgrade preserved the complete data archives, the 140-byte Qwen3.5 4B / NPU / 8192 / 4 configuration and both optional Sico files. The first actual Moto task failed with `No value for replay_allowed` while processing the body-replacement attempt; save-and-reopen is not proved. A later JD task stopped when the verification-code confirmation expired naturally, without approval, rejection or an SMS-send action. The two recorded 629 business tasks both failed; Notally629 had not been created at the JD/outage checkpoint. The two earlier attempts against the previous 626 identity remain preinstallation refusals. [Current state](STATUS.json) · [629 installation facts](INSTALLATION629-FACTS.json) · [Controller publication](CONTROLLER629-FACTS.json) · [627 checkpoint](README627.md)

629 retains the complete **626 source** and adds a narrow Moto Notes literal-body repair. It does not import 627's bounded extra-LF acceptance or its rejection of user bodies ending in CR/LF. The actual 627 source review found only those two Notes changes and the Manifest version; all 74 native members remain equal. The original 627 source, installation, publication and qualification remain as history. [Source projection](SOURCE-PROJECTION629.json)

After recovery, the coordinator restored local ADB and rechecked the same 629 identity. A new Notally629 scope has started; its original business and resource results are pending and no pass is inferred.

## Restore the original Moto body, then prove save and reopen

The original 626 task accepted public text sharing but read the requested body followed by 40 LF characters. It stopped before leaving and reopening, and remains a failed task. The new workflow handles that precise initial-draft condition with one owned, freshly observed accessibility `ACTION_SET_TEXT` carrying the original literal body. It then requires a fresh exact readback, transition to the list, unique-title reopen and two fresh final observations.

The repair is confined to the bound Moto workflow after accepted public sharing. It does not let arbitrary model JSON acquire the private workflow action. Target, window, node, owner, freshness, action-claim and original deadline checks remain. An unrelated mismatch, failed write, repeated repair or incomplete save/list/reopen remains a failure. Leading zeros, decimal formatting, punctuation and user line breaks remain literal content. [Workflow source](source/src/org/trillionnium/hepta/local/MotoNotesWriteWorkflow.java) · [Validation](VALIDATION.md)

Typed Moto, flight and product workflows still require eligible **Qwen3.5 4B / NPU / 8192 / 4**. Other local profiles retain their existing General loop. Independent goal verification, authentication and cleanup remain separate.

## Evidence at this checkpoint

| Gate | Actual result |
| --- | --- |
| Complete production build | 1,995 files, 567 Java sources, 2,537 classes;2,524 classes unchanged and 13 changed from 626 |
| New Moto qualification | 97 Java cases/590 assertions plus 31 paired-reader cases on the actual complete 629 JAR; no separate assertion count invented for paired cases |
| Shared Calculator compatibility | 18 family members byte-identical;3 ActionDecision members assessed through unchanged source and resolved-instruction comparison, not a new Calculator suite |
| Native payload | All 74 members identical to source 626 and actual 627; zero replacements |
| Independent public rebuild | Eight commands passed; whole production JAR, DEX, resources and fixed native payload reproduced |
| Owner signing | Established seven-command chain passed with the original certificate |
| Normal upgrade and C/U publication | Original 627→629 installation passed; actual C629/U629 published with 31 sources and 23 direct dependencies |
| 629 phone business | Two terminal cases, zero passes: Moto receipt failure; JD confirmation expired with zero actions. Notally not created at the JD/outage checkpoint |

The complete production/public JAR is `a3b1a31ed60909011f3b3b7f5d2d91b436bf13f6bb5166e4a927db70b07493ab`, 7,555,907 bytes. The public projection has 856 text files. Its unsigned APK uses public identity and synthetic corpus and excludes 3 private qualification assets; it was neither signed nor installed. [Build](BUILD.md) · [Public comparison](PUBLIC-BUILD-COMPARISON629.json)

## Actual phone and numerical results remain versioned

629's first ordinary Main Moto task completed one model round and two action attempts. Public sharing was accepted and the exact initial 40-LF condition was recognized. The workflow then recorded `body_replacement_attempted=true`, `body_replacement_accepted=false` and `No value for replay_allowed`; there was no final body readback, list transition or reopen. Those flags do not establish that the accessibility action had no effect. Model exit was 0 with a valid receipt, and owned outer release succeeded. The case remains **FAIL**. [Original 629 case](PHONE-MOTO629-QWEN-FACTS.json)

JD629 completed two model rounds and zero action attempts. “获取验证码” was not approved or rejected; confirmation expired naturally and no SMS-send action executed. Model cleanup was known. The original outer release body was temporarily unread during an SSH interruption. After recovery, its full 4,962-byte stdout and original state verified owned release, no other-task modification and zero main/cover/business inputs. Release was not replayed. [JD facts](PHONE-JD629-QWEN-FACTS.json) · [Connection boundary](HOST-CONNECTION629-FACTS.json)

The 626 Qwen cohort has **3 completed tasks and 0 business passes**: Ctrip required authentication after a real query; Moto rejected the extra-LF editor body; Xiaomi reported an App data error after real search inputs. All 3 have independent model/inner cleanup and owned outer release. Earlier 623 LFM3 Calculator success and Sico failures retain their original scope. [Phone results](PHONE-RESULTS.md)

The preserved CPU 624/HTP 626 fixed-prompt comparison failed its engineering numerical gate for all 4 HTP settings. All 5 generations also used `total` rather than the requested `value` field. Unchanged native bytes do not establish a new 629 numerical pass or general model-accuracy conclusion. [Original numerical facts](NUMERICAL624-626-FACTS.json)

Open **“Hepta 本地助手”** for ordinary use. The [Chinese guide](USER-GUIDE_ZH.md), [English guide](USER-GUIDE.md) and [App coverage](APP-COVERAGE.md) retain actual controls and work-profile account boundaries. Authentication, exact saved-note readback, product results, HOME, unrestricted main-screen concurrency and physical disconnection/reboot each need separate evidence. There is no all-App pass claim.

Source/build/controller parent 626 and actual installation predecessor 627 remain distinct. The factory bound the successful original 629 installation result and issued no Phone commands. No old signature or failed attempt was overwritten. [Controller publication](CONTROLLER629-FACTS.json)

No APKs, model weights, credentials, private owners, raw phone captures or device identifiers are distributed. Preserve [README627.md](README627.md), [BUILD627.md](BUILD627.md), [VALIDATION627.md](VALIDATION627.md), [STATUS627-BASE.json](STATUS627-BASE.json) and all earlier 626/624 records.
