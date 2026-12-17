package android.hardware.display;
public class DisplayManager {public android.view.Display display;public android.view.Display getDisplay(int id){return display!=null&&display.getDisplayId()==id?display:null;}}
