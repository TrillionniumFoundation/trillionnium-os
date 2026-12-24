"""Exact inverse of the isolated 0.76 prefill profile; no execution authority."""
import hashlib
import importlib.util
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
def prefill512_inputs():
    return [ROOT/'tools/mobi047_prefill512_source.py', ROOT/'native/runtime-candidates/mobi047/prefill512-source-splices.json',
            ROOT/'tools/mobi047_checkpoint0_source.py',ROOT/'tools/mobi047_checkpoint0_source.json']

def original256(raw, relative, expected):
    if hashlib.sha256(raw).hexdigest() == expected:
        return raw
    helper = prefill512_inputs()[0]
    spec = importlib.util.spec_from_file_location('prefill512_whole_source_proof', helper)
    module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
    prior = module.predecessor(raw, relative)
    if hashlib.sha256(prior).hexdigest() != expected:
        raise ValueError('whole original256 qualification differs')
    return prior

PARENT_RUNTIME_SHA = "7f83adcb0b0e92d3638641bbdc91ee46fe6116765b333a30539694eadf4597e4"
PARENT_WORKER_SHA = "77fa310df9dc7213b8707c1c1126f5824b29d2cca66d62533ed0300ca53acddd"
PARENT_CONTRACT_SHA = "c68dd3d1a54b0a9bbfb02c731b04a01a56f2e26ce1821d39998850323be066df"
CURRENT_RUNTIME_SHA = "a825c428aa3388209ab3909d736f14c789ac00adf68da9c70c5c5e25a32c1566"
CURRENT_WORKER_SHA = "d6a70ca9ec28713d236bf4598624e96b520fb65aa71ef96fbd82125c70dd51d5"
CURRENT_CONTRACT_SHA = "1d40d3d9cd2e14d19867694116325fcd244b04bef35f342ebfc3e82de27677f7"

OLD_COMMENT = """    // The smallest trained top-8 window and a 64-slot bank reserve less memory
    // than the earlier 21/256 standalone profile. This does not claim a peak;
    // the outer worker and App monitor actual MemAvailable throughout loading."""
NEW_COMMENT = """    // The fixed 256-expert bank admits a complete layer union for wide prefill.
    // Phase reuse overlaps it with the unchanged top-8 decode windows; on the
    // pinned 21/19 HTP layer split the tiled bank grows by 288 MiB. Compute
    // buffers remain separately measured, with the original live memory floor."""
EXPERT_GUARD = """    char routed_experts[16] = {};
    const auto routed_size = llama_model_meta_val_str(model, "qwen35moe.expert_count", routed_experts, sizeof(routed_experts));
    if (routed_size != 3 || std::string(routed_experts) != "256")
        throw std::runtime_error("wide prefill requires the complete fixed 256-expert layer capacity");
"""

def inverse(raw, current_sha, parent_sha, replacements):
    if hashlib.sha256(raw).hexdigest() != current_sha:
        raise ValueError("exact reviewed prefill successor source required")
    text = raw.decode("utf-8", "strict")
    for new, old in replacements:
        if text.count(new) != 1:
            raise ValueError("unique complete prefill inverse boundary required")
        text = text.replace(new, old, 1)
    old = text.encode("utf-8")
    if hashlib.sha256(old).hexdigest() != parent_sha:
        raise ValueError("whole unchanged parent source inverse differs")
    return old

def inverse_runtime(raw):
    raw = original256(raw, 'native/runtime-candidates/mobi047/controller-runtime.cpp', CURRENT_RUNTIME_SHA)
    return inverse(raw, CURRENT_RUNTIME_SHA, PARENT_RUNTIME_SHA, [
        (NEW_COMMENT, OLD_COMMENT),
        ("    p.moe_slot_bank = 256;", "    p.moe_slot_bank = 64;"),
        ("    p.n_batch = 256;", "    p.n_batch = 128;"),
        ("    p.n_ubatch = 256;", "    p.n_ubatch = 8;"),
        (EXPERT_GUARD, "")])

def inverse_worker(raw):
    raw = original256(raw, 'native/runtime-candidates/mobi047/mobi-worker.cpp', CURRENT_WORKER_SHA)
    return inverse(raw, CURRENT_WORKER_SHA, PARENT_WORKER_SHA, [
        ('{"trained_top_k", 8}, {"bank", 256}', '{"trained_top_k", 8}, {"bank", 64}'),
        ('{"ubatch", 256}, {"cache_slots", 8}', '{"ubatch", 8}, {"cache_slots", 8}')])

def inverse_contract(raw):
    raw = original256(raw, 'src/org/trillionnium/hepta/local/Mobi047Contract.java', CURRENT_CONTRACT_SHA)
    return inverse(raw, CURRENT_CONTRACT_SHA, PARENT_CONTRACT_SHA, [
        ('number(value,"bank",256);number(value,"ubatch",256);',
         'number(value,"bank",64);number(value,"ubatch",8);')])
