# Hepta 236 HOST diagnostic collector: reviewed source patch

This record publishes a narrow patch for the existing HOST consumer. The full
consumer is not part of this public package, and the patch is not a new executable
consumer or an Android source change. Apply it only to the exact baseline below.

**Publication status:** independently reviewed source only; not deployed or bound
to an execution. This record reports no phone operation, successful runtime
export, cleanup completion, release admission, or business acceptance. Existing
execution plans and recorded task results remain unchanged.

## Exact source identities

All hashes in this table are SHA-256 of complete file bytes.

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| [DIAGNOSTIC-COLLECTOR236.patch](DIAGNOSTIC-COLLECTOR236.patch) | 5,365 | `5512d173cad34651971ec0789a2d973637489226446f1a202525f4a88923a90e` |
| Baseline `general_monitor236.py` | 63,029 | `52dac6db6345a8d0034257f05a5b3c4e96191624985e9ed687248ac04d2fafbe` |
| Patched `general_monitor236.py` | 66,264 | `14a911a1da515f63fc897dc15fea7c9e97df0e44b428981905160bd24dadeb12` |
| Baseline 16-source manifest | 2,364 | `9cf993dbfc055335432eb0769f1016c92499268351e06ac6f03cb9d1719dc3a7` |
| Patched 16-source manifest | 2,364 | `52fa508469412346288c25763f57b2d6271b439c8f318c7b14ac38e8f74a5150` |
| Actual 236 `GeneralAppResource.java` producer | 36,348 | `4e183fe5c0eba6ae76855594f2296f896a38b9bdce27dd0f9fab736b1a9d030f` |

Exactly one of the 16 HOST source files changes; the other 15 remain byte-identical.
The public Android source snapshot remains the one published in commit
`885ee62e2861254af37b43e540522355e2233332`. This amendment changes no APK, product
source, model, runtime binary, or signing input.

## Diagnostic read boundary

The actual 236
[producer](../../release-sources/current/overlay/src/org/trillionnium/hepta/local/GeneralAppResource.java)
can emit three task-local diagnostic leaves:

- `CREATE-FAILURE.json`: a conditional create-failure record, read with a 32 KiB cap.
- `BROKER-DRAIN.json`: a final diagnostic drain record, read with a 32 KiB cap.
- `broker-output-stream.txt`: captured diagnostic output, inventory-only by default.

The output stream becomes readable only when the drain record matches the
already-bound task and generation, uses the exact schemas and fixed filename,
and declares diagnostic-only data with no cleanup proof. Its stream must be
opened, closed, synced, finished, and checked against the path identity after
writes, with no persistence or receipt failure. The declared limit is exactly
2 MiB; captured length and bytes written must agree within that limit. The
collected stream must then match both the declared byte count and SHA-256.
A missing, incomplete, malformed, or unbound drain record leaves the stream
inventory-only. Diagnostic EOF, overflow, and read-failure booleans remain
diagnostic facts; they do not establish successful cleanup.

The existing aggregate export cap remains 64 MiB. Cleanup keys and retained
cleanup claims remain inventory-only. The producer may finish draining after
the original task result, so these leaves do not rewrite that result.

## Static verification and limits

Independent local review verified the patch bytes and both 16-source manifests.
Only `allowed_private`, `task_inventory_entry`, and `export_task` change;
`diagnostic_stream_binding` is added. All other 29 existing definitions,
including `Reader`, current absence checks, release admission, and the original
terminal/cleanup path, retain identical source bytes and AST structure.

The original cleanup-unknown result remains cleanup-unknown. The patch adds no
cleanup-proof fallback, current-absence proof, freshness bypass, release
authority, or change to the original terminal state. The review involved source
reading, hashing, and AST comparison only; it did not execute the consumer or
perform a phone, fault, hang, or stress test.

This two-file record contains the exact patch and this restricted static note.
The complete HOST consumer and its private configuration, execution records,
and raw task data are not published here.
