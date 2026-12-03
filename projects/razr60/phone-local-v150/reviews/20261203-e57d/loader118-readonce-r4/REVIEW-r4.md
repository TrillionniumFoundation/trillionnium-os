# Complete-read replay for the 118 HOST loader

This is an independent HOST export. It leaves the original sealed 118 recovery,
ordinary actor, Phone methods, UI input methods, 120-second reviewed-frame limit,
and 900-second virtual-display lifetime unchanged. It does not authorize a phone
operation. The complete source derivation restores the original modules byte
for byte after removing the documented wrapper and metadata seams.

## Change

The original pure historical `verify_request` executes once in each interpreter.
Subsequent identical, type-sensitive requests can reuse its deep-copied proof
only after re-reading every recorded file in full, recomputing SHA256, checking
held-descriptor and path identities, comparing complete directory membership,
and replaying every observed filesystem predicate. A new process starts fresh.
There is no persistent validation cache, live phone cache, or stat-only shortcut.

The observer is active only during the pure historical verifier. Failed reads
and audit failures are latched even when the original verifier catches an
exception. Stat-only absence, symlinks, hard links, hidden directory members,
request type changes, and caller mutation of returned proofs are covered. The
Python monitoring slot is released only while it remains owned by this helper;
a foreign owner is preserved and causes refusal. Importlib stat calls are also
covered. The original verifier does not use access time, so rereading evidence
does not invalidate itself solely by updating atime.

## Actual validation

The final helper is 23,163 bytes with SHA256
`85a18133c4cdec6f9ea3d162fec38c4ff063fd7b07d2029d0512c020dd26f54e`.
All 25 focused HOST cases passed under the actual Python 3.14 host. The actual
complete parent replay retained the original proof, embedded exactly these
helper bytes, restored monitoring slots, and made zero Phone constructor calls
or device operations. The first intermediate exports and failed fixtures are
retained; only the r4 export is used by the final bridge.

The original profiling run measured 97.168 seconds to load the parent and
21.663 seconds for its extra installation verification. The final r4 profiling
run measured 60.550 and 6.004 seconds respectively. These profiling measurements
are distinct from the final unprofiled root bridge: its complete parent,
business export, and original installation verification took 48.079 seconds.
The final root bridge ran no main function, constructed no Phone object, and
reported equal complete parent and business proofs.

Each later verification in that final bridge still read and hashed
1,687,685,122 bytes from 25,731 files, compared 373 directories and replayed
110,506 filesystem predicates. Its first verification took 21.240 seconds;
six later checks took approximately 3.14–3.19 seconds each. The original frame
deadline was not extended. These are HOST preparation measurements, not model
inference speed or proof that a subsequent phone task completed.

## Evidence and scope

`CACHE-DELIVERY-r4.json` identifies each complete source, raw focused test result,
the full source inverse, parent replay, final bridge proof, and remote audit.
The 60 MB original full-read audit stays at its original HOST path with its full
byte count and SHA256. The review ZIP contains source and pure HOST test evidence;
it does not copy phone archives, snapshots of the historical private evidence,
models, keys, or native binaries. Bound exported modules and phone-state-related
proofs remain referenced by their original complete hashes.

The parent and business exports are complete. Fresh phone admission, live task
ownership, and ordinary task execution remain the responsibility of the original
actor and its original live checks on every actual invocation.
