package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Finite General AX preparation navigation. Owner constraints and current page
 * facts have separate provenance. No submit, cart, payment, approval, Native
 * Frame, image, model, input API, lease renewal or success assertion lives here.
 * The selected SKU comes only from the real General owned-display PNG reader;
 * completion means two current confirmation-page reads and no order effect.
 * The existing shopping transaction and its human confirmation are unchanged. */
final class GeneralAppShoppingPreview {
    static final String SCHEMA="hepta.general-shopping-preview.v1";
    static final String REQUEST="hepta.general-shopping-preview-request.v1";
    static final String PAGE="hepta.general-shopping-preview-page.v1";
    static final String PREPARATION="hepta.general-shopping-preview-preparation.v1";
    static final String INPUT="hepta.general-shopping-preview-input.v1";
    static final String PACKAGE="com.xiaomi.shop";
    static final long VERSION=20261010L;
    static final String APK="95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373";
    static final String OPEN="OPEN_SEARCH",TYPE="QUERY_FIELD",SEARCH="NORMAL_SEARCH",DETAIL="OPEN_DETAIL",REVEAL="REVEAL_SKU",SKU="OPEN_SKU",CHECKOUT="OPEN_CONFIRMATION";
    private static final String TEXT="android.widget.TextView",GROUP="android.view.ViewGroup",SCROLL="android.widget.ScrollView";
    private GeneralAppShoppingPreview(){}

    static final class Request {
        private static final String PREFIX="(?:请|帮我|麻烦)?(?:在|用|打开)小米商城(?:APP|App|app|应用)?(?:里|中|上)?[，,]?(?:帮我)?";
        private static final String PRODUCT="(?:「([^「」\\r\\n]{1,96})」|“([^“”\\r\\n]{1,96})”|((?:(?:小米|Xiaomi)[ ]*)?(?:路由器[ ]*)?AX3000T))";
        private static final String TAIL="[，,][ ]*(?:预算(?:不超过|上限为)?|总额不超过)(?:人民币)?[ ]*([1-9][0-9]{0,5}(?:\\.[0-9]{1,2})?)[ ]*元"
                +"[，,][ ]*(?:核对商品[、，,]数量和总额后)?(?:先)?(?:停在订单确认页|到订单确认页(?:停下)?)"
                +"[，,。.]?[ ]*(?:不提交(?:订单)?[、，,][ ]*不(?:支付|付款)|等我确认[、，,][ ]*不(?:支付|付款))[。.]?";
        private static final Pattern FULL=Pattern.compile(PREFIX+"(?:准备购买|买|购买)([1-9][0-9]?|一)[ ]*(?:台|件|个)[ ]*"+PRODUCT
                +"(?:[ ]*[(（]([^()（）\\r\\n]{1,64})[)）])?"+TAIL,Pattern.CASE_INSENSITIVE);
        final boolean matched,valid;
        final String ownerSha,query,requestedVariant;final int quantity;final BigDecimal maximum;
        private Request(String owner,boolean matched,String query,String variant,int quantity,BigDecimal maximum){
            this.ownerSha=sha(owner);this.matched=matched;this.query=query;this.requestedVariant=variant;
            this.quantity=quantity;this.maximum=maximum;valid=query!=null;
        }
        static Request parse(String owner){
            need(owner!=null&&owner.length()<=8192,"OWNER_BOUND");
            // The legacy complete-order transaction keeps its own route and approval.
            if(GeneralAppShoppingTransaction.Request.parse(owner).matched)
                return new Request(owner,false,null,null,0,null);
            boolean domain=owner.matches("(?is)"+PREFIX+"(?:准备购买|买|购买).*");
            Matcher m=FULL.matcher(owner);
            if(!m.matches())return new Request(owner,domain,null,null,0,null);
            String q=m.group(2)!=null?m.group(2):m.group(3)!=null?m.group(3):m.group(4);
            String variant=m.group(5);int count="一".equals(m.group(1))?1:Integer.parseInt(m.group(1));
            BigDecimal cap=money(m.group(6));
            if(!literal(q,96)||variant!=null&&!literal(variant,64)||cap.signum()<=0||cap.compareTo(new BigDecimal("999999.99"))>0)
                return new Request(owner,true,null,null,0,null);
            return new Request(owner,true,q,variant,count,cap);
        }
        boolean modelIs(String title){
            if(!valid)return false;
            if(query.equals(title))return true;
            return ax3000t()&&"Xiaomi路由器AX3000T".equals(title);
        }
        boolean ax3000t(){return valid&&query.matches("(?i)(?:(?:小米|Xiaomi)[ ]*)?(?:路由器[ ]*)?AX3000T");}
        JSONObject json()throws Exception{
            return new JSONObject().put("schema",REQUEST).put("owner_sha256",ownerSha).put("matched",matched).put("complete",valid)
                    .put("package",PACKAGE).put("query",nullable(query)).put("requested_variant",nullable(requestedVariant))
                    .put("requested_quantity",valid?quantity:JSONObject.NULL).put("maximum_total",valid?maximum.toPlainString():JSONObject.NULL)
                    .put("stop_at_confirmation",true).put("order_submission_authorized",false).put("payment_authorized",false)
                    .put("merchant_from_owner",JSONObject.NULL).put("sku_id_from_owner",JSONObject.NULL)
                    .put("observed_terms_claimed",false).put("grants_action_authority",false);
        }
    }

