package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

/** Executes the complete production LocalInference class; no Android or model simulation. */
public final class CurrentFrameAdmissionHostTest {
    private static final String TASK="0123456789abcdef0123456789abcdef";
    private static final String GENERATION="01234567-89ab-cdef-0123-456789abcdef";
    private static final String IMAGE_SHA="1111111111111111111111111111111111111111111111111111111111111111";
    private static final byte[] OWNER="写备忘录：明天买牛奶。\n保留原始空格  和换行。".getBytes(StandardCharsets.UTF_8);
    private static int cases,failed;
    private interface Checked { void run() throws Exception; }

    private static String sha(byte[] bytes)throws Exception {
        StringBuilder out=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return out.toString();
    }
    private static LocalInference.CurrentFrame frame(int display, String digest, byte[] owner, LocalInference.Currentness current){
        return new LocalInference.CurrentFrame(new File("synthetic-frame.png"),TASK,digest,"observation-1",GENERATION,
                "org.example.framefixture",IMAGE_SHA,640,480,display,7,0,1000L,owner,current);
    }
    private static LocalInference.CurrentObservation text(int display,String digest,byte[] owner){
        return new LocalInference.CurrentObservation(TASK,digest,"observation-1",GENERATION,"org.example.framefixture",
                display,2000L,"{}".getBytes(StandardCharsets.UTF_8),owner,()->{});
    }
    private static void check(String name,Checked test){
        cases++;
        try{test.run();System.out.println("PASS "+name);}
        catch(Throwable bad){failed++;System.out.println("FAIL "+name+": "+bad.getClass().getSimpleName()+": "+bad.getMessage());}
    }
    private static void rejected(Checked test)throws Exception{
        try{test.run();}catch(IllegalArgumentException expected){return;}
        throw new AssertionError("invalid frame was accepted");
    }
    private static void need(boolean condition,String why){if(!condition)throw new AssertionError(why);}

    public static void main(String[] args)throws Exception{
        final String digest=sha(OWNER);
        check("valid_virtual_display_2",()->need(frame(2,digest,OWNER,()->{}).displayId==2,"display changed"));
        check("valid_synthetic_virtual_display_42",()->need(frame(42,digest,OWNER,()->{}).displayId==42,"display changed"));
        check("physical_main_display_0_rejected",()->rejected(()->frame(0,digest,OWNER,()->{})));
        check("physical_cover_display_1_rejected",()->rejected(()->frame(1,digest,OWNER,()->{})));
        check("negative_display_rejected",()->rejected(()->frame(-1,digest,OWNER,()->{})));
        check("mismatched_owner_digest_rejected",()->rejected(()->frame(42,IMAGE_SHA,OWNER,()->{})));
        check("bit_corrupted_owner_rejected",()->{byte[] changed=OWNER.clone();changed[0]^=1;rejected(()->frame(42,digest,changed,()->{}));});
        check("null_owner_rejected",()->rejected(()->frame(42,digest,null,()->{})));
        check("empty_owner_rejected",()->rejected(()->frame(42,sha(new byte[0]),new byte[0],()->{})));
        check("oversize_owner_rejected",()->{byte[] value=new byte[1601];Arrays.fill(value,(byte)'a');rejected(()->frame(42,sha(value),value,()->{}));});
        check("max_size_valid_utf8_owner_accepted",()->{byte[] value=new byte[1600];Arrays.fill(value,(byte)'a');need(frame(42,sha(value),value,()->{}).taskOwnerEvidence().length==1600,"owner limit changed");});
        check("invalid_utf8_matching_digest_rejected",()->{byte[] bad={(byte)0xc3,0x28};rejected(()->frame(42,sha(bad),bad,()->{}));});
        check("utf8_overlong_encoding_rejected",()->{byte[] bad={(byte)0xc0,(byte)0xaf};rejected(()->frame(42,sha(bad),bad,()->{}));});
        check("utf8_encoded_surrogate_rejected",()->{byte[] bad={(byte)0xed,(byte)0xa0,(byte)0x80};rejected(()->frame(42,sha(bad),bad,()->{}));});
        check("utf8_truncated_multibyte_rejected",()->{byte[] bad={(byte)0xf0,(byte)0x9f};rejected(()->frame(42,sha(bad),bad,()->{}));});
        check("chinese_literal_bytes_preserved",()->need(Arrays.equals(frame(42,digest,OWNER,()->{}).taskOwnerEvidence(),OWNER),"literal owner changed"));
        check("supplementary_unicode_preserved",()->{byte[] value="备忘录🙂\n咖啡𠀀".getBytes(StandardCharsets.UTF_8);need(Arrays.equals(frame(42,sha(value),value,()->{}).taskOwnerEvidence(),value),"supplementary unicode changed");});
        check("caller_mutation_cannot_change_retained_owner",()->{byte[] value=OWNER.clone();LocalInference.CurrentFrame f=frame(42,digest,value,()->{});value[0]^=1;need(Arrays.equals(f.taskOwnerEvidence(),OWNER),"caller bytes aliased");});
        check("returned_owner_copy_cannot_change_retained_owner",()->{LocalInference.CurrentFrame f=frame(42,digest,OWNER,()->{});byte[] value=f.taskOwnerEvidence();value[0]^=1;need(Arrays.equals(f.taskOwnerEvidence(),OWNER),"returned bytes aliased");});
        check("currentness_callback_still_required",()->{LocalInference.CurrentFrame f=frame(42,digest,OWNER,null);try{f.requireCurrent();}catch(IllegalStateException expected){return;}throw new AssertionError("absent authority accepted");});
        check("live_currentness_callback_runs",()->{int[] count={0};LocalInference.CurrentFrame f=frame(42,digest,OWNER,()->count[0]++);f.requireCurrent();need(count[0]==1,"live callback omitted");});
        check("retired_currentness_still_refuses",()->{LocalInference.CurrentFrame f=frame(42,digest,OWNER,()->{throw new IllegalStateException("retired");});try{f.requireCurrent();}catch(IllegalStateException expected){need("retired".equals(expected.getMessage()),"wrong failure");return;}throw new AssertionError("retired authority accepted");});
        check("legacy_constructor_retains_no_authority",()->{LocalInference.CurrentFrame f=new LocalInference.CurrentFrame(new File("synthetic-frame.png"),TASK,digest,"observation-1",GENERATION,"org.example.framefixture",IMAGE_SHA,640,480,42,7,0,1000L,OWNER);try{f.requireCurrent();}catch(IllegalStateException expected){return;}throw new AssertionError("legacy constructor granted authority");});
        check("legacy_constructor_cover_rejected",()->rejected(()->new LocalInference.CurrentFrame(new File("synthetic-frame.png"),TASK,digest,"observation-1",GENERATION,"org.example.framefixture",IMAGE_SHA,640,480,1,7,0,1000L,OWNER)));
        check("text_frame_cover_still_rejected",()->rejected(()->text(1,digest,OWNER)));
        check("text_frame_owner_mismatch_still_rejected",()->rejected(()->text(42,IMAGE_SHA,OWNER)));
        check("text_frame_virtual_success_unchanged",()->need(Arrays.equals(text(42,digest,OWNER).taskOwnerEvidence(),OWNER),"text path changed"));
        check("null_digest_rejected",()->rejected(()->frame(42,null,OWNER,()->{})));
        check("invalid_digest_shape_rejected",()->rejected(()->frame(42,"short",OWNER,()->{})));
        System.out.println("SUMMARY cases="+cases+" failed="+failed+" passed="+(cases-failed));
        if(failed!=0)System.exit(1);
    }
}
