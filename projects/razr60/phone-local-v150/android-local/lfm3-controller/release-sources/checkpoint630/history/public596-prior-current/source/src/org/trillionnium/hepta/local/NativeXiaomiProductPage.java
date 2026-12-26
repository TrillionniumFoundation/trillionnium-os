package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Current native Xiaomi App facts. This parser cannot dispatch, submit an order,
 * create a result capability, prove an installed App, or complete a task.
 * The caller must own the immutable goal and exact current Frame. */
final class NativeXiaomiProductPage {
    static final String SCHEMA="hepta.native-xiaomi-product-page.v1";
    static final String IMAGE_MODAL="image_modal";
    static final String OPTIONAL_LOCATION="optional_location_prompt";
    static final String DECLINE_LOCATION="decline_optional_location_once";
    static final String HOME_LOADING="home_loading",HOME_LOADING_EXHAUSTED="home_loading_budget_exhausted";
    static final String LOGIN="native_login",LOGIN_BLOCKED="native_login_requires_user";
    static final String LOGIN_EXIT="leave_native_login_once";
    static final String SEARCH_ICON="open_search_icon";
    private static final String TITLE="Xiaomi路由器AX3000T";
    private static final String VIEW="android.view.ViewGroup";
    private static final String TEXT="android.widget.TextView";
    private static final String MONEY="(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?";
    private static final Pattern NUMBER=Pattern.compile(MONEY);
    private static final Pattern SECONDARY=Pattern.compile("[¥￥]("+MONEY+")");
    private static final Pattern DETAIL=Pattern.compile("("+MONEY+")元划线价("+MONEY+")元");
    private static final Pattern PROMOTION=Pattern.compile("(?:分期最高减"+MONEY+"元|分期立减|预计得[0-9]{1,8}米金)");
    private static final Pattern DETAIL_MONEY=Pattern.compile(MONEY+"元");
    private static final Pattern DETAIL_NATIVE_PATH=Pattern.compile("0(?:/(?:0|[1-9][0-9]{0,5})){0,127}");
    private NativeXiaomiProductPage(){}

    static final class Page {
        final NativeAppEvidence.Frame frame;
        final String phase;
        final List<String> missing;
        final Set<String> clickIds;
        final Map<String,String> editValues,purposes;
        final Quote quote;
        final boolean searchIconNavigationCandidate;
        private final Map<String,Object> record;
        private Page(NativeAppEvidence.Frame frame,String phase,List<String> missing,
                Set<String> clicks,Map<String,String> edits,Map<String,String> purposes,
                Map<String,Object> actionFacts,Quote quote){
            this(frame,phase,missing,clicks,edits,purposes,actionFacts,quote,false);
        }
        private Page(NativeAppEvidence.Frame frame,String phase,List<String> missing,
                Set<String> clicks,Map<String,String> edits,Map<String,String> purposes,
                Map<String,Object> actionFacts,Quote quote,boolean searchIconNavigationCandidate){
            this.frame=frame;this.phase=phase;this.searchIconNavigationCandidate=searchIconNavigationCandidate;
            this.missing=Collections.unmodifiableList(new ArrayList<String>(missing));
            clickIds=Collections.unmodifiableSet(new LinkedHashSet<String>(clicks));
            editValues=Collections.unmodifiableMap(new LinkedHashMap<String,String>(edits));
            this.purposes=Collections.unmodifiableMap(new LinkedHashMap<String,String>(purposes));this.quote=quote;
            Map<String,Object> e=map();e.put("schema",SCHEMA);e.put("frame",frame.evidence());e.put("phase",phase);
            e.put("missing",this.missing);e.put("click_node_ids",clickIds);e.put("edit_values",editValues);
            e.put("purposes",this.purposes);e.put("current_action_source_facts",actionFacts);
            e.put("quote",quote==null?null:quote.evidence());
            e.put("installed_identity_verified_here",false);e.put("dispatch_authority",false);
            e.put("query_dispatched",false);e.put("task_completion_authority",false);
            e.put("order_submitted",false);
            if(searchIconNavigationCandidate){
                e.put("navigation_candidate","stable_search_icon");
                e.put("navigation_semantics_device_verified",false);
                e.put("fresh_search_contract_required",true);
            }
            record=frozen(e);
        }
        Map<String,Object> evidence(){return record;}
        Map<String,Object> modelView(){
            Map<String,Object> e=map();e.put("schema",SCHEMA);e.put("phase",phase);e.put("missing",missing);
            e.put("click_node_ids",clickIds);e.put("edit_values",editValues);e.put("purposes",purposes);
            if(quote!=null)e.put("current_displayed_quote",quote.modelView());
            e.put("purchase_actions_available",false);return frozen(e);
        }
    }

    static final class Quote {
        final NativeAppEvidence.Frame frame;
        final String kind,modelRaw,amountDecimal,currency,comparisonAmountDecimal,comparisonKind;
        final String fingerprint,semanticFingerprint;
        final List<Map<String,Object>> conditions;
        private final Map<String,Object> record,view;
        private Quote(NativeAppEvidence.Frame frame,String kind,NativeAppEvidence.Node model,
                String amount,String comparison,String comparisonKind,List<Map<String,Object>> conditions,
                List<Map<String,Object>> sources,Map<String,Object> membership){
            this.frame=frame;this.kind=kind;modelRaw=model.text;amountDecimal=decimal(amount);currency="CNY";
            comparisonAmountDecimal=comparison==null?null:decimal(comparison);this.comparisonKind=comparisonKind;
            this.conditions=immutableFacts(conditions);
            Map<String,Object> semantic=map();semantic.put("quote_kind",kind);semantic.put("model_raw",modelRaw);
            semantic.put("amount_decimal",amountDecimal);semantic.put("currency",currency);
            semantic.put("comparison_amount_decimal",comparisonAmountDecimal);semantic.put("comparison_kind",comparisonKind);
            List<Object> rawConditions=new ArrayList<Object>();
            for(Map<String,Object> fact:conditions)rawConditions.add(fact.get("raw"));
            semantic.put("visible_promotion_texts",rawConditions);
            semanticFingerprint=NativeAppEvidence.fingerprint(semantic);
            Map<String,Object> e=map();e.put("schema","hepta.native-xiaomi-displayed-quote.v1");
            e.put("frame",frame.evidence());e.putAll(semantic);e.put("conditions",this.conditions);
            e.put("sources",immutableFacts(sources));e.put("same_product_membership",membership);
            e.put("semantic_fingerprint",semanticFingerprint);
            e.put("currency_basis","current_pinned_Xiaomi_China_App_currency_format");
            e.put("promotions_deducted_from_amount",false);e.put("lowest_price_verified",false);
            e.put("selected_sku_verified",false);e.put("delivery_address_verified",false);
            e.put("inventory_verified",false);e.put("final_checkout_price_verified",false);
            e.put("order_submitted",false);e.put("query_dispatched",false);e.put("task_complete",false);
            fingerprint=NativeAppEvidence.fingerprint(e);e.put("fingerprint",fingerprint);record=frozen(e);
            Map<String,Object> m=map();m.putAll(semantic);m.put("scope","current_visible_App_display_only");
            m.put("promotions_deducted_from_amount",false);m.put("selected_sku_verified",false);
            m.put("final_checkout_price_verified",false);m.put("order_submitted",false);view=frozen(m);
        }
        Map<String,Object> evidence(){return record;}
        Map<String,Object> modelView(){return view;}
    }

