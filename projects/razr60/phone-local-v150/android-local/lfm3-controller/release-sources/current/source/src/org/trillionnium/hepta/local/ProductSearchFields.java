package org.trillionnium.hepta.local;

import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Literal fields only. Recognition supplies no permission. Uses General AX
 * toolbar and pinned homepage topology; no Native Frame label is fabricated. */
final class ProductSearchFields {
    static final String PREFIX="com.xiaomi.shop.plugin.homepage:id/";
    final ProductSearchWorkflow.Phase phase;
    final CtripFlightFields.Node open,field,normal;
    final String query,openLabel;
    private final String homeProjection;
    final boolean existingResults;
    private ProductSearchFields(ProductSearchWorkflow.Phase phase,CtripFlightFields.Node open,
            CtripFlightFields.Node field,CtripFlightFields.Node normal,String query){
        this(phase,open,field,normal,query,"","");
    }
    private ProductSearchFields(ProductSearchWorkflow.Phase phase,CtripFlightFields.Node open,
            CtripFlightFields.Node field,CtripFlightFields.Node normal,String query,String openLabel,String projection){
        this(phase,open,field,normal,query,openLabel,projection,false);
    }
    private ProductSearchFields(ProductSearchWorkflow.Phase phase,CtripFlightFields.Node open,
            CtripFlightFields.Node field,CtripFlightFields.Node normal,String query,String openLabel,String projection,boolean existingResults){
        this.phase=phase;this.open=open;this.field=field;this.normal=normal;this.query=query;
        this.openLabel=openLabel;this.homeProjection=projection;this.existingResults=existingResults;
    }

    /** One actually recorded pinned homepage shell. Waiting grants no action,
     * says nothing about pixels/network/resume, and never creates a Back role. */
    static boolean initialHomeContentPending(JSONArray rows,JSONArray windows,int display,int window,int task){
        try{
            need(display>1&&window>=0&&task>0&&rows!=null&&rows.length()==14
                    &&windows!=null&&windows.length()==1,"PENDING_HOME_SCOPE");
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0");
            need(root.parent.isEmpty()&&root.children==13&&root.left==0&&root.top==0
                    &&root.right>0&&root.right<=8192&&root.bottom>0&&root.bottom<=8192,
                    "PENDING_HOME_ROOT");
            String[] classes={"android.widget.FrameLayout","androidx.viewpager.widget.ViewPager",
                    "android.widget.HorizontalScrollView","android.widget.RelativeLayout",
                    "android.widget.TextView","android.view.View","android.widget.TextView","android.view.View",
                    "android.widget.TextView","android.view.View","android.widget.TextView","android.view.View",
                    "android.widget.TextView","android.view.View"};
            String[] resources={"","home_3_vp","sliding_layout","msgLayout","main_view_nav_bar_text","main_bottom_home",
                    "main_view_nav_bar_text","main_bottom_category","main_view_nav_bar_text","main_bottom_discovery",
                    "main_view_nav_bar_text","main_bottom_cart","main_view_nav_bar_text","main_bottom_mine"};
            String[] texts={"","","","","首页","","分类","","服务","","购物车","","我的",""};
            String[] descriptions={"","","","消息","","首页","","分类","","星球","","购物车","","我的"};
            for(int i=0;i<14;i++){
                String path=i==0?"0":"0/"+(i-1);
                CtripFlightFields.Node node=i==2?tree.byPath.get(path):tree.path(path);
                need(node!=null,"PENDING_HOME_LITERAL_PATH");JSONObject raw=raw(rows,node.id);
                boolean click=i==3||i>=5&&i%2==1,selected=i==4||i==5;
                need((i==0?node.parent.isEmpty():root.id.equals(node.parent))&&node.children==(i==0?13:0)
                        &&classes[i].equals(node.clazz)&&(i==0?"":PREFIX+resources[i]).equals(node.resource)
                        &&texts[i].equals(node.text)&&descriptions[i].equals(node.description)
                        &&node.clickable==click&&node.selected==selected&&node.visible==(i!=2)&&node.enabled,
                        "PENDING_HOME_EXACT_ROLE");
                need(raw.getString("hint").isEmpty(),"PENDING_HOME_HINT");
                for(String field:new String[]{"showing_hint_text","editable","password","scrollable","heading",
                        "collection","focused","checkable","checked"})need(!raw.getBoolean(field),"PENDING_HOME_STATE");
                if(i==2)need(node.left==node.right&&node.left>=0&&node.left<=root.right
                        &&node.top>=0&&node.bottom>node.top&&node.bottom<=root.bottom,
                        "PENDING_HOME_HIDDEN_ZERO_WIDTH_LAYOUT");
                else need(i==0||node.within(root),"PENDING_HOME_GEOMETRY");
                if(i==1)need(node.left==0&&node.top==0&&node.right==root.right&&node.bottom==root.bottom,
                        "PENDING_HOME_EMPTY_PAGER");
                Set<Integer> actual=new TreeSet<>();JSONArray actions=raw.getJSONArray("actions");
                for(int a=0;a<actions.length();a++)need(actual.add(actions.getInt(a)),"PENDING_HOME_DUPLICATE_ACTION");
                Set<Integer> expected=new TreeSet<>(Arrays.asList(4,8,64,16908342));
                if(i==1||i==2||click)expected.add(1);
                if(click)expected.add(16);
                if(i>=3)expected.addAll(Arrays.asList(256,512,131072));
                need(actual.equals(expected),"PENDING_HOME_ACTION_SET");
            }
            JSONObject actualWindow=windows.getJSONObject(0);
            need(actualWindow.getInt("display")==display&&actualWindow.getInt("id")==window
                    &&actualWindow.getInt("task")==task&&actualWindow.getInt("type")==1&&actualWindow.getInt("layer")==0
                    &&actualWindow.getBoolean("focused")&&actualWindow.getBoolean("root_refreshed")
                    &&actualWindow.getInt("root_window")==window&&"小米商城".equals(actualWindow.getString("title"))
                    &&ProductSearchWorkflow.PACKAGE.equals(actualWindow.getString("package"))
                    &&("0 0 "+root.right+" "+root.bottom).equals(actualWindow.getString("bounds")),
                    "PENDING_HOME_OWNED_WINDOW");
            actualWindow.getBoolean("active");
            return true;
        }catch(Exception rejected){return false;}
    }

