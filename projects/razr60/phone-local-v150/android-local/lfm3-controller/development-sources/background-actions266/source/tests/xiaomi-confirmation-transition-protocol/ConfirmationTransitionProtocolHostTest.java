package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

/** AUTHORED PURE-PROTOCOL fixtures. These values are not Android observations,
 * page-reader qualification, real effects, native-model output or business success.
 * Reflection only invokes the new package API on the real production classes;
 * it never writes private state or constructs a seal/final-read object. */
public final class ConfirmationTransitionProtocolHostTest {
    private interface Work { void run() throws Exception; }
    private static final List<JSONObject> cases = new ArrayList<JSONObject>();
    private static int assertions;
    private static boolean candidate;
    private static final long FINISHED=1100, END=14100;
    private static final String RUN=id(70), ACTION=hash(71), RECEIPT=hash(72);

    private static void check(boolean value,String why) {
        assertions++; if(!value)throw new AssertionError(why);
    }
    private static void one(String name,Work work) {
        JSONObject row=new JSONObject().put("name",name).put("fixture_kind","authored_protocol_values");
        cases.add(row);
        try { work.run();row.put("passed",true); }
        catch(Throwable error) {row.put("passed",false).put("error",error.toString());error.printStackTrace();}
    }
    private static void reject(Work work,String why)throws Exception {
        boolean denied=false;
        try {work.run();}
        catch(IllegalArgumentException|IllegalStateException expected){denied=true;}
        check(denied,why);
    }
    private static String hash(int value){return String.format(Locale.ROOT,"%064x",value);}
    private static String id(int value){return String.format(Locale.ROOT,"%032x",value);}
    private static Map<String,Object> identity() {
        Map<String,Object> v=new LinkedHashMap<String,Object>();
        v.put("task_id",id(1));v.put("owner_sha256",hash(2));v.put("goal_sha256",hash(3));
        v.put("execution_target_sha256",hash(4));v.put("authorization_sha256",hash(5));
        v.put("selection_sha256",hash(6));v.put("installed_set_sha256",hash(7));
        v.put("profile_target_sha256",hash(8));v.put("user_id",10);v.put("user_serial",10);
        v.put("full_uid",1010485);v.put("profile_task_id",1000100);v.put("profile_parent_task_id",2800);
        v.put("profile_task_token_id","22222222-2222-4222-8222-222222222222");
        v.put("background_generation","11111111-1111-4111-8111-111111111111");v.put("display_id",220);
        return v;
    }
    private static NativeXiaomiOrderPreviewProtocol.Frame frame(int obs,long captured) {
        return frame(identity(),obs,captured,345,0);
    }
    private static NativeXiaomiOrderPreviewProtocol.Frame frame(Map<String,Object> owner,int obs,long captured,int window,int rotation) {
        return new NativeXiaomiOrderPreviewProtocol.Frame(owner,id(obs),hash(1000+obs),hash(2000+obs),
                "com.xiaomi.shop",hash(3000+window),captured,window,rotation);
    }
    private static NativeXiaomiOrderPreviewProtocol.Confirmation page(NativeXiaomiOrderPreviewProtocol.Frame frame) {
        return page(frame,"AX3000T","白色",1,1,"CNY","163.00","171.00",hash(80));
    }
    private static NativeXiaomiOrderPreviewProtocol.Confirmation page(NativeXiaomiOrderPreviewProtocol.Frame f,
            String model,String variant,int quantity,int lines,String currency,String unit,String total,String layout) {
        return new NativeXiaomiOrderPreviewProtocol.Confirmation(f,model,variant,quantity,lines,currency,unit,total,layout);
    }
    private static final class Rig {
        final NativeXiaomiOrderPreviewProtocol p;
        final NativeXiaomiOrderPreviewProtocol.Frame source;
        final NativeXiaomiOrderPreviewProtocol.Offer offer;
        Rig() { this(100000,90000); }
        Rig(long taskDeadline,long leaseDeadline) {
            NativeXiaomiOrderPreviewProtocol.Owner owner=new NativeXiaomiOrderPreviewProtocol.Owner(identity(),"AX3000T","白色",1,"200");
            source=frame(10,1000);
            Map<String,Object> history=new LinkedHashMap<String,Object>();
            history.put("query_sha256",hash(41));history.put("card_detail_sha256",hash(42));history.put("selector_effect_sha256",hash(43));
            p=new NativeXiaomiOrderPreviewProtocol(owner,source,history,taskDeadline,leaseDeadline);
            // Explicit authored route and value facts; no actual page adapter or service is invoked.
            NativeXiaomiOrderPreviewProtocol.Target target=new NativeXiaomiOrderPreviewProtocol.Target("n7","立即购买","0/7",hash(46),false);
            NativeXiaomiOrderPreviewProtocol.NavigationRoute route=new NativeXiaomiOrderPreviewProtocol.NavigationRoute(hash(44),hash(45),"0/7","立即购买");
            offer=p.inspectSku(new NativeXiaomiOrderPreviewProtocol.Sku(source,"AX3000T","白色",Integer.valueOf(1),
                    "CNY","163.00",hash(44),null,null,target,route),1020);
        }
        Rig reserve(){p.reserve(offer,RUN,ACTION,1050);return this;}
        Rig returned(){reserve();p.returned(offer,RUN,ACTION,RECEIPT,FINISHED);return this;}
        NativeXiaomiOrderPreviewProtocol.Confirmation first(){NativeXiaomiOrderPreviewProtocol.Confirmation c=page(frame(11,1200));p.inspectConfirmation(c,1210);return c;}
        NativeXiaomiOrderPreviewProtocol.Confirmation second(){NativeXiaomiOrderPreviewProtocol.Confirmation c=page(frame(12,1250));p.inspectConfirmation(c,1260);return c;}
        Object sealed()throws Exception{first();second();return seal(p);}
    }
    private static Class<?> nested(String name) {
        for(Class<?> c:NativeXiaomiOrderPreviewProtocol.class.getDeclaredClasses())
            if(c.getSimpleName().equals(name))return c;
        throw new AssertionError("missing reviewed production type "+name);
    }
    private static void privateSourceConstructor(Class<?> type) {
        Constructor<?> declared=null;
        for(Constructor<?> c:type.getDeclaredConstructors())if(!c.isSynthetic()){
            check(declared==null&&Modifier.isPrivate(c.getModifiers()),"one private declared constructor");declared=c;
        }
        check(declared!=null,"private source constructor present");
        // Java 8 creates a synthetic package bridge so the enclosing class can
        // call its nested private constructor. This is not a public factory or
        // a source deserializer; the test does not invoke either constructor.
        for(Constructor<?> c:type.getDeclaredConstructors())if(c.isSynthetic()){
            check(!Modifier.isPublic(c.getModifiers())&&!Modifier.isProtected(c.getModifiers()),"compiler bridge is not public API");
            Class<?>[] source=declared.getParameterTypes(),bridge=c.getParameterTypes();
            check(bridge.length==source.length+1&&bridge[bridge.length-1].isSynthetic(),"exact compiler marker shape");
            for(int i=0;i<source.length;i++)check(source[i]==bridge[i],"compiler bridge preserves constructor arguments");
        }
    }
    private static Object invoke(NativeXiaomiOrderPreviewProtocol p,String name,Class<?>[] types,Object... values)throws Exception {
        Method m=NativeXiaomiOrderPreviewProtocol.class.getDeclaredMethod(name,types);
        try{return m.invoke(p,values);}
        catch(InvocationTargetException e){
            Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;throw new AssertionError(cause);
        }
    }
    private static Object seal(NativeXiaomiOrderPreviewProtocol p)throws Exception {
        return invoke(p,"confirmationSeal",new Class<?>[0]);
    }
    private static Object recheck(NativeXiaomiOrderPreviewProtocol p,Object seal,
            NativeXiaomiOrderPreviewProtocol.Confirmation page,long now)throws Exception {
        return invoke(p,"recheckConfirmation",new Class<?>[]{nested("ConfirmationSeal"),
                NativeXiaomiOrderPreviewProtocol.Confirmation.class,long.class},seal,page,now);
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> finalCandidate(NativeXiaomiOrderPreviewProtocol p,Object read,
            NativeXiaomiOrderPreviewProtocol.Frame frame,long now)throws Exception {
        return (Map<String,Object>)invoke(p,"candidate",new Class<?>[]{nested("FinalConfirmationRead"),
                NativeXiaomiOrderPreviewProtocol.Frame.class,long.class},read,frame,now);
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value) {
        check(value instanceof Map,"typed evidence object");return (Map<String,Object>)value;
    }
    private static void noAuthority(Map<String,Object> result) {
        check(Boolean.FALSE.equals(result.get("grants_action_authority")),"candidate grants no action");
        check(Boolean.FALSE.equals(result.get("order_submitted")),"no order submission");
        check(Boolean.FALSE.equals(result.get("payment_dispatched")),"no payment");
        check(Boolean.FALSE.equals(result.get("business_verified_before_terminal")),"candidate is not final business success");
        check(Boolean.TRUE.equals(result.get("terminal_owner_worker_cleanup_required")),"original terminal gates remain");
        Map<String,Object> values=map(result.get("confirmation"));
        check("171.00".equals(values.get("confirmation_total"))&&"163.00".equals(values.get("unit_amount")),
                "authored checkout total stays distinct from authored unit price");
    }

    private static void common() {
        one("original_receipt_model_run_action_and_offer_must_match",()->{
            Rig r=new Rig().reserve(),foreign=new Rig();
            reject(()->r.p.returned(foreign.offer,RUN,ACTION,RECEIPT,FINISHED),"foreign offer rejected");
            reject(()->r.p.returned(r.offer,id(99),ACTION,RECEIPT,FINISHED),"foreign model run rejected");
            reject(()->r.p.returned(r.offer,RUN,hash(99),RECEIPT,FINISHED),"foreign action rejected");
            reject(()->r.p.returned(r.offer,RUN,ACTION,"bad",FINISHED),"missing receipt rejected");
            r.p.returned(r.offer,RUN,ACTION,RECEIPT,FINISHED);
            check(r.p.pendingDeadline(r.offer)==END,"one original interval");
            reject(()->r.p.returned(r.offer,RUN,ACTION,RECEIPT,FINISHED+1),"effect cannot return twice");
        });
        one("confirmation_without_returned_effect_is_refused",()->{
            Rig r=new Rig().reserve();reject(()->r.first(),"no effect receipt means no confirmation read");
            check(r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.REFUSED,"failed semantic attempt retired");
        });
        one("original_action_cannot_be_reserved_again",()->{
            Rig r=new Rig().returned();reject(()->r.p.reserve(r.offer,RUN,ACTION,1110),"one-use action remains spent");
        });
        one("wrong_owner_and_future_capture_are_refused",()->{
            Rig r=new Rig().returned();Map<String,Object> changed=identity();changed.put("owner_sha256",hash(999));
            reject(()->r.p.inspectConfirmation(page(frame(changed,11,1200,345,0)),1210),"owner mismatch");
            Rig other=new Rig().returned();reject(()->other.p.inspectConfirmation(page(frame(11,1211)),1210),"capture cannot be in future");
        });
        one("confirmation_total_is_not_inferred_from_unit",()->{
            Rig r=new Rig().returned();
            reject(()->r.p.inspectConfirmation(page(frame(11,1200),"AX3000T","白色",1,1,"CNY","163.00",null,hash(80)),1210),
                    "missing actual total fails closed");
            Rig high=new Rig().returned();
            reject(()->high.p.inspectConfirmation(page(frame(11,1200),"AX3000T","白色",1,1,"CNY","163.00","201.00",hash(80)),1210),
                    "total above owner cap fails closed");
        });
        one("forbidden_targets_remain_forbidden",()->{
            for(String label:Arrays.asList("加入购物车","提交订单","支付","确认下单"))
                reject(()->new NativeXiaomiOrderPreviewProtocol.Target("n7",label,"0/7",hash(46),false),"forbidden "+label);
        });
    }

    private static void baseline() {
        one("baseline_first_read_loses_original_pending_offer",()->{
            Rig r=new Rig().returned();r.first();
            check(r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.CONFIRMATION,"original early phase transition reproduced");
            reject(()->r.p.pendingDeadline(r.offer),"baseline cannot continue pending read after first read");
        });
        one("baseline_candidate_cannot_supply_later_model_done_read",()->{
            Rig r=new Rig().returned();r.first();NativeXiaomiOrderPreviewProtocol.Confirmation second=r.second();
            reject(()->r.p.candidate(second.frame,END),"baseline original candidate expires at transition boundary");
            noAuthority(r.p.candidate(second.frame,1300));
        });
        one("baseline_first_read_checks_capture_but_not_publication_now",()->{
            Rig r=new Rig().returned();r.p.inspectConfirmation(page(frame(11,1200)),END);
            check(r.p.phase()==NativeXiaomiOrderPreviewProtocol.Phase.CONFIRMATION,
                    "existing detached API admits late first publication; no phone success claimed");
        });
    }

    private static void candidate() {
        one("first_read_keeps_same_pending_offer_and_original_deadline",()->{
            Rig r=new Rig().returned();r.first();
            check("AWAITING_CONFIRMATION_READ2".equals(r.p.phase().name()),"explicit second-read state");
            check(r.p.pendingDeadline(r.offer)==END,"deadline was not restarted at first read");
            Rig foreign=new Rig();reject(()->r.p.pendingDeadline(foreign.offer),"foreign equivalent offer rejected");
            reject(()->seal(r.p),"one read has no seal");
            reject(()->r.p.candidate(frame(11,1200),1211),"one read has no result");
        });
        one("two_reads_seal_original_transition_without_input_authority",()->{
            Rig r=new Rig().returned();r.first();NativeXiaomiOrderPreviewProtocol.Confirmation second=r.second();
            Object token=seal(r.p);check(token!=null&&token==seal(r.p),"same held seal object");
            reject(()->r.p.pendingDeadline(r.offer),"completed transition no longer pending");
            Map<String,Object> result=r.p.candidate(second.frame,1300);noAuthority(result);
            Map<String,Object> sealed=map(result.get("confirmation_transition_seal"));
            check(((Number)sealed.get("first_read_accepted_elapsed_ms")).longValue()==1210,"accepted first-read clock");
            check(((Number)sealed.get("sealed_elapsed_ms")).longValue()==1260,"second read seals before original deadline");
            check(((Number)sealed.get("original_transition_deadline_elapsed_ms")).longValue()==END,"unchanged interval");
            Map<String,Object> transition=map(sealed.get("original_transition"));
            check(RUN.equals(transition.get("model_run_id"))&&ACTION.equals(transition.get("action_sha256"))
                    &&RECEIPT.equals(transition.get("original_action_receipt_sha256")),"original effect provenance retained");
            check(Boolean.FALSE.equals(sealed.get("grants_action_authority")),"seal has no input authority");
            reject(()->r.p.candidate(second.frame,1301),"immediate candidate consumed once");
        });
        one("late_first_read_publication_cannot_backdate_capture",()->{
            Rig r=new Rig().returned();
            reject(()->r.p.inspectConfirmation(page(frame(11,1200)),END),"now exactly original deadline rejected");
            Rig after=new Rig().returned();
            reject(()->after.p.inspectConfirmation(page(frame(11,1200)),END+1),"late publication rejected");
        });
        one("second_read_capture_and_publication_each_obey_original_deadline",()->{
            Rig a=new Rig().returned();a.first();
            reject(()->a.p.inspectConfirmation(page(frame(12,END)),END),"capture at end rejected");
            Rig b=new Rig().returned();b.first();
            reject(()->b.p.inspectConfirmation(page(frame(12,END-1)),END),"publication at end rejected");
        });
        one("second_read_must_start_after_accepted_first_read",()->{
            Rig r=new Rig().returned();r.first();
            reject(()->r.p.inspectConfirmation(page(frame(12,1205)),1220),"precollected second read refused");
        });
        one("second_read_requires_a_distinct_observation",()->{
            Rig r=new Rig().returned();r.first();
            reject(()->r.p.inspectConfirmation(page(frame(11,1250)),1260),"same observation not independent");
        });
        one("first_navigation_may_change_window_but_second_read_may_not",()->{
            Rig r=new Rig().returned();
            r.p.inspectConfirmation(page(frame(identity(),11,1200,346,0)),1210);
            check(r.p.pendingDeadline(r.offer)==END,"new destination window accepted only for original navigation");
            reject(()->r.p.inspectConfirmation(page(frame(identity(),12,1250,347,0)),1260),"second window swap rejected");
        });
        one("second_read_layout_or_value_change_refuses_seal",()->{
            Rig r=new Rig().returned();r.first();
            reject(()->r.p.inspectConfirmation(page(frame(12,1250),"AX3000T","白色",1,1,"CNY","163.00","171.00",hash(81)),1260),
                    "different complete layout refused");
            Rig other=new Rig().returned();other.first();
            reject(()->other.p.inspectConfirmation(page(frame(12,1250),"AX3000T","白色",1,1,"CNY","163.00","172.00",hash(80)),1260),
                    "different actual total refused");
        });
        for(final String key:Arrays.asList("task_id","owner_sha256","goal_sha256","execution_target_sha256",
                "authorization_sha256","selection_sha256","installed_set_sha256","profile_target_sha256",
                "user_id","user_serial","full_uid","profile_task_id","profile_parent_task_id","profile_task_token_id",
                "background_generation","display_id")) {
            one("each_original_identity_field_remains_bound_"+key,()->{
                Rig r=new Rig().returned();r.first();Map<String,Object> changed=identity();Object old=changed.get(key);
                changed.put(key,old instanceof Integer?Integer.valueOf(((Integer)old)+1):
                        key.endsWith("_id")&&"task_id".equals(key)?id(900):
                        key.endsWith("_sha256")?hash(900):"99999999-9999-4999-8999-999999999999");
                reject(()->r.p.inspectConfirmation(page(frame(changed,12,1250,345,0)),1260),"identity "+key);
            });
        }
        one("no_extra_confirmation_read_can_extend_sealed_transition",()->{
            Rig r=new Rig().returned();r.sealed();
            reject(()->r.p.inspectConfirmation(page(frame(13,1300)),1310),"third transition read is not another seal");
        });
        one("final_read_requires_private_live_seal_not_a_map",()->{
            Rig r=new Rig().returned();r.sealed();
            privateSourceConstructor(nested("ConfirmationSeal"));
            privateSourceConstructor(nested("FinalConfirmationRead"));
            reject(()->recheck(r.p,null,page(frame(13,15000)),15010),"missing seal refused by production method");
        });
        one("foreign_live_seal_with_identical_values_is_refused",()->{
            Rig r=new Rig().returned();r.sealed();Rig other=new Rig().returned();Object foreign=other.sealed();
            reject(()->recheck(r.p,foreign,page(frame(13,15000)),15010),"issuer identity, not serialized equality");
        });
        one("post_seal_read_can_finish_after_13s_inside_unchanged_task_and_lease",()->{
            Rig r=new Rig().returned();Object token=r.sealed();
            NativeXiaomiOrderPreviewProtocol.Confirmation fresh=page(frame(13,15000));
            Object read=recheck(r.p,token,fresh,15010);
            reject(()->r.p.candidate(fresh.frame,15011),"legacy candidate cannot bypass the typed final read");
            Map<String,Object> result=finalCandidate(r.p,read,fresh.frame,15020);noAuthority(result);
            Map<String,Object> proof=map(result.get("final_confirmation_recheck"));
            check(Boolean.TRUE.equals(proof.get("read_only"))&&Boolean.FALSE.equals(proof.get("navigation_interval_reopened")),
                    "later read does not reopen input interval");
            check(((Number)proof.get("original_transition_deadline_elapsed_ms")).longValue()==END,"deadline evidence unchanged");
            check(id(13).equals(map(result.get("current_frame")).get("observation_id")),"result uses new fresh frame");
            reject(()->finalCandidate(r.p,read,fresh.frame,15021),"same read cannot be consumed twice");
            reject(()->recheck(r.p,token,page(frame(14,16000)),16010),"candidate consumption cannot renew read");
        });
        one("late_old_frame_without_final_read_still_refused",()->{
            Rig r=new Rig().returned();r.first();NativeXiaomiOrderPreviewProtocol.Confirmation second=r.second();
            reject(()->r.p.candidate(second.frame,END),"no plain old-frame extension");
        });
        one("post_seal_read_must_be_later_than_seal_and_current_observation",()->{
            Rig r=new Rig().returned();Object token=r.sealed();
            reject(()->recheck(r.p,token,page(frame(13,1260)),15010),"capture at seal time refused");
            Rig other=new Rig().returned();Object token2=other.sealed();
            reject(()->recheck(other.p,token2,page(frame(12,15000)),15010),"reused observation id refused");
        });
        one("post_seal_window_or_rotation_change_refused",()->{
            Rig r=new Rig().returned();Object token=r.sealed();
            reject(()->recheck(r.p,token,page(frame(identity(),13,15000,346,0)),15010),"fresh window swap refused");
            Rig other=new Rig().returned();Object token2=other.sealed();
            reject(()->recheck(other.p,token2,page(frame(identity(),13,15000,345,1)),15010),"fresh rotation swap refused");
        });
        one("post_seal_owner_or_total_change_refused",()->{
            Rig r=new Rig().returned();Object token=r.sealed();Map<String,Object> changed=identity();changed.put("profile_target_sha256",hash(999));
            reject(()->recheck(r.p,token,page(frame(changed,13,15000,345,0)),15010),"fresh profile mismatch");
            Rig other=new Rig().returned();Object token2=other.sealed();
            reject(()->recheck(other.p,token2,page(frame(13,15000),"AX3000T","白色",1,1,"CNY","163.00","172.00",hash(80)),15010),
                    "fresh changed total within budget still refused");
        });
        one("duplicate_final_read_is_refused_and_does_not_renew_original_read",()->{
            Rig r=new Rig().returned();Object token=r.sealed();
            NativeXiaomiOrderPreviewProtocol.Confirmation first=page(frame(13,15000));Object read=recheck(r.p,token,first,15010);
            reject(()->recheck(r.p,token,page(frame(14,16000)),16010),"no second final-read slot");
            reject(()->finalCandidate(r.p,read,first.frame,16011),"refused protocol cannot use earlier read");
        });
        one("final_candidate_binds_exact_frame_read_and_clock",()->{
            Rig r=new Rig().returned();Object token=r.sealed();
            NativeXiaomiOrderPreviewProtocol.Confirmation fresh=page(frame(13,15000));Object read=recheck(r.p,token,fresh,15010);
            reject(()->finalCandidate(r.p,read,frame(13,15000),15011),"equal serialized Frame is not original held frame");
            reject(()->finalCandidate(r.p,read,fresh.frame,15009),"clock cannot precede accepted read");
            noAuthority(finalCandidate(r.p,read,fresh.frame,15020));
        });
        one("foreign_final_read_is_not_a_current_candidate",()->{
            Rig r=new Rig().returned();Object token=r.sealed();
            NativeXiaomiOrderPreviewProtocol.Confirmation fresh=page(frame(13,15000));Object read=recheck(r.p,token,fresh,15010);
            Rig other=new Rig().returned();Object token2=other.sealed();Object foreign=recheck(other.p,token2,page(frame(13,15000)),15010);
            reject(()->finalCandidate(r.p,foreign,fresh.frame,15020),"foreign read rejected despite equal contents");
            noAuthority(finalCandidate(r.p,read,fresh.frame,15020));
        });
        one("task_and_lease_deadlines_bound_both_reads_and_candidate",()->{
            Rig task=new Rig(5000,90000).returned();check(task.p.pendingDeadline(task.offer)==5000,"task caps transition");
            task.first();task.second();Object token=seal(task.p);
            reject(()->recheck(task.p,token,page(frame(13,4990)),5000),"task deadline not extended");
            Rig lease=new Rig(100000,5000).returned();check(lease.p.pendingDeadline(lease.offer)==5000,"lease caps transition");
            lease.first();lease.second();Object token2=seal(lease.p);
            NativeXiaomiOrderPreviewProtocol.Confirmation fresh=page(frame(13,4000));Object read=recheck(lease.p,token2,fresh,4010);
            reject(()->finalCandidate(lease.p,read,fresh.frame,5000),"candidate cannot outlive lease");
        });
        one("sealed_token_is_revoked_by_refusal_or_retirement",()->{
            Rig r=new Rig().returned();Object token=r.sealed();r.p.failedAttempt("authored cancellation");
            reject(()->recheck(r.p,token,page(frame(13,15000)),15010),"refused live state invalidates retained object");
            Rig other=new Rig().returned();Object token2=other.sealed();other.p.retire();
            reject(()->recheck(other.p,token2,page(frame(13,15000)),15010),"retired live state invalidates retained object");
        });
        one("candidate_is_deeply_immutable_and_not_a_success_claim",()->{
            Rig r=new Rig().returned();r.first();NativeXiaomiOrderPreviewProtocol.Confirmation second=r.second();
            Map<String,Object> result=r.p.candidate(second.frame,1300);noAuthority(result);
            boolean denied=false;try{result.put("order_submitted",true);}catch(UnsupportedOperationException expected){denied=true;}
            check(denied,"top-level immutable");
            denied=false;try{map(result.get("confirmation")).put("confirmation_total","1");}catch(UnsupportedOperationException expected){denied=true;}
            check(denied,"nested evidence immutable");
        });
    }

    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("baseline|candidate OUT_JSON");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit mode");
        common();if(candidate)candidate();else baseline();
        boolean passed=true;for(JSONObject row:cases)passed&=row.getBoolean("passed");
        JSONObject report=new JSONObject().put("schema","hepta.xiaomi-confirmation-transition.authored-host.v1")
                .put("mode",args[0]).put("passed",passed).put("case_count",cases.size()).put("assertions",assertions)
                .put("fixture_kind","authored_pure_protocol_values_not_device_pages")
                .put("actual_confirmation_page_observed",false).put("reader_qualified",false)
                .put("action_guard_created",false).put("phone_operations",0).put("model_runs",0)
                .put("business_success_claimed",false).put("private_state_injected",false).put("cases",cases);
        Path output=Paths.get(args[1]);Files.write(output,(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(report.toString());if(!passed)System.exit(1);
    }
}
