# 四组完整 JAR harness

四个 Java 文件为实际 640 测试源码，原哈希见根目录 `PUBLIC-QUALIFICATION640.json`。先提供完整目标 JAR、`EXTERNAL-INPUTS.json` 指定的八个真实依赖和原 Java/Javac。不要将生产源码传给测试编译器。

原编译参数为 `-encoding UTF-8 -proc:none -implicit:none -sourcepath <empty-source> -classpath <full-JAR:8-dependencies> -d <test-classes>`，随后四个 Java 文件。输出目录只能含这四个 harness 及其内部类。

运行 classpath 为 `<test-classes>:<full-JAR>:<8-dependencies>`，类名前缀均为 `org.trillionnium.hepta.local.`：

| 主类 | 参数顺序 |
| --- | --- |
| MainStartupUiHost | 完整 JAR、同一完整 JAR、新 CASES 路径 |
| NullChildRecoveryHost | 完整 JAR、同一完整 JAR、新 CASES 路径 |
| MainGdnPresentationHost | 完整 JAR、新 CASES 路径 |
| GdnDiagnosticAppHost | 完整 JAR、同一完整 JAR、原普通 worker、GDN1 worker、GDN2 worker、新 CASES 路径 |

原执行还使用 `-Xlog:class+load=info:file=<new-log>`，核对全部观察到的生产类来源恰为目标 JAR；保持该检查。worker 参数是供哈希检查的原文件，不会由这些测试执行。普通 worker、两诊断 worker 分别为 134616、136776、136776 字节，精确 SHA 见 native manifests。

本公开目录没有替代八个真实依赖，也没有包含任何模型或 native 二进制。这里的命令说明不构成一次新的测试执行；原实际结果为 32/112、34/161、150/288、72/150。
