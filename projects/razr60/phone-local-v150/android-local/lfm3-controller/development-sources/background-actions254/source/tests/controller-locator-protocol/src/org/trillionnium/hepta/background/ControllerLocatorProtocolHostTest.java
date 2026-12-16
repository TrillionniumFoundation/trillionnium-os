package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import org.json.JSONObject;

/** Runs the real producer, full broker parser, scope authentication and Binder
 * ownership contract. It never opens a socket or calls an Android service. */
public final class ControllerLocatorProtocolHostTest {
    static final String GEN="11111111-2222-3333-4444-555555555555";
    static final String CTRL="aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
    static final String RID="22222222-3333-4444-5555-666666666666";
    static int assertions;static final List<String> cases=new ArrayList<String>();
    interface Work { void run() throws Exception; }
    static String repeat(char ch,int size){char[] out=new char[size];Arrays.fill(out,ch);return new String(out);}
    static void yes(boolean ok,String detail){assertions++;if(!ok)throw new AssertionError(detail);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);}
    static void refuses(Work work,String code)throws Exception{
        try{work.run();throw new AssertionError("accepted "+code);}
        catch(BrokerProtocol.Refusal e){yes(code.equals(e.code),"wanted "+code+", got "+e.code);}
        catch(IllegalArgumentException e){yes(code.equals(e.getMessage()),"wanted "+code+", got "+e);}
    }
    static JSONObject cloneJson(JSONObject j)throws Exception{return new JSONObject(j.toString());}
    static BrokerProtocol.Request parse(JSONObject j)throws Exception{return BrokerProtocol.Request.parse(j.toString().getBytes(StandardCharsets.UTF_8));}
    static final class Fixture {
        int uid=10481,pid=6001,task=500,display=42,owned=43;
        long captured=2012448188L;
        String owner=repeat('a',64),controlGeneration=CTRL;
        String unique="virtual:com.android.shell,0,Hepta public own-group probe-"+CTRL+",141";
        String name="Hepta public own-group probe-"+CTRL;
        ProfileTarget target;
        PublicOwnGroupPolicy.Scope scope;
        Fixture() {
            target=new ProfileTarget(new ProfileIdentity(10,10L,0,"android.os.usertype.profile.MANAGED"),1010367,
                    ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/ctrip.business.splash.CtripSplashActivity",1L,
                    Collections.singletonMap("base",repeat('b',64)),Collections.singleton(repeat('c',64)));
            scope=new PublicOwnGroupPolicy.Scope(repeat('d',32),owner,GEN,uid,target,captured,captured+540000L,84);
        }
        Fixture(JSONObject f)throws Exception{
            this();uid=f.getInt("app_uid");pid=f.getInt("app_pid");task=f.getInt("controller_task_id");display=f.getInt("controller_display_id");owned=f.getInt("business_display_id");
            owner=f.getString("owner_sha256");controlGeneration=f.getString("controller_generation");
            unique=f.getString("controller_unique_id");name=f.getString("controller_name");
            target=ProfileTarget.fromWire(f.getString("profile_target_wire"));scope=PublicOwnGroupPolicy.Scope.fromWire(f.getString("scope_wire"));
            // The exact Start captured time was not persisted. Use scope creation
            // for this offline reconstructed request, never as a live capability.
            captured=scope.createdElapsedMs;
        }
        PublicPermissionControllerUi.Locator locator(){return PublicPermissionControllerUi.fromBackgroundControlButton(
                uid,pid,task,display,captured,owner,unique,name,controlGeneration);}
        JSONObject request()throws Exception{return request(locator().wire());}
        JSONObject request(String wire)throws Exception{return new JSONObject().put("version",4).put("request_id",RID)
                .put("generation",scope.generation).put("deadline_elapsed_ms",scope.createdElapsedMs+9000L)
                .put("op","prepare").put("package",target.packageName).put("target_sha256",target.sha256)
                .put("display_scope_sha256",scope.sha256).put("controller_ui_locator",wire);}
        BrokerProtocol.Config config()throws Exception{return BrokerProtocol.Config.parse(new String[]{
                "--socket","hepta-bg-"+scope.generation,"--owner-uid",Integer.toString(uid),"--generation",scope.generation,
                "--allowed-packages",target.packageName,"--ttl-ms",Long.toString(scope.expiresElapsedMs-scope.createdElapsedMs),
                "--expires-elapsed-ms",Long.toString(scope.expiresElapsedMs),"--profile-target",target.wire(),"--public-own-group-scope",scope.wire()});}
        PublicPermissionControllerUi.Session binding(){return new PublicPermissionControllerUi.Session(scope.sha256,scope.generation,owner,uid,10,scope.createdElapsedMs,scope.expiresElapsedMs);}
        PublicPermissionControllerUi.Task actual(Object token,String uniqueId,int physicalDisplay){
            String c=PublicPermissionControllerUi.BACKGROUND_COMPONENT;
            PublicPermissionControllerUi.BackgroundState state=new PublicPermissionControllerUi.BackgroundState(physicalDisplay,5,7040,uniqueId,name,true,0,
                    uid+":"+PublicPermissionControllerUi.BACKGROUND_AFFINITY,PublicPermissionControllerUi.BACKGROUND_FLAGS);
            return new PublicPermissionControllerUi.Task(task,physicalDisplay,0,-1,uid,uid,1,token,c,c,c,c,null,true,true,state);
        }
    }
    public static void main(String[] args)throws Exception{
        boolean baseline=args.length>0&&"baseline".equals(args[0]);
        Fixture f=args.length>1&&!"synthetic".equals(args[1])?new Fixture(new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8))):new Fixture();
        String wire=f.locator().wire();JSONObject request=f.request();
        yes(wire.length()>256&&wire.length()<1700,"fixture must exercise the real producer over normal scalar limit");
        yes(request.length()==9,"prepare envelope changed");
        if(baseline){
            refuses(()->parse(request),"FIELD_SIZE");
            System.out.println(new JSONObject().put("all_pass",true).put("baseline_rejected_legitimate_producer",true)
                    .put("cases",1).put("assertions",assertions).put("locator_chars",wire.length()).toString());return;
        }
        test("full producer/parser/authenticator accepts background locator",()->{
            BrokerProtocol.Request r=parse(request);r.authenticate(f.config(),f.uid);r.checkDeadline(f.scope.createdElapsedMs+1000L,f.scope.expiresElapsedMs);
            yes(r.controllerUi!=null&&r.controllerUi.background&&wire.equals(r.controllerUi.wire()),"canonical locator lost");
            yes(RID.equals(r.requestId)&&f.scope.generation.equals(r.generation),"request correlation changed");
            yes(Arrays.equals(r.bytes,request.toString().getBytes(StandardCharsets.UTF_8)),"request byte binding changed");
            Object token=new Object();PublicPermissionControllerUi.Task actual=f.actual(token,f.unique,f.display);
            PublicPermissionControllerUi.Bound bound=PublicPermissionControllerUi.bind(r.controllerUi,f.binding(),f.uid,f.pid,actual,f.owned,f.scope.createdElapsedMs+1000L);
            bound.recheck(actual,f.scope.createdElapsedMs+1001L);
            yes(Boolean.FALSE.equals(bound.evidence().get("serialized_locator_grants_authority")),"wire grants authority");
            yes(Boolean.FALSE.equals(bound.evidence().get("physical_input_authorized")),"physical authority granted");
        });
        test("legacy main and cover locator wire remains accepted",()->{
            for(int display:new int[]{0,1}){
                String old=PublicPermissionControllerUi.fromMainActivityButton(f.uid,f.pid,f.task,display,f.captured,f.owner).wire();
                yes(old.length()<=256,"legacy fixture no longer fits ordinary scalar");
                BrokerProtocol.Request r=parse(f.request(old));yes(!r.controllerUi.background&&r.controllerUi.display==display,"legacy parse changed");
            }
        });
        test("maximum valid UTF8 display labels pass the whole request",()->{
            String unique="virtual:"+repeat('\u00e9',248),name=repeat('\u00e9',256);
            String wide=PublicPermissionControllerUi.fromBackgroundControlButton(f.uid,f.pid,f.task,f.display,f.captured,f.owner,unique,name,f.controlGeneration).wire();
            yes(wide.length()>1024&&wide.length()<=1700,"maximum fixture not large enough");
            yes(parse(f.request(wide)).controllerUi.displayUniqueId.equals(unique),"UTF8 unique ID changed");
            yes(parse(f.request(wide)).controllerUi.displayName.equals(name),"UTF8 display name changed");
        });
        for(String key:new String[]{"op","package","request_id","generation","target_sha256","display_scope_sha256","unknown","controller_ui_locator_other"})
            test("ordinary scalar stays capped: "+key,()->{JSONObject j=cloneJson(request);j.put(key,repeat('x',257));refuses(()->parse(j),"FIELD_SIZE");});
        test("JSON field names stay capped at256",()->{JSONObject j=cloneJson(request);j.put(repeat('k',257),"x");refuses(()->parse(j),"FIELD_SIZE");});
        test("1701 character locator is refused by transport",()->refuses(()->parse(f.request(repeat('x',1701))),"FIELD_SIZE"));
        test("1700 character invalid locator still requires canonical schema",()->refuses(()->parse(f.request(repeat('x',1700))),"CONTROLLER_UI_LOCATOR_INVALID"));
        for(String op:new String[]{"create","state","launch","close","permission_window","prepare_state","prepare_done"})
            test("locator cannot be added to other operation: "+op,()->{JSONObject j=cloneJson(request);j.put("op",op);refuses(()->parse(j),"CONTROLLER_UI_OPERATION_NOT_ALLOWED");});
        for(int version:new int[]{1,2,3})
            test("locator requires public profile v4: "+version,()->{JSONObject j=cloneJson(request);j.put("version",version);refuses(()->parse(j),version==2?"CONTROLLER_UI_OPERATION_NOT_ALLOWED":"OPERATION_NOT_ALLOWED");});
        test("unknown additional field remains refused",()->{JSONObject j=cloneJson(request);j.put("unknown","x");refuses(()->parse(j),"REQUEST_FIELDS");});
        test("missing target field remains refused",()->{JSONObject j=cloneJson(request);j.remove("target_sha256");refuses(()->parse(j),"REQUEST_FIELDS");});
        test("locator source and integer canonicality remain enforced",()->{
            refuses(()->parse(f.request(wire.replace("background_control_user_button","main_activity_user_button"))),"CONTROLLER_UI_LOCATOR_INVALID");
            refuses(()->parse(f.request(wire.replace("|"+f.uid+"|","|0"+f.uid+"|"))),"CONTROLLER_UI_LOCATOR_INVALID");
        });
        test("invalid UTF8 display encoding remains refused",()->{
            String bad=wire.substring(0,wire.lastIndexOf('|')+1)+"_w";refuses(()->parse(f.request(bad)),"CONTROLLER_UI_LOCATOR_INVALID");
        });
        test("duplicate locator key cannot replace original",()->{
            String j=request.toString();j=j.substring(0,j.length()-1)+",\"controller_ui_locator\":"+JSONObject.quote(wire)+"}";
            final byte[] bytes=j.getBytes(StandardCharsets.UTF_8);refuses(()->BrokerProtocol.Request.parse(bytes),"DUPLICATE_FIELD");
        });
        test("locator-first JSON ordering follows same validation",()->{
            String j=request.toString();String prefix="\"controller_ui_locator\":"+JSONObject.quote(wire);
            j=j.replace(prefix+",","").replace(","+prefix,"");
            j="{"+prefix+","+j.substring(1);yes(wire.equals(BrokerProtocol.Request.parse(j.getBytes(StandardCharsets.UTF_8)).controllerUi.wire()),"parser depends on key order");
        });
        test("wrong socket peer cannot authenticate parsed request",()->refuses(()->parse(request).authenticate(f.config(),f.uid+1),"CALLER_UID_MISMATCH"));
        for(String key:new String[]{"target_sha256","display_scope_sha256","generation","package"})
            test("parsed request still binds scope: "+key,()->{
                JSONObject j=cloneJson(request);j.put(key,key.equals("generation")?CTRL:key.equals("package")?ProfileTarget.XIAOMI:repeat('f',64));
                refuses(()->parse(j).authenticate(f.config(),f.uid),key.equals("generation")?"GENERATION_MISMATCH":key.equals("package")?"PACKAGE_NOT_ALLOWED":key.equals("target_sha256")?"PROFILE_SCOPE_MISMATCH":"PUBLIC_SCOPE_MISMATCH");
            });
        test("actual binder and controller UID remain necessary",()->{
            BrokerProtocol.Request r=parse(request);Object token=new Object();PublicPermissionControllerUi.Task actual=f.actual(token,f.unique,f.display);
            refuses(()->PublicPermissionControllerUi.bind(r.controllerUi,f.binding(),f.uid,f.pid+1,actual,f.owned,f.scope.createdElapsedMs+1000L),"CONTROLLER_UI_CALLER_BINDING");
            refuses(()->PublicPermissionControllerUi.bind(r.controllerUi,f.binding(),f.uid+1,f.pid,actual,f.owned,f.scope.createdElapsedMs+1000L),"CONTROLLER_UI_CALLER_BINDING");
            refuses(()->PublicPermissionControllerUi.bind(r.controllerUi,f.binding(),f.uid,f.pid,f.actual(null,f.unique,f.display),f.owned,f.scope.createdElapsedMs+1000L),"CONTROLLER_UI_ACTUAL_TASK_INVALID");
        });
        test("actual task cannot migrate to physical screen",()->{
            for(int display:new int[]{0,1})refuses(()->PublicPermissionControllerUi.bind(parse(request).controllerUi,f.binding(),f.uid,f.pid,f.actual(new Object(),f.unique,display),f.owned,f.scope.createdElapsedMs+1000L),"CONTROLLER_UI_ACTUAL_TASK_INVALID");
        });
        test("display unique ID cannot be replaced",()->refuses(()->PublicPermissionControllerUi.bind(parse(request).controllerUi,f.binding(),f.uid,f.pid,f.actual(new Object(),"virtual:recycled",f.display),f.owned,f.scope.createdElapsedMs+1000L),"CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED"));
        test("request and controller deadlines remain enforced",()->{
            refuses(()->parse(request).checkDeadline(f.scope.createdElapsedMs+9000L,f.scope.expiresElapsedMs),"REQUEST_EXPIRED");
            refuses(()->PublicPermissionControllerUi.bind(parse(request).controllerUi,f.binding(),f.uid,f.pid,f.actual(new Object(),f.unique,f.display),f.owned,f.captured+15001L),"CONTROLLER_UI_START_EXPIRED");
        });
        test("wire frame and aggregate request bounds remain unchanged",()->{
            yes(BrokerProtocol.MAX_REQUEST==16384&&BrokerProtocol.MAX_RESPONSE==65536,"frame bounds changed");
            refuses(()->BrokerProtocol.Request.parse(new byte[16385]),"REQUEST_SIZE");
        });
        System.out.println(new JSONObject().put("all_pass",true).put("cases",cases.size()).put("assertions",assertions)
                .put("locator_chars",wire.length()).put("phone_operations",0).put("case_names",cases).toString());
    }
}
