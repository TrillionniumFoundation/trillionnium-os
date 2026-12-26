# 构建 994 源码

994 直接承接 993 完整源码。860 份源码、571 份 Java 中，858 份逐字保持；只更新 AndroidManifest.xml 的版本和 LocalModelImport 的安静窗口样本保留。实际完整构建产生 2561 个类，相对 993 有 2560 个类逐字相同，只有 LocalModelImport.class 变化，没有类新增或删除。

[实际构建与签名摘要](PUBLIC-BUILD-RESULT994.json) · [完整输出哈希](EXPECTED-BUILD-OUTPUTS994.json) · [当前完整 HOST 回归](PUBLIC-QUALIFICATION994.json) · [源码差分](SOURCE-DELTA994.json) · [原生库继承](NATIVE-RUNTIME-CLOSURE994.json)

## 本次变化与保留边界

LocalModelImport 在最多八个安静期样本中保留第一个时间锚点，并淘汰中间旧样本，使有界样本窗口仍覆盖原规定安静期。修改前先验证输入；owner、设置 lease、journal、完整 hash、复制、发布和 abort 要求保持。本改动没有更换模型、GPU/NPU 加载路径或原生 worker。

993 的三个业务修复全部保留：携程完整图比较复用同次计算的索引，京东查询与已允许的关闭登录页提示保持。原 2500 毫秒动作时效、完整图、节点和 owner/window 身份、授权、900/120 秒控制器期限及业务预算均未放宽。HOST 边界回归不能替代 Android 现场耗时或业务完成证明。

## 已有实际资格

实际八步构建和原七步签名成功；原签名输入、签名时资格与签名回执保持原件。之后对同一 994 完整 JAR 执行九条原 HOST 命令，所有返回码为零。九个资格角色合计 1261 次用例调用、4423 项检查：

| 角色 | 用例调用 | 检查 |
| --- | ---: | ---: |
| Engine / OPLOWER0 | 239 | 414 |
| 京东查询提示 | 14 | 76 |
| 过期动作可观察性 | 22 | 152 |
| 业务针对性边界 | 31 | 130 |
| 航班 Java 与短信页 | 177 | 277 |
| 航班 Python 配对与短信页 | 116 | 118 |
| Gemma 计算器合同 | 183 | 350 |
| Mini5 / Xiaomi 与嵌套输入配对 | 437 | 1519 |
| Mini5 导入安静窗口 | 42 | 1387 |

这些是含重叠边界的套件用例调用，不是 1261 种独立业务。测试只编译 harness，生产类来自同一完整 JAR，没有 production overlay、生产重编译、手机操作或模型推理。另列的 31 项先前原生合同是历史记录，本轮没有执行 ARM worker，不额外计入此总数。此次补齐的完整回归发生在原签名之后，不回写原签名时资格。

## 按公开入口构建

提供 EXTERNAL-INPUTS.json 固定的五个工具、八个编译依赖和 99 个运行时文件，在全新输出目录执行：

    python3 -I -B build/verify_public_source.py --root .
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/fresh-public994-output

公开入口绑定实际 994 完整类清单、JAR、DEX、资源和构建身份；原八条工具命令保持。直接原生父合同复用已公开的 NATIVE-RUNTIME-CLOSURE993.json，并核对固定完整文件哈希、明确 schema、993 版本和全部 77 成员；当前 994 闭包与父源码、JAR、unsigned APK 及当前输出分别绑定。本次只生成和核验公开投影，没有重新运行公开构建入口。

全部 77 个原生文件逐字继承，新增、替换和删除均为零；其中 73 件在 lib、4 件是 LiteRT 资产。普通 worker 和既有 GDN 诊断 worker 不变；OPLOWER0 仍仅为隔离诊断选项，不表示全 F32，也不放宽六项数值门。

991/993 的版本化历史证据继续保留。公开包不含模型权重、APK、用户指令、AX、截图、私有测试夹具或凭据。994 安装、京东/携程/便签业务、49 应用首页检查及新的数值比较须分别引用真实设备结果；本页与上述 HOST 回归不声称这些设备验收已经通过。
