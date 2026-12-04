package org.trillionnium.hepta.local;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/** Executes the actual projection, platform-codec bridge, strict parser and
 * one-use protocol. Android pixels/private-file ports and clocks are explicitly
 * host implementations. No model, live phone, day selection or business passes. */
public final class NativeCalendarProjectionHostTest {
    static final long START=NativeCalendarDateProtocolHostTest.START;
    static Path work,out;static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void reject(Work action)throws Exception{
        boolean refused=false;try{action.run();}catch(IllegalArgumentException|IllegalStateException|IOException|android.system.ErrnoException|ActionDecision.InvalidActionException e){refused=true;}
        check(refused,"required rejection missing");
    }
    static void one(String name,Work action){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int before=assertions;
        try{action.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false);row.put("error",error.toString());
            java.io.StringWriter stack=new java.io.StringWriter();error.printStackTrace(new java.io.PrintWriter(stack));row.put("stack",stack.toString());}
        row.put("assertions",assertions-before);cases.add(row);}
    static final class Scenario {
        final NativeCalendarDateProtocolHostTest.Spec spec=new NativeCalendarDateProtocolHostTest.Spec();
        final List<NativeAppEvidence.Node> nodes;
        Scenario()throws Exception{
            nodes=new ArrayList<NativeAppEvidence.Node>(NativeCalendarDateProtocolHostTest.calendar(spec));
            for(int row=0;row<6;row++)nodes.add(NativeCalendarDateProtocolHostTest.node("n"+(20+row),"0/0/"+(2+row),
                    "android.view.View","android.widget.ListView","","",50,300+row*250,1174,500+row*250,false));
        }
        NativeCalendarDateEnvelope capture(NativeAppGoal goal,boolean project)throws Exception{
            spec.facts=spec.frame(nodes);
            spec.current=new LocalInference.CurrentFrame(spec.image.toFile(),spec.facts.taskId,spec.owner,spec.observation,
                    spec.facts.generation,spec.facts.packageName,spec.facts.screenshotSha,spec.width,spec.height,
                    spec.display,spec.window,spec.rotation,spec.captured,spec.ownerBytes.getBytes(StandardCharsets.UTF_8),
                    ()->{if(!spec.live)throw new IllegalStateException("host ownership retired");});
            NativeCalendarDateEnvelope full=NativeCalendarDateEnvelope.capture(goal==null?spec.goal:goal,spec.facts,spec.current,
                    spec.profile,new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),spec.clock);
            return project?full.projectForModel(new NativeCalendarDateBitmap(),spec.clock):full;
        }
        NativeCalendarDateEnvelope source()throws Exception{return capture(null,true);}
        NativeCalendarDateEnvelope fresh(NativeCalendarDateEnvelope source)throws Exception{
            spec.fresh(START+1500);return capture(source.goal,false);
        }
        void pixel(int x,int y)throws Exception{
            BufferedImage image=ImageIO.read(new java.io.ByteArrayInputStream(spec.png));
            image.setRGB(x,y,image.getRGB(x,y)^0x00010101);ByteArrayOutputStream encoded=new ByteArrayOutputStream();
            check(ImageIO.write(image,"png",encoded),"actual PNG encoder");spec.png=encoded.toByteArray();
            NativeCalendarDateProtocolHostTest.writeImage(spec.image,spec.png);
        }
    }
    static Map<String,Object> fields(NativeCalendarDateEnvelope e,int l,int t,int r,int b){
        Map<String,Object> f=NativeCalendarDateProtocolHostTest.fields(e);f.put("reason","选择日期");
        f.put("left",l);f.put("top",t);f.put("right",r);f.put("bottom",b);return f;
    }
    static String raw(NativeCalendarDateEnvelope e,int l,int t,int r,int b){return NativeCalendarDateProtocolHostTest.json(fields(e,l,t,r,b));}
    // Synthetic transcription values exercise the current producer. The pixels
    // carry no asserted day semantics and no date is independently verified.
    static Map<String,Object> gridFields(NativeCalendarDateEnvelope e,int slot){
        int count=e.projection.modelCellCandidates().size();StringBuilder days=new StringBuilder();
        for(int i=0;i<count;i++){if(i>0)days.append(i%7==0?';':',');days.append(i==slot?e.goal.departureDate.getDayOfMonth():0);}
        Map<String,Object> f=new LinkedHashMap<String,Object>();f.put("reason","读取日期");
        f.put("action",NativeCalendarDateIntent.GRID_ACTION);f.put("observation_id",e.facts.observationId);
        f.put("package",NativeAppGoal.CTRIP_PACKAGE);f.put("goal_sha256",e.goal.contractSha256);
        f.put("screen_sha256",e.pngSha256);f.put("visible_days",days.toString());return f;
    }
    static String gridRaw(NativeCalendarDateEnvelope e,int slot){return NativeCalendarDateProtocolHostTest.json(gridFields(e,slot));}
    static NativeCalendarDateProtocol proposed(NativeCalendarDateEnvelope e)throws Exception{
        NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(e);
        p.propose(gridRaw(e,1),NativeCalendarDateProtocolHostTest.id(),START+1000,START+9000,START+30000);return p;
    }
    // Explicit synthetic ink makes each of the 42 graph-derived cells nonuniform.
    // It encodes no number, month, target slot or model result. Uniform blank
    // pixels are no longer a legal positive fixture for a nonzero transcription.
    static byte[] syntheticCellInk(byte[] source)throws Exception{
        BufferedImage image=ImageIO.read(new java.io.ByteArrayInputStream(source));
        for(int row=0;row<6;row++)for(int column=0;column<7;column++){
            int x=50+(1124*column)/7+30,y=300+row*250+70;
            for(int dy=0;dy<7;dy++){image.setRGB(x,y+dy,Color.BLACK.getRGB());image.setRGB(x+1,y+dy,Color.WHITE.getRGB());}
        }
        ByteArrayOutputStream encoded=new ByteArrayOutputStream();
        if(!ImageIO.write(image,"png",encoded))throw new IOException("synthetic cell ink encoding failed");
        return encoded.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        out=Paths.get(args[0]);work=Paths.get(args[1]);Files.createDirectory(work);
        NativeCalendarDateProtocolHostTest.work=work;NativeCalendarDateProtocolHostTest.output=out;
        NativeCalendarDateProtocolHostTest.PNG=syntheticCellInk(NativeCalendarDateProtocolHostTest.png(false));
        NativeCalendarDateProtocolHostTest.OTHER=syntheticCellInk(NativeCalendarDateProtocolHostTest.png(true));
        one("actual_platform_codec_lossless_crop_and_unchanged_original",()->{
            Scenario s=new Scenario();byte[] before=Files.readAllBytes(s.spec.image);NativeCalendarDateEnvelope e=s.source();
            check(e.image==s.spec.current&&e.modelImage()!=e.image,"original and model frames remain distinct");
            check(e.modelImage().width==1124&&e.modelImage().height==1700,"observed header-to-next-month crop geometry");
            check(Arrays.equals(before,Files.readAllBytes(s.spec.image)),"full original PNG bytes retained");
            check(e.modelImage().capturedElapsedMillis==e.image.capturedElapsedMillis,"crop cannot renew capture time");
            check(e.modelImage().displayId==e.image.displayId&&e.modelImage().windowId==e.image.windowId,"original window identity retained");
            reject(()->NativeCalendarDateIntent.parse(raw(e,200,130,230,160),e));
            NativeCalendarDateIntent cell=NativeCalendarDateIntent.parse(gridRaw(e,1),e);
            NativeCalendarDateIntent.Rect selected=e.projection.modelCellCandidates().get(1);
            check(cell.modelCell.same(selected)&&cell.cell.left==selected.left+50&&cell.cell.top==selected.top+200,
                    "current complete slot preserves exact reversible coordinate translation");
            check(Boolean.FALSE.equals(e.projection.evidence().get("grants_dispatch_authority")),"crop cannot grant authority");
            check(e.facts.observationId.equals(e.modelPromptEvidence().get("observation_id")),"prompt identifies the actual original observation");
            check(e.pngSha256.equals(e.modelPromptEvidence().get("screen_sha256")),"prompt keeps the exact original full-frame screen hash");
            Files.write(out.resolve("PROJECTION.json"),new JSONObject(e.projection.evidence()).toString(2).getBytes(StandardCharsets.UTF_8));
        });
        one("every_observed_slot_can_be_synthetically_transcribed_without_date_authority",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();
            for(int row=0;row<6;row++)for(int col=0;col<7;col++){
                int x=(int)(((long)col*1124)/7)+40,y=130+row*250;
                reject(()->NativeCalendarDateIntent.parse(raw(e,x,y,x+20,y+20),e));
                NativeCalendarDateIntent cell=NativeCalendarDateIntent.parse(gridRaw(e,row*7+col),e);
                NativeCalendarDateIntent.Rect selected=e.projection.modelCellCandidates().get(row*7+col);
                check(cell.modelCell.same(selected)&&cell.cell.left==selected.left+50&&cell.cell.top==selected.top+200,
                        "unique synthetic visible-day slot maps through unchanged private geometry");
            }
        });
        one("whole_month_whole_crop_and_whole_row_are_refused",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();
            for(int[] b:new int[][]{{0,60,1124,1700},{0,0,1124,1700},{0,100,1124,300},{0,613,1224,973}})
                {reject(()->NativeCalendarDateIntent.parse(raw(e,b[0],b[1],b[2],b[3]),e));
                 reject(()->e.projection.toScreen(new NativeCalendarDateIntent.Rect(b[0],b[1],b[2],b[3])));}
            Scenario plain=new Scenario();NativeCalendarDateEnvelope full=plain.capture(null,false);
            reject(()->NativeCalendarDateIntent.parse(raw(full,full.monthRegion.left,full.monthRegion.top,full.monthRegion.right,full.monthRegion.bottom),full));
        });
        one("cross_column_cross_row_gap_header_and_outside_pixels_refused",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();
            for(int[] b:new int[][]{{150,130,180,160},{200,280,230,380},{200,310,230,330},{200,10,230,40},
                    {-1,130,20,160},{200,130,1125,160},{200,130,230,1701},{8191,8191,8192,8192}})
                {reject(()->NativeCalendarDateIntent.parse(raw(e,b[0],b[1],b[2],b[3]),e));
                 reject(()->e.projection.toScreen(new NativeCalendarDateIntent.Rect(b[0],b[1],b[2],b[3])));}
        });
        one("one_pixel_outside_protected_region_does_not_change_model_input",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Scenario current=new Scenario();current.pixel(1000,2500);
            NativeCalendarDateProtocol p=proposed(e);NativeCalendarDateProtocol.Consumption c=p.consumeFresh(current.fresh(e),current.spec.clock);
            Map<?,?> pixels=(Map<?,?>)c.evidence().get("protected_pixel_comparison");
            check(Boolean.TRUE.equals(pixels.get("all_protected_pixels_identical")),"every protected pixel compared");
            check(Boolean.FALSE.equals(pixels.get("full_screenshot_bytes_identical")),"changed outside PNG is explicitly retained");
            check(Boolean.FALSE.equals(c.evidence().get("grants_broker_or_service_authority")),"protocol alone never authorizes an effect");
        });
        one("single_changed_date_pixel_refuses_and_consumes_original_claim",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Scenario current=new Scenario();current.pixel(250,330);
            NativeCalendarDateProtocol p=proposed(e);NativeCalendarDateEnvelope f=current.fresh(e);
            reject(()->p.consumeFresh(f,current.spec.clock));check(p.closed()&&p.consumed(),"changed date cannot retry");
            reject(()->p.consumeFresh(f,current.spec.clock));
        });
        one("single_changed_month_title_pixel_refuses",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Scenario current=new Scenario();current.pixel(80,230);
            NativeCalendarDateProtocol p=proposed(e);NativeCalendarDateEnvelope f=current.fresh(e);reject(()->p.consumeFresh(f,current.spec.clock));
        });
        one("full_tree_and_state_remain_required_even_when_roi_identical",()->{
            for(boolean tree:new boolean[]{false,true}){
                NativeCalendarDateEnvelope e=new Scenario().source();Scenario current=new Scenario();
                if(tree)current.spec.tree=NativeAppEvidence.hash("changed outside tree");else current.spec.state=NativeAppEvidence.hash("changed state");
                NativeCalendarDateProtocol p=proposed(e);NativeCalendarDateEnvelope f=current.fresh(e);reject(()->p.consumeFresh(f,current.spec.clock));
            }
        });
        one("window_rotation_display_and_profile_owner_are_not_pixel_tolerances",()->{
            for(int variant=0;variant<4;variant++){
                NativeCalendarDateEnvelope e=new Scenario().source();Scenario current=new Scenario();
                if(variant==0)current.spec.window++;if(variant==1)current.spec.display++;if(variant==2)current.spec.rotation++;
                if(variant==3)current.spec.owner=NativeAppEvidence.hash("foreign owner");
                NativeCalendarDateProtocol p=proposed(e);reject(()->p.consumeFresh(current.fresh(e),current.spec.clock));
            }
        });
        one("missing_or_overlapping_week_rows_cannot_mint_projection",()->{
            Scenario absent=new Scenario();absent.nodes.removeIf(n->n.id.matches("n2[0-5]"));reject(absent::source);
            Scenario overlap=new Scenario();overlap.nodes.add(NativeCalendarDateProtocolHostTest.node("n40","0/0/8","android.view.View","android.widget.ListView","","",50,300,1174,500,false));reject(overlap::source);
        });
        one("unknown_interactive_or_reparented_rows_cannot_supply_a_grid",()->{
            for(int kind=0;kind<3;kind++){
                Scenario s=new Scenario();s.nodes.removeIf(n->"n20".equals(n.id));
                s.nodes.add(NativeCalendarDateProtocolHostTest.node("n20",kind==2?"0/9/2":"0/0/2",kind==0?"android.widget.Button":"android.view.View",
                        "android.widget.ListView","",kind==1?"unknown row content":"",50,300,1174,500,false));
                if(kind==2){NativeCalendarDateEnvelope e=s.source();reject(()->NativeCalendarDateIntent.parse(raw(e,200,130,230,160),e));reject(()->e.projection.toScreen(new NativeCalendarDateIntent.Rect(200,130,230,160)));}
                else reject(s::source);
            }
        });
        one("changed_row_geometry_is_refused_even_with_reused_tree_hash",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Scenario f=new Scenario();f.nodes.removeIf(n->"n20".equals(n.id));
            f.nodes.add(NativeCalendarDateProtocolHostTest.node("n20","0/0/2","android.view.View","android.widget.ListView","","",51,300,1174,500,false));
            NativeCalendarDateProtocol p=proposed(e);reject(()->p.consumeFresh(f.fresh(e),f.spec.clock));
        });
        one("source_and_model_png_hashes_cannot_be_substituted",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Map<String,Object> f=gridFields(e,1);
            f.put("screen_sha256",e.modelImage().imageSha256);reject(()->NativeCalendarDateIntent.parse(NativeCalendarDateProtocolHostTest.json(f),e));
        });
        one("mutated_or_missing_projected_file_refuses_original_currentness",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Path p=e.modelImage().image.toPath();byte[] bytes=Files.readAllBytes(p);
            bytes[bytes.length-1]^=1;Files.write(p,bytes);reject(e::requireUnchangedOriginal);reject(e.modelImage()::requireCurrent);
            NativeCalendarDateEnvelope missing=new Scenario().source();Files.delete(missing.modelImage().image.toPath());reject(missing::requireUnchangedOriginal);
        });
        one("original_full_png_cannot_mutate_even_outside_crop_after_projection",()->{
            Scenario s=new Scenario();NativeCalendarDateEnvelope e=s.source();s.pixel(1000,2500);reject(e::requireUnchangedOriginal);reject(e.modelImage()::requireCurrent);
        });
        one("source_capture_age_and_retirement_are_rechecked_after_projection_io",()->{
            Scenario s=new Scenario();NativeCalendarDateEnvelope full=s.capture(null,false);s.spec.clock.value=START+2001;
            reject(()->full.projectForModel(new NativeCalendarDateBitmap(),s.spec.clock));
            Scenario retired=new Scenario();NativeCalendarDateEnvelope e=retired.source();retired.spec.live=false;reject(e.modelImage()::requireCurrent);
        });
        one("fresh_pixel_decode_cannot_extend_two_second_or_action_deadline",()->{
            for(int variant=0;variant<2;variant++){
                Scenario s=new Scenario(),f=new Scenario();final int mode=variant;
                final boolean[] armed={false};
                NativeCalendarDateProjection.Codec slow=new NativeCalendarDateProjection.Codec(){
                    final NativeCalendarDateBitmap delegate=new NativeCalendarDateBitmap();
                    public NativeCalendarDateProjection.Pixels decode(byte[] bytes)throws Exception{
                        NativeCalendarDateProjection.Pixels result=delegate.decode(bytes);
                        if(armed[0])f.spec.clock.value=mode==0?START+3501:START+9000;
                        return result;
                    }
                    public byte[] encode(NativeCalendarDateProjection.Pixels pixels)throws Exception{return delegate.encode(pixels);}
                };
                NativeCalendarDateEnvelope e=s.capture(null,false).projectForModel(slow,s.spec.clock);
                f.spec.fresh(variant==0?START+1500:START+8500);
                NativeCalendarDateEnvelope current=f.capture(e.goal,false);NativeCalendarDateProtocol p=proposed(e);armed[0]=true;
                reject(()->p.consumeFresh(current,f.spec.clock));check(p.closed()&&p.consumed(),"decoding cannot renew a spent deadline");
            }
        });
        one("old_observation_path_or_clock_cannot_be_relabelled",()->{
            NativeCalendarDateEnvelope e=new Scenario().source();Scenario f=new Scenario();NativeCalendarDateEnvelope current=f.fresh(e);
            NativeCalendarDateProtocol p=proposed(e);reject(()->p.consumeFresh(e,f.spec.clock));
            check(current.facts.capturedElapsedMs>e.facts.capturedElapsedMs,"test carries a genuinely distinct synthetic new capture");
        });
        one("lossy_encoder_wrong_dimensions_and_transparent_pixels_are_refused",()->{
            for(int kind=0;kind<3;kind++){
                Scenario s=new Scenario();NativeCalendarDateEnvelope full=s.capture(null,false);final int variant=kind;
                NativeCalendarDateProjection.Codec codec=new NativeCalendarDateProjection.Codec(){
                    final NativeCalendarDateBitmap delegate=new NativeCalendarDateBitmap();
                    public NativeCalendarDateProjection.Pixels decode(byte[] bytes)throws Exception{
                        NativeCalendarDateProjection.Pixels p=delegate.decode(bytes);int[] values=p.copyArgb();
                        if(variant==1)return new NativeCalendarDateProjection.Pixels(1,1,new int[]{0xffffffff});
                        if(variant==2)values[0]=0;return new NativeCalendarDateProjection.Pixels(p.width,p.height,values);
                    }
                    public byte[] encode(NativeCalendarDateProjection.Pixels p)throws Exception{
                        int[] values=p.copyArgb();if(variant==0)values[0]^=1;
                        return delegate.encode(new NativeCalendarDateProjection.Pixels(p.width,p.height,values));
                    }
                };
                reject(()->full.projectForModel(codec,s.spec.clock));
            }
        });
        one("single_projection_and_model_slots_do_not_reopen_after_refusal",()->{
            Scenario s=new Scenario();NativeCalendarDateEnvelope e=s.source();reject(()->e.projectForModel(new NativeCalendarDateBitmap(),s.spec.clock));
            NativeCalendarDateProtocol p=new NativeCalendarDateProtocol(e);
            reject(()->p.propose(raw(e,0,0,1124,1700),NativeCalendarDateProtocolHostTest.id(),START+1000,START+9000,START+30000));
            check(p.closed(),"malformed whole-crop output closes model slot");
            reject(()->p.propose(gridRaw(e,1),NativeCalendarDateProtocolHostTest.id(),START+1000,START+9000,START+30000));
        });
        boolean passed=true;for(Map<String,Object> row:cases)passed&=Boolean.TRUE.equals(row.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-model-projection-host.v1");
        report.put("all_pass",passed);report.put("cases",cases.size());report.put("assertions",assertions);report.put("checks",cases);
        report.put("phone_operations",0);report.put("actual_model_executed",false);report.put("android_platform_tested",false);
        report.put("calendar_date_selected",false);report.put("business_verified",false);
        report.put("synthetic_visible_day_transcriptions",true);report.put("legacy_model_rectangles_rejected",true);
        Files.write(out.resolve("CASES.json"),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());if(!passed)System.exit(1);
    }
}
