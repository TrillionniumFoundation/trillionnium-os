package org.trillionnium.hepta.local;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/** Real private Adapter input/receipt/Session path for the production projection.
 * Native process return, Android IO and clocks are the existing explicit ports.
 * No model, live phone, input capability or business success is claimed. */
public final class NativeCalendarProjectionAdapterHostTest {
    private static int assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void refuses(Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|java.io.IOException expected){refused=true;}
        check(refused,"required private producer refusal missing");
    }
    static void one(String name,Work work){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int before=assertions;
        try{work.run();row.put("passed",true);}catch(Throwable failure){row.put("passed",false);row.put("error",failure.toString());
            java.io.StringWriter trace=new java.io.StringWriter();failure.printStackTrace(new java.io.PrintWriter(trace));row.put("stack",trace.toString());}
        row.put("assertions",assertions-before);cases.add(row);
    }
    static final class Codec implements NativeCalendarDateProjection.Codec {
        public NativeCalendarDateProjection.Pixels decode(byte[] bytes)throws Exception{
            BufferedImage image=ImageIO.read(new ByteArrayInputStream(bytes));if(image==null)throw new IllegalArgumentException("host PNG decoder");
            int w=image.getWidth(),h=image.getHeight();return new NativeCalendarDateProjection.Pixels(w,h,image.getRGB(0,0,w,h,null,0,w));
        }
        public byte[] encode(NativeCalendarDateProjection.Pixels pixels)throws Exception{
            BufferedImage image=new BufferedImage(pixels.width,pixels.height,BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0,0,pixels.width,pixels.height,pixels.copyArgb(),0,pixels.width);ByteArrayOutputStream output=new ByteArrayOutputStream();
            if(!ImageIO.write(image,"png",output))throw new IllegalArgumentException("host PNG encoder");return output.toByteArray();
        }
    }
    static final class Signal implements NativeAppSession.CalendarModelSignal {
        int ready,failed;String error;
        public void onModelReady(){ready++;}
        public void onModelFailure(String detail,boolean cleanup){failed++;error=detail;}
    }
    static final class Run {
        final NativeCalendarDateModelHostTest.Environment env;final Signal signal=new Signal();final Object round;
        Run(NativeCalendarDateModelHostTest.Environment env)throws Exception{
            this.env=env;
            VlmInferenceAdapter.AcceptedRequestCallback callback=env.offer.modelCallback(signal);
            env.adapter.generateObserved(new JSONObject(env.source.modelPromptEvidence()).toString(),
                    "只转录本次局部图每行七格的可见数字，未知写0；不选择日期或输出坐标。",env.frame,env.grammar,256,120000,callback);
            env.executor.take();round=NativeCalendarDateModelHostTest.field(NativeCalendarDateModelHostTest.field(env.adapter,"task"),"current");
            env.guard.round=round;env.lastRound=round;
            NativeCalendarDateModelHostTest.prepareReturned(env,round);
        }
        VlmInferenceAdapter.AcceptedRequest finish()throws Exception{
            env.nativeEnv.clock.now=NativeCalendarDateSessionHostTest.START+1000;
            NativeCalendarDateModelHostTest.call(env.adapter,"finishRequest",round,null);
            return (VlmInferenceAdapter.AcceptedRequest)NativeCalendarDateModelHostTest.field(round,"acceptedCalendarRequest");
        }
    }
    static NativeCalendarDateModelHostTest.Environment environment()throws Exception{
        return new NativeCalendarDateModelHostTest.Environment(new Codec(),new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false));
    }
    static Map<String,Object> object(byte[] b)throws Exception{return VlmResultContract.jsonObject(b);}
    public static void main(String[] args)throws Exception{
        Path out=Paths.get(args[0]),work=Paths.get(args[1]);Files.createDirectory(work);
        NativeCalendarDateSessionHostTest.work=work;
        NativeCalendarDateModelHostTest.template=Files.readAllBytes(Paths.get(args[2]));
        NativeCalendarDateModelHostTest.lfmTemplate=Files.readAllBytes(Paths.get(args[3]));
        BufferedImage image=new BufferedImage(1224,2992,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){int c=(x*31+y*17)&255;image.setRGB(x,y,(c<<16)|(((c+41)&255)<<8)|((c+79)&255));}
        ByteArrayOutputStream encoded=new ByteArrayOutputStream();check(ImageIO.write(image,"png",encoded),"host full PNG required");
        NativeCalendarDateSessionHostTest.png=encoded.toByteArray();
        one("actual_lfm3_crop_inputs_private_receipt_and_session_registration",()->{
            try(NativeCalendarDateModelHostTest.Environment e=environment()){
                byte[] full=Files.readAllBytes(e.originalFrame.image.toPath()),crop=Files.readAllBytes(e.frame.image.toPath());
                check(!Arrays.equals(full,crop)&&e.frame.width==1124&&e.frame.height==1700,"production projection must change the actual image");
                check(Arrays.equals(e.originalFrame.taskOwnerEvidence(),e.frame.taskOwnerEvidence())
                        &&new String(e.frame.taskOwnerEvidence(),StandardCharsets.UTF_8).equals(e.nativeEnv.owner),"same original instruction bytes");
                Run r=new Run(e);Map<String,byte[]> input=NativeCalendarDateModelHostTest.inputs(r.round);
                Map<String,Object> request=object(input.get("request.json")),owner=object(input.get("owner.json"));
                check(Arrays.equals(input.get("screen.png"),crop),"actual persisted native input is the unchanged crop PNG");
                check(e.frame.imageSha256.equals(request.get("image_sha256"))&&e.frame.imageSha256.equals(owner.get("image_sha256")),"native request and current-frame owner bind actual crop hash");
                check(((Number)request.get("image_width")).intValue()==e.frame.width&&((Number)request.get("image_height")).intValue()==e.frame.height
                        &&request.get("image_width").equals(owner.get("image_width"))&&request.get("image_height").equals(owner.get("image_height")),"both original production JSON files use crop dimensions");
                Path roundDir=((java.io.File)NativeCalendarDateModelHostTest.field(r.round,"directory")).toPath();
                check(Arrays.equals(Files.readAllBytes(roundDir.resolve("task-owner.txt")),e.originalFrame.taskOwnerEvidence()),"separate immutable task owner file retains full original instruction");
                check(e.originalFrame.ownerSha256.equals(owner.get("task_owner_sha256")),"owner digest remains original text digest");
                VlmInferenceAdapter.AcceptedRequest accepted=r.finish();
                check(accepted!=null&&r.signal.ready==1&&r.signal.failed==0,"actual private accepted producer callback: "+r.signal.error);
                accepted.requireBound(e.adapter,e.frame,e.grammar);
                refuses(()->accepted.requireBound(e.adapter,e.originalFrame,e.grammar));
                NativeAppSession.CalendarModelRequest registered=e.offer.registerModelReply();
                check(registered!=null,"actual original Session registered the opaque private request");
                Map<String,Object> journal=object(Files.readAllBytes(e.nativeEnv.directory.resolve("native-calendar-model-registration.json")));
                @SuppressWarnings("unchecked") Map<String,Object> intent=(Map<String,Object>)journal.get("intent");
                check(e.originalFrame.imageSha256.equals(intent.get("screen_sha256")),"model semantic protocol preserves original full-frame hash");
                check(Boolean.TRUE.equals(intent.get("observed_week_row_and_column_verified"))&&NativeCalendarDateIntent.GRID_ACTION.equals(intent.get("model_action"))
                        &&Boolean.FALSE.equals(intent.get("visible_day_semantics_independently_verified")),"actual Session checks row/column while synthetic transcription never proves date");
                check(Boolean.FALSE.equals(journal.get("calendar_permit_issued"))&&Boolean.FALSE.equals(journal.get("android_dispatch_authority")),"model registration does not issue an input permit");
                Map<String,Object> projection=e.source.projection.evidence();
                check(e.originalFrame.image.getName().equals(projection.get("source_file_name"))
                        &&((Number)projection.get("source_png_bytes")).intValue()==full.length
                        &&((Number)projection.get("model_png_bytes")).intValue()==crop.length,"journal source/model file identities include actual byte lengths");
                check(Arrays.equals(full,Files.readAllBytes(e.originalFrame.image.toPath())),"actual adapter leaves the full original PNG intact");
                Map<String,Object> proof=new LinkedHashMap<String,Object>();proof.put("projection",projection);proof.put("request",request);proof.put("current_frame_owner",owner);proof.put("accepted_request",accepted.evidence());proof.put("model_registration",journal);
                proof.put("native_worker_return_is_synthetic",true);proof.put("phone_operations",0);proof.put("model_executions",0);proof.put("business_verified",false);
                Files.write(out.resolve("PROJECTION-ADAPTER-CHAIN.json"),new JSONObject(proof).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
            }
        });
        one("native_receipt_cannot_substitute_original_full_frame_height",()->{
            try(NativeCalendarDateModelHostTest.Environment e=environment()){
                Run r=new Run(e);Path receipt=((java.io.File)NativeCalendarDateModelHostTest.field(r.round,"directory")).toPath().resolve("native-result.json");
                Map<String,Object> bad=object(Files.readAllBytes(receipt));bad.put("image_height",e.originalFrame.height);
                Files.write(receipt,NativeCalendarDateModelHostTest.json(bad));
                check(r.finish()==null&&r.signal.ready==0&&r.signal.failed==1,"false full-frame native geometry must be refused");
            }
        });
        one("original_full_png_change_invalidates_accepted_crop",()->{
            try(NativeCalendarDateModelHostTest.Environment e=environment()){
                Run r=new Run(e);VlmInferenceAdapter.AcceptedRequest accepted=r.finish();check(accepted!=null,"actual private proof first");
                Files.write(e.originalFrame.image.toPath(),new byte[]{1,2,3});refuses(()->accepted.requireBound(e.adapter,e.frame,e.grammar));
            }
        });
        one("crop_png_change_invalidates_accepted_crop",()->{
            try(NativeCalendarDateModelHostTest.Environment e=environment()){
                Run r=new Run(e);VlmInferenceAdapter.AcceptedRequest accepted=r.finish();check(accepted!=null,"actual private proof first");
                Files.write(e.frame.image.toPath(),new byte[]{1,2,3});refuses(()->accepted.requireBound(e.adapter,e.frame,e.grammar));
            }
        });
        one("same_crop_bytes_cannot_replace_exact_frame_object",()->{
            try(NativeCalendarDateModelHostTest.Environment e=environment()){
                Run r=new Run(e);VlmInferenceAdapter.AcceptedRequest accepted=r.finish();check(accepted!=null,"actual private proof first");
                LocalInference.CurrentFrame f=e.frame,copy=new LocalInference.CurrentFrame(f.image,f.taskId,f.ownerSha256,f.observationId,f.backgroundGeneration,f.packageName,
                    f.imageSha256,f.width,f.height,f.displayId,f.windowId,f.rotation,f.capturedElapsedMillis,f.taskOwnerEvidence(),e.guard);
                refuses(()->accepted.requireBound(e.adapter,copy,e.grammar));
            }
        });
        boolean all=true;for(Map<String,Object> row:cases)all&=Boolean.TRUE.equals(row.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-projection-adapter-host.v1");
        report.put("all_pass",all);report.put("cases",cases.size());report.put("assertions",assertions);report.put("results",cases);
        report.put("whole_actual_adapter_and_private_producer",true);report.put("native_return_android_io_and_clock_synthetic",true);
        report.put("private_accepted_constructor_invoked_by_fixture",false);report.put("phone_operations",0);report.put("model_executions",0);report.put("business_verified",false);
        Files.write(out.resolve("PROJECTION-ADAPTER-CASES.json"),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        LocalModelEngine.fixtureShutdownCancellation();System.out.println(new JSONObject(report).toString());
        if(!all)throw new AssertionError("actual projected model path failed");
    }
}
