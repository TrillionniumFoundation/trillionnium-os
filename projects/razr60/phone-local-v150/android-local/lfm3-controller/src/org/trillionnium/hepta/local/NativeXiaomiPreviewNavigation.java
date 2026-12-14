package org.trillionnium.hepta.local;

import java.util.*;

/**
 * Model-selectable continuation of the recorded detail disclosure.
 * It can reveal and click the visible "已选" selector only. It does not recognize
 * a SKU panel, choose a variant, change quantity, reach checkout or submit an order.
 * Every offer still uses the original Domain/Attempt/NodeRef/Service effect path.
 */
final class NativeXiaomiPreviewNavigation {
    static final String SCROLL="preview_reveal_observed_sku";
    static final String OPEN="preview_open_sku";
    static final String PHASE="product_preview_selector";
    static final String CAPTURE_PHASE="product_preview_new_page_unverified";
    static final int MAX_ADDITIONAL_SCROLLS=2;
    private static final Set<String> HISTORY=new TreeSet<String>(Arrays.asList("query_sha256","card_detail_sha256"));
    private NativeXiaomiPreviewNavigation(){}

    static final class Offer {
        final NativeAppEvidence.Frame before;
        final NativeAppEvidence.Node node;
        final String purpose,historySha;
        final Map<String,Object> history;
        final Set<String> directions;
        final NativeXiaomiProductPage.NavigationAx ax;
        private Offer(NativeAppEvidence.Frame f,NativeAppEvidence.Node n,String purpose,Map<String,Object> history){
            before=f;node=n;this.purpose=purpose;this.history=NativeAppEvidence.immutableMap(history);ax=null;
            historySha=NativeAppEvidence.fingerprint(this.history);
            directions=SCROLL.equals(purpose)?Collections.unmodifiableSet(new TreeSet<String>(n.scrollDirections)):Collections.<String>emptySet();
        }
        private Offer(NativeXiaomiProductPage.NavigationAx ax,NativeAppEvidence.Node n,String purpose,Map<String,Object> history){
            before=ax.frame;node=n;this.purpose=purpose;this.history=NativeAppEvidence.immutableMap(history);this.ax=ax;
            historySha=NativeAppEvidence.fingerprint(this.history);
            directions=SCROLL.equals(purpose)?Collections.unmodifiableSet(new TreeSet<String>(n.scrollDirections)):Collections.<String>emptySet();
        }
        boolean scroll(){return SCROLL.equals(purpose);}
        void requireDecision(NativeAppEvidence.Frame f,ActionDecision a){
            need(f==before&&a!=null&&a.toolChildOrigin==null&&before.observationId.equals(a.observationId)
                    &&before.packageName.equals(a.packageName)&&node.id.equals(a.nodeId)&&node.label.equals(a.nodeLabel)
                    &&(scroll()?"scroll".equals(a.action)&&directions.contains(a.direction):"click".equals(a.action)),
                    "same original model selector node/direction required");
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=NativeAppEvidence.map();
            out.put("schema","hepta.native-xiaomi-preview-selector-offer.v1");out.put("purpose",purpose);
            out.put("source",before.evidence());out.put("source_census_sha256",ax==null?before.pixelNativeCensus.receiptSha256:before.capture.receiptSha256);
            if(ax!=null)out.put("ordinary_native_ax_source",ax.evidence());
            out.put("node_id",node.id);out.put("node_label",node.label);out.put("tree_path",node.path);
            out.put("app_tree_reference_sha256",node.signature);out.put("directions",new ArrayList<String>(directions));
            out.put("original_query_and_card_history",history);out.put("history_sha256",historySha);
            out.put("model_choice_required",true);out.put("original_service_revalidation_required",true);
            out.put("selected_variant_verified",false);out.put("quantity_verified",false);
            out.put("confirmation_page_verified",false);out.put("order_submission_authorized",false);
            out.put("payment_authorized",false);out.put("grants_service_dispatch",false);
            return NativeAppEvidence.immutableMap(out);
        }
    }

