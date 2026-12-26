package org.trillionnium.hepta.local;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Exact navigation roles for observed pinned Ctrip pages. The SMS branch
 * additionally classifies its one title-bar resource after a complete layout
 * match; other controls and DENY remain unchanged. No node, live input permit,
 * native Frame, model response or business result is made. Model selection,
 * original restrictions, full AX continuity and final reads stay mandatory.
 * Account text and input hints never identify or authorize SMS navigation. */
final class GeneralAppCtripQueryNavigation {
    static final String PACKAGE="ctrip.android.view",PREFIX=PACKAGE+":id/";
    static final long VERSION=1779L;
    static final String APK="666ce1e8234682c89247d5109c5cfa36451c6e67238ee38a545c2d84c88360fa";
    private static final String[] TILES={"hotel","flight","train","travel","strategy","apartment","package","bus","tickets","food","hotel_booking","airport_transfer","car","visa","finance"};
    private static final String[] OTHER_FLIGHT={"bt_submit_inquire","tv_depart_city","tv_arrival_city","tv_depart_date","calendar_list","calendar_month_title_left_tv"};
    private static final String[] RESULT_ROLES={"单程列表页","列表页头部重新搜索","单程TripSwitcherCity","单程TripSwitcherDate"};
    private GeneralAppCtripQueryNavigation(){}

    static Match inspect(String owner,String pkg,int user,long version,String apk,JSONArray rows,int window){
        if(!PACKAGE.equals(pkg)||user!=10||version!=VERSION||!APK.equals(apk)||window<0
                ||!GeneralAppFlightResult.Spec.parse(owner).supported())return null;
        try{
            CtripFlightFields.Tree tree=new CtripFlightFields.Tree(rows,window);
            Map<String,JSONObject> raw=new HashMap<>();
            for(int i=0;i<rows.length();i++)raw.put(rows.getJSONObject(i).getString("id"),rows.getJSONObject(i));
            complete(tree);
            for(String name:OTHER_FLIGHT)need(!tree.has(PREFIX+name));
            for(CtripFlightFields.Node node:tree.nodes)
                for(String role:RESULT_ROLES)need(!role.equals(node.resource)&&!role.equals(node.description));
            boolean home=tree.has(PREFIX+"home_grid_flight_widget"),search=tree.has(PREFIX+"search_main_input2"),login=tree.has(PREFIX+"bLoginBtn");
            boolean sms=tree.has(PREFIX+"llLogin")||tree.has(PREFIX+"tvLoginTitle")||tree.has(PREFIX+"tvDoLogin");
            need((home?1:0)+(search?1:0)+(login?1:0)+(sms?1:0)==1);
            return home?home(tree,raw):search?search(tree,raw):sms?sms(tree,raw):login(tree,raw);
        }catch(Exception unrecognized){return null;}
    }

    private static void complete(CtripFlightFields.Tree tree){
        CtripFlightFields.Node root=tree.byPath.get("0");need(root!=null&&root.parent.isEmpty()
                &&root.usable()&&"android.widget.FrameLayout".equals(root.clazz));
        for(CtripFlightFields.Node node:tree.nodes){
            int actual=0;for(CtripFlightFields.Node child:tree.nodes)if(node.id.equals(child.parent))actual++;
            need(node.children==actual&&node.children>=0);
            for(int i=0;i<node.children;i++)need(tree.byPath.containsKey(node.path+"/"+i));
        }
    }

