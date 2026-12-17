# Retained background cleanup recovery

This change preserves the original failed task and cleanup request and adds a distinct way to finish an empty owned virtual display. It is based on controller revision 9bc6b38f68a8d8ef071d729e772dc2d3057e6b3a.

## Behavior

The original `cleanup_retained_profile` request remains single-use. The broker now keeps its cleanup-only socket available after that attempt has finished with failure. It accepts the different `finalize_retained_empty_display` operation only when the request names that exact failed predecessor, authenticates the original nonce commitment, App UID, generation, task, profile and display scope, and is within a fresh bounded cleanup interval.

Finalization establishes two complete current observations of the retained original root and leaf. The leaf must be absent from both the full live task graph and recent tasks. The original organizer root must be unique and empty. The broker must still own the original destroy-content VirtualDisplay handle, with business admission retired and no launch/input/create in flight. The only effect is one release of that original display handle. It never removes a leaf, deletes a root by ID, clears recent history, launches an app or sends input.

Two post-release samples establish current task/display absence. The returned proof is bound to the same in-memory owner and can end live broker custody. It does not change the original business result, cleanupKnown/identityUnknown flags, old cleanup receipt or original recent history. An uncertain effect cannot be replayed. The App still runs the independent full-absence checker before reconciling its lease and still requires the ordinary interruption acknowledgement flow.

New background generations explicitly advertise the finalization capability in their journal. The existing cleanup button may send the new operation when an original cleanup claim already exists. It writes a separate durable claim and request/receipt directory and never resends either claimed operation. Old generations without that capability continue through their existing recovery path; installing this code cannot upgrade a running old broker process.

The original retained cleanup also recognizes the strictly bounded asynchronous transition after its own removeLeaf call actually returned: an unchanged retained leaf token can briefly have zero activities or a global census can precede empty child enumeration. Those observations are discarded completely and reread within the original deadline. They never authorize another effect, become history evidence or relax ordinary live-leaf validation.

## Host validation

The complete production Java application was compiled (296 sources). The tests use that production JAR; Android framework IO is represented by explicit fixtures, and the runner rejects any test class that shadows a production class.

The suite passed 141 cases:
- 30 new retained cleanup, finalization, protocol authentication and custody cases.
- 44 controller-window/display binding cases.
- 29 physical-display exclusion cases.
- 38 existing finishing-recent cases.

New cases cover returned empty TaskInfo, global/children read skew, original deadline expiry, absent/foreign/changed task identities, retained recent tasks, display policy loss, stale observations, uncertain release, exactly-once effects, predecessor authentication, legacy opcode exclusion, private nonce omission and unchanged failed receipts.

This is host evidence. It does not claim Android lifecycle or device-level qualification of the new finalization operation.

Run `tests/retained-empty-display/run_host.py` with the full compiled App JAR and explicit JDK 17, Android 36 and JSON JAR paths. The runner creates a new result directory and performs no phone operations.
