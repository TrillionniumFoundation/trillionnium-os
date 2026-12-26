# Android 16 TAKE_AUDIO_FOCUS 源码核查

本次固定 AOSP frameworks/base 提交 `99b01a65cc4c104933788b3143285ab6bae65827`（读取时的 android16-release）。六份完整官方源码及 SHA-256/Git blob 见 AUDIO-FOCUS-ANDROID16-SOURCE-MANIFEST.json。没有 Phone 操作、设置修改或音频测试；未证明 Motorola 系统与该提交相同。

## 结论

仅把目标完整 UID 的 TAKE_AUDIO_FOCUS 设置为非允许模式，不能证明通用焦点隔离，也不会因此自动撤销已持有或排队的焦点。

| 条件 | 官方源中的新请求行为 |
| --- | --- |
| 普通调用、targetSdk ≥ 35、noteOp 非 ALLOWED | HardeningEnforcer 拒绝 |
| 普通调用、targetSdk < 35、默认全局 hardening=false | SDK 兼容豁免；显式 IGNORED/其他非允许结果也落此分支 |
| AudioService 特权/系统豁免 | 跳过 hardening 门 |
| 全局 hardening=true | 移除 SDK 豁免，并执行 CONTROL_AUDIO 门；这是全局调试开关，本方案未修改 |

## 实际调用链与身份

AudioManager.requestAudioFocus 从调用方 Context 的 ApplicationInfo 取得 targetSdkVersion，并传递操作包名和 attributionTag。AudioService 对 MODIFY_AUDIO_SETTINGS_PRIVILEGED、MODIFY_AUDIO_ROUTING 或原始 UID < AID_APP_START 的调用者设 bypass；其余先进入 HardeningEnforcer.blockFocusMethod，拒绝时返回 AUDIOFOCUS_REQUEST_FAILED，不进入 MediaFocusControl。

AudioService 的 mShouldEnableAllHardening 默认 false，特权 setter 才可修改。HardeningEnforcer 把 noteOpNoThrow 非 MODE_ALLOWED 视为不允许，但又应用上述 SDK/全局门。依据是应用目标 SDK，而不是手机系统 SDK。此处未核实际各目标包的 SDK、权限或共享 UID。

AppOpsManager 默认 TAKE_AUDIO_FOCUS=MODE_FOREGROUND。AppOpsUidStateTrackerImpl 只对该模式进行 UID 状态/能力求值；其他显式模式直接返回。因此“在虚拟屏运行”不能替代 AppOps 实际结果。目标身份必须包含 user 的完整 UID；不能拿 user0 身份推定 user10。排除 shared UID、保存和精确恢复原模式仍需独立成立。

## 既有或排队焦点

完整 MediaFocusControl 没有 TAKE_AUDIO_FOCUS 二次 noteOp，也没有 AppOps 模式监听；mAppOps 只声明及构造赋值。AudioService/HardeningEnforcer 同样未接入该模式变化监听。该 AppOp 改动本身没有删除已有 focus owner 或派发 AUDIOFOCUS_LOSS 的接线。

notifyTopOfAudioFocusStack 可让原栈内请求恢复 gain，不重新调用 HardeningEnforcer。先前已接纳的延迟请求也不能据模式修改认定被撤销。应用重新进入普通 requestAudioFocus 才重新检查。

正常 abandon、Binder death、应用 suspension、特权/注册策略的 focus-loss 是另外的移除流程，不能等同于修改 AppOps。本次未调用这些接口。

## 项目边界

这是新请求准入限制的源码依据；不证明播放停止、静音、音频路由隔离或主屏音频完全不受影响。PLAY_AUDIO 应单独审阅。没有修改640生产源码或写Phone执行器。实际目标/系统的焦点状态及新请求结果仍未测试。

## 官方固定来源

以下文件均位于同一固定提交，完整 URL 和内容 pins 在 AUDIO-FOCUS-ANDROID16-SOURCE-MANIFEST.json：

- [AudioService](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/audio/AudioService.java)：requestAudioFocus、mShouldEnableAllHardening、setEnableHardening。
- [HardeningEnforcer](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/audio/HardeningEnforcer.java)：blockFocusMethod、noteOp。
- [MediaFocusControl](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/audio/MediaFocusControl.java)：requestAudioFocus、notifyTopOfAudioFocusStack、独立移除入口。
- [AppOpsManager](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/core/java/android/app/AppOpsManager.java)：默认模式。
- [AppOpsUidStateTrackerImpl](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/appop/AppOpsUidStateTrackerImpl.java)：evalMode。
- [AudioManager](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/media/java/android/media/AudioManager.java)：SDK和操作身份传递。
