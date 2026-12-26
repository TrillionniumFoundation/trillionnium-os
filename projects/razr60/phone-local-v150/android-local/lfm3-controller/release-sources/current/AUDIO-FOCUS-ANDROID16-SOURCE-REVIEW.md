# Android 16 音频焦点与原生播放限制源码核查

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

## 原生 PLAY_AUDIO 路径补查

此补查另固定到 **AOSP frameworks/av 的 android-16.0.0_r1 标签**，不把它与上述 frameworks/base 提交混为同一次系统构建。两份原始 HOST 读取记录都完整结束、退出码为 0；它们记录了三份官方文件的完整大小、SHA-256 和下面的函数片段。来源与读取记录的内容 pin 已补入 [同一来源清单](AUDIO-FOCUS-ANDROID16-SOURCE-MANIFEST.json)。

[Tracks.cpp](https://android.googlesource.com/platform/frameworks/av/+/refs/tags/android-16.0.0_r1/services/audioflinger/Tracks.cpp) 的 OpPlayAudioMonitor 确实检查并监听 OP_PLAY_AUDIO。建立适用的 track monitor 时会先按播放 usage、完整 UID 和包名查询模式；有包名时注册模式监听。收到对应模式变更后会再次查询，并更新该 track 的原子允许状态；offload 线程还会被唤醒，以免模式更新等待数秒。这条接线因此也可影响已存在、且装有该 monitor 的 track，不限于下一次创建播放器。

[PlaybackTracks.h](https://android.googlesource.com/platform/frameworks/av/+/refs/tags/android-16.0.0_r1/services/audioflinger/PlaybackTracks.h) 把 monitor 的不允许结果纳入 isPlaybackRestrictedOp，再与独立的播放控制限制合成 isPlaybackRestricted。[Threads.cpp](https://android.googlesource.com/platform/frameworks/av/+/refs/tags/android-16.0.0_r1/services/audioflinger/Threads.cpp) 的已审 fast、普通混音和 direct 路径据此将音量或左右声道增益置零。**因此，不能因为 Java PlayerBase 中没有旧检查，就推断 Android 16 没有 PLAY_AUDIO 的播放静音执行路径。**

createIfNeeded 同时明确保留三个不创建此 monitor 的分支：

- isServiceUid 判定的服务 UID；
- 经音频策略过滤为 ENFORCED_AUDIBLE 的流；
- 带 BYPASS_INTERRUPTION_POLICY 标志的音频属性。

该 monitor 使用播放归属 UID、包名和 usage，未按虚拟屏 ID 分流。它能提供的是适用 track 的播放限制，不能由此推导独立音频设备、虚拟屏音频路由或“只静音这个窗口”。共享 UID、目标 user 的完整 UID、原模式记录与恢复仍是另外的前提。

## 项目边界

焦点准入与原生播放静音是两条不同的调用链。PLAY_AUDIO 的原生监听存在，并不补上 TAKE_AUDIO_FOCUS 对旧 target SDK、特权调用者及已有/排队焦点的上述限制；修改播放模式也不是撤销焦点的证明。此次没有改变 AppOps、全局音量、生产源码或 Phone 执行器。

这些是固定 AOSP 来源的源码结论。未核 Motorola 固件与这两组来源完全一致，未在设备上验证既有播放、新播放、焦点恢复或主屏并发体验；因此不能据此将 18 个媒体目标整体视为已隔离或已验收。

## 官方固定来源

以下文件均位于同一固定提交，完整 URL 和内容 pins 在 AUDIO-FOCUS-ANDROID16-SOURCE-MANIFEST.json：

- [AudioService](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/audio/AudioService.java)：requestAudioFocus、mShouldEnableAllHardening、setEnableHardening。
- [HardeningEnforcer](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/audio/HardeningEnforcer.java)：blockFocusMethod、noteOp。
- [MediaFocusControl](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/audio/MediaFocusControl.java)：requestAudioFocus、notifyTopOfAudioFocusStack、独立移除入口。
- [AppOpsManager](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/core/java/android/app/AppOpsManager.java)：默认模式。
- [AppOpsUidStateTrackerImpl](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/services/core/java/com/android/server/appop/AppOpsUidStateTrackerImpl.java)：evalMode。
- [AudioManager](https://android.googlesource.com/platform/frameworks/base/+/99b01a65cc4c104933788b3143285ab6bae65827/media/java/android/media/AudioManager.java)：SDK和操作身份传递。
