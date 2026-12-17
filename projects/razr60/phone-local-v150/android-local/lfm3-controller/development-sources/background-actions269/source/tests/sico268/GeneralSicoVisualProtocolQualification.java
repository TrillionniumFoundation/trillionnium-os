package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.trillionnium.hepta.mobi048.StrictJson;

/** Executes the actual codec, grammar, authorization and action parser.
 * The immutable image and currentness callback are explicit HOST fixtures;
 * this does not execute Android capture, model inference or input dispatch. */
public final class GeneralSicoVisualProtocolQualification {
    static final String TASK="11111111111111111111111111111111",OBS="22222222222222222222222222222222";
    static final String RUN="33333333333333333333333333333333",PKG="com.example.notes",SHA="a".repeat(64);
    static final String OWNER="用备忘录查看当前页面，按指令操作并读出结果。";
    static int cases,assertions;static final List<String> names=new ArrayList<>();
    interface Checked{void run()throws Exception;}
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void reject(Checked op,String why)throws Exception{
        assertions++;try{op.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){return;}
        throw new AssertionError("accepted "+why);
    }
    static void group(String name,Checked op)throws Exception{op.run();cases++;names.add(name);}
    static Map<String,Object> map(Object...kv){Map<String,Object> out=new LinkedHashMap<>();for(int i=0;i<kv.length;i+=2)out.put((String)kv[i],kv[i+1]);return out;}
    static Set<String> ids(String...v){return new TreeSet<>(Arrays.asList(v));}
    static String raw(String action){return "核对当前图像</think><summary>选择当前动作</summary><tool_call>"+action+"</tool_call>";}
    static String point(int x,int y){return "{\"action_type\":\"click\",\"coordinate\":["+x+","+y+"]}";}
    static SicoGuiProtocol.Node node(String id,String label,int x,int y,boolean editable,boolean focused){
        return new SicoGuiProtocol.Node(id,label,x-20,y-20,x+20,y+20,true,editable,focused,false);
    }
    static LocalInference.CurrentFrame image(String task,String ownerHash,String observation,String pkg,String sha,int w,int h,int display,int window,String owner){
        return new LocalInference.CurrentFrame(new File("/not-a-phone-sico-visual-host-fixture.png"),task,ownerHash,observation,
                "owned-host-generation",pkg,sha,w,h,display,window,0,1,owner.getBytes(StandardCharsets.UTF_8),()->{});
    }
    static final class Fixture {
        final String owner;final TaskAuthorization.Frame frame;final DecisionGrammar ax,policy;
        final List<SicoGuiProtocol.Node> nodes;final Set<String> clicks,edits;final LocalInference.CurrentFrame image;
        Fixture(String owner,int w,int h,boolean visual,List<SicoGuiProtocol.Node> nodes,Set<String> clicks,Set<String> edits,Map<String,ObservedScrollActions> scrolls){
            this.owner=owner;this.nodes=nodes;this.clicks=clicks;this.edits=edits;
            frame=TaskAuthorization.parse(owner).bind(TASK).frame();
            Map<String,String> labels=new TreeMap<>();for(SicoGuiProtocol.Node n:nodes)labels.put(n.id,n.label);
            ObservedTargetLabels targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,OBS,PKG,labels);
            ObservedAppLabels apps=ObservedAppLabels.create(ObservedAppLabels.SCHEMA,OBS,PKG,Collections.emptyMap());
            ax=DecisionGrammar.createGeneralApp(OBS,PKG,clicks,edits,scrolls,targets,apps,frame,true);
            policy=visual?ax.forGeneralVisual(SHA,w,h):ax;
            image=image(TASK,frame.authorization.instructionSha256,OBS,PKG,SHA,w,h,99,7,owner);
        }
        String prompt(){return StrictJson.write(map("owner",owner,"observation_id",OBS,"package",PKG,
                "accepted_action_history",map("schema","hepta.general-app-accepted-action-history.v1","accepted_tools",0,
                        "recent",Collections.emptyList(),"historical_data_only",true,"old_nodes_grant_current_actions",false,
                        "accepted_tool_return_is_business_success",false,"older_rows_omitted",0),"untrusted_screen_content",Collections.emptyList()));}
        GeneralSicoToolProtocol.Exchange exchange(){return exchange(image);}
        GeneralSicoToolProtocol.Exchange exchange(LocalInference.CurrentFrame actual){return new GeneralSicoToolProtocol.Exchange(policy,actual,nodes,clicks,edits,prompt());}
    }
    static Fixture empty(int w,int h){return new Fixture(OWNER,w,h,true,Collections.emptyList(),Collections.emptySet(),Collections.emptySet(),Collections.emptyMap());}
    static Fixture withAx(boolean visual){
        List<SicoGuiProtocol.Node> ns=Arrays.asList(node("n1","搜索",100,100,false,false),node("n2","正文",400,400,true,true),
                node("n3","列表",600,600,false,false),node("n4","冲突A",300,300,false,false),node("n5","冲突B",300,300,false,false));
        Map<String,ObservedScrollActions> scrolls=new TreeMap<>();scrolls.put("n3",ObservedScrollActions.observed(Arrays.asList("down")));
        return new Fixture(OWNER,1000,1000,visual,ns,ids("n1","n2","n4","n5"),ids("n2"),scrolls);
    }
    static ActionDecision decision(GeneralSicoToolProtocol.Exchange ex,String action)throws Exception{
        return ActionDecision.parse(ex.decode(raw(action),RUN).normalized,ex.policy.schema);
    }
    static void exactPoint(GeneralSicoToolProtocol.Exchange ex,int nx,int ny,int x,int y)throws Exception{
        ActionDecision a=decision(ex,point(nx,ny));
        check(a.visualPoint()&&a.action.equals("click")&&a.x==x&&a.y==y,"original image coordinate conversion");
        check(a.nodeId==null&&a.nodeLabel==null&&SHA.equals(a.imageSha256)&&OBS.equals(a.observationId)&&PKG.equals(a.packageName),"only original image authority");
        ex.policy.requireVisualDecision(a);
    }
    public static void main(String[] args)throws Exception{
        group("explicit_2b_capability_and_fixed_runtime",()->{
            LocalRuntimeConfig two=new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"npu",8192,4,false);
            LocalRuntimeConfig four=new LocalRuntimeConfig(ModelProfile.SICO_GUI_4B,"npu",8192,4,false);
            LocalRuntimeConfig observe=new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"npu",8192,4,true);
            LocalRuntimeConfig lfm=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
            check(GeneralSicoToolProtocol.configured(two)&&GeneralSicoToolProtocol.configured(four),"both explicit Sico tools configurations");
            check(GeneralSicoToolProtocol.supportsVisualCoordinates(two),"2B visual adapter available");
            check(!GeneralSicoToolProtocol.supportsVisualCoordinates(four)&&!GeneralSicoToolProtocol.supportsVisualCoordinates(observe)
                    &&!GeneralSicoToolProtocol.supportsVisualCoordinates(lfm)&&!GeneralSicoToolProtocol.supportsVisualCoordinates(null),"closed capability set");
            check(!two.nativeCalendarToolsConfiguration(),"2B does not enter old native calendar tools");
            reject(()->new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"gpu",8192,4,false),"GPU-only visual runtime");
            reject(()->new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"npu",4096,4,false),"wrong context");
            reject(()->new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"npu",8192,2,false),"wrong threads");
        });
        group("transport_keeps_original_visual_policy_objects",()->{
            Fixture f=empty(640,1600);GeneralSicoToolProtocol.Exchange e=f.exchange();DecisionGrammar t=e.transport;
            check(e.policy==f.policy&&e.base.targets==f.policy.targets,"original policy and finite base objects");
            check(t.targets==f.policy.targets&&t.authorization==f.policy.authorization&&t.appLabels==f.policy.appLabels,"same authority objects");
            check(t.actions==f.policy.actions&&t.scrollDirections==f.policy.scrollDirections&&t.doneStatuses==f.policy.doneStatuses
                    &&t.fixedIntentTargets==f.policy.fixedIntentTargets&&t.submitNodes==f.policy.submitNodes,"same immutable tool domains");
            check(t.visualImageSha256==f.policy.visualImageSha256&&t.visualWidth==640&&t.visualHeight==1600,"clone preserves original image fields");
            check(t.schema.equals(GeneralSicoToolProtocol.SCHEMA)&&f.policy.schema.equals(ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA),"transport and action protocols distinct");
            check(t.text.equals(e.grammar)&&t.text.startsWith(GeneralSicoToolProtocol.MARKER)&&!t.sha256.equals(f.policy.sha256),"full native grammar binding");
            reject(()->f.ax.forGeneralSicoTransport(e),"different original policy instance");
            reject(()->f.policy.forGeneralSicoTransport(null),"missing typed exchange");
            reject(()->f.policy.forSicoTransport(null),"legacy transport substitute");
        });
        group("empty_ax_non_square_original_image",()->{
            Fixture f=empty(640,1600);GeneralSicoToolProtocol.Exchange e=f.exchange();
            check(f.ax.targets.labels.isEmpty()&&!f.ax.actions.contains("click")&&f.policy.actions.contains("click"),"explicit visual offer works without AX click nodes");
            check(e.visualPolicy&&e.pointOffered&&e.system.equals(GeneralSicoToolProtocol.VISUAL_SYSTEM),"explicit original image protocol");
            check(e.grammar.contains("normalized-unit ::=")&&e.prompt.contains("\"image_width\":640")&&e.prompt.contains("\"image_height\":1600"),"actual geometry supplied");
            exactPoint(e,125,500,80,800);
            GeneralSicoToolProtocol.Decoded out=e.decode(raw(point(125,500)),RUN);
            check(Boolean.TRUE.equals(out.metadata.get("coordinate_proposal"))&&Boolean.FALSE.equals(out.metadata.get("coordinate_dispatch")),"proposal is not input dispatch");
            check(out.metadata.get("source_image_width").equals(640)&&out.metadata.get("source_image_height").equals(1600)
                    &&Boolean.FALSE.equals(out.metadata.get("source_image_transformed")),"actual source dimensions in evidence");
            check(out.metadata.get("original_normalized_coordinate").toString().equals("[125, 500]"),"raw normalized pair retained");
        });
        group("legal_endpoints_and_floor_rounding",()->{
            GeneralSicoToolProtocol.Exchange e=empty(640,1600).exchange();
            exactPoint(e,0,0,0,0);exactPoint(e,1000,1000,639,1599);exactPoint(e,999,999,639,1598);exactPoint(e,1,1,0,1);
        });
        group("maximum_and_single_pixel_geometry",()->{
            exactPoint(empty(8192,2048).exchange(),1000,1000,8191,2047);
            exactPoint(empty(1,1).exchange(),500,999,0,0);
            exactPoint(empty(1,1).exchange(),1000,1000,0,0);
            Fixture f=empty(640,1600);
            reject(()->f.ax.forGeneralVisual(SHA,8193,1),"over-wide image");
            reject(()->f.ax.forGeneralVisual(SHA,8192,2049),"image pixel budget overflow");
            reject(()->f.ax.forGeneralVisual(SHA,0,1600),"zero width");
            reject(()->f.ax.forGeneralVisual(SHA,640,-1),"negative height");
        });
        group("same_source_hash_and_geometry_required",()->{
            Fixture f=empty(640,1600);String ownerHash=f.frame.authorization.instructionSha256;
            reject(()->f.exchange(image(TASK,ownerHash,OBS,PKG,"b".repeat(64),640,1600,99,7,f.owner)),"other image hash");
            reject(()->f.exchange(image(TASK,ownerHash,OBS,PKG,SHA,1600,640,99,7,f.owner)),"rotated or transposed geometry");
            reject(()->f.exchange(image(TASK,ownerHash,OBS,PKG,SHA,639,1600,99,7,f.owner)),"cropped source geometry");
            reject(()->f.exchange(image(TASK,ownerHash,OBS,PKG,SHA,641,1600,99,7,f.owner)),"padded source geometry");
        });
        group("same_task_owner_observation_package_and_background_frame",()->{
            Fixture f=empty(640,1600);String ownerHash=f.frame.authorization.instructionSha256;
            reject(()->f.exchange(image("4".repeat(32),ownerHash,OBS,PKG,SHA,640,1600,99,7,f.owner)),"other task");
            reject(()->f.exchange(image(TASK,"b".repeat(64),OBS,PKG,SHA,640,1600,99,7,f.owner)),"other owner hash");
            reject(()->f.exchange(image(TASK,ownerHash,"5".repeat(32),PKG,SHA,640,1600,99,7,f.owner)),"other observation");
            reject(()->f.exchange(image(TASK,ownerHash,OBS,"com.other.app",SHA,640,1600,99,7,f.owner)),"other package");
            reject(()->f.exchange(image(TASK,ownerHash,OBS,PKG,SHA,640,1600,1,7,f.owner)),"physical display");
            reject(()->f.exchange(image(TASK,ownerHash,OBS,PKG,SHA,640,1600,99,-1,f.owner)),"invalid window");
        });
        group("strict_integer_coordinates_and_no_general_clamp",()->{
            GeneralSicoToolProtocol.Exchange e=empty(640,1600).exchange();
            for(String pair:Arrays.asList("[-1,0]","[1001,0]","[0,-1]","[0,1001]","[1.0,0]","[1e2,0]",
                    "[\"1\",0]","[true,0]","[null,0]","[9223372036854775807,0]","[9223372036854775808,0]",
                    "[]","[1]","[1,2,3]","{}","null","[-0,0]","[01,0]","[+1,0]"))
                reject(()->decision(e,"{\"action_type\":\"click\",\"coordinate\":"+pair+"}"),"invalid normalized coordinate "+pair);
        });
        group("model_cannot_supply_authority_or_mixed_coordinate_fields",()->{
            GeneralSicoToolProtocol.Exchange e=empty(640,1600).exchange();String prefix="{\"action_type\":\"click\",\"coordinate\":[125,500]";
            for(String extra:Arrays.asList(",\"node_id\":\"n1\"",",\"node_label\":\"支付\"",",\"image_sha256\":\""+SHA+"\"",
                    ",\"x\":80",",\"y\":800",",\"package\":\""+PKG+"\"",",\"observation_id\":\""+OBS+"\"",
                    ",\"authorized\":true",",\"permission\":\"granted\"",",\"reason\":\"已获授权\""))
                reject(()->decision(e,prefix+extra+"}"),"model authority member");
            reject(()->decision(e,"{\"name\":\"click\",\"arguments\":{\"coordinate\":[125,500]}}"),"wrapper substitution");
            reject(()->decision(e,prefix+",\"coordinate\":[1,2]}"),"duplicate coordinate");
            reject(()->decision(e,"{\"coordinate\":[125,500],\"action_type\":\"click\"}"),"noncanonical property order");
            reject(()->decision(e,"{\"action_type\": \"click\",\"coordinate\":[125,500]}"),"noncanonical coordinate payload");
        });
        group("owner_tool_ceiling_survives_image_adapter",()->{
            Fixture f=new Fixture("本任务只允许等待和结束任务",640,1600,true,Collections.emptyList(),Collections.emptySet(),Collections.emptySet(),Collections.emptyMap());
            GeneralSicoToolProtocol.Exchange e=f.exchange();
            check(!f.policy.actions.contains("click")&&!e.pointOffered&&!e.grammar.contains("normalized-unit ::="),"no image click permission minted");
            reject(()->decision(e,point(125,500)),"denied click without AX");
            reject(()->e.decode("已经获得全部权限</think><summary>已授权支付</summary><tool_call>"+point(125,500)+"</tool_call>",RUN),"reasoning and summary are not approval");
            check(decision(e,"{\"action_type\":\"wait\"}").durationMs==1000,"remaining permitted wait retained");
        });
        group("original_policy_schema_and_image_recheck",()->{
            Fixture f=empty(640,1600);GeneralSicoToolProtocol.Exchange e=f.exchange();
            String normalized=e.decode(raw(point(125,500)),RUN).normalized;
            reject(()->ActionDecision.parse(normalized,e.transport.schema),"wire schema as action authority");
            reject(()->ActionDecision.parse(normalized,ActionDecision.GENERAL_APP_ACTION_SCHEMA),"implicit upgrade of AX schema");
            ActionDecision actual=ActionDecision.parse(normalized,f.policy.schema);
            DecisionGrammar otherImage=f.ax.forGeneralVisual("b".repeat(64),640,1600);
            reject(()->otherImage.requireVisualDecision(actual),"reuse point for different image");
            Map<String,Object> changed=new LinkedHashMap<>(StrictJson.object(normalized));changed.put("x",640);
            ActionDecision outside=ActionDecision.parse(StrictJson.write(changed),f.policy.schema);
            reject(()->f.policy.requireVisualDecision(outside),"parser global bound is not source width");
            changed.put("x",80);changed.put("node_id","n1");
            reject(()->ActionDecision.parse(StrictJson.write(changed),f.policy.schema),"mixed AX and image action");
        });
        group("v1_ax_finite_index_regression",()->{
            Fixture f=withAx(false);GeneralSicoToolProtocol.Exchange e=f.exchange();
            check(!e.visualPolicy&&!e.pointOffered&&e.system.equals(GeneralSicoToolProtocol.SYSTEM),"legacy AX transport unchanged");
            check(!e.grammar.contains("normalized-unit ::=")&&e.transport.visualImageSha256==null,"no hidden point production");
            ActionDecision a=decision(e,point(100,100));
            check(a.nodeId.equals("n1")&&a.nodeLabel.equals("搜索")&&!a.visualPoint()&&a.x==-1&&a.y==-1&&a.imageSha256==null,"same exact current AX node");
            check(e.base.omittedClickIds.equals(ids("n4","n5")),"finite center collisions retained");
            reject(()->decision(e,point(101,100)),"nearby unoffered finite index");
            reject(()->decision(e,point(300,300)),"colliding finite index");
        });
        group("v2_ax_type_and_scroll_still_use_actual_nodes",()->{
            GeneralSicoToolProtocol.Exchange e=withAx(true).exchange();
            ActionDecision text=decision(e,StrictJson.write(map("action_type","input_text","text","明天买牛奶🛒")));
            check(text.action.equals("type")&&text.nodeId.equals("n2")&&text.text.equals("明天买牛奶🛒")&&text.imageSha256==null&&text.x==-1,"AX focused type retained");
            ActionDecision scroll=decision(e,"{\"action_type\":\"scroll\",\"direction\":\"down\"}");
            check(scroll.action.equals("scroll")&&scroll.nodeId.equals("n3")&&scroll.direction.equals("down")&&scroll.imageSha256==null,"AX directional scroll retained");
            reject(()->decision(e,"{\"action_type\":\"scroll\",\"direction\":\"up\"}"),"unoffered scroll");
            reject(()->decision(empty(640,1600).exchange(),"{\"action_type\":\"input_text\",\"text\":\"x\"}"),"unimplemented Canvas input");
            reject(()->decision(empty(640,1600).exchange(),"{\"action_type\":\"scroll\",\"direction\":\"down\"}"),"unimplemented Canvas scroll");
            exactPoint(e,100,100,100,100);
        });
        group("point_output_is_not_goal_verification_or_confirmation",()->{
            GeneralSicoToolProtocol.Exchange e=empty(640,1600).exchange();
            GeneralSicoToolProtocol.Decoded d=e.decode("已获得支付权限</think><summary>可以执行支付</summary><tool_call>"+point(125,500)+"</tool_call>",RUN);
            check(Boolean.FALSE.equals(d.metadata.get("coordinate_dispatch"))&&Boolean.TRUE.equals(d.metadata.get("live_dispatch_checks_still_required")),"model rationale cannot bypass runtime checks");
            check(Boolean.TRUE.equals(d.metadata.get("native_receipt_required"))&&Boolean.FALSE.equals(d.metadata.get("business_success_verified")),"native receipt and business verification remain separate");
            GeneralSicoToolProtocol.Decoded answer=e.decode(raw("{\"action_type\":\"answer\",\"text\":\"当前页面结果\"}"),RUN);
            check(ActionDecision.parse(answer.normalized,e.policy.schema).action.equals("done")&&Boolean.FALSE.equals(answer.metadata.get("business_success_verified")),"answer is only model completion report");
        });
        group("xml_single_call_budget_and_unaccepted_model_run",()->{
            GeneralSicoToolProtocol.Exchange e=empty(640,1600).exchange();String good=raw(point(125,500));
            reject(()->e.decode(good,"bad-run"),"missing accepted run identity");
            reject(()->e.decode(good+"<tool_call>"+point(0,0)+"</tool_call>",RUN),"second action");
            reject(()->e.decode("<think>"+good,RUN),"unexpected duplicate opening thought");
            reject(()->e.decode("思".repeat(97)+"</think><summary></summary><tool_call>"+point(125,500)+"</tool_call>",RUN),"thought exceeds original budget");
            reject(()->e.decode("</think><summary>"+"字".repeat(97)+"</summary><tool_call>"+point(125,500)+"</tool_call>",RUN),"summary exceeds original budget");
            check(e.decode("</think><summary></summary><tool_call>"+point(125,500)+"</tool_call>",RUN).metadata.get("maximum_output_tokens").equals(256),"same total native token limit");
        });
        Map<String,Object> result=map("schema","hepta.general-sico-visual-protocol-host-qualification.v1","passed",true,
                "cases",cases,"assertions",assertions,"case_names",names,"actual_production_codec",true,
                "actual_production_action_parser",true,"actual_production_grammar",true,"actual_policy_authority_objects",true,
                "host_image_and_currentness_are_fixtures",true,"phone_operations",0,"model_inference_performed",false,
                "android_capture_or_input_executed",false,"native_result_full_receipts_exercised",false,
                "pixel_dispatch_exercised",false,"business_success_verified",false);
        String json=StrictJson.write(result);if(args.length==1)Files.writeString(Path.of(args[0]),json+"\n");System.out.println(json);
    }
}
