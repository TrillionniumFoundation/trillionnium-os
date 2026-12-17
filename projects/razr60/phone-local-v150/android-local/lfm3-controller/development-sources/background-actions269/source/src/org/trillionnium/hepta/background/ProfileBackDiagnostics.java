package org.trillionnium.hepta.background;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Parsing-only diagnostics for the App-owned merged broker output.
 * Original raw bytes and original terminal predicates remain authoritative.
 * The ledger contains request hashes and identity, never tokens or request bodies. */
public final class ProfileBackDiagnostics {
    public static final String FIELD="profile_back_request_bindings";
    private static final String LEDGER="hepta.profile-back-request-bindings.v1";
    private static final String DIAGNOSTIC="hepta.profile-back-injection-diagnostic.v1";
    private static final int MAX_REQUESTS=512,MAX_RAW=65536;
    private ProfileBackDiagnostics(){}

    public static JSONObject requestBindings(String generation,Collection<JSONObject> requests,boolean complete)throws Exception{
        if(requests.size()>MAX_REQUESTS)throw new IOException("PROFILE_BACK_DIAGNOSTIC_LEDGER_LIMIT");
        JSONArray rows=new JSONArray();
        for(JSONObject row:requests)rows.put(new JSONObject(row.toString()));
        return new JSONObject().put("schema",LEDGER).put("generation",generation)
                .put("complete",complete).put("requests",rows)
                .put("model_input",false).put("action_authority",false);
    }

    /** Legacy output bypasses the diagnostic ledger completely.
     * A recognized prefix must be complete and exactly bound; nothing else is skipped. */
    public static byte[] terminalSuffix(byte[] raw,JSONObject receipt,String generation,int id,int uid){
        if(raw==null)return null;
        if(!startsDiagnostic(raw))return raw;
        if(raw.length>MAX_RAW)return null;
        try{return boundSuffix(raw,receipt,generation,id,uid);}
        catch(Exception refused){return null;}
    }