    /** Complete General AX rows only. Labels can describe a navigation role;
     * they cannot prove selection, an opaque SKU ID, price or order readiness. */
    static final class Tree {
        final CtripFlightFields.Tree tree;final Map<String,JSONObject> raw=new LinkedHashMap<>();
        Tree(JSONArray rows,int window)throws Exception{
            tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node root=tree.byPath.get("0");
            need(root!=null&&root.parent.isEmpty()&&root.usable()&&"android.widget.FrameLayout".equals(root.clazz)
                    &&root.left==0&&root.top==0&&root.right<=8192&&root.bottom<=8192,"COMPLETE_ROOT");
            for(int i=0;i<rows.length();i++){
                JSONObject r=rows.getJSONObject(i);String id=s(r,"id");raw.put(id,r);
                for(String k:new String[]{"visible","enabled","password","editable","clickable","scrollable","selected","checkable","checked","focused","heading","collection","showing_hint_text"})
                    bool(r,k);
                for(String k:new String[]{"text","description","hint","resource","class","path","parent"})s(r,k);
                need(integer(r.get("window"))==window&&integer(r.get("children"))>=0
                        &&integer(r.get("children"))<=512,"EXACT_INTEGER_WINDOW_AND_CHILDREN");
                JSONArray bounds=r.getJSONArray("bounds");need(bounds.length()==4,"FOUR_BOUNDS");
                for(int k=0;k<4;k++){long value=integer(bounds.get(k));
                    need(value>=Integer.MIN_VALUE&&value<=Integer.MAX_VALUE,"EXACT_INTEGER_BOUNDS");}
                JSONArray actions=r.getJSONArray("actions");Set<Long> seen=new HashSet<>();
                for(int k=0;k<actions.length();k++){long value=integer(actions.get(k));
                    need(value>=Integer.MIN_VALUE&&value<=Integer.MAX_VALUE&&seen.add(value),"EXACT_UNIQUE_INTEGER_ACTION");}
            }
            for(CtripFlightFields.Node n:tree.nodes){
                need(n.children>=0&&n.children<=512,"CHILD_BOUND");int count=0;
                for(CtripFlightFields.Node c:tree.nodes)if(n.id.equals(c.parent))count++;
                need(count==n.children,"COMPLETE_CHILD_COUNT");
                for(int i=0;i<n.children;i++)need(tree.byPath.containsKey(n.path+"/"+i),"COMPLETE_CHILD_INDEX");
                if(!"0".equals(n.path))need(!n.parent.isEmpty(),"ONE_ROOT");
                if(n.visible)need(n.usable()&&n.left>=root.left&&n.top>=root.top&&n.right<=root.right&&n.bottom<=root.bottom,"VISIBLE_ROOT_BOUNDS");
            }
        }
        CtripFlightFields.Node path(String p){return tree.byPath.get(p);}
        CtripFlightFields.Node id(String id){return tree.byId.get(id);}
        boolean neutral(CtripFlightFields.Node n){
            if(n==null||!n.enabled||!n.resource.isEmpty()||!n.description.isEmpty()||n.editable||n.password||n.selected||n.checkable||n.checked)return false;
            JSONObject r=raw.get(n.id);return !r.optBoolean("focused")&&!r.optBoolean("heading")&&!r.optBoolean("collection")
                    &&!r.optBoolean("showing_hint_text")&&r.optString("hint").isEmpty();
        }
        CtripFlightFields.Node role(String p,String clazz,int children,boolean click,boolean scroll,String text)throws Exception{
            CtripFlightFields.Node n=path(p);
            need(n!=null&&neutral(n)&&n.usable()&&clazz.equals(n.clazz)&&n.children==children
                    &&n.clickable==click&&n.actions.contains(16)==click&&n.scrollable==scroll
                    &&(text==null||text.equals(n.text)),"LITERAL_ROLE_"+p);
            return n;
        }
        JSONArray facts(CtripFlightFields.Node... nodes)throws Exception{
            JSONArray a=new JSONArray();for(CtripFlightFields.Node n:nodes)a.put(n.fact("text"));return a;
        }
        List<Map<String,Object>> neutralRows()throws Exception{
            List<Map<String,Object>> out=new ArrayList<>();
            for(CtripFlightFields.Node n:tree.nodes){
                JSONObject r=raw.get(n.id);Map<String,Object> v=new LinkedHashMap<>();
                v.put("path",n.path);v.put("package",PACKAGE);v.put("window_id",n.window);v.put("class",n.clazz);
                v.put("text",n.text);v.put("description",n.description);v.put("view_id",n.resource);
                v.put("parent_class",n.parent.isEmpty()?"":tree.byId.get(n.parent).clazz);v.put("children",n.children);
                v.put("bounds",Arrays.asList(n.left,n.top,n.right,n.bottom));
                for(String k:new String[]{"visible","enabled","password","editable","focused","selected","checkable","checked","clickable","scrollable"})
                    v.put(k,r.getBoolean(k));
                v.put("action_click",n.actions.contains(16));
                Set<String> directions=new TreeSet<>();
                for(int a:n.actions){if(a==4096)directions.add("forward");if(a==8192)directions.add("backward");
                    if(a==16908344)directions.add("up");if(a==16908345)directions.add("left");if(a==16908346)directions.add("down");if(a==16908347)directions.add("right");}
                v.put("scroll_actions",ObservedScrollActions.observed(directions).fingerprintInput());out.add(v);
            }return out;
        }
    }

