package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

/** Pure candidate predicate, NOT a dispatch permit or a PhoneObservation.
 * No Session mutation, screenshot claim, query history, I/O, effect or retry.
 * Runtime must separately bind the original Session Attempt/Domain/NodeRef,
 * actual parent-child identities, current windows/IME, and one effect entry.
 * Query requires the real already-reserved Attempt and calendar-year history;
 * a matching snapshot alone cannot supply either. */
final class NativeActionSnapshotCheck {
    static final int MAX_NODES=1536, MAX_TEXT=32768, MAX_BYTES=1048576;
    static final int MAX_REJECTION_DIAGNOSTIC_BYTES=262144;
    static final int MAX_CLOCK_DIAGNOSTIC_BYTES=4096;
    static final String CTRIP="ctrip.android.view", XIAOMI="com.xiaomi.shop";
    static final String OPEN="open_flight_form", YEAR="inspect_departure_year", QUERY="query_observed_form", SEARCH="open_search", SEARCH_ICON="open_search_icon", SET_QUERY="set_product_query", SUBMIT_QUERY="submit_product_query";
    static final String PREVIEW_SKU="preview_open_sku";
    static final String PREVIEW_VARIANT="preview_select_requested_variant",PREVIEW_QUANTITY="preview_set_quantity_one",PREVIEW_CONFIRM="preview_open_confirmation";
    static boolean orderPreviewPurpose(String purpose){return PREVIEW_VARIANT.equals(purpose)||PREVIEW_QUANTITY.equals(purpose)||PREVIEW_CONFIRM.equals(purpose);}
    static final String CITY_DEPARTURE="diagnose_ctrip_departure_city",CITY_ARRIVAL="diagnose_ctrip_arrival_city";
    static boolean cityProbePurpose(String purpose){return CITY_DEPARTURE.equals(purpose)||CITY_ARRIVAL.equals(purpose);}
    private static boolean ctripFormPurpose(String purpose){return YEAR.equals(purpose)||QUERY.equals(purpose)||cityProbePurpose(purpose);}
    static final String CP=CTRIP+":id/";
    static final Set<String> NK=keys("path,parent_class,package,window_id,class,view_id,text,description,label,ref_signature_sha256,bounds,visible,enabled,clickable,editable,scrollable,focused,password,selected,checkable,checked,children,scroll_actions,ime_enter,input_sha256,action_click");
    static final Set<String> EK=keys("task_id,owner_sha256,target_sha256,authorization_sha256,selection_sha256,installed_set_sha256,goal_sha256,background_generation,origin_observation_id,package,display_id,window_id,rotation,width,height,root_bounds,window_metadata_sha256,reported_windows_sha256,reported_windows_complete,ime_visibility,captured_elapsed_ms,full_native_complete,visited,pending,node_omissions,text_omissions,child_omissions");
    static final Set<String> IDENTITY=keys("task_id,owner_sha256,target_sha256,authorization_sha256,selection_sha256,installed_set_sha256,goal_sha256,background_generation,origin_observation_id");
    static final Set<String> PROFILE_IDENTITY=keys("profile_target_sha256,profile_user_id,profile_user_serial,profile_full_uid,profile_task_id,profile_parent_task_id,profile_task_token_id");
    static final Set<String> PROFILE_AUTHORITY=union(IDENTITY,PROFILE_IDENTITY),PROFILE_ENVELOPE=union(EK,PROFILE_IDENTITY);
    private static void profileIdentity(Map<String,Object> fields){
        if(!fields.containsKey("profile_target_sha256"))return;
        int user=i(fields,"profile_user_id"),uid=i(fields,"profile_full_uid");
        need(user>0&&user<=21473&&uid>0&&uid/100000==user&&uid%100000>=10000&&uid%100000<90000
                &&time(fields,"profile_user_serial")>0&&sha(s(fields,"profile_target_sha256")),"profile full UID/serial/target");
        need(i(fields,"profile_task_id")>0&&i(fields,"profile_parent_task_id")>0
                &&i(fields,"profile_task_id")!=i(fields,"profile_parent_task_id")
                &&s(fields,"profile_task_token_id").matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"),"profile leaf/token");
    }
    static final Set<String> FORM_IDS=keys("tv_depart_city,tv_arrival_city,tv_depart_date,tv_adult_count,tv_child_count,tv_baby_count,bt_submit_inquire");
    static final Set<String> ROLES=keys("列表页头部重新搜索,单程TripSwitcherCity,单程TripSwitcherDate,单程列表页,单程,往返,多程,经济舱");
    static final String[] TILE_IDS={"home_grid_hotel_widget","home_grid_flight_widget","home_grid_train_widget","home_grid_travel_widget","home_grid_strategy_widget"};
    static final Pattern DATE=Pattern.compile("([0-9]{1,2})月([0-9]{1,2})日(今天|明天|后天|周[一二三四五六日天])");
    private NativeActionSnapshotCheck(){}

    /** A well-formed, bound two-census comparison found changed scene facts.
     * This is a refusal, never a dispatch/retry capability. Only the Service can
     * turn it into a stale outcome, still subject to the original drained guard. */
    enum CurrentnessReason { PROTECTED_SUBTREE_CHANGED, UNCLASSIFIED_TREE_CHANGE }
    static final class CurrentnessChanged extends IllegalArgumentException {
        private static final long serialVersionUID=1L;
        final CurrentnessReason reason;
        private CurrentnessChanged(CurrentnessReason reason,String detail){super(detail);this.reason=reason;}
    }

    /** Values copied only from the same still-live private Session Attempt.
     * This data object is deliberately not an authority/capability token.
     * refSha256 is SHA-256 of the full Service NodeRef.signature UTF-8 string,
     * including scroll/IME/focus/input bindings; it is not appTreeSignature. */
    static final class Intent {
        final String purpose,pkg,path,label,refSha256,run,node,actionSha,historySha,productQuery;
        final Map<String,Object> identity; final long started,deadline;
        Intent(String purpose,String pkg,String path,String label,String refSha256,String run,String node,
               String actionSha,String historySha,Map<String,Object> identity,long started,long deadline){
            this(purpose,pkg,path,label,refSha256,run,node,actionSha,historySha,identity,started,deadline,null);
        }
        Intent(String purpose,String pkg,String path,String label,String refSha256,String run,String node,
               String actionSha,String historySha,Map<String,Object> identity,long started,long deadline,String productQuery){
            need(Arrays.asList(OPEN,YEAR,QUERY,SEARCH,SEARCH_ICON,CITY_DEPARTURE,CITY_ARRIVAL).contains(purpose)
                    ||(SET_QUERY.equals(purpose)||SUBMIT_QUERY.equals(purpose)||PREVIEW_SKU.equals(purpose)||orderPreviewPurpose(purpose))&&XIAOMI.equals(pkg),"unsupported purpose");
            need(((SEARCH.equals(purpose)||SEARCH_ICON.equals(purpose)||SET_QUERY.equals(purpose)||SUBMIT_QUERY.equals(purpose)||PREVIEW_SKU.equals(purpose)||orderPreviewPurpose(purpose))?XIAOMI:CTRIP).equals(pkg),"purpose/package mismatch");
            need(SUBMIT_QUERY.equals(purpose)?"AX3000T".equalsIgnoreCase(productQuery)&&historySha==null:
                    PREVIEW_QUANTITY.equals(purpose)?"1".equals(productQuery):productQuery==null,"original supported literal required");
            need(path(path)&&label!=null&&label.length()<=4096&&sha(refSha256)&&id(run)&&node!=null&&node.matches("n[0-9]{1,4}")&&sha(actionSha),"original action identity");
            need(identity!=null&&(identity.keySet().equals(IDENTITY)||identity.keySet().equals(PROFILE_AUTHORITY)),"exact authority identity");
            profileIdentity(identity);
            need(!QUERY.equals(purpose)||sha(historySha)&&!hash("").equals(historySha),"real query history binding missing");
            need(!cityProbePurpose(purpose)||sha(historySha)&&identity.keySet().equals(PROFILE_AUTHORITY),
                    "original managed city diagnostic offer history required");
            need(!PREVIEW_SKU.equals(purpose)||sha(historySha)&&identity.keySet().equals(PROFILE_AUTHORITY),
                    "original managed selector history required");
            need(!orderPreviewPurpose(purpose)||sha(historySha)&&identity.keySet().equals(PROFILE_AUTHORITY)
                    &&Integer.valueOf(10).equals(identity.get("profile_user_id"))
                    &&Long.valueOf(10).equals(identity.get("profile_user_serial")),
                    "original qualified same-managed-instance order-preview offer history required");
            need(started>=0&&deadline>started&&deadline-started<=8000,"original action deadline");
            this.purpose=purpose;this.pkg=pkg;this.path=path;this.label=label;this.refSha256=refSha256;this.run=run;this.node=node;
            this.actionSha=actionSha;this.historySha=historySha;this.productQuery=productQuery;
            this.identity=freeze(identity);this.started=started;this.deadline=deadline;
        }
    }
    static final class Node {
        final Map<String,Object> v; final String path,pkg,cls,view,text,desc,parent,label; final List<Integer> bounds; final int children;
        Node(Map<String,Object> input){
            need(input!=null&&input.keySet().equals(NK),"complete exact node fields");v=freeze(input);
            path=s(v,"path");pkg=s(v,"package");cls=s(v,"class");view=s(v,"view_id");text=s(v,"text");desc=s(v,"description");parent=s(v,"parent_class");label=nullable(v,"label");
            need(path(path)&&!pkg.isEmpty()&&pkg.length()<=192&&!cls.isEmpty()&&cls.length()<=128&&parent.length()<=128&&view.length()<=256,"bounded complete node names");
            need(text.length()<=1024&&desc.length()<=1024&&(label==null||label.length()<=4096),"complete bounded text");
            need(s(v,"scroll_actions").length()<=1024&&s(v,"ime_enter").length()<=512,"bounded node action metadata");
            for(String k:Arrays.asList("visible","enabled","clickable","editable","scrollable","focused","password","selected","checkable","checked","action_click"))b(v,k);
            for(String k:Arrays.asList("ref_signature_sha256","input_sha256"))need(v.get(k)==null||sha(s(v,k)),"actual signature/hash");
            bounds=rect(v.get("bounds"));children=i(v,"children");need(children>=0&&children<=MAX_NODES&&i(v,"window_id")>=0,"children/window bounds");
        }
        boolean visible(){return b(v,"visible")&&bounds.get(2)>bounds.get(0)&&bounds.get(3)>bounds.get(1);}
        boolean usable(){return visible()&&b(v,"enabled")&&!b(v,"password");}
        boolean click(){return usable()&&b(v,"clickable")&&b(v,"action_click")&&!b(v,"editable");}
        boolean within(Node p){return under(path,p.path)&&contains(p.bounds,bounds);}
    }
    private static boolean previewNeutral(Node n){
        if(n==null||!XIAOMI.equals(n.pkg)||!n.view.isEmpty()||!n.desc.isEmpty())return false;
        for(String k:Arrays.asList("editable","password","selected","checkable","checked","focused"))
            if(!Boolean.FALSE.equals(n.v.get(k)))return false;
        return Boolean.TRUE.equals(n.v.get("enabled"));
    }
    static Node previewScrollContainer(Map<String,Node> rows){
        if(previewTradeInLayout(rows))return previewTradeInScrollContainer(rows);
        Node scroll=rows.get("0/0"),hint=rows.get("0/0/15"),entry=rows.get("0/0/16"),
                model=rows.get("0/0/16/0"),units=rows.get("0/0/16/1");
        if(!previewNeutral(scroll)||!scroll.usable()||!"android.widget.ScrollView".equals(scroll.cls)
                ||!"android.widget.FrameLayout".equals(scroll.parent)||!scroll.text.isEmpty()||!"".equals(scroll.label)
                ||!Boolean.TRUE.equals(scroll.v.get("scrollable"))||!Boolean.FALSE.equals(scroll.v.get("clickable"))
                ||!Boolean.FALSE.equals(scroll.v.get("action_click")))return null;
        if(!previewNeutral(hint)||!"android.widget.TextView".equals(hint.cls)||!"android.widget.ScrollView".equals(hint.parent)
                ||hint.children!=0||!"已选".equals(hint.text)||!Boolean.FALSE.equals(hint.v.get("clickable"))
                ||!Boolean.FALSE.equals(hint.v.get("action_click"))||!Boolean.FALSE.equals(hint.v.get("scrollable")))return null;
        if(!previewNeutral(entry)||!"android.view.ViewGroup".equals(entry.cls)||!"android.widget.ScrollView".equals(entry.parent)
                ||entry.children!=2||!entry.text.isEmpty()||!Boolean.TRUE.equals(entry.v.get("clickable"))
                ||!Boolean.TRUE.equals(entry.v.get("action_click"))||!Boolean.FALSE.equals(entry.v.get("scrollable")))return null;
        for(Node n:Arrays.asList(model,units)){
            if(!previewNeutral(n)||!"android.widget.TextView".equals(n.cls)||!"android.view.ViewGroup".equals(n.parent)
                    ||n.children!=0||!Boolean.FALSE.equals(n.v.get("clickable"))||!Boolean.FALSE.equals(n.v.get("action_click"))
                    ||!Boolean.FALSE.equals(n.v.get("scrollable")))return null;
        }
        // These are the literal recorded selector children, not a selected-SKU or quantity proof.
        if(!"Xiaomi路由器AX3000T".equals(model.text.trim())||!"X1".equals(units.text.trim()))return null;
        return scroll;
    }
    static Node previewVisibleSelector(Map<String,Node> rows){
        if(previewTradeInLayout(rows))return previewTradeInVisibleSelector(rows);
        Node scroll=previewScrollContainer(rows);if(scroll==null)return null;
        Node hint=rows.get("0/0/15"),entry=rows.get("0/0/16");
        if(!hint.usable()||!entry.click()||entry.label==null||entry.label.isEmpty()
                ||!sha((String)entry.v.get("ref_signature_sha256"))
                ||!hint.within(scroll)||!entry.within(scroll)||hint.bounds.get(2)>entry.bounds.get(0)
                ||!hint.bounds.get(1).equals(entry.bounds.get(1))||!hint.bounds.get(3).equals(entry.bounds.get(3)))return null;
        for(String p:Arrays.asList("0/0/16/0","0/0/16/1")){
            Node n=rows.get(p);
            if(!n.usable()||!n.within(entry)||!n.bounds.get(1).equals(entry.bounds.get(1))
                    ||!n.bounds.get(3).equals(entry.bounds.get(3)))return null;
        }
        return entry;
    }
    /** The second observed detail layout has its own raw structural identity.
     * Offscreen text is only a navigation constraint, never a retained selector,
     * selected-SKU fact, quantity proof, price, NodeRef or dispatch permit. */
    private static boolean previewTradeInLayout(Map<String,Node> rows){
        // Total counts also include unrelated footer/marketing descendants.
        // Keep the bounded complete tree and every original semantic role;
        // visible selector/ref checks and the exact fresh-tree comparison below
        // still decide whether a model-selected click may be considered.
        if(rows==null||rows.isEmpty()||rows.size()>MAX_NODES)return false;
        Node root=rows.get("0"),scroll=rows.get("0/0");
        if(root==null||root.children<1||!"android.widget.FrameLayout".equals(root.cls)
                ||!XIAOMI.equals(root.pkg)||scroll==null||scroll.children<21)return false;
        if(!previewTradeInRole(rows.get("0/0/6"),"android.widget.TextView","android.widget.ScrollView",0,false,"Xiaomi路由器AX3000T"))return false;
        String[] labels={"一站式换新，省心更贴心","享上门服务","以旧换新更超值"};
        for(int i=0;i<labels.length;i++)
            if(!previewTradeInRole(rows.get("0/0/"+(14+i)),"android.widget.TextView","android.widget.ScrollView",0,false,labels[i]))return false;
        if(!previewTradeInRole(rows.get("0/0/17"),"android.view.ViewGroup","android.widget.ScrollView",1,true,"")
                ||!previewTradeInRole(rows.get("0/0/17/0"),"android.widget.TextView","android.view.ViewGroup",0,false,"立即换新")
                ||!previewTradeInRole(rows.get("0/0/18"),"android.view.ViewGroup","android.widget.ScrollView",3,true,""))return false;
        String[] activity={"活动","分期免息","最高享3期免息，低至49.67元/期"};
        for(int i=0;i<activity.length;i++)
            if(!previewTradeInRole(rows.get("0/0/18/"+i),"android.widget.TextView","android.view.ViewGroup",0,false,activity[i]))return false;
        for(Node node:rows.values()){
            if(!XIAOMI.equals(node.pkg)||!root.v.get("window_id").equals(node.v.get("window_id")))return false;
            for(int i=0;i<node.children;i++)if(!rows.containsKey(node.path+"/"+i))return false;
            if(!"0".equals(node.path)){
                Node parent=rows.get(parent(node.path));
                if(parent==null||!parent.cls.equals(node.parent)||Integer.parseInt(node.path.substring(node.path.lastIndexOf('/')+1))>=parent.children)return false;
            }
        }
        return true;
    }
    private static boolean previewTradeInRole(Node n,String cls,String parent,int children,boolean clickable,String text){
        return previewNeutral(n)&&cls.equals(n.cls)&&parent.equals(n.parent)&&n.children==children&&text.equals(n.text)
                &&Boolean.valueOf(clickable).equals(n.v.get("clickable"))
                &&Boolean.valueOf(clickable).equals(n.v.get("action_click"))&&!b(n.v,"scrollable");
    }
    static String previewSelectorEntryPath(Map<String,Node> rows){
        return previewTradeInLayout(rows)?"0/0/20":"0/0/16";
    }

    private static Node previewTradeInScrollContainer(Map<String,Node> rows){
        if(!previewTradeInLayout(rows))return null;
        Node scroll=rows.get("0/0"),hint=rows.get("0/0/19"),entry=rows.get("0/0/20"),
                model=rows.get("0/0/20/0"),units=rows.get("0/0/20/1");
        if(!previewNeutral(scroll)||!scroll.usable()||!"android.widget.ScrollView".equals(scroll.cls)
                ||!"android.widget.FrameLayout".equals(scroll.parent)||!scroll.text.isEmpty()||!"".equals(scroll.label)
                ||!Boolean.TRUE.equals(scroll.v.get("scrollable"))||!Boolean.FALSE.equals(scroll.v.get("clickable"))
                ||!Boolean.FALSE.equals(scroll.v.get("action_click")))return null;
        if(!previewNeutral(hint)||!"android.widget.TextView".equals(hint.cls)||!"android.widget.ScrollView".equals(hint.parent)
                ||hint.children!=0||!"已选".equals(hint.text)||!Boolean.FALSE.equals(hint.v.get("clickable"))
                ||!Boolean.FALSE.equals(hint.v.get("action_click"))||!Boolean.FALSE.equals(hint.v.get("scrollable")))return null;
        if(!previewNeutral(entry)||!"android.view.ViewGroup".equals(entry.cls)||!"android.widget.ScrollView".equals(entry.parent)
                ||entry.children!=2||!entry.text.isEmpty()||!Boolean.TRUE.equals(entry.v.get("clickable"))
                ||!Boolean.TRUE.equals(entry.v.get("action_click"))||!Boolean.FALSE.equals(entry.v.get("scrollable")))return null;
        for(Node n:Arrays.asList(model,units)){
            if(!previewNeutral(n)||!"android.widget.TextView".equals(n.cls)||!"android.view.ViewGroup".equals(n.parent)
                    ||n.children!=0||!Boolean.FALSE.equals(n.v.get("clickable"))||!Boolean.FALSE.equals(n.v.get("action_click"))
                    ||!Boolean.FALSE.equals(n.v.get("scrollable")))return null;
        }
        // These are the literal recorded selector children, not a selected-SKU or quantity proof.
        if(!"Xiaomi路由器AX3000T".equals(model.text.trim())||!"X1".equals(units.text.trim()))return null;
        return scroll;
    }
    private static Node previewTradeInVisibleSelector(Map<String,Node> rows){
        Node scroll=previewTradeInScrollContainer(rows);if(scroll==null)return null;
        Node hint=rows.get("0/0/19"),entry=rows.get("0/0/20");
        if(!hint.usable()||!entry.click()||entry.label==null||entry.label.isEmpty()
                ||!sha((String)entry.v.get("ref_signature_sha256"))
                ||!hint.within(scroll)||!entry.within(scroll)||hint.bounds.get(2)>entry.bounds.get(0)
                ||!hint.bounds.get(1).equals(entry.bounds.get(1))||!hint.bounds.get(3).equals(entry.bounds.get(3)))return null;
        for(String p:Arrays.asList("0/0/20/0","0/0/20/1")){
            Node n=rows.get(p);
            if(!n.usable()||!n.within(entry)||!n.bounds.get(1).equals(entry.bounds.get(1))
                    ||!n.bounds.get(3).equals(entry.bounds.get(3)))return null;
        }
        return entry;
    }
    /** A recycled, already scrolled detail tree has different child indices.
     * Recognize only the unique visible selected-entry group and the complete
     * detail header/footer. This is a navigation description, never a SKU,
     * quantity, price or purchase claim; its caller must prove the disclosure. */
    static Node previewRevealedSelector(Map<String,Node> rows){
        if(rows==null||rows.isEmpty()||rows.size()>MAX_NODES)return null;
        Node root=rows.get("0"),scroll=rows.get("0/0"),hint=null;
        if(!previewNeutral(root)||!root.usable()||!"android.widget.FrameLayout".equals(root.cls)
                ||!root.parent.isEmpty()||root.children<1||!root.text.isEmpty()
                ||b(root.v,"clickable")||b(root.v,"action_click")||b(root.v,"scrollable"))return null;
        if(!previewNeutral(scroll)||!scroll.usable()||!"android.widget.ScrollView".equals(scroll.cls)
                ||!"android.widget.FrameLayout".equals(scroll.parent)||!scroll.within(root)
                ||!scroll.text.isEmpty()||!"".equals(scroll.label)||!b(scroll.v,"scrollable")
                ||b(scroll.v,"clickable")||b(scroll.v,"action_click"))return null;
        for(Node n:rows.values()){
            if(!XIAOMI.equals(n.pkg)||!root.v.get("window_id").equals(n.v.get("window_id")))return null;
            for(int i=0;i<n.children;i++)if(!rows.containsKey(n.path+"/"+i))return null;
            if(!"0".equals(n.path)){
                Node p=rows.get(parent(n.path));
                if(p==null||!p.cls.equals(n.parent)||Integer.parseInt(n.path.substring(n.path.lastIndexOf('/')+1))>=p.children)return null;
            }
            if("已选".equals(n.text)){
                if(hint!=null||!parent(n.path).equals(scroll.path))return null;
                hint=n;
            }
        }
        if(hint==null||!previewTradeInRole(hint,"android.widget.TextView","android.widget.ScrollView",0,false,"已选")
                ||!hint.usable()||!hint.within(scroll))return null;
        int index=Integer.parseInt(hint.path.substring(hint.path.lastIndexOf('/')+1));
        Node entry=rows.get(scroll.path+"/"+(index+1));
        if(!previewTradeInRole(entry,"android.view.ViewGroup","android.widget.ScrollView",2,true,"")
                ||!entry.click()||!entry.within(scroll)||!"Xiaomi路由器AX3000T · X1".equals(entry.label)
                ||!sha((String)entry.v.get("ref_signature_sha256"))
                ||!hint.bounds.get(2).equals(entry.bounds.get(0))
                ||!hint.bounds.get(1).equals(entry.bounds.get(1))||!hint.bounds.get(3).equals(entry.bounds.get(3)))return null;
        Node model=rows.get(entry.path+"/0"),units=rows.get(entry.path+"/1");
        if(!previewTradeInRole(model,"android.widget.TextView","android.view.ViewGroup",0,false,"Xiaomi路由器AX3000T ")
                ||!previewTradeInRole(units,"android.widget.TextView","android.view.ViewGroup",0,false," X1"))return null;
        for(Node n:Arrays.asList(model,units))
            if(!n.usable()||!n.within(entry)||!n.bounds.get(1).equals(entry.bounds.get(1))
                    ||!n.bounds.get(3).equals(entry.bounds.get(3)))return null;
        if(!model.bounds.get(0).equals(entry.bounds.get(0))||!model.bounds.get(2).equals(units.bounds.get(0)))return null;
        Node previous=null;int headerBottom=-1;
        for(String label:Arrays.asList("商品","评价","详情","推荐")){
            Node tab=previewRootTextControl(rows,root,label);
            if(tab==null
                    ||previous!=null&&(previous.bounds.get(2)>tab.bounds.get(0)
                        ||!previous.bounds.get(1).equals(tab.bounds.get(1))||!previous.bounds.get(3).equals(tab.bounds.get(3))))return null;
            previous=tab;headerBottom=tab.bounds.get(3);
        }
        if(headerBottom>hint.bounds.get(1)
                &&!previewRevealedHeaderClipping(rows,root,scroll,hint,entry,model,units,headerBottom))return null;
        Node cart=previewRootTextControl(rows,root,"加入购物车"),buy=previewRootTextControl(rows,root,"立即购买");
        if(cart==null||buy==null||cart==buy||cart.bounds.get(2)>buy.bounds.get(0)
                ||cart.bounds.get(1)<scroll.bounds.get(3)||buy.bounds.get(1)<scroll.bounds.get(3)
                ||!cart.bounds.get(1).equals(buy.bounds.get(1))||!cart.bounds.get(3).equals(buy.bounds.get(3)))return null;
        return entry;
    }
    /** A fixed detail header may clip only the top of this already disclosed
     * row. Every current semantic member and the actual click centre must stay
     * strictly below it; the remaining whole row band must be free of every
     * other visible root child. Do not infer z-order or expose a hidden entry.
     * This is still only a selector description; the caller retains original
     * disclosure ownership, full fresh-census equality and one-effect gates. */
    private static boolean previewRevealedHeaderClipping(Map<String,Node> rows,Node root,Node scroll,
            Node hint,Node entry,Node model,Node units,int headerBottom){
        for(Node n:Arrays.asList(hint,entry,model,units)){
            int top=n.bounds.get(1),bottom=n.bounds.get(3);
            if(headerBottom<=top||headerBottom>=top+(bottom-top)/2)return false;
        }
        int left=hint.bounds.get(0),right=entry.bounds.get(2),bottom=entry.bounds.get(3);
        for(Node n:rows.values()){
            if(n==root||n==scroll||!root.path.equals(parent(n.path))||!Boolean.TRUE.equals(n.v.get("visible")))continue;
            // Half-open rectangles: the fixed header ending at the band's top
            // does not cover it. Disabled or non-clickable overlays still do.
            if(n.bounds.get(0)<right&&n.bounds.get(2)>left
                    &&n.bounds.get(1)<bottom&&n.bounds.get(3)>headerBottom)return false;
        }
        return true;
    }
    private static Node previewRootTextControl(Map<String,Node> rows,Node root,String label){
        Node found=null;
        for(Node n:rows.values())if(label.equals(n.text)){
            Node group=rows.get(parent(n.path));
            if(found!=null||!previewTradeInRole(n,"android.widget.TextView","android.view.ViewGroup",0,false,label)
                    ||!n.usable()||group==null||!parent(group.path).equals(root.path)
                    ||!previewRootControlRole(group,label)
                    ||!group.click()||!group.within(root)||!n.within(group)||!label.equals(group.label))return null;
            found=group;
        }
        return found;
    }
    private static boolean previewRootControlRole(Node n,String label){
        if(n==null||!XIAOMI.equals(n.pkg)||!"android.view.ViewGroup".equals(n.cls)
                ||!"android.widget.FrameLayout".equals(n.parent)||n.children!=1
                ||!n.text.isEmpty()||!n.desc.isEmpty()||!n.view.isEmpty()
                ||!Boolean.valueOf("商品".equals(label)).equals(n.v.get("selected")))return false;
        for(String flag:Arrays.asList("editable","password","checkable","checked","focused","scrollable"))
            if(!Boolean.FALSE.equals(n.v.get(flag)))return false;
        return n.click();
    }
    /** Called only after the comparator's unchanged authority/window/clock checks. */
    private static Map<String,Object> comparePreviewSelector(Intent in,Snapshot old,
            Snapshot fresh){
        need(PREVIEW_SKU.equals(in.purpose)&&XIAOMI.equals(in.pkg)
                &&sha(in.historySha)&&in.identity.containsKey("profile_target_sha256")
                &&Integer.valueOf(10).equals(in.identity.get("profile_user_id"))
                &&Long.valueOf(10).equals(in.identity.get("profile_user_serial")),"same managed selector history required");
        Node a=previewVisibleSelector(old.nodes),b=previewVisibleSelector(fresh.nodes);
        if(a==null)a=previewRevealedSelector(old.nodes);
        if(b==null)b=previewRevealedSelector(fresh.nodes);
        need(a!=null&&b!=null&&in.path.equals(a.path)&&in.path.equals(b.path)&&in.label.equals(a.label)
                &&in.refSha256.equals(a.v.get("ref_signature_sha256")),"original visible selector target/ref required");
        need(old.nodes.keySet().equals(fresh.nodes.keySet()),"complete selector census membership changed");
        for(String p:old.nodes.keySet())need(old.node(p).v.equals(fresh.node(p).v),"complete selector census changed: "+p);
        Map<String,Object> out=new TreeMap<String,Object>();out.put("schema","hepta.native-action-snapshot-comparison.candidate.v1");
        out.put("purpose",in.purpose);out.put("target_path",in.path);out.put("model_run_id",in.run);out.put("original_node_id",in.node);
        out.put("original_action_sha256",in.actionSha);out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("before_snapshot_sha256",old.sha);out.put("fresh_snapshot_sha256",fresh.sha);
        out.put("semantic_sha256",hash(canonical(a.v)));out.put("protected_subtrees",Collections.singletonList("0"));
        out.put("checked_ancestors",Arrays.asList("0","0/0",a.path));out.put("variable_branch_anchors",Collections.emptyList());
        out.put("changed_paths",Collections.emptyList());out.put("changed_paths_truncated",false);
        out.put("query_history_binding_sha256",in.historySha);out.put("query_history_proved_by_comparator",false);
        out.put("grants_dispatch",false);out.put("provider_frame_constructed",false);out.put("session_observed_called",false);
        out.put("live_node_chain_window_and_one_effect_recheck_required",true);out.put("business_verified",false);
        return freeze(out);
    }
    /** Only equality/currentness for a separately qualified original private
     * Session offer. It does not recognize a SKU page or certify that a button
     * reaches confirmation. No changed node or unrelated branch is tolerated.
     * The Service still checks the original NodeRef, actual parent chain,
     * ACTION_CLICK/SET_TEXT, OWNER, lease and one-use guard at effect entry. */
    private static Map<String,Object> compareOrderPreview(Intent in,Snapshot old,Snapshot fresh){
        need(orderPreviewPurpose(in.purpose)&&XIAOMI.equals(in.pkg)&&sha(in.historySha)
                &&in.identity.keySet().equals(PROFILE_AUTHORITY)
                &&Integer.valueOf(10).equals(in.identity.get("profile_user_id"))
                &&Long.valueOf(10).equals(in.identity.get("profile_user_serial")),"same managed qualified preview offer required");
        Node target=old.node(in.path),current=fresh.node(in.path);
        need(target.usable()&&current.usable()&&in.label.equals(target.label)
                &&in.refSha256.equals(target.v.get("ref_signature_sha256"))
                &&NativeXiaomiOrderPreviewProtocol.safeTargetLabel(in.label),"original non-transaction preview target required");
        if(PREVIEW_QUANTITY.equals(in.purpose)){
            need("1".equals(in.productQuery)&&b(target.v,"editable")&&b(current.v,"editable")
                    &&target.text.matches("[1-9][0-9]?")&&!b(target.v,"password"),"one actual bounded quantity editor and literal one required");
        }else{
            need(target.click()&&current.click(),"actual navigation/variant click required");
            if(PREVIEW_VARIANT.equals(in.purpose))need("白色".equals(target.label),"exact requested observed variant required");
        }
        need(old.nodes.keySet().equals(fresh.nodes.keySet()),"complete preview census membership changed");
        for(String path:old.nodes.keySet())need(old.node(path).v.equals(fresh.node(path).v),"complete preview census changed: "+path);
        Map<String,Object> out=new TreeMap<String,Object>();out.put("schema","hepta.native-action-snapshot-comparison.candidate.v1");
        out.put("purpose",in.purpose);out.put("target_path",in.path);out.put("model_run_id",in.run);out.put("original_node_id",in.node);
        out.put("original_action_sha256",in.actionSha);out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("before_snapshot_sha256",old.sha);out.put("fresh_snapshot_sha256",fresh.sha);
        out.put("semantic_sha256",hash(canonical(target.v)));out.put("protected_subtrees",Collections.singletonList("0"));
        List<String> ancestors=new ArrayList<String>();String at=in.path;
        while(true){ancestors.add(at);if("0".equals(at))break;at=parent(at);}
        out.put("checked_ancestors",ancestors);out.put("variable_branch_anchors",Collections.emptyList());
        out.put("changed_paths",Collections.emptyList());out.put("changed_paths_truncated",false);
        out.put("query_history_binding_sha256",in.historySha);out.put("query_history_proved_by_comparator",false);
        out.put("sku_page_or_confirmation_route_proved_by_comparator",false);
        out.put("grants_dispatch",false);out.put("provider_frame_constructed",false);out.put("session_observed_called",false);
        out.put("live_node_chain_window_and_one_effect_recheck_required",true);out.put("business_verified",false);
        return freeze(out);
    }
    static final class Snapshot {
        final Map<String,Object> env; final Map<String,Node> nodes; final String sha;
        Snapshot(Map<String,Object> input,List<Node> list){
            need(input!=null&&(input.keySet().equals(EK)||input.keySet().equals(PROFILE_ENVELOPE)),"complete exact envelope");env=freeze(input);
            profileIdentity(env);
            need(b(env,"full_native_complete")&&b(env,"reported_windows_complete")&&"hidden".equals(s(env,"ime_visibility")),"actual complete census/known hidden IME");
            for(String k:Arrays.asList("pending","node_omissions","text_omissions","child_omissions"))need(i(env,k)==0,"collection omitted "+k);
            for(String k:Arrays.asList("owner_sha256","target_sha256","authorization_sha256","selection_sha256","installed_set_sha256","goal_sha256","window_metadata_sha256","reported_windows_sha256"))need(sha(s(env,k)),"identity hash "+k);
            need(id(s(env,"task_id"))&&id(s(env,"origin_observation_id"))&&s(env,"background_generation").matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"),"task/observation/lease");
            need(i(env,"display_id")>0&&i(env,"window_id")>=0&&i(env,"rotation")>=0&&i(env,"rotation")<=3&&i(env,"width")>0&&i(env,"height")>0&&time(env,"captured_elapsed_ms")>=0,"display/clock");
            need(list!=null&&!list.isEmpty()&&list.size()<=MAX_NODES&&i(env,"visited")==list.size(),"full visited nodes, not retained subset");
            Map<String,Node> rows=new TreeMap<String,Node>();int chars=0;
            for(Node n:list){need(n!=null&&!rows.containsKey(n.path),"duplicate path");rows.put(n.path,n);
                need(n.pkg.equals(s(env,"package"))&&i(n.v,"window_id")==i(env,"window_id"),"foreign node/window");
                chars+=n.text.length()+n.desc.length();need(chars<=MAX_TEXT,"full text cap");}
            Node root=rows.get("0");need(root!=null&&root.visible()&&root.bounds.equals(rect(env.get("root_bounds"))),"actual root");
            for(Node n:rows.values()){
                if(!"0".equals(n.path)){Node p=rows.get(parent(n.path));need(p!=null&&n.parent.equals(p.cls)&&index(n.path)<p.children,"complete real parent/slot");}
                for(int x=0;x<n.children;x++)need(rows.containsKey(n.path+"/"+x),"missing child slot");
            }
            nodes=Collections.unmodifiableMap(rows);Map<String,Object> serial=new TreeMap<String,Object>();serial.put("envelope",env);
            List<Map<String,Object>> values=new ArrayList<Map<String,Object>>();for(Node n:rows.values())values.add(n.v);serial.put("nodes",values);
            String raw=canonical(serial);need(raw.getBytes(StandardCharsets.UTF_8).length<=MAX_BYTES,"full snapshot byte cap");sha=hash(raw);
        }
        Node node(String path){Node n=nodes.get(path);need(n!=null,"missing path: "+path);return n;}
    }
    static Map<String,Object> compare(Intent in,Snapshot old,Snapshot fresh,long now){
        need(in!=null&&old!=null&&fresh!=null,"two complete actual snapshots");
        need(old.env.keySet().equals(fresh.env.keySet())
                &&old.env.containsKey("profile_target_sha256")==in.identity.containsKey("profile_target_sha256"),"profile mode changed");
        for(String k:in.identity.keySet())need(in.identity.get(k).equals(old.env.get(k))&&in.identity.get(k).equals(fresh.env.get(k)),"binding changed: "+k);
        need(in.pkg.equals(s(old.env,"package"))&&in.pkg.equals(s(fresh.env,"package")),"App changed");
        long first=time(old.env,"captured_elapsed_ms"),last=time(fresh.env,"captured_elapsed_ms");
        need(first<=in.started&&in.started<=last&&last<=now&&now<in.deadline&&now-first<=90000,"original age/deadline/clock");
        Map<String,Object> a=new TreeMap<String,Object>(old.env),z=new TreeMap<String,Object>(fresh.env);
        for(String k:Arrays.asList("captured_elapsed_ms","visited")){a.remove(k);z.remove(k);}
        need(a.equals(z),"window/display/IME/authority differs");
        if(SET_QUERY.equals(in.purpose))return compareEmptySearchInput(in,old,fresh);
        if(SUBMIT_QUERY.equals(in.purpose))return compareFilledSearchQuery(in,old,fresh);
        if(PREVIEW_SKU.equals(in.purpose))return comparePreviewSelector(in,old,fresh);
        if(orderPreviewPurpose(in.purpose))return compareOrderPreview(in,old,fresh);
        Node target=old.node(in.path),newTarget=fresh.node(in.path);
        need(target.click()&&newTarget.click()&&in.label.equals(target.label)&&in.refSha256.equals(target.v.get("ref_signature_sha256")),"original target/ref/label");
        need(searchEntryTarget(in,old)
                ?stableHintFacts(target,null).equals(stableHintFacts(newTarget,null))
                :target.v.equals(newTarget.v),"target facts changed");
        Scope before=scope(in,old),after=scope(in,fresh);
        need(before.roots.equals(after.roots)&&before.facts.equals(after.facts),"fresh purpose semantics differ");
        need(roleFacts(in,old).equals(roleFacts(in,fresh)),"global Provider roles/ambiguity changed");
        for(String p:before.ancestors)need(old.node(p).v.equals(fresh.node(p).v),"actual ancestor changed: "+p);
        Map<String,String> homeVariations=xiaomiSearchHomeVariations(in,old,fresh);
        homeVariations.putAll(xiaomiSearchImageCarouselVariation(in,old,fresh));
        homeVariations.putAll(xiaomiSearchIconHintVariation(in,old,fresh));
        for(String p:union(old.nodes.keySet(),fresh.nodes.keySet()))if(protectedPath(p,before.roots)&&!protectedPath(p,homeVariations.keySet())){
            if(!(old.nodes.containsKey(p)&&fresh.nodes.containsKey(p)&&old.node(p).v.equals(fresh.node(p).v)))
                throw new CurrentnessChanged(CurrentnessReason.PROTECTED_SUBTREE_CHANGED,"complete protected subtree changed: "+p);
        }
        Set<String> anchors=anchors(in,old,fresh,before);List<String> changed=new ArrayList<String>();
        CtripFormRegion formRegion=(ctripFormPurpose(in.purpose))
                ?ctripFormRegions(old,fresh,before.roots):new CtripFormRegion(Collections.<String>emptySet(),Collections.<String,Object>emptyMap());
        anchors.addAll(formRegion.roots);
        Set<String> classified=union(anchors,homeVariations.keySet());
        for(String p:union(old.nodes.keySet(),fresh.nodes.keySet())){
            Node x=old.nodes.get(p),y=fresh.nodes.get(p);if(x!=null&&y!=null&&x.v.equals(y.v))continue;
            String found=null;for(String root:classified)if(p.equals(root)||under(p,root)){need(found==null,"overlapping variable anchors");found=root;}
            if(found==null)throw new CurrentnessChanged(CurrentnessReason.UNCLASSIFIED_TREE_CHANGE,"change outside proved disjoint branch: "+p);
            changed.add(p);
        }
        Map<String,Object> out=new TreeMap<String,Object>();out.put("schema","hepta.native-action-snapshot-comparison.candidate.v1");
        out.put("purpose",in.purpose);out.put("target_path",in.path);out.put("model_run_id",in.run);out.put("original_node_id",in.node);
        out.put("original_action_sha256",in.actionSha);out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("before_snapshot_sha256",old.sha);out.put("fresh_snapshot_sha256",fresh.sha);out.put("semantic_sha256",hash(canonical(before.facts)));
        out.put("protected_subtrees",new ArrayList<String>(before.roots));out.put("checked_ancestors",new ArrayList<String>(before.ancestors));
        out.put("variable_branch_anchors",new ArrayList<String>(anchors));out.put("changed_paths",changed);out.put("changed_paths_truncated",false);
        out.put("xiaomi_search_home_variations",homeVariations);out.put("fully_unoccluded_claimed",false);
        if(!formRegion.roots.isEmpty())out.put("ctrip_form_action_region",formRegion.evidence);
        if(searchIconTarget(in,old)||searchEntryTarget(in,old))out.put("navigation_semantics_device_verified",false);
        if(searchEntryTarget(in,old))out.put("search_entry_original_reference_retained_fresh_signature_required",true);
        out.put("query_history_binding_sha256",in.historySha);out.put("query_history_proved_by_comparator",false);
        out.put("grants_dispatch",false);out.put("provider_frame_constructed",false);out.put("session_observed_called",false);
        out.put("live_node_chain_window_and_one_effect_recheck_required",true);out.put("business_verified",false);return freeze(out);
    }
    /** Only the original model-issued literal input may use this separate
     * proof. Ordinary comparison purposes and their click predicates are unchanged. */
    private static Map<String,Object> compareEmptySearchInput(Intent in,Snapshot old,Snapshot fresh){
        Node target=old.node(in.path);
        need(NativeXiaomiSearchInputObservation.QUERY_PATH.equals(in.path)&&target.usable()&&b(target.v,"editable")
                &&in.label.equals(target.label)&&in.refSha256.equals(target.v.get("ref_signature_sha256")),"original empty-query target/ref/label");
        Map<String,Object> out=new TreeMap<String,Object>(NativeXiaomiSearchInputObservation.compare(old,fresh));
        out.put("schema","hepta.native-action-snapshot-comparison.candidate.v1");out.put("purpose",in.purpose);
        out.put("target_path",in.path);out.put("model_run_id",in.run);out.put("original_node_id",in.node);
        out.put("original_action_sha256",in.actionSha);out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("fresh_snapshot_sha256",fresh.sha);out.put("query_history_binding_sha256",in.historySha);
        out.put("query_history_proved_by_comparator",false);out.put("grants_dispatch",false);
        out.put("provider_frame_constructed",false);out.put("session_observed_called",false);
        out.put("live_node_chain_window_and_one_effect_recheck_required",true);out.put("business_verified",false);return freeze(out);
    }
    /** The same already-journaled model click may tolerate only the complete
     * recommendation-chip variation below the exact filled toolbar. The query
     * literal comes from the private Session goal, never from a changed tree. */
    private static Map<String,Object> compareFilledSearchQuery(Intent in,Snapshot old,Snapshot fresh){
        Node target=old.node(in.path),current=fresh.node(in.path);
        need("0/2".equals(in.path)&&target.click()&&current.click()&&"搜索".equals(in.label)
                &&in.label.equals(target.label)&&in.refSha256.equals(target.v.get("ref_signature_sha256"))
                &&target.v.equals(current.v),"original filled-query button/ref/label changed");
        Map<String,Object> out=new TreeMap<String,Object>(NativeXiaomiSearchInputObservation.compareFilledQuery(old,fresh,in.productQuery));
        out.put("schema","hepta.native-action-snapshot-comparison.candidate.v1");out.put("purpose",in.purpose);
        out.put("target_path",in.path);out.put("model_run_id",in.run);out.put("original_node_id",in.node);
        out.put("original_action_sha256",in.actionSha);out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("fresh_snapshot_sha256",fresh.sha);out.put("query_history_binding_sha256",in.historySha);
        out.put("query_history_proved_by_comparator",false);out.put("grants_dispatch",false);
        out.put("provider_frame_constructed",false);out.put("session_observed_called",false);
        out.put("live_node_chain_window_and_one_effect_recheck_required",true);out.put("business_verified",false);return freeze(out);
    }
    /** Recompute an actual retained reference from the complete raw node tree.
     * Hidden/clipped nodes have no retained reference; their coordinates are
     * checked separately and never normalized into an actionable rectangle. */
    static void requireSearchInputReference(Snapshot snapshot,Node node){
        if(!node.visible()){need(node.label==null&&node.v.get("ref_signature_sha256")==null,"hidden input-region node has no retained reference");return;}
        ObservedChildText.Result child=searchHintChildren(snapshot.nodes,node);
        String label=ObservedTargetLabels.project(!node.text.isEmpty()?node.text:!node.desc.isEmpty()?node.desc:child.text);
        need(label.equals(node.label),"input-region projected label differs");
        String full=child.bind(searchHintBase(node))+"\nscroll_actions="+s(node.v,"scroll_actions")
                +"\nime_enter="+s(node.v,"ime_enter")+"|focused="+b(node.v,"focused")+"|full_input="+node.v.get("input_sha256");
        need(hash(full).equals(node.v.get("ref_signature_sha256")),"input-region complete reference differs");
    }
    /** Small failure-only clock values from the exact comparison already attempted.
     * It performs no clock read, graph read, capture, dispatch or retry, and is
     * independent of the separate complete-census diagnostic byte budget. */
    static Map<String,Object> comparisonClockEvidence(Intent in,Snapshot old,Snapshot fresh,long comparedAt,
            boolean finalCheck,String operation,String originalFrameRecord,String captureKind){
        need(in!=null&&old!=null&&fresh!=null&&id(operation)&&sha(originalFrameRecord),
                "same-operation comparison clock binding required");
        need(ObservationCaptureEvidence.PIXELS.equals(captureKind)
                ||ObservationCaptureEvidence.NATIVE_AX.equals(captureKind)
                ||ObservationCaptureEvidence.NATIVE_AX_FORM_HISTORY.equals(captureKind)
                ||ObservationCaptureEvidence.NATIVE_AX_INPUT_HISTORY.equals(captureKind)
                ||ObservationCaptureEvidence.NATIVE_AX_HOME_HISTORY.equals(captureKind),
                "actual original capture kind required for clock label");
        long first=time(old.env,"captured_elapsed_ms"),last=time(fresh.env,"captured_elapsed_ms");
        Map<String,Object> predicates=new TreeMap<String,Object>();
        predicates.put("original_not_after_attempt",first<=in.started);
        predicates.put("attempt_not_after_fresh",in.started<=last);
        predicates.put("fresh_not_after_comparison",last<=comparedAt);
        predicates.put("comparison_before_original_deadline",comparedAt<in.deadline);
        predicates.put("original_age_not_over_90000_ms",comparedAt-first<=90000);
        Map<String,Object> out=new TreeMap<String,Object>();
        out.put("schema","hepta.native-action-comparison-clock.v1");out.put("status","COMPLETE");
        out.put("comparison_stage",finalCheck?"final_complete_graph":"initial_complete_graph");
        out.put("operation_id",operation);out.put("model_run_id",in.run);
        out.put("task_id",in.identity.get("task_id"));out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("original_action_sha256",in.actionSha);out.put("original_phone_observation_record_sha256",originalFrameRecord);
        out.put("original_capture_kind",captureKind);out.put("capture_kind_grants_authority",false);
        out.put("original_snapshot_sha256",old.sha);out.put("fresh_snapshot_sha256",fresh.sha);
        out.put("original_graph_captured_elapsed_ms",first);out.put("fresh_graph_captured_elapsed_ms",last);
        out.put("intent_started_elapsed_ms",in.started);out.put("intent_started_source","ActionGuard.issued");
        out.put("original_action_deadline_elapsed_ms",in.deadline);
        out.put("comparison_elapsed_ms",comparedAt);out.put("original_age_limit_ms",90000);
        out.put("comparison_minus_original_graph_ms",comparedAt-first);out.put("predicates",predicates);
        out.put("combined_clock_predicate",first<=in.started&&in.started<=last&&last<=comparedAt
                &&comparedAt<in.deadline&&comparedAt-first<=90000);
        out.put("original_refusal_preserved",true);out.put("additional_clock_samples",0);
        out.put("additional_graph_reads",0);out.put("additional_screenshots",0);
        out.put("grants_dispatch",false);out.put("automatic_redispatch",false);
        need(canonical(out).getBytes(StandardCharsets.UTF_8).length<=MAX_CLOCK_DIAGNOSTIC_BYTES,
                "small comparison clock diagnostic byte budget");
        return freeze(out);
    }
    /** Small, independent failure telemetry from the exact rejected comparison.
     * It neither rereads clocks nor replaces either original census. The full
     * two-census diagnostic has a separate budget and may be unavailable. */
    static Map<String,Object> clockRejectionEvidence(Intent in,Snapshot old,Snapshot fresh,long comparedAt,
            String operation,String reason){
        need(in!=null&&old!=null&&fresh!=null&&id(operation)&&comparedAt>=0
                &&reason!=null&&!reason.isEmpty()&&reason.length()<=4096,"same-operation bounded clock diagnostic");
        need(old.env.keySet().equals(fresh.env.keySet())
                &&old.env.containsKey("profile_target_sha256")==in.identity.containsKey("profile_target_sha256"),
                "clock diagnostic profile mode changed");
        for(String k:in.identity.keySet())need(in.identity.get(k).equals(old.env.get(k))
                &&in.identity.get(k).equals(fresh.env.get(k)),"clock diagnostic cannot cross original identity");
        need(in.pkg.equals(s(old.env,"package"))&&in.pkg.equals(s(fresh.env,"package")),
                "clock diagnostic same App required");
        long first=time(old.env,"captured_elapsed_ms"),last=time(fresh.env,"captured_elapsed_ms");
        Map<String,Object> checks=new TreeMap<String,Object>();
        checks.put("original_capture_at_or_before_issue",first<=in.started);
        checks.put("issue_at_or_before_fresh_capture",in.started<=last);
        checks.put("fresh_capture_at_or_before_comparison",last<=comparedAt);
        checks.put("comparison_before_original_deadline",comparedAt<in.deadline);
        checks.put("original_capture_age_at_most_90000_ms",comparedAt-first<=90000);
        boolean all=first<=in.started&&in.started<=last&&last<=comparedAt
                &&comparedAt<in.deadline&&comparedAt-first<=90000;
        Map<String,Object> out=new TreeMap<String,Object>();
        out.put("schema","hepta.native-action-clock-rejection.v1");out.put("operation_id",operation);
        out.put("task_id",in.identity.get("task_id"));out.put("model_run_id",in.run);out.put("purpose",in.purpose);
        out.put("original_observation_id",in.identity.get("origin_observation_id"));
        out.put("original_action_sha256",in.actionSha);out.put("before_snapshot_sha256",old.sha);
        out.put("fresh_snapshot_sha256",fresh.sha);out.put("comparison_refusal_sha256",hash(reason));
        out.put("original_clock_veto","original age/deadline/clock".equals(reason));
        out.put("original_census_captured_elapsed_ms",first);out.put("original_action_issued_elapsed_ms",in.started);
        out.put("fresh_census_captured_elapsed_ms",last);out.put("compared_elapsed_ms",comparedAt);
        out.put("original_action_deadline_elapsed_ms",in.deadline);
        out.put("original_census_age_at_comparison_ms",comparedAt-first);
        out.put("remaining_original_action_budget_ms",in.deadline-comparedAt);
        out.put("clock_conditions",checks);out.put("all_clock_conditions_hold",all);
        out.put("clock_resampled",false);out.put("original_capture_clock_replaced",false);
        out.put("changes_deadline",false);out.put("original_refusal_preserved",true);
        out.put("grants_dispatch",false);out.put("business_verified",false);
        need(canonical(out).getBytes(StandardCharsets.UTF_8).length<=MAX_CLOCK_DIAGNOSTIC_BYTES,
                "clock diagnostic byte budget");return freeze(out);
    }
    /** Complete private diagnostic of a rejected comparison. No screenshot is
     * acquired here and no predicate, action permission or original refusal changes. */
    static Map<String,Object> rejectionEvidence(Intent in,Snapshot old,Snapshot fresh,long comparedAt,
            String operation,String originalScreen,String originalFrameRecord,String reason){
        return rejectionEvidence(in,old,fresh,comparedAt,operation,originalScreen,originalFrameRecord,reason,null);
    }
    static Map<String,Object> rejectionEvidence(Intent in,Snapshot old,Snapshot fresh,long comparedAt,
            String operation,String originalScreen,String originalFrameRecord,String reason,ObservationCaptureEvidence capture){
        need(in!=null&&old!=null&&fresh!=null&&id(operation)&&sha(originalFrameRecord),
                "same-operation original frame diagnostic binding required");
        if(capture==null)need(sha(originalScreen),"same-operation original pixel diagnostic binding required");
        else{
            need(capture.nativeText()&&sha(capture.receiptSha256)&&originalScreen==null,
                    "same-operation typed AX diagnostic binding required");
            Map<String,Object> bound=new TreeMap<String,Object>();
            bound.put("task_id",old.env.get("task_id"));bound.put("owner_sha256",old.env.get("owner_sha256"));
            bound.put("execution_target_sha256",old.env.get("target_sha256"));
            bound.put("task_authorization_sha256",old.env.get("authorization_sha256"));
            bound.put("actual_selection_sha256",old.env.get("selection_sha256"));
            bound.put("native_goal_sha256",old.env.get("goal_sha256"));bound.put("observation_id",old.env.get("origin_observation_id"));
            for(String k:Arrays.asList("package","background_generation","display_id","window_id","rotation","width","height"))
                bound.put(k,old.env.get(k));
            List<Integer> bounds=rect(old.env.get("root_bounds"));
            bound.put("left",bounds.get(0));bound.put("top",bounds.get(1));bound.put("right",bounds.get(2));bound.put("bottom",bounds.get(3));
            // The original census read clock and PhoneObservation capture clock are distinct.
            bound.put("original_census_captured_elapsed_ms",old.env.get("captured_elapsed_ms"));
            Map<String,Object> profile=null;
            if(old.env.containsKey("profile_target_sha256")){
                profile=new TreeMap<String,Object>();for(String k:PROFILE_IDENTITY)profile.put(k,old.env.get(k));
            }
            bound.put("profile_action_identity",profile);capture.requireBinding(bound);
        }
        need(old.env.keySet().equals(fresh.env.keySet())
                &&old.env.containsKey("profile_target_sha256")==in.identity.containsKey("profile_target_sha256"),"diagnostic profile mode changed");
        for(String k:in.identity.keySet())need(in.identity.get(k).equals(old.env.get(k))&&in.identity.get(k).equals(fresh.env.get(k)),
                "diagnostic cannot cross task/owner/observation/lease/profile");
        need(in.pkg.equals(s(old.env,"package"))&&in.pkg.equals(s(fresh.env,"package"))
                &&old.env.get("display_id").equals(fresh.env.get("display_id"))
                &&old.env.get("window_id").equals(fresh.env.get("window_id")),"diagnostic same App window required");
        need(reason!=null&&!reason.isEmpty()&&reason.length()<=512&&comparedAt>=time(fresh.env,"captured_elapsed_ms"),
                "bounded actual comparison refusal");
        Map<String,Object> out=new TreeMap<String,Object>();out.put("schema","hepta.native-action-rejection-census.v1");
        out.put("operation_id",operation);out.put("model_run_id",in.run);out.put("original_action_sha256",in.actionSha);
        out.put("original_observation_id",in.identity.get("origin_observation_id"));out.put("purpose",in.purpose);
        out.put("target_path",in.path);out.put("original_node_id",in.node);out.put("comparison_refusal",reason);
        out.put("compared_elapsed_ms",comparedAt);out.put("original_screen_sha256",originalScreen);
        out.put("original_capture_kind",capture==null?ObservationCaptureEvidence.PIXELS:capture.kind);
        out.put("original_screenshot_observed",capture==null);
        if(capture!=null)out.put("original_capture",capture.evidence());
        out.put("original_phone_observation_record_sha256",originalFrameRecord);
        out.put("before",diagnosticSnapshot(old));out.put("fresh",diagnosticSnapshot(fresh));
        out.put("fresh_screenshot_observed",false);out.put("complete_two_censuses",true);out.put("nodes_truncated",false);
        out.put("original_refusal_preserved",true);out.put("grants_dispatch",false);out.put("business_verified",false);
        need(canonical(out).getBytes(StandardCharsets.UTF_8).length<=MAX_REJECTION_DIAGNOSTIC_BYTES,
                "complete rejection diagnostic byte budget");return freeze(out);
    }
    private static Map<String,Object> diagnosticSnapshot(Snapshot snapshot){
        Map<String,Object> out=new TreeMap<String,Object>();out.put("snapshot_sha256",snapshot.sha);
        out.put("envelope",snapshot.env);List<Map<String,Object>> nodes=new ArrayList<Map<String,Object>>();
        for(Node n:snapshot.nodes.values())nodes.add(n.v);out.put("nodes",nodes);return out;
    }
    private static final class Scope {
        final Set<String> roots=new TreeSet<String>(),ancestors=new TreeSet<String>();final Map<String,Object> facts=new TreeMap<String,Object>();
        void protect(Snapshot s,String path){Node n=s.node(path);need(n.usable(),"visible actual semantic container");roots.add(path);String p=path;
            while(true){Node a=s.node(p);need(a.usable()&&contains(a.bounds,n.bounds),"enabled actual containing ancestry");ancestors.add(p);if("0".equals(p))break;p=parent(p);}}
    }
    private static Scope scope(Intent in,Snapshot s){
        Scope out=new Scope();
        if(OPEN.equals(in.purpose)){
            noOverlay(s);need(findId(s,CP+"bt_submit_inquire").isEmpty()&&findId(s,CP+"calendar_month_title_left_tv").isEmpty()&&!role(s,"单程列表页"),"home-only page");
            Node tile=oneId(s,CP+"home_grid_flight_widget"),pager=s.node(parent(tile.path));need(tile.path.equals(in.path),"different home flight target");
            need("androidx.viewpager.widget.ViewPager".equals(pager.cls)&&"android.widget.FrameLayout".equals(pager.parent)&&pager.usable()&&b(pager.v,"scrollable")&&!b(pager.v,"editable"),"actual parent ViewPager");
            Node previous=null;for(int x=0;x<TILE_IDS.length;x++){Node n=oneId(s,CP+TILE_IDS[x]);
                need(n.path.equals(pager.path+"/"+x)&&n.within(pager)&&"android.view.ViewGroup".equals(n.cls)&&n.click()&&!b(n.v,"scrollable")&&!b(n.v,"selected")&&!b(n.v,"checkable")&&!b(n.v,"checked"),"same five tile siblings");
                if(previous!=null)need(previous.bounds.get(2)<=n.bounds.get(0)&&previous.bounds.get(1).equals(n.bounds.get(1))&&previous.bounds.get(3).equals(n.bounds.get(3)),"ordered same-row nonoverlapping tiles");
                previous=n;out.facts.put(TILE_IDS[x],n.v);}
            if(tile.label!=null&&!tile.label.isEmpty()){int count=0;for(Node n:s.nodes.values())if(n.usable()&&"机票".equals(n.text)&&n.within(tile))count++;need(count==1,"one same-tile flight label");}
            else need(tile.text.isEmpty()&&tile.desc.isEmpty()&&"".equals(tile.label),"original empty resource label, never inferred");
            out.protect(s,pager.path);
        }else if(ctripFormPurpose(in.purpose)){
            noOverlay(s);List<Node> values=new ArrayList<Node>();for(String name:FORM_IDS){Node n=oneId(s,CP+name);values.add(n);out.facts.put(name,n.v);}
            Node from=oneId(s,CP+"tv_depart_city"),to=oneId(s,CP+"tv_arrival_city"),date=oneId(s,CP+"tv_depart_date"),query=oneId(s,CP+"bt_submit_inquire");
            need("北京".equals(from.text)&&"上海".equals(to.text)&&"1成人".equals(oneId(s,CP+"tv_adult_count").text)&&"0儿童".equals(oneId(s,CP+"tv_child_count").text)&&"0婴儿".equals(oneId(s,CP+"tv_baby_count").text),"same supported route/passengers");
            need(date.click()&&query.click()&&"查 询".equals(query.text),"actual date and normal query controls");
            Matcher m=DATE.matcher(date.text);need(m.matches(),"literal full form date");LocalDate.of(2000,Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)));
            String originalScope=parent(parent(query.path));for(Node n:values)need(under(n.path,originalScope),"same actual form scope");
            Node trip=oneDesc(s,"单程"),round=oneDesc(s,"往返"),multi=oneDesc(s,"多程"),economy=oneDesc(s,"经济舱");
            need(b(trip.v,"selected")&&!b(round.v,"selected")&&!b(multi.v,"selected")&&parent(trip.path).equals(parent(round.path))&&parent(trip.path).equals(parent(multi.path))&&under(trip.path,parent(originalScope)),"actual single-trip choice");
            need(b(economy.v,"selected")&&under(economy.path,originalScope),"actual economy choice");
            for(Node n:Arrays.asList(trip,round,multi,economy)){values.add(n);out.facts.put(n.desc,n.v);}
            Node proposed=YEAR.equals(in.purpose)?date:QUERY.equals(in.purpose)?query:CITY_DEPARTURE.equals(in.purpose)?from:to;
            need(proposed.path.equals(in.path),"different purpose control");
            if(cityProbePurpose(in.purpose))need(proposed.click()&&proposed.children==0
                    &&"android.widget.TextView".equals(proposed.cls)&&"android.widget.LinearLayout".equals(proposed.parent)
                    &&proposed.desc.isEmpty()&&proposed.text.equals(proposed.label)&&neutralFlags(proposed)
                    &&!b(proposed.v,"scrollable"),"actual observed city TextView required");
            String root=commonParent(values);need(!"0".equals(root)&&!root.equals(parent(originalScope)),"bounded whole form container");
            out.protect(s,root);for(Node n:values)need(n.within(s.node(root)),"all semantic fields within actual form");
            out.facts.put("literal_departure_date",date.text);out.facts.put("year_inferred",false);
        }else return searchScope(in.purpose,in.path,s);
        return out;
    }
    /** Shared pure SEARCH structure/hint contract. Legacy compare still uses its original full protected roots. */
    private static Scope searchScope(String purpose,String targetPath,Snapshot s){
        Scope out=new Scope();
            for(Node n:s.nodes.values())if(n.visible())need(!b(n.v,"editable")&&!"加入购物车".equals(n.text)&&!"立即购买".equals(n.text),"fresh home only, no input/detail phase");
            Node home=oneIdText(s,"com.xiaomi.shop.plugin.homepage:id/main_view_nav_bar_text","首页"),icon=oneId(s,"com.xiaomi.shop.plugin.homepage:id/searchIcon");
            Node entry=oneId(s,"com.xiaomi.shop.plugin.homepage:id/switcher"),pager=oneId(s,"com.xiaomi.shop.plugin.homepage:id/home_3_vp");
            Node container=s.node(parent(entry.path));
            need("android.widget.TextView".equals(home.cls)&&b(home.v,"selected")&&"android.widget.ImageView".equals(icon.cls)&&"搜索".equals(icon.desc)&&icon.click()
                    &&icon.bounds.get(3)<home.bounds.get(1)&&entry.bounds.get(3)<home.bounds.get(1),"same actual selected home/search");
            need("android.widget.ViewSwitcher".equals(entry.cls)&&entry.click()&&(SEARCH_ICON.equals(purpose)?icon.path.equals(targetPath):entry.path.equals(targetPath))
                    &&entry.text.isEmpty()&&entry.desc.isEmpty()&&entry.label!=null&&!entry.label.isEmpty()
                    &&"androidx.viewpager.widget.ViewPager".equals(pager.cls)&&"com.xiaomi.shop.plugin.homepage:id/home_3_vp".equals(pager.view)
                    &&parent(icon.path).equals(container.path)&&index(icon.path)==index(entry.path)+1
                    &&entry.within(pager)&&icon.within(pager)&&entry.bounds.get(2)<=icon.bounds.get(0)
                    &&icon.bounds.get(0)-entry.bounds.get(2)<=Math.max(entry.bounds.get(3)-entry.bounds.get(1),icon.bounds.get(3)-icon.bounds.get(1))
                    &&Math.min(entry.bounds.get(3),icon.bounds.get(3))>Math.max(entry.bounds.get(1),icon.bounds.get(1)),SEARCH_ICON.equals(purpose)?"actual native stable search icon":"actual native query entry, not adjacent search icon");
            need(container.path.equals(pager.path)||"android.widget.RelativeLayout".equals(container.cls)
                    &&"com.xiaomi.shop.plugin.homepage:id/searchContainer".equals(container.view)
                    &&container.usable()&&container.within(pager)&&entry.within(container)&&icon.within(container)
                    &&!b(container.v,"clickable")&&container.text.isEmpty()&&container.desc.isEmpty()&&neutralFlags(container)
                    &&!b(container.v,"scrollable"),"observed compressed or retained query-entry parent");
            for(String resource:Arrays.asList(entry.view,icon.view,pager.view)){
                int count=0;for(Node n:s.nodes.values())if(resource.equals(n.view))count++;
                need(count==1,"unique complete native query-entry resource");
            }
            need(entry.children==1,"complete query-entry child slot");Node hint=s.node(entry.path+"/0");
            need(hint.children==1,"complete query-entry hint slot");Node term=s.node(hint.path+"/0");
            need(term.children==0&&"android.widget.LinearLayout".equals(hint.cls)&&hint.view.isEmpty()
                    &&"android.widget.TextView".equals(term.cls)&&"com.xiaomi.shop:id/text".equals(term.view)
                    &&hint.text.isEmpty()&&term.desc.isEmpty()&&!term.text.trim().isEmpty()
                    &&hint.desc.equals("搜索"+term.text)&&hint.within(entry)&&term.within(hint)
                    &&!b(hint.v,"clickable")&&!b(hint.v,"action_click")&&!b(term.v,"clickable")&&!b(term.v,"action_click"),"complete noninteractive query-entry hint");
            for(Node n:Arrays.asList(entry,icon,hint,term))need(n.usable()&&neutralFlags(n)&&!b(n.v,"scrollable"),"neutral actual query-entry controls");
            need(!(hasText(s,"综合")&&hasText(s,"销量")&&hasText(s,"价格")),"not a results page");
            out.facts.put("home",home.v);
            if(icon.path.equals(targetPath)||SEARCH.equals(purpose)){
                need(icon.text.isEmpty()&&"搜索".equals(icon.label)&&icon.children==0,"exact stable leaf search icon");
                requireSearchHintReferences(s,entry,hint,term);
                out.facts.put("query_entry",stableHintFacts(entry,null));
                out.facts.put("entry_hint",stableHintFacts(hint,"description"));
                out.facts.put("entry_hint_term",stableSearchIconTermFacts(term));
                out.facts.put("navigation_target",SEARCH.equals(purpose)?"same_resource_query_entry":"stable_search_icon_candidate");
            }else{
                out.facts.put("query_entry",entry.v);out.facts.put("entry_hint",hint.v);out.facts.put("entry_hint_term",term.v);
            }
            out.facts.put("adjacent_search_icon",icon.v);out.protect(s,pager.path);out.protect(s,parent(home.path));
        return out;
    }
    private static Map<String,Object> roleFacts(Intent in,Snapshot s){return roleFacts(in.purpose,in.pkg,in.path,s);}
    private static Map<String,Object> roleFacts(String purpose,String pkg,String targetPath,Snapshot s){Map<String,Object> out=new TreeMap<String,Object>();
        Set<String> xiaomi=keys("首页,搜索,加入购物车,立即购买,综合,销量,价格,Xiaomi路由器AX3000T,xiaomi路由器ax3000t");
        for(Node n:s.nodes.values()){
            boolean relevant;
            if(CTRIP.equals(pkg)){String shortId=n.view.startsWith(CP)?n.view.substring(CP.length()):"";
                relevant=FORM_IDS.contains(shortId)||Arrays.asList(TILE_IDS).contains(shortId)||"calendar_month_title_left_tv".equals(shortId)||"calendar_list".equals(shortId)||ROLES.contains(n.view)||ROLES.contains(n.desc)||"机票".equals(n.text);
            }else relevant=n.view.equals("com.xiaomi.shop.plugin.homepage:id/main_view_nav_bar_text")||n.view.equals("com.xiaomi.shop.plugin.homepage:id/searchIcon")||n.view.equals("com.xiaomi.shop.plugin.homepage:id/switcher")||xiaomi.contains(n.text)||n.text.startsWith("Xiaomi路由器")||"android.widget.EditText".equals(n.cls)||b(n.v,"editable");
            if(relevant)out.put(n.path,((SEARCH_ICON.equals(purpose)||SEARCH.equals(purpose))&&XIAOMI.equals(pkg))&&"com.xiaomi.shop.plugin.homepage:id/switcher".equals(n.view)
                    ?stableHintFacts(n,null):n.v);
        }return out;
    }
    /** Planning-role facts derived directly from a complete actual census. No old Intent/Frame is fabricated. */
    static Map<String,Object> searchPlanningRoleFacts(Snapshot snapshot){
        need(snapshot!=null&&XIAOMI.equals(s(snapshot.env,"package")),"native search planning package");
        Node entry=oneId(snapshot,"com.xiaomi.shop.plugin.homepage:id/switcher");
        Scope role=searchScope(SEARCH,entry.path,snapshot);
        Node icon=oneId(snapshot,"com.xiaomi.shop.plugin.homepage:id/searchIcon");
        Node home=oneIdText(snapshot,"com.xiaomi.shop.plugin.homepage:id/main_view_nav_bar_text","首页");
        Map<String,Object> out=new TreeMap<String,Object>();
        out.put("target_path",entry.path);out.put("hint_path",entry.path+"/0");out.put("term_path",entry.path+"/0/0");
        out.put("icon_path",icon.path);out.put("home_path",home.path);out.put("navbar_path",parent(home.path));
        out.put("facts",role.facts);out.put("global_role_facts",roleFacts(SEARCH,XIAOMI,entry.path,snapshot));
        return freeze(out);
    }
    /** Only these exact SEARCH and SEARCH_ICON controls use the two known
     * noninteractive hint descendants as context. The icon, ancestors, all other
     * roles and census fields stay exact. Only the term right edge may resize
     * inside the same fixed hint, with or without a literal change. Its other
     * three edges and capabilities stay exact; full references are recomputed
     * from each census's actual bounds. No observed node or reference is rewritten. */
    private static boolean searchIconTarget(Intent in,Snapshot snapshot){
        return SEARCH_ICON.equals(in.purpose)&&XIAOMI.equals(in.pkg)
                &&"com.xiaomi.shop.plugin.homepage:id/searchIcon".equals(snapshot.node(in.path).view);
    }
    private static boolean searchEntryTarget(Intent in,Snapshot snapshot){
        return SEARCH.equals(in.purpose)&&XIAOMI.equals(in.pkg)
                &&"com.xiaomi.shop.plugin.homepage:id/switcher".equals(snapshot.node(in.path).view);
    }
    /** A precheck may defer only this entry's derived child-text signature to
     * the mandatory complete comparisons. This is not a compatible census or
     * an effect permit. The caller must retain the original Android node and
     * later verify the full latest signature, parent chain and one-use guard. */
    static boolean searchEntryOwnFactsForFullRecheck(Intent in,Snapshot original,Node live){
        if(in==null||original==null||live==null||!searchEntryTarget(in,original))return false;
        Node target=original.node(in.path);
        need(target.click()&&in.label.equals(target.label)
                &&in.refSha256.equals(target.v.get("ref_signature_sha256")),"original query-entry reference");
        scope(in,original); // Complete original structure and derived references, never a resource-ID shortcut.
        return live.click()&&stableHintFacts(target,null).equals(stableHintFacts(live,null));
    }
    /** The retained switcher stays the action target. Only its two proved inert
     * descendants can supply a different hint at the final Android refresh. */
    static boolean currentSwitcherHint(Snapshot saved,Node entry,Node hint,Node term,ObservedChildText.Result observed){
        Node previous=saved.node(entry.path),oldHint=saved.node(entry.path+"/0"),oldTerm=saved.node(entry.path+"/0/0");
        if(!"com.xiaomi.shop.plugin.homepage:id/switcher".equals(entry.view)||!entry.click()||entry.children!=1
                ||!hint.path.equals(entry.path+"/0")||!term.path.equals(hint.path+"/0")||hint.children!=1||term.children!=0
                ||!stableHintFacts(previous,null).equals(stableHintFacts(entry,null))
                ||!stableHintFacts(oldHint,"description").equals(stableHintFacts(hint,"description"))
                ||!stableSearchIconTermFacts(oldTerm).equals(stableSearchIconTermFacts(term))
                ||!hint.usable()||!term.usable()||!hint.within(entry)||!term.within(hint)
                ||term.text.trim().isEmpty()||!hint.desc.equals("搜索"+term.text)
                ||observed==null||!"derived".equals(observed.status)||observed.truncated||!observed.sourcesComplete)return false;
        Map<String,Node> live=new TreeMap<String,Node>();
        for(Node n:Arrays.asList(entry,hint,term))live.put(n.path,n);
        ObservedChildText.Result derived=searchHintChildren(live,entry);
        return derived.sourcesComplete&&!derived.truncated&&derived.fingerprint.equals(observed.fingerprint);
    }
    private static Map<String,Object> stableHintFacts(Node node,String literal){
        Map<String,Object> value=new TreeMap<String,Object>(node.v);
        if(literal!=null)value.remove(literal);
        value.remove("label");value.remove("ref_signature_sha256");return value;
    }
    private static Map<String,Object> stableSearchIconTermFacts(Node term){
        // scope() already requires the same fixed hint container, a positive
        // visible term wholly inside it, exact child shape and no capabilities.
        // This semantic projection does not normalize the actual Node bounds.
        Map<String,Object> value=stableHintFacts(term,"text");value.remove("bounds");
        value.put("fixed_left_top_bottom",Arrays.asList(term.bounds.get(0),term.bounds.get(1),term.bounds.get(3)));
        return value;
    }
    private static Map<String,String> xiaomiSearchIconHintVariation(Intent in,Snapshot old,Snapshot fresh){
        Map<String,String> result=new TreeMap<String,String>();
        if(!searchIconTarget(in,old)&&!searchEntryTarget(in,old))return result;
        need(searchIconTarget(in,old)?searchIconTarget(in,fresh):searchEntryTarget(in,fresh),"same exact search purpose");
        Node a=oneId(old,"com.xiaomi.shop.plugin.homepage:id/switcher");
        Node z=oneId(fresh,"com.xiaomi.shop.plugin.homepage:id/switcher");
        need(a.path.equals(z.path),"same switcher path");
        // scope() on both complete trees already checks these exact three nodes,
        // their child counts, text relationship and recomputed full references.
        result.put(a.path,"noninteractive_hint_literals_and_contained_term_right_edge_with_recomputed_actual_references");
        return result;
    }
    private static void requireSearchHintReferences(Snapshot snapshot,Node entry,Node hint,Node term){
        for(Node node:Arrays.asList(entry,hint,term)){
            ObservedChildText.Result child=searchHintChildren(snapshot.nodes,node);
            String label=ObservedTargetLabels.project(!node.text.isEmpty()?node.text:!node.desc.isEmpty()?node.desc:child.text);
            need(label.equals(node.label),"hint original projected label");
            String full=child.bind(searchHintBase(node))+"\nscroll_actions="+s(node.v,"scroll_actions")
                    +"\nime_enter="+s(node.v,"ime_enter")+"|focused="+b(node.v,"focused")+"|full_input="+node.v.get("input_sha256");
            need(hash(full).equals(node.v.get("ref_signature_sha256")),"hint complete reference derived from actual literals");
        }
    }
    /** The same bounded pure collector as Service; no Android refresh, replacement
     * node, observation, authority or effect is created by this reconstruction. */
    private static ObservedChildText.Result searchHintChildren(final Map<String,Node> nodes,final Node root){
        return ObservedChildText.collect(root,new ObservedChildText.Reader<Node>(){
            public ObservedChildText.Metadata metadata(Node node){
                boolean click=b(node.v,"clickable"),action=b(node.v,"action_click"),input=b(node.v,"editable");
                return new ObservedChildText.Metadata(node.visible(),root.pkg.equals(node.pkg)
                        &&i(root.v,"window_id")==i(node.v,"window_id")&&intersects(root.bounds,node.bounds),
                        click,action,input,b(node.v,"password"),click||action||input||b(node.v,"scrollable")||b(node.v,"checkable"));
            }
            public String text(Node node){return node.text;}
            public String description(Node node){return node.desc;}
            public String identity(Node node){return searchHintBase(node);}
            public String viewId(Node node){return node.view;}
            public int childCount(Node node){return node.children;}
            public Node child(Node node,int index){return nodes.get(node.path+"/"+index);}
            public void release(Node node){/* Immutable census value, not an Android reference. */}
        });
    }
    private static String searchHintBase(Node node){
        String rect="Rect("+node.bounds.get(0)+", "+node.bounds.get(1)+" - "+node.bounds.get(2)+", "+node.bounds.get(3)+")";
        return hash(node.pkg+"\u0001"+i(node.v,"window_id")+"\u0001"+node.cls+"\u0001"+node.view+"\u0001"+rect+"\u0001"
                +node.text+"\u0001"+node.desc+"\u0001"+b(node.v,"enabled")+"|"+b(node.v,"clickable")+"|"+b(node.v,"editable")+"|"+b(node.v,"scrollable"));
    }
    /** Only the installed-version-bound Xiaomi SEARCH or SEARCH_ICON opener
     * can classify this observed banner decoration. Both purposes retain the
     * separately checked hint literal/right-edge variation above. The actual
     * icon, fixed hint enclosure, target own facts and remaining scope stay exact;
     * SEARCH also retains its original reference and requires the latest full
     * signature before an effect. This comparison supplies no dispatch authority.
     * A banner overlapping the icon is not treated as disjoint: its complete
     * visible coverage and blank-leaf facts must stay equal across page slots.
     * Horizontal animation may partition that same fixed coverage, but never
     * adds a gap, overlap or changes a leaf capability. Historical HOME
     * observation has a separate bounded edge rule; it cannot authorize this
     * fresh action comparison. Neither path authorizes a banner click. */
    private static Map<String,String> xiaomiSearchHomeVariations(Intent in,Snapshot old,Snapshot fresh){
        Map<String,String> out=new TreeMap<String,String>();
        if(!(SEARCH.equals(in.purpose)||SEARCH_ICON.equals(in.purpose))||!XIAOMI.equals(in.pkg))return out;
        String hp="com.xiaomi.shop.plugin.homepage:id/";
        Node target=old.node(in.path),pager=oneId(old,hp+"home_3_vp"),newPager=fresh.node(pager.path);
        if(!"androidx.viewpager.widget.ViewPager".equals(pager.cls)||!hp.concat("home_3_vp").equals(pager.view)
                ||!under(target.path,pager.path)||!pager.v.equals(newPager.v))return out;
        List<Node> banners=findId(old,"com.xiaomi.shop:id/bannerViewPager"),newBanners=findId(fresh,"com.xiaomi.shop:id/bannerViewPager");
        if(banners.size()==1&&newBanners.size()==1){
            Node a=banners.get(0),z=newBanners.get(0);
            if(a.path.equals(z.path)&&a.v.equals(z.v)&&"androidx.viewpager.widget.ViewPager".equals(a.cls)
                    &&b(a.v,"scrollable")&&under(a.path,pager.path)
                    &&under(parent(a.path),pager.path)&&under(parent(parent(a.path)),pager.path)){
                Node holder=old.node(parent(a.path)),content=old.node(parent(holder.path));
                if("android.widget.FrameLayout".equals(holder.cls)&&i(holder.v,"children")==1&&contains(holder.bounds,a.bounds)
                        &&"androidx.recyclerview.widget.RecyclerView".equals(content.cls)&&"com.xiaomi.shop:id/recyclerView".equals(content.view)
                        &&parent(content.path).equals(pager.path)){
                    if(bannerVisibleCoverageEqual(old,fresh,a))
                        out.put(a.path,"same_complete_horizontal_blank_leaf_coverage");
                }
            }
        }
        return out;
    }
    /** SEARCH-only decoration in a fixed row below the query entry. Unlike the
     * blank banner above, this complete RecyclerView family contains clickable
     * image cards. Their capabilities/text/shape cannot change and none becomes
     * an action target. Only the row's horizontal animation is classified; the
     * original query-entry reference and final live chain remain mandatory. */
    private static Map<String,String> xiaomiSearchImageCarouselVariation(Intent in,Snapshot old,Snapshot fresh){
        Map<String,String> out=new TreeMap<String,String>();
        if(!searchEntryTarget(in,old)||!searchEntryTarget(in,fresh))return out;
        return xiaomiSearchImageCarouselVariation(old,fresh,in.path);
    }
    private static Map<String,String> xiaomiSearchImageCarouselVariation(Snapshot old,Snapshot fresh,String targetPath){
        Map<String,String> out=new TreeMap<String,String>();
        List<Node> rows=findId(old,"com.xiaomi.shop:id/recycle_view"),newRows=findId(fresh,"com.xiaomi.shop:id/recycle_view");
        if(rows.size()!=1||newRows.size()!=1)return out;
        Node a=rows.get(0),z=newRows.get(0),pager=oneId(old,"com.xiaomi.shop.plugin.homepage:id/home_3_vp");
        if(!a.path.equals(z.path)||!a.v.equals(z.v)||!pager.v.equals(fresh.node(pager.path).v)
                ||!"androidx.recyclerview.widget.RecyclerView".equals(a.cls)||a.children!=4
                ||!imageRowContainer(a,false,true,"hepta.observed-scroll-actions.v1|observed|forward|backward"))return out;
        Node holder=old.nodes.get(parent(a.path)),content=holder==null?null:old.nodes.get(parent(holder.path));
        if(holder==null||content==null||!"android.widget.FrameLayout".equals(holder.cls)||!holder.view.isEmpty()
                ||holder.children!=1||!holder.v.equals(fresh.node(holder.path).v)||!a.within(holder)
                ||!imageRowContainer(holder,true,false,"hepta.observed-scroll-actions.v1|observed")
                ||!"androidx.recyclerview.widget.RecyclerView".equals(content.cls)
                ||!"com.xiaomi.shop:id/recyclerView".equals(content.view)||!parent(content.path).equals(pager.path)
                ||!content.v.equals(fresh.node(content.path).v)||!holder.within(content)||!content.within(pager)
                ||!imageRowContainer(content,false,true,"hepta.observed-scroll-actions.v1|observed|forward"))return out;
        Node entry=old.node(targetPath),icon=oneId(old,"com.xiaomi.shop.plugin.homepage:id/searchIcon");
        if(holder.bounds.get(1)<Math.max(entry.bounds.get(3),icon.bounds.get(3)))return out;
        int navigation=0;
        for(Node n:old.nodes.values())if("com.xiaomi.shop.plugin.homepage:id/main_view_nav_bar_text".equals(n.view)){
            if(!n.usable()||holder.bounds.get(3)>n.bounds.get(1)||!n.v.equals(fresh.node(n.path).v))return out;
            navigation++;
        }
        if(navigation==0)return out;
        int oldCardEdge=a.bounds.get(0),newCardEdge=oldCardEdge,oldImageEdge=oldCardEdge,newImageEdge=oldCardEdge;
        for(int slot=0;slot<a.children;slot++){
            Node card=old.node(a.path+"/"+slot),newCard=fresh.node(card.path);
            if(!imageCarouselCard(card)||!imageCarouselCard(newCard))return out;
            Node image=old.node(card.path+"/0"),newImage=fresh.node(image.path);
            if(!imageCarouselLeaf(image)||!imageCarouselLeaf(newImage)
                    ||!sameExcept(card,newCard,"bounds","visible","label","ref_signature_sha256")
                    ||!sameExcept(image,newImage,"bounds","visible","label","ref_signature_sha256")
                    ||!imageRowGeometry(card,a,false)||!imageRowGeometry(newCard,a,false)
                    ||!imageRowGeometry(image,a,true)||!imageRowGeometry(newImage,a,true))return out;
            // A card's child label/reference was collected before the full BFS
            // reached that image. Do not manufacture atomic child coordinates.
            // Its opaque non-target reference may vary only with observed
            // horizontal geometry/visibility in that same slot; it is never
            // substituted for a dispatch reference or used to click the card.
            if(!Objects.equals(card.v.get("ref_signature_sha256"),newCard.v.get("ref_signature_sha256"))
                    &&card.bounds.equals(newCard.bounds)&&b(card.v,"visible")==b(newCard.v,"visible")
                    &&image.bounds.equals(newImage.bounds)&&b(image.v,"visible")==b(newImage.v,"visible"))return out;
            if(card.visible()){if(card.bounds.get(0)<oldCardEdge)return out;oldCardEdge=card.bounds.get(2);}
            if(newCard.visible()){if(newCard.bounds.get(0)<newCardEdge)return out;newCardEdge=newCard.bounds.get(2);}
            if(image.visible()){if(image.bounds.get(0)<oldImageEdge)return out;oldImageEdge=image.bounds.get(2);}
            if(newImage.visible()){if(newImage.bounds.get(0)<newImageEdge)return out;newImageEdge=newImage.bounds.get(2);}
        }
        if(oldCardEdge==a.bounds.get(0)||newCardEdge==a.bounds.get(0)
                ||oldImageEdge==a.bounds.get(0)||newImageEdge==a.bounds.get(0))return out;
        out.put(a.path,"same_disjoint_image_carousel_row_horizontal_geometry_only");return out;
    }
    /** Historical HOME planning uses the same complete non-target image-row
     * predicate as the existing SEARCH comparison. Every card/leaf, enclosure,
     * capability, reference and horizontal bound is still checked there.
     * This supplies no Intent, target reference, retry or dispatch permission. */
    static Map<String,String> historicalHomeSearchImageCarousel(Snapshot before,Snapshot after,String entryPath){
        return Collections.unmodifiableMap(xiaomiSearchImageCarouselVariation(before,after,entryPath));
    }
    /** Read-restart eligibility only. The known complete image family is checked
     * against itself. A failed read may name its ImageView leaf or that leaf's
     * exact single-child card; no missing node is fabricated or becomes an input target. */
    static boolean historicalHomeImageLeafRead(Snapshot original,String failedPath){
        if(original==null||failedPath==null)return false;
        try{
            if(!original.env.keySet().equals(PROFILE_ENVELOPE)||!XIAOMI.equals(s(original.env,"package")))return false;
            Map<String,Object> roles=searchPlanningRoleFacts(original);
            Map<String,String> rows=xiaomiSearchImageCarouselVariation(original,original,s(roles,"target_path"));
            if(rows.size()!=1)return false;
            String row=rows.keySet().iterator().next();
            for(int slot=0;slot<4;slot++){
                String cardPath=row+"/"+slot;
                if(failedPath.equals(cardPath+"/0")){
                    Node leaf=original.node(failedPath);
                    return leaf.visible()&&imageCarouselLeaf(leaf)&&imageRowGeometry(leaf,original.node(row),true);
                }
                if(failedPath.equals(cardPath)){
                    Node card=original.node(cardPath),leaf=original.node(cardPath+"/0");
                    return card.visible()&&imageCarouselCard(card)&&imageRowGeometry(card,original.node(row),false)
                            &&leaf.visible()&&imageCarouselLeaf(leaf)&&imageRowGeometry(leaf,original.node(row),true);
                }
            }
            return false;
        }catch(IllegalArgumentException unavailable){return false;}
    }
    private static boolean imageRowContainer(Node n,boolean click,boolean scroll,String actions){
        return n.usable()&&neutralFlags(n)&&n.text.isEmpty()&&n.desc.isEmpty()&&"".equals(n.label)
                &&b(n.v,"clickable")==click&&b(n.v,"action_click")==click&&b(n.v,"scrollable")==scroll
                &&actions.equals(s(n.v,"scroll_actions"))&&imageRowInputMetadata(n)
                &&n.v.get("ref_signature_sha256")!=null;
    }
    private static boolean imageCarouselCard(Node n){
        return "android.widget.FrameLayout".equals(n.cls)&&"androidx.recyclerview.widget.RecyclerView".equals(n.parent)
                &&"com.xiaomi.shop.plugin.homepage:id/banner_container".equals(n.view)&&n.children==1
                &&n.text.isEmpty()&&n.desc.isEmpty()&&b(n.v,"enabled")&&b(n.v,"clickable")&&b(n.v,"action_click")
                &&!b(n.v,"scrollable")&&neutralFlags(n)&&imageRowInputMetadata(n)
                &&"hepta.observed-scroll-actions.v1|observed".equals(s(n.v,"scroll_actions"));
    }
    private static boolean imageCarouselLeaf(Node n){
        return "android.widget.ImageView".equals(n.cls)&&"android.widget.FrameLayout".equals(n.parent)
                &&"com.xiaomi.shop:id/banner_image".equals(n.view)&&n.children==0&&n.text.isEmpty()&&"Image".equals(n.desc)
                &&b(n.v,"enabled")&&!b(n.v,"clickable")&&!b(n.v,"action_click")&&!b(n.v,"scrollable")
                &&neutralFlags(n)&&imageRowInputMetadata(n)
                &&"hepta.observed-scroll-actions.v1|observed".equals(s(n.v,"scroll_actions"));
    }
    private static boolean imageRowInputMetadata(Node n){
        return n.v.get("input_sha256")==null&&"hepta.observed-ime-enter.v1|true|false|null".equals(s(n.v,"ime_enter"));
    }
    private static boolean imageRowGeometry(Node n,Node anchor,boolean leaf){
        if(!n.bounds.get(1).equals(anchor.bounds.get(1))||!n.bounds.get(3).equals(anchor.bounds.get(3)))return false;
        if(!b(n.v,"visible"))return n.label==null&&n.v.get("ref_signature_sha256")==null
                &&(n.bounds.get(2)<=n.bounds.get(0)||n.bounds.get(2)<=anchor.bounds.get(0)||n.bounds.get(0)>=anchor.bounds.get(2));
        if(!n.visible()||!contains(anchor.bounds,n.bounds)||!"Image".equals(n.label)||n.v.get("ref_signature_sha256")==null)return false;
        if(!leaf)return true;
        String full=ObservedChildText.notApplicable().bind(searchHintBase(n))+"\nscroll_actions="+s(n.v,"scroll_actions")
                +"\nime_enter="+s(n.v,"ime_enter")+"|focused="+b(n.v,"focused")+"|full_input=null";
        return hash(full).equals(n.v.get("ref_signature_sha256"));
    }
    /** Identify one ambiguous blank home banner for a new read only. The full
     * page and its partial edge neighbour are recorded as overlapping. They
     * can never contribute to a role proof, a target, or an effect. */
    static boolean rejectedSearchBannerMotion(Snapshot a,Snapshot b,String target){
        Node banner=searchBanner(a,b,target);
        if(banner==null)return false;
        int fullA=0,fullB=0,edgeA=0,edgeB=0;boolean changed=false;
        for(Node old:a.nodes.values()){
            Node fresh=b.node(old.path);
            if(!under(old.path,banner.path)){
                if(!old.v.equals(fresh.v))return false;
                continue;
            }
            if(!parent(old.path).equals(banner.path)||!"android.widget.FrameLayout".equals(old.cls)
                    ||old.children!=0||!old.view.isEmpty()||!old.text.isEmpty()||!old.desc.isEmpty()
                    ||!b(old.v,"enabled")||!b(old.v,"clickable")||!b(old.v,"action_click")||b(old.v,"scrollable")
                    ||!neutralFlags(old)||!sameExcept(old,fresh,"bounds","visible","label","ref_signature_sha256"))return false;
            int x=blankBannerSlot(old,banner),y=blankBannerSlot(fresh,banner);
            if(x<0||y<0)return false;
            if(x==1)fullA++;if(y==1)fullB++;if(x==2)edgeA++;if(y==2)edgeB++;
            changed|=!old.v.equals(fresh.v);
        }
        return changed&&fullA==1&&fullB==1&&edgeA+edgeB==1;
    }
    // A transition may partition the same full banner rectangle among blank
    // direct children. Exact horizontal coverage above rejects any gap, overlap
    // or changed capability; it never clips bounds or supplies an input target.
    static String fullPageSearchBannerSwap(Snapshot a,Snapshot b,String target,Set<String> validatedHintPaths){
        Node banner=searchBanner(a,b,target);
        if(banner==null||!banner.v.equals(b.node(banner.path).v)
                ||!bannerVisibleCoverageEqual(a,b,banner))return null;
        for(Node node:a.nodes.values()){
            if(!under(node.path,banner.path)&&!validatedHintPaths.contains(node.path)
                    &&!node.v.equals(b.node(node.path).v))return null;
        }
        boolean visiblePageChanged=false;
        for(int slot=0;slot<banner.children;slot++){
            String child=banner.path+"/"+slot;
            Node old=a.node(child),fresh=b.node(child);
            visiblePageChanged|=(old.visible()||fresh.visible())&&!old.v.equals(fresh.v);
        }
        return visiblePageChanged?banner.path:null;
    }
    private static Node searchBanner(Snapshot a,Snapshot b,String target){
        if(!a.nodes.keySet().equals(b.nodes.keySet()))return null;
        List<Node> found=findId(a,"com.xiaomi.shop:id/bannerViewPager");
        if(found.size()!=1)return null;
        Node banner=found.get(0);
        if(!"androidx.viewpager.widget.ViewPager".equals(banner.cls)||!banner.visible()
                ||!b(banner.v,"enabled")||!b(banner.v,"scrollable")||!neutralFlags(banner)
                ||!intersects(banner.bounds,a.node(target).bounds)||banner.children<2
                ||"0".equals(banner.path))return null;
        Node holder=a.node(parent(banner.path));
        if(!"android.widget.FrameLayout".equals(holder.cls)||holder.children!=1||"0".equals(holder.path))return null;
        Node content=a.node(parent(holder.path));
        if(!"androidx.recyclerview.widget.RecyclerView".equals(content.cls)
                ||!"com.xiaomi.shop:id/recyclerView".equals(content.view)||"0".equals(content.path))return null;
        Node pager=a.node(parent(content.path));
        if(!"androidx.viewpager.widget.ViewPager".equals(pager.cls)
                ||!"com.xiaomi.shop.plugin.homepage:id/home_3_vp".equals(pager.view)||!under(target,pager.path))return null;
        if(!holder.v.equals(b.node(holder.path).v)||!content.v.equals(b.node(content.path).v)
                ||!pager.v.equals(b.node(pager.path).v))return null;
        return banner;
    }

