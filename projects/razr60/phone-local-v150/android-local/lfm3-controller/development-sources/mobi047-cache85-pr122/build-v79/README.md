# Cache85 + PR122 的固定 v79 构建入口

2026-12-15，固定 SDK 6.6.0.0 / Tools 19.0.07 下的37个翻译单元已完成实际v79编译、LTO链接和产物检查，总耗时44.175秒。新raw DSP为1,011,016 B，SHA256 `f66e3afb43b36f938acd109722a60521e26d23316b812ed0bb28e801e3d6407a`。其受影响内核在v79模拟器上24/24候选用例通过，旧源对照18/24用例失败。完整手机模型资格仍待运行。

[OFFLINE-VALIDATION.json](OFFLINE-VALIDATION.json) 记录同一份新版构建器的实际测试：准入 48/48、结果发布故障 10/10、XQF 作用域与覆盖冲突 24/24。48 项保留原案例名称，仅适配新解析 API、真实 XQF 参数及拒绝文本；发布测试程序全文未改。24 项使用原始完整轨迹中提取的全部 7 个相关赋值事件，完整轨迹回放单独记录。上述测试不代替 Hexagon 编译或数值验证。

## 实际构建与数值检查

[ACTUAL-VALIDATION.json](ACTUAL-VALIDATION.json) 记录实际构建、对象及链接核对、ABI检查和模拟器原结果的SHA256。37个LLVM bitcode对象与实际链接集合对应；格式检查不等于IR语义验证。新旧private DSP的88个动态导出一致，9个ARM依赖已按实际字节核对，NDK r28c可用；下一步重建带新runtime pins的worker，并同步manifest与Java pins。

首次模拟器因为缺少libncurses.so.5在装载阶段exit127，执行数值用例为0。`restore_private_ncurses5.py`经Ubuntu archive签名及索引SHA256验证后，在私有目录提取两份官方ABI5库及原相对符号链接，不安装系统包、不更改SDK。

`run_simulator_probe.py`、`sim_probe_reference.py`和`sim_probe_driver.py`精确抽取受影响SSM decode4与FWHT32/64 helper，运行24候选及24旧源控制用例。候选24/24通过、0失败lane；对照6通过、18失败、518失败lane。模拟器命令exit0、耗时1.104秒；完整资格过程18.179001秒。SDK、probe和私有依赖前后核对通过。原reference明确允许subnormal flush；本测试范围不包括完整native DSP库、模型或实体手机。

## 已补齐的连接

入口只使用本地固定输入。经过 SHA256 校验后，导入原 builder 的准确字节，仅复用文件哈希、排他写入、进程时限、子进程组回收及 ELF 辅助函数；原 `main()` 和下载函数均不执行。

源输入先匹配保留的完整 `SOURCE-MAP.after.json`，逐文件验证 HTP、`ggml/include` 及相邻两个目录的直接头文件。这样只复制原生构建实际需要的闭包，避免再复制约 471 MB 的完整原仓库。六项 Cache85 后像必须与真实胶囊完全一致。在全新私有目录应用 PR122 的四个 hunk 后，源差集必须严格为六项 Cache85 加三项 PR122，共九项；原保留源码不写入。

真实构建固定为 SDK 6.6.0.0、Tools 19.0.07、v79、Release、`toolv19_v79`、37 个翻译单元、目标 `ggml-htp-v79`、并行度 2。SDK 的 9,497 项文件/目录/符号链接在构建前后均须匹配完整清单，主机 CMake、Ninja、Python 身份也固定。

CMake 展开跟踪记录真实 `XQF_ARGS`，并验证共享链接有 `-flto`。入口检查真实编译数据库中的每个输入、输出、编译器、架构和 LTO/XQF 参数；捕获 Ninja 计划链接命令，再与实际 verbose 构建输出逐参数比较。原成功编译日志显示 QURT 对象名为 `.c.obj`，入口已按此绑定，消除了误用 `.c.o` 的集成问题。

新 `.so` 必须是 ELF32、小端、Hexagon `EM_HEXAGON=164`、共享库、`e_flags=0x79`，并包含原 SWIV 后处理节。旧 raw DSP、private DSP 和 worker 三个 SHA 均不能成为新产物。实际反汇编会被保存，但语义审查和数值测试仍须单独完成。

