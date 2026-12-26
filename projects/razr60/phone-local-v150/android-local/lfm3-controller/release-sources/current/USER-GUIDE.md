# Hepta phone guide · 640

Open **Hepta 本地助手**, choose a complete local model and the target app in the work profile, enter one concrete goal, and tap **开始任务** (Start task).

This guide describes the 640 source. Installation and this project's controller are verified; **complete 640 business acceptance is still pending**. Model choices below draw on two real Notally tasks on 637. Those results retain their original version. [Current status](STATUS.json) · [640 evidence](FINAL-EVIDENCE640.md) · [中文](USER-GUIDE_ZH.md)

## 1. Prepare the phone

If Start is unavailable, tap **查看下一步** (View next step) and address the reason shown now:

- Complete the normal Hepta accessibility and local background-permission setup.
- Enable and unlock the work profile, and confirm the target app is installed there.
- Import all required model files and meet the current memory and idle requirements.
- Wait for an existing task, import, configuration change or cleanup to finish. Another operator must close their own window; do not repeatedly start tasks or clear another owner's resources.

If an original-task recovery entry is offered, follow that entry and wait for actual cleanup. Recovery does not turn the earlier business failure into a success.

## 2. Select and save a model

Tap **选择本地模型** (Choose local model), select an available entry, and tap **保存** (Save). Then read the main page's **current configuration**. A previous installation record or this guide cannot establish the setting currently saved.

| Choice for this checkpoint | Menu entry and configuration | Evidence and limit |
| --- | --- | --- |
| First candidate | **LFM3-1.7B · Hexagon NPU（基线）**; context 8192, four threads | Completed one Notally save, exit, reopen and exact-readback task on 637. This is not an all-app success claim. |
| Alternative | **Gemma 4 E2B · GPU（4K 工具调用候选）**; context 4096, four threads | Completed the corresponding Notally task on 637. Different tokenizers, backends and context sizes prevent a strict ranking from the reported tokens/s alone. |
| Experimental | **Qwen3.5 4B · Hexagon NPU（实验）** | The published four-context CPU/HTP comparison failed its cross-backend numerical and output-format gates. It is not the current default recommendation. Some dedicated features still require its specific configuration. |

If files are missing, use **导入模型文件** (Import model file), or **导入已传入模型** (Import staged model) when a complete file has already been transferred. Wait for normal copying and verification. A visible menu entry does not prove complete files; advanced candidates do not imply business acceptance. [Model records](MODELS.zh.md) · [Two 637 cases](NOTALLY637-MODEL-COMPARISON.md) · [Numerical research](MOBILE-MODEL-RESEARCH.md)

## 3. Choose an app and start once

1. Select the background work-profile app mode on the task page and open its app picker.
2. For an initial task, manually choose the target under **选择工作资料应用的方式** (Choose how to select a work-profile app). Check its name, profile and package. This checkpoint targets user 10; the personal-profile copy is a different instance.
3. Enter one specific goal and choose an offered time limit. Automatic app selection depends on the selected model and entry. Matching an app name at the beginning of the instruction is deterministic selection, not model routing.
4. Tap **开始任务** once. Keep the page visible if the startup identity or permission handoff requests it. Do not repeat Start for a task that has already begun.
5. Watch for task status and specific-operation confirmations, then check the result and cleanup.

For a first note, manually select NotallyX and use a new, unique title. This Chinese instruction is an example, not an executed case:

```text
新建一条笔记，标题为“旅行准备640A”，正文为“明天09:30出发，带身份证和充电器。”。保存后退出编辑页，再从列表按标题重开，逐字核对标题和正文。
```

It requests a note with the exact quoted title and body, followed by saving, leaving the editor, reopening by title, and exact readback. Use a fresh title each time. The dedicated note fields each remain limited to 94 UTF-16 code units. Preserve requested line breaks, leading zeroes, punctuation and decimal formatting.

The verified 637 note path used one local model proposal followed by five implemented Phone tool actions: create, title, body, save/exit and reopen checks. It did not demonstrate free-form composition or independent planning of five arbitrary actions.

## 4. Keep general and dedicated tools distinct

The general path proposes actions from the target app's current page. The phone checks the target, authorization and confirmation conditions before execution. Login, confirmation, page changes or other actual constraints can stop a task. Selecting a model does not grant every dedicated tool.

| Feature | Boundary in 640 source |
| --- | --- |
| Dedicated Notally save/reopen | Separate proposal and readback contract. The LFM3 and Gemma device results cited here are from 637. |
| Structured flight and product queries | LFM3 / NPU / 8192 / 4 integration is present alongside Qwen's exact configuration, with separate origin checks. Calling these tools “Qwen only” is now outdated. Source and HOST qualification do not prove a completed 640 search. |
| Dedicated Moto note path and Contacts model read | Their dedicated Qwen gates remain. Selecting LFM3 or Gemma does not automatically qualify for those routes. |
| Other general app actions | Depend on the app, current model, current page and allowed actions. No all-app business-pass claim is made. |

A search is not a booking, order or payment. This checkpoint has no completed purchase acceptance. Account actions, orders and payment cannot be inferred from permission to search. [Finite coverage matrix](APP-COVERAGE.md)

## 5. Login and specific-operation confirmation

Accounts in work profile user 10 are separate from accounts in the personal profile. Being logged into the personal copy does not establish that the target copy is logged in.

Ctrip provides **打开携程后台手动登录** (Open Ctrip background manual login). Open it while idle, complete the real login or verification yourself, then use **关闭后台窗口** (Close background window) and wait for cleanup before querying. Other apps need their own supported normal login flow; do not substitute the personal-profile account.

When **确认本次具体操作** (Confirm this specific operation) appears, read the proposal before choosing **确认执行一次** (Execute once) or **拒绝并停止** (Reject and stop). The original 90-second deadline remains. Expiry does not mean approval. Verify the actual item, price, address or sending action when relevant. Human confirmation and user-supplied inputs are not counted as model autonomy.

## 6. Check the result and finish cleanly

Task records separate **the model's report, independently verified target results, and resource cleanup**. A model saying “done” is insufficient. A note needs fresh exact title/body readback after reopening; a query needs real current results. Successful cleanup does not establish successful business.

To cancel, tap **停止** (Stop), then wait for the actual terminal state or original recovery instructions before another task.

Ordinary use does not require the user to run HOST test-controller commands. Source review establishes the normal Main-to-Phone session/model/target-background-space path. The physical-main display 0/1 review retains its 637 version; it is not reported as a new 640 end-to-end phone test. [Versioned ordinary-entry proof](ORDINARY-MAIN637-LOCAL-START.md)

A background window also does not establish audio isolation. Arbitrary concurrent main-screen use, independent audio, new tasks after USB disconnection, locked-screen continuation and full post-reboot operation remain unverified here. App menu membership, the 47-item HOME plan and completed business acceptance are separate scopes.

## Evidence and retained history

- [640 installation and controller](ACTUAL640-INSTALLATION-CONTROLLER-FACTS.json)
- [Original 637 Notally comparison](NOTALLY637-MODEL-COMPARISON.md)
- [Versioned Phone results](PHONE-RESULTS.md) · [Business coverage](APP-COVERAGE.md)
- [Previous English/Chinese guides and historical notes at their fixed commit](https://github.com/TrillionniumFoundation/trillionnium-os/tree/d1d9e6c9a4fba3191a4e94ce349dd7ec03ec15da/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current)

Original failures, recovery records, installations and model evidence are retained. This guide separates daily use from those reports.
