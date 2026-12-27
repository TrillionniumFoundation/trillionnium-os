# Current status — source 568766, last observed installation 568763

## Release state

| Item | Verified result |
| --- | --- |
| Exact candidate source | 868 files, 579 Java sources |
| Original complete build | PASS; 8 commands; 2,595 application classes |
| Native / runtime members | 77 / 99 retained unchanged |
| HOST regression | 907 cases, 3,776 semantic checks; 36 transport comparisons |
| Signature | PASS; same application certificate; unchanged signed payload |
| Latest normal upgrade | NOT_ATTEMPTED: another model-configuration session holds a nonphysical display |
| Last directly observed installed version | 568763, verified in the latest normal preflight |
| General-task marker census | All 20 checked markers absent across users 0 and 10 |
| New 568766 App acceptance | Not run |

## Current installation blocker

Normal installation job `1a2b66a78b3-d253-3b4ff` finished with exit 1 and complete, durable, confirmed output. It acquired the ordinary operation lock, verified the existing 568763 APK, performed 78 read-only phone operations and stopped because a nonphysical display existed. Its result explicitly records `install_attempted:false`, `installed:false` and `phone_input_sent:false`.

The saved system dumps were parsed with the original strict parsers in HOST-only job `1a2b66b8301-d253-3b52b`. They identify **VD861 / Task1132**, generation `21404b49-7131-44b2-95ea-e24ffff994f4`, as the newer configuration session `v568763-qwen-config-6e5b8fc16353-r4`. Its current saved state has no business task or Start attempt, records three ordinary UI inputs ending with “保存”, and is not released. A successful save click and expected Qwen/NPU fields do not verify the saved runtime.

This is a new session, distinct from the previously observed VD859/r2. The older session's elapsed lease cannot establish that the new session is expired. Upgrade must wait for normal release and then repeat fresh preflight.

The preceding original install job `1a2b65ced03-d253-3b426` was temporarily unknown during a tool-connection failure. Its original output has now been recovered: NOT_ATTEMPTED, zero phone operations, with HOST operation-lock contention (BlockingIOError errno 11). That job was not replayed. A later read-only lock census found no holder before the newer normal attempt.

## Earlier Ctrip preparation and recovery history

The older 568763 Ctrip preparation failed with `PUBLIC_HISTORY_PROTECTED_CHANGED`: one pre-existing dormant Feishu work-profile recent task disappeared. The model process had not started and no business input was accepted. The diagnostic identifies the history difference; it does not prove what removed the record.

Its original normal cleanup removed the business virtual display and tasks while preserving outside nonphysical tasks. The following independent App checker failed with `RECOVERY_PROC_CENSUS_UNSTABLE`, leaving the journal unresolved at that point. Its consumed cleanup claim was not replayed.

Later original read-only observations found those old resources absent. Root's subsequent exact-subject recovery entry refused before helper creation because the selected original marker was already absent. Root sent no recovery click and did not delete or retire that marker. The origin of its disappearance has not been established. Subsequent normal checks found all 20 general-task markers absent. That old marker is a historical failure, not the current observed installation blocker.

## Last completed Root phone acceptance, version 568761

| App | Observed outcome | Scope |
| --- | --- | --- |
| Motorola Calculator | PASS: `125*8+37*8-96/3` produced **1264** | One local-model round; 17 accepted clear/key/equals actions; result read from the App |
| NotallyX | FAIL before TITLE claim | CREATE accepted; editor graph changed before text entry |
| JD | FAIL before query entry | Login dismissed; five HOME scrolls followed; no query or results |
| Ctrip | FAIL before flight query | Native form and destination picker reached; model scrolled away from visible Shenzhen |

Those Root tasks used background virtual displays, recorded **zero main-screen and cover-screen input events**, and were released. They do not establish continuous simultaneous-human-use performance, audio isolation or USB-disconnected operation, and do not qualify the newer candidate.

## Remaining acceptance work

Wait for the current configuration session's normal release; perform a data-preserving normal upgrade; save and read back the selected local runtime; then run fresh Notes save/reopen, Calculator, JD search and Ctrip flight-query tasks. JD still needs a results-page adapter derived from actual observed result content. No purchase, booking or payment has been performed.

[Machine-readable status](STATUS.json) · [Validation](VALIDATION.md) · [Local-model research](MODELS.zh.md)
