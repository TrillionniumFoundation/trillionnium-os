#pragma once
// Private evaluation adapter for the unchanged upstream v0.5.10 pure planner.
// The upstream LICENSE and THIRD_PARTY_NOTICES remain in the source closure.
#include "moe_memory.h"
#include "json.hpp"
#include <array>
#include <sstream>
#include <string>
namespace hepta_mobi::adaptive {
using Json = nlohmann::json;
inline constexpr int64_t mib = 1024LL * 1024;
inline constexpr int64_t startup_reserve = 2560LL * mib;
inline constexpr int64_t main_gguf_bytes = 1662732800LL;
inline constexpr int64_t layer_bytes = 402653184LL;
inline constexpr int64_t slot_bytes = 62914560LL;
inline constexpr int64_t bank_bytes = 805306368LL;
inline constexpr const char * manifest_sha256 = "d4feea25ede7712353b6cddb09e4ef5dc292a7e1a22238c633de4dc4bf0d2b2c";
inline constexpr const char * source_commit = "b43cab0818e76515766c2df6ecce8fad8624301a";
inline void need(bool ok, const char * why) { if (!ok) throw std::invalid_argument(why); }
struct KernelMemory { int64_t available = 0, total = 0; };
inline KernelMemory parse_kernel_memory(const std::string & raw) {
    need(!raw.empty() && raw.size() <= 65536, "bounded kernel memory evidence required");
    KernelMemory out; int available = 0, total = 0;
    std::istringstream in(raw); std::string line;
    while (std::getline(in, line)) {
        if (line.rfind("MemAvailable:", 0) && line.rfind("MemTotal:", 0)) continue;
        std::istringstream row(line); std::string name, unit, extra; uint64_t kb = 0;
        need(bool(row >> name >> kb >> unit) && unit == "kB" && !(row >> extra) &&
             kb > 0 && kb <= UINT64_C(1073741824), "invalid kernel memory field");
        if (name == "MemAvailable:") { out.available = int64_t(kb * 1024); ++available; }
        else if (name == "MemTotal:") { out.total = int64_t(kb * 1024); ++total; }
        else need(false, "ambiguous kernel memory field");
    }
    need(available == 1 && total == 1 && out.available <= out.total,
         "missing, duplicate or inconsistent kernel memory fields");
    return out;
}
inline void require_mini47_manifest(const std::string & raw) {
    need(!raw.empty() && raw.size() <= 131072, "bounded admitted expert manifest required");
    const auto j = Json::parse(raw);
    need(j.is_object() && j.at("schema_version").is_number_integer() && j.at("schema_version") == 1 &&
         j.at("experts_kind") == "omni_moe_gguf" && j.at("layout") == "layer_major_expert" &&
         j.at("backend_layout") == "hexagon-tiled-v1", "fixed MiniCPM47 layout differs");
    const auto & m = j.at("model");
    need(m.is_object() && m.at("arch") == "qwen35moe" &&
         m.at("expert_count").is_number_integer() && m.at("expert_count") == 256 &&
         m.at("expert_used_count").is_number_integer() && m.at("expert_used_count") == 8,
         "full trained MiniCPM47 routing required");
    const auto & entries = j.at("entries");
    need(entries.is_array() && entries.size() == 120, "40 layers and three expert families required");
    std::array<std::array<bool, 3>, 40> seen{};
    const std::array<const char *, 3> families{"ffn_gate_exps", "ffn_up_exps", "ffn_down_exps"};
    for (const auto & e : entries) {
        need(e.is_object() && e.at("layer").is_number_integer() &&
             e.at("layer") >= 0 && e.at("layer") < 40, "invalid expert layer");
        const int il = e.at("layer").get<int>(); int f = -1;
        for (int k = 0; k < 3; ++k) if (e.at("tensor_family") == families[size_t(k)]) f = k;
        need(f >= 0 && !seen[size_t(il)][size_t(f)], "unknown or duplicate expert family");
        seen[size_t(il)][size_t(f)] = true;
        const std::string tensor = "blk." + std::to_string(il) + "." + families[size_t(f)] + ".weight";
        const std::string leaf = "layer_" + std::string(il < 10 ? "00" : "0") + std::to_string(il) + ".bin";
        const Json shape = f == 2 ? Json::array({512, 2048, 256}) : Json::array({2048, 512, 256});
        need(e.at("tensor_name") == tensor && e.at("original_gguf_tensor_name") == tensor &&
             e.at("quant_type") == "Q3_K" && e.at("block_size") == 256 && e.at("shape") == shape &&
             e.at("exact_byte_length") == 115343360 && e.at("bytes_per_expert") == 450560 &&
             e.at("repacked_file") == leaf && e.at("repacked_offset") == f * 450560 &&
             e.at("expert_stride") == 1351680, "admitted expert tensor geometry differs");
    }
    for (const auto & layer : seen) for (bool ok : layer) need(ok, "missing expert family");
}
inline llama_moe::expert_layout mini47_layout(ggml_backend_dev_t h0, ggml_backend_dev_t h1) {
    need(h0 && h1 && h0 != h1, "two distinct admitted HTP devices required");
    llama_moe::expert_layout out;
    const std::vector<float> splits{0.5f, 1.0f};
    for (int il = 0; il < 40; ++il) {
        // Match the allocator: normalized 1:1 split includes the output layer.
        const int dev = llama_moe::layer_device_index(il, 41, splits);
        need(dev == 0 || dev == 1, "unreviewed HTP layer split");
        for (int f = 0; f < 3; ++f) {
            llama_moe::expert_bank_key key;
            key.family = f; key.device = dev == 0 ? h0 : h1; key.type = GGML_TYPE_Q3_K;
            key.ne0 = f == 2 ? 512 : 2048; key.ne1 = f == 2 ? 2048 : 512;
            key.compact = false; key.raw = 450560; key.packed = 524288; key.alignment = 16384;
            out.add(il, key);
        }
    }
    out.finish();
    need(out.groups.size() == 6 && out.layer_bytes.size() == 40 &&
         out.slot_bytes == slot_bytes && out.bank_bytes(256) == bank_bytes,
         "physical two-HTP bank accounting differs");
    return out;
}
struct Plan {
    KernelMemory kernel; int64_t dense_tensor_bytes = 0;
    bool low_ram_slimming = false; MoeMemoryPlan memory; KvPagedPolicy kv;
};
inline Plan resolve(const KernelMemory & kernel, int64_t dense, int arch, bool dma64,
                    ggml_backend_dev_t h0, ggml_backend_dev_t h1) {
    need(arch == 79 && !dma64, "closed v79 non-DMA64 candidate required");
    need(kernel.available > 0 && kernel.total >= kernel.available &&
         kernel.total <= INT64_C(1099511627776), "valid fresh physical memory sample required");
    need(dense > 0 && dense <= main_gguf_bytes, "actual admitted GGUF resident tensor size required");
    Plan out; out.kernel = kernel; out.dense_tensor_bytes = dense;
    const int budget = moe_nonpaged_startup_budget_mb(10200, kernel.available / mib);
    need(kernel.available > startup_reserve &&
         int64_t(budget) * 1000000 <= kernel.available - startup_reserve,
         "planner minimum budget consumes the original startup reserve");
    MoeMemoryProbe p;
    p.budget_mb = budget; p.context_size = 8192; p.phys_ram_bytes = kernel.total;
    p.n_active_layers = 40; p.n_attention_layers = 10; p.n_expert = 256; p.n_expert_used = 8;
    p.total_expert_bytes = 40LL * layer_bytes; p.layer0_bytes = layer_bytes;
    p.layout = mini47_layout(h0, h1); p.dense_bytes = main_gguf_bytes; p.resident_dense_bytes = dense;
    p.draft_bytes = p.mmproj_bytes = 0; p.draft_n_max = 0;
    p.is_qwen4 = p.is_minicpm5 = false; p.is_hybrid_gdn = true; p.kv_q8_0 = false;
    out.kv = moe_resolve_kv_paged_policy(8192, false, false, 0, 0, nullptr, nullptr, nullptr, false, budget);
    p.kv_paged = out.kv.enabled; p.kv_streaming = p.draft_swa = p.eager_mmproj = false;
    p.phase_reuse = p.chunk_paging = p.shared_pf_dec_pool = p.low_vmem = false;
    p.low_ram_slimming = budget <= kLowRamSlimmingMaxBudgetMb;
    out.low_ram_slimming = p.low_ram_slimming; p.ddtree_enabled = false;
    out.memory = moe_plan_memory(p);
    const auto & m = out.memory;
    need(m.budget_mb == budget && m.bank == 256 && m.batch == 512 && m.ubatch == 128 &&
         m.prefill_banks == 1 && m.verify_rows == 1 &&
         m.n_expert == 256 && m.n_expert_used == 8 && m.n_active_layers == 40 &&
         m.slot_bytes == slot_bytes && !m.phase_reuse && !m.shared_pf_dec_pool &&
         m.cache_slots >= 8 && m.total_slots == m.cache_slots + m.prefetch &&
         m.total_slots <= 256 && (m.total_slots < 16 || m.total_slots % 4 == 0) &&
         m.prefetch == moe_prefetch_for_window(m.total_slots) &&
         m.pool_bytes == slot_bytes * m.total_slots &&
         m.estimated_bytes == m.fixed_bytes + m.pool_bytes &&
         m.estimated_bytes <= int64_t(budget) * 1000000 &&
         out.kv.enabled && out.kv.page_size == 256 && out.kv.init_pages == 2,
         "effective plan exceeds the closed v79 text contract");
    return out;
}
inline Json json(const Plan & p) {
    const auto & m = p.memory;
    return {
        {"schema","hepta.mobi0510.memory-plan.v1"}, {"algorithm","upstream-moe_plan_memory"},
        {"source_commit",source_commit}, {"target_arch",79}, {"htp_sessions",2}, {"dma64",false},
        {"context_tokens",8192}, {"mem_total_bytes",p.kernel.total}, {"mem_available_bytes",p.kernel.available},
        {"startup_reserve_bytes",startup_reserve}, {"budget_mb",m.budget_mb},
        {"dense_tensor_bytes",p.dense_tensor_bytes}, {"expert_layer_bytes",layer_bytes},
        {"expert_layers",40}, {"expert_count",256}, {"trained_top_k",8},
        {"slot_bytes",slot_bytes}, {"bank_bytes",bank_bytes}, {"bank",m.bank},
        {"batch",m.batch}, {"ubatch",m.ubatch}, {"prefill_banks",m.prefill_banks},
        {"cache_slots",m.cache_slots}, {"prefetch_slots",m.prefetch}, {"total_slots",m.total_slots},
        {"fixed_bytes",m.fixed_bytes}, {"pool_bytes",m.pool_bytes}, {"estimated_bytes",m.estimated_bytes},
        {"decode_estimated_bytes",m.decode_estimated_bytes}, {"dynamic_window",true},
        {"phase_reuse",false}, {"chunk_paging",false}, {"low_ram_slimming",p.low_ram_slimming},
        {"kv_paged",true}, {"kv_page_size",p.kv.page_size}, {"kv_init_pages",p.kv.init_pages},
        {"kv_type","f16"}, {"kv_flash_offload",false}, {"pressure_enabled",true},
        {"pressure_low_mib",2500}, {"pressure_high_mib",3800}, {"pressure_need_mib",600},
        {"pressure_cooldown_ms",500}, {"mmproj_enabled",false}, {"draft_enabled",false},
        {"estimate_is_peak_memory_proof",false}
    };
}
} // namespace hepta_mobi::adaptive
