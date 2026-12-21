package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** A restriction over one actual native frame. The existing OWNER, grammar,
 * NodeRef and service action lease remain necessary for every dispatch. */
final class NativeAppDomain {
    static final String SCHEMA="hepta.native-app-action-domain.v1";
    final NativeAppEvidence.Frame frame;
    final String phase;
    final Set<String> clickIds,resourceClickIds,visualCloseClickIds;
    final Map<String,String> editValues,purposes;
    final boolean backAllowed,resultReady,incompleteLoginReturn,incompleteOrderPreview;
    final List<String> missing;
    private final Map<String,Object> providerView,result;
    final NativeXiaomiDetailScroll.Offer detailScroll;
    final NativeXiaomiPreviewNavigation.Offer preview;
    final NativeXiaomiOrderPreviewProtocol.Offer orderPreview;
    // A model-only restriction over the original Session domain; it grants no action.
    private final TaskAuthorization.Frame imageModalNavigationAuthorization;
    private final Set<String> imageModalNavigationTools;

    NativeAppDomain(NativeAppEvidence.Frame frame,String phase,Set<String> clicks,Map<String,String> edits,
            Map<String,String> purposes,boolean back,Map<String,Object> providerView,Map<String,Object> result,List<String> missing){
        this(frame,phase,clicks,edits,purposes,back,providerView,result,missing,null);
    }
    NativeAppDomain(NativeAppEvidence.Frame frame,String phase,Set<String> clicks,Map<String,String> edits,
            Map<String,String> purposes,boolean back,Map<String,Object> providerView,Map<String,Object> result,List<String> missing,
            NativeXiaomiDetailScroll.Offer detailScroll){
        this(frame,phase,clicks,edits,purposes,back,providerView,result,missing,detailScroll,null);
    }
    NativeAppDomain(NativeAppEvidence.Frame frame,String phase,Set<String> clicks,Map<String,String> edits,
            Map<String,String> purposes,boolean back,Map<String,Object> providerView,Map<String,Object> result,List<String> missing,
            NativeXiaomiDetailScroll.Offer detailScroll,NativeXiaomiPreviewNavigation.Offer preview){
        this(frame,phase,clicks,edits,purposes,back,providerView,result,missing,detailScroll,preview,null);
    }
    NativeAppDomain(NativeAppEvidence.Frame frame,String phase,Set<String> clicks,Map<String,String> edits,
            Map<String,String> purposes,boolean back,Map<String,Object> providerView,Map<String,Object> result,List<String> missing,
            NativeXiaomiDetailScroll.Offer detailScroll,NativeXiaomiPreviewNavigation.Offer preview,
            NativeXiaomiOrderPreviewProtocol.Offer orderPreview){
        NativeAppEvidence.need(frame!=null&&phase!=null,"native action domain source required");
        this.detailScroll=detailScroll;this.preview=preview;this.orderPreview=orderPreview;
        imageModalNavigationAuthorization=null;imageModalNavigationTools=Collections.emptySet();
        if(orderPreview!=null){
            NativeAppEvidence.Node node=frame.byId.get(orderPreview.target.node);
            NativeAppEvidence.need(detailScroll==null&&preview==null&&!back&&result==null
                    &&"product_order_preview_sku".equals(phase)&&frame.observationId.equals(orderPreview.before.observation)
                    &&frame.sourceRecordSha.equals(orderPreview.before.recordSha)&&frame.windowId==orderPreview.before.window
                    &&frame.capturedElapsedMs==orderPreview.before.captured&&node!=null
                    &&node.path!=null&&node.signature!=null&&node.path.equals(orderPreview.target.path)&&node.signature.equals(orderPreview.target.referenceSha)
                    &&node.label.equals(orderPreview.target.label)&&node.editable==orderPreview.target.editable
                    &&purposes.equals(Collections.singletonMap(node.id,orderPreview.purpose))
                    &&(orderPreview.literal==null?edits.isEmpty()&&clicks.equals(Collections.singleton(node.id)):
                        clicks.isEmpty()&&"1".equals(orderPreview.literal)&&edits.equals(Collections.singletonMap(node.id,"1"))),
                    "one original qualified same-frame order-preview model offer required");
        }
        if(preview!=null)NativeAppEvidence.need(detailScroll==null&&preview.before==frame
                &&NativeXiaomiPreviewNavigation.PHASE.equals(phase)&&edits.isEmpty()&&!back&&result==null
                &&purposes.size()==1&&preview.purpose.equals(purposes.get(preview.node.id))
                &&(preview.scroll()?clicks.isEmpty():clicks.equals(Collections.singleton(preview.node.id))),
                "one original model selector proposal domain required");
        if(NativeXiaomiConfirmationPage.WAITING.equals(phase)||NativeXiaomiConfirmationPage.READY.equals(phase))
            NativeAppEvidence.need(preview==null&&detailScroll==null&&orderPreview==null&&clicks.isEmpty()&&edits.isEmpty()
                    &&purposes.isEmpty()&&!back&&(NativeXiaomiConfirmationPage.WAITING.equals(phase)?result==null:result!=null),
                    "confirmation evidence permits no input or navigation");
        if(NativeXiaomiPreviewNavigation.CAPTURE_PHASE.equals(phase)||NativeCtripCityProbe.CAPTURE_PHASE.equals(phase))
            NativeAppEvidence.need(preview==null&&detailScroll==null&&orderPreview==null&&clicks.isEmpty()&&edits.isEmpty()
                    &&purposes.isEmpty()&&!back&&result==null,"unverified selector destination only permits incomplete capture");
        if(detailScroll!=null)NativeAppEvidence.need(detailScroll.before==frame&&NativeXiaomiDetailScroll.PHASE.equals(phase)
                &&clicks.isEmpty()&&edits.isEmpty()&&!back&&result==null&&purposes.size()==1
                &&NativeXiaomiDetailScroll.PURPOSE.equals(purposes.get(detailScroll.scroll.id)),
                "one original read-only detail-scroll domain required");
        this.frame=frame;this.phase=phase;clickIds=Collections.unmodifiableSet(new TreeSet<String>(clicks));
        editValues=Collections.unmodifiableMap(new TreeMap<String,String>(edits));this.purposes=Collections.unmodifiableMap(new TreeMap<String,String>(purposes));
        Set<String> resourceIds=new TreeSet<String>();
        for(String id:clickIds)if((NativeCtripFlightPage.HOME.equals(phase)&&"open_flight_form".equals(this.purposes.get(id))
                &&NativeCtripFlightPage.resourceHomeClick(frame,id))
                ||(NativeCtripFlightPage.LOGIN_REQUIRED.equals(phase)&&NativeCtripFlightPage.LOGIN_EXIT.equals(this.purposes.get(id))
                &&NativeCtripFlightPage.resourceLoginReturnClick(frame,id))
                ||(NativeCtripFlightPage.PROMOTION.equals(phase)&&NativeCtripFlightPage.CLOSE_PROMOTION.equals(this.purposes.get(id))
                &&NativeCtripFlightPage.resourcePromotionCloseClick(frame,id)))resourceIds.add(id);
        resourceClickIds=Collections.unmodifiableSet(resourceIds);
        Set<String> visualCloseIds=new TreeSet<String>();
        for(String id:clickIds)if(NativeXiaomiProductPage.IMAGE_MODAL.equals(phase)
                &&NativeXiaomiImageModalClose.PURPOSE.equals(this.purposes.get(id))
                &&NativeXiaomiImageModalClose.matches(frame,id))visualCloseIds.add(id);
        visualCloseClickIds=Collections.unmodifiableSet(visualCloseIds);
        for(String id:clickIds)requireNode(id,true,false);
        for(Map.Entry<String,String> e:editValues.entrySet()){requireNode(e.getKey(),false,true);NativeAppEvidence.need(e.getValue()!=null,"native literal edit value");}
        for(String id:this.purposes.keySet())NativeAppEvidence.need("back".equals(id)||clickIds.contains(id)||editValues.containsKey(id)
                ||detailScroll!=null&&id.equals(detailScroll.scroll.id)
                ||preview!=null&&id.equals(preview.node.id),"purpose without granted target");
        if(frame.capture!=null&&frame.capture.homeHistory()){
            NativeAppEvidence.need(NativeCtripFlightPage.HOME.equals(phase)&&NativeCtripFlightPage.PACKAGE.equals(frame.packageName)
                    &&result==null&&!back&&editValues.isEmpty()&&clickIds.size()==1&&this.purposes.size()==1,
                    "historical HOME only proposes its original flight entry");
            for(String id:clickIds){
                NativeAppEvidence.need(NativeActionSnapshotCheck.OPEN.equals(this.purposes.get(id)),"historical HOME purpose differs");
                frame.capture.requireHomeHistoryTarget(frame.byId.get(id).path);
            }
        }
        if(frame.capture!=null&&frame.capture.formHistory()){
            NativeAppEvidence.need(NativeCtripFlightPage.FORM.equals(phase)&&NativeCtripFlightPage.PACKAGE.equals(frame.packageName)
                    &&result==null&&!back&&editValues.isEmpty()&&resourceIds.isEmpty(),
                    "historical form is planning-only and cannot supply another phase, edit, Back or result");
            for(String purpose:this.purposes.values())NativeAppEvidence.need(NativeActionSnapshotCheck.YEAR.equals(purpose)
                    ||NativeActionSnapshotCheck.QUERY.equals(purpose)||NativeActionSnapshotCheck.cityProbePurpose(purpose),
                    "historical form can propose only its explicitly guarded form purposes");
            for(String id:clickIds)frame.capture.requireFormHistoryTarget(frame.byId.get(id).path);
        }
        if(frame.capture!=null&&frame.capture.inputHistory()){
            NativeAppEvidence.need("search_input".equals(phase)&&NativeAppGoal.XIAOMI_PACKAGE.equals(frame.packageName)
                    &&result==null&&!back&&clickIds.isEmpty()&&resourceIds.isEmpty()&&editValues.size()==1&&this.purposes.size()==1,
                    "historical empty input admits only its original literal edit planning");
            for(String id:editValues.keySet()){
                NativeAppEvidence.need(NativeActionSnapshotCheck.SET_QUERY.equals(this.purposes.get(id)),"historical empty input purpose differs");
                frame.capture.requireInputHistoryTarget(frame.byId.get(id).path);
            }
        }
        incompleteLoginReturn=Boolean.TRUE.equals(providerView.get("login_returned_to_form_without_target_result"));
        if(incompleteLoginReturn)NativeAppEvidence.need(NativeCtripFlightPage.PACKAGE.equals(frame.packageName)
                &&clickIds.isEmpty()&&editValues.isEmpty()&&this.purposes.isEmpty()&&!back&&result==null
                &&missing.contains("native_ctrip_login_returned_to_form_without_target_result"),
                "a completed login-return navigation admits only incomplete termination");
        incompleteOrderPreview=providerView.containsKey("order_preview_price_review");
        if(incompleteOrderPreview)NativeAppEvidence.need(NativeAppGoal.XIAOMI_PACKAGE.equals(frame.packageName)
                &&"product_detail_quote".equals(phase)&&clickIds.isEmpty()&&editValues.isEmpty()&&this.purposes.isEmpty()
                &&!back&&result==null&&missing.contains("selected_sku_quantity_and_checkout_total_unverified"),
                "a price review confers no checkout action or completion");
        backAllowed=back;this.providerView=NativeAppEvidence.immutableMap(providerView);
        this.result=result==null?null:NativeAppEvidence.immutableMap(result);resultReady=result!=null;
        this.missing=Collections.unmodifiableList(new ArrayList<String>(missing));
    }
    private NativeAppDomain(NativeAppDomain source,TaskAuthorization.Frame authorization,Set<String> tools){
        frame=source.frame;phase=source.phase;clickIds=source.clickIds;resourceClickIds=source.resourceClickIds;visualCloseClickIds=source.visualCloseClickIds;
        editValues=source.editValues;purposes=source.purposes;backAllowed=source.backAllowed;
        resultReady=source.resultReady;incompleteLoginReturn=source.incompleteLoginReturn;
        incompleteOrderPreview=source.incompleteOrderPreview;missing=source.missing;
        providerView=source.providerView;result=source.result;detailScroll=source.detailScroll;preview=source.preview;orderPreview=source.orderPreview;
        imageModalNavigationAuthorization=authorization;
        imageModalNavigationTools=Collections.unmodifiableSet(new TreeSet<String>(tools));
    }
    /** Restrict premature model reporting only while the original Session still
     * offers its unspent modal Back and OWNER/phase authority permits that Back.
     * The source frame, Session reservation and dispatch checks are unchanged. */
    NativeAppDomain forModel(TaskAuthorization.Frame authorization,Set<String> original){
        if(imageModalNavigationRequired()){
            requireImageModalNavigationGrammar(authorization,original);return this;
        }
        if(!unspentImageModalBack()||authorization==null||!authorization.allows("back")
                ||original!=null&&!original.contains("back"))return this;
        NativeAppEvidence.need(frame.taskId.equals(authorization.taskId)
                &&frame.ownerSha.equals(authorization.authorization.instructionSha256)
                &&frame.authorizationSha.equals(authorization.authorization.sha256),
                "current modal frame and unchanged OWNER authorization required");
        Set<String> tools=new TreeSet<String>();tools.add("back");
        if(authorization.allows("wait")&&(original==null||original.contains("wait")))tools.add("wait");
        return new NativeAppDomain(this,authorization,tools);
    }
    private boolean unspentImageModalBack(){
        return NativeAppGoal.XIAOMI_PACKAGE.equals(frame.packageName)
                &&NativeXiaomiProductPage.IMAGE_MODAL.equals(phase)
                &&frame.metadataObserved&&frame.windowType==1&&frame.displayId>0
                &&frame.collectionComplete&&!frame.nodesTruncated
                &&(frame.capture==null||frame.capture.nativeText()
                    &&!frame.capture.planningHistory())
                &&backAllowed&&!resultReady&&!incompleteLoginReturn&&!incompleteOrderPreview
                &&detailScroll==null&&preview==null&&clickIds.isEmpty()&&editValues.isEmpty()
                &&purposes.size()==1&&"dismiss_image_modal_once".equals(purposes.get("back"))
                &&NativeXiaomiProductPage.IMAGE_MODAL.equals(providerView.get("phase"))
                &&Boolean.FALSE.equals(providerView.get("product_modal_exit_attempted"))
                &&Boolean.TRUE.equals(providerView.get("modal_exit_requires_fresh_home"));
    }
    boolean imageModalNavigationRequired(){return imageModalNavigationAuthorization!=null;}
    void requireImageModalNavigationGrammar(TaskAuthorization.Frame authorization,Set<String> original){
        NativeAppEvidence.need(imageModalNavigationRequired()&&unspentImageModalBack()
                &&imageModalNavigationAuthorization==authorization&&authorization.allows("back")
                &&frame.taskId.equals(authorization.taskId)
                &&frame.ownerSha.equals(authorization.authorization.instructionSha256)
                &&frame.authorizationSha.equals(authorization.authorization.sha256)
                &&toolMask(original).equals(imageModalNavigationTools)
                &&imageModalNavigationTools.contains("back"),
                "same current unspent modal navigation restriction required");
        for(String tool:imageModalNavigationTools)NativeAppEvidence.need(authorization.allows(tool),
                "modal navigation cannot add OWNER authority");
    }
    DecisionGrammar imageModalNavigationGrammar(ObservedTargetLabels targets,ObservedAppLabels apps,
            TaskAuthorization.Frame authorization,Set<String> original,boolean fixedProtocol){
        requireImageModalNavigationGrammar(authorization,original);
        return DecisionGrammar.createImageModalNavigationAuthorized(this,targets,apps,authorization,original,fixedProtocol);
    }
    private void requireNode(String id,boolean click,boolean edit){NativeAppEvidence.Node n=frame.byId.get(id);
        NativeAppEvidence.need(frame.collectionComplete&&!frame.nodesTruncated&&frame.usable(n)&&n.enabled&&!n.password
                &&(!click||n.clickable&&(!n.label.isEmpty()||resourceClickIds.contains(id)||visualCloseClickIds.contains(id)))&&(!edit||n.editable),"native permission must name its actual current node");}
    /** Source qualification only; the calendar rectangle never becomes a node click. */
    void requireCalendarDateSource(NativeCalendarDateEnvelope source){
        NativeAppEvidence.need(source!=null&&source.facts==frame&&NativeCtripFlightPage.CALENDAR.equals(phase)
                &&NativeAppGoal.CTRIP_PACKAGE.equals(frame.packageName)&&frame.capture==null
                &&ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)&&frame.collectionComplete
                &&!frame.nodesTruncated&&frame.metadataObserved&&frame.windowType==1
                &&clickIds.isEmpty()&&resourceClickIds.isEmpty()&&editValues.isEmpty()&&!resultReady
                &&!incompleteLoginReturn&&backAllowed&&purposes.size()==1
                &&"return_from_calendar".equals(purposes.get("back")),
                "the original complete pixel calendar domain is required");
    }
    boolean permitsResourceClick(String id){return resourceClickIds.contains(id);}
    boolean permitsVisualCloseClick(String id){return visualCloseClickIds.contains(id);}
    boolean requiresVisualImageModalClose(){return !visualCloseClickIds.isEmpty();}
    /** Model projection only. Retain every target of the already qualified
     * domain, including an unlabeled disclosure ScrollView. The original
     * scrolls(), OWNER, full-tree and one-effect checks still grant actions. */
    Set<String> modelTargetIds(){
        Set<String> out=new TreeSet<String>(clickIds);out.addAll(editValues.keySet());
        if(detailScroll!=null)out.add(detailScroll.scroll.id);
        if(preview!=null&&preview.scroll())out.add(preview.node.id);
        return Collections.unmodifiableSet(out);
    }
    Set<String> clicks(Set<String> original){Set<String> out=new TreeSet<String>(original);out.retainAll(clickIds);return out;}
    Set<String> edits(Set<String> original){Set<String> out=new TreeSet<String>(original);out.retainAll(editValues.keySet());return out;}
    Set<String> openPackages(Set<String> original){return Collections.emptySet();}
    <T> Map<String,T> noNodeActions(Map<String,T> original){return Collections.emptyMap();}
    Map<String,ObservedScrollActions> scrolls(Map<String,ObservedScrollActions> original){
        if(preview!=null){
            if(!preview.scroll())return Collections.emptyMap();
            ObservedScrollActions actual=original.get(preview.node.id);
            NativeAppEvidence.need(actual!=null&&new TreeSet<String>(actual.directions).equals(preview.directions),
                    "same actual selector disclosure directions required");
            return Collections.singletonMap(preview.node.id,actual);
        }
        if(detailScroll==null)return Collections.emptyMap();
        ObservedScrollActions actual=original.get(detailScroll.scroll.id);
        NativeAppEvidence.need(actual!=null&&new TreeSet<String>(actual.directions).equals(detailScroll.directions),
                "actual current scroll directions must match the complete offered node");
        return Collections.singletonMap(detailScroll.scroll.id,actual);
    }
    /** The same phase restriction used by requireCurrent; this grants no action. */
    Set<String> doneStatuses(){
        if(imageModalNavigationRequired())return Collections.emptySet();
        if(NativeXiaomiProductPage.HOME_LOADING.equals(phase))return Collections.emptySet();
        if(NativeXiaomiProductPage.HOME_LOADING_EXHAUSTED.equals(phase)
                ||NativeXiaomiProductPage.LOGIN.equals(phase)||NativeXiaomiProductPage.LOGIN_BLOCKED.equals(phase))
            return Collections.singleton("failure");
        return Collections.unmodifiableSet(new TreeSet<String>(java.util.Arrays.asList(resultReady
                ?new String[]{"failure","partial","success"}:new String[]{"failure","partial"})));
    }
    Set<String> toolMask(Set<String> original){Set<String> out=new TreeSet<String>(
            java.util.Arrays.asList("click","type","back","wait","done"));
        if(detailScroll!=null){out.clear();out.add("scroll");out.add("done");}
        if(preview!=null){out.clear();out.add(preview.scroll()?"scroll":"click");out.add("done");}
        if(orderPreview!=null){out.clear();out.add(orderPreview.literal==null?"click":"type");out.add("done");}
        if(NativeXiaomiPreviewNavigation.CAPTURE_PHASE.equals(phase)||NativeCtripCityProbe.CAPTURE_PHASE.equals(phase))out.retainAll(Collections.singleton("done"));
        if(NativeXiaomiConfirmationPage.WAITING.equals(phase)||NativeXiaomiConfirmationPage.READY.equals(phase))out.retainAll(Collections.singleton("done"));
        if(original!=null)out.retainAll(original);
        if(clickIds.isEmpty())out.remove("click");if(editValues.isEmpty())out.remove("type");if(!backAllowed)out.remove("back");
        if(NativeXiaomiProductPage.HOME_LOADING.equals(phase))out.retainAll(Collections.singleton("wait"));
        if(NativeXiaomiProductPage.HOME_LOADING_EXHAUSTED.equals(phase))out.retainAll(Collections.singleton("done"));
        if(NativeXiaomiProductPage.LOGIN.equals(phase))out.retainAll(java.util.Arrays.asList("click","done"));
        if(NativeXiaomiProductPage.LOGIN_BLOCKED.equals(phase))out.retainAll(Collections.singleton("done"));
        if(NativeCtripFlightPage.PROMOTION.equals(phase))out.retainAll(java.util.Arrays.asList("click","done"));
        if(incompleteLoginReturn||incompleteOrderPreview)out.retainAll(Collections.singleton("done"));
        if(imageModalNavigationRequired())out.retainAll(imageModalNavigationTools);
        return out;}
    DecisionGrammar boundedWaitGrammar(ObservedTargetLabels targets,ObservedAppLabels apps,TaskAuthorization.Frame authorization,Set<String> original){
        NativeAppEvidence.need(NativeXiaomiProductPage.HOME_LOADING.equals(phase)&&frame.metadataObserved&&frame.windowType==1
                &&frame.displayId>0&&frame.collectionComplete&&!frame.nodesTruncated&&clickIds.isEmpty()&&editValues.isEmpty()
                &&!backAllowed&&!resultReady&&toolMask(original).equals(Collections.singleton("wait")),
                "bounded readiness grammar requires the current complete loading-only domain");
        return DecisionGrammar.createBoundedWaitAuthorized(frame.observationId,frame.packageName,targets,apps,authorization,toolMask(original));
    }
    void requireCurrent(ActionDecision action)throws ActionDecision.InvalidActionException{
        try{
            NativeAppEvidence.need(action!=null&&action.toolChildOrigin==null&&frame.observationId.equals(action.observationId)
                    &&frame.packageName.equals(action.packageName),"same native model/frame/package required");
            if(orderPreview!=null){
                if("done".equals(action.action)){
                    NativeAppEvidence.need("partial".equals(action.status)||"failure".equals(action.status),
                            "an outstanding SKU action cannot complete an order preview");return;
                }
                orderPreview.requireDecision(action.observationId,action.packageName,action.action,action.nodeId,action.nodeLabel,action.text);return;
            }
            if(imageModalNavigationRequired()){
                NativeAppEvidence.need(imageModalNavigationTools.contains(action.action),
                        "unspent image modal Back remains available; choose the current Back or bounded Wait, not done");return;
            }
            if(preview!=null){
                if("done".equals(action.action)){
                    NativeAppEvidence.need("partial".equals(action.status)||"failure".equals(action.status),
                            "selector navigation cannot complete an order");return;
                }
                preview.requireDecision(frame,action);return;
            }
            if(NativeXiaomiPreviewNavigation.CAPTURE_PHASE.equals(phase)||NativeCtripCityProbe.CAPTURE_PHASE.equals(phase)){
                NativeAppEvidence.need("done".equals(action.action)&&("partial".equals(action.status)||"failure".equals(action.status)),
                        "the unverified destination confers no further input authority");return;
            }
            if(NativeXiaomiConfirmationPage.WAITING.equals(phase)||NativeXiaomiConfirmationPage.READY.equals(phase)){
                NativeAppEvidence.need("done".equals(action.action)&&doneStatuses().contains(action.status),
                        "confirmation preview admits only the current read-only model termination");return;
            }
            if(detailScroll!=null){
                if("done".equals(action.action)){
                    NativeAppEvidence.need("partial".equals(action.status)||"failure".equals(action.status),
                            "detail disclosure cannot complete an order");return;
                }
                detailScroll.requireDecision(frame,action);return;
            }
            if(NativeCtripFlightPage.PROMOTION.equals(phase))
                NativeAppEvidence.need("click".equals(action.action)||"done".equals(action.action)
                        &&doneStatuses().contains(action.status),"startup promotion admits its close control or incomplete termination");
            if(incompleteOrderPreview){
                NativeAppEvidence.need("done".equals(action.action)&&("partial".equals(action.status)||"failure".equals(action.status)),
                        "the shopping goal can only end incomplete on an observed detail-price review");return;
            }
            if(incompleteLoginReturn){
                NativeAppEvidence.need("done".equals(action.action)&&("failure".equals(action.status)||"partial".equals(action.status)),
                        "login returned to the form without target results; incomplete termination only");return;
            }
            if(NativeXiaomiProductPage.HOME_LOADING.equals(phase)){
                NativeAppEvidence.need("wait".equals(action.action),"home content is loading; bounded model wait required");return;
            }
            if(NativeXiaomiProductPage.HOME_LOADING_EXHAUSTED.equals(phase)){
                NativeAppEvidence.need("done".equals(action.action)&&"failure".equals(action.status),"home loading budget exhausted; failure only");return;
            }
            if(NativeXiaomiProductPage.LOGIN_BLOCKED.equals(phase)){
                NativeAppEvidence.need("done".equals(action.action)&&"failure".equals(action.status),"native login requires user handling; failure only");return;
            }
            if(NativeXiaomiProductPage.LOGIN.equals(phase)){
                NativeAppEvidence.need("click".equals(action.action)||"done".equals(action.action)&&"failure".equals(action.status),
                        "native login admits only its explicit return control or failure");
            }
            if("done".equals(action.action)){NativeAppEvidence.need(!"success".equals(action.status)||resultReady,"native result not verified");return;}
            if("wait".equals(action.action))return;
            NativeAppEvidence.need(frame.collectionComplete&&!frame.nodesTruncated,"incomplete native frame cannot grant action");
            if("back".equals(action.action)){NativeAppEvidence.need(backAllowed,"native Back not in current phase");return;}
            NativeAppEvidence.Node n=frame.byId.get(action.nodeId);
            NativeAppEvidence.need(n!=null&&n.label.equals(action.nodeLabel),"exact observed native label required");
            if("click".equals(action.action)){NativeAppEvidence.need(clickIds.contains(action.nodeId),"native click target not in current read-only query phase");return;}
            if("type".equals(action.action)){NativeAppEvidence.need(editValues.containsKey(action.nodeId)
                    &&editValues.get(action.nodeId).equals(action.text),"native input must equal the immutable product query");return;}
            throw new IllegalArgumentException("native App query does not admit this tool");
        }catch(IllegalArgumentException refusal){throw new ActionDecision.InvalidActionException(refusal.getMessage());}
    }
    Map<String,Object> resultRecord(){return result;}
    Map<String,Object> promptEvidence(){Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema",SCHEMA);out.put("phase",phase);out.put("observation_id",frame.observationId);
        out.put("package",frame.packageName);out.put("background_generation",frame.generation);out.put("read_only_query_targets",purposes);
        out.put("literal_edit_values",editValues);out.put("back_allowed",backAllowed);out.put("provider",modelProviderView());
        if(detailScroll!=null)out.put("detail_disclosure_scroll",detailScroll.evidence());
        if(preview!=null)out.put("model_selector_navigation",preview.evidence());
        if(orderPreview!=null)out.put("model_order_preview",orderPreview.evidence());
        if(!resourceClickIds.isEmpty()){
            Map<String,Object> resources=new TreeMap<String,Object>();
            for(String id:resourceClickIds){Map<String,Object> r=frame.byId.get(id).fact("description");
                r.put("capability_source","installed_version_bound_native_provider");r.put("provider_version_code",NativeCtripFlightPage.VERSION_CODE);
                r.put("provider_base_apk_sha256",NativeCtripFlightPage.BASE_APK_SHA256);r.put("purpose",purposes.get(id));
                r.put("node_label",frame.byId.get(id).label);r.put("visible_label_inferred",false);resources.put(id,r);}
            out.put("resource_clicks",resources);
        }
        if(frame.capture!=null&&frame.capture.homeHistory()){
            out.put("historical_home_planning_only",true);out.put("published_pair_is_current_tree_claimed",false);
            out.put("home_history",frame.capture.homeHistoryEvidence());out.put("fresh_complete_census_and_native_guard_required",true);
        }
        if(frame.capture!=null&&frame.capture.formHistory()){
            out.put("historical_form_planning_only",true);out.put("published_pair_is_current_tree_claimed",false);
            out.put("form_history",frame.capture.formHistoryEvidence());out.put("fresh_complete_census_and_native_guard_required",true);
        }
        if(frame.capture!=null&&frame.capture.inputHistory()){
            out.put("historical_empty_input_planning_only",true);out.put("published_pair_is_current_tree_claimed",false);
            out.put("input_history",frame.capture.inputHistoryEvidence());out.put("fresh_complete_census_and_native_guard_required",true);
        }
        out.put("result_ready",resultReady);out.put("missing",missing);out.put("booking_purchase_or_payment_allowed",false);
        out.put("web_helper_allowed",false);out.put("external_model_allowed",false);return out;}
    /** These two private transition archives contain complete preceding frames
     * and action history. They are not new model facts or action targets. Keep
     * their exact digest in the model view, and their full bytes in evidence().
     * Do not recursively send a prior complete domain back to the model. */
    private Map<String,Object> modelProviderView(){
        Map<String,Object> out=new LinkedHashMap<String,Object>(providerView);
        for(String key:java.util.Arrays.asList("model_selector_capture","order_preview_destination_capture","confirmation_read")){
            if(!out.containsKey(key))continue;
            Object original=out.get(key);
            NativeAppEvidence.need(original instanceof Map,"complete private preview transition archive required");
            Map<String,Object> reference=new LinkedHashMap<String,Object>();
            reference.put("schema","hepta.private-preview-history-reference.v1");
            reference.put("original_sha256",NativeAppEvidence.fingerprint(original));
            reference.put("complete_private_evidence_retained",true);
            reference.put("current_page_or_action_authority",false);
            out.put(key,reference);
        }
        return NativeAppEvidence.immutableMap(out);
    }
    Map<String,Object> evidence(){Map<String,Object> out=promptEvidence();out.put("provider",providerView);out.put("source_frame",frame.evidence());
        out.put("click_ids",new ArrayList<String>(clickIds));out.put("result",result);out.put("grants_service_dispatch",false);return out;}
}

