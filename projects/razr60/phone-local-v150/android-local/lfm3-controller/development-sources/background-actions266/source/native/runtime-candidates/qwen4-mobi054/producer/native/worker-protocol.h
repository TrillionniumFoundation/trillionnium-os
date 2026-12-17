#pragma once
#include "controller-runtime.h"
#include <nlohmann/json.hpp>
#include <set>

namespace hepta_mobi {
using Json = nlohmann::json;
constexpr const char * control_schema = "hepta.qwen4.054.ubatch128.cache0.checkpoint0.control.v1";
constexpr const char * source_commit = "eb2589f3790ea8fb1bfa04856ef461f945fb7620";
constexpr const char * model_source_commit = "b0f7ffef3b2d3cd0f4a31302743143461c519a7b";
constexpr const char * model_manifest_sha256 = "2e1c1fdb8d4669b89460f1fede0e4452d573143ac3cad8787d589a41f522dffc";
constexpr uint64_t memory_floor_bytes = UINT64_C(1610612736);
constexpr uint64_t memory_admission_bytes = UINT64_C(8421225472);

inline void require(bool value, const char * why) {
    if (!value) throw std::invalid_argument(why);
}
inline std::string field_text(const Json & j, const char * key, size_t limit = 128) {
    const auto & v = j.at(key);
    require(v.is_string(), "string field required");
    const auto text = v.get<std::string>();
    require(!text.empty() && text.size() <= limit && text.find('\0') == std::string::npos,
            "invalid bounded string");
    return text;
}
inline int64_t field_integer(const Json & j, const char * key, int64_t low, int64_t high) {
    const auto & v = j.at(key);
    require(v.is_number_integer(), "exact integer field required");
    if (v.is_number_unsigned()) require(v.get<uint64_t>() <= static_cast<uint64_t>(high), "integer overflow");
    const auto n = v.get<int64_t>();
    require(n >= low && n <= high, "integer out of range");
    return n;
}
inline Json parse_control(const std::string & line) {
    require(!line.empty() && line.size() <= 4096, "control line length");
    std::set<std::string> keys;
    auto j = Json::parse(line, [&](int depth, Json::parse_event_t event, Json & value) {
        if (event == Json::parse_event_t::key) {
            require(depth == 1 && keys.insert(value.get<std::string>()).second, "duplicate or nested control key");
        }
        return true;
    });
    require(j.is_object() && field_text(j, "schema") == control_schema, "control schema differs");
    const auto op = field_text(j, "op", 8);
    std::set<std::string> wanted{"schema", "op", "task_id", "worker_generation"};
    if (op == "run") {
        for (const auto * k : {"request_id", "request_sequence", "observation_sha256", "grammar_sha256",
                              "display_id", "display_lease_sha256", "prompt_sha256", "system_sha256",
                              "max_tokens", "timeout_ms", "tool_dialogue_sha256", "controller_grammar_sha256"}) wanted.insert(k);
    } else require(op == "cancel" || op == "close", "unknown operation");
    require(keys == wanted, "missing or unknown control key");
    return j;
}

// This outer admission consumes an identity before any queued or expensive
// work. The runtime's independent exact-token gate consumes it again at decode.
// A bad/replayed command is terminal; no implicit retry may mint a new ID.
class ProtocolAdmission {
public:
    explicit ProtocolAdmission(const Options & options) : options_(options) {
        RequestGate check(options.task_id, options.worker_generation, options.display_id,
                          options.display_lease_sha256);
        require(options.context_tokens == 8192, "full controller context required");
    }
    Request admit(const Json & j, bool busy) {
        owns(j);
        require(field_text(j, "op") == "run" && !busy && !terminal_, "session busy or terminal");
        Request r;
        auto & b = r.binding;
        b.task_id = options_.task_id;
        b.worker_generation = options_.worker_generation;
        b.request_id = field_text(j, "request_id");
        b.request_sequence = static_cast<uint64_t>(field_integer(j, "request_sequence", 1, 64));
        b.observation_sha256 = field_text(j, "observation_sha256");
        b.grammar_sha256 = field_text(j, "grammar_sha256");
        b.display_id = static_cast<int32_t>(field_integer(j, "display_id", 2, INT32_MAX));
        b.display_lease_sha256 = field_text(j, "display_lease_sha256");
        r.max_tokens = static_cast<int32_t>(field_integer(j, "max_tokens", 1, 2048));
        r.timeout_ms = field_integer(j, "timeout_ms", 1, 600000);
        require(lower_hex(b.request_id, 32) && lower_hex(b.observation_sha256, 64)
                && lower_hex(b.grammar_sha256, 64) && lower_hex(field_text(j, "prompt_sha256"), 64)
                && lower_hex(field_text(j, "system_sha256"), 64)
                && lower_hex(field_text(j, "tool_dialogue_sha256"), 64)
                && lower_hex(field_text(j, "controller_grammar_sha256"), 64), "request hash identity differs");
        require(b.display_id == options_.display_id && b.display_lease_sha256 == options_.display_lease_sha256,
                "virtual display lease differs");
        require(b.request_sequence == sequence_ + 1 && seen_.insert(b.request_id).second,
                "duplicate or stale request; replay forbidden");
        sequence_ = b.request_sequence;
        return r;
    }
    void owns(const Json & j) const {
        require(field_text(j, "task_id") == options_.task_id
                && field_text(j, "worker_generation") == options_.worker_generation,
                "control belongs to another task generation");
    }
    void close() { terminal_ = true; }
    uint64_t sequence() const { return sequence_; }
private:
    Options options_;
    uint64_t sequence_ = 0;
    std::set<std::string> seen_;
    bool terminal_ = false;
};
} // namespace hepta_mobi
