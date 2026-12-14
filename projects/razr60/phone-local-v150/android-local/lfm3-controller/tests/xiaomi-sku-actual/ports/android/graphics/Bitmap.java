package android.graphics;
/** Explicit host-only resource port. No Android pixels, drawing or screenshot API. */
public final class Bitmap {
    private final int width,height;private boolean recycled;public int recycleCalls;
    public Bitmap(int width,int height){this.width=width;this.height=height;}
    public int getWidth(){return width;}public int getHeight(){return height;}
    public boolean isRecycled(){return recycled;}
    public void recycle(){recycled=true;recycleCalls++;}
}
