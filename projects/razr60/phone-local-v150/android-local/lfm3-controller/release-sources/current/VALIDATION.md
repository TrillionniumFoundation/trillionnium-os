# 640 的实际 HOST 资格

四组测试全部针对同一完整生产 JAR `ebc3c939e6118e51c0990b2baf024ae06dbada87375f05046a777f32ca9cf5eb`。测试只编译 harness；各组记录的生产类 CodeSource 都指向该 JAR，没有生产类 overlay 或替代 stub。[完整摘要与原回执哈希](PUBLIC-QUALIFICATION640.json)

| 角色 | 案例 | 检查 | 范围 |
| --- | ---: | ---: | --- |
| main_startup_ui | 32 | 112 | 目录加载、UI epoch、恢复与异常状态 |
| jd_null_child_recovery | 34 | 161 | AX 缺失子节点的有界恢复与拒绝 |
| gdn_engine | 150 | 288 | 四个诊断请求、worker、环境、receipt 绑定及负例 |
| gdn_presentation | 72 | 150 | 新旧诊断结果显示、control ID 与类型拒绝 |
| 合计 | 288 | 711 | 不把历史测试重复计入 |

原作业包含一次 harness 编译和四次 Java 运行，五条命令全部退出 0。`MainStartupUiHost` 的 stdout 是普通 PASS 文本；其余组为 JSON，各组 CASES 与类加载日志另有完整哈希。测试源码在 [tests/review640](tests/review640/README.md)，与实际测试文件逐字相同。

这些是 HOST 方法和协议测试，没有启动 Android 生命周期、执行模型、运行 ARM64 worker 或发送手机输入。288 案不是 288 个已通过的应用任务。旧 632 数值不一致仍是历史实测事实；640 的四个 GDN 对照尚需实际运行，严格门不变。

原签名与普通升级均已实际通过。原安装作业退出 0，结果报告 `passed`、`installed`、`model_ready`、`runtime_preserved` 全为 `true`；完整结果的字节数、SHA256 与 Root 确认的终态列于 [STATUS.json](STATUS.json)。安装成功不等于业务或数值验收通过：控制器首次发布尝试因产品消费者残留 633 常量失败，原失败记录保留，后继适配正在准备；该 HOST 尝试没有发送手机命令，GDN 四次诊断与本版业务尚未执行。公开构建入口只做静态适配，未另跑完整资格或公开重建。
