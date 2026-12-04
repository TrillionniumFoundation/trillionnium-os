package org.trillionnium.hepta.local;

import java.util.*;
import org.trillionnium.hepta.background.WindowOwnership;

/** One model-selectable disclosure scroll, never an SKU click or a checkout route.
 * Its values restrict the original complete-tree/NodeRef action path; no special
 * stale-tree comparator, coordinate input, automatic action or retry exists here. */
final class NativeXiaomiDetailScroll {
    static final String PURPOSE="observe_detail_below_once";
    static final String PHASE="product_detail_disclosure";
    private NativeXiaomiDetailScroll(){}
    static boolean ownerRequested(NativeAppGoal goal){
        return goal!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(goal.kind)
                &&NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName)&&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)
                &&("complete_literal_manual_order_preview_fixture.v1/preview_open_sku".equals(goal.recognition)
                    ||"complete_literal_one_unit_budgeted_order_preview.v1".equals(goal.recognition))
                &&goal.orderPreview!=null&&goal.orderPreview.quantity==1;
    }
    static final class Offer {
        final NativeAppEvidence.Frame before;
        final NativeAppEvidence.Node scroll;
        final Set<String> directions;
        final String sourceCensusSha;
        final NativeXiaomiProductPage.NavigationAx ax;
        private Offer(NativeAppEvidence.Frame before,NativeAppEvidence.Node scroll){
            this.before=before;this.scroll=scroll;
            directions=Collections.unmodifiableSet(new TreeSet<String>(scroll.scrollDirections));
            sourceCensusSha=before.pixelNativeCensus.receiptSha256;ax=null;
        }
        private Offer(NativeXiaomiProductPage.NavigationAx ax,NativeAppEvidence.Node scroll){
            before=ax.frame;this.scroll=scroll;this.ax=ax;
            directions=Collections.unmodifiableSet(new TreeSet<String>(scroll.scrollDirections));
            sourceCensusSha=before.capture.receiptSha256;
        }
        void requireDecision(NativeAppEvidence.Frame frame,ActionDecision action){
            need(frame==before&&action!=null&&action.toolChildOrigin==null&&"scroll".equals(action.action)
                    &&before.observationId.equals(action.observationId)&&before.packageName.equals(action.packageName)
                    &&scroll.id.equals(action.nodeId)&&scroll.label.equals(action.nodeLabel)
                    &&directions.contains(action.direction),"one original offered node/direction required");
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=NativeAppEvidence.map();out.put("schema","hepta.native-xiaomi-detail-disclosure-offer.v1");
            out.put("purpose",PURPOSE);out.put("observation_id",before.observationId);
            out.put("source_record_sha256",before.sourceRecordSha);out.put("source_census_sha256",sourceCensusSha);
            out.put("source_png_sha256",before.screenshotSha);out.put("scroll_node_id",scroll.id);
            if(ax!=null)out.put("ordinary_native_ax_source",ax.evidence());
            out.put("scroll_node_label",scroll.label);out.put("scroll_tree_path",scroll.path);
            out.put("scroll_reference_sha256",scroll.signature);out.put("directions",new ArrayList<String>(directions));
            out.put("one_attempt",true);out.put("model_choice_required",true);
            out.put("original_full_tree_and_node_reference_validation_required",true);
            out.put("opens_sku_panel",false);out.put("selected_sku_verified",false);
            out.put("quantity_verified",false);out.put("order_confirmation_verified",false);
            out.put("grants_service_dispatch",false);out.put("business_success",false);return NativeAppEvidence.immutableMap(out);
        }
    }
    static Offer offer(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame frame,
            NativeXiaomiProductPage.Page product){
        if(frame!=null&&frame.capture!=null)return offerAx(goal,installed,frame,product);
        if(!ownerRequested(goal)||installed==null||installed.profileTarget==null||frame==null||product==null
                ||product.frame!=frame||product.quote==null||!"detail_display".equals(product.quote.kind)
                ||!"product_detail_quote".equals(product.phase)||!goal.toolCeiling.contains("scroll"))return null;
        if(installed.profileTarget.profile.userId!=10||installed.profileTarget.profile.serial!=10L
                ||installed.versionCode!=20261010L||installed.apkHashes.size()!=1
                ||!"95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373".equals(installed.apkHashes.get("base")))return null;
        if(frame.capture!=null||frame.pixelNativeCensus==null||!ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)
                ||!frame.collectionComplete||frame.nodesTruncated||!frame.metadataObserved||frame.windowType!=1
                ||frame.profileWindow==null||!goal.ownerSha256.equals(frame.ownerSha))return null;
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,frame.profileWindow);
        Map<?,?> receipt=frame.pixelNativeCensus.completeReceipt(),binding=(Map<?,?>)receipt.get("binding");
        if(!goal.contractSha256.equals(binding.get("native_goal_sha256"))
                ||!installed.apkSetSha256.equals(receipt.get("installed_set_sha256")))return null;
        Map<String,Map<?,?>> rows=rows(frame);NativeAppEvidence.Node scroll=null;
        for(NativeAppEvidence.Node n:frame.nodes)if("0/0".equals(n.path)){if(scroll!=null)return null;scroll=n;}
        if(scroll==null||!frame.usable(scroll)||!scroll.enabled||scroll.password||scroll.clickable||scroll.editable
                ||!scroll.scrollable||!"android.widget.ScrollView".equals(scroll.className)
                ||!"android.widget.FrameLayout".equals(scroll.parentClass)||!scroll.viewId.isEmpty()
                ||!scroll.text.isEmpty()||!scroll.description.isEmpty()||!scroll.label.isEmpty()
                ||!Boolean.FALSE.equals(scroll.selected)||!Boolean.FALSE.equals(scroll.checkable)||!Boolean.FALSE.equals(scroll.checked)
                ||!scroll.scrollDirections.equals(new TreeSet<String>(Arrays.asList("forward","down"))))return null;
        // A distinct sealed current detail may disclose where its selector is
        // clipped. Only the already-visible ScrollView becomes an action target.
        NativeXiaomiProductPage.TradeInDetailLayout layout=NativeXiaomiProductPage.sealedTradeInDetailLayout(frame);
        String hintPath=layout==null?"0/0/15":layout.selectedLabelPath;
        String entryPath=layout==null?"0/0/16":layout.entryPath;
        Map<?,?> original=rows.get(scroll.path),hint=rows.get(hintPath),entry=rows.get(entryPath);
        if(original==null||!Boolean.TRUE.equals(original.get("visible"))
                ||!Boolean.TRUE.equals(original.get("enabled"))||!Boolean.TRUE.equals(original.get("scrollable"))
                ||!Boolean.FALSE.equals(original.get("action_click"))
                ||!"hepta.observed-scroll-actions.v1|observed|forward|down".equals(original.get("scroll_actions"))
                ||!Arrays.asList(scroll.left,scroll.top,scroll.right,scroll.bottom).equals(original.get("bounds")))return null;
        // These actual hidden rows are provenance for a read, not selectors.
        // No label/reference is synthesized for their clipped empty bounds.
        if(!hidden(hint,"android.widget.TextView","android.widget.ScrollView",0,false,scroll)
                ||!"已选".equals(hint.get("text"))||!hidden(entry,"android.view.ViewGroup","android.widget.ScrollView",2,true,scroll)
                ||!"".equals(entry.get("text"))||!sameTop(hint,entry))return null;
        for(int i=0;i<2;i++){
            Map<?,?> child=rows.get(entryPath+"/"+i);
            if(!hidden(child,"android.widget.TextView","android.view.ViewGroup",0,false,scroll)||!sameTop(entry,child))return null;
        }
        return new Offer(frame,scroll);
    }
    private static Offer offerAx(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame frame,
            NativeXiaomiProductPage.Page product){
        if(product==null||product.frame!=frame||product.quote==null||!"detail_display".equals(product.quote.kind)
                ||!"product_detail_quote".equals(product.phase))return null;
        NativeXiaomiProductPage.NavigationAx ax=NativeXiaomiProductPage.sealedNavigationAx(goal,installed,frame);
        if(ax==null)return null;
        Map<String,Map<?,?>> rows=ax.rows;NativeAppEvidence.Node scroll=null;
        for(NativeAppEvidence.Node n:frame.nodes)if("0/0".equals(n.path)){if(scroll!=null)return null;scroll=n;}
        if(scroll==null||!frame.usable(scroll)||!scroll.enabled||scroll.password||scroll.clickable||scroll.editable
                ||!scroll.scrollable||!"android.widget.ScrollView".equals(scroll.className)
                ||!"android.widget.FrameLayout".equals(scroll.parentClass)||!scroll.viewId.isEmpty()
                ||!scroll.text.isEmpty()||!scroll.description.isEmpty()||!scroll.label.isEmpty()
                ||!Boolean.FALSE.equals(scroll.selected)||!Boolean.FALSE.equals(scroll.checkable)||!Boolean.FALSE.equals(scroll.checked)
                ||!scroll.scrollDirections.equals(new TreeSet<String>(Arrays.asList("forward","down"))))return null;
        // A distinct sealed current detail may disclose where its selector is
        // clipped. Only the already-visible ScrollView becomes an action target.
        NativeXiaomiProductPage.TradeInDetailLayout layout=NativeXiaomiProductPage.sealedTradeInDetailLayout(ax);
        String hintPath=layout==null?"0/0/15":layout.selectedLabelPath;
        String entryPath=layout==null?"0/0/16":layout.entryPath;
        Map<?,?> original=rows.get(scroll.path),hint=rows.get(hintPath),entry=rows.get(entryPath);
        if(original==null||!Boolean.TRUE.equals(original.get("visible"))
                ||!Boolean.TRUE.equals(original.get("enabled"))||!Boolean.TRUE.equals(original.get("scrollable"))
                ||!Boolean.FALSE.equals(original.get("action_click"))
                ||!"hepta.observed-scroll-actions.v1|observed|forward|down".equals(original.get("scroll_actions"))
                ||!Arrays.asList(scroll.left,scroll.top,scroll.right,scroll.bottom).equals(original.get("bounds")))return null;
        // These actual hidden rows are provenance for a read, not selectors.
        // No label/reference is synthesized for their clipped empty bounds.
        if(!hidden(hint,"android.widget.TextView","android.widget.ScrollView",0,false,scroll)
                ||!"已选".equals(hint.get("text"))||!hidden(entry,"android.view.ViewGroup","android.widget.ScrollView",2,true,scroll)
                ||!"".equals(entry.get("text"))||!sameTop(hint,entry))return null;
        for(int i=0;i<2;i++){
            Map<?,?> child=rows.get(entryPath+"/"+i);
            if(!hidden(child,"android.widget.TextView","android.view.ViewGroup",0,false,scroll)||!sameTop(entry,child))return null;
        }
        return new Offer(ax,scroll);
    }
    static Map<String,Object> capturedAfter(Offer offer,NativeAppEvidence.Frame after,long finished){
        if(offer!=null&&offer.ax!=null)return capturedAfterAx(offer,after,finished);
        need(offer!=null&&after!=null&&after!=offer.before&&!after.observationId.equals(offer.before.observationId),
                "new actual observation required after detail scroll");
        NativeAppEvidence.Frame before=offer.before;
        need(after.capture==null&&after.pixelNativeCensus!=null&&ObservationCaptureEvidence.PIXELS.equals(after.captureKind)
                &&after.collectionComplete&&!after.nodesTruncated&&after.metadataObserved&&after.windowType==1
                &&after.profileWindow!=null&&NativeAppEvidence.sameProfileWindow(before.profileWindow,after.profileWindow)
                &&before.taskId.equals(after.taskId)&&before.ownerSha.equals(after.ownerSha)
                &&before.targetSha.equals(after.targetSha)&&before.authorizationSha.equals(after.authorizationSha)
                &&before.selectionSha.equals(after.selectionSha)&&before.packageName.equals(after.packageName)
                &&before.generation.equals(after.generation)&&before.displayId==after.displayId&&before.windowId==after.windowId
                &&before.rotation==after.rotation&&before.width==after.width&&before.height==after.height
                &&before.left==after.left&&before.top==after.top&&before.right==after.right&&before.bottom==after.bottom
                &&after.capturedElapsedMs>finished&&after.capturedElapsedMs-finished<=NativeAppSession.OBSERVED_TRANSITION_MS,
                "same owned window and original transition deadline require a complete fresh pixel census");
        Map<?,?> beforeReceipt=before.pixelNativeCensus.completeReceipt(),afterReceipt=after.pixelNativeCensus.completeReceipt();
        Map<?,?> beforeBinding=(Map<?,?>)beforeReceipt.get("binding"),afterBinding=(Map<?,?>)afterReceipt.get("binding");
        need(Objects.equals(beforeBinding.get("native_goal_sha256"),afterBinding.get("native_goal_sha256"))
                &&Objects.equals(beforeReceipt.get("installed_set_sha256"),afterReceipt.get("installed_set_sha256")),
                "new complete census must retain the original goal and installed APK set");
        Map<String,Object> out=NativeAppEvidence.map();out.put("schema","hepta.native-xiaomi-detail-disclosure-observed.v1");
        out.put("original_offer",offer.evidence());out.put("after",after.evidence());
        out.put("new_complete_observation",true);out.put("new_original_pixels_archived",true);
        out.put("content_changed_claimed",false);out.put("sku_panel_opened",false);
        out.put("selected_sku_verified",false);out.put("quantity_verified",false);out.put("confirmation_page_verified",false);
        out.put("business_success",false);out.put("next_action_authorized",false);
        return NativeAppEvidence.immutableMap(out);
    }
    private static Map<String,Object> capturedAfterAx(Offer offer,NativeAppEvidence.Frame after,long finished){
        NativeXiaomiProductPage.NavigationAx fresh=offer.ax.after(after,finished);
        Map<String,Object> out=NativeAppEvidence.map();out.put("schema","hepta.native-xiaomi-detail-disclosure-observed.v1");
        out.put("original_offer",offer.evidence());out.put("after",after.evidence());
        out.put("new_complete_observation",true);out.put("new_original_pixels_archived",false);
        out.put("new_original_native_ax_archived",true);out.put("ordinary_native_ax_source",fresh.evidence());
        out.put("both_complete_ax_reads_after_effect",true);
        out.put("content_changed_claimed",false);out.put("sku_panel_opened",false);
        out.put("selected_sku_verified",false);out.put("quantity_verified",false);out.put("confirmation_page_verified",false);
        out.put("business_success",false);out.put("next_action_authorized",false);
        return NativeAppEvidence.immutableMap(out);
    }
    private static Map<String,Map<?,?>> rows(NativeAppEvidence.Frame frame){
        Map<?,?> c=(Map<?,?>)frame.pixelNativeCensus.completeReceipt().get("census");
        Map<String,Map<?,?>> out=new LinkedHashMap<String,Map<?,?>>();
        for(Object x:(List<?>)c.get("nodes")){Map<?,?> row=(Map<?,?>)x;need(out.put((String)row.get("path"),row)==null,"duplicate census path");}
        return out;
    }
    private static boolean hidden(Map<?,?> row,String cls,String parent,int children,boolean clickable,NativeAppEvidence.Node scroll){
        if(row==null||!cls.equals(row.get("class"))||!parent.equals(row.get("parent_class"))
                ||!NativeAppGoal.XIAOMI_PACKAGE.equals(row.get("package"))
                ||!Integer.valueOf(children).equals(row.get("children"))||!Boolean.FALSE.equals(row.get("visible"))
                ||!Boolean.TRUE.equals(row.get("enabled"))||!Boolean.valueOf(clickable).equals(row.get("clickable"))
                ||!Boolean.valueOf(clickable).equals(row.get("action_click"))||!"".equals(row.get("description"))
                ||!"".equals(row.get("view_id"))||row.get("label")!=null||row.get("ref_signature_sha256")!=null)return false;
        for(String k:Arrays.asList("editable","scrollable","focused","password","selected","checkable","checked"))
            if(!Boolean.FALSE.equals(row.get(k)))return false;
        Object value=row.get("bounds");if(!(value instanceof List)||((List<?>)value).size()!=4)return false;
        List<?> b=(List<?>)value;for(Object n:b)if(!(n instanceof Integer))return false;
        return (Integer)b.get(0)>=scroll.left&&(Integer)b.get(2)<=scroll.right&&(Integer)b.get(2)>(Integer)b.get(0)
                &&(Integer)b.get(1)>scroll.bottom&&(Integer)b.get(3)==scroll.bottom;
    }
    private static boolean sameTop(Map<?,?> a,Map<?,?> b){
        return ((List<?>)a.get("bounds")).get(1).equals(((List<?>)b.get("bounds")).get(1));
    }
    private static void need(boolean value,String message){NativeAppEvidence.need(value,message);}
}
