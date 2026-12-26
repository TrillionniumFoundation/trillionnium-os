# 构建632源码

本目录对应实际完成的632构建：857个公开文本文件、568份生产Java、2538个类，原八命令通过。[原构建结果](PUBLIC-BUILD-RESULT632.json) · [输出清单](EXPECTED-BUILD-OUTPUTS632.json) · [源码映射](SOURCE-PROJECTION632.json)

按[EXTERNAL-INPUTS.json](EXTERNAL-INPUTS.json)提供精确离线工具、八个真实编译依赖与runtime，在全新目录使用原入口：

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/fresh-public632-output
```

两个build脚本保持原字节。PUBLIC-SOURCE-MANIFEST、EXPECTED-APPLICATION-CLASSES、EXPECTED-PUBLIC-BUILD-IDENTITY与EXTERNAL-INPUTS须共同绑定实际632，源码、依赖、JAR、DEX、资源与native比对门保持开启。

| 产物 | 字节数 | SHA-256 |
| --- | ---: | --- |
| 完整JAR | 7,571,116 | `c7c899d3d2e4c5dae60134f4571fc2cb34ab839622e1e4baab58aec2e50f998c` |
| 应用DEX | 8,127,064 | `7c1bf89ca0ce1e942c871bc1fb639840462f28dc8d75b9e0f5f903cb2f1ddff4` |
| 未签APK | 80,268,459 | `1599f71dadd82d3f3b30f36dbde0a58397cab71fbe8530433ac541447f293c69` |
| 实际签名并安装APK | 80,285,636 | `b03dd56588e2f305bb7ea86225677c4829384bd8e3d67e9830de94367dfe88d4` |

构建保留diagnostic/debuggable属性，资源工具使用原 `--debug-mode`。build receipt的未签／未装字段描述构建阶段；后来的原七步骤签名和正常安装是独立事件。[状态](STATUS.json)

实际632采用101成员公开形态。相对629／630私有104成员包，97个共同成员相同，Manifest、应用DEX、build identity、benchmark corpus四个共同成员变化，三个 `assets/litert021-qualification/` fixture被排除。74个native全部逐字保留，无新增、替换或重编。公开合成corpus不能继承旧私有内容资格。[资产边界](PUBLIC-SOURCE-BOUNDARY.json)

相对完整631-r2，仅Manifest和三个Java变化，其余565份Java相同；类清单2535相同、3修改、无新增／删除。历史631-r2私有恢复包不是本次签名输入。[631-r2构建历史](https://github.com/TrillionniumFoundation/trillionnium-os/blob/8fff8a61ddba99e92ae127fb41131a931f4d1a48/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/BUILD.md)

现有实际构建已完成。这次仓库同步只做元数据静态核对，未另跑公开入口并声称一次新的重建。HOST资格不执行模型或Android输入，也不代替正常签装与真实业务验收。[本版资格](PUBLIC-QUALIFICATION632.json)
