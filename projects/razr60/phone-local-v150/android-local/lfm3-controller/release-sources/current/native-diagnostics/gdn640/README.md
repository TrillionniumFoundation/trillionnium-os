# 两个隔离 GDN prefill worker

`BUILD-PLAN.json` 固定原 41 份源码、编译工具、三件链接依赖、生成文件和每个变体的六条原始命令。39 份源码按完整哈希映射到现有公开树；本目录只新增修改后的 `probe-worker.c` 与 `prefill-gdn-triage.h`，没有替换 App 正常 worker 的源码或二进制。`SOURCE.patch` 保留原窄变更。

## 原构建步骤

1. 按 `source_map` 在新 `SOURCE_ROOT` 重建 41 个相对路径，并逐件验证 bytes/SHA。其中 `native/` 下的 Python 生成器与原 40 源闭包相同。
2. 将新 `SOURCE_ROOT/native` 放入 Python 模块路径，加载其中 `generate_adapter.py`，调用 `generate(Path(SOURCE_ROOT), Path(GENERATED))`。生成的 `worker-appuid.c` 必须为 37838 字节，SHA 为 `6e48532716948f4953f6760addb841e1729b57e7b3535fc4f85fbb48e55269a8`。
3. 提供清单固定的 Android NDK 工具和三件链接库。把 recipe 中 `${NDK_LLVM}`、`${SOURCE_ROOT}`、`${GENERATED}`、`${LINK_DEPS}`、`${OUT}` 置换为自己的绝对路径；这只是路径置换，不更改参数。
4. 为每个变体创建新的 `build-gdn1/payload` 或 `build-gdn2/payload`，依次执行 compile-boundary、compile-text、link-text、elf、strip、payload-elf。strip 前按原流程将未剥离文件复制到该变体的 payload 路径。六步都须成功，最后核清单中的 ELF/依赖/runpath 与输出 SHA。

两次原 ARM64 构建已经完成。这份公开 recipe 是从其原 argv 投影而来，本次发布没有重新执行。此目录不分发 NDK、供应商库或二进制；缺失依赖不能用 stub 代替。

| App control ID | native case | 编译选择 | CPU/HTP |
| --- | --- | ---: | --- |
| gdn2-cpu | cpu | 2 | CPU 参考 |
| gdn2-htp-default | htp-default | 2 | HTP 默认批次 |
| gdn1-cpu | cpu | 1 | CPU 参考 |
| gdn1-htp-default | htp-default | 1 | HTP 默认批次 |

两个 worker 均为 136776 字节，SHA 见根目录 `NATIVE-ADDITIONS640.json`。只有显式新增诊断请求选择这些独立 basename。HTP 诊断在 plugin 加载前设置所选 GDN 值并回读；CPU 参考不应用该环境变量。SSM、MM、FWHT、FA 不作为本次变更变量。普通／warm 生成仍使用原 134616 字节 runner。

`operator_triage` 是绑定与环境证据，明确不证明硬件执行。最终结论必须用相同模型、124 个输入 token、输出位点和完整 float32 logits 对照，并保留 NaN/Inf、误差与排名指标。不能由本目录的构建成功推导数值门通过或业务默认已修复。
