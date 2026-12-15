"""Additional Ctrip oracle hooks; no phone or model operation.

A posthoc index names original task/frame/node pointers only. Its actual bytes
are supplied to export after they exist, separately from the pre-Start PLAN.
The oracle never supplies a target, performs input or changes an App result.
"""
from pathlib import Path
import business250_binding as b

SCOPE = ('one actual user10 Ctrip query for Beijing to Shanghai, 2026-12-20, '
         'one adult; original query/calendar/complete AX, stable same-card '
         'displayed CNY amounts and actual local-model requests; no booking, '
         'availability, checkout or all-flights claim')


def index_original(path, digest):
    b.need((path is None) == (digest is None), 'Ctrip index path and SHA must be supplied together')
    if path is None:
        return None, None, None
    raw = b.regular(Path(path), 196608)
    b.need(type(digest) is str and b.sha(raw) == digest, 'actual posthoc Ctrip index SHA differs')
    value = b.obj(raw)
    return value, raw, dict(path=str(Path(path)), bytes=len(raw), sha256=digest)


def install(plan, plan_path, plan_sha, index_path=None, index_sha=None):
    import business_evidence228 as e
    import general_monitor250 as m
    import routing228 as routing
    import ctrip_general228_contract as ctrip
    b.need(plan['case_id'] == ctrip.CASE and plan['instruction'] == ctrip.OWNER,
           'the exact existing Ctrip query case is required')
    index, raw_index, original = index_original(index_path, index_sha)
    old_e = {name: getattr(e, name) for name in
             ('terminal', 'native_request', 'business_passed', 'business_scope')}
    old_export = m.export_task
    revision = dict(schema='hepta250.ctrip-posthoc-index-runtime-binding.v1',
        plan=b.ref(plan_path), plan_sha256=plan_sha,
        scope_source=b.ref(Path(ctrip.__file__)), adapter_source=b.ref(Path(__file__)),
        index_original=original, index_is_posthoc_pointer_only=True,
        index_existed_before_start_claimed=False, original_terminal_and_native_checks_retained=True,
        expected_app_is_posthoc_oracle=True, selector_request_is_separate=True,
        physical_input_authority_added=False, model_execution_added=False)

    def terminal(files, binding):
        b.need(binding.get('plan_sha256') == plan_sha, 'Ctrip terminal belongs to another PLAN')
        check = old_e['terminal'](files, binding)
        if binding.get('expected_app_match') is True:
            ctrip.terminal_scope(e, files, binding, check, index)
        else:
            check.update(expected_app_oracle_applied=False,
                         expected_app_oracle_reason='actual local model chose another App')
        check['ctrip_validator_revision'] = revision
        return check

    def native(app_raw, native_raw, prompt_raw, grammar_raw, raw_text, model, binding, check, *, mobi_originals=None):
        kw = {} if mobi_originals is None else dict(mobi_originals=mobi_originals)
        out = old_e['native_request'](app_raw, native_raw, prompt_raw, grammar_raw,
                                      raw_text, model, binding, check, **kw)
        if 'independent_ctrip_check' in check:
            out.update(ctrip.native_scope(e, prompt_raw, model, binding, check))
        return out

    def passed(check):
        if check.get('case_id') != ctrip.CASE:
            return old_e['business_passed'](check)
        return routing.requires_routing(check) and ctrip.business_passed(check)

    def scope(case):
        return SCOPE if case == ctrip.CASE else old_e['business_scope'](case)

    def export(reader, monitor, out):
        if original is not None:
            b.need(b.read_ref(original) == raw_index, 'Ctrip index changed before actual export')
            m.put(out / 'CTRIP-INDEX.original.json', raw_index)
        m.put(out / 'CTRIP-VALIDATOR-REVISION.json', m.encode(revision))
        return old_export(reader, monitor, out)

    e.terminal, e.native_request, e.business_passed, e.business_scope = terminal, native, passed, scope
    m.export_task = export

    def restore():
        for name, value in old_e.items():
            setattr(e, name, value)
        m.export_task = old_export
    return restore