    /** Installation/phase gate for the existing exact empty-home classifier.
     * It only delays the first model observation; it never grants an action. */
    static boolean initialModelHomeContentPending(String pkg,int user,long version,String baseSha,
            int actions,boolean attemptsEmpty,JSONArray rows,JSONArray windows,int display,int window,int task){
        return ProductSearchWorkflow.PACKAGE.equals(pkg)&&user==10&&version==GeneralAppProductResult.VERSION
                &&GeneralAppProductResult.BASE_APK.equals(baseSha)&&actions==0&&attemptsEmpty
                &&initialHomeContentPending(rows,windows,display,window,task);
    }
    static ProductSearchFields inspect(JSONArray rows,int window,boolean displayedSearchCard){
        if(appDataError(rows,window))return new ProductSearchFields(ProductSearchWorkflow.Phase.APP_DATA_ERROR,null,null,null,"");
        GeneralAppProductQuery.Toolbar bar=GeneralAppProductQuery.Toolbar.parse(rows,window);
        if(bar!=null)return new ProductSearchFields(ProductSearchWorkflow.Phase.EDITOR,null,bar.field,bar.normal,bar.field.text);
        if(displayedSearchCard)return new ProductSearchFields(ProductSearchWorkflow.Phase.RESULTS,null,null,null,"");
        ProductSearchFields pending=resultsPending(rows,window);if(pending!=null)return pending;
        try{return home(rows,window);}catch(Exception unknown){
            if(emptySelectedHome(rows,window))
                return new ProductSearchFields(ProductSearchWorkflow.Phase.HOME_PENDING,null,null,null,"");
            return new ProductSearchFields(ProductSearchWorkflow.Phase.UNAVAILABLE,null,null,null,"");
        }
    }
    /** An owned complete application error dialog is a terminal data state.
     * This mapping creates no input role and does not diagnose backend reachability. */
    static boolean appDataError(JSONArray rows,int window){
        try{
            need(rows!=null&&rows.length()==2&&window>=0,"APP_DATA_ERROR_COMPLETE_SIZE");
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0"),message=tree.path("0/0");
            need(root.parent.isEmpty()&&root.children==1&&root.text.isEmpty()
                    &&root.resource.isEmpty()&&"android.widget.FrameLayout".equals(root.clazz)
                    &&message.parent.equals(root.id)&&message.children==0
                    &&"android.widget.TextView".equals(message.clazz)
                    &&"com.xiaomi.shop:id/title".equals(message.resource)
                    &&"数据错误，请检查网络是否正常".equals(message.text)
                    &&root.left>=0&&root.top>=0&&root.right<=8192&&root.bottom<=8192
                    &&message.within(root),"APP_DATA_ERROR_LITERAL_DIALOG");
            for(CtripFlightFields.Node node:new CtripFlightFields.Node[]{root,message}){
                JSONObject value=raw(rows,node.id);
                need(node.usable()&&node.description.isEmpty()&&value.getString("hint").isEmpty(),
                        "APP_DATA_ERROR_VISIBLE_LABEL");
                for(String flag:new String[]{"showing_hint_text","clickable","editable","password","scrollable",
                        "heading","collection","focused","selected","checkable","checked"})
                    need(!value.getBoolean(flag),"APP_DATA_ERROR_NONINTERACTIVE");
                Set<Integer> actual=new TreeSet<>();JSONArray actions=value.getJSONArray("actions");
                for(int i=0;i<actions.length();i++)need(actual.add(actions.getInt(i)),"APP_DATA_ERROR_DUPLICATE_ACTION");
                Set<Integer> expected=new TreeSet<>(Arrays.asList(4,8,64,16908342));
                if(node==message)expected.addAll(Arrays.asList(256,512,131072));
                need(actual.equals(expected),"APP_DATA_ERROR_ACTIONS");
            }
            return true;
        }catch(Exception unsupported){return false;}
    }

