package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** The original complete publication census C, kept beside the immutable A/B
 * receipt. This value grants neither observation freshness nor input authority.
 * The Service still performs its existing window, event and transfer checks.
 */
final class NativeAxPublicationCensus implements AutoCloseable {
    /** A create-only, same-app private file. The Android implementation owns its
     * descriptor/inode before writing; a failed write cannot delete another file. */
    interface Storage { OwnedFile create(String leaf) throws Exception; }
    interface OwnedFile {
        void write(byte[] value) throws Exception;
        byte[] read(int maximum) throws Exception;
        void unchanged() throws Exception;
        void discard() throws Exception;
    }

    private final ObservationCaptureEvidence checked;
    private final byte[] raw;
    private final String leaf, sha;
    private OwnedFile file;
    private boolean attempted, readBack, published, closed;
    private IllegalStateException cleanupFailure;

    NativeAxPublicationCensus(ObservationCaptureEvidence original, Map<String,Object> census,
            Map<String,Object> start, Map<String,Object> completed, long originalPersistedAt,
            long completeEndpoint) {
        need(original != null && !original.publicationRechecked(), "one original A/B capture required");
        // The unchanged SDK check compares every node, window, identity and owner
        // and preserves the original observation/capture/deadline clocks.
        Map<String,Object> frozen = ObservationCaptureEvidence.freezeMap(census);
        checked = original.withPublicationRecheck(frozen, start, completed, originalPersistedAt, completeEndpoint);
        raw = ObservationCaptureEvidence.canonicalBytes(frozen);
        sha = ObservationCaptureEvidence.hash(raw);
        Object proofValue = checked.evidence().get("publication_recheck");
        need(proofValue instanceof Map, "original publication proof required");
        Map<?,?> proof = (Map<?,?>) proofValue;
        Object id = proof.get("original_observation_id");
        need(id instanceof String && ((String) id).matches("[0-9a-f]{32}")
                && sha.equals(proof.get("complete_census_sha256"))
                && original.receiptSha256.equals(proof.get("original_receipt_sha256")),
                "complete C bytes must match the actual A/B publication proof");
        leaf = id + "-native-ax-publication-census.json";
    }

    void persist(Storage storage) throws Exception {
        need(storage != null && !attempted && !closed && file == null, "one create-only C persistence attempt required");
        attempted = true;
        try {
            file = storage.create(leaf);
            need(file != null, "owned C file required");
            file.write(raw.clone());
            byte[] actual = file.read(ObservationCaptureEvidence.MAX_RECEIPT_BYTES);
            need(actual != null && Arrays.equals(raw, actual) && sha.equals(ObservationCaptureEvidence.hash(actual)),
                    "original complete C bytes changed during private persistence");
            file.unchanged();
            readBack = true;
        } catch (Exception | Error failure) {
            try { close(); } catch (RuntimeException cleanup) { failure.addSuppressed(cleanup); }
            throw failure;
        }
    }

    ObservationCaptureEvidence capture() {
        need(readBack && !closed, "read-back C is required before publication");
        return checked;
    }

    void requireUnchanged() throws Exception {
        need(readBack && !closed && !published && file != null, "same unpublished C file required");
        file.unchanged();
    }

    /** Called only at the original Service transfer point. No I/O occurs after
     * the final event watermark was checked on the main thread. */
    void publish() {
        need(readBack && !closed && !published && file != null, "one original C transfer required");
        published = true;
    }

    Map<String,Object> evidence() {
        need(readBack && !closed, "original read-back C evidence required");
        Map<String,Object> value = new TreeMap<String,Object>();
        value.put("schema", "hepta.native-ax-publication-census-file.v1");
        value.put("file", leaf); value.put("bytes", raw.length);
        value.put("source_complete_census_sha256", sha); value.put("readback_sha256", sha);
        value.put("canonical_original_census", true); value.put("create_only", true);
        value.put("original_ab_receipt_rewritten", false); value.put("capture_clock_refreshed", false);
        value.put("grants_action_authority", false); value.put("business_completion_verified", false);
        return ObservationCaptureEvidence.freezeMap(value);
    }

    @Override public void close() {
        if (closed) { if (cleanupFailure != null) throw cleanupFailure; return; }
        closed = true;
        if (file != null && !published) {
            try { file.discard(); }
            catch (Exception failure) {
                cleanupFailure = new IllegalStateException("unpublished owned C cleanup failed", failure);
                throw cleanupFailure;
            }
        }
    }

    private static void need(boolean value, String why) {
        if (!value) throw new IllegalArgumentException(why);
    }
}
