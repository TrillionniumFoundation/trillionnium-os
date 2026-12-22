#include "controller-runtime.h"
#include "adaptive-plan.h"
#include "gguf.h"
#include <cstdio>
#include <fstream>

#include "chat.h"
#include "common.h"
#include "ggml-backend.h"
#include "llama.h"
#include "server-context.h"

#include <atomic>
#include <chrono>
#include <cmath>
#include <cstdlib>
#include <limits>
#include <mutex>
#include <stdexcept>
#include <thread>
#include <unistd.h>

namespace hepta_mobi {
namespace {
using Clock = std::chrono::steady_clock;
constexpr size_t output_limit = 128 * 1024;

void set_environment(const char * name, const char * value) {
    if (setenv(name, value, 1) != 0) throw std::runtime_error("failed to set isolated runtime configuration");
}

void absolute_path(const std::string & value) {
    if (value.empty() || value[0] != '/' || value.find('\0') != std::string::npos || value.find("/../") != std::string::npos)
        throw std::invalid_argument("model/runtime path must be an admitted absolute path");
}
void clear_inherited_tuning() {
    std::vector<std::string> names;
    for (char ** entry = environ; entry && *entry; ++entry) {
        const std::string item(*entry);
        const auto equal = item.find('=');
        const auto name = item.substr(0, equal);
        if (name.rfind("LLAMA_", 0) == 0 || name.rfind("GGML_", 0) == 0 || name.rfind("GENIEX_", 0) == 0)
            names.push_back(name);
    }
    for (const auto & name : names)
        if (unsetenv(name.c_str()) != 0) throw std::runtime_error("cannot clear inherited runtime tuning");
}

adaptive::KernelMemory fresh_kernel_memory() {
    std::ifstream input("/proc/meminfo", std::ios::binary);
    if (!input.good()) throw std::runtime_error("fresh kernel memory evidence unavailable");
    std::array<char, 65537> buffer{};
    input.read(buffer.data(), buffer.size());
    const auto size = input.gcount();
    if (size <= 0 || size > 65536 || (!input.eof() && !input.good()))
        throw std::runtime_error("fresh kernel memory evidence exceeds its bound");
    return adaptive::parse_kernel_memory(std::string(buffer.data(), size_t(size)));
}
int64_t admitted_resident_dense_bytes(const std::string & path) {
    const gguf_init_params params{true, nullptr};
    std::unique_ptr<gguf_context, decltype(&gguf_free)> g(
        gguf_init_from_file(path.c_str(), params), &gguf_free);
    if (!g) throw std::runtime_error("admitted GGUF metadata unavailable");
    const auto arch = gguf_find_key(g.get(), "general.architecture");
    if (arch < 0 || gguf_get_kv_type(g.get(), arch) != GGUF_TYPE_STRING ||
        std::string(gguf_get_val_str(g.get(), arch)) != "qwen35moe")
        throw std::runtime_error("admitted GGUF architecture differs");
    const auto blocks = gguf_find_key(g.get(), "qwen35moe.block_count");
    const auto nextn = gguf_find_key(g.get(), "qwen35moe.nextn_predict_layers");
    if (blocks < 0 || gguf_get_kv_type(g.get(), blocks) != GGUF_TYPE_UINT32 ||
        (nextn >= 0 && gguf_get_kv_type(g.get(), nextn) != GGUF_TYPE_UINT32))
        throw std::runtime_error("admitted GGUF layer metadata differs");
    const uint32_t all = gguf_get_val_u32(g.get(), blocks);
    const uint32_t unused = nextn >= 0 ? gguf_get_val_u32(g.get(), nextn) : 0;
    if (all < unused || all - unused != 40 || unused > 1)
        throw std::runtime_error("admitted GGUF active layer count differs");
    int64_t total = 0;
    const auto count = gguf_get_n_tensors(g.get());
    if (count < 1 || count > 10000) throw std::runtime_error("admitted GGUF tensor count differs");
    for (int64_t index = 0; index < count; ++index) {
        const auto * name = gguf_get_tensor_name(g.get(), index);
        if (!moe_should_count_resident_dense_tensor(name, true, 40)) continue;
        const auto bytes = gguf_get_tensor_size(g.get(), index);
        if (bytes > uint64_t(adaptive::main_gguf_bytes - total))
            throw std::runtime_error("GGUF resident tensor size exceeds the admitted file");
        total += int64_t(bytes);
    }
    if (total <= 0) throw std::runtime_error("empty resident tensor probe");
    return total;
}
void numeric_environment(const char * name, int value) {
    set_environment(name, std::to_string(value).c_str());
}
} // namespace

struct ControllerRuntime::Impl {
    RequestGate gate;
    const Options options;
    common_params params;
    std::unique_ptr<server_context> server;
    common_chat_templates_ptr templates;
    const llama_vocab * vocab = nullptr;
    std::thread worker;
    std::mutex owner_mutex;
    std::mutex error_mutex;
    std::string worker_error;
    std::atomic<bool> cancel{false};
    std::atomic<bool> worker_exited{false};
    bool terminal = false;
    int32_t actual_context_tokens = 0;
    adaptive::Plan plan;
    std::string memory_plan_original;
    static thread_local Impl * pressure_owner;
    Clock::time_point pressure_at{};
    static void pressure_step(llama_context * context) {
        Impl * const self = pressure_owner;
        if (!self || self->cancel.load()) return;
        if (!context || context != self->server->get_llama_context())
            throw std::runtime_error("foreign context reached the task pressure hook");
        const auto now = Clock::now();
        if (self->pressure_at.time_since_epoch().count() &&
            now - self->pressure_at < std::chrono::milliseconds(500)) return;
        self->pressure_at = now;
        // Called only by the original server owner, never from the control reader.
        const auto delta = llama_moe_pressure_step(context, 2500, 3800, 600, 500);
        if (delta) std::fprintf(stderr,
            "HEPTA_MOBI0510_PRESSURE delta_bytes=%lld cache_slots=%d window_bytes=%llu\n",
            (long long) delta, llama_moe_window_width(context),
            (unsigned long long) llama_moe_window_bytes(context));
    }

