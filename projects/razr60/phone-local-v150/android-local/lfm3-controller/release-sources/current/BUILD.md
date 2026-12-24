# 独立构建 Hepta 587 公开源码

本配方读取当前 774 件公开源码、显式配置和 runtime-root，编译全部 551 件生产 Java，并检查完整 2,474 类清单、JAR、应用 DEX、资源和 runtime 载荷。原八步构建器及源码验证器与已公开 581 版本逐字相同；本次已产生独立 587 结果，没有继承 586 的构建 PASS。

## 输入与命令

先取得合法且与 EXTERNAL-INPUTS.json 完整匹配的离线输入：完整 JDK 17.0.21+9、R8/D8、aapt2、zipalign、八个有序编译库、HOST zipalign 所需 libc++，以及 94 个既有 runtime 文件。73 个 native 成员中，72 个与 586 相同，文本 worker 已重新编译。其 libhepta_local_runner.so 为 119,120 B，SHA256 3a008b81d2a51904581ff4d24f7974a0aac140d7a6b0baa2134e80cdf63fbef2；不要给新版源码填入旧 worker。第 95 个 runtime 成员是本仓已授权的 synthetic 文本语料，由 source/assets/local-tool-benchmark/corpus.json 提供；将其按相同 APK 相对路径放入 runtime-root。它不是新增的二进制或外部下载。

将 CONFIG.example.json 复制到源码树外，填写每项绝对路径。输出目录必须不存在，且不能在源码目录内。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public587-build

原八步为 javac、D8、aapt compile、aapt link、zipalign、alignment check、badging 和 permissions。构建器在前后核对全部源码与输入哈希，不下载、不签名、不安装、不访问手机，也不执行 APK 内的被动维护库。8 个编译库的顺序及其 SHA 固定；相同工具主版本不能替代匹配的完整输入。

## 公开与私有产物的边界

生产 Java 编译内容完全相同；预期类清单、应用 DEX 和资源来自本次完整 587 owner 构建。公共 runtime 的 94 个既有成员与 owner 相同，第 95 个 benchmark asset 使用独立公开内容。以下差异必须逐项存在：

- 私有 benchmark corpus 替换为 1,060 字节的授权 synthetic corpus，SHA256 为 d8c8744434091a3f536fc88042bb05fecc4c3a7a1c9f618dfd3119890728f6e8。
- 三件历史私有 LiteRT qualification assets 不进入公开包。
- build identity 对应本公开源码投影，包含公共 producer 和 synthetic corpus 的实际哈希。

因此公开 APK 的整包哈希不等于私有 unsigned APK 或签名 APK。PUBLIC-BUILD-COMPARISON.json 记录逐成员差异及所有共用载荷；PUBLIC-BUILD-RESULT.json 保留小型构建事实，原始大日志留在 HOST。

public source 中的 native producer 是已审的配置参数化版本，十个原函数和编译命令不变。App 配方只打包外部锁定的 native 字节；没有声称从 NDK 重建全部 native SDK。[可选 native producer](build/MINI47-PRODUCER.md)

## HOST 测试与真机

tests/ 提供本轮相关的原有 HOST 测试源码和调用说明。可公开的 authored 平台对象与私有现场 fixture 分开；现场活动 dump、设备身份、截图、AX 和 gold 不发布。测试类独立编译，生产类必须来自完整 587 JAR；本轮公开构建不重跑已完成的业务 HOST 测试。

构建成功不等于签名、安装、业务、清理或并发体验通过。当前状态与历史记录分别见 STATUS.json 和 VALIDATION.md。

## 本次实际构建出口

本版原八步已实际独立运行一次且全部 exit 0。完整 JAR 为 7,338,728 字节，SHA256 b0e374fdbe4adebc70499b341252675d2bd6cefe78a9194862a316353676558d，与 owner 整文件相同。2,474 类、应用 DEX、三项资源与 94 项共用 runtime 全部逐字相等。public unsigned 为 80,129,390 字节，SHA256 1462e8cdca581d308bd150182dcdae39824ee0fa6b3e85e420e3810877395372。

私有包 103 项、公开包 100 项；98 项共用成员相等，三件私有 qualification asset 被排除，两个变化成员恰为 build identity 与授权 synthetic corpus。javac 保留 349 字节的原 deprecated/unchecked 提示，全部命令退出码为 0。没有重跑业务 HOST 测试或调用 Phone；此结果不是安装或 32 请求基准成功。

## 本版 native 输入补齐

source/native/local-text-runtime-pins.json 指定的 40 件源码现已全部公开，并与 owner 逐字相同；本次补齐前次公开胶囊遗漏的 21 件输入。该文件的 owner native receipt 相对路径是原来源标签；私有原始构建日志不作为公开文件分发。当前八步仍打包已锁定的 native 二进制，不声称本公开步骤重编全部 NDK/vendor SDK。

587 owner 的原证书一次签名已实际通过；安装与本版业务/停止验收仍待实际回执。该签名没有应用到 public unsigned。tests/direct-force/ 提供本次已使用的原 authored Java/native 测试源和显式调用说明；本次公开收尾没有再运行它们。