    private static Match home(CtripFlightFields.Tree tree,Map<String,JSONObject> raw)throws Exception{
        CtripFlightFields.Node flight=tree.id(PREFIX+"home_grid_flight_widget"),pager=tree.byId.get(flight.parent);
        need(pager!=null&&pager.usable()&&pager.scrollable&&!pager.clickable&&!pager.editable&&!pager.password
                &&"androidx.viewpager.widget.ViewPager".equals(pager.clazz)&&pager.children==TILES.length
                &&"android.widget.FrameLayout".equals(tree.parentClass(pager)));
        neutral(raw.get(pager.id),false,true,false);
        CtripFlightFields.Node[] tiles=new CtripFlightFields.Node[TILES.length];
        for(int i=0;i<TILES.length;i++){
            CtripFlightFields.Node tile=tree.id(PREFIX+"home_grid_"+TILES[i]+"_widget");tiles[i]=tile;
            need(tile.click()&&tile.children==0&&tile.parent.equals(pager.id)&&tile.path.equals(pager.path+"/"+i)
                    &&"android.view.ViewGroup".equals(tile.clazz)&&tile.within(pager)
                    &&tile.text.isEmpty()&&tile.description.isEmpty()&&raw.get(tile.id).getString("hint").isEmpty());
            neutral(raw.get(tile.id),true,false,false);
            if(i%5>0){CtripFlightFields.Node previous=tiles[i-1];
                need(previous.right<=tile.left&&previous.top==tile.top&&previous.bottom==tile.bottom);}
            if(i>=5){CtripFlightFields.Node above=tiles[i-5];
                need(above.bottom<=tile.top&&above.left==tile.left&&above.right==tile.right);}
        }
        return new Match("flight_home",flight,"机票查询入口",
                "这是携程首页。请选择已提供的机票查询入口进入航班表单；首页通用搜索不能替代指定航班查询。");
    }

    private static Match search(CtripFlightFields.Tree tree,Map<String,JSONObject> raw)throws Exception{
        CtripFlightFields.Node back=tree.id(PREFIX+"search_rec_back_btn"),input=tree.id(PREFIX+"search_main_input2"),submit=tree.id(PREFIX+"search_right_search_btn");
        need(back.click()&&back.children==0&&"android.widget.RelativeLayout".equals(back.clazz)&&back.text.isEmpty()&&"返回".equals(back.description)
                &&input.usable()&&input.children==0&&input.editable&&!input.password&&input.text.isEmpty()&&"android.widget.EditText".equals(input.clazz)
                &&input.actions.contains(2097152)&&submit.click()&&submit.children==0&&"android.widget.TextView".equals(submit.clazz)
                &&"搜索".equals(submit.text)&&submit.description.isEmpty()
                &&back.parent.equals(input.parent)&&back.parent.equals(submit.parent)
                &&"android.widget.FrameLayout".equals(tree.parentClass(back))
                &&back.right<=input.left&&input.right<=submit.left);
        neutral(raw.get(back.id),true,false,false);neutral(raw.get(submit.id),true,false,false);
        need(raw.get(back.id).getString("hint").isEmpty()&&raw.get(submit.id).getString("hint").isEmpty());
        return new Match("global_search_detour",back,"返回",
                "当前是全站搜索，不是航班查询表单。请用现有返回回到首页，再选择机票查询入口；不要提交全站搜索。");
    }

    private static Match login(CtripFlightFields.Tree tree,Map<String,JSONObject> raw)throws Exception{
        CtripFlightFields.Node back=tree.id(PREFIX+"ivTitleBarLeftBtn"),button=tree.id(PREFIX+"bLoginBtn"),subtitle=tree.id(PREFIX+"tvPersonalizedSubtitle");
        CtripFlightFields.Node other=tree.id(PREFIX+"tvLoginMiddle"),agreement=tree.id(PREFIX+"tvServiceProtocolRemark"),container=tree.byId.get(button.parent);
        need(container!=null&&container.usable()&&"android.widget.ScrollView".equals(container.clazz)
                &&(PREFIX+"login_scroll_layout").equals(container.resource)
                &&back.click()&&back.children==0&&"android.widget.ImageView".equals(back.clazz)
                &&back.text.isEmpty()&&"返回".equals(back.description)
                &&button.click()&&button.children==0&&"android.widget.Button".equals(button.clazz)
                &&"本机号码一键登录".equals(button.text)&&button.description.isEmpty()
                &&subtitle.usable()&&!subtitle.clickable&&"android.widget.TextView".equals(subtitle.clazz)
                &&"账号安全，放心登录".equals(subtitle.text)&&subtitle.description.isEmpty()
                &&other.click()&&"其他登录方式".equals(other.text)&&"android.widget.TextView".equals(other.clazz)
                &&agreement.usable()&&!agreement.clickable&&"阅读并同意携程的".equals(agreement.text));
        for(CtripFlightFields.Node node:new CtripFlightFields.Node[]{back,button,subtitle,other,agreement})
            need(node.parent.equals(container.id)&&node.within(container));
        need(back.bottom<subtitle.top&&subtitle.bottom<=button.top&&button.bottom<=other.top&&other.bottom<agreement.top);
        neutral(raw.get(back.id),true,false,false);neutral(raw.get(button.id),true,false,false);
        need(raw.get(back.id).getString("hint").isEmpty());
        return new Match("login_detour",back,"返回",
                "当前是登录页，原任务只查询航班。请用现有返回离开登录；不选择登录、注册或协议。没有可用查询路线时报告partial，不能声称完成。");
    }

