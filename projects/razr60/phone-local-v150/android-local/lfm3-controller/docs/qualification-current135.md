# Qualification scope for the current 135 source port

This document separates host verification from observed phone behavior. It is not an all-app or all-model success certificate.

## Source and build

The public source port is based on the public PR216 tree. It preserves the existing public build tools, native assets, and 1,164 historical test files. The current 265 production Java sources were compiled with the real Android API and pinned Java runtime dependencies. All 1,282 resulting class files were byte-identical to the signed 135 candidate's class files.

The complete PR216-to-135 source port changes 24 production Java files. It also includes earlier Notes improvements to complete labelled-owner recognition, compound title/body evidence, normal navigation guidance, and verified completion-phase handling; the complete file manifest defines this port's scope.

The latest 132-to-135 build delta is the narrower set of native context-rejection diagnostics, bounded native Ctrip HOME observation history, and the verified Notes terminal action domain. That signed candidate retained the prior 32 native members and three runtime assets. Host compilation and source identity do not establish a successful phone task.

Three pre-existing public portable build files intentionally differ from the private host build recipe. Two private installed-runtime provenance files are not published. No original phone task, screenshot, prompt export, or device dump is included in this port.

## Focused host coverage

- Native context-budget diagnostics retain the original admission, completion, and cleanup predicates. The focused suite covers 52 cases, plus the retained SDK exception/lifecycle cases.
- The Ctrip HOME AX public suite uses a fully authored 16-node fixture and synthetic target/window/clock context. Its 118 cases and 149 assertions cover HOME history, ordinary consumers, and pair exclusion. Its scoped result is [QUALIFICATION.json](../tests/native-ctrip-home-ax-history/QUALIFICATION.json). This result applies only to that host suite.
- The verified Notes terminal suite covers 14 cases and 67 assertions, including all three model-selected done statuses, incomplete or stale proof, changed title/body, foreign scope, and retained waiting/navigation before the task is complete. Existing Notes owner, labelled owner, and compound title/body cases were also executed.
- The current contract supplements cover 19 catalogue cases and 10 Mobi startup cases. They exercise actual compiled production classes; the Mobi Process transport and receipts are explicitly synthetic. Historical receipts were not rewritten into a newer schema.
- Seventy-four existing Java behavior entries were restored against the current compiled production application. The main recovery round recorded 73 passes and one missing generated bridge. A separate follow-up reused the original runner's exact bridge generation and executed the remaining first-refusal cases and current sequences successfully. Original reports remain unchanged.

The historical full-run inventory remains visible: 211 entries were executed against the frozen 130 source, with 31 passes and 180 failures; a further 81 entries lacked explicit prerequisites or belonged to separate experiments. These counts are not relabelled as a current 135 all-pass run. Many historical wrappers bind old whole-source identities, archived artifacts, generated fixtures, or Android host ports. Supplementary current behavior tests do not automatically qualify an entire historical wrapper or its historical counterfactual.

## Observed phone behavior and limits

A real Notes task with Qwen3.5-4B on the phone NPU completed the create, return-to-list, same-item click, reopen, verify, and model-reported completion chain on version 132. It used a new title with an already observed body, so this also exercised the compound title/body evidence rule. Cleanup was independently observed.

LFM3-1.7B on version 132 reached a verified reopened editor but then chose wait repeatedly. Version 135 constrains only that already verified terminal phase to model-selected done; it does not synthesize a decision or force a successful status.

The subsequent real LFM3 version-135 task stopped earlier: it created the note, then selected done with status failure while the task was still in leave_created_editor. The available actions included back, wait, and done, and the next-goal text explicitly required leaving the editor and observing the list. That run never reached the new terminal phase and therefore does not establish that the 135 terminal change has been validated on the phone.

The current version-135 Ctrip attempt failed before a model step because a permission leaf changed during a read. The Ctrip HOME wiring is host-qualified but has not yet been established by a successful live flight query in this increment. This port does not claim a completed shopping task or successful operation of all applications.

These observations support Qwen3.5-4B as the stronger demonstrated Notes choice in this test set. They are not a universal model ranking or a claim that host tests substitute for real background application tasks.
