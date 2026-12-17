"""A bounded structural tool-input branch after the frozen 250 generator.

The SDK, private IO, per-request cleanup, context and hardware contracts remain
the existing implementations. Every transformation pins its exact preimage.
"""
import hashlib

BASE_SHA = '0df6fe1fc8aeddb33f98ee6d12bee2b8df4a16684ca8d51c15a7bdb2c53d83f5'


def adapt(source):
    assert hashlib.sha256(source.encode()).hexdigest() == BASE_SHA
    result = source
    changes = []

    def replace(old, new):
        nonlocal result
        assert result.count(old) == 1, old
        result = result.replace(old, new)
        changes.append((old, new))

    replace('#include "model-runtime.inc"\n#include "prompt-evidence.inc"',
            '#include "model-runtime.inc"\n#include "lfm3-tools.inc"\n#include "prompt-evidence.inc"')
    replace('    hepta_write_prompt_evidence_meta(f);',
            '    hepta_write_prompt_evidence_meta(f);\n    hepta_write_lfm3_tools(f);')
    replace('    Input inputs[4]={{.fd=-1},{.fd=-1},{.fd=-1},{.fd=-1}};',
            '    hepta_lfm3_tools_close();\n    Input inputs[4]={{.fd=-1},{.fd=-1},{.fd=-1},{.fd=-1}};')
    replace('    if(!hepta_hash_ok){error="pinned_model_identity_failed";goto sdk_cleanup;}',
            '    if(!hepta_hash_ok){error="pinned_model_identity_failed";goto sdk_cleanup;}\n'
            '    if(!hepta_lfm3_tools_prepare(&o,inputs,hepta_warm_enabled?hepta_warm_task_id:NULL)){error="lfm3_tool_input_invalid";goto sdk_cleanup;}')
    replace('    }else{\n        geniex_LlmChatMessage messages[2]=',
            '    }else if(hepta_lfm3_tools.enabled){\n        template_rc=hepta_lfm3_apply(llm,&lt);\n    }else{\n        geniex_LlmChatMessage messages[2]=')
    replace('    hash_bytes(prompt,prompt_size,formatted_sha);',
            '    hash_bytes(prompt,prompt_size,formatted_sha);\n'
            '    if(!hepta_lfm3_capture_template(&o,prompt,prompt_size,&lt.chat_template_grammar)){error="lfm3_tool_template_evidence_failed";goto sdk_cleanup;}')
    replace('    for(unsigned i=0;i<4;i++)if(!input_unchanged(&inputs[i]))unchanged=false;',
            '    for(unsigned i=0;i<4;i++)if(!input_unchanged(&inputs[i]))unchanged=false;\n'
            '    if(!hepta_lfm3_inputs_unchanged()){unchanged=false;if(!error)error="lfm3_tool_input_changed";}')
    replace('    for(unsigned i=0;i<4;i++)input_free(&inputs[i]);',
            '    for(unsigned i=0;i<4;i++)input_free(&inputs[i]);\n    hepta_lfm3_tools_close();')
    inverse = result
    for old, new in reversed(changes):
        assert inverse.count(new) == 1
        inverse = inverse.replace(new, old)
    assert inverse == source
    return result
