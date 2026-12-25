# Release 623 validation and evidence scope

623 was built from complete qualified 621, signed with the existing certificate, normally installed over the actual 621 package and published with its controller and supervisor. The first completed 623 business case is an LFM3 Calculator task through ordinary Main on an owned virtual display. Other applications require their own results. [Status](STATUS.json) · [Phone results](PHONE-RESULTS.md)

## Complete source and artifact comparison

The production source contains 1,945 files and 561 Java files. The public projection contains 807 text files and every production Java file. The only changes from complete 621 are Manifest, GeneralSicoToolProtocol, BackgroundDisplayBroker, ProfileOwnedTask and PublicOwnGroupPhysicalReader. No production file is added or removed.

The complete JAR contains 2,517 classes: 2,490 unchanged and 27 changed, with no additions or removals. The changed families contain 23 Broker classes, one ProfileOwnedTask class, one physical-reader class and two Sico classes. All 74 native members remain byte-identical to 621.

The independent public build reproduces the complete production JAR, both DEX payloads, Manifest, resources and native members. Public identity and synthetic corpus intentionally differ; three private qualification assets are excluded. [Source projection](SOURCE-PROJECTION623.json) · [Exact payload comparison](PUBLIC-BUILD-COMPARISON623.json)

## New execution on the complete production 623 JAR

| Suite | Cases / checks | Scope |
| --- | --- | --- |
| Sico prompt projection | 16 / 177 | Four original fields survive with their structures and values; prior Calculator, Notes and Flight fields remain; actions, answer termination and independent completion rules stay unchanged. |
| Permission-pair preparation | 27 / 73 | The bound preparation branch and its original deadline/identity/one-resample limits, including meaningful rejection cases. |
| Original legacy permission harness | 7 / 13 | Original compiled harness rerun against complete 623. |
| Original owner-preselection core | 102 / 311 | Original compiled harness rerun against complete 623. |
| Original preselection transport | 254 / 419 | Original compiled harness rerun against complete 623. |
| Total | **406 / 993** | Actual complete-JAR execution; no production overlay or Phone operation. |

The three preselection groups were necessary because the shared Broker family changed. Their original source/class inputs were retained, rather than substituting a production overlay. One legacy harness retains its historical label; the wrapper records the real full-JAR classpath and CodeSources without rewriting that original label. [Sanitized formal qualification](FULL-JAR-QUALIFICATION623.json)

## Public portable execution is separate

The public build was followed by Sico 16/177 and permission-pair 27/73, totaling **43 cases / 250 checks**. Fixtures are explicitly synthetic. The first permission-pair case uses authored task/display identities in place of the private original pair; the remaining 26 cases retain their original code. Seven permission-pair production CodeSources resolve to the complete public JAR.

The public fixtures are not new Android observations and do not prove that the old Ctrip task succeeded. Original private failure records remain private and unchanged. [Portable results](PUBLIC-QUALIFICATION623.json) · [Fixture boundary](tests/permission-pair-read/FIXTURE-BOUNDARY.json)

## Exact scope of the permission fix

Only the authenticated runtime-handoff prepare_state / APP_READY branch, before business effects, admits the typed permission-pair ReadChanged convergence. It uses the existing original deadline and one complete-pair resample budget. Full user/UID, Binder identity, cookie, parent/child task identity, display, final framework/topology and physical checks remain.

Changed owner or task identity, unknown top UID, deadline expiry, cancellation, exhausted budget, a second churn, finishing and other permission recent-chain failures remain rejected. Existing history, cookie and TaskInfo exceptions are not widened. Start is not replayed and no additional business input is authorized.

The original 620 record establishes a transient permission-page-to-app-page change but did not record the sticky flag; that missing historical field remains unknown. The new HOST result does not fill it in. Android end-to-end acceptance is a separate task.

## Shared Web paths and unchanged domains

The complete 68-member Web family comparison has 45 raw byte-identical members and 23 changed shared Broker members. Thirteen relevant methods have matching instructions, offsets, lengths, resolved constant-pool operands and exception tables. Twelve raw Code hashes changed with constant-pool numbering; they are explicitly not described as raw-byte-identical. Nine Web source methods are unchanged. This is a focused path comparison, not a new Web business suite.

Math 21, Mini 51 and Xiaomi 27 complete producer classes remain byte-identical. Eleven runtime source/class families and all 74 native members remain unchanged. Their original qualifications keep their actual execution versions. The previous native-directory 24/66 regression and other unchanged suites were not rerun or added to new test counts.

Sico copies the four original prompt fields; it does not add actions, reinterpret answer as success, retry failed tasks or relax business proof. The 615 and 618 Sico failures remain failures.

## Installation and published HOST consumers

The normal upgrade used the actual installed 621 identity, seven supported runtime contracts, full archive/marker/idle gates and the optional two-file Sico preservation contract. The original first attempt was refused before installation because a foreign nonphysical display existed. A new output attempt passed the original fresh guards and completed the upgrade; the refusal remains unchanged.

The original installation retained Qwen3.5 4B / NPU /8192 /4. A later ordinary UI operation saved LFM3 / NPU /8192 /4 and released its own configuration scope. Model selection and inventory are not business passes. [Installation facts](INSTALLATION623-FACTS.json)

C623/U623 publication binds the actual installed identity, 30 source files and 23 runtime dependencies. Nineteen existing pure loaders, the bound Mini path, the additional Web loader and supervisor validation passed. Mini's operational predecessor is 621 while its historical artifact domain remains separate. Publication performs no Phone operation and asserts no continuously current global idle state. [Published-controller facts](CONTROLLER623-FACTS.json)

## Phone and role boundaries

The ordinary Main Calculator case passed its independent goal, runtime, target, tool workflow and inner cleanup; normal outer release was separately verified. One model proposal produced ten real keys and current result 437, without directly typing the result. This establishes one case in that app, not universal Main support. [Case facts](PHONE-CALCULATOR623-LFM3-FACTS.json)

For native Ctrip, a recognized flight owner enters the permission locator. On a virtual display, that locator still requires BackgroundControlActivity; the current MainActivity virtual-display role is unsupported for this path. The three-file permission-read fix is downstream and does not change the role gate. A physical MainActivity branch is not evidence of owned Main virtual-display support. The actual BackgroundControl Ctrip task ended after an unapproved local confirmation expired. Goal remained false, with COMPLETE_QUERY_OWNER_NOT_RECOGNIZED in the independent flight proof; model/target and cleanup were separately recorded. This is an uncompleted business case, not a flight pass. [Ctrip facts](PHONE-FLIGHT623-LFM3-FACTS.json)

Historical 620 LFM3 Calculator and Notally, 609 automatic Notes, 618 HOME observations and Sico failures keep their original versions. Generic model done, inference completion, initial-page reading and cleanup cannot substitute for business verification. Full application coverage, USB disconnection, lock-screen/reboot continuation, unrestricted human concurrency, real orders, sustained power and numerical comparisons still need their own evidence.
