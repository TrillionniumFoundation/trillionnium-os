package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Data-only closed shape for the pinned Ctrip1779 1224x2992 calendar.
 * Each full image independently proves this fixed contour. Pair differences,
 * caller rectangles and serialized records never select a mask or grant input. */
public final class GeneralAppCalendarRoundedScope {
    public static final String REVISION="ctrip1779_complete_rounded_modal_calendar_v2";
    public static final String SCHEMA="hepta.general-calendar-rounded-shape.v2";
    public static final String SHAPE_ID="ctrip1779_1224x2992_top169_radius24_whitecap32";
    public static final int WIDTH=1224,HEIGHT=2992,TOP=169,RADIUS=24,WHITE_CAP_ROWS=32,EXCLUDED_PIXELS=302;
    // Closed raster contour; the last row is opaque, not inferred from a diff.
    private static final int[] CUT={24,18,15,13,11,10,9,8,7,6,5,4,4,3,3,2,2,2,1,1,1,1,1,0};
    public static final String SHAPE_SHA256=shapeSha();
    private GeneralAppCalendarRoundedScope(){}
    public static int cut(int y){return y>=0&&y<CUT.length?CUT[y]:0;}
    public static int[] cuts(){return CUT.clone();}
    public static boolean geometry(int w,int h,int top){return w==WIDTH&&h==HEIGHT&&top==TOP;}
    public static boolean intersectsExcluded(int left,int top,int right,int bottom){
        for(int y=Math.max(top,TOP);y<Math.min(bottom,TOP+RADIUS);y++){
            int c=cut(y-TOP);
            if(c>0&&((left<c&&right>0)||(left<WIDTH&&right>WIDTH-c)))return true;
        }
        return false;
    }
    /** Initial pure recognition may decline. A selected scope's fresh capture
     * must call sha(): no fallback or scope change after ticket preparation. */
    public static boolean supported(int w,int h,int top,int[] argb,Runnable current){
        if(argb==null||argb.length!=(long)w*h||current==null)
            throw new IllegalArgumentException("CALENDAR_ROUNDED_PIXEL_INPUT");
        if(!geometry(w,h,top))return false;
        for(int dy=0;dy<WHITE_CAP_ROWS;dy++){
            current.run();int c=cut(dy),offset=(TOP+dy)*WIDTH;
            for(int x=0;x<WIDTH;x++){
                int pixel=argb[offset+x];boolean outside=x<c||x>=WIDTH-c;
                if((pixel>>>24)!=255||(outside?(pixel==0xffffffff):(pixel!=0xffffffff)))return false;
            }
        }
        return true;
    }
    public static String sha(int w,int h,int top,int[] argb,Runnable current)throws Exception{
        if(!supported(w,h,top,argb,current))
            throw new IllegalStateException("CALENDAR_ROUNDED_CONTOUR_CHANGED");
        MessageDigest d=MessageDigest.getInstance("SHA-256");
        d.update("hepta.general-calendar-rounded-panel-argb.v2\n".getBytes(StandardCharsets.UTF_8));
        d.update(SHAPE_SHA256.getBytes(StandardCharsets.US_ASCII));
        for(int n:new int[]{WIDTH,HEIGHT,TOP,RADIUS,WHITE_CAP_ROWS,EXCLUDED_PIXELS})word(d,n);
        byte[] block=new byte[65536];int offset=0;
        for(int y=TOP;y<HEIGHT;y++){
            int c=cut(y-TOP);
            for(int x=c;x<WIDTH-c;x++){
                int pixel=argb[y*WIDTH+x];
                if((pixel>>>24)!=255)throw new IllegalStateException("CALENDAR_ROUNDED_SCREENSHOT_ALPHA");
                block[offset++]=(byte)(pixel>>>24);block[offset++]=(byte)(pixel>>>16);
                block[offset++]=(byte)(pixel>>>8);block[offset++]=(byte)pixel;
                if(offset==block.length){current.run();d.update(block);offset=0;}
            }
        }
        current.run();if(offset>0)d.update(block,0,offset);return hex(d.digest());
    }
    private static String shapeSha(){
        try{
            MessageDigest d=MessageDigest.getInstance("SHA-256");
            d.update((SCHEMA+"\n"+SHAPE_ID+"\n").getBytes(StandardCharsets.US_ASCII));
            for(int n:new int[]{WIDTH,HEIGHT,TOP,RADIUS,WHITE_CAP_ROWS,EXCLUDED_PIXELS})word(d,n);
            int count=0;for(int n:CUT){word(d,n);count+=2*n;}
            if(count!=EXCLUDED_PIXELS)throw new IllegalStateException("CALENDAR_ROUNDED_FIXED_MASK_COUNT");
            return hex(d.digest());
        }catch(java.security.NoSuchAlgorithmException error){throw new ExceptionInInitializerError(error);}
    }
    private static void word(MessageDigest d,int n){
        d.update(new byte[]{(byte)(n>>>24),(byte)(n>>>16),(byte)(n>>>8),(byte)n});
    }
    private static String hex(byte[] bytes){
        StringBuilder out=new StringBuilder(64);
        for(byte b:bytes)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();
    }
}
