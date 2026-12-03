package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.trillionnium.hepta.local.NativeXiaomiOrderPreviewProtocol.*;

/** Pure protocol regressions. All page facts and receipts are synthetic inputs;
 * this test never qualifies an Android layout, creates an action or claims a
 * phone/business result. The production Session guard remains a separate gate. */
public final class NativeXiaomiOrderPreviewProtocolHostTest {
    interface Work { void run(); }
    static int assertions, cases;
    static final List<String> passed = new ArrayList<String>();
    static void check(boolean ok,String why) { assertions++;if(!ok)throw new AssertionError(why); }
    static void reject(Work work) { boolean refused=false;try{work.run();}catch(IllegalArgumentException expected){refused=true;}
        check(refused,"expected closed refusal"); }
    static void one(String name,Work work) { work.run();cases++;passed.add(name); }
    static String h(int n) { return String.format(java.util.Locale.ROOT,"%064x",n); }
    static String id(int n) { return String.format(java.util.Locale.ROOT,"%032x",n); }
    static Map<String,Object> identity() {
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("task_id",id(1));
        int n=1;for(String k:Arrays.asList("owner_sha256","goal_sha256","execution_target_sha256","authorization_sha256",
                "selection_sha256","installed_set_sha256","profile_target_sha256"))m.put(k,h(n++));
        m.put("user_id",10);m.put("user_serial",10L);m.put("full_uid",1010250);
        m.put("profile_task_id",12345);m.put("profile_parent_task_id",12344);
        m.put("profile_task_token_id","00000000-0000-0000-0000-000000000011");
        m.put("background_generation","00000000-0000-0000-0000-000000000001");m.put("display_id",7);return m;
    }
    static Owner owner() { return new Owner(identity(),"AX3000T","白色",1,"500"); }
    static final Frame SEED_FRAME = frame(identity(),1,1000,55,0);
    static Frame frame(int seq,long at) { return seq==1&&at==1000?SEED_FRAME:frame(identity(),seq,at,55,0); }
    static Frame frame(Map<String,Object> identity,int seq,long at,int window,int rotation) {
        return new Frame(identity,id(seq),h(100+seq),h(200+seq),"com.xiaomi.shop",h(300+seq),at,window,rotation);
    }
    static Map<String,Object> history() { Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("query_sha256",h(20));
        m.put("card_detail_sha256",h(21));m.put("selector_effect_sha256",h(22));return m; }
    static NativeXiaomiOrderPreviewProtocol protocol() { return new NativeXiaomiOrderPreviewProtocol(owner(),frame(1,1000),history(),100000,80000); }
    static Target color() { return new Target("n10","白色","0/1/2",h(30),false); }
    static Target quantity() { return new Target("n20","2","0/1/3",h(31),true); }
    static Target checkout() { return new Target("n30","到确认页","0/1/4",h(32),false); }
    static NavigationRoute route() { return new NavigationRoute(h(40),h(41),"0/1/4","到确认页"); }
    static Sku sku(Frame f,String selected,Integer count,String unit) {
        return new Sku(f,"AX3000T",selected,count,"CNY",unit,h(40),color(),quantity(),checkout(),route());
    }
    static Confirmation confirmation(Frame f,String unit,String total) {
        return new Confirmation(f,"AX3000T","白色",1,1,"CNY",unit,total,h(50));
    }
    static void choose(Offer offer) { offer.requireDecision(offer.before.observation,"com.xiaomi.shop",
            offer.literal==null?"click":"type",offer.target.node,offer.target.label,offer.literal); }
    static void effect(NativeXiaomiOrderPreviewProtocol p,Offer o,int run,long started,long finished) {
        choose(o);p.reserve(o,id(run),h(run),started);p.returned(o,id(run),h(run),h(1000+run),finished);
    }
    static NativeXiaomiOrderPreviewProtocol awaitingConfirmation() {
        NativeXiaomiOrderPreviewProtocol p=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"白色",1,"189"),1100);
        effect(p,o,101,1200,1500);return p;
    }
    static NativeXiaomiOrderPreviewProtocol verified() {
        NativeXiaomiOrderPreviewProtocol p=awaitingConfirmation();p.inspectConfirmation(confirmation(frame(2,1600),"189","199"),1700);
        p.inspectConfirmation(confirmation(frame(3,1800),"189","199"),1900);return p;
    }
    public static void main(String[] args) {
        one("model_selected_color_quantity_confirmation_chain",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();Frame first=frame(1,1000);
            Offer a=p.inspectSku(sku(first,"黑色",2,"189"),1100);check(SELECT_VARIANT.equals(a.purpose),"observed wrong color needs model click");
            check(Boolean.FALSE.equals(a.evidence().get("grants_service_dispatch")),"offer is not a grant");effect(p,a,101,1200,1500);
            Offer b=p.inspectSku(sku(frame(2,1600),"白色",2,"189"),1700);check(SET_ONE.equals(b.purpose)&&"1".equals(b.literal),"literal one only");
            effect(p,b,102,1800,2200);Offer c=p.inspectSku(sku(frame(3,2300),"白色",1,"189"),2400);
            check(OPEN_CONFIRMATION.equals(c.purpose),"fresh exact selected SKU can offer reviewed navigation");effect(p,c,103,2500,3000);
            Frame f=frame(4,3100);p.inspectConfirmation(confirmation(f,"189","199"),3200);reject(()->p.candidate(f,3300));
            Frame finalFrame=frame(5,3400);p.inspectConfirmation(confirmation(finalFrame,"189","199"),3500);
            Map<String,Object> result=p.candidate(finalFrame,3600);check(Boolean.TRUE.equals(result.get("checkout_total_verified")),"fresh total verified");
            check(Boolean.FALSE.equals(result.get("business_verified_before_terminal")),"terminal is not bypassed");
            check(Boolean.FALSE.equals(result.get("order_submitted"))&&Boolean.FALSE.equals(result.get("payment_dispatched")),"no transaction effect");
            check(((List<?>)result.get("transitions")).size()==3,"all actual model effect stages retained");
        });
        one("already_selected_one_has_only_checkout_offer",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"白色",1,"500.00"),1100);
            check(OPEN_CONFIRMATION.equals(o.purpose),"do not invent color or quantity operations");
            check(o.literal==null&&!o.target.editable,"checkout is one model-selected click");
        });
        one("owner_identity_and_goal_closed",()->{
            for(String key:new ArrayList<String>(identity().keySet())){Map<String,Object> m=identity();m.remove(key);reject(()->new Owner(m,"AX3000T","白色",1,"500"));}
            Map<String,Object> extra=identity();extra.put("caller_authorized",true);reject(()->new Owner(extra,"AX3000T","白色",1,"500"));
            for(Object[] row:new Object[][]{{"user_id",0},{"user_serial",11L},{"full_uid",10250},{"display_id",0},{"display_id",1},
                    {"profile_task_id",0},{"profile_parent_task_id",12345},{"profile_task_token_id","unknown"}}){
                Map<String,Object> m=identity();m.put((String)row[0],row[1]);reject(()->new Owner(m,"AX3000T","白色",1,"500"));}
            reject(()->new Owner(identity(),"AX3000","白色",1,"500"));reject(()->new Owner(identity(),"AX3000T","黑色",1,"500"));
            reject(()->new Owner(identity(),"AX3000T","白色",2,"500"));
        });
        one("all_scope_fields_checked_again_on_every_page",()->{
            for(String key:identity().keySet()){
                Map<String,Object> m=identity();Object value=m.get(key);
                m.put(key,value instanceof Integer?((Integer)value)+1:value instanceof Long?((Long)value)+1L:
                        "task_id".equals(key)?id(999):String.valueOf(value).length()==64?h(999):"00000000-0000-0000-0000-000000000999");
                NativeXiaomiOrderPreviewProtocol p=protocol();reject(()->p.inspectSku(sku(frame(m,2,1200,55,0),"白色",1,"189"),1300));
                check(p.phase()==Phase.REFUSED,"scope mismatch permanently refuses protocol");
            }
        });
        one("never_fill_missing_page_values_from_owner",()->{
            for(String variant:Arrays.asList((String)null,"")) { NativeXiaomiOrderPreviewProtocol p=protocol();
                Sku page=new Sku(frame(1,1000),"AX3000T",variant,1,"CNY","189",h(40),null,null,checkout(),route());reject(()->p.inspectSku(page,1100)); }
            for(Integer quantity:Arrays.asList((Integer)null,0,-1,100)) { NativeXiaomiOrderPreviewProtocol p=protocol();reject(()->p.inspectSku(sku(frame(1,1000),"白色",quantity,"189"),1100)); }
            NativeXiaomiOrderPreviewProtocol p=protocol();Sku wrong=new Sku(frame(1,1000),"AX3000","白色",1,"CNY","189",h(40),color(),quantity(),checkout(),route());reject(()->p.inspectSku(wrong,1100));
        });
        one("exact_decimal_budget_no_ambiguous_numbers",()->{
            for(String price:Arrays.asList((String)null,"","0","-1","1e2","￥189","1,000","189.001"," 189","500.01","999999999")){
                NativeXiaomiOrderPreviewProtocol p=protocol();reject(()->p.inspectSku(sku(frame(1,1000),"白色",1,price),1100));
            }
            NativeXiaomiOrderPreviewProtocol p=protocol();Sku foreign=new Sku(frame(1,1000),"AX3000T","白色",1,"USD","189",h(40),color(),quantity(),checkout(),route());reject(()->p.inspectSku(foreign,1100));
        });
        one("checkout_label_does_not_establish_navigation_route",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();Sku unknown=new Sku(frame(1,1000),"AX3000T","白色",1,"CNY","189",h(40),color(),quantity(),checkout(),null);reject(()->p.inspectSku(unknown,1100));
            NativeXiaomiOrderPreviewProtocol q=protocol();Sku wrong=new Sku(frame(1,1000),"AX3000T","白色",1,"CNY","189",h(99),color(),quantity(),checkout(),route());reject(()->q.inspectSku(wrong,1100));
            NativeXiaomiOrderPreviewProtocol z=protocol();Target changed=new Target("n31","到确认页","0/1/5",h(32),false);
            Sku moved=new Sku(frame(1,1000),"AX3000T","白色",1,"CNY","189",h(40),color(),quantity(),changed,route());reject(()->z.inspectSku(moved,1100));
        });
        one("submission_payment_targets_never_admitted",()->{
            for(String text:Arrays.asList("提交订单","确认下单","立即下单","去支付","付款","确认购买","免密支付","分期","查看并提交订单")){
                reject(()->new Target("n1",text,"0/1",h(1),false));reject(()->new NavigationRoute(h(1),h(2),"0/1",text));
            }
        });
        one("model_decision_must_name_exact_offered_frame_and_literal",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"白色",2,"189"),1100);choose(o);
            reject(()->o.requireDecision(id(2),"com.xiaomi.shop","type",o.target.node,o.target.label,"1"));
            reject(()->o.requireDecision(id(1),"other.app","type",o.target.node,o.target.label,"1"));
            reject(()->o.requireDecision(id(1),"com.xiaomi.shop","type","n31",o.target.label,"1"));
            reject(()->o.requireDecision(id(1),"com.xiaomi.shop","type",o.target.node,"1","1"));
            reject(()->o.requireDecision(id(1),"com.xiaomi.shop","type",o.target.node,o.target.label,"2"));
            reject(()->o.requireDecision(id(1),"com.xiaomi.shop","click",o.target.node,o.target.label,null));
        });
        one("original_returned_effect_required_no_boolean_shortcut",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"黑色",1,"189"),1100);p.reserve(o,id(101),h(101),1200);
            reject(()->p.returned(o,id(102),h(101),h(1101),1500));reject(()->p.returned(o,id(101),h(102),h(1101),1500));
            reject(()->p.returned(o,id(101),h(101),"true",1500));reject(()->p.inspectSku(sku(frame(2,1600),"白色",1,"189"),1700));
            check(p.phase()==Phase.REFUSED,"missing returned-and-drained original effect ends this protocol");
            reject(()->p.returned(o,id(101),h(101),h(1101),1800));
        });
        one("one_effect_no_replay_no_foreign_offer",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol(),q=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"黑色",1,"189"),1100);
            Offer foreign=q.inspectSku(sku(frame(1,1000),"黑色",1,"189"),1100);reject(()->p.reserve(foreign,id(101),h(101),1200));
            p.reserve(o,id(101),h(101),1200);reject(()->p.reserve(o,id(101),h(101),1201));
            p.returned(o,id(101),h(101),h(1101),1500);reject(()->p.returned(o,id(101),h(101),h(1101),1501));
            p.inspectSku(sku(frame(2,1600),"白色",1,"189"),1700);
            reject(()->p.inspectSku(sku(frame(3,1800),"黑色",1,"189"),1900));
            check(p.phase()==Phase.REFUSED,"changed selection cannot refund original attempt");
        });
        one("old_pre_effect_and_late_frames_cannot_prove_transition",()->{
            for(long at:new long[]{1000,1500,14500,16000}){
                NativeXiaomiOrderPreviewProtocol p=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"黑色",1,"189"),1100);effect(p,o,101,1200,1500);
                reject(()->p.inspectSku(sku(frame(at==1000?1:2,at),"白色",1,"189"),Math.max(at,1700)));
            }
        });
        one("fresh_postcondition_not_requested_variant_or_quantity",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();Offer o=p.inspectSku(sku(frame(1,1000),"黑色",1,"189"),1100);effect(p,o,101,1200,1500);
            reject(()->p.inspectSku(sku(frame(2,1600),"黑色",1,"189"),1700));
            NativeXiaomiOrderPreviewProtocol q=protocol();Offer t=q.inspectSku(sku(frame(1,1000),"白色",2,"189"),1100);effect(q,t,101,1200,1500);
            reject(()->q.inspectSku(sku(frame(2,1600),"白色",2,"189"),1700));
        });
        one("only_checkout_may_change_window_same_owned_task",()->{
            NativeXiaomiOrderPreviewProtocol p=awaitingConfirmation();Frame f=frame(identity(),2,1600,56,0);p.inspectConfirmation(confirmation(f,"189","199"),1700);
            Frame last=frame(identity(),3,1800,56,0);p.inspectConfirmation(confirmation(last,"189","199"),1900);check(p.candidate(last,2000)!=null,"same-task new confirmation window allowed");
            NativeXiaomiOrderPreviewProtocol q=protocol();Offer o=q.inspectSku(sku(frame(1,1000),"黑色",1,"189"),1100);effect(q,o,101,1200,1500);
            reject(()->q.inspectSku(sku(frame(identity(),2,1600,56,0),"白色",1,"189"),1700));
            NativeXiaomiOrderPreviewProtocol z=awaitingConfirmation();Map<String,Object> other=identity();other.put("profile_task_id",12346);
            reject(()->z.inspectConfirmation(confirmation(frame(other,2,1600,56,0),"189","199"),1700));
        });
        one("confirmation_needs_returned_navigation_and_actual_complete_total",()->{
            NativeXiaomiOrderPreviewProtocol p=protocol();reject(()->p.inspectConfirmation(confirmation(frame(2,1600),"189","199"),1700));
            for(String total:Arrays.asList((String)null,"","0","500.01","￥199")){
                NativeXiaomiOrderPreviewProtocol q=awaitingConfirmation();reject(()->q.inspectConfirmation(confirmation(frame(2,1600),"189",total),1700));
            }
            for(Confirmation page:Arrays.asList(new Confirmation(frame(2,1600),"AX3000","白色",1,1,"CNY","189","199",h(50)),
                    new Confirmation(frame(2,1600),"AX3000T","黑色",1,1,"CNY","189","199",h(50)),
                    new Confirmation(frame(2,1600),"AX3000T","白色",2,1,"CNY","189","199",h(50)),
                    new Confirmation(frame(2,1600),"AX3000T","白色",1,2,"CNY","189","199",h(50)),
                    new Confirmation(frame(2,1600),"AX3000T","白色",1,1,"USD","189","199",h(50)))){
                NativeXiaomiOrderPreviewProtocol q=awaitingConfirmation();reject(()->q.inspectConfirmation(page,1700));
            }
        });
        one("second_confirmation_must_be_independent_and_equal",()->{
            NativeXiaomiOrderPreviewProtocol p=awaitingConfirmation();Frame f=frame(2,1600);p.inspectConfirmation(confirmation(f,"189","199"),1700);
            reject(()->p.inspectConfirmation(confirmation(f,"189","199"),1800));
            NativeXiaomiOrderPreviewProtocol q=awaitingConfirmation();q.inspectConfirmation(confirmation(frame(2,1600),"189","199"),1700);
            reject(()->q.inspectConfirmation(confirmation(frame(3,1800),"189","200"),1900));
            NativeXiaomiOrderPreviewProtocol z=awaitingConfirmation();z.inspectConfirmation(confirmation(frame(2,1600),"189","199"),1700);
            reject(()->z.inspectConfirmation(confirmation(frame(3,14500),"189","199"),14501));
        });
        one("final_candidate_exact_frame_retirement_and_no_new_sku",()->{
            NativeXiaomiOrderPreviewProtocol p=verified();reject(()->p.candidate(frame(3,1800),2000));
            reject(()->p.inspectSku(sku(frame(4,2100),"黑色",1,"189"),2200));
            NativeXiaomiOrderPreviewProtocol q=verified();q.retire();check(q.phase()==Phase.RETIRED,"retired state retained");reject(()->q.inspectConfirmation(confirmation(frame(4,2200),"189","199"),2300));
            NativeXiaomiOrderPreviewProtocol z=protocol();z.failedAttempt("caller cancelled original action");reject(()->z.inspectSku(sku(frame(1,1000),"白色",1,"189"),1100));
        });
        one("original_deadlines_and_clock_never_extended",()->{
            for(long now:new long[]{-1,999,80000,100000}){NativeXiaomiOrderPreviewProtocol p=protocol();reject(()->p.inspectSku(sku(frame(1,1000),"白色",1,"189"),now));}
            reject(()->new NativeXiaomiOrderPreviewProtocol(owner(),frame(1,1000),history(),999,80000));
            reject(()->new NativeXiaomiOrderPreviewProtocol(owner(),frame(1,1000),history(),100000,1000));
        });
        System.out.println("{\"schema\":\"hepta.candidate119.order-preview-protocol-host.v1\",\"all_pass\":true,\"cases\":"+cases+
                ",\"assertions\":"+assertions+",\"android_runtime\":false,\"phone_operations\":0,\"real_page_contract_qualified\":false,"+
                "\"production_session_integration_tested\":false,\"business_verified\":false,\"fixtures\":\"synthetic detached page facts\"}");
    }
}