    static final class Page {
        final String phase,reason;final Map<String,String> roles=new LinkedHashMap<>();
        final JSONObject displayed;final JSONObject detail;
        private Page(String phase,String reason,JSONObject displayed,JSONObject detail){
            this.phase=phase;this.reason=reason;this.displayed=displayed;this.detail=detail;
        }
        static Page unavailable(String reason)throws Exception{return new Page("UNAVAILABLE",reason,unknown(),new JSONObject());}
        static Page inspect(Request r,JSONArray nodes,int window)throws Exception{
            if(!r.valid)return unavailable("complete_natural_preparation_intent_required");
            Tree t=new Tree(nodes,window);
            ProductSearchFields search=ProductSearchFields.inspect(nodes,window,false);
            if(search.phase==ProductSearchWorkflow.Phase.HOME){
                Page p=new Page("HOME","current_search_entry_only",unknown(),search.homeEvidence());p.roles.put(OPEN,search.open.id);return p;
            }
            if(search.phase==ProductSearchWorkflow.Phase.EDITOR){
                Page p=new Page("EDITOR","literal_owner_query_only",unknown(),new JSONObject().put("query_literal",search.query));
                p.roles.put(TYPE,search.field.id);if(r.query.equals(search.query))p.roles.put(SEARCH,search.normal.id);return p;
            }
            // Known SKU modal facts are useful to the user but do not prove selection:
            // this installed version exposes false AX selection flags.
            Page sku=skuRead(r,t);if(sku!=null)return sku;
            Page selector=selector(r,t);if(selector!=null)return selector;
            Page hidden=hiddenSelector(r,t);if(hidden!=null)return hidden;
            try{
                JSONObject confirmation=GeneralAppShoppingConfirmationPreview.inspect(r,t);
                return new Page("CONFIRMATION_PREVIEW","current_missing_address_confirmation_read_only",
                        confirmation.getJSONObject("displayed"),confirmation);
            }catch(IllegalArgumentException unavailable){}
            CtripFlightFields.Node root=t.path("0");
            Map<String,Object> results=XiaomiProductSearchResults.inspect(t.neutralRows(),PACKAGE,window,
                    new int[]{root.left,root.top,root.right,root.bottom},r.query);
            if(results!=null){
                Page p=new Page("RESULTS","accepted_current_query_and_unique_exact_product_required",unknown(),new JSONObject(results));
                @SuppressWarnings("unchecked") List<Map<String,Object>> cards=(List<Map<String,Object>>)results.get("cards");
                Map<String,Object> selected=null;int matches=0;
                for(Map<String,Object> card:cards)if(r.modelIs(String.valueOf(card.get("product_title")))){selected=card;matches++;}
                if(matches==1){
                    CtripFlightFields.Node card=t.path((String)selected.get("card_path"));
                    need(card!=null&&card.click(),"ACTUAL_CARD_TARGET");
                    p.roles.put(DETAIL,card.id);
                    p.displayed.put("product",selected.get("product_title")).put("displayed_search_price",selected.get("amount"))
                            .put("search_price_currency",selected.get("currency"));
                }
                return p;
            }
            // No return value promotes a purchase/submit/address/payment control.
            return unavailable("no_qualified_finite_preparation_role");
        }
        private static Page selector(Request r,Tree t)throws Exception{
            if(!r.ax3000t()||r.quantity!=1)return null;
            for(int at:new int[]{16,20}){
                try{
                    CtripFlightFields.Node scroll=t.path("0/0");
                    need(scroll!=null&&scroll.usable()&&t.neutral(scroll)&&SCROLL.equals(scroll.clazz)
                            &&scroll.parent.equals(t.path("0").id)&&scroll.scrollable&&!scroll.clickable&&!scroll.actions.contains(16)
                            &&scroll.text.isEmpty()&&scroll.children>at,"DETAIL_SCROLL");
                    CtripFlightFields.Node title=t.role("0/0/6",TEXT,0,false,false,"Xiaomi路由器AX3000T");
                    need(title.within(scroll),"DETAIL_MODEL_MEMBERSHIP");
                    if(at==20){
                        String[] labels={"一站式换新，省心更贴心","享上门服务","以旧换新更超值"};
                        for(int i=0;i<3;i++)t.role("0/0/"+(14+i),TEXT,0,false,false,labels[i]);
                        t.role("0/0/17",GROUP,1,true,false,"");t.role("0/0/17/0",TEXT,0,false,false,"立即换新");
                        t.role("0/0/18",GROUP,3,true,false,"");
                        String[] activity={"活动","分期免息","最高享3期免息，低至49.67元/期"};
                        for(int i=0;i<3;i++)t.role("0/0/18/"+i,TEXT,0,false,false,activity[i]);
                    }
                    CtripFlightFields.Node hint=t.role("0/0/"+(at-1),TEXT,0,false,false,"已选");
                    CtripFlightFields.Node entry=t.role("0/0/"+at,GROUP,2,true,false,"");
                    CtripFlightFields.Node model=t.role(entry.path+"/0",TEXT,0,false,false,"Xiaomi路由器AX3000T");
                    CtripFlightFields.Node count=t.role(entry.path+"/1",TEXT,0,false,false,"X1");
                    need(hint.within(scroll)&&entry.within(scroll)&&model.within(entry)&&count.within(entry)
                            &&hint.right<=entry.left&&hint.top==entry.top&&hint.bottom==entry.bottom
                            &&model.top==entry.top&&model.bottom==entry.bottom&&count.top==entry.top&&count.bottom==entry.bottom,
                            "DETAIL_SELECTOR_GEOMETRY");
                    JSONObject shown=unknown().put("product",model.text).put("selector_quantity_text",count.text);
                    Page p=new Page("DETAIL","open_current_selector_only_no_selected_sku_proof",shown,
                            new JSONObject().put("selector_path",entry.path).put("raw_facts",t.facts(title,hint,model,count))
                                    .put("selected_sku_claimed",false).put("quantity_verified",false));
                    p.roles.put(SKU,entry.id);return p;
                }catch(IllegalArgumentException rejected){}
            }
            return null;
        }
        private static Page hiddenSelector(Request r,Tree t)throws Exception{
            if(!r.ax3000t()||r.quantity!=1)return null;
            CtripFlightFields.Node scroll=t.path("0/0"),title=t.path("0/0/6");
            if(scroll==null||title==null||!t.neutral(scroll)||!scroll.usable()||!SCROLL.equals(scroll.clazz)
                    ||!scroll.parent.equals(t.path("0").id)||!scroll.scrollable||scroll.clickable
                    ||!scroll.text.isEmpty()||!scroll.actions.contains(4096)||!scroll.actions.contains(16908346)
                    ||scroll.actions.contains(8192)||scroll.actions.contains(16908344)
                    ||scroll.actions.contains(16908345)||scroll.actions.contains(16908347))return null;
            if(!title.usable()||!t.neutral(title)||!TEXT.equals(title.clazz)||title.children!=0
                    ||title.clickable||title.scrollable||!"Xiaomi路由器AX3000T".equals(title.text)||!title.within(scroll))return null;
            for(int at:new int[]{16,20}){
                CtripFlightFields.Node hint=t.path("0/0/"+(at-1)),entry=t.path("0/0/"+at);
                CtripFlightFields.Node model=t.path("0/0/"+at+"/0"),count=t.path("0/0/"+at+"/1");
                if(!hidden(t,hint,scroll,TEXT,0,false)||!"已选".equals(hint.text)
                        ||!hidden(t,entry,scroll,GROUP,2,true)||!entry.text.isEmpty()
                        ||!hidden(t,model,scroll,TEXT,0,false)||!"Xiaomi路由器AX3000T".equals(model.text)
                        ||!hidden(t,count,scroll,TEXT,0,false)||!"X1".equals(count.text)
                        ||hint.top!=entry.top||model.top!=entry.top||count.top!=entry.top)continue;
                Page p=new Page("DETAIL_SELECTOR_CLIPPED","bounded_scroll_to_actual_hidden_selector_only",
                        unknown().put("product",title.text),new JSONObject().put("selector_path",entry.path)
                        .put("selector_top",entry.top).put("viewport_bottom",scroll.bottom)
                        .put("raw_facts",t.facts(title,hint,model,count)).put("hidden_rows_are_action_targets",false)
                        .put("directions",new JSONArray().put("down").put("forward")));
                p.roles.put(REVEAL,scroll.id);return p;
            }return null;
        }
        private static boolean hidden(Tree t,CtripFlightFields.Node n,CtripFlightFields.Node scroll,String kind,int children,boolean click){
            return n!=null&&!n.visible&&t.neutral(n)&&kind.equals(n.clazz)&&n.children==children&&n.clickable==click
                    &&n.actions.contains(16)==click&&!n.scrollable&&n.left>=scroll.left&&n.right<=scroll.right
                    &&n.left<n.right&&n.top>scroll.bottom&&n.bottom==scroll.bottom;
        }
        private static Page skuRead(Request r,Tree t)throws Exception{
            if(!r.ax3000t()||r.quantity!=1)return null;
            for(CtripFlightFields.Node modal:t.tree.nodes){
                if(!SCROLL.equals(modal.clazz)||!modal.parent.equals(t.path("0").id)||modal.children!=8)continue;
                try{
                    need(t.neutral(modal)&&modal.usable()&&!modal.clickable&&!modal.scrollable&&modal.text.isEmpty(),"SKU_MODAL");
                    int at=Integer.parseInt(modal.path.substring(2));need(at>=6,"SKU_HEADER_ORDER");
                    CtripFlightFields.Node price=t.role("0/"+(at-5),TEXT,0,false,false,null);
                    CtripFlightFields.Node comparison=t.role("0/"+(at-4),TEXT,0,false,false,null);
                    CtripFlightFields.Node model=t.role("0/"+(at-2),TEXT,0,false,false,"Xiaomi路由器AX3000T");
                    t.role(modal.path+"/1",TEXT,0,false,false,"购买方式");
                    CtripFlightFields.Node direct=t.role(modal.path+"/2",GROUP,1,true,false,"");
                    t.role(direct.path+"/0",TEXT,0,false,false,"立即购买");
                    CtripFlightFields.Node trade=t.role(modal.path+"/3",GROUP,2,true,false,"");
                    t.role(trade.path+"/0",TEXT,0,false,false,"可享上门服务！");t.role(trade.path+"/1",TEXT,0,false,false,"以旧换新");
                    t.role(modal.path+"/4",TEXT,0,false,false,"颜色");
                    CtripFlightFields.Node variant=t.role(modal.path+"/5",GROUP,1,false,false,"");
                    CtripFlightFields.Node white=t.role(variant.path+"/0",TEXT,0,false,false,"白色");
                    t.role(modal.path+"/6",TEXT,0,false,false,"购买数量");
                    CtripFlightFields.Node quantity=t.role(modal.path+"/7",TEXT,0,false,false,"1");
                    for(CtripFlightFields.Node n:new CtripFlightFields.Node[]{direct,trade,variant,quantity})need(n.within(modal),"SKU_MODAL_MEMBERSHIP");
                    JSONObject shown=unknown().put("product",model.text).put("variant_option_text",white.text)
                            .put("quantity_text",quantity.text).put("unit_price_text",price.text).put("comparison_price_text",comparison.text);
                    CtripFlightFields.Node checkout=t.role("0/"+(at+2),GROUP,1,true,false,"");
                    t.role(checkout.path+"/0",TEXT,0,false,false,"立即购买");
                    Page page=new Page("SKU_REQUIRES_IMAGE","selected_variant_and_purchase_method_require_actual_owned_png",shown,
                            new JSONObject().put("modal_path",modal.path).put("raw_facts",t.facts(model,white,quantity,price,comparison))
                                    .put("selected_sku_claimed",false).put("quantity_verified",false).put("price_verified",false));
                    page.roles.put(CHECKOUT,checkout.id);return page;
                }catch(IllegalArgumentException rejected){}
            }return null;
        }
        String role(String node,String action){
            for(Map.Entry<String,String> x:roles.entrySet())if(x.getValue().equals(node)
                    &&(TYPE.equals(x.getKey())?"type".equals(action):REVEAL.equals(x.getKey())?"scroll".equals(action):"click".equals(action)))return x.getKey();
            return null;
        }
        JSONObject json()throws Exception{return new JSONObject().put("schema",PAGE).put("phase",phase).put("reason",reason)
                .put("roles",new JSONObject(roles)).put("displayed",copy(displayed)).put("detail",copy(detail))
                .put("selected_sku_verified",false).put("confirmation_page_verified","CONFIRMATION_PREVIEW".equals(phase)).put("order_ready",false)
                .put("order_created",false).put("payment_verified",false).put("grants_action_authority",false);}
        private static JSONObject unknown()throws Exception{
            return new JSONObject().put("merchant",JSONObject.NULL).put("product",JSONObject.NULL).put("sku_id",JSONObject.NULL)
                    .put("selected_variant",JSONObject.NULL).put("quantity",JSONObject.NULL).put("currency",JSONObject.NULL)
                    .put("unit_amount",JSONObject.NULL).put("payable_total",JSONObject.NULL);
        }
    }

