package org.trillionnium.hepta.local;

import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

/** One finite read-only terminal beside the original public task artifacts.
 * No manual Owner/Ready/Request, action, model call or navigation authority is created. */
final class NativePublicPreviewCaptureFiles {
    static final String LEAF="native-public-preview-capture.json";
    interface Current { void require(); }
    private NativePublicPreviewCaptureFiles(){}
    static void publish(File directory,NativeAppSession.PublicPreviewCapture capture,
            PhoneObservation observed,Current current)throws Exception{
        need(current!=null&&capture!=null&&observed!=null,"actual public capture source required");
        current.require();capture.requireCurrent(android.os.SystemClock.elapsedRealtime());
        // Spend before I/O. A failure cannot issue another capture or replay its prior effect.
        Map<String,Object> source=capture.consume(android.os.SystemClock.elapsedRealtime());
        requireDirectory(directory);
        NativeAppEvidence.Frame before=capture.before;
        need(observed.id.equals(before.observationId)&&observed.pixelNativeCensus!=null
                &&observed.pixelNativeCensus==before.pixelNativeCensus
                &&ObservationCaptureEvidence.PIXELS.equals(observed.captureKind)&&observed.capture==null
                &&observed.screenshot!=null&&observed.screenshot.getParentFile().equals(directory)
                &&observed.screenshot.getName().equals(observed.id+".png"),
                "same original complete public pixel observation required");
        MobiMindPrivateFiles.Read frame=MobiMindPrivateFiles.read(
                new File(directory,"native-app-frame-"+observed.id+".json"),2*1024*1024,true);
        need(Arrays.equals(frame.bytes,observed.toEvidenceJson().toString(2).getBytes(StandardCharsets.UTF_8))
                &&before.sourceRecordSha.equals(sha(frame.bytes)),"original public frame record differs");
        MobiMindPrivateFiles.Read png=MobiMindPrivateFiles.read(observed.screenshot,PixelNativeCensusEvidence.MAX_PNG_BYTES,true);
        PixelNativeCensusEvidence.Png checked;
        try(ByteArrayInputStream bytes=new ByteArrayInputStream(png.bytes)){
            checked=PixelNativeCensusEvidence.readPng(bytes,observed.width,observed.height);
        }
        need(checked.sha256.equals(observed.screenshotSha256)&&checked.sha256.equals(before.screenshotSha),
                "original public PNG differs");
        File censusFile=new File(directory,observed.id+"-pixels-native-census.json");
        MobiMindPrivateFiles.Read census=MobiMindPrivateFiles.read(censusFile,ObservationCaptureEvidence.MAX_RECEIPT_BYTES,true);
        need(Arrays.equals(census.bytes,observed.pixelNativeCensus.receiptBytes())
                &&sha(census.bytes).equals(observed.pixelNativeCensus.receiptSha256),
                "original public complete census receipt differs");
        Map<String,Object> persisted=observed.pixelNativeCensus.summary();
        Map<String,Object> value=NativeAppEvidence.map();
        value.put("schema","hepta.public-order-preview-capture-terminal.v1");
        value.put("task_id",capture.session.taskId);value.put("owner_sha256",capture.session.goal.ownerSha256);
        value.put("status","partial");value.put("source",source);value.put("pixel_native_census",persisted);
        value.put("frame",artifact("native-app-frame-"+observed.id+".json",frame.bytes));
        value.put("png",artifact(observed.id+".png",png.bytes));
        value.put("full_census",artifact(censusFile.getName(),census.bytes));
        value.put("manual_fixture",false);value.put("manual_request_consumed",false);
        value.put("preceding_navigation_model_issued",true);value.put("capture_performed_input",false);
        value.put("new_complete_observation_archived",true);value.put("sku_panel_semantics_verified",false);
        value.put("selected_variant_verified",false);value.put("quantity_verified",false);
        value.put("checkout_total_verified",false);value.put("confirmation_page_verified",false);
        value.put("automatic_continuation",false);value.put("order_submitted",false);
        value.put("payment_attempted",false);value.put("business_success",false);
        value.put("cleanup_known",null);value.put("cleanup_result_supplied_by_original_controller_finally",true);
        value.put("finished_elapsed_ms",android.os.SystemClock.elapsedRealtime());
        // Reuse only the original bounded null-preserving JSON value serializer.
        byte[] raw=NativeOrderPreviewManual.json(value);
        current.require();capture.requireCurrent(android.os.SystemClock.elapsedRealtime());
        frame.unchangedPath();png.unchangedPath();census.unchangedPath();
        File terminal=new File(directory,LEAF);MobiMindPrivateFiles.writeNew(terminal,raw);
        MobiMindPrivateFiles.Read saved=MobiMindPrivateFiles.read(terminal,4*1024*1024,true);
        need(Arrays.equals(raw,saved.bytes),"public capture terminal readback differs");
        saved.unchangedPath();frame.unchangedPath();png.unchangedPath();census.unchangedPath();
        current.require();capture.requireCurrent(android.os.SystemClock.elapsedRealtime());
    }
    private static Map<String,Object> artifact(String leaf,byte[] raw){
        Map<String,Object> value=NativeAppEvidence.map();value.put("leaf",leaf);value.put("bytes",raw.length);
        value.put("sha256",sha(raw));return NativeAppEvidence.immutableMap(value);
    }
    private static String sha(byte[] raw){return NativeOrderPreviewManual.sha256(raw);}
    private static void requireDirectory(File directory)throws Exception{
        need(directory!=null&&directory.getAbsoluteFile().equals(directory.getCanonicalFile()),"canonical private task directory required");
        StructStat st=Os.lstat(directory.getPath());
        need(OsConstants.S_ISDIR(st.st_mode)&&st.st_uid==android.os.Process.myUid()&&(st.st_mode&0777)==0700,
                "original private same-UID task directory required");
    }
    private static void need(boolean value,String why){NativeAppEvidence.need(value,why);}
}
