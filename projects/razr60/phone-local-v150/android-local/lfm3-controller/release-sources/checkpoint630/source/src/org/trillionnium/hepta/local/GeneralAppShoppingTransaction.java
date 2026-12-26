package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Order postconditions around the original General click/CONFIRM/claim.
 * No input, model, network, payment, credential, preference or cleanup API.
 * Page facts and this OWNER record cannot manufacture a human approval. */
final class GeneralAppShoppingTransaction {
    static final String SCHEMA="hepta.general-shopping-transaction.v1";
    static final String REQUEST_SCHEMA="hepta.general-shopping-request.v1";
    static final String TERMS_SCHEMA="hepta.general-shopping-terms.v1";
    static final String PREPARATION_SCHEMA="hepta.general-shopping-preparation.v1";
    static final String INPUT_SCHEMA="hepta.general-shopping-input-context.v1";
    static final String PACKAGE="com.xiaomi.shop";
    private static final String[] TERM_KEYS={"merchant","product","sku","specification","quantity","currency","displayed_total"};
    private GeneralAppShoppingTransaction(){}
    static final class Request {
        private static final Pattern FULL=Pattern.compile(
                "(?:请)?在小米商城准备订单[，,]商家「([^「」\\r\\n]{1,128})」[，,]商品「([^「」\\r\\n]{1,256})」"
                +"[，,]SKU「([^「」\\r\\n]{1,128})」[，,]规格「([^「」\\r\\n]{1,256})」"
                +"[，,]数量([1-9][0-9]?)件[，,]币种CNY[，,]总额不超过([0-9]{1,7}(?:\\.[0-9]{1,2})?)元"
                +"[，,]逐项核对后等待我确认提交订单[，,]不支付[。.]?");
        final String ownerSha,merchant,product,sku,specification,currency;
        final int quantity;final BigDecimal maximum;final boolean matched,valid;
        private Request(String owner,String merchant,String product,String sku,String specification,int quantity,BigDecimal maximum,boolean matched){
            ownerSha=sha(owner);this.merchant=merchant;this.product=product;this.sku=sku;
            this.specification=specification;this.quantity=quantity;this.maximum=maximum;currency="CNY";
            this.matched=matched;valid=merchant!=null;
        }
        static Request parse(String owner){
            need(owner!=null&&owner.length()<=8192,"SHOPPING_OWNER_BOUND");Matcher m=FULL.matcher(owner);
            if(m.matches()){
                for(int i=1;i<=4;i++)need(text(m.group(i),i==2||i==4?256:128),"SHOPPING_OWNER_LITERAL");
                BigDecimal cap=money(m.group(6));need(cap.signum()>0&&cap.compareTo(new BigDecimal("999999.99"))<=0,"SHOPPING_OWNER_AMOUNT_BOUND");
                return new Request(owner,m.group(1),m.group(2),m.group(3),m.group(4),Integer.parseInt(m.group(5)),cap,true);
            }
            // Existing ProductRequest and old Native preview are separate domains.
            return new Request(owner,null,null,null,null,0,null,owner.matches("(?s)(?:请)?在小米商城准备订单.*"));
        }
        JSONObject json()throws Exception{
            JSONObject out=new JSONObject().put("schema",REQUEST_SCHEMA).put("owner_sha256",ownerSha)
                    .put("matched",matched).put("complete",valid).put("package",PACKAGE)
                    .put("requires_exact_human_confirmation",true).put("payment_allowed",false).put("grants_action_authority",false);
            if(valid)out.put("merchant",merchant).put("product",product).put("sku",sku).put("specification",specification)
                    .put("quantity",quantity).put("currency",currency).put("maximum_total",maximum.toPlainString());return out;
        }
    }
    static final class Field {
        final String label,value,labelId,valueId,labelPath,valuePath;
        Field(String label,String value,JSONObject a,JSONObject b)throws Exception{
            need(text(value,256),"SHOPPING_CURRENT_FIELD_VALUE");this.label=label;this.value=value;
            labelId=s(a,"id");valueId=s(b,"id");labelPath=s(a,"path");valuePath=s(b,"path");
        }
        JSONObject json()throws Exception{return new JSONObject().put("label",label).put("value",value)
                .put("label_node_id",labelId).put("value_node_id",valueId).put("label_path",labelPath).put("value_path",valuePath);}
    }
    static final class Terms {
        final String merchant,product,sku,specification,currency;final int quantity;final BigDecimal total;
        Terms(Map<String,Field> source)throws Exception{
            need(source.keySet().containsAll(java.util.Arrays.asList(TERM_KEYS)),"SHOPPING_ORDER_FIELDS_INCOMPLETE");
            merchant=source.get("merchant").value;product=source.get("product").value;sku=source.get("sku").value;
            specification=source.get("specification").value;currency=source.get("currency").value;String q=source.get("quantity").value;
            need(q.matches("[1-9][0-9]?"),"SHOPPING_QUANTITY_EXPLICIT_INTEGER");quantity=Integer.parseInt(q);
            need("CNY".equals(currency),"SHOPPING_CURRENCY_EXPLICIT_CNY");
            total=money(source.get("displayed_total").value);need(total.signum()>0,"SHOPPING_TOTAL_POSITIVE");
        }
        boolean matches(Request r){return r.valid&&merchant.equals(r.merchant)&&product.equals(r.product)&&sku.equals(r.sku)
                &&specification.equals(r.specification)&&quantity==r.quantity&&currency.equals(r.currency)&&total.compareTo(r.maximum)<=0;}
        JSONObject json()throws Exception{return new JSONObject().put("schema",TERMS_SCHEMA).put("merchant",merchant)
                .put("product",product).put("sku",sku).put("specification",specification).put("quantity",quantity)
                .put("currency",currency).put("displayed_total",total.toPlainString());}
        String digest(){StringBuilder b=new StringBuilder();for(String v:new String[]{TERMS_SCHEMA,merchant,product,sku,specification,Integer.toString(quantity),currency,total.toPlainString()})
                b.append(v.getBytes(StandardCharsets.UTF_8).length).append(':').append(v).append('\n');return sha(b.toString());}
    }

