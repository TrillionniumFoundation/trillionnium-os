#!/usr/bin/env python3
"""Exercise the actual migrated worker with the existing explicit fake SDK.

This validates the native ABI field use and request protocol. It executes no
language model, device backend, Android process, or phone command.
"""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import subprocess
import sys

sys.dont_write_bytecode = True
CANDIDATE = Path(__file__).resolve().parent
ROOT = CANDIDATE.parents[2]


def module(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    value = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(value)
    return value


def replace_once(text, before, after):
    if text.count(before) != 1:
        raise RuntimeError("fixture source drift at " + repr(before))
    return text.replace(before, after)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--build-dir", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    build_dir = args.build_dir.resolve()
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False)
    receipt = json.loads((build_dir / "prepare-receipt.json").read_text())
    assert receipt["sdk_version"] == "0.12.0"
    assert receipt["candidate_worker_sha256"] == hashlib.sha256(
        (build_dir / "worker-appuid.c").read_bytes()).hexdigest()
    fixture = module("candidate_warm_fixture", ROOT / "native/tests/test_warm_runtime.py")
    code = fixture.HARNESS.replace("TEST_MODEL_SHA", hashlib.sha256(fixture.WEIGHT).hexdigest())
    code = code.replace("TEST_MODEL_BYTES", str(len(fixture.WEIGHT)))
    assert 'return "v0.12.0";' in code
    code = replace_once(code, "    int n=asprintf(&out->formatted_text,", """    assert(in->messages[0].reasoning_content==NULL);
    assert(in->messages[1].reasoning_content==NULL);
    int n=asprintf(&out->formatted_text,""")
    code = replace_once(code, "    dirty=1;calls_generate++;", """    assert(in->config->sampler_config->set_fields==255u);
    assert(in->config->sampler_config->temperature==0.0);
    assert(in->config->sampler_config->min_p==0.0);
    assert(in->config->sampler_config->presence_penalty==0.0);
    assert(in->config->sampler_config->frequency_penalty==0.0);
    assert(in->config->sampler_config->chat_template_grammar.grammar_type==GENIEX_GRAMMAR_TYPE_NONE);
    out->profile_data.total_prompt_tokens=in->input_ids_count;
    dirty=1;calls_generate++;""")
    callback_contract = r'''
static int candidate_callback_contract(void) {
    current_phase=PH_GENERATE;
    cancel_signal=cancel_phase=0;
    deadline_hit=false;callback_limit=false;
    callback_count=callback_bytes=callback_retained=0;
    deadline_ns=monotonic_ns()+UINT64_C(5000000000);
    assert(on_token("",NULL));
    assert(callback_bytes==0);
    cancel_signal=SIGTERM;
    assert(!on_token("cancelled",NULL));
    cancel_signal=0;
    deadline_ns=0;
    assert(!on_token("expired",NULL)&&deadline_hit);
    deadline_ns=monotonic_ns()+UINT64_C(5000000000);
    deadline_hit=false;
    assert(!on_token(NULL,NULL)&&callback_limit);
    callback_limit=false;
    callback_retained=OUTPUT_LIMIT;
    assert(!on_token("x",NULL)&&callback_limit);
    puts("PASS callback cancellation/deadline/null/limit");
    return 0;
}
'''
    code = replace_once(code, "int main(int argc,char **argv){", callback_contract + """
int main(int argc,char **argv){
    if(argc==2&&!strcmp(argv[1],"--callback-contract"))return candidate_callback_contract();""")
    test_source = out / "test.c"
    test_source.write_text(code)
    native = build_dir / "native"
    binary = out / "contract"
    command = ["cc", "-std=c11", "-Wall", "-Wextra", "-Werror", "-O1",
        "-I" + str(build_dir), "-I" + str(native), "-I" + str(native / "vendor"),
        "-I" + str(native / "vendor/llama"), str(test_source), "-o", str(binary)]
    subprocess.run(command, check=True, timeout=60)
    cases = []
    for mode in ("normal", "changed_model", "stale", "duplicate", "reset_failure", "once"):
        case_dir = out / mode
        fixture.exercise(binary, case_dir, mode)
        records = []
        for path in sorted((case_dir / "runs").glob("*/native-result.json")):
            result = json.loads(path.read_text())
            assert result["sdk_version"] == "v0.12.0"
            assert result["sdk_source_commit"] == receipt["sdk_commit"]
            assert result["prompt_budget"]["tokenizer_source_commit"] == receipt["llama_commit"]
            assert result["sampler_requested"]["set_fields"] == 255
            if result["generation_complete"]:
                assert result["profile"]["total_prompt_tokens"] == result["profile"]["prompt_tokens"]
                assert result["profile"]["total_prompt_tokens"] > 1
                assert result["profile"]["generated_tokens"] == 1
            records.append(str(path.relative_to(out)))
        cases.append({"name": mode, "passed": True, "receipts": records})
    subprocess.run([str(binary), "--callback-contract"], check=True, timeout=10)
    result = {"schema": "hepta.geniex012.host-contract.v1", "passed": True,
        "sdk": "explicit host test double, 0.12 ABI headers", "phone_operations": 0,
        "model_or_accelerator_execution": False, "android_execution": False,
        "candidate_worker_sha256": receipt["candidate_worker_sha256"],
        "compile_command": command, "callback_cancel_deadline_null_limit_passed": True,
        "numeric_zero_mask_and_reasoning_fields_checked": True,
        "observed_grammar_disables_template_grammar": True, "cases": cases}
    (out / "RESULT.json").write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
