#define _GNU_SOURCE 1
#include "worker-protocol.h"
#include "model-pins.h"
#include "runtime-pins.h"
#include "guard-io.h"
#include <algorithm>
#include <atomic>
#include <cerrno>
#include <chrono>
#include <condition_variable>
#include <csignal>
#include <cstring>
#include <fstream>
#include <limits.h>
#include <memory>
#include <mutex>
#include <poll.h>
#include <sstream>
#include <thread>
#include <vector>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>

using namespace hepta_mobi;
namespace {
volatile sig_atomic_t interrupted = 0;
void signal_handler(int value) { interrupted = value; }
std::string digest(const std::string & bytes) {
    char result[65]; hv_hash(bytes.data(), bytes.size(), result); return result;
}
uint64_t decimal(const char * text, uint64_t max) {
    require(text && *text && !(text[0] == '0' && text[1]), "noncanonical integer");
    uint64_t n = 0;
    for (const auto * p = reinterpret_cast<const unsigned char *>(text); *p; ++p) {
        require(*p >= '0' && *p <= '9' && n <= (max - (*p - '0')) / 10, "integer overflow");
        n = n * 10 + (*p - '0');
    }
    return n;
}
bool write_all(int fd, const std::string & data) {
    size_t done = 0;
    while (done < data.size()) {
        const auto n = write(fd, data.data() + done, data.size() - done);
        if (n < 0 && errno == EINTR) continue;
        if (n <= 0) return false;
        done += static_cast<size_t>(n);
    }
    return true;
}
struct Held {
    const std::string path;
    HeptaInput input{};
    explicit Held(std::string value) : path(std::move(value)) { input.fd = -1; }
    ~Held() { hv_free(&input); }
    std::string text() const { return std::string(reinterpret_cast<const char *>(input.bytes), input.size); }
};
struct Session {
    Options options;
    std::string files, directory, native_directory;
    pid_t parent = 0;
    uid_t uid = 0;
    uint64_t task_timeout_ms = 0;
    int control_fd = -1;
    std::vector<std::unique_ptr<Held>> model, runtime;
    ~Session() { if (control_fd >= 0) close(control_fd); }
    Json identity() const {
        return {{"schema", control_schema}, {"task_id", options.task_id},
                {"worker_generation", options.worker_generation}};
    }
    void reply(Json j) const {
        require(write_all(control_fd, j.dump() + "\n"), "control pipe closed; no replay");
    }
    std::string publish(const std::string & root, const std::string & name,
                        const std::string & id, const std::string & bytes) const {
        require(hv_publish((root + "/" + name).c_str(), id.c_str(), bytes.data(), bytes.size()),
                "create-only private publication failed");
        return digest(bytes);
    }
};
void parse(Session & s, int argc, char ** argv) {
    require(argc == 11 && !std::strcmp(argv[1], "--hepta-qwen4-054-task-v1"), "exact task arguments required");
    s.files = argv[2];
    auto & o = s.options;
    o.worker_generation = argv[3]; o.task_id = argv[4];
    s.parent = static_cast<pid_t>(decimal(argv[5], INT_MAX));
    s.uid = static_cast<uid_t>(decimal(argv[6], INT_MAX));
    o.display_id = static_cast<int32_t>(decimal(argv[7], INT_MAX));
    o.display_lease_sha256 = argv[8];
    o.context_tokens = static_cast<int32_t>(decimal(argv[9], 8192));
    s.task_timeout_ms = decimal(argv[10], 900000);
    require(s.task_timeout_ms && s.parent > 1 && s.uid >= 10000 && o.display_id > 1
            && o.context_tokens == 8192, "ordinary App and full virtual controller context required");
    require(lower_hex(o.worker_generation, 32) && lower_hex(o.task_id, 32)
            && lower_hex(o.display_lease_sha256, 64), "task identity differs");
    require(hv_parent(s.parent, s.uid) && hv_arm_parent(s.parent), "direct live Hepta App parent required");
    s.directory = s.files + "/runs/" + o.worker_generation;
    for (const auto & path : {s.files, s.files + "/runs", s.directory, s.directory + "/requests", s.files + "/mobi054-qwen4-model",
                             s.files + "/mobi054-qwen4-model/q3k-compact-v2",
                             s.files + "/mobi054-qwen4-model/q3k-compact-v2/models",
                             s.files + "/mobi054-qwen4-model/q3k-compact-v2/experts-htp-tiled"})
        require(hv_private_directory(path.c_str(), nullptr), "private direct directory required");
    require(hv_scope_enter(s.directory.c_str(), o.worker_generation.c_str(), o.task_id.c_str(), s.parent),
            "ordinary task generation scope unavailable");
    char executable[PATH_MAX];
    const auto n = readlink("/proc/self/exe", executable, sizeof(executable) - 1);
    require(n > 0 && static_cast<size_t>(n) < sizeof(executable) - 1, "installed executable unreadable");
    executable[n] = 0;
    const std::string path(executable), suffix("/libhepta_qwen4_054_runner.so");
    require(path.rfind("/data/app/", 0) == 0 && path.size() > suffix.size()
            && path.compare(path.size() - suffix.size(), suffix.size(), suffix) == 0,
            "worker must execute from the installed APK native directory");
    s.native_directory = path.substr(0, path.size() - suffix.size());
    o.runtime_directory = s.native_directory;
    o.expected_app_uid = s.uid;
    o.resident_gguf = s.files + "/mobi054-qwen4-model/q3k-compact-v2/models/qwen4-les-hexagon.gguf";
    o.experts_manifest = s.files + "/mobi054-qwen4-model/q3k-compact-v2/experts-htp-tiled";
    struct stat input{}, output{};
    require(fstat(STDIN_FILENO, &input) == 0 && S_ISFIFO(input.st_mode)
            && fstat(STDOUT_FILENO, &output) == 0 && S_ISFIFO(output.st_mode),
            "private App-owned process pipes required");
    s.control_fd = dup(STDOUT_FILENO);
    require(s.control_fd >= 3 && fcntl(s.control_fd, F_SETFD, FD_CLOEXEC) == 0
            && dup2(STDERR_FILENO, STDOUT_FILENO) == STDOUT_FILENO, "dedicated control channel unavailable");
}

struct MemorySample {
    uint64_t available = 0, total = 0, child_pss = 0;
    bool pss_readable = false;
};
MemorySample memory_sample() {
    MemorySample sample;
    std::ifstream file("/proc/meminfo");
    require(file.good(), "kernel memory evidence unavailable");
    std::string line; size_t bytes = 0;
    unsigned available = 0, total = 0;
    while (std::getline(file, line)) {
        bytes += line.size() + 1; require(bytes <= 65536, "kernel memory evidence oversized");
        if (line.rfind("MemAvailable:", 0) && line.rfind("MemTotal:", 0)) continue;
        std::istringstream values(line); std::string name, units, extra; uint64_t kb = 0;
        require(static_cast<bool>(values >> name >> kb >> units) && !(values >> extra) && units == "kB"
                && kb <= UINT64_C(1073741824), "kernel memory evidence malformed");
        if (name == "MemAvailable:") { sample.available = kb * 1024; ++available; }
        else { sample.total = kb * 1024; ++total; }
    }
    require(available == 1 && total == 1 && sample.total > 0 && sample.available <= sample.total,
            "kernel memory evidence missing or duplicate");
    std::ifstream rollup("/proc/self/smaps_rollup"); bytes = 0;
    while (std::getline(rollup, line)) {
        bytes += line.size() + 1; if (bytes > 65536) break;
        if (line.rfind("Pss:", 0)) continue;
        std::istringstream values(line); std::string name, units; uint64_t kb = 0;
        if ((values >> name >> kb >> units) && units == "kB" && kb < UINT64_C(1073741824)) {
            sample.pss_readable = true; sample.child_pss = kb * 1024;
        }
        break;
    }
    return sample;
}

class Control {
public:
    explicit Control(Session & session) : s(session), admission(session.options), started(hv_now()) {
        const auto initial = memory_sample();
        require(initial.available >= memory_admission_bytes, "less than8421225472 bytes physical headroom before Qwen4 load");
        minimum_available.store(initial.available);
        log_fd = open((s.directory + "/memory.ndjson").c_str(), O_WRONLY | O_CREAT | O_EXCL | O_CLOEXEC | O_NOFOLLOW, 0600);
        require(log_fd >= 0, "create-only memory journal unavailable");
        reader = std::thread([this] { read_loop(); });
    }
    ~Control() {
        stop_reader.store(true);
        if (reader.joinable()) reader.join();
        if (log_fd >= 0) { fsync(log_fd); close(log_fd); }
    }
    void bind(ControllerRuntime * value) {
        std::lock_guard<std::mutex> lock(runtime_mutex);
        runtime = value;
        if (runtime && cancelled.load()) runtime->cancel_owned(s.options.task_id, s.options.worker_generation);
    }
    void ready() {
        std::lock_guard<std::mutex> lock(mutex);
        require(fence() && !closing && !busy && !ready_for_requests, "task stopped before READY");
        ready_for_requests = true;
    }
    bool fence() const { return !cancelled.load() && !interrupted && hv_now() - started < s.task_timeout_ms * 1000000; }
    static int progress(void * pointer) { return static_cast<Control *>(pointer)->fence() ? 1 : 0; }
    bool next(Json & out, Request & request) {
        std::unique_lock<std::mutex> lock(mutex);
        cv.wait(lock, [&] { return has_pending || closing || cancelled.load(); });
        if (cancelled.load() || closing) return false;
        out = pending; request = pending_request; has_pending = false;
        return true;
    }
    void completed() {
        std::lock_guard<std::mutex> lock(mutex);
        require(fence() && !closing && busy, "cancelled result cannot commit");
        busy = false;
    }
    void fail(const std::string & why) {
        { std::lock_guard<std::mutex> lock(mutex); if (failure.empty()) failure = why.substr(0, 512); }
        cancel();
    }
    void cancel() {
        cancelled.store(true);
        { std::lock_guard<std::mutex> lock(runtime_mutex);
          if (runtime) runtime->cancel_owned(s.options.task_id, s.options.worker_generation); }
        cv.notify_all();
    }
    std::string error() { std::lock_guard<std::mutex> lock(mutex); return failure; }
    // A CLOSE frame alone cannot seal a session: the exact input stream must
    // reach a clean EOF, with no trailing frame or fragment, before success.
    bool normal_close() { std::lock_guard<std::mutex> lock(mutex); return closing && input_eof.load() && fence() && failure.empty(); }
    void await_input_close() {
        if (reader.joinable()) reader.join();
    }
    void seal_memory() {
        stop_reader.store(true);
        if (reader.joinable()) reader.join();
        require(log_fd >= 0, "memory journal already sealed");
        // The reader no longer writes. Include teardown's final sample, then
        // durably close the journal before terminal statistics are read.
        record_memory(hv_now());
        const int fd = log_fd; log_fd = -1;
        const int synced = fsync(fd), closed = close(fd);
        require(synced == 0 && closed == 0, "memory journal durable close failed");
    }
    uint64_t minimum() const { return minimum_available.load(); }
    uint64_t maximum_pss() const { return maximum_child_pss.load(); }
    bool pss_known() const { return child_pss_readable.load(); }
    uint64_t samples() const { return memory_samples.load(); }
    uint64_t sequence() { std::lock_guard<std::mutex> lock(mutex); return admission.sequence(); }
private:
    Session & s;
    ProtocolAdmission admission;
    const uint64_t started;
    std::mutex mutex, runtime_mutex;
    std::condition_variable cv;
    std::thread reader;
    ControllerRuntime * runtime = nullptr;
    Json pending;
    Request pending_request;
    std::string failure;
    bool busy = false, has_pending = false, closing = false, ready_for_requests = false;
    std::atomic<bool> cancelled{false}, stop_reader{false}, input_eof{false}, child_pss_readable{false};
    std::atomic<uint64_t> minimum_available{UINT64_MAX}, maximum_child_pss{0}, memory_samples{0};
    int log_fd = -1;
    bool accept(const std::string & line) {
        const auto message = parse_control(line);
        bool stop = false, terminal_line = false;
        {
            std::lock_guard<std::mutex> lock(mutex);
            require(!closing && !cancelled.load(), "control already terminal");
            admission.owns(message);
            const auto op = field_text(message, "op");
            if (op == "run") {
                require(ready_for_requests, "RUN before READY is forbidden");
                pending_request = admission.admit(message, busy);
                pending = message; has_pending = busy = true;
            } else {
                admission.close(); closing = true; terminal_line = true;
                stop = op == "cancel" || busy || !ready_for_requests;
            }
        }
        if (stop) cancel();
        cv.notify_all();
        return terminal_line;
    }
    void record_memory(uint64_t now) {
        const auto value = memory_sample();
        minimum_available.store(std::min(minimum_available.load(), value.available));
        if (value.pss_readable) {
            child_pss_readable.store(true);
            maximum_child_pss.store(std::max(maximum_child_pss.load(), value.child_pss));
        }
        const auto count = memory_samples.fetch_add(1) + 1;
        Json row{{"monotonic_ns", now}, {"mem_available_bytes", value.available}, {"mem_total_bytes", value.total},
                 {"child_pid", getpid()}, {"child_pss_readable", value.pss_readable},
                 {"child_pss_bytes", value.child_pss}, {"dsp_attributed_bytes_measured", false}};
        require(count <= 2000 && write_all(log_fd, row.dump() + "\n"), "bounded memory journal failed");
        if (count % 10 == 0) require(fsync(log_fd) == 0, "memory journal fsync failed");
        require(value.available >= memory_floor_bytes, "foreground physical-memory reserve breached");
    }
    void read_loop() noexcept {
        try {
            std::string buffered; uint64_t sampled = 0; bool terminal_line = false;
            while (!stop_reader.load() && !cancelled.load()) {
                const auto now = hv_now();
                if (interrupted) { cancel(); break; }
                require(now - started < s.task_timeout_ms * 1000000, "original task deadline exhausted");
                require(hv_parent(s.parent, s.uid), "original App parent lifetime changed");
                if (!sampled || now - sampled >= 500000000) { record_memory(now); sampled = now; }
                pollfd p{STDIN_FILENO, POLLIN, 0};
                const int status = poll(&p, 1, 100);
                if (status < 0 && errno == EINTR) continue;
                require(status >= 0, "control poll failed");
                if (!status) continue;
                require(!(p.revents & (POLLERR | POLLNVAL)), "control pipe failed");
                if (p.revents & (POLLIN | POLLHUP)) {
                    char chunk[4096]; const auto n = read(STDIN_FILENO, chunk, sizeof(chunk));
                    if (n < 0 && errno == EINTR) continue;
                    require(n >= 0, "control read failed");
                    if (!n) {
                        require(buffered.empty(), "incomplete control frame at EOF");
                        if (terminal_line) input_eof.store(true);
                        else cancel();
                        break;
                    }
                    for (ssize_t i = 0; i < n; ++i) {
                        require(!terminal_line, "bytes after terminal control frame");
                        require(chunk[i] != '\0', "control NUL byte");
                        if (chunk[i] == '\n') { terminal_line = accept(buffered); buffered.clear(); }
                        else { require(buffered.size() < 4096, "control line over bound"); buffered.push_back(chunk[i]); }
                    }
                }
            }
        } catch (const std::exception & e) { fail(e.what()); }
        catch (...) { fail("unknown control failure"); }
        cv.notify_all();
    }
};

void pin_files(Session & s, Control & control) {
    for (const auto & pin : mobi_runtime_pins) {
        auto held = std::make_unique<Held>(s.native_directory + "/" + pin.name);
        require(hv_pin(&held->input, held->path.c_str(), pin.bytes, pin.sha256, 0, Control::progress, &control),
                "fixed installed Mobi runtime bytes differ");
        s.runtime.push_back(std::move(held));
    }
    for (const auto & pin : mobi_model_pins) {
        auto held = std::make_unique<Held>(s.files + "/mobi054-qwen4-model/q3k-compact-v2/" + pin.name);
        require(hv_pin(&held->input, held->path.c_str(), pin.bytes, pin.sha256, 1, Control::progress, &control),
                "fixed private text-bundle bytes differ");
        s.model.push_back(std::move(held));
    }
}
bool unchanged(const std::vector<std::unique_ptr<Held>> & held) {
    return std::all_of(held.begin(), held.end(), [](const std::unique_ptr<Held> & p) { return hv_unchanged(&p->input); });
}
std::string verified_runtime_maps(const Session & s) {
    std::ifstream maps("/proc/self/maps");
    require(maps.good(), "runtime mapping evidence unavailable");
    std::string result, line;
    while (std::getline(maps, line)) {
        require(result.size() + line.size() < 262144, "runtime mapping evidence oversized");
        require(line.find("/libggml") == std::string::npos && line.find("/libllama") == std::string::npos
                && line.find("/libgeniex") == std::string::npos && line.find("/libMNN") == std::string::npos,
                "foreign inference ABI appears in the dedicated process");
        result += line + "\n";
    }
    for (const auto & pin : mobi_runtime_pins) {
        if (std::strstr(pin.name, "-htp-v79.so")) continue; // DSP firmware maps are not host mappings.
        const auto path = s.native_directory + "/" + pin.name;
        require(result.find(path + "\n") != std::string::npos, "fixed dependency is not mapped from its installed private path");
    }
    return result;
}
std::unique_ptr<Held> read_text(const std::string & directory, const char * name, size_t limit, const std::string & expected) {
    auto held = std::make_unique<Held>(directory + "/" + name);
    require(hv_read(&held->input, held->path.c_str(), limit, 1) && expected == held->input.digest,
            "original private request bytes differ");
    return held;
}

int run(Session & s) {
    Control control(s);
    std::unique_ptr<ControllerRuntime> runtime;
    int exit_code = 70;
    std::string status = "failed", error;
    size_t completed = 0;
    try {
        pin_files(s, control);
        require(control.fence(), "task stopped before model load");
        runtime = std::make_unique<ControllerRuntime>(s.options);
        control.bind(runtime.get());
        require(control.fence(), "task stopped during model load");
        s.publish(s.directory, "runtime-maps-ready.txt", s.options.worker_generation, verified_runtime_maps(s));
        Json ready = s.identity();
        ready.update({{"op", "ready"}, {"pid", getpid()}, {"app_uid", s.uid}, {"display_id", s.options.display_id},
                      {"display_lease_sha256", s.options.display_lease_sha256}, {"context_tokens", 8192},
                      {"source_commit", source_commit}, {"model_source_commit", model_source_commit}, {"model_manifest_sha256", model_manifest_sha256},
                      {"runtime_manifest_sha256", mobi_runtime_manifest_sha256}, {"trained_top_k", 8}, {"bank", 256},
                      {"batch", 512}, {"ubatch", 128}, {"context_checkpoints", 0}, {"cache_slots", 8}, {"prompt_cache_ram_mib", 0}, {"minimum_available_bytes", memory_floor_bytes},
                      {"scope_entered", true}});
        control.ready(); s.reply(ready);
        Json message; Request request;
        while (control.next(message, request)) {
            const auto & b = request.binding;
            const auto directory = s.directory + "/requests/" + b.request_id;
            require(hv_private_directory(directory.c_str(), nullptr), "private request directory required");
            auto prompt = read_text(directory, "prompt.txt", 256 * 1024, field_text(message, "prompt_sha256"));
            auto system = read_text(directory, "system.txt", 128 * 1024, field_text(message, "system_sha256"));
            auto grammar = read_text(directory, "grammar.gbnf", 65536, b.grammar_sha256);
            auto observation=read_text(directory,"observation.json",1024*1024,b.observation_sha256);
            auto observed=Json::parse(observation->text());
            require(observed.is_object()&&observed.at("schema")=="hepta.general-app-observation.v1"
                    &&observed.at("task_id")==b.task_id&&observed.at("complete")==true
                    &&observed.at("display_id")==b.display_id,"actual complete owned observation required");
            auto owner=read_text(directory,"owner.txt",1600,field_text(observed,"owner_sha256"));
            auto lease=read_text(directory,"display-lease.txt",4096,b.display_lease_sha256);
            auto policy=read_text(directory,"controller-grammar.gbnf",65536,field_text(message,"controller_grammar_sha256"));
            auto dialogue=read_text(directory,"tool-dialogue.txt",65536,field_text(message,"tool_dialogue_sha256"));
            request.prompt = prompt->text(); request.system = system->text(); request.observation_grammar = grammar->text();
            request.controller_grammar=policy->text();request.tool_dialogue=dialogue->text();request.hash=digest;
            request.tool_binding={b.task_id,field_text(observed,"observation_id"),field_text(observed,"owner_sha256"),
                field_text(observed,"target_sha256"),field_text(observed,"generation"),
                field_text(message,"controller_grammar_sha256"),b.grammar_sha256,
                field_text(message,"prompt_sha256"),field_text(message,"system_sha256")};
            const auto result = runtime->generate(request);
            require(result.inference_complete && !result.native_action_authorized && control.fence(), "uncommittable inference");
            require(hv_unchanged(&prompt->input) && hv_unchanged(&system->input) && hv_unchanged(&grammar->input)
                    && hv_unchanged(&observation->input)&&hv_unchanged(&owner->input)&&hv_unchanged(&lease->input)
                    && hv_unchanged(&policy->input)&&hv_unchanged(&dialogue->input)
                    && unchanged(s.model) && unchanged(s.runtime), "held input/model/runtime identity changed");
            s.publish(directory, "runtime-maps.txt", b.request_id, verified_runtime_maps(s));
            Json receipt = message;
            receipt["schema"] = "hepta.qwen4.054.ubatch128.cache0.checkpoint0.request.v1"; receipt.erase("op");
            const auto raw_sha = s.publish(directory, "raw.txt", b.request_id, result.raw_text);
            const auto formatted_sha = s.publish(directory, "formatted-prompt.txt", b.request_id, result.formatted_prompt);
            const auto ids_sha = s.publish(directory, "input-ids.json", b.request_id, Json(result.input_ids).dump() + "\n");
            receipt.update({{"source_commit", source_commit}, {"model_source_commit", model_source_commit}, {"model_manifest_sha256", model_manifest_sha256},
                            {"runtime_manifest_sha256", mobi_runtime_manifest_sha256}, {"app_uid", s.uid},
                            {"worker_pid", getpid()}, {"context_tokens", 8192}, {"context_checkpoints", 0}, {"formatted_prompt_sha256", formatted_sha},
                            {"input_ids_sha256", ids_sha}, {"total_prompt_tokens", result.input_ids.size()},
                            {"prompt_tokens_evaluated", result.prompt_tokens_evaluated},
                            {"generated_tokens", result.generated_tokens}, {"raw_sha256", raw_sha},
                            {"ttft_ms", result.first_nonempty_token_ms}, {"prompt_ms", result.prompt_ms},
                            {"decode_ms", result.decode_ms}, {"inference_complete", true}, {"request_committed", true},
                            {"native_action_authorized", false}, {"all_input_fds_unchanged", true},
                            {"model_fds_unchanged", true}, {"runtime_fds_unchanged", true},
                            {"prompt_truncated", false}, {"prompt_cache_reused", false}});
            Json tools=Json::parse(result.tools_evidence.dump());
            tools.update({{"dialogue_file",dialogue->path},{"dialogue_sha256",dialogue->input.digest},
                {"dialogue_bytes",dialogue->input.size},{"controller_grammar_file",policy->path},
                {"controller_grammar_bytes",policy->input.size},{"input_metadata_unchanged",true},
                {"formatted_prompt_file",directory+"/formatted-prompt.txt"},{"formatted_prompt_sha256",formatted_sha},
                {"formatted_prompt_bytes",result.formatted_prompt.size()}});
            const auto publish_tool_file=[&](const char *name,const std::string &bytes){
                const auto sha=s.publish(directory,name,b.request_id,bytes);
                return Json{{"file",directory+"/"+name},{"bytes",bytes.size()},{"sha256",sha}};};
            tools["prompt_segments"]=publish_tool_file("prompt-segments.json",result.segments.dump()+"\n");
            tools["tokenizer_evidence"]=publish_tool_file("tokenizer-evidence.json",result.tokenizer_evidence.dump()+"\n");
            tools["generated_token_events"]=publish_tool_file("generated-token-events.json",result.generated_token_events.dump()+"\n");
            tools["sdk_auto_grammar"]=publish_tool_file("tool-sdk-grammar.json",result.sdk_grammar.dump()+"\n");
            tools["normalized_action"]=publish_tool_file("normalized-action.json",result.normalized_action);
            receipt["qwen4_tools"]=tools;
            const auto receipt_sha = s.publish(directory, "receipt.json", b.request_id, receipt.dump() + "\n");
            control.completed();
            Json done = s.identity();
            done.update({{"op", "done"}, {"request_id", b.request_id}, {"request_sequence", b.request_sequence},
                         {"status", "completed"}, {"receipt_sha256", receipt_sha}, {"raw_sha256", raw_sha},
                         {"prompt_tokens", result.input_ids.size()}, {"generated_tokens", result.generated_tokens}});
            s.reply(done); ++completed;
        }
        control.await_input_close();
        if (control.normal_close()) { status = "closed"; exit_code = 0; }
        else { error = control.error(); status = error.empty() ? "cancelled" : "failed"; exit_code = error.empty() ? 143 : 70; }
    } catch (const std::exception & failure) {
        error = control.error();
        status = !error.empty() || control.fence() ? "failed" : "cancelled";
        if (error.empty()) error = failure.what();
        exit_code = status == "cancelled" ? 143 : 70;
        control.cancel();
    } catch (...) { error = "unknown native inference failure"; status = "failed"; control.cancel(); }
    // Clear the concurrently visible pointer before destroying its owner. The
    // ControllerRuntime destructor terminates and joins HTP/I/O worker threads.
    control.bind(nullptr); runtime.reset();
    try { control.seal_memory(); }
    catch (const std::exception & failure) {
        if (error.empty()) error = failure.what();
        status = "failed"; exit_code = 70;
    }
    catch (...) { error = "unknown memory journal sealing failure"; status = "failed"; exit_code = 70; }
    if (status == "closed" && !control.normal_close()) {
        error = control.error(); status = error.empty() ? "cancelled" : "failed";
        exit_code = error.empty() ? 143 : 70;
    }
    Json terminal = s.identity(); terminal["schema"] = "hepta.qwen4.054.ubatch128.cache0.checkpoint0.task-terminal.v1";
    terminal.update({{"status", status}, {"error", error.substr(0, 512)}, {"app_uid", s.uid}, {"worker_pid", getpid()},
                     {"display_id", s.options.display_id}, {"display_lease_sha256", s.options.display_lease_sha256},
                     {"source_commit", source_commit}, {"model_source_commit", model_source_commit}, {"model_manifest_sha256", model_manifest_sha256},
                     {"runtime_manifest_sha256", mobi_runtime_manifest_sha256}, {"last_request_sequence", control.sequence()},
                     {"request_in_flight", false}, {"external_model_used", false},
                     {"requests_completed", completed}, {"runtime_joined", true}, {"exit_code", exit_code}, {"context_checkpoints", 0},
                     {"minimum_system_available_bytes", control.minimum()}, {"maximum_child_pss_bytes", control.maximum_pss()},
                     {"child_pss_readable", control.pss_known()}, {"memory_samples", control.samples()},
                     {"dsp_attributed_bytes_measured", false}, {"memory_threshold_is_not_peak_memory_proof", true},
                     {"automatic_retry", false}, {"automatic_resume", false}, {"native_action_authorized", false}});
    try {
        const auto sha = s.publish(s.directory, "qwen4-054-terminal.json", s.options.worker_generation, terminal.dump() + "\n");
        Json reply = s.identity(); reply.update({{"op", "terminal"}, {"status", status}, {"error", error.substr(0, 512)},
                                                {"receipt_sha256", sha}}); s.reply(reply);
    } catch (...) { if (exit_code == 0) exit_code = 74; }
    return exit_code;
}
} // namespace

int main(int argc, char ** argv) {
    if (argc > 1 && !std::strcmp(argv[1], "--hepta-owned-generation-cleanup-v1")) return hv_scope_cleanup(argc, argv);
    std::signal(SIGTERM, signal_handler); std::signal(SIGINT, signal_handler); std::signal(SIGPIPE, SIG_IGN);
    try { Session s; parse(s, argc, argv); return run(s); }
    catch (const std::exception & failure) {
        std::fprintf(stderr, "HEPTA_QWEN4_054_REFUSED %s\n", failure.what()); return 65;
    }
    catch (...) { std::fprintf(stderr, "HEPTA_QWEN4_054_REFUSED unknown failure\n"); return 65; }
}