## 身份发布与磁盘满处理

完整 `RESULT.json` 先写入并 `fsync`、回读计算 SHA；随后才将身份写入同目录排他临时文件、`fsync` 和回读。最终身份以不覆盖的原子链接发布，移除临时链接，再持久化目录。若发布后目录 `fsync` 失败，只撤回本函数创建的 inode，不删除旧文件或另一写者文件。

成功标记为 `CANDIDATE-IDENTITY.json`，其中 `completed_result` 绑定完成结果的准确字节数和 SHA。下游必须校验该结果文件，并同时核对身份中的 `raw_dsp`、`ELF`、`contract_sha256`、`source_closure_sha256` 与结果的对应字段及实际文件。单独的 RESULT、旧结果、临时文件、孤立身份 JSON 均不足以激活运行时。所有真实构建结果仍写 `runtime_activation_allowed=false`、`numerical_qualification=NOT_EXECUTED`。

故障测试使用真实文件操作，在 RESULT 文件、临时身份文件、发布前目录、发布后目录四个 `fsync` 点注入 ENOSPC；也验证半写、已有文件保护、无身份的失败结果，以及真实 CLI 缺少 map 时的失败行为。测试标记使用 `TEST-*` 名称和测试专属 schema，不是成功构建身份。

## 当前固定输入

AI MAX 已恢复 SDK 6.6.0.0；9,497 项目录、文件和符号链接通过完整清单核对。实际源码闭包为 157 项、2,775,217 B。第一次配置的原始失败结果、2,698,451 B 完整 CMake 轨迹和 37 条编译数据库均保留。新版继续检查原文件来源、根配置初始化至 v79 启用与共享链接的完整序列，并独立要求每条生成命令保持有效 `-O2`、v79、LTO 及唯一且无后续覆盖的 XQF 参数。嵌套上下文仅记录，不与根配置混合。

| 输入 | 固定要求 |
|---|---|
| 原 builder | `build_v79.py`，22,020 B，SHA `fefadd7343c716ba9101920dd3675f11d2b69a6286a65983b4265c7a241f92aa` |
| Cache85 源胶囊 | `Hepta_Mobi047_Cache85_Source_Backport_r1.tar.xz`，75,360 B，SHA `fff50dcb6ea9989bcd2a1f1fe3160d357b64b37b6939bf22784be5587698ec44` |
| 冻结源码 | 提交 `61b9a2c37a702eec985703434e7e4a440a413b41`，已应用六项 Cache85 修改 |
| 完整原修改后清单 | `SOURCE-MAP.after.json`，1,260,852 B，SHA `c1095e15f6980c8a903485a98bf206d485d32ac3399ddd495fd516b096255219` |
| PR122 候选目录 | `CANDIDATE-MANIFEST.json` 和 `mobi047-cache85-pr122-minimal.patch`，准确身份见合同 |
| 固定 SDK | 恢复目录下含 `6.6.0.0/`，全部规则性文件总量 3,344,128,857 B |
| SDK 完整清单 | `SDK-MANIFEST.original.json.gz`，546,114 B，SHA `ae0be4784cb5f78e1cda849bf1fea7d6cc387a3923acecdd5a097b1d25f35154` |
| 固定主机工具 | `/usr/bin/cmake`、`/usr/bin/ninja`、`/usr/bin/python3`，文件身份见 `BUILD-CONTRACT.json` |

原 SDK 压缩档为 694,150,896 B、SHA `4a916e42c1dab9efdf2e58773f901ea780fa43c907bf054ab76572a3b3d942f4`。本入口不下载、安装或重新分发 SDK。应从现有许可覆盖的原保留来源恢复；更换工具链需要另建合同和候选身份并重新验证。

## 执行入口

下列绝对路径是输入参数占位，须替换为已核实的保留路径。输出目录必须不存在，且不能与原源码或 SDK 根互相包含。失败运行保留自己的结果和日志，重跑须换新输出根。

仅准备准确源码，不执行 SDK 或编译器：

