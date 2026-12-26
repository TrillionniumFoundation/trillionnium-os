package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Data-only high-level proposal contract. Complete OWNER and existing literal
 * parsers bound the request; generated parameters must equal those literals.
 * No UI selector, Android authority or execution receipt is decoded here. */
final class GeneralAppSearchProposal {
    private GeneralAppSearchProposal(){}
    static final String SYSTEM="你是运行在手机本地的只读商品查询规划器。根据完整原始指令提出一次 search_products 工具调用。query 只表示原指令明确指定的商品型号字面片段，必须逐字保留大小写；不得包含应用名、搜索命令前缀、品牌、品类、外围引号或后续要求。所给 JSON Schema 将 query 限定为 App 从同一原指令独立解析的型号字面值。保留原指令的只查询限制，不补充商品，不得声称已经搜索、购买、提交订单或支付。只输出所给 JSON Schema 允许的两字段 JSON 对象 tool、query；App 操作和实际结果核对仍由同一后台任务完成。";
    static final String PRODUCT_QUERY_SYSTEM="你是运行在手机本地的只读商品查询规划器。根据完整原始指令提出一次 search_products 工具调用。query 必须逐字等于原指令指定的完整搜索词，保留品牌、品类、空格、大小写和标点，不包含应用名、搜索命令前缀、外围引号或后续限制。所给 JSON Schema 将 query 限定为 App 从同一原指令独立解析的字面值。只查询当前搜索结果中的商品名称和页面展示价，或读回页面明确给出的空结果；不得声称已购买、下单、提交订单或支付。只输出所给 JSON Schema 允许的两字段 JSON 对象 tool、query；App 操作和实际结果核对仍由同一后台任务完成。";
    static final String PRODUCT_DETAIL_QUERY_SYSTEM="你是运行在手机本地的只读商品查询规划器。根据完整原始指令只提出一次 search_products 工具调用，query 必须逐字等于原指令中的完整搜索词。当前调用只完成查询阶段；搜索卡不是商品详情，也不是整项任务完成。App 随后将把同一任务当前搜索卡提供给本机模型选择一项，打开后独立读取实际详情名称、展示价和可见商品说明。不得添加购物车、提交订单、支付或补充商品。只输出给定 JSON Schema 允许的 tool、query 两字段对象。";
    static final String PRODUCT_SPECIFICATION_QUERY_SYSTEM="你是运行在手机本地的只读商品查询规划器。根据完整原始指令只提出一次 search_products 工具调用，query 必须逐字等于原指令中的完整搜索词。当前调用只完成查询阶段；搜索卡价格、型号和营销文案不能完成规格要求。App 随后将把同一任务当前搜索卡提供给本机模型选择一项，打开后独立读取实际详情名称、展示价和当前可见且带明确标签的规格参数。缺少真实可见参数时任务仍未完成，不推测完整规格、所选SKU或库存。不得添加购物车、提交订单、支付或补充商品。只输出给定 JSON Schema 允许的 tool、query 两字段对象。";
    static final String FLIGHT_SYSTEM="你是运行在手机本地的只读航班查询规划器。根据完整原始指令提出一次 search_flights 工具调用。城市、绝对日期和单程必须逐字来自原指令，不能补充或更改；原文已指定的人数、舱位与所有限制必须保留。仅当人数或舱位未指定时，允许使用 App 契约记录的只查询默认值：1名成人、经济舱；实际页面仍须核对这些条件。默认值不构成订票、选择乘机人、提交订单或付款的授权。只输出所给 JSON Schema 允许的 JSON，不声称已查询或已执行。";
    static final class Spec {
        final String owner,ownerSha,packageName,tool,query,from,to,date;
        private final GeneralAppFlightResult.Spec flightSpec;
        private final ProductRequest productRequest;
        private Spec(String owner,String pkg,ProductRequest product,GeneralAppFlightResult.Spec flight){
            this.owner=owner;ownerSha=sha(owner);packageName=pkg;flightSpec=flight;productRequest=product;
            tool=product!=null?"search_products":"search_flights";
            query=product==null?null:product.query;
            from=flight==null?null:flight.from;to=flight==null?null:flight.to;date=flight==null?null:flight.date.toString();
        }
        static Spec parse(String owner,String pkg){
            if(owner==null||pkg==null)return null;
            ProductRequest product=GeneralAppProductResult.request(owner,pkg);
            if(product!=null)return new Spec(owner,pkg,product,null);
            if(CtripFlightFields.PACKAGE.equals(pkg)){
                GeneralAppFlightResult.Spec f=GeneralAppFlightResult.Spec.parse(owner);
                if(f.supported())return new Spec(owner,pkg,null,f);
            }
            return null;
        }
        boolean genericProduct(){return productRequest!=null&&!productRequest.legacy;}
        String system(){return flightSpec!=null?FLIGHT_SYSTEM:productRequest!=null&&productRequest.specificationsRequired?PRODUCT_SPECIFICATION_QUERY_SYSTEM:productRequest!=null&&productRequest.detailRequired?PRODUCT_DETAIL_QUERY_SYSTEM:genericProduct()?PRODUCT_QUERY_SYSTEM:SYSTEM;}
        JSONObject queryParameterSources()throws Exception{return flightSpec!=null?flightSpec.parameterSources():genericProduct()?productRequest.json():null;}
        JSONObject schema()throws Exception{
            JSONObject properties=new JSONObject().put("tool",new JSONObject().put("const",tool));
            org.json.JSONArray required=new org.json.JSONArray().put("tool");
            if(query!=null){
                properties.put("query",string(1,32).put("const",query));required.put("query");
            }else{
                // The generation grammar and the unchanged acceptance parser
                // bind the same complete original query. These constants are
                // request data, not fabricated model output or input authority.
                properties.put("from",string(2,12).put("const",from)).put("to",string(2,12).put("const",to))
                        .put("departure_date",string(10,10).put("const",date))
                        .put("adults",new JSONObject().put("type","integer").put("minimum",1).put("maximum",9).put("const",1))
                        .put("trip",string(1,20).put("const","one_way")).put("cabin",string(1,20).put("const","economy"));
                for(String k:new String[]{"from","to","departure_date","adults","trip","cabin"})required.put(k);
            }
            return new JSONObject().put("type","object").put("properties",properties).put("required",required).put("additionalProperties",false);
        }
        JSONObject parseProposal(String raw)throws Exception{
            if(raw==null||raw.getBytes(StandardCharsets.UTF_8).length>65536)throw new IllegalArgumentException("bounded search proposal required");
            JSONTokener t=new JSONTokener(raw);Object value=t.nextValue();
            need(value instanceof JSONObject&&t.nextClean()==0,"one complete search proposal object required");
            JSONObject o=(JSONObject)value;
            need(o.opt("tool") instanceof String&&tool.equals(o.getString("tool")),"search tool differs from complete original owner");
            if(query!=null){
                need(o.length()==2&&o.opt("query") instanceof String&&query.equals(o.getString("query")),"product query must equal original literal span");
            }else{
                need(o.length()==7&&o.opt("from") instanceof String&&o.opt("to") instanceof String
                        &&o.opt("departure_date") instanceof String&&o.opt("trip") instanceof String&&o.opt("cabin") instanceof String
                        &&from.equals(o.getString("from"))&&to.equals(o.getString("to"))&&date.equals(o.getString("departure_date"))
                        &&(o.opt("adults") instanceof Integer||o.opt("adults") instanceof Long)&&o.getLong("adults")==1
                        &&"one_way".equals(o.getString("trip"))&&"economy".equals(o.getString("cabin")),
                        "flight parameters must equal complete original query contract");
            }
            return o;
        }
    }
    private static JSONObject string(int min,int max)throws Exception{return new JSONObject().put("type","string").put("minLength",min).put("maxLength",max);}
    private static void need(boolean yes,String reason){if(!yes)throw new IllegalArgumentException(reason);}
    private static String sha(String x){return GeneralAppContract.sha(x.getBytes(StandardCharsets.UTF_8));}
}