    static Offer offer(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame frame,
            Map<String,Object> history,NativeAppEvidence.Frame previous,int additionalRemaining,boolean allowScroll){
        if(frame!=null&&frame.capture!=null)return offerAx(goal,installed,frame,history,previous,additionalRemaining,allowScroll);
        if(!source(goal,installed,frame)||history==null||!history.keySet().equals(HISTORY))return null;
        for(Object value:history.values())if(!(value instanceof String)||!NativeAppEvidence.sha((String)value))return null;
        Map<String,NativeActionSnapshotCheck.Node> rows=rows(frame);
        NativeActionSnapshotCheck.Node selector=visibleEntry(rows);
        if(selector!=null){
            NativeAppEvidence.Node retained=retained(frame,selector.path);
            if(retained==null||!frame.usable(retained)||!retained.enabled||!retained.clickable||retained.editable||retained.password
                    ||retained.label.isEmpty()||!retained.label.equals(selector.label)
                    ||!retained.className.equals(selector.cls)||!retained.parentClass.equals(selector.parent)
                    ||!retained.text.equals(selector.text)||!retained.description.equals(selector.desc)
                    ||!Arrays.asList(retained.left,retained.top,retained.right,retained.bottom).equals(selector.bounds))return null;
            return new Offer(frame,retained,OPEN,history);
        }
        if(!allowScroll||additionalRemaining<=0||additionalRemaining>MAX_ADDITIONAL_SCROLLS||previous==null
                ||previous==frame||previous.observationId.equals(frame.observationId)
                ||previous.pixelNativeCensus==null||!sameWindow(previous,frame))return null;
        NativeActionSnapshotCheck.Node scroll=hiddenEntry(rows);
        if(scroll==null)return null;
        Map<String,NativeActionSnapshotCheck.Node> previousRows=rows(previous);
        String entryPath=NativeActionSnapshotCheck.previewSelectorEntryPath(rows);
        if(!entryPath.equals(NativeActionSnapshotCheck.previewSelectorEntryPath(previousRows)))return null;
        NativeActionSnapshotCheck.Node prior=previousRows.get(entryPath),next=rows.get(entryPath);
        // A successful but motionless scroll never authorizes replaying another scroll.
        if(prior==null||next==null||next.bounds.get(1)>=prior.bounds.get(1))return null;
        NativeAppEvidence.Node retained=retained(frame,scroll.path);
        if(retained==null||!frame.usable(retained)||!retained.enabled||retained.password||retained.clickable||retained.editable
                ||!retained.scrollable||!retained.label.isEmpty()
                ||!retained.scrollDirections.equals(new TreeSet<String>(Arrays.asList("forward","down")))
                ||!Arrays.asList(retained.left,retained.top,retained.right,retained.bottom).equals(scroll.bounds))return null;
        return new Offer(frame,retained,SCROLL,history);
    }

    private static Offer offerAx(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame frame,
            Map<String,Object> history,NativeAppEvidence.Frame previous,int additionalRemaining,boolean allowScroll){
        NativeXiaomiProductPage.NavigationAx ax=NativeXiaomiProductPage.sealedNavigationAx(goal,installed,frame);
        if(ax==null||history==null||!history.keySet().equals(HISTORY))return null;
        for(Object value:history.values())if(!(value instanceof String)||!NativeAppEvidence.sha((String)value))return null;
        Map<String,NativeActionSnapshotCheck.Node> rows=ax.nodes;
        NativeActionSnapshotCheck.Node selector=visibleEntry(rows);
        if(selector!=null){
            NativeAppEvidence.Node retained=retained(frame,selector.path);
            if(retained==null||!frame.usable(retained)||!retained.enabled||!retained.clickable||retained.editable||retained.password
                    ||retained.label.isEmpty()||!retained.label.equals(selector.label)
                    ||!retained.className.equals(selector.cls)||!retained.parentClass.equals(selector.parent)
                    ||!retained.text.equals(selector.text)||!retained.description.equals(selector.desc)
                    ||!Arrays.asList(retained.left,retained.top,retained.right,retained.bottom).equals(selector.bounds))return null;
            return new Offer(ax,retained,OPEN,history);
        }
        if(!allowScroll||additionalRemaining<=0||additionalRemaining>MAX_ADDITIONAL_SCROLLS||previous==null
                ||previous==frame||previous.observationId.equals(frame.observationId)
                ||!sameWindow(previous,frame))return null;
        NativeXiaomiProductPage.NavigationAx priorSource=NativeXiaomiProductPage.sealedNavigationAx(goal,installed,previous);
        if(priorSource==null)return null;
        NativeActionSnapshotCheck.Node scroll=hiddenEntry(rows);
        if(scroll==null)return null;
        Map<String,NativeActionSnapshotCheck.Node> previousRows=priorSource.nodes;
        String entryPath=NativeActionSnapshotCheck.previewSelectorEntryPath(rows);
        if(!entryPath.equals(NativeActionSnapshotCheck.previewSelectorEntryPath(previousRows)))return null;
        NativeActionSnapshotCheck.Node prior=previousRows.get(entryPath),next=rows.get(entryPath);
        // A successful but motionless scroll never authorizes replaying another scroll.
        if(prior==null||next==null||next.bounds.get(1)>=prior.bounds.get(1))return null;
        NativeAppEvidence.Node retained=retained(frame,scroll.path);
        if(retained==null||!frame.usable(retained)||!retained.enabled||retained.password||retained.clickable||retained.editable
                ||!retained.scrollable||!retained.label.isEmpty()
                ||!retained.scrollDirections.equals(new TreeSet<String>(Arrays.asList("forward","down")))
                ||!Arrays.asList(retained.left,retained.top,retained.right,retained.bottom).equals(scroll.bounds))return null;
        return new Offer(ax,retained,SCROLL,history);
    }

