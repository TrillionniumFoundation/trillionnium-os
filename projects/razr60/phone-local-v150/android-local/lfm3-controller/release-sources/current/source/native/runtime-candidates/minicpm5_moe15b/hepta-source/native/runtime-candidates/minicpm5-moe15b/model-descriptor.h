#pragma once
#include <cstdint>
#include <stdexcept>
#include <string>

// Independent, not registered in the current APK. This identity is not the
// existing MINICPM5 dense2B profile or the MiniCPM4.7 35B worker.
namespace hepta_mini5 {
inline constexpr const char * model_id = "minicpm5-moe15b-q3k-compact-r1";
inline constexpr const char * model_arch = "minicpm5_moe";
inline constexpr const char * source_commit = "750fcc23fda34a689eb69e36a123370c0b17b5d2";
inline constexpr const char * model_revision = "002278bc16840280ee9771cb790879dc72adbcff";
inline constexpr const char * manifest_sha256 = "eb5663e3e414b495edfbe570f3fff7969f4da447d4ec62403a85a8e40e22e839";
inline constexpr const char * base_sha256 = "e92a5cdc9b483e4e1d87225f6facbacb1c66822973acdfd1c6a966d4dd6970be";
inline constexpr const char * plan_schema = "hepta.minicpm5-moe15b.static-memory-plan.v1";
inline constexpr const char * worker_name = "libhepta_minicpm5_moe15b_runner.so";
inline constexpr const char * worker_argument = "--hepta-minicpm5-moe15b-task-v1";
inline constexpr const char * control_schema = "hepta.minicpm5-moe15b.control.v1";
inline constexpr const char * request_schema = "hepta.minicpm5-moe15b.request.v1";
inline constexpr const char * terminal_schema = "hepta.minicpm5-moe15b.task-terminal.v1";
inline constexpr const char * model_directory = "minicpm5-moe15b-q3k-compact";
inline constexpr int64_t base_file_bytes = 986587680LL;
inline constexpr int64_t resident_dense_bytes = 981443456LL;
inline constexpr int64_t expert_layer_bytes = 216268800LL;
inline constexpr int64_t expert_bytes = 450560LL;
inline constexpr int64_t model_required_bytes = 6825993673LL;
inline constexpr int64_t manifest_bytes = 148393LL;
inline constexpr int context_tokens = 8192; // Deliberate runtime candidate, not the trained 524288 limit.
inline constexpr int attention_layers = 28, routed_layers = 27;
inline constexpr int expert_count = 160, trained_top_k = 16;
inline constexpr bool worker_artifact_bound = false;
inline void need(bool ok, const char * why) { if (!ok) throw std::invalid_argument(why); }
inline void require_registered_runtime() {
    // A new independently built worker, all29 full-file SHA checks, installed
    // native identity, and runtime geometry must be bound before registration.
    throw std::logic_error("MiniCPM5 MoE15B candidate has no qualified installed worker or complete model bundle");
}
}
