package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;

/** Exact native startup-plan evidence; it cannot authorize an action or prove peak RAM. */
final class Mobi0510MemoryPlan {
    private static final long MIB=1048576L,RESERVE=2684354560L,SLOT=62914560L;
    private static final String FIELDS="schema algorithm source_commit target_arch htp_sessions dma64 context_tokens "
            +"mem_total_bytes mem_available_bytes startup_reserve_bytes budget_mb dense_tensor_bytes expert_layer_bytes "
            +"expert_layers expert_count trained_top_k slot_bytes bank_bytes bank batch ubatch prefill_banks "
            +"cache_slots prefetch_slots total_slots fixed_bytes pool_bytes estimated_bytes decode_estimated_bytes "
            +"dynamic_window phase_reuse chunk_paging low_ram_slimming kv_paged kv_page_size kv_init_pages kv_type "
            +"kv_flash_offload pressure_enabled pressure_low_mib pressure_high_mib pressure_need_mib pressure_cooldown_ms "
            +"mmproj_enabled draft_enabled estimate_is_peak_memory_proof";
    final String sha256;
    final int cacheSlots;
    final Map<String,Object> fields;
    private final byte[] originalCanonical;

    private Mobi0510MemoryPlan(Map<String,Object> fields,byte[] canonical,String sha,int cache){
        this.fields=Collections.unmodifiableMap(new TreeMap<String,Object>(fields));
        originalCanonical=canonical.clone();sha256=sha;cacheSlots=cache;
    }
    byte[] canonical(){return originalCanonical.clone();}
    static Mobi0510MemoryPlan require(Object original,Object digest){
        need(original instanceof Map&&digest instanceof String&&Mobi0510Contract.sha((String)digest),
                "original native memory plan and SHA required");
        Map<?,?> raw=(Map<?,?>)original;
        need(raw.keySet().equals(new HashSet<String>(Arrays.asList(FIELDS.split(" ")))),
                "closed native memory plan field set required");
        Map<String,Object> p=new TreeMap<String,Object>();
        for(Map.Entry<?,?> entry:raw.entrySet()){
            need(entry.getKey() instanceof String,"plan key type differs");
            Object v=entry.getValue();
            need(v instanceof String||v instanceof Boolean||v instanceof Integer||v instanceof Long,
                    "plan permits only original integer, Boolean or fixed ASCII string values");
            p.put((String)entry.getKey(),v);
        }
        eq(p,"schema","hepta.mobi0510.memory-plan.v1");eq(p,"algorithm","upstream-moe_plan_memory");
        eq(p,"source_commit",Mobi0510Pins.SOURCE_COMMIT);eq(p,"kv_type","f16");
        num(p,"target_arch",79);num(p,"htp_sessions",2);num(p,"context_tokens",8192);
        num(p,"startup_reserve_bytes",RESERVE);num(p,"expert_layer_bytes",402653184L);
        num(p,"expert_layers",40);num(p,"expert_count",256);num(p,"trained_top_k",8);
        num(p,"slot_bytes",SLOT);num(p,"bank_bytes",805306368L);num(p,"bank",256);
        num(p,"batch",512);num(p,"ubatch",128);num(p,"prefill_banks",1);
        num(p,"kv_page_size",256);num(p,"kv_init_pages",2);
        num(p,"pressure_low_mib",2500);num(p,"pressure_high_mib",3800);
        num(p,"pressure_need_mib",600);num(p,"pressure_cooldown_ms",500);
        for(String k:new String[]{"dynamic_window","kv_paged","pressure_enabled"})eq(p,k,Boolean.TRUE);
        for(String k:new String[]{"dma64","phase_reuse","chunk_paging","kv_flash_offload",
                "mmproj_enabled","draft_enabled","estimate_is_peak_memory_proof"})eq(p,k,Boolean.FALSE);
        long total=integer(p,"mem_total_bytes"),available=integer(p,"mem_available_bytes");
        need(total>0&&total<=(1L<<40)&&available>0&&available<=total,"positive bounded current MemAvailable/Total required");
        long budget=integer(p,"budget_mb"),availableMiB=available/MIB;
        long official=availableMiB-2560>=10200?10200:
                Math.min(10200,Math.max(3800,Math.max(0,availableMiB-2560)*MIB/1000000L));
        need(budget==official&&budget>=3800&&budget<=10200&&available>=RESERVE
                &&budget*1000000L<=available-RESERVE,"startup budget must preserve the original 2560 MiB reserve");
        eq(p,"low_ram_slimming",Boolean.valueOf(budget<=7500));
        long dense=integer(p,"dense_tensor_bytes");
        need(dense>0&&dense<=1662732800L,"dense bytes must fit the exact original GGUF");
        long cache=integer(p,"cache_slots"),prefetch=integer(p,"prefetch_slots"),slots=integer(p,"total_slots");
        need(cache>=8&&cache<=256&&prefetch>=0&&prefetch<=16&&slots==cache+prefetch
                &&slots<=256&&(slots<16||slots%4==0),"complete bounded expert window required");
        long expectedPrefetch=slots>=172?16:slots>=120?12:slots>=64?8:0;
        need(prefetch==expectedPrefetch,"prefetch must match the original upstream window threshold");
        long fixed=integer(p,"fixed_bytes"),pool=integer(p,"pool_bytes"),estimate=integer(p,"estimated_bytes"),decode=integer(p,"decode_estimated_bytes");
        need(fixed>=dense&&fixed<=budget*1000000L&&pool==slots*SLOT
                &&estimate==fixed+pool&&estimate<=budget*1000000L
                &&decode>=dense&&decode<=estimate,"complete planner estimates must fit the admitted budget");
        byte[] body=Mobi0510Contract.json(p),canonical=Arrays.copyOf(body,body.length+1);
        canonical[body.length]='\n';
        for(byte b:canonical)need(b>=0&&b<128,"canonical plan is ASCII only");
        need(canonical.length<=Mobi0510Contract.FRAME_LIMIT&&Mobi0510Contract.hash(canonical).equals(digest),
                "canonical sorted plan SHA differs from native READY");
        return new Mobi0510MemoryPlan(p,canonical,(String)digest,(int)cache);
    }
    private static long integer(Map<String,Object> p,String key){
        Object v=p.get(key);need(v instanceof Long||v instanceof Integer,"integer plan field required: "+key);
        return ((Number)v).longValue();
    }
    private static void num(Map<String,Object> p,String key,long value){need(integer(p,key)==value,"plan integer differs: "+key);}
    private static void eq(Map<String,Object> p,String key,Object value){need(value.equals(p.get(key)),"plan field differs: "+key);}
    private static void need(boolean ok,String reason){if(!ok)throw new IllegalArgumentException(reason);}
}
