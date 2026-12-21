#pragma once

#include "controller-contract.h"
#include "qwen4-tools.h"
#include <cstddef>
#include <functional>
#include <memory>
#include <vector>

namespace hepta_mobi {

struct Options {
    std::string resident_gguf;
    std::string experts_manifest;
    std::string runtime_directory;
    std::string task_id;
    std::string worker_generation;
    std::string display_lease_sha256;
    int32_t display_id = 0;
    uint32_t expected_app_uid = 0;
    // Full controller prompts require 8192. This is a new candidate, not a
    // claim that the historical short-prompt standalone run qualified it.
    int32_t context_tokens = 8192;
};

struct Request {
    Binding binding;
    std::string system;
    std::string prompt;
    std::string observation_grammar;
    std::string controller_grammar,tool_dialogue;
    hepta_qwen4::Bound tool_binding;
    hepta_qwen4::Hash hash;
    int32_t max_tokens = 256;
    int64_t timeout_ms = 600000;
};

struct Result {
    Binding binding;
    std::string raw_text;
    std::string formatted_prompt;
    std::vector<int32_t> input_ids;
    hepta_qwen4::J tools_evidence,segments,tokenizer_evidence,generated_token_events,sdk_grammar;
    std::string normalized_action;
    int32_t generated_tokens = 0;
    int32_t prompt_tokens_evaluated = 0;
    int64_t first_nonempty_token_ms = -1;
    double prompt_ms = 0;
    double decode_ms = 0;
    bool inference_complete = false;
    // A completed inference is data. Only the App's existing strict parser and
    // task/observation/display verifier may authorize a subsequent tool action.
    bool native_action_authorized = false;
};

// Runs inside a dedicated, version-isolated Hepta App-UID native process.
// No HTTP server, shell, UI, Android accessibility or tool-dispatch API exists
// in this core. The outer worker must hash/open the fixed model bundle, verify
// its runtime libraries and retain the same process/FD/receipt guards as LFM3.
// generate() and destruction are single-owner operations. cancel_owned() is the
// only cross-thread call; cancellation acknowledges cleanup only after the
// generating owner has stopped and joined the server loop.
class ControllerRuntime {
public:
    explicit ControllerRuntime(const Options & options);
    ~ControllerRuntime();
    ControllerRuntime(const ControllerRuntime &) = delete;
    ControllerRuntime & operator=(const ControllerRuntime &) = delete;
    Result generate(const Request & request, const std::function<void(int64_t)> & first_token = {});
    bool cancel_owned(const std::string & task, const std::string & generation) noexcept;

private:
    struct Impl;
    std::unique_ptr<Impl> impl_;
};

} // namespace hepta_mobi
