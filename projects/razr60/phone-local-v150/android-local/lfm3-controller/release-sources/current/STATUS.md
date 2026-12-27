# Current status — source 568766, installed 568763

## Release state

| Item | Verified result |
| --- | --- |
| Exact candidate source | 868 files, 579 Java sources |
| Original complete build | PASS; 8 commands; 2,595 application classes |
| Native / runtime members | 77 / 99 retained unchanged |
| HOST regression | 907 cases, 3,776 semantic checks; 36 transport comparisons |
| Signature | PASS; same application certificate; unchanged signed payload |
| Normal upgrade | NOT_ATTEMPTED: existing Ctrip task has unconfirmed cleanup |
| Last directly observed installed version | 568763 |
| New 568766 App acceptance | Not run |

The original upgrade task `1a2b61b42f4-d253-3a9ab` finished with exit 1 and complete durable output. Its result explicitly says `install_attempted:false`, `installed:false`, `phone_input_sent:false`. It performed read-only preflight operations and stopped at the existing user-0 general-task marker. That marker remained unchanged in current read `1a2b62214f4-d253-3ab1e`; the model process had not started.

The complete original broker diagnostic identifies `PUBLIC_HISTORY_PROTECTED_CHANGED`: one pre-existing dormant Feishu work-profile recent task disappeared during preparation. Its activity list was empty and its last display was -1. The model process had not started and no business input was accepted. This identifies the observed history difference; it does not prove which system action caused its removal.

The original normal cleanup did remove the business virtual display and its tasks. Its authenticated response recorded current task/display absence and unchanged outside nonphysical tasks. The following independent App checker failed with `RECOVERY_PROC_CENSUS_UNSTABLE`, so the original journal correctly remained `CLEANUP_UNKNOWN`. The original cleanup claim is already consumed and must not be replayed.

A later read-only census (`1a2b62cb877-d253-3ad97`), parsed with the original controller's strict parsers (`1a2b633ffac-d253-3af35`), found only physical display IDs 0 and 1, no old outer or business displays/tasks, no live background controller, and no nonphysical tasks. Its windows-only dump did not provide the full focus join needed for input authority. This observation does not itself retire the journal. The existing exact-subject recovery UI must still complete a fresh independent process/task/display check and normal retirement before the upgrade can proceed.

## Last completed Root phone acceptance, version 568761

| App | Observed outcome | Scope |
| --- | --- | --- |
| Motorola Calculator | PASS: `125*8+37*8-96/3` produced **1264** | One local-model round; 17 accepted clear/key/equals actions; result read from the App |
| NotallyX | FAIL before TITLE claim | CREATE accepted; editor graph changed before text entry |
| JD | FAIL before query entry | Login dismissed; five HOME scrolls followed; no query or results |
| Ctrip | FAIL before flight query | Native form and destination picker reached; model scrolled away from visible Shenzhen |

Those Root tasks used background virtual displays, recorded **zero main-screen and cover-screen input events**, and were released. This does not establish continuous simultaneous-human-use performance, audio isolation or USB-disconnected operation, and it does not qualify the newer candidate.

## Remaining acceptance work

Resolve the existing Ctrip cleanup state; perform a data-preserving normal upgrade; restore and verify the selected local runtime; then run fresh Notes save/reopen, Calculator, JD search and Ctrip flight-query tasks. JD needs a results-page adapter derived from actual observed result content. No purchase, booking or payment has been performed.

[Machine-readable status](STATUS.json) · [Validation](VALIDATION.md)
