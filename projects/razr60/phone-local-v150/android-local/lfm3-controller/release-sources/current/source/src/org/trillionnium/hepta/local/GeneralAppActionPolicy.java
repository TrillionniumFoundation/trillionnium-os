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
        return classify(owner,pkg,action,label,hint,resource,password,observedEntityRow,null);
    }
    static Verdict classify(String owner,String pkg,String action,String label,String hint,String resource,boolean password,
            boolean observedEntityRow,GeneralAppJdSearchBarNavigation jdNavigation){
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
        // A complete current JD HOME role may resolve only this unknown navigation.
        // All DENY, consequential CONFIRM and explicit rules above retain precedence.
        if(jdNavigation!=null&&jdNavigation.allows(owner,pkg,action,label,hint,resource,password))return Verdict.ALLOW;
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
    /** A restriction on ordinary model input, independent of task/result grammar.
     * Stable AX roles and a complete same-form authentication context are required.
     * This class grants no manual-login authority and never reads an editor value
     * to decide its role. The separate visible ManualCtripLogin path is unchanged. */
    static final class AuthenticationSurface {
        final boolean active;
        private final String owner,task,generation,authorization,target,pkg,graph,windows;
        private final int user,uid,display,window,androidTask;
        private final Set<String> fields,forms,dismiss;
        private AuthenticationSurface(boolean active,String owner,String task,String generation,String authorization,
                org.trillionnium.hepta.background.ProfileInstallation installation,int display,int window,int androidTask,
                String graph,String windows,Set<String> fields,Set<String> forms,Set<String> dismiss){
            this.active=active;this.owner=owner;this.task=task;this.generation=generation;this.authorization=authorization;
            target=installation.sha256;pkg=installation.packageName;user=installation.profile.userId;uid=installation.fullUid;
            this.display=display;this.window=window;this.androidTask=androidTask;this.graph=graph;this.windows=windows;
            this.fields=Collections.unmodifiableSet(new TreeSet<>(fields));this.forms=Collections.unmodifiableSet(new TreeSet<>(forms));
            this.dismiss=Collections.unmodifiableSet(new TreeSet<>(dismiss));
        }
        static AuthenticationSurface inspect(String originalOwner,String ownerSha,String task,String generation,String authorization,
                org.trillionnium.hepta.background.ProfileInstallation target,int display,int window,int androidTask,
                JSONArray windowRows,JSONArray nodes,String graphSha)throws Exception{
            require(originalOwner!=null&&hash(ownerSha)&&ownerSha.equals(GeneralAppContract.sha(originalOwner.getBytes(StandardCharsets.UTF_8))),"OWNER");
            require(task!=null&&task.matches("[0-9a-f]{32}")&&generation!=null
                    &&generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                    &&hash(authorization)&&target!=null&&target.profile.userId>0&&target.fullUid/100000==target.profile.userId
                    &&hash(target.sha256),"LIVE_DOMAIN");
            GeneralAppWindowSet checked=GeneralAppWindowSet.checked(windowRows,display,target.packageName);
            require(checked.selectedId==window&&checked.task==androidTask&&nodes!=null&&nodes.length()>0&&nodes.length()<=512
                    &&hash(graphSha)&&graphSha.equals(GeneralAppContract.sha((checked.canonical+"\n"+nodes.toString()).getBytes(StandardCharsets.UTF_8))),"COMPLETE_OWNED_GRAPH");
            Map<String,JSONObject> byId=new LinkedHashMap<>(),byPath=new LinkedHashMap<>();
            Set<String> fields=new TreeSet<>(),forms=new TreeSet<>(),close=new TreeSet<>();
            for(int i=0;i<nodes.length();i++){
                JSONObject n=nodes.getJSONObject(i);String id=string(n,"id"),path=string(n,"path");
                require(id.matches("n[0-9]{1,5}")&&path.matches("0(?:/(?:0|[1-9][0-9]{0,5})){0,127}")
                        &&byId.put(id,n)==null&&byPath.put(path,n)==null&&integer(n,"window")==window,"NODE_IDENTITY");
                for(String k:new String[]{"parent","class","text","description","hint","resource"})string(n,k);
                for(String k:new String[]{"visible","enabled","clickable","editable","password","scrollable","selected","checkable","checked"})flag(n,k);
                int children=integer(n,"children");require(children>=0&&children<=512,"CHILD_BOUND");
                JSONArray bounds=n.getJSONArray("bounds");require(bounds.length()==4,"BOUNDS");
                for(int j=0;j<4;j++)require(bounds.get(j) instanceof Integer,"BOUNDS_TYPE");
                action(n,16); // Validate the entire action set, not just the offered subset.
            }
            require(byPath.containsKey("0")&&string(byPath.get("0"),"parent").isEmpty(),"SINGLE_ROOT");
            for(JSONObject n:byId.values()){
                String path=string(n,"path"),id=string(n,"id"),parent=string(n,"parent");
                if(!"0".equals(path)){
                    JSONObject p=byId.get(parent);int slash=path.lastIndexOf('/');
                    require(p!=null&&path.substring(0,slash).equals(string(p,"path"))
                            &&Integer.parseInt(path.substring(slash+1))<integer(p,"children"),"PARENT");
                }
                for(int i=0;i<integer(n,"children");i++){
                    JSONObject c=byPath.get(path+"/"+i);require(c!=null&&id.equals(string(c,"parent")),"COMPLETE_CHILDREN");
                }
            }
            for(JSONObject field:byId.values()){
                if(!usable(field)||!flag(field,"editable")||searchRole(field)||!identityRole(field))continue;
                for(JSONObject control:byId.values()){
                    if(!flag(control,"visible")||flag(control,"editable")||!authControl(control))continue;
                    String form=commonParent(string(field,"path"),string(control,"path"));
                    if(form==null)continue;
                    boolean module=authAncestor(field,form,byId);
                    boolean credential=flag(field,"password")||credentialRole(field);
                    // A phone/address field and an unrelated login link are not
                    // an authentication form. A real auth namespace, code action,
                    // credential role, or same non-root login heading is needed.
                    boolean siblings=parent(string(field,"path")).equals(form)&&parent(string(control,"path")).equals(form);
                    boolean directForm=!"0".equals(form)&&siblings;
                    boolean soleRootCodeForm="0".equals(form)&&siblings&&byId.size()==3
                            &&integer(byPath.get("0"),"children")==2&&codeControl(control);
                    // A flat root with a strong password/OTP field and its
                    // authentication control is still a form. Plain phone plus
                    // an unrelated root login link does not gain this predicate.
                    if(module||credential&&(!"0".equals(form)||siblings)||soleRootCodeForm
                            ||directForm&&(codeControl(control)||loginHeading(form,byId))){
                        fields.add(string(field,"id"));forms.add(form);break;
                    }
                }
            }
            boolean active=!fields.isEmpty();
            if(active){
                for(JSONObject n:byId.values())if(usable(n)&&!flag(n,"editable")&&!flag(n,"password")&&!flag(n,"checkable")
                        &&flag(n,"clickable")&&action(n,16)&&ReadOnlyLogin.dismissFields(normalize(string(n,"text")),
                        normalize(string(n,"description")),normalize(string(n,"hint"))))close.add(string(n,"id"));
                // Re-derive the existing pinned query-return role from this same
                // complete graph and actual installation. Resource/model strings
                // cannot supply this exception. policy() still preserves DENY and
                // CONFIRM; the live one-use query/fresh/final gates stay elsewhere.
                GeneralAppCtripQueryNavigation.Match navigation=GeneralAppCtripQueryNavigation.inspect(originalOwner,target.packageName,
                        target.profile.userId,target.versionCode,target.apkHashes.get("base"),nodes,window);
                if(navigation!=null&&"login_detour".equals(navigation.phase)){
                    CtripFlightFields.Tree tree=new CtripFlightFields.Tree(nodes,window);
                    if(navigation.loginBack(tree.byId.get(navigation.nodeId)))close.add(navigation.nodeId);
                }
            }
            return new AuthenticationSurface(active,ownerSha,task,generation,authorization,target,display,window,androidTask,
                    graphSha,checked.sha256,fields,forms,close);
        }
        Verdict policy(String id,String action,Verdict original){
            if(original==Verdict.DENY||!active)return original;
            return "click".equals(action)&&dismiss.contains(id)&&original==Verdict.ALLOW?original:Verdict.DENY;
        }
        void requireCoordinatesAbsent(){require(!active,"AX_DISMISS_ONLY");}
        void requireTargetContinuity(AuthenticationSurface current){
            require(current!=null&&owner.equals(current.owner)&&task.equals(current.task)&&generation.equals(current.generation)
                    &&authorization.equals(current.authorization)&&target.equals(current.target)&&pkg.equals(current.pkg)
                    &&user==current.user&&uid==current.uid&&display==current.display&&window==current.window&&androidTask==current.androidTask,"CURRENT_DOMAIN");
            require(!active&&!current.active,"TARGET_ONLY_AUTHENTICATION_CHANGED");
        }
        JSONObject evidence()throws Exception{
            return new JSONObject().put("schema","hepta.ordinary-authentication-surface-restriction.v1").put("authentication_page",active)
                    .put("owner_sha256",owner).put("task_id",task).put("generation",generation).put("authorization_sha256",authorization)
                    .put("target_sha256",target).put("package",pkg).put("profile_user_id",user).put("full_uid",uid)
                    .put("display_id",display).put("window_id",window).put("task_id_android",androidTask)
                    .put("graph_sha256",graph).put("window_set_sha256",windows).put("identity_nodes",new JSONArray(fields))
                    .put("authentication_form_paths",new JSONArray(forms)).put("observed_dismiss_nodes",new JSONArray(dismiss))
                    .put("typed_read_only_grammar_required",false).put("current_input_text_supplies_role",false)
                    .put("owner_or_model_supplies_manual_authority",false).put("grants_action_authority",false);
        }
        private static boolean usable(JSONObject n)throws Exception{
            JSONArray b=n.getJSONArray("bounds");return flag(n,"visible")&&flag(n,"enabled")&&b.getInt(2)>b.getInt(0)&&b.getInt(3)>b.getInt(1);
        }
        private static String resourceWords(JSONObject n)throws Exception{
            return normalize(string(n,"resource").replaceAll("([a-z])([A-Z])","$1_$2"));
        }
        private static boolean token(String value,String alternatives){return value.matches(".*(?:^|[._:/-])(?:"+alternatives+")(?:[._:/-].*|$)");}
        private static boolean searchRole(JSONObject n)throws Exception{
            String hint=normalize(string(n,"hint")),description=normalize(string(n,"description"));
            if(flag(n,"password")||credentialRole(n))return false;
            String resource=resourceWords(n);
            if(token(resource,"search|query|filter|lookup"))return true;
            if(ReadOnlyLogin.identityHint(hint)||ReadOnlyLogin.identityHint(description)
                    ||token(resource,"login|log_in|signin|sign_in|passport|authentication|auth"))return false;
            return hint.matches("(?:搜索|查找|查询|search|find|filter|lookup).*")
                    ||description.matches("(?:搜索|查找|查询|search|find|filter|lookup).*");
        }
        private static boolean identityRole(JSONObject n)throws Exception{
            return flag(n,"password")||ReadOnlyLogin.identityHint(normalize(string(n,"hint")))
                    ||ReadOnlyLogin.identityHint(normalize(string(n,"description")))
                    ||token(resourceWords(n),"phone|mobile|email|username|account|password|passcode|otp|captcha|verification_code")
                    ||token(resourceWords(n),"login|log_in|signin|sign_in|passport|authentication|auth");
        }
        private static boolean credentialRole(JSONObject n)throws Exception{
            String stable=normalize(string(n,"hint")+" "+string(n,"description"));
            return stable.matches(".*(?:密码|验证码|password|passcode|verification code|one.time code).*")
                    ||token(resourceWords(n),"password|passcode|otp|captcha|verification_code");
        }
        private static boolean authControl(JSONObject n)throws Exception{
            if(!flag(n,"clickable")&&!action(n,16))return false;
            return authenticationLabel(normalize(string(n,"text")))||authenticationLabel(normalize(string(n,"description")))
                    ||authenticationLabel(normalize(string(n,"hint")));
        }
        private static boolean authenticationLabel(String s){return s.matches("(?:.*(?:登录|登陆|注册)|(?:获取|发送|重发|验证|校验)(?:短信)?验证码(?:.*))")
                ||s.matches("(?:log ?in|sign ?in|sign ?up|register|create account|(?:get|send|request|verify) (?:verification |one.time )?code)(?: button)?");}
        private static boolean codeControl(JSONObject n)throws Exception{
            for(String k:new String[]{"text","description","hint"}){
                String s=normalize(string(n,k));if(s.matches("(?:获取|发送|重发|验证|校验)(?:短信)?验证码(?:.*)")
                        ||s.matches("(?:get|send|request|verify) (?:verification |one.time )?code(?:.*)"))return true;
            }return false;
        }
        private static String parent(String path){int i=path.lastIndexOf('/');return i<0?"":path.substring(0,i);}
        private static String commonParent(String a,String b){
            String p=parent(a);while(!p.isEmpty()){
                if(b.startsWith(p+"/"))return p;int i=p.lastIndexOf('/');if(i<0)break;p=p.substring(0,i);
            }return null;
        }
        private static boolean authAncestor(JSONObject n,String form,Map<String,JSONObject> byId)throws Exception{
            for(JSONObject at=n;at!=null;at=byId.get(string(at,"parent"))){
                if(token(resourceWords(at),"login|log_in|signin|sign_in|passport|authentication|auth"))return true;
                if(form.equals(string(at,"path")))break;
            }return false;
        }
        private static boolean loginHeading(String form,Map<String,JSONObject> rows)throws Exception{
            for(JSONObject n:rows.values())if(flag(n,"visible")&&!flag(n,"editable")&&!flag(n,"clickable")
                    &&parent(string(n,"path")).equals(form)&&(normalize(string(n,"text")).matches("(?:登录|登陆|注册|log ?in|sign ?in|sign ?up|register)")
                    ||normalize(string(n,"description")).matches("(?:登录|登陆|注册|log ?in|sign ?in|sign ?up|register)")))return true;
            return false;
        }
        private static boolean hash(String v){return v!=null&&v.matches("[0-9a-f]{64}");}
        private static String string(JSONObject n,String k)throws Exception{Object v=n.get(k);require(v instanceof String,"STRING_"+k);return (String)v;}
        private static boolean flag(JSONObject n,String k)throws Exception{Object v=n.get(k);require(v instanceof Boolean,"FLAG_"+k);return (Boolean)v;}
        private static int integer(JSONObject n,String k)throws Exception{Object v=n.get(k);require(v instanceof Integer,"INTEGER_"+k);return (Integer)v;}
        private static boolean action(JSONObject n,int wanted)throws Exception{
            JSONArray a=n.getJSONArray("actions");boolean found=false;Set<Integer> seen=new TreeSet<>();
            for(int i=0;i<a.length();i++){Object v=a.get(i);require(v instanceof Integer&&seen.add((Integer)v),"ACTION_SET");found|=(Integer)v==wanted;}return found;
        }
        private static void require(boolean v,String c){if(!v)throw new IllegalArgumentException("GENERAL_AUTHENTICATION_SURFACE_"+c);}
    }
    /** Restriction-only query of the unchanged consequential/consent vocabulary.
     * A caller cannot obtain input authority from this predicate. */
    static boolean confirmationRequiredFields(String label,String hint,String resource){
        return confirmationDetails(normalize(label+" "+hint+" "+resource));
    }
    private static boolean confirmationDetails(String details){return details.matches(".*(?:支付|付款|下单|提交订单|确认订单|购买|结算|订购|预订|预约|提交|确认|确定|领取|转账|汇款|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|登陆|注册|订阅|绑定|解绑|退出账号|退出登录|payment|pay now|buy now|purchase|checkout|place order|submit order|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|sign.?in|log.?in|sign.?up|subscribe|sign.?out|log.?out).*");}
    static String normalize(String text){return text==null?"":text.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
}