    explicit Impl(const Options & value)
        : gate(value.task_id, value.worker_generation, value.display_id, value.display_lease_sha256), options(value) {}

    void stop() {
        terminal = true;
        gate.close();
        cancel.store(true);
        if (server) { server->set_moe_pressure_owner_cb(nullptr); server->terminate(); }
        if (worker.joinable()) worker.join();
        templates.reset();
        vocab = nullptr;
        server.reset();
    }

    ~Impl() { stop(); }

    void check_worker() {
        if (worker_exited.load()) {
            std::lock_guard<std::mutex> lock(error_mutex);
            throw std::runtime_error(worker_error.empty() ? "inference loop ended" : worker_error);
        }
    }
};
thread_local ControllerRuntime::Impl * ControllerRuntime::Impl::pressure_owner = nullptr;

ControllerRuntime::ControllerRuntime(const Options & options) : impl_(new Impl(options)) {
    if (options.expected_app_uid < 10000 || getuid() != options.expected_app_uid)
        throw std::invalid_argument("controller must execute under the admitted Android App UID");
    if (sysconf(_SC_PAGESIZE) != 4096)
        throw std::runtime_error("native0510 candidate requires a fresh 4 KiB page target");
    absolute_path(options.resident_gguf);
    absolute_path(options.experts_manifest);
    absolute_path(options.runtime_directory);
    if (options.context_tokens != 8192)
        throw std::invalid_argument("unreviewed context configuration");

    // Process-global backend and expert settings require a dedicated process.
    // This path never reads runtime.json and never enables vision or a draft.
    clear_inherited_tuning();
    set_environment("ADSP_LIBRARY_PATH", options.runtime_directory.c_str());
    set_environment("GGML_HEXAGON_OPPOLL", "1");
    set_environment("GGML_HEXAGON_MBUF", "256M,512M,4G");
    set_environment("GGML_HEXAGON_PROFILE", "0");
    set_environment("LLAMA_PROFILE_TARGET", "0");
    set_environment("LLAMA_MOE_IO_POOL", "1");
    set_environment("LLAMA_MOE_HTP_PACKED_DIR", options.experts_manifest.c_str());
    set_environment("LLAMA_MOE_IO_THREADS", "8");
    set_environment("GGML_HEXAGON_DEVICES", "2");
    // BEGIN PINNED LINKED BACKEND ADMISSION
    // The pinned release libraries provide linked CPU/HTP registries, not the
    // dynamic-plugin ggml_backend_init entry point. The worker already holds
    // and hashes their version-isolated DT_NEEDED dependencies. Do not scan
    // the APK directory or register the same backend a second time.
    auto cpu = ggml_backend_reg_by_name("CPU");
    auto htp = ggml_backend_reg_by_name("HTP");
    if (!cpu || !htp || cpu == htp || ggml_backend_reg_dev_count(cpu) != 1 ||
        ggml_backend_reg_dev_count(htp) != 2)
        throw std::runtime_error("fixed linked CPU/HTP registries are required");
    auto cpu_device = ggml_backend_reg_dev_get(cpu, 0);
    if (!cpu_device || ggml_backend_dev_type(cpu_device) != GGML_BACKEND_DEVICE_TYPE_CPU ||
        ggml_backend_dev_backend_reg(cpu_device) != cpu)
        throw std::runtime_error("fixed linked CPU registry device differs");
    auto htp0 = ggml_backend_dev_by_name("HTP0");
    auto htp1 = ggml_backend_dev_by_name("HTP1");
    if (!htp0 || !htp1 || htp0 == htp1 ||
        ggml_backend_dev_backend_reg(htp0) != htp ||
        ggml_backend_dev_backend_reg(htp1) != htp ||
        ggml_backend_reg_dev_get(htp, 0) != htp0 ||
        ggml_backend_reg_dev_get(htp, 1) != htp1)
        throw std::runtime_error("both pinned 8 Elite HTP logical sessions are required; no CPU fallback");
    // END PINNED LINKED BACKEND ADMISSION
    // Use the official pure planner after exact model pins and real HTP admission.
    using arch_fn = int (*)(ggml_backend_reg_t);
    using dma64_fn = bool (*)(ggml_backend_reg_t);
    const auto get_arch = reinterpret_cast<arch_fn>(
        ggml_backend_reg_get_proc_address(htp, "ggml_backend_hexagon_get_arch"));
    const auto has_dma64 = reinterpret_cast<dma64_fn>(
        ggml_backend_reg_get_proc_address(htp, "ggml_backend_hexagon_has_dma64"));
    if (!get_arch || !has_dma64) throw std::runtime_error("required HTP capability query unavailable");
    adaptive::require_mini47_manifest(options.expert_layout_json);
    impl_->plan = adaptive::resolve(fresh_kernel_memory(),
        admitted_resident_dense_bytes(options.resident_gguf),
        get_arch(htp), has_dma64(htp), htp0, htp1);
    const auto & plan = impl_->plan.memory;
    numeric_environment("LLAMA_MOE_DECODE_WINDOW", plan.cache_slots);
    set_environment("LLAMA_MOE_DYNAMIC_WINDOW", "1");
    set_environment("LLAMA_MOE_PHASE_REUSE", "0");
    set_environment("LLAMA_MOE_CHUNK_PAGING", "0");
    // The 8192-token text candidate does not write Flash KV scratch files.
    set_environment("LLAMA_KV_FIRST_PRESSURE", "0");
    set_environment("LLAMA_KV_STREAMING", "0");
    set_environment("LLAMA_MOE_LOOKAHEAD_PREFETCH", plan.prefetch ? "1" : "0");
    numeric_environment("LLAMA_MOE_LOOKAHEAD_PREFETCH_DEPTH", plan.prefetch);
    numeric_environment("LLAMA_MOE_PREFETCH_READ", plan.prefetch);
    set_environment("LLAMA_MOE_LOOKAHEAD_HORIZON", "2");
    set_environment("LLAMA_MOE_PREFETCH_QUEUE", "4");
    set_environment("LLAMA_MOE_PREFETCH_WORKERS", "2");
    set_environment("LLAMA_MOE_WINDOW_MAX_ROWS", "1");
    set_environment("LLAMA_MOE_PREFETCH_MAX_ROWS", "1");
    set_environment("LLAMA_MOE_PREFETCH_UNIFIED", "1");
    set_environment("LLAMA_MOE_MATMUL_SPLIT", "0");
    set_environment("LLAMA_MOE_EXPERT_IO_BUDGET", "0");
    set_environment("LLAMA_MOE_PREFETCH_H1_FRONT", "0");
    set_environment("LLAMA_MOE_EXPERT_READY", "1");
    set_environment("LLAMA_MOE_PREFETCH_REFRESH", plan.prefetch ? "1" : "0");
    numeric_environment("LLAMA_MOE_PREFILL_BANKS", plan.prefill_banks);
    set_environment("LLAMA_MOE_LAYER_WINDOWS", "");
    set_environment("LLAMA_MOE_PREWARM", "");
    auto & p = impl_->params;
    p.model.path = options.resident_gguf;
    p.moe_experts = options.experts_manifest;
    p.moe_slot_bank = plan.bank;
    p.n_ctx = options.context_tokens;
    p.n_batch = plan.batch;
    p.n_ubatch = plan.ubatch;
    p.cache_type_k = p.cache_type_v = GGML_TYPE_F16;
    p.kv_paged = impl_->plan.kv.enabled;
    p.kv_paged_explicit = true;
    p.kv_page_size = impl_->plan.kv.page_size;
    p.kv_paged_init_pages = impl_->plan.kv.init_pages;
    p.prefill_short_batch = 0;
    p.n_ctx_checkpoints = 0;
    // The pinned server uses 0 to disable its global prompt RAM cache.
    // Per-request cache_prompt=false alone does not disable that cache.
    p.cache_ram_mib = 0;
    p.n_parallel = 1;
    p.n_gpu_layers = 99;
    p.devices = {htp0, htp1, nullptr};
    p.split_mode = LLAMA_SPLIT_MODE_LAYER;
    p.tensor_split[0] = p.tensor_split[1] = 1.0f;
    p.cpuparams.n_threads = p.cpuparams_batch.n_threads = 4;
    p.fit_params = false;
    p.warmup = false;
    p.ctx_shift = false;
    p.enable_reasoning = 0;
    p.speculative.types.clear();
    p.speculative.draft.mparams.path.clear();
    p.mmproj.path.clear();
    p.sampling.temp = 0.0f;
    p.sampling.top_k = 1;
    p.sampling.top_p = 1.0f;
    p.sampling.min_p = 0.0f;
    p.sampling.penalty_repeat = 1.0f;
    p.sampling.seed = 42;
    p.sampling.no_perf = false;

    impl_->server.reset(new server_context);
    if (!impl_->server->load_model(p)) throw std::runtime_error("MobiInfer load failed; no automatic retry");
    auto * context = impl_->server->get_llama_context();
    if (!context) throw std::runtime_error("loaded runtime has no context");
    if (llama_get_moe_lookahead_prefetch_depth(context) != plan.prefetch ||
        llama_moe_window_width(context) != plan.cache_slots ||
        llama_n_batch(context) != uint32_t(plan.batch) || llama_n_ubatch(context) != uint32_t(plan.ubatch) ||
        llama_moe_window_bytes(context) == 0)
        throw std::runtime_error("adaptive plan was not applied exactly; no fallback");
    std::fprintf(stderr, "HEPTA_MOBI0510_PLAN cache_slots=%d prefetch_slots=%d window_bytes=%llu\n",
        plan.cache_slots, plan.prefetch, (unsigned long long) llama_moe_window_bytes(context));
    const auto * model = llama_get_model(context);
    char architecture[64] = {};
    const auto arch_size = llama_model_meta_val_str(model, "general.architecture", architecture, sizeof(architecture));
    if (arch_size <= 0 || arch_size >= static_cast<int>(sizeof(architecture)) || std::string(architecture) != "qwen35moe")
        throw std::runtime_error("experimental controller admits only the fixed Qwen3.5-MoE-family bundle");
    char expert_count[16] = {};
    const auto expert_size = llama_model_meta_val_str(model, "qwen35moe.expert_used_count", expert_count, sizeof(expert_count));
    if (expert_size != 1 || std::string(expert_count) != "8")
        throw std::runtime_error("controller requires the trained top-8; expert pruning is not admitted");
    char routed_experts[16] = {};
    const auto routed_size = llama_model_meta_val_str(model, "qwen35moe.expert_count", routed_experts, sizeof(routed_experts));
    if (routed_size != 3 || std::string(routed_experts) != "256")
        throw std::runtime_error("wide prefill requires the complete fixed 256-expert layer capacity");
    impl_->vocab = llama_model_get_vocab(model);
    impl_->templates = common_chat_templates_init(model, "");
    impl_->actual_context_tokens = impl_->server->get_meta().slot_n_ctx;
    if (impl_->actual_context_tokens != options.context_tokens)
        throw std::runtime_error("runtime changed the requested context allocation");
    impl_->memory_plan_original = adaptive::json(impl_->plan).dump() + "\n";
    impl_->server->set_moe_pressure_owner_cb(&Impl::pressure_step);
    Impl * const self = impl_.get();
    impl_->worker = std::thread([self] {
        Impl::pressure_owner = self;
        try { self->server->start_loop(); }
        catch (const std::exception & error) {
            std::lock_guard<std::mutex> lock(self->error_mutex);
            self->worker_error = error.what();
        } catch (...) {
            std::lock_guard<std::mutex> lock(self->error_mutex);
            self->worker_error = "unknown native inference failure";
        }
        Impl::pressure_owner = nullptr;
        self->worker_exited.store(true);
    });
}

ControllerRuntime::~ControllerRuntime() = default;

std::string ControllerRuntime::memory_plan_json() const {
    if (impl_->memory_plan_original.empty()) throw std::runtime_error("memory plan not admitted");
    return impl_->memory_plan_original;
}

bool ControllerRuntime::cancel_owned(const std::string & task, const std::string & generation) noexcept {
    if (!impl_->gate.owns(task, generation)) return false;
    impl_->cancel.store(true);
    return true;
}

Result ControllerRuntime::generate(const Request & request, const std::function<void(int64_t)> & first_token) {
    std::unique_lock<std::mutex> owner(impl_->owner_mutex, std::try_to_lock);
    if (!owner.owns_lock()) throw std::runtime_error("another request owns this native session");
    if (impl_->terminal) throw std::runtime_error("session is terminal");
    const auto started = Clock::now();
    if (request.timeout_ms < 1 || request.timeout_ms > 600000)
        throw std::invalid_argument("invalid request deadline");
    const auto deadline = started + std::chrono::milliseconds(request.timeout_ms);
    auto should_stop = [&] { return impl_->cancel.load() || impl_->worker_exited.load() || Clock::now() >= deadline; };
    std::unique_ptr<server_response_reader> reader;
    try {
        if (should_stop()) throw std::runtime_error("request cancelled or expired before generation");
        if (request.system.empty() || request.prompt.empty() || request.observation_grammar.empty() ||
            request.system.size() > 128 * 1024 || request.prompt.size() > 256 * 1024 || request.observation_grammar.size() > 256 * 1024 ||
            request.system.find('\0') != std::string::npos || request.prompt.find('\0') != std::string::npos ||
            request.observation_grammar.find('\0') != std::string::npos)
            throw std::invalid_argument("missing or oversized controller input");
        common_chat_templates_inputs inputs;
        common_chat_msg system, user;
        system.role = "system"; system.content = request.system;
        user.role = "user"; user.content = request.prompt;
        inputs.messages = {system, user};
        inputs.use_jinja = true;
        inputs.add_generation_prompt = true;
        inputs.enable_thinking = false;
        inputs.force_pure_content = true;
        inputs.reasoning_format = COMMON_REASONING_FORMAT_NONE;
        // Hepta supplies observation GBNF below; no XML/tool-call template grammar.
        const auto formatted = common_chat_templates_apply(impl_->templates.get(), inputs);
        const auto tokens = common_tokenize(impl_->vocab, formatted.prompt, true, true);
        impl_->gate.admit(request.binding, tokens.size(), request.max_tokens, impl_->actual_context_tokens);
        if (should_stop()) throw std::runtime_error("request cancelled or expired before dispatch");
        Result result;
        result.binding = request.binding;
        result.formatted_prompt = formatted.prompt;
        result.input_ids.assign(tokens.begin(), tokens.end());
        reader.reset(new server_response_reader(impl_->server->get_response_reader()));
        reader->polling_interval_seconds = 1;
        server_task task(SERVER_TASK_TYPE_COMPLETION);
        task.id = reader->get_new_id();
        task.cli = false;
        task.tokens = server_tokens(tokens, false);
        task.params.n_predict = request.max_tokens;
        task.params.stream = true;
        task.params.cache_prompt = false;
        task.params.n_cache_reuse = 0;
        task.params.timings_per_token = true;
        task.params.sampling = impl_->params.sampling;
        task.params.sampling.grammar = common_grammar(COMMON_GRAMMAR_TYPE_USER, request.observation_grammar);
        task.params.sampling.grammar_lazy = false;
        task.params.sampling.grammar_triggers.clear();
        task.params.sampling.generation_prompt.clear();
        task.params.speculative.types.clear();
        // Content-only parser: raw output returns to Hepta's strict DecisionParser.
        task.params.chat_parser_params.format = COMMON_CHAT_FORMAT_CONTENT_ONLY;
        reader->post_task(std::move(task));
        while (reader->has_next()) {
            if (should_stop()) throw std::runtime_error("request cancelled, expired or native loop failed");
            auto response = reader->next(should_stop);
            if (should_stop() || !response) throw std::runtime_error("request cancelled, expired or native loop failed");
            if (response->is_error()) throw std::runtime_error("MobiInfer request failed; no automatic retry");
            if (auto * partial = dynamic_cast<server_task_result_cmpl_partial *>(response.get())) {
                if (partial->content.size() > output_limit - result.raw_text.size()) throw std::length_error("controller output limit");
                if (!partial->content.empty() && result.first_nonempty_token_ms < 0) {
                    result.first_nonempty_token_ms = std::chrono::duration_cast<std::chrono::milliseconds>(Clock::now() - started).count();
                    if (first_token) first_token(result.first_nonempty_token_ms);
                }
                result.raw_text += partial->content;
            } else if (auto * final = dynamic_cast<server_task_result_cmpl_final *>(response.get())) {
                if (final->truncated || final->stop != STOP_TYPE_EOS || final->n_prompt_tokens != static_cast<int32_t>(tokens.size()) ||
                    final->n_prompt_tokens_cache != 0 || final->timings.prompt_n != static_cast<int32_t>(tokens.size()) ||
                    final->n_decoded < 1 || final->n_decoded > request.max_tokens ||
                    !std::isfinite(final->timings.prompt_ms) || final->timings.prompt_ms < 0 ||
                    !std::isfinite(final->timings.predicted_ms) || final->timings.predicted_ms < 0 ||
                    !final->content.empty() || result.raw_text.empty() || result.first_nonempty_token_ms < 0)
                    throw std::runtime_error("incomplete, truncated, cached or mismatched controller generation");
                result.generated_tokens = final->n_decoded;
                result.prompt_tokens_evaluated = final->timings.prompt_n;
                result.prompt_ms = final->timings.prompt_ms;
                result.decode_ms = final->timings.predicted_ms;
                if (should_stop()) throw std::runtime_error("cancelled result is not committable");
                result.inference_complete = true;
                reader.reset();
                return result;
            } else {
                throw std::runtime_error("unexpected response type");
            }
        }
        throw std::runtime_error("generation ended without a final EOS result");
    } catch (...) {
        // Reader destruction sends cancellation before terminate/join. Joining
        // is essential: posting a cancel alone is not proof that HTP/I/O ended.
        reader.reset();
        impl_->stop();
        throw;
    }
}

} // namespace hepta_mobi
