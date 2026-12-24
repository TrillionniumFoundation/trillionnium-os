package org.trillionnium.hepta.local;
import android.util.SparseArray;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.WindowOwnership;

/** Complete read-only Contacts -> Dialer AX. No click, input, screenshot or action permit. */
final class ContactsModelObservation {
    interface Source {
        ContactsModelReadResult.Identity identity();
        int displayId();
        void requireReadActive() throws Exception;
        void requireCurrentInstallations() throws Exception;
        WindowOwnership window(int windowId,int taskId,long deadline) throws Exception;
    }
    interface Node extends AutoCloseable {
        boolean refresh(); int windowId(); String packageName(); String className();
        String text(); String description(); boolean visible(); boolean password();
        int childCount(); Node child(int index); void close();
    }
    private static final class AndroidNode implements Node {
        private AccessibilityNodeInfo value;
        AndroidNode(AccessibilityNodeInfo value){need(value!=null,"CONTACTS_AX_NULL_NODE");this.value=value;}
        private AccessibilityNodeInfo current(){need(value!=null,"CONTACTS_AX_NODE_CLOSED");return value;}
        public boolean refresh(){return current().refresh();}
        public int windowId(){return current().getWindowId();}
        private String string(CharSequence x){return x==null?"":x.toString();}
        public String packageName(){return string(current().getPackageName());}
        public String className(){return string(current().getClassName());}
        public String text(){return string(current().getText());}
        public String description(){return string(current().getContentDescription());}
        public boolean visible(){return current().isVisibleToUser();}
        public boolean password(){return current().isPassword();}
        public int childCount(){return current().getChildCount();}
        public Node child(int n){AccessibilityNodeInfo x=current().getChild(n);return x==null?null:new AndroidNode(x);}
        public void close(){AccessibilityNodeInfo x=value;value=null;if(x!=null)x.recycle();}
    }
    private static void need(boolean ok,String reason){if(!ok)throw new IllegalStateException(reason);}
    private static String field(String value){
        need(value!=null&&value.length()<=ContactsModelReadResult.MAX_FIELD_UTF16&&value.indexOf('\0')<0,"CONTACTS_AX_FULL_FIELD_BOUND");
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(Character.isHighSurrogate(c)){need(i+1<value.length()&&Character.isLowSurrogate(value.charAt(++i)),"CONTACTS_AX_INVALID_UNICODE");}
            else need(!Character.isLowSurrogate(c),"CONTACTS_AX_INVALID_UNICODE");
        }
        return value;
    }
    private static JSONObject row(Node node,String id,String path,int window,String pkg,boolean inheritedPassword)throws Exception{
        need(node.refresh(),"CONTACTS_AX_REFRESH_FAILED");
        need(node.windowId()==window&&pkg.equals(node.packageName()),"CONTACTS_AX_NODE_OWNER_CHANGED");
        int children=node.childCount();need(children>=0&&children<=ContactsModelReadResult.MAX_NODES,"CONTACTS_AX_CHILD_COUNT");
        boolean password=inheritedPassword||node.password();
        return new JSONObject().put("id",id).put("path",path).put("window",window).put("package",pkg)
                .put("class",field(node.className())).put("text",password?"":field(node.text()))
                .put("description",password?"":field(node.description())).put("visible",node.visible())
                .put("password",password).put("child_count",children);
    }
    /** Root remains caller-owned. All children are closed, even on refusal. No partial graph escapes. */
    static JSONArray completeNodes(Node root,int window,String pkg)throws Exception{
        need(root!=null&&window>=0&&pkg!=null&&!pkg.isEmpty(),"CONTACTS_AX_ROOT_ARGUMENT");
        JSONArray all=new JSONArray();walk(root,"0",window,pkg,false,all,1);
        need(all.length()>0&&all.toString().getBytes(StandardCharsets.UTF_8).length<=ContactsModelReadResult.MAX_GRAPH_UTF8,"CONTACTS_AX_GRAPH_BOUND");
        return all;
    }
    private static void walk(Node node,String path,int window,String pkg,boolean inheritedPassword,JSONArray all,int depth)throws Exception{
        need(depth<=65&&path.length()<=2048&&all.length()<ContactsModelReadResult.MAX_NODES,"CONTACTS_AX_COMPLETE_GRAPH_BOUND");
        JSONObject before=row(node,"n"+all.length(),path,window,pkg,inheritedPassword);all.put(before);
        int count=before.getInt("child_count");
        for(int i=0;i<count;i++){
            Node child=node.child(i);need(child!=null,"CONTACTS_AX_MISSING_CHILD");
            try{walk(child,path+"/"+i,window,pkg,before.getBoolean("password"),all,depth+1);}finally{child.close();}
        }
        JSONObject after=row(node,before.getString("id"),path,window,pkg,inheritedPassword);
        for(String key:new String[]{"id","path","window","package","class","text","description","visible","password","child_count"})
            need(before.get(key).equals(after.get(key)),"CONTACTS_AX_NODE_CHANGED_DURING_READ");
    }
    private static final class Selected implements AutoCloseable {
        final AccessibilityWindowInfo window; final AndroidNode root;
        final int id,task,display; final String windowSet;
        Selected(AccessibilityWindowInfo window,AccessibilityNodeInfo root,int task,String windowSet){
            this.window=window;this.root=new AndroidNode(root);id=window.getId();display=window.getDisplayId();this.task=task;this.windowSet=windowSet;
        }
        public void close(){root.close();window.recycle();}
    }
    private static final class InitialNotReady extends Exception{}
    private static Selected selected(HeptaAccessibilityService service,Source source,boolean initial)throws Exception{
        source.requireReadActive();need(service!=null&&service==HeptaAccessibilityService.connected(),"CONTACTS_AX_SERVICE_CHANGED");
        int display=source.displayId();need(display>1,"CONTACTS_AX_PHYSICAL_DISPLAY_REFUSED");
        SparseArray<List<AccessibilityWindowInfo>> all=null;
        try{
            all=service.getWindowsOnAllDisplays();need(all!=null,"CONTACTS_AX_WINDOW_CENSUS_UNKNOWN");
            List<AccessibilityWindowInfo> rows=all.get(display);
            if(initial&&(rows==null||rows.isEmpty()))throw new InitialNotReady();
            need(rows!=null&&rows.size()==1,"CONTACTS_AX_REQUIRES_ONE_OWNED_APP_WINDOW");
            AccessibilityWindowInfo w=rows.get(0);
            need(w!=null&&w.getDisplayId()==display&&w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION,"CONTACTS_AX_WINDOW_OWNER");
            int task=HeptaAccessibilityService.actualProfileAccessibilityTaskId(w);
            need(task>0,"CONTACTS_AX_WINDOW_TASK_UNKNOWN");
            AccessibilityNodeInfo root=w.getRoot();need(root!=null,"CONTACTS_AX_ROOT_MISSING");
            AccessibilityWindowInfo copy=null;
            try{
                String pkg=source.identity().plan.logical.packageName;
                need(root.refresh()&&pkg.contentEquals(root.getPackageName()==null?"":root.getPackageName())&&root.getWindowId()==w.getId(),"CONTACTS_AX_ROOT_OWNER");
                String canonical=new JSONArray().put(new JSONObject().put("display",display).put("window",w.getId()).put("task",task).put("type",w.getType()).put("package",pkg)).toString();
                copy=AccessibilityWindowInfo.obtain(w);Selected result=new Selected(copy,root,task,org.trillionnium.hepta.background.GeneralAppContract.sha(canonical.getBytes(StandardCharsets.UTF_8)));
                copy=null;root=null;return result;
            }finally{if(copy!=null)copy.recycle();if(root!=null)root.recycle();}
        }finally{
            for(int i=0;all!=null&&i<all.size();i++){List<AccessibilityWindowInfo> rows=all.valueAt(i);if(rows!=null)for(AccessibilityWindowInfo w:rows)if(w!=null)w.recycle();}
        }
    }
    private static Selected initial(HeptaAccessibilityService service,Source source,long deadline)throws Exception{
        long until=Math.min(deadline,SystemClock.elapsedRealtime()+4000),previous=SystemClock.elapsedRealtime();
        while(true){
            source.requireReadActive();long now=SystemClock.elapsedRealtime();need(now>=previous&&now<until,"CONTACTS_AX_INITIAL_WINDOW_DEADLINE");
            try{return selected(service,source,true);}catch(InitialNotReady wait){previous=now;Thread.sleep(Math.min(100,until-now));}
        }
    }
    static ContactsModelReadResult.Snapshot capture(HeptaAccessibilityService service,Source source,boolean initialRead)throws Exception{
        source.requireReadActive();final ContactsModelReadResult.Identity identity=source.identity();
        final long deadline=Math.min(identity.workDeadline,SystemClock.elapsedRealtime()+10000);
        ExplicitReadOnlyObservation.requireIdle(new ExplicitReadOnlyObservation.IdleCarrier(){
            public void requireLive()throws Exception{source.requireReadActive();need(service!=null&&service==HeptaAccessibilityService.connected(),"CONTACTS_AX_SERVICE_CHANGED");}
            public void executeOnMain(Runnable read){service.getMainExecutor().execute(read);}
            public boolean mainThreadIdle(){return service.modelSettingsIdle();}
            public long now(){return SystemClock.elapsedRealtime();}
        },deadline);
        source.requireCurrentInstallations();
        try(Selected before=initialRead?initial(service,source,deadline):selected(service,source,false)){
            long started=SystemClock.elapsedRealtime();need(started<deadline,"CONTACTS_AX_READ_DEADLINE");
            WindowOwnership first=source.window(before.id,before.task,Math.min(deadline,started+4000));
            JSONArray nodes=completeNodes(before.root,before.id,identity.plan.logical.packageName);
            source.requireReadActive();need(source.identity()==identity,"CONTACTS_AX_IDENTITY_REPLACED");
            try(Selected after=selected(service,source,false)){
                need(before.display==after.display&&before.id==after.id&&before.task==after.task&&before.windowSet.equals(after.windowSet),"CONTACTS_AX_WINDOW_SET_CHANGED");
                long now=SystemClock.elapsedRealtime();WindowOwnership last=source.window(after.id,after.task,Math.min(deadline,now+4000));
                source.requireCurrentInstallations();source.requireReadActive();
                long finished=SystemClock.elapsedRealtime();need(finished<deadline,"CONTACTS_AX_READ_DEADLINE");
                return new ContactsModelReadResult.Snapshot(identity,UUID.randomUUID().toString().replace("-",""),first,last,nodes,before.windowSet,started,finished,SystemClock.elapsedRealtime());
            }
        }
    }
}
