# 构建 991 源码

本版本完整采用 990 源码，再加入独立 GDN1/OPLOWER0 诊断、京东查询提示和 stale-action 元数据。860 份文本源码、571 份 Java、2560 个类；完整八步构建与原七步签名均已实际成功。

[实际构建／签名摘要](PUBLIC-BUILD-RESULT991.json) · [完整输出哈希](EXPECTED-BUILD-OUTPUTS991.json) · [实际 HOST 资格](PUBLIC-QUALIFICATION991.json)。这些是 HOST 证据，不能代替手机安装、业务结果或 CPU/HTP 数值比较。

提供 EXTERNAL-INPUTS.json 指定的五个编译工具、八个依赖和99个 runtime 文件后，在新目录执行：

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/fresh-public991-output
```

公开入口按完整源码、JAR、DEX、资源与 build identity 检查真实991输出。仅更新77个 native 的闭包：990原76件逐字保留，新增1件固定诊断 worker；普通runner和原GDN1/GDN2 worker完全不变。公开入口本身未再次执行，不能把这一元数据投影写成新一轮构建。原八条构建命令保持。

相对本分支原640公开源码，共33个路径变化，包含990的全部新增能力；相对直接源码父990只改Manifest和5个Java源。完整清单由PUBLIC-SOURCE-MANIFEST.json定义。历史629工具来源与直接990源码父分开。

新增OPLOWER0只用于独立诊断worker、在首次backend初始化前严格设置并回读；它不等于全部F32或禁用全部HMX，也不放宽六个数值门。旧9个诊断枚举次序、普通模型默认配置、权限和后台资源守卫保持。新的诊断仍需要独立新CPU参考与HTP配对实测。
