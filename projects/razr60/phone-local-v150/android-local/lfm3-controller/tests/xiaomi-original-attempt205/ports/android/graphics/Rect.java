package android.graphics;

/** Host-only integer rectangle value port. No display, input, or platform call. */
public class Rect {
    public int left,top,right,bottom;
    public Rect(int left,int top,int right,int bottom){this.left=left;this.top=top;this.right=right;this.bottom=bottom;}
    public Rect(Rect other){this(other.left,other.top,other.right,other.bottom);}
    public int width(){return right-left;}
    public int height(){return bottom-top;}
    public int centerX(){return (left+right)>>1;}
    public int centerY(){return (top+bottom)>>1;}
    public boolean isEmpty(){return left>=right||top>=bottom;}
    public boolean contains(int x,int y){return left<right&&top<bottom&&x>=left&&x<right&&y>=top&&y<bottom;}
    @Override public boolean equals(Object value){if(!(value instanceof Rect))return false;Rect r=(Rect)value;return left==r.left&&top==r.top&&right==r.right&&bottom==r.bottom;}
    @Override public int hashCode(){return (((left*31)+top)*31+right)*31+bottom;}
}