    /** The complete observed loading editor is a read-only state. The original
     * accepted query and all live task/window custody are required separately.
     * None of its visible controls becomes an input role through this mapper. */
    static ProductSearchFields resultsPending(JSONArray rows,int window){
        try{
            need(rows!=null&&rows.length()==14&&window>=0,"RESULTS_PENDING_COMPLETE_SIZE");
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            String[] paths={"0","0/0","0/1","0/2","0/3","0/4","0/5",
                    "0/1/0","0/3/0","0/5/0","0/5/1","0/5/2","0/5/1/0","0/5/2/0"};
            String[] classes={"android.widget.FrameLayout","android.widget.ProgressBar",
                    "android.view.ViewGroup","android.widget.EditText","android.view.ViewGroup",
                    "android.view.ViewGroup","android.widget.ScrollView","android.widget.TextView",
                    "android.widget.TextView","android.widget.TextView","android.view.ViewGroup",
                    "android.view.ViewGroup","android.widget.TextView","android.widget.TextView"};
            int[] childCounts={6,0,1,0,1,0,3,0,0,0,1,1,0,0};
            CtripFlightFields.Node root=tree.path("0"),progress=tree.path("0/0"),
                    toggle=tree.path("0/1"),query=tree.path("0/2"),normal=tree.path("0/3"),
                    back=tree.path("0/4"),history=tree.path("0/5");
            need(root.parent.isEmpty()&&root.left==0&&root.top==0&&root.right>0&&root.right<=8192
                    &&root.bottom>0&&root.bottom<=8192&&(long)root.right*root.bottom<=24000000L,
                    "RESULTS_PENDING_ROOT");
            need(ProductRequest.literal(query.text),"RESULTS_PENDING_LITERAL_QUERY");
            for(int i=0;i<paths.length;i++){
                CtripFlightFields.Node node=tree.path(paths[i]);JSONObject raw=raw(rows,node.id);
                boolean click=i==2||i==3||i==4||i==5||i==10||i==11;
                need(classes[i].equals(node.clazz)&&node.children==childCounts[i]&&node.usable()
                        &&node.resource.isEmpty()&&node.description.isEmpty()&&raw.getString("hint").isEmpty()
                        &&node.clickable==click&&node.editable==(i==3),"RESULTS_PENDING_EXACT_ROLE");
                for(String flag:new String[]{"showing_hint_text","password","scrollable","heading","collection",
                        "focused","selected","checkable","checked"})need(!raw.getBoolean(flag),"RESULTS_PENDING_STATE");
                int count=0;for(CtripFlightFields.Node child:tree.nodes)if(node.id.equals(child.parent))count++;
                need(count==node.children,"RESULTS_PENDING_COMPLETE_CHILDREN");
                for(int n=0;n<node.children;n++)need(tree.byPath.containsKey(node.path+"/"+n),"RESULTS_PENDING_CONTIGUOUS_CHILDREN");
                if(i>0){CtripFlightFields.Node parent=tree.byId.get(node.parent);need(node.within(parent),"RESULTS_PENDING_PARENT_BOUNDS");}
                if(i==3)need(node.text.equals(query.text),"RESULTS_PENDING_QUERY_FIELD");
                else if(i==7||i==8)need("搜索".equals(node.text),"RESULTS_PENDING_SEARCH_LABEL");
                else if(i==9)need("搜索历史".equals(node.text),"RESULTS_PENDING_HISTORY_HEADING");
                else if(i==12||i==13)need(ProductRequest.literal(node.text),"RESULTS_PENDING_HISTORY_LITERAL");
                else need(node.text.isEmpty(),"RESULTS_PENDING_UNLABELLED_ROLE");
                Set<Integer> actual=new TreeSet<>();JSONArray actions=raw.getJSONArray("actions");
                for(int a=0;a<actions.length();a++)need(actual.add(actions.getInt(a)),"RESULTS_PENDING_DUPLICATE_ACTION");
                Set<Integer> expected=new TreeSet<>(Arrays.asList(4,8,64,16908342));
                if(click||i==6)expected.add(1);
                if(click)expected.add(16);
                if(i==3){expected.add(32);expected.add(2097152);}
                if(i==3||i==7||i==8||i==9||i==12||i==13)expected.addAll(Arrays.asList(256,512,131072));
                need(actual.equals(expected),"RESULTS_PENDING_ACTION_SET");
            }
            need(toggle.right<normal.left&&toggle.left<=query.left&&normal.right>=query.right
                    &&toggle.top>=query.top&&normal.top>=query.top
                    &&Math.min(toggle.bottom,normal.bottom)>Math.max(toggle.top,normal.top)
                    &&back.right<=query.left&&back.top>=query.top&&back.bottom<=query.bottom
                    &&history.top>Math.max(toggle.bottom,normal.bottom)
                    &&progress.top>Math.max(toggle.bottom,normal.bottom),"RESULTS_PENDING_LAYOUT");
            return new ProductSearchFields(ProductSearchWorkflow.Phase.RESULTS_PENDING,null,null,null,query.text);
        }catch(Exception unsupported){return null;}
    }