    static final class Progress {
        final String task,owner;final Request request;
        private String pkg,generation,authorization,target;private int display;
        private long deadline,version,serial;private String apk;private boolean installed;
        private Thread thread;private Context pending;
        private final Set<String> attempts=new HashSet<>();private final JSONArray accepted=new JSONArray();
        private long openReturned=-1,typeReturned=-1,queryReturned=-1,detailReturned=-1,skuReturned=-1,checkoutReturned=-1,revealReturned=-1;
        private int reveals,lastRevealTop=Integer.MAX_VALUE;
        private JSONObject selectedSku,firstConfirmation;
        private boolean blocked;
        private JSONObject last;
        Progress(String task,String instruction,String ownerSha){
            need(id(task)&&hash(ownerSha)&&sha(instruction).equals(ownerSha),"OWNER_IDENTITY");
            this.task=task;owner=ownerSha;request=Request.parse(instruction);
        }
        boolean matched(){return request.matched;}
        void bind(String pkg,String generation,String authorization,String target,int user,long serial,int display,
                  long version,String apk,long deadline){
            need(this.generation==null&&uuid(generation)&&hash(authorization)&&hash(target)&&display>1&&deadline>0,"BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;this.display=display;
            this.version=version;this.apk=apk;this.serial=serial;this.deadline=deadline;thread=Thread.currentThread();
            installed=PACKAGE.equals(pkg)&&user==10&&serial==10&&version==VERSION&&APK.equals(apk);
        }
        private void current(){need(thread==Thread.currentThread()&&generation!=null,"ORIGINAL_THREAD");}
        boolean inputsAvailable(){return !matched()||request.valid&&installed&&!blocked&&pending==null&&checkoutReturned<0;}
        boolean canReadSku(){return matched()&&request.valid&&installed&&!blocked&&skuReturned>=0&&checkoutReturned<0
                &&(pending==null||CHECKOUT.equals(pending.role)&&!pending.returned);}
        Page page(JSONArray nodes,int window)throws Exception{
            if(!matched())return null;current();
            return request.valid&&installed?Page.inspect(request,nodes,window):Page.unavailable("reviewed_installation_and_natural_owner_required");
        }
        GeneralAppActionPolicy.Verdict policy(Page p,String action,String node,GeneralAppActionPolicy.Verdict ordinary){
            if(!matched())return ordinary;current();
            if(!inputsAvailable()||ordinary==GeneralAppActionPolicy.Verdict.DENY||p==null)return GeneralAppActionPolicy.Verdict.DENY;
            String role=p.role(node,action);
            if(role==null||!historyAllows(role))return GeneralAppActionPolicy.Verdict.DENY;
            return GeneralAppActionPolicy.Verdict.ALLOW;
        }
        boolean offersScroll(Page p,String node,Map<String,Integer> directions){
            if(!matched())return true;current();
            return inputsAvailable()&&p!=null&&REVEAL.equals(p.role(node,"scroll"))&&historyAllows(REVEAL)
                    &&directions.keySet().equals(new TreeSet<String>(Arrays.asList("down","forward")));
        }
        private boolean historyAllows(String role){
            if(DETAIL.equals(role))return queryReturned>=0&&detailReturned<0;
            if(REVEAL.equals(role))return detailReturned>=0&&skuReturned<0&&reveals<3;
            if(SKU.equals(role))return detailReturned>=0&&skuReturned<0;
            if(CHECKOUT.equals(role))return skuReturned>=0&&checkoutReturned<0;
            if(SEARCH.equals(role))return typeReturned>=0&&queryReturned<0&&detailReturned<0;
            if(TYPE.equals(role))return typeReturned<0&&queryReturned<0&&detailReturned<0;
            if(OPEN.equals(role))return openReturned<0&&typeReturned<0&&queryReturned<0&&detailReturned<0;
            return false;
        }
        void requireAction(ActionDecision action){
            if(!matched())return;current();
            if("wait".equals(action.action)||"done".equals(action.action))return;
            need(inputsAvailable()&&!action.visualPoint()&&action.toolChildOrigin==null
                    &&("click".equals(action.action)||"type".equals(action.action)||"scroll".equals(action.action)),"FINITE_AX_ONLY");
            if("type".equals(action.action))need(request.query.equals(action.text),"LITERAL_QUERY_ONLY");
            if("scroll".equals(action.action))need("down".equals(action.direction)||"forward".equals(action.direction),"ACTUAL_FORWARD_SCROLL_ONLY");
        }
        Context prepare(JSONObject source,JSONObject fresh,ActionDecision action,String model,String attempt,
                        GeneralAppConfirmation approval,long now,long actionDeadline,
                        GeneralAppShoppingSkuRead sourceSku,GeneralAppShoppingSkuRead freshSku)throws Exception{
            if(!matched())return null;current();requireAction(action);
            need(approval==null&&id(model)&&uuid(attempt)&&!attempts.contains(attempt),"NO_APPROVAL_OR_REPLAY");
            Page a=observation(source,now,false),b=observation(fresh,now,true);
            String role=a.role(action.nodeId,action.action);
            need(role!=null&&historyAllows(role)&&role.equals(b.role(action.nodeId,action.action))
                    &&s(source,"graph_sha256").equals(s(fresh,"graph_sha256"))&&s(source,"window_set_sha256").equals(s(fresh,"window_set_sha256"))
                    &&a.json().toString().equals(b.json().toString())&&!s(source,"observation_id").equals(s(fresh,"observation_id"))
                    &&n(fresh,"started_elapsed_ms")>=n(source,"finished_elapsed_ms"),"SAME_COMPLETE_SOURCE_PREPARED_ROLE");
            need(actionDeadline>now&&actionDeadline<=deadline&&n(source,"started_elapsed_ms")>=lastReturned(),"AFTER_ORIGINAL_RETURN_AND_DEADLINE");
            if(REVEAL.equals(role))need(n(a.detail,"selector_top")<lastRevealTop,"OBSERVED_SELECTOR_PROGRESS_BEFORE_ANOTHER_SCROLL");
            if(CHECKOUT.equals(role)){
                need(sourceSku!=null&&freshSku!=null&&sourceSku.progress==this&&freshSku.progress==this
                        &&sourceSku.view.id.equals(s(source,"observation_id"))&&freshSku.view.id.equals(s(fresh,"observation_id"))
                        &&sourceSku.evidence().toString().equals(source.getJSONObject("shopping_sku_read").toString())
                        &&freshSku.evidence().toString().equals(fresh.getJSONObject("shopping_sku_read").toString())
                        &&freshSku.captureDeadline==actionDeadline
                        &&action.nodeId.equals(freshSku.selection().getString("checkout_node_id")),"LIVE_SOURCE_PREPARED_SKU_READS");
                sourceSku.sameSelection(freshSku);
            }else need(sourceSku==null&&freshSku==null,"NO_UNRELATED_SKU_READER");
            return new Context(this,source,fresh,action,model,attempt,role,b,actionDeadline,sourceSku,freshSku);
        }
        private long lastReturned(){return Math.max(Math.max(openReturned,typeReturned),Math.max(revealReturned,Math.max(checkoutReturned,Math.max(queryReturned,Math.max(detailReturned,skuReturned)))));}
        void claimWritten(Context c,JSONObject receipt)throws Exception{
            if(c==null)return;current();same(receipt);
            need(c.owner==this&&pending==null&&attempts.add(c.attempt)&&c.attempt.equals(s(receipt,"attempt_id"))
                    &&c.preparation.toString().equals(receipt.getJSONObject("shopping_preview_preparation").toString())
                    &&!bool(receipt,"dispatch_attempted")&&receipt.isNull("accepted"),"ORIGINAL_DURABLE_CLAIM");
            pending=c;
        }
        void entering(Context c,long now){
            if(c==null)return;current();
            need(pending==c&&c.finished&&!c.entered&&(!c.requiresSku()||c.finalSku!=null)
                    &&now>=c.finalFinished&&now<c.deadline&&now<deadline,"FINAL_CURRENT_READ_REQUIRED");
            c.entered=true;
        }
        void returned(Context c,JSONObject receipt)throws Exception{
            if(c==null)return;current();same(receipt);need(pending==c&&!c.returned,"ONE_RETURN");c.returned=true;
            long at=n(receipt,"finished_elapsed_ms");
            need(c.attempt.equals(s(receipt,"attempt_id"))&&c.modelRun.equals(s(receipt,"model_run_id"))&&at>=c.preparedFinished,"RETURN_SCOPE");
            boolean ok=c.entered&&bool(receipt,"dispatch_attempted")&&Boolean.TRUE.equals(receipt.opt("accepted"))&&!receipt.has("error");
            if(!ok){blocked=true;return;}
            accepted.put(new JSONObject().put("attempt_id",c.attempt).put("model_run_id",c.modelRun).put("role",c.role)
                    .put("source_observation_id",c.sourceId).put("prepared_observation_id",c.freshId).put("returned_elapsed_ms",at));
            if(OPEN.equals(c.role))openReturned=at;if(TYPE.equals(c.role))typeReturned=at;
            if(SEARCH.equals(c.role))queryReturned=at;if(DETAIL.equals(c.role))detailReturned=at;if(SKU.equals(c.role))skuReturned=at;
            if(REVEAL.equals(c.role)){revealReturned=at;reveals++;lastRevealTop=(int)n(c.page.detail,"selector_top");}
            if(CHECKOUT.equals(c.role)){checkoutReturned=at;selectedSku=c.finalSku.selection();}
            pending=null;
        }
        JSONObject inspect(JSONObject obs,long now,boolean cancelled)throws Exception{
            if(!matched())return new JSONObject().put("schema",SCHEMA).put("supported",false).put("verified",false);
            current();Page p=observation(obs,now,false);
            JSONObject second=null;
            if(!cancelled&&!blocked&&pending==null&&checkoutReturned>=0&&"CONFIRMATION_PREVIEW".equals(p.phase)){
                need(selectedSku!=null&&n(obs,"started_elapsed_ms")>=checkoutReturned
                        &&now-n(obs,"finished_elapsed_ms")<2500,"CURRENT_CONFIRMATION_AFTER_REAL_CHECKOUT_NAVIGATION");
                JSONObject values=p.detail.getJSONObject("displayed");
                need(s(selectedSku,"product").equals(s(values,"product"))
                        &&s(selectedSku,"selected_variant").equals(s(values,"selected_variant"))
                        &&n(selectedSku,"quantity")==n(values,"quantity")
                        &&s(selectedSku,"currency").equals(s(values,"currency"))
                        &&new BigDecimal(s(selectedSku,"unit_amount")).compareTo(new BigDecimal(s(values,"goods_total")))==0,
                        "CONFIRMATION_MATCHES_LIVE_SELECTED_SKU_AND_AMOUNT");
                JSONObject read=confirmationRead(obs,p);
                if(firstConfirmation==null)firstConfirmation=read;
                else if(!s(firstConfirmation,"observation_id").equals(s(read,"observation_id"))){
                    need(n(read,"started_elapsed_ms")>=n(firstConfirmation,"finished_elapsed_ms")
                            &&s(firstConfirmation,"graph_sha256").equals(s(read,"graph_sha256"))
                            &&s(firstConfirmation,"window_set_sha256").equals(s(read,"window_set_sha256"))
                            &&n(firstConfirmation,"window_id")==n(read,"window_id")
                            &&n(firstConfirmation,"task_id_android")==n(read,"task_id_android")
                            &&s(firstConfirmation,"task_token_id").equals(s(read,"task_token_id"))
                            &&firstConfirmation.getJSONObject("page").toString().equals(read.getJSONObject("page").toString()),
                            "SECOND_INDEPENDENT_UNCHANGED_CONFIRMATION");
                    second=read;
                }
            }
            boolean verified=second!=null;
            last=base().put("schema",SCHEMA).put("request",request.json()).put("current_observation_id",s(obs,"observation_id"))
                    .put("current_page",p.json()).put("accepted_navigation",new JSONArray(accepted.toString()))
                    .put("reason",cancelled?"original_task_cancelled":pending!=null||blocked?"claimed_navigation_not_known_complete_no_replay":
                            verified?"actual_selected_sku_and_two_current_confirmation_preview_reads":
                            firstConfirmation!=null?"confirmation_preview_waiting_second_read":
                            checkoutReturned>=0?"confirmation_navigation_returned_current_order_terms_still_require_independent_read":p.reason)
                    .put("blocked",blocked||pending!=null).put("verified",verified).put("order_created",false).put("order_submission_attempted",false)
                    .put("payment_verified",false).put("payment_execution_attempted",false).put("human_approval_observed",false)
                    .put("automatic_replay_allowed",false).put("model_report_is_proof",false).put("grants_action_authority",false)
                    .put("original_deadline_elapsed_ms",deadline).put("evaluated_elapsed_ms",now)
                    .put("completed_sku_selection",selectedSku==null?JSONObject.NULL:copy(selectedSku))
                    .put("first_confirmation_read",firstConfirmation==null?JSONObject.NULL:copy(firstConfirmation))
                    .put("second_confirmation_read",second==null?JSONObject.NULL:copy(second))
                    .put("order_ready",false).put("address_input_authorized",false)
                    .put("verification_scope","current_owned_confirmation_preview_only_no_order_or_payment");
            if(verified)last.put("display_summary","已到订单确认页并两次读回："+request.query+"，白色，1件，展示应付 CNY "
                    +p.detail.getJSONObject("displayed").getString("payable_total")
                    +"。页面显示需新增收货地址；未填写地址、未提交订单、未支付。");
            return copy(last);
        }
        private JSONObject confirmationRead(JSONObject obs,Page page)throws Exception{
            return new JSONObject().put("observation_id",s(obs,"observation_id")).put("graph_sha256",s(obs,"graph_sha256"))
                    .put("window_set_sha256",s(obs,"window_set_sha256")).put("window_id",n(obs,"window_id"))
                    .put("task_id_android",n(obs,"task_id_android")).put("task_token_id",s(obs.getJSONObject("window_after"),"task_token_id"))
                    .put("started_elapsed_ms",n(obs,"started_elapsed_ms")).put("finished_elapsed_ms",n(obs,"finished_elapsed_ms"))
                    .put("page",copy(page.detail));
        }
        JSONObject terminal(boolean goal)throws Exception{
            need(!matched()||!goal||last!=null&&bool(last,"verified"),"PREPARATION_REQUIRES_ITS_OWN_CURRENT_PROOF");
            return last==null?base().put("schema",SCHEMA).put("request",request.json()).put("verified",false):copy(last);
        }
        JSONObject base()throws Exception{return new JSONObject().put("supported",matched()).put("task_id",task).put("generation",generation)
                .put("owner_sha256",owner).put("authorization_sha256",authorization).put("target_sha256",target).put("display_id",display)
                .put("package",pkg).put("installation_version_code",version).put("installation_base_apk_sha256",apk).put("profile_serial",serial);}
        private void same(JSONObject v)throws Exception{
            need(task.equals(s(v,"task_id"))&&generation.equals(s(v,"generation"))&&owner.equals(s(v,"owner_sha256"))
                    &&authorization.equals(s(v,"authorization_sha256"))&&target.equals(s(v,"target_sha256"))&&display==n(v,"display_id"),"ORIGINAL_SCOPE");
        }
        private Page observation(JSONObject v,long now,boolean fresh)throws Exception{
            same(v);long start=n(v,"started_elapsed_ms"),end=n(v,"finished_elapsed_ms");
            need("hepta.general-app-observation.v1".equals(s(v,"schema"))&&bool(v,"complete")&&pkg.equals(s(v,"package"))
                    &&id(s(v,"observation_id"))&&hash(s(v,"graph_sha256"))&&start>=0&&end>=start&&now>=end&&now<deadline
                    &&(!fresh||now-end<2500&&now<deadline),"CURRENT_COMPLETE_OBSERVATION");
            GeneralAppWindowSet w=GeneralAppWindowSet.checked(v.getJSONArray("window_set"),display,pkg);
            need(w.selectedId==n(v,"window_id")&&w.task==n(v,"task_id_android")&&w.sha256.equals(s(v,"window_set_sha256"))
                    &&sha(w.canonical+"\n"+v.getJSONArray("nodes").toString()).equals(s(v,"graph_sha256")),"ACTUAL_COMPLETE_GRAPH");
            return page(v.getJSONArray("nodes"),(int)n(v,"window_id"));
        }
    }

