#pragma once

#include <cstdint>
#include <stdexcept>
#include <string>
#include <unordered_set>

namespace hepta_mini5 {

// These values are echoes of an admitted Hepta request, never an authorization
// token. The App must still verify observation, grammar and display ownership
// against its own records before its existing tool executor sees a decision.
struct Binding {
    std::string task_id;
    std::string worker_generation;
    std::string request_id;
    std::string observation_sha256;
    std::string grammar_sha256;
    std::string display_lease_sha256;
    uint64_t request_sequence = 0;
    int32_t display_id = 0;
};

inline bool lower_hex(const std::string & value, size_t length) {
    if (value.size() != length) return false;
    for (char ch : value) if (!((ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f'))) return false;
    return true;
}

class RequestGate {
public:
    RequestGate(std::string task, std::string generation, int32_t display, std::string lease)
        : task_(std::move(task)), generation_(std::move(generation)), lease_(std::move(lease)), display_(display) {
        if (!lower_hex(task_, 32) || !lower_hex(generation_, 32) || !lower_hex(lease_, 64) || display_ <= 1)
            throw std::invalid_argument("invalid task-generation or virtual-display binding");
    }

    bool owns(const std::string & task, const std::string & generation) const {
        return task == task_ && generation == generation_;
    }

    void admit(const Binding & b, size_t prompt_tokens, int32_t max_tokens, int32_t context_tokens) {
        if (closed_) throw std::runtime_error("session is terminal");
        if (!owns(b.task_id, b.worker_generation) || b.display_id != display_ || b.display_lease_sha256 != lease_)
            throw std::invalid_argument("request does not belong to this task-generation/display");
        if (!lower_hex(b.request_id, 32) || !lower_hex(b.observation_sha256, 64) || !lower_hex(b.grammar_sha256, 64))
            throw std::invalid_argument("missing request/observation/grammar identity");
        if (b.request_sequence != sequence_ + 1 || used_.count(b.request_id))
            throw std::invalid_argument("stale sequence or reused request identity");
        if (used_.size() >= 64) throw std::length_error("task request limit");
        if (context_tokens < 512 || max_tokens < 1 || max_tokens > 2048 || prompt_tokens == 0)
            throw std::invalid_argument("invalid exact-token budget");
        const uint64_t total = static_cast<uint64_t>(prompt_tokens) + static_cast<uint64_t>(max_tokens) + 256;
        if (prompt_tokens > static_cast<size_t>(context_tokens) || total > static_cast<uint64_t>(context_tokens))
            throw std::length_error("full controller prompt exceeds context; truncation is forbidden");
        used_.insert(b.request_id);
        sequence_ = b.request_sequence;
    }

    void close() { closed_ = true; }

private:
    const std::string task_, generation_, lease_;
    const int32_t display_;
    uint64_t sequence_ = 0;
    bool closed_ = false;
    std::unordered_set<std::string> used_;
};

} // namespace hepta_mini5
