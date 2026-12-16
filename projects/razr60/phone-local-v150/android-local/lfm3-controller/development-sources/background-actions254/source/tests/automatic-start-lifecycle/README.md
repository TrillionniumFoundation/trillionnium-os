# Application-owned automatic Start continuation

This candidate is based on formal 161 commit `eda05426a50fa8497ace4cac053eeb9e58e3099a`. It changes five production Java files and adds one production class, for 304 Java sources. It does not change the manifest, native libraries, weights, inference budgets, task deadlines, input freshness, cleanup, recovery records, or tool grammar.

## Problem and change

The old `MainActivity` owns both the pending preparation and its completion callback. The actual old `onStop` and `onDestroy` cancel that preparation. A user who pressed Start could therefore leave the controller before model configuration finished and lose the requested task.

`AutomaticStartSession` belongs to `LocalProbeApplication`. At the existing focused, visible owner-button admission, it captures the original instruction, resolved saved target, preference snapshot, selected model, actual previous runtime, and connected Accessibility service. It does not retain an Activity, View, window token, or a supplier that reads later UI text. There is no deserializer or startup replay.

`LocalModelSettings.Operation` connects the existing settings transaction to its one internal completion recipient. Only the matching completed operation and matching actual runtime can continue. A cancellation retires the Start while the existing settings operation finishes or rolls back normally. Late, wrong, duplicate, failed, or unconfirmed completion cannot start another task. The settings reservation, quiescence and rollback behavior remain in their original production path.

The continuation checks current saved preferences, installation identity, date basis, original owner, Accessibility service, background mode, idle task/lease state, actual configuration bytes and runtime generation. It constructs the original `BackgroundSession.Selection` and `TaskAuthorization`, and passes a live one-use handoff into the existing durable `LocalTaskSession` reservation. The original journal barrier and 500 ms requested / 350 ms minimum scheduling delay remain. No historical JSON becomes a live handoff.

Automatic continuation deliberately uses the existing strict null-controller branch. It does not renew a 15-second visible-button locator, treat a nullable locator as a dispatch permit, or retry a failed visible-locator path with weaker authority. The existing broker still performs its full current physical/profile/task/window checks. Its separate complete framework-census qualification must be read with this suite; the nullable handoff case below does not replace that proof.

## Reviewed UI corrections

The complete r1-to-r2 production delta is `/home/qq/hepta-razr-20261207-6a4173/automatic-start162/production-r1-to-r2.diff` (3976 bytes, SHA-256 `21428047e89861f0d844b588e2625e1fc0b26cf0d9e4a9d913cb589bc55682c7`).

1. A recreated Activity first presents the exact pending owner before installing its TextWatcher. `restoreScopeUi` avoids `setText` only when the restored text is exactly equal. Different restored text, a new intent, and real edits still enter the cancellation path. Original scope-restore validation remains.
2. A newly admitted task clears an old cancelled/preparation-only presentation before publishing its new state. Clearing presentation cannot retire or hide an active preparation ticket. A rejected admission does not become a running task.

## Host evidence and limits

The full production source was compiled with the formal Android API 36 jar, the existing compile-only window header, and all five pinned OCR dependency jars. The original missing-dependency compile-r1 failure and the first test-only compile error are retained. Neither was rewritten into success.

The final focused host run in `qualification-r3` passed the original baseline **2 cases / 4 assertions** and candidate **29 cases / 152 assertions**. It uses exact archived owner files from these real 161 tasks:

- Notes `43f56b8ff20a45c6a2d19a46f94e22ce`: full title/body/save/list/reopen instruction.
- Xiaomi `01814980310f4e9b92ac41f478bb76f3`: white AX3000T, one item, at most 200 yuan, confirmation preview only, no submission or payment.
- Ctrip `4d555c48a521446185e8f4c9065dd4ff`: the explicit December 12 Beijing–Shanghai read-only query.

All three were bound to the same original saved preference snapshot `cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347`; the saved file hash is `520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248`. The runner pins each whole owner file and verifies originals remain unchanged.

