# Xiaomi167 pending-read projection fix

Original task b9cd1b5d759e4598af8a3f3b9bb3bbd4 failed before model step 8. The accepted step-7 buy-preview click had completed exactly once. Two independent full confirmation reads (146 raw / 41 retained each) arrived within the original effectFinished + 13 s deadline. Their image bytes were equal but their observation IDs and ownership proofs were different. The cached transition still ended at the first read. Controller.prompt correctly refused to label that old after-snapshot current.

The only production change saves the pre-pending PhoneObservation reference and clears lastTransition if a successful await returns another object. History and lastModelDecision remain. Same-object and exception paths retain their original behavior. No input, owner, currentness, forCurrent, final confirmation or time limit is changed.

## Qualification scope

The new runner pins all 127 original files and rehydrates both complete frames/census receipts/PNGs/owner/selection plus the actual SKU. It restores the closed original effect and two observed reads in the real protocol, then invokes the actual private Controller.prompt. Frozen167 reproduces the exact exception; the candidate produces a current prompt with the old projection absent, all history and the last dispatched model decision retained, no input targets, and missing-address/ready_to_submit=false disclosure. Six history rows are byte-archived; the seventh is explicitly reconstructed by the production serializer from pinned actual action/before/after records, never described as a separately archived row.

The actual complete-JAR runTask bytecode is checked for the exact reference comparison, same-object branch, conditional null store and the same slot consumed by real prompt calls. This is bytecode coupling plus actual prompt execution, not execution of the Android runTask platform loop. Session state restoration is explicit; it grants no live action authority. No new model done or third phone read exists in this historical task, and this qualification cannot claim phone task success.

The existing unchanged 18-case Session gate from commit 31ef293fde7dacf4fae4d34d1e3d63cab1aed0d7 is additionally run on the complete candidate JAR for foreign/repeated/backward/expired/malformed/cancelled pending observations and slow I/O boundaries. Its original166 empty frame and original164 confirmation source plus authored continuation limitations remain intact. The final full harness runs that gate separately rather than duplicating it in this new group.

This particular167 phone task did not exercise the empty-wait branch: its first post-click frame was already complete. Neither the historical failed result nor any original file is rewritten. All qualification is host-only, with no inference or phone operations.
