# 构建 997 源码

997 的直接生产父版是实际 996；本次公开目录由已发布的 994 更新到 997。两条比较轴分别保留，版本化历史文件不删除。

[实际构建摘要](PUBLIC-BUILD-RESULT997.json) · [完整 HOST 资格](PUBLIC-QUALIFICATION997.json) · [完整输出哈希](EXPECTED-BUILD-OUTPUTS997.json) · [994→997 源码与类差分](SOURCE-CLASS-DELTA994-997.json) · [996→997 源码差分](SOURCE-DELTA997.json) · [原生库闭包](NATIVE-RUNTIME-CLOSURE997.json)

## 变化边界

公开增量保留 995、996 已有的 Qwen 当前输入来源、Mini5 分阶段导入与清理、有限航班查询语法、计算器当前窗口校验及 Xiaomi 初始内容处理。具体文件和完整字节哈希见差分，不将这些继承变化记作 997 新增行为。

997 相对 996 只改变 Manifest 版本与 GeneralAppObservation 的 16 行计算器提示：仅当已有受证实的清除观察、当前表达式为空、且接受键数量为零时，说明显示的 0 是清除后状态并提示从已允许的键开始输入。它不自行点击，不改变表达式、按键映射、清除证明、owner/window 绑定或完成验收。LFM3 的 typed calculator 与 Mini5 通用模型路线仍分别验收。

完整源码 860 份，其中 Java 571 份；相对 996 有 858 份逐字相同。完整 JAR 2577 个类，2544 个逐字相同，33 个变化类全部属于 Observation 家族，没有类新增或删除。995→996 的精确匿名类重命名例外没有加入本次后继。

## 实际完整 JAR 资格

原九命令矩阵、995 两套、996 三套以及 CalcClear 38 案都对同一实际 997 完整 JAR 重新执行，生产类无 overlay。十五个角色合计 1460 次 authored 用例调用；原套件记录 6146 项检查，另有 CalcClear 五个 CodeSource 来源检查，共 6151。各套件边界有重叠，不表示 1460 种独立能力。CalcClear 的 137 项语义断言与五项来源检查分别记录。

| 角色 | 用例调用 | 原套件检查 |
| --- | ---: | ---: |
| engine_oplower0 | 239 | 414 |
| jd_query_guidance | 14 | 76 |
| stale_observability | 22 | 152 |
| targeted_business | 31 | 130 |
| typed_flight_query | 177 | 277 |
| typed_flight_pair | 116 | 118 |
| gemma_calculator | 183 | 350 |
| mini_xiaomi | 437 | 1519 |
| mini5_import_quiet_window | 42 | 1387 |
| qwen_gpu_notally_live_origin | 38 | 113 |
| mini5_fixed_staging_cleanup | 23 | 725 |
| flight_readable_owner | 38 | 567 |
| calculator_current_window | 41 | 46 |
| xiaomi_initial_content | 21 | 135 |
| calculator_clear_guidance | 38 | 137 |

31 项历史原生合同没有在本轮重新执行，不计入上述总数。本轮 HOST 资格不含手机输入、真实模型推理、硬件放置证明或 CPU/NPU 数值等价证明；签名、安装、核心业务与 49 应用首页验收须另用各自实际回执。

## 按公开入口构建

提供 EXTERNAL-INPUTS.json 固定的五个工具、八个编译依赖及 99 个运行时文件，在全新输出目录执行：

    python3 -I -B build/verify_public_source.py --root .
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/fresh-public997-output

公开入口仍使用原八条工具命令，严格核完整类清单、JAR、DEX、资源和构建身份。直接原生父合同 NATIVE-RUNTIME-CLOSURE996.json 是原始实际 996 闭包的无路径公开投影；当前 997 闭包与父源码、JAR、unsigned APK 和当前输出分别绑定。77 个原生文件全部逐字继承，99 个运行时成员、普通 worker 及既有诊断 worker 不变。本次仅准备公开投影，没有重新执行公开构建。

原完整图、动作时效、权限、交易确认、900/120 秒控制器期限及业务预算不因本次提示变化而放宽。公开包不含模型权重、APK、用户任务、AX、截图、私有测试夹具或凭据。
