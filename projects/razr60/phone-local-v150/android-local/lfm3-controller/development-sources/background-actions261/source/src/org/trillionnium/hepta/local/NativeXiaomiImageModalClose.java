package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A bounded candidate for the VLM to inspect in this exact pixel frame.
 * Geometry never proves an X icon or grants a click. Only a model that received
 * this frame may choose the candidate through the original click/NodeRef path.
 */
final class NativeXiaomiImageModalClose {
    static final String PURPOSE="dismiss_visible_image_modal_close_once";
    static final String SCHEMA="hepta.native-xiaomi-image-close-candidate.v1";
    private NativeXiaomiImageModalClose(){}

    static NativeAppEvidence.Node candidate(NativeAppEvidence.Frame f){
        if(f==null||!NativeAppGoal.XIAOMI_PACKAGE.equals(f.packageName)
                ||f.capture!=null||!ObservationCaptureEvidence.PIXELS.equals(f.captureKind)
                ||f.pixelNativeCensus==null||f.profileWindow==null
                ||!NativeAppEvidence.sha(f.screenshotSha)||!f.metadataObserved||f.windowType!=1
                ||f.displayId<=1||!f.collectionComplete||f.nodesTruncated)return null;
        List<NativeAppEvidence.Node> images=new ArrayList<NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node n:f.nodes){
            if(!f.usable(n))return null;
            if(n.editable||n.scrollable||n.password)return null;
            if(!n.clickable)continue;
            if(!image(n)||!n.enabled)return null;
            images.add(n);
        }
        if(images.size()!=2)return null;
        NativeAppEvidence.Node found=null;
        for(NativeAppEvidence.Node small:images){
            NativeAppEvidence.Node large=images.get(0)==small?images.get(1):images.get(0);
            if(!pair(f,large,small))continue;
            if(found!=null)return null;
            found=small;
        }
        return found;
    }

    private static boolean image(NativeAppEvidence.Node n){
        return n!=null&&n.direct()&&"android.widget.ImageView".equals(n.className)
                &&"android.widget.FrameLayout".equals(n.parentClass)
                &&n.viewId.isEmpty()&&n.text.isEmpty()&&n.description.isEmpty()&&n.label.isEmpty()
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)
                &&Boolean.FALSE.equals(n.checked)&&n.scrollDirections.isEmpty();
    }

    /** Relative geometry selects a candidate, never a fixed ID/path/coordinate. */
    private static boolean pair(NativeAppEvidence.Frame f,NativeAppEvidence.Node large,NativeAppEvidence.Node small){
        if(!image(large)||!image(small))return false;
        int a=large.path.lastIndexOf('/'),b=small.path.lastIndexOf('/');
        if(a<1||b<1||!large.path.substring(0,a).equals(small.path.substring(0,b)))return false;
        long sw=small.right-small.left,sh=small.bottom-small.top;
        long lw=large.right-large.left,lh=large.bottom-large.top;
        if(sw*30<f.width||sh*30<f.width||sw*6>f.width||sh*6>f.width
                ||sw*4>sh*5||sh*4>sw*5||lw*3<f.width||lh*5<f.height)return false;
        if(sw*sh*20>lw*lh||small.top<large.bottom
                ||small.top-large.bottom>f.height/10)return false;
        long center=small.left+small.right;
        return center>=2L*large.left+2L*lw/3
                &&center<=2L*large.right-2L*lw/3
                &&small.left>=f.left&&small.right<=f.right
                &&small.top>=f.top&&small.bottom<=f.bottom
                &&large.left>=f.left&&large.right<=f.right
                &&large.top>=f.top&&large.bottom<=f.bottom;
    }

    static boolean matches(NativeAppEvidence.Frame f,String node){
        NativeAppEvidence.Node candidate=candidate(f);
        return candidate!=null&&candidate.id.equals(node);
    }

    static Map<String,Object> projection(NativeAppEvidence.Frame f,NativeAppEvidence.Node n){
        NativeAppEvidence.need(n!=null&&candidate(f)==n,"same complete pixel close candidate required");
        Map<String,Object> out=NativeAppEvidence.map();
        out.put("schema",SCHEMA);out.put("observation_id",f.observationId);
        out.put("image_sha256",f.screenshotSha);out.put("window_id",f.windowId);
        out.put("display_id",f.displayId);out.put("background_generation",f.generation);
        out.put("node_id",n.id);out.put("node_label",n.label);
        out.put("bounds",java.util.Arrays.asList(n.left,n.top,n.right,n.bottom));
        out.put("native_tree_path",n.path);out.put("node_ref_signature",n.signature);
        out.put("required_visual_meaning","visible_close_x_outside_offer_image");
        out.put("meaning_inferred_from_geometry",false);out.put("model_must_inspect_current_png",true);
        out.put("native_node_click_only",true);out.put("coordinate_input_allowed",false);
        out.put("coupon_or_purchase_target_allowed",false);out.put("business_completion_verified",false);
        return NativeAppEvidence.immutableMap(out);
    }

    static void requireVisualModelFrame(NativeAppEvidence.Frame f,boolean visual,boolean dispatchAllowed,
            String observation,String pkg,String screen,int display,int window,String generation){
        NativeAppEvidence.need(candidate(f)!=null&&visual&&dispatchAllowed
                &&f.observationId.equals(observation)&&f.packageName.equals(pkg)
                &&f.screenshotSha.equals(screen)&&f.displayId==display&&f.windowId==window
                &&f.generation.equals(generation),"close candidate requires the same current PNG-backed VLM frame");
    }
}
