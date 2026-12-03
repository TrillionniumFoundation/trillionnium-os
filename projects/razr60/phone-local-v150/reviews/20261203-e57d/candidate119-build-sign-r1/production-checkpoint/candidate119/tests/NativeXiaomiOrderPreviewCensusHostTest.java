package org.trillionnium.hepta.local;

import java.util.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import static org.trillionnium.hepta.local.NativeActionSnapshotCheck.*;

/** Synthetic complete-census currentness regressions, never real UI qualification. */
public final class NativeXiaomiOrderPreviewCensusHostTest {
    interface Work{void run();}
    static int assertions,cases;
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void reject(Work run){boolean refused=false;try{run.run();}catch(IllegalArgumentException expected){refused=true;}check(refused,"expected refusal");}
    static void one(String name,Work run){try{run.run();cases++;}catch(Throwable error){throw new AssertionError(name,error);}}
    static String h(int n){return String.format(Locale.ROOT,"%064x",n);}
    static String id(int n){return String.format(Locale.ROOT,"%032x",n);}
    static Map<String,Object> identity(){
        Map<String,Object> e=new TreeMap<String,Object>();e.put("task_id",id(1));e.put("origin_observation_id",id(2));int n=10;
        for(String k:Arrays.asList("owner_sha256","target_sha256","authorization_sha256","selection_sha256","installed_set_sha256","goal_sha256","profile_target_sha256"))e.put(k,h(n++));
        e.put("background_generation","00000000-0000-0000-0000-000000000001");
        e.put("profile_user_id",10);e.put("profile_user_serial",10L);e.put("profile_full_uid",1010250);
        e.put("profile_task_id",100);e.put("profile_parent_task_id",99);e.put("profile_task_token_id","00000000-0000-0000-0000-000000000002");return e;
    }
    static Map<String,Object> envelope(long at){Map<String,Object> e=identity();e.put("package",XIAOMI);e.put("display_id",7);e.put("window_id",55);
        e.put("rotation",0);e.put("width",100);e.put("height",100);e.put("root_bounds",Arrays.asList(0,0,100,100));
        e.put("window_metadata_sha256",h(31));e.put("reported_windows_sha256",h(32));e.put("reported_windows_complete",true);
        e.put("ime_visibility","hidden");e.put("captured_elapsed_ms",at);e.put("full_native_complete",true);e.put("visited",3);
        for(String k:Arrays.asList("pending","node_omissions","text_omissions","child_omissions"))e.put(k,0);return e;}
    static Map<String,Object> node(String path,String label,boolean editable,boolean click,int children){
        Map<String,Object> e=new TreeMap<String,Object>();e.put("path",path);e.put("parent_class","0".equals(path)?"":"android.widget.FrameLayout");
        e.put("package",XIAOMI);e.put("window_id",55);e.put("class","0".equals(path)?"android.widget.FrameLayout":editable?"android.widget.EditText":"android.widget.TextView");
        e.put("view_id","");e.put("text",label);e.put("description","");e.put("label",label);e.put("ref_signature_sha256",h(path.equals("0/0")?50:51));
        e.put("bounds","0".equals(path)?Arrays.asList(0,0,100,100):"0/0".equals(path)?Arrays.asList(10,10,80,30):Arrays.asList(10,40,80,60));
        e.put("visible",true);e.put("enabled",true);e.put("clickable",click);e.put("editable",editable);e.put("scrollable",false);
        e.put("focused",false);e.put("password",false);e.put("selected",false);e.put("checkable",false);e.put("checked",false);
        e.put("children",children);e.put("scroll_actions","");e.put("ime_enter","");e.put("input_sha256",editable?h(52):null);e.put("action_click",click);
        check(e.keySet().equals(NK),"complete actual Node schema fixture");return e;
    }
    static List<Map<String,Object>> rows(String purpose){return Arrays.asList(node("0","",false,false,2),
            node("0/0",PREVIEW_VARIANT.equals(purpose)?"白色":PREVIEW_QUANTITY.equals(purpose)?"2":"到确认页",PREVIEW_QUANTITY.equals(purpose),!PREVIEW_QUANTITY.equals(purpose),0),
            node("0/1","Xiaomi路由器AX3000T",false,false,0));}
    static Snapshot snapshot(String purpose,long at){return snapshot(envelope(at),rows(purpose));}
    static Snapshot snapshot(Map<String,Object> e,List<Map<String,Object>> rows){List<Node> values=new ArrayList<Node>();for(Map<String,Object> row:rows)values.add(new Node(row));return new Snapshot(e,values);}
    static Intent intent(String purpose){return new Intent(purpose,XIAOMI,"0/0",PREVIEW_VARIANT.equals(purpose)?"白色":PREVIEW_QUANTITY.equals(purpose)?"2":"到确认页",
            h(50),id(60),"n7",h(61),h(62),identity(),1100,9000,PREVIEW_QUANTITY.equals(purpose)?"1":null);}
    static void compareGood(String p){Map<String,Object> result=compare(intent(p),snapshot(p,1000),snapshot(p,1500),1600);
        check(p.equals(result.get("purpose")),"exact typed purpose");
        check(Boolean.FALSE.equals(result.get("grants_dispatch"))&&Boolean.FALSE.equals(result.get("business_verified")),"predicate remains non-authority");
        check(Boolean.FALSE.equals(result.get("sku_page_or_confirmation_route_proved_by_comparator")),"equality never qualifies page or checkout route");
        check(Collections.singletonList("0").equals(result.get("protected_subtrees")),"whole owned app census protected");}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("exact unchanged SDK jar required");
        Path sdk=Paths.get(args[0]).toRealPath();
        Path source=Paths.get(ObservationCaptureEvidence.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        check(sdk.equals(source),"supporting production class from actual SDK118, no Android ports");
        one("three_typed_exact_owned_census_comparisons",()->{compareGood(PREVIEW_VARIANT);compareGood(PREVIEW_QUANTITY);compareGood(PREVIEW_CONFIRM);});
        one("no_original_history_no_offer",()->reject(()->new Intent(PREVIEW_CONFIRM,XIAOMI,"0/0","到确认页",h(50),id(60),"n7",h(61),null,identity(),1100,9000)));
        one("wrong_package_and_unknown_purpose_refused",()->{
            reject(()->new Intent(PREVIEW_CONFIRM,CTRIP,"0/0","到确认页",h(50),id(60),"n7",h(61),h(62),identity(),1100,9000));
            reject(()->new Intent("preview_submit_order",XIAOMI,"0/0","提交订单",h(50),id(60),"n7",h(61),h(62),identity(),1100,9000));
        });
        one("explicit_profile10_and_original_full_identity",()->{
            Map<String,Object> wrong=identity();wrong.put("profile_user_serial",11L);reject(()->new Intent(PREVIEW_CONFIRM,XIAOMI,"0/0","到确认页",h(50),id(60),"n7",h(61),h(62),wrong,1100,9000));
            Map<String,Object> incomplete=identity();incomplete.remove("profile_task_token_id");reject(()->new Intent(PREVIEW_CONFIRM,XIAOMI,"0/0","到确认页",h(50),id(60),"n7",h(61),h(62),incomplete,1100,9000));
        });
        one("quantity_is_exact_one_not_owner_free_text",()->{
            for(String text:Arrays.asList((String)null,"2","01","1\n","1;提交订单"))reject(()->new Intent(PREVIEW_QUANTITY,XIAOMI,"0/0","2",h(50),id(60),"n7",h(61),h(62),identity(),1100,9000,text));
        });
        one("every_original_identity_field_must_match_fresh",()->{
            for(String key:identity().keySet()){
                Map<String,Object> e=envelope(1500);Object v=e.get(key);e.put(key,v instanceof Integer?((Integer)v)+1:v instanceof Long?((Long)v)+1L:
                        String.valueOf(v).length()==64?h(999):String.valueOf(v).length()==32?id(999):"00000000-0000-0000-0000-000000000999");
                reject(()->compare(intent(PREVIEW_CONFIRM),snapshot(PREVIEW_CONFIRM,1000),snapshot(e,rows(PREVIEW_CONFIRM)),1600));
            }
        });
        one("each_complete_node_own_fact_checked_no_unrelated_branch_exception",()->{
            for(int which:new int[]{0,1,2})for(String key:Arrays.asList("text","description","selected","checked","focused","view_id","input_sha256")){
                List<Map<String,Object>> a=rows(PREVIEW_CONFIRM);Map<String,Object> n=a.get(which);
                n.put(key,key.equals("input_sha256")?h(999):n.get(key) instanceof Boolean?!((Boolean)n.get(key)):String.valueOf(n.get(key))+"changed");
                reject(()->compare(intent(PREVIEW_CONFIRM),snapshot(PREVIEW_CONFIRM,1000),snapshot(envelope(1500),a),1600));
            }
        });
        one("truncated_missing_pending_and_ime_are_not_current",()->{
            for(String key:Arrays.asList("pending","node_omissions","text_omissions","child_omissions")){
                Map<String,Object> e=envelope(1500);e.put(key,1);reject(()->snapshot(e,rows(PREVIEW_CONFIRM)));
            }
            Map<String,Object> e=envelope(1500);e.put("full_native_complete",false);reject(()->snapshot(e,rows(PREVIEW_CONFIRM)));
            Map<String,Object> ime=envelope(1500);ime.put("ime_visibility","shown");reject(()->snapshot(ime,rows(PREVIEW_CONFIRM)));
            reject(()->snapshot(envelope(1500),rows(PREVIEW_CONFIRM).subList(0,2)));
        });
        one("same_legacy_action_time_budget",()->{
            for(long now:new long[]{1499,9000,10000})reject(()->compare(intent(PREVIEW_CONFIRM),snapshot(PREVIEW_CONFIRM,1000),snapshot(PREVIEW_CONFIRM,1500),now));
            reject(()->compare(intent(PREVIEW_CONFIRM),snapshot(PREVIEW_CONFIRM,1200),snapshot(PREVIEW_CONFIRM,1500),1600));
        });
        one("current_target_not_other_variant",()->{
            List<Map<String,Object>> values=rows(PREVIEW_VARIANT);values.get(1).put("text","黑色");values.get(1).put("label","黑色");
            Intent wrong=new Intent(PREVIEW_VARIANT,XIAOMI,"0/0","黑色",h(50),id(60),"n7",h(61),h(62),identity(),1100,9000);
            reject(()->compare(wrong,snapshot(envelope(1000),values),snapshot(envelope(1500),values),1600));
        });
        one("noneditable_quantity_and_disabled_click_refused",()->{
            List<Map<String,Object>> a=rows(PREVIEW_QUANTITY);a.get(1).put("editable",false);reject(()->compare(intent(PREVIEW_QUANTITY),snapshot(envelope(1000),a),snapshot(envelope(1500),a),1600));
            List<Map<String,Object>> b=rows(PREVIEW_CONFIRM);b.get(1).put("action_click",false);reject(()->compare(intent(PREVIEW_CONFIRM),snapshot(envelope(1000),b),snapshot(envelope(1500),b),1600));
        });
        one("transaction_target_refused_even_with_same_census",()->{
            for(String label:Arrays.asList("提交订单","去支付","提 交 订单","提\u200B交订单","Pay now","确认购买")){
                List<Map<String,Object>> v=rows(PREVIEW_CONFIRM);v.get(1).put("text",label);v.get(1).put("label",label);
                Intent danger=new Intent(PREVIEW_CONFIRM,XIAOMI,"0/0",label,h(50),id(60),"n7",h(61),h(62),identity(),1100,9000);
                reject(()->compare(danger,snapshot(envelope(1000),v),snapshot(envelope(1500),v),1600));
            }
        });
        System.out.println("{\"schema\":\"hepta.candidate119.order-preview-census-host.v1\",\"all_pass\":true,\"cases\":"+cases+
                ",\"assertions\":"+assertions+",\"sdk118_dependencies_verified\":true,\"android_ports\":[],\"phone_operations\":0,"+
                "\"real_page_contract_qualified\":false,\"real_service_dispatch_tested\":false,\"business_verified\":false}");
    }
}