    /** Complete observed homepage shell with an empty content pager. Readiness only, never an input role. */
    static boolean emptySelectedHome(JSONArray rows,int window){
        try{
            need(window>=0&&rows!=null&&rows.length()==14,"PENDING_HOME_COMPLETE_SIZE");
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0"),pager=tree.path("0/0"),sliding=tree.byPath.get("0/1"),message=tree.path("0/2");
            need(root.parent.isEmpty()&&root.children==13&&root.resource.isEmpty()&&root.text.isEmpty()&&root.description.isEmpty()
                    &&"android.widget.FrameLayout".equals(root.clazz)&&root.left==0&&root.top==0
                    &&root.right>0&&root.bottom>0&&root.usable()&&!root.clickable,"PENDING_HOME_ROOT");
            for(int i=0;i<13;i++){
                CtripFlightFields.Node child=tree.byPath.get("0/"+i);
                need(child!=null&&child.parent.equals(root.id)&&child.children==0&&child.window==window,"PENDING_HOME_COMPLETE_CHILDREN");
            }
            need((PREFIX+"home_3_vp").equals(pager.resource)&&"androidx.viewpager.widget.ViewPager".equals(pager.clazz)
                    &&pager.usable()&&!pager.clickable&&pager.text.isEmpty()&&pager.description.isEmpty()
                    &&pager.left==root.left&&pager.top==root.top&&pager.right==root.right&&pager.bottom==root.bottom,
                    "PENDING_HOME_EMPTY_PAGER");
            need((PREFIX+"sliding_layout").equals(sliding.resource)&&"android.widget.HorizontalScrollView".equals(sliding.clazz)
                    &&!raw(rows,sliding.id).getBoolean("visible")&&raw(rows,sliding.id).getBoolean("enabled")
                    &&!sliding.clickable&&sliding.text.isEmpty()&&sliding.description.isEmpty()
                    &&sliding.left==sliding.right&&sliding.left>=root.left&&sliding.right<=root.right
                    &&sliding.top>=root.top&&sliding.bottom>=sliding.top&&sliding.bottom<=root.bottom,"PENDING_HOME_HIDDEN_TABS");
            need((PREFIX+"msgLayout").equals(message.resource)&&"android.widget.RelativeLayout".equals(message.clazz)
                    &&message.click()&&message.within(root)&&message.text.isEmpty()&&"消息".equals(message.description),"PENDING_HOME_MESSAGE");
            String[] text={"首页","分类","服务","购物车","我的"};
            String[] description={"首页","分类","星球","购物车","我的"};
            String[] resource={"main_bottom_home","main_bottom_category","main_bottom_discovery","main_bottom_cart","main_bottom_mine"};
            for(int i=0;i<5;i++){
                CtripFlightFields.Node label=tree.path("0/"+(3+2*i)),button=tree.path("0/"+(4+2*i));
                need((PREFIX+"main_view_nav_bar_text").equals(label.resource)&&"android.widget.TextView".equals(label.clazz)
                        &&label.usable()&&!label.clickable&&text[i].equals(label.text)&&label.description.isEmpty()
                        &&label.selected==(i==0)&&(PREFIX+resource[i]).equals(button.resource)
                        &&"android.view.View".equals(button.clazz)&&button.click()&&button.text.isEmpty()
                        &&description[i].equals(button.description)&&button.selected==(i==0)
                        &&label.within(root)&&button.within(root)&&button.top>message.bottom
                        &&label.left>=button.left&&label.top>=button.top&&label.right<=button.right&&label.bottom<=button.bottom,
                        "PENDING_HOME_NAVIGATION");
            }
            for(CtripFlightFields.Node node:tree.nodes){
                JSONObject raw=raw(rows,node.id);
                need(raw.getBoolean("enabled")&&node.window==window&&"".equals(raw.getString("hint")),"PENDING_HOME_CURRENT_NODE");
                for(String key:new String[]{"showing_hint_text","editable","password","scrollable","heading","collection","focused","checkable","checked"})
                    need(!raw.getBoolean(key),"PENDING_HOME_NODE_STATE");
                boolean homeSelected=node.path.equals("0/3")||node.path.equals("0/4");
                need(node.selected==homeSelected,"PENDING_HOME_SELECTED_HOME_ONLY");
                Set<Integer> actual=new TreeSet<>();JSONArray actions=raw.getJSONArray("actions");
                for(int i=0;i<actions.length();i++)need(actual.add(actions.getInt(i)),"PENDING_HOME_DUPLICATE_ACTION");
                Set<Integer> expected=new TreeSet<>(Arrays.asList(4,8,64,16908342));
                if(!node.id.equals(root.id)&&!node.id.equals(pager.id)&&!node.id.equals(sliding.id))
                    expected.addAll(Arrays.asList(256,512,131072));
                if(node.clickable){expected.add(1);expected.add(16);}
                else if(node.id.equals(pager.id)||node.id.equals(sliding.id))expected.add(1);
                need(actual.equals(expected),"PENDING_HOME_ACTIONS");
            }
            return true;
        }catch(Exception rejected){return false;}
    }
    private static ProductSearchFields home(JSONArray rows,int window)throws Exception{
        CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
        CtripFlightFields.Node root=tree.path("0");need(root.parent.isEmpty(),"ROOT");
        for(CtripFlightFields.Node n:tree.nodes){
            int count=0;for(CtripFlightFields.Node c:tree.nodes)if(n.id.equals(c.parent))count++;
            need(count==n.children,"COMPLETE_CHILDREN");
            for(int i=0;i<n.children;i++)need(tree.byPath.containsKey(n.path+"/"+i),"CONTIGUOUS_CHILDREN");
        }
        CtripFlightFields.Node home=null;int selectedHomes=0;
        for(CtripFlightFields.Node n:tree.nodes)if((PREFIX+"main_view_nav_bar_text").equals(n.resource)
                &&"首页".equals(n.text)&&n.selected){home=n;selectedHomes++;}
        need(selectedHomes==1&&home.usable()&&"android.widget.TextView".equals(home.clazz),"SELECTED_HOME");
        CtripFlightFields.Node entry=tree.id(PREFIX+"switcher"),icon=tree.id(PREFIX+"searchIcon"),pager=tree.id(PREFIX+"home_3_vp");
        need("android.widget.ViewSwitcher".equals(entry.clazz)&&"androidx.viewpager.widget.ViewPager".equals(pager.clazz)
                &&"android.widget.ImageView".equals(icon.clazz)&&"搜索".equals(icon.description)&&icon.text.isEmpty()
                &&icon.click()&&entry.click()&&entry.text.isEmpty()&&entry.description.isEmpty()
                &&neutral(entry)&&neutral(icon)&&entry.within(pager)&&icon.within(pager)
                &&entry.parent.equals(icon.parent)&&tree.parentClass(entry).equals(tree.parentClass(icon))
                &&entry.bottom<home.top&&icon.bottom<home.top&&adjacent(entry,icon),"HOME_SEARCH_SHELL");
        if(!entry.parent.equals(pager.id)){
            CtripFlightFields.Node container=tree.id(PREFIX+"searchContainer");
            need("android.widget.RelativeLayout".equals(container.clazz)&&entry.parent.equals(container.id)
                    &&container.within(pager)&&entry.within(container)&&icon.within(container)
                    &&!container.clickable&&container.text.isEmpty()&&container.description.isEmpty()&&neutral(container),"SEARCH_CONTAINER");
        }
        CtripFlightFields.Node hint=tree.path(entry.path+"/0"),term=tree.path(entry.path+"/0/0");int descendants=0;
        for(CtripFlightFields.Node n:tree.nodes)if(n.path.startsWith(entry.path+"/"))descendants++;
        need(descendants==2&&entry.children==1&&hint.children==1&&term.children==0&&icon.children==0
                &&"android.widget.LinearLayout".equals(hint.clazz)&&"android.widget.TextView".equals(term.clazz)
                &&hint.resource.isEmpty()&&"com.xiaomi.shop:id/text".equals(term.resource)
                &&!hint.clickable&&!term.clickable&&neutral(hint)&&neutral(term)
                &&hint.text.isEmpty()&&term.description.isEmpty()&&!term.text.trim().isEmpty()
                &&hint.description.equals("搜索"+term.text)&&hint.within(entry)&&term.within(hint),"ORIGINAL_HINT_FIELDS");
        // The adjacent icon can follow its displayed promotional hotword.
        // Only this complete entry group is an editor-opening candidate.
        // The next live EDITOR frame remains mandatory before any query input.
        for(CtripFlightFields.Node n:Arrays.asList(entry,icon,hint,term)){
            JSONObject raw=raw(rows,n.id);
            need("".equals(raw.getString("hint"))&&!raw.getBoolean("showing_hint_text")
                    &&!raw.getBoolean("heading")&&!raw.getBoolean("collection"),"PLAIN_SEARCH_ENTRY");
        }
        JSONArray projection=new JSONArray();
        projection.put(project(rows,entry)).put(project(rows,hint)).put(project(rows,term)).put(project(rows,icon));
        // Exact surrounding roles, not unrelated recommendations or the owner query.
        projection.put(new JSONArray().put(home.path).put(home.resource).put(home.clazz).put(home.text)
                .put(home.selected).put(home.window).put(box(home)));
        projection.put(new JSONArray().put(pager.path).put(pager.resource).put(pager.clazz).put(pager.window).put(box(pager)));
        projection.put(entry.parent.equals(pager.id)?JSONObject.NULL:project(rows,tree.id(PREFIX+"searchContainer")));
        return new ProductSearchFields(ProductSearchWorkflow.Phase.HOME,entry,null,null,"",
                ObservedTargetLabels.project(hint.description),projection.toString());
    }
    /** Independent existing-results header domain; not a HOME frame.
     * The evidence explicitly names an existing results page, never a homepage
     * or this task's submitted query. Final live graph/target checks are shared. */
    static ProductSearchFields existingResultsEntry(JSONArray rows,int window){
        try{
            Map<String,Object> facts=GeneralAppProductDetail.existingResults(rows,window);
            if(facts==null)return null;
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node entry=tree.path("0/0/0/0/0"),term=tree.path("0/0/0/0/0/0");
            JSONArray projection=new JSONArray();
            for(String path:new TreeSet<String>(tree.byPath.keySet()))projection.put(project(rows,tree.path(path)));
            return new ProductSearchFields(ProductSearchWorkflow.Phase.RESULTS_ENTRY,entry,null,null,"",
                    ObservedTargetLabels.project(term.text),projection.toString(),true);
        }catch(Exception unsupported){return null;}
    }
    /** Data-only exact role; the caller must retain the original live tool grant. */
    boolean homeClick(String nodeId,String action){
        return (phase==ProductSearchWorkflow.Phase.HOME||phase==ProductSearchWorkflow.Phase.RESULTS_ENTRY)&&open!=null&&open.id.equals(nodeId)&&"click".equals(action);
    }
    GeneralAppActionPolicy.Verdict homePolicy(String nodeId,String action,GeneralAppActionPolicy.Verdict ordinary){
        return homeClick(nodeId,action)&&ordinary==GeneralAppActionPolicy.Verdict.CONFIRM
                ?GeneralAppActionPolicy.Verdict.ALLOW:ordinary;
    }
    String requireRoleLabel(ProductSearchWorkflow.Role role,String nodeId,String observed){
        if(role==ProductSearchWorkflow.Role.OPEN_SEARCH){
            need(homeClick(nodeId,"click")&&openLabel.equals(observed),"ORIGINAL_ENTRY_LABEL");
        }else if(role==ProductSearchWorkflow.Role.NORMAL_SEARCH){
            need(normal!=null&&normal.id.equals(nodeId)&&"搜索".equals(observed),"ORDINARY_SEARCH_LABEL_REQUIRED");
        }else need(role==ProductSearchWorkflow.Role.QUERY_FIELD&&field!=null&&field.id.equals(nodeId)&&observed!=null,"QUERY_FIELD_LABEL");
        return observed;
    }
    boolean sameHome(ProductSearchFields other){
        return (phase==ProductSearchWorkflow.Phase.HOME||phase==ProductSearchWorkflow.Phase.RESULTS_ENTRY)&&other!=null&&other.phase==phase
                &&existingResults==other.existingResults&&openLabel.equals(other.openLabel)&&homeProjection.equals(other.homeProjection);
    }