    private static boolean startsDiagnostic(byte[] raw){
        int end=0;while(end<raw.length&&raw[end]!='\n')end++;
        try{
            String line=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw,0,end)).toString();
            return DIAGNOSTIC.equals(new JSONObject(line).opt("schema"));
        }catch(Exception notDiagnostic){return false;}
    }

    private static Map<String,JSONObject> bindings(JSONObject receipt,String generation,int id,int uid)throws Exception{
        if(receipt==null||id<=1||uid<10000||!uuid(generation))throw new IOException("PROFILE_BACK_DIAGNOSTIC_IDENTITY");
        JSONObject ledger=receipt.getJSONObject(FIELD);
        if(!keys(ledger,"schema","generation","complete","requests","model_input","action_authority")
                ||!LEDGER.equals(ledger.opt("schema"))||!generation.equals(ledger.opt("generation"))
                ||!Boolean.TRUE.equals(ledger.opt("complete"))||!Boolean.FALSE.equals(ledger.opt("model_input"))
                ||!Boolean.FALSE.equals(ledger.opt("action_authority")))throw new IOException("PROFILE_BACK_DIAGNOSTIC_LEDGER");
        JSONArray rows=ledger.getJSONArray("requests");
        if(rows.length()<1||rows.length()>MAX_REQUESTS)throw new IOException("PROFILE_BACK_DIAGNOSTIC_LEDGER_LIMIT");
        Map<String,JSONObject> issued=new LinkedHashMap<String,JSONObject>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);
            Object request=row.opt("request_id"),hash=row.opt("request_sha256");
            if(!keys(row,"generation","request_id","request_sha256","display_id","target_uid")
                    ||!generation.equals(row.opt("generation"))||!(request instanceof String)||!uuid((String)request)
                    ||!(hash instanceof String)||!((String)hash).matches("[0-9a-f]{64}")
                    ||strictInt(row,"display_id")!=id||strictInt(row,"target_uid")!=uid
                    ||issued.put((String)request,row)!=null)throw new IOException("PROFILE_BACK_DIAGNOSTIC_REQUEST");
        }
        return issued;
    }
    private static boolean uuid(String value){return value!=null&&value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    private static boolean keys(JSONObject value,String... expected){
        Set<String> actual=new TreeSet<String>();java.util.Iterator<String> names=value.keys();
        while(names.hasNext())actual.add(names.next());
        return actual.equals(new TreeSet<String>(Arrays.asList(expected)));
    }
        private static byte[] boundSuffix(byte[] raw,JSONObject receipt,String generation,int id,int uid)throws Exception{
            Map<String,JSONObject> profileBackRequests=bindings(receipt,generation,id,uid);
            int offset=0,lastRequest=-1;
            List<String> issued=new ArrayList<String>(profileBackRequests.keySet());
            while(offset<raw.length){
                int end=offset;while(end<raw.length&&raw[end]!='\n')end++;
                if(end==raw.length)return null;
                String line=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw,offset,end-offset)).toString();
                JSONObject value;
                try{value=new JSONObject(line);}catch(Exception invalid){return null;}
                if(!"hepta.profile-back-injection-diagnostic.v1".equals(value.opt("schema")))
                    return java.util.Arrays.copyOfRange(raw,offset,raw.length);
                if(end-offset>4096||!profileBackDiagnosticLexical(line))return null;
                Set<String> keys=new TreeSet<String>();java.util.Iterator<String> names=value.keys();while(names.hasNext())keys.add(names.next());
                Set<String> expected=new TreeSet<String>(java.util.Arrays.asList("schema","generation","request_id","request_sha256",
                        "display_id","target_uid","inject_mode","down_time_uptime_ms","down_event_uptime_ms","up_event_uptime_ms",
                        "down_attempted","down_returned","down_boolean","down_return_class","up_attempted","up_returned","up_boolean",
                        "up_return_class","phase","exception_class","exception_cause_class","model_input","action_authority"));
                if(!keys.equals(expected)||!generation.equals(value.opt("generation"))
                        ||!Boolean.FALSE.equals(value.opt("model_input"))||!Boolean.FALSE.equals(value.opt("action_authority")))return null;
                Object request=value.opt("request_id");if(!(request instanceof String))return null;
                int index=issued.indexOf((String)request);if(index<=lastRequest)return null;
                JSONObject binding=profileBackRequests.get((String)request);if(binding==null)return null;
                for(String key:new String[]{"generation","request_id","request_sha256","display_id","target_uid"})
                    if(!binding.get(key).equals(value.get(key)))return null;
                if(strictInt(value,"display_id")!=id||id<=1||strictInt(value,"target_uid")!=uid||uid<10000||strictInt(value,"inject_mode")!=1)return null;
                long when=strictLong(value,"down_time_uptime_ms");
                if(when<0||when==Long.MAX_VALUE||strictLong(value,"down_event_uptime_ms")!=when
                        ||strictLong(value,"up_event_uptime_ms")!=when+1)return null;
                if(!profileBackSide(value,"down")||!profileBackSide(value,"up"))return null;
                boolean da=value.getBoolean("down_attempted"),dr=value.getBoolean("down_returned"),
                        ua=value.getBoolean("up_attempted"),ur=value.getBoolean("up_returned");
                String phase=value.getString("phase");Object failure=value.get("exception_class"),cause=value.get("exception_cause_class");
                if(!profileBackClass(failure)||!profileBackClass(cause))return null;
                if("returned".equals(phase)){if(!da||!dr||!ua||!ur||failure!=JSONObject.NULL||cause!=JSONObject.NULL)return null;}
                else if("down".equals(phase)){if(!da||dr||ua||ur||failure==JSONObject.NULL)return null;}
                else if("up".equals(phase)){if(!da||!dr||!ua||ur||failure==JSONObject.NULL)return null;}
                else if("before_down".equals(phase)){if(da||dr||ua||ur||failure==JSONObject.NULL)return null;}
                else return null;
                if(cause!=JSONObject.NULL&&!"java.lang.reflect.InvocationTargetException".equals(failure))return null;
                lastRequest=index;offset=end+1;
            }
            return null;
        }
        private static boolean profileBackDiagnosticLexical(String line){
            // Emitted fields contain only these ASCII string values and flat JSON scalars.
            // This rejects duplicate keys, escaping tricks, nesting, floats and trailing data.
            if(line.length()<2||line.charAt(0)!='{'||line.charAt(line.length()-1)!='}')return false;
            java.util.regex.Pattern field=java.util.regex.Pattern.compile("\\\"([a-z][a-z0-9_]*)\\\":(\\\"[A-Za-z0-9_.$-]+\\\"|true|false|null|0|[1-9][0-9]*)");
            Set<String> keys=new TreeSet<String>();int at=1;
            while(at<line.length()-1){
                java.util.regex.Matcher match=field.matcher(line);match.region(at,line.length()-1);
                if(!match.lookingAt()||!keys.add(match.group(1))||keys.size()>23)return false;
                at=match.end();if(at==line.length()-1)return keys.size()==23;
                if(line.charAt(at++)!=',')return false;
            }
            return false;
        }
        private static boolean profileBackClass(Object value){return value==JSONObject.NULL
                ||value instanceof String&&((String)value).matches("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)+");}
        private static boolean profileBackSide(JSONObject value,String side)throws Exception{
            Object attempted=value.get(side+"_attempted"),returned=value.get(side+"_returned"),
                    result=value.get(side+"_boolean"),type=value.get(side+"_return_class");
            if(!(attempted instanceof Boolean)||!(returned instanceof Boolean))return false;
            if(Boolean.TRUE.equals(returned)&&!Boolean.TRUE.equals(attempted))return false;
            if(Boolean.FALSE.equals(returned))return result==JSONObject.NULL&&type==JSONObject.NULL;
            if("java.lang.Boolean".equals(type))return result instanceof Boolean;
            return result==JSONObject.NULL&&("null".equals(type)||type instanceof String&&profileBackClass(type));
        }
    private static long strictLong(JSONObject value,String key)throws Exception{
        Object number=value.get(key);
        if(!(number instanceof Integer)&&!(number instanceof Long))throw new IOException("后台策略数值类型错误："+key);
        return ((Number)number).longValue();
    }
    private static int strictInt(JSONObject value,String key)throws Exception{
        long number=strictLong(value,key);if(number<0||number>Integer.MAX_VALUE)throw new IOException("后台策略数值越界："+key);
        return (int)number;
    }
}
