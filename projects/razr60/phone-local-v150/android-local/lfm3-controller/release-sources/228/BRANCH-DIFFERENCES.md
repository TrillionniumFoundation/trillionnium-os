# Retained-recent branch differences

This comparison is against exact e29d54c084582ceb37a895d3c01f6e7a2e00d478.
It is not an equivalence test or a claim that either implementation is
globally stronger. The actual 228 source is preserved separately so existing
public functionality is not silently removed.

## Public shape and same-read context

The public PublicRetiredRecentShape recognizes narrowly specified removed
empty TaskFragment and user0 secondary-HOME Recent rows. It joins task IDs,
tokens, user/UID/package, display, fragment headers and current Activities
before the complete Binder/DM/WM proof is admitted. A retained ProcessRecord
is not treated as evidence that its process is currently alive.

That shape is propagated through dormant, owned, retained and detached paths.
PublicDormantRecentRead obtains Activities before provisional parsing where
required and reuses the same parsed tree. PublicProfileRecentHistory carries
RetainedParser, currentRetainedRead and the exact census, ownership objects,
attached-task set, foreign read, clock, thread and deadline. ProfileOwnedTask
propagates the matching live/context and clock inputs.

Actual228 has no PublicRetiredRecentShape class in its 378-source compile set
and no references to it in those 378 files. It uses provisional retired
fragment/HOME candidates, typed current reads, requireRetiredResolved and
Snapshot.physicalCensus instead. The actual path retains checks, but it is not
a demonstrated equivalent or superset of the public branch's behavior.

Keeping the old helper in a globbed actual 228 build would mix incompatible
source sets: it calls ProfileTaskFragments signatures removed in the actual
implementation. The explicit 378-source list excludes it while leaving the
public file and its related implementation unchanged.

## Evidence-format boundary

For some retained-foreign cases, the public history writes raw_codec,
raw_deflate_base64, fragment_activity_read and foreign_retained_read instead
of raw_text, and reads them through rawEvidence. The corresponding actual 228
history path reads raw_text. Those formats are not claimed interchangeable.

The public foreign-observation identity retains a separate secondary-home
identity. The actual path incorporates secondary-home fingerprints into the
retained identity and can emit detached_secondary_home_task_ids. The
actual wire/receipt green tests are evidence for their specified JAR/cases,
not proof that every record from the other branch can be imported unchanged.

## Dependencies beyond the eleven latest patches

The actual overlay also needs the changed BackgroundDisplayBroker,
ProfileOwnedTask, ProfileTaskFragments, PublicDormantRecentRead,
PublicOwnGroupPhysicalFence, PublicOwnGroupPhysicalReader,
PublicProfileBusinessRecoveryMain, PublicProfileRecentHistory,
PublicProfileRecoveryMain, PublicRetiredForeignObservation and
LocalModelImportFile. Publishing only the eleven latest patch files would
leave these eleven existing Java dependencies on a different implementation.

The import change replaces hard-link publication with the small
model-import-publication.c JNI bridge. It uses checked descriptor/path
identity and renameat2(RENAME_NOREPLACE), then checks single-link identity and
durability. A future public recipe needs its native member as a qualified
input or a real reproducible build; changing the Java alone is incomplete.

Future integration of the public retained-recent extensions into the actual
product is a separate change with a new source/class identity and its own
validation. This source snapshot does not perform that integration, rewrite
historical 226 evidence, or claim one APK already has both implementations.
