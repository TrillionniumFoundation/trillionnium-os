# Phone-local operation

The phone has been normally upgraded to **568759343** by a separate workflow. This directory's **568766** candidate was not installed. The source lines are being integrated to retain both sets of fixes. Current-version App acceptance remains incomplete; see [STATUS.md](STATUS.md).

The next acceptance configuration is **LFM3-1.7B QAD Q4_0 / NPU / 8192 context / 4 threads**. The actual settings preserved by the 568759343 installation are Qwen3.5-4B / NPU / 8192 / 4, with verified local weights. Any later baseline selection must be saved through the normal UI and read back; model readiness is separate from App-task completion. Model inference is local. Flight and product searches still use the target App's normal network connection.

Use a precise instruction in Hepta's normal task UI. Acceptance must verify actual App output: save and reopen a unique NotallyX note, calculate and read a result, search JD and inspect actual results, or query the requested Ctrip route/date and read actual flights and prices. No booking, purchase or payment has been executed.

The controller and target App use owned virtual displays. The managed-profile target, task, window and display bindings are checked throughout execution. Android launch-display options alone do not prove task isolation.

The last Root 568761 tasks recorded zero physical-screen inputs, with Calculator passing and Notes/JD/Ctrip failing at the stages described in STATUS. Continuous human use of the main screen, audio focus and USB-disconnected operation remain unaccepted.
