# 独立重建 584

本公开投影包含 751 份源文件、全部 550 份生产 Java。完整生产源为 1,892 份，生成 2,468 类。直接源码父与已记录的安装前驱都是 582；其 17 份业务增强源码和 73 个原生成员全部保留。

公开比较基线为 Git 8f6d16e73c5e2064baa48d9b85a904281af4517f，保持最新 582 的文档和手机事实。源代码相对该公开基线为 6 改、8 增、0 删，其余 737 份公开源码相同。新增 corpus 使用公开合成内容，是完整源投影中唯一字节例外；550 份 Java 都与正式 584 相同。

## 输入与命令

按 [EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json) 提供 5 个工具、8 个编译依赖和 94 个运行时成员。参照 [CONFIG.example.json](CONFIG.example.json) 填写真实绝对路径。工具、依赖与 runtime 相对成员名、长度、SHA-256 必须全部吻合，构建器不下载或替换输入。

```sh
python3 -I -B build/verify_public_source.py
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/retained-runtime --out /absolute/new-output
```

输出目录必须不存在。完整 JDK 及其运行库必须保留。构建只读取当前公开源、明确指定的工具和依赖以及独立 runtime 根，不读取旧 carrier APK、旧源树或旧裸 classes/dex。73 原生成员直接沿固定运行时字节打包，本次不重新编译后端。

## 已执行的公开构建

javac、d8、aapt-compile、aapt-link、zipalign、alignment、badging、permissions 八步退出码均为 0。javac 原 344 字节诊断保留；其余执行 stderr 为 0。

| 项目 | 实际结果 |
| --- | --- |
| 完整 JAR | 7,316,977 字节 |
| JAR SHA-256 | 81d06b8a6bb6df926c6c6bc0783382ebd27332917b7f5ea34825435df902e639 |
| 公开未签 APK | 80,113,319 字节 |
| 公开 APK SHA-256 | d42703e82ced9ee160bef5357547cda38f92577a77e377281767af3f1f3051b8 |
| 全 2,468 类 / 主及依赖 DEX / 资源 / 73 原生 | 与正式 584 对应成员逐字相同 |
| 本次公开重建的模型 / Phone / 签名 / 安装 | 0 / 0 / 0 / 0 |

原结果为 4,506 字节 / d19f17ec2ff9e43fa2946e7fd97e51675460bdfdf5686060bd430f6b795e7197，完整保留于 [PUBLIC-BUILD-RESULT584.json](PUBLIC-BUILD-RESULT584.json)。

原报告中 retained58 / replaced2 / added11 是继承构建器对更早 native 来源的分类，不是 582→584 的变更数。当前完整 payload 比较是 **73 保留、0 新增、0 替换、0 删除**；其中两份 Mini47 维护助手继续只是被动打包，未取得手机退休执行资格。

公开 APK 的独立 build identity 和 1,060 字节合成 corpus 与私有正式包不同，并排除原私有 LiteRT 资格资产；owner_apk_reproduced=false。完整 JAR 相同不表示整个 APK 同散列。模型权重、运行时二进制、签名凭据、私有 corpus、评分答案和手机原件都不分发。

## 签名与手机边界

正式 584 已由独立标准流程完成唯一签名：7 个原命令退出码均为 0，payload 不变，原证书保留，无 INTERNET 权限。正式包为 80,375,972 字节 / 7a91674c679a23e31a61896ac37c26276d67836da290037ae03cadb6bc428fbd；签名原件 4,939 字节 / b89704b492f1a5af4d5e47c87d0e43641781be26e02047d6d52984c954e61bfa。

本发布材料尚无 584 正常安装和业务回执，最新已核手机版本为 582。公开构建本身 signed=false、installed=false；正式签名状态在 [STATUS.json](STATUS.json) 独立记录。APK 无 INTERNET 权限不能单独证明 root worker 无网络外联。

## 资格、历史与最小依赖

[HOST-QUALIFICATION584.json](HOST-QUALIFICATION584.json) 保留正式 Q、完整 JAR、原共享回归、新比较合同与 marker9 的准确来源。新实际组与按类字节继承的旧组分开；没有把旧失败改成通过，也没有把继承结果计作本版重新执行。旧 Product 35+1、旧 aggregate 计数失败及 Action38 缺件范围继续保留。

历史 PUBLIC-BUILD-RESULT 和 HOST-QUALIFICATION 文件保留原版本。独立公开重建所需输入与 HOST 控制器运行时递归读集不同；清理旧目录前仍须保护当前 loader 真正读取的 verifier、模板、SDK/helper 和完整 JDK。普通手机任务本身需要 APK、本地模型、运行库与权限，不依赖历史 HOST 实验链。
