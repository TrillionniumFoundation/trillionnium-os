# Actual190 permission-exit recovery

Only RetainedPreparationPermissionExitOrigin changes. Causal mismatch/failure/surface/cleanup ordering replaces millisecond equality; the 1400 ms cleanup interval, lease, identity and no-authority checks remain. Only v3 historical custody gains the existing live-only route. Every complete live-only Request still constructs RetainedLiveRecovery's private Scope from the claim, prior full Request, archive and authenticated-client receipt before independent fresh validation.

## Tests

Candidate: 78 cases / 236 assertions (39/167 original Request; 39/69 preserved live continuation). Baselines: 5/34. Only one production class differs; 1462 classes remain identical. No production class shadows, Android ports, Unsafe or device calls.

The 11 actual originals and captured Recents/Activities/parsed census are unchanged. Descriptor/controller/peer/cleanup-attempt/clock and hypothetical post-retirement broker/root/display absence are explicitly HOST fixtures. Production requireReply, private Scope binding, Recents serialization and full fresh validation execute. This proves no current phone absence. Old cleanup UNKNOWN and three historical target records stay unchanged.

Negative tests reject missing/mutated claims and archives, non-root peer, replay, late/extended 10-second intervals, history changes, live broker/root/display, revived protected IDs, physical changes, same-App admission and false full cleanup. r1's new negative fixture lacked the terminal newline; r3 used the raw-only factory without Activities context. Both failures remain preserved. r4 uses proper original framing/context; no historical fixture or production guard was loosened for tests.

## Complete-JAR replay

Use run_host.py --compiled-app FINAL_JAR and a fresh --out. Keep frozen complete190 --baseline-app and host-exec-r2/candidate-overlay.jar as --pre-live-app. Full paths and read-only bwrap command are in /home/qq/hepta-razr-803165-20261210/recovery-permission-exit191-r1/host-exec-r4/HOST-ARGV.json. Preserve the locked JDK/JSON/Android dependencies and original input flags. RESULT.json provides passed, per-run hashes and postguards.

The unchanged separate PublicProfileRetainedPreparationCleanupMain may exit 70 / PREPARATION_ENTRY_CLEANUP_ATTEMPT_UNCONFIRMED after persisting a valid preserved-history v3 reply because its tail requires full absence. It was not executed by these tests. Preserve its result, never replay it, and require the ordinary live-only fresh checks.
