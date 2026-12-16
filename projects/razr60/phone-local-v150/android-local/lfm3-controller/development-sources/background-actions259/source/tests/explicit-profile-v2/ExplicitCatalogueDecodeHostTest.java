package org.trillionnium.hepta.local;
import org.json.JSONObject;
import org.json.JSONArray;

/** Parser-only HOST vectors. No Context, PM, su or Android IO is executed. */
public final class ExplicitCatalogueDecodeHostTest {
    private static final String REQUEST="12345678-1234-1234-1234-123456789abc";
    private static int cases,assertions;
    private static JSONObject valid()throws Exception{return new JSONObject().put("schema","hepta.explicit-profile-catalogue.v2")
            .put("owner_uid",10481).put("request_id",REQUEST).put("choices",new JSONArray()).put("choice_wire",JSONObject.NULL)
            .put("target_wire",JSONObject.NULL).put("capability","readonly_home.v1").put("grants_action_authority",false).put("error",JSONObject.NULL);}
    private static void rejects(JSONObject value,String suffix)throws Exception{
        cases++;try{ExplicitProfileCatalogueClient.decode(value.toString()+suffix,10481,REQUEST);throw new AssertionError("invalid reply accepted");}
        catch(java.io.IOException expected){assertions++;}
    }
    public static void main(String[] args)throws Exception{
        cases++;if(ExplicitProfileCatalogueClient.decode(valid().toString(),10481,REQUEST).getInt("owner_uid")!=10481)throw new AssertionError();assertions++;
        rejects(valid().put("owner_uid",10481.9),"");
        cases++;try{ExplicitProfileCatalogueClient.decode(valid().toString().replace("\"owner_uid\":10481","\"owner_uid\":10481.0"),10481,REQUEST);throw new AssertionError("floating owner accepted");}
        catch(java.io.IOException expected){assertions++;}
        rejects(valid().put("owner_uid","10481"),"");rejects(valid().put("owner_uid",10482),"");
        rejects(valid().put("schema","hepta.profile-catalogue.v1"),"");rejects(valid().put("schema","hepta.explicit-profile-catalogue.v3"),"");
        rejects(valid().put("request_id","22345678-1234-1234-1234-123456789abc"),"");
        rejects(valid().put("capability","input.v1"),"");rejects(valid().put("grants_action_authority",true),"");
        rejects(valid().put("error","partial"),"");rejects(valid().put("extra",false),"");rejects(valid(),"{}");
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions).put("android_io_executed",false).put("phone_operations",0));
    }
}