    JSONObject homeEvidence()throws Exception{
        need((phase==ProductSearchWorkflow.Phase.HOME||phase==ProductSearchWorkflow.Phase.RESULTS_ENTRY)&&open!=null,"HOME_EVIDENCE");
        if(existingResults)return new JSONObject().put("schema","hepta.product-existing-results-entry.v1")
                .put("semantic_role","open_search").put("node_id",open.id).put("node_path",open.path)
                .put("original_observed_label",openLabel).put("source","complete_existing_results_search_header")
                .put("projection",new JSONArray(homeProjection)).put("original_live_product_grant_required",true)
                .put("grants_action_authority",false).put("existing_query_is_owner_query",false).put("next_live_editor_required",true);
        return new JSONObject().put("schema","hepta.product-home-entry.v1").put("semantic_role","open_search")
                .put("node_id",open.id).put("node_path",open.path).put("original_observed_label",openLabel)
                .put("source","complete_pinned_home_search_group").put("projection",new JSONArray(homeProjection))
                .put("original_live_product_grant_required",true).put("grants_action_authority",false)
                .put("hotword_is_owner_query",false).put("next_live_editor_required",true);
    }
    private static JSONObject raw(JSONArray rows,String id)throws Exception{
        JSONObject found=null;for(int i=0;i<rows.length();i++){
            JSONObject n=rows.getJSONObject(i);if(id.equals(n.getString("id"))){need(found==null,"DUPLICATE_RAW_ID");found=n;}}
        need(found!=null,"RAW_NODE_REQUIRED");return found;
    }
    private static JSONArray box(CtripFlightFields.Node n){
        return new JSONArray().put(n.left).put(n.top).put(n.right).put(n.bottom);
    }
    private static JSONArray project(JSONArray rows,CtripFlightFields.Node n)throws Exception{
        JSONObject raw=raw(rows,n.id);JSONArray a=new JSONArray();
        // Ordered literal values avoid Android/HOST JSONObject map-order assumptions.
        for(String key:new String[]{"path","resource","class","text","description","hint","showing_hint_text",
                "visible","enabled","clickable","editable","password","scrollable","heading","collection",
                "selected","checkable","checked","children","window","bounds"})a.put(raw.get(key));
        JSONArray actions=new JSONArray();for(Integer id:new TreeSet<Integer>(n.actions))actions.put(id);
        return a.put(actions);
    }
    /** Structural predicate for the one current unlabelled inset window.
     * It supplies no click target, ad/close label, Back permission or authority. */
    static org.json.JSONObject initialBackWindow(JSONArray rows,JSONArray windows,int display,int window,int task,
            int width,int height,int rotation){
        try{
            need(display>1&&window>=0&&task>0&&width>0&&height>0&&width<=8192&&height<=8192
                    &&(long)width*height<=24000000L&&rotation>=0&&rotation<=3,"BACK_DISPLAY_GEOMETRY");
            need(rows!=null&&rows.length()==3&&windows!=null&&windows.length()==1,"BACK_COMPLETE_WINDOW");
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            CtripFlightFields.Node root=tree.path("0"),first=tree.path("0/0"),second=tree.path("0/1");
            need(root.parent.isEmpty()&&root.children==2&&first.parent.equals(root.id)&&second.parent.equals(root.id)
                    &&first.children==0&&second.children==0&&"android.widget.FrameLayout".equals(root.clazz)
                    &&"android.widget.ImageView".equals(first.clazz)&&"android.widget.ImageView".equals(second.clazz)
                    &&!root.clickable&&first.click()&&second.click()&&first.within(root)&&second.within(root),
                    "BACK_COMPLETE_UNLABELLED_TOPOLOGY");
            need(root.left>0&&root.top>0&&root.right<width&&root.bottom<height
                    &&root.right>root.left&&root.bottom>root.top,"BACK_INSET_WINDOW");
            for(int i=0;i<rows.length();i++){
                org.json.JSONObject n=rows.getJSONObject(i);
                for(String k:new String[]{"text","description","hint","resource"})need(n.getString(k).isEmpty(),"BACK_LABELLED_NODE");
                for(String k:new String[]{"showing_hint_text","editable","password","scrollable","heading","collection",
                        "focused","selected","checkable","checked"})need(!n.getBoolean(k),"BACK_INTERACTIVE_NODE_STATE");
                need(n.getBoolean("visible")&&n.getBoolean("enabled")&&n.getInt("window")==window,"BACK_NODE_CURRENT");
                Set<Integer> actual=new TreeSet<>();JSONArray actions=n.getJSONArray("actions");
                for(int j=0;j<actions.length();j++)need(actual.add(actions.getInt(j)),"BACK_DUPLICATE_NODE_ACTION");
                Set<Integer> expected=new TreeSet<>(Arrays.asList(4,8,64,16908342));
                if(!root.id.equals(n.getString("id"))){expected.add(1);expected.add(16);}
                need(actual.equals(expected),"BACK_NODE_ACTIONS_CHANGED");
            }
            org.json.JSONObject w=windows.getJSONObject(0);
            need(w.getInt("id")==window&&w.getInt("display")==display&&w.getInt("task")==task
                    &&w.getInt("type")==1&&w.getInt("layer")==0&&w.getBoolean("focused")
                    &&ProductSearchWorkflow.PACKAGE.equals(w.getString("package"))&&w.getString("title").isEmpty()
                    &&w.getBoolean("root_refreshed")&&w.getInt("root_window")==window
                    &&(root.left+" "+root.top+" "+root.right+" "+root.bottom).equals(w.getString("bounds")),
                    "BACK_OWNED_WINDOW_METADATA");
            w.getBoolean("active");
            return new org.json.JSONObject().put("schema","hepta.product-initial-back-window.v1")
                    .put("display_id",display).put("width",width).put("height",height).put("rotation",rotation)
                    .put("window_id",window).put("task_id_android",task).put("bounds",new JSONArray()
                            .put(root.left).put(root.top).put(root.right).put(root.bottom))
                    .put("complete_unlabelled_inset_window",true).put("semantic_overlay_classification",org.json.JSONObject.NULL)
                    .put("serialized_evidence_grants_authority",false);
        }catch(Exception rejected){return null;}
    }

    private static boolean adjacent(CtripFlightFields.Node a,CtripFlightFields.Node b){
        int gap=a.right<=b.left?b.left-a.right:b.right<=a.left?a.left-b.right:-1;
        return gap>=0&&gap<=Math.max(a.right-a.left,b.right-b.left)
                &&Math.min(a.bottom,b.bottom)>Math.max(a.top,b.top);
    }
    private static boolean neutral(CtripFlightFields.Node n){
        if(n.editable||n.scrollable||n.selected||n.checkable||n.checked)return false;
        for(Integer action:n.actions)if(action==4096||action==8192||action==16908344||action==16908345
                ||action==16908346||action==16908347)return false;
        return true;
    }
    private static void need(boolean yes,String why){if(!yes)throw new IllegalArgumentException("PRODUCT_FIELDS_"+why);}
}
