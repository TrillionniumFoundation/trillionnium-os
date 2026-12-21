package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Controller-only binding between Sico's wire format and the unchanged native
 * action policy. The transport grammar is passed all the way to native receipts. */
final class SicoGuiBinding {
    final DecisionGrammar policy,transport;
    final SicoGuiProtocol protocol;
    private final String screenSha256,backgroundGeneration;
    private final String observationCaptureKind;
    private final boolean pixelNativeCensusPresent;
    private final int displayId,windowId;

    static SicoGuiBinding create(LocalRuntimeConfig config,PhoneObservation frame,
            DecisionGrammar policy,Set<String> clicks,Set<String> edits,NativeAppDomain nativeDomain){
        if(config==null||config.profile!=ModelProfile.SICO_GUI_4B||frame==null||policy==null
                ||nativeDomain==null||policy.authorization==null||frame.backgroundGeneration==null
                ||frame.windowMetadata==null||frame.windowMetadata.displayId==null
                // This razr has physical displays 0 and 1. Existing live-session
                // checks additionally require the exact currently owned VD.
                ||frame.windowMetadata.displayId.intValue()<=1||frame.capture!=null
                ||!ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)||frame.screenshot==null
                ||frame.screenshotSha256==null||!frame.screenshotSha256.matches("[0-9a-f]{64}")
                ||!frame.id.equals(policy.observationId)||!frame.packageName.equals(policy.currentPackage)
                ||!frame.id.equals(nativeDomain.frame.observationId)
                ||!frame.packageName.equals(nativeDomain.frame.packageName)
                ||!frame.screenshotSha256.equals(nativeDomain.frame.screenshotSha)
                ||!frame.backgroundGeneration.equals(nativeDomain.frame.generation)
                ||frame.windowMetadata.displayId.intValue()!=nativeDomain.frame.displayId
                ||frame.windowId!=nativeDomain.frame.windowId||frame.rotation!=nativeDomain.frame.rotation
                ||frame.width!=nativeDomain.frame.width||frame.height!=nativeDomain.frame.height
                ||!(ActionDecision.IME_ACTION_SCHEMA.equals(policy.schema)
                    ||ActionDecision.FIXED_INTENT_ACTION_SCHEMA.equals(policy.schema)))
            throw new IllegalArgumentException("Sico requires the actual background native pixel frame and original policy");
        return new SicoGuiBinding(frame,policy,clicks,edits,nativeDomain);
    }
    private SicoGuiBinding(PhoneObservation frame,DecisionGrammar policy,Set<String> clicks,
            Set<String> edits,NativeAppDomain nativeDomain){
        this.policy=policy;screenSha256=frame.screenshotSha256;backgroundGeneration=frame.backgroundGeneration;
        observationCaptureKind=frame.captureKind;pixelNativeCensusPresent=frame.pixelNativeCensus!=null;
        displayId=frame.windowMetadata.displayId.intValue();windowId=frame.windowId;
        List<SicoGuiProtocol.Node> nodes=new ArrayList<SicoGuiProtocol.Node>();
        for(PhoneObservation.Node n:frame.nodes)if(policy.targets.labels.containsKey(n.id)){
            nodes.add(new SicoGuiProtocol.Node(n.id,policy.targets.labels.get(n.id),n.bounds.left,n.bounds.top,
                    n.bounds.right,n.bounds.bottom,n.enabled,n.editable,n.focused,n.password));
        }
        Map<String,String> literalEdits=new TreeMap<String,String>();
        for(String id:edits){
            if(!nativeDomain.editValues.containsKey(id))throw new IllegalArgumentException("same native literal edit required");
            literalEdits.put(id,nativeDomain.editValues.get(id));
        }
        protocol=SicoGuiProtocol.create(policy.targets,frame.width,frame.height,frame.rotation,nodes,
                clicks,literalEdits,policy.scrollDirections,policy.submitNodes,
                new TreeSet<String>(policy.actions),policy.doneStatuses);
        // Copies the exact typed authority objects; changes the wire format only.
        transport=policy.forSicoTransport(this);
    }
    static final class Decoded {
        final ActionDecision action;
        final Map<String,Object> evidence;
        Decoded(ActionDecision action,Map<String,Object> evidence){this.action=action;this.evidence=evidence;}
    }
    Decoded decode(String raw)throws ActionDecision.InvalidActionException{
        final SicoGuiProtocol.Decoded mapped;
        try{mapped=protocol.decode(raw);}
        catch(IllegalArgumentException refused){throw new ActionDecision.InvalidActionException(refused.getMessage());}
        ActionDecision action=ActionDecision.parse(mapped.mappedJson,policy.schema);
        if(!policy.observationId.equals(action.observationId)||!policy.currentPackage.equals(action.packageName)
                ||action.x!=-1||action.y!=-1)
            throw new ActionDecision.InvalidActionException("Sico mapping must retain the original node policy and observation");
        Map<String,Object> evidence=evidence();
        evidence.put("native_action_type",mapped.nativeAction);
        evidence.put("raw_model_text_sha256",MobiMindContract.sha(raw.getBytes(StandardCharsets.UTF_8)));
        evidence.put("mapped_policy_json",mapped.mappedJson);
        evidence.put("mapped_policy_json_sha256",MobiMindContract.sha(mapped.mappedJson.getBytes(StandardCharsets.UTF_8)));
        evidence.put("post_parse_policy_validation_still_required",true);
        evidence.put("model_success_is_business_verification",false);
        return new Decoded(action,evidence);
    }
    Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SicoGuiProtocol.SCHEMA);
        out.put("policy_schema",policy.schema);out.put("policy_grammar_sha256",policy.sha256);
        out.put("transport_schema",transport.schema);out.put("transport_grammar_sha256",transport.sha256);
        out.put("native_request_and_result_grammar_sha256_expected",transport.sha256);
        out.put("native_receipt_validation_required",true);out.put("observation_id",policy.observationId);
        out.put("target_labels_sha256",policy.targets.sha256);out.put("screen_sha256",screenSha256);
        out.put("observation_capture_kind",observationCaptureKind);
        out.put("native_text_or_history_capture",false);out.put("capture_field_is_null",true);
        out.put("pixel_native_census_companion_present",pixelNativeCensusPresent);
        out.put("capture_field_semantics","non-null denotes native text/history without screenshot; actual pixels use null");
        out.put("background_generation",backgroundGeneration);out.put("display_id",displayId);out.put("window_id",windowId);
        out.put("image_width",protocol.width);out.put("image_height",protocol.height);out.put("rotation",protocol.rotation);
        out.put("additional_crop_or_rotation",false);out.put("normalization_collision_policy","omit all colliding targets");
        out.put("omitted_click_ids",new ArrayList<String>(protocol.omittedClickIds));
        out.put("native_coordinate_dispatch",false);out.put("thinking_enabled",false);
        out.put("official_sico_evaluation_configuration_reproduced",false);
        return out;
    }
}
