package org.trillionnium.hepta.local;
import java.util.*;

/** Fully synthetic public fixture. No phone census, title, search hint,
 * account, screenshot, profile marker or device artifact is embedded here. */
final class SyntheticHomeFixture {
 static Map<String,Object> map(){return new TreeMap<String,Object>();}
 @SuppressWarnings("unchecked") static Object copy(Object x){
  if(x instanceof Map){Map<String,Object>r=map();for(Map.Entry<String,Object>e:((Map<String,Object>)x).entrySet())r.put(e.getKey(),copy(e.getValue()));return r;}
  if(x instanceof List){List<Object>r=new ArrayList<Object>();for(Object o:(List<?>)x)r.add(copy(o));return r;}return x;
 }
 static Map<String,Object> node(String path,String parent,String cls,String view,String text,String description,List<Integer>bounds,int children,boolean click,boolean scroll){
  Map<String,Object>n=map();n.put("path",path);n.put("parent_class",parent);n.put("package","ctrip.android.view");n.put("window_id",498);
  n.put("class",cls);n.put("view_id",view);n.put("text",text);n.put("description",description);n.put("label",text.isEmpty()?description:text);
  n.put("ref_signature_sha256",NativeAppEvidence.hash("SYNTHETIC_PUBLIC_NODE:"+path));n.put("bounds",bounds);n.put("children",children);
  n.put("visible",true);n.put("enabled",true);n.put("clickable",click);n.put("action_click",click);n.put("scrollable",scroll);
  for(String k:Arrays.asList("editable","focused","password","selected","checkable","checked"))n.put(k,false);
  n.put("scroll_actions",scroll?"hepta.observed-scroll-actions.v1|observed|left|right":"hepta.observed-scroll-actions.v1|observed");
  n.put("ime_enter","hepta.observed-ime-enter.v1|true|false|null");n.put("input_sha256",null);return n;
 }
 static void hintReference(Map<String,Object>n){
  List<?>b=(List<?>)n.get("bounds");String rect="Rect("+b.get(0)+", "+b.get(1)+" - "+b.get(2)+", "+b.get(3)+")";
  String base=NativeActionSnapshotCheck.hash(n.get("package")+"\u0001"+n.get("window_id")+"\u0001"+n.get("class")+"\u0001"+n.get("view_id")+"\u0001"
   +rect+"\u0001"+n.get("text")+"\u0001"+n.get("description")+"\u0001true|false|false|false");
  n.put("label",n.get("text"));n.put("ref_signature_sha256",NativeActionSnapshotCheck.hash(ObservedChildText.notApplicable().bind(base)
   +"\nscroll_actions="+n.get("scroll_actions")+"\nime_enter="+n.get("ime_enter")+"|focused=false|full_input=null"));
 }
 static Map<String,Object> raw(boolean rotated){
  Map<String,Map<String,Object>>nodes=new TreeMap<String,Map<String,Object>>();
  nodes.put("0",node("0","","android.widget.FrameLayout","","","",Arrays.asList(0,0,1224,2992),7,false,false));
  nodes.put("0/0",node("0/0","android.widget.FrameLayout","androidx.viewpager.widget.ViewPager","","","",Arrays.asList(0,400,1224,700),5,false,true));
  for(int i=0;i<5;i++)nodes.put("0/0/"+i,node("0/0/"+i,"androidx.viewpager.widget.ViewPager","android.view.ViewGroup",
   "ctrip.android.view:id/"+NativeActionSnapshotCheck.TILE_IDS[i],"","",Arrays.asList(i*240,430,(i+1)*240,650),0,true,false));
  for(int i=1;i<=4;i++)nodes.put("0/"+i,node("0/"+i,"android.widget.FrameLayout","android.widget.TextView","","公开固定示例"+i,"",
   Arrays.asList(20,800+i*80,1000,850+i*80),0,false,false));
  nodes.put("0/5",node("0/5","android.widget.FrameLayout","android.widget.FrameLayout","","","搜索",Arrays.asList(36,154,1032,262),3,true,false));
  Map<String,Object>a=node("0/5/0","android.widget.FrameLayout","android.widget.TextView","","公开测试提示甲","",Arrays.asList(72,175,681,240),0,false,false);
  Map<String,Object>z=node("0/5/1","android.widget.FrameLayout","android.widget.TextView","","公开测试提示乙","",Arrays.asList(72,175,591,90),0,false,false);
  if(rotated){a.put("bounds",Arrays.asList(72,175,681,90));a.put("visible",false);a.put("label",null);a.put("ref_signature_sha256",null);
   z.put("bounds",Arrays.asList(72,175,591,240));hintReference(z);
  }else{hintReference(a);z.put("visible",false);z.put("label",null);z.put("ref_signature_sha256",null);}
  nodes.put("0/5/0",a);nodes.put("0/5/1",z);
  nodes.put("0/5/2",node("0/5/2","android.widget.FrameLayout","android.widget.TextView","","搜索","",Arrays.asList(859,159,1027,257),0,true,false));
  nodes.put("0/6",node("0/6","android.widget.FrameLayout","android.widget.ImageView","","","地图搜索",Arrays.asList(1056,154,1188,262),0,true,false));
  Map<String,Object>r=map(),read=map();r.put("native_nodes",new ArrayList<Map<String,Object>>(nodes.values()));
  read.put("reported_windows",Collections.<String,Object>singletonMap("synthetic_window_id",498));r.put("read",read);return r;
 }
}
