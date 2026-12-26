#include "controller-runtime.h"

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
} // namespace

struct ControllerRuntime::Impl {
    RequestGate gate;
    const Options options;
    common_params params;
    std::unique_ptr<server_context> server;
    common_chat_templates_ptr templates;
    const llama_vocab * vocab = nullptr;
    std::map<std::string,int32_t> control_ids;
    std::thread worker;
    std::mutex owner_mutex;
    std::mutex error_mutex;
    std::string worker_error;
    std::atomic<bool> cancel{false};
    std::atomic<bool> worker_exited{false};
    bool terminal = false;
    int32_t actual_context_tokens = 0;

    explicit Impl(const Options & value)
        : gate(value.task_id, value.worker_generation, value.display_id, value.display_lease_sha256), options(value) {}

    void stop() {
        terminal = true;
        gate.close();
        if (server) server->terminate();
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

ControllerRuntime::ControllerRuntime(const Options & options) : impl_(new Impl(options)) {
    if (options.expected_app_uid < 10000 || getuid() != options.expected_app_uid)
        throw std::invalid_argument("controller must execute under the admitted Android App UID");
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
    set_environment("LLAMA_MOE_DECODE_WINDOW", "8");
    // Isolated LES candidate: W8/P4/H2, single-token decode, no draft.
    // Refresh admission in the pinned engine requires a real Ready window.
    set_environment("LLAMA_MOE_LOOKAHEAD_PREFETCH", "1");
    set_environment("LLAMA_MOE_LOOKAHEAD_PREFETCH_DEPTH", "4");
    set_environment("LLAMA_MOE_PREFETCH_READ", "4");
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
    set_environment("LLAMA_MOE_PREFETCH_REFRESH", "1");
    // The fixed 256-expert bank admits a complete layer union for wide prefill.
    // Phase reuse overlaps it with the unchanged top-8 decode windows; on the
    // pinned 21/19 HTP layer split the tiled bank grows by 288 MiB. Compute
    // buffers remain separately measured, with the original live memory floor.
    set_environment("LLAMA_MOE_PHASE_REUSE", "1");
    set_environment("LLAMA_MOE_LAYER_WINDOWS", "");
    set_environment("LLAMA_MOE_PREWARM", "");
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
    auto & p = impl_->params;
    p.model.path = options.resident_gguf;
    p.moe_experts = options.experts_manifest;
    p.moe_slot_bank = 256;
    p.n_ctx = options.context_tokens;
    p.n_batch = 512;
    p.n_ubatch = 128;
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
    if (llama_get_moe_lookahead_prefetch_depth(context) != 4)
        throw std::runtime_error("LES candidate requires effective prefetch depth 4; no fallback");
    const auto * model = llama_get_model(context);
    char architecture[64] = {};
    const auto arch_size = llama_model_meta_val_str(model, "general.architecture", architecture, sizeof(architecture));
    if (arch_size <= 0 || arch_size >= static_cast<int>(sizeof(architecture)) || std::string(architecture) != "qwen4exp")
        throw std::runtime_error("Qwen4 controller admits only the fixed Compact-v2 qwen4exp bundle");
    char expert_count[16] = {};
    const auto expert_size = llama_model_meta_val_str(model, "qwen4exp.expert_used_count", expert_count, sizeof(expert_count));
    if (expert_size != 1 || std::string(expert_count) != "8")
        throw std::runtime_error("controller requires the trained top-8; expert pruning is not admitted");
    char routed_experts[16] = {};
    const auto routed_size = llama_model_meta_val_str(model, "qwen4exp.expert_count", routed_experts, sizeof(routed_experts));
    if (routed_size != 3 || std::string(routed_experts) != "256")
        throw std::runtime_error("wide prefill requires the complete fixed 256-expert layer capacity");
    impl_->vocab = llama_model_get_vocab(model);
    // These IDs come from the loaded, fully SHA-pinned Qwen4 vocabulary.
    // No Qwen3.5 or historical JNI token constants are accepted.
    for(const auto &name:hepta_qwen4::controls){
        const auto ids=common_tokenize(impl_->vocab,name,false,true);
        if(ids.size()!=1||ids[0]<0||llama_token_to_piece(impl_->vocab,ids[0],nullptr,0,0,true)==0)
            throw std::runtime_error("actual Qwen4 vocabulary has no unique protocol token");
        const auto piece=common_token_to_piece(impl_->vocab,ids[0],true);
        if(piece!=name||(llama_vocab_get_attr(impl_->vocab,ids[0])&LLAMA_TOKEN_ATTR_CONTROL)==0)
            throw std::runtime_error("actual Qwen4 protocol token identity differs");
        impl_->control_ids.emplace(name,ids[0]);
    }
    impl_->templates = common_chat_templates_init(model, "");
    impl_->actual_context_tokens = impl_->server->get_meta().slot_n_ctx;
    if (impl_->actual_context_tokens != options.context_tokens)
        throw std::runtime_error("runtime changed the requested context allocation");
    Impl * const self = impl_.get();
    impl_->worker = std::thread([self] {
        try { self->server->start_loop(); }
        catch (const std::exception & error) {
            std::lock_guard<std::mutex> lock(self->error_mutex);
            self->worker_error = error.what();
        } catch (...) {
            std::lock_guard<std::mutex> lock(self->error_mutex);
            self->worker_error = "unknown native inference failure";
        }
        self->worker_exited.store(true);
    });
}

ControllerRuntime::~ControllerRuntime() = default;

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
        const auto dialogue=hepta_qwen4::parse(request.tool_dialogue,request.tool_binding,
                request.prompt,request.system,request.controller_grammar,request.observation_grammar,request.hash);
        inputs.messages=common_chat_msgs_parse_oaicompat(dialogue.messages);
        inputs.tools=common_chat_tools_parse_oaicompat(dialogue.tools);
        inputs.parallel_tool_calls=false;
        inputs.use_jinja = true;
        inputs.add_generation_prompt = true;
        inputs.enable_thinking = false;
        inputs.force_pure_content = true;
        inputs.reasoning_format = COMMON_REASONING_FORMAT_NONE;
        // The actual GGUF template renders tools and the real accepted history.
        // Controller GBNF remains the sampler policy; ordinary data never parses special tags.
        const auto formatted = common_chat_templates_apply(impl_->templates.get(), inputs);
        const auto segments=hepta_qwen4::render(dialogue);
        hepta_qwen4::require_sdk_match(segments,formatted.prompt);
        const auto tokenize=[&](const std::string&text,bool special){return common_tokenize(impl_->vocab,text,false,special);};
        const auto tokens=hepta_qwen4::tokenize_segments(segments,impl_->control_ids,tokenize);
        impl_->gate.admit(request.binding, tokens.size(), request.max_tokens, impl_->actual_context_tokens);
        if (should_stop()) throw std::runtime_error("request cancelled or expired before dispatch");
        Result result;
        result.binding = request.binding;
        result.formatted_prompt = formatted.prompt;
        result.input_ids.assign(tokens.begin(), tokens.end());
        result.segments=hepta_qwen4::J::array();
        size_t input_offset=0;
        for(const auto &segment:segments){const auto ids=tokenize(segment.text,segment.special);
            result.segments.push_back({{"tag",segment.tag},{"text",segment.text},{"parse_special",segment.special},
                {"utf8_bytes",segment.text.size()},{"sha256",request.hash(segment.text)},
                {"input_offset",input_offset},{"input_count",ids.size()}});input_offset+=ids.size();}
        if(input_offset!=tokens.size())throw std::runtime_error("segmented input token length changed");
        hepta_qwen4::J eog=hepta_qwen4::J::array();
        for(int32_t id=0;id<llama_vocab_n_tokens(impl_->vocab);++id)if(llama_vocab_is_eog(impl_->vocab,id))eog.push_back(id);
        if(eog.empty()||eog.size()>32)throw std::runtime_error("bounded actual Qwen4 EOS vocabulary required");
        result.tokenizer_evidence={{"schema","hepta.qwen4.segmented-tokenization.v1"},
            {"control_token_ids",impl_->control_ids},{"eog_token_ids",eog},{"token_id_source","actual_loaded_fully_pinned_GGUF_vocabulary"},
            {"vocab_size",llama_vocab_n_tokens(impl_->vocab)},{"add_special",false},
            {"ordinary_data_parse_special",false},{"sdk_formatted_bytes_equal",true},
            {"input_tokens",tokens.size()},{"truncated",false}};
        result.sdk_grammar={{"schema","hepta.qwen4-sdk-tool-grammar.v1"},
            {"chat_format",static_cast<int>(formatted.format)},{"grammar",formatted.grammar},
            {"generation_prompt",formatted.generation_prompt},{"lazy",formatted.grammar_lazy},
            {"preserved_tokens",formatted.preserved_tokens},{"force_pure_content",true}};
        result.tools_evidence={{"schema","hepta.qwen4-tools.native-template.v1"},
            {"task_id",request.tool_binding.task},{"observation_id",request.tool_binding.observation},
            {"owner_sha256",request.tool_binding.owner_sha},{"target_sha256",request.tool_binding.target},
            {"background_generation",request.tool_binding.generation},
            {"controller_grammar_sha256",request.tool_binding.controller_grammar_sha},
            {"transport_grammar_sha256",request.tool_binding.transport_grammar_sha},
            {"tools_json_sha256",request.hash(dialogue.tools_text)},
            {"history_entries",dialogue.history.size()},{"history_omitted",dialogue.omitted},
            {"message_count",dialogue.messages.size()},{"assistant_tool_call_count",dialogue.history.size()},
            {"tool_result_count",dialogue.history.size()},{"enable_thinking",false},{"parallel_tool_calls",false},
            {"generation_prefix_verified",true},{"sampler_grammar_source","controller_xml_gbnf"},
            {"segmented_tokenization",true},{"ordinary_data_parse_special",false}};
        std::vector<hepta_qwen4::TokenEvent> generated_events;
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
        task.params.return_tokens = true;
        task.params.sampling = impl_->params.sampling;
        task.params.sampling.preserved_tokens.insert(impl_->control_ids.at("<tool_call>"));
        task.params.sampling.preserved_tokens.insert(impl_->control_ids.at("</tool_call>"));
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
                if(partial->tokens.size()!=1||partial->n_decoded<1)
                    throw std::runtime_error("actual sampled token event missing");
                generated_events.push_back({partial->n_decoded,partial->tokens[0]});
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
                hepta_qwen4::validate_control_events(result.raw_text,generated_events,final->n_decoded,impl_->control_ids,
                    [&](int32_t id){return llama_vocab_is_eog(impl_->vocab,id);},
                    [&](int32_t id){return (llama_vocab_get_attr(impl_->vocab,id)&LLAMA_TOKEN_ATTR_CONTROL)!=0;});
                result.normalized_action=result.raw_text.substr(std::char_traits<char>::length(hepta_qwen4::open),
                    result.raw_text.size()-std::char_traits<char>::length(hepta_qwen4::open)-std::char_traits<char>::length(hepta_qwen4::close));
                hepta_qwen4::J events=hepta_qwen4::J::array();
                for(const auto &event:generated_events)events.push_back({{"decoded_index",event.decoded},{"token_id",event.id}});
                result.generated_token_events={{"schema","hepta.qwen4.generated-token-events.v1"},
                    {"events",events},{"total_generated_tokens",final->n_decoded},{"control_tokens_verified",true},
                    {"complete_token_sequence",false},{"may_omit_incomplete_utf8_tokens",true}};
                result.tools_evidence["generated_control_tokens_verified"]=true;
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
