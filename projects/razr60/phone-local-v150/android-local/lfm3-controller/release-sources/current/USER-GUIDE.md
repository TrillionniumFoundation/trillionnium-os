# Hepta 593 user guide

The installed release is **0.593.0-local-bg-litert**, with Qwen retained as the default local model. One Qwen Notes task has passed on 593, including exact saved-content verification and model/background cleanup. The four successful cases across two apps from 592 remain historical results. Shopping and other 593 tasks need their own phone evidence. See [phone results](PHONE-RESULTS.md).

## Start a task

1. Open **Hepta 本地助手** and check “后台运行准备”. Follow “查看下一步” to prepare background execution permission and accessibility. Keep the work profile enabled.
2. Press “选择本地模型”, select **“Qwen3.5 4B · Hexagon NPU（实验）”**, verify its files, and press “保存”. This configuration uses an 8192-token context and four threads.
3. Enable **“通用任务 · 本机模型操作所选工作资料应用”**.
4. Use “选择本次通用任务应用” / “本次应用…（更改）” to select a work-profile app. “按指令选择” lets the local model choose from the available app catalogue.
5. Enter one concrete goal, check the task limit, and press **“开始任务”** once.
6. Review the task card and wait for cleanup before starting another task. “查看原始任务详情” provides the recorded result.

Inference, the tool loop and the background broker run on the phone without an external model. The development host supplies installation, controlled testing and evidence export; the ordinary phone UI does not require host commands. A model's completion message is recorded separately from independently verified task results. Physical USB disconnection still needs its own test. [Phone entry point](source/src/org/trillionnium/hepta/local/MainActivity.java) · [Local task loop](source/src/org/trillionnium/hepta/local/GeneralAppSession.java)

## Notes and Calculator

For NotallyX, use a new title and give the complete body. Ask it to save, return to the list, reopen the note, and check both fields. Each field currently supports up to 94 UTF-16 code units.

Example:

> 新建一条标题为“本周采购清单一”的笔记，正文为“牛奶和面包”。保存后返回列表，再重新打开，核对标题和正文。

For Calculator:

> 先清空计算器，再计算731×29，使用手机应用完成运算并读取屏幕上的结果。

The recorded 592 case cleared the calculator, entered the expression, pressed equals, and independently read **21,199**. The UI includes “历史已保存的笔记” → “查看笔记” → “复制标题和正文”. The observed 593 history card currently reports that note results cannot be read, and its View button is disabled. This display problem is being investigated. Saved notes can still be checked inside the work-profile NotallyX app; the successful 593 case was independently reopened there.

## Background apps

The work profile has its own app data and login state. Hepta runs the target in an owned virtual display and checks the target user, UID, task, window and display before input.

Android may reuse an existing task according to launch mode and task affinity; setting a launch display alone does not establish isolation. See the official [task and back-stack documentation](https://developer.android.com/guide/components/activities/tasks-and-back-stack) and [work-profile documentation](https://source.android.com/docs/devices/admin/managed-profiles).

The completed 593 Notes case and all four historical 592 cases recorded zero physical-screen input. Concurrent manual foreground use, sustained frame pacing and power have not had a dedicated measurement. A virtual-display launch does not by itself guarantee a brand-new task.

## Models and current limits

**Qwen is the final retained default model.** MiniCPM5 15B-A2.5B completed a real Notes task and demonstrated that a larger MoE can run on this phone. Its 29 experimental weight files were subsequently retired during consolidation. The model menu's optional entry does not imply those files are still installed. Selection and Save both check file availability; missing files leave the previous selection intact, and Save also verifies the required file hashes. Detailed measurements and current upstream research are in [MOBILE-MODEL-RESEARCH.md](MOBILE-MODEL-RESEARCH.md).

The historical 592 Xiaomi task stopped before search submission when the toolbar layout changed. Release 593 contains the targeted repair. Its actual complete JAR passed 42 Java cases / 127 checks and the paired Python reader passed 24 cases. On the phone, three tool inputs were accepted, but the changed results-page layout was not accepted by the result verifier. The task did not complete its goal, although model and inner/outer cleanup passed. The 592 Ctrip task selected the date and submitted the query, but returning from the login page showed the query form rather than flight results. Account preparation must be completed in the work-profile copy when required.

This test run did not submit an order or payment. A purchase task needs concrete item, quantity, amount and confirmation details.

## Read-only views and stopping

“选择其他工作资料应用” selects the separate initial-page or Contacts target. “查看所选应用后台首页” observes the first visible screen without model inference or target-page input. That screen may be a welcome, privacy, permission or login page. Contacts has a separate “用本机模型只读通讯录” entry.

Use the current task's Stop control. If cleanup remains unresolved, use the matching recovery control:

| Task | Control |
| --- | --- |
| General task | 清理上一次通用任务 |
| Initial-page observation | 清理所选应用后台空间 |
| Contacts | 清理通讯录模型任务 |

If Start is unavailable, check “查看下一步”. The current release requires either the general-task path or a selected background space and app, and does not silently change those choices. The dedicated two-checkbox phone check remains separately recorded.

Target apps may still need internet access even though Hepta's model is local. Physical USB disconnection, lock-screen operation and reboot continuation remain untested in this release. [Coverage](APP-COVERAGE.md) · [Validation](VALIDATION.md) · [中文指南](USER-GUIDE_ZH.md)
