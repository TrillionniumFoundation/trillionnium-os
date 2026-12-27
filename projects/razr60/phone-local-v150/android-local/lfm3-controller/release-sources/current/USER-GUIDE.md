# Hepta user guide — installed 1003

Use the ordinary Phone UI and verify the saved model and target App before starting. The exact source/build and installed 1003 identity are recorded in [STATUS.md](STATUS.md). The archived 1003 Notally workflow passed; Ctrip and JD remain incomplete. The separately verified Calculator result belongs to 1002.

## Start an ordinary task

1. Open Hepta and confirm accessibility and the required permissions.
2. Choose the intended target App and the managed user 10 background route. Initial permission or profile selection can require a visible page.
3. Check the saved model configuration, enter the complete request and press Start.
4. Judge completion from the requested App result and independent readback. A model response or a visible HOME page is not enough.
5. End the task and release its owned background resources before another workflow.

The App holds its local session, worker and broker after the initial handoff. The target runs in an independent virtual display. This source-supported behavior does not establish concurrent human main-screen use, operation after disconnecting USB, or all-App acceptance.

If a different controller is active, admission may refuse before input or task start. Do not release or reuse another workflow's display. If the installed APK changes, use a controller bound to that exact identity.

## Default model and backup

The current default for acceptance is **LFM3 1.7B Q4_0 / NPU / context 8192 / four threads**. Historical 1002 Notally and Calculator passed; Ctrip and JD did not. Notes and Calculator recorded 43.630 and 37.050 decode tokens/s respectively. These are historical task-specific decode measurements, not 1003 results or overall task time. Runtime “HTP0” is not independent hardware-counter verification.

**Mini5 15B MoE** is a backup. It has a historical Note pass and a Calculator failure, so it is not an all-App fallback. A model's size, asset presence, valid JSON or larger parameter count does not establish reliable tool execution.

Model-specific tools keep their own gates. Choosing a model does not grant another model's specialized route.

## Existing visual assets

The preserved actual 1003 installation snapshot verifies the complete size and SHA of the Sico-GUI4B and LFM3-VL2B language/projection pairs:

| Visual route | Verified preserved assets | Current business evidence |
| --- | --- | --- |
| Sico-GUI4B | 2,634,336,864-byte language model + 672,423,552-byte projection; total 3,306,760,416 bytes | No newly verified end-to-end pass |
| LFM3-VL2B | 1,049,615,648-byte language model + 378,996,032-byte projection; total 1,428,611,680 bytes | No newly verified end-to-end pass |
| Sico-GUI2B | Empty directory only; weights not present in that snapshot | Not asset-ready |
| GUI-Owl2B-Q8 | Empty directory only; weights not present in that snapshot | Not asset-ready |

The current visual contracts require the language path to report HTP0 and the image encoder to report GPU OpenCL. They do not establish a language-GPU-only route or zero CPU operations. A screenshot or a vision model does not bypass App readiness, current observation, ownership or action checks.

## Write requests that can be checked

- **Notes:** choose Notally; specify a unique complete title and body, then require save, leave/reopen and literal title/body readback.
- **Calculator:** choose Calculator; give the complete expression, for example `137 × 24`, and require independent expression/result readback.
- **Flights:** state departure, destination, date, passengers and cabin; limit the task to an actual query and real result readback, with no purchase or payment.
- **Products:** give the complete search request and require actual product name, price and visible labeled specifications. A search card, model number or marketing phrase is not a verified specification result.

Keep the original request complete. Do not remove an unsupported clause merely to turn a parser rejection into apparent success. Ctrip/JD remain limited by their observed workflow failures; this guide is not an acceptance claim.

## Handle a confirmation

When **“确认本次具体操作”** appears, read the full proposal and choose **“确认执行一次”** (confirm once) or **“拒绝并停止”** (reject and stop). The original confirmation window is 90 seconds; expiration is not success. A human-confirmed or human-selected action must remain distinguishable from autonomous completion.

Do not confirm a promotion link, unknown image action, purchase or payment when the request authorized only a read-only query. A stopped or refused task should retain its actual outcome.

## Mini5 import and duplicate-copy cleanup

For a fresh setup, keep a usable runtime selected while the normal Receiver flow transfers the fixed **29 members**, retaining each original receipt. Use **“导入已传入模型”**, verify all imported private members by full content, then select Mini5 through ordinary settings.

Optional **“清理 MiniCPM5 传入副本”** → **“核验并清理”** first verifies all 29 imported private files, then verifies and deletes only fixed transferred duplicates. Private model files and the selected runtime remain. Finish active tasks and release their background spaces first; a mismatch, busy state or uncertain cleanup record prevents a clean-completion claim. Cleanup itself does not prove inference or an App result.

## Locality and limits

Inference and tool execution run through the Phone-local App, worker and broker. Target commerce and flight Apps may use their own networks. Local inference is not a whole-device air gap.

Managed user 10, an independent VD and ownership/currentness checks do not by themselves prove audio/focus isolation, simultaneous main-screen human use, USB-disconnected operation or universal App coverage.

[中文指南](USER-GUIDE_ZH.md) · [Validation](VALIDATION.md) · [Build](BUILD.md)
