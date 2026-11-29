package org.trillionnium.hepta.local;
import android.os.SystemClock;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import static org.trillionnium.hepta.local.DetailScrollHostTest.*;

/** The same original public OWNER is run through real parser/Selection/Gate/copy/Session on both sources. */
public final class PublicPreviewRouteProbe {
    static final String PUBLIC="在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static void need(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception{
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        fixtures=Paths.get(args[1]);pngPath=Paths.get(args[2]);output=Paths.get(args[3]);
        Files.createDirectories(output);NativeProfileIdentityHostTest.workspace=output;
        boolean expected="public".equals(args[4]);SystemClock.now=1000000;
        Map<String,Object> result=map("schema","hepta.public-preview.route-probe.v1","mode",args[4],"phone_operations",0,
                "native_inference",false,"synthetic_lifecycle_pixels_and_model",true,"business_success",false);
        try(H h=new H(PUBLIC)){
            need(h.task.goal.immutableOwner.equals(PUBLIC),"original OWNER retained");
            need(h.task.goal.recognition.equals("complete_literal_one_unit_budgeted_order_preview.v1"),"public recognition retained");
            need(NativeOrderPreviewManual.recognize(h.task.goal)==null,"never a manual owner");
            need(h.auth.authorization.allows("scroll")==expected,"original bound ceiling decision");
            LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
            boolean admitted=true;String refusal=null;
            try{PublicPreviewRuntimePort.requireLfm3VlToolsSelection(config,PUBLIC,h.auth.authorization,h.env.session.selection,h.task.goal);}
            catch(IllegalArgumentException no){admitted=false;refusal=no.getMessage();}
            need(admitted==expected,"actual visual-runtime admission branch");
            h.route();Pixels p=new Pixels(h);
            NativeAppEvidence.Frame copied=p.copyThroughOriginalPhone();
            need((copied.pixelNativeCensus!=null)==expected,"actual full PhoneObservation copy capability");
            h.frame=copied;SystemClock.now=p.at+20;h.task.observed(copied);
            need((h.task.domain().detailScroll!=null)==expected,"actual public detail disclosure Domain");
            need(!h.task.domain().resultReady,"no shopping success");
            result.put("owner",PUBLIC);result.put("owner_sha256",h.task.goal.ownerSha256);
            result.put("goal",h.task.goal.evidence());result.put("authorization",h.auth.evidence());
            result.put("same_actual_selection",h.env.session.selection.json().toMap());
            result.put("visual_tools_admitted",admitted);result.put("visual_tools_refusal",refusal);
            result.put("complete_pixel_companion_retained",copied.pixelNativeCensus!=null);
            result.put("actual_detail_disclosure_offered",h.task.domain().detailScroll!=null);
            result.put("domain",h.task.domain().evidence());result.put("journal",h.journal);
            result.put("all_pass",true);
        }
        Files.write(output.resolve("RESULT.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println("PASS "+args[4]+" original public OWNER route");
    }
}
