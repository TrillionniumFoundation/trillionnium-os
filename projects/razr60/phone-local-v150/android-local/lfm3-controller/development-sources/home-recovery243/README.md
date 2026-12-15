# Hepta 243: independent recovery of detached HOME history

## Problem and change

An Android launcher task can remain in Recents after its virtual display is destroyed. Hepta 242 required that display to also be represented by a separate foreign empty-fragment root or detached foreign task. When the companion records disappeared first, the HOME record caused `RETIRED_HOME_DISPLAY_NOT_PROVED` even though the old task and display were no longer active.

The change validates the HOME identity before including its display in the same two complete DisplayManager reads used for other retired history. Both reads must show the display absent and `getDisplayInfo` must return null. A HOME display with no companion scope must also be absent from the complete WindowManager view. Complete Binder/ATM absence, original and fresh Recents fingerprints, full-UID and owner exclusions, token collision checks, and the original deadline remain required. A serialized record cannot authorize live operations. No historical HOME task is removed by this change.

The build retains the 242 WindowState show-user/owner-UID correction and the HOST native PR122 bundle. LFM3 and GenieX defaults remain unchanged. A separate post-dispatch pre-leaf cleanup change is still being developed and is absent from 243.

## Complete build and regressions

The producer compiles all 385 production Java sources from the verified complete 240 base with four declared patches and version attributes. It produces 1,743 classes: two HOME classes and the seven prior 242 changes differ from 240; the other 1,734 classes are identical. Source preimages, the complete source manifest, declared class families, all 44 native members, dependency DEX, resources, Android identity and final input readback are verified.

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| Complete production JAR | 5,156,337 | `84fb73bc14148d15cafec98fe0c0ab5940562609835f0a68949177620e60dbb4` |
| Complete build result | 73,483 | `af13b4a403fcb12f3b7cd38b9f223e16e5b7ef22d313d4d75beada083a66de1e` |
| Source manifest | 224,847 | `9ea7e4fc02097cd4b73a52943b22c2449a69488116af7206b04f23f46104522e` |
| Unsigned APK | 48,009,855 | `be2e1679c7e696ff551fa14b6054dcad2413b45957148a4595890a23909818d9` |

The WindowState regression passes against this exact complete JAR. The HOME full-read regression passes 28 candidate cases and 50 assertions; the old 242 comparison passes its five expected baseline cases and 16 assertions, including the original refusal. The candidate handles saved standalone HOME history, HOME-only history without hidden roots, two HOME records sharing an absent display, and prior shared-fragment behavior. Negative cases cover both DM reads, missing lookups, owner/target collisions, user/display, fingerprints/tokens, attached Binder roots/children, current ATM/WM references, recorded evidence and deadlines. Six production class origins per mode are verified against their complete JAR. Only the test harness is compiled.

HOME result: 20,148 bytes, SHA-256 `305ee3c155db33c95d9ffabf9fe57919b41d9c41e7059b918c3ae3b2c84ba58b`. WindowState result: 10,575 bytes, SHA-256 `e46eedf34d70fecfabc7c94aaa811dfa8169f20dabd66b263e5ad5423d8ebe5e`.

## Validation boundary

Saved raw-snapshot tests use explicitly synthetic Binder, DisplayManager, target and clock inputs. They are HOST regressions, not current on-phone cleanup proof. Private phone captures, app data and signing credentials are not included here. Phone recovery and business tests remain pending for this source publication. The previous Calculator run remains failed: it reached launch but completed zero business observation/action rounds. Recovery of its scope does not convert that original run into a successful task.
