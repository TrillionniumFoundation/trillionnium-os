# Hepta user guide — installed 995

**The published source matches the normally installed 995 package, and its matching controller is published. Mini5 import and private-file verification passed on 994. On 995, the cleanup UI reported completion; independent cleanup verification and App business validation remain pending.** [Recorded state](STATUS.json) · [Versioned facts](ACTUAL995-INSTALLATION-CONTROLLER-FACTS.json)

## Start from the ordinary Phone page

Open Hepta, check accessibility and required permissions, choose an App, enter a specific task and press Start. The product creates the local session, target background display and worker on the Phone. The outer control display used by the HOST test harness is not required for ordinary startup.

Initial permission or owner selection can require a visible page. After handoff, the Application holds the session; leaving Main removes preview/UI listeners without imposing a Main-focus requirement on the running session. This is source-supported behavior. Simultaneous human main-screen use, USB disconnection and wireless reconnection have not been accepted by this checkpoint. [Source evidence](ACTUAL990-INSTALLATION-CONTROLLER-FACTS.json)

## Check the saved model

The 995 installation preserved **Qwen NPU / 8192 / 4**. A later reviewed ordinary UI save selected **Qwen GPU / 8192 / 4**. Always check the actual saved value in the Phone UI; preserved settings are not a model recommendation.

| Route | Practical starting point | Recorded limit |
| --- | --- | --- |
| LFM3 / NPU / 8192 / 4 | First candidate for a carefully checked Note task | Notally passed on 994; Calculator, Ctrip and Xiaomi did not complete their 994 tasks |
| Mini5 15B MoE | Larger local candidate after import and verification | Notally passed on 994; Calculator failed on 994 |
| Gemma4 E2B / GPU / 4096 / 4 | Alternative checked per workflow | Note passed on 637; generic Calculator failed on 640. The typed Calculator route requires explicit manual App selection |
| Qwen3.5 / GPU / 8192 / 4 | The ordinary Notally origin repair is included in 995 | A fresh 995 task was blocked before starting by another controller; no 995 business pass yet |
| Qwen3.5 / NPU | Experimental route | Original CPU/HTP numerical gates and strict generated-object checks failed |

[Versioned Note and failure evidence](ACTUAL995-INSTALLATION-CONTROLLER-FACTS.json) · [Original Qwen metrics](QWEN632-FOUR-CONTEXT-METRICS.json)

MTP is off in the audited Gemma route. Model size, MoE architecture and valid JSON do not establish an App result.

## Mini5 import and optional transferred-copy cleanup

For a fresh setup, keep a usable runtime selected while the normal Receiver flow transfers all **29 fixed members**, saving each completion receipt. Use **“导入已传入模型”** (import transferred model), verify all private members by full content, then select Mini5 through ordinary settings. This is the fixed 15B MoE bundle; the 35B ZIP is a separate input.

The original 29 staging receipts closed under 990/991. The quiet-interval defect that blocked the 991 import was repaired in 994; ordinary UI import and independent private29 verification then completed on 994.

995 adds **“清理 MiniCPM5 传入副本”** (clean Mini5 transferred copies). After the task has ended and its background space has been released, choose this button and confirm **“核验并清理”**. The product first verifies all 29 imported private files, then verifies and removes only the fixed transferred duplicates. Private model files and the selected runtime are retained. A missing or mismatched member, busy import/worker state or failed record prevents a clean-completion claim. The Receiver does not automatically delete all completed staging payloads.

The observed 995 UI reported 29 deleted and zero already absent. Independent journal and postcleanup private-file verification remain pending in this snapshot. Do not treat cleanup completion as model or App acceptance.

## Describe an observable result

Include the App, full content or query fields, required readback and operation limits.

- **Notes:** use a unique title and complete body; require save, leave, reopen and literal readback.
- **Calculator:** explicitly choose Calculator, provide the full expression, such as `137 × 24`, and require independent result readback. Gemma's typed route applies to manual Calculator selection; automatic selection retains its separate route.
- **Flights:** specify date, departure/arrival, passengers and cabin, and request real query results only. Natural wording caused a recorded 994 failure; a completed current-version flight query is still required.
- **Products:** retain the complete query and request actual name, price and visible labeled specifications, with browsing-only limits. A search card, model number or marketing phrase is not a specification result.

Specialized tools differ by model. Selecting Mini5, LFM3 or Gemma does not grant all Qwen-only routes. The frozen note target-set automatic-selection route remains Qwen-only. Generic actions retain their observation, ownership and action gates.

## Review confirmation and completion

For **“确认本次具体操作”**, read the full proposal before choosing **“确认执行一次”** (confirm once) or **“拒绝并停止”** (reject and stop). The original confirmation window is 90 seconds. Expiration is not success. Operator-approved or operator-selected actions must be distinguished from model autonomy.

A Note must be saved and reopened; a flight query must be submitted and its results read; products must provide the requested details/specifications; calculations require independent expression/result readback. Exit zero, valid JSON, initialization, HOME visibility and cleanup alone are insufficient.

Another workflow's controller can block admission. If no task or model started, record that boundary without calling it a business pass or an App failure. A changed installed identity needs its matching controller binding; do not take over another workflow's resources.

## Isolation boundary

Inference, target-App input and tools run through Phone-local App, worker and broker code. Main/cover identity and target display/task/user/window/input ownership checks remain enforced. Ordinary VD use has not established audio-route or focus isolation. Hepta lacks INTERNET permission; commerce and flight Apps can still use their own network access, so this is not a whole-device air gap.

[Build instructions](BUILD.md) · [Validation scope](VALIDATION.md) · [Historical 637 Note comparison](NOTALLY637-MODEL-COMPARISON.md)
