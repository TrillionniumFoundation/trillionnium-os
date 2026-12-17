package org.trillionnium.hepta.local;

import java.util.*;

/** Read-only source eligibility for one complete read discard.
 * This value is not a current observation, retry capability, NodeRef or action
 * permit. Only the Service's same private ActionWork/ActionGuard can consume it,
 * after a typed incomplete child read and inside the original action deadline.
 * No pixel capture is relabelled as AX, and no partial census is admitted. */
final class NativeCtripPixelFormRead {
    private NativeCtripPixelFormRead(){}

    static Map<String,Object> original(NativeAppEvidence.Frame frame,
            NativeActionSnapshotCheck.Snapshot source,NativeActionSnapshotCheck.Intent intent){
        need(frame!=null&&source!=null&&intent!=null
                &&frame.capture==null&&ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)
                &&NativeAppEvidence.sha(frame.screenshotSha)&&NativeAppEvidence.sha(frame.sourceRecordSha)
                &&frame.profileWindow!=null&&frame.metadataObserved&&frame.windowType==1
                &&frame.collectionComplete&&!frame.nodesTruncated,"original complete managed pixel frame required");
        need(NativeActionSnapshotCheck.YEAR.equals(intent.purpose)
                &&NativeActionSnapshotCheck.CTRIP.equals(intent.pkg)&&intent.pkg.equals(frame.packageName)
                &&intent.historySha==null&&intent.productQuery==null
                &&intent.identity.keySet().equals(NativeActionSnapshotCheck.PROFILE_AUTHORITY)
                &&source.env.keySet().equals(NativeActionSnapshotCheck.PROFILE_ENVELOPE),
                "same managed departure-year action required");
        for(String key:NativeActionSnapshotCheck.PROFILE_AUTHORITY)
            need(same(source.env.get(key),intent.identity.get(key)),"original action identity differs: "+key);
        Map<String,Object> expected=NativeAppEvidence.map();
        expected.put("task_id",frame.taskId);expected.put("owner_sha256",frame.ownerSha);
        expected.put("target_sha256",frame.targetSha);expected.put("authorization_sha256",frame.authorizationSha);
        expected.put("selection_sha256",frame.selectionSha);expected.put("origin_observation_id",frame.observationId);
        expected.put("background_generation",frame.generation);expected.put("package",frame.packageName);
        expected.putAll(NativeAppEvidence.profileActionIdentity(frame.profileWindow));
        expected.put("display_id",frame.displayId);expected.put("window_id",frame.windowId);
        expected.put("rotation",frame.rotation);expected.put("width",frame.width);expected.put("height",frame.height);
        expected.put("root_bounds",Arrays.asList(frame.left,frame.top,frame.right,frame.bottom));
        for(Map.Entry<String,Object> entry:expected.entrySet())
            need(same(source.env.get(entry.getKey()),entry.getValue()),"original pixel/census identity differs: "+entry.getKey());
        long sourceAt=((Number)source.env.get("captured_elapsed_ms")).longValue();
        need(sourceAt<=frame.capturedElapsedMs&&frame.capturedElapsedMs<=intent.started,
                "original source/capture/action order differs");
        NativeAppEvidence.Node target=frame.byId.get(intent.node);
        need(target!=null&&frame.usable(target)&&target.clickable&&!target.editable
                &&intent.path.equals(target.path)&&intent.label.equals(target.label),
                "same original model-selected retained date target required");
        NativeActionSnapshotCheck.Node raw=source.node(intent.path);int dateControls=0;
        for(NativeActionSnapshotCheck.Node row:source.nodes.values())
            if((NativeActionSnapshotCheck.CP+"tv_depart_date").equals(row.view))dateControls++;
        need(dateControls==1&&(NativeActionSnapshotCheck.CP+"tv_depart_date").equals(raw.view)&&raw.click()
                &&intent.label.equals(raw.label)&&intent.refSha256.equals(raw.v.get("ref_signature_sha256")),
                "same unique complete original date control/reference required");
        need(raw.pkg.equals(target.packageName)&&raw.cls.equals(target.className)&&raw.view.equals(target.viewId)
                &&raw.text.equals(target.text)&&raw.desc.equals(target.description)&&raw.parent.equals(target.parentClass)
                &&raw.bounds.equals(Arrays.asList(target.left,target.top,target.right,target.bottom))
                &&same(raw.v.get("enabled"),target.enabled)&&same(raw.v.get("password"),target.password)
                &&same(raw.v.get("clickable"),target.clickable)&&same(raw.v.get("editable"),target.editable)
                &&same(raw.v.get("scrollable"),target.scrollable)&&same(raw.v.get("selected"),target.selected)
                &&same(raw.v.get("checkable"),target.checkable)&&same(raw.v.get("checked"),target.checked),
                "complete original date control differs from retained frame");
        // Self-classification proves only the historical source's complete FORM
        // roles. It does not prove a fresh second census or stable current pixels.
        Map<String,Object> form=NativeCtripFormObservation.compare(source,source);
        Map<String,Object> out=NativeAppEvidence.map();
        out.put("schema","hepta.ctrip-pixel-form-read-source.v1");
        out.put("original_frame_sha256",NativeAppEvidence.fingerprint(frame.evidence()));
        out.put("original_phone_observation_record_sha256",frame.sourceRecordSha);
        out.put("original_png_sha256",frame.screenshotSha);out.put("original_observation_id",frame.observationId);
        out.put("original_captured_elapsed_ms",frame.capturedElapsedMs);out.put("original_census_sha256",source.sha);
        out.put("historical_form_classification_sha256",NativeAppEvidence.fingerprint(form));
        out.put("purpose",intent.purpose);out.put("model_run_id",intent.run);out.put("action_sha256",intent.actionSha);
        out.put("original_path",intent.path);out.put("original_reference_sha256",intent.refSha256);
        out.put("original_action_issued_elapsed_ms",intent.started);out.put("original_action_deadline_elapsed_ms",intent.deadline);
        out.put("complete_original_census_required",true);out.put("same_private_attempt_required",true);
        out.put("fresh_complete_census_and_original_reference_required",true);
        out.put("source_is_current_claimed",false);out.put("pixels_relabelled_as_ax",false);
        out.put("grants_retry_authority",false);out.put("grants_action_authority",false);out.put("business_completion_verified",false);
        return NativeAppEvidence.immutableMap(out);
    }
    private static boolean same(Object a,Object b){
        return NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b));
    }
    private static void need(boolean value,String reason){if(!value)throw new IllegalArgumentException(reason);}
}