    // 0 hidden, 1 full page, 2 partial visible edge beside a full page.
    private static int blankBannerSlot(Node n,Node banner){
        if(!b(n.v,"visible"))return hiddenBannerLeaf(n,banner)?0:-1;
        if(!n.visible()||!blankBannerLeafReference(n))return -1;
        if(n.bounds.equals(banner.bounds))return 1;
        List<Integer> r=n.bounds,outer=banner.bounds;
        long width=(long)r.get(2)-r.get(0),bannerWidth=(long)outer.get(2)-outer.get(0);
        return r.get(1).equals(outer.get(1))&&r.get(3).equals(outer.get(3))
                &&width>0&&width<bannerWidth
                &&(r.get(0).equals(outer.get(0))||r.get(2).equals(outer.get(2)))?2:-1;
    }
    private static boolean bannerVisibleCoverageEqual(Snapshot old,Snapshot fresh,Node anchor){
        List<Node> visibleOld=new ArrayList<Node>(),visibleFresh=new ArrayList<Node>();int count=0;
        for(String p:union(old.nodes.keySet(),fresh.nodes.keySet()))if(under(p,anchor.path)){
            Node a=old.nodes.get(p),z=fresh.nodes.get(p);
            if(a==null||z==null||!parent(p).equals(anchor.path)||!"android.widget.FrameLayout".equals(a.cls)
                    ||i(a.v,"children")!=0||!a.view.isEmpty()||!a.text.isEmpty()||!a.desc.isEmpty()
                    ||!b(a.v,"enabled")||!b(a.v,"clickable")||!b(a.v,"action_click")||b(a.v,"scrollable")
                    ||!neutralFlags(a)||!neutralFlags(z)||!sameExcept(a,z,"bounds","visible","label","ref_signature_sha256"))return false;
            if(b(a.v,"visible")){
                if(!a.visible()||!blankBannerLeafReference(a))return false;visibleOld.add(a);
            }else if(!hiddenBannerLeaf(a,anchor))return false;
            if(b(z.v,"visible")){
                if(!z.visible()||!blankBannerLeafReference(z))return false;visibleFresh.add(z);
            }else if(!hiddenBannerLeaf(z,anchor))return false;
            count++;
        }
        if(count!=i(anchor.v,"children")||!horizontalCoverage(anchor,visibleOld)||!horizontalCoverage(anchor,visibleFresh))return false;
        Node first=visibleOld.get(0);
        for(Node n:visibleOld)if(!sameExcept(first,n,"path","bounds","ref_signature_sha256"))return false;
        for(Node n:visibleFresh)if(!sameExcept(first,n,"path","bounds","ref_signature_sha256"))return false;
        return true;
    }
    /** Read-only historical HOME observation only. Planning offers and fresh
     * action comparisons retain fullPageSearchBannerSwap's exact partition.
     * A bounded one-pixel edge never grants a target, Intent or effect; the
     * published observation still requires a new complete live action check.
     * No raw bounds, visibility or references are clipped or rewritten. */
    static String historicalHomeSearchBannerSwap(Snapshot a,Snapshot b,String target,Set<String> validatedHintPaths){
        String strict=fullPageSearchBannerSwap(a,b,target,validatedHintPaths);
        if(strict!=null)return strict;
        Node banner=searchBanner(a,b,target);
        if(banner==null||!banner.v.equals(b.node(banner.path).v)
                ||!bannerSinglePixelEdgeCoverageEqual(a,b,banner,a.node(target)))return null;
        for(Node node:a.nodes.values()){
            if(!under(node.path,banner.path)&&!validatedHintPaths.contains(node.path)
                    &&!node.v.equals(b.node(node.path).v))return null;
        }
        boolean visiblePageChanged=false;
        for(int slot=0;slot<banner.children;slot++){
            String child=banner.path+"/"+slot;
            Node old=a.node(child),fresh=b.node(child);
            visiblePageChanged|=(old.visible()||fresh.visible())&&!old.v.equals(fresh.v);
        }
        return visiblePageChanged?banner.path:null;
    }
    private static boolean bannerSinglePixelEdgeCoverageEqual(Snapshot old,Snapshot fresh,Node anchor,Node target){
        if(searchBanner(old,fresh,target.path)!=anchor||!anchor.v.equals(fresh.node(anchor.path).v))return false;
        Node entry=oneId(old,"com.xiaomi.shop.plugin.homepage:id/switcher");
        Node icon=oneId(old,"com.xiaomi.shop.plugin.homepage:id/searchIcon");
        if(!(target.path.equals(entry.path)||target.path.equals(icon.path))
                ||!searchPlanningRoleFacts(old).equals(searchPlanningRoleFacts(fresh)))return false;
        List<Node> visibleOld=new ArrayList<Node>(),visibleFresh=new ArrayList<Node>();int count=0;
        for(String p:union(old.nodes.keySet(),fresh.nodes.keySet()))if(under(p,anchor.path)){
            Node a=old.nodes.get(p),z=fresh.nodes.get(p);
            if(a==null||z==null||!parent(p).equals(anchor.path)||!"android.widget.FrameLayout".equals(a.cls)
                    ||i(a.v,"children")!=0||!a.view.isEmpty()||!a.text.isEmpty()||!a.desc.isEmpty()
                    ||!b(a.v,"enabled")||!b(a.v,"clickable")||!b(a.v,"action_click")||b(a.v,"scrollable")
                    ||!neutralFlags(a)||!neutralFlags(z)||!sameExcept(a,z,"bounds","visible","label","ref_signature_sha256"))return false;
            if(b(a.v,"visible")){
                if(!a.visible()||!blankBannerLeafReference(a))return false;visibleOld.add(a);
            }else if(!hiddenBannerLeaf(a,anchor))return false;
            if(b(z.v,"visible")){
                if(!z.visible()||!blankBannerLeafReference(z))return false;visibleFresh.add(z);
            }else if(!hiddenBannerLeaf(z,anchor))return false;
            count++;
        }
        if(count!=anchor.children||visibleOld.size()+visibleFresh.size()<=2
                ||!singlePixelEdgeCoverage(anchor,visibleOld,entry,icon)
                ||!singlePixelEdgeCoverage(anchor,visibleFresh,entry,icon))return false;
        Node first=visibleOld.get(0);
        for(Node n:visibleOld)if(!sameExcept(first,n,"path","bounds","ref_signature_sha256"))return false;
        for(Node n:visibleFresh)if(!sameExcept(first,n,"path","bounds","ref_signature_sha256"))return false;
        return true;
    }
    private static boolean singlePixelEdgeCoverage(Node anchor,List<Node> leaves,Node entry,Node icon){
        if(!anchor.visible()||leaves.isEmpty()||leaves.size()>2)return false;
        Node full=null,edge=null;
        for(Node node:leaves){
            if(!node.visible())return false;
            if(node.bounds.equals(anchor.bounds)){if(full!=null)return false;full=node;}
            else{if(edge!=null)return false;edge=node;}
        }
        if(full==null)return false;
        if(edge==null)return leaves.size()==1;
        List<Integer> r=edge.bounds,a=anchor.bounds;
        return leaves.size()==2&&(long)r.get(2)-r.get(0)==1L
                &&r.get(1).equals(a.get(1))&&r.get(3).equals(a.get(3))&&contains(a,r)
                &&(r.get(0).equals(a.get(0))||r.get(2).equals(a.get(2)))
                &&!intersects(r,entry.bounds)&&!intersects(r,icon.bounds);
    }