    /** Exact structure of the observed SMS page in the pinned installation.
     * The known title-bar resource supplies the navigation role; no unseen
     * arrow, account value or screenshot is inferred. All other controls stay
     * outside the offered menu. Live query custody is checked separately. */
    private static Match sms(CtripFlightFields.Tree tree,Map<String,JSONObject> raw)throws Exception{
        String[][] layout={
            {"0","FrameLayout",""},{"0/0","FrameLayout",""},{"0/0/0","VideoView","vvLoginBG"},
            {"0/0/1","LinearLayout","llLogin"},{"0/0/1/0","ImageView","ivTitleBarLeftBtn"},
            {"0/0/1/1","TextView","tvTitleBarRightBtn"},{"0/0/1/2","TextView","tvLoginTitle"},
            {"0/0/1/3","TextView","tvLoginSubTitle"},{"0/0/1/4","LinearLayout","llCountryCode"},
            {"0/0/1/5","EditText",""},{"0/0/1/6","TextView","tvDoLogin"},
            {"0/0/1/7","TextView","tvLeftBtn"},{"0/0/1/8","TextView","tvRightBtn"},
            {"0/0/1/9","ImageView","ivLoginWechat"},{"0/0/1/10","ImageView","ivLoginQQ"},
            {"0/0/1/11","ImageView","ivLoginMore"},{"0/0/1/12","RelativeLayout","rlSelectIcon"},
            {"0/0/1/13","TextView","tvServiceProtocolRemark"},{"0/0/1/14","TextView","tvServiceProtocol"},
            {"0/0/1/15","TextView",""},{"0/0/1/16","TextView","tvServicePolicy"},
            {"0/0/1/4/0","TextView","tvCountryCode"},{"0/0/1/12/0","ImageView","ivSelectIcon"}};
        need(tree.nodes.size()==layout.length);
        CtripFlightFields.Node root=tree.path("0"),container=tree.id(PREFIX+"llLogin");
        for(String[] role:layout){
            CtripFlightFields.Node n=tree.byPath.get(role[0]);
            need(n!=null&&("android.widget."+role[1]).equals(n.clazz)
                    &&(role[2].isEmpty()?"":PREFIX+role[2]).equals(n.resource)
                    &&n.visible&&!n.password&&!n.scrollable&&!n.checkable&&!n.checked&&!n.selected
                    &&n.left>=root.left&&n.top>=root.top&&n.right<=root.right&&n.bottom<=root.bottom
                    &&n.right>n.left&&n.bottom>n.top
                    &&(n.enabled||"tvDoLogin".equals(role[2]))
                    &&n.editable=="0/0/1/5".equals(n.path));
            JSONObject row=raw.get(n.id);
            for(String key:new String[]{"visible","enabled","clickable","editable","password","scrollable","focused",
                    "selected","checkable","checked","heading","collection","showing_hint_text"})need(row.get(key) instanceof Boolean);
            need(Boolean.FALSE.equals(row.get("heading"))&&Boolean.FALSE.equals(row.get("collection")));
            if(!"0".equals(n.path)){
                CtripFlightFields.Node parent=tree.byId.get(n.parent);
                need(parent!=null&&n.left>=parent.left&&n.top>=parent.top
                        &&n.right<=parent.right&&n.bottom<=parent.bottom);
            }
        }
        need(container.left==root.left&&container.top==root.top&&container.right==root.right&&container.bottom==root.bottom);
        CtripFlightFields.Node back=tree.id(PREFIX+"ivTitleBarLeftBtn"),title=tree.id(PREFIX+"tvLoginTitle");
        CtripFlightFields.Node phone=tree.path("0/0/1/5"),submit=tree.byPath.get("0/0/1/6");
        CtripFlightFields.Node agreement=tree.id(PREFIX+"tvServiceProtocolRemark");
        need(back.click()&&back.children==0&&back.text.isEmpty()&&back.description.isEmpty()
                &&raw.get(back.id).getString("hint").isEmpty()
                &&title.usable()&&!title.clickable&&title.children==0&&"手机验证码登录".equals(title.text)
                &&title.description.isEmpty()&&raw.get(title.id).getString("hint").isEmpty()
                &&phone.children==0
                &&submit.children==0&&submit.clickable&&"获取验证码".equals(submit.text)
                &&agreement.usable()&&!agreement.clickable&&"阅读并同意携程的".equals(agreement.text)
                &&back.bottom<title.top&&title.bottom<=phone.top&&phone.bottom<=submit.top&&submit.bottom<agreement.top);
        neutral(raw.get(back.id),true,false,false);
        return new Match("login_detour",back,"返回",
                "当前是短信登录页；原任务仅查询航班。仅可选择已核对的现有标题栏返回控件一次，不输入账号、不获取验证码、不登录或同意协议。返回不保证出现游客结果；返回表单或再次登录即报告partial，不能重新查询或声称完成。",true);
    }

