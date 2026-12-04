package org.trillionnium.hepta.local;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;

/** Platform codec only. Geometry, source identity, exact pixel comparison and
 * coordinate mapping are enforced by NativeCalendarDateProjection. */
final class NativeCalendarDateBitmap implements NativeCalendarDateProjection.Codec {
    @Override public NativeCalendarDateProjection.Pixels decode(byte[] png)throws Exception{
        int[] geometry=UiVenusInputContract.png(png);Bitmap bitmap=null;
        try{
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            options.inPremultiplied=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            bitmap=BitmapFactory.decodeByteArray(png,0,png.length,options);
            if(bitmap==null||bitmap.getWidth()!=geometry[0]||bitmap.getHeight()!=geometry[1])
                throw new IllegalArgumentException("original calendar PNG must decode at its actual geometry");
            int[] pixels=new int[Math.multiplyExact(geometry[0],geometry[1])];
            bitmap.getPixels(pixels,0,geometry[0],0,0,geometry[0],geometry[1]);
            return new NativeCalendarDateProjection.Pixels(geometry[0],geometry[1],pixels);
        }finally{if(bitmap!=null)bitmap.recycle();}
    }
    @Override public byte[] encode(NativeCalendarDateProjection.Pixels pixels)throws Exception{
        Bitmap bitmap=null;
        try{
            bitmap=Bitmap.createBitmap(pixels.copyArgb(),pixels.width,pixels.height,Bitmap.Config.ARGB_8888);
            ByteArrayOutputStream encoded=new ByteArrayOutputStream();
            if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,encoded))throw new IllegalStateException("lossless calendar PNG encoding failed");
            return encoded.toByteArray();
        }finally{if(bitmap!=null)bitmap.recycle();}
    }
}
