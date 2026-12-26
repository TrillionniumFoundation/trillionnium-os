# Ordinary Main VD omitted-recents candidate

Status: this exact leaf has now been integrated into the complete 630 source, built and qualified on the actual complete 630 JAR (78 cases / 716 assertions). The integrated 630 APK is signed, but installation and phone acceptance remain pending. The published current 629 source and its original failed Notally result remain unchanged. [Complete 630 build, signing and qualification facts](../production630-prepared-r1/BUILD-SIGN-QUALIFICATION.json)

## Problem and narrow change

The existing physical census parser supports a complete BackgroundControlActivity row, or a personal MainActivity row on display 0 or 1, when the framework omits the entire Visible recents section. It rejects the otherwise complete ordinary MainActivity virtual-display row. This can prevent a later owned-background observation or recovery census from finishing.

The candidate adds one presentation-only branch in omittedVisibleRow. It requires a virtual display, the existing exact controller affinity and MainActivity components, original 0x18800000 flags, user 0 and UID 10481, root equal to task, one matching ActivityRecord, and autoRemoveRecents=true / isPersistable=false / activityType=1. It shares the existing maximum-one-controller counter with BackgroundControlActivity. It does not remove the row or its facts, synthesize Visible membership, establish attachment or absence, grant ownership/input authority, or extend any deadline.

## Source review

The complete 163,765-byte parent was read from immutable commit efd4ad0a0a1e5b26942428a30363acc4a836230b. Applying the exact 2,301-byte patch produced the 164,396-byte candidate and matched the author's full SHA-256. The surrounding parser and the original single-controller call site were reviewed. All other parent bytes are retained. Exact file pins are in CANDIDATE-STATUS.json.

## Verification and evidence boundaries

The original source-only checkpoint is retained in CANDIDATE-STATUS.json. After HOST access recovered, the complete original captures and targeted rejecting variants were replayed, first against the original 629 baseline and the isolated leaf, then against the actual full 630 JAR. The full630 result is 78 cases / 716 assertions with production classes loaded from that complete JAR and no overlay. The original capture bytes remain in the authorized evidence store; no projected row has been reconstructed or published as an original fixture. These HOST parser results establish no current absence, Android ownership, input authority or phone business success.

The separate public CI run 51879987385 failed during baseline compilation because its classpath omitted Android API signatures for android.os.SystemClock (three compiler errors). No baseline or candidate fixture replay ran in that failed CI. The corrected runner adds the official Google API36 revision2 archive and verifies its complete SHA-256 and android.jar member; that member is byte-identical to the production compiler input. The authored fixture corpus and production sources are unchanged. A later CI result must be read independently; the private complete-JAR pass does not relabel the failed public run. See CI-ANDROID-API.json.

The separate integrated630 source retains the complete629 baseline and includes the separately reviewed Moto receipt and JD prompt changes. This directory does not merge the independent one-line GeneralAppObservation proposal, change current 629, or implement a HOST recovery controller. Any recovery must still use the existing exact-task App UI and its original cleanup/absence checks; publishing this candidate does not authorize a recovery operation.