    /** Prove each snapshot covers exactly the same rectangle, not merely the same
     * total area or bounding box. The observed bounds are never repaired/clipped. */
    private static boolean horizontalCoverage(Node anchor,List<Node> leaves){
        if(!anchor.visible()||leaves.isEmpty())return false;
        Collections.sort(leaves,new Comparator<Node>(){public int compare(Node a,Node z){return Integer.compare(a.bounds.get(0),z.bounds.get(0));}});
        int edge=anchor.bounds.get(0);
        for(Node n:leaves){
            if(!n.visible()||!n.bounds.get(1).equals(anchor.bounds.get(1))||!n.bounds.get(3).equals(anchor.bounds.get(3))
                    ||n.bounds.get(0)!=edge||n.bounds.get(2)<=edge||n.bounds.get(2)>anchor.bounds.get(2))return false;
            edge=n.bounds.get(2);
        }
        return edge==anchor.bounds.get(2);
    }
    private static boolean hiddenBannerLeaf(Node n,Node anchor){
        if(n.label!=null||n.v.get("ref_signature_sha256")!=null)return false;
        // Offscreen clipped empty/inverted rectangles are recorded verbatim.
        // A hidden positive rectangle inside the banner has no independent
        // visibility explanation and cannot be silently omitted from coverage.
        return n.bounds.get(2)<=n.bounds.get(0)||n.bounds.get(3)<=n.bounds.get(1)||!intersects(n.bounds,anchor.bounds);
    }
    /** Only this observed blank, clickable, childless leaf can have its derived
     * ref explained by geometry. Match the actual Service base signature,
     * ObservedChildText empty-complete binding, then scroll/IME freshness.
     * An unexplained hash or any extra action/input metadata still refuses. */
    private static boolean blankBannerLeafReference(Node n){
        if(!"".equals(n.label)||n.v.get("input_sha256")!=null
                ||!"hepta.observed-scroll-actions.v1|observed".equals(s(n.v,"scroll_actions"))
                ||!"hepta.observed-ime-enter.v1|true|false|null".equals(s(n.v,"ime_enter")))return false;
        String rect="Rect("+n.bounds.get(0)+", "+n.bounds.get(1)+" - "+n.bounds.get(2)+", "+n.bounds.get(3)+")";
        String base=hash(n.pkg+"\u0001"+i(n.v,"window_id")+"\u0001"+n.cls+"\u0001"+n.view+"\u0001"+rect+"\u0001"+
                n.text+"\u0001"+n.desc+"\u0001"+b(n.v,"enabled")+"|"+b(n.v,"clickable")+"|"+b(n.v,"editable")+"|"+b(n.v,"scrollable"));
        String child=hash(signatureField(ObservedChildText.SOURCE)+signatureField("empty")+signatureField("")+
                signatureField("false")+signatureField(base)+signatureField("true"));
        String tree=hash(signatureField(base)+signatureField(child));
        return hash(tree+"\nscroll_actions="+s(n.v,"scroll_actions")+"\nime_enter="+s(n.v,"ime_enter")+
                "|focused="+b(n.v,"focused")+"|full_input=null").equals(n.v.get("ref_signature_sha256"));
    }
    private static String signatureField(String value){return value.length()+":"+value;}
    private static boolean neutralFlags(Node node){
        for(String flag:Arrays.asList("editable","password","focused","checkable","checked","selected"))if(b(node.v,flag))return false;
        return true;
    }
    private static boolean sameExcept(Node a,Node z,String... fields){
        Map<String,Object> x=new TreeMap<String,Object>(a.v),y=new TreeMap<String,Object>(z.v);
        for(String field:fields){x.remove(field);y.remove(field);}return x.equals(y);
    }

