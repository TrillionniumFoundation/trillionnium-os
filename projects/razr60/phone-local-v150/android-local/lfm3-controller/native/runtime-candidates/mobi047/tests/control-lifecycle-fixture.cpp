// Real host pipes, poll, reader thread, parser and production Control class.
// Only model execution, Android identity/memory sampling, and selected syscall
// failure returns are doubles. No model, Android or accelerator is executed.
#include "worker-protocol.h"
#include <algorithm>
#include <atomic>
#include <cerrno>
#include <chrono>
#include <condition_variable>
#include <csignal>
#include <cstdio>
#include <cstdlib>
#include <fstream>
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
static std::atomic<unsigned> runtime_cancelled{0}, runtime_destroyed{0}, sample_number{0};
namespace hepta_mobi {
struct ControllerRuntime::Impl { Options options; explicit Impl(const Options &value) : options(value) {} };
ControllerRuntime::ControllerRuntime(const Options &value) : impl_(new Impl(value)) {}
ControllerRuntime::~ControllerRuntime() { ++runtime_destroyed; }
bool ControllerRuntime::cancel_owned(const std::string &task, const std::string &generation) noexcept {
    if (task != impl_->options.task_id || generation != impl_->options.worker_generation) return false;
    ++runtime_cancelled; return true;
}
}
namespace {
volatile sig_atomic_t interrupted = 0;
static unsigned assertions = 0;
static bool fail_sync = false, fail_close = false;
static std::string case_name;
#define CHECK(value) do { ++assertions; if (!(value)) { std::fprintf(stderr, "FAIL case=%s line=%d\n", case_name.c_str(), __LINE__); std::exit(1); } } while (0)
uint64_t hv_now() {
    return static_cast<uint64_t>(std::chrono::duration_cast<std::chrono::nanoseconds>(
        std::chrono::steady_clock::now().time_since_epoch()).count());
}
bool hv_parent(pid_t parent, uid_t uid) { return parent == getpid() && uid == getuid(); }
bool write_all(int fd, const std::string &data) {
    size_t done = 0;
    while (done < data.size()) {
        const auto n = write(fd, data.data() + done, data.size() - done);
        if (n < 0 && errno == EINTR) continue;
        if (n <= 0) return false;
        done += static_cast<size_t>(n);
    }
    return true;
}
struct Session {
    Options options;
    std::string directory;
    pid_t parent = getpid(); uid_t uid = getuid();
    uint64_t task_timeout_ms = 2000;
};
struct MemorySample { uint64_t available = 0, total = 0, child_pss = 0; bool pss_readable = false; };
MemorySample memory_sample() {
    const uint64_t n = ++sample_number;
    return {UINT64_C(8589934592) - n * 1024, UINT64_C(17179869184), n * 65536, true};
}
int fsync(int fd) {
    if (fail_sync) { errno = EIO; return -1; }
    return ::fsync(fd);
}
int close(int fd) {
    const int result = ::close(fd);
    if (fail_close) { errno = EIO; return -1; }
    return result;
}
@CONTROL@

std::string read_file(const std::string &path) {
    std::ifstream file(path); std::ostringstream text; text << file.rdbuf();
    CHECK(file.good() || file.eof()); return text.str();
}
Json control_message(const Session &session, const char *op) {
    return {{"schema",control_schema},{"op",op},{"task_id",session.options.task_id},
            {"worker_generation",session.options.worker_generation}};
}
Json run_message(const Session &session, unsigned sequence, char id) {
    Json value = control_message(session,"run");
    value.update({{"request_id",std::string(32,id)},{"request_sequence",sequence},
        {"observation_sha256",std::string(64,'b')},{"grammar_sha256",std::string(64,'c')},
        {"display_id",session.options.display_id},{"display_lease_sha256",session.options.display_lease_sha256},
        {"prompt_sha256",std::string(64,'d')},{"system_sha256",std::string(64,'e')},
        {"max_tokens",256},{"timeout_ms",1000}});
    return value;
}
enum Mode { NORMAL, DELAYED_EOF, TAIL_SAME, TAIL_NEXT, PARTIAL_EOF, EMPTY_EOF,
    DUPLICATE_CLOSE, CLOSE_DEADLINE, CANCEL_BUSY, CLOSE_BUSY, CLOSE_BEFORE_READY,
    FSYNC_FAIL, CLOSE_FAIL, TWO_RUNS, REPLAY_RUN, CANCEL_NO_EOF };
struct Case { const char *name; Mode mode; const char *status; int exit_code; const char *error; };
Json execute_case(const std::string &root, const Case &item, unsigned ordinal) {
    case_name = item.name;
    runtime_cancelled = 0; runtime_destroyed = 0; sample_number = 0;
    interrupted = 0; fail_sync = fail_close = false;
    Session session;
    session.options.task_id = std::string(32,'1');
    session.options.worker_generation = std::string(32,'2');
    session.options.display_id = 77;
    session.options.display_lease_sha256 = std::string(64,'a');
    session.directory = root + "/case-" + std::to_string(ordinal);
    CHECK(mkdir(session.directory.c_str(),0700) == 0);
    if (item.mode == CLOSE_DEADLINE) session.task_timeout_ms = 40;
    int fds[2]; CHECK(pipe(fds) == 0);
    const int original_stdin = dup(STDIN_FILENO); CHECK(original_stdin >= 0);
    CHECK(dup2(fds[0],STDIN_FILENO) == STDIN_FILENO); close(fds[0]);
    int writer = fds[1];
    auto send = [&](const std::string &raw) { CHECK(writer >= 0 && write_all(writer,raw)); };
    auto eof = [&] { CHECK(writer >= 0 && close(writer) == 0); writer = -1; };
    Json result;
    {
        Control control(session);
        auto runtime = std::make_unique<ControllerRuntime>(session.options);
        control.bind(runtime.get());
        if (item.mode != CLOSE_BEFORE_READY) control.ready();
        Json received; Request request;
        const std::string close_frame = control_message(session,"close").dump() + "\n";
        const std::string cancel_frame = control_message(session,"cancel").dump() + "\n";
        const uint64_t began = hv_now();
        if (item.mode == CANCEL_BUSY || item.mode == CLOSE_BUSY || item.mode == TWO_RUNS || item.mode == REPLAY_RUN) {
            send(run_message(session,1,'3').dump()+"\n");
            CHECK(control.next(received,request)); CHECK(request.binding.request_sequence == 1);
            if (item.mode == TWO_RUNS || item.mode == REPLAY_RUN) control.completed();
            if (item.mode == TWO_RUNS) {
                send(run_message(session,2,'4').dump()+"\n");
                CHECK(control.next(received,request)); CHECK(request.binding.request_sequence == 2);
                control.completed(); send(close_frame); eof();
            } else if (item.mode == REPLAY_RUN) {
                send(run_message(session,2,'3').dump()+"\n"); eof();
            } else { send(item.mode == CANCEL_BUSY ? cancel_frame : close_frame); eof(); }
            CHECK(!control.next(received,request));
        } else if (item.mode == CANCEL_NO_EOF) {
            control.cancel(); CHECK(!control.next(received,request));
        } else if (item.mode == EMPTY_EOF) {
            eof(); CHECK(!control.next(received,request));
        } else if (item.mode == PARTIAL_EOF) {
            send("{\"schema\":"); eof(); CHECK(!control.next(received,request));
        } else if (item.mode == TAIL_SAME || item.mode == DUPLICATE_CLOSE) {
            send(close_frame + (item.mode == TAIL_SAME ? "trailing" : close_frame));
            eof(); CHECK(!control.next(received,request));
        } else if (item.mode == DELAYED_EOF || item.mode == TAIL_NEXT || item.mode == CLOSE_DEADLINE) {
            send(close_frame); CHECK(!control.next(received,request));
            // The reader has accepted CLOSE, but this writer still owns the
            // open pipe. Success must remain impossible until actual EOF.
            CHECK(!control.normal_close());
            if (item.mode == TAIL_NEXT) send("x");
            if (item.mode != CLOSE_DEADLINE) eof();
        } else {
            send(close_frame); eof(); CHECK(!control.next(received,request));
        }
        std::string status = "failed", error;
        int exit_code = 70;
@CLASSIFY@
        fail_sync = item.mode == FSYNC_FAIL;
        fail_close = item.mode == CLOSE_FAIL;
@SEAL@
        fail_sync = fail_close = false;
        const uint64_t elapsed = hv_now() - began;
        CHECK(status == item.status); CHECK(exit_code == item.exit_code);
        CHECK(item.error[0] ? error.find(item.error) != std::string::npos : error.empty());
        CHECK(runtime_destroyed == 1);
        CHECK(elapsed < UINT64_C(1500000000));
        if (item.mode == CLOSE_DEADLINE) CHECK(elapsed >= UINT64_C(40000000));
        if (item.mode == CANCEL_BUSY || item.mode == CLOSE_BUSY || item.mode == CANCEL_NO_EOF)
            CHECK(runtime_cancelled > 0);
        const auto journal = read_file(session.directory+"/memory.ndjson");
        std::istringstream input(journal); std::string line; size_t rows = 0;
        uint64_t minimum = UINT64_MAX, maximum = 0;
        while (std::getline(input,line)) {
            auto sample = Json::parse(line); ++rows;
            minimum = std::min(minimum,sample.at("mem_available_bytes").get<uint64_t>());
            maximum = std::max(maximum,sample.at("child_pss_bytes").get<uint64_t>());
        }
        CHECK(rows > 0 && rows == control.samples());
        CHECK(control.minimum() <= minimum && control.minimum() >= memory_floor_bytes);
        CHECK(control.maximum_pss() == maximum && control.pss_known());
        CHECK(control.sequence() == (item.mode == TWO_RUNS ? 2U :
              (item.mode == CANCEL_BUSY || item.mode == CLOSE_BUSY || item.mode == REPLAY_RUN ? 1U : 0U)));
        std::this_thread::sleep_for(std::chrono::milliseconds(2));
        CHECK(read_file(session.directory+"/memory.ndjson") == journal);
        result = {{"name",item.name},{"ordinal",ordinal},{"passed",true},{"status",status},
            {"exit_code",exit_code},{"error",error},{"journal_rows",rows},
            {"reader_joined_before_terminal",true},{"memory_after_seal_unchanged",true},
            {"runtime_cancel_calls",runtime_cancelled.load()},{"elapsed_ns",elapsed}};
    }
    if (writer >= 0) close(writer);
    CHECK(dup2(original_stdin,STDIN_FILENO) == STDIN_FILENO); close(original_stdin);
    return result;
}
}
int main(int argc,char **argv) {
    if (argc != 2) return 2;
    std::signal(SIGPIPE,SIG_IGN);
    const Case cases[] = {
        {"normal-close-eof-race",NORMAL,"closed",0,""},
        {"close-before-actual-eof",DELAYED_EOF,"closed",0,""},
        {"same-read-tail-after-close",TAIL_SAME,"failed",70,"bytes after terminal"},
        {"next-read-tail-after-close",TAIL_NEXT,"failed",70,"bytes after terminal"},
        {"partial-frame-at-eof",PARTIAL_EOF,"failed",70,"incomplete control frame"},
        {"eof-without-close",EMPTY_EOF,"cancelled",143,""},
        {"duplicate-close",DUPLICATE_CLOSE,"failed",70,"bytes after terminal"},
        {"close-without-eof-original-deadline",CLOSE_DEADLINE,"failed",70,"original task deadline"},
        {"cancel-in-flight-request",CANCEL_BUSY,"cancelled",143,""},
        {"close-in-flight-request",CLOSE_BUSY,"cancelled",143,""},
        {"close-before-ready",CLOSE_BEFORE_READY,"cancelled",143,""},
        {"journal-fsync-failure",FSYNC_FAIL,"failed",70,"memory journal durable close failed"},
        {"journal-close-failure",CLOSE_FAIL,"failed",70,"memory journal durable close failed"},
        {"two-distinct-requests-then-close",TWO_RUNS,"closed",0,""},
        {"request-replay-rejected",REPLAY_RUN,"failed",70,"duplicate or stale request"},
        {"cancel-does-not-require-eof",CANCEL_NO_EOF,"cancelled",143,""},
    };
    Json rows = Json::array(); unsigned ordinal = 0;
    for (const auto &item : cases) {
        const unsigned repeats = item.mode == NORMAL ? 32 : 1;
        for (unsigned n = 0; n < repeats; ++n) rows.push_back(execute_case(argv[1],item,++ordinal));
    }
    std::puts(Json({{"schema","hepta.mobi047.control-lifecycle-host.v1"},{"passed",true},
        {"cases",16},{"executions",ordinal},{"normal_close_eof_race_repetitions",32},
        {"assertions",assertions},{"actual_control_class_executed",true},
        {"actual_classification_and_seal_executed",true},{"real_pipe_and_thread",true},
        {"model_or_accelerator_execution",false},{"phone_operations",0},{"results",rows}}).dump().c_str());
}