The tests execute the real production `MainActivity.onStop/onDestroy`, the real anonymous TextWatcher, `restoreScopeUi`, `LocalModelSettings.completeOperation`, the new coordinator/handoff, and the real early `LocalTaskSession` Stop and competing-start admission. The original 161 class really cancels its pending preparation in both lifecycle methods. The candidate does not.

The **already-committed settings state and final scheduler call are explicit host platform ports**. These tests do not manufacture a live settings transaction, Android package/permission proof, durable business start, input dispatch, or model success. Actual production configuration encoding/decoding and `Snapshot.unchanged` read real temporary host files through a read-only Android syscall port, including opened `/proc/self/fd` identity and all close checks. There are 110 such reads in the final run, all closed. The port does not claim Android filesystem provenance, filesystem-race qualification, or expose writes.

The port's refusal cases prove that continuation honors a failure from the current platform guard; they are not separate device observations of a changed date, package, setting or Accessibility service. The unchanged production checks and the independent broker fence tests retain those responsibilities.

No phone operation, model inference, installation, external-model call, main-screen input, or real business start occurred in this qualification. Screen-off behavior, OS process eviction, independent USB-disconnected execution, and the upcoming real Activity-detach preparation run remain device qualifications. Process death never replays the ticket.

## Final-JAR runner

Use `run_host.py --source <final source> --compiled-app <final complete jar> --baseline-app <formal161 jar> --settings <archived saved settings> --task-dir <Notes original task directory> --xiaomi-task-dir <Xiaomi original task directory> --ctrip-task-dir <Ctrip original task directory> --java-home <JDK17> --android-jar <API36 jar> --json-jar <json-20240303.jar> --out <fresh directory>`.

`FINAL-GATE162.json` in the host candidate root contains the complete argv. Existing gate runners are preserved. The outer final build must adapt only their exact approved source-count / changed-byte pins: 303 becomes 304; no test is skipped. The independent review found no old Activity-owned automatic-state assertion in the 21 top-level gates, and the old Mobi late-reap MainActivity/LocalTaskSession assertions remain compatible.

## Proposed real lifecycle qualification (ROOT only; not executed)

Use only a new, precisely owned controller display greater than 1, and a saved target whose preferred model differs from the current model so the ordinary Start actually enters preparation. Keep the original real input freshness/token and one Start. Confirm the preparing UI before any lifecycle stimulus; if preparation has already finished, do not count the run as preparation-detach coverage.

The manifest declares `orientation|screenSize|keyboardHidden` as handled changes on both controller Activities. Rotating or changing size alone therefore does not establish recreation. A narrowly scoped **temporary density change on the owned controller display** is a possible platform lifecycle stimulus because density is not handled. Android 16 AOSP `WindowManagerShellCommand` accepts `density <value> -d <displayId>` and `WindowManagerService.setForcedDisplayDensityForUser` resolves that exact display. Relevant primary sources:

- https://android.googlesource.com/platform/frameworks/base/+/android-16.0.0_r2/services/core/java/com/android/server/wm/WindowManagerService.java
- https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/wm/WindowManagerShellCommand.java

Before using that route, ROOT must verify the actual device's help/query behavior and the existing helper's geometry checks. Bind the current generation/unique display identity, helper PID/start identity, exact controller task/UID and original density/override. Keep display 0 and 1 unchanged. Use one small density change only on that bound display and restore the exact prior override afterwards (reset only if there was originally no override). Revalidate the display identity before restoration; never apply restoration to a reused numeric display ID.

A passing command is not lifecycle evidence. Capture same App process identity, actual old-to-new Activity lifecycle/instance evidence in the same owned task/display, unchanged instruction, and exactly one task reservation/model run after the original preparation. If the vendor handles the density event without recreation, or the old instance cannot be proven replaced, record the coverage as missing. Use a new current AX/PNG/input proof before any later button; do not renew an old locator or relax a helper geometry check. This proposal does not add a production control endpoint, kill the App, start another app, or synthesize an owner button.