    /** Only explicit visible labeled rows in the complete owned graph count.
     * Unlabeled, duplicate or incomplete pages are unready. This parser is not
     * a claim that any particular unobserved Xiaomi page exposes all fields. */
    static final class Page {
        final String phase,reason,headingId,submitId,submitPath,orderId,status;
        final Terms terms;final JSONObject fields;final Set<String> seenOrderIds;
        private Page(String phase,String reason,String headingId,String submitId,String submitPath,
                String orderId,String status,Terms terms,JSONObject fields,Set<String> seen){
            this.phase=phase;this.reason=reason;this.headingId=headingId;this.submitId=submitId;this.submitPath=submitPath;
            this.orderId=orderId;this.status=status;this.terms=terms;this.fields=fields;seenOrderIds=seen;
        }
        static Page inspect(JSONArray nodes,int window)throws Exception{
            Map<String,JSONObject> all=tree(nodes,window);Map<String,Field> found=new LinkedHashMap<>();
            List<String> checkout=new ArrayList<>(),results=new ArrayList<>(),submits=new ArrayList<>();
            Set<String> seen=new LinkedHashSet<>();String problem=null;
            for(JSONObject row:all.values()){
                if(!readable(row))continue;String label=visibleText(row);
                if(yes(row,"heading")&&!yes(row,"clickable")&&(label.equals("确认订单")||label.equals("订单确认")))checkout.add(s(row,"id"));
                if(yes(row,"heading")&&!yes(row,"clickable")&&(label.equals("订单详情")||label.equals("订单提交成功")))results.add(s(row,"id"));
                if(submitLabel(label)&&yes(row,"clickable")&&yes(row,"enabled")&&hasAction(row,16))submits.add(s(row,"id"));
                if(label.matches(".*(?:请(?:先)?添加收货地址|请选择收货地址|缺少收货地址|重新登录|请先登录|风险验证|验证码).*"))
                    problem="checkout_requires_missing_information_or_authentication";
                if(label.matches(".*(?:免密|自动付款|自动支付|自动扣款|先用后付|分期付款|分期支付|信用支付).*"))
                    problem="checkout_automatic_or_credit_payment_not_supported";
                String key=fieldKey(label);JSONObject valueRow=null;String value=null;
                if(key!=null){
                    String parent=s(row,"parent");List<JSONObject> siblings=new ArrayList<>();
                    if(!parent.isEmpty())for(JSONObject candidate:all.values())
                        if(parent.equals(s(candidate,"parent"))&&readable(candidate)&&!visibleText(candidate).isEmpty())siblings.add(candidate);
                    if(siblings.size()==2)for(JSONObject candidate:siblings)if(candidate!=row){valueRow=candidate;value=visibleText(candidate);}
                }else{
                    int colon=label.indexOf('：');if(colon<0)colon=label.indexOf(':');
                    if(colon>0){key=fieldKey(label.substring(0,colon));if(key!=null){value=label.substring(colon+1);valueRow=row;}}
                }
                if(key==null)continue;
                if(valueRow==null||value==null||!text(value,256)){problem="explicit_field_row_missing_or_ambiguous";continue;}
                if(found.put(key,new Field(label,value,row,valueRow))!=null)problem="duplicate_explicit_order_field";
                if("order_id".equals(key)&&orderId(value))seen.add(value);
            }
            JSONObject raw=new JSONObject();for(Map.Entry<String,Field> e:found.entrySet())raw.put(e.getKey(),e.getValue().json());
            String phase=checkout.size()==1&&results.isEmpty()?"CHECKOUT":results.size()==1&&checkout.isEmpty()?"ORDER_RESULT":"OTHER";
            if(checkout.size()>1||results.size()>1||!checkout.isEmpty()&&!results.isEmpty())problem="ambiguous_order_page_heading";
            Terms terms=null;try{terms=new Terms(found);}catch(IllegalArgumentException invalid){if(problem==null)problem=invalid.getMessage();}
            String submit=submits.size()==1?submits.get(0):null;
            if("CHECKOUT".equals(phase)&&(submit==null||found.containsKey("order_id")||found.containsKey("order_status")))problem="checkout_commit_target_or_existing_order_ambiguous";
            String order=found.containsKey("order_id")?found.get("order_id").value:null;
            String status=found.containsKey("order_status")?found.get("order_status").value:null;
            if("ORDER_RESULT".equals(phase)&&(!submits.isEmpty()||!orderId(order)||!unpaidStatus(status)))problem="order_result_identity_or_unpaid_status_missing";
            if("CHECKOUT".equals(phase)){
                String blocked=checkoutRefusal(all,found,checkout.get(0),submit);
                if(blocked!=null)problem=blocked;
            }
            if("ORDER_RESULT".equals(phase)){
                if(collectionAncestor(all,results.get(0)))problem="order_result_is_in_collection_or_history";
                for(Field field:found.values())if(collectionAncestor(all,field.labelId)||collectionAncestor(all,field.valueId))
                    problem="order_result_is_in_collection_or_history";
            }
            if("OTHER".equals(phase)&&problem==null)problem="complete_checkout_or_order_result_not_observed";
            if(problem!=null)terms=null;
            return new Page(phase,problem==null?"complete_explicit_order_fields":problem,
                    "CHECKOUT".equals(phase)?checkout.get(0):"ORDER_RESULT".equals(phase)?results.get(0):null,
                    submit,submit==null?null:s(all.get(submit),"path"),order,status,terms,raw,seen);
        }
        boolean ready(Request r){return "CHECKOUT".equals(phase)&&terms!=null&&terms.matches(r)&&submitId!=null;}
        JSONObject json()throws Exception{return new JSONObject().put("phase",phase).put("reason",reason)
                .put("heading_node_id",nullable(headingId)).put("submit_node_id",nullable(submitId)).put("submit_path",nullable(submitPath))
                .put("terms",terms==null?JSONObject.NULL:terms.json()).put("fields",copy(fields))
                .put("order_id",nullable(orderId)).put("order_status",nullable(status));}
    }
    /** No agreement or option is accepted by the order request. Even a hidden
     * AX condition is unresolved metadata, never evidence of reviewed consent.
     * Literal order-field data is not promoted into an instruction. */
    private static String checkoutRefusal(Map<String,JSONObject> all,Map<String,Field> fields,
            String heading,String submit)throws Exception{
        if(collectionAncestor(all,heading)||submit!=null&&collectionAncestor(all,submit))
            return "checkout_is_in_collection_or_history";
        Set<String> literalNodes=new LinkedHashSet<>();
        for(Field field:fields.values()){
            if(collectionAncestor(all,field.labelId)||collectionAncestor(all,field.valueId))
                return "checkout_is_in_collection_or_history";
            literalNodes.add(field.labelId);literalNodes.add(field.valueId);
        }
        for(JSONObject row:all.values()){
            if(readable(row)&&yes(row,"heading")&&visibleText(row).matches("(?:历史订单|我的订单|订单列表|全部订单|历史记录)"))
                return "checkout_is_in_collection_or_history";
            if(yes(row,"checkable")||yes(row,"checked"))
                return "checkout_unresolved_checkable_control";
            if(!literalNodes.contains(s(row,"id"))
                    &&(agreementCondition(s(row,"text"))||agreementCondition(s(row,"description"))||agreementCondition(s(row,"hint"))))
                return "checkout_agreement_requires_explicit_review";
        }
        return null;
    }
    private static boolean agreementCondition(String value){
        return value!=null&&value.toLowerCase(java.util.Locale.ROOT).matches(
                "(?s).*(?:协议|条款|服务规则|购买须知|隐私政策|同意|授权|签署|\\b(?:agreement|terms|consent|agree|agreed|accept|accepted|acceptance|authorization|authorisation|contract)\\b|privacy\\s+policy).*");
    }
    private static String fieldKey(String label){
        if(label.equals("商家")||label.equals("店铺"))return "merchant";
        if(label.equals("商品")||label.equals("商品名称"))return "product";
        if(label.equals("SKU")||label.equals("商品SKU"))return "sku";
        if(label.equals("规格")||label.equals("商品规格"))return "specification";
        if(label.equals("数量")||label.equals("购买数量"))return "quantity";
        if(label.equals("币种"))return "currency";
        if(label.equals("展示总额")||label.equals("应付总额")||label.equals("应付金额")||label.equals("订单总额"))return "displayed_total";
        if(label.equals("订单号")||label.equals("订单编号"))return "order_id";
        if(label.equals("订单状态"))return "order_status";return null;
    }
    static boolean submitLabel(String s){return "提交订单".equals(s)||"确认下单".equals(s);}
    static boolean paymentOrCart(String s){return s!=null&&s.toLowerCase(java.util.Locale.ROOT).matches("(?s).*(?:支付|付款|免密|银行卡|购物车|购物袋|加购|payment|pay now|cart|add to bag).*");}
    private static boolean orderId(String s){return s!=null&&s.matches("[A-Za-z0-9][A-Za-z0-9-]{5,63}");}
    private static boolean unpaidStatus(String s){return "待付款".equals(s)||"等待支付".equals(s)||"待支付".equals(s);}
    private static boolean collectionAncestor(Map<String,JSONObject> all,String id)throws Exception{
        JSONObject node=all.get(id);int count=0;
        while(node!=null){need(++count<=512,"SHOPPING_COMPLETE_PARENT_CHAIN");if(yes(node,"collection"))return true;
            String parent=s(node,"parent");node=parent.isEmpty()?null:all.get(parent);}
        return false;
    }
    private static boolean readable(JSONObject n)throws Exception{return yes(n,"visible")&&!yes(n,"password")&&!yes(n,"editable")&&!yes(n,"showing_hint_text");}
    private static String visibleText(JSONObject n)throws Exception{String t=s(n,"text"),d=s(n,"description");if(!t.isEmpty()&&!d.isEmpty()&&!t.equals(d))return "";return !t.isEmpty()?t:d;}
    private static boolean hasAction(JSONObject n,int wanted)throws Exception{JSONArray a=n.getJSONArray("actions");for(int i=0;i<a.length();i++)if(integer(a.get(i),"SHOPPING_NODE_ACTION")==wanted)return true;return false;}
    private static Map<String,JSONObject> tree(JSONArray nodes,int window)throws Exception{
        need(nodes!=null&&nodes.length()>0&&nodes.length()<=512,"SHOPPING_COMPLETE_NODES");
        Map<String,JSONObject> out=new LinkedHashMap<>();Set<String> paths=new LinkedHashSet<>();
        for(int i=0;i<nodes.length();i++){
            JSONObject n=nodes.getJSONObject(i);String id=s(n,"id"),path=s(n,"path");
            need(id.matches("n[1-9][0-9]{0,4}")&&path.matches("0(?:/(?:0|[1-9][0-9]{0,2}))*")&&paths.add(path)
                    &&out.put(id,n)==null&&n(n,"window")==window,"SHOPPING_NODE_SCOPE");
            need(n(n,"children")>=0&&n(n,"children")<=512,"SHOPPING_NODE_CHILDREN");
            for(String k:new String[]{"visible","enabled","clickable","editable","password","showing_hint_text","heading","collection"})yes(n,k);
            for(String k:new String[]{"text","description","hint","parent","resource","class"})s(n,k);
            JSONArray b=n.getJSONArray("bounds");need(b.length()==4,"SHOPPING_NODE_BOUNDS");
            long l=integer(b.get(0),"SHOPPING_BOUNDS"),t=integer(b.get(1),"SHOPPING_BOUNDS"),r=integer(b.get(2),"SHOPPING_BOUNDS"),bottom=integer(b.get(3),"SHOPPING_BOUNDS");
            need(!yes(n,"visible")||l>=0&&t>=0&&r>l&&bottom>t,"SHOPPING_VISIBLE_NODE_BOUNDS");
        }
        int roots=0;for(JSONObject n:out.values()){
            String p=s(n,"parent"),path=s(n,"path");
            if(p.isEmpty()){need(path.equals("0"),"SHOPPING_ROOT_PATH");roots++;}
            else{JSONObject parent=out.get(p);need(parent!=null&&path.startsWith(s(parent,"path")+"/"),"SHOPPING_PARENT_PATH");
                String suffix=path.substring(s(parent,"path").length()+1);need(suffix.matches("0|[1-9][0-9]{0,2}")&&Integer.parseInt(suffix)<n(parent,"children"),"SHOPPING_CHILD_INDEX");}
            int count=0;for(JSONObject child:out.values())if(s(n,"id").equals(s(child,"parent")))count++;
            need(count==n(n,"children"),"SHOPPING_COMPLETE_CHILD_COUNT");
        }
        need(roots==1,"SHOPPING_ONE_ROOT");return out;
    }

