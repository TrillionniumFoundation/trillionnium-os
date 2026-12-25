# Hepta 611 user guide

Release 611 completed a normal, data-preserving upgrade from actual 609. Its controller, UI binding and independent Web entry are bound to that real installation. The complete public rebuild matches the qualified production JAR byte for byte. Ordinary Main business acceptance on611 is still in progress; installation, HOST checks and UI preparation do not establish business success. Earlier609,605 and600 observations retain their original version labels. [Device results](PHONE-RESULTS.md)

## Start an ordinary application task

1. Open Hepta. Enable its accessibility service, complete the existing root permission preparation, and make sure the work profile is enabled and unlocked.
2. Check the main card's current model, compute backend and file status. Wait until active tasks, background spaces and model settings have finished.
3. Keep **“通用任务 · 本机模型操作所选工作资料应用”** enabled. This option can restore an older saved off state, so check it explicitly.
4. Tap **“选择本次通用任务应用”** or **“本次应用…（更改）”**. Choose a specific work-profile app, or use instruction-based selection and confirm that the card reads **“本次应用：按指令选择（更改）”**. The supported Qwen text-tool route can select an app without its name in the instruction; one such Notes case passed on 609, including the complete equivalent save/leave/reopen/verify suffix. The visual-model route still requires an explicit app name or manual selection.
5. Enter one concrete instruction, select the offered task time limit, and tap **“开始任务”** once.
6. Read the actual result and cleanup status. If the task reports a permission, account, data, identity or cleanup problem, resolve that specific condition before starting another task.

The inference engine, tool loop and privileged background broker run on the phone. An ordinary user does not need the HOST create, review or release commands used to audit a run. Physical USB disconnection, closing the supervisory application, lock-screen continuation and reboot continuation have not been accepted through this checkpoint.

For a note, provide quoted title/body fields and a complete instruction to save, leave the editor, reopen the item from the list and verify the exact content. Use a new, unique title. Release 609 adds the reviewed equivalent complete suffix while retaining the original field contents and the 94 UTF-16-code-unit limit per field. This is a supported grammar, not acceptance of arbitrary phrasing.

Release 611 accepts LF, CRLF and standalone CR inside a complete quoted note body through the actual General entry, preserving the exact field contents. Title rules, complete head/tail consumption and the94 UTF-16-code-unit limit remain. The complete 611 JAR passed93 parser cases,71 real-entry cases and35 unchanged609 suffix cases. Actual multiline save/reopen behavior still requires its separate device result.

## Select a local model

Tap **“选择本地模型”**. The current configuration appears first, followed by models whose required files are present. **“高级：未导入模型…”** exposes other candidates and their file-state explanations. A listed candidate does not prove that it can run.

For the previously measured Qwen route, select **“Qwen3.5 4B · Hexagon NPU（实验）”**, confirm that its files are complete, then tap **“保存”**. Wait for verification and read the main card again. The 8192 context and four-thread values are fixed configuration properties, not extra fields to enter. Selection and Save both recheck availability; Save performs the existing full verification.

The611 installation preserved **LFM3 1.7B / NPU /8192/4**. Final restoration to Qwen remains subject to the later saved-setting readback. Check the current main card before use; this installation receipt is not continuous monitoring of later settings. There is no need to reselect the same configuration merely because an upgrade completed. Historically, 605 preserved LFM3, completed an explicit-app Notes case, then switched and saved Qwen through the ordinary UI before its automatic-routing Notes case. Those are 605 results. Historical MiniCPM5 success does not mean its retired29-file package is currently present. MiniCPM5 and MiniCPM-V4.7 are different models.

[Model menu](source/src/org/trillionnium/hepta/local/LocalModelMenuProjection.java) · [File checks](source/src/org/trillionnium/hepta/local/LocalModelMenuAvailability.java)

## Different entry points have different results

| Entry | What it can establish |
| --- | --- |
| General task | A local-model action loop in one selected application; typed workflows can add independent business-result verification. |
| “选择其他工作资料应用” → “查看所选应用后台首页” | A separate read-only HOME route without model execution.611 disables this legacy entry for unsupported configurations and directs users to General; the dedicated Contacts route is unaffected. |
| Dedicated Contacts read | Required by the existing General consumer's Contacts implementation restriction; target profile and user still need verification. |
| Single-field page read | One exact visible text/description field, checked through fresh graphs with zero app input; not whole-page or whole-business completion. |
| Web helper | A separately configured helper route with its own ownership and cleanup proof. The inherited HOST contract is retained in 609; live website acceptance remains pending. |

The Web route does not silently replace a selected native app. Its acceptance entry fixes Qwen and the helper target; it must not be launched with a stale model or borrowed session. Website privacy, login and network restrictions still apply.

## Results, cancellation and recovery

A verified note can be opened from **“历史已保存的笔记” → “查看笔记” → “复制标题和正文”**. This is saved history, not proof that the current task succeeded. The history scan is bounded and can explicitly show a partial reading range. Its metadata deadline is cooperative, not an interrupt of a blocked filesystem operation.

Stop requests cancellation of the current task. Do not repeatedly press Start or Stop. Cleanup success is separate from business success. If owned resources remain, use the displayed recovery path and wait for its result; recovery does not turn a failed task into a completed one.

Release 600 has a real nonwarm cancellation observation: the running local worker terminated with SIGTERM/exit143, without forced killing or timeout, and cleanup completed. A new independent request then completed with exit 0. These remain 600 observations. Release 609 retains the same 74 native payload members and unchanged cancellation classes. The 600 sequence has not been promoted to a 609 measurement, and its absence is not a newly required upgrade gate.

## Work profile, accounts and the main screen

Work-profile app data and accounts are separate from personal-profile data. A personal-profile login is not a work-profile login. The app may present first-run privacy screens or require an account. Do not infer a completed query from a welcome page or calendar price hint.

Background guards verify the target user, installation, display, task, window and node before input. There is no requirement to freeze every main-screen pixel. Human app switching can nevertheless make a non-atomic observation temporarily inconsistent and refuse an action. Zero recorded physical-screen input is not a measurement of unrestricted human parallel use.

Generic model **done** is not independent proof of an arbitrary business goal. A generic task without a specialized goal contract can still terminate normally, verify cleanup and display its concrete model summary. Its goal_verified field remains false; that field alone does not force the task to run until timeout. Real purchases, messages, bookings and other consequential operations need their existing authorization and result boundaries. See [coverage](APP-COVERAGE.md) and [validation](VALIDATION.md) for what remains unmeasured.
