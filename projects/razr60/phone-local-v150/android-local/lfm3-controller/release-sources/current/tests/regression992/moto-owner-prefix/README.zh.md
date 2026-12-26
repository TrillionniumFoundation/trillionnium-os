# Moto 显式前缀回归：原 23 项测试

这里的 Java 测试、`RUN_HOST.py` 与 `OWNER.actual989M01.txt` 保持本轮实际测试输入的原字节。文本为本任务自建测试笔记：标题 `989M01`，正文含时间 `09:30`、编号 `001234`、金额 `199.00`；没有用户账户、私人备忘录或设备日志。

正式 992 完整 JAR 结果为 **23 例 / 112 次检查**，其中业务解析断言 102 次，来源与输入校验 10 次。四个生产类的 CodeSource 指向同一个完整应用 JAR，编译测试时禁止隐式编译生产源码，输出类只允许测试类。该测试没有模型推理、Android 运行时或手机操作。

## 运行入口

使用完整 JDK 17、由当前公开构建生成的完整应用 JAR、该次构建 RESULT 与 PUBLIC-SOURCE-MANIFEST，以及原 JSON 依赖。JSON 依赖 SHA-256 必须为 `3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed`。路径参数须为绝对路径，输出目录必须尚不存在。

```sh
python3 -I -B RUN_HOST.py \
  --mode full-jar --expectation candidate \
  --source-manifest "$HEPTA_RELEASE_DIR/PUBLIC-SOURCE-MANIFEST.json" \
  --build-result "$HEPTA_BUILD_DIR/RESULT.json" \
  --jar "$HEPTA_BUILD_DIR/compiled-app.jar" \
  --java "$HEPTA_JDK_DIR/bin/java" \
  --javac "$HEPTA_JDK_DIR/bin/javac" \
  --json-jar "$HEPTA_JSON_JAR" \
  --out "$HEPTA_NEW_TEST_OUTPUT"
```

运行器写出 `INPUTS.json`、`CASES.json`、`RESULT.json` 以及编译、执行的原始标准输出和错误流。自行运行会生成新回执；本目录附带的公开结果摘要只是已有实际 992 回执的脱敏投影。

运行器还保留历史 source/overlay 模式供审查，但本公开入口只使用 `full-jar`；不提供历史设备材料，也不把旧 overlay 通过冒充完整构建资格。
