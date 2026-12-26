# 632 完整生产 JAR：业务合同与展示回归

这三份 Java 测试和 `RUN_FULL_JAR.py` 与实际 632-r2 执行时字节相同。公开副本只调整说明与清单中的私有来源路径；生产源码未覆盖、未摘录、未用 stub 替代。原实际结果为 41 例：商品结果阶段 12 例、配置恢复提示 20 例、Moto v3 字面正文 9 例。这些合同测试没有调用 Android UI、模型或手机。

```sh
python3 -I -B tests/business-contracts632/RUN_FULL_JAR.py --candidate-root . --config /absolute/path/build-config.json --build-result /absolute/path/fresh-build632/RESULT.json --out /absolute/path/fresh-business632
```

使用当前源码根目录和完整新构建结果；测试会核对 `BUILD-INPUTS.json` 对该路径的实际绑定，并从同一 JAR 核验生产类 CodeSource。结果与 stdout/stderr 只写入新输出目录，不写回源码。

参见根目录 `FULL-JAR-QUALIFICATION632.json`。该文件保留原实际结果和 CASES 的精确摘要及哈希，不发布主机路径或原设备记录。20 例展示测试不代表 Android MainActivity 生命周期或实机点击验收。
