# 构建 993 源码

993直接承接991完整源码，只改AndroidManifest.xml和三个Java文件：GeneralAppObservation、GeneralAppAxTargetContinuity、GeneralAppReadTaskResult。完整清单为860份源码、571份Java；实际构建产生2561个类，相对991为2526个类逐字相同、34个类变化、1个类新增，无类删除。

[实际构建与签名摘要](PUBLIC-BUILD-RESULT993.json) · [完整输出哈希](EXPECTED-BUILD-OUTPUTS993.json) · [实际HOST资格](PUBLIC-QUALIFICATION993.json) · [源码差分](SOURCE-DELTA993.json) · [原生库继承](NATIVE-RUNTIME-CLOSURE993.json)

## 本次修复与边界

携程动作校验在同一次完整图比较中复用已计算的索引，减少重复工作；原2500毫秒动作时效、owner与window身份、完整图、currentness及权限条件保持。京东搜索提示明确零输入初始状态的下一步，并只提示当前已允许的关闭登录页动作；没有新增认证、输入或成交权限。HOST回归保留2499毫秒允许、2500与实际失败2508毫秒拒绝，不能把HOST计算量变化当作Android现场耗时已经通过。

实际八步构建和七步签名均成功。完整JAR的8个资格角色记录1219次用例调用、3036项检查；这些调用含重叠旧用例及31项此前已执行的原生HOST合同检查，不是1219种独立业务。新增针对性套件为31案、130检查。公开包不包含真实AX、截图、用户指令或私有测试夹具。

## 按公开入口构建

提供EXTERNAL-INPUTS.json固定的五个工具、八个编译依赖和99个运行时文件，然后在全新输出目录执行：

    python3 -I -B build/verify_public_source.py --root .
    python3 -I -B build/build_public.py --config /absolute/build-config.json --runtime-root /absolute/offline-runtime --out /absolute/fresh-public993-output

公开入口绑定实际993的完整类清单、JAR、DEX、资源与构建身份；其八条工具命令与991入口相同。本次只做源码与元数据投影，没有重新执行公开入口。构建工具的历史来源629与直接源码父991分开记录。

991的77个原生文件全部逐字继承，新增、替换、删除均为零；73件位于lib，4件为LiteRT资产。普通生产worker和既有GDN诊断worker保持原字节。OPLOWER0仍只是已继承的独立诊断选项，不等于全F32，也不放宽六个数值门。模型权重、APK、私有采集和凭据不随Git源码发布。

991的历史构建、资格和诊断材料保留原文件名。本页只证明993的HOST构建、资格及签名；993实际安装、京东/携程业务复测、49应用首页检查和新的数值比较必须分别引用其真实设备结果。
