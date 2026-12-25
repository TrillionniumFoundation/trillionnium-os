#pragma once
#include "model-descriptor.h"
#include "moe_memory.h"
#include "ggml/src/ggml-hexagon/htp/q3k-compact.h"
#include "json.hpp"
#include <array>
#include <limits>
#include <set>

namespace hepta_mini5 {
using Json = nlohmann::json;
inline constexpr int64_t mib = 1048576LL, startup_reserve = 2560LL * mib;
inline constexpr size_t tensor_alignment = 128; // Actual pinned Hexagon get_alignment(), not whole RPC allocation size.
inline constexpr int64_t slot_bytes = 36495360LL, bank_bytes = 432537600LL;

inline void require_manifest_json(const Json & j) {
    need(j.is_object() && j.at("schema_version").is_number_integer() && j.at("schema_version") == 1 &&
         j.at("experts_kind") == "omni_moe_gguf" && j.at("layout") == "layer_major_expert" &&
         j.at("backend_layout") == "hexagon-tiled-q3k-compact-v1", "Mini5 exact compact layout required");
    const auto & model = j.at("model");
    need(model.at("arch") == model_arch && model.at("expert_count").is_number_integer() &&
         model.at("expert_count") == expert_count && model.at("expert_used_count").is_number_integer() &&
         model.at("expert_used_count") == trained_top_k, "Mini5 full160 experts and trained top16 required");
    const auto & entries = j.at("entries");
    need(entries.is_array() && entries.size() == 81, "Mini5 routed27 by three families required");
    std::array<std::array<bool,3>,27> seen{};
    const std::array<const char *,3> families{"ffn_gate_exps","ffn_up_exps","ffn_down_exps"};
    std::set<std::string> expected_shards;
    for (const auto & e : entries) {
        need(e.is_object() && e.at("layer").is_number_integer() && e.at("layer") >= 1 && e.at("layer") <= 27,
             "Mini5 exact routed layer index required");
        const int il=e.at("layer").get<int>(); int family=-1;
        for (int f=0;f<3;++f) if (e.at("tensor_family")==families[size_t(f)]) family=f;
        need(family>=0 && !seen[size_t(il-1)][size_t(family)], "duplicate or unreviewed expert family");
        seen[size_t(il-1)][size_t(family)]=true;
        const auto name="blk."+std::to_string(il)+"."+families[size_t(family)]+".weight";
        const auto shard="layer_"+std::string(il<10?"00":"0")+std::to_string(il)+".bin";
        const Json shape=family==2?Json::array({512,2048,160}):Json::array({2048,512,160});
        need(e.at("tensor_name")==name && e.at("original_gguf_tensor_name")==name &&
             e.at("shape")==shape && e.at("quant_type")=="Q3_K" && e.at("block_size")==256 &&
             e.at("bytes_per_expert")==expert_bytes && e.at("exact_byte_length")==expert_bytes*expert_count &&
             e.at("repacked_file")==shard && e.at("repacked_offset")==int64_t(family)*expert_bytes &&
             e.at("expert_stride")==3*expert_bytes, "Mini5 actual source tensor geometry differs");
        expected_shards.insert(shard);
    }
    for (const auto & layer:seen) for (bool v:layer) need(v,"missing Mini5 family");
    const auto & c=j.at("hexagon_conversion");
    const auto & checksums=c.at("expert_checksums");
    const auto & hashes=c.at("files_sha256");
    need(checksums.is_object() && hashes.is_object() && checksums.size()==27 && hashes.size()==27,
         "all27 original checksum shards required");
    for (const auto & name:expected_shards) {
        const auto & shard=checksums.at(name);
        need(shard.is_object() && shard.at("stride").is_number_unsigned() && shard.at("stride")==1351680 &&
             !shard.contains("materialized_experts"), "partial-expert bundle is not admitted");
        const auto & crc=shard.at("crc32");
        need(crc.is_array() && crc.size()==160,"all160 per-expert checksums required");
        for (const auto & value:crc) need(value.is_number_unsigned() && value.get<uint64_t>()<=UINT32_MAX,
                                        "invalid original expert checksum");
        const auto & hash=hashes.at(name);
        need(hash.is_string() && hash.get<std::string>().size()==64,"full layer SHA metadata required");
        for(char ch:hash.get<std::string>()) need((ch>='0'&&ch<='9')||(ch>='a'&&ch<='f'),"SHA metadata syntax");
    }
}
inline void require_manifest(const std::string & original) {
    // The worker must first verify the exact manifest SHA through its held-file
    // pin gate; this parser is the independent geometry/checksum admission.
    need(original.size()==size_t(manifest_bytes),"exact pinned Mini5 manifest length required");
    require_manifest_json(Json::parse(original));
}
inline size_t compact_expert_bytes(int64_t ne0,int64_t ne1) {
    need(ne0>0 && ne0<=UINT32_MAX && ne0%256==0 && ne1>0 && ne1<=UINT32_MAX-31,
         "valid compact Q3_K dimensions required");
    const size_t slab=htp_q3k_compact_slab_size(uint32_t(ne0));
    const uint64_t count=(uint64_t(ne1)+31)/32;
    need(slab && count<=SIZE_MAX/slab,"compact Q3_K geometry overflow");
    return size_t(count)*slab;
}
inline llama_moe::expert_layout physical_layout(ggml_backend_dev_t h0,ggml_backend_dev_t h1) {
    need(h0 && h1 && h0!=h1,"two distinct runtime HTP identities required");
    llama_moe::expert_layout out;
    const std::vector<float> splits{0.5f,1.0f};
    for(int il=1;il<=27;++il) {
        // Output participates in the allocator split; dense blk.0 does not
        // become an expert layer. 28 model layers plus output = 29.
        const int device=llama_moe::layer_device_index(il,29,splits);
        need(device==0||device==1,"unreviewed split device");
        for(int f=0;f<3;++f) {
            llama_moe::expert_bank_key key;
            key.family=f;key.device=device==0?h0:h1;key.type=GGML_TYPE_Q3_K;
            key.ne0=f==2?512:2048;key.ne1=f==2?2048:512;key.compact=true;
            key.raw=expert_bytes;key.packed=compact_expert_bytes(key.ne0,key.ne1);key.alignment=tensor_alignment;
            need(key.packed==expert_bytes,"upstream compact slab geometry differs");
            out.add(il,key);
        }
    }
    out.finish();
    need(out.groups.size()==6 && out.layer_bytes.size()==27 && out.slot_bytes==slot_bytes &&
         out.bank_bytes(160)==bank_bytes && out.delta_stride==2703360,
         "exact Mini5 two-device physical grouping differs");
    return out;
}
struct StaticPlan { int64_t available=0,total=0; bool low_ram=false; MoeMemoryPlan memory; KvPagedPolicy kv; };
inline StaticPlan plan_static(int64_t available,int64_t total,ggml_backend_dev_t h0,ggml_backend_dev_t h1) {
    need(available>0 && total>=available && total<=(1LL<<40),"bounded explicit available/total scenario required");
    const int budget=moe_nonpaged_startup_budget_mb(10200,available/mib);
    need(available>startup_reserve && int64_t(budget)*1000000<=available-startup_reserve,
         "upstream budget floor would consume the original2560MiB reserve");
    StaticPlan out;out.available=available;out.total=total;out.low_ram=budget<=kLowRamSlimmingMaxBudgetMb;
    MoeMemoryProbe p;
    p.budget_mb=budget;p.context_size=context_tokens;p.phys_ram_bytes=total;
    p.n_active_layers=27;p.n_attention_layers=28;p.n_expert=160;p.n_expert_used=16;
    p.total_expert_bytes=27*expert_layer_bytes;p.layer0_bytes=expert_layer_bytes;
    p.layout=physical_layout(h0,h1);p.dense_bytes=base_file_bytes;p.resident_dense_bytes=resident_dense_bytes;
    p.draft_bytes=p.mmproj_bytes=0;p.draft_n_max=0;
    p.is_minicpm5=true;p.is_qwen4=p.is_hybrid_gdn=p.kv_q8_0=false;
    out.kv=moe_resolve_kv_paged_policy(context_tokens,false,false,0,0,nullptr,nullptr,nullptr,false,budget);
    p.kv_paged=out.kv.enabled;p.kv_streaming=p.draft_swa=p.eager_mmproj=false;
    p.phase_reuse=p.chunk_paging=p.shared_pf_dec_pool=p.low_vmem=false;
    p.low_ram_slimming=out.low_ram;p.ddtree_enabled=false;
    out.memory=moe_plan_memory(p); // Unmodified, pinned upstream function.
    const auto & m=out.memory;
    const int expected_prefetch=m.total_slots==160?0:moe_prefetch_for_window(m.total_slots);
    need(m.budget_mb==budget && m.bank==160 && m.bank_bytes==bank_bytes && m.batch==512 &&
         m.ubatch==(budget>=8000?256:128) && m.prefill_banks==1 && m.verify_rows==1 &&
         m.n_expert==160 && m.n_expert_used==16 && m.n_active_layers==27 && m.slot_bytes==slot_bytes &&
         !m.phase_reuse && !m.shared_pf_dec_pool && m.cache_slots>=16 && m.total_slots<=160 &&
         m.total_slots==m.cache_slots+m.prefetch && m.total_slots%4==0 && m.prefetch==expected_prefetch &&
         m.pool_bytes==slot_bytes*m.total_slots && m.estimated_bytes==m.fixed_bytes+m.pool_bytes &&
         m.estimated_bytes<=int64_t(budget)*1000000 && m.decode_estimated_bytes==m.estimated_bytes &&
         out.kv.enabled && out.kv.page_size==256 && out.kv.init_pages==2 &&
         moe_kv_bytes_per_token(p,false)==28672,"Mini5 upstream plan escaped the closed text configuration");
    return out;
}
inline Json json(const StaticPlan & p) {
    const auto & m=p.memory;
    return {{"schema",plan_schema},{"algorithm","upstream-moe_plan_memory"},{"source_commit",source_commit},
      {"model_id",model_id},{"model_revision",model_revision},{"manifest_sha256",manifest_sha256},{"base_sha256",base_sha256},
      {"target_arch",79},{"htp_sessions",2},{"dma64",false},{"context_tokens",context_tokens},
      {"mem_total_bytes",p.total},{"mem_available_bytes",p.available},{"startup_reserve_bytes",startup_reserve},
      {"budget_mb",m.budget_mb},{"dense_tensor_bytes",resident_dense_bytes},{"expert_layer_bytes",expert_layer_bytes},
      {"attention_layers",28},{"expert_layers",27},{"expert_count",160},{"trained_top_k",16},
      {"allocation_alignment_bytes",tensor_alignment},{"packed_expert_bytes",expert_bytes},
      {"slot_bytes",m.slot_bytes},{"bank_bytes",m.bank_bytes},{"bank",m.bank},{"batch",m.batch},{"ubatch",m.ubatch},
      {"prefill_banks",m.prefill_banks},{"cache_slots",m.cache_slots},{"prefetch_slots",m.prefetch},{"total_slots",m.total_slots},
      {"fixed_bytes",m.fixed_bytes},{"pool_bytes",m.pool_bytes},{"estimated_bytes",m.estimated_bytes},
      {"decode_estimated_bytes",m.decode_estimated_bytes},{"dynamic_window",true},{"phase_reuse",false},
      {"chunk_paging",false},{"low_ram_slimming",p.low_ram},{"kv_paged",true},{"kv_page_size",p.kv.page_size},
      {"kv_init_pages",p.kv.init_pages},{"kv_type","f16"},{"kv_flash_offload",false},{"pressure_enabled",true},
      {"pressure_low_mib",2500},{"pressure_high_mib",3800},{"pressure_need_mib",600},{"pressure_cooldown_ms",500},
      {"mmproj_enabled",false},{"draft_enabled",false},{"static_available_ram_scenario",true},
      {"runtime_geometry_probed_on_phone",false},{"whole_model_sha256_verified",false},
      {"worker_artifact_bound",false},{"estimate_is_peak_memory_proof",false}};
}
}
