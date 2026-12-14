package org.trillionnium.hepta.background;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Lossless wire transport only. Process/EOF/deadline checks precede decoding;
 * the original request/sample validator follows it. A complete bounded proof
 * may use its exact JSON bytes when the optional 64KiB compression envelope
 * cannot represent it. The table budget is enforced on both representations.
 * The table is local to this message; it cannot supply a current scope.
 *
 * Large rich proofs contain already-deflated raw dumps. Compressing those
 * base64 strings again loses cross-sample repetition. Only the fields named
 * raw_deflate_base64 are replaced with typed references to their exact decoded
 * UTF-8. Original level-9 encoded strings and the whole original JSON are
 * reconstructed and hashed before the existing object/validate path receives
 * them. No raw field is omitted, retimestamped or semantically normalized. */
public final class PublicProfileRecoveryTransport {
    private static final String SCHEMA="hepta.public-profile-recovery-wire.zlib.v1";
    private static final String TABLE_SCHEMA="hepta.public-profile-recovery-wire.raw-table.v2";
    private static final String PACK_SCHEMA="hepta.public-profile-recovery.raw-table.v1";
    private static final String REF_SCHEMA="hepta.public-profile-recovery.raw-ref.v1";
    private static final String CODEC="zlib-deflate-base64.v1";
    private static final int LEGACY_OUTPUT_BOUND=65536;
    private static final int PACK_BOUND=2*1024*1024, TABLE_BOUND=32, REFERENCE_BOUND=64;
    private static final int CHUNK_BOUND=8192, CHUNK_BYTES=16384, PIECE_BOUND=32768;
    private PublicProfileRecoveryTransport(){}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
    private static String text(byte[] bytes)throws Exception{
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
    }
    private static byte[] utf8(String value)throws Exception{
        ByteBuffer buffer=StandardCharsets.UTF_8.newEncoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).encode(java.nio.CharBuffer.wrap(value));
        byte[] out=new byte[buffer.remaining()];buffer.get(out);return out;
    }
    private static long number(JSONObject value,String key)throws Exception{
        Object raw=value.get(key);need(raw instanceof Integer||raw instanceof Long,"PUBLIC_RECOVERY_WIRE_INTEGER");
        return ((Number)raw).longValue();
    }
    private static String string(JSONObject value,String key)throws Exception{
        Object raw=value.get(key);need(raw instanceof String,"PUBLIC_RECOVERY_WIRE_STRING");return (String)raw;
    }
    private static void rich(JSONObject value)throws Exception{
        need(value.has("before")&&value.has("after")
                &&value.getJSONObject("before").getJSONObject("recents").has("foreign_retained_read")
                &&value.getJSONObject("after").getJSONObject("recents").has("foreign_retained_read"),
                "PUBLIC_RECOVERY_WIRE_SCOPE");
    }
    private static boolean envelope(JSONObject value){
        return SCHEMA.equals(value.optString("schema"))||TABLE_SCHEMA.equals(value.optString("schema"));
    }
    private static byte[] compressed(byte[] raw)throws Exception{
        Deflater worker=new Deflater(9);
        try{
            worker.setInput(raw);worker.finish();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[4096];
            while(!worker.finished()){
                int count=worker.deflate(block);need(count>0||worker.finished(),"PUBLIC_RECOVERY_WIRE_ENCODER");
                // Compression is optional, never permission to omit proof bytes.
                if(out.size()+count>49152)return null;
                out.write(block,0,count);
            }
            need(worker.getTotalIn()==raw.length,"PUBLIC_RECOVERY_WIRE_ENCODER");return out.toByteArray();
        }finally{worker.end();}
    }
    private static byte[] compressedInput(JSONObject value)throws Exception{
        String encoded=string(value,"payload");byte[] bytes=Base64.getDecoder().decode(encoded);
        need(bytes.length>0&&bytes.length<=49152&&Base64.getEncoder().encodeToString(bytes).equals(encoded),
                "PUBLIC_RECOVERY_WIRE_BASE64");return bytes;
    }
    private static byte[] inflated(byte[] bytes,long expected,int maximum)throws Exception{
        need(expected>0&&expected<=maximum,"PUBLIC_RECOVERY_WIRE_RAW_BOUND");
        Inflater worker=new Inflater();
        try{
            worker.setInput(bytes);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[4096];
            while(!worker.finished()){
                int count=worker.inflate(block);
                need(out.size()+count<=expected&&out.size()+count<=maximum,"PUBLIC_RECOVERY_WIRE_DECODE_BOUND");
                if(count>0)out.write(block,0,count);
                else need(worker.finished()&&!worker.needsDictionary(),"PUBLIC_RECOVERY_WIRE_TRUNCATED_OR_DICTIONARY");
            }
            need(!worker.needsDictionary()&&worker.getRemaining()==0&&worker.getBytesRead()==bytes.length
                    &&out.size()==expected,"PUBLIC_RECOVERY_WIRE_TRAILING_OR_LENGTH");
            return out.toByteArray();
        }finally{worker.end();}
    }
    private static void hash(JSONObject value,String key,byte[] bytes)throws Exception{
        String expected=string(value,key);need(ProfileIdentity.hash(expected)&&ProfileIdentity.sha(bytes).equals(expected),
                "PUBLIC_RECOVERY_WIRE_RAW_HASH");
    }
    private static final class Entry {
        final String raw,encoded,digest,encodedDigest;final int bytes,encodedBytes;
        private Entry(String raw,String encoded)throws Exception{
            byte[] value=utf8(raw);this.raw=raw;this.encoded=encoded;bytes=value.length;
            digest=ProfileIdentity.sha(value);byte[] code=utf8(encoded);encodedBytes=code.length;
            encodedDigest=ProfileIdentity.sha(code);
        }
        static Entry fromEncoded(String encoded)throws Exception{
            String raw=ProfileTaskFragments.decode(encoded),rebuilt=ProfileTaskFragments.encode(raw);
            need(rebuilt.equals(encoded),"PUBLIC_RECOVERY_TABLE_NONCANONICAL_ENCODING");
            return new Entry(raw,encoded);
        }
        static Entry recorded(JSONObject value,Chunks chunks)throws Exception{
            need(value.length()==5,"PUBLIC_RECOVERY_TABLE_FIELDS");
            long expected=number(value,"raw_utf8_bytes");
            need(expected>0&&expected<=PACK_BOUND,"PUBLIC_RECOVERY_TABLE_RAW_LENGTH");
            String raw=chunks.join(value.getJSONArray("chunks"),expected);byte[] bytes=utf8(raw);
            need(bytes.length>0&&bytes.length==expected,
                    "PUBLIC_RECOVERY_TABLE_RAW_LENGTH");
            hash(value,"raw_sha256",bytes);
            String encoded=ProfileTaskFragments.encode(raw);Entry out=new Entry(raw,encoded);
            need(number(value,"encoded_utf8_bytes")==out.encodedBytes
                    &&out.encodedDigest.equals(string(value,"encoded_sha256")),
                    "PUBLIC_RECOVERY_TABLE_ORIGINAL_ENCODING");
            return out;
        }
        JSONObject data(Chunks chunks)throws Exception{
            return new JSONObject().put("raw_sha256",digest).put("raw_utf8_bytes",bytes)
                    .put("encoded_utf8_bytes",encodedBytes).put("encoded_sha256",encodedDigest).put("chunks",chunks.split(raw));
        }
    }
    /** Only literal UTF-8 string pieces. No substitutions, paths, code or
     * transforms are executed by a piece reference. Sorting groups common
     * prefixes for zlib while each complete raw retains its original SHA. */
    private static final class Chunks {
        final List<String> values=new ArrayList<String>();
        final List<Integer> sizes=new ArrayList<Integer>();
        final Map<String,Integer> index=new TreeMap<String,Integer>();
        final Set<Integer> used=new HashSet<Integer>();
        long uniqueBytes;int references;
        int add(String value)throws Exception{
            Integer old=index.get(value);if(old!=null)return old;
            byte[] raw=utf8(value);need(raw.length>0&&raw.length<=CHUNK_BYTES,"PUBLIC_RECOVERY_TABLE_CHUNK_BYTES");
            need(values.size()<CHUNK_BOUND,"PUBLIC_RECOVERY_TABLE_CHUNK_COUNT");
            uniqueBytes+=raw.length;need(uniqueBytes<=PACK_BOUND,"PUBLIC_RECOVERY_TABLE_CHUNK_TOTAL");
            int at=values.size();values.add(value);sizes.add(raw.length);index.put(value,at);return at;
        }
        void reference(){need(++references<=PIECE_BOUND,"PUBLIC_RECOVERY_TABLE_PIECE_COUNT");}
        JSONArray split(String raw)throws Exception{
            JSONArray out=new JSONArray();int begin=0;
            for(int i=0;i<raw.length();i++){
                char c=raw.charAt(i);boolean escaped=c=='\\'&&i+1<raw.length()&&raw.charAt(i+1)=='n';
                if(escaped)i++;
                if(c=='\n'||escaped||i-begin+1>=2048){
                    int end=i+1;
                    if(end<raw.length()&&Character.isHighSurrogate(raw.charAt(end-1))
                            &&Character.isLowSurrogate(raw.charAt(end))){end++;i++;}
                    reference();out.put(add(raw.substring(begin,end)));begin=end;
                }
            }
            if(begin<raw.length()){reference();out.put(add(raw.substring(begin)));}
            need(out.length()>0,"PUBLIC_RECOVERY_TABLE_EMPTY_RAW");return out;
        }
        JSONArray sorted(JSONArray entries)throws Exception{
            Map<String,Integer> sorted=new TreeMap<String,Integer>();JSONArray out=new JSONArray();
            for(String value:index.keySet()){sorted.put(value,out.length());out.put(value);}
            for(int i=0;i<entries.length();i++){
                JSONArray pieces=entries.getJSONObject(i).getJSONArray("chunks");
                for(int k=0;k<pieces.length();k++)pieces.put(k,sorted.get(values.get(pieces.getInt(k))));
            }
            return out;
        }
        static Chunks recorded(JSONArray values)throws Exception{
            need(values.length()>0&&values.length()<=CHUNK_BOUND,"PUBLIC_RECOVERY_TABLE_CHUNK_COUNT");
            Chunks out=new Chunks();String previous=null;
            for(int i=0;i<values.length();i++){
                Object item=values.get(i);need(item instanceof String,"PUBLIC_RECOVERY_TABLE_CHUNK_TYPE");String value=(String)item;
                need(previous==null||previous.compareTo(value)<0,"PUBLIC_RECOVERY_TABLE_CHUNK_DUPLICATE_OR_ORDER");
                need(out.add(value)==i,"PUBLIC_RECOVERY_TABLE_CHUNK_DUPLICATE_OR_ORDER");previous=value;
            }
            return out;
        }
        String join(JSONArray pieces,long expected)throws Exception{
            need(pieces.length()>0&&pieces.length()<=PIECE_BOUND,"PUBLIC_RECOVERY_TABLE_PIECE_COUNT");
            StringBuilder out=new StringBuilder();long bytes=0;
            for(int i=0;i<pieces.length();i++){
                Object value=pieces.get(i);need(value instanceof Integer||value instanceof Long,"PUBLIC_RECOVERY_TABLE_PIECE_TYPE");
                long raw=((Number)value).longValue();need(raw>=0&&raw<values.size(),"PUBLIC_RECOVERY_TABLE_UNKNOWN_CHUNK");
                int at=(int)raw;reference();bytes+=sizes.get(at);
                need(bytes<=expected&&bytes<=PACK_BOUND,"PUBLIC_RECOVERY_TABLE_PIECE_EXPANSION");
                used.add(at);out.append(values.get(at));
            }
            need(bytes==expected,"PUBLIC_RECOVERY_TABLE_RAW_LENGTH");return out.toString();
        }
    }
    private static final class Budget {
        int references;long decodedBytes,encodedBytes;
        void add(Entry entry){
            need(++references<=REFERENCE_BOUND,"PUBLIC_RECOVERY_TABLE_REFERENCE_BOUND");
            decodedBytes+=entry.bytes;encodedBytes+=entry.encodedBytes;
            need(decodedBytes<=PACK_BOUND&&encodedBytes<=PublicProfileAbsenceRecovery.MAX_BUNDLE,
                    "PUBLIC_RECOVERY_TABLE_EXPANDED_BOUND");
        }
        void complete(int packed,int reconstructed){
            // Count each reference, including a reused table item. The packed
            // bytes, all decoded references and final JSON share one 2MiB cap.
            need(references>0&&packed>0&&packed<=PACK_BOUND&&reconstructed>0
                    &&reconstructed<=PublicProfileAbsenceRecovery.MAX_BUNDLE
                    &&(long)packed+decodedBytes+reconstructed<=PACK_BOUND,
                    "PUBLIC_RECOVERY_TABLE_TOTAL_BOUND");
        }
    }
    private static void pack(Object value,Map<String,Entry> table,Budget budget,int depth)throws Exception{
        need(depth<=128,"PUBLIC_RECOVERY_TABLE_DEPTH");
        if(value instanceof JSONObject){
            JSONObject object=(JSONObject)value;need(!REF_SCHEMA.equals(object.optString("schema")),
                    "PUBLIC_RECOVERY_TABLE_REFERENCE_POSITION");
            Iterator<String> keys=object.keys();
            while(keys.hasNext()){
                String key=keys.next();Object child=object.get(key);
                if("raw_deflate_base64".equals(key)){
                    need(child instanceof String,"PUBLIC_RECOVERY_TABLE_ENCODED_FIELD_TYPE");
                    Entry entry=Entry.fromEncoded((String)child),previous=table.get(entry.digest);
                    if(previous==null){need(table.size()<TABLE_BOUND,"PUBLIC_RECOVERY_TABLE_ENTRY_BOUND");table.put(entry.digest,entry);}
                    else need(previous.raw.equals(entry.raw)&&previous.encoded.equals(entry.encoded),"PUBLIC_RECOVERY_TABLE_COLLISION");
                    budget.add(entry);object.put(key,new JSONObject().put("schema",REF_SCHEMA).put("raw_sha256",entry.digest));
                }else pack(child,table,budget,depth+1);
            }
        }else if(value instanceof JSONArray){
            JSONArray array=(JSONArray)value;for(int i=0;i<array.length();i++)pack(array.get(i),table,budget,depth+1);
        }
    }
    private static void expand(Object value,Map<String,Entry> table,Set<String> used,Budget budget,int depth)throws Exception{
        need(depth<=128,"PUBLIC_RECOVERY_TABLE_DEPTH");
        if(value instanceof JSONObject){
            JSONObject object=(JSONObject)value;need(!REF_SCHEMA.equals(object.optString("schema")),
                    "PUBLIC_RECOVERY_TABLE_REFERENCE_POSITION");
            Iterator<String> keys=object.keys();
            while(keys.hasNext()){
                String key=keys.next();Object child=object.get(key);
                if("raw_deflate_base64".equals(key)){
                    need(child instanceof JSONObject,"PUBLIC_RECOVERY_TABLE_REFERENCE_TYPE");JSONObject ref=(JSONObject)child;
                    need(ref.length()==2&&REF_SCHEMA.equals(ref.opt("schema")),"PUBLIC_RECOVERY_TABLE_REFERENCE_SHAPE");
                    String digest=string(ref,"raw_sha256");need(ProfileIdentity.hash(digest),"PUBLIC_RECOVERY_TABLE_REFERENCE_HASH");
                    Entry entry=table.get(digest);need(entry!=null,"PUBLIC_RECOVERY_TABLE_UNKNOWN_REFERENCE");
                    budget.add(entry);used.add(digest);object.put(key,entry.encoded);
                }else expand(child,table,used,budget,depth+1);
            }
        }else if(value instanceof JSONArray){
            JSONArray array=(JSONArray)value;for(int i=0;i<array.length();i++)expand(array.get(i),table,used,budget,depth+1);
        }
    }
    private static byte[] unpack(byte[] packed)throws Exception{
        need(packed.length>0&&packed.length<=PACK_BOUND,"PUBLIC_RECOVERY_TABLE_PACKED_BOUND");
        JSONObject value=strict(text(packed));
        need(value.length()==4&&PACK_SCHEMA.equals(value.opt("schema")),"PUBLIC_RECOVERY_TABLE_PACKED_FIELDS");
        Chunks chunks=Chunks.recorded(value.getJSONArray("utf8_chunks"));
        JSONArray entries=value.getJSONArray("raw_table");need(entries.length()>0&&entries.length()<=TABLE_BOUND,
                "PUBLIC_RECOVERY_TABLE_ENTRY_BOUND");
        Map<String,Entry> table=new TreeMap<String,Entry>();String previous="";long uniqueBytes=0;
        for(int i=0;i<entries.length();i++){
            Entry entry=Entry.recorded(entries.getJSONObject(i),chunks);
            need(previous.compareTo(entry.digest)<0&&table.put(entry.digest,entry)==null,"PUBLIC_RECOVERY_TABLE_DUPLICATE_OR_ORDER");
            uniqueBytes+=entry.bytes;need(uniqueBytes<=PACK_BOUND,"PUBLIC_RECOVERY_TABLE_RAW_TOTAL");previous=entry.digest;
        }
        need(chunks.used.size()==chunks.values.size(),"PUBLIC_RECOVERY_TABLE_UNUSED_CHUNK");
        JSONObject proof=value.getJSONObject("proof");need(!envelope(proof),"PUBLIC_RECOVERY_WIRE_NESTED_ENVELOPE");
        Set<String> used=new HashSet<String>();Budget budget=new Budget();expand(proof,table,used,budget,0);
        need(used.equals(table.keySet()),"PUBLIC_RECOVERY_TABLE_UNUSED_ENTRY");rich(proof);
        byte[] raw=utf8(proof.toString());budget.complete(packed.length,raw.length);strict(text(raw));return raw;
    }
    /** Validate the unchanged raw-table bounds even when the wire uses plain
     * JSON. This prevents the larger framing bound from skipping raw expansion,
     * canonical inner encodings or exact reconstruction checks. */
    private static byte[] checkedPacked(byte[] raw)throws Exception{
        need(raw.length>0&&raw.length<=PublicProfileAbsenceRecovery.MAX_BUNDLE,"PUBLIC_RECOVERY_WIRE_RAW_BOUND");
        JSONObject proof=strict(text(raw));rich(proof);
        need(!envelope(proof),"PUBLIC_RECOVERY_WIRE_NESTED_ENVELOPE");
        Map<String,Entry> table=new TreeMap<String,Entry>();Budget budget=new Budget();pack(proof,table,budget,0);
        need(!table.isEmpty(),"PUBLIC_RECOVERY_TABLE_MISSING_RAW");JSONArray entries=new JSONArray();
        Chunks chunks=new Chunks();for(Entry entry:table.values())entries.put(entry.data(chunks));
        JSONObject body=new JSONObject().put("schema",PACK_SCHEMA).put("proof",proof).put("raw_table",entries)
                .put("utf8_chunks",chunks.sorted(entries));
        byte[] packed=utf8(body.toString());budget.complete(packed.length,raw.length);
        need(Arrays.equals(unpack(packed),raw),"PUBLIC_RECOVERY_TABLE_JSON_NOT_BYTE_IDENTICAL");
        return packed;
    }
    public static byte[] encode(JSONObject value)throws Exception{
        byte[] raw=utf8(value.toString());
        need(raw.length>0&&raw.length<=PublicProfileAbsenceRecovery.MAX_BUNDLE,"PUBLIC_RECOVERY_WIRE_RAW_BOUND");
        if(raw.length+1<=LEGACY_OUTPUT_BOUND)return raw;
        byte[] packed=checkedPacked(raw),zipped=compressed(packed);
        // The logical proof limit already admits these exact bytes. A poor
        // compression ratio must not turn an otherwise complete proof into a
        // false cleanup result or a truncated record. Main adds one LF only.
        if(zipped==null)return raw;
        JSONObject result=new JSONObject().put("schema",TABLE_SCHEMA).put("codec",CODEC)
                .put("raw_utf8_bytes",raw.length).put("raw_sha256",ProfileIdentity.sha(raw))
                .put("packed_utf8_bytes",packed.length).put("packed_sha256",ProfileIdentity.sha(packed))
                .put("payload",Base64.getEncoder().encodeToString(zipped));
        byte[] wire=utf8(result.toString());
        return wire.length+1<=LEGACY_OUTPUT_BOUND?wire:raw;
    }
    public static JSONObject decode(byte[] wire)throws Exception{
        need(wire!=null&&wire.length>0&&wire.length<=PublicProfileAbsenceRecovery.MAX_OUTPUT,"PUBLIC_RECOVERY_WIRE_OUTPUT_BOUND");
        JSONObject value=strict(text(wire));String schema=value.optString("schema");
        if(!SCHEMA.equals(schema)&&!TABLE_SCHEMA.equals(schema)){
            if(wire.length>LEGACY_OUTPUT_BOUND){
                byte[] raw=wire[wire.length-1]=='\n'?Arrays.copyOf(wire,wire.length-1):wire;
                checkedPacked(raw);
                return PublicProfileAbsenceRecovery.object(raw);
            }
            return PublicProfileAbsenceRecovery.object(wire);
        }
        // The existing envelope remains exactly bounded and backward readable.
        need(wire.length<=LEGACY_OUTPUT_BOUND,"PUBLIC_RECOVERY_WIRE_OUTPUT_BOUND");
        need(CODEC.equals(value.get("codec")),"PUBLIC_RECOVERY_WIRE_FIELDS");
        long expected=number(value,"raw_utf8_bytes");
        need(expected>0&&expected<=PublicProfileAbsenceRecovery.MAX_BUNDLE,"PUBLIC_RECOVERY_WIRE_RAW_BOUND");
        byte[] raw;
        if(SCHEMA.equals(schema)){
            need(value.length()==5,"PUBLIC_RECOVERY_WIRE_FIELDS");
            raw=inflated(compressedInput(value),expected,PublicProfileAbsenceRecovery.MAX_BUNDLE);
        }else{
            need(value.length()==7,"PUBLIC_RECOVERY_WIRE_FIELDS");
            byte[] packed=inflated(compressedInput(value),number(value,"packed_utf8_bytes"),PACK_BOUND);
            hash(value,"packed_sha256",packed);raw=unpack(packed);
            need(raw.length==expected,"PUBLIC_RECOVERY_TABLE_RECONSTRUCTED_LENGTH");
        }
        hash(value,"raw_sha256",raw);JSONObject proof=strict(text(raw));
        need(!envelope(proof),"PUBLIC_RECOVERY_WIRE_NESTED_ENVELOPE");return PublicProfileAbsenceRecovery.object(raw);
    }
    private static JSONObject strict(String text)throws Exception{
        Grammar grammar=new Grammar(text);grammar.space();need(grammar.at<text.length()&&text.charAt(grammar.at)=='{',"PUBLIC_RECOVERY_WIRE_JSON_OBJECT");
        grammar.value(0);grammar.space();need(grammar.at==text.length(),"PUBLIC_RECOVERY_WIRE_JSON_TRAILING");
        return new JSONObject(text);
    }
    /** Validate strict JSON structure before Android's permissive JSONTokener;
     * decoded duplicate keys (including escaped spellings) are rejected. */
    private static final class Grammar {
        final String text;int at,nodes;
        Grammar(String text){this.text=text;}
        void space(){while(at<text.length()&&" \t\r\n".indexOf(text.charAt(at))>=0)at++;}
        void value(int depth)throws Exception{
            need(depth<=128&&++nodes<=65536,"PUBLIC_RECOVERY_WIRE_JSON_BOUND");space();need(at<text.length(),"PUBLIC_RECOVERY_WIRE_JSON_TRUNCATED");char c=text.charAt(at);
            if(c=='{'){
                at++;space();Set<String> keys=new HashSet<String>();if(take('}'))return;
                while(true){space();String key=string();need(keys.add(key),"PUBLIC_RECOVERY_WIRE_JSON_DUPLICATE_KEY");space();need(take(':'),"PUBLIC_RECOVERY_WIRE_JSON_COLON");
                    value(depth+1);space();if(take('}'))return;need(take(','),"PUBLIC_RECOVERY_WIRE_JSON_OBJECT_SEPARATOR");}
            }
            if(c=='['){at++;space();if(take(']'))return;while(true){value(depth+1);space();if(take(']'))return;need(take(','),"PUBLIC_RECOVERY_WIRE_JSON_ARRAY_SEPARATOR");}}
            if(c=='"'){string();return;}
            for(String literal:new String[]{"true","false","null"})if(text.startsWith(literal,at)){at+=literal.length();return;}
            int begin=at;if(take('-'))need(at<text.length(),"PUBLIC_RECOVERY_WIRE_JSON_NUMBER");
            if(take('0')){}else{need(at<text.length()&&text.charAt(at)>='1'&&text.charAt(at)<='9',"PUBLIC_RECOVERY_WIRE_JSON_NUMBER");while(digit())at++;}
            if(take('.')){need(digit(),"PUBLIC_RECOVERY_WIRE_JSON_NUMBER");while(digit())at++;}
            if(at<text.length()&&(text.charAt(at)=='e'||text.charAt(at)=='E')){at++;if(!take('+'))take('-');need(digit(),"PUBLIC_RECOVERY_WIRE_JSON_NUMBER");while(digit())at++;}
            need(at>begin,"PUBLIC_RECOVERY_WIRE_JSON_NUMBER");
        }
        boolean digit(){return at<text.length()&&text.charAt(at)>='0'&&text.charAt(at)<='9';}
        boolean take(char c){if(at<text.length()&&text.charAt(at)==c){at++;return true;}return false;}
        String string()throws Exception{
            int begin=at;need(take('"'),"PUBLIC_RECOVERY_WIRE_JSON_STRING");boolean ended=false;
            while(at<text.length()){
                char c=text.charAt(at++);if(c=='"'){ended=true;break;}need(c>=32,"PUBLIC_RECOVERY_WIRE_JSON_CONTROL");
                if(c=='\\'){
                    need(at<text.length(),"PUBLIC_RECOVERY_WIRE_JSON_ESCAPE");char e=text.charAt(at++);
                    if(e=='u'){need(at+4<=text.length(),"PUBLIC_RECOVERY_WIRE_JSON_UNICODE");for(int i=0;i<4;i++)need(Character.digit(text.charAt(at++),16)>=0,"PUBLIC_RECOVERY_WIRE_JSON_UNICODE");}
                    else need("\"\\/bfnrt".indexOf(e)>=0,"PUBLIC_RECOVERY_WIRE_JSON_ESCAPE");
                }
            }
            need(ended,"PUBLIC_RECOVERY_WIRE_JSON_TRUNCATED_STRING");Object decoded=new JSONTokener(text.substring(begin,at)).nextValue();
            need(decoded instanceof String,"PUBLIC_RECOVERY_WIRE_JSON_STRING");return (String)decoded;
        }
    }
}
