package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.trillionnium.hepta.mobi048.StrictJson;

/** Pure author-format adapter. Its immutable data grants no Android input.
 * The live wrapper still retains the original policy and current frame. */
final class GuiOwlMobileCodec {
    static final String SCHEMA="hepta.gui-owl-general-tools.v1",MARKER="# "+SCHEMA+"\n";
    static final String AUTHOR_COMMIT="89f32f36745ec3cb2d5b9ad85d617060d4343c41",FUNCTION="mobile_use";
    static final int ACTION_SCALARS=96,MAX_RAW_BYTES=16384;
    static final class Node {
        final String id,label;final int left,top,right,bottom;
        final boolean enabled,editable,focused,password;
        Node(String id,String label,int left,int top,int right,int bottom,boolean enabled,boolean editable,boolean focused,boolean password){
            need(id!=null&&id.matches("n[0-9]{1,5}")&&label!=null,"exact observed node/label required");StrictJson.unicode(label);
            need(left>=-8192&&top>=-8192&&right<=16384&&bottom<=16384&&left<right&&top<bottom,"bounded node geometry required");
            this.id=id;this.label=label;this.left=left;this.top=top;this.right=right;this.bottom=bottom;
            this.enabled=enabled;this.editable=editable;this.focused=focused;this.password=password;
        }
        boolean visible(int w,int h){return enabled&&!password&&right>0&&bottom>0&&left<w&&top<h;}
        boolean contains(int x,int y,int w,int h){return visible(w,h)&&x>=Math.max(0,left)&&x<Math.min(w,right)&&y>=Math.max(0,top)&&y<Math.min(h,bottom);}
    }
    static final class Snapshot {
        final String observation,packageName,imageSha;final int width,height,rotation;
        final Set<String> actions,statuses,edits,clicks;final Map<String,String> labels;
        final Map<String,List<String>> scrolls;final Map<String,Node> nodes;final boolean pointOffered,axImage;
        Snapshot(String observation,String packageName,String imageSha,int width,int height,int rotation,Set<String> actions,
                Set<String> statuses,Map<String,String> labels,List<Node> nodes,Set<String> edits,Map<String,List<String>> scrolls,boolean pointOffered){
            this(observation,packageName,imageSha,width,height,rotation,actions,statuses,labels,nodes,edits,scrolls,
                    pointOffered,false,Collections.<String>emptySet());
        }
        static Snapshot forAxImage(String observation,String packageName,String imageSha,int width,int height,int rotation,Set<String> actions,
                Set<String> statuses,Map<String,String> labels,List<Node> nodes,Set<String> edits,Map<String,List<String>> scrolls,Set<String> clicks){
            return new Snapshot(observation,packageName,imageSha,width,height,rotation,actions,statuses,labels,nodes,edits,scrolls,
                    false,true,clicks);
        }
        private Snapshot(String observation,String packageName,String imageSha,int width,int height,int rotation,Set<String> actions,
                Set<String> statuses,Map<String,String> labels,List<Node> nodes,Set<String> edits,Map<String,List<String>> scrolls,
                boolean pointOffered,boolean axImage,Set<String> clicks){
            need(observation!=null&&observation.matches("[0-9a-f]{32}")&&packageName!=null
                    &&packageName.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+")&&imageSha!=null&&imageSha.matches("[0-9a-f]{64}")
                    &&width>=1&&width<=8192&&height>=1&&height<=8192&&(long)width*height<=16777216L&&rotation>=0&&rotation<=3,"exact original observation/image required");
            need(actions!=null&&statuses!=null&&labels!=null&&nodes!=null&&edits!=null&&scrolls!=null&&clicks!=null,"complete offered domain required");
            need(set("click","type","scroll","back","wait","done").containsAll(actions)&&set("success","partial","failure").containsAll(statuses)
                    &&labels.size()<=512&&nodes.size()<=512&&edits.size()<=512&&scrolls.size()<=512&&clicks.size()<=512,"bounded existing General domain required");
            this.observation=observation;this.packageName=packageName;this.imageSha=imageSha;this.width=width;this.height=height;this.rotation=rotation;
            this.actions=Collections.unmodifiableSet(new TreeSet<String>(actions));this.statuses=Collections.unmodifiableSet(new TreeSet<String>(statuses));
            this.labels=Collections.unmodifiableMap(new TreeMap<String,String>(labels));this.edits=Collections.unmodifiableSet(new TreeSet<String>(edits));
            this.clicks=Collections.unmodifiableSet(new TreeSet<String>(clicks));this.axImage=axImage;
            Map<String,Node> byId=new TreeMap<String,Node>();
            for(Node n:nodes)need(n!=null&&labels.containsKey(n.id)&&n.label.equals(labels.get(n.id))&&byId.put(n.id,n)==null,"unique original node/label required");
            need(byId.keySet().containsAll(edits)&&byId.keySet().containsAll(scrolls.keySet())&&byId.keySet().containsAll(clicks),"every offered input retains its observed node");
            need(clicks.isEmpty()||axImage&&actions.contains("click"),"finite clicks require the explicit AX image domain");
            need(!axImage||!pointOffered,"AX image domain cannot offer raw pixel input");
            this.nodes=Collections.unmodifiableMap(byId);Map<String,List<String>> dirs=new TreeMap<String,List<String>>();
            for(Map.Entry<String,List<String>> row:scrolls.entrySet()){
                need(row.getValue()!=null&&!row.getValue().isEmpty()&&set("forward","backward","up","down","left","right").containsAll(row.getValue())
                        &&new TreeSet<String>(row.getValue()).size()==row.getValue().size(),"exact observed scroll directions required");
                dirs.put(row.getKey(),Collections.unmodifiableList(new ArrayList<String>(row.getValue())));
            }
            this.scrolls=Collections.unmodifiableMap(dirs);need(!pointOffered||actions.contains("click"),"original click domain required");this.pointOffered=pointOffered;
        }
    }
    static final class Result {
        final String normalized,nativeAction,description;final List<Integer> originalPoint;final Map<String,Object> mapping;
        Result(String n,String a,String d,List<Integer> p,Map<String,Object> m){normalized=n;nativeAction=a;description=d;
            originalPoint=p==null?null:Collections.unmodifiableList(new ArrayList<Integer>(p));mapping=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(m));}
    }
    private static final class Scroll {final Node node;final String direction;final Map<String,Object> arguments;
        Scroll(Node n,String d,Map<String,Object> a){node=n;direction=d;arguments=a;}}
    private static final class Click {final Node node;final Map<String,Object> arguments;
        Click(Node n,Map<String,Object> a){node=n;arguments=a;}}
    final Snapshot source;final String grammar,menuJson;final List<String> omittedScrolls,omittedClicks;
    private final Node input;private final Map<String,Scroll> finiteSwipes;private final Map<String,Click> finiteClicks;
    GuiOwlMobileCodec(Snapshot source){
        need(source!=null,"original offered snapshot required");this.source=source;Node focused=null;boolean ambiguous=false;
        if(source.actions.contains("type"))for(String id:source.edits){Node n=source.nodes.get(id);
            if(!n.visible(source.width,source.height)||!n.editable||!n.focused)continue;
            if(focused!=null){ambiguous=true;break;}focused=n;}
        input=ambiguous?null:focused;List<Object> menu=new ArrayList<Object>();List<String> branches=new ArrayList<String>();
        Map<String,Click> clicks=new TreeMap<String,Click>();Set<String> clickCollisions=new TreeSet<String>(),omittedClickRows=new TreeSet<String>();
        if(source.axImage)for(String id:source.clicks){
            Node n=source.nodes.get(id);Map<String,Object> args=finiteClick(n);
            if(args==null){omittedClickRows.add(id+":centre_not_representable");continue;}
            String key=StrictJson.write(args);Click previous=clicks.put(key,new Click(n,args));
            if(previous!=null){clickCollisions.add(key);omittedClickRows.add(previous.node.id+":ambiguous_centre_pair");}
            if(clickCollisions.contains(key))omittedClickRows.add(id+":ambiguous_centre_pair");
        }
        for(String collision:clickCollisions)clicks.remove(collision);
        finiteClicks=Collections.unmodifiableMap(clicks);omittedClicks=Collections.unmodifiableList(new ArrayList<String>(omittedClickRows));
        for(Click click:finiteClicks.values()){
            branches.add(literal(StrictJson.write(click.arguments)));
            menu.add(fields("arguments",click.arguments,"observed_node_id",click.node.id,"observed_node_label",click.node.label));
        }
        if(source.pointOffered){branches.add(literal("{\"action\":\"click\",\"coordinate\":[")+" unit "+literal(",")+" unit "+literal("]}"));
            menu.add(fields("action","click","coordinate_range",Arrays.asList(0,1000),"coordinate_space","complete current screenshot, original orientation",
                    "endpoint_1000","last source pixel; other out-of-range values are rejected"));}
        if(input!=null){branches.add(literal("{\"action\":\"type\",\"text\":")+" input-string "+literal("}"));
            menu.add(fields("action","type","focused_node_id",input.id,"focused_node_label",input.label,"text_effect","replace whole offered field; no append or submit"));}
        Map<String,Scroll> swipes=new TreeMap<String,Scroll>();Set<String> collisions=new TreeSet<String>();List<String> omitted=new ArrayList<String>();
        if(source.actions.contains("scroll"))for(Map.Entry<String,List<String>> row:source.scrolls.entrySet()){
            Node n=source.nodes.get(row.getKey());List<String> directions=row.getValue();
            for(String direction:directions){
                // Prefer an offered explicit axis over its generic next/previous
                // label. No unoffered direction or pixel gesture is introduced.
                if("forward".equals(direction)&&(directions.contains("down")||directions.contains("right")))continue;
                if("backward".equals(direction)&&(directions.contains("up")||directions.contains("left")))continue;
                Map<String,Object> args=finiteSwipe(n,direction);String name=n.id+":"+direction;
                if(args==null){omitted.add(name+":geometry_not_representable");continue;}
                String key=StrictJson.write(args);Scroll previous=swipes.put(key,new Scroll(n,direction,args));
                if(previous!=null){collisions.add(key);omitted.add(previous.node.id+":"+previous.direction+":ambiguous_pair");}
                if(collisions.contains(key))omitted.add(name+":ambiguous_pair");
            }
        }
        for(String collision:collisions)swipes.remove(collision);finiteSwipes=Collections.unmodifiableMap(swipes);omittedScrolls=Collections.unmodifiableList(omitted);
        for(Scroll scroll:finiteSwipes.values()){
            branches.add(literal(StrictJson.write(scroll.arguments)));menu.add(fields("arguments",scroll.arguments,"observed_node_id",scroll.node.id,
                    "observed_node_label",scroll.node.label,"observed_scroll_direction",scroll.direction,"effect","exact offered AX scroll; not a raw swipe permit"));}
        if(source.actions.contains("back")){Map<String,Object> a=fields("action","system_button","button","Back");branches.add(literal(StrictJson.write(a)));menu.add(a);}
        if(source.actions.contains("wait")){Map<String,Object> a=fields("action","wait","time",1);branches.add(literal(StrictJson.write(a)));menu.add(a);}
        if(source.actions.contains("done")){
            for(String status:Arrays.asList("success","failure"))if(source.statuses.contains(status)){
                Map<String,Object> a=fields("action","terminate","status",status);branches.add(literal(StrictJson.write(a)));menu.add(a);}
            if(source.statuses.contains("success")){branches.add(literal("{\"action\":\"answer\",\"text\":")+" answer-string "+literal("}"));
                menu.add(fields("action","answer","text_effect","return requested answer as model completion report"));}
        }
        need(!branches.isEmpty(),"at least one representable original action required");
        grammar=MARKER+"root ::= "+literal("Action: ")+" description "+literal("\n<tool_call>\n{\"name\":\"mobile_use\",\"arguments\":")
                +" ("+join(branches," | ")+") "+literal("}\n</tool_call>")+"\n"
                +"description ::= [^<>\\x00-\\x1F]{1,96}\n"
                +"input-string ::= "+literal("\"")+" json-char{0,1024} "+literal("\"")+"\n"
                +"answer-string ::= "+literal("\"")+" json-char{1,1024} "+literal("\"")+"\n"
                // StrictJson.write uses lower-case hexadecimal JSON control escapes.
                // The grammar and canonical decoder therefore share one spelling;
                // a sampled short escape must not be rejected after generation.
                +"json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\] | "+literal("\\u00")+" (\"0\" [1-9a-f] | \"1\" [0-9a-f])\n"
                +(source.pointOffered?"unit ::= \"0\" | [1-9] [0-9]{0,2} | \"1000\"\n":"");
        need(bytes(grammar)<=65536,"bounded GUI-Owl grammar required");
        Map<String,Object> menuFields=fields("function",FUNCTION,"actions",menu,"omitted_scrolls",omittedScrolls,
                "type_requires_unique_current_focused_field",true,"no_raw_swipe_dispatch",true);
        if(source.axImage){menuFields.put("click_domain","finite_exact_observed_ax_nodes");
            menuFields.put("click_effect","exact offered AX click; coordinates select a fixed observed node, not a pixel input permit");
            menuFields.put("omitted_clicks",omittedClicks);menuFields.put("no_raw_click_dispatch",true);}
        menuJson=StrictJson.write(menuFields);
    }
    Result decode(String raw){
        need(raw!=null&&!raw.isEmpty()&&bytes(raw)<=MAX_RAW_BYTES,"bounded complete original output required");StrictJson.unicode(raw);
        String prefix="Action: ",middle="\n<tool_call>\n",suffix="\n</tool_call>";
        need(raw.startsWith(prefix)&&raw.endsWith(suffix),"exact Action and complete tool_call required");
        int split=raw.indexOf(middle,prefix.length());need(split>=prefix.length()&&raw.indexOf(middle,split+middle.length())<0,"exactly one call required");
        String description=raw.substring(prefix.length(),split);plainDescription(description);
        String body=raw.substring(split+middle.length(),raw.length()-suffix.length());Map<String,Object> call=StrictJson.object(body);exact(call,"name","arguments");
        need(FUNCTION.equals(call.get("name")),"only author's mobile_use function offered");Map<String,Object> args=object(call.get("arguments"));
        need(args.get("action") instanceof String,"exact mobile action required");String action=(String)args.get("action");
        Map<String,Object> canonical,normalized,mapping=fields("native_action",action);List<Integer> point=null;
        switch(action){
            case "click":{
                exact(args,"action","coordinate");need(source.pointOffered||source.axImage&&source.actions.contains("click"),"original click domain not offered");
                List<Object> pair=list(args.get("coordinate"));need(pair.size()==2,"exact coordinate pair required");
                int nx=unit(pair.get(0)),ny=unit(pair.get(1));point=Arrays.asList(nx,ny);canonical=fields("action","click","coordinate",point);
                if(source.axImage){
                    Click click=finiteClicks.get(StrictJson.write(canonical));need(click!=null,"exact unambiguous offered AX centre pair required");
                    normalized=nodeAction(description,"click",click.node);
                    mapping.put("target_node_id",click.node.id);mapping.put("target_node_label",click.node.label);
                    mapping.put("original_normalized_coordinate",point);mapping.put("coordinate_mapping","exact finite observed AX centre-pair dictionary");
                    mapping.put("raw_click_dispatched",false);break;
                }
                int x=originalPixel(nx,source.width),y=originalPixel(ny,source.height);normalized=action(description,"click");
                normalized.put("image_sha256",source.imageSha);normalized.put("x",x);normalized.put("y",y);
                mapping.put("original_normalized_coordinate",point);mapping.put("source_pixel",Arrays.asList(x,y));
                mapping.put("coordinate_mapping","floor(n*original_size/1000); exact 1000 maps to last pixel");break;}
            case "type":{
                exact(args,"action","text");need(input!=null&&source.actions.contains("type"),"unique focused offered edit required");
                String value=text(args.get("text"),false);canonical=fields("action","type","text",value);normalized=nodeAction(description,"type",input);normalized.put("text",value);
                mapping.put("target_node_id",input.id);mapping.put("target_node_label",input.label);mapping.put("text_effect","replace_entire_observed_field");break;}
            case "swipe":{
                exact(args,"action","coordinate","coordinate2");need(source.actions.contains("scroll"),"original AX scroll not offered");
                List<Integer> first=pair(args.get("coordinate")),second=pair(args.get("coordinate2"));canonical=fields("action","swipe","coordinate",first,"coordinate2",second);
                Scroll scroll=finiteSwipes.get(StrictJson.write(canonical));need(scroll!=null,"exact unambiguous offered AX pair required");
                normalized=nodeAction(description,"scroll",scroll.node);normalized.put("direction",scroll.direction);
                mapping.put("target_node_id",scroll.node.id);mapping.put("target_node_label",scroll.node.label);mapping.put("observed_scroll_direction",scroll.direction);
                mapping.put("raw_swipe_dispatched",false);break;}
            case "system_button":
                exact(args,"action","button");need(source.actions.contains("back")&&"Back".equals(args.get("button")),"only original same-task Back offered");
                canonical=fields("action","system_button","button","Back");normalized=action(description,"back");break;
            case "wait":
                exact(args,"action","time");need(source.actions.contains("wait")&&integer(args.get("time"))==1,"only offered one-second wait accepted");
                canonical=fields("action","wait","time",1);normalized=action(description,"wait");normalized.put("duration_ms",1000);break;
            case "terminate":{
                exact(args,"action","status");need(args.get("status") instanceof String,"exact terminal status required");String status=(String)args.get("status");
                need(source.actions.contains("done")&&source.statuses.contains(status)&&("success".equals(status)||"failure".equals(status)),"original author terminal status not offered");
                canonical=fields("action","terminate","status",status);normalized=action(description,"done");normalized.put("status",status);normalized.put("summary",description);
                mapping.put("business_success_verified",false);break;}
            case "answer":{
                exact(args,"action","text");need(source.actions.contains("done")&&source.statuses.contains("success"),"answer completion not offered");
                String value=text(args.get("text"),true);canonical=fields("action","answer","text",value);normalized=action(description,"done");
                normalized.put("status","success");normalized.put("summary",value);mapping.put("business_success_verified",false);break;}
            default:throw new IllegalArgumentException("mobile action outside original offered domain");
        }
        need(body.equals(StrictJson.write(fields("name",FUNCTION,"arguments",canonical))),"exact canonical sampled call required");
        need(source.actions.contains(normalized.get("action")),"mapped action outside original policy");
        mapping.put("source_image_sha256",source.imageSha);mapping.put("source_width",source.width);mapping.put("source_height",source.height);
        mapping.put("source_rotation",source.rotation);mapping.put("source_image_transformed",false);mapping.put("live_dispatch_checks_required",true);
        return new Result(StrictJson.write(normalized),action,description,point,mapping);
    }
    private Map<String,Object> action(String reason,String action){return fields("reason",reason,"action",action,"observation_id",source.observation,"package",source.packageName);}
    private Map<String,Object> nodeAction(String reason,String action,Node node){
        need(source.labels.containsKey(node.id)&&node.label.equals(source.labels.get(node.id)),"original node/label changed");
        Map<String,Object> out=action(reason,action);out.put("node_label",node.label);out.put("node_id",node.id);return out;}
    private Map<String,Object> finiteClick(Node n){
        if(!n.visible(source.width,source.height))return null;
        int l=Math.max(0,n.left),t=Math.max(0,n.top),r=Math.min(source.width,n.right),b=Math.min(source.height,n.bottom);
        int x=l+(r-l)/2,y=t+(b-t)/2;
        List<Integer> point=Arrays.asList(normalizedPixel(x,source.width),normalizedPixel(y,source.height));
        if(!n.contains(originalPixel(point.get(0),source.width),originalPixel(point.get(1),source.height),source.width,source.height))return null;
        return fields("action","click","coordinate",point);
    }
    private Map<String,Object> finiteSwipe(Node n,String direction){
        if(!n.visible(source.width,source.height))return null;
        int l=Math.max(0,n.left),t=Math.max(0,n.top),r=Math.min(source.width,n.right),b=Math.min(source.height,n.bottom);
        if(r-l<4||b-t<4)return null;
        int cx=l+(r-l)/2,cy=t+(b-t)/2,loX=l+(r-l)*3/10,hiX=l+(r-l)*7/10,loY=t+(b-t)*3/10,hiY=t+(b-t)*7/10;
        int x1=cx,y1=cy,x2=cx,y2=cy;
        if("down".equals(direction)||"forward".equals(direction)){y1=hiY;y2=loY;}
        else if("up".equals(direction)||"backward".equals(direction)){y1=loY;y2=hiY;}
        else if("right".equals(direction)){x1=hiX;x2=loX;}else if("left".equals(direction)){x1=loX;x2=hiX;}else return null;
        List<Integer> a=Arrays.asList(normalizedPixel(x1,source.width),normalizedPixel(y1,source.height));
        List<Integer> z=Arrays.asList(normalizedPixel(x2,source.width),normalizedPixel(y2,source.height));
        if(a.equals(z)||!n.contains(originalPixel(a.get(0),source.width),originalPixel(a.get(1),source.height),source.width,source.height)
                ||!n.contains(originalPixel(z.get(0),source.width),originalPixel(z.get(1),source.height),source.width,source.height))return null;
        return fields("action","swipe","coordinate",a,"coordinate2",z);
    }
    private static int normalizedPixel(int p,int size){return (int)(((long)p*1000L+size/2)/size);}
    static int originalPixel(int n,int size){need(n>=0&&n<=1000&&size>=1&&size<=8192,"bounded normalized coordinate required");return n==1000?size-1:(int)((long)n*size/1000L);}
    private static List<Integer> pair(Object value){List<Object> p=list(value);need(p.size()==2,"exact pair required");return Arrays.asList(unit(p.get(0)),unit(p.get(1)));}
    private static int unit(Object value){int n=integer(value);need(n>=0&&n<=1000,"coordinate outside 0..1000");return n;}
    private static int integer(Object value){need(value instanceof BigDecimal&&((BigDecimal)value).scale()==0,"canonical JSON integer required");
        try{return ((BigDecimal)value).intValueExact();}catch(ArithmeticException invalid){throw new IllegalArgumentException("bounded integer required");}}
    private static String text(Object value,boolean nonempty){need(value instanceof String,"exact text string required");String s=(String)value;StrictJson.unicode(s);
        int n=s.codePointCount(0,s.length());need(s.indexOf('\0')<0&&n<=1024&&(!nonempty||n>0)&&bytes(s)<=4096,"existing General text/answer bound exceeded");return s;}
    private static void plainDescription(String s){int n=s.codePointCount(0,s.length());need(n>=1&&n<=ACTION_SCALARS,"Action description must be 1..96 Unicode scalars");
        for(int i=0;i<s.length();i++){char c=s.charAt(i);need(c>=32&&c!='<'&&c!='>',"one plain Action line required");}}
    static Map<String,Object> fields(Object... pairs){Map<String,Object> out=new LinkedHashMap<String,Object>();for(int i=0;i<pairs.length;i+=2)out.put((String)pairs[i],pairs[i+1]);return out;}
    private static Set<String> set(String... values){return new TreeSet<String>(Arrays.asList(values));}
    private static void exact(Map<String,Object> value,String... keys){need(value.keySet().equals(set(keys)),"missing/additional action fields");}
    @SuppressWarnings("unchecked") static Map<String,Object> object(Object v){need(v instanceof Map,"JSON object required");return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") static List<Object> list(Object v){need(v instanceof List,"JSON array required");return (List<Object>)v;}
    private static String literal(String value){return StrictJson.write(value);}private static int bytes(String value){return value.getBytes(StandardCharsets.UTF_8).length;}
    private static String join(List<String> values,String separator){StringBuilder out=new StringBuilder();for(String s:values){if(out.length()>0)out.append(separator);out.append(s);}return out.toString();}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
}
