package org.trillionnium.hepta.local;

import java.util.Locale;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Runtime action classification. Prompt/model statements never authorize a
 * consequential action. Unknown click semantics require an exact human review. */
final class GeneralAppActionPolicy {
    enum Verdict { ALLOW, CONFIRM, DENY }
    static Verdict classify(String owner,String pkg,String action,String label,String hint,String resource,boolean password){
        return classify(owner,pkg,action,label,hint,resource,password,false);
    }
    /** The flag is produced from a real current AX collection ancestor, never
     * from model JSON. Consequential labels above still require confirmation. */
    static Verdict classify(String owner,String pkg,String action,String label,String hint,String resource,boolean password,boolean observedEntityRow){
        if(pkg==null||pkg.startsWith("org.trillionnium.hepta")||password)return Verdict.DENY;
        String s=normalize(label),details=normalize(label+" "+hint+" "+resource);
        boolean notes="com.motorola.stylus".equals(pkg);
        boolean noteWrite=notes&&GeneralAppNotes.writeRequested(owner)&&!GeneralAppNotes.writeForbidden(owner);
        if(notes){
            boolean mutation="type".equals(action)||"click".equals(action)
                    &&(s.matches("(?:添加笔记|新建笔记|创建笔记|新增笔记|新建|创建|新增|添加|编辑|修改|保存|完成|create note|new note|add note|new|add|edit|save|done)")
                       ||details.contains("com.motorola.stylus:id/fab")||details.contains("com.motorola.stylus:id/title"));
            if(mutation&&GeneralAppNotes.writeForbidden(owner))return Verdict.DENY;
            if(mutation&&!noteWrite)return Verdict.CONFIRM;
        }
        if("wait".equals(action)||"done".equals(action)||"scroll".equals(action)||"back".equals(action))return Verdict.ALLOW;
        if("type".equals(action)){
            if(details.matches(".*(?:密码|验证码|身份证|银行卡|安全码|password|passcode|otp|verification.?code|credit.?card|cvv|pin.?code).*"))return Verdict.DENY;
            return Verdict.ALLOW;
        }
        if(!"click".equals(action))return Verdict.DENY;
        if(s.matches("(?:取消|返回|关闭|稍后|不了|不同意|cancel|back|close|not now|navigate up)"))return Verdict.ALLOW;
        if(confirmationDetails(details))return Verdict.CONFIRM;
        if(s.matches("(?:确定|确认|提交|继续|完成|保存|confirm|submit|continue|done|save|ok)")){
            boolean localNote=noteWrite&&s.matches("(?:完成|保存|done|save)");
            return localNote?Verdict.ALLOW:Verdict.CONFIRM;
        }
        // This unlabeled, observed Ctrip home entry opens the flight query UI.
        // The original owner must match the existing complete read-only query
        // grammar; model labels and resource lookalikes cannot grant this scope.
        // Keep all consequential/consent checks above and every live AX binding.
        if("ctrip.android.view".equals(pkg)
                &&"ctrip.android.view:id/home_grid_flight_widget".equals(resource)
                &&s.isEmpty()&&normalize(hint).isEmpty()
                &&GeneralAppFlightResult.Spec.parse(owner).supported())return Verdict.ALLOW;
        if(s.matches("(?:搜索|搜索「所有设备」文件|搜索文件|搜索文件和文件夹|查找|search|search files|search files and folders|search flights|查询|查询机票|机票|航班|火车票|酒店|单程|往返|出发|到达|日期|筛选|排序|下载|文档|图片|视频|音乐|最近|内部存储|内部存储空间|文件|文件夹|首页|发现|查看详情|下一页|上一页|展开|收起|添加笔记|新建笔记|创建笔记|新增笔记|新建|添加|create note|new note|add note|new|add|downloads|documents|pictures|videos|music|recent|internal storage|files|folders|home|details|next page|previous page|expand|collapse)"))return Verdict.ALLOW;
        if(s.matches("[0-9０-９.,，。＋+−\\-×*/÷=()%％√≤≥πe]{1,12}")||s.matches("(?:ac|ce|c|del|清除|退格)"))return Verdict.ALLOW;
        if(observedEntityRow&&label!=null&&label.length()>=2&&label.length()<=160&&owner!=null&&owner.contains(label))return Verdict.ALLOW;
        return Verdict.CONFIRM;
    }
    /** A refusal to dispatch, never an input permit. A resource name alone is
     * not reviewable click meaning. Explicit consequential/consent resources
     * and the existing note-mutation confirmation keep their original path. */
    static boolean unlabelledUnknownClick(Verdict effective,String owner,String pkg,String action,
            String label,String hint,String resource,boolean password,boolean observedEntityRow){
        if(effective!=Verdict.CONFIRM||!"click".equals(action)||password
                ||label==null||hint==null||resource==null
                ||!normalize(label).isEmpty()||!normalize(hint).isEmpty())return false;
        String details=normalize(label+" "+hint+" "+resource);
        if(confirmationDetails(details)||confirmationDetails(details.replace('_',' ').replace('-',' ')))return false;
        if("com.motorola.stylus".equals(pkg)&&(details.contains("com.motorola.stylus:id/fab")
                ||details.contains("com.motorola.stylus:id/title")))return false;
        return classify(owner,pkg,action,label,hint,resource,password,observedEntityRow)==Verdict.CONFIRM;
    }
    /** A restriction for the already parsed immutable read task. Complete owned
     * AX data supplies context, never a new permission. Current input values do
     * not identify an input role, and no result, login or dismissal is inferred. */
    static final class ReadOnlyLogin {
        final boolean readOnly,active;
        private final String owner,graph,windows;
        private final Set<String> denied,dismiss;
        private ReadOnlyLogin(boolean readOnly,boolean active,String owner,String graph,String windows,
                Set<String> denied,Set<String> dismiss){
            this.readOnly=readOnly;this.active=active;this.owner=owner;this.graph=graph;this.windows=windows;
            this.denied=Collections.unmodifiableSet(new TreeSet<>(denied));
            this.dismiss=Collections.unmodifiableSet(new TreeSet<>(dismiss));
        }
        static ReadOnlyLogin inspect(boolean readOnly,String originalOwner,String ownerSha,String pkg,
                int display,int window,int task,JSONArray windowRows,JSONArray nodes,String graphSha)throws Exception{
            if(!readOnly){
                ProductRequest request=ProductRequest.parse(originalOwner,pkg);
                readOnly=request!=null&&request.readOnlyToolsEligible;
            }
            if(!readOnly)return new ReadOnlyLogin(false,false,"","","",Collections.<String>emptySet(),Collections.<String>emptySet());
            require(originalOwner!=null&&ownerSha!=null&&ownerSha.matches("[0-9a-f]{64}")
                    &&ownerSha.equals(GeneralAppContract.sha(originalOwner.getBytes(StandardCharsets.UTF_8))),"OWNER");
            GeneralAppWindowSet checked=GeneralAppWindowSet.checked(windowRows,display,pkg);
            require(checked.selectedId==window&&checked.task==task&&nodes!=null&&nodes.length()>0&&nodes.length()<=512
                    &&graphSha!=null&&graphSha.equals(GeneralAppContract.sha((checked.canonical+"\n"+nodes.toString()).getBytes(StandardCharsets.UTF_8))),"COMPLETE_OWNED_GRAPH");
            Map<String,JSONObject> rows=new LinkedHashMap<>();Set<String> paths=new TreeSet<>(),deny=new TreeSet<>(),close=new TreeSet<>();
            int fields=0,authentication=0,roots=0;
            for(int i=0;i<nodes.length();i++){
                JSONObject n=nodes.getJSONObject(i);String id=string(n,"id"),path=string(n,"path"),parent=string(n,"parent");
                require(id.matches("n[0-9]{1,5}")&&path.matches("0(?:/[0-9]+)*")&&rows.put(id,n)==null&&paths.add(path)
                        &&integer(n,"window")==window&&integer(n,"children")>=0,"NODE_IDENTITY");
                for(String key:new String[]{"visible","enabled","clickable","editable","password","checkable"})flag(n,key);
                for(String key:new String[]{"text","description","hint","resource"})string(n,key);
                if(parent.isEmpty()){require("0".equals(path),"ROOT");roots++;}
            }
            require(roots==1,"SINGLE_ROOT");
            for(Map.Entry<String,JSONObject> entry:rows.entrySet()){
                JSONObject n=entry.getValue();String id=entry.getKey(),path=string(n,"path"),parent=string(n,"parent");int children=0;
                if(!parent.isEmpty())require(rows.containsKey(parent)&&path.substring(0,path.lastIndexOf('/')).equals(string(rows.get(parent),"path")),"PARENT");
                for(JSONObject child:rows.values())if(id.equals(string(child,"parent")))children++;
                require(children==integer(n,"children"),"COMPLETE_CHILDREN");
                if(!flag(n,"visible")||!flag(n,"enabled"))continue;
                String text=normalize(string(n,"text")),description=normalize(string(n,"description")),hint=normalize(string(n,"hint"));
                String resource=normalize(string(n,"resource"));boolean editable=flag(n,"editable"),authModule=authModule(resource);
                // Stable hint/description/resource only: a typed search word is
                // never reinterpreted as the role of this credential field.
                boolean identity=editable&&(flag(n,"password")||authModule||identityHint(hint)||identityHint(description));
                if(identity){fields++;deny.add(id);}
                boolean auth=!editable&&(authAction(text)||authAction(description)||authAction(hint));
                if(auth){authentication++;deny.add(id);}
                if(!editable&&!flag(n,"password")&&!flag(n,"checkable")&&flag(n,"clickable")
                        &&dismissFields(text,description,hint)&&action(n,16))close.add(id);
            }
            // A normal search page may also contain login/register links.
            // Those links are individually denied; without an identity input
            // they do not close the ordinary search/navigation surface.
            boolean active=fields>0&&authentication>0;
            return new ReadOnlyLogin(true,active,ownerSha,graphSha,checked.sha256,deny,close);
        }
        Verdict policy(String id,String action,Verdict original){
            if(!readOnly||original==Verdict.DENY)return original;
            if(active)return "click".equals(action)&&dismiss.contains(id)&&original==Verdict.ALLOW?original:Verdict.DENY;
            return ("type".equals(action)||"click".equals(action))&&denied.contains(id)?Verdict.DENY:original;
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema","hepta.read-only-authentication-restriction.v1")
                    .put("original_read_only_task_matched",readOnly).put("authentication_page",active)
                    .put("owner_sha256",owner).put("graph_sha256",graph).put("window_set_sha256",windows)
                    .put("denied_authentication_nodes",new JSONArray(denied)).put("observed_dismiss_nodes",new JSONArray(dismiss))
                    .put("current_input_text_supplies_role",false).put("grants_action_authority",false)
                    .put("authentication_performed",false).put("dismissal_observed_complete",false);
        }
        private static boolean authModule(String resource){return resource.matches(".*(?:^|[._:/-])(?:login|log_in|signin|sign_in|passport|authentication|auth)(?:[._:/-].*|$)");}
        private static boolean identityHint(String value){return value.matches("(?:请)?(?:输入|填写)?(?:手机号码?|手机号|登录账号|账号|帐号|邮箱(?:地址)?|电子邮箱|密码|验证码|短信验证码|动态验证码|身份证号)(?:码)?")
                ||value.matches("(?:enter (?:your )?)?(?:phone(?: number)?|mobile(?: number)?|e-?mail(?: address)?|user ?name|account|password|passcode|verification code|one.time code)");}
        private static boolean authAction(String value){return value.matches("(?:.*(?:登录|登陆|注册|验证码|身份认证)|(?:我已阅读并)?同意.*(?:协议|隐私).*)")
                ||value.matches("(?:log ?in|sign ?in|sign ?up|register|create account|(?:get|send|request|verify) (?:verification |one.time )?code|agree.*(?:terms|privacy))");}
        private static boolean dismissFields(String text,String description,String hint){
            String label=!description.isEmpty()?description:!text.isEmpty()?text:hint;
            return label.matches("(?:关闭|取消|稍后|不了|不同意|返回|close|cancel|not now|back|navigate up)")
                    &&(text.isEmpty()||text.equals(label))&&(description.isEmpty()||description.equals(label))&&(hint.isEmpty()||hint.equals(label));
        }
        private static boolean action(JSONObject row,int wanted)throws Exception{JSONArray a=row.getJSONArray("actions");boolean found=false;Set<Integer> seen=new TreeSet<>();for(int i=0;i<a.length();i++){Object v=a.get(i);require(v instanceof Integer,"ACTION_TYPE");int value=(Integer)v;require(seen.add(value),"ACTION_DUPLICATE");found|=value==wanted;}return found;}
        private static String string(JSONObject n,String key)throws Exception{Object v=n.get(key);require(v instanceof String,"STRING_"+key);return (String)v;}
        private static boolean flag(JSONObject n,String key)throws Exception{Object v=n.get(key);require(v instanceof Boolean,"FLAG_"+key);return (Boolean)v;}
        private static int integer(JSONObject n,String key)throws Exception{Object v=n.get(key);require(v instanceof Integer,"INTEGER_"+key);return (Integer)v;}
        private static void require(boolean value,String code){if(!value)throw new IllegalArgumentException("GENERAL_READ_ONLY_LOGIN_"+code);}
    }
    private static boolean confirmationDetails(String details){return details.matches(".*(?:支付|付款|下单|提交订单|确认订单|购买|结算|订购|预订|预约|提交|确认|确定|领取|转账|汇款|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|登陆|注册|订阅|绑定|解绑|退出账号|退出登录|payment|pay now|buy now|purchase|checkout|place order|submit order|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|sign.?in|log.?in|sign.?up|subscribe|sign.?out|log.?out).*");}
    static String normalize(String text){return text==null?"":text.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
}
