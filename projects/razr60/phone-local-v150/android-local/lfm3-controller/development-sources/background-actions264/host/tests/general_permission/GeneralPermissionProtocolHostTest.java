package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Authored HOST requests only. No root/socket/Android service or phone runs. */
public final class GeneralPermissionProtocolHostTest {
    static final String GEN="12345678-1234-1234-1234-123456789abc";
    static final String PREP="22345678-1234-1234-1234-123456789abc";
    static final String TASK="0123456789abcdef0123456789abcdef";
    static final String OWNER=repeat('a'),AUTH=repeat('b'),GOAL=repeat('c');
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<>();
    interface Checked{void run()throws Exception;}
    static String repeat(char c){char[] s=new char[64];Arrays.fill(s,c);return new String(s);}
    static void ok(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void test(String name,Checked body)throws Exception{int before=assertions;body.run();Map<String,Object> r=new LinkedHashMap<>();r.put("name",name);r.put("passed",true);r.put("assertions",assertions-before);cases.add(r);}
    static void refuses(Checked body,String code)throws Exception{
        try{body.run();throw new AssertionError("expected refusal "+code);}catch(BrokerProtocol.Refusal e){ok(code==null||code.equals(e.code),"wrong refusal "+e.code+" expected "+code);}
    }
    static ProfileTarget target(String pkg){return new ProfileTarget(new ProfileIdentity(10,11,0,ProfileIdentity.MANAGED),1012345,pkg,
            pkg+"/"+pkg+".Main",1,Collections.singletonMap("base",repeat('d')),Collections.singleton(repeat('e')));}
    static final ProfileTarget TARGET=target(ProfileTarget.CTRIP);
    static final PublicOwnGroupPolicy.Scope SCOPE=new PublicOwnGroupPolicy.Scope(TASK,OWNER,GEN,10481,TARGET,1000,301000,7);
    static BrokerProtocol.Config config(boolean general)throws Exception{
        List<String> a=new ArrayList<>(Arrays.asList("--socket","hepta-bg-"+GEN,"--owner-uid","10481","--generation",GEN,
                "--allowed-packages",TARGET.packageName,"--ttl-ms","300000","--expires-elapsed-ms","301000",
                "--profile-target",TARGET.wire(),"--public-own-group-scope",SCOPE.wire(),"--retained-cleanup-token-sha256",repeat('f')));
        if(general)a.addAll(Arrays.asList("--general-app-lease-v1",GeneralAppTarget.known(TARGET).wire()));
        return BrokerProtocol.Config.parse(a.toArray(new String[0]));
    }
    static Map<String,Object> request(String op){
        Map<String,Object> m=new LinkedHashMap<>();m.put("version",7L);m.put("op",op);m.put("request_id",UUID.randomUUID().toString());
        m.put("generation",GEN);m.put("deadline_elapsed_ms",4000L);m.put("package",TARGET.packageName);m.put("target_sha256",TARGET.sha256);
        m.put("display_scope_sha256",SCOPE.sha256);m.put("owner_task_id",TASK);m.put("owner_sha256",OWNER);
        m.put("authorization_sha256",AUTH);m.put("owner_goal_sha256",GOAL);m.put("preparation_id",PREP);
        m.put("preparation_started_elapsed_ms",1100L);m.put("preparation_deadline_elapsed_ms",22600L);
        if(op.equals("prepare"))m.put("controller_ui_locator",PublicPermissionControllerUi.fromMainActivityButton(10481,42,9,0,900,OWNER).wire());
        if(op.equals("permission_window")){m.put("window_id",42L);m.put("task_id",1000147L);}return m;
    }
    static byte[] bytes(Map<String,Object> m){return new JSONObject(m).toString().getBytes(StandardCharsets.UTF_8);}
    static BrokerProtocol.Request parsed(Map<String,Object> m)throws Exception{return BrokerProtocol.Request.parse(bytes(m));}
    static Map<String,Object> legacy(String op){Map<String,Object> m=new LinkedHashMap<>();m.put("version",4L);m.put("op",op);
        m.put("request_id",UUID.randomUUID().toString());m.put("generation",GEN);m.put("deadline_elapsed_ms",4000L);
        m.put("target_sha256",TARGET.sha256);m.put("display_scope_sha256",SCOPE.sha256);
        if(op.equals("prepare"))m.put("package",TARGET.packageName);return m;}
    static void sources(Path jar)throws Exception{
        for(String name:Arrays.asList("BrokerProtocol","BrokerProtocol$Request","BrokerProtocol$Receipts","PublicPermissionControllerUi",
                "ProfilePermissionTransient","PermissionWindowObservation","BackgroundDisplayBroker")){
            Class<?> c=Class.forName("org.trillionnium.hepta.background."+name,false,GeneralPermissionProtocolHostTest.class.getClassLoader());
            ok(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"full JAR CodeSource: "+name);
        }
    }
    static void candidate()throws Exception{
        final BrokerProtocol.Config config=config(true);
        test("four_closed_typed_requests_authenticate_same_original_scope",()->{
            for(String op:Arrays.asList("prepare","prepare_state","permission_window","prepare_done")){
                BrokerProtocol.Request r=parsed(request(op));r.authenticate(config,10481);r.checkDeadline(1200,301000);
                ok(r.version==7&&op.equals(r.operation)&&r.generalPermission!=null&&r.generalBack==null,"distinct typed request");
            }
        });
        test("legacy_general_prepare_stays_rejected",()->refuses(()->parsed(legacy("prepare")).authenticate(config,10481),"GENERAL_APP_LEGACY_INPUT_NOT_ALLOWED"));
        test("legacy_known_profile_prepare_still_accepted",()->parsed(legacy("prepare")).authenticate(config(false),10481));
        test("typed_domain_refuses_non_general_lease",()->refuses(()->parsed(request("prepare")).authenticate(config(false),10481),"GENERAL_PERMISSION_LEASE_MISMATCH"));
        test("kernel_peer_uid_remains_decisive",()->refuses(()->parsed(request("prepare")).authenticate(config,10482),"CALLER_UID_MISMATCH"));
        for(String key:Arrays.asList("owner_task_id","owner_sha256","target_sha256","display_scope_sha256","generation"))test("wrong_"+key,()->{
            Map<String,Object> m=request("prepare_state");m.put(key,key.equals("owner_task_id")?"1123456789abcdef0123456789abcdef":key.equals("generation")?PREP:repeat('9'));
            refuses(()->parsed(m).authenticate(config,10481),null);
        });
        for(String op:Arrays.asList("back","general_app_back","click","allow","grant","calendar_date","profile_notes_create","close","launch","window"))
            test("typed_domain_cannot_call_"+op,()->refuses(()->parsed(request(op)),"GENERAL_PERMISSION_FIELDS"));
        test("closed_fields_refuse_missing_extra_and_cross_domain_keys",()->{
            for(String key:request("prepare_state").keySet()){Map<String,Object> m=request("prepare_state");m.remove(key);refuses(()->parsed(m),null);}
            for(String key:Arrays.asList("payload","attempt_id","model_run_id","window_ownership_wire","permission_name","controller_ui_locator")){
                Map<String,Object> m=request("prepare_state");m.put(key,"unexpected");refuses(()->parsed(m),null);
            }
        });
        test("window_fields_only_on_permission_window",()->{
            Map<String,Object> m=request("permission_window");m.remove("task_id");refuses(()->parsed(m),"GENERAL_PERMISSION_FIELDS");
            Map<String,Object> a=request("prepare_done");a.put("window_id",42L);a.put("task_id",1000147L);refuses(()->parsed(a),"GENERAL_PERMISSION_FIELDS");
            for(long w:new long[]{-1,2147483648L}){Map<String,Object> bad=request("permission_window");bad.put("window_id",w);refuses(()->parsed(bad),null);}
        });
        test("controller_locator_required_and_original_owner_bound",()->{
            Map<String,Object> m=request("prepare");m.remove("controller_ui_locator");refuses(()->parsed(m),"GENERAL_PERMISSION_FIELDS");
            Map<String,Object> a=request("prepare");a.put("controller_ui_locator",PublicPermissionControllerUi.fromMainActivityButton(10481,42,9,0,900,repeat('9')).wire());
            refuses(()->parsed(a),"GENERAL_PERMISSION_CONTROLLER_OWNER");
            Map<String,Object> b=request("prepare");b.put("controller_ui_locator",PublicPermissionControllerUi.fromMainActivityButton(10482,42,9,0,900,OWNER).wire());
            refuses(()->parsed(b).authenticate(config,10481),"GENERAL_PERMISSION_CONTROLLER_UID");
        });
        test("sequence_reuses_original_identity_without_renewal",()->{
            GeneralAppPermissionRequest first=parsed(request("prepare")).generalPermission;
            GeneralAppPermissionRequest.Sequence sequence=new GeneralAppPermissionRequest.Sequence(first,config,1200);
            for(String op:Arrays.asList("prepare_state","permission_window","prepare_done"))sequence.require(parsed(request(op)).generalPermission,config,1300,true);
            refuses(()->sequence.require(parsed(request("prepare")).generalPermission,config,1400,true),"GENERAL_PERMISSION_PREPARATION_RETIRED");
            refuses(()->sequence.require(parsed(request("prepare_state")).generalPermission,config,1400,false),"GENERAL_PERMISSION_PREPARATION_RETIRED");
        });
        for(String key:Arrays.asList("preparation_id","authorization_sha256","owner_goal_sha256","preparation_started_elapsed_ms","preparation_deadline_elapsed_ms"))
            test("sequence_rejects_changed_"+key,()->{
                GeneralAppPermissionRequest.Sequence sequence=new GeneralAppPermissionRequest.Sequence(parsed(request("prepare")).generalPermission,config,1200);
                Map<String,Object> m=request("prepare_state");
                if(key.equals("preparation_id"))m.put(key,GEN);
                else if(key.endsWith("started_elapsed_ms"))m.put(key,1101L);
                else if(key.endsWith("deadline_elapsed_ms"))m.put(key,22599L);
                else m.put(key,repeat('8'));
                refuses(()->sequence.require(parsed(m).generalPermission,config,1300,true),"GENERAL_PERMISSION_SEQUENCE_CHANGED");
            });
        test("deadline_overflow_future_expiry_and_cleanup_reserve_refuse",()->{
            for(long now:new long[]{1099,4000,22600})refuses(()->new GeneralAppPermissionRequest.Sequence(parsed(request("prepare")).generalPermission,config,now),"GENERAL_PERMISSION_PREPARATION_EXPIRED");
            Map<String,Object> overflow=request("prepare");overflow.put("preparation_started_elapsed_ms",Long.MAX_VALUE-10);overflow.put("preparation_deadline_elapsed_ms",Long.MAX_VALUE);overflow.put("deadline_elapsed_ms",Long.MAX_VALUE);refuses(()->parsed(overflow),"GENERAL_PERMISSION_DEADLINE");
            Map<String,Object> large=request("prepare");large.put("preparation_deadline_elapsed_ms",22601L);refuses(()->parsed(large),"GENERAL_PERMISSION_DEADLINE");
            Map<String,Object> reserve=request("prepare");reserve.put("preparation_started_elapsed_ms",270000L);reserve.put("preparation_deadline_elapsed_ms",280000L);reserve.put("deadline_elapsed_ms",275000L);
            refuses(()->parsed(reserve).authenticate(config,10481),"GENERAL_PERMISSION_LEASE_MISMATCH");
            BrokerProtocol.Request r=parsed(request("prepare"));refuses(()->r.checkDeadline(4000,301000),"REQUEST_EXPIRED");
        });
        test("typed_receipt_is_closed_and_never_action_authority",()->{
            GeneralAppPermissionRequest p=parsed(request("prepare_state")).generalPermission;
            Map<String,Object> original=p.evidence();p.requireEvidence(original);
            for(String key:Arrays.asList("permission_grant_supported","business_model_decision","permission_input_authorized","serialized_evidence_is_authority")){
                ok(Boolean.FALSE.equals(original.get(key)),"no authority: "+key);Map<String,Object> m=new LinkedHashMap<>(original);m.put(key,true);
                refuses(()->p.requireEvidence(m),"GENERAL_PERMISSION_RECEIPT_CHANGED");
            }
            Map<String,Object> extra=new LinkedHashMap<>(original);extra.put("foreign",false);refuses(()->p.requireEvidence(extra),"GENERAL_PERMISSION_RECEIPT_FIELDS");
            for(String key:Arrays.asList("request_id","owner_sha256","preparation_id","authorization_sha256","owner_goal_sha256","operation")){
                Map<String,Object> m=new LinkedHashMap<>(original);m.put(key,"wrong");refuses(()->p.requireEvidence(m),"GENERAL_PERMISSION_RECEIPT_CHANGED");
            }
            Map<String,Object> number=new LinkedHashMap<>(original);number.put("preparation_started_elapsed_ms",1100.0);refuses(()->p.requireEvidence(number),"GENERAL_PERMISSION_RECEIPT_CHANGED");
        });
        test("request_replay_is_exact_and_bounded_to_profile_capacity",()->{
            BrokerProtocol.Receipts receipts=new BrokerProtocol.Receipts();BrokerProtocol.Request first=parsed(request("prepare"));byte[] answer="original read receipt".getBytes(StandardCharsets.UTF_8);
            receipts.remember(first,answer);ok(Arrays.equals(answer,receipts.replay(first)),"same bytes replay stored reply");
            Map<String,Object> changed=request("prepare");changed.put("request_id",first.requestId);changed.put("owner_goal_sha256",repeat('9'));
            refuses(()->receipts.replay(parsed(changed)),"REQUEST_ID_REUSED");
            for(int i=1;i<511;i++)receipts.remember(parsed(request("prepare_state")),answer);
            refuses(()->receipts.remember(parsed(request("prepare_state")),answer),"SESSION_REQUEST_LIMIT");
        });
        test("duplicate_json_and_invalid_utf8_refuse",()->{
            String text=new String(bytes(request("prepare_state")),StandardCharsets.UTF_8);
            refuses(()->BrokerProtocol.Request.parse((text.substring(0,text.length()-1)+",\"version\":7}").getBytes(StandardCharsets.UTF_8)),"DUPLICATE_FIELD");
            refuses(()->BrokerProtocol.Request.parse(new byte[]{(byte)0xff}),"INVALID_UTF8");
        });
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("baseline|candidate fullJar outputJson");
        Path jar=Paths.get(args[1]).toRealPath();sources(jar);
        if(args[0].equals("candidate")){ok(Paths.get(GeneralAppPermissionRequest.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"new class full JAR");candidate();}
        else if(args[0].equals("baseline")){
            test("baseline_has_no_typed_general_permission_domain",()->{try{Class.forName("org.trillionnium.hepta.background.GeneralAppPermissionRequest");throw new AssertionError("new domain already in baseline");}catch(ClassNotFoundException expected){ok(true,"new class absent");}refuses(()->parsed(request("prepare")),"REQUEST_FIELDS");});
            test("baseline_general_legacy_prepare_refuses",()->refuses(()->parsed(legacy("prepare")).authenticate(config(true),10481),"GENERAL_APP_LEGACY_INPUT_NOT_ALLOWED"));
        }else throw new IllegalArgumentException(args[0]);
        JSONObject out=new JSONObject().put("schema","hepta.general-permission-next.protocol-host.v1").put("mode",args[0]).put("passed",true)
                .put("case_count",cases.size()).put("assertions",assertions).put("cases",cases).put("full_product_jar",jar.toString())
                .put("production_classes_shadowed",false).put("android_runtime_executed",false).put("phone_operations",0)
                .put("fixture_identities_are_synthetic",true).put("permission_input_executed",false);
        Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
