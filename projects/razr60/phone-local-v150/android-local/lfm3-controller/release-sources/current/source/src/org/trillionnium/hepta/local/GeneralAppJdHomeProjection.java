package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.ProfileInstallation;

/** Presentation of two observed HOME roles, never an editor mapper or input permit.
 * Only relabels already offered clicks; raw AX, policy and dispatch stay unchanged. */
final class GeneralAppJdHomeProjection {
 static final String SCHEMA="hepta.jd-home-observed-roles.v1";
 static final String PACKAGE="com.jingdong.app.mall",BAR=PACKAGE+":id/bwe";
 static final long VERSION=103168L;
 static final String APK="1fbdbbe1de6201856913ed40eacaa032075638a0a52f7f9d586cba23b41a8a6d";
 static final String SIGNER="a5fdbfa8a769a9f2041c7f6706a52b8d981c0f12a6f10e989a9f583a43ed217d";
 static final String DIAGNOSTIC_OWNER="在京东打开首页的搜索输入框：点击搜索栏中显示推荐词的文字区域，不要点击右侧“搜索”按钮。进入输入框后停止，不输入内容，不下单或付款。";
 static final String DISMISS_DIAGNOSTIC_OWNER="在京东关闭登录提示，点击搜索栏中显示推荐词的文字区域，不要点击右侧‘搜索’按钮。进入下一页面后停止，不输入内容，不下单或付款。";
 final String ownerSha256,targetSha256,textId,buttonId,textPath,buttonPath,shownText;
 final int window;final GeneralAppJdReadOnlyRequest request;final GeneralAppJdReadOnlyRequest.Search search;final boolean diagnostic;
 private GeneralAppJdHomeProjection(String owner,ProfileInstallation target,int window,GeneralAppJdReadOnlyRequest request,
                                    GeneralAppJdReadOnlyRequest.Search search,boolean diagnostic,JSONObject text,JSONObject button,String shown)throws Exception{
  ownerSha256=GeneralAppContract.sha(owner.getBytes(StandardCharsets.UTF_8));targetSha256=target.sha256;this.window=window;
  this.request=request;this.search=search;this.diagnostic=diagnostic;textId=text.getString("id");buttonId=button.getString("id");
  textPath=text.getString("path");buttonPath=button.getString("path");shownText=shown;
 }
 static GeneralAppJdHomeProjection inspect(String owner,ProfileInstallation target,JSONArray rows,int window,
                                           Set<String> offeredClicks){
  try{
   if(target==null||!PACKAGE.equals(target.packageName)||target.versionCode!=VERSION
      ||target.profile.userId!=10||target.profile.serial!=10L||target.fullUid!=1010487
      ||!target.component.equals(PACKAGE+"/"+PACKAGE+".MainFrameActivity")
      ||target.apkHashes.size()!=1||!APK.equals(target.apkHashes.get("base"))
      ||!target.signerSha256.equals(Collections.singleton(SIGNER))||rows==null||rows.length()==0||rows.length()>512
      ||window<0||offeredClicks==null)return null;
   GeneralAppJdReadOnlyRequest request=GeneralAppJdReadOnlyRequest.parse(owner,PACKAGE);
   GeneralAppJdReadOnlyRequest.Search searchRequest=request==null?GeneralAppJdReadOnlyRequest.parseSearch(owner,PACKAGE):null;
   boolean diagnostic=DIAGNOSTIC_OWNER.equals(owner)||DISMISS_DIAGNOSTIC_OWNER.equals(owner);
   if(request==null&&searchRequest==null&&!diagnostic)return null;
   Map<String,JSONObject> all=new LinkedHashMap<>();Set<String> paths=new HashSet<>();JSONObject bar=null,home=null;
   for(int j=0;j<rows.length();j++){
    JSONObject n=rows.getJSONObject(j);String id=n.getString("id"),path=n.getString("path");
    if(!id.matches("n[0-9]{1,5}")||all.put(id,n)!=null||!paths.add(path))return null;
    if(n.getInt("window")!=window||n.getBoolean("editable")||n.getBoolean("password"))return null;
    if(BAR.equals(n.getString("resource"))){if(bar!=null)return null;bar=n;}
    if("android.view.View".equals(n.getString("class"))&&"首页".equals(n.getString("description"))&&n.getBoolean("selected")){
     if(home!=null||!plain(n,window)||!n.getBoolean("clickable")||!action(n,16))return null;home=n;
    }
   }
   if(bar==null||home==null||!plain(bar,window)||bar.getBoolean("clickable")
      ||!"android.widget.RelativeLayout".equals(bar.getString("class"))||!"搜索栏".equals(bar.getString("description"))
      ||!bar.getString("text").isEmpty()||!bar.getString("hint").isEmpty()||bar.getInt("children")!=1)return null;
   JSONObject outer=all.get(bar.getString("parent"));
   if(outer==null||!plain(outer,window)||!"android.widget.FrameLayout".equals(outer.getString("class"))
      ||!home.getString("parent").equals(outer.getString("id"))||!inside(outer,bar)||!inside(outer,home))return null;
   JSONObject group=child(all,bar,0);
   if(group==null||!plain(group,window)||!"android.view.ViewGroup".equals(group.getString("class"))
      ||!group.getBoolean("clickable")||!action(group,16)||!emptyText(group)||group.getInt("children")!=4)return null;
   JSONObject scan=child(all,group,0),text=child(all,group,1),camera=child(all,group,2),button=child(all,group,3);
   if(!button(scan,window,"扫啊扫",0)||!button(camera,window,"拍照购",0)||!button(button,window,"搜索",1)
      ||text==null||!plain(text,window)||!"android.view.ViewGroup".equals(text.getString("class"))
      ||!text.getBoolean("clickable")||!action(text,16)||!emptyText(text)||text.getInt("children")!=1)return null;
   JSONObject shown=child(all,text,0),search=child(all,button,0);
   if(!leafText(shown,window)||!leafText(search,window)||!"搜索".equals(search.getString("text"))
      ||!search.getString("description").isEmpty()||!search.getString("hint").isEmpty())return null;
   String literal=shown.getString("text");
   if(literal.isEmpty()||literal.length()>128||!literal.equals(shown.getString("description"))||!shown.getString("hint").isEmpty()
      ||!validText(literal)||!leftOf(text,button)||!offeredClicks.contains(text.getString("id"))
      ||!offeredClicks.contains(button.getString("id")))return null;
   return new GeneralAppJdHomeProjection(owner,target,window,request,searchRequest,diagnostic,text,button,literal);
  }catch(RuntimeException invalid){return null;}catch(Exception invalid){return null;}
 }
 private static boolean plain(JSONObject n,int window)throws Exception{
  if(n==null||n.getInt("window")!=window||!n.getBoolean("visible")||!n.getBoolean("enabled")||n.getBoolean("password")
     ||n.getBoolean("editable")||n.getBoolean("scrollable")||n.getBoolean("checkable")||n.getBoolean("checked")
     ||n.getBoolean("showing_hint_text"))return false;
  JSONArray b=n.getJSONArray("bounds");return b.length()==4&&b.getInt(0)>=0&&b.getInt(1)>=0&&b.getInt(2)>b.getInt(0)&&b.getInt(3)>b.getInt(1);
 }
 private static boolean emptyText(JSONObject n)throws Exception{
  return n.getString("text").isEmpty()&&n.getString("description").isEmpty()&&n.getString("hint").isEmpty()&&n.getString("resource").isEmpty();
 }
 private static boolean action(JSONObject n,int value)throws Exception{
  JSONArray actions=n.getJSONArray("actions");for(int j=0;j<actions.length();j++)if(actions.getInt(j)==value)return true;return false;
 }
 private static JSONObject child(Map<String,JSONObject> all,JSONObject parent,int index)throws Exception{
  if(parent==null)return null;String p=parent.getString("path")+"/"+index,id=parent.getString("id");JSONObject found=null;int count=0;
  for(JSONObject n:all.values())if(id.equals(n.getString("parent"))){
   count++;if(p.equals(n.getString("path"))){if(found!=null)return null;found=n;}
  }
  return count==parent.getInt("children")&&found!=null&&inside(parent,found)?found:null;
 }
 private static boolean inside(JSONObject outer,JSONObject inner)throws Exception{
  JSONArray a=outer.getJSONArray("bounds"),b=inner.getJSONArray("bounds");
  return a.length()==4&&b.length()==4&&a.getInt(0)<=b.getInt(0)&&a.getInt(1)<=b.getInt(1)&&a.getInt(2)>=b.getInt(2)&&a.getInt(3)>=b.getInt(3);
 }
 private static boolean leftOf(JSONObject a,JSONObject b)throws Exception{
  return a.getJSONArray("bounds").getInt(2)<=b.getJSONArray("bounds").getInt(0);
 }
 private static boolean button(JSONObject n,int window,String description,int children)throws Exception{
  return n!=null&&plain(n,window)&&n.getBoolean("clickable")&&action(n,16)&&"android.widget.Button".equals(n.getString("class"))
    &&description.equals(n.getString("description"))&&n.getString("text").isEmpty()&&n.getString("hint").isEmpty()
    &&n.getString("resource").isEmpty()&&n.getInt("children")==children;
 }
 private static boolean leafText(JSONObject n,int window)throws Exception{
  return n!=null&&plain(n,window)&&!n.getBoolean("clickable")&&n.getInt("children")==0
    &&"android.widget.TextView".equals(n.getString("class"))&&n.getString("resource").isEmpty();
 }
 private static boolean validText(String value){
  for(int j=0;j<value.length();){int cp=value.codePointAt(j);j+=Character.charCount(cp);
   if(Character.isISOControl(cp)||Character.getType(cp)==Character.FORMAT)return false;
  }return true;
 }
 void project(Map<String,String> labels){
  if(!labels.containsKey(textId)||!labels.containsKey(buttonId))throw new IllegalArgumentException("JD roles must already be offered");
  labels.put(textId,ObservedTargetLabels.project("搜索栏文字区域：当前显示"+shownText));
  labels.put(buttonId,ObservedTargetLabels.project("搜索栏右侧“搜索”按钮；不是编辑框"));
 }
 JSONObject evidence()throws Exception{
  return new JSONObject().put("schema",SCHEMA).put("owner_sha256",ownerSha256).put("target_sha256",targetSha256).put("window_id",window)
   .put("search_bar_resource",BAR).put("text_region_node",textId).put("text_region_path",textPath)
   .put("right_button_node",buttonId).put("right_button_path",buttonPath).put("displayed_search_bar_text",shownText)
   .put("complete_read_only_product_owner",request!=null).put("explicit_read_only_search_owner",search!=null)
   .put("read_only_search_request",search==null?JSONObject.NULL:new JSONObject(search.evidence())).put("explicit_diagnostic_owner",diagnostic)
   .put("editable_query_node_observed",false).put("editor_destination_verified",false)
   .put("query_input_or_submission_proved",false).put("business_verified",false).put("grants_action_authority",false);
 }
 JSONObject prompt(Map<String,String> risks)throws Exception{
  if(!risks.containsKey(textId)||!risks.containsKey(buttonId))throw new IllegalArgumentException("JD original policies missing");
  JSONObject out=new JSONObject().put("schema",SCHEMA).put("source","complete_current_pinned_JD_HOME_AX")
   .put("text_region_node",textId).put("text_region_policy",risks.get(textId))
   .put("right_search_button_node",buttonId).put("right_button_policy",risks.get(buttonId))
   .put("displayed_search_bar_text",shownText).put("editable_query_node_observed",false)
   .put("editor_destination_verified",false).put("query_input_or_submission_proved",false)
   .put("diagnostic_only",diagnostic).put("grants_action_authority",false)
   .put("next_requirement","本页只见搜索栏文字区域和独立右侧搜索按钮，未见可编辑查询框。文字区域点击后的页面类型尚未核验；若选择该现有候选，遵守click_policy并在下一观察核对页面。当前显示文字不是本任务已输入或提交原查询的证明。不得凭按钮名称、点击或模型描述报告商品核验成功。");
  if(request!=null)out.put("original_query_literal",request.query).put("query_sha256",request.querySha256)
   .put("required_readback","真实商品名称、页面显示价格及可见标签规格");
  if(search!=null)out.put("original_query_literal",search.query).put("query_sha256",search.querySha256)
   .put("required_readback","本任务原查询文字与当前页面的实际搜索结果；不声称商品详情或规格核验");
  return out;
 }
}