    private static Object nullable(String s){return s==null?JSONObject.NULL:s;}
    private static JSONObject copy(JSONObject j)throws Exception{return new JSONObject(j.toString());}
    private static boolean text(String s,int max){
        if(s==null||s.isEmpty()||s.length()>max||!s.equals(s.trim()))return false;
        for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c<0x20||c==0x7f)return false;
            if(Character.isHighSurrogate(c)){if(++i>=s.length()||!Character.isLowSurrogate(s.charAt(i)))return false;}
            else if(Character.isLowSurrogate(c))return false;}return true;
    }
    private static BigDecimal money(String value){
        need(value!=null&&value.matches("(?:0|[1-9][0-9]{0,6})(?:\\.[0-9]{1,2})?"),"SHOPPING_EXPLICIT_DECIMAL_AMOUNT");
        return new BigDecimal(value).setScale(2,java.math.RoundingMode.UNNECESSARY);
    }
    private static String sha(String value){need(value!=null,"SHOPPING_HASH_INPUT");return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static String s(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof String,"SHOPPING_STRING_"+k);return (String)v;}
    private static long integer(Object v,String code){need(v instanceof Integer||v instanceof Long,code);return ((Number)v).longValue();}
    private static long n(JSONObject j,String k)throws Exception{return integer(j.get(k),"SHOPPING_INTEGER_"+k);}
    private static boolean yes(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof Boolean,"SHOPPING_BOOLEAN_"+k);return Boolean.TRUE.equals(v);}
    private static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}

    static final class Progress {
        final String task,owner;final Request request;
        private String generation,authorization,target,pkg,state,reason;
        private int display;private long deadline;private Thread thread;
        private Context claimed;private boolean platformEntered,dispatchReturned,accepted;
        private long returnedAt=-1;private JSONObject firstResult,lastProof;
        private final Set<String> priorOrderIds=new LinkedHashSet<>();
        Progress(String task,String originalOwner,String ownerSha){
            need(id(task)&&hash(ownerSha)&&ownerSha.equals(sha(originalOwner)),"SHOPPING_ORIGINAL_OWNER");
            this.task=task;owner=ownerSha;request=Request.parse(originalOwner);
            state=!request.matched?"UNMATCHED":request.valid?"PREPARING":"REQUEST_INCOMPLETE";
            reason=request.valid?"complete_order_page_required":"complete_literal_order_owner_required";
        }
        boolean matched(){return request.matched;}
        boolean inputsAvailable(){return !matched()||request.valid&&PACKAGE.equals(pkg)&&claimed==null;}
        void bind(String pkg,String generation,String authorization,String target,int user,int display,long deadline){
            need(this.generation==null&&pkg!=null&&!pkg.isEmpty()&&uuid(generation)&&hash(authorization)&&hash(target)
                    &&user==10&&display>1&&deadline>0,"SHOPPING_SCOPE_BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;this.display=display;
            this.deadline=deadline;thread=Thread.currentThread();
        }
        private void currentThread(){need(thread==Thread.currentThread()&&generation!=null,"SHOPPING_ORIGINAL_THREAD");}
        Page page(JSONArray nodes,int window)throws Exception{
            if(!matched())return null;currentThread();return PACKAGE.equals(pkg)?Page.inspect(nodes,window):null;
        }
        GeneralAppActionPolicy.Verdict policy(Page page,String action,String node,String label,String hint,String resource,GeneralAppActionPolicy.Verdict ordinary){
            if(!matched())return ordinary;currentThread();
            if(ordinary==GeneralAppActionPolicy.Verdict.DENY||!request.valid||!PACKAGE.equals(pkg)||claimed!=null)
                return GeneralAppActionPolicy.Verdict.DENY;
            String detail=label+" "+hint+" "+resource;
            if(paymentOrCart(detail))return GeneralAppActionPolicy.Verdict.DENY;
            if("type".equals(action))return detail.matches("(?is).*(?:搜索|查找|search).*")?ordinary:GeneralAppActionPolicy.Verdict.DENY;
            if(!"click".equals(action))return ordinary;
            if(submitLabel(label))return page!=null&&page.ready(request)&&node.equals(page.submitId)?
                    GeneralAppActionPolicy.Verdict.CONFIRM:GeneralAppActionPolicy.Verdict.DENY;
            // Unsupported transaction/navigation semantics are not inferred from
            // a button label. The old Native preview keeps its separate adapter.
            if(detail.matches("(?is).*(?:购买|结算|下单|提交|确认订单|确认|确定|订购|buy|purchase|checkout|place.order|submit|confirm).*")
                    ||page!=null&&"CHECKOUT".equals(page.phase))return GeneralAppActionPolicy.Verdict.DENY;
            // Only the recognized complete-order submit may reach CONFIRM in
            // this typed domain. Unknown "continue/done" buttons cannot bypass
            // missing order elements merely by obtaining a generic approval.
            return ordinary==GeneralAppActionPolicy.Verdict.CONFIRM?GeneralAppActionPolicy.Verdict.DENY:ordinary;
        }
        void requireAction(ActionDecision action){
            if(!matched())return;currentThread();
            if("wait".equals(action.action)||"done".equals(action.action))return;
            need(request.valid&&PACKAGE.equals(pkg),"SHOPPING_COMPLETE_OWNER_AND_TARGET_REQUIRED");
            need(claimed==null,"SHOPPING_SUBMISSION_OUTCOME_UNKNOWN_NO_INPUT_REPLAY");
            need(!action.visualPoint(),"SHOPPING_AX_ORDER_FIELDS_REQUIRED");
            if("type".equals(action.action))need(request.product.equals(action.text)||request.sku.equals(action.text),"SHOPPING_SEARCH_TEXT_DIFFERS_FROM_OWNER");
        }
        String review(JSONObject source,ActionDecision action,long now)throws Exception{
            if(!matched()||!"click".equals(action.action)||!submitLabel(action.nodeLabel))return "";
            currentThread();Page p=observation(source,now,false);
            need(claimed==null&&p.ready(request)&&p.submitId.equals(action.nodeId),"SHOPPING_COMPLETE_ORDER_TERMS_REQUIRED");
            state="AWAITING_EXACT_CONFIRMATION";reason="one_current_order_action_requires_human_confirmation";
            return "\n\n【本次订单逐项核对】\n商家："+JSONObject.quote(p.terms.merchant)+"\n商品："+JSONObject.quote(p.terms.product)
                    +"\nSKU："+JSONObject.quote(p.terms.sku)+"\n规格："+JSONObject.quote(p.terms.specification)
                    +"\n数量："+p.terms.quantity+"\n币种："+p.terms.currency+"\n当前展示总额："+p.terms.total.toPlainString()
                    +"\n你给定的总额上限："+request.maximum.toPlainString()
                    +"\n这一次确认仅对应当前图中的提交订单动作，不授权支付、加购或另一次提交。金额或任一要素变化须重新确认。"
                    +"提交后结果未知时停止输入，不会自动再提交；只有新的订单号和未付款状态被独立回读，才记录订单创建。";
        }
        Context prepare(JSONObject source,JSONObject fresh,ActionDecision action,String modelRun,String attempt,
                GeneralAppConfirmation approval,long now,long actionDeadline)throws Exception{
            if(!matched()||!"click".equals(action.action)||!submitLabel(action.nodeLabel))return null;
            currentThread();need(claimed==null&&request.valid&&id(modelRun)&&uuid(attempt),"SHOPPING_ONE_ORIGINAL_SUBMISSION");
            Page a=observation(source,now,false),b=observation(fresh,now,true);
            need(a.ready(request)&&b.ready(request)&&action.nodeId.equals(a.submitId)&&a.submitId.equals(b.submitId)
                    &&a.submitPath.equals(b.submitPath)&&a.terms.digest().equals(b.terms.digest())
                    &&s(source,"graph_sha256").equals(s(fresh,"graph_sha256"))
                    &&n(source,"window_id")==n(fresh,"window_id")&&n(source,"task_id_android")==n(fresh,"task_id_android"),"SHOPPING_SOURCE_PREPARED_ORDER_CHANGED");
            need(actionDeadline>now&&actionDeadline<=deadline&&approval!=null&&approval.state()==GeneralAppConfirmation.State.APPROVED
                    &&approval.deadline>now&&approval.deadline<=deadline,"SHOPPING_ACTUAL_HUMAN_APPROVAL_REQUIRED");
            need(approval.task.equals(task)&&approval.generation.equals(generation)&&approval.target.equals(target)
                    &&approval.observation.equals(s(source,"observation_id"))&&approval.graph.equals(s(source,"graph_sha256"))
                    &&approval.window.equals(GeneralAppWindowSet.checked(source.getJSONArray("window_set"),display,pkg).canonical)
                    &&approval.modelRun.equals(modelRun)&&approval.actionSha256.equals(GeneralAppConfirmation.actionHash(action)),"SHOPPING_APPROVAL_BINDING");
            priorOrderIds.addAll(a.seenOrderIds);priorOrderIds.addAll(b.seenOrderIds);
            return new Context(this,source,fresh,a,b,action,modelRun,attempt,approval,actionDeadline);
        }
        void claimWritten(Context c,JSONObject receipt)throws Exception{
            if(c==null)return;currentThread();need(c.owner==this&&claimed==null,"SHOPPING_CLAIM_ALREADY_USED");same(receipt);
            need(c.attempt.equals(s(receipt,"attempt_id"))&&c.preparation.toString().equals(receipt.getJSONObject("shopping_preparation").toString())
                    &&!yes(receipt,"dispatch_attempted")&&receipt.isNull("accepted"),"SHOPPING_ORIGINAL_DURABLE_CLAIM");
            claimed=c;state="SUBMIT_CLAIMED";reason="original_claim_written_before_platform_input";
        }
        void entering(Context c,GeneralAppConfirmation approval,long now)throws Exception{
            if(c==null)return;currentThread();
            need(claimed==c&&c.owner==this&&!platformEntered&&c.finished&&c.approval==approval
                    &&approval.state()==GeneralAppConfirmation.State.CONSUMED&&c.consumedAt>=c.finalFinished&&now>=c.consumedAt&&now<c.deadline&&now<deadline,"SHOPPING_CONSUMED_CONFIRMATION_AND_FINAL_READ_REQUIRED");
            platformEntered=true;state="UNKNOWN";reason="submission_may_have_effect_no_automatic_replay";
        }
        void returned(Context c,JSONObject receipt)throws Exception{
            if(c==null)return;currentThread();need(claimed==c&&!dispatchReturned,"SHOPPING_ONE_RETURN");same(receipt);
            need(c.attempt.equals(s(receipt,"attempt_id"))&&c.modelRun.equals(s(receipt,"model_run_id")),"SHOPPING_RETURN_BINDING");
            dispatchReturned=true;returnedAt=n(receipt,"finished_elapsed_ms");
            need(returnedAt>=c.preparedFinished,"SHOPPING_RETURN_TIME");
            accepted=platformEntered&&yes(receipt,"dispatch_attempted")&&Boolean.TRUE.equals(receipt.opt("accepted"))&&!receipt.has("error");
            state=platformEntered||yes(receipt,"dispatch_attempted")?"UNKNOWN":"REFUSED";
            reason=accepted?"new_order_number_and_unpaid_status_readback_required":platformEntered?"submission_return_unknown_or_rejected_no_replay":"claim_retired_without_known_platform_effect";
        }
        JSONObject inspect(JSONObject current,long now,boolean cancelled)throws Exception{
            if(!matched())return new JSONObject().put("schema",SCHEMA).put("supported",false).put("verified",false)
                    .put("reason","owner_outside_explicit_order_domain");
            currentThread();Page p=observation(current,now,false);long end=n(current,"finished_elapsed_ms");
            boolean fresh=!cancelled&&now>=end&&now-end<2500&&now<deadline;
            boolean verified=false;
            if(claimed==null){
                priorOrderIds.addAll(p.seenOrderIds);
                if(!request.valid){state="REQUEST_INCOMPLETE";reason="complete_literal_order_owner_required";}
                else if(!PACKAGE.equals(pkg)){state="UNSUPPORTED_TARGET";reason="explicit_owner_target_differs";}
                else if(p.ready(request)&&fresh){
                    if(!"AWAITING_EXACT_CONFIRMATION".equals(state))state="READY_FOR_CONFIRMATION";
                    reason="complete_current_terms_require_exact_human_confirmation";
                }else{state="PREPARING";reason=fresh?p.reason:"current_observation_not_fresh";}
            }else if(platformEntered){
                state="UNKNOWN";
                boolean candidate=accepted&&dispatchReturned&&fresh&&"ORDER_RESULT".equals(p.phase)&&p.terms!=null
                        &&p.terms.digest().equals(claimed.terms.digest())&&p.terms.matches(request)&&orderId(p.orderId)
                        &&unpaidStatus(p.status)&&!priorOrderIds.contains(p.orderId)
                        &&n(current,"started_elapsed_ms")>=returnedAt
                        &&!s(current,"observation_id").equals(claimed.sourceObservation)
                        &&!s(current,"observation_id").equals(claimed.preparedObservation)
                        &&n(current,"window_id")==claimed.window&&n(current,"task_id_android")==claimed.androidTask;
                if(candidate){
                    JSONObject read=resultRead(current,p);
                    if(firstResult==null){firstResult=read;reason="second_independent_complete_order_read_required";}
                    else if(!s(firstResult,"observation_id").equals(s(read,"observation_id"))
                            &&n(read,"started_elapsed_ms")>=n(firstResult,"finished_elapsed_ms")
                            &&s(firstResult,"order_id").equals(p.orderId)&&s(firstResult,"order_status").equals(p.status)
                            &&s(firstResult,"terms_sha256").equals(p.terms.digest())){
                        verified=true;state="ORDER_RESULT_VERIFIED";reason="accepted_exact_submission_and_two_current_unpaid_order_reads";
                    }else reason="independent_current_order_reads_do_not_match";
                }else reason=!fresh?"current_observation_not_fresh":!accepted?"submission_return_not_known_accepted":
                        "current_order_identity_status_or_terms_not_proved";
            }
            JSONObject proof=base().put("verified",verified).put("state",state).put("reason",reason)
                    .put("request",request.json()).put("current_page",p.json())
                    .put("observation_id",s(current,"observation_id")).put("graph_sha256",s(current,"graph_sha256"))
                    .put("window_set_sha256",s(current,"window_set_sha256")).put("window_id",n(current,"window_id"))
                    .put("task_id_android",n(current,"task_id_android")).put("evaluated_elapsed_ms",now)
                    .put("original_deadline_elapsed_ms",deadline).put("submission",submission())
                    .put("first_result_read",firstResult==null?JSONObject.NULL:copy(firstResult))
                    .put("second_result_read",verified?resultRead(current,p):JSONObject.NULL)
                    .put("new_order_id",verified?p.orderId:JSONObject.NULL).put("new_order_status",verified?p.status:JSONObject.NULL)
                    .put("order_created",verified).put("payment_verified",false).put("payment_execution_attempted",false).put("paid",verified?Boolean.FALSE:JSONObject.NULL)
                    .put("automatic_replay_allowed",false).put("model_report_is_proof",false).put("grants_action_authority",false)
                    .put("verification_scope","current owned AX unpaid order identity and all explicit terms after the original confirmed click; no payment or server-side settlement claim");
            if(verified)proof.put("display_summary","已逐项回读订单 "+p.orderId+"（"+p.status+"），展示总额 "+p.terms.currency+" "+p.terms.total.toPlainString()+"；未执行支付。");
            lastProof=copy(proof);return proof;
        }
        JSONObject terminal(boolean independentlyVerified)throws Exception{
            if(!matched())return new JSONObject().put("schema",SCHEMA).put("supported",false).put("verified",false);
            // A crash/throw after platform entry cannot be represented by the
            // older pre-input observation. No cleanup result grants success.
            JSONObject out=lastProof==null?base().put("request",request.json()):copy(lastProof);
            boolean current=independentlyVerified&&lastProof!=null&&yes(lastProof,"verified")&&"ORDER_RESULT_VERIFIED".equals(state);
            return out.put("state",state).put("reason",reason).put("verified",current).put("order_created",current)
                    .put("submission",submission()).put("payment_verified",false).put("payment_execution_attempted",false).put("paid",current?Boolean.FALSE:JSONObject.NULL)
                    .put("automatic_replay_allowed",false).put("model_report_is_proof",false).put("grants_action_authority",false);
        }
        private JSONObject base()throws Exception{return new JSONObject().put("schema",SCHEMA).put("supported",true)
                .put("task_id",task).put("generation",nullable(generation)).put("owner_sha256",owner)
                .put("authorization_sha256",nullable(authorization)).put("target_sha256",nullable(target))
                .put("package",nullable(pkg)).put("display_id",display);}
        private JSONObject submission()throws Exception{
            return new JSONObject().put("attempt_id",claimed==null?JSONObject.NULL:claimed.attempt)
                    .put("model_run_id",claimed==null?JSONObject.NULL:claimed.modelRun)
                    .put("confirmation_nonce",claimed==null?JSONObject.NULL:claimed.approval.nonce)
                    .put("claim_file",claimed==null?JSONObject.NULL:"attempt-"+claimed.attempt+".claim.json")
                    .put("result_file",claimed==null?JSONObject.NULL:"attempt-"+claimed.attempt+".result.json")
                    .put("original_claim_written",claimed!=null).put("platform_entered",platformEntered)
                    .put("dispatch_returned",dispatchReturned).put("accepted",accepted)
                    .put("returned_elapsed_ms",returnedAt).put("input_locked",claimed!=null);
        }
        private JSONObject resultRead(JSONObject observation,Page p)throws Exception{
            return new JSONObject().put("observation_id",s(observation,"observation_id"))
                    .put("graph_sha256",s(observation,"graph_sha256")).put("window_set_sha256",s(observation,"window_set_sha256"))
                    .put("started_elapsed_ms",n(observation,"started_elapsed_ms")).put("finished_elapsed_ms",n(observation,"finished_elapsed_ms"))
                    .put("window_id",n(observation,"window_id")).put("task_id_android",n(observation,"task_id_android"))
                    .put("order_id",p.orderId).put("order_status",p.status).put("terms_sha256",p.terms.digest()).put("page",p.json());
        }
        private void same(JSONObject j)throws Exception{
            need(generation!=null&&task.equals(s(j,"task_id"))&&generation.equals(s(j,"generation"))
                    &&owner.equals(s(j,"owner_sha256"))&&authorization.equals(s(j,"authorization_sha256"))
                    &&target.equals(s(j,"target_sha256"))&&display==n(j,"display_id"),"SHOPPING_ORIGINAL_SCOPE");
        }
        private Page observation(JSONObject j,long now,boolean requireFresh)throws Exception{
            same(j);long start=n(j,"started_elapsed_ms"),end=n(j,"finished_elapsed_ms");
            need("hepta.general-app-observation.v1".equals(s(j,"schema"))&&yes(j,"complete")&&pkg.equals(s(j,"package"))
                    &&id(s(j,"observation_id"))&&hash(s(j,"graph_sha256"))&&hash(s(j,"window_set_sha256"))
                    &&n(j,"window_id")>=0&&n(j,"task_id_android")>0&&start>=0&&end>=start&&end<deadline
                    &&now>=end&&(!requireFresh||now-end<2500&&now<deadline),"SHOPPING_CURRENT_COMPLETE_OBSERVATION");
            GeneralAppWindowSet windows=GeneralAppWindowSet.checked(j.getJSONArray("window_set"),display,pkg);
            need(windows.selectedId==n(j,"window_id")&&windows.task==n(j,"task_id_android")
                    &&windows.sha256.equals(s(j,"window_set_sha256"))
                    &&sha(windows.canonical+"\n"+j.getJSONArray("nodes").toString()).equals(s(j,"graph_sha256")),"SHOPPING_CURRENT_COMPLETE_GRAPH");
            return Page.inspect(j.getJSONArray("nodes"),(int)n(j,"window_id"));
        }
    }

    static final class Context {
        final Progress owner;final String modelRun,attempt,sourceObservation,preparedObservation,preparedGraph,preparedWindows,submitId;
        final int window,androidTask;final long deadline,preparedFinished;final Terms terms;
        final JSONObject preparation;final GeneralAppConfirmation approval;private boolean finished;private long finalFinished=-1,consumedAt=-1;
        private Context(Progress owner,JSONObject source,JSONObject fresh,Page a,Page b,ActionDecision action,
                String model,String attempt,GeneralAppConfirmation approval,long deadline)throws Exception{
            this.owner=owner;this.modelRun=model;this.attempt=attempt;this.approval=approval;this.deadline=deadline;
            sourceObservation=s(source,"observation_id");preparedObservation=s(fresh,"observation_id");
            preparedGraph=s(fresh,"graph_sha256");preparedWindows=s(fresh,"window_set_sha256");
            window=(int)n(fresh,"window_id");androidTask=(int)n(fresh,"task_id_android");preparedFinished=n(fresh,"finished_elapsed_ms");
            terms=b.terms;submitId=b.submitId;
            preparation=owner.base().put("schema",PREPARATION_SCHEMA).put("request",owner.request.json())
                    .put("attempt_id",attempt).put("model_run_id",model).put("action_sha256",GeneralAppConfirmation.actionHash(action))
                    .put("confirmation_nonce",approval.nonce).put("original_confirmation_deadline_elapsed_ms",approval.deadline)
                    .put("source_observation_id",sourceObservation).put("prepared_observation_id",preparedObservation)
                    .put("source_graph_sha256",s(source,"graph_sha256")).put("prepared_graph_sha256",preparedGraph)
                    .put("source_window_set_sha256",s(source,"window_set_sha256")).put("prepared_window_set_sha256",preparedWindows)
                    .put("window_id",window).put("task_id_android",androidTask).put("submit_node_id",submitId).put("submit_path",b.submitPath)
                    .put("source_page",a.json()).put("prepared_page",b.json()).put("terms",terms.json()).put("terms_sha256",terms.digest())
                    .put("prepared_finished_elapsed_ms",preparedFinished).put("original_action_deadline_elapsed_ms",deadline)
                    .put("grants_action_authority",false).put("payment_allowed",false).put("automatic_replay_allowed",false);
        }
        void recordConsumed(GeneralAppConfirmation exact,JSONObject input,long now)throws Exception{
            owner.currentThread();need(owner.claimed==this&&finished&&consumedAt<0&&exact==approval
                    &&approval.state()==GeneralAppConfirmation.State.CONSUMED&&now>=finalFinished&&now<deadline&&now<approval.deadline
                    &&INPUT_SCHEMA.equals(s(input,"schema"))&&attempt.equals(s(input,"attempt_id"))
                    &&terms.digest().equals(s(input,"terms_sha256")),"SHOPPING_ORIGINAL_CONFIRMATION_CONSUMPTION");
            consumedAt=now;
            input.put("confirmation_consumed",new JSONObject().put("task_id",approval.task).put("generation",approval.generation)
                    .put("target_sha256",approval.target).put("source_observation_id",approval.observation).put("source_graph_sha256",approval.graph)
                    .put("source_window_binding",approval.window).put("model_run_id",approval.modelRun).put("action_sha256",approval.actionSha256)
                    .put("nonce",approval.nonce).put("original_deadline_elapsed_ms",approval.deadline).put("consumed_elapsed_ms",now)
                    .put("state","CONSUMED").put("source","existing_GeneralAppConfirmation_consume_returned_true")
                    .put("grants_action_authority",false));
        }
        JSONObject finish(JSONArray nodes,String graph,JSONArray windows,String windowsSha,int display,int window,int task,String selected,long now)throws Exception{
            owner.currentThread();need(owner.claimed==this&&!finished&&now>=preparedFinished&&now<deadline&&now<owner.deadline,
                    "SHOPPING_ORIGINAL_FINAL_READ_DEADLINE");
            GeneralAppWindowSet set=GeneralAppWindowSet.checked(windows,owner.display,owner.pkg);
            need(display==owner.display&&window==this.window&&task==androidTask&&set.selectedId==window&&set.task==task
                    &&set.sha256.equals(windowsSha)&&preparedWindows.equals(windowsSha)&&preparedGraph.equals(graph)
                    &&sha(set.canonical+"\n"+nodes.toString()).equals(graph),"SHOPPING_FINAL_COMPLETE_GRAPH_CHANGED");
            Page p=Page.inspect(nodes,window);need(p.ready(owner.request)&&submitId.equals(selected)&&submitId.equals(p.submitId)
                    &&terms.digest().equals(p.terms.digest()),"SHOPPING_FINAL_ORDER_TERMS_CHANGED");
            finished=true;finalFinished=now;
            return owner.base().put("schema",INPUT_SCHEMA).put("attempt_id",attempt).put("model_run_id",modelRun)
                    .put("source_observation_id",sourceObservation).put("prepared_observation_id",preparedObservation)
                    .put("prepared_graph_sha256",preparedGraph).put("final_graph_sha256",graph).put("window_set_sha256",windowsSha)
                    .put("window_id",window).put("task_id_android",task).put("submit_node_id",selected).put("submit_path",p.submitPath)
                    .put("final_page",p.json()).put("terms_sha256",terms.digest()).put("confirmation_nonce",approval.nonce)
                    .put("finished_elapsed_ms",now).put("original_action_deadline_elapsed_ms",deadline)
                    .put("grants_action_authority",false).put("payment_allowed",false).put("automatic_replay_allowed",false);
        }
    }
    static boolean continueUnverifiedSuccess(String action,String status,JSONObject proof){
        return "done".equals(action)&&"success".equals(status)&&proof!=null&&SCHEMA.equals(proof.opt("schema"))
                &&Boolean.TRUE.equals(proof.opt("supported"))&&!Boolean.TRUE.equals(proof.opt("verified"));
    }
    private static JSONObject promptPage(JSONObject page)throws Exception{
        JSONObject out=new JSONObject();for(String k:new String[]{"phase","reason","submit_node_id","terms","order_id","order_status"})out.put(k,page.get(k));return out;
    }
    static JSONObject prompt(JSONObject proof)throws Exception{
        need(proof!=null&&SCHEMA.equals(s(proof,"schema"))&&yes(proof,"supported"),"SHOPPING_PROMPT");
        return new JSONObject().put("request",proof.getJSONObject("request")).put("state",s(proof,"state"))
                .put("verified",yes(proof,"verified")).put("reason",s(proof,"reason")).put("payment_allowed",false)
                .put("current_page",promptPage(proof.getJSONObject("current_page")))
                .put("scope","Use only currently offered tools. Never infer missing terms or change the owner's literals. The original exact human CONFIRM is required. After a submission attempt, do not send another input; wait/observe or report unknown. Completion requires the independent order result proof.");
    }
}
