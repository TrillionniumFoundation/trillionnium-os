from pathlib import Path

ROOT = Path(__file__).resolve().parent

def replace(s, old, new, count=1):
    assert s.count(old) == count, (old, s.count(old))
    return s.replace(old, new)

s=(ROOT/'original/routing228.py').read_text()
s=replace(s,"AUTO_LABEL='本次应用：本机模型自动选择（更改）'","AUTO_LABEL='本次应用：按指令选择（更改）'\nEXPLICIT_SCHEMA='hepta.general-app-explicit-selection.v1'\nEXPLICIT_RULE='exact_leading_app_clause.v1'")
s=replace(s,"def projection_bytes(offer_raw, offered):",'''def explicit_candidate(offered):
    scope, rows = projection_rows(offered)
    if scope != 'explicit_app_prefix' or len(rows) != 1:
        return None
    chosen = rows[0]
    e.need(names_at_start(offered['owner'], chosen['label'])
           or names_at_start(offered['owner'], chosen['package']),
           'explicit original App clause is missing')
    return chosen


def explicit_record(offered, raw, binding):
    value = e.object_bytes(raw, 65536)
    chosen = explicit_candidate(offered)
    e.need(chosen is not None, 'explicit target needs one exact original App clause and installation')
    target = installation(offered, None, chosen, value.get('selection_wire'))
    expected = dict(schema=EXPLICIT_SCHEMA, task_id=offered['task_id'],
        owner_sha256=offered['owner_sha256'], selection_id=offered['selection_id'],
        catalogue_sha256=offered['catalogue_sha256'], candidate_id=chosen['candidate_id'],
        selection_wire=value['selection_wire'], target_sha256=target['sha256'],
        selected_user=10, selection_source='deterministic_explicit_target',
        matching_rule=EXPLICIT_RULE, matching_candidate_count=1,
        model_or_screen_selected_target=False, manual_preference_changed=False,
        personal_or_physical_fallback=False, external_model_used=False, grants_action_authority=False)
    e.need(value == expected and type(value.get('matching_candidate_count')) is int
           and type(value.get('selected_user')) is int
           and all(value.get(k) is False for k in ('model_or_screen_selected_target',
               'manual_preference_changed','personal_or_physical_fallback',
               'external_model_used','grants_action_authority')),
           'explicit record differs from the immutable owner/catalogue/installation')
    return value, chosen


def explicit_proof(offered, raw, binding):
    value, chosen = explicit_record(offered, raw, binding)
    return dict(schema='hepta246.explicit-target-original-binding.v1',
        task_id=offered['task_id'], selection_id=offered['selection_id'],
        owner_sha256=offered['owner_sha256'], catalogue_sha256=offered['catalogue_sha256'],
        selected_candidate_id=chosen['candidate_id'], target_sha256=value['target_sha256'],
        selection_source='deterministic_explicit_target', matching_rule=EXPLICIT_RULE,
        exact_owner_clause_verified=True, unique_full_catalogue_installation_verified=True,
        explicit_original_sha256=e.sha(raw), expected_app_match=chosen['package']==binding['target_package'],
        host_selected_app=False, model_selected_app=False, routing_model_request_count=0,
        grants_action_authority=False)


def projection_bytes(offer_raw, offered):''')
s=replace(s,"def model_record(offer, raw, binding):\n    value=", "def model_record(offer, raw, binding):\n    e.need(explicit_candidate(offer) is None, 'a unique explicit owner target cannot be represented as model-selected in this product')\n    value=")
s=replace(s,"'resolved actual App installation changed after model selection'", "'resolved actual App installation changed after the original selection'")
s=replace(s,"def requires_routing(check):\n    value=check.get('routing_native_request')",'''def requires_routing(check):
    """Require one proved selection source, plus original App model evidence."""
    explicit = check.get('routing_explicit_selection')
    if explicit is not None:
        return (type(explicit) is dict
            and explicit.get('schema')=='hepta246.explicit-target-original-binding.v1'
            and explicit.get('selection_source')=='deterministic_explicit_target'
            and explicit.get('matching_rule')==EXPLICIT_RULE
            and explicit.get('exact_owner_clause_verified') is True
            and explicit.get('unique_full_catalogue_installation_verified') is True
            and explicit.get('expected_app_match') is True
            and explicit.get('host_selected_app') is False and explicit.get('model_selected_app') is False
            and explicit.get('grants_action_authority') is False
            and type(explicit.get('routing_model_request_count')) is int
            and explicit['routing_model_request_count']==0
            and type(check.get('routing_model_request_count')) is int
            and check['routing_model_request_count']==0
            and check.get('routing_native_request') is None and check.get('routing_model_original') is None
            and type(check.get('routing_explicit_original')) is dict
            and check['routing_explicit_original'].get('sha256')==explicit.get('explicit_original_sha256')
            and check.get('routing_terminal_bound') is True
            and type(check.get('model_rounds')) is int and check['model_rounds']>0
            and check.get('native_software_request_binding_verified') is True
            and check.get('native_output_text_binding_verified') is True)
    value=check.get('routing_native_request')''')
s=replace(s,"def terminal(raw, offer, model, binding, business_result=None, owner=None, model_raw=None, chosen=None):", "def terminal(raw, offer, model, binding, business_result=None, owner=None, model_raw=None, chosen=None, explicit=None, explicit_raw=None):")
s=replace(s,"    cleanup=value['model_cleanup']",'''    e.need(not (model is not None and explicit is not None), 'selection cannot have both model and explicit origins')
    if explicit is not None:
        e.need(model is None and model_raw is None and value['routing_model_request_issued'] is False
               and explicit_raw is not None, 'explicit target must not fabricate a routing model request')
        actual, actual_chosen=explicit_record(offer,explicit_raw,binding)
        e.need(actual==explicit and actual_chosen==chosen
               and value['application_selection']==actual, 'explicit original/terminal candidate changed')
    cleanup=value['model_cleanup']''')
s=replace(s,"""        e.need(value['app_resource_created'] is True and value['routing_model_request_issued'] is True
            and model is not None and chosen is not None""", """        e.need(value['app_resource_created'] is True
            and ((model is not None and value['routing_model_request_issued'] is True and explicit is None)
                 or (explicit is not None and value['routing_model_request_issued'] is False and model is None))
            and chosen is not None""")
s=replace(s,"and business_result.get('routing_model_requests')==1", "and type(business_result.get('routing_model_requests')) is int\n            and business_result['routing_model_requests']==(0 if explicit is not None else 1)")
s=replace(s,"        selection(value['application_selection'],offer,model,model_raw,chosen,binding['selection_wire'])", "        if explicit is None:\n            selection(value['application_selection'],offer,model,model_raw,chosen,binding['selection_wire'])\n        else:\n            e.need(explicit['selection_wire']==binding['selection_wire'], 'explicit task selection wire changed')")
s=replace(s,"""        if value['application_selection'] is not None:
            e.need(model is not None and chosen is not None and type(value['application_selection']) is dict,
                'failed resource creation still needs its actual model selection')
            wire=value['application_selection'].get('selection_wire')
            selection(value['application_selection'],offer,model,model_raw,chosen,wire)""", """        if value['application_selection'] is not None and explicit is None:
            e.need(model is not None and chosen is not None and type(value['application_selection']) is dict,
                'failed resource creation still needs its actual selection original')
            wire=value['application_selection'].get('selection_wire')
            selection(value['application_selection'],offer,model,model_raw,chosen,wire)""")
(ROOT/'consumer/routing228.py').write_text(s)
