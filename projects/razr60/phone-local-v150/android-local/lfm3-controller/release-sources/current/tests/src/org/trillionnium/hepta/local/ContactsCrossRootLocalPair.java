package org.trillionnium.hepta.local;
import org.json.*;import java.util.*;
import org.trillionnium.hepta.background.*;
/** Authored AX/selection carrier; actual Snapshot validates and serializes it. */
public final class ContactsCrossRootLocalPair {
 public static final String OWNER="在通讯录里读取当前页面一段已经显示的文字。";
 public static final String CHOICE="authored-selection-wire";
 static String rep(char c,int n){char[] a=new char[n];Arrays.fill(a,c);return new String(a);}
 static String sha(String v)throws Exception{byte[] d=java.security.MessageDigest.getInstance("SHA-256").digest(v.getBytes(java.nio.charset.StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte x:d)b.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return b.toString();}
 public static String ownerSha()throws Exception{return TaskAuthorization.parseForGeneralApp(OWNER).instructionSha256;}
 static JSONObject node(int id,String path,String text,int children)throws Exception{
  return new JSONObject().put("id","n"+id).put("path",path).put("window",7)
   .put("package",ContactsReadOnlyComponent.PACKAGE).put("class","android.widget.TextView")
   .put("text",text).put("description","").put("visible",true).put("password",false).put("child_count",children);
 }
 public static JSONObject produce(ContactsReadOnlyPlan p,PublicOwnGroupPolicy.Scope s,
   WindowOwnership before,WindowOwnership after)throws Exception{
  TaskAuthorization auth=TaskAuthorization.parseForGeneralApp(OWNER);
  ContactsModelReadResult.Identity id=new ContactsModelReadResult.Identity(p,s,OWNER,"通讯录",auth,
   sha(CHOICE+"\n"+p.selected.wire()),
   rep('2',32),rep('a',64),"qwen3.5-4b-q4_0",53000);
  JSONArray nodes=new JSONArray().put(node(0,"0","",2)).put(node(1,"0/0","通讯录",0)).put(node(2,"0/1","测试联系人甲",0));
  ContactsModelReadResult.Snapshot snap=new ContactsModelReadResult.Snapshot(id,rep('3',32),before,after,nodes,rep('a',64),2000,2004,2004);
  return new JSONObject().put("owner",OWNER).put("choice_wire",CHOICE).put("identity",id.evidence())
   .put("snapshot_raw",snap.evidence().toString()).put("authorization_sha256",auth.sha256);
 }
}