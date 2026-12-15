# Pending-update observation adapter

`collect()` connects the frozen 238 read-only request/frame/inventory code to the explicit R3 policy. It brackets full inventory hashing and metadata recheck with all five protected file reads, observes the interruption latch, and rejects other pending markers. Capability secrets remain metadata-only. The original 238 receipt stays unchanged; a separate DTO records its origin.

The updater must call `compare_collections()` after post-update collection. This reopens immutable originals and compares all entries, contents, links and nine metadata fields. Collection alone cannot establish cross-update preservation.

The 13 HOST cases use synthetic transport, package identity and locks with actual original request/frame/inventory implementations. Subprocess and network execution are prohibited. They are not device acceptance. Earlier 12-case runs are retained history, not extra distinct cases. The independent review did not rerun tests.

Run `python -I -B test_pending_snapshot.py --original-source /private/verified-installer.py --component ../pending-preservation-r3/pending_preservation239.py --fixture ../pending-preservation-r3/test_pending_preservation239.py --output /private/new-result.json`. All three input identities are pinned. Keep the device-bound original installer private. Output is create-only; temporary fixtures are cleaned automatically.

The caller still must bind the signed full product, current package, canonical mutex, fresh resource checker, single-install claim and dispatch deadline. This module does not install, recover, retire a journal, operate UI or grant action authority. Failed and unknown reads never retry automatically.
