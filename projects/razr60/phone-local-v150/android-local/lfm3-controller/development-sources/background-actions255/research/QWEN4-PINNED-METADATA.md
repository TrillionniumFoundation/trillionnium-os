# Qwen4 手机候选的固定版本核验

日期：2026-12-16。目标是原版 Snapdragon 8 Elite / Hexagon v79 的 Razr。本轮完成公开模型元数据核验；权重下载、手机装载和业务测试均为零。

## 取得和核验的原件

两套模型均已取得完整 SHA256SUMS 和仓库文件元数据，再按明确的 40 位提交读取 SHA256SUMS、README 与专家 manifest。每套 45 个成员的 SHA256 与大小全部一致；每个专家 manifest 含 40 层、256 个专家、top-8 路由、120 个张量条目。40 个专家分片的清单哈希一致，逐专家 CRC32 表各有 10,240 项。尚未读取权重，因此没有声称实际计算过权重 CRC32。

原件在 fixed-metadata-originals.zip；validate_metadata.py 可重跑静态结构检查，结果为 METADATA-QUALIFICATION.json。

## 精确存储规模

| 候选 | 仓库提交 | 全部 45 成员 | 文本模型及专家 | 文本加草稿 |
| --- | --- | ---: | ---: | ---: |
| Q2_K / Fast-LES-Q4_0 | 9b0b2b7bbbf235a386c8721e66337ac8a6cda05b | 25,015,114,132 B | 23,787,530,178 B | 24,115,828,898 B |
| Q3_K Compact v2 | b0f7ffef3b2d3cd0f4a31302743143461c519a7b | 28,446,475,490 B | 27,249,756,352 B | 27,547,187,520 B |

文本集合含主 GGUF、40 个专家分片和专家 manifest；不含 README、草稿或 899,283,168 B 的视觉投影器。上述是存储字节，不是 RAM 需求。

两套权重均比固定运行时 0.5.4 的模型目录记录更新，Q3_K Compact v2 的专家 manifest 哈希也已变化。接入时必须固定这里的完整文件集合，不能把新旧同名文件混为一套。

## 格式、资源与选择

Q2_K 使用 hexagon-tiled-v1，Q3_K Compact v2 使用 hexagon-tiled-q3k-compact-v1。固定运行时 eb2589f3790ea8fb1bfa04856ef461f945fb7620 的专家解析源码明确支持两种格式；紧凑 Q3_K 还需要完整专家校验索引和兼容 DSP。存在源码支持不等于手机运行已通过。

Q2_K / Q3_K 每个跨 40 层的专家槽分别为 41,287,680 / 54,067,200 B。激活 8 个专家、完全不命中缓存时，每 token 路由专家 payload 分别为 330,301,440 / 432,537,600 B。这是由文件大小推算的流量规模，不是测得带宽。大规模 PLE 文件映射仍会产生实际热页、缺页和 UFS 读取。

本轮只读手机采样得到 MemTotal 14.821 GiB、MemAvailable 5.453 GiB，thermal status 0。对 /data 的 df 查询报告可用约 151.24 GiB，但其显示的挂载标签异常；原采集器 exit 1 已保留，未重复采样，后续装载前需用实际路径的 statfs 核对。该瞬时读数不能替代以后每次装载的内存准入检查。

当前优先完成 LFM3 本地工具调用闭环。Q3_K Compact v2 是大模型的优先质量候选，Q2_K 是较低存储和缓存压力的对照。两者都需要在本机验证实际工具成功率、延迟、内存和前台共存表现，才能确定最终保留方案。

## 原始来源

- [Q2_K 固定清单](https://modelscope.cn/models/fengerhu1/Qwen4-35B-A3B-gguf-hexagon-q2k/resolve/9b0b2b7bbbf235a386c8721e66337ac8a6cda05b/SHA256SUMS)
- [Q3_K Compact v2 固定清单](https://modelscope.cn/models/fengerhu1/Qwen4-35B-A3B-gguf-hexagon-q3k-compact/resolve/b0f7ffef3b2d3cd0f4a31302743143461c519a7b/SHA256SUMS)
- [运行时专家解析](https://github.com/IPADS-SAI/Mobiinfer-Android/blob/eb2589f3790ea8fb1bfa04856ef461f945fb7620/src/llama-moe-experts.cpp)
- [Qwen 官方 tokenizer 协议](https://huggingface.co/Qwen/Qwen4-35B-A3B/raw/main/README-tokenizer.md)

