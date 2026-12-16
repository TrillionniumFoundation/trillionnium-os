package org.trillionnium.hepta.local;

import java.util.*;

/** Explicit diagnostic navigation, not a city search or flight-result provider.
 * A proposal still needs the original model Attempt, complete Service census,
 * selected-node chain, owned profile/window and one serial-worker effect. */
final class NativeCtripCityProbe {
    static final String CAPTURE_PHASE="ctrip_city_probe_post_click_capture";
    private NativeCtripCityProbe(){}

    static final class Offer {
        final NativeAppGoal goal;
        final NativeAppEvidence.Installed installed;
        final NativeAppEvidence.Frame before;
        final NativeAppEvidence.Node node;
        final String purpose;
        private final Map<String,Object> form;
        private Offer(NativeAppGoal goal,NativeAppEvidence.Installed installed,
                NativeCtripFlightPage.Page page,NativeAppEvidence.Node node){
            this.goal=goal;this.installed=installed;before=page.frame;this.node=node;
            purpose=goal.ctripCityProbePurpose();form=NativeAppEvidence.immutableMap(page.form.evidence());
        }
        void requireDecision(NativeAppEvidence.Frame source,ActionDecision action){
            need(source==before&&action!=null&&action.toolChildOrigin==null
                    &&"click".equals(action.action)&&before.observationId.equals(action.observationId)
                    &&before.packageName.equals(action.packageName)&&node.id.equals(action.nodeId)
                    &&node.label.equals(action.nodeLabel),"same original model city-field proposal required");
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=NativeAppEvidence.map();
            out.put("schema","hepta.native-ctrip-city-probe-offer.v1");out.put("purpose",purpose);
            out.put("goal_sha256",goal.contractSha256);out.put("source",before.evidence());
            out.put("actual_form",form);out.put("city_field",node.fact("text"));
            out.put("model_choice_required",true);out.put("final_complete_census_and_node_chain_required",true);
            out.put("city_name_input_authorized",false);out.put("query_authorized",false);
            out.put("booking_or_payment_authorized",false);out.put("grants_service_dispatch",false);
            return NativeAppEvidence.immutableMap(out);
        }
    }
    static void requireInstallation(NativeAppGoal goal,NativeAppEvidence.Installed installed){
        need(goal!=null&&goal.ctripCityProbeRequested()&&installed!=null&&installed.profileTarget!=null
                &&installed.profileTarget.profile.userId==10&&installed.profileTarget.profile.serial==10L
                &&NativeCtripFlightPage.PACKAGE.equals(installed.packageName)
                &&installed.versionCode==NativeCtripFlightPage.VERSION_CODE&&installed.apkHashes.size()==1
                &&NativeCtripFlightPage.BASE_APK_SHA256.equals(installed.apkHashes.get("base")),
                "city diagnostic requires the original explicitly selected user10 Ctrip installation");
        goal.requireBinding(goal.immutableOwner,NativeCtripFlightPage.PACKAGE);
    }
    private static void source(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame frame){
        requireInstallation(goal,installed);
        need(frame!=null&&goal.ownerSha256.equals(frame.ownerSha)&&goal.packageName.equals(frame.packageName)
                &&frame.displayId>1&&frame.profileWindow!=null&&frame.metadataObserved&&frame.windowType==1
                &&frame.collectionComplete&&!frame.nodesTruncated,"complete owned city diagnostic source required");
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,frame.profileWindow);
        if(frame.capture!=null){
            need(frame.capture.nativeText()&&!frame.capture.inputHistory(),"original Ctrip text/form history required");
            Map<String,Object> binding=NativeAppEvidence.map();binding.put("native_goal_sha256",goal.contractSha256);
            frame.capture.requireBinding(binding);
        }else{
            need(ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)&&frame.pixelNativeCensus!=null,
                    "pixel city diagnostic needs its persisted complete original native census");
            Map<?,?> receipt=frame.pixelNativeCensus.completeReceipt();
            Map<?,?> binding=(Map<?,?>)receipt.get("binding");
            need(goal.contractSha256.equals(binding.get("native_goal_sha256"))
                    &&installed.apkSetSha256.equals(receipt.get("installed_set_sha256")),
                    "same goal and installation in actual pixel census required");
        }
    }
    static Offer offer(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeCtripFlightPage.Page page){
        if(goal==null||!goal.ctripCityProbeRequested()||page==null
                ||!NativeCtripFlightPage.FORM.equals(page.phase)||page.form==null)return null;
        source(goal,installed,page.frame);
        boolean departure=NativeActionSnapshotCheck.CITY_DEPARTURE.equals(goal.ctripCityProbePurpose());
        NativeAppEvidence.Node node=departure?page.form.from:page.form.to;
        String resource=NativeCtripFlightPage.PACKAGE+":id/"+(departure?"tv_depart_city":"tv_arrival_city");
        int count=0;for(NativeAppEvidence.Node n:page.frame.nodes)if(resource.equals(n.viewId))count++;
        need(count==1&&node!=null&&resource.equals(node.viewId)&&node.direct()&&page.frame.usable(node)
                &&node.enabled&&node.clickable&&!node.editable&&!node.password&&!node.scrollable
                &&"android.widget.TextView".equals(node.className)&&"android.widget.LinearLayout".equals(node.parentClass)
                &&node.description.isEmpty()&&!node.text.isEmpty()&&node.text.equals(node.label)
                &&Boolean.FALSE.equals(node.selected)&&Boolean.FALSE.equals(node.checkable)&&Boolean.FALSE.equals(node.checked)
                &&node.scrollDirections.isEmpty(),"unique actual visible enabled city field required");
        if(page.frame.capture!=null)page.frame.capture.requireFormHistoryTarget(node.path);
        return new Offer(goal,installed,page,node);
    }
    static Map<String,Object> capturedAfter(Offer offer,NativeAppEvidence.Frame after,long finished){
        need(offer!=null,"original city diagnostic proposal required");source(offer.goal,offer.installed,after);
        NativeAppEvidence.Frame before=offer.before;
        need(after!=before&&!after.observationId.equals(before.observationId)
                &&!after.sourceRecordSha.equals(before.sourceRecordSha)
                &&after.capture==null&&after.pixelNativeCensus!=null
                &&ObservationCaptureEvidence.PIXELS.equals(after.captureKind)&&NativeAppEvidence.sha(after.screenshotSha)
                &&after.capturedElapsedMs>finished
                &&before.taskId.equals(after.taskId)&&before.ownerSha.equals(after.ownerSha)
                &&before.targetSha.equals(after.targetSha)&&before.authorizationSha.equals(after.authorizationSha)
                &&before.selectionSha.equals(after.selectionSha)&&before.generation.equals(after.generation)
                &&before.displayId==after.displayId
                &&NativeAppEvidence.sameProfileOwner(before.profileWindow,after.profileWindow),
                "new complete pixel/census in the same owned task after the original click required");
        Map<String,Object> out=NativeAppEvidence.map();
        out.put("schema","hepta.native-ctrip-city-probe-observed.v1");
        out.put("original_offer",offer.evidence());out.put("fresh_frame",after.evidence());
        out.put("full_native_census",after.pixelNativeCensus.summary());
        out.put("original_action_finished_elapsed_ms",finished);
        out.put("city_picker_semantics_verified",false);out.put("city_selected",false);
        out.put("city_name_input_attempted",false);out.put("query_attempted",false);
        out.put("booking_or_payment_attempted",false);out.put("business_verified",false);
        out.put("further_input_authorized",false);
        return NativeAppEvidence.immutableMap(out);
    }
    private static void need(boolean value,String why){NativeAppEvidence.need(value,why);}
}
