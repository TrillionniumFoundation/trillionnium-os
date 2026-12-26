package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Data-only visible specification fields from an already verified detail graph.
 * No model name, marketing sentence, SKU choice, Android action or authority. */
final class ProductSpecificationFields {
    static final String SCHEMA="hepta.xiaomi-visible-specification-fields.v1";
    private static final String POSITIVE="(?:[1-9][0-9]{0,4}(?:\\.[0-9]{1,4})?|0\\.[0-9]{0,3}[1-9])";
    private ProductSpecificationFields(){}
    static Map<String,Object> inspect(Map<String,Object> detail){
        if(detail==null||!GeneralAppProductDetail.FACTS.equals(detail.get("schema"))
                ||!"selected_native_detail".equals(detail.get("page_kind"))
                ||!(detail.get("product_title") instanceof String)
                ||!(detail.get("detail_sources") instanceof List))return null;
        List<?> sources=(List<?>)detail.get("detail_sources");
        if(sources.isEmpty()||sources.size()>12)return null;
        List<Map<String,Object>> fields=new ArrayList<>();Set<String> attributes=new HashSet<>(),paths=new HashSet<>();
        for(Object item:sources){
            if(!(item instanceof Map))return null;Map<?,?> source=(Map<?,?>)item;
            Object path=source.get("path"),value=source.get("value"),bounds=source.get("bounds");
            if(source.size()!=4||!"text".equals(source.get("field"))||!(path instanceof String)
                    ||!((String)path).matches("0/0/(?:0|[1-9][0-9]{0,2})")
                    ||!paths.add((String)path)||!(value instanceof String)||!(bounds instanceof List)
                    ||((List<?>)bounds).size()!=4)return null;
            List<?> box=(List<?>)bounds;
            for(Object x:box)if(!(x instanceof Integer||x instanceof Long))return null;
            if(((Number)box.get(2)).longValue()<=((Number)box.get(0)).longValue()
                    ||((Number)box.get(3)).longValue()<=((Number)box.get(1)).longValue())return null;
            String text=(String)value;if(text.isEmpty()||text.length()>512)return null;
            for(int i=0;i<text.length();i++)if(Character.isISOControl(text.charAt(i))
                    ||Character.getType(text.charAt(i))==Character.FORMAT)return null;
            int split=text.indexOf('：');if(split<0)split=text.indexOf(':');
            if(split<=0)continue;
            String label=text.substring(0,split),literal=text.substring(split+1);
            if(!literal.equals(literal.trim()))literal=literal.trim();
            String attribute=attribute(label);if(attribute==null)continue;
            if(!attributes.add(attribute)||!valueMatches(attribute,literal))return null;
            Map<String,Object> field=new LinkedHashMap<>();field.put("attribute",attribute);
            field.put("label",label);field.put("value",literal);field.put("source",source);
            fields.add(Collections.unmodifiableMap(field));
        }
        if(fields.isEmpty())return null;
        Map<String,Object> proof=new LinkedHashMap<>();proof.put("schema",SCHEMA);
        proof.put("source_schema",GeneralAppProductDetail.FACTS);proof.put("product_title",detail.get("product_title"));
        proof.put("fields",Collections.unmodifiableList(fields));proof.put("field_count",fields.size());
        proof.put("observation_only",true);proof.put("complete_specification_catalog_verified",false);
        proof.put("selected_sku_verified",false);proof.put("grants_action_authority",false);
        return Collections.unmodifiableMap(proof);
    }
    private static String attribute(String label){
        if(label.matches("屏幕尺寸|屏幕对角线"))return "screen_size";
        if(label.matches("分辨率|屏幕分辨率"))return "screen_resolution";
        if(label.matches("尺寸|产品尺寸|机身尺寸|外形尺寸"))return "dimensions";
        if(label.matches("重量|净重|产品重量"))return "weight";
        if("电池容量".equals(label))return "battery_capacity";
        if("防水等级".equals(label))return "water_resistance_rating";
        if("蓝牙版本".equals(label))return "bluetooth_version";
        return null;
    }
    private static boolean valueMatches(String kind,String value){
        if(value.isEmpty()||value.length()>80||value.contains("…"))return false;
        switch(kind){
            case "screen_size":return value.matches(POSITIVE+" ?(?:英寸|inch|in)");
            case "screen_resolution":return value.matches("[1-9][0-9]{1,4} ?[x×*] ?[1-9][0-9]{1,4}(?: ?(?:像素|px))?");
            case "dimensions":return value.matches(POSITIVE+" ?[x×*] ?"+POSITIVE+"(?: ?[x×*] ?"+POSITIVE+")? ?(?:mm|cm|毫米|厘米)");
            case "weight":return value.matches(POSITIVE+" ?(?:g|kg|克|千克)");
            case "battery_capacity":return value.matches(POSITIVE+" ?(?:mAh|mA·h|毫安时)");
            case "water_resistance_rating":return value.matches("(?:[1-9][0-9]? ?ATM|IP[0-6X][0-9X])");
            case "bluetooth_version":return value.matches("(?:(?:Bluetooth|蓝牙) ?)?[1-6]\\.[0-9]");
            default:return false;
        }
    }
}
