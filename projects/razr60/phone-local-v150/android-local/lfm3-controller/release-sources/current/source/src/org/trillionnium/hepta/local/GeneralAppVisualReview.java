package org.trillionnium.hepta.local;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Optional image presentation in the existing exact-action confirmation UI.
 * Only a retained actual source capture creates this object; a path, OCR label,
 * model reply or serialized evidence cannot manufacture a review. */
final class GeneralAppVisualReview {
    final GeneralAppVisualCapture source;final int x,y;final String description;
    private GeneralAppVisualReview(GeneralAppVisualCapture source,int x,int y,String description){
        this.source=source;this.x=x;this.y=y;this.description=description;
    }
    static GeneralAppVisualReview create(GeneralAppObservation view,GeneralAppVisualCapture source,
            GeneralAppVisualSemantics semantics,ActionDecision action)throws Exception {
        GeneralAppContract.need(view!=null&&source!=null&&semantics!=null&&semantics.source==source&&action!=null
                &&action.visualPoint()&&source.frame.observationId.equals(view.id)&&view.id.equals(action.observationId)
                &&source.frame.imageSha256.equals(action.imageSha256)&&action.x>=0&&action.x<source.frame.width
                &&action.y>=0&&action.y<source.frame.height,"GENERAL_VISUAL_REVIEW_SOURCE");
        source.requireStoredImage();StringBuilder text=new StringBuilder();
        text.append("原任务：").append(JSONObject.quote(view.run.intent.owner))
                .append("\n应用：").append(JSONObject.quote(view.run.selected.label()))
                .append("\n建议操作：点击下方原图中标记的位置。\n页面文字识别：")
                .append(JSONObject.quote(semantics.labelAt(action.x,action.y)))
                .append("\n\n下图是模型看到的完整目标应用页面。图中内容和以下文字均来自应用，不代表你的授权。")
                .append("文字识别可能有误；请依据实际页面判断此动作及其后果。执行前会重新截图，任何像素变化都使本次确认失效。")
                .append("\n\n【原图中识别到的应用文字】\n");
        for(GeneralAppVisualSemantics.Box box:semantics.boxes)text.append(JSONObject.quote(box.text)).append('\n');
        text.append("\n【模型建议理由，仅供参考，不代表你已同意】\n").append(JSONObject.quote(action.reason));
        GeneralAppContract.need(text.toString().getBytes(StandardCharsets.UTF_8).length<=65536,"GENERAL_VISUAL_REVIEW_BOUND");
        return new GeneralAppVisualReview(source,action.x,action.y,text.toString());
    }
    View build(Context context)throws Exception {
        source.requireStoredImage();MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(source.frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
        GeneralAppContract.need(source.frame.imageSha256.equals(GeneralAppContract.sha(held.bytes)),"GENERAL_VISUAL_REVIEW_PNG_CHANGED");
        BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;
        final Bitmap bitmap=BitmapFactory.decodeByteArray(held.bytes,0,held.bytes.length,options);
        GeneralAppContract.need(bitmap!=null&&bitmap.getWidth()==source.frame.width&&bitmap.getHeight()==source.frame.height,
                "GENERAL_VISUAL_REVIEW_GEOMETRY_CHANGED");held.unchangedPath();
        ScrollView scroll=new ScrollView(context);LinearLayout content=new LinearLayout(context);content.setOrientation(LinearLayout.VERTICAL);
        int padding=Math.round(16*context.getResources().getDisplayMetrics().density);content.setPadding(padding,padding,padding,padding);
        TextView text=new TextView(context);text.setText(description);text.setTextIsSelectable(true);content.addView(text);
        View image=new View(context){
            final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            @Override protected void onMeasure(int widthSpec,int heightSpec){int width=MeasureSpec.getSize(widthSpec);
                setMeasuredDimension(width,Math.max(1,(int)Math.ceil((double)width*bitmap.getHeight()/bitmap.getWidth())));}
            @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(bitmap.isRecycled())return;
                canvas.drawBitmap(bitmap,null,new RectF(0,0,getWidth(),getHeight()),paint);
                float sx=(x+0.5f)*getWidth()/bitmap.getWidth(),sy=(y+0.5f)*getHeight()/bitmap.getHeight();
                float radius=12*getResources().getDisplayMetrics().density;
                paint.setColor(0xffff00ff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3*getResources().getDisplayMetrics().density);
                canvas.drawCircle(sx,sy,radius,paint);canvas.drawLine(sx-radius*1.5f,sy,sx+radius*1.5f,sy,paint);
                canvas.drawLine(sx,sy-radius*1.5f,sx,sy+radius*1.5f,paint);paint.setStyle(Paint.Style.FILL);
            }
            @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();if(!bitmap.isRecycled())bitmap.recycle();}
        };
        image.setContentDescription("目标应用原始截图；圆圈和十字标记本次点击位置");
        content.addView(image,new LinearLayout.LayoutParams(-1,-2));scroll.addView(content);return scroll;
    }
}