    static final class Context {
        final Progress owner;final String modelRun,attempt,sourceId,freshId,graph,windows,nodeId,role,actionSha;
        final int window,task;final long deadline,preparedFinished;final Page page;final JSONObject preparation;
        final GeneralAppShoppingSkuRead sourceSku,preparedSku;private GeneralAppShoppingSkuRead finalSku;
        boolean finished,entered,returned;long finalFinished=-1;
        Context(Progress p,JSONObject source,JSONObject fresh,ActionDecision action,String model,String attempt,String role,Page page,long deadline,
                GeneralAppShoppingSkuRead sourceSku,GeneralAppShoppingSkuRead preparedSku)throws Exception{
            this.sourceSku=sourceSku;this.preparedSku=preparedSku;
            owner=p;modelRun=model;this.attempt=attempt;this.role=role;this.page=page;this.deadline=deadline;
            sourceId=s(source,"observation_id");freshId=s(fresh,"observation_id");graph=s(fresh,"graph_sha256");
            windows=s(fresh,"window_set_sha256");nodeId=action.nodeId;window=(int)n(fresh,"window_id");task=(int)n(fresh,"task_id_android");
            preparedFinished=n(fresh,"finished_elapsed_ms");actionSha=GeneralAppConfirmation.actionHash(action);
            preparation=preparationEvidence(p,source,fresh,action,model,attempt,role,page,deadline,
                    requiresSku()?sourceSku.evidence():null,requiresSku()?preparedSku.evidence():null);
        }
        /** A wire projection only; this constructs no live reader or Context. */
        static JSONObject preparationEvidence(Progress p,JSONObject source,JSONObject fresh,ActionDecision action,
                String model,String attempt,String role,Page page,long deadline,JSONObject sourceSku,JSONObject preparedSku)throws Exception{
            JSONObject out=p.base().put("schema",PREPARATION).put("request",p.request.json()).put("role",role)
                    .put("attempt_id",attempt).put("model_run_id",model).put("action_sha256",GeneralAppConfirmation.actionHash(action))
                    .put("source_observation_id",s(source,"observation_id")).put("prepared_observation_id",s(fresh,"observation_id")).put("node_id",action.nodeId)
                    .put("source_graph_sha256",s(source,"graph_sha256")).put("prepared_graph_sha256",s(fresh,"graph_sha256"))
                    .put("window_set_sha256",s(fresh,"window_set_sha256")).put("window_id",n(fresh,"window_id")).put("task_id_android",n(fresh,"task_id_android"))
                    .put("prepared_page",page.json()).put("prepared_finished_elapsed_ms",n(fresh,"finished_elapsed_ms"))
                    .put("original_action_deadline_elapsed_ms",deadline).put("order_submission_authorized",false)
                    .put("payment_authorized",false).put("grants_action_authority",false);
            if(CHECKOUT.equals(role)){need(sourceSku!=null&&preparedSku!=null,"SKU_PROJECTION_REQUIRES_ACTUAL_CALLER_READS");
                out.put("source_sku_read",sourceSku).put("prepared_sku_read",preparedSku);}
            else need(sourceSku==null&&preparedSku==null,"NO_UNRELATED_SKU_PROJECTION");
            return out;
        }
        boolean requiresSku(){return CHECKOUT.equals(role);}
        void recordFinalSku(GeneralAppShoppingSkuRead read,JSONObject input,long now)throws Exception{
            owner.current();need(owner.pending==this&&requiresSku()&&finished&&!entered&&finalSku==null
                    &&read!=null&&read.progress==owner&&read.view==preparedSku.view&&read.captureDeadline==deadline
                    &&now>=finalFinished&&now<deadline&&nodeId.equals(read.selection().getString("checkout_node_id")),"FINAL_SKU_BEFORE_ONE_INPUT");
            preparedSku.sameFinal(read);finalSku=read;finalFinished=now;
            appendFinalSkuEvidence(input,read.evidence(),now);
        }
        static void appendFinalSkuEvidence(JSONObject input,JSONObject evidence,long now)throws Exception{
            input.put("final_sku_read",evidence).put("finished_elapsed_ms",now);
        }
        JSONObject finish(JSONArray nodes,String graph,JSONArray windows,String windowsSha,int display,int window,int task,String selected,long now)throws Exception{
            owner.current();need(owner.pending==this&&!finished&&now>=preparedFinished&&now<deadline&&now<owner.deadline,"ORIGINAL_FINAL_DEADLINE");
            GeneralAppWindowSet set=GeneralAppWindowSet.checked(windows,owner.display,owner.pkg);
            need(display==owner.display&&window==this.window&&task==this.task&&set.selectedId==window&&set.task==task
                    &&set.sha256.equals(windowsSha)&&this.windows.equals(windowsSha)&&this.graph.equals(graph)
                    &&sha(set.canonical+"\n"+nodes.toString()).equals(graph)&&nodeId.equals(selected),"FINAL_COMPLETE_GRAPH_AND_TARGET");
            Page finalPage=Page.inspect(owner.request,nodes,window);
            need(page.json().toString().equals(finalPage.json().toString())&&nodeId.equals(finalPage.roles.get(role)),"FINAL_ROLE_CHANGED");
            finished=true;finalFinished=now;
            return inputEvidence(owner,attempt,modelRun,role,sourceId,freshId,nodeId,this.graph,graph,windowsSha,window,task,finalPage,now,deadline);
        }
        /** Pure serialization follows the live final-read checks above. */
        static JSONObject inputEvidence(Progress owner,String attempt,String modelRun,String role,String sourceId,String freshId,
                String nodeId,String preparedGraph,String graph,String windowsSha,int window,int task,Page finalPage,long now,long deadline)throws Exception{
            return owner.base().put("schema",INPUT).put("attempt_id",attempt).put("model_run_id",modelRun).put("role",role)
                    .put("source_observation_id",sourceId).put("prepared_observation_id",freshId).put("node_id",nodeId)
                    .put("prepared_graph_sha256",preparedGraph).put("final_graph_sha256",graph).put("window_set_sha256",windowsSha)
                    .put("window_id",window).put("task_id_android",task).put("final_page",finalPage.json()).put("finished_elapsed_ms",now)
                    .put("original_action_deadline_elapsed_ms",deadline).put("order_submission_authorized",false)
                    .put("payment_authorized",false).put("grants_action_authority",false);
        }
    }