    /** A narrowly identified passive banner may overlap the trip-tab strip outside the two supported action targets.
     * The complete form is still compared field for field by both callers.  All form
     * body rectangles, and every current date/query hit rectangle, remain protected.
     * No clipping, alpha, drawing order, pixel equality or dispatch is inferred. */
    static final class CtripFormRegion {
        final Set<String> roots;final Map<String,Object> evidence;
        CtripFormRegion(Set<String> roots,Map<String,Object> evidence){
            this.roots=Collections.unmodifiableSet(new TreeSet<String>(roots));this.evidence=freeze(evidence);
        }
    }
    static CtripFormRegion ctripFormRegions(Snapshot before,Snapshot after,Set<String> protectedRoots){
        Set<String> regions=new TreeSet<String>();Map<String,Object> proof=new TreeMap<String,Object>();
        if(!CTRIP.equals(s(before.env,"package"))||!CTRIP.equals(s(after.env,"package"))
                ||!before.env.containsKey("profile_target_sha256")||!after.env.containsKey("profile_target_sha256"))
            return new CtripFormRegion(regions,proof);
        List<Node> forms=findId(before,CP+"view_flight_plant_home_tab"),later=findId(after,CP+"view_flight_plant_home_tab");
        if(forms.size()!=1||later.size()!=1)return new CtripFormRegion(regions,proof);
        Node form=forms.get(0),next=later.get(0);
        if(!protectedRoots.equals(Collections.singleton(form.path))||!form.v.equals(next.v))
            return new CtripFormRegion(regions,proof);
        try{
            Node scroll=before.node(parent(form.path)),nextScroll=after.node(parent(form.path));
            need("android.widget.ScrollView".equals(scroll.cls)&& (CP+"plant_home_scroll_root").equals(scroll.view)
                    &&scroll.v.equals(nextScroll.v)&&form.within(scroll),"same actual form ScrollView");
            Node tabs=oneId(before,CP+"tl_inquire_view"),nextTabs=oneId(after,CP+"tl_inquire_view");
            need(parent(tabs.path).equals(form.path)&&tabs.v.equals(nextTabs.v)&&tabs.within(form)
                    &&"android.widget.HorizontalScrollView".equals(tabs.cls),"unchanged actual trip tabs");
            Node date=oneId(before,CP+"tv_depart_date"),query=oneId(before,CP+"bt_submit_inquire");
            need(date.click()&&query.click()&&date.children==0&&query.children==0
                    &&date.within(form)&&query.within(form)
                    &&date.v.equals(after.node(date.path).v)&&query.v.equals(after.node(query.path).v),
                    "unchanged leaf date/query controls");
            // Current model/native domain supports exactly these form purposes.
            // The action comparator additionally checks purpose -> exact path.
            for(Snapshot snap:Arrays.asList(before,after)){
                for(Node target:Arrays.asList(snap.node(date.path),snap.node(query.path))){
                    for(Node node:snap.nodes.values())if(node.visible()&&intersects(node.bounds,target.bounds)){
                        need(node.path.equals(target.path)||under(target.path,node.path),
                                "foreign or sibling rectangle crosses a date/query hit region");
                        need(contains(node.bounds,target.bounds),"actual target ancestry clips hit region");
                    }
                }
                for(Node node:snap.nodes.values())if(node.path.equals(form.path)||under(node.path,form.path))
                    need(before.nodes.containsKey(node.path)&&after.nodes.containsKey(node.path)
                            &&before.node(node.path).v.equals(after.node(node.path).v),
                            "entire protected form must remain exact");
            }
            List<Node> pagers=new ArrayList<Node>();
            for(Node node:before.nodes.values())if(parentOrEmpty(node.path).equals(scroll.path)
                    &&"androidx.viewpager.widget.ViewPager".equals(node.cls))pagers.add(node);
            need(pagers.size()==1,"one actual sibling banner pager");
            Node banner=pagers.get(0),nextBanner=after.node(banner.path);
            need(banner.v.equals(nextBanner.v)&&banner.usable()&&banner.children==3
                    &&banner.view.isEmpty()&&banner.text.isEmpty()&&banner.desc.isEmpty()
                    &&b(banner.v,"scrollable")&&passiveBannerFlags(banner,true)
                    &&"hepta.observed-scroll-actions.v1|observed|forward|backward".equals(s(banner.v,"scroll_actions"))
                    &&contains(scroll.bounds,banner.bounds),"exact passive three-page banner");
            Set<String> paths=new TreeSet<String>();
            for(int page=0;page<3;page++){
                String p=banner.path+"/"+page;paths.add(p);
                // Each complete page has its image and at most the observed
                // passive activity/ad caption. Absence is an actual child-count
                // fact, never an omitted slot or a generic subtree exemption.
                for(Snapshot snap:Arrays.asList(before,after)){
                    Node current=snap.node(p);
                    need("android.widget.RelativeLayout".equals(current.cls)
                            &&(current.children==1||current.children==2)
                            &&current.view.isEmpty()&&current.text.isEmpty()&&current.desc.isEmpty(),
                            "actual passive banner page with image and optional caption");
                    for(int child=0;child<current.children;child++){
                        String q=p+"/"+child;Node node=snap.node(q);paths.add(q);
                        need(node.children==0,"banner leaves cannot hide descendants");
                        if(child==0)need("android.widget.ImageView".equals(node.cls)&&node.view.isEmpty()
                                &&node.text.isEmpty()&&"广告素材".equals(node.desc),"actual passive banner image");
                        else need(ctripBannerCaption(node),"actual passive activity/ad caption");
                    }
                }
            }
            for(Snapshot snap:Arrays.asList(before,after)){
                Node current=snap.node(banner.path);
                for(Node node:snap.nodes.values())if(node.path.equals(banner.path)||under(node.path,banner.path)){
                    need(node.path.equals(banner.path)||paths.contains(node.path),"no extra banner node");
                    need(passiveBannerFlags(node,node.path.equals(banner.path)),"banner has input/focus/unknown capability");
                    if(!node.path.equals(banner.path)){
                        Node a=before.nodes.get(node.path),z=after.nodes.get(node.path);
                        if(a==null||z==null){
                            need(ctripBannerCaption(node)&&index(node.path)==1
                                    &&parent(parent(node.path)).equals(banner.path),
                                    "only the complete optional caption slot may appear or disappear");
                            requireSearchInputReference(snap,node);
                        }else{
                            need(sameBannerNodeFacts(a,z)&&a.bounds.get(1).equals(z.bounds.get(1))
                                    &&a.bounds.get(3).equals(z.bounds.get(3)),"only observed horizontal banner movement");
                            // A caption switch must carry the actual reference for each
                            // literal; hidden leaves retain no projected label/reference.
                            if(ctripBannerCaption(a)&&ctripBannerCaption(z)&&!a.text.equals(z.text))
                                requireSearchInputReference(snap,node);
                        }
                    }
                    if(node.visible()||ctripBannerCaption(node)
                            &&(!before.nodes.containsKey(node.path)||!after.nodes.containsKey(node.path))){
                        // New/deleted captions cannot use invisibility to evade
                        // raw geometry checks. Preserve clipped horizontal values;
                        // do not normalize them into an actionable rectangle.
                        need(node.bounds.get(3)>node.bounds.get(1),"nonempty raw banner vertical interval");
                        // Use the raw reported bounds.  A child is never clipped to a
                        // smaller parent to manufacture a clear target rectangle.
                        need(contains(current.bounds,node.bounds),"visible raw banner child exceeds fixed banner");
                        for(Node body:snap.nodes.values())if(under(body.path,form.path)
                                &&!body.path.equals(tabs.path)&&!under(body.path,tabs.path)&&body.visible())
                            need(!intersects(node.bounds,body.bounds),"banner crosses actual form body");
                    }
                }
            }
            regions.add(banner.path);
            proof.put("schema","hepta.ctrip-form-action-region.v1");
            proof.put("form_path",form.path);proof.put("whole_form_exact",true);
            proof.put("banner_root",banner.path);proof.put("raw_visible_bounds_used",true);
            proof.put("parent_clipping_assumed",false);proof.put("alpha_or_z_order_assumed",false);
            proof.put("overlap_with_trip_tabs_admitted",intersects(banner.bounds,tabs.bounds));
            Map<String,Object> allowed=new TreeMap<String,Object>();allowed.put(YEAR,date.path);allowed.put(QUERY,query.path);
            proof.put("form_purpose_target_paths",allowed);
            proof.put("date_bounds",date.bounds);proof.put("query_bounds",query.bounds);
            proof.put("banner_caption_literals",Arrays.asList("活动","广告"));
            proof.put("caption_change_requires_actual_reference",true);
            proof.put("foreign_visible_hit_rectangles",0);proof.put("grants_action_authority",false);
            proof.put("whole_screen_pixels_stable",false);proof.put("fresh_same_scope_comparison_required",true);
        }catch(IllegalArgumentException rejected){
            // Not a generic region exemption.  The unchanged all-node loop below
            // refuses every otherwise-unclassified change.
            regions.clear();proof.clear();
        }
        return new CtripFormRegion(regions,proof);
    }
    private static String parentOrEmpty(String path){return "0".equals(path)?"":parent(path);}
    private static boolean passiveBannerFlags(Node node,boolean pager){
        if(!b(node.v,"enabled")||b(node.v,"clickable")||b(node.v,"action_click")
                ||b(node.v,"scrollable")!=pager||!neutralFlags(node)||node.v.get("input_sha256")!=null
                ||!"hepta.observed-ime-enter.v1|true|false|null".equals(s(node.v,"ime_enter")))return false;
        return pager||"hepta.observed-scroll-actions.v1|observed".equals(s(node.v,"scroll_actions"));
    }
    /** Only the two recorded noninteractive caption literals. The containing
     * exact banner, complete form, raw geometry and all capabilities are still
     * checked by ctripFormRegions; this value predicate supplies no authority. */
    private static boolean ctripBannerCaption(Node node){
        return "android.widget.TextView".equals(node.cls)&&(CP+"label_text").equals(node.view)
                &&node.children==0&&node.desc.isEmpty()&&("活动".equals(node.text)||"广告".equals(node.text));
    }
    private static boolean sameBannerNodeFacts(Node a,Node z){
        Map<String,Object> left=new TreeMap<String,Object>(a.v),right=new TreeMap<String,Object>(z.v);
        for(String key:Arrays.asList("bounds","visible","label","ref_signature_sha256")){left.remove(key);right.remove(key);}
        if(ctripBannerCaption(a)&&ctripBannerCaption(z)){left.remove("text");right.remove("text");}
        // Both complete page shapes were checked above: image slot 0 is
        // mandatory; only the passive caption in slot 1 is optional.
        if("android.widget.RelativeLayout".equals(a.cls)&&a.cls.equals(z.cls)){
            left.remove("children");right.remove("children");
        }
        return left.equals(right);
    }

