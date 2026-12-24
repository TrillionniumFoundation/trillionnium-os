# 独立重建 585

公开投影包含 751 份源文件和全部 550 份生产 Java；完整生产源 1,892 份，生成 2,472 类。直接源码父与实际安装前驱都是已安装的 584。相对 Git 577ce0dc5fa02963836abe71dc48cccc8ac1aee5，只改 Manifest 和 4 份 Java，其他 746 份公开源码相同。

584 的 benchmark 和私有资源在正式 APK 中完整保留；公开投影沿既有边界把 corpus 替换为固定的 1,060 字节合成样例。全部 Java 与正式 585 字节相同，私有 corpus 和评分答案不进入 Git。

## 输入与命令

按 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 提供 5 个工具、8 个编译依赖和 94 个运行时成员。参照 [CONFIG.example.json](CONFIG.example.json) 填写真实绝对路径；长度、SHA-256 与相对成员名必须完全一致，构建器不下载或替换输入。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在，完整 JDK 及其运行库必须保留。构建只读取公开源码、明确工具/编译依赖和独立 runtime，不读取旧 carrier APK、旧源树或裸 classes/dex。73 个 native 成员直接按固定字节打包。

## 实际公开构建

8 个构建步骤全部成功；完整 JAR、2,472 类、对应 DEX/资源/运行时/73 native 逐字相同，完整公开 APK 明确不同。 原始诊断的字节数按 [PUBLIC-BUILD-RESULT585.json](PUBLIC-BUILD-RESULT585.json) 保留，不把 javac 告警写成全层零 stderr。

| 项目 | 实际结果 |
| --- | --- |
| 完整 JAR | 7,325,436 B |
| JAR SHA-256 | 60bc6765467aa05db95dc5edf5e173e23c3cb9df515f6050afe7ccf03ad96c08 |
| 公开未签 APK | 80,117,617 B |
| 公开 APK SHA-256 | 9fab7e02fc1c01b975d2459135ea4c368f07871350ffcc93b59a87b1f430394a |
| 全 2,472 类 / 主及依赖 DEX / 对应资源 / 73 native | 与正式 585 对应成员逐字相同 |
| 本次公开重建的模型 / Phone / 签名 / 安装 | 0 / 0 / 0 / 0 |

实际 584→585 native 是 **73 保留、0 新增、0 替换、0 删除**。旧构建器的 58/2/11 和后续两助手属于历史来源分类；它们不是本轮新增。两份 Mini47 助手被动打包不授予手机删除资格。

公开 APK 的独立 build identity、合成 corpus 及私有资产排除与正式 APK 不同，因此 owner_apk_reproduced=false；完整 JAR 相同不表示 APK 整体 SHA 相同。模型权重、运行时二进制、签名凭据和手机原件不分发。

## 签名、安装与业务分域

正式 585 唯一签名原件 4,905 B / 2a38afc655e15e45393a3be73fea49603c2a09b7fd6007320551938eddb42ff1；签包 80,359,588 B / 8d093c322a248c41fcb40dac196b1c4c1a1bd5d7c3422437d2ff28059907bd64。原证书和 payload 保留。

正式正常安装已完成，原件 45,255,057 B / 0a1e6c80bb44f99bfc503ac9725e5adda53533b332ef35216408dce1f51e8eca；模型就绪与运行时保全通过。公开构建自身仍 signed=false、installed=false；正式安装摘要在 [PHONE-INSTALLATION585.json](PHONE-INSTALLATION585.json)，业务在 [PHONE-RESULTS.md](PHONE-RESULTS.md) 分版本记录。

## 资格、历史与保留依赖

[HOST-QUALIFICATION585.json](HOST-QUALIFICATION585.json) 区分最终 JAR 实际执行组与按完整类族字节继承的组；未把继承测试当新执行，也没有覆盖原失败。新首页重采的 HOST 构造载体不等同原手机失败帧或实际收敛。商品诊断的显示改善不等同详情业务通过或网络根因定位。

既有 PUBLIC-BUILD-RESULT、HOST-QUALIFICATION 与安装历史保留。独立公开构建所需输入与 HOST C/U 运行时读集不同；清理仍须保留最终 JAR/APK、源码、模板、verifier、SDK/helper 和完整 JDK。当前 585 清理只在准备精确候选，没有由公开构建执行删除。
