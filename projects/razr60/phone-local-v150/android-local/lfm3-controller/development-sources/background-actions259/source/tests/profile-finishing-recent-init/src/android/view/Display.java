package android.view;
public final class Display {public final DisplayInfo info;public int state,rotation;public boolean valid=true;
 public Display(DisplayInfo i,int s){info=i;state=s;} public int getDisplayId(){return info.displayId;}public int getType(){return info.type;}public String getUniqueId(){return info.uniqueId;}public String getName(){return info.name;}public int getFlags(){return info.flags;}public int getState(){return state;}public int getRotation(){return rotation;}public boolean isValid(){return valid;}
 public void getRealMetrics(android.util.DisplayMetrics m){m.widthPixels=info.logicalWidth;m.heightPixels=info.logicalHeight;m.densityDpi=info.logicalDensityDpi;}
 public boolean getDisplayInfo(DisplayInfo into)throws Exception{for(java.lang.reflect.Field f:DisplayInfo.class.getFields())f.set(into,f.get(info));return valid;}
}
