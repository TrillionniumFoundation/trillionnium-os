# Policy-bound pending preservation component

This public component compares saved inventory declarations. It does not access a phone, authenticate original receipts, check freshness, execute an installer, or authorize recovery. Deployment policies, wrappers and operational receipts belong in private continuation evidence.

## API

`validate_policy(policy)` checks the explicit policy schema and field formats. A policy supplies serial, boot UUID, application UID, installed-artifact identity, task/generation, pending-journal digest, failed-result identity and historical-task identity. Format validation is not a source of trust. The caller must obtain and authenticate these values independently.

The pending-data entry points all require an explicit policy: `validate_inventory(value, policy)`, `validate_context(context, policy)`, `validate_pending_inventory(value, context, policy)`, and `compare_saved_pending(before, after, context, policy)`. There is no default device or task identity.

Complete inventories retain membership, ordinary file hashes, all nine metadata fields, symlink observations, models, settings, current-task files and historical recovery data. Known key/capability patterns remain metadata-only. This known-pattern rule is not a universal secret detector.

The physical-display parser and comparison are independent of deployment identities. They distinguish stable device IDs from task, focus and power presentation. Valid user navigation is retained as a delta; incomplete or contradictory projections and inconsistent quiet declarations are rejected. This does not prove any actual application can operate on a background display.

All comparison results unconditionally retain `data_only=true`. Original receipt verification, current phone verification, absence, freshness, install, recovery, business and action authority flags remain false, even when `comparison_passed=true`. Results echo identifiers from the supplied policy: operational results using real private policies must remain private.

## Synthetic tests

The test runner uses two entirely synthetic policies and synthetic metadata. It requires only the public module beside it, with no device originals or legacy installer files.

Run from this directory with a fresh output filename:

```sh
python -I -B test_pending_preservation239.py --output PENDING-PRESERVATION-PUBLIC-TESTS-new.json
```

The retained public receipt records 20 passing tests, zero failures and zero errors. Tests cover preservation, pending-file and owner protection, metadata/secret boundaries, complete physical projections, finite JSON parsing, explicit policy requirements, malformed policies and cross-policy rejection. Candidate and test hashes are recorded with relative filenames. This is HOST-only evidence, with zero real phone samples and no actual installer qualification.

The original pre-separation source review and execution records remain private. The public module retains their preservation and physical-observation logic while receiving operational identities through the explicit policy boundary.