    /** Only the Session's completed original disclosure may enter this route.
     * The full raw graph remains authoritative when unrelated review text has
     * a bounded display projection. No quote/SKU fact is derived from it. */
    static Offer afterDisclosure(NativeAppGoal goal,NativeAppEvidence.Installed installed,
            NativeAppEvidence.Frame frame,Map<String,Object> history,NativeXiaomiDetailScroll.Offer disclosure){
        if(disclosure==null||frame==null||frame==disclosure.before||history==null||!history.keySet().equals(HISTORY)
                ||!source(goal,installed,disclosure.before)||!source(goal,installed,frame)
                ||!sameWindow(disclosure.before,frame)||frame.observationId.equals(disclosure.before.observationId)
                ||frame.capturedElapsedMs<=disclosure.before.capturedElapsedMs)return null;
        for(Object value:history.values())if(!(value instanceof String)||!NativeAppEvidence.sha((String)value))return null;
        NativeXiaomiDetailScroll.Offer original=NativeXiaomiDetailScroll.offer(goal,installed,disclosure.before,
                NativeXiaomiProductPage.inspect(goal,disclosure.before));
        if(original==null||original.scroll!=disclosure.scroll||!original.sourceCensusSha.equals(disclosure.sourceCensusSha)
                ||!original.directions.equals(disclosure.directions))return null;
        Map<String,NativeActionSnapshotCheck.Node> rows=rows(frame);
        NativeActionSnapshotCheck.Node selector=NativeActionSnapshotCheck.previewRevealedSelector(rows);
        if(selector==null)return null;
        NativeAppEvidence.Node retained=retained(frame,selector.path);
        // Bind the exact original retained selector, its direct label and both
        // literal children to the full graph. Other raw rows remain present
        // and are compared unchanged by the original Service snapshot gate.
        String marker=selector.path.substring(0,selector.path.lastIndexOf('/')+1)
                +(Integer.parseInt(selector.path.substring(selector.path.lastIndexOf('/')+1))-1);
        for(String path:Arrays.asList("0/0",marker,selector.path,selector.path+"/0",selector.path+"/1")){
            NativeAppEvidence.Node n=retained(frame,path);NativeActionSnapshotCheck.Node raw=rows.get(path);
            if(n==null||raw==null||!frame.usable(n)||!n.enabled||n.password||n.editable||!NativeAppEvidence.sha(n.signature)
                    ||!n.packageName.equals(raw.pkg)||!n.className.equals(raw.cls)||!n.parentClass.equals(raw.parent)
                    ||!n.viewId.equals(raw.view)||!n.text.equals(raw.text)||!n.description.equals(raw.desc)
                    ||!n.label.equals(raw.label)||n.clickable!=Boolean.TRUE.equals(raw.v.get("clickable"))
                    ||n.scrollable!=Boolean.TRUE.equals(raw.v.get("scrollable"))
                    ||!Boolean.FALSE.equals(n.selected)||!Boolean.FALSE.equals(n.checkable)||!Boolean.FALSE.equals(n.checked)
                    ||!Arrays.asList(n.left,n.top,n.right,n.bottom).equals(raw.bounds)
                    ||!ObservedScrollActions.observed(n.scrollDirections).fingerprintInput().equals(raw.v.get("scroll_actions"))
                    ||!ObservedImeEnter.ABSENT.fingerprintInput().equals(raw.v.get("ime_enter"))
                    ||raw.v.get("input_sha256")!=null
                    ||!NativeAppEvidence.hash(ObservedImeEnter.ABSENT.bindFreshness(
                            ObservedScrollActions.observed(n.scrollDirections).bindFreshness(n.signature),false,null))
                            .equals(raw.v.get("ref_signature_sha256")))return null;
        }
        return new Offer(frame,retained,OPEN,history);
    }