    /** Roots are derived from complete, real ancestry and sibling relationships.
     * No numeric path (including 0/0/7) is whitelisted. All changed/new/deleted
     * descendants must be fully present in one of these fixed disjoint regions. */
    private static Set<String> anchors(Intent in,Snapshot old,Snapshot fresh,Scope scope){Set<String> out=new TreeSet<String>();
        for(Node a:old.nodes.values()){
            if("0".equals(a.path)||scope.ancestors.contains(a.path)||protectedPath(a.path,scope.roots)||protectedPath(a.path,out))continue;
            boolean nested=!scope.ancestors.contains(parent(a.path));
            if(nested&&!nestedCtripBranch(in,old,fresh,scope,a))continue;
            Node z=fresh.nodes.get(a.path);if(z==null||!a.visible()||!z.visible())continue;
            if(nested&&(!passiveNestedBranch(old,a)||!passiveNestedBranch(fresh,z)))continue;
            Map<String,Object> x=new TreeMap<String,Object>(a.v),y=new TreeMap<String,Object>(z.v);
            for(String k:Arrays.asList("text","description","label","ref_signature_sha256","children")){x.remove(k);y.remove(k);}
            if(neutralHorizontalScrollMetadata(in,a,z)){x.remove("scroll_actions");y.remove("scroll_actions");}
            if(!x.equals(y))continue;boolean clear=true;
            for(String p:scope.roots)if(intersects(a.bounds,old.node(p).bounds))clear=false;
            if(clear&&neutral(old,a,scope)&&neutral(fresh,z,scope))out.add(a.path);
        }return out;
    }
    /** A partially overlapping outer container is never a variable region.
     * For the two existing Ctrip form purposes only, a deeper region may be
     * considered when every intervening, non-protected ancestor is unchanged
     * in every census field and still contains the candidate's whole bounds.
     * The caller separately proves the candidate and all visible descendants
     * disjoint from the complete protected form in both full snapshots. */
    private static boolean nestedCtripBranch(Intent in,Snapshot old,Snapshot fresh,Scope scope,Node candidate){
        if(!CTRIP.equals(in.pkg)||!(ctripFormPurpose(in.purpose)))return false;
        String p=parent(candidate.path);
        for(int depth=0;depth<64;depth++){
            if(scope.ancestors.contains(p))return true;
            if("0".equals(p)||protectedPath(p,scope.roots))return false;
            Node a=old.nodes.get(p),z=fresh.nodes.get(p);
            if(a==null||z==null||!a.usable()||!z.usable()||!nestedCtripAncestor(a)||!nestedCtripAncestor(z)
                    ||!a.v.equals(z.v)||!contains(a.bounds,candidate.bounds)||!contains(z.bounds,candidate.bounds))return false;
            p=parent(p);
        }
        return false;
    }
    /** A stable containing pager may expose known horizontal navigation.
     * Other intermediate nodes remain passive; a clickable/scrolling descendant
     * cannot be bypassed by selecting an even smaller variable anchor below it. */
    private static boolean nestedCtripAncestor(Node node){
        if(!neutralFlags(node)||b(node.v,"clickable")||b(node.v,"action_click")
                ||!"hepta.observed-ime-enter.v1|true|false|null".equals(s(node.v,"ime_enter"))
                ||node.v.get("input_sha256")!=null)return false;
        if(!b(node.v,"scrollable"))return ("hepta.observed-scroll-actions.v1|observed").equals(s(node.v,"scroll_actions"));
        return ("androidx.viewpager.widget.ViewPager".equals(node.cls)
                ||"android.support.v4.view.ViewPager".equals(node.cls)
                ||"android.widget.HorizontalScrollView".equals(node.cls))
                &&knownHorizontalScrollActions(s(node.v,"scroll_actions"));
    }
    /** New nested regions have no observed input capability in either complete census.
     * Unknown action metadata is not absence. Existing direct sibling rules
     * retain their separate, narrower-purpose carousel contract. */
    private static boolean passiveNestedBranch(Snapshot snapshot,Node anchor){
        String emptyScroll="hepta.observed-scroll-actions.v1|observed";
        String absentIme="hepta.observed-ime-enter.v1|true|false|null";
        for(Node node:snapshot.nodes.values())if(node.path.equals(anchor.path)||under(node.path,anchor.path)){
            if(!neutralFlags(node)||b(node.v,"clickable")||b(node.v,"action_click")||b(node.v,"scrollable")
                    ||!emptyScroll.equals(s(node.v,"scroll_actions"))||!absentIme.equals(s(node.v,"ime_enter"))
                    ||node.v.get("input_sha256")!=null)return false;
        }
        return true;
    }
    /** Only metadata of an already proved disjoint, neutral carousel may vary.
     * The comparator supports click purposes only; no scroll target gains authority. */
    private static boolean neutralHorizontalScrollMetadata(Intent in,Node a,Node z){
        return CTRIP.equals(in.pkg)&&(ctripFormPurpose(in.purpose))
                &&"android.widget.HorizontalScrollView".equals(a.cls)&&a.cls.equals(z.cls)
                &&b(a.v,"scrollable")&&b(z.v,"scrollable")
                &&knownHorizontalScrollActions(s(a.v,"scroll_actions"))&&knownHorizontalScrollActions(s(z.v,"scroll_actions"));
    }
    private static boolean knownHorizontalScrollActions(String value){
        return value.matches("hepta\\.observed-scroll-actions\\.v1\\|observed(?:\\|forward)?(?:\\|backward)?(?:\\|left)?(?:\\|right)?")
                &&(value.contains("|left")||value.contains("|right"));
    }
    private static boolean neutral(Snapshot s,Node anchor,Scope scope){
        for(Node n:s.nodes.values())if(n.path.equals(anchor.path)||under(n.path,anchor.path)){
            for(String flag:Arrays.asList("editable","password","focused","checkable","checked","selected"))if(b(n.v,flag))return false;
            if(n.visible()){
                if(!contains(anchor.bounds,n.bounds))return false;
                for(String p:scope.roots)if(intersects(n.bounds,s.node(p).bounds))return false;
            }
        }return true;
    }
    private static void noOverlay(Snapshot s){for(String role:Arrays.asList("列表页头部重新搜索","单程TripSwitcherCity","单程TripSwitcherDate"))need(!role(s,role),"research overlay veto");}
    private static boolean role(Snapshot s,String value){for(Node n:s.nodes.values())if(n.usable()&&value.equals(n.view)&&value.equals(n.desc))return true;return false;}
    private static boolean hasText(Snapshot s,String text){for(Node n:s.nodes.values())if(n.usable()&&text.equals(n.text))return true;return false;}
    private static List<Node> findId(Snapshot s,String id){List<Node> out=new ArrayList<Node>();for(Node n:s.nodes.values())if(n.usable()&&id.equals(n.view))out.add(n);return out;}
    private static Node oneId(Snapshot s,String id){List<Node> out=findId(s,id);need(out.size()==1,"unique resource: "+id);return out.get(0);}
    private static Node oneIdText(Snapshot s,String id,String text){List<Node> out=new ArrayList<Node>();for(Node n:findId(s,id))if(text.equals(n.text))out.add(n);need(out.size()==1,"unique home marker");return out.get(0);}
    private static Node oneDesc(Snapshot s,String value){List<Node> out=new ArrayList<Node>();for(Node n:s.nodes.values())if(n.usable()&&"android.widget.LinearLayout".equals(n.cls)&&value.equals(n.desc))out.add(n);need(out.size()==1,"unique actual selection: "+value);return out.get(0);}
    private static String commonParent(List<Node> nodes){String p=parent(nodes.get(0).path);for(Node n:nodes)while(!under(n.path,p)){need(!"0".equals(p),"common actual ancestor");p=parent(p);}return p;}
    private static boolean protectedPath(String p,Set<String> roots){for(String root:roots)if(p.equals(root)||under(p,root))return true;return false;}
    private static boolean under(String p,String root){return p.startsWith(root+"/");}
    private static String parent(String p){int n=p.lastIndexOf('/');need(n>0,"actual parent missing");return p.substring(0,n);}
    private static int index(String p){return Integer.parseInt(p.substring(p.lastIndexOf('/')+1));}
    private static boolean path(String p){return p!=null&&p.length()<=240&&p.matches("0(?:/(?:0|[1-9][0-9]{0,3})){0,63}");}
    private static boolean contains(List<Integer> a,List<Integer> b){return a.get(0)<=b.get(0)&&a.get(1)<=b.get(1)&&a.get(2)>=b.get(2)&&a.get(3)>=b.get(3);}
    private static boolean intersects(List<Integer> a,List<Integer> b){return a.get(0)<b.get(2)&&b.get(0)<a.get(2)&&a.get(1)<b.get(3)&&b.get(1)<a.get(3);}
    static Set<String> keys(String csv){return Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(csv.split(","))));}
    private static Set<String> union(Set<String> a,Set<String> b){Set<String> out=new TreeSet<String>(a);out.addAll(b);return out;}
    static String s(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof String,"string: "+k);return(String)v;}
    private static String nullable(Map<String,Object> m,String k){return m.get(k)==null?null:s(m,k);}
    private static boolean b(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Boolean,"actual boolean: "+k);return(Boolean)v;}
    private static int i(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Integer,"integer: "+k);return(Integer)v;}
    private static long time(Map<String,Object> m,String k){Object v=m.get(k);need(v instanceof Long||v instanceof Integer,"integer time: "+k);return((Number)v).longValue();}
    @SuppressWarnings("unchecked") private static List<Integer> rect(Object v){need(v instanceof List&&((List<?>)v).size()==4,"full bounds");for(Object x:(List<?>)v)need(x instanceof Integer,"integer bounds");return(List<Integer>)v;}
    private static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean sha(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static void need(boolean yes,String message){if(!yes)throw new IllegalArgumentException(message);}
    private static Map<String,Object> freeze(Map<String,Object> m){Map<String,Object> out=new TreeMap<String,Object>();for(Map.Entry<String,Object> e:m.entrySet())out.put(e.getKey(),copy(e.getValue(),0));return Collections.unmodifiableMap(out);}
    private static Object copy(Object v,int depth){need(depth<16,"nesting budget");if(v==null||v instanceof String||v instanceof Boolean||v instanceof Integer||v instanceof Long)return v;
        if(v instanceof List){List<Object> out=new ArrayList<Object>();for(Object x:(List<?>)v)out.add(copy(x,depth+1));return Collections.unmodifiableList(out);}
        if(v instanceof Map){Map<String,Object> out=new TreeMap<String,Object>();for(Map.Entry<?,?> e:((Map<?,?>)v).entrySet()){need(e.getKey() instanceof String,"string key");out.put((String)e.getKey(),copy(e.getValue(),depth+1));}return Collections.unmodifiableMap(out);}throw new IllegalArgumentException("non-value in snapshot");}
    private static String canonical(Object v){StringBuilder out=new StringBuilder();canonical(v,out);return out.toString();}
    private static void canonical(Object v,StringBuilder out){if(v==null)out.append('n');else if(v instanceof String){String s=(String)v;out.append('s').append(s.getBytes(StandardCharsets.UTF_8).length).append(':').append(s);}else if(v instanceof Boolean)out.append(Boolean.TRUE.equals(v)?'t':'f');else if(v instanceof Number)out.append('i').append(v).append(';');else if(v instanceof List){out.append('[');for(Object x:(List<?>)v)canonical(x,out);out.append(']');}else if(v instanceof Map){out.append('{');for(Map.Entry<?,?> e:((Map<?,?>)v).entrySet()){canonical(e.getKey(),out);canonical(e.getValue(),out);}out.append('}');}else throw new IllegalArgumentException("noncanonical value");}
    static String hash(String value){try{byte[] b=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));StringBuilder out=new StringBuilder();for(byte x:b)out.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
}

