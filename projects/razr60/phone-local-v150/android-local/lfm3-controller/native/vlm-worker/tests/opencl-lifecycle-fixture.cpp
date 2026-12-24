// Host doubles execute the actual Resources destructor and initialization block.
// Model allocation deliberately requires a context before mtmd acquires its own
// backend reference, matching the pinned SDK. No GPU or model is executed here.
#include "mtmd.h"
#include "ggml-backend.h"
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <map>
#include <stdexcept>
#include <string>
#include <vector>

struct ggml_backend_device { unsigned references = 0; };
struct ggml_backend { ggml_backend_device *device; };
struct ggml_backend_buffer_type { ggml_backend_device *device; };
struct mtmd_context { bool supports_vision = true; bool live = false; };
struct llama_model {};
struct llama_context {};
struct mtmd_bitmap {};
struct mtmd_input_chunks {};
static ggml_backend_device gpu_device, other_device;
static ggml_backend gpu_backend{&gpu_device}, other_backend{&other_device};
static ggml_backend_buffer_type gpu_buffer{&gpu_device};
static mtmd_context vision;
static llama_model model;
static llama_context context;
static llama_sampler sampler;
static mtmd_bitmap bitmap;
static mtmd_input_chunks chunks;
static constexpr uint64_t allocation_limit = UINT64_C(0x100000123);

enum Scenario { SUCCESS, INIT_NULL, WRONG_DEVICE, CANCEL_BEFORE, CANCEL_AFTER,
    INIT_THROW, MTMD_THROW, CALLBACK_CANCEL, MTMD_NULL, UNSUPPORTED,
    CANCEL_AFTER_VISION, POST_METRIC_THROW };
struct State {
    Scenario scenario = SUCCESS;
    unsigned init = 0, mtmd = 0, backend_free = 0, vision_free = 0;
    unsigned currentness = 0, metric = 0, context_free = 0, model_free = 0;
    unsigned fallback_calls = 0, allocation_without_context = 0;
    bool callback_cancelled = false, lifetime_violation = false;
    std::string cleanup;
};
static State state;
static unsigned checks = 0;
#define CHECK(value) do { ++checks; if (!(value)) { std::fprintf(stderr, "FAIL case=%s line=%d\n", name, __LINE__); std::exit(1); } } while (0)
static void need(bool value, const char *message) { if (!value) throw std::runtime_error(message); }
static void cleaned(const char *name) {
    if (!state.cleanup.empty()) state.cleanup += ",";
    state.cleanup += name;
}
struct Request {
    void check() {
        ++state.currentness;
        if ((state.scenario == CANCEL_BEFORE && state.currentness == 1)
                || (state.scenario == CANCEL_AFTER && state.currentness == 2)
                || (state.scenario == CANCEL_AFTER_VISION && state.currentness == 3)
                || state.callback_cancelled)
            throw std::runtime_error("request cancelled");
    }
};
static bool load_progress(float, void *value) noexcept {
    try { static_cast<Request *>(value)->check(); return true; }
    catch (...) { return false; }
}
struct Stages { void enter(const char *) {} };

ggml_backend_t ggml_backend_dev_init(ggml_backend_dev_t device, const char *params) {
    ++state.init;
    need(device == &gpu_device && params == nullptr, "unexpected backend selection");
    if (state.scenario == INIT_THROW) throw std::runtime_error("injected backend init exception");
    if (state.scenario == INIT_NULL) return nullptr;
    if (state.scenario == WRONG_DEVICE) { ++other_device.references; return &other_backend; }
    ++gpu_device.references;
    return &gpu_backend;
}
ggml_backend_dev_t ggml_backend_get_device(ggml_backend_t backend) { return backend->device; }
void ggml_backend_free(ggml_backend_t backend) {
    ++state.backend_free; cleaned("backend");
    if (!backend || !backend->device->references || vision.live) state.lifetime_violation = true;
    if (backend && backend->device->references) --backend->device->references;
}
mtmd_context_params mtmd_context_params_default() { return {}; }
mtmd_context *mtmd_init_from_file(const char *path, const llama_model *language, mtmd_context_params params) {
    ++state.mtmd;
    need(params.use_gpu && params.device == &gpu_device && language == &model
        && std::string(path) == "/held-projector-fd" && params.n_threads == 4
        && !params.warmup && params.image_max_tokens == 1024
        && params.progress_callback == load_progress, "model configuration differs");
    // Reproduce the real mtmd model-load-before-backend ordering at the seam.
    if (!gpu_device.references) {
        ++state.allocation_without_context;
        throw std::runtime_error("model allocation before OpenCL context initialization");
    }
    if (state.scenario == MTMD_THROW) throw std::runtime_error("injected mtmd exception");
    if (state.scenario == CALLBACK_CANCEL) {
        state.callback_cancelled = true;
        need(!params.progress_callback(0.5f, params.progress_callback_user_data), "callback cancellation ignored");
        return nullptr;
    }
    if (state.scenario == MTMD_NULL) return nullptr;
    // mtmd now owns its second reference; its model tensors still need the
    // external reference throughout the complete mtmd_free operation.
    ++gpu_device.references;
    vision.supports_vision = state.scenario != UNSUPPORTED;
    vision.live = true;
    return &vision;
}
bool mtmd_support_vision(mtmd_context *value) { return value->supports_vision; }
void mtmd_free(mtmd_context *value) {
    ++state.vision_free; cleaned("vision");
    if (value != &vision || !vision.live || gpu_device.references != 2) state.lifetime_violation = true;
    if (gpu_device.references) --gpu_device.references;
    vision.live = false;
}
ggml_backend_buffer_type_t ggml_backend_dev_buffer_type(ggml_backend_dev_t value) {
    need(value == &gpu_device, "metric device differs"); return &gpu_buffer;
}
size_t ggml_backend_buft_get_max_size(ggml_backend_buffer_type_t value) {
    ++state.metric;
    need(value == &gpu_buffer && gpu_device.references >= 2 && vision.live,
        "metric before live vision backend");
    return static_cast<size_t>(allocation_limit);
}
void llama_sampler_free(llama_sampler *) { cleaned("sampler"); }
void mtmd_input_chunks_free(mtmd_input_chunks *) { cleaned("chunks"); }
void mtmd_bitmap_free(mtmd_bitmap *) { cleaned("bitmap"); }
void llama_free(llama_context *) { ++state.context_free; cleaned("context"); }
void llama_model_free(llama_model *) { ++state.model_free; cleaned("model"); }

