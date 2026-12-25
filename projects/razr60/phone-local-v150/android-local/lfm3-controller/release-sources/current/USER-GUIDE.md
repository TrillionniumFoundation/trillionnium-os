# Hepta 605 user guide

The signed release 605 completed a normal installation and its controller metadata was bound to that event. This guide records the 605 UI and acceptance checkpoint; it is not a live device-version claim. Release 605 has three completed business cases in two apps: explicit-app LFM3 Notes, Qwen Notes with local automatic app selection, and an explicit-app Qwen Calculator task. The Notes cases verified save, leave and reopen; Calculator verified real button input and the rendered result. All three verified cleanup. The additional Qwen Notes, cancellation and fresh restart observations cited below belong to release 600. [Device results](PHONE-RESULTS.md)

## Start an ordinary application task

1. Open Hepta. Enable its accessibility service, complete the existing root permission preparation, and make sure the work profile is enabled and unlocked.
2. Check the main card's current model, compute backend and file status. Wait until active tasks, background spaces and model settings have finished.
3. Keep **“通用任务 · 本机模型操作所选工作资料应用”** enabled. This option can restore an older saved off state, so check it explicitly.
4. Tap **“选择本次通用任务应用”** or **“本次应用…（更改）”**. Choose a specific work-profile app, or use instruction-based selection and confirm that the card reads **“本次应用：按指令选择（更改）”**. The supported Qwen text-tool route can select an app without its name in the instruction; one such Notes case passed on 605. The visual-model route still requires an explicit app name or manual selection.
5. Enter one concrete instruction, select the offered task time limit, and tap **“开始任务”** once.
6. Read the actual result and cleanup status. If the task reports a permission, account, data, identity or cleanup problem, resolve that specific condition before starting another task.

The inference engine, tool loop and privileged background broker run on the phone. An ordinary user does not need the HOST create, review or release commands used to audit a run. Physical USB disconnection, closing the supervisory application, lock-screen continuation and reboot continuation have not been accepted through this checkpoint.

For a simple note, use a new title and a single-line body, for example: create and save a note in NotallyX, then leave its editor and reopen the saved item to check the title and body. This is an instructional example, not another measured pass. The current typed owner parser limits each field to 94 UTF-16 code units. A separate quoted-multiline parsing candidate is not included in 605.

## Select a local model

Tap **“选择本地模型”**. The current configuration appears first, followed by models whose required files are present. **“高级：未导入模型…”** exposes other candidates and their file-state explanations. A listed candidate does not prove that it can run.

For the previously measured Qwen route, select **“Qwen3.5 4B · Hexagon NPU（实验）”**, confirm that its files are complete, then tap **“保存”**. Wait for verification and read the main card again. The 8192 context and four-thread values are fixed configuration properties, not extra fields to enter. Selection and Save both recheck availability; Save performs the existing full verification.

The 605 installation preserved **LFM3-1.7B / NPU /8192/4**, as configured before the upgrade. A separate actual 605 Notes run subsequently verified saving, leaving and reopening the exact content with LFM3. The installation and the business result have independent evidence; neither changes the separate Qwen recommendation. After that LFM3 case, the ordinary UI was used to switch and save Qwen3.5 4B / NPU /8192/4; the completed 605 automatic-routing Notes case used this saved Qwen configuration. This checkpoint does not require another switch to Qwen. Historical MiniCPM5 success does not mean its retired29-file package is currently present. MiniCPM5 and MiniCPM-V4.7 are different models.

[Model menu](source/src/org/trillionnium/hepta/local/LocalModelMenuProjection.java) · [File checks](source/src/org/trillionnium/hepta/local/LocalModelMenuAvailability.java)

## Different entry points have different results

| Entry | What it can establish |
| --- | --- |
| General task | A local-model action loop in one selected application; typed workflows can add independent business-result verification. |
| “选择其他工作资料应用” → “查看所选应用后台首页” | A separate read-only HOME route. It uses another selector and does not run the model. |
| Dedicated Contacts read | Required by the existing General consumer's Contacts implementation restriction; target profile and user still need verification. |
| Single-field page read | One exact visible text/description field, checked through fresh graphs with zero app input; not whole-page or whole-business completion. |
| Web helper | A separately configured helper route with its own ownership and cleanup proof. The 605 HOST contract is ready; live website acceptance remains pending. |

The Web route does not silently replace a selected native app. Its acceptance entry fixes Qwen and the helper target; it must not be launched with a stale model or borrowed session. Website privacy, login and network restrictions still apply.

## Results, cancellation and recovery

A verified note can be opened from **“历史已保存的笔记” → “查看笔记” → “复制标题和正文”**. This is saved history, not proof that the current task succeeded. The history scan is bounded and can explicitly show a partial reading range. Its metadata deadline is cooperative, not an interrupt of a blocked filesystem operation.

Stop requests cancellation of the current task. Do not repeatedly press Start or Stop. Cleanup success is separate from business success. If owned resources remain, use the displayed recovery path and wait for its result; recovery does not turn a failed task into a completed one.

Release 600 has a real nonwarm cancellation observation: the running local worker terminated with SIGTERM/exit143, without forced killing or timeout, and cleanup completed. A new independent request then completed with exit 0. These remain 600 observations. Release 605 retains the same74 native payload members and unchanged cancellation classes; cancellation was not rerun on 605, and that absence is not a newly required upgrade gate.

## Work profile, accounts and the main screen

Work-profile app data and accounts are separate from personal-profile data. A personal-profile login is not a work-profile login. The app may present first-run privacy screens or require an account. Do not infer a completed query from a welcome page or calendar price hint.

Background guards verify the target user, installation, display, task, window and node before input. There is no requirement to freeze every main-screen pixel. Human app switching can nevertheless make a non-atomic observation temporarily inconsistent and refuse an action. Zero recorded physical-screen input is not a measurement of unrestricted human parallel use.

Generic model **done** is not independent proof of an arbitrary business goal. Real purchases, messages, bookings and other consequential operations need their existing authorization and result boundaries. See [coverage](APP-COVERAGE.md) and [validation](VALIDATION.md) for what remains unmeasured.
