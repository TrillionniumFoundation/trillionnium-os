package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Exact decoded image identity. Compression bytes identify the model input;
 * this separate hash compares every actual ARGB pixel and its full geometry.
 * It cannot prove a capture happened or authorize an input. */
final class GeneralAppVisualPixels {
    static String sha(int width,int height,int[] argb,Runnable current)throws Exception {
        if(width<1||height<1||width>8192||height>8192||(long)width*height>16777216L
                ||argb==null||argb.length!=(long)width*height||current==null)
            throw new IllegalArgumentException("GENERAL_VISUAL_PIXEL_GEOMETRY");
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        digest.update("hepta.general-app-argb-pixels.v1\n".getBytes(StandardCharsets.UTF_8));
        digest.update(new byte[]{(byte)(width>>>24),(byte)(width>>>16),(byte)(width>>>8),(byte)width,
                (byte)(height>>>24),(byte)(height>>>16),(byte)(height>>>8),(byte)height});
        byte[] block=new byte[65536];int offset=0;
        for(int pixel:argb){
            block[offset++]=(byte)(pixel>>>24);block[offset++]=(byte)(pixel>>>16);
            block[offset++]=(byte)(pixel>>>8);block[offset++]=(byte)pixel;
            if(offset==block.length){current.run();digest.update(block);offset=0;}
        }
        current.run();if(offset>0)digest.update(block,0,offset);
        StringBuilder out=new StringBuilder(64);for(byte b:digest.digest())out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return out.toString();
    }
}
