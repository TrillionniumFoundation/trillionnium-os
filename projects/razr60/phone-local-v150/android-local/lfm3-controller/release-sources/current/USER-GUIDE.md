# Hepta 589 user guide

The installed release is **589**. Three complete cases have been verified across two apps: Qwen Notes, Qwen Calculator and Mini5 Notes. The Xiaomi shopping case stopped on the app's own data-error page and completed cleanup. Opening an app or reading its first screen does not establish that all of its features work.

[中文说明](USER-GUIDE_ZH.md) · [Current phone results](PHONE-RESULTS.md) · [App coverage](APP-COVERAGE.md)

## Prepare the phone

Open the native **Hepta 本地助手** launcher for `org.trillionnium.hepta.local`. Old prototype apps are not this entry point. Follow the current “后台运行准备” / “查看下一步” controls to verify background execution permission and enable accessibility.

The target app must be available in the unlocked work profile. Its account and data are separate from the personal-profile copy. The app picker does not copy accounts, create arbitrary profiles or bypass first-run setup.

The default model is **Qwen3.5-4B Q4_0 on NPU**. Press “选择本地模型”, choose “Qwen3.5 4B · Hexagon NPU（实验）”, confirm that its files are available, and press “保存”. Check “当前模型” and the file status on the main card. The 8192-token context and four threads are fixed for this configuration; they are not two additional fields to fill in.

To use Mini5, select “MiniCPM5 15B-A2.5B · Hexagon NPU（独立候选）” through the same controls, save it and check the main card. This also uses fixed 8192 / 4 settings and is a different model from MiniCPM-V4.7. Mini5 has an independently completed Notes case on 589, which does not qualify every routing or application path. Model weights are not distributed in this repository; missing files must be supplied through the supported legitimate import path.

## Start one concrete task

First check “通用任务 · 本机模型操作所选工作资料应用”. The app can restore a previously saved unchecked state, so verify the checkbox before starting. Then press “本次应用…（更改）” and use “选择本次通用任务应用” to select the work-profile app. A fixed app name means the task remains manually targeted. Qwen's directory-based app selection and Mini5's unique leading-name matching are different paths.

These are ordinary controls on the phone. Users do not need HOST create, display or release commands. An unchecked general-task option selects a different existing task path; the steps here describe the checked path.

Write the intended result and any limits, then press “开始任务” once. Review any requested confirmation against the current page. Wait for the task result and cleanup before starting another task. Do not replay an old input or keep pressing Start when the original task remains active or unresolved.

### Notes

Choose Notes / NotallyX from the current directory. Use a new, unique title and the complete body, and request saving, returning to the list, reopening the note and checking both fields exactly. For example:

> 在 NotallyX 新建并保存一条备忘录，标题为“今日清单一”，正文为“牛奶和面包”。保存后返回列表，再打开该备忘录确认标题和正文。

Replace the quoted content and use a title that has not already been used. Each field is limited to 94 UTF-16 code units; most Chinese characters use one, while some emoji use two. This is a source-supported example, not an additional measured case. It creates a note in the work-profile app.

Qwen and Mini5 each completed this workflow on 589: one model decision and five tool actions, followed by independent exact-content verification. A populated editor or a model's completion statement is not proof that the note was saved and reopened. These cases used different text and are not a controlled performance ranking.

Previously saved and verified notes are available under “历史已保存的笔记” → “查看笔记” → “复制标题和正文”. They are historical results, not a fresh result for the current task. When the current task is idle, “打开工作资料中的Notally” also opens the work-profile copy for manual viewing.

### Calculator

The verified Qwen instruction requested `731×29` using the phone application. The actual workflow cleared the calculator, entered six keys, pressed equals and read `21,199` from fresh accessibility data. The model did not type its own calculated answer. Other expressions and Mini5 Calculator remain separate acceptance targets.

### Shopping and flights

For shopping, specify the query and whether product details are required. Search cards and a detail page need separate evidence. A displayed price does not establish the lowest price, stock, purchase suitability or a final checkout price. The current Xiaomi case stopped after three search inputs with `APP_REPORTED_DATA_ERROR`. Cleanup succeeded; the underlying cause remains under read-only diagnosis.

For flights, specify route, full date, passengers, cabin and trip type. Selecting a date or submitting the query is an intermediate step. Completion requires actual visible flight cards, times and fares; calendar helper prices are not flight fares.

Login, verification codes, agreements and registration are user account decisions. A personal-profile login does not log in the work-profile copy. When the recognised authentication page appears, the task stops with that reason; it does not accept agreements or register automatically. A historical588 date-and-query success followed by authentication does not count as a589 flight pass.

Neither workflow grants permission to add to a cart, submit an order, pay, send a message or register an account.

## Read-only home and Contacts

First select the HOME or Contacts target with the separate “选择其他工作资料应用” selector. Check this selection independently of the general-task “本次应用” selector.

“查看所选应用后台首页” captures an owned initial screen and accessibility information **without model inference or page input**. A welcome, privacy or login page can be an accurately captured initial view. Capture success is not semantic HOME verification or full application coverage.

Contacts has a separate “用本机模型只读通讯录” entry. Use the selected app's current name and authorised visible content. General Start, Dialer launch and an older model-free capture are not substitutes for this workflow.

Do not blindly launch media, camera, microphone or measurement apps. A safe static entry must be identified before a read-only check.

## Stop and resolve an unfinished task

Use the current task's Stop control. If it retains an unknown cleanup state or model slot, use the existing finite recovery control for that domain and wait for its result:

| Domain | Existing control |
| --- | --- |
| General task | 清理上一次通用任务 |
| Model-free background home | 清理所选应用后台空间 |
| Contacts model task | 清理通讯录模型任务 |

The business goal, original model exit, inner app resource cleanup and test-control outer release are separate facts. Recovery does not rewrite an earlier business failure. Do not delete a journal or claim, extend a lease, kill an old numeric PID, replay an old action or take over another session.

## Independence and physical-screen limits

The APK, local model and broker execute on the phone. HOST software supplies deployment, controlled test orchestration and evidence export; it does not choose each model/tool step. This source-level separation is **not an unplugged-execution test**.

The physical display guard checks identity and ownership rather than freezing the foreground app or scrolling pixels. An incoherent observation can refuse the current action. Concurrent human use, USB disconnection, HOST exit, lock-screen operation, reboot continuation, frame pacing, thermal behaviour and independent GPU/NPU PMU measurements remain unverified. Zero injected physical-screen input does not mean zero resource contention.

Current app requirements and results are in [APP-COVERAGE.md](APP-COVERAGE.md), [VALIDATION.md](VALIDATION.md) and [STATUS.json](STATUS.json). Previous release results are retained through [the588 checkpoint](HISTORICAL588-PHONE-CHECKPOINT.md), existing historical files and Git history; they are not current589 passes.
