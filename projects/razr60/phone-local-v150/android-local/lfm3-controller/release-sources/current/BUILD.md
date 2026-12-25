# 独立构建 Hepta 609 公开源码

本目录的生产源码对应手机实际609。原生产构建包含558份Java、2501个应用类及74个native成员。完整应用JAR为7,438,024字节，SHA256 `69aa6fa376c0d26c05d86d7ac15bb1f2e88cfd64f53177fd9b27823c8f74b30e`。609签包为80,482,551字节，SHA256 `ed5bb995005df94e21f1e206268437e5e75baddacf8bb825764adc4da0dcb797`，已与手机实际APK独立匹配。

## 固定输入与公开构建

按EXTERNAL-INPUTS.json准备离线输入。CONFIG.example.json填写工具链、编译依赖和runtime路径，输出目录置于源码树外。原公开builder依次执行javac、D8、aapt compile、aapt link、zipalign、alignment check、badging和permissions；不会下载、签名、安装或访问手机。

    python3 -I -B build/verify_public_source.py
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/runtime --out /absolute/new-public609-build

本轮609公开投影已完成一次独立的8步构建：558份Java、2501个应用类及完整JAR、两份DEX、资源与74个native成员均与生产609对应成员相同。公开构建不包含三项私有测试资产，未重新签名或安装，因此不宣称整份公开APK与私有生产APK逐字相同。构建原结果SHA256为 `974e82d215e25c3c7841cfaf219e24614c5ae33584144d009075f3641b120ec4`。

## 生产改动与资格记录

609相对608仅改变Manifest版本字段和NotesOwnerIntent的精确后缀解析。完整1942项SOURCE-MANIFEST与22个相关实际生产文件已比较；609与610的四个差异文件是Manifest、NotesOwnerIntent、MainActivity及ExplicitAgentSession。

原609资格在完整JAR上执行Notes两组35案/118检查和24案/138检查，其余2499类与608相同。608路由、空结果、grounding、模型菜单、Notes、VL、预算等资格按原始版本继承；不把继承记录算为本轮新增测试，不把测试组计数相加为独立App数量。

公开源码使用synthetic测试语料和公开build identity，排除私有资格资产。实际公开构建须逐项与owner生产构建比较；即使JAR、DEX、资源和native相同，公开APK也不等于私人生产APK整包。74个native成员按固定字节打包，并非本轮重新编译所有vendor或NDK组件。

实际通过状态和原件见STATUS.json与公开构建记录。