    /** Retained switcher parser: its historical fixtures and scope are unchanged. */
    static Page inspect(NativeAppGoal goal,NativeAppEvidence.Frame frame){
        return inspect(goal,frame,false);
    }
    /** A current, exact icon can be proposed as navigation; this is not proof
     * that it opens an editor. Only a fresh existing search contract can do that. */
    static Page inspectPreferredNavigation(NativeAppGoal goal,NativeAppEvidence.Frame frame){
        return inspect(goal,frame,true);
    }
    private static Page inspect(NativeAppGoal goal,NativeAppEvidence.Frame frame,boolean preferSearchIcon){
        NativeAppEvidence.need(goal!=null&&frame!=null,"Xiaomi goal and actual frame required");
        NativeAppEvidence.need(goal.readsXiaomiProduct()
                &&NativeAppGoal.XIAOMI_PACKAGE.equals(goal.packageName)
                &&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel),"recognized literal Xiaomi product-price goal required");
        NativeAppEvidence.need(goal.ownerSha256.equals(frame.ownerSha)&&goal.packageName.equals(frame.packageName),
                "Xiaomi page differs from immutable owner/package");
        if(!frame.metadataObserved||frame.windowType!=1)return unavailable(frame,"observed_application_window_required");
        if(!frame.collectionComplete||frame.nodesTruncated)return unavailable(frame,"complete_bounded_observation_required");
        for(NativeAppEvidence.Node node:frame.nodes)
            if(!frame.packageName.equals(node.packageName))return unavailable(frame,"foreign_node_package");
        Page login=nativeLogin(frame);if(login!=null)return login;
        Page location=optionalLocation(frame);if(location!=null)return location;
        if(imageModal(frame))return page(frame,IMAGE_MODAL,"image_modal_content_unclassified",null,null);
        List<NativeAppEvidence.Node> models=exactText(frame,TITLE);
        boolean detailMarkers=uniqueText(frame,"加入购物车")!=null&&uniqueText(frame,"立即购买")!=null;
        if(detailMarkers)return detail(goal,frame,models);
        if(uniqueText(frame,"综合")!=null&&uniqueText(frame,"销量")!=null&&uniqueText(frame,"价格")!=null)
            return results(goal,frame,models);
        return inputOrHome(goal,frame,preferSearchIcon);
    }

    /** Exact complete in-App location prompt from the retained ordinary task.
     * Only the observed negative control is a candidate. This is not a system
     * permission dialog or evidence that a permission was granted or denied.
     * The Session must also verify the pinned managed-profile installation and
     * consume its existing one pre-query modal-exit budget before any dispatch. */
    private static Page optionalLocation(NativeAppEvidence.Frame frame){
        if(frame.left<=0||frame.top<=0||frame.right>=frame.width||frame.bottom>=frame.height
                ||frame.nodes.size()!=3)return null;
        NativeAppEvidence.Node message=locationNode(frame,"0/0","text_dialog_desc",
                "为了给您推荐更精准的商品和门店，我们需要您的位置信息",false);
        NativeAppEvidence.Node decline=locationNode(frame,"0/1","nav_text","暂不开启",true);
        NativeAppEvidence.Node enable=locationNode(frame,"0/2","pos_text","开启定位",true);
        if(message==null||decline==null||enable==null
                ||message.left!=decline.left||message.right!=enable.right
                ||message.bottom>=decline.top||decline.top!=enable.top||decline.bottom!=enable.bottom
                ||decline.right>=enable.left
                ||(long)decline.right-decline.left!=(long)enable.right-enable.left)return null;
        Map<String,Object> proof=map();proof.put("prompt_message",message.fact("text"));
        proof.put("decline_control",decline.fact("text"));proof.put("enable_control_not_granted",enable.fact("text"));
        proof.put("complete_observed_nodes",3);proof.put("system_permission_dialog",false);
        proof.put("location_enable_action_available",false);proof.put("fresh_home_required",true);
        Map<String,Object> facts=map();facts.put(decline.id,proof);
        return new Page(frame,OPTIONAL_LOCATION,Collections.singletonList("optional_location_prompt_observed"),
                Collections.singleton(decline.id),Collections.<String,String>emptyMap(),
                Collections.singletonMap(decline.id,DECLINE_LOCATION),facts,null);
    }
    private static NativeAppEvidence.Node locationNode(NativeAppEvidence.Frame frame,String path,
            String resource,String text,boolean clickable){
        NativeAppEvidence.Node found=null;
        for(NativeAppEvidence.Node node:frame.nodes)if(path.equals(node.path)){
            if(found!=null)return null;found=node;
        }
        if(!usable(frame,found)||!TEXT.equals(found.className)
                ||!("com.xiaomi.shop.plugin.homepage:id/"+resource).equals(found.viewId)
                ||!text.equals(found.text)||!text.equals(found.label)||!found.description.isEmpty()
                ||!"android.widget.FrameLayout".equals(found.parentClass)
                ||found.clickable!=clickable||found.editable||found.scrollable||!found.scrollDirections.isEmpty()
                ||!Boolean.FALSE.equals(found.selected)||!Boolean.FALSE.equals(found.checkable)
                ||!Boolean.FALSE.equals(found.checked))return null;
        return found;
    }

    /** Recognizes the complete observed login form for the pinned native App.
     * Only its literal return control is a navigation candidate. Login, consent,
     * account input and external-account controls never become action targets.
     */
    private static Page nativeLogin(NativeAppEvidence.Frame frame){
        if(frame.left!=0||frame.top!=0||frame.right!=frame.width||frame.bottom!=frame.height
                ||frame.nodes.size()!=13)return null;
        NativeAppEvidence.Node back=loginNode(frame,"0/0","android.widget.ImageView","back","","返回",true,false,false);
        NativeAppEvidence.Node title=loginNode(frame,"0/3/0",TEXT,"","小米账号登录","",false,false,false);
        NativeAppEvidence.Node input=loginNode(frame,"0/3/2","android.widget.AutoCompleteTextView","input","请输入手机号","",true,true,false);
        NativeAppEvidence.Node agreement=loginNode(frame,"0/3/4",TEXT,"user_agreement_hint","已阅读并同意本应用用户协议 隐私政策、小米账号用户协议 隐私政策","",false,false,false);
        NativeAppEvidence.Node next=loginNode(frame,"0/3/5","android.widget.Button","get_login_type","下一步","",true,false,false);
        NativeAppEvidence.Node password=loginNode(frame,"0/3/6","android.widget.Button","password_login","密码登录","",true,false,false);
        if(back==null||title==null||input==null||agreement==null||next==null||password==null
                ||loginNode(frame,"0/1",TEXT,"help","帮助","",true,false,false)==null
                ||loginNode(frame,"0/4",TEXT,"tv_other_login_way","其他登录方式","",false,false,false)==null
                ||loginNode(frame,"0/5","android.widget.ImageView","sdk_wechat_auth","","微信登录",true,false,false)==null
                ||loginNode(frame,"0/6","android.widget.ImageView","sdk_qq_auth","","QQ登录",true,false,false)==null
                ||loginNode(frame,"0/7","android.widget.ImageView","sdk_weibo_auth","","微博登录",true,false,false)==null
                ||loginNode(frame,"0/3/1",TEXT,"country_code","+86","",true,false,false)==null
                ||loginNode(frame,"0/3/3","android.widget.CheckBox","user_agreement_checkbox","","",true,false,true)==null)
            return null;
        Map<String,Object> facts=map();facts.put("return_control",back.fact("description"));
        facts.put("login_title",title.fact("text"));facts.put("empty_phone_prompt",input.fact("text"));
        facts.put("agreement_text",agreement.fact("text"));facts.put("next_label",next.fact("text"));
        facts.put("password_login_label",password.fact("text"));facts.put("public_browsing_requires_login_verified",false);
        facts.put("credentials_or_agreement_actions_available",false);
        return new Page(frame,LOGIN,Collections.singletonList("native_login_page_observed"),
                Collections.singleton(back.id),Collections.<String,String>emptyMap(),
                Collections.singletonMap(back.id,LOGIN_EXIT),facts,null);
    }
    private static NativeAppEvidence.Node loginNode(NativeAppEvidence.Frame frame,String path,String cls,String resource,
            String text,String description,boolean clickable,boolean editable,boolean checkable){
        NativeAppEvidence.Node found=null;
        for(NativeAppEvidence.Node node:frame.nodes)if(path.equals(node.path)){
            if(found!=null)return null;found=node;
        }
        if(!usable(frame,found)||!cls.equals(found.className)
                ||!(resource.isEmpty()?"":"com.xiaomi.shop:id/"+resource).equals(found.viewId)
                ||!text.equals(found.text)||!description.equals(found.description)
                ||!(text.isEmpty()?description:text).equals(found.label)
                ||!(path.startsWith("0/3/")?"android.widget.ScrollView":"android.widget.FrameLayout").equals(found.parentClass)
                ||found.clickable!=clickable||found.editable!=editable||found.scrollable||!found.scrollDirections.isEmpty()
                ||!Boolean.FALSE.equals(found.selected)||!Boolean.valueOf(checkable).equals(found.checkable)
                ||!Boolean.FALSE.equals(found.checked))return null;
        return found;
    }

    /** Only the observed image-window shape is classified. This does not identify
     * promotional content, a close button, consent, or a safe click. The bound
     * Session may separately permit one pre-query Back and require a fresh home.
     */
    private static boolean imageModal(NativeAppEvidence.Frame frame){
        if(frame.left<=0||frame.top<=0||frame.right>=frame.width||frame.bottom>=frame.height
                ||frame.nodes.size()!=2)return false;
        NativeAppEvidence.Node image=null,small=null;
        for(NativeAppEvidence.Node n:frame.nodes){
            // Any observed text, description, derived label, or resource id
            // rejects this path, including login/privacy/consent dialogs.
            if(!usable(frame,n)||!"android.widget.ImageView".equals(n.className)
                    ||!"android.widget.FrameLayout".equals(n.parentClass)||!n.clickable
                    ||n.editable||n.scrollable||!n.scrollDirections.isEmpty()
                    ||!n.text.isEmpty()||!n.description.isEmpty()||!n.label.isEmpty()||!n.viewId.isEmpty()
                    ||!Boolean.FALSE.equals(n.selected)||!Boolean.FALSE.equals(n.checkable)
                    ||!Boolean.FALSE.equals(n.checked))return false;
            if("0/0".equals(n.path))image=n;
            else if("0/1".equals(n.path))small=n;
            else return false;
        }
        if(image==null||small==null)return false;
        long smallWidth=(long)small.right-small.left,smallHeight=(long)small.bottom-small.top;
        long gap=(long)small.top-image.bottom;
        return image.left==frame.left&&image.top==frame.top&&image.right==frame.right
                &&small.bottom==frame.bottom&&smallWidth==smallHeight
                &&smallWidth<(long)image.right-image.left&&smallHeight<(long)image.bottom-image.top
                &&(long)small.left+small.right==(long)frame.left+frame.right
                &&gap>0&&gap<=smallHeight;
    }

    private static Page detail(NativeAppGoal goal,NativeAppEvidence.Frame frame,List<NativeAppEvidence.Node> models){
        if(models.size()!=1)return page(frame,"product_detail_unverified","unique_visible_exact_product_title_required",null,null);
        NativeAppEvidence.Node model=models.get(0),price=null;Matcher priceMatch=null;
        if("0/0/6".equals(model.path)&&"android.widget.ScrollView".equals(model.parentClass))
            return sealedObservedMirroredDetail(frame,model);
        for(NativeAppEvidence.Node node:frame.nodes){
            Matcher found=DETAIL.matcher(node.description);
            if(usable(frame,node)&&VIEW.equals(node.className)&&!node.clickable&&found.matches()){
                if(price!=null)return page(frame,"product_detail_unverified","unique_accessible_price_description_required",null,null);
                price=node;priceMatch=found;
            }
        }
        if(price==null)return page(frame,"product_detail_unverified","unambiguous_accessible_price_description_required",null,null);
        String block=commonParent(price.path,model.path);
        if(block==null||distance(price.path,block)!=2||distance(model.path,block)!=2
                ||!VIEW.equals(price.parentClass)||!VIEW.equals(model.parentClass)
                ||price.top>=model.top||price.bottom>model.bottom)
            return page(frame,"product_detail_unverified","title_and_price_product_block_not_proved",null,null);
        for(NativeAppEvidence.Node node:frame.nodes){
            if(!under(node.path,block)||!usable(frame,node)||node==model)continue;
            if(node.text.startsWith("Xiaomi路由器")||DETAIL.matcher(node.description).matches()&&node!=price)
                return page(frame,"product_detail_unverified","ambiguous_product_block",null,null);
        }
        List<Map<String,Object>> sources=new ArrayList<Map<String,Object>>();
        sources.add(model.fact("text"));sources.add(price.fact("description"));
        List<Map<String,Object>> ignoredRichText=new ArrayList<Map<String,Object>>();
        for(NativeAppEvidence.Node node:frame.nodes){
            if(usable(frame,node)&&TEXT.equals(node.className)&&parent(node.path).equals(price.path)&&!node.text.isEmpty()){
                // This renderer concatenates styled spans (actual example:
                // "￥1590￥199"). It is retained, never parsed as the amount.
                ignoredRichText.add(node.fact("text"));
            }
        }
        Map<String,Object> membership=map();membership.put("native_common_product_block_path",block);
        membership.put("model_fact",model.fact("text"));membership.put("price_fact",price.fact("description"));
        membership.put("price_source","complete_accessibility_description");
        membership.put("merged_child_text_used_as_amount",false);membership.put("ignored_merged_child_text",ignoredRichText);
        membership.put("offscreen_sku_or_address_used",false);
        try{
            Quote quote=new Quote(frame,"detail_display",model,priceMatch.group(1),priceMatch.group(2),
                    "explicit_strikethrough_label",promotions(frame),sources,membership);
            return page(frame,"product_detail_quote",null,null,quote);
        }catch(IllegalArgumentException invalidAmount){
            return page(frame,"product_detail_unverified","invalid_observed_amount",null,null);
        }
    }


    /** One closed detail layout observed in the pinned native App: the price
     * wrapper and its only price child mirror one complete description. This
     * is structural membership, never label/string deduplication. The ordinary
     * AX receipt already seals both complete censuses; no age is refreshed. */
    private static Page sealedMirroredDetail(NativeAppEvidence.Frame frame,NativeAppEvidence.Node model){
        Map<String,Map<?,?>> raw=sealedDetailCensus(frame);
        if(raw==null)return page(frame,"product_detail_unverified","sealed_complete_detail_census_required",null,null);
        Map<String,NativeAppEvidence.Node> retained=new LinkedHashMap<String,NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node node:frame.nodes)retained.put(node.path,node);
        String block="0/0",pricePath=block+"/2",mirrorPath=pricePath+"/0",richPath=mirrorPath+"/0";
        NativeAppEvidence.Node scroll=retained.get(block),price=retained.get(pricePath),mirror=retained.get(mirrorPath);
        NativeAppEvidence.Node rich=retained.get(richPath),subsidy=retained.get(pricePath+"/1"),subsidyText=retained.get(pricePath+"/1/0");
        Map<?,?> root=raw.get("0");
        if(!sealedBox(root,frame.left,frame.top,frame.right,frame.bottom)
                ||!sealedPassive(root,"android.widget.FrameLayout",false,false)||!sealedInteger(root,"children",12)
                ||!detailRole(frame,raw,scroll,"android.widget.ScrollView",22,false,true)
                ||!sealedInside(raw.get(block),root)||!detailEmpty(scroll)
                ||!detailRole(frame,raw,price,VIEW,2,false,false)||!price.within(scroll)||!price.text.isEmpty()||!price.viewId.isEmpty()
                ||!detailRole(frame,raw,mirror,VIEW,1,false,false)||!mirror.within(price)||!mirror.text.isEmpty()||!mirror.viewId.isEmpty()
                ||!detailRole(frame,raw,rich,TEXT,0,false,false)||!rich.within(mirror)||rich.text.isEmpty()
                ||!rich.description.isEmpty()||!rich.viewId.isEmpty()
                ||!detailRole(frame,raw,subsidy,VIEW,1,true,false)||!subsidy.within(price)||!detailEmpty(subsidy)
                ||!detailRole(frame,raw,subsidyText,TEXT,0,false,false)||!subsidyText.within(subsidy)
                ||!"实名后可享补贴".equals(subsidyText.text)||!subsidyText.description.isEmpty()||!subsidyText.viewId.isEmpty()
                ||!subsidyText.text.equals(subsidy.label)||rich.right>subsidy.left
                ||!detailRole(frame,raw,model,TEXT,0,false,false)||!model.within(scroll)
                ||!TITLE.equals(model.text)||!model.description.isEmpty()||!model.viewId.isEmpty()
                ||!block.equals(parent(price.path))||!block.equals(parent(model.path))
                ||price.bottom>=model.top||!price.description.equals(mirror.description)
                ||!price.label.equals(price.description)||!mirror.label.equals(mirror.description))
            return page(frame,"product_detail_unverified","mirrored_price_and_direct_title_membership_required",null,null);
        Matcher amount=DETAIL.matcher(price.description);
        if(!amount.matches())return page(frame,"product_detail_unverified","complete_mirrored_price_description_required",null,null);
        if(!("￥"+amount.group(1)+"0￥"+amount.group(2)).equals(rich.text))
            return page(frame,"product_detail_unverified","known_mirrored_rich_renderer_required",null,null);
        // The intervening rows belong to this one price/title group. Neither a
        // second product/card nor a different price can be hidden in the gap.
        NativeAppEvidence.Node government=retained.get(block+"/3"),benefits=retained.get(block+"/4");
        NativeAppEvidence.Node reward=retained.get(block+"/4/0"),more=retained.get(block+"/4/1"),gap=retained.get(block+"/5");
        if(!detailRole(frame,raw,government,TEXT,0,false,false)||!government.within(scroll)
                ||!"政府补贴至高减10%".equals(government.text)||!government.description.isEmpty()||!government.viewId.isEmpty()
                ||!detailRole(frame,raw,benefits,VIEW,2,true,false)||!benefits.within(scroll)||!detailEmpty(benefits)
                ||!detailRole(frame,raw,reward,TEXT,0,false,false)||!reward.within(benefits)
                ||!reward.text.matches("预计得[0-9]{1,8}米金")||!reward.description.isEmpty()||!reward.viewId.isEmpty()
                ||!detailRole(frame,raw,more,TEXT,0,false,false)||!more.within(benefits)
                ||!"更多优惠".equals(more.text)||!more.description.isEmpty()||!more.viewId.isEmpty()
                ||!detailRole(frame,raw,gap,VIEW,0,true,false)||!gap.within(scroll)||!detailEmpty(gap)||!gap.label.isEmpty()
                ||price.bottom>government.top||government.bottom>benefits.top||benefits.bottom>gap.top||gap.bottom>model.top)
            return page(frame,"product_detail_unverified","single_detail_price_title_group_required",null,null);
        String[] features={"① 满血WiFi6，3000兆级无线速率","② 小米自研Mesh技术，全屋毫秒级，无缝漫游","③ 多设备畅玩不抢网"};
        int previousBottom=model.bottom;
        for(int i=0;i<features.length;i++){
            NativeAppEvidence.Node feature=retained.get(block+"/"+(7+i));
            if(!detailRole(frame,raw,feature,TEXT,0,false,false)||!feature.within(scroll)
                    ||!features[i].equals(feature.text)||!feature.description.isEmpty()||!feature.viewId.isEmpty()
                    ||feature.top<previousBottom)return page(frame,"product_detail_unverified","same_detail_product_features_required",null,null);
            previousBottom=feature.bottom;
        }
        NativeAppEvidence.Node condition=retained.get("0/5");
        if(!detailRole(frame,raw,condition,TEXT,0,false,false)||!condition.description.isEmpty()||!condition.viewId.isEmpty()
                ||!"实名后可立享补贴，至高可减10%".equals(condition.text)||condition.top<scroll.bottom)
            return page(frame,"product_detail_unverified","observed_detail_condition_required",null,null);
        String[] footer={"加入购物车","立即购买"};
        for(int i=0;i<footer.length;i++){
            String path="0/"+(10+i);NativeAppEvidence.Node button=retained.get(path),label=retained.get(path+"/0");
            if(!detailRole(frame,raw,button,VIEW,1,true,false)||!detailEmpty(button)
                    ||!detailRole(frame,raw,label,TEXT,0,false,false)||!label.within(button)
                    ||!footer[i].equals(label.text)||!label.description.isEmpty()||!label.viewId.isEmpty()
                    ||!footer[i].equals(button.label)||button.top<condition.bottom)
                return page(frame,"product_detail_unverified","single_detail_footer_required",null,null);
        }
        int descriptions=0;
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String path=entry.getKey();Map<?,?> row=entry.getValue();
            Object t=row.get("text"),d=row.get("description");
            if(!(t instanceof String)||!(d instanceof String))return page(frame,"product_detail_unverified","complete_detail_literal_fields_required",null,null);
            String text=(String)t,description=(String)d;
            if(text.startsWith("Xiaomi路由器")||description.startsWith("Xiaomi路由器")){
                boolean originalTitle=model.path.equals(path)&&TITLE.equals(text)&&description.isEmpty();
                // Offscreen selected-SKU text is a separate observed role. It
                // never supplies a title, SKU, stock or address assertion.
                boolean hiddenSelected="0/0/16/0".equals(path)&&("已选").equals(raw.get("0/0/15").get("text"))
                        &&(TITLE+" ").equals(text)&&description.isEmpty()&&TEXT.equals(row.get("class"))
                        &&VIEW.equals(row.get("parent_class"))&&sealedInteger(row,"children",0)
                        &&Boolean.FALSE.equals(row.get("visible"))&&row.get("ref_signature_sha256")==null;
                if(!originalTitle&&!hiddenSelected)return page(frame,"product_detail_unverified","competing_detail_product_required_absent",null,null);
            }
            if(DETAIL.matcher(description).matches()){
                if(!(pricePath.equals(path)||mirrorPath.equals(path))||!price.description.equals(description))
                    return page(frame,"product_detail_unverified","competing_detail_price_required_absent",null,null);
                descriptions++;
            }else if(detailMoney(description))return page(frame,"product_detail_unverified","competing_detail_description_required_absent",null,null);
            if(detailMoney(text)&&!richPath.equals(path)&&!PROMOTION.matcher(text).matches())
                return page(frame,"product_detail_unverified","competing_detail_text_price_required_absent",null,null);
        }
        if(descriptions!=2)return page(frame,"product_detail_unverified","exact_parent_child_price_pair_required",null,null);
        List<Map<String,Object>> sources=new ArrayList<Map<String,Object>>();
        sources.add(model.fact("text"));sources.add(price.fact("description"));sources.add(mirror.fact("description"));
        List<Map<String,Object>> conditions=new ArrayList<Map<String,Object>>(promotions(frame));
        conditions.add(subsidyText.fact("text"));conditions.add(government.fact("text"));conditions.add(condition.fact("text"));
        Map<String,Object> membership=map();
        membership.put("shape","sealed_native_ax_scroll_detail_mirrored_price_v1");
        membership.put("sealed_receipt_sha256",sealedProductReceiptSha(frame));
        if(frame.pixelNativeCensus!=null){
            membership.put("shape","sealed_pixel_native_scroll_detail_mirrored_price_v1");
            membership.put("capture_kind",ObservationCaptureEvidence.PIXELS);
            membership.put("native_ax_capture_claimed",false);
        }
        membership.put("original_capture_elapsed_ms",frame.capturedElapsedMs);
        membership.put("complete_raw_nodes",raw.size());membership.put("retained_nodes",frame.nodes.size());
        membership.put("native_common_product_block_path",block);membership.put("model_fact",model.fact("text"));
        membership.put("price_fact",price.fact("description"));membership.put("mirror_price_fact",mirror.fact("description"));
        membership.put("complete_price_subtree_paths",java.util.Arrays.asList(pricePath,mirrorPath,richPath,pricePath+"/1",pricePath+"/1/0"));
        membership.put("price_source","complete_equal_parent_child_accessibility_descriptions");
        membership.put("merged_child_text_used_as_amount",false);membership.put("ignored_merged_child_text",Collections.singletonList(rich.fact("text")));
        membership.put("offscreen_sku_or_address_used",false);membership.put("creates_node_reference",false);membership.put("grants_action_authority",false);
        try{
            return page(frame,"product_detail_quote",null,null,new Quote(frame,"detail_display",model,amount.group(1),amount.group(2),
                    "explicit_strikethrough_label",conditions,sources,membership));
        }catch(IllegalArgumentException invalidAmount){
            return page(frame,"product_detail_unverified","invalid_observed_amount",null,null);
        }
    }
    /** A distinct complete layout, observed in the same pinned App. Unknown
     * layouts still follow the unchanged old branch and remain fail closed. */
    private static Page sealedObservedMirroredDetail(NativeAppEvidence.Frame frame,NativeAppEvidence.Node model){
        Map<String,Map<?,?>> raw=sealedDetailCensus(frame);
        if(raw!=null&&raw.get("0/0/2/1/0")!=null&&"立即分期购".equals(raw.get("0/0/2/1/0").get("text")))
            return sealedInstallmentMirroredDetail(frame,model,raw);
        if(raw!=null&&raw.get("0/0/19")!=null&&"已选".equals(raw.get("0/0/19").get("text")))
            return sealedTradeInMirroredDetail(frame,model,raw);
        return sealedMirroredDetail(frame,model);
    }

    /** Current displayed price in the observed installment layout. Only the
     * price/title membership and its competing monetary facts are material;
     * unrelated marketing siblings do not define the whole page shape.
     * This read-only parser never offers the financing or purchase controls. */
    private static Page sealedInstallmentMirroredDetail(NativeAppEvidence.Frame frame,NativeAppEvidence.Node model,
            Map<String,Map<?,?>> raw){
        if(raw==null)return page(frame,"product_detail_unverified","sealed_complete_detail_census_required",null,null);
        Map<String,NativeAppEvidence.Node> retained=new LinkedHashMap<String,NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node node:frame.nodes)retained.put(node.path,node);
        String block="0/0",pricePath=block+"/2",mirrorPath=pricePath+"/0",richPath=mirrorPath+"/0";
        NativeAppEvidence.Node scroll=retained.get(block),price=retained.get(pricePath),mirror=retained.get(mirrorPath);
        NativeAppEvidence.Node rich=retained.get(richPath),finance=retained.get(pricePath+"/1"),financeLabel=retained.get(pricePath+"/1/0");
        Map<?,?> root=raw.get("0");
        if(!sealedBox(root,frame.left,frame.top,frame.right,frame.bottom)
                ||!sealedPassive(root,"android.widget.FrameLayout",false,false)
                ||!usable(frame,scroll)||!sealedPassive(raw.get(block),"android.widget.ScrollView",false,true)
                ||!sealedInside(raw.get(block),root)||!detailEmpty(scroll)
                ||!detailRole(frame,raw,price,VIEW,2,false,false)||!price.within(scroll)||!price.text.isEmpty()||!price.viewId.isEmpty()
                ||!detailRole(frame,raw,mirror,VIEW,1,false,false)||!mirror.within(price)||!mirror.text.isEmpty()||!mirror.viewId.isEmpty()
                ||!detailRole(frame,raw,rich,TEXT,0,false,false)||!rich.within(mirror)||rich.text.isEmpty()
                ||!rich.description.isEmpty()||!rich.viewId.isEmpty()
                ||!detailRole(frame,raw,finance,VIEW,1,true,false)||!finance.within(price)||!detailEmpty(finance)
                ||!detailRole(frame,raw,financeLabel,TEXT,0,false,false)||!financeLabel.within(finance)
                ||!"立即分期购".equals(financeLabel.text)||!financeLabel.description.isEmpty()||!financeLabel.viewId.isEmpty()
                ||!financeLabel.text.equals(finance.label)||rich.right>finance.left
                ||!detailRole(frame,raw,model,TEXT,0,false,false)||!model.within(scroll)
                ||!TITLE.equals(model.text)||!model.description.isEmpty()||!model.viewId.isEmpty()
                ||!block.equals(parent(price.path))||!block.equals(parent(model.path))
                ||price.bottom>=model.top||!price.description.equals(mirror.description)
                ||!price.label.equals(price.description)||!mirror.label.equals(mirror.description))
            return page(frame,"product_detail_unverified","installment_price_and_direct_title_membership_required",null,null);
        Matcher amount=DETAIL.matcher(price.description);
        if(!amount.matches())return page(frame,"product_detail_unverified","complete_mirrored_price_description_required",null,null);
        if(!("￥"+amount.group(1)+"0￥"+amount.group(2)).equals(rich.text))
            return page(frame,"product_detail_unverified","known_mirrored_rich_renderer_required",null,null);

        NativeAppEvidence.Node cart=detailFooterControl(frame,raw,"加入购物车",scroll);
        NativeAppEvidence.Node buy=detailFooterControl(frame,raw,"立即购买",scroll);
        if(cart==null||buy==null||cart==buy||cart.right>buy.left)
            return page(frame,"product_detail_unverified","separate_observed_detail_purchase_footer_required",null,null);

        Set<String> installmentTerms=new LinkedHashSet<String>();
        List<Map<String,Object>> conditions=new ArrayList<Map<String,Object>>(promotions(frame));
        for(NativeAppEvidence.Node node:frame.nodes){
            if(!usable(frame,node)||!under(node.path,block)||!node.within(scroll))continue;
            if(node.text.matches("最高享[1-9][0-9]?期免息，低至"+MONEY+"元/期")){
                if(!detailInstallmentCondition(frame,raw,retained,node,scroll,model))
                    return page(frame,"product_detail_unverified","explicit_installment_activity_membership_required",null,null);
                installmentTerms.add(node.path);conditions.add(node.fact("text"));
            }else if(node.text.matches("至高享[1-9][0-9]?期免息")&&TEXT.equals(node.className)
                    &&!node.clickable&&!node.editable&&!node.scrollable&&node.description.isEmpty()
                    &&node.top>=price.bottom&&node.bottom<=model.top)conditions.add(node.fact("text"));
        }
        int descriptions=0;
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String path=entry.getKey();Map<?,?> row=entry.getValue();
            Object t=row.get("text"),d=row.get("description");
            if(!(t instanceof String)||!(d instanceof String))
                return page(frame,"product_detail_unverified","complete_detail_literal_fields_required",null,null);
            String text=(String)t,description=(String)d;
            if(text.startsWith("Xiaomi路由器")||description.startsWith("Xiaomi路由器")){
                boolean originalTitle=model.path.equals(path)&&TITLE.equals(text)&&description.isEmpty();
                // The observed clipped selection row supplies no selected SKU,
                // quantity, inventory or delivery claim.
                Map<?,?> marker=raw.get(block+"/15");
                boolean hiddenSelected=(block+"/16/0").equals(path)&&marker!=null&&"已选".equals(marker.get("text"))
                        &&(TITLE+" ").equals(text)&&description.isEmpty()&&TEXT.equals(row.get("class"))
                        &&VIEW.equals(row.get("parent_class"))&&sealedInteger(row,"children",0)
                        &&Boolean.FALSE.equals(row.get("visible"))&&row.get("ref_signature_sha256")==null;
                if(!originalTitle&&!hiddenSelected)
                    return page(frame,"product_detail_unverified","competing_detail_product_required_absent",null,null);
            }
            if(DETAIL.matcher(description).matches()){
                if(!(pricePath.equals(path)||mirrorPath.equals(path))||!price.description.equals(description))
                    return page(frame,"product_detail_unverified","competing_detail_price_required_absent",null,null);
                descriptions++;
            }else if(detailMoney(description))
                return page(frame,"product_detail_unverified","competing_detail_description_required_absent",null,null);
            if(detailMoney(text)&&!richPath.equals(path)&&!PROMOTION.matcher(text).matches()&&!installmentTerms.contains(path))
                return page(frame,"product_detail_unverified","competing_detail_text_price_required_absent",null,null);
        }
        if(descriptions!=2)return page(frame,"product_detail_unverified","exact_parent_child_price_pair_required",null,null);
        List<Map<String,Object>> sources=new ArrayList<Map<String,Object>>();
        sources.add(model.fact("text"));sources.add(price.fact("description"));sources.add(mirror.fact("description"));
        Map<String,Object> membership=map();
        membership.put("shape",frame.pixelNativeCensus==null?"sealed_native_ax_scroll_installment_detail_mirrored_price_v1"
                :"sealed_pixel_native_scroll_installment_detail_mirrored_price_v1");
        membership.put("sealed_receipt_sha256",sealedProductReceiptSha(frame));
        membership.put("capture_kind",frame.captureKind);membership.put("original_capture_elapsed_ms",frame.capturedElapsedMs);
        membership.put("complete_raw_nodes",raw.size());membership.put("retained_nodes",frame.nodes.size());
        membership.put("native_common_product_block_path",block);membership.put("model_fact",model.fact("text"));
        membership.put("price_fact",price.fact("description"));membership.put("mirror_price_fact",mirror.fact("description"));
        membership.put("complete_price_subtree_paths",java.util.Arrays.asList(pricePath,mirrorPath,richPath,pricePath+"/1",pricePath+"/1/0"));
        membership.put("price_source","complete_equal_parent_child_accessibility_descriptions");
        membership.put("merged_child_text_used_as_amount",false);membership.put("ignored_merged_child_text",Collections.singletonList(rich.fact("text")));
        membership.put("financing_control",financeLabel.fact("text"));membership.put("financing_control_offered",false);
        membership.put("explicit_installment_condition_paths",new ArrayList<String>(installmentTerms));
        membership.put("installment_amount_used_as_price",false);membership.put("installment_total_inferred",false);
        membership.put("offscreen_sku_or_address_used",false);membership.put("creates_node_reference",false);membership.put("grants_action_authority",false);
        try{
            return page(frame,"product_detail_quote",null,null,new Quote(frame,"detail_display",model,amount.group(1),amount.group(2),
                    "explicit_strikethrough_label",conditions,sources,membership));
        }catch(IllegalArgumentException invalidAmount){
            return page(frame,"product_detail_unverified","invalid_observed_amount",null,null);
        }
    }
    /** Footer roles are visible direct controls below this product viewport.
     * They identify a detail page, but are never offered as query actions. */
    private static NativeAppEvidence.Node detailFooterControl(NativeAppEvidence.Frame frame,Map<String,Map<?,?>> raw,
            String text,NativeAppEvidence.Node scroll){
        NativeAppEvidence.Node label=uniqueText(frame,text),button=label==null?null:clickAncestor(frame,label);
        if(button==null||!"0".equals(parent(button.path))||!button.path.equals(parent(label.path))
                ||!"android.widget.FrameLayout".equals(button.parentClass)||!VIEW.equals(label.parentClass)
                ||!detailRole(frame,raw,button,VIEW,1,true,false)||!detailEmpty(button)
                ||!detailRole(frame,raw,label,TEXT,0,false,false)||!label.within(button)
                ||!label.description.isEmpty()||!label.viewId.isEmpty()||!text.equals(button.label)
                ||button.top<scroll.bottom)return null;
        return button;
    }
    /** One complete observed activity group. Its per-period number is a
     * condition, never an alternative item price or inferred checkout total. */
    private static boolean detailInstallmentCondition(NativeAppEvidence.Frame frame,Map<String,Map<?,?>> raw,
            Map<String,NativeAppEvidence.Node> retained,NativeAppEvidence.Node terms,
            NativeAppEvidence.Node scroll,NativeAppEvidence.Node model){
        String groupPath=parent(terms.path);
        NativeAppEvidence.Node group=retained.get(groupPath),activity=retained.get(groupPath+"/0"),label=retained.get(groupPath+"/1");
        return scroll.path.equals(parent(groupPath))&&(groupPath+"/2").equals(terms.path)
                &&detailRole(frame,raw,group,VIEW,3,true,false)&&detailEmpty(group)&&group.within(scroll)
                &&detailRole(frame,raw,activity,TEXT,0,false,false)&&activity.within(group)
                &&"活动".equals(activity.text)&&activity.description.isEmpty()&&activity.viewId.isEmpty()
                &&detailRole(frame,raw,label,TEXT,0,false,false)&&label.within(group)
                &&"分期免息".equals(label.text)&&label.description.isEmpty()&&label.viewId.isEmpty()
                &&detailRole(frame,raw,terms,TEXT,0,false,false)&&terms.within(group)
                &&terms.description.isEmpty()&&terms.viewId.isEmpty()
                &&activity.right<=label.left&&label.right<=terms.left&&group.top>=model.bottom;
    }

    private static Page sealedTradeInMirroredDetail(NativeAppEvidence.Frame frame,NativeAppEvidence.Node model,
            Map<String,Map<?,?>> raw){
        if(raw==null)
            return page(frame,"product_detail_unverified","complete_observed_trade_in_detail_membership_required",null,null);
        Map<String,NativeAppEvidence.Node> retained=new LinkedHashMap<String,NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node node:frame.nodes)retained.put(node.path,node);
        String block="0/0",pricePath=block+"/2",mirrorPath=pricePath+"/0",richPath=mirrorPath+"/0";
        NativeAppEvidence.Node scroll=retained.get(block),price=retained.get(pricePath),mirror=retained.get(mirrorPath);
        NativeAppEvidence.Node rich=retained.get(richPath),subsidy=retained.get(pricePath+"/1"),subsidyText=retained.get(pricePath+"/1/0");
        // Two observed offers share this price/title and selected-entry group.
        // Their marketing/footer presentation is not a whole-page node count.
        boolean serviceOffer=subsidyText!=null&&"点击领换新补贴".equals(subsidyText.text);
        Map<?,?> root=raw.get("0");
        if(!sealedBox(root,frame.left,frame.top,frame.right,frame.bottom)
                ||!sealedPassive(root,"android.widget.FrameLayout",false,false)
                ||!usable(frame,scroll)||!sealedPassive(raw.get(block),"android.widget.ScrollView",false,true)
                ||!sealedInside(raw.get(block),root)||!detailEmpty(scroll)
                ||!detailRole(frame,raw,price,VIEW,2,false,false)||!price.within(scroll)||!price.text.isEmpty()||!price.viewId.isEmpty()
                ||!detailRole(frame,raw,mirror,VIEW,1,false,false)||!mirror.within(price)||!mirror.text.isEmpty()||!mirror.viewId.isEmpty()
                ||!detailRole(frame,raw,rich,TEXT,0,false,false)||!rich.within(mirror)||rich.text.isEmpty()
                ||!rich.description.isEmpty()||!rich.viewId.isEmpty()
                ||!detailRole(frame,raw,subsidy,VIEW,1,true,false)||!subsidy.within(price)||!detailEmpty(subsidy)
                ||!detailRole(frame,raw,subsidyText,TEXT,0,false,false)||!subsidyText.within(subsidy)
                ||!(serviceOffer?"点击领换新补贴":"下单享补贴").equals(subsidyText.text)
                ||!subsidyText.description.isEmpty()||!subsidyText.viewId.isEmpty()
                ||!subsidyText.text.equals(subsidy.label)||rich.right>subsidy.left
                ||!detailRole(frame,raw,model,TEXT,0,false,false)||!model.within(scroll)
                ||!TITLE.equals(model.text)||!model.description.isEmpty()||!model.viewId.isEmpty()
                ||!block.equals(parent(price.path))||!block.equals(parent(model.path))
                ||price.bottom>=model.top||!price.description.equals(mirror.description)
                ||!price.label.equals(price.description)||!mirror.label.equals(mirror.description))
            return page(frame,"product_detail_unverified","mirrored_price_and_direct_title_membership_required",null,null);
        Matcher amount=DETAIL.matcher(price.description);
        if(!amount.matches())return page(frame,"product_detail_unverified","complete_mirrored_price_description_required",null,null);
        if(!("￥"+amount.group(1)+"0￥"+amount.group(2)).equals(rich.text))
            return page(frame,"product_detail_unverified","known_mirrored_rich_renderer_required",null,null);
        // The intervening rows belong to this one price/title group. Neither a
        // second product/card nor a different price can be hidden in the gap.
        NativeAppEvidence.Node offerLine=retained.get(block+"/3"),benefits=retained.get(block+"/4");
        NativeAppEvidence.Node reward=retained.get(block+"/4/0"),more=retained.get(block+"/4/1"),gap=retained.get(block+"/5");
        if(!detailRole(frame,raw,offerLine,TEXT,0,false,false)||!offerLine.within(scroll)
                ||!(serviceOffer?"换新补贴可享上门服务！ | 至高享3期免息"
                    :"政府补贴至高减10% | 换新补贴可享上门服务！ | 至高享3期免息").equals(offerLine.text)
                ||!offerLine.description.isEmpty()||!offerLine.viewId.isEmpty()
                ||!detailRole(frame,raw,benefits,VIEW,2,true,false)||!benefits.within(scroll)||!detailEmpty(benefits)
                ||!detailRole(frame,raw,reward,TEXT,0,false,false)||!reward.within(benefits)
                ||!reward.text.matches("预计得[0-9]{1,8}米金")||!reward.description.isEmpty()||!reward.viewId.isEmpty()
                ||!detailRole(frame,raw,more,TEXT,0,false,false)||!more.within(benefits)
                ||!"更多优惠".equals(more.text)||!more.description.isEmpty()||!more.viewId.isEmpty()
                ||!detailRole(frame,raw,gap,VIEW,0,true,false)||!gap.within(scroll)||!detailEmpty(gap)||!gap.label.isEmpty()
                ||price.bottom>offerLine.top||offerLine.bottom>benefits.top||benefits.bottom>gap.top||gap.bottom>model.top)
            return page(frame,"product_detail_unverified","single_detail_price_title_group_required",null,null);
        String[] features={"① 满血WiFi6，3000兆级无线速率","② 小米自研Mesh技术，全屋毫秒级，无缝漫游","③ 多设备畅玩不抢网"};
        int previousBottom=model.bottom;
        for(int i=0;i<features.length;i++){
            NativeAppEvidence.Node feature=retained.get(block+"/"+(7+i));
            if(!detailRole(frame,raw,feature,TEXT,0,false,false)||!feature.within(scroll)
                    ||!features[i].equals(feature.text)||!feature.description.isEmpty()||!feature.viewId.isEmpty()
                    ||feature.top<previousBottom)return page(frame,"product_detail_unverified","same_detail_product_features_required",null,null);
            previousBottom=feature.bottom;
        }
        NativeAppEvidence.Node condition=serviceOffer?null:retained.get("0/5");
        if(!serviceOffer&&(!detailRole(frame,raw,condition,TEXT,0,false,false)
                ||!condition.description.isEmpty()||!condition.viewId.isEmpty()
                ||!"政府补贴至高减10%".equals(condition.text)||condition.top<scroll.bottom))
            return page(frame,"product_detail_unverified","observed_detail_condition_required",null,null);
        NativeAppEvidence.Node cart=detailFooterControl(frame,raw,"加入购物车",scroll);
        NativeAppEvidence.Node buy=detailFooterControl(frame,raw,"立即购买",scroll);
        if(cart==null||buy==null||cart==buy||cart.right>buy.left
                ||(condition!=null&&(cart.top<condition.bottom||buy.top<condition.bottom)))
            return page(frame,"product_detail_unverified","single_detail_footer_required",null,null);
        // Only the observed service offer may have these three marketing rows
        // clipped visibly at the viewport edge. The activity and SKU rows stay
        // closed and hidden; no new visible target or business fact is made.
        if(!tradeInHiddenRoles(frame,raw,retained,scroll,serviceOffer))
            return page(frame,"product_detail_unverified","closed_hidden_trade_in_and_installment_roles_required",null,null);
        int descriptions=0;
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String path=entry.getKey();Map<?,?> row=entry.getValue();
            Object t=row.get("text"),d=row.get("description");
            if(!(t instanceof String)||!(d instanceof String))return page(frame,"product_detail_unverified","complete_detail_literal_fields_required",null,null);
            String text=(String)t,description=(String)d;
            if(text.startsWith("Xiaomi路由器")||description.startsWith("Xiaomi路由器")){
                boolean originalTitle=model.path.equals(path)&&TITLE.equals(text)&&description.isEmpty();
                // Offscreen selected-SKU text is a separate observed role. It
                // never supplies a title, SKU, stock or address assertion.
                boolean hiddenSelected="0/0/20/0".equals(path)&&("已选").equals(raw.get("0/0/19").get("text"))
                        &&(TITLE+" ").equals(text)&&description.isEmpty()&&TEXT.equals(row.get("class"))
                        &&VIEW.equals(row.get("parent_class"))&&sealedInteger(row,"children",0)
                        &&Boolean.FALSE.equals(row.get("visible"))&&row.get("ref_signature_sha256")==null;
                if(!originalTitle&&!hiddenSelected)return page(frame,"product_detail_unverified","competing_detail_product_required_absent",null,null);
            }
            if(DETAIL.matcher(description).matches()){
                if(!(pricePath.equals(path)||mirrorPath.equals(path))||!price.description.equals(description))
                    return page(frame,"product_detail_unverified","competing_detail_price_required_absent",null,null);
                descriptions++;
            }else if(detailMoney(description))return page(frame,"product_detail_unverified","competing_detail_description_required_absent",null,null);
            // Only the exact already-checked three-member hidden activity
            // group may contain this non-price installment wording.
            boolean hiddenInstallment="0/0/18/2".equals(path);
            if(detailMoney(text)&&!richPath.equals(path)&&!PROMOTION.matcher(text).matches()&&!hiddenInstallment)
                return page(frame,"product_detail_unverified","competing_detail_text_price_required_absent",null,null);
        }
        if(descriptions!=2)return page(frame,"product_detail_unverified","exact_parent_child_price_pair_required",null,null);
        List<Map<String,Object>> sources=new ArrayList<Map<String,Object>>();
        sources.add(model.fact("text"));sources.add(price.fact("description"));sources.add(mirror.fact("description"));
        List<Map<String,Object>> conditions=new ArrayList<Map<String,Object>>(promotions(frame));
        conditions.add(subsidyText.fact("text"));conditions.add(offerLine.fact("text"));
        if(condition!=null)conditions.add(condition.fact("text"));
        Map<String,Object> membership=map();
        membership.put("shape","sealed_native_ax_scroll_trade_in_detail_mirrored_price_v1");
        membership.put("sealed_receipt_sha256",sealedProductReceiptSha(frame));
        if(frame.pixelNativeCensus!=null){
            membership.put("shape","sealed_pixel_native_scroll_trade_in_detail_mirrored_price_v1");
            membership.put("capture_kind",ObservationCaptureEvidence.PIXELS);
            membership.put("native_ax_capture_claimed",false);
        }
        membership.put("original_capture_elapsed_ms",frame.capturedElapsedMs);
        membership.put("complete_raw_nodes",raw.size());membership.put("retained_nodes",frame.nodes.size());
        membership.put("native_common_product_block_path",block);membership.put("model_fact",model.fact("text"));
        membership.put("price_fact",price.fact("description"));membership.put("mirror_price_fact",mirror.fact("description"));
        membership.put("complete_price_subtree_paths",java.util.Arrays.asList(pricePath,mirrorPath,richPath,pricePath+"/1",pricePath+"/1/0"));
        membership.put("price_source","complete_equal_parent_child_accessibility_descriptions");
        membership.put("merged_child_text_used_as_amount",false);membership.put("ignored_merged_child_text",Collections.singletonList(rich.fact("text")));
        membership.put("ignored_hidden_installment_group",java.util.Arrays.asList(
                raw.get("0/0/18"),raw.get("0/0/18/0"),raw.get("0/0/18/1"),raw.get("0/0/18/2")));
        membership.put("hidden_installment_used_as_amount",false);
        membership.put("trade_in_offer_variant",serviceOffer?"home_service_offer":"government_subsidy_offer");
        membership.put("subsidy_controls_offered",false);
        membership.put("offscreen_selected_sku_or_quantity_used",false);
        membership.put("offscreen_sku_or_address_used",false);membership.put("creates_node_reference",false);membership.put("grants_action_authority",false);
        try{
            return page(frame,"product_detail_quote",null,null,new Quote(frame,"detail_display",model,amount.group(1),amount.group(2),
                    "explicit_strikethrough_label",conditions,sources,membership));
        }catch(IllegalArgumentException invalidAmount){
            return page(frame,"product_detail_unverified","invalid_observed_amount",null,null);
        }
    }
    /** A source-bound description of the one observed hidden-entry layout.
     * This is not a visible selector, NodeRef, dispatch permit, or SKU fact. */
    static final class TradeInDetailLayout {
        final NavigationAx source;
        final NativeAppEvidence.Frame frame;
        final String scrollPath="0/0",selectedLabelPath="0/0/19",entryPath="0/0/20";
        final String selectedTitlePath="0/0/20/0",quantityPath="0/0/20/1";
        private TradeInDetailLayout(NavigationAx source){this.source=source;frame=source.frame;}
        private TradeInDetailLayout(NativeAppEvidence.Frame frame){source=null;this.frame=frame;}
    }
    static TradeInDetailLayout sealedTradeInDetailLayout(NavigationAx source){
        if(source==null)return null;
        List<NativeAppEvidence.Node> models=exactText(source.frame,TITLE);
        if(models.size()!=1||!"0/0/6".equals(models.get(0).path)
                ||!"android.widget.ScrollView".equals(models.get(0).parentClass))return null;
        Page observed=sealedTradeInMirroredDetail(source.frame,models.get(0),source.rows);
        return observed.quote==null?null:new TradeInDetailLayout(source);
    }

    static TradeInDetailLayout sealedTradeInDetailLayout(NativeAppEvidence.Frame frame){
        if(frame==null)return null;
        Map<String,Map<?,?>> rows=sealedDetailCensus(frame);if(rows==null)return null;
        List<NativeAppEvidence.Node> models=exactText(frame,TITLE);
        if(models.size()!=1||!"0/0/6".equals(models.get(0).path)
                ||!"android.widget.ScrollView".equals(models.get(0).parentClass))return null;
        Page observed=sealedTradeInMirroredDetail(frame,models.get(0),rows);
        return observed.quote==null?null:new TradeInDetailLayout(frame);
    }

    static boolean sealedNavigationProjection(NativeAppEvidence.Frame frame){
        return frame!=null&&sealedDetailCensus(frame)!=null;
    }

    /** Complete observed groups. Hidden activity/selection rows and clipped
     * service-offer marketing stay read-only; this creates no NodeRef. */
    private static boolean tradeInHiddenRoles(NativeAppEvidence.Frame frame,Map<String,Map<?,?>> raw,
            Map<String,NativeAppEvidence.Node> retained,NativeAppEvidence.Node scroll,boolean serviceOffer){
        String block="0/0";
        String[] labels={"一站式换新，省心更贴心","享上门服务","以旧换新更超值"};
        for(int i=0;i<labels.length;i++)
            if(!tradeInClippedRole(frame,raw,retained,block+"/"+(14+i),scroll,TEXT,0,false,labels[i],serviceOffer&&i==0))return false;
        Map<?,?> exchange=raw.get(block+"/17"),exchangeText=raw.get(block+"/17/0");
        if(!tradeInClippedRole(frame,raw,retained,block+"/17",scroll,VIEW,1,true,"",serviceOffer)
                ||!tradeInClippedRole(frame,raw,retained,block+"/17/0",scroll,TEXT,0,false,"立即换新",serviceOffer)
                ||!tradeInHiddenInside(exchangeText,exchange))return false;
        Map<?,?> activity=raw.get(block+"/18");
        if(!tradeInHiddenRole(activity,scroll,VIEW,3,true,""))return false;
        String[] activityLabels={"活动","分期免息","最高享3期免息，低至49.67元/期"};
        int previousRight=-1;
        for(int i=0;i<activityLabels.length;i++){
            Map<?,?> child=raw.get(block+"/18/"+i);
            if(!tradeInHiddenRole(child,scroll,TEXT,0,false,activityLabels[i])
                    ||!tradeInHiddenInside(child,activity))return false;
            List<?> bounds=sealedBounds(child);
            if(sealedCoordinate(bounds,0)<previousRight)return false;
            previousRight=sealedCoordinate(bounds,2);
        }
        Map<?,?> selected=raw.get(block+"/20"),selectedText=raw.get(block+"/20/0"),quantityText=raw.get(block+"/20/1");
        if(!tradeInHiddenRole(raw.get(block+"/19"),scroll,TEXT,0,false,"已选")
                ||!tradeInHiddenRole(selected,scroll,VIEW,2,true,"")
                ||!tradeInHiddenRole(selectedText,scroll,TEXT,0,false,TITLE+" ")
                ||!tradeInHiddenRole(quantityText,scroll,TEXT,0,false," X1")
                ||!tradeInHiddenInside(selectedText,selected)||!tradeInHiddenInside(quantityText,selected))return false;
        return sealedCoordinate(sealedBounds(selectedText),2)<=sealedCoordinate(sealedBounds(quantityText),0);
    }
    /** A visible case must be an original retained row, sealed against the
     * full census, and clipped exactly at this scroll viewport edge. */
    private static boolean tradeInClippedRole(NativeAppEvidence.Frame frame,Map<String,Map<?,?>> raw,
            Map<String,NativeAppEvidence.Node> retained,String path,NativeAppEvidence.Node scroll,
            String type,int children,boolean clickable,String text,boolean allowVisible){
        Map<?,?> row=raw.get(path);
        if(!allowVisible||row==null||!Boolean.TRUE.equals(row.get("visible")))
            return tradeInHiddenRole(row,scroll,type,children,clickable,text);
        NativeAppEvidence.Node node=retained.get(path);
        return detailRole(frame,raw,node,type,children,clickable,false)&&node.within(scroll)
                &&text.equals(node.text)&&node.description.isEmpty()&&node.viewId.isEmpty()
                &&node.top<scroll.bottom&&node.bottom==scroll.bottom;
    }
    private static boolean tradeInHiddenRole(Map<?,?> row,NativeAppEvidence.Node scroll,
            String type,int children,boolean clickable,String text){
        List<?> bounds=sealedBounds(row);
        return row!=null&&bounds!=null&&type.equals(row.get("class"))&&sealedInteger(row,"children",children)
                &&Boolean.FALSE.equals(row.get("visible"))&&Boolean.TRUE.equals(row.get("enabled"))
                &&Boolean.FALSE.equals(row.get("password"))&&Boolean.FALSE.equals(row.get("editable"))
                &&Boolean.FALSE.equals(row.get("focused"))&&Boolean.FALSE.equals(row.get("selected"))
                &&Boolean.FALSE.equals(row.get("checkable"))&&Boolean.FALSE.equals(row.get("checked"))
                &&Boolean.valueOf(clickable).equals(row.get("clickable"))&&Boolean.valueOf(clickable).equals(row.get("action_click"))
                &&Boolean.FALSE.equals(row.get("scrollable"))
                &&ObservedScrollActions.observed(Collections.<String>emptySet()).fingerprintInput().equals(row.get("scroll_actions"))
                &&ObservedImeEnter.ABSENT.fingerprintInput().equals(row.get("ime_enter"))
                &&row.containsKey("input_sha256")&&row.get("input_sha256")==null
                &&row.containsKey("ref_signature_sha256")&&row.get("ref_signature_sha256")==null
                &&row.containsKey("label")&&row.get("label")==null
                &&text.equals(row.get("text"))&&"".equals(row.get("description"))&&"".equals(row.get("view_id"))
                &&sealedCoordinate(bounds,0)>=scroll.left&&sealedCoordinate(bounds,2)<=scroll.right
                &&sealedCoordinate(bounds,2)>sealedCoordinate(bounds,0)
                &&sealedCoordinate(bounds,1)>=scroll.bottom&&sealedCoordinate(bounds,3)==scroll.bottom;
    }
    private static boolean tradeInHiddenInside(Map<?,?> row,Map<?,?> parent){
        List<?> a=sealedBounds(row),b=sealedBounds(parent);
        return a!=null&&b!=null&&sealedCoordinate(a,0)>=sealedCoordinate(b,0)
                &&sealedCoordinate(a,2)<=sealedCoordinate(b,2)&&sealedCoordinate(a,1)>=sealedCoordinate(b,1)
                &&sealedCoordinate(a,3)==sealedCoordinate(b,3);
    }

    private static boolean detailEmpty(NativeAppEvidence.Node n){
        return n!=null&&n.text.isEmpty()&&n.description.isEmpty()&&n.viewId.isEmpty();
    }
    private static boolean detailRole(NativeAppEvidence.Frame frame,Map<String,Map<?,?>> raw,NativeAppEvidence.Node n,
            String type,int children,boolean clickable,boolean scrollable){
        return usable(frame,n)&&sealedPassive(raw.get(n.path),type,clickable,scrollable)
                &&sealedInteger(raw.get(n.path),"children",children);
    }
    private static boolean detailMoney(String value){
        return value.indexOf('¥')>=0||value.indexOf('￥')>=0||DETAIL_MONEY.matcher(value).find();
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> sealedProductCensus(NativeAppEvidence.Frame frame){
        if(frame.capture!=null&&ObservationCaptureEvidence.NATIVE_AX.equals(frame.captureKind)
                &&ObservationCaptureEvidence.NATIVE_AX.equals(frame.capture.kind))return frame.capture.sealedNativeAxCensus();
        if(frame.capture==null&&ObservationCaptureEvidence.PIXELS.equals(frame.captureKind)&&frame.pixelNativeCensus!=null)
            return (Map<String,Object>)frame.pixelNativeCensus.completeReceipt().get("census");
        return null;
    }
    private static String sealedProductReceiptSha(NativeAppEvidence.Frame frame){
        return frame.capture!=null?frame.capture.receiptSha256:frame.pixelNativeCensus.receiptSha256;
    }
    /** A typed, immutable ordinary AX source for model-selected detail navigation.
     * It never constructs pixels, a NodeRef, an Attempt, or SKU/checkout facts. */
    static final class NavigationAx {
        final NativeAppEvidence.Frame frame;
        final Map<String,Map<?,?>> rows;
        final Map<String,NativeActionSnapshotCheck.Node> nodes;
        private final NativeAppGoal goal;
        private final NativeAppEvidence.Installed installed;
        private NavigationAx(NativeAppGoal goal,NativeAppEvidence.Installed installed,
                NativeAppEvidence.Frame frame,Map<String,Map<?,?>> rows){
            this.goal=goal;this.installed=installed;this.frame=frame;
            this.rows=Collections.unmodifiableMap(new LinkedHashMap<String,Map<?,?>>(rows));
            Map<String,NativeActionSnapshotCheck.Node> complete=new java.util.TreeMap<String,NativeActionSnapshotCheck.Node>();
            for(Map.Entry<String,Map<?,?>> entry:rows.entrySet()){
                @SuppressWarnings("unchecked") Map<String,Object> value=(Map<String,Object>)entry.getValue();
                NativeActionSnapshotCheck.Node node=new NativeActionSnapshotCheck.Node(value);
                NativeAppEvidence.need(entry.getKey().equals(node.path)&&complete.put(node.path,node)==null,
                        "same complete ordinary AX node membership required");
            }
            nodes=Collections.unmodifiableMap(complete);
        }
        NavigationAx after(NativeAppEvidence.Frame after,long finished){
            NativeAppEvidence.need(after!=null&&after!=frame&&!after.observationId.equals(frame.observationId)
                    &&frame.profileWindow!=null&&after.profileWindow!=null
                    &&NativeAppEvidence.sameProfileWindow(frame.profileWindow,after.profileWindow)
                    &&frame.taskId.equals(after.taskId)&&frame.ownerSha.equals(after.ownerSha)
                    &&frame.targetSha.equals(after.targetSha)&&frame.authorizationSha.equals(after.authorizationSha)
                    &&frame.selectionSha.equals(after.selectionSha)&&frame.packageName.equals(after.packageName)
                    &&frame.generation.equals(after.generation)&&frame.displayId==after.displayId&&frame.windowId==after.windowId
                    &&frame.rotation==after.rotation&&frame.width==after.width&&frame.height==after.height
                    &&frame.left==after.left&&frame.top==after.top&&frame.right==after.right&&frame.bottom==after.bottom
                    &&after.capturedElapsedMs>finished
                    &&after.capturedElapsedMs-finished<=NativeAppSession.OBSERVED_TRANSITION_MS,
                    "new same-owned-window ordinary AX observation within the original transition interval required");
            NavigationAx fresh=sealedNavigationAx(goal,installed,after);
            NativeAppEvidence.need(fresh!=null,"new complete projected ordinary AX source required");
            after.capture.requireOrdinaryAxReadAfter(finished,NativeAppSession.OBSERVED_TRANSITION_MS);
            return fresh;
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=NativeAppEvidence.map();
            out.put("schema","hepta.native-xiaomi-navigation-ax-source.v1");
            out.put("capture_kind",ObservationCaptureEvidence.NATIVE_AX);
            out.put("observation_id",frame.observationId);
            out.put("source_record_sha256",frame.sourceRecordSha);
            out.put("source_census_sha256",frame.capture.receiptSha256);
            out.put("native_goal_sha256",goal.contractSha256);
            out.put("installed_set_sha256",installed.apkSetSha256);
            out.put("complete_raw_and_retained_projection_checked",true);
            out.put("screenshot_present",false);out.put("planning_history_used",false);
            out.put("grants_action_authority",false);out.put("business_completion_verified",false);
            return NativeAppEvidence.immutableMap(out);
        }
    }
    static NavigationAx sealedNavigationAx(NativeAppGoal goal,NativeAppEvidence.Installed installed,
            NativeAppEvidence.Frame frame){
        if(!NativeXiaomiDetailScroll.ownerRequested(goal)||installed==null||installed.profileTarget==null
                ||installed.profileTarget.profile.userId!=10||installed.profileTarget.profile.serial!=10L
                ||installed.versionCode!=20261010L||installed.apkHashes.size()!=1
                ||!"95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373".equals(installed.apkHashes.get("base"))
                ||!NativeAppGoal.XIAOMI_PACKAGE.equals(installed.packageName)
                ||frame==null||frame.capture==null||frame.pixelNativeCensus!=null||frame.screenshotSha!=null
                ||!ObservationCaptureEvidence.NATIVE_AX.equals(frame.captureKind)
                ||!ObservationCaptureEvidence.NATIVE_AX.equals(frame.capture.kind)
                ||!frame.collectionComplete||frame.nodesTruncated||!frame.metadataObserved||frame.windowType!=1
                ||frame.profileWindow==null||!goal.ownerSha256.equals(frame.ownerSha)
                ||!goal.packageName.equals(frame.packageName)
                ||!goal.toolCeiling.contains("click")||!goal.toolCeiling.contains("scroll"))return null;
        NativeAppEvidence.requireProfileTarget(installed.profileTarget,frame.profileWindow);
        Map<String,Object> expected=NativeAppEvidence.map();expected.put("native_goal_sha256",goal.contractSha256);
        frame.capture.requireBinding(expected);
        Map<String,Map<?,?>> rows=sealedDetailCensus(frame);
        return rows==null?null:new NavigationAx(goal,installed,frame,rows);
    }

    private static Map<String,Map<?,?>> sealedDetailCensus(NativeAppEvidence.Frame frame){
        Map<String,Object> census=sealedProductCensus(frame);if(census==null)return null;
        if(!"hidden".equals(census.get("ime_visibility"))||!(census.get("nodes") instanceof List))return null;
        Map<String,Map<?,?>> raw=new LinkedHashMap<String,Map<?,?>>();
        for(Object value:(List<?>)census.get("nodes")){
            if(!(value instanceof Map))return null;Map<?,?> row=(Map<?,?>)value;
            if(!(row.get("path") instanceof String))return null;String path=(String)row.get("path");
            if(!DETAIL_NATIVE_PATH.matcher(path).matches()||raw.put(path,row)!=null
                    ||!frame.packageName.equals(row.get("package"))||!sealedInteger(row,"window_id",frame.windowId)
                    ||!(row.get("visible") instanceof Boolean))return null;
        }
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String path=entry.getKey();Object countValue=entry.getValue().get("children");
            if(!(countValue instanceof Integer||countValue instanceof Long))return null;
            long count=((Number)countValue).longValue();if(count<0||count>ObservationCaptureEvidence.MAX_NODES)return null;
            for(int i=0;i<count;i++)if(!raw.containsKey(path+"/"+i))return null;
            if(!"0".equals(path)){
                Map<?,?> parentRow=raw.get(parent(path));int index=childIndex(path);
                if(parentRow==null||index<0||!sealedIntegerAtLeast(parentRow,"children",index+1)
                        ||!(parentRow.get("class") instanceof String)||!parentRow.get("class").equals(entry.getValue().get("parent_class")))return null;
            }
        }
        Set<String> projected=new LinkedHashSet<String>();
        for(NativeAppEvidence.Node node:frame.nodes)
            if(!sealedProjectionMatches(frame,node,raw.get(node.path))||!projected.add(node.path))return null;
        int count=0;
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet())if(entry.getValue().get("ref_signature_sha256")!=null){
            if(!projected.contains(entry.getKey()))return null;count++;
        }
        return count==frame.nodes.size()&&sealedInteger(census,"retained",count)?raw:null;
    }

    private static Page results(NativeAppGoal goal,NativeAppEvidence.Frame frame,List<NativeAppEvidence.Node> models){
        if(models.size()!=1)return page(frame,"search_results_unverified","unique_visible_exact_product_card_required",null,null);
        NativeAppEvidence.Node model=models.get(0),card=clickAncestor(frame,model);
        Map<String,Object> directMembership=null;
        if(card!=null&&VIEW.equals(card.className)&&distance(model.path,card.path)==1){
            directMembership=sealedDirectCardMembership(frame,model,card);
            if(directMembership==null)return page(frame,"search_results_unverified","sealed_direct_product_card_required",null,null);
        }else if(card==null||!VIEW.equals(card.className)||distance(model.path,card.path)!=2)
            return page(frame,"search_results_unverified","actual_clickable_product_card_required",null,null);
        String group=parent(model.path);
        List<NativeAppEvidence.Node> amounts=new ArrayList<NativeAppEvidence.Node>(),symbols=new ArrayList<NativeAppEvidence.Node>(),secondary=new ArrayList<NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node node:frame.nodes){
            if(!under(node.path,card.path)||!usable(frame,node))continue;
            if(node!=model&&node.text.startsWith("Xiaomi路由器"))
                return page(frame,"search_results_unverified","multiple_products_in_card",null,null);
            if(!parent(node.path).equals(group)||!TEXT.equals(node.className)||!node.within(card))continue;
            if(NUMBER.matcher(node.text).matches())amounts.add(node);
            if("￥".equals(node.text)||"¥".equals(node.text))symbols.add(node);
            if(SECONDARY.matcher(node.text).matches())secondary.add(node);
        }
        if(amounts.size()!=1||symbols.size()!=1||secondary.size()>1)
            return page(frame,"search_results_unverified","unambiguous_same_card_price_nodes_required",card,null);
        NativeAppEvidence.Node amount=amounts.get(0),symbol=symbols.get(0);
        if(!adjacent(symbol,amount)||amount.top<=model.bottom)
            return page(frame,"search_results_unverified","same_row_adjacent_currency_and_amount_required",card,null);
        String comparison=null;NativeAppEvidence.Node compared=secondary.isEmpty()?null:secondary.get(0);
        if(compared!=null){
            if(!adjacent(amount,compared))return page(frame,"search_results_unverified","same_row_secondary_amount_required",card,null);
            Matcher m=SECONDARY.matcher(compared.text);
            if(!m.matches())throw new IllegalStateException("checked secondary amount changed");
            comparison=m.group(1);
        }
        List<Map<String,Object>> sources=new ArrayList<Map<String,Object>>();
        sources.add(model.fact("text"));sources.add(symbol.fact("text"));sources.add(amount.fact("text"));
        if(compared!=null)sources.add(compared.fact("text"));
        Map<String,Object> membership=map();membership.put("actual_clickable_card",card.fact("description"));
        membership.put("native_same_parent_path",group);membership.put("all_price_nodes_within_card",true);
        membership.put("price_source","same_card_adjacent_currency_and_amount");
        membership.put("comparison_strikethrough_semantics_observed",false);
        if(directMembership!=null)membership.put("sealed_direct_child_membership",directMembership);
        try{
            Quote quote=new Quote(frame,"search_card",model,amount.text,comparison,
                    compared==null?null:"secondary_display_amount",Collections.<Map<String,Object>>emptyList(),sources,membership);
            return page(frame,"search_results_quote",null,card,quote);
        }catch(IllegalArgumentException invalidAmount){
            return page(frame,"search_results_unverified","invalid_observed_amount",card,null);
        }
    }

    /** One observed direct-child results template. The complete sealed ordinary
     * AX census closes the child set; retained rows alone cannot prove it.
     * This reads original facts only. Clicks still use the same Frame NodeRef
     * and all existing Session/fresh-action checks. */
    private static Map<String,Object> sealedDirectCardMembership(NativeAppEvidence.Frame frame,
            NativeAppEvidence.Node model,NativeAppEvidence.Node card){
        if(!"0/1".equals(parent(card.path))||!model.path.equals(card.path+"/0"))return null;
        Map<String,Object> census=sealedProductCensus(frame);if(census==null)return null;
        if(!"hidden".equals(census.get("ime_visibility")))return null;
        Object rowsValue=census.get("nodes");if(!(rowsValue instanceof List))return null;
        Map<String,Map<?,?>> raw=new LinkedHashMap<String,Map<?,?>>();
        for(Object value:(List<?>)rowsValue){
            if(!(value instanceof Map))return null;Map<?,?> row=(Map<?,?>)value;
            if(!(row.get("path") instanceof String))return null;String path=(String)row.get("path");
            if(raw.put(path,row)!=null||!frame.packageName.equals(row.get("package"))
                    ||!sealedInteger(row,"window_id",frame.windowId)||!(row.get("visible") instanceof Boolean))return null;
        }
        // Validate every reported child slot, including hidden/unretained rows.
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            String path=entry.getKey();Object countValue=entry.getValue().get("children");
            if(!(countValue instanceof Integer||countValue instanceof Long))return null;
            long count=((Number)countValue).longValue();if(count<0||count>ObservationCaptureEvidence.MAX_NODES)return null;
            for(int i=0;i<count;i++)if(!raw.containsKey(path+"/"+i))return null;
            if(!"0".equals(path)){
                Map<?,?> parentRow=raw.get(parent(path));int index=childIndex(path);
                if(parentRow==null||index<0||!sealedIntegerAtLeast(parentRow,"children",index+1)
                        ||!(parentRow.get("class") instanceof String)||!parentRow.get("class").equals(entry.getValue().get("parent_class")))return null;
            }
        }
        Map<String,NativeAppEvidence.Node> retained=new LinkedHashMap<String,NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node node:frame.nodes){
            if(!sealedProjectionMatches(frame,node,raw.get(node.path))||retained.put(node.path,node)!=null)return null;
        }
        int sourceRetained=0,titles=0,queries=0;
        for(Map.Entry<String,Map<?,?>> entry:raw.entrySet()){
            Map<?,?> row=entry.getValue();
            if(row.get("ref_signature_sha256")!=null){
                if(!retained.containsKey(entry.getKey()))return null;sourceRetained++;
            }
            if(TITLE.equals(row.get("text")))titles++;
            if(Boolean.TRUE.equals(row.get("visible"))&&TEXT.equals(row.get("class"))
                    &&NativeAppGoal.PRODUCT_MODEL.equals(row.get("text")))queries++;
        }
        if(sourceRetained!=frame.nodes.size()||!sealedInteger(census,"retained",sourceRetained)||titles!=1||queries!=1)return null;
        Map<?,?> root=raw.get("0"),scroll=raw.get("0/1"),cardRow=raw.get(card.path);
        if(!sealedBox(root,frame.left,frame.top,frame.right,frame.bottom)
                ||!sealedPassive(root,"android.widget.FrameLayout",false,false)
                ||!sealedResultsContainer(scroll)
                ||!sealedInteger(root,"children",3)||!sealedInside(scroll,root)
                ||!sealedPassive(cardRow,VIEW,true,false)||!sealedInteger(cardRow,"children",12)
                ||!sealedInside(cardRow,scroll)||!usable(frame,card)||!card.text.isEmpty()
                ||!card.description.isEmpty()||!card.viewId.isEmpty())return null;
        String[] headerPaths={"0/0","0/0/0","0/0/0/0","0/0/0/0/0","0/0/0/0/0/0"};
        String[] headerTypes={VIEW,VIEW,"android.widget.HorizontalScrollView",VIEW,TEXT};
        Map<?,?> previous=root;
        for(int i=0;i<headerPaths.length;i++){
            Map<?,?> row=raw.get(headerPaths[i]);boolean query=i==headerPaths.length-1;
            if(!sealedPassive(row,headerTypes[i],i==1||i==3,false)
                    ||!sealedInteger(row,"children",query?0:1)||!sealedInside(row,previous)
                    ||!(query?NativeAppGoal.PRODUCT_MODEL:"").equals(row.get("text"))
                    ||!"".equals(row.get("description"))||!"".equals(row.get("view_id")))return null;
            previous=row;
        }
        NativeAppEvidence.Node query=retained.get(headerPaths[headerPaths.length-1]);
        if(!usable(frame,query)||query.bottom>=card.top)return null;
        String[] literal={TITLE,"满血WiFi6，3000兆级无线速率","适用面积","≤120㎡",
                "无线速率","3000M级","整机接口","WAN/LAN*4（自适应）"};
        List<String> childPaths=new ArrayList<String>();NativeAppEvidence.Node[] children=new NativeAppEvidence.Node[12];
        for(int i=0;i<children.length;i++){
            String path=card.path+"/"+i;Map<?,?> row=raw.get(path);NativeAppEvidence.Node child=retained.get(path);
            if(!sealedPassive(row,TEXT,false,false)||!sealedInteger(row,"children",0)
                    ||!usable(frame,child)||!child.within(card)||!VIEW.equals(child.parentClass)
                    ||!child.description.isEmpty()||!child.viewId.isEmpty()
                    ||!child.label.equals(ObservedTargetLabels.project(child.text)))return null;
            if(i<literal.length&&!literal[i].equals(child.text))return null;
            if(i==8&&!("￥".equals(child.text)||"¥".equals(child.text)))return null;
            if(i==9&&!NUMBER.matcher(child.text).matches())return null;
            if(i==10&&!SECONDARY.matcher(child.text).matches())return null;
            if(i==11&&!child.text.matches("[0-9]{1,8}(?:\\.[0-9]{1,2})?万?\\+?条评价 {1,8}(?:100|[1-9]?[0-9])%满意"))return null;
            children[i]=child;childPaths.add(path);
        }
        if(children[0]!=model)return null;
        for(int i=1;i<8;i++)if(children[i].top<model.bottom||children[i].bottom>children[9].top)return null;
        if(children[11].top<=Math.max(children[9].bottom,children[10].bottom))return null;
        int descendants=0;
        for(String path:raw.keySet())if(under(path,card.path))descendants++;
        if(descendants!=12)return null;
        Map<String,Object> proof=map();proof.put("shape","sealed_native_ax_direct_text_card_v1");
        proof.put("sealed_receipt_sha256",sealedProductReceiptSha(frame));
        if(frame.pixelNativeCensus!=null){
            proof.put("shape","sealed_pixel_native_direct_text_card_v1");
            proof.put("capture_kind",ObservationCaptureEvidence.PIXELS);
            proof.put("native_ax_capture_claimed",false);
        }
        proof.put("original_capture_elapsed_ms",frame.capturedElapsedMs);
        proof.put("complete_raw_nodes",raw.size());proof.put("retained_nodes",frame.nodes.size());
        proof.put("card_path",card.path);proof.put("complete_direct_child_paths",childPaths);
        proof.put("container_path",parent(card.path));
        proof.put("container_scrollable_observed",scroll.get("scrollable"));
        proof.put("container_scroll_actions_observed",scroll.get("scroll_actions"));
        proof.put("container_grants_scroll_authority",false);
        proof.put("exact_query_header",query.fact("text"));
        proof.put("creates_node_reference",false);proof.put("grants_action_authority",false);
        return Collections.unmodifiableMap(proof);
    }
    /** ScrollView identifies the observed parent role, not current scroll availability.
     * A complete page that fits the viewport can report no scrolling. That variant
     * requires the exact observed false value and the empty observed action set;
     * neither variant grants a scroll action or weakens sealed card membership. */
    private static boolean sealedResultsContainer(Map<?,?> row){
        return sealedPassive(row,"android.widget.ScrollView",false,true)
                ||sealedPassive(row,"android.widget.ScrollView",false,false);
    }
    private static boolean sealedProjectionMatches(NativeAppEvidence.Frame frame,NativeAppEvidence.Node n,Map<?,?> row){
        if(row==null||!Boolean.TRUE.equals(row.get("visible"))||!(row.get("label") instanceof String))return false;
        return n.path.equals(row.get("path"))&&n.packageName.equals(row.get("package"))
                &&n.className.equals(row.get("class"))&&n.viewId.equals(row.get("view_id"))
                &&sealedRetainedTextMatches(frame,n.text,row.get("text"))
                &&sealedRetainedTextMatches(frame,n.description,row.get("description"))
                &&n.parentClass.equals(row.get("parent_class"))&&sealedFullReferenceMatches(n,row)
                &&n.label.equals(ObservedTargetLabels.project((String)row.get("label")))
                &&sealedBox(row,n.left,n.top,n.right,n.bottom)&&sealedInteger(row,"window_id",frame.windowId)
                &&Boolean.valueOf(n.enabled).equals(row.get("enabled"))&&Boolean.valueOf(n.password).equals(row.get("password"))
                &&Boolean.valueOf(n.clickable).equals(row.get("clickable"))&&Boolean.valueOf(n.editable).equals(row.get("editable"))
                &&Boolean.valueOf(n.scrollable).equals(row.get("scrollable"))&&n.selected!=null&&n.checkable!=null&&n.checked!=null
                &&n.selected.equals(row.get("selected"))&&n.checkable.equals(row.get("checkable"))&&n.checked.equals(row.get("checked"))
                &&ObservedScrollActions.observed(n.scrollDirections).fingerprintInput().equals(row.get("scroll_actions"));
    }
    /** Ordinary AX retains a 96 UTF-16-unit text projection while its sealed
     * census keeps the complete bounded original. Compare the existing producer
     * projection exactly; never replace raw text, synthesize a reference, or
     * claim that a clipped string is the complete value. Pixel/other kinds keep
     * their original equality rule. Full reference/tree/label checks remain. */
    private static boolean sealedRetainedTextMatches(NativeAppEvidence.Frame frame,String projected,Object raw){
        if(!(raw instanceof String))return false;
        if(frame.capture!=null&&ObservationCaptureEvidence.NATIVE_AX.equals(frame.captureKind)
                &&ObservationCaptureEvidence.NATIVE_AX.equals(frame.capture.kind))
            return projected.equals(PixelNativeCensusEvidence.retainedValue((String)raw,96));
        return projected.equals(raw);
    }
    /** Frame carries the original appTreeSignature. The raw census carries
     * SHA256(NodeRef.signature), after the existing scroll and IME bindings.
     * Reuse those exact bindings once; never hash the appTreeSignature again,
     * reconstruct a NodeRef, or infer missing input/focus metadata. */
    private static boolean sealedFullReferenceMatches(NativeAppEvidence.Node n,Map<?,?> row){
        return n.signature!=null&&!n.editable&&!n.password&&Boolean.FALSE.equals(row.get("focused"))
                &&row.containsKey("input_sha256")&&row.get("input_sha256")==null
                &&ObservedImeEnter.ABSENT.fingerprintInput().equals(row.get("ime_enter"))
                &&NativeAppEvidence.hash(ObservedImeEnter.ABSENT.bindFreshness(
                        ObservedScrollActions.observed(n.scrollDirections).bindFreshness(n.signature),false,null))
                        .equals(row.get("ref_signature_sha256"));
    }
    private static boolean sealedPassive(Map<?,?> row,String type,boolean clickable,boolean scrollable){
        return XiaomiSearchCardFacts.sealedPassive(row,type,clickable,scrollable);
    }
    private static boolean sealedInteger(Map<?,?> row,String key,long value){
        return XiaomiSearchCardFacts.sealedInteger(row,key,value);
    }
    private static boolean sealedIntegerAtLeast(Map<?,?> row,String key,long value){
        return XiaomiSearchCardFacts.sealedIntegerAtLeast(row,key,value);
    }
    private static List<?> sealedBounds(Map<?,?> row){
        return XiaomiSearchCardFacts.sealedBounds(row);
    }
    private static int sealedCoordinate(List<?> b,int i){
        return XiaomiSearchCardFacts.sealedCoordinate(b,i);
    }
    private static boolean sealedBox(Map<?,?> row,int l,int t,int r,int b){
        return XiaomiSearchCardFacts.sealedBox(row,l,t,r,b);
    }
    private static boolean sealedInside(Map<?,?> row,Map<?,?> parent){
        return XiaomiSearchCardFacts.sealedInside(row,parent);
    }


    /** The archived ordinary App toolbar uses a FrameLayout root and direct
     * sibling slots. Its two real TextView labels distinguish normal search
     * from the mode toggle; a derived label or nearby blank control is not proof. */
    private static Page frameLayoutInput(NativeAppGoal goal,NativeAppEvidence.Frame frame,NativeAppEvidence.Node field){
        if(!"0/1".equals(field.path)||!field.viewId.isEmpty()||!field.clickable||field.scrollable
                ||!field.scrollDirections.isEmpty()||!unselected(field))
            return page(frame,"search_input_unverified","observed_frame_layout_query_field_required",null,null);
        String literal=goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16);
        boolean exactFilledQuery=field.text.equals(literal);
        NativeAppEvidence.Node normal=null,normalLabel=null,toggle=null,toggleLabel=null;int labels=0;
        for(NativeAppEvidence.Node label:exactText(frame,"搜索")){
            NativeAppEvidence.Node button=clickAncestor(frame,label);
            if(button==null||!"0".equals(parent(button.path)))continue;
            labels++;
            if(!VIEW.equals(button.className)||!"android.widget.FrameLayout".equals(button.parentClass)
                    ||!button.viewId.isEmpty()||!button.text.isEmpty()||!button.description.isEmpty()
                    ||button.editable||button.scrollable||!button.scrollDirections.isEmpty()||!unselected(button)
                    ||!VIEW.equals(label.parentClass)||!label.viewId.isEmpty()||!label.description.isEmpty()
                    ||label.clickable||label.editable||label.scrollable||!label.scrollDirections.isEmpty()||!unselected(label)
                    ||distance(label.path,button.path)!=1||childIndex(label.path)!=0)
                return page(frame,"search_input_unverified","observed_frame_layout_search_controls_required",null,null);
            // The actual filled editor removes its hint siblings: the same
            // normal search control is then at 0/2. Only exact owner readback
            // admits that closed variant; an empty or different query cannot.
            if("0/4".equals(button.path)||(exactFilledQuery&&"0/2".equals(button.path))){
                if(normal!=null)return page(frame,"search_input_unverified","duplicate_normal_search_button",null,null);
                normal=button;normalLabel=label;}
            else if("0/0".equals(button.path)){if(toggle!=null)return page(frame,"search_input_unverified","duplicate_search_mode_toggle",null,null);
                toggle=button;toggleLabel=label;}
        }
        if(labels!=2||normal==null||toggle==null||normal==toggle
                ||toggle.right>=normal.left||toggle.left>field.left||normal.right<field.right
                ||toggle.top<field.top||normal.top<field.top
                ||Math.min(toggle.bottom,normal.bottom)<=Math.max(toggle.top,normal.top))
            return page(frame,"search_input_unverified","normal_search_and_mode_toggle_not_distinguished",null,null);
        boolean filledToolbar="0/2".equals(normal.path);
        if(!directRootSearchToolbar(frame,field,normal,normalLabel,toggle,toggleLabel,filledToolbar))
            return page(frame,"search_input_unverified","observed_direct_root_search_toolbar_required",null,null);
        Map<String,Object> proof=map();proof.put("query_field",field.fact("text"));
        proof.put("normal_search_button",normal.fact("description"));proof.put("normal_search_label",normalLabel.fact("text"));
        proof.put("excluded_mode_toggle",toggle.fact("description"));proof.put("excluded_mode_toggle_label",toggleLabel.fact("text"));
        proof.put("same_native_toolbar_path","0");proof.put("toolbar_shape","observed_frame_layout_direct_children.v1");
        proof.put("mode_toggle_offered",false);proof.put("derived_label_grants_authority",false);
        proof.put("search_toolbar_variant",filledToolbar?"direct_root_framelayout_filled":"direct_root_framelayout");
        if(filledToolbar)proof.put("current_query_readback_equals_immutable_owner_literal",true);
        Map<String,String> purposes=new LinkedHashMap<String,String>();Map<String,Object> facts=map();
        if(!field.text.equals(literal)){
            Map<String,String> edits=new LinkedHashMap<String,String>();edits.put(field.id,literal);
            purposes.put(field.id,"set_product_query");facts.put(field.id,proof);
            return new Page(frame,"search_input",Collections.<String>emptyList(),Collections.<String>emptySet(),edits,purposes,facts,null);
        }
        // No unobserved suggestion layout is admitted by this distinct template.
        purposes.put(normal.id,"submit_product_query");facts.put(normal.id,proof);
        return new Page(frame,"search_submit",Collections.<String>emptyList(),Collections.singleton(normal.id),
                Collections.<String,String>emptyMap(),purposes,facts,null);
    }
    private static boolean unselected(NativeAppEvidence.Node node){
        return Boolean.FALSE.equals(node.selected)&&Boolean.FALSE.equals(node.checkable)&&Boolean.FALSE.equals(node.checked);
    }

    private static Page inputOrHome(NativeAppGoal goal,NativeAppEvidence.Frame frame,boolean preferSearchIcon){
        List<NativeAppEvidence.Node> fields=new ArrayList<NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node n:frame.nodes)
            if(usable(frame,n)&&n.editable&&"android.widget.EditText".equals(n.className))fields.add(n);
        if(fields.size()>1)return page(frame,"search_input_unverified","unique_native_query_field_required",null,null);
        if(fields.size()==1){
            NativeAppEvidence.Node field=fields.get(0);
            Page single=singleNestedToolbarInput(goal,frame,field);if(single!=null)return single;
            if("android.widget.FrameLayout".equals(field.parentClass))return frameLayoutInput(goal,frame,field);
            String toolbar=parent(field.path);
            int fieldIndex=childIndex(field.path);
            if(!VIEW.equals(field.parentClass)||(fieldIndex!=1&&fieldIndex!=2))
                return page(frame,"search_input_unverified","observed_search_toolbar_required",null,null);
            NativeAppEvidence.Node normal=null,normalLabel=null,toggle=null,toggleLabel=null;
            int labels=0;
            for(NativeAppEvidence.Node n:exactText(frame,"搜索")){
                NativeAppEvidence.Node button=clickAncestor(frame,n);
                if(button==null||!parent(button.path).equals(toolbar)||distance(n.path,button.path)!=1
                        ||!VIEW.equals(button.className))continue;
                labels++;
                if(childIndex(button.path)==3&&childIndex(n.path)==1){
                    if(normal!=null)return page(frame,"search_input_unverified","duplicate_normal_search_button",null,null);
                    normal=button;normalLabel=n;
                }else if(childIndex(button.path)==fieldIndex-1&&childIndex(n.path)==2){
                    if(toggle!=null)return page(frame,"search_input_unverified","duplicate_search_mode_toggle",null,null);
                    toggle=button;toggleLabel=n;
                }
            }
            if(labels!=2||normal==null||toggle==null||normal==toggle
                    ||toggle.right>=normal.left||toggle.left>field.left||normal.right<field.right
                    ||toggle.top<field.top||normal.top<field.top
                    ||Math.min(toggle.bottom,normal.bottom)<=Math.max(toggle.top,normal.top))
                return page(frame,"search_input_unverified","normal_search_and_mode_toggle_not_distinguished",null,null);
            Map<String,Object> proof=map();proof.put("query_field",field.fact("text"));
            proof.put("normal_search_button",normal.fact("description"));proof.put("normal_search_label",normalLabel.fact("text"));
            proof.put("excluded_mode_toggle",toggle.fact("description"));proof.put("excluded_mode_toggle_label",toggleLabel.fact("text"));
            proof.put("same_native_toolbar_path",toolbar);proof.put("mode_toggle_offered",false);
            String literal=goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16);
            if(!field.text.equals(literal)){
                Map<String,String> edits=new LinkedHashMap<String,String>();edits.put(field.id,literal);
                Map<String,String> purposes=new LinkedHashMap<String,String>();purposes.put(field.id,"set_product_query");
                Map<String,Object> facts=map();facts.put(field.id,proof);
                return new Page(frame,"search_input",Collections.<String>emptyList(),Collections.<String>emptySet(),edits,purposes,facts,null);
            }
            String panel=parent(parent(toolbar));
            List<NativeAppEvidence.Node> exactSuggestions=exactText(frame,"xiaomi路由器ax3000t");
            NativeAppEvidence.Node suggestion=null;
            if(exactSuggestions.size()==1){
                NativeAppEvidence.Node label=exactSuggestions.get(0),button=clickAncestor(frame,label);
                String prefix=panel+"/2/0/0/";
                if(button!=null&&VIEW.equals(button.className)&&button.path.startsWith(prefix)
                        &&button.path.substring(prefix.length()).matches("(?:0|[1-9][0-9]{0,2})/0/0/0")
                        &&distance(label.path,button.path)==1&&childIndex(label.path)==0
                        &&button.right-button.left>=field.right-field.left&&button.top>=normal.bottom){
                    suggestion=button;proof.put("exact_suggestion_label",label.fact("text"));
                    proof.put("exact_suggestion_button",button.fact("description"));
                    proof.put("suggestion_branch_path",prefix);
                }
            }
            // The real reset fixture exposes both foreground suggestions and
            // same-text history. Never choose either by whole-tree first match.
            NativeAppEvidence.Node chosen=suggestion==null?normal:suggestion;
            String purpose=suggestion==null?"submit_product_query":"submit_exact_suggestion";
            proof.put("same_text_candidate_count",exactSuggestions.size());
            proof.put("ambiguous_suggestion_uses_verified_normal_button",suggestion==null);
            Map<String,String> purposes=new LinkedHashMap<String,String>();purposes.put(chosen.id,purpose);
            Map<String,Object> facts=map();facts.put(chosen.id,proof);
            return new Page(frame,suggestion==null?"search_submit":"search_suggestion",Collections.<String>emptyList(),
                    Collections.singleton(chosen.id),Collections.<String,String>emptyMap(),purposes,facts,null);
        }
        NativeAppEvidence.Node home=null,search=null;
        for(NativeAppEvidence.Node n:frame.nodes){
            if(!usable(frame,n))continue;
            if("com.xiaomi.shop.plugin.homepage:id/main_view_nav_bar_text".equals(n.viewId)
                    &&TEXT.equals(n.className)&&"首页".equals(n.text)&&Boolean.TRUE.equals(n.selected)){
                if(home!=null)return page(frame,"home_unverified","duplicate_selected_home_marker",null,null);home=n;
            }
            if("com.xiaomi.shop.plugin.homepage:id/searchIcon".equals(n.viewId)
                    &&"android.widget.ImageView".equals(n.className)&&"搜索".equals(n.description)&&n.clickable){
                if(search!=null)return page(frame,"home_unverified","duplicate_home_search_icon",null,null);search=n;
            }
        }
        if(home!=null&&search!=null&&search.bottom<home.top){
            Page entry=homeSearchEntry(frame,home,search,preferSearchIcon);
            return entry!=null?entry:page(frame,"home_unverified","observed_native_query_entry_required",null,null);
        }
        if(home!=null&&search==null&&navigationOnlyHome(frame))
            return page(frame,HOME_LOADING,"native_home_search_content_not_loaded",null,null);
        return page(frame,"unrecognized_native_page","no_current_supported_native_page",null,null);
    }

    /** Distinct observed single-button toolbar. The disabled root EditText and
     * the blank root control are exclusions, never query or navigation targets.
     * This recognizes current facts only; the Session and action consumer still
     * require their original ownership, freshness and dispatch checks. */
    private static Page singleNestedToolbarInput(NativeAppGoal goal,NativeAppEvidence.Frame frame,
            NativeAppEvidence.Node field){
        if(!"0/1/1".equals(field.path))return null;
        String[] paths={"0/0","0/1","0/2","0/1/0","0/1/1","0/1/2","0/1/2/0"};
        NativeAppEvidence.Node[] nodes=new NativeAppEvidence.Node[paths.length];
        int edits=0,searchLabels=0,toolbarDescendants=0;
        for(NativeAppEvidence.Node node:frame.nodes){
            if(node.editable)edits++;
            if(TEXT.equals(node.className)&&"搜索".equals(node.text))searchLabels++;
            if(under(node.path,"0/1"))toolbarDescendants++;
            for(int i=0;i<paths.length;i++)if(paths[i].equals(node.path)){
                if(nodes[i]!=null)return null;nodes[i]=node;
            }
        }
        if(edits!=2||searchLabels!=1||toolbarDescendants!=4||nodes[4]!=field
                ||frame.left!=0||frame.top!=0||frame.right!=frame.width||frame.bottom!=frame.height)return null;
        for(int i=0;i<nodes.length;i++){
            NativeAppEvidence.Node n=nodes[i];boolean disabled=i==2,label=i==3||i==6;
            String cls=i==2||i==4?"android.widget.EditText":label?TEXT:VIEW;
            if(!frame.usable(n)||(!disabled&&!usable(frame,n))||n.enabled==disabled
                    ||!cls.equals(n.className)||!(i<3?"android.widget.FrameLayout":VIEW).equals(n.parentClass)
                    ||!n.viewId.isEmpty()||!n.description.isEmpty()||n.password
                    ||n.clickable==label||n.editable!=(i==2||i==4)
                    ||n.scrollable||!n.scrollDirections.isEmpty()||!unselected(n))return null;
            if(i!=3&&i!=4&&i!=6&&!n.text.isEmpty())return null;
        }
        NativeAppEvidence.Node back=nodes[0],toolbar=nodes[1],disabled=nodes[2],hint=nodes[3];
        NativeAppEvidence.Node normal=nodes[5],normalLabel=nodes[6];
        if(!back.label.isEmpty()||!disabled.label.isEmpty()||hint.text.trim().isEmpty()
                ||!hint.label.equals(ObservedTargetLabels.project(hint.text))
                ||!toolbar.label.equals(hint.label)||!field.label.equals(ObservedTargetLabels.project(field.text))
                ||!"搜索".equals(normalLabel.text)||!"搜索".equals(normalLabel.label)||!"搜索".equals(normal.label)
                ||!hint.within(toolbar)||!field.within(toolbar)||!normal.within(toolbar)||!normalLabel.within(normal)
                ||back.right!=toolbar.left||back.top<toolbar.top||back.bottom>toolbar.bottom
                ||disabled.left!=frame.left||disabled.right>back.left
                ||Math.min(disabled.bottom,toolbar.bottom)<=Math.max(disabled.top,toolbar.top)
                ||field.left<=toolbar.left||hint.left!=field.left||hint.top<field.top||hint.bottom>field.bottom
                ||hint.right>=normal.left||normal.left<=field.left||normal.right<=field.right
                ||normal.top<field.top||normal.bottom>field.bottom||normalLabel.left<field.right)return null;
        Map<String,Object> proof=map();proof.put("query_field",field.fact("text"));
        proof.put("normal_search_button",normal.fact("description"));proof.put("normal_search_label",normalLabel.fact("text"));
        proof.put("toolbar",toolbar.fact("description"));proof.put("hint_not_query",hint.fact("text"));
        proof.put("excluded_disabled_field",disabled.fact("text"));proof.put("excluded_disabled_field_enabled",false);
        proof.put("excluded_blank_control",back.fact("description"));proof.put("excluded_controls_offered",false);
        proof.put("same_native_toolbar_path","0/1");proof.put("retained_toolbar_descendants",4);
        proof.put("toolbar_shape","observed_nested_single_search_button.v1");
        proof.put("search_toolbar_variant","nested_single_search_button");
        proof.put("mode_toggle_offered",false);proof.put("derived_label_grants_authority",false);proof.put("hint_selects_query",false);
        String literal=goal.immutableOwner.substring(goal.modelStartUtf16,goal.modelEndUtf16);
        proof.put("current_query_readback_equals_immutable_owner_literal",field.text.equals(literal));
        Map<String,String> purposes=new LinkedHashMap<String,String>();Map<String,Object> facts=map();
        if(!field.text.equals(literal)){
            purposes.put(field.id,"set_product_query");facts.put(field.id,proof);
            return new Page(frame,"search_input",Collections.<String>emptyList(),Collections.<String>emptySet(),
                    Collections.singletonMap(field.id,literal),purposes,facts,null);
        }
        // No suggestion, disabled input or parent toolbar is a submit fallback.
        purposes.put(normal.id,"submit_product_query");facts.put(normal.id,proof);
        return new Page(frame,"search_submit",Collections.<String>emptyList(),Collections.singleton(normal.id),
                Collections.<String,String>emptyMap(),purposes,facts,null);
    }


    /** Exact observed root toolbar. Its two literal labels identify separate
     * current controls, not an arbitrary same-text history row or a coordinate.
     * No root-variant suggestion has been qualified; only its right button can
     * submit after the actual editable field contains the immutable query. */
    private static boolean directRootSearchToolbar(NativeAppEvidence.Frame frame,NativeAppEvidence.Node field,
            NativeAppEvidence.Node normal,NativeAppEvidence.Node normalLabel,
            NativeAppEvidence.Node toggle,NativeAppEvidence.Node toggleLabel,boolean filledToolbar){
        NativeAppEvidence.Node[] nodes={field,normal,normalLabel,toggle,toggleLabel};
        String[] paths=filledToolbar?new String[]{"0/1","0/2","0/2/0","0/0","0/0/0"}
                :new String[]{"0/1","0/4","0/4/0","0/0","0/0/0"};
        for(int i=0;i<nodes.length;i++){
            NativeAppEvidence.Node n=nodes[i];boolean label=i==2||i==4;
            if(!usable(frame,n)||!paths[i].equals(n.path)||!n.viewId.isEmpty()
                    ||!(label?VIEW:"android.widget.FrameLayout").equals(n.parentClass)
                    ||n.scrollable||!Boolean.FALSE.equals(n.selected)||!Boolean.FALSE.equals(n.checkable)||!Boolean.FALSE.equals(n.checked)
                    ||n.clickable==label||n.editable!=(i==0))return false;
            int samePath=0;for(NativeAppEvidence.Node other:frame.nodes)if(n.path.equals(other.path))samePath++;
            if(samePath!=1)return false;
            if(i>0&&(!n.description.isEmpty()||!(label?TEXT:VIEW).equals(n.className)
                    ||!(label?"搜索":"").equals(n.text)||!"搜索".equals(n.label)))return false;
        }
        return normalLabel.within(normal)&&toggleLabel.within(toggle);
    }

    /** The retained manual search-entry transition used the ViewSwitcher, not
     * its adjacent searchIcon. The active Session offers that exact entry;
     * every model-issued navigation still needs a fresh search-input contract.
     * The historical manual result is not model execution or query success.
     * The two exact noninteractive descendants supply the original entry label,
     * never a replacement label or the owner's requested product as UI text. */
    private static Page homeSearchEntry(NativeAppEvidence.Frame frame,NativeAppEvidence.Node home,NativeAppEvidence.Node icon,boolean preferSearchIcon){
        String hp="com.xiaomi.shop.plugin.homepage:id/";
        NativeAppEvidence.Node entry=null,pager=null,hint=null,term=null;int entries=0,pagers=0,icons=0,descendants=0;
        for(NativeAppEvidence.Node n:frame.nodes){
            if((hp+"switcher").equals(n.viewId)){entries++;entry=n;}
            if((hp+"home_3_vp").equals(n.viewId)){pagers++;pager=n;}
            if((hp+"searchIcon").equals(n.viewId))icons++;
        }
        if(entries!=1||pagers!=1||icons!=1||!usable(frame,entry)||!usable(frame,pager)
                ||!"android.widget.ViewSwitcher".equals(entry.className)||!"androidx.viewpager.widget.ViewPager".equals(pager.className)
                ||!homeSearchContainer(frame,entry,icon,pager)
                ||!entry.within(pager)||!icon.within(pager)||!adjacent(entry,icon)
                ||!entry.clickable||!entry.text.isEmpty()||!entry.description.isEmpty()
                ||!homeSearchNeutral(entry)||!homeSearchNeutral(icon)||entry.bottom>=home.top)return null;
        for(NativeAppEvidence.Node n:frame.nodes)if(under(n.path,entry.path)){
            descendants++;
            if((entry.path+"/0").equals(n.path))hint=n;
            if((entry.path+"/0/0").equals(n.path))term=n;
        }
        if(descendants!=2||!usable(frame,hint)||!usable(frame,term)
                ||!"android.widget.LinearLayout".equals(hint.className)||!entry.className.equals(hint.parentClass)
                ||!TEXT.equals(term.className)||!hint.className.equals(term.parentClass)
                ||!hint.viewId.isEmpty()||!"com.xiaomi.shop:id/text".equals(term.viewId)
                ||hint.clickable||term.clickable||!homeSearchNeutral(hint)||!homeSearchNeutral(term)
                ||!hint.text.isEmpty()||!term.description.isEmpty()||term.text.trim().isEmpty()
                ||!hint.description.equals("搜索"+term.text)||!hint.within(entry)||!term.within(hint)
                ||!entry.label.equals(ObservedTargetLabels.project(hint.description+" · "+term.text)))return null;
        if(preferSearchIcon&&(!icon.text.isEmpty()||!"搜索".equals(icon.label)))return null;
        NativeAppEvidence.Node chosen=preferSearchIcon?icon:entry;
        Map<String,String> purposes=new LinkedHashMap<String,String>();purposes.put(chosen.id,preferSearchIcon?SEARCH_ICON:"open_search");
        Map<String,Object> proof=map();proof.put("home_marker",home.fact("text"));proof.put("query_entry",entry.fact("description"));
        proof.put("query_entry_original_label",entry.label);proof.put("entry_hint",hint.fact("description"));proof.put("entry_hint_term",term.fact("text"));
        proof.put("adjacent_search_icon",icon.fact("description"));proof.put("adjacent_search_icon_offered",preferSearchIcon);
        if(preferSearchIcon){
            proof.put("navigation_target",icon.fact("description"));proof.put("query_entry_offered",false);
            proof.put("navigation_semantics_device_verified",false);proof.put("fresh_search_contract_required",true);
        }else{
            proof.put("navigation_target",entry.fact("description"));proof.put("query_entry_offered",true);
            proof.put("fresh_search_contract_required",true);proof.put("hint_selects_query",false);
        }
        proof.put("hint_is_owner_query",false);Map<String,Object> facts=map();facts.put(chosen.id,proof);
        return new Page(frame,"home_search",Collections.<String>emptyList(),Collections.singleton(chosen.id),
                Collections.<String,String>emptyMap(),purposes,facts,null,preferSearchIcon);
    }
    private static boolean homeSearchNeutral(NativeAppEvidence.Node n){
        return !n.editable&&!n.scrollable&&n.scrollDirections.isEmpty()&&Boolean.FALSE.equals(n.selected)
                &&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked);
    }
    /** Both retained producers are explicit: compressed service AX uses the
     * pager as parent; the original manual XML retains searchContainer. */
    private static boolean homeSearchContainer(NativeAppEvidence.Frame frame,NativeAppEvidence.Node entry,
            NativeAppEvidence.Node icon,NativeAppEvidence.Node pager){
        if(!parent(entry.path).equals(parent(icon.path))||!entry.parentClass.equals(icon.parentClass))return false;
        if(parent(entry.path).equals(pager.path))return entry.parentClass.equals(pager.className);
        NativeAppEvidence.Node container=null;int count=0;
        for(NativeAppEvidence.Node n:frame.nodes)if("com.xiaomi.shop.plugin.homepage:id/searchContainer".equals(n.viewId)){container=n;count++;}
        return count==1&&usable(frame,container)&&"android.widget.RelativeLayout".equals(container.className)
                &&container.className.equals(entry.parentClass)&&container.path.equals(parent(entry.path))
                &&container.within(pager)&&entry.within(container)&&icon.within(container)
                &&!container.clickable&&container.text.isEmpty()&&container.description.isEmpty()&&homeSearchNeutral(container);
    }

    /** Recognize only the complete installed-version home navigation shell.
     * This supplies no node permission, content claim or automatic action. */
    private static boolean navigationOnlyHome(NativeAppEvidence.Frame frame){
        if(frame.left!=0||frame.top!=0||frame.right!=frame.width||frame.bottom!=frame.height)return false;
        String prefix="com.xiaomi.shop.plugin.homepage:id/";
        Set<String> buttons=new LinkedHashSet<String>(),labels=new LinkedHashSet<String>();int messages=0;
        Set<String> expectedButtons=new LinkedHashSet<String>(java.util.Arrays.asList(
                "main_bottom_home","main_bottom_category","main_bottom_discovery","main_bottom_cart","main_bottom_mine"));
        Set<String> expectedLabels=new LinkedHashSet<String>(java.util.Arrays.asList("首页","分类","服务","购物车","我的"));
        for(NativeAppEvidence.Node n:frame.nodes){
            if(!usable(frame,n)||n.editable||n.scrollable||!n.scrollDirections.isEmpty()
                    ||!Boolean.FALSE.equals(n.checkable)||!Boolean.FALSE.equals(n.checked))return false;
            if((prefix+"msgLayout").equals(n.viewId)){
                if(++messages>1||!"android.widget.RelativeLayout".equals(n.className)||!"消息".equals(n.description)||!n.clickable)return false;
            }else if((prefix+"main_view_nav_bar_text").equals(n.viewId)){
                if(!TEXT.equals(n.className)||n.clickable||!expectedLabels.contains(n.text)||!labels.add(n.text)
                        ||(long)n.top*3<(long)frame.height*2)return false;
            }else if(n.viewId.startsWith(prefix)&&expectedButtons.contains(n.viewId.substring(prefix.length()))){
                if(!"android.view.View".equals(n.className)||!n.clickable||!buttons.add(n.viewId.substring(prefix.length()))
                        ||(long)n.top*3<(long)frame.height*2)return false;
            }else return false;
        }
        return buttons.equals(expectedButtons)&&labels.equals(expectedLabels);
    }

    private static Page unavailable(NativeAppEvidence.Frame frame,String missing){
        return page(frame,"observation_unavailable",missing,null,null);
    }
    private static Page page(NativeAppEvidence.Frame frame,String phase,String missing,NativeAppEvidence.Node card,Quote quote){
        Set<String> clicks=new LinkedHashSet<String>();Map<String,String> purposes=new LinkedHashMap<String,String>();
        Map<String,Object> facts=map();
        if(card!=null){
            NativeAppEvidence.need(usable(frame,card)&&card.clickable,"actual current clickable card required");
            clicks.add(card.id);purposes.put(card.id,"open_exact_product");facts.put(card.id,card.fact("description"));
        }
        return new Page(frame,phase,missing==null?Collections.<String>emptyList():Collections.singletonList(missing),
                clicks,Collections.<String,String>emptyMap(),purposes,facts,quote);
    }
    private static boolean usable(NativeAppEvidence.Frame frame,NativeAppEvidence.Node node){
        return frame.usable(node)&&node.enabled&&!node.password&&!node.text.contains("…")&&!node.description.contains("…");
    }
    private static List<NativeAppEvidence.Node> exactText(NativeAppEvidence.Frame frame,String text){
        List<NativeAppEvidence.Node> result=new ArrayList<NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node n:frame.nodes)if(usable(frame,n)&&TEXT.equals(n.className)&&text.equals(n.text))result.add(n);
        return result;
    }
    private static NativeAppEvidence.Node uniqueText(NativeAppEvidence.Frame frame,String text){
        List<NativeAppEvidence.Node> found=exactText(frame,text);return found.size()==1?found.get(0):null;
    }
    private static NativeAppEvidence.Node clickAncestor(NativeAppEvidence.Frame frame,NativeAppEvidence.Node child){
        NativeAppEvidence.Node best=null;
        for(NativeAppEvidence.Node n:frame.nodes){
            if(!usable(frame,n)||!n.clickable||!child.within(n))continue;
            if(best==null||n.path.length()>best.path.length())best=n;
        }
        return best;
    }
    private static boolean adjacent(NativeAppEvidence.Node left,NativeAppEvidence.Node right){
        return parent(left.path).equals(parent(right.path))&&childIndex(right.path)==childIndex(left.path)+1
                &&left.right<=right.left&&right.left-left.right<=Math.max(left.bottom-left.top,right.bottom-right.top)
                &&Math.min(left.bottom,right.bottom)>Math.max(left.top,right.top);
    }
    private static List<Map<String,Object>> promotions(NativeAppEvidence.Frame frame){
        List<Map<String,Object>> facts=new ArrayList<Map<String,Object>>();
        for(NativeAppEvidence.Node n:frame.nodes)
            if(usable(frame,n)&&TEXT.equals(n.className)&&PROMOTION.matcher(n.text).matches()){
                if(facts.size()==16)break;facts.add(n.fact("text"));
            }
        return facts;
    }
    private static String parent(String path){
        if(path==null)return "";int index=path.lastIndexOf('/');return index<0?"":path.substring(0,index);
    }
    private static boolean under(String path,String ancestor){
        return path!=null&&ancestor!=null&&path.startsWith(ancestor+"/");
    }
    private static String commonParent(String a,String b){
        if(a==null||b==null)return null;String p=parent(a);
        while(!p.isEmpty()){if(under(b,p))return p;p=parent(p);}return null;
    }
    private static int distance(String path,String ancestor){
        if(!under(path,ancestor))return -1;String suffix=path.substring(ancestor.length()+1);
        int count=1;for(int i=0;i<suffix.length();i++)if(suffix.charAt(i)=='/')count++;return count;
    }
    private static int childIndex(String path){
        if(path==null)return -1;try{return Integer.parseInt(path.substring(path.lastIndexOf('/')+1));}
        catch(NumberFormatException invalid){return -1;}
    }
    /** Terminal records carry the same normalized positive amount emitted by Quote. */
    static boolean isCanonicalObservedAmount(String value){
        if(value==null)return false;
        try{return value.equals(decimal(value));}
        catch(IllegalArgumentException invalid){return false;}
    }
    private static String decimal(String raw){
        NativeAppEvidence.need(raw!=null&&NUMBER.matcher(raw).matches(),"observed decimal amount required");
        BigDecimal value=new BigDecimal(raw);NativeAppEvidence.need(value.signum()>0,"positive observed amount required");
        return value.stripTrailingZeros().toPlainString();
    }
    private static Map<String,Object> map(){return new LinkedHashMap<String,Object>();}
    private static List<Map<String,Object>> immutableFacts(List<Map<String,Object>> source){
        List<Map<String,Object>> result=new ArrayList<Map<String,Object>>();
        for(Map<String,Object> fact:source)result.add(frozen(fact));return Collections.unmodifiableList(result);
    }
    private static Map<String,Object> frozen(Map<String,?> source){
        Map<String,Object> result=map();
        for(Map.Entry<String,?> entry:source.entrySet())result.put(entry.getKey(),freeze(entry.getValue()));
        return Collections.unmodifiableMap(result);
    }
    private static Object freeze(Object value){
        if(value instanceof Map<?,?>){
            Map<String,Object> result=map();for(Map.Entry<?,?> e:((Map<?,?>)value).entrySet()){
                NativeAppEvidence.need(e.getKey() instanceof String,"evidence key");
                result.put((String)e.getKey(),freeze(e.getValue()));
            }return Collections.unmodifiableMap(result);
        }
        if(value instanceof Iterable<?>){
            List<Object> result=new ArrayList<Object>();for(Object item:(Iterable<?>)value)result.add(freeze(item));
            return Collections.unmodifiableList(result);
        }
        return value;
    }
}
