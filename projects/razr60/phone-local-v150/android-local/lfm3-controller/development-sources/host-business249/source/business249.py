"""Automatic General task entry with separate bounded AX result oracles.

The catalogue model request is verified by the unchanged native hardware
verifier, separately from App rounds. Expected App identity is checked only
after the actual local-model choice. This module does not select an App or
perform its business actions and never creates an installation/recovery record.
"""
import argparse
from pathlib import Path
import sys
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parent))
import business249_binding as b
sys.dont_write_bytecode=True


def install_additional(plan,path,digest):
    import business_cases228 as cases
    import business_evidence228 as e
    import general_monitor249 as m
    import routing228 as routing
    if plan['case_id']==b.calculator.CASE:
        import calculator228_contract as n
        prefix,revision_name='calculator','CALCULATOR'
    else:
        b.need(plan['case_id']==b.notally.CASE,'one reviewed additional result scope required')
        import notally_notes228_contract as n
        prefix,revision_name='notally','NOTALLYX'
    goal=n.goal(plan['scope_goal']);spec=n.case_spec(cases,goal)
    old_cases=cases.validate_case
    old_e={name:getattr(e,name) for name in ('terminal','native_request','business_passed','business_scope')}
    old_m={name:getattr(m,name) for name in ('arm','export_task')}
    revision=dict(schema='hepta249.'+prefix+'-automatic-runtime-binding.v1',plan=b.ref(path),
        scope_source=b.ref(Path(n.__file__)),original_terminal_and_native_checks_retained=True,
        physical_input_authority_added=False,model_execution_added=False,
        expected_app_is_posthoc_oracle=True,selector_request_is_separate=True)

    def declaration(binding):
        n.validate_case(binding,spec)
        b.need(binding.get('plan_sha256')==digest and binding.get(prefix+'_scope_binding')==dict(
            schema=n.REVISION+'.armed-declaration',plan_sha256=digest,
            goal_sha256=spec[prefix+'_goal_sha256']),'original automatic task declaration differs')

    def validate(value):
        return n.validate_case(value,spec) if value.get('case_id')==n.CASE else old_cases(value)

    def arm(o,phone,state,monitor,reader,out):
        b.need(monitor.get('expected_compute')==plan['expected_compute'],'monitor compute differs')
        monitor[prefix+'_goal_sha256']=spec[prefix+'_goal_sha256'];n.validate_case(monitor,spec)
        result=old_m['arm'](o,phone,state,monitor,reader,out)
        # No selected App exists at arm time. This is only the goal/PLAN claim.
        monitor[prefix+'_scope_binding']=dict(schema=n.REVISION+'.armed-declaration',
            plan_sha256=digest,goal_sha256=spec[prefix+'_goal_sha256'])
        monitor[prefix+'_validator_revision']=revision
        return result

    def terminal(files,binding):
        declaration(binding)
        result=old_e['terminal'](files,binding)
        if binding.get('expected_app_match') is True:
            contract=n.require_armed(e,binding,spec,goal,digest)
            n.terminal_scope(e,files,binding,result,contract)
        else:
            result['expected_app_oracle_applied']=False
            result['expected_app_oracle_reason']='actual local model chose another App'
        result['validator_revision']=revision;return result

    def native(app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,check,*,mobi_originals=None):
        declaration(binding)
        kw={} if mobi_originals is None else dict(mobi_originals=mobi_originals)
        result=old_e['native_request'](app_raw,native_raw,prompt_raw,grammar_raw,raw_text,model,binding,check,**kw)
        if binding.get('expected_app_match') is True:
            n.require_armed(e,binding,spec,goal,digest)
            result.update(n.native_scope(e,prompt_raw,model,binding,check))
        result.update(validator_revision=n.REVISION,requested_layer_setting_is_not_actual_offload_count=True)
        return result

    def passed(check):
        if check.get('case_id')!=n.CASE:return old_e['business_passed'](check)
        return routing.requires_routing(check) and check.get('all_native_requests_bound') is True and n.business_passed(check)

    def scope(case):
        return spec['acceptance_scope'] if case==n.CASE else old_e['business_scope'](case)

    def export(reader,monitor,out):
        declaration(monitor)
        m.put(out/(revision_name+'-VALIDATOR-REVISION.json'),m.encode(revision))
        return old_m['export_task'](reader,monitor,out)

    cases.validate_case=validate
    e.terminal,e.native_request,e.business_passed,e.business_scope=terminal,native,passed,scope
    m.arm,m.export_task=arm,export
    def restore():
        cases.validate_case=old_cases
        for name,value in old_e.items():setattr(e,name,value)
        for name,value in old_m.items():setattr(m,name,value)
    return restore


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('command',choices=('host-check','create','capture','tap','scroll-settings','scroll-main',
        'arm','start','stop','poll','export','release','cancel-before-start','prepare-confirmation','confirm-create'))
    p.add_argument('--plan',type=Path,required=True);p.add_argument('--plan-sha256',required=True)
    p.add_argument('--ctrip-index',type=Path);p.add_argument('--ctrip-index-sha256')
    args,tail=p.parse_known_args()
    plan,unused,unused_parent=b.load_context(args.plan,args.plan_sha256,args.command!='host-check')
    import business_evidence228 as evidence
    original_native=evidence.native_request
    b.need((args.ctrip_index is None)==(args.ctrip_index_sha256 is None),
           'Ctrip index path and SHA must be supplied together')
    b.need(args.ctrip_index is None or args.command=='export' and plan['case_id']==b.cases.CTRIP,
           'a posthoc Ctrip pointer index belongs only to its actual export')
    if plan['case_id']==b.cases.CTRIP:
        import ctrip249_consumer
        restore=ctrip249_consumer.install(plan,args.plan,args.plan_sha256,
            args.ctrip_index,args.ctrip_index_sha256)
    else:
        restore=install_additional(plan,args.plan,args.plan_sha256) if plan['case_id'] in (
            b.calculator.CASE,b.notally.CASE) else lambda:None
    import business249_entry as entry
    old=sys.argv
    try:
        if args.command in ('prepare-confirmation','confirm-create'):
            b.need(plan['case_id']==b.notally.CASE,'ordinary confirmation is only for the requested new Notally note')
            import business_cases228 as cases
            import general_monitor249 as monitor
            import notally_confirmation228 as confirmation
            return confirmation.run((cases,b,evidence,monitor,entry),plan,
                b.notally.goal(plan['scope_goal']),args,tail,original_native)
        sys.argv=[str(Path(entry.__file__)),args.command,'--plan',str(args.plan),'--plan-sha256',args.plan_sha256]+tail
        return entry.main()
    finally:sys.argv=old;restore()


if __name__=='__main__':raise SystemExit(main())