```sh
python3 -I -B /absolute/candidate/build_cache85_pr122_v79.py \
  --base-builder /absolute/retained-inputs/build_v79.py \
  --cache85-capsule /absolute/retained-inputs/Hepta_Mobi047_Cache85_Source_Backport_r1.tar.xz \
  --pr122-directory /absolute/mobi047-cache85-pr122-r1 \
  --cache85-source /absolute/retained-cache85-source \
  --source-map /absolute/SOURCE-MAP.after.json \
  --prepare-only \
  --output /absolute/new-native-source-check-r1
```

恢复完整 SDK 与固定主机工具后执行真实构建：

```sh
python3 -I -B /absolute/candidate/build_cache85_pr122_v79.py \
  --base-builder /absolute/retained-inputs/build_v79.py \
  --cache85-capsule /absolute/retained-inputs/Hepta_Mobi047_Cache85_Source_Backport_r1.tar.xz \
  --pr122-directory /absolute/mobi047-cache85-pr122-r1 \
  --cache85-source /absolute/retained-cache85-source \
  --source-map /absolute/SOURCE-MAP.after.json \
  --sdk-parent /absolute/restored-sdk-parent \
  --sdk-manifest-gzip /absolute/retained-inputs/r4/sdk-cleanup/SDK-MANIFEST.original.json.gz \
  --output /absolute/new-native-build-r1
```

`--prepare-only` 成功时退出码为 0，但 `RESULT.json` 的 `passed` 仍为 `false`，状态为 `source-prepared-build-not-run`，不会生成成功身份。只有真实编译和全部构建检查通过才可能写 `passed=true`。完整新运行限时 1,800 秒，配置、编译、反汇编分别有时限；进程回收只涉及本次新建的主机进程组。

## 重现准入测试

```sh
python3 -I -B /absolute/candidate/test_build_admission.py \
  --retained-inputs /absolute/retained-inputs \
  --pr122-directory /absolute/mobi047-cache85-pr122-r1 \
  --pr122-baseline-directory /absolute/mobi047-cache85-pr122-r1/local-apply-check \
  --output /absolute/new-native-admission-r1

python3 -I -B /absolute/candidate/test_identity_publication.py \
  --retained-inputs /absolute/retained-inputs \
  --pr122-directory /absolute/mobi047-cache85-pr122-r1 \
  --output /absolute/new-native-publication-tests-r1
```

`retained-inputs` 除原 builder、胶囊和 SDK 清单外，还须有原 `actual-build/BUILD-RESULT.original.json` 及 `actual-build/compile-v79.stdout.original`。三项 PR122 原前像取自已有的 `local-apply-check`，测试不会改写该目录。

48 项准入检查覆盖每项 Cache85/PR122 遗失、额外源修改、输入漂移、旧 DSP/worker/成功结果误接、真实 QURT 对象命名、37 TU 和显式输入/对象绑定、LTO/架构/XQF 丢失或冲突、链接歧义、缺 SDK、篡改 builder/清单及已有输出根保护。这些只证明准入检查有效，不能证明新代码已由 Hexagon 编译器接受。10 项发布故障检查已在本次同一份新版构建器上重新执行。24 项 XQF 测试覆盖来源、frame/global_frame、嵌套检查和后续覆盖冲突；这些检查仍不构成 native 运行资格。

## 后继产物仍需的资格

真实新ELF已产出，受影响helper数值验证已完成；后续继续完整运行时集成及手机模型资格。上游 PR122 附带的模拟器测试使用较新 SDK/Tools，并依赖本基线缺少的函数，不能拿上游测试结果代替本候选的测试。

数值验证通过后，应生成新的 private DSP，更新运行时依赖清单和 `runtime-pins.h`，重建 worker，让 Java/APK 校验绑定同一批新身份，再对准确运行时做手机资格验证。旧 239 的 native 产物和原有测试仍属旧身份，未被登记为已吸收 PR122。

本轮只清理自己生成且已有结果记录的损坏测试夹具及精确重复 native 压缩包；Library v3 原件、必要保留输入和全部测试结果均保留。不得因为实验清理再次删掉后续真实构建依赖的源码或完整清单。

## 回退

本目录是未激活的后继构建入口。删除本目录即可回退这次支持代码添加；已安装APK、模型、原native bundle和worker保持原身份。实际源码、SDK、数值和手机资格完成前不得将构建结果标为运行时已更新。