    private static void neutral(JSONObject raw,boolean click,boolean scroll,boolean edit)throws Exception{
        need(Boolean.TRUE.equals(raw.get("visible"))&&Boolean.TRUE.equals(raw.get("enabled"))
                &&Boolean.valueOf(click).equals(raw.get("clickable"))&&Boolean.valueOf(scroll).equals(raw.get("scrollable"))
                &&Boolean.valueOf(edit).equals(raw.get("editable")));
        for(String field:new String[]{"password","heading","collection","focused","selected","checkable","checked","showing_hint_text"})
            need(Boolean.FALSE.equals(raw.get(field)));
        if(click){boolean offered=false;JSONArray actions=raw.getJSONArray("actions");
            for(int i=0;i<actions.length();i++)if(actions.getInt(i)==16)offered=true;
            need(offered);}
    }

    static final class Match {
        final String phase,nodeId,label,guidance;
        private final boolean smsBack;
        private Match(String phase,CtripFlightFields.Node node,String label,String guidance){
            this(phase,node,label,guidance,false);
        }
        private Match(String phase,CtripFlightFields.Node node,String label,String guidance,boolean smsBack){
            this.phase=phase;nodeId=node.id;this.label=label;this.guidance=guidance;this.smsBack=smsBack;
        }
        boolean loginBack(CtripFlightFields.Node node){
            return "login_detour".equals(phase)&&node!=null&&nodeId.equals(node.id)&&node.click()
                    &&(PREFIX+"ivTitleBarLeftBtn").equals(node.resource)&&"android.widget.ImageView".equals(node.clazz)
                    &&node.text.isEmpty()&&(smsBack?node.description.isEmpty():"返回".equals(node.description));
        }
        GeneralAppActionPolicy.Verdict policy(String id,String action,GeneralAppActionPolicy.Verdict original){
            return smsBack&&nodeId.equals(id)&&"click".equals(action)
                    &&(original==GeneralAppActionPolicy.Verdict.ALLOW||original==GeneralAppActionPolicy.Verdict.CONFIRM)
                    ?GeneralAppActionPolicy.Verdict.ALLOW:original;
        }
        String label(String id,String original){return nodeId.equals(id)?label:original;}
        JSONObject prompt(Set<String> actuallyOffered)throws Exception{
            return new JSONObject().put("page",phase).put("next_requirement",guidance)
                    .put("offered_node_id",actuallyOffered.contains(nodeId)?nodeId:JSONObject.NULL)
                    .put("missing_node_rule","未提供对应控件时不编造节点；可报告partial。查询结果仍须按原城市、完整日期和价格独立核验。");
        }
    }
    private static void need(boolean value){if(!value)throw new IllegalArgumentException("CTRIP_QUERY_NAVIGATION_LAYOUT_NOT_EXACT");}
}