@RESOURCES@

static std::string execute(Scenario scenario, bool old_order) {
    state = State{}; state.scenario = scenario;
    gpu_device.references = other_device.references = 0; vision.live = false;
    std::string error;
    try {
        Resources res; res.model = &model; res.context = &context;
        Request r; Stages stages; ggml_backend_dev_t gpu = &gpu_device;
        const std::string projector_fd = "/held-projector-fd";
        llama_context_params cp{}; cp.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_ENABLED;
        std::map<std::string, uint64_t> receipt;
        if (old_order) {
@OLD_MODEL_FIRST_CONTROL@
        } else {
@PRODUCTION_INITIALIZATION@
        }
        need(receipt.at("vision_max_allocation_bytes") == allocation_limit, "64-bit allocation metric differs");
        res.sampler = &sampler; res.chunks = &chunks; res.bitmap = &bitmap;
        if (scenario == POST_METRIC_THROW) throw std::runtime_error("injected downstream exception");
    } catch (const std::runtime_error &e) { error = e.what(); }
    return error;
}

int main() {
    const char *init_error = "explicit GPUOpenCL backend initialization failed; fallback forbidden";
    const char *vision_error = "GPUOpenCL vision load failed; fallback forbidden";
    const char *full = "sampler,chunks,bitmap,vision,backend,context,model";
    const char *loaded = "vision,backend,context,model";
    const char *backend_only = "backend,context,model";
    const char *none = "context,model";
    struct Case { const char *name; Scenario scenario; bool old_order; const char *error;
        unsigned init, mtmd, backend_free, vision_free, currentness, metric; const char *cleanup; };
    const Case cases[] = {
        {"success", SUCCESS, false, "", 1,1,1,1,3,1,full},
        {"backend-null", INIT_NULL, false, init_error, 1,0,0,0,1,0,none},
        {"wrong-backend-device", WRONG_DEVICE, false, init_error, 1,0,1,0,1,0,backend_only},
        {"cancel-before-backend", CANCEL_BEFORE, false, "request cancelled", 0,0,0,0,1,0,none},
        {"cancel-after-backend", CANCEL_AFTER, false, "request cancelled", 1,0,1,0,2,0,backend_only},
        {"backend-exception", INIT_THROW, false, "injected backend init exception", 1,0,0,0,1,0,none},
        {"mtmd-exception", MTMD_THROW, false, "injected mtmd exception", 1,1,1,0,2,0,backend_only},
        {"load-callback-cancel", CALLBACK_CANCEL, false, vision_error, 1,1,1,0,3,0,backend_only},
        {"mtmd-null", MTMD_NULL, false, vision_error, 1,1,1,0,2,0,backend_only},
        {"vision-unsupported", UNSUPPORTED, false, vision_error, 1,1,1,1,2,0,loaded},
        {"cancel-after-vision", CANCEL_AFTER_VISION, false, "request cancelled", 1,1,1,1,3,0,loaded},
        {"downstream-exception", POST_METRIC_THROW, false, "injected downstream exception", 1,1,1,1,3,1,full},
        {"old-model-first-control", SUCCESS, true, "model allocation before OpenCL context initialization", 0,1,0,0,0,0,none},
    };
    for (const auto &item : cases) {
        const char *name = item.name;
        const auto error = execute(item.scenario, item.old_order);
        CHECK(error == item.error);
        CHECK(state.init == item.init);
        CHECK(state.mtmd == item.mtmd);
        CHECK(state.backend_free == item.backend_free);
        CHECK(state.vision_free == item.vision_free);
        CHECK(state.currentness == item.currentness);
        CHECK(state.metric == item.metric);
        CHECK(state.fallback_calls == 0);
        CHECK(gpu_device.references == 0 && other_device.references == 0);
        CHECK(state.context_free == 1 && state.model_free == 1);
        CHECK(state.cleanup == item.cleanup);
        CHECK(!state.lifetime_violation);
        CHECK(state.allocation_without_context == unsigned(item.old_order));
    }
    std::printf("{\"schema\":\"hepta.vlm.opencl-lifecycle-host.v1\",\"passed\":true,\"cases\":13,\"checks\":%u,\"actual_resources_executed\":true,\"actual_initialization_executed\":true,\"old_model_first_control_rejected\":true,\"phone_contacted\":false,\"opencl_executed\":false,\"model_inference_performed\":false}\n", checks);
}