    private static boolean source(NativeAppGoal goal,NativeAppEvidence.Installed installed,NativeAppEvidence.Frame f){
        if(!NativeXiaomiDetailScroll.ownerRequested(goal)||installed==null||installed.profileTarget==null
                ||installed.profileTarget.profile.userId!=10||installed.profileTarget.profile.serial!=10L
                ||installed.versionCode!=20261010L||installed.apkHashes.size()!=1
                ||!"95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373".equals(installed.apkHashes.get("base"))
                ||f==null||f.capture!=null||f.pixelNativeCensus==null||!ObservationCaptureEvidence.PIXELS.equals(f.captureKind)
                ||!f.collectionComplete||f.nodesTruncated||!f.metadataObserved||f.windowType!=1||f.profileWindow==null
                ||!goal.ownerSha256.equals(f.ownerSha)||!goal.toolCeiling.contains("click")||!goal.toolCeiling.contains("scroll"))return false;
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,f.profileWindow);
        Map<?,?> receipt=f.pixelNativeCensus.completeReceipt(),binding=(Map<?,?>)receipt.get("binding");
        boolean tradeIn="0/0/20".equals(NativeActionSnapshotCheck.previewSelectorEntryPath(rows(f)));
        return goal.contractSha256.equals(binding.get("native_goal_sha256"))
                &&installed.apkSetSha256.equals(receipt.get("installed_set_sha256"))
                &&(!tradeIn||NativeXiaomiProductPage.sealedNavigationProjection(f));
    }
    private static NativeAppEvidence.Node retained(NativeAppEvidence.Frame frame,String path){
        NativeAppEvidence.Node found=null;
        for(NativeAppEvidence.Node n:frame.nodes)if(path.equals(n.path)){need(found==null,"duplicate retained selector");found=n;}
        return found;
    }
    private static Map<String,NativeActionSnapshotCheck.Node> rows(NativeAppEvidence.Frame f){
        Map<?,?> c=(Map<?,?>)f.pixelNativeCensus.completeReceipt().get("census");
        Map<String,NativeActionSnapshotCheck.Node> out=new TreeMap<String,NativeActionSnapshotCheck.Node>();
        for(Object value:(List<?>)c.get("nodes")){
            @SuppressWarnings("unchecked") Map<String,Object> row=(Map<String,Object>)value;
            NativeActionSnapshotCheck.Node n=new NativeActionSnapshotCheck.Node(row);
            need(out.put(n.path,n)==null,"duplicate complete census path");
        }
        return out;
    }
    static NativeActionSnapshotCheck.Node visibleEntry(Map<String,NativeActionSnapshotCheck.Node> rows){
        return NativeActionSnapshotCheck.previewVisibleSelector(rows);
    }
    private static NativeActionSnapshotCheck.Node hiddenEntry(Map<String,NativeActionSnapshotCheck.Node> rows){
        NativeActionSnapshotCheck.Node scroll=NativeActionSnapshotCheck.previewScrollContainer(rows);if(scroll==null)return null;
        if(!"hepta.observed-scroll-actions.v1|observed|forward|down".equals(scroll.v.get("scroll_actions")))return null;
        String entryPath=NativeActionSnapshotCheck.previewSelectorEntryPath(rows);
        String hintPath="0/0/20".equals(entryPath)?"0/0/19":"0/0/15";
        int top=rows.get(entryPath).bounds.get(1);
        for(String p:Arrays.asList(hintPath,entryPath,entryPath+"/0",entryPath+"/1")){
            NativeActionSnapshotCheck.Node n=rows.get(p);
            if(!Boolean.FALSE.equals(n.v.get("visible"))||n.label!=null||n.v.get("ref_signature_sha256")!=null
                    ||n.bounds.get(1)!=top||n.bounds.get(1)<=scroll.bounds.get(3)||!n.bounds.get(3).equals(scroll.bounds.get(3))
                    ||n.bounds.get(0)<scroll.bounds.get(0)||n.bounds.get(2)>scroll.bounds.get(2)||n.bounds.get(2)<=n.bounds.get(0))return null;
        }
        return scroll;
    }
    static Map<String,Object> capturedAfter(Offer offer,NativeAppEvidence.Frame after,long finished){
        if(offer!=null&&offer.ax!=null)return capturedAfterAx(offer,after,finished);
        need(offer!=null&&after!=null&&after!=offer.before&&!after.observationId.equals(offer.before.observationId)
                &&sameWindow(offer.before,after)&&after.capture==null&&after.pixelNativeCensus!=null
                &&ObservationCaptureEvidence.PIXELS.equals(after.captureKind)&&after.collectionComplete&&!after.nodesTruncated
                &&after.metadataObserved&&after.windowType==1&&after.capturedElapsedMs>finished
                &&after.capturedElapsedMs-finished<=NativeAppSession.OBSERVED_TRANSITION_MS,
                "new complete same-owned-window observation within original transition budget required");
        Map<?,?> c=(Map<?,?>)after.pixelNativeCensus.completeReceipt().get("census");
        need(number(c,"read_started_elapsed_ms")>finished&&number(c,"census_captured_elapsed_ms")>finished,
                "fresh complete graph must follow the original effect outcome");
        Map<?,?> a=offer.before.pixelNativeCensus.completeReceipt(),b=after.pixelNativeCensus.completeReceipt();
        need(Objects.equals(a.get("installed_set_sha256"),b.get("installed_set_sha256"))
                &&Objects.equals(((Map<?,?>)a.get("binding")).get("native_goal_sha256"),
                                  ((Map<?,?>)b.get("binding")).get("native_goal_sha256")),"same actual goal and installation after effect");
        Map<String,Object> out=NativeAppEvidence.map();out.put("schema","hepta.native-xiaomi-preview-selector-observed.v1");
        out.put("offer",offer.evidence());out.put("after",after.evidence());out.put("new_complete_observation",true);
        out.put("selector_click_accepted",!offer.scroll());out.put("sku_panel_semantics_verified",false);
        out.put("selected_variant_verified",false);out.put("quantity_verified",false);out.put("confirmation_page_verified",false);
        out.put("business_success",false);out.put("next_action_authorized",false);return NativeAppEvidence.immutableMap(out);
    }
    private static Map<String,Object> capturedAfterAx(Offer offer,NativeAppEvidence.Frame after,long finished){
        NativeXiaomiProductPage.NavigationAx fresh=offer.ax.after(after,finished);
        Map<String,Object> out=NativeAppEvidence.map();out.put("schema","hepta.native-xiaomi-preview-selector-observed.v1");
        out.put("offer",offer.evidence());out.put("after",after.evidence());out.put("new_complete_observation",true);
        out.put("ordinary_native_ax_source",fresh.evidence());out.put("both_complete_ax_reads_after_effect",true);
        out.put("selector_click_accepted",!offer.scroll());out.put("sku_panel_semantics_verified",false);
        out.put("selected_variant_verified",false);out.put("quantity_verified",false);out.put("confirmation_page_verified",false);
        out.put("business_success",false);out.put("next_action_authorized",false);return NativeAppEvidence.immutableMap(out);
    }
    private static boolean sameWindow(NativeAppEvidence.Frame a,NativeAppEvidence.Frame b){
        return a.profileWindow!=null&&b.profileWindow!=null&&NativeAppEvidence.sameProfileWindow(a.profileWindow,b.profileWindow)
                &&a.taskId.equals(b.taskId)&&a.ownerSha.equals(b.ownerSha)&&a.targetSha.equals(b.targetSha)
                &&a.authorizationSha.equals(b.authorizationSha)&&a.selectionSha.equals(b.selectionSha)
                &&a.packageName.equals(b.packageName)&&a.generation.equals(b.generation)&&a.displayId==b.displayId
                &&a.windowId==b.windowId&&a.rotation==b.rotation&&a.width==b.width&&a.height==b.height
                &&a.left==b.left&&a.top==b.top&&a.right==b.right&&a.bottom==b.bottom;
    }
    private static long number(Map<?,?> m,String key){Object n=m.get(key);return n instanceof Integer||n instanceof Long?((Number)n).longValue():-1;}
    private static void need(boolean value,String why){NativeAppEvidence.need(value,why);}
}
