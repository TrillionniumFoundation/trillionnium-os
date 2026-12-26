# Ordinary Main VD omitted-recents candidate

Status: source review only. This isolated candidate targets a possible 630 successor. It has not been compiled, replayed against the complete production JAR, signed, installed, or tested on the phone. The published current629 source and its failed Notally result remain unchanged.

## Problem and narrow change

The existing physical census parser supports a complete BackgroundControlActivity row, or a personal MainActivity row on display 0 or 1, when the framework omits the entire Visible recents section. It rejects the otherwise complete ordinary MainActivity virtual-display row. This can prevent a later owned-background observation or recovery census from finishing.

The candidate adds one presentation-only branch in omittedVisibleRow. It requires a virtual display, the existing exact controller affinity and MainActivity components, original 0x18800000 flags, user 0 and UID 10481, root equal to task, one matching ActivityRecord, and autoRemoveRecents=true / isPersistable=false / activityType=1. It shares the existing maximum-one-controller counter with BackgroundControlActivity. It does not remove the row or its facts, synthesize Visible membership, establish attachment or absence, grant ownership/input authority, or extend any deadline.

## Source review

The complete 163,765-byte parent was read from immutable commit efd4ad0a0a1e5b26942428a30363acc4a836230b. Applying the exact 2,301-byte patch produced the 164,396-byte candidate and matched the author's full SHA-256. The surrounding parser and the original single-controller call site were reviewed. All other parent bytes are retained. Exact file pins are in CANDIDATE-STATUS.json.

## Verification still required

The existing full parser must be replayed with the complete original captures and targeted rejecting variants before integration. The original capture bytes remain in their authorized evidence store and were not available through the healthy Git channel at this checkpoint. No projected row has been reconstructed or published as an original fixture. Static source review is not a parser test result or a phone recovery result.

Integration must retain the full installed baseline and separately reviewed Moto receipt and JD prompt candidates. This directory does not merge the independent one-line GeneralAppObservation proposal, change current629, or implement a HOST recovery controller. Any recovery must still use the existing exact-task App UI and its original cleanup/absence checks; publishing this candidate does not authorize a recovery operation.
