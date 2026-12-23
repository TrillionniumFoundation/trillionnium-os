package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;

/** Strict consumer for actual held-model and HTP-probed READY plans; no business authority. */
final class Mini5MoeRuntimePlan {
    private static final long MIB=1048576L,RESERVE=2684354560L,SLOT=36495360L;
    private static final String FIELDS="schema algorithm source_commit model_id model_revision manifest_sha256 base_sha256 "
        +"target_arch htp_sessions dma64 context_tokens mem_total_bytes mem_available_bytes startup_reserve_bytes budget_mb "
        +"dense_tensor_bytes expert_layer_bytes attention_layers expert_layers expert_count trained_top_k allocation_alignment_bytes "
        +"packed_expert_bytes slot_bytes bank_bytes bank batch ubatch prefill_banks cache_slots prefetch_slots total_slots "
        +"fixed_bytes pool_bytes estimated_bytes decode_estimated_bytes dynamic_window phase_reuse chunk_paging low_ram_slimming "
        +"kv_paged kv_page_size kv_init_pages kv_type kv_flash_offload pressure_enabled pressure_low_mib pressure_high_mib "
        +"pressure_need_mib pressure_cooldown_ms mmproj_enabled draft_enabled static_available_ram_scenario "
        +"runtime_geometry_probed_on_phone whole_model_sha256_verified worker_artifact_bound estimate_is_peak_memory_proof";
    final Map<String,Object> fields;
    final String sha256;
    final int cacheSlots,ubatch;
    private Mini5MoeRuntimePlan(Map<String,Object> f,String sha){fields=Collections.unmodifiableMap(f);sha256=sha;
        cacheSlots=(int)n(f,"cache_slots");ubatch=(int)n(f,"ubatch");}
    static Mini5MoeRuntimePlan require(Object original,Object digest){
        need(original instanceof Map && digest instanceof String && Mini5MoeContract.sha((String)digest),"original plan and SHA required");
        Map<?,?> raw=(Map<?,?>)original;
        need(raw.keySet().equals(new HashSet<String>(Arrays.asList(FIELDS.split(" ")))),"closed Mini5 plan field set required");
        Map<String,Object> p=new TreeMap<String,Object>();
        for(Map.Entry<?,?> e:raw.entrySet()){
            need(e.getKey() instanceof String,"string key required");Object v=e.getValue();
            need(v instanceof String||v instanceof Boolean||v instanceof Integer||v instanceof Long,"uncoerced scalar plan required");
            p.put((String)e.getKey(),v);
        }
        eq(p,"schema",Mini5MoeModelDescriptor.RUNTIME_PLAN_SCHEMA);eq(p,"algorithm","upstream-moe_plan_memory");
        eq(p,"source_commit",Mini5MoeModelDescriptor.SOURCE_COMMIT);eq(p,"model_id",Mini5MoeModelDescriptor.MODEL_ID);
        eq(p,"model_revision",Mini5MoeModelDescriptor.MODEL_REVISION);eq(p,"manifest_sha256",Mini5MoeModelDescriptor.MANIFEST_SHA256);
        eq(p,"base_sha256",Mini5MoeModelDescriptor.BASE_SHA256);eq(p,"kv_type","f16");
        num(p,"target_arch",79);num(p,"htp_sessions",2);num(p,"context_tokens",8192);num(p,"startup_reserve_bytes",RESERVE);
        num(p,"dense_tensor_bytes",Mini5MoeModelDescriptor.DENSE_BYTES);num(p,"expert_layer_bytes",216268800L);
        num(p,"attention_layers",28);num(p,"expert_layers",27);num(p,"expert_count",160);num(p,"trained_top_k",16);
        num(p,"allocation_alignment_bytes",128);num(p,"packed_expert_bytes",450560);num(p,"slot_bytes",SLOT);
        num(p,"bank_bytes",432537600L);num(p,"bank",160);num(p,"batch",512);num(p,"prefill_banks",1);
        num(p,"kv_page_size",256);num(p,"kv_init_pages",2);num(p,"pressure_low_mib",2500);num(p,"pressure_high_mib",3800);
        num(p,"pressure_need_mib",600);num(p,"pressure_cooldown_ms",500);
        for(String k:new String[]{"dynamic_window","kv_paged","pressure_enabled","runtime_geometry_probed_on_phone","whole_model_sha256_verified"})eq(p,k,Boolean.TRUE);
        for(String k:new String[]{"dma64","phase_reuse","chunk_paging","kv_flash_offload","mmproj_enabled","draft_enabled",
                "static_available_ram_scenario","worker_artifact_bound","estimate_is_peak_memory_proof"})eq(p,k,Boolean.FALSE);
        long total=n(p,"mem_total_bytes"),available=n(p,"mem_available_bytes");
        need(total>0&&total<=(1L<<40)&&available>0&&available<=total,"bounded actual kernel memory pair required");
        long budget=n(p,"budget_mb"),availableMiB=available/MIB;
        long official=availableMiB-2560>=10200?10200:Math.min(10200,Math.max(3800,Math.max(0,availableMiB-2560)*MIB/1000000L));
        need(budget==official&&budget>=3800&&budget<=10200&&available>RESERVE&&budget*1000000L<=available-RESERVE,
                "unchanged startup reserve and exact upstream budget required");
        eq(p,"low_ram_slimming",Boolean.valueOf(budget<=7500));num(p,"ubatch",budget>=8000?256:128);
        long cache=n(p,"cache_slots"),prefetch=n(p,"prefetch_slots"),slots=n(p,"total_slots");
        need(cache>=16&&cache<=160&&prefetch>=0&&prefetch<=12&&slots==cache+prefetch&&slots<=160&&slots%4==0,
                "all trained top16 must fit the admitted complete window");
        long expected=slots==160?0:slots>=120?12:slots>=64?8:0;
        need(prefetch==expected,"full-resident160 disables prefetch; partial window uses actual upstream thresholds");
        long fixed=n(p,"fixed_bytes"),pool=n(p,"pool_bytes"),estimate=n(p,"estimated_bytes"),decode=n(p,"decode_estimated_bytes");
        // Independently check the actual pure-planner inputs and its exact closed
        // non-shared/no-draft equation, including full28-layer F16 KV geometry.
        long u=n(p,"ubatch");long base=440401920L-(budget<=7500?230686720L:0);
        long extra=4096L*28672L+4096L*u*2L;
        long expectedFixed=Mini5MoeModelDescriptor.DENSE_BYTES+u*1237320L+base+extra+432537600L;
        need(fixed==expectedFixed&&pool==slots*SLOT&&estimate==fixed+pool&&decode==estimate&&estimate<=budget*1000000L,
                "actual upstream equation and budget must match");
        long rawWidth=Math.max(16,Math.min(160,(budget*1000000L-fixed)/SLOT));
        long rawPrefetch=rawWidth==160?0:rawWidth>=120?12:rawWidth>=64?8:0;
        if(rawPrefetch>rawWidth-16)rawPrefetch=0;
        long aligned=rawWidth/4*4;long expectedSlots=aligned-rawPrefetch>=16?aligned:rawWidth;
        need(slots==expectedSlots&&prefetch==rawPrefetch,"native window solve must match the exact original planner");
        byte[] body=Mini5MoeContract.json(p),canonical=Arrays.copyOf(body,body.length+1);canonical[body.length]='\n';
        for(byte b:canonical)need(b>=0&&b<128,"ASCII canonical plan required");
        need(canonical.length<=4096&&Mini5MoeContract.hash(canonical).equals(digest),"native canonical plan SHA mismatch");
        return new Mini5MoeRuntimePlan(p,(String)digest);
    }
    private static long n(Map<String,Object> p,String key){Object v=p.get(key);need(v instanceof Long||v instanceof Integer,"integer required: "+key);return ((Number)v).longValue();}
    private static void num(Map<String,Object> p,String key,long value){need(n(p,key)==value,"integer differs: "+key);}
    private static void eq(Map<String,Object> p,String key,Object value){need(value.equals(p.get(key)),"field differs: "+key);}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
}