    static boolean continueUnverifiedSuccess(String action,String status,JSONObject proof){
        return "done".equals(action)&&"success".equals(status)&&proof!=null&&SCHEMA.equals(proof.opt("schema"))
                &&Boolean.TRUE.equals(proof.opt("supported"))&&!Boolean.TRUE.equals(proof.opt("verified"));
    }
    static JSONObject prompt(JSONObject proof)throws Exception{
        if(proof==null||!proof.optBoolean("supported"))return new JSONObject();
        return new JSONObject().put("schema",SCHEMA).put("request",proof.getJSONObject("request")).put("current_page",proof.getJSONObject("current_page"))
                .put("reason",proof.getString("reason")).put("preview_verified",proof.getBoolean("verified"))
                .put("must_not_claim_order_ready",true).put("checkout_navigation_requires_current_live_sku_read",true)
                .put("payable_is_read_on_confirmation_not_inferred",true).put("no_input_after_confirmation_navigation",true)
                .put("address_or_submit_or_payment_not_authorized",true).put("final_submit_requires_separate_current_human_confirmation",true);
    }
    private static boolean literal(String s,int limit){
        if(s==null||s.isEmpty()||s.length()>limit||!s.equals(s.trim()))return false;
        for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c<32||c==127)return false;
            if(Character.isHighSurrogate(c)){if(++i>=s.length()||!Character.isLowSurrogate(s.charAt(i)))return false;}
            else if(Character.isLowSurrogate(c))return false;}return true;
    }
    private static BigDecimal money(String s){need(s!=null&&s.matches("(?:0|[1-9][0-9]{0,6})(?:\\.[0-9]{1,2})?"),"MONEY");return new BigDecimal(s).setScale(2,java.math.RoundingMode.UNNECESSARY);}
    static String sha(String s){return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
    static Object nullable(Object s){return s==null?JSONObject.NULL:s;}
    static JSONObject copy(JSONObject o)throws Exception{return new JSONObject(o.toString());}
    static String s(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof String,"STRING_"+k);return (String)v;}
    static long n(JSONObject o,String k)throws Exception{return integer(o.get(k));}
    static long integer(Object v){need(v instanceof Integer||v instanceof Long,"INTEGER");return ((Number)v).longValue();}
    static boolean bool(JSONObject o,String k)throws Exception{Object v=o.get(k);need(v instanceof Boolean,"BOOLEAN_"+k);return Boolean.TRUE.equals(v);}
    static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    static void need(boolean yes,String code){if(!yes)throw new IllegalArgumentException("GENERAL_SHOPPING_PREVIEW_"+code);}
}
